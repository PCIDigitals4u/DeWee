package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import android.os.Build
import androidx.annotation.RequiresApi
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import com.pci.dewee.ui.refral.GPS_ADDRESS_KEY
import com.pci.dewee.ui.refral.REFERRAL_KEY
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.Period
import java.util.Date
import java.util.Locale

/** Lead answers (Qn id -> value) -> SMDLeadPostJsonData ka JSON. Image aur Version/CreatedBy upload ke time judte hain. */

object LeadMasters {
    /**
     * Qn id (code wala numbering) -> master table key (TblSmdMaster.masterName, yaani login JSON ki mst* key).
     * Jo Qn yahan hai uske options aur ids master se aate hain.
     * Jo yahan nahi hai wo LeadQuestions ke hardcoded options + neeche ke fallback maps se chalta hai.
     *
     * Qn 30 jaan-boojhkar nahi: form me Agricultural/Commercial/Residential hai,
     * mstSMDTypeOfInstallation (On grid/Off grid/...) alag cheez hai.
     */
    val BY_QID: Map<String, String> = mapOf(
        // single
        "15" to "mstSMDEducation",
        "17" to "mst_Caste",
        "16" to "mstSMDCommunity",
        "57" to "mstSMDPanAadhaarStatus",
        "61" to "mstSMDCurrentLoanSource",
        "62" to "mstSMDLoanPurpose",
        "67" to "mstSMDEmiFrequency",
        "69" to "mstSMDEmiPaymentStatus",
        "72" to "mstSMDBusinessExpansion",
        "74" to "mstSMDCreditSupport",
        "75" to "mstSMDPlannedExpense",
        "81" to "mstSMDPreferredLoanTenure",
        "82" to "mstSMDMoratoriumPeriod",
        "85" to "mstSMDPreferredLoanSource",
        "91" to "mstSMDYesNotWare",
        "92" to "mstSMDYesNotWare",
        "93" to "mstSMDYesNotWare",
        "95" to "mstSMDSeen",
        "96" to "mstSMDCashShortfall",
        "99" to "mstSMDTransactionMode",
        "101" to "mstSMDUdyamBarrier",
        "102" to "mstSMDUdyamIntent",
        "103" to "mstSMDTaxReturnStatus",
        "104" to "mstSMDIncomeDecision",
        // multi
        "56" to "mstBothIdentification",
        "71" to "mstSMDRejectionReason",
        "73" to "mstSMDExpansionBarrier",
        "78" to "mstSMDFinanceSource",
        "83" to "mstSMDLoanSecurity",
        "86" to "mstSMDGovtScheme",
        "87" to "mstSMDFinancialProduct",
        "90" to "mstSMDLoanDecisionFactor",
        "97" to "mstSMDCustomerAcquisition"
    )

    /** Login JSON ki key (TblSmdMaster.masterName). */
    const val ASPIRATIONAL_KEY: String = "mstSMDAspirationalDistrict"

    /** Master se aane wale multi-select questions. */
    val MULTI_QIDS: Set<String> = setOf("56", "71", "73", "78", "83", "86", "87", "90", "97")

    // ───── fallback: label -> id (master na mile tab) ─────

    internal fun key(s: String) = s.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")

    private fun m(vararg p: Pair<String, Int>) = p.associate { key(it.first) to it.second }

    /** Labels jinki id 1,2,3... hai */
    private fun seq(vararg labels: String) = labels.mapIndexed { i, l -> key(l) to i + 1 }.toMap()

    private val loanSources = arrayOf(
        "Public sector bank", "Gramin bank", "Cooperative bank", "Private bank", "SHG or CLF", "MFI -NBFC"
    )

    /** mstSMDYesNotWare: Yes = 1, Not aware = 2 */
    private val awareness = m("Yes" to 1, "Not aware" to 2)

