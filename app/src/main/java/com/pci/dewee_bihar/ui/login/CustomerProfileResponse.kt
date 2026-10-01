package com.pci.dewee_bihar.ui.login

import com.pci.dewee_bihar.ui.data.db.CustomerProfileEntity
import java.util.UUID

/**
 * Raw shape of a single row as returned by the "get customer profiles"
 * API — this file's sample response. Property names are kept identical to
 * the JSON keys (Gson/Retrofit will bind them automatically without needing
 * @SerializedName), including the awkward casing (e.g. NameofEmployee,
 * Other_TypeOfRelative) so the mapping below stays a straight 1:1 lookup.
 *
 * Every field is nullable because the sample payload shows plenty of
 * records with nulls (e.g. a "Normal Applicant" row has no employee/posting
 * data at all) — this DTO should never crash a parse just because one field
 * is missing for a given record.
 */
data class CustomerProfileResponse(
    val TypeOfProgram: String? = null,
    val StateName: String? = null,
    val DistrictName: String? = null,
    val BlockName: String? = null,
    val GPName: String? = null,
    val PostS: String? = null,
    val PostD: String? = null,
    val PostB: String? = null,               // "Block" | "SPMU" | "BPCU"
    val ProgramBFYId_pk: Int? = null,
    val TPYID: Int? = null,
    val DOJ: String? = null,
    val NameofEmployee: String? = null,
    val EmployeeOfficeId: String? = null,
    val Designation: String? = null,
    val StateOfPostingId: Int? = null,
    val DistrictOfPostingId: Int? = null,
    val BlockOfPostingId: Int? = null,
    val OfficialMobileNo: String? = null,
    val OfficialEmailId: String? = null,
    val OfficeAddress: String? = null,
    val OffiMobileNo: String? = null,        // masked mobile, display-only — not mapped into the entity
    val AadhaarNo: String? = null,           // masked Aadhaar, display-only — not mapped into the entity
    val MobileNo: String? = null,            // masked mobile, display-only — not mapped into the entity
    val AltMobileNo: String? = null,         // masked alt mobile, display-only — not mapped into the entity
    val PanNo: String? = null,               // masked PAN, display-only — not mapped into the entity
    val RawNo: Int? = null,
    val CustomerId: String? = null,
    val ProgramBFYId_fk: Int? = null,
    val TypeOfProgramId: Int? = null,
    val ApplicateNo: String? = null,
    val ApplicationDate: String? = null,     // yyyy-MM-dd
    val StateId: Int? = null,
    val DistrictId: Int? = null,
    val BlockId: Int? = null,
    val PanchayatId: Int? = null,
    val VillageWard: String? = null,
    val PinCode: String? = null,
    val ApplicantName: String? = null,
    val DOB: String? = null,                 // yyyy-MM-dd
    val Age: Int? = null,
    val Gender: String? = null,
    val FatherHusbandName: String? = null,
    val AadhaarNumber: String? = null,       // full/unmasked value from server (may be blank for newer rows)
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
    // human-readable relationship, preferred over the raw Other_TypeOfRelative id when present
    val TypeOfRelativeText: String? = null,

    // ---- Physical verification block ----
    // Server sends these as "Yes" / "No" text, so they are Strings here
    // and converted to Boolean in the mapper below.
    val IsPhysicalVerificationConductedYes: String? = null,
    val IsRoofVerifiedText: String? = null,
    val IsElectricityBillVerifiedText: String? = null,
    val IsGeoTaggingCompletedText: String? = null,
    val IsRecommendedText: String? = null,
    val VRemarks: String? = null,
    val VerificationId_pk: String? = null
)

/** "Yes" -> true, anything else (No / null / blank) -> false. Case-insensitive, trims spaces. */
private fun String?.isYes(): Boolean = this?.trim().equals("Yes", ignoreCase = true)

/**
 * Extracts the Customer Profile portion of one API row and maps it into a
 * [CustomerProfileEntity] for local Room storage.
 *
 * Fields the entity requires as non-null (uuid, ApplicationDate, StateId,
 * etc.) fall back to a safe default ("" / 0) when the server sent null, so
 * this mapper never throws on a partial record. Fields the entity keeps
 * nullable (PANNumber, SHGName, employee/posting block, ...) are passed
 * straight through.
 *
 * `isExported = 1` — a row that came back from the server is by definition
 * already synced, unlike a fresh local save (which defaults to 0).
 */
