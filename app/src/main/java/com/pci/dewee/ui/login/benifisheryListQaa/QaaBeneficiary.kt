package com.pci.dewee.ui.login.benifisheryListQaa

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import java.io.Reader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** All-beneficiary API ka ek record. Saare fields text me (null / "null" -> nahi rakhe jaate). */
class QaaBeneficiary(private val f: Map<String, String>) {
    operator fun get(key: String): String = f[key].orEmpty()

    val id get() = this["BeneficiaryId_pk"]          // Call API ka BFYId_fk
    val uuid get() = this["BeneficiaryUuid"]
    val enterprise get() = this["NameofEnterprise"]
    val owner get() = this["NameofEnterpriseOwner"]
    val mobile get() = this["PrimaryMobileNo"]
    val stateId get() = this["StateId"]
    val districtId get() = this["DistrictId"]
    val blockId get() = this["BlockId"]
    val typeId get() = this["TypeofEnterpriseBusinId"]
    val state get() = this["StateName"].trim()
    val district get() = this["DistrictName"].trim()
    val block get() = this["BlockName"].trim()
    val village get() = this["Village"].trim()

    /** Sirf API ka Gram Panchayat field (GPName / GramPanchayat / PanchayatName). Abhi API nahi bhejti. */
    val gpName get() = listOf("GPName", "GramPanchayat", "GramPanchayatName", "PanchayatName", "GPOther")
        .firstNotNullOfOrNull { this[it].trim().takeIf { v -> v.isNotEmpty() } }.orEmpty()

    /**
     * Panchayat filter ki value: GP field aaye to wahi, warna Village.
     * (GetEnterpriseWithInstallationList me abhi GP ka field nahi hai, isliye Village se filter chalta hai.)
     */
    val panchayat get() = gpName.ifEmpty { village }
}

/** Dropdown ka ek option: id server ko jaati hai, name dikhta hai. */
data class QaaOption(val id: String, val name: String)

/**
 * State / District / Block / Panchayat / Type: GetEnterpriseWithInstallationList ke query param.
 * search: phone par hi (naam / mobile / uuid / reg. code / village) loaded list me.
 */
data class QaaFilter(
    val state: QaaOption? = null,
    val district: QaaOption? = null,
    val block: QaaOption? = null,
    val panchayat: QaaOption? = null,
    val enterpriseType: QaaOption? = null,
    val search: String = ""
) {
    /** Server ko jaane wale filter. Khaali = sab. */
    fun serverParams(): Map<String, String> = buildMap {
        state?.let { put("StateId", it.id) }
        district?.let { put("DistrictId", it.id) }
        block?.let { put("BlockId", it.id) }
        panchayat?.let { put("GPId_pk", it.id) }            // list API me GP ka param yahi
        enterpriseType?.let { put("TypeofEnterpiseId", it.id) }   // API ki spelling hi
    }
}

object QaaBeneficiaryLogic {

    /** InstallationProposed / TechnicalAssessment ki id -> naam (Energy form wali list) */
    private val ASSESSORS = mapOf(
        "1" to "Field Officer", "2" to "Field Supervisor", "3" to "Vendor Technician",
        "4" to "OJAS Engineer", "5" to "Other"
    )

    /**
     * Badi response (5,000+ record) ko stream karke padhta hai, taaki poori JSON memory me na aaye.
     * Return: Pair(records, error message). success:false ho to records khaali aur message.
     */
    fun parse(reader: Reader): Pair<List<QaaBeneficiary>, String?> {
        val list = ArrayList<QaaBeneficiary>()
        var success = true
        var message: String? = null
        JsonReader(reader).use { r ->
            r.beginObject()
            while (r.hasNext()) {
                when (r.nextName().lowercase()) {
                    "success" -> success = readText(r).equals("true", ignoreCase = true)
                    "message" -> message = readText(r)
                    "data" -> if (r.peek() == JsonToken.BEGIN_ARRAY) {
                        r.beginArray()
                        while (r.hasNext()) {
                            if (r.peek() != JsonToken.BEGIN_OBJECT) { r.skipValue(); continue }
                            val map = HashMap<String, String>(64)
                            r.beginObject()
                            while (r.hasNext()) {
                                val key = r.nextName()
                                readText(r)?.trim()
                                    ?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
                                    ?.let { map[key] = it }
                            }
                            r.endObject()
                            list += QaaBeneficiary(map)
                        }
                        r.endArray()
                    } else r.skipValue()
                    else -> r.skipValue()
                }
            }
            r.endObject()
        }
        // success:false aksar "data nahi mila" hota hai (filter ka koi record nahi): khaali list + message
        return if (success) list to null
        else emptyList<QaaBeneficiary>() to (message ?: "No beneficiaries found")
    }