    private val single: Map<String, Map<String, Int>> = mapOf(
        "15" to seq(
            "No formal education", "Primary (1-5)", "Upper primary (6-8)", "Secondary (9-10)",
            "Higher secondary (11-12)", "Graduate & above", "Vocational-diploma"
        ),
        "16" to m("Hindu" to 1, "Muslim" to 2, "Other" to 7, "Prefer not to say" to 8),
        // mst_Caste: SC=1, ST=2, OBC=3, General=4, Prefer not to say=5.
        // Lambe naam purane save leads ke liye (wo bhi sahi id par jaate hain).
        "17" to m(
            "SC" to 1, "ST" to 2, "OBC" to 3, "General" to 4, "Prefer not to say" to 5,
            "Scheduled Castes" to 1, "Scheduled Tribes" to 2, "Other Backward Classes" to 3
        ),
        "57" to m("Yes, linked" to 1, "No, not linked" to 2, "Don't know" to 3, "Do not know" to 3),
        "61" to seq(*loanSources, "Moneylender", "Relatives or friends", "Other (please specify)"),
        "62" to m(
            "DRE or solar" to 1, "DRE or Solar/Business expansion" to 1, "Business expansion" to 2,
            "Agriculture" to 3, "House" to 7, "Education" to 8, "Medical" to 9,
            "Personal expenses" to 10, "Debt repayment" to 11, "Other (please specify)" to 12
        ),
        "67" to seq("Monthly", "Quarterly"),
        "69" to m("No" to 5, "Yes, under 30 days" to 6, "Yes, over 30 days" to 7),
        "72" to seq("Yes", "No", "Not sure"),
        "74" to seq("Yes", "No", "Maybe"),
        "75" to m(
            "Raw material or stock" to 1, "Machinery, equipment" to 6, "Solar or DRE" to 7,
            "Renovate or expand shop" to 8, "New premises" to 9, "Vehicle or transport" to 10,
            "Other (please specify)" to 11
        ),
        "81" to m(
            "6 months" to 1, "12 months" to 3, "18 months" to 4, "24 months" to 5, "36 months" to 6,
            "More than 36 months" to 7, "Don't know" to 8
        ),
        "82" to m("Yes, 1 month" to 5, "Yes, 2-3 months" to 6, "No need" to 7, "Don't know" to 8),
        "85" to seq(*loanSources, "Other (please specify)"),
        "91" to awareness,
        "92" to awareness,
        "93" to awareness,
        "95" to seq("Seen", "Not seen"),
        "96" to seq("Never", "Once or twice", "Often"),
        "99" to seq("Mostly cash", "Mostly UPI or bank", "Mixed"),
        "101" to m(
            "Lack of awareness" to 1, "Don't know the process" to 5, "Worried about tax or scrutiny" to 6,
            "No benefit seen" to 7, "Missing documents" to 8, "Other (please specify)" to 9
        ),
        "102" to seq("Yes", "No", "Not sure"),
        "103" to m(
            "Yes, for the last financial year" to 1, "Yes, but not for the last year" to 2,
            "Never filed" to 4, "Don't know" to 5
        ),
        "104" to seq("Myself", "Jointly with family", "Spouse or another family member")
    )

    private val multi: Map<String, Map<String, Int>> = mapOf(
        "50" to seq(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        ),
        "56" to m(
            "PAN" to 1, "PAN Card" to 1, "Aadhaar" to 2, "Aadhaar Card" to 2, "Bank Account" to 3,
            "Voter ID" to 4, "Ration card" to 5, "None" to 6
        ),
        "71" to seq(
            "No collateral", "No credit history", "Bad credit history", "Insufficient income proof",
            "Poor business operations", "Missing documents", "No guarantor", "Not told a reason",
            "Other (please specify)"
        ),
        "73" to m(
            "Access to affordable finance" to 1, "Complex loan paperwork" to 7,
            "Lack of awareness of schemes" to 8, "Mobility constraints to visit bank" to 9,
            "Perceived market risk" to 10, "No Udyam or other registration" to 11,
            "Other (please specify)" to 12
        ),
        "78" to m("Own savings" to 1, "Loan" to 2, "Subsidy or grant" to 3, "Informal borrowing" to 6),
        "83" to m(
            "Nothing" to 1, "SHG group guarantee" to 2, "Gold" to 3, "Family guarantor" to 6,
            "Land or house" to 7, "Business equipment" to 8, "Other (specify)" to 9
        ),
        "86" to m(
            "PMEGP" to 2, "SHG or CLF bank loan" to 6, "Kisan Credit Card" to 7,
            "Bank working-capital loan (CC/OD)" to 8, "MFI or NBFC loan" to 9, "None" to 10,
            "Mudra Loan" to 11
        ),
        "87" to m(
            "Savings account" to 1, "Fixed or recurring deposit" to 2, "Insurance" to 3, "None" to 4,
            "Pension scheme (e.g. APY)" to 5, "Credit card" to 6, "UPI" to 7
        ),
        "90" to m(
            "Interest rate" to 1, "Collateral" to 2, "Repayment capacity" to 5,
            "Total amount to repay incl. charges" to 6, "Loan tenure" to 7,
            "Penalty for late payment" to 8, "None of the above" to 9
        ),
        "97" to seq(
            "Word of mouth", "Signboard or display", "WhatsApp or social media", "Home delivery",
            "Credit to regular customers", "Discounts or offers", "New product to attract customers",
            "Nothing specific"
        )
    )

