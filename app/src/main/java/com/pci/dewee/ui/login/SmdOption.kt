package com.pci.dewee.ui.login

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import com.google.gson.annotations.SerializedName

/**
 * One row of ANY mstSMD* master that comes in the login response.
 * Every table names its fields differently (CommunityId/CommunityName, EducationId/EducationName ...),
 * so Gson "alternate" names map all of them onto id / name.
 */
data class SmdOption(
    @SerializedName(value = "Id", alternate = ["AspirationalDistrictId", "AcceptableInterestRateId", "AwarenessAnswerId", "BusinessExpansionId", "CashShortfallId", "CashShortfallActionId", "CommunityId", "CreditSupportId", "CurrentLoanSourceId", "CustomerAcquisitionId", "EducationId", "EmiFrequencyId", "EmiPaymentStatusId", "ExpansionBarrierId", "FinanceSourceId", "FinancialProductId", "GovtSchemeId", "IncomeDecisionId", "InterestRateKnownId", "LoanDecisionFactorId", "LoanPurposeId", "LoanSecurityId", "MoratoriumPeriodId", "IdentificationId", "PanAadhaarStatusId", "PlannedExpenseId", "PreferredLoanSourceId", "PreferredLoanTenureId", "RejectionReasonId", "SeenId", "TaxReturnStatusId", "TransactionModeId", "TypeOfInstallationId", "UdyamBarrierId", "UdyamIntentId", "YesNotWareId"])
    val id: Int? = null,
    @SerializedName(value = "Name", alternate = ["AspirationalDistrictName", "AcceptableInterestRateName", "AwarenessAnswerName", "BusinessExpansionName", "CashShortfallName", "CashShortfallActionName", "CommunityName", "CreditSupportName", "CurrentLoanSourceName", "CustomerAcquisitionName", "EducationName", "EmiFrequencyName", "EmiPaymentStatusName", "ExpansionBarrierName", "FinanceSourceName", "FinancialProductName", "GovtSchemeName", "IncomeDecisionName", "InterestRateKnownName", "LoanDecisionFactorName", "LoanPurposeName", "LoanSecurityName", "MoratoriumPeriodName", "IdentificationInEngName", "PanAadhaarStatusName", "PlannedExpenseName", "PreferredLoanSourceName", "PreferredLoanTenureName", "RejectionReasonName", "SeenName", "TaxReturnStatusName", "TransactionModeName", "TypeOfInstallationName", "UdyamBarrierName", "UdyamIntentName", "YesNotWareName"])
    val name: String? = null,
    /** AcceptableInterestRate.RateValue or PreferredLoanTenure.Months */
    @SerializedName(value = "Value", alternate = ["RateValue", "Months"])
    val value: Double? = null
)

/** mstSMDBaselineQuestion: the server's question catalogue (Qn no, text, response type, flow logic, master). */
data class SmdQuestion(
    val BaselineQuestionId: Int? = null,
    val QuestionNo: String? = null,
    val BaselineQuestionName: String? = null,
    val SectionId: Int? = null,
    val ResponseType: String? = null,
    val Purpose: String? = null,
    val ProgramArea: String? = null,
    val FlowLogic: String? = null,
    val MasterTable: String? = null
)

/** mstSMDBaselineSection */
data class SmdSection(
    val BaselineSectionId: Int? = null,
    val SectionCode: String? = null,
    val BaselineSectionName: String? = null
)

/** All SMD masters in ONE Room table: masterName = "mstSMDCommunity", optionId/optionName = the row. */
@Entity(tableName = "TblSmdMaster", indices = [Index(value = ["masterName"])])
data class SmdMasterEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Int = 0,
    val masterName: String,
    val optionId: Int,
    val optionName: String,
    val optionValue: Double? = null
)


object SmdMasters {
    fun flatten(r: LoginResponseModel): List<SmdMasterEntity> {
        val tables: Map<String, List<SmdOption>?> = mapOf(
            "mstSMDAspirationalDistrict" to r.mstSMDAspirationalDistrict,
            "mstSMDAcceptableInterestRate" to r.mstSMDAcceptableInterestRate,
            "mstSMDAwarenessAnswer" to r.mstSMDAwarenessAnswer,
            "mstSMDBusinessExpansion" to r.mstSMDBusinessExpansion,
            "mstSMDCashShortfall" to r.mstSMDCashShortfall,
            "mstSMDCashShortfallAction" to r.mstSMDCashShortfallAction,
            "mstSMDCommunity" to r.mstSMDCommunity,
            "mstSMDCreditSupport" to r.mstSMDCreditSupport,
            "mstSMDCurrentLoanSource" to r.mstSMDCurrentLoanSource,
            "mstSMDCustomerAcquisition" to r.mstSMDCustomerAcquisition,
            "mstSMDEducation" to r.mstSMDEducation,
            "mstSMDEmiFrequency" to r.mstSMDEmiFrequency,
            "mstSMDEmiPaymentStatus" to r.mstSMDEmiPaymentStatus,
            "mstSMDExpansionBarrier" to r.mstSMDExpansionBarrier,
            "mstSMDFinanceSource" to r.mstSMDFinanceSource,
            "mstSMDFinancialProduct" to r.mstSMDFinancialProduct,
            "mstSMDGovtScheme" to r.mstSMDGovtScheme,
            "mstSMDIncomeDecision" to r.mstSMDIncomeDecision,
            "mstSMDInterestRateKnown" to r.mstSMDInterestRateKnown,
            "mstSMDLoanDecisionFactor" to r.mstSMDLoanDecisionFactor,
            "mstSMDLoanPurpose" to r.mstSMDLoanPurpose,
            "mstSMDLoanSecurity" to r.mstSMDLoanSecurity,
            "mstSMDMoratoriumPeriod" to r.mstSMDMoratoriumPeriod,
            "mstBothIdentification" to r.mstBothIdentification,
            "mstSMDPanAadhaarStatus" to r.mstSMDPanAadhaarStatus,
            "mstSMDPlannedExpense" to r.mstSMDPlannedExpense,
            "mstSMDPreferredLoanSource" to r.mstSMDPreferredLoanSource,
            "mstSMDPreferredLoanTenure" to r.mstSMDPreferredLoanTenure,
            "mstSMDRejectionReason" to r.mstSMDRejectionReason,
            "mstSMDSeen" to r.mstSMDSeen,
            "mstSMDTaxReturnStatus" to r.mstSMDTaxReturnStatus,
            "mstSMDTransactionMode" to r.mstSMDTransactionMode,
            "mstSMDTypeOfInstallation" to r.mstSMDTypeOfInstallation,
            "mstSMDUdyamBarrier" to r.mstSMDUdyamBarrier,
            "mstSMDUdyamIntent" to r.mstSMDUdyamIntent,
            "mstSMDYesNotWare" to r.mstSMDYesNotWare,
        )
        return tables.flatMap { (master, rows) ->
            rows.orEmpty().mapNotNull { o ->
                val id = o.id ?: return@mapNotNull null
                val name = o.name ?: return@mapNotNull null
                SmdMasterEntity(masterName = master, optionId = id, optionName = name, optionValue = o.value)
            }
        }
    }
}