/*
package com.pci.dewee.ui.beneficiaryMoreInfo.creditProfile

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey


@Entity(tableName = "credit_profile",indices = [Index(value = ["beneficiaryId"], unique = true)])
data class CreditProfileEntity (
    @PrimaryKey
    val uuid: String,
    val purchaseMode: String,
    val purchaseModeOther: String?, //new
    val loanSource: String?,
    val loanSourceOther: String?,
    val activeLoan: String,
    val unpaidAmount: String?,
    val attendMeetings: String,
    val previousSHGLoan: String,
    val loanPurpose: String?,
    val shgActiveLoan: String?,
    val shgLoanSource: String?,
    val needSupport: String,
    val document:String,
    val loanAmount: String,
    val initiationDate: String,
    val disbursementDate: String?,
    val loanOutcome:String,
    val applicationRejectedReason: String?,
    val rejectionReasonOther: String?,
    val emiDuration: String?,
    val emiAmount: String?,

    // Extra fields
    val beneficiaryId: String,
    val isExported: Int,
    val recordDateTime: String,
    val AreYouAMemberofSHG : String?,
    val DidYouTakeAnyLoanForSolarInstallation  : String?,
    val FromWhereDidYouTakeTheLoan   : String?,
    val LoanAmountDisbursed: String?
)*/

package com.pci.dewee.ui.beneficiaryMoreInfo.creditProfile

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey


@Entity(tableName = "credit_profile", indices = [Index(value = ["beneficiaryId"], unique = true)])
data class CreditProfileEntity(
    @PrimaryKey
    val uuid: String,
    val purchaseMode: String,
    val purchaseModeOther: String?, //new
    val loanSource: String?,
    val loanSourceOther: String?,
    val activeLoan: String,
    val unpaidAmount: String?,
    val attendMeetings: String,
    val previousSHGLoan: String,
    val loanPurpose: String?,
    val shgActiveLoan: String?,
    val shgLoanSource: String?,
    val needSupport: String,
    val document: String,
    val loanAmount: String,
    val initiationDate: String,
    val disbursementDate: String?,
    val loanOutcome: String,
    val applicationRejectedReason: String?,
    val rejectionReasonOther: String?,
    val emiDuration: String?,
    val emiAmount: String?,

    // Extra fields
    val beneficiaryId: String,
    val isExported: Int,
    val recordDateTime: String,
    val AreYouAMemberofSHG: String?,
    val DidYouTakeAnyLoanForSolarInstallation: String?,
    val FromWhereDidYouTakeTheLoan: String?,
    val LoanAmountDisbursed: String?,

    // Credit profile (new)
    val estimatedMonthlyIncome: String? = "",
    val loanSanctionAmount: String? = "",
    val loanSanctionDate: String? = "",
    val rateOfInterest: String? = "",
    val TotalCapitalRequirement: String? = ""
)