package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import java.io.Serializable

// ───────────── Tab 2: Post business expansion ─────────────
@Entity(indices = [Index(value = ["uuid"], unique = true), Index(value = ["beneficiaryUuid"])])
data class TblPostExpansion(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val uuid: String,                    // this record
    val beneficiaryUuid: String,         // Lead record (TblBeneficiary.uuid) it belongs to
    val createdBy: String? = null,
    val createdOn: String? = null,
    var isExported: Int = 0,
    var isExportedImage: Int = 0,
    var ExpansionImagePath: String? = null,
    var ExpansionFinancing: String? = null,   // Qn 1
    var NoLoanReasons: String? = null,   // Qn 2
    var ExpansionActivities: String? = null,   // Qn 3
    var NewMachineSpecified: String? = null,   // Qn 4
    var MachineCost: Float? = null,   // Qn 5
    var LoanSourceInstitution: String? = null,   // Qn 6
    var LoanApplicationHelpers: String? = null,   // Qn 7
    var InstitutionBranchName: String? = null,   // Qn 8
    var LoanProduct: String? = null,   // Qn 9
    var InstitutionChoiceReason: String? = null,   // Qn 10
    var LoanApplicationDate: String? = null,   // Qn 11
    var LoanAmountApplied: Float? = null,   // Qn 12
    var ApplicationStatus: String? = null,   // Qn 13
    var RejectionReasons: String? = null,   // Qn 14
    var LoanSanctionDate: String? = null,   // Qn 15
    var LoanDisbursementDate: String? = null,   // Qn 16
    var LoanAmountDisbursed: Float? = null,   // Qn 17
    var RateOfInterest: Float? = null,   // Qn 18
    var InterestType: String? = null,   // Qn 19
    var LoanTenureMonths: Int? = null,   // Qn 20
    var RepaymentFrequency: String? = null,   // Qn 21
    var EmiAmount: Float? = null,   // Qn 22
    var TotalInstalments: Int? = null,   // Qn 23
    var FirstInstalmentDueDate: String? = null,   // Qn 24
    var CollateralProvided: String? = null,   // Qn 25
    var ProcessingFee: String? = null,   // Qn 26
    var GstChargedOnFees: String? = null,   // Qn 27
    var OtherChargesAmount: Float? = null,   // Qn 28
    var OtherChargesType: String? = null,   // Qn 28.a
    var AprPercent: String? = null,   // Qn 29
    var KnownLoanSchemes: String? = null,   // Qn 30
    var KnownFinancialProducts: String? = null,   // Qn 31
    var UsedFinancialProducts: String? = null,   // Qn 32
    var AwareOfCibil: String? = null,   // Qn 33
    var CibilScore: Int? = null,   // Qn 34
    var LoanChecks: String? = null,   // Qn 35
) : Serializable

// ───────────── Tab 3: After 6 months ─────────────
@Entity(indices = [Index(value = ["uuid"], unique = true), Index(value = ["beneficiaryUuid"])])
data class TblAfterSixMonths(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val uuid: String,                    // this record
    val beneficiaryUuid: String,         // Lead record (TblBeneficiary.uuid) it belongs to
    val createdBy: String? = null,
    val createdOn: String? = null,
    var isExported: Int = 0,
    var isExportedImage: Int = 0,
    var InstalmentsDueSoFar: Int? = null,   // Qn 1
    var InstalmentsPaid: Int? = null,   // Qn 2
    var InstalmentsMissed: Int? = null,   // Qn 3
    var RepaymentVerifiedBy: String? = null,   // Qn 4
    var MissedInstalmentReason: String? = null,   // Qn 5
    var LoanOutstandingAmount: Float? = null,   // Qn 6
    var SubsidyReceived: String? = null,   // Qn 7
    var SubsidySchemeName: String? = null,   // Qn 8
    var SubsidyAmount: Float? = null,   // Qn 9
    var SubsidyCreditedDate: String? = null,   // Qn 10
    var OperatingDaysPerWeek: Int? = null,   // Qn 11
    var OperatingHoursPerDay: Float? = null,   // Qn 12
    var UnitsPerHour: String? = null,   // Qn 13
    var MonthlyRevenue: Float? = null,   // Qn 14
    var MonthlyExpenditure: Float? = null,   // Qn 15
    var SalesComparedTo6MonthsAgo: String? = null,   // Qn 16
    var SlowMonthSales: Float? = null,   // Qn 17
    var BestMonthSales: Float? = null,   // Qn 18
    var PaidWorkers: Int? = null,   // Qn 19
    var WomenWorkers: Int? = null,   // Qn 20
    var MachineDowntimeHoursPerWeek: Int? = null,   // Qn 21
    var GrowthActions: String? = null,   // Qn 22
    var KnowsBreakEven: String? = null,   // Qn 23
    var KnowsCashFlowPlanning: String? = null,   // Qn 24
    var KnowsInventoryManagement: String? = null,   // Qn 25
    var KeepsRegister: String? = null,   // Qn 26
    var RegisterSeen: String? = null,   // Qn 27
    var MoneyShortageLast3Months: String? = null,   // Qn 28
    var CustomerAcquisitionActions: String? = null,   // Qn 29
    var SeparateBusinessAccount: String? = null,   // Qn 30
    var TransactionMode: String? = null,   // Qn 31
    var UdyamStatus: String? = null,   // Qn 32
    var UdyamNotRegisteredReason: String? = null,   // Qn 33
    var ItrFiled: String? = null,   // Qn 34
    var IncomeDecisionMaker: String? = null,   // Qn 35
    var VisitedBankLast6Months: String? = null,   // Qn 36
) : Serializable

@Dao
interface FollowUpDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPostExpansion(r: TblPostExpansion)

    @Query("SELECT * FROM TblPostExpansion WHERE beneficiaryUuid = :beneficiaryUuid ORDER BY id DESC LIMIT 1")
    suspend fun getPostExpansion(beneficiaryUuid: String): TblPostExpansion?

    @Query("SELECT * FROM TblPostExpansion WHERE uuid = :uuid LIMIT 1")
    suspend fun getPostExpansionByUuid(uuid: String): TblPostExpansion?

    @Query("SELECT * FROM TblPostExpansion WHERE isExported = 0")
    suspend fun pendingPostExpansion(): List<TblPostExpansion>

    @Query("UPDATE TblPostExpansion SET isExported = :value WHERE uuid = :uuid")
    suspend fun markPostExpansionExported(uuid: String, value: Int)

    @Query("UPDATE TblPostExpansion SET isExportedImage = :value WHERE uuid = :uuid")
    suspend fun markPostExpansionImageExported(uuid: String, value: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAfterSixMonths(r: TblAfterSixMonths)

    @Query("SELECT * FROM TblAfterSixMonths WHERE beneficiaryUuid = :beneficiaryUuid ORDER BY id DESC LIMIT 1")
    suspend fun getAfterSixMonths(beneficiaryUuid: String): TblAfterSixMonths?

    @Query("SELECT * FROM TblAfterSixMonths WHERE uuid = :uuid LIMIT 1")
    suspend fun getAfterSixMonthsByUuid(uuid: String): TblAfterSixMonths?

    @Query("SELECT * FROM TblAfterSixMonths WHERE isExported = 0")
    suspend fun pendingAfterSixMonths(): List<TblAfterSixMonths>

    @Query("UPDATE TblAfterSixMonths SET isExported = :value WHERE uuid = :uuid")
    suspend fun markAfterSixMonthsExported(uuid: String, value: Int)
}