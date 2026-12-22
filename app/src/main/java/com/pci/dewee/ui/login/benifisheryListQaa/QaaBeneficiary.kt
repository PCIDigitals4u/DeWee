package com.pci.dewee.ui.login.benifisheryListQaa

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

data class QaaFilter(
    val state: String = "",
    val district: String = "",
    val block: String = "",
    val panchayat: String = "",
    val search: String = ""
)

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
        return if (success) list to null
        else emptyList<QaaBeneficiary>() to (message ?: "Failed to load beneficiaries")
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

    /** Naam ke hisab se sorted, case ka farak ek hi maana (pehli spelling dikhti hai). */
    private fun options(values: List<String>): List<String> =
        values.filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }

    private fun QaaBeneficiary.inState(state: String) =
        state.isEmpty() || this.state.equals(state, true)

    private fun QaaBeneficiary.inDistrict(district: String) =
        district.isEmpty() || this.district.equals(district, true)

    private fun QaaBeneficiary.inBlock(block: String) =
        block.isEmpty() || this.block.equals(block, true)

    fun states(all: List<QaaBeneficiary>) = options(all.map { it.state })

    fun districts(all: List<QaaBeneficiary>, state: String) =
        options(all.filter { it.inState(state) }.map { it.district })

    fun blocks(all: List<QaaBeneficiary>, state: String, district: String) =
        options(all.filter { it.inState(state) && it.inDistrict(district) }.map { it.block })

    fun panchayats(all: List<QaaBeneficiary>, state: String, district: String, block: String) =
        options(all.filter { it.inState(state) && it.inDistrict(district) && it.inBlock(block) }
            .map { it.panchayat })

    fun apply(all: List<QaaBeneficiary>, f: QaaFilter): List<QaaBeneficiary> {
        val q = f.search.trim()
        return all.filter {
            it.inState(f.state) && it.inDistrict(f.district) && it.inBlock(f.block) &&
                    (f.panchayat.isEmpty() || it.panchayat.equals(f.panchayat, true)) &&
                    (q.isEmpty() || listOf(it.enterprise, it.owner, it.mobile, it["Temp_RegCode"], it.village)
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