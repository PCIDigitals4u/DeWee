package com.pci.dewee_bihar.ui.login

import java.util.UUID

/**
 * Server row of InstallationCapacityBR (login response).
 * Property names = JSON keys, everything nullable.
 *
 * NOTE: isExported server me "N" / null aata hai (String). Local entity me
 * server se aaya data hamesha isExported = 1 rakhte hain.
 */
data class InstallationCapacityBRResponse(
    val CustomerId: String? = null,
    val ProgramBFYId_fk: Int? = null,
    val TypeOfProgramId: Int? = null,
    val ApplicateNo: String? = null,
    val ApplicationDate: String? = null,
    val StateId: Int? = null,
    val DistrictId: Int? = null,
    val BlockId: Int? = null,
    val PanchayatId: Int? = null,
    val VillageWard: String? = null,
    val PinCode: String? = null,
    val ApplicantName: String? = null,
    val DOB: String? = null,
    val Age: Int? = null,
    val Gender: String? = null,
    val FatherHusbandName: String? = null,
    val AadhaarNumber: String? = null,
    val PANNumber: String? = null,
    val MobileNumber: String? = null,
    val AlternateMobileNumber: String? = null,
    val EmailId: String? = null,
    val TypeOfRelative: Int? = null,
    val Other_TypeOfRelative: String? = null,
    val IsSHGMember: Boolean? = null,
    val SHGName: String? = null,
    val MemberName: String? = null,
    val VOName: String? = null,
    val CLFName: String? = null,
    val IsRegisteredInPMSGY: Boolean? = null,
    val SiteAddress: String? = null,
    val Latitude: String? = null,
    val Longitude: String? = null,
    val Location: String? = null,
    val IsActive: Boolean? = null,
    val IsDeleted: Boolean? = null,
    val CreatedBy: String? = null,
    val CreatedOn: String? = null,
    val UpdatedBy: String? = null,
    val UpdatedOn: String? = null,
    val IsVersion: String? = null,
    val uuid: String? = null,
    val SysDate: String? = null,
    val Deviceid: String? = null,
    val isExported: String? = null,              // "N" / null
    val InstallationDate: String? = null,
    val BrandName: String? = null,
    val ActualInstalledCapacity: Double? = null,
    val TotalInstalledCapacity: Double? = null,
    val AdvancePayment: Double? = null,
    val DuesAmount: Double? = null,
    val RepaymentDuration: String? = null,       // "12 months" ya "8"
    val EMIAmount: Double? = null,
    val InstallationImagePath: String? = null,
    val InstallationImageLink: String? = null,
    val LoginName: String? = null,

    // Agar server ye bhejta hai to key ka naam check karke yahan rakho:
    val ApprovalId: String? = null,
    val InstallationId: String? = null
)

/** "12 months" -> "12", "8" -> "8" (form me digits only, max 3). */
fun String?.toDurationDigits(): String =
    this.orEmpty().filter { it.isDigit() }.take(3)

/**
 * isExported = 1 : server se aaya, already uploaded.
 * profileUuid = server uuid, taaki list screens map[profile.uuid] se record dhoondh sakein.
 */
fun InstallationCapacityBRResponse.toInstallationEntityBihar(): InstallationEntityBihar {
    val rowUuid = uuid ?: UUID.randomUUID().toString()
    return InstallationEntityBihar(
        uuid = rowUuid,
        profileUuid = rowUuid,
        applicantId = CustomerId ?: "00000000-0000-0000-0000-000000000000",
        pmSuryaGharApprovedId = ApprovalId.orEmpty(),
        installationDate = InstallationDate.orEmpty().take(10),     // yyyy-MM-dd
        brandName = BrandName.orEmpty(),
        actualInstalledCapacity = ActualInstalledCapacity ?: 0.0,
        totalInstalledCapacity = TotalInstalledCapacity ?: 0.0,
        advancePayment = AdvancePayment ?: 0.0,
        duesAmount = DuesAmount ?: 0.0,
        repaymentDuration = RepaymentDuration.toDurationDigits(),
        emiAmount = EMIAmount ?: 0.0,
        installationImagePath = InstallationImageLink ?: InstallationImagePath.orEmpty(),
        createdBy = CreatedBy.orEmpty(),
        isVersion = IsVersion.orEmpty(),
        sysDate = SysDate ?: CreatedOn.orEmpty(),                   // yyyy-MM-dd'T'HH:mm:ss
        isExported = 1,
        installationId = InstallationId
    )
}

/** Convenience for mapping a full API list in one call. */
fun List<InstallationCapacityBRResponse>.toInstallationEntitiesBihar(): List<InstallationEntityBihar> =
    map { it.toInstallationEntityBihar() }