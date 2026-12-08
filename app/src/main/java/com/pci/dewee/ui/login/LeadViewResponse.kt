package com.pci.dewee.ui.login

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

data class LeadViewResponse(
    val success: Boolean = false,
    val message: String? = null,
    @SerializedName("Data") val data: LeadViewData? = null
)

data class LeadViewData(
    @SerializedName("Beneficiary") val beneficiary: LeadBeneficiary? = null,
    // in teeno ka structure abhi pata nahi, isliye JsonElement; null aaye to skip honge
    @SerializedName("CreditProfile") val creditProfile: JsonElement? = null,
    @SerializedName("EnergyRequirement") val energyRequirement: JsonElement? = null,
    @SerializedName("InstallationCommission") val installationCommission: JsonElement? = null
)

/** GetEnterpiresLeadView ke "Beneficiary" object ke saare fields (sab nullable). */
data class LeadBeneficiary(
    val BeneficiaryId_pk: String? = null,
    val uuid: String? = null,
    val NameofEnterpriseOwner: String? = null,
    val NameofEnterprise: String? = null,
    val NameofSHGMember: String? = null,
    val NameofSHG: String? = null,
    val SHGMember: Boolean? = null,
    val PrimaryMobileNo: String? = null,
    val AlternateMobileNo: String? = null,
    val WhatsAppMobileNo: String? = null,
    val StateId: Int? = null,
    val StateName: String? = null,
    val DistrictId: Int? = null,
    val DistrictName: String? = null,
    val BlockId: Int? = null,
    val BlockName: String? = null,
    val GPId: Int? = null,
    val GPName: String? = null,
    val GPOther: String? = null,
    val Village: String? = null,
    val CLF: String? = null,
    val VO: String? = null,
    val EnterpriseCategory: Int? = null,
    val EnterpriseCategoryName: String? = null,
    val EnterpriseCategoryOther: String? = null,
    val TypeofEnterpriseName: String? = null,
    val TypeofEnterpriseBusinId: Int? = null,
    val EnterpriseBusinId_other: String? = null,
    val YearOfSHG: String? = null,
    val SHGReceivedRFFund: String? = null,
    val RepaymentHappening: String? = null,
    val BankLinkageDone: String? = null,
    val EnterpriseOwner_Gender: String? = null,
    val DOB: String? = null,
    val Age: String? = null,
    val NameofGuardian: String? = null,
    val Guardian_Gender: String? = null,
    val IsSamePrimayMobileNo: Boolean? = null,
    val CategoryBusinessInstallationId: Int? = null,
    val CategoryBusinessInstallationName: String? = null,
    val SpaceAvailableId: Int? = null,
    val SpaceAvailableName: String? = null,
    val SpaceAvailable_Area: String? = null,
    val NatureofSpaceId: Int? = null,
    val NatureofSpaceName: String? = null,
    val NatureofSpace_other: String? = null,
    val YNGridconnection: String? = null,
    val YNDieselGenerator: String? = null,
    val DGYesAverageDailyHours: String? = null,
    val DGCapacity: String? = null,
    val DGAverageExpense: String? = null,
    val YNMotorAppliances: String? = null,
    val IfYesTypeofMotor: String? = null,
    val OtherSourceEnergyMachineId: Int? = null,
    val OtherSourceEnergyMachineName: String? = null,
    val YNGovtSchemessubsidy: String? = null,
    val YesNameofscheme: String? = null,
    val SolarInstallationId: Int? = null,
    val SolarInstallationName: String? = null,
    val YNFinancialSupport: String? = null,
    val YesNoEnterprisePwD: String? = null,
    val MonthlyBusinessRevenue: String? = null,
    val BusinessOperatingHistoryYear: String? = null,
    val BusinessOperatingHistoryTotalYear: String? = null,
    val DailyOperatingDays: String? = null,
    val DailyOperatingHours: String? = null,
    val NoofEmployeesRegular: String? = null,
    val NoofPaidEmployees: String? = null,
    val NoofWomenEmployees: String? = null,
    val EducationalAttainmentId: String? = null,
    val EducationalAttainmentName: String? = null,
    val OtherEducationalAttainment: String? = null,
    val LoadEnterprisekW: String? = null,
    val Remarks: String? = null,
    val ReferralId: Int? = null,
    val SiteAddress1st: String? = null,
    val SiteAddress2nd: String? = null,
    val Pincode: String? = null,
    val Latitude: String? = null,
    val Longitude: String? = null,
    val Location: String? = null,
    val Accuracy: String? = null,
    val RegisterDate: String? = null,
    val IsActive: Boolean? = null,
    val FilePathExtension: String? = null,
    val SolarImageStatus: String? = null,
    val EnterprisePhotoURL: String? = null
)

sealed interface DetailState {
    object Loading : DetailState
    data class Success(
        val rows: List<Pair<String, String>>,
        val photoUrl: String? = null
    ) : DetailState
    data class Error(val message: String) : DetailState
}

/*
 * Apne Retrofit API interface me ye add karo:
 *
 * @GET("APIServiceToken/GetEnterpiresLeadView")
 * fun getEnterpriseLeadView(
 *     @Header("Authorization") auth: String,
 *     @Query("uuid") uuid: String
 * ): Call<LeadViewResponse>
 */