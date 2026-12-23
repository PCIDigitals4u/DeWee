package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import android.app.Application
import android.net.Uri
import android.os.Environment
import com.pci.dewee.ui.login.TblBeneficiary
import com.pci.dewee.ui.refral.REFERRAL_KEY
import com.pixplicity.easyprefs.library.Prefs
import java.io.File
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.Period
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Key under which the ViewModel puts the master ids of a MULTI question
 * (e.g. "56_ids" -> "1,2,3") before calling repo.saveFinal(payload, ids).
 */
fun multiIdsKey(qid: String) = "${qid}_ids"

/** Lead form answers (key = Qn no.) -> TblBeneficiary row. */
object LeadMapper {

    private val MONTHS = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    private fun Answers.s(id: String): String? = this[id]?.trim()?.takeIf { it.isNotEmpty() }
    private fun Answers.i(id: String): Int? = this[id]?.trim()?.toIntOrNull()
    private fun Answers.f(id: String): Float? = this[id]?.trim()?.toFloatOrNull()
    private fun Answers.d(id: String): Double? = this[id]?.trim()?.toDoubleOrNull()

    /** Single / multi answers as text. "Other (please specify)" becomes "Other: <typed text>". */
    private fun Answers.text(id: String, multi: Boolean = false): String? {
        val raw = s(id) ?: return null
        val parts = if (multi) raw.split(MULTI_SEP) else listOf(raw)
        return parts.filter { it.isNotBlank() }
            .joinToString(", ") { p -> if (p.isOtherOption()) "Other: ${this[otherKey(id)].orEmpty()}" else p }
            .ifEmpty { null }
    }

    /** Single-select master question -> master id as string; falls back to the label if the master was not downloaded. */
    private fun Answers.idStr(id: String, ids: Map<String, Int>): String? =
        ids[id]?.toString() ?: text(id)

    /** Multi-select master question -> "1,2,3"; falls back to labels if the master was not downloaded. */
    private fun Answers.idsCsv(id: String): String? =
        this[multiIdsKey(id)]?.takeIf { it.isNotBlank() } ?: text(id, multi = true)