    private val aspirational = m(
        "BAHRAICH" to 8, "BALRAMPUR" to 10, "CHANDAULI" to 18, "CHITRAKOOT" to 19,
        "FATEHPUR" to 25, "SHRAVASTI" to 64, "SIDDHARTH NAGAR" to 65, "SONBHADRA" to 67
    )

    /** Fallback. Asli id lookup.idsFor()["4"] me master se aati hai. */
    fun aspirationalId(district: String?): Int? = district?.let { aspirational[key(it)] }

    /** Qn id -> master id (fallback). ViewModel me lookup.idsFor ke saath jodte waqt master ko baad me rakho. */
    fun singleIds(a: Answers): Map<String, Int> =
        single.mapNotNull { (qid, table) ->
            a[qid]?.let { table[key(it)] }?.let { qid to it }
        }.toMap()

    fun casteId(label: String?): Int? = label?.let { single["17"]?.get(key(it)) }

    /** Purane form ke lambe naam -> mst_Caste ke naam. */
    private val OLD_CASTE = mapOf(
        "SCHEDULED CASTES" to "SC", "SCHEDULED TRIBES" to "ST", "OTHER BACKWARD CLASSES" to "OBC"
    )

    /** Purane draft / saved lead ka "Scheduled Castes" -> "SC", taaki edit me option chuna hua dikhe. */
    fun withNewCasteLabel(a: Answers): Answers =
        OLD_CASTE[a["17"]?.trim()?.uppercase()]?.let { a + ("17" to it) } ?: a

    /** Answers + "56_ids" -> "1,2" jaisi keys (purani _ids keys hata kar) */
    fun withMultiIds(a: Answers): Answers {
        val ids = multi.mapNotNull { (qid, table) ->
            val labels = a[qid]?.split(MULTI_SEP)?.filter { it.isNotBlank() } ?: return@mapNotNull null
            val found = labels.mapNotNull { table[key(it)] }
            if (labels.isNotEmpty() && found.size == labels.size) multiIdsKey(qid) to found.joinToString(",")
            else null
        }.toMap()
        return a.filterKeys { !it.endsWith("_ids") } + ids
    }
}

object SmdLeadMapper {

    /** JSON me purana naam -> server ke column ka naam (TblBeneficiary ke @SerializedName jaisa). */
    private val SERVER_ID_KEYS = mapOf(
        // Qn 76 khula text hai, uska master nahi: Id me Qn 75 (mstSMDPlannedExpense) ki id, text "ExpansionDescription" me
        "ExpansionType" to "ExpansionDescriptionId",
        "ExpansionFinancePlan" to "ExpansionFinancePlanId",
        "LoanSecurityOffer" to "LoanSecurityOfferId",
        "PreferredLoanSource" to "PreferredLoanSourceId",
        "HeardBusinessLoansSchemes" to "HeardBusinessLoansSchemesId",
        "HeardFinancialProducts" to "HeardFinancialProductsId",
        "CheckBeforeLoan" to "CheckBeforeLoanId",
        "ShortOfMoneyForStock" to "ShortOfMoneyForStockId",
        "CustomerAcquisitionLast3Months" to "CustomerAcquisitionLast3MonthsId",
        "TransactionMode" to "TransactionModeId",
        "WhyNotUdyamRegistered" to "WhyNotUdyamRegisteredId",
        "FiledITR" to "FiledITRId",
        "WhoDecidesIncomeSpend" to "WhoDecidesIncomeSpendId"
    )