    private fun readText(r: JsonReader): String? = when (r.peek()) {
        JsonToken.NULL -> { r.nextNull(); null }
        JsonToken.BOOLEAN -> r.nextBoolean().toString()
        JsonToken.STRING, JsonToken.NUMBER -> r.nextString()
        else -> { r.skipValue(); null }
    }

    /** "/Date(1749753000000)/" -> 13-Jun-2025. Samajh na aaye to jaisa aaya waisa. */
    fun displayDate(raw: String): String {
        val ms = Regex("/Date\\((-?\\d+)").find(raw)?.groupValues?.get(1)?.toLongOrNull()
            ?: return raw
        return SimpleDateFormat("dd-MMM-yyyy", Locale.US).format(Date(ms))
    }

    /**
     * GetAllDistrict / GetAllBlock / GetAllGP ka response -> options.
     * Format pakka nahi, isliye: array "Data"/"data" me (ya seedha array), id = idKeys me se pehli
     * mili key (warna "...Id" wali), name = nameKeys me se (warna "...Name" wali).
     */
    fun parseOptions(text: String, idKeys: List<String>, nameKeys: List<String>): List<QaaOption> {
        val root = runCatching { JsonParser.parseString(text.trim()) }.getOrNull() ?: return emptyList()
        val array = when {
            root.isJsonArray -> root.asJsonArray
            root.isJsonObject -> root.asJsonObject.entrySet().firstOrNull { it.value.isJsonArray }?.value?.asJsonArray
            else -> null
        } ?: return emptyList()
        return optionList(array.filter { it.isJsonObject }.mapNotNull { e ->
            val o = e.asJsonObject
            // Fallback: "..._pk" (apni primary key) ya "Id"
            val id = pick(o, idKeys) { it.endsWith("_pk", true) || it.equals("id", true) }
            val name = pick(o, nameKeys) { it.endsWith("name", true) }
            if (id.isEmpty() || name.isEmpty()) null else QaaOption(id, name)
        })
    }

    private fun pick(o: JsonObject, keys: List<String>, fallback: (String) -> Boolean): String {
        fun text(e: JsonElement?) = e?.takeIf { it.isJsonPrimitive }?.asString?.trim()
            ?.takeIf { it.isNotEmpty() && !it.equals("null", true) }
        keys.forEach { k -> o.entrySet().firstOrNull { it.key.equals(k, true) }?.let { e -> text(e.value)?.let { return it } } }
        return o.entrySet().firstOrNull { fallback(it.key) && text(it.value) != null }?.let { text(it.value) }.orEmpty()
    }

    /** Naam ke hisab se sorted, same id ek baar. */
    private fun optionList(list: List<QaaOption>) =
        list.filter { it.id.isNotEmpty() && it.name.isNotEmpty() }
            .distinctBy { it.id }
            .sortedBy { it.name.lowercase() }

    /** API na chale to dropdown list ke records se (records me StateId / DistrictId / BlockId hain). */
    fun states(all: List<QaaBeneficiary>) = optionList(all.map { QaaOption(it.stateId, it.state) })

    fun enterpriseTypes(all: List<QaaBeneficiary>) =
        optionList(all.map { QaaOption(it.typeId, it["TypeofEnterprise"].trim()) })

