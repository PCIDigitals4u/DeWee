package com.pci.dewee_bihar.ui.login

import com.pci.dewee_bihar.ui.data.db.CustomerProfileEntity


/**
 * Exact wire shape for POST APIStateBihar/PostCustomer's REQUEST body.
 * Confirmed camelCase from your Postman test (shgName, isRegisteredInPMSGY,
 * siteAddress, latitude, longitude, location all lowercase-first).
 *
 * NOTE: `otherTypeOfRelative` wasn't visible in your screenshot (it scrolled
 * off above line 26) — guessed as camelCase to match the pattern of every
 * other field. If the server rejects it, check that one field's exact key.
 */
data class CustomerProfileApiRequest(
    val customerId: String,
    val applicationDate: String,
    val stateId: Int,
    val districtId: Int,
    val blockId: Int,
    val panchayatId: Int,
    val villageWard: String,
    val pinCode: String,
    val applicantName: String,
    val dob: String,
    val age: Int? = null,
    val gender: String,
    val fatherHusbandName: String,
    val aadhaarNumber: String,
    val panNumber: String?,
    val mobileNumber: String,
    val alternateMobileNumber: String?,
    val emailId: String,
    val typeOfProgramId: Int,
    val typeOfRelative: Int,
    val otherTypeOfRelative: String?, // TODO: confirm exact key, wasn't visible in screenshot
    val isSHGMember: Boolean,
    val shgName: String?,
    val memberName: String?,
    val voName: String?,
    val clfName: String?,
    val isRegisteredInPMSGY: Boolean,
    val siteAddress: String,
    val latitude: String,
    val longitude: String,
    val location: String,
    val programBFYId: Int,
    val uuid: String,
    val sysDate: String,
    val isVersion: String,
    val createdBy: String,

    // ---- Employee / Posting fields (naye, JeevikaProfileEntity se aaye) ----
    val nameofEmployee: String? = null,
    val employeeOfficeId: String? = null,
    val doj: String? = null,
    val designation: String? = null,
    val blockSPMUBPCU: String? = null,
    val stateOfPostingId: Int? = null,
    val districtOfPostingId: Int? = null,
    val blockOfPostingId: Int? = null,
    val officialMobileNo: String? = null,
    val officialEmailId: String? = null,
    val officeAddress: String? = null,
    val uuidPostinguuid: String? = null,

    val isPhysicalVerificationConducted: Boolean? = null,
    val isRoofVerified: Boolean? = null,
    val isElectricityBillVerified: Boolean? = null,
    val isGeoTaggingCompleted: Boolean? = null,
    val isRecommended: Boolean? = null,
    val verificationRemarks: String? = null
)

/**
 * Exact wire shape of the RESPONSE body — confirmed PascalCase from your
 * Postman test: { "Success": true, "Message": "...", "CustomerId": "...",
 * "ProgramBFYId": 0 }. Different casing than the request is unusual but
 * that's genuinely what the server returned, so matching it as-is.
 */
data class CustomerProfileApiResponse(
    val Success: Boolean? = null,
    val Message: String? = null,
    val CustomerId: String? = null,
    val VerificationId_pk: String? = null,
    val ProgramBFYId: Int? = null,

)

/** Maps the locally-saved Room row to the exact (camelCase) API request shape. */
fun CustomerProfileEntity.toApiRequest(): CustomerProfileApiRequest = CustomerProfileApiRequest(
    customerId = CustomerId,
    applicationDate = ApplicationDate,
    stateId = StateId,
    districtId = DistrictId,
    blockId = BlockId,
    panchayatId = PanchayatId,
    villageWard = VillageWard,
    pinCode = PinCode,
    applicantName = ApplicantName,
    dob = DOB,
    age = Age,
    gender = Gender,
    fatherHusbandName = FatherHusbandName,
    aadhaarNumber = AadhaarNumber,
    panNumber = PANNumber,
    mobileNumber = MobileNumber,
    alternateMobileNumber = AlternateMobileNumber,
    emailId = EmailId,
    typeOfProgramId = TypeOfProgramId,
    typeOfRelative = TypeOfRelative,
    otherTypeOfRelative = Other_TypeOfRelative,
    isSHGMember = IsSHGMember,
    shgName = SHGName,
    memberName = MemberName,
    voName = VOName,
    clfName = CLFName,
    isRegisteredInPMSGY = IsRegisteredInPMSGY,
    siteAddress = SiteAddress,
    latitude = Latitude,
    longitude = Longitude,
    location = Location,
    programBFYId = ProgramBFYId,
    uuid = uuid,
    sysDate = SysDate,
    isVersion = IsVersion,
    createdBy = CreatedBy,

    // ---- Employee / Posting fields (naye, JeevikaProfileEntity se aaye) ----
    nameofEmployee = nameofEmployee,
    employeeOfficeId = employeeOfficeId,
    doj = doj,
    designation = designation,
    blockSPMUBPCU = BlockSPMUBPCU,
    stateOfPostingId = stateOfPostingId,
    districtOfPostingId = districtOfPostingId,
    blockOfPostingId = blockOfPostingId,
    officialMobileNo = officialMobileNo,
    officialEmailId = officialEmailId,
    officeAddress = officeAddress,
    uuidPostinguuid = uuidPostinguuid,

    isPhysicalVerificationConducted = IsPhysicalVerificationConducted,
    isRoofVerified = IsRoofVerified,
    isElectricityBillVerified = IsElectricityBillVerified,
    isGeoTaggingCompleted = IsGeoTaggingCompleted,
    isRecommended = IsRecommended,
    verificationRemarks = VerificationRemarks
)