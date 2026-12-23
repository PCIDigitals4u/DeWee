package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * SMDLeadPostJsonData ke success response se mile server ke fields:
 * {"success":true,"SMDID_pk":"435b...","UniqueId":3,"LeadRegCode":"Reg-20261222-3",
 *  "data":{"uuid":"...","CreatedOn":"/Date(1797961711000)/","EnterprisePhotoPath":null, ...}}
 */
data class SmdUploadInfo(
    val smdId: String?,          // SMDID_pk   -> TblBeneficiary.BeneficiaryId_pk
    val uniqueId: Int?,          // UniqueId
    val leadRegCode: String?,    // LeadRegCode -> TblBeneficiary.Temp_RegCode
    val createdOn: String?,      // data.CreatedOn, app ke format me ("MMM dd, yyyy hh:mm:ss a")
    val photoPath: String?       // data.EnterprisePhotoPath (server ka path / URL)
)

object SmdUploadResponse {

    /** Response padhta hai. Har field pehle top level par, na mile to "data" ke andar dhoondhta hai. */
    fun parse(text: String): SmdUploadInfo? {
        val root = runCatching { JsonParser.parseString(text.trim()).asJsonObject }.getOrNull() ?: return null
        val data = field(root, "data")?.takeIf { it.isJsonObject }?.asJsonObject
        fun v(key: String) = value(root, key) ?: data?.let { value(it, key) }
        return SmdUploadInfo(
            smdId = v("SMDID_pk"),
            uniqueId = v("UniqueId")?.toDoubleOrNull()?.toInt(),
            leadRegCode = v("LeadRegCode"),
            createdOn = v("CreatedOn")?.let(::appDate),
            photoPath = v("EnterprisePhotoPath")
        )
    }

    /** "/Date(1797961711000)/" -> "Dec 22, 2026 11:18:31 PM" (phone ke time zone me) (wahi format jo lead save karte waqt CreatedOn me jaata hai). */
    fun appDate(raw: String): String {
        val ms = Regex("""/Date\((-?\d+)""").find(raw)?.groupValues?.get(1)?.toLongOrNull() ?: return raw
        return SimpleDateFormat("MMM dd, yyyy hh:mm:ss a", Locale.ENGLISH).format(Date(ms))
    }

    /**
     * lead_smd_<uuid>.json me bhi server ke fields likh deta hai, taaki UniqueId jaisa field
     * (jiska TblBeneficiary me column nahi) bhi phone par rahe aur dobara bhejne par wahi ids jaayein.
     */
    fun saveToLeadFile(file: File, info: SmdUploadInfo) {
        if (!file.exists()) return
        val o = runCatching { JsonParser.parseString(file.readText()).asJsonObject }.getOrNull() ?: return
        info.smdId?.let { o.addProperty("SMDID_pk", it); o.addProperty("BeneficiaryId_pk", it) }
        info.uniqueId?.let { o.addProperty("UniqueId", it) }
        info.leadRegCode?.let { o.addProperty("LeadRegCode", it) }
        info.photoPath?.let { o.addProperty("EnterprisePhotoPath", it) }
        file.writeText(o.toString())
    }

    private fun field(o: JsonObject, key: String): JsonElement? =
        o.entrySet().firstOrNull { it.key.equals(key, ignoreCase = true) }?.value

    private fun value(o: JsonObject, key: String): String? =
        field(o, key)?.takeIf { it.isJsonPrimitive }?.asString?.trim()
            ?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
}