    /**
     * Server ke column naam wali keys jodta hai. Upload se pehle bhi chalta hai,
     * taaki pehle se save (pending) leads ki file me bhi ye keys aa jayein.
     */
    fun addServerKeys(o: JsonObject) {
        SERVER_ID_KEYS.forEach { (old, server) -> o.get(old)?.let { o.add(server, it) } }
        if (!o.has("ConsentId")) o.get("uuid")?.let { o.add("ConsentId", it) }   // lead uuid = consent uuid
        if (!o.has("ReferralId")) o.addProperty("ReferralId", 0)
        o.addProperty("TypeOfApplication", "SMD")
        // Pending leads: file me CasteCategoryId null hai, text se id nikaalo
        val casteId = o.get("CasteCategoryId")
        val caste = o.get("CasteCategory")
        if ((casteId == null || casteId.isJsonNull) && caste != null && !caste.isJsonNull) {
            LeadMasters.casteId(caste.asString)?.let { o.addProperty("CasteCategoryId", it) }
        }
        // Qn 29 "Remarks (if enterprise category is Others)". Category Others na ho to null.
        if (!o.has("Remarks")) o.add("Remarks", o.get("EnterpriseCategoryOther") ?: JsonNull.INSTANCE)
        // WillingInterestRate int hai: purani pending file me 12.0 ho to 12
        o.get("WillingInterestRate")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }
            ?.let { o.addProperty("WillingInterestRate", it.asDouble.toInt()) }
        // "Other" ke text wali keys. Purani pending file me key nahi hoti, to null.
        OTHER_TEXT_KEYS.values.forEach { if (!o.has(it)) o.add(it, JsonNull.INSTANCE) }
    }

    /** Qn id -> server field, jisme "Other" option chunne par likha text jaata hai (aapke diye naam). */
    val OTHER_TEXT_KEYS: Map<String, String> = linkedMapOf(
        "61" to "OthersLoanSource",                // Source of this loan
        "62" to "OthersLoanMainPurpose",           // Main purpose of loan
        "71" to "OthersReasonForRejection",        // Reason for rejection (multi)
        "73" to "OthersReasonsNotExpand",          // Reasons for not expanding (multi)
        "75" to "OthersTypeOfExpansionPlanned",    // Type of expansion
        "83" to "OthersLoanSecurityOffer",         // Security for loan (multi)
        "85" to "OthersPreferredLoanSource",       // Preferred loan source
        "101" to "OthersWhyNotUdyamRegistered"     // Why not Udyam
    )

    fun fileName(uuid: String) = "lead_smd_$uuid.json"

    /**
     * a         = answers, multi ids "<qid>_ids" ke saath (LeadMasters.withMultiIds)
     * ids       = Qn id -> master id
     * optionsOf = Qn id -> us waqt ke options (sirf Qn 30 ke fallback ke liye)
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
        fun code(q: String): String? = ids[q]?.toString()      // single -> master id
        fun codes(q: String): String? = a[multiIdsKey(q)]      // multi -> "1,2,3"

        /** "Other" option chuna ho tabhi uska likha text, warna null (option badalne par purana text na jaye). */
        fun otherText(q: String): String? =
            if (s(q)?.split(MULTI_SEP)?.any { it.trim().isOtherOption() } == true)
                a[otherKey(q)]?.trim()?.takeIf { it.isNotEmpty() }
            else null

        val now = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
        val dob = s("12")
        val startYear = i("42")
        val thisYear = LocalDate.now().year
        val aspirationalId = ids["4"]               // mstSMDAspirationalDistrict id
        val interest = if (s("68")?.startsWith("Interest-free") == true) 0.0 else d("68")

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
        put("Location", s(GPS_ADDRESS_KEY) ?: s("8"))

        put("ReferralId", i(REFERRAL_KEY) ?: 0)

        // ── Section A ──
        put("StateId", ids["2"])
        put("DistrictId", ids["3"])
        put("BlockId", ids["5"])
        put("GPId", ids["6"])
        put("IsAspirationalDistrict", if (aspirationalId != null) "Yes" else "No")
        put("AspirationalDistrictId", aspirationalId)
        put("Village", s("7"))
        put("SiteAddress", s("8"))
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
        put("HighestEducationId", ids["15"])
        put("CommunityId", ids["16"])
        put("CasteCategory", s("17"))
        put("CasteCategoryId", ids["17"])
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
        put(
            "CategoryBusinessInstallationId",
            ids["30"] ?: s("30")?.let { optionsOf("30").indexOf(it) }?.takeIf { it >= 0 }?.plus(1)
        )

        put("YNGridconnection", s("31"))
        put("EenterpriselastMonthUnit", d("32"))
        put("ElectricityBilllastMonth", d("33"))
        put("YNDieselGenerator", s("34"))
        put("DGYesAverageDailyHours", s("35"))
        put("DGCapacity", s("36"))
        put("DGAverageExpense", s("37"))
        put("DGAverageExpenseMonth", d("37"))
        put("YNMotorAppliances", s("38"))
        put("IfYesMachineEquipment", s("39"))
        put("IfYesTypeofMotor", s("40")?.let { "$it HP" })
        put("IFYesMotorAplHPNumber", d("40"))
        put("IFYesMotorAplWeeknotworking", i("41"))

        put("BusinessOperatingHistoryYear", startYear)
        put("BusinessOperatingHistoryTotalYear", startYear?.let { thisYear - it })
        put("DailyOperatingDays", i("43"))
        put("DailyOperatingHours", d("44"))
        put("UnitsProcessedPerHour", s("45"))
        put("WasteGenerationKg", s("46"))
        put("CurrentWasteGenerationKg", d("46"))
        put("MonthlyBusinessRevenue", d("47"))
        put("AvgMonthlyExpenditure", d("48"))
        put("SlowSalesMonthsCount", i("49"))
        put("SlowestMonths", codes("50"))
        put("SlowestMonthsId", codes("50"))
        put("SlowMonthSales", d("51"))
        put("BestMonthSales", d("52"))
        put("NoofPaidEmployees", i("53"))
        put("NoofEmployeesRegular", i("53"))
        put("NoofWomenEmployees", i("54"))

        // ── Section B ──
        put("IsBankAccount", s("55"))
        put("IdentityPanAadhaarLinkedId", codes("56"))
        put("PanAadhaarLinked", code("57"))
        put("PanAadhaarLinkedYesNotId", ids["57"])
        put("EverTakenBusinessLoan", s("58"))
        put("CurrentlyBusinessOutstandingLoan", s("59"))
        put("ActiveLoansCount", i("60"))
        put("NoOfActiveLoansCount", i("60"))
        put("LoanSource", code("61"))
        put("LoanSourceId", ids["61"])
        put("LoanPurpose", code("62"))
        put("LoanMainPurposeId", ids["62"])
        put("OriginalLoanAmount", d("63"))
        put("OutstandingLoanAmount", d("64"))
        put("LoanTenureInMonth", i("65"))
        put("EMIInstalmentAmountInMonth", d("66"))
        put("EMIFrequencyId", ids["67"])
        put("LoanInterestRateInYear", interest)
        put("EmiMissedId", ids["69"])
        put("LoanApplicationRejected", s("70"))
        put("ReasonForRejectionId", codes("71"))

        put("PlanToExpand", code("72"))
        put("ReasonsNotExpand", codes("73"))
        put("ReasonsNotExpandId", codes("73"))
        put("ConsiderExpansionIfSupport", code("74"))
        put("CreditExpanedIfSupport", ids["74"])
        put("ExpansionType", code("75"))
        put("TypeOfExpansionPlannedId", ids["75"])
        put("ExpansionDescription", s("76"))
        put("EstimatedCapitalRequired", d("77"))
        put("ExpansionFinancePlan", codes("78"))

        put("LoanAmountRequired", d("79"))
        put("HighestMonthlyInstalment", d("80"))
        put("PreferredLoanDuration", code("81"))
        put("InstalmentBreakAtStart", code("82"))
        put("LoanSecurityOffer", codes("83"))
        put("WillingInterestRate", i("84"))                         // int (8..36), decimal nahi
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
        put("WhyNotUdyamRegistered", code("101"))                 // -> WhyNotUdyamRegisteredId (1,5,6,7,8,9)
        put("WantUdyamFuture", code("102"))
        put("FiledITR", code("103"))
        put("WhoDecidesIncomeSpend", code("104"))
        put("VisitedBankOnOwn", s("105"))

        // ── "Other" option ka likha text (option Other na ho to null) ──
        OTHER_TEXT_KEYS.forEach { (qid, key) -> put(key, otherText(qid)) }

        addServerKeys(o)
        return o.toString()
    }
}