    fun districts(all: List<QaaBeneficiary>, stateId: String?) =
        optionList(all.filter { stateId == null || it.stateId == stateId }.map { QaaOption(it.districtId, it.district) })

    fun blocks(all: List<QaaBeneficiary>, districtId: String?) =
        optionList(all.filter { districtId == null || it.districtId == districtId }.map { QaaOption(it.blockId, it.block) })

    /** Phone par lagne wala filter: search, aur Panchayat (sirf tab jab records me GP ka naam ho). */
    fun apply(all: List<QaaBeneficiary>, f: QaaFilter): List<QaaBeneficiary> {
        val q = f.search.trim()
        val gp = f.panchayat?.name
        val hasGp = all.any { it.gpName.isNotEmpty() }
        return all.filter {
            (gp == null || !hasGp || it.gpName.equals(gp, true)) &&
                    (q.isEmpty() || listOf(it.enterprise, it.owner, it.mobile, it.uuid, it["Temp_RegCode"], it.village)
                        .any { v -> v.contains(q, ignoreCase = true) })
        }
    }

    /** View Details: (label, value). value "" = section heading. Khaali fields nahi aate. */
    fun detailRows(b: QaaBeneficiary, maskMobile: (String) -> String): List<Pair<String, String>> {
        fun date(key: String) = displayDate(b[key])
        fun kw(key: String) = b[key].takeIf { it.isNotEmpty() }
            ?.let { if (b["CapacityUnit"].isNotEmpty()) "$it ${b["CapacityUnit"]}" else "$it kW" }.orEmpty()
        fun who(key: String) = b[key].let { ASSESSORS[it] ?: it }

        val sections = listOf(
            "Beneficiary" to listOf(
                "Registration Code" to b["Temp_RegCode"],
                "Name of Enterprise" to b.enterprise,
                "Owner Name" to b.owner,
                "SHG Member Name" to b["NameofSHGMember"],
                "Primary Mobile" to b.mobile.takeIf { it.isNotEmpty() }?.let(maskMobile).orEmpty(),
                "Type of Enterprise" to b["TypeofEnterprise"],
                "Register Date" to date("RegisterDate"),
                "Created On" to date("CreatedOn")
            ),
            "Address" to listOf(
                "State" to b["StateName"],
                "District" to b.district,
                "Block" to b.block,
                "Gram Panchayat" to b.gpName,
                "Village" to b.village,
                "Location" to b["Location"],
                "Latitude" to b["Latitude"],
                "Longitude" to b["Longitude"]
            ),
            "Energy Requirement" to listOf(
                "Technical Load Assessment" to kw("LoadEnterprisekW"),
                "Who proposed the Installation" to who("InstallationProposed"),
                "Who did the Technical Assessment" to who("TechnicalAssessment"),
                "Technical Assessment (Other)" to b["TechnicalAssessment_Other"],
                "Capacity Proposed" to kw("CapacityInstallation"),
                "Solar PV Capacity (Energy)" to kw("SolarPVInstalledkW")
            ),
            "Installation & Commissioning" to listOf(
                "Vendor Name" to b["NameofVendor"],
                "Local Installer" to b["NameofLocalProvider"],
                "Date of Installation" to date("DateofInstallation"),
                "Date of Commissioning" to date("DateofCommissioning"),
                "Date of Training" to date("DateofTraining"),
                "Type of Installation" to b["TypeOfInstallation"],
                "Solar PV Capacity Installed" to kw("SolarPowerVInstalledkw"),
                "Monthly Amount Saved" to b["MonthlyAmountSaved"].takeIf { it.isNotEmpty() }
                    ?.let { "₹ $it" }.orEmpty(),
                "Hand Over Form Completion Date" to date("CompletionDate")
            )
        )
        return sections.flatMap { (title, fields) ->
            val filled = fields.filter { it.second.isNotEmpty() }
            if (filled.isEmpty()) emptyList() else listOf(title to "") + filled
        }
    }
}