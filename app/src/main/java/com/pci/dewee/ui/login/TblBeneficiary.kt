package com.pci.dewee.ui.login

import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.Index
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName
import java.io.Serializable

/*
@Entity(indices = [Index(value = ["uuid"], unique = true)])
data class TblBeneficiary(
    val Age: String,
    val AlternateMobileNo: String,
    val BlockId: Int,
    val CLF: String,
    val CaptureDate: String,
    val CategoryBusinessInstallationId: Int,
    val CreatedBy: String,
    val CreatedOn: String,
    val DGCapacity: String,
    val DGYesAverageDailyHours: String,
    val DOB: String,
    val DistrictId: Int,
    val EnterpriseBusinId_other: String,
    val EnterpriseOwner_Gender: String,
    var EnterprisePhotoPath: String,
    val GPId: Int,
    val Guardian_Gender: String,
    var ISMobile: String,
    val IsActive: Boolean,
    val IsSamePrimayMobileNo: Boolean,
    val Latitude: String,
    val Location: String,
    val Longitude: String,
    val NameofEnterprise: String,
    val NameofEnterpriseOwner: String,
    val NameofGuardian: String,
    val NameofSHG: String,
    val NameofSHGMember: String,
    val NatureofSpaceId: Int,
    val NatureofSpace_other: String,
    val OtherSourceEnergyMachineId: String,
    val Pincode: Int,
    val PrimaryMobileNo: String,
    val Selection_RegCode: String,
    val SiteAddress1st: String,
    val SiteAddress2nd: String,
    val SolarInstallationId: Int,
    val SpaceAvailableId: Int,
    val SpaceAvailable_Area: String,
    val StateId: Int,
    val SynDate: String,
    val Temp_RegCode: String,
    val TypeofEnterpriseBusinId: Int,
    val TypeofRelative: Int,
    val VO: String,
    val Village: String,
    val WhatsAppMobileNo: String,
    val YNDieselGenerator: String,
    val YNFinancialSupport: String,
    val YNGovtSchemessubsidy: String,
    val YNGridconnection: String,
    val YNMotorAppliances: String,
    val YearOfSHG: Int,
    val uuid: String,
    var isExported: Int,
    val DGAverageExpense: String,
    val TypeofMotor: String,

    ) : Serializable {
    @PrimaryKey(autoGenerate = true)
    var marterListidDisfrfesrg: Int = 0

}*/


@Entity(indices = [Index(value = ["uuid"], unique = true)])
data class TblBeneficiary(
    val Age: String? = null,
    val AlternateMobileNo: String? = null,
    val BlockId: Int? = null,
    val CLF: String? = null,
    val CaptureDate: String? = null,
    val CategoryBusinessInstallationId: Int? = null,
    val CreatedBy: String? = null,
    val CreatedOn: String? = null,
    val DGCapacity: String? = null,
    val DGYesAverageDailyHours: String? = null,
    val DOB: String? = null,
    val DistrictId: Int? = null,
    val EnterpriseBusinId_other: String? = null,
    val EnterpriseOwner_Gender: String? = null,
    var EnterprisePhotoPath: String? = null,
    val GPId: Int? = null,
    val Guardian_Gender: String? = null,
    var ISMobile: String? = null,
    val IsActive: Boolean? = null,
    val IsSamePrimayMobileNo: Boolean? = null,
    val Latitude: String? = null,
    val Location: String? = null,
    val Longitude: String? = null,
    val NameofEnterprise: String? = null,
    val NameofEnterpriseOwner: String? = null,
    val NameofGuardian: String? = null,
    val NameofSHG: String? = null,
    val NameofSHGMember: String? = null,
    val NatureofSpaceId: Int? = null,
    val NatureofSpace_other: String? = null,
    val OtherSourceEnergyMachineId: String? = null,
    val Pincode: Int? = null,
    val PrimaryMobileNo: String? = null,
    val Selection_RegCode: String? = null,
    val SiteAddress1st: String? = null,
    val SiteAddress2nd: String? = null,
    val SolarInstallationId: Int? = null,
    val SpaceAvailableId: Int? = null,
    val SpaceAvailable_Area: String? = null,
    val StateId: Int? = null,
    val SynDate: String? = null,
    val Temp_RegCode: String? = null,
    val TypeofEnterpriseBusinId: Int? = null,
    val TypeofRelative: Int? = null,
    val VO: String? = null,
    val Village: String? = null,
    val WhatsAppMobileNo: String? = null,
    val YNDieselGenerator: String? = null,
    val YNFinancialSupport: String? = null,
    val YNGovtSchemessubsidy: String? = null,
    val YNGridconnection: String? = null,
    val YNMotorAppliances: String? = null,
    val YearOfSHG: String? = null,
    val uuid: String? = null,
    var isExported: Int? = null,
    val DGAverageExpense: String? = null,
    val IfYesTypeofMotor: String? = null,
    var isExportedImage: Int? = null,
    var ReferralId: Int? = null,
    var SHGMember: Int? = null,
    var IfYesSHGMISCode: String? = null,
    var SHGReceivedRFFund: String? = null,
    var SHGReceivedCIFFund: String? = null,
    var RepaymentHappening: String? = null,
    var BankLinkageDone: String? = null,
    var RegisterDate: String? = null,

    val YesNoEnterprisePwD: String?,                 // Yes / No
    val MonthlyBusinessRevenue: Float?,             // Amount
    val BusinessOperatingHistoryYear: Int?,       // Start Year
    val BusinessOperatingHistoryTotalYear: Float?,  // Total Years
    val DailyOperatingDays: Int?,                 // 0–7
    val DailyOperatingHours: Float?,                // Hours per day
    val NoofEmployeesRegular: Int?,               // Total employees
    val NoofPaidEmployees: Int?,                  // Paid employees
    val NoofWomenEmployees: Int?,
    var EducationalAttainmentId: Int? = null,
    var OtherEducationalAttainment: String? = null,
    var RowNo: Int? = null,
    var IsCRD: Int? = null,
    var IsER: Int? = null,
    var IsIC: Int? = null,
    var IsICImage: Int? = null,
    @SerializedName("StateName") val stateName: String = "",
    @SerializedName("DistrictName") val districtName: String = "",
    @SerializedName("BlockName") val blockName: String = "",
    @SerializedName("GPName") val gpName: String = "",
    var YesNameofscheme: String? = null,
    var EnterpriseCategory : Int? = null,
    var EnterpriseCategoryOther : String? = null,
    var IsAppovedEnterpriseCategoryText: String? = null,
    var IsAppovedEnterpriseCategory: Int? = null,
    var ECApprovedOn: String? = null,
    var ApprovedByName: String? = null,
    var ERApproveddt: String? = null,
    var ECApprovedDate: String? = null,
    var EnterpriseCategoryId: Int? = null,
    var EnterpriseCategoryInEng: String? = null,
    var EnterpriseCategoryOtherData: String? = null,
    var LoadEnterprisekW : String? = null,
    var Remarks: String? = null,
    var EnterpriseImgPath: String? = null,
    var BeneficiaryId_pk: String? = null,
    val ConsentUuid: String? = null


) : Serializable {


    @PrimaryKey(autoGenerate = true)
    var marterListidDisfrfesrg: Int = 0
    @Ignore
    var ConsentFormId_fk: Int? = null
}