fun CustomerProfileResponse.toCustomerProfileEntity(): CustomerProfileEntity {
    return CustomerProfileEntity(
        uuid = uuid ?: UUID.randomUUID().toString(),
        CustomerId = CustomerId ?: "00000000-0000-0000-0000-000000000000",
        ApplicationDate = ApplicationDate.orEmpty(),
        StateId = StateId ?: 0,
        DistrictId = DistrictId ?: 0,
        BlockId = BlockId ?: 0,
        PanchayatId = PanchayatId ?: 0,
        VillageWard = VillageWard.orEmpty(),
        PinCode = PinCode.orEmpty(),
        ApplicantName = ApplicantName.orEmpty(),
        DOB = DOB.orEmpty(),
        Age = Age,
        Gender = Gender.orEmpty(),
        FatherHusbandName = FatherHusbandName.orEmpty(),
        // AadhaarNumber is no longer collected in the UI (field was removed
        // from CustomerProfileScreen / JeevikaStaffFormScreen), but older
        // synced records — like this sample payload — still carry a real
        // value from before that change. Pass it through as-is; it will
        // just come back "" for anything saved after the UI change.
        AadhaarNumber = AadhaarNumber.orEmpty(),
        PANNumber = PANNumber,
        MobileNumber = MobileNumber.orEmpty(),
        AlternateMobileNumber = AlternateMobileNumber,
        EmailId = EmailId.orEmpty(),
        TypeOfProgramId = TypeOfProgramId ?: 0,
        TypeOfRelative = TypeOfRelative ?: 0,
        // Prefer the human-readable text the server resolved (e.g. "Brother")
        // over the raw Other_TypeOfRelative field, which is only populated
        // for the "Other" custom-text case.
        Other_TypeOfRelative = TypeOfRelativeText ?: Other_TypeOfRelative,
        IsSHGMember = IsSHGMember ?: false,
        SHGName = SHGName,
        MemberName = MemberName,
        VOName = VOName,
        CLFName = CLFName,
        IsRegisteredInPMSGY = IsRegisteredInPMSGY ?: false,
        SiteAddress = SiteAddress.orEmpty(),
        Latitude = Latitude.orEmpty(),
        Longitude = Longitude.orEmpty(),
        Location = Location.orEmpty(),
        ProgramBFYId = ProgramBFYId_fk ?: ProgramBFYId_pk ?: 0,
        SysDate = SysDate ?: CreatedOn.orEmpty(),
        IsVersion = IsVersion.orEmpty(),
        CreatedBy = CreatedBy.orEmpty(),

        // ---- Employee / Posting block ----
        nameofEmployee = NameofEmployee,
        employeeOfficeId = EmployeeOfficeId,
        doj = DOJ,
        designation = Designation,
        BlockSPMUBPCU = PostB,
        stateOfPostingId = StateOfPostingId,
        districtOfPostingId = DistrictOfPostingId,
        // BlockOfPostingId only means something when posting level is
        // "Block" — the server sends 0 for SPMU/BPCU rows (see sample
        // record 2), so normalize that back to null to match how the UI
        // treats "not applicable" for this field.
        blockOfPostingId = BlockOfPostingId?.takeIf { it != 0 },
        officialMobileNo = OfficialMobileNo,
        officialEmailId = OfficialEmailId,
        officeAddress = OfficeAddress,
        uuidPostinguuid = null,

        // ---- Physical verification block ----
        // Server sends "Yes"/"No" text: "Yes" -> true, everything else -> false
        IsPhysicalVerificationConducted = IsPhysicalVerificationConductedYes.isYes(),
        IsRoofVerified = IsRoofVerifiedText.isYes(),
        IsElectricityBillVerified = IsElectricityBillVerifiedText.isYes(),
        IsGeoTaggingCompleted = IsGeoTaggingCompletedText.isYes(),
        IsRecommended = IsRecommendedText.isYes(),
        VerificationRemarks = VRemarks,
        VerificationId_pk = VerificationId_pk,
        isExported = 1   // came from the server, already synced,

    )
}

/** Convenience for mapping a full API list response in one call. */
fun List<CustomerProfileResponse>.toCustomerProfileEntities(): List<CustomerProfileEntity> =
    map { it.toCustomerProfileEntity() }