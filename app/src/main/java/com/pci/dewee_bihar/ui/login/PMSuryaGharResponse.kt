package com.pci.dewee_bihar.ui.login

import java.util.UUID

/**
 * Server row of the PM Surya Ghar section (login response), same pattern as
 * CustomerProfileResponse. Property names = JSON keys, everything nullable.
 *
 * NOTE: server IsApproved ko "Yes" / "No" string me bhejta hai (boolean nahi).
 * Isliye yahan String? hai; Boolean field hota to Gson "Yes" ko bhi false bana deta.
 */
data class PMSuryaGharResponse(
    val uuid: String? = null,                 // server ko upload ke time jo uuid gaya tha (= profile uuid)
    val CustomerId: String? = null,
    val VerificationId: String? = null,
    val ProgramBFYId: Int? = null,
    val RegistrationDate: String? = null,
    val PMSuryaGharRegistrationID: String? = null,
    val ConsumerNumber: String? = null,
    val DISCOMName: String? = null,
    val ConsumerName: String? = null,
    val SanctionedLoad: Double? = null,
    val ProposedSolarCapacity: Double? = null,
    val ElectricityMeterType: String? = null,
    val RoofType: String? = null,
    val Remarks: String? = null,
    val IsApprovedText: String? = null,           // "Yes" -> true, "No" -> false
    val ApprovalRemarks: String? = null,
    val CombinedDocumentPath: String? = null,
    val JeevikaIdPath: String? = null,
    val CreatedBy: String? = null,
    val IsVersion: String? = null,
    val SysDate: String? = null,
    val CreatedOn: String? = null,
    val ApprovalId: String? = null,
    val PMSuryaGharId: String? = null
)

/**
 * "Yes" -> true, "No" -> false.
 * "true", "1", "approved" bhi true maane jate hain (agar server kabhi boolean/number bheje).
 * Null ya koi aur value -> false.
 */
fun String?.toYesNoBoolean(): Boolean {
    return when (this?.trim()?.lowercase()) {
        "yes", "y", "true", "1", "approved" -> true
        else -> false
    }
}

/**
 * isExported = 1 : server se aaya, already synced.
 *
 * uuid: list screens `map[profile.uuid]` se PM record dhoondte hain, isliye yahan
 * server wala `uuid` (= profile uuid) hi use hona chahiye. PMSuryaGharId sirf fallback hai.
 */
fun PMSuryaGharResponse.toPMSuryaGharEntity(): PMSuryaGharEntity {
    return PMSuryaGharEntity(
        uuid = uuid ?: PMSuryaGharId ?: UUID.randomUUID().toString(),
        CustomerId = CustomerId ?: "00000000-0000-0000-0000-000000000000",
        VerificationId = VerificationId.orEmpty(),
        ProgramBFYId = ProgramBFYId ?: 0,

        RegistrationDate = RegistrationDate.orEmpty().take(10),   // yyyy-MM-dd
        PMSuryaGharRegistrationID = PMSuryaGharRegistrationID.orEmpty(),
        ConsumerNumber = ConsumerNumber.orEmpty(),
        DISCOMName = DISCOMName.orEmpty(),
        ConsumerName = ConsumerName.orEmpty(),
        SanctionedLoad = SanctionedLoad,
        ProposedSolarCapacity = ProposedSolarCapacity,
        ElectricityMeterType = ElectricityMeterType.orEmpty(),
        RoofType = RoofType.orEmpty(),
        Remarks = Remarks,

        IsApproved = IsApprovedText.toYesNoBoolean(),
        ApprovalRemarks = ApprovalRemarks.orEmpty(),
        CombinedDocumentPath = CombinedDocumentPath,
        JeevikaIdPath = JeevikaIdPath,

        CreatedBy = CreatedBy.orEmpty(),
        IsVersion = IsVersion.orEmpty(),
        SysDate = SysDate ?: CreatedOn.orEmpty(),

        isExported = 1,
        ApprovalId = ApprovalId,
        PMSuryaGharId = PMSuryaGharId
    )
}

/** Convenience for mapping a full API list in one call (customer jaisa). */
fun List<PMSuryaGharResponse>.toPMSuryaGharEntities(): List<PMSuryaGharEntity> =
    map { it.toPMSuryaGharEntity() }