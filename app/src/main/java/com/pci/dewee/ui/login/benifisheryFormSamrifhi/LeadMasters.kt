package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import android.os.Build
import androidx.annotation.RequiresApi
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.Period
import java.util.Date
import java.util.Locale

/** Lead answers (Qn id -> value) -> SMDLeadPostJsonData ka JSON. Image aur Version/CreatedBy upload ke time judte hain. */

object LeadMasters {
    /** Qn id -> master table key (mstSMD*). Khali = sab options LeadQuestions ke hardcoded. */
    val BY_QID: Map<String, String> = emptyMap()

    /** TODO: RepositoryLookupData me jo key isAspirational ke liye use hoti hai, wahi value. */
    const val ASPIRATIONAL_KEY: String = "aspirational"

    /** Master se aane wale multi-select questions. */
    val MULTI_QIDS: Set<String> = setOf("56", "71", "73", "78", "83", "86", "87", "90", "97")
}
object SmdLeadMapper {

    fun fileName(uuid: String) = "lead_smd_$uuid.json"

    /**
     * ids      = lookup.idsFor(answers)  (assumption: key = Qn id, value = master id)
     * optionsOf = Qn id -> us waqt ke options (code = master id, nahi mila to option ka index+1)
     */
    @RequiresApi(Build.VERSION_CODES.O)
    fun build(a: Answers, ids: Map<String, Int>, optionsOf: (String) -> List<String>): String {
        val o = JsonObject()

        fun put(k: String, v: Any?) {
            when (v) {
                null -> o.add(k, JsonNull.INSTANCE)
                is String -> if (v.isBlank()) o.add(k, JsonNull.INSTANCE) else o.addProperty(k, v)
                is Boolean -> o.addProperty(k, v)
                is Number -> o.addProperty(k, v)
                else -> o.addProperty(k, v.toString())
            }
        }
        fun s(q: String) = a[q]?.trim()?.takeIf { it.isNotEmpty() }
        fun d(q: String) = s(q)?.toDoubleOrNull()
        fun i(q: String) = d(q)?.toInt()
        fun bool(q: String) = s(q)?.equals("Yes", ignoreCase = true)

        // single select -> master id, warna option ka index+1 ("1", "2", ...)
        fun code(q: String): String? = s(q)?.let { v ->
            ids[q]?.toString() ?: optionsOf(q).indexOf(v).takeIf { it >= 0 }?.let { (it + 1).toString() }
        }
        // multi select -> "1,2,3"
        fun codes(q: String): String? = s(q)
            ?.split(MULTI_SEP)?.map { it.trim() }?.filter { it.isNotEmpty() }
            ?.mapNotNull { l -> optionsOf(q).indexOf(l).takeIf { it >= 0 }?.plus(1) }
            ?.takeIf { it.isNotEmpty() }?.joinToString(",")

        val now = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
        val dob = s("12")
        val startYear = i("42")
        val thisYear = LocalDate.now().year

        // ── fixed / meta ──
        put("SMDID", 0)
        put("LeadRegCode", null)
        put("BeneficiaryId_fk", null)
        put("BeneficiaryId_pk", "00000000-0000-0000-0000-000000000000")
        put("BeneficiaryId", null)
        put("uuid", a["1"])
        put("IsMobile", true)
        put("IsActive", true)
        put("SynDate", now)
        put("CreatedOn", now)
        put("RegisterDate", now)
        put("CaptureDate", now)
        put("LeadId", 0)
        put("Latitude", a[LAT_KEY])
        put("Longitude", a[LNG_KEY])
        put("Location", s("8"))

        // ── Section A ──
        put("StateId", ids["2"])
        put("DistrictId", ids["3"])
        put("BlockId", ids["5"])
        put("GPId", ids["6"])
        put("Village", s("7"))
        put("SiteAddress1st", s("8"))
        put("Pincode", i("9"))
        put("NameofEnterpriseOwner", s("10"))
        put("EnterpriseOwner_Gender", s("11"))
        put("DOB", dob?.let { "${it}T00:00:00" })
        put("Age", dob?.let { runCatching { Period.between(LocalDate.parse(it), LocalDate.now()).years }.getOrNull() })
        put("PrimaryMobileNo", s("13"))
        put("AlternateMobileNo", s("13.a"))
        put("NameofGuardian", s("14"))
        put("EducationalAttainmentId", ids["15"])
        put("YesNoEnterprisePwD", s("18"))

        put("SHGMember", bool("19"))
        put("NameofSHGMember", s("20"))
        put("NameofSHG", s("21"))
        put("YearOfSHG", i("22"))
        put("VO", s("23"))
        put("CLF", s("24"))

        put("NameofEnterprise", s("25"))
        put("TypeofEnterpriseBusinId", ids["26"])
        put("EnterpriseCategory", ids["27"])
        put("EnterpriseCategoryOther", s("29"))
        put("CategoryBusinessInstallationId", ids["30"] ?: code("30")?.toIntOrNull())

        put("YNGridconnection", s("31"))
        put("YNDieselGenerator", s("34"))
        put("DGYesAverageDailyHours", s("35"))
        put("DGCapacity", s("36"))
        put("DGAverageExpense", s("37"))
        put("YNMotorAppliances", s("38"))
        put("IfYesTypeofMotor", s("40")?.let { "$it HP" })

        put("BusinessOperatingHistoryYear", startYear)
        put("BusinessOperatingHistoryTotalYear", startYear?.let { thisYear - it })
        put("DailyOperatingDays", i("43"))
        put("DailyOperatingHours", d("44"))
        put("UnitsProcessedPerHour", s("45"))
        put("WasteGenerationKg", s("46"))
        put("MonthlyBusinessRevenue", d("47"))
        put("SlowSalesMonthsCount", i("49"))
        put("SlowestMonths", codes("50"))
        put("SlowMonthSales", d("51"))
        put("BestMonthSales", d("52"))
        put("NoofPaidEmployees", i("53"))
        put("NoofWomenEmployees", i("54"))

        // ── Section B ──
        put("PanAadhaarLinked", code("57"))
        put("EverTakenBusinessLoan", s("58"))
        put("ActiveLoansCount", i("60"))
        put("LoanSource", code("61"))
        put("LoanPurpose", code("62"))
        put("OriginalLoanAmount", d("63"))
        put("LoanApplicationRejected", s("70"))

        put("PlanToExpand", code("72"))
        put("ReasonsNotExpand", codes("73"))
        put("ConsiderExpansionIfSupport", code("74"))
        put("ExpansionType", code("75"))
        put("ExpansionDescription", s("76"))
        put("EstimatedCapitalRequired", d("77"))
        put("ExpansionFinancePlan", codes("78"))

        put("HighestMonthlyInstalment", d("80"))
        put("PreferredLoanDuration", code("81"))
        put("InstalmentBreakAtStart", code("82"))
        put("LoanSecurityOffer", codes("83"))
        put("WillingInterestRate", d("84"))
        put("PreferredLoanSource", code("85"))

        // ── Section C ──
        put("HeardBusinessLoansSchemes", codes("86"))
        put("HeardFinancialProducts", codes("87"))
        put("AwareOfCibilScore", s("88"))
        put("CibilScore", i("89"))
        put("CheckBeforeLoan", codes("90"))
        put("KnowBreakEven", code("91"))
        put("KnowCashFlowPlan", code("92"))
        put("KnowStockManage", code("93"))
        put("KeepTransactionRegister", s("94"))
        put("RegisterSeenByFieldWorker", code("95"))
        put("ShortOfMoneyForStock", code("96"))
        put("CustomerAcquisitionLast3Months", codes("97"))
        put("SeparateBusinessBankAccount", s("98"))
        put("TransactionMode", code("99"))
        put("UdyamRegistered", s("100"))
        put("WhyNotUdyamRegistered", code("101"))
        put("WantUdyamFuture", code("102"))
        put("FiledITR", code("103"))
        put("WhoDecidesIncomeSpend", code("104"))
        put("VisitedBankOnOwn", s("105"))

        return o.toString()
    }
}