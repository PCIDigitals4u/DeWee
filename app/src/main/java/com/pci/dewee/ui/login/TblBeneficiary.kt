/*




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

*/


package com.pci.dewee.ui.login

import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.Index
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName
import java.io.Serializable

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
    val ConsentUuid: String? = null,

    // ═══════════════ NEW columns (names = server JSON keys) ═══════════════
    // ── bookkeeping / server-side ──
    var SMDID: Int? = null,
    var LeadRegCode: String? = null,
    var BeneficiaryId_fk: String? = null,
    var BeneficiaryId: String? = null,
    var Version: String? = null,
    var UpdatedBy: String? = null,
    var UpdatedOn: String? = null,
    var Accuracy: String? = null,
    var LeadId: Int? = null,
    var TypeOfProgramId: Int? = null,
    var GPOther: String? = null,
    var SiteAddress1stId: Int? = null,
    var SiteAddress2ndId: Int? = null,
    var ReminderAlert: String? = null,
    var FilePathExtension: String? = null,
    var Comment: String? = null,
    var CampSiteVisit: String? = null,

    // ── Section A ──
    var UnitsProcessedPerHour: String? = null,        // Qn 45
    var WasteGenerationKg: String? = null,            // Qn 46
    var SlowSalesMonthsCount: Int? = null,            // Qn 49
    var SlowestMonths: String? = null,                // Qn 50  "1,2,3"
    var SlowMonthSales: Double? = null,               // Qn 51
    var BestMonthSales: Double? = null,               // Qn 52

    // ── Section B ──
    var PanAadhaarLinked: String? = null,             // Qn 57 (master id)
    var EverTakenBusinessLoan: String? = null,        // Qn 58
    var ActiveLoansCount: Int? = null,                // Qn 60
    var LoanSource: String? = null,                   // Qn 61 (master id)
    var LoanPurpose: String? = null,                  // Qn 62 (master id)
    var OriginalLoanAmount: Double? = null,           // Qn 63
    var LoanApplicationRejected: String? = null,      // Qn 70
    var PlanToExpand: String? = null,                 // Qn 72 (master id)
    var ReasonsNotExpand: String? = null,             // Qn 73 (ids csv)
    var ConsiderExpansionIfSupport: String? = null,   // Qn 74 (master id)
    var ExpansionType: String? = null,                // Qn 75 (master id)
    var ExpansionDescription: String? = null,         // Qn 76
    var EstimatedCapitalRequired: Double? = null,     // Qn 77
    var ExpansionFinancePlan: String? = null,         // Qn 78 (ids csv)
    var HighestMonthlyInstalment: Double? = null,     // Qn 80
    var PreferredLoanDuration: String? = null,        // Qn 81 (master id)
    var InstalmentBreakAtStart: String? = null,       // Qn 82 (master id)
    var LoanSecurityOffer: String? = null,            // Qn 83 (ids csv)
    var WillingInterestRate: Double? = null,          // Qn 84
    var PreferredLoanSource: String? = null,          // Qn 85 (master id)

    // ── Section C ──
    var HeardBusinessLoansSchemes: String? = null,    // Qn 86 (ids csv)
    var HeardFinancialProducts: String? = null,       // Qn 87 (ids csv)
    var AwareOfCibilScore: String? = null,            // Qn 88
    var CibilScore: Int? = null,                      // Qn 89
    var CheckBeforeLoan: String? = null,              // Qn 90 (ids csv)
    var KnowBreakEven: String? = null,                // Qn 91 (master id)
    var KnowCashFlowPlan: String? = null,             // Qn 92 (master id)
    var KnowStockManage: String? = null,              // Qn 93 (master id)
    var KeepTransactionRegister: String? = null,      // Qn 94
    var RegisterSeenByFieldWorker: String? = null,    // Qn 95 (master id)
    var ShortOfMoneyForStock: String? = null,         // Qn 96 (master id)
    var CustomerAcquisitionLast3Months: String? = null, // Qn 97 (ids csv)
    var SeparateBusinessBankAccount: String? = null,  // Qn 98
    var TransactionMode: String? = null,              // Qn 99 (master id)
    var UdyamRegistered: String? = null,              // Qn 100
    var WhyNotUdyamRegistered: String? = null,        // Qn 101 (master id)
    var WantUdyamFuture: String? = null,              // Qn 102 (master id)
    var FiledITR: String? = null,                     // Qn 103 (master id)
    var WhoDecidesIncomeSpend: String? = null,        // Qn 104 (master id)
    var VisitedBankOnOwn: String? = null,             // Qn 105

    // ═══════════════ Lead questions that are NOT in the sample JSON ═══════════════
    // Stored locally so no answer is lost. Ask backend for the key names before upload.
    var IsAspirationalDistrict: String? = null,       // Qn 4
    var Community: String? = null,                    // Qn 16 (master id)
    var CasteCategory: String? = null,                // Qn 17
    var ElectricityUnitsLastMonth: Double? = null,    // Qn 32
    var ElectricityBillLastMonth: Double? = null,     // Qn 33
    var MotorCapacityHp: Double? = null,              // Qn 40
    var MachineDowntimeHoursPerWeek: Int? = null,     // Qn 41
    var MonthlyExpenditure: Double? = null,           // Qn 48
    var HasBankAccount: String? = null,               // Qn 55
    var IdentityDocuments: String? = null,            // Qn 56 (ids csv)
    var HasOutstandingLoan: String? = null,           // Qn 59
    var LoanOutstandingBalance: Double? = null,       // Qn 64
    var LoanTenureMonths: Int? = null,                // Qn 65
    var LoanEmiAmount: Double? = null,                // Qn 66
    var LoanEmiFrequency: String? = null,             // Qn 67 (master id)
    var LoanInterestRate: String? = null,             // Qn 68 (number or choice text)
    var EmiMissed: String? = null,                    // Qn 69 (master id)
    var LoanRejectionReasons: String? = null,         // Qn 71 (ids csv)
    var LoanAmountRequired: Double? = null            // Qn 79

) : Serializable {


    @PrimaryKey(autoGenerate = true)
    var marterListidDisfrfesrg: Int = 0
    @Ignore
    var ConsentFormId_fk: Int? = null
}