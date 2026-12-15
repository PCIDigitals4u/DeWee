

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
    @SerializedName("EnterpriseBusinId_other", alternate = ["EnterpriseBusinId_other_old"])
    val EnterpriseBusinId_other: String? = null,
    val EnterpriseOwner_Gender: String? = null,
    var EnterprisePhotoPath: String? = null,
    val GPId: Int? = null,
    val Guardian_Gender: String? = null,
    @SerializedName("IsMobile", alternate = ["ISMobile"])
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
    @SerializedName("DGAverageExpenseMonth", alternate = ["DGAverageExpense"])
    val DGAverageExpense: String? = null,
    @SerializedName("IfYesMachineEquipment", alternate = ["IfYesTypeofMotor"])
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

    val YesNoEnterprisePwD: String?,
    val MonthlyBusinessRevenue: Float?,
    val BusinessOperatingHistoryYear: Int?,
    val BusinessOperatingHistoryTotalYear: Float?,
    val DailyOperatingDays: Int?,
    val DailyOperatingHours: Float?,
    val NoofEmployeesRegular: Int?,
    val NoofPaidEmployees: Int?,
    val NoofWomenEmployees: Int?,
    @SerializedName("HighestEducationId", alternate = ["EducationalAttainmentId"])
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
    var EnterpriseCategory: Int? = null,
    var EnterpriseCategoryOther: String? = null,
    var IsAppovedEnterpriseCategoryText: String? = null,
    var IsAppovedEnterpriseCategory: Int? = null,
    var ECApprovedOn: String? = null,
    var ApprovedByName: String? = null,
    var ERApproveddt: String? = null,
    var ECApprovedDate: String? = null,
    var EnterpriseCategoryId: Int? = null,
    var EnterpriseCategoryInEng: String? = null,
    var EnterpriseCategoryOtherData: String? = null,
    var LoadEnterprisekW: String? = null,
    var Remarks: String? = null,
    var EnterpriseImgPath: String? = null,
    var BeneficiaryId_pk: String? = null,
    @SerializedName("ConsentId", alternate = ["ConsentUuid"])
    val ConsentUuid: String? = null,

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
    var UnitsProcessedPerHour: String? = null,
    @SerializedName("CurrentWasteGenerationKg", alternate = ["WasteGenerationKg"])
    var WasteGenerationKg: String? = null,
    var SlowSalesMonthsCount: Int? = null,
    @SerializedName("SlowestMonthsId", alternate = ["SlowestMonths"])
    var SlowestMonths: String? = null,
    var SlowMonthSales: Double? = null,
    var BestMonthSales: Double? = null,

    // ── Section B ──
    @SerializedName("PanAadhaarLinkedYesNotId", alternate = ["PanAadhaarLinked"])
    var PanAadhaarLinked: String? = null,
    var EverTakenBusinessLoan: String? = null,
    @SerializedName("NoOfActiveLoansCount", alternate = ["ActiveLoansCount"])
    var ActiveLoansCount: Int? = null,
    @SerializedName("LoanSourceId", alternate = ["LoanSource"])
    var LoanSource: String? = null,
    @SerializedName("LoanMainPurposeId", alternate = ["LoanPurpose"])
    var LoanPurpose: String? = null,
    var OriginalLoanAmount: Double? = null,
    var LoanApplicationRejected: String? = null,
    var PlanToExpand: String? = null,
    @SerializedName("ReasonsNotExpandId", alternate = ["ReasonsNotExpand"])
    var ReasonsNotExpand: String? = null,
    @SerializedName("CreditExpanedIfSupport", alternate = ["ConsiderExpansionIfSupport"])
    var ConsiderExpansionIfSupport: String? = null,
    @SerializedName("TypeOfExpansionPlannedId", alternate = ["ExpansionType"])
    var ExpansionType: String? = null,
    @SerializedName("ExpansionDescriptionId", alternate = ["ExpansionDescription"])
    var ExpansionDescription: String? = null,
    var EstimatedCapitalRequired: Double? = null,
    @SerializedName("ExpansionFinancePlanId", alternate = ["ExpansionFinancePlan"])
    var ExpansionFinancePlan: String? = null,
    var HighestMonthlyInstalment: Double? = null,
    var PreferredLoanDuration: String? = null,
    var InstalmentBreakAtStart: String? = null,
    @SerializedName("LoanSecurityOfferId", alternate = ["LoanSecurityOffer"])
    var LoanSecurityOffer: String? = null,
    var WillingInterestRate: Double? = null,
    @SerializedName("PreferredLoanSourceId", alternate = ["PreferredLoanSource"])
    var PreferredLoanSource: String? = null,

    // ── Section C ──
    @SerializedName("HeardBusinessLoansSchemesId", alternate = ["HeardBusinessLoansSchemes"])
    var HeardBusinessLoansSchemes: String? = null,
    @SerializedName("HeardFinancialProductsId", alternate = ["HeardFinancialProducts"])
    var HeardFinancialProducts: String? = null,
    var AwareOfCibilScore: String? = null,
    var CibilScore: Int? = null,
    @SerializedName("CheckBeforeLoanId", alternate = ["CheckBeforeLoan"])
    var CheckBeforeLoan: String? = null,
    var KnowBreakEven: String? = null,
    var KnowCashFlowPlan: String? = null,
    var KnowStockManage: String? = null,
    var KeepTransactionRegister: String? = null,
    var RegisterSeenByFieldWorker: String? = null,
    @SerializedName("ShortOfMoneyForStockId", alternate = ["ShortOfMoneyForStock"])
    var ShortOfMoneyForStock: String? = null,
    @SerializedName("CustomerAcquisitionLast3MonthsId", alternate = ["CustomerAcquisitionLast3Months"])
    var CustomerAcquisitionLast3Months: String? = null,
    var SeparateBusinessBankAccount: String? = null,
    @SerializedName("TransactionModeId", alternate = ["TransactionMode"])
    var TransactionMode: String? = null,
    var UdyamRegistered: String? = null,
    @SerializedName("WhyNotUdyamRegisteredId", alternate = ["WhyNotUdyamRegistered"])
    var WhyNotUdyamRegistered: String? = null,
    var WantUdyamFuture: String? = null,
    @SerializedName("FiledITRId", alternate = ["FiledITR"])
    var FiledITR: String? = null,
    @SerializedName("WhoDecidesIncomeSpendId", alternate = ["WhoDecidesIncomeSpend"])
    var WhoDecidesIncomeSpend: String? = null,
    var VisitedBankOnOwn: String? = null,

    var IsAspirationalDistrict: String? = null,
    @SerializedName("CommunityId", alternate = ["Community"])
    var Community: String? = null,
    @SerializedName("CasteCategoryId", alternate = ["CasteCategory"])
    var CasteCategory: String? = null,
    @SerializedName("EenterpriselastMonthUnit", alternate = ["ElectricityUnitsLastMonth"])
    var ElectricityUnitsLastMonth: Double? = null,
    @SerializedName("ElectricityBilllastMonth", alternate = ["ElectricityBillLastMonth"])
    var ElectricityBillLastMonth: Double? = null,
    @SerializedName("IFYesMotorAplHPNumber", alternate = ["MotorCapacityHp"])
    var MotorCapacityHp: Double? = null,
    @SerializedName("IFYesMotorAplWeeknotworking", alternate = ["MachineDowntimeHoursPerWeek"])
    var MachineDowntimeHoursPerWeek: Int? = null,
    @SerializedName("AvgMonthlyExpenditure", alternate = ["MonthlyExpenditure"])
    var MonthlyExpenditure: Double? = null,
    @SerializedName("IsBankAccount", alternate = ["HasBankAccount"])
    var HasBankAccount: String? = null,
    @SerializedName("IdentityPanAadhaarLinkedId", alternate = ["IdentityDocuments"])
    var IdentityDocuments: String? = null,
    @SerializedName("CurrentlyBusinessOutstandingLoan", alternate = ["HasOutstandingLoan"])
    var HasOutstandingLoan: String? = null,
    @SerializedName("OutstandingLoanAmount", alternate = ["LoanOutstandingBalance"])
    var LoanOutstandingBalance: Double? = null,
    @SerializedName("LoanTenureInMonth", alternate = ["LoanTenureMonths"])
    var LoanTenureMonths: Int? = null,
    @SerializedName("EMIInstalmentAmountInMonth", alternate = ["LoanEmiAmount"])
    var LoanEmiAmount: Double? = null,
    @SerializedName("EMIFrequencyId", alternate = ["LoanEmiFrequency"])
    var LoanEmiFrequency: String? = null,
    @SerializedName("LoanInterestRateInYear", alternate = ["LoanInterestRate"])
    var LoanInterestRate: String? = null,
    @SerializedName("EmiMissedId", alternate = ["EmiMissed"])
    var EmiMissed: String? = null,
    @SerializedName("ReasonForRejectionId", alternate = ["LoanRejectionReasons"])
    var LoanRejectionReasons: String? = null,
    var LoanAmountRequired: Double? = null,
    var TypeOfApplication: String? = null
) : Serializable {


    @PrimaryKey(autoGenerate = true)
    var marterListidDisfrfesrg: Int = 0
    @Ignore
    var ConsentFormId_fk: Int? = null
}