    fun toAnswers(b: TblBeneficiary, app: Application): Answers {
        val a = LinkedHashMap<String, String>()

        fun num(d: Number?): String? = d?.toDouble()?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }
        fun put(qn: String, v: String?) { if (!v.isNullOrBlank()) a[qn] = v.trim() }
        fun putId(qn: String, v: Any?) {                 // raw id, ViewModel label banayega
            val s = v?.toString()?.trim().orEmpty()
            if (s.isNotEmpty() && s != "0" && s != "null") a[qn] = s
        }
        fun putIdsCsv(qn: String, v: String?) {
            if (v.isNullOrBlank()) return
            val parts = v.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.isNotEmpty()) a[qn] = parts.joinToString(MULTI_SEP)
        }

        a["1"] = b.uuid.orEmpty().trim()
        putId(REFERRAL_KEY, b.ReferralId)

        // ── Section A ──
        put("2", b.stateName)
        put("3", b.districtName)
        put("4", b.IsAspirationalDistrict)
        put("5", b.blockName); put("6", b.gpName)
        put("7", b.Village)
        put("8", b.Location)
        put(LAT_KEY, b.Latitude); put(LNG_KEY, b.Longitude)
        put("9", b.Pincode?.toString())
        put("10", b.NameofEnterpriseOwner)
        put("11", b.EnterpriseOwner_Gender)
        put("12", b.DOB)
        put("13", b.PrimaryMobileNo); put("13.a", b.AlternateMobileNo)
        put("14", b.NameofGuardian)
        putId("15", b.EducationalAttainmentId); put(otherKey("15"), b.OtherEducationalAttainment)
        putId("16", b.Community)
        put("17", b.CasteCategory)
        put("18", b.YesNoEnterprisePwD)
        put("19", if (b.SHGMember == 1) "Yes" else "No")
        put("20", b.NameofSHGMember); put("21", b.NameofSHG); put("22", b.YearOfSHG)
        put("23", b.VO); put("24", b.CLF)
        put("25", b.NameofEnterprise)
        putId("26", b.TypeofEnterpriseBusinId)
        putId("27", b.EnterpriseCategory)
        put("29", b.EnterpriseCategoryOther)
        putId("30", b.CategoryBusinessInstallationId)
        put("31", b.YNGridconnection)
        put("32", num(b.ElectricityUnitsLastMonth)); put("33", num(b.ElectricityBillLastMonth))
        put("34", b.YNDieselGenerator)
        put("35", b.DGYesAverageDailyHours); put("36", b.DGCapacity); put("37", b.DGAverageExpense)
        put("38", b.YNMotorAppliances)
        put("39", b.IfYesTypeofMotor)
        put("40", num(b.MotorCapacityHp))
        put("41", b.MachineDowntimeHoursPerWeek?.toString())
        put("42", b.BusinessOperatingHistoryYear?.toString())
        put("43", b.DailyOperatingDays?.toString())
        put("44", num(b.DailyOperatingHours))
        put("45", b.UnitsProcessedPerHour); put("46", b.WasteGenerationKg)
        put("47", num(b.MonthlyBusinessRevenue))
        put("48", num(b.MonthlyExpenditure))
        put("49", b.SlowSalesMonthsCount?.toString())
        b.SlowestMonths?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull()?.let { m -> MONTHS.getOrNull(m - 1) } }
            ?.takeIf { it.isNotEmpty() }?.let { a["50"] = it.joinToString(MULTI_SEP) }
        put("51", num(b.SlowMonthSales)); put("52", num(b.BestMonthSales))
        put("53", b.NoofPaidEmployees?.toString()); put("54", b.NoofWomenEmployees?.toString())

        // ── Section B ──
        put("55", b.HasBankAccount)
        putIdsCsv("56", b.IdentityDocuments)
        putId("57", b.PanAadhaarLinked)
        put("58", b.EverTakenBusinessLoan)
        put("59", b.HasOutstandingLoan)
        put("60", b.ActiveLoansCount?.toString())
        putId("61", b.LoanSource);
        putId("62", b.LoanPurpose)
        put("63", num(b.OriginalLoanAmount))
        put("64", num(b.LoanOutstandingBalance))
        put("65", b.LoanTenureMonths?.toString());
        put("66", num(b.LoanEmiAmount))
        putId("67", b.LoanEmiFrequency)
        put("68", b.LoanInterestRate)
        putId("69", b.EmiMissed)
        put("70", b.LoanApplicationRejected)
        putIdsCsv("71", b.LoanRejectionReasons)
        putId("72", b.PlanToExpand)
        putIdsCsv("73", b.ReasonsNotExpand)
        putId("74", b.ConsiderExpansionIfSupport)
        putId("75", b.ExpansionType)
        put("76", b.ExpansionDescription)
        put("77", num(b.EstimatedCapitalRequired))
        putIdsCsv("78", b.ExpansionFinancePlan)
        put("79", num(b.LoanAmountRequired)); put("80", num(b.HighestMonthlyInstalment))
        putId("81", b.PreferredLoanDuration); putId("82", b.InstalmentBreakAtStart)
        putIdsCsv("83", b.LoanSecurityOffer)
        put("84", num(b.WillingInterestRate))
        putId("85", b.PreferredLoanSource)

        // ── Section C ──
        putIdsCsv("86", b.HeardBusinessLoansSchemes)
        putIdsCsv("87", b.HeardFinancialProducts)
        put("88", b.AwareOfCibilScore); put("89", b.CibilScore?.toString())
        putIdsCsv("90", b.CheckBeforeLoan)
        putId("91", b.KnowBreakEven); putId("92", b.KnowCashFlowPlan); putId("93", b.KnowStockManage)
        put("94", b.KeepTransactionRegister)
        putId("95", b.RegisterSeenByFieldWorker)
        putId("96", b.ShortOfMoneyForStock)
        putIdsCsv("97", b.CustomerAcquisitionLast3Months)
        put("98", b.SeparateBusinessBankAccount)
        putId("99", b.TransactionMode)
        put("100", b.UdyamRegistered)
        putId("101", b.WhyNotUdyamRegistered);
        putId("102", b.WantUdyamFuture)
        putId("103", b.FiledITR); putId("104", b.WhoDecidesIncomeSpend)
        put("105", b.VisitedBankOnOwn)

        // Photo (Qn 106)
        b.EnterprisePhotoPath?.takeIf { it.isNotBlank() }?.let { name ->
            val dir = app.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
            a["106"] = Uri.fromFile(File(dir, name)).toString()
        }

        a["__fromRoom"] = "1"      // ViewModel ko batata hai ki ids resolve karne hain
        return a
    }

    /** version = app ka versionName (RoomLeadRepository se aata hai). */
    fun toBeneficiary(
        a: Answers, ids: Map<String, Int>, photoFileName: String?, version: String
    ): TblBeneficiary {
        val now = SimpleDateFormat("MMM dd, yyyy hh:mm:ss a", Locale.ENGLISH).format(Date())
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        val dob = a.s("12")
        val age = dob?.let { runCatching { Period.between(LocalDate.parse(it), LocalDate.now()).years.toString() }.getOrNull() }.orEmpty()

        val startYear = a.i("42")
        val totalYears = startYear?.let { (Calendar.getInstance().get(Calendar.YEAR) - it).coerceAtLeast(0).toFloat() }

        // Qn 50 slowest months -> "1,2,3" (month numbers)
        val slowMonths = a.multi("50")
            .mapNotNull { m -> MONTHS.indexOf(m).takeIf { it >= 0 }?.plus(1) }
            .joinToString(",").ifEmpty { null }

        // Qn 84 label like "12" / "12%" -> 12.0
        val willingRate = a.s("84")?.let { Regex("\\d+(\\.\\d+)?").find(it)?.value }?.toInt()

        return TblBeneficiary(
            // ── Section A: fields that already existed ──
            uuid = a["1"],                                   // Qn 1  Participant ID (consent uuid)
            StateId = ids["2"],                              // Qn 2
            DistrictId = ids["3"],                           // Qn 3
            BlockId = ids["5"],                              // Qn 5
            GPId = ids["6"],                                 // Qn 6
            stateName = a.s("2").orEmpty(),
            districtName = a.s("3").orEmpty(),
            blockName = a.s("5").orEmpty(),
            gpName = a.s("6").orEmpty(),
            Village = a.s("7"),                              // Qn 7
            Location = a.s("8"),                             // Qn 8  Address (GPS)
            Latitude = a.s(LAT_KEY),
            Longitude = a.s(LNG_KEY),
            Pincode = a.i("9"),                              // Qn 9
            NameofEnterpriseOwner = a.s("10"),               // Qn 10
            EnterpriseOwner_Gender = a.s("11"),              // Qn 11
            DOB = dob,                                       // Qn 12 (yyyy-MM-dd)
            Age = age,
            PrimaryMobileNo = a.s("13"),                     // Qn 13
            AlternateMobileNo = a.s("13.a"),                 // Qn 13.a
            NameofGuardian = a.s("14"),                      // Qn 14
            EducationalAttainmentId = ids["15"],             // Qn 15 (mstSMDEducation id)
            OtherEducationalAttainment = a[otherKey("15")],
            YesNoEnterprisePwD = a.s("18"),                  // Qn 18
            SHGMember = if (a.isYes("19")) 1 else 0,         // Qn 19
            NameofSHGMember = a.s("20"),                     // Qn 20
            NameofSHG = a.s("21"),                           // Qn 21
            YearOfSHG = a.s("22"),                           // Qn 22
            VO = a.s("23"),                                  // Qn 23
            CLF = a.s("24"),                                 // Qn 24
            NameofEnterprise = a.s("25"),                    // Qn 25
            TypeofEnterpriseBusinId = ids["26"],             // Qn 26
            EnterpriseCategory = ids["27"],                  // Qn 27
            EnterpriseCategoryOther = a.s("29"),             // Qn 29 remarks (category Others)
            CategoryBusinessInstallationId = ids["30"] ?: 0, // Qn 30 (master nahi hai: option position 1/2/3)
            YNGridconnection = a.s("31"),                    // Qn 31
            YNDieselGenerator = a.s("34"),                   // Qn 34
            DGYesAverageDailyHours = a.s("35"),              // Qn 35
            DGCapacity = a.s("36"),                          // Qn 36
            DGAverageExpense = a.s("37"),                    // Qn 37 (monthly in new sheet)
            YNMotorAppliances = a.s("38"),                   // Qn 38
            IfYesTypeofMotor = a.s("39"),                    // Qn 39
            BusinessOperatingHistoryYear = startYear,        // Qn 42
            BusinessOperatingHistoryTotalYear = totalYears,  // derived from Qn 42
            DailyOperatingDays = a.i("43"),                  // Qn 43
            DailyOperatingHours = a.f("44"),                 // Qn 44
            MonthlyBusinessRevenue = a.f("47"),              // Qn 47
            NoofPaidEmployees = a.i("53"),                   // Qn 53
            NoofWomenEmployees = a.i("54"),                  // Qn 54
            NoofEmployeesRegular = a.i("53"),                // Qn 53
            EnterprisePhotoPath = photoFileName,             // Qn 106

            // ── bookkeeping ──
            CreatedBy = Prefs.getString("userId"),
            CreatedOn = now,
            CaptureDate = now,
            RegisterDate = today,
            Version = version,
            TypeOfApplication = "SMD",
            ISMobile = "1",
            IsActive = true,
            IsSamePrimayMobileNo = false,
            isExported = 0,
            isExportedImage = 0,
            ReferralId = a.i(REFERRAL_KEY) ?: 0,
            SolarInstallationId = 0,
            SpaceAvailableId = 0,
            NatureofSpaceId = 0,
            TypeofRelative = 0,
            OtherSourceEnergyMachineId = "",
            Selection_RegCode = "",
            SiteAddress1st = "",
            SiteAddress2nd = "",
            SynDate = "",
            Temp_RegCode = "",

            // ── Section A ──
            UnitsProcessedPerHour = a.s("45"),               // Qn 45 (number or "Not Applicable")
            WasteGenerationKg = a.s("46"),                   // Qn 46
            SlowSalesMonthsCount = a.i("49"),                // Qn 49
            SlowestMonths = slowMonths,                      // Qn 50
            SlowMonthSales = a.d("51"),                      // Qn 51
            BestMonthSales = a.d("52"),                      // Qn 52

            // ── Section B ──
            PanAadhaarLinked = a.idStr("57", ids),
            EverTakenBusinessLoan = a.s("58"),
            ActiveLoansCount = a.i("60"),
            LoanSource = a.idStr("61", ids),
            LoanPurpose = a.idStr("62", ids),
            OriginalLoanAmount = a.d("63"),
            LoanApplicationRejected = a.s("70"),
            PlanToExpand = a.idStr("72", ids),
            ReasonsNotExpand = a.idsCsv("73"),
            ConsiderExpansionIfSupport = a.idStr("74", ids),
            ExpansionType = a.idStr("75", ids),
            ExpansionDescription = a.s("76"),
            EstimatedCapitalRequired = a.d("77"),
            ExpansionFinancePlan = a.idsCsv("78"),
            HighestMonthlyInstalment = a.d("80"),
            PreferredLoanDuration = a.idStr("81", ids),
            InstalmentBreakAtStart = a.idStr("82", ids),
            LoanSecurityOffer = a.idsCsv("83"),
            WillingInterestRate = willingRate,
            PreferredLoanSource = a.idStr("85", ids),

            // ── Section C ──
            HeardBusinessLoansSchemes = a.idsCsv("86"),
            HeardFinancialProducts = a.idsCsv("87"),
            AwareOfCibilScore = a.s("88"),
            CibilScore = a.i("89"),
            CheckBeforeLoan = a.idsCsv("90"),
            KnowBreakEven = a.idStr("91", ids),
            KnowCashFlowPlan = a.idStr("92", ids),
            KnowStockManage = a.idStr("93", ids),
            KeepTransactionRegister = a.s("94"),
            RegisterSeenByFieldWorker = a.idStr("95", ids),
            ShortOfMoneyForStock = a.idStr("96", ids),
            CustomerAcquisitionLast3Months = a.idsCsv("97"),
            SeparateBusinessBankAccount = a.s("98"),
            TransactionMode = a.idStr("99", ids),
            UdyamRegistered = a.s("100"),
            WhyNotUdyamRegistered = a.idStr("101", ids),
            WantUdyamFuture = a.idStr("102", ids),
            FiledITR = a.idStr("103", ids),
            WhoDecidesIncomeSpend = a.idStr("104", ids),
            VisitedBankOnOwn = a.s("105"),

            // ── Lead questions ──
            IsAspirationalDistrict =
                if (ids["4"] != null) "Yes" else "No",   // mstSMDAspirationalDistrict
            Community = a.idStr("16", ids),
            CasteCategory = a.s("17"),
            ElectricityUnitsLastMonth = a.d("32"),
            ElectricityBillLastMonth = a.d("33"),
            MotorCapacityHp = a.d("40"),
            MachineDowntimeHoursPerWeek = a.i("41"),
            MonthlyExpenditure = a.d("48"),
            HasBankAccount = a.s("55"),
            IdentityDocuments = a.idsCsv("56"),
            HasOutstandingLoan = a.s("59"),
            LoanOutstandingBalance = a.d("64"),
            LoanTenureMonths = a.i("65"),
            LoanEmiAmount = a.d("66"),
            LoanEmiFrequency = a.idStr("67", ids),
            LoanInterestRate = a.s("68"),
            EmiMissed = a.idStr("69", ids),
            LoanRejectionReasons = a.idsCsv("71"),
            LoanAmountRequired = a.d("79"),
        )
    }
}