package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import com.pci.dewee.ui.login.TblBeneficiary
import com.pixplicity.easyprefs.library.Prefs
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.Period
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Lead form answers (key = Qn no.) -> TblBeneficiary row. */
object LeadMapper {

    private fun Answers.s(id: String): String? = this[id]?.trim()?.takeIf { it.isNotEmpty() }
    private fun Answers.i(id: String): Int? = this[id]?.trim()?.toIntOrNull()
    private fun Answers.f(id: String): Float? = this[id]?.trim()?.toFloatOrNull()

    /** Single / multi answers as text. "Other (please specify)" becomes "Other: <typed text>". */
    private fun Answers.text(id: String, multi: Boolean = false): String? {
        val raw = s(id) ?: return null
        val parts = if (multi) raw.split(MULTI_SEP) else listOf(raw)
        return parts.filter { it.isNotBlank() }
            .joinToString(", ") { p -> if (p.isOtherOption()) "Other: ${this[otherKey(id)].orEmpty()}" else p }
            .ifEmpty { null }
    }

    fun toBeneficiary(a: Answers, ids: Map<String, Int>, photoFileName: String?): TblBeneficiary {
        val now = SimpleDateFormat("MMM dd, yyyy hh:mm:ss a", Locale.ENGLISH).format(Date())
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        val dob = a.s("12")
        val age = dob?.let { runCatching { Period.between(LocalDate.parse(it), LocalDate.now()).years.toString() }.getOrNull() }.orEmpty()

        val startYear = a.i("42")
        val totalYears = startYear?.let { (Calendar.getInstance().get(Calendar.YEAR) - it).coerceAtLeast(0).toFloat() }

        return TblBeneficiary(
            // ── Section A: fields that already existed ──
            uuid = a["1"],                                   // Qn 1  Participant ID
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
            EducationalAttainmentId = ids["15"],             // Qn 15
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
            NoofEmployeesRegular = null,                     // not asked in Lead form
            EnterprisePhotoPath = photoFileName,             // Qn 106

            // ── bookkeeping (same defaults as the old FormViewModel.buildBeneficiary) ──
            CreatedBy = Prefs.getString("userId"),
            CreatedOn = now,
            CaptureDate = now,
            RegisterDate = today,
            ISMobile = "1",
            IsActive = true,
            IsSamePrimayMobileNo = false,
            isExported = 0,
            isExportedImage = 0,
            ReferralId = 0,
            SolarInstallationId = 0,
            SpaceAvailableId = 0,
            NatureofSpaceId = 0,
            CategoryBusinessInstallationId = 0,
            TypeofRelative = 0,
            OtherSourceEnergyMachineId = "",
            Selection_RegCode = "",
            SiteAddress1st = "",
            SiteAddress2nd = "",
            SynDate = "",
            Temp_RegCode = "",

            // ── NEW columns ──
            /*FormType = "LeadBaseline",
            IsAspirationalDistrict = a.s("4"),
            Community = a.s("16"),
            CasteCategory = a.s("17"),
            BusinessInstallationCategory = a.s("30"),
            ElectricityUnitsLastMonth = a.f("32"),
            ElectricityBillLastMonth = a.f("33"),
            MotorCapacityHp = a.f("40"),
            MachineDowntimeHoursPerWeek = a.i("41"),
            UnitsPerHour = a.s("45"),
            WasteGeneration = a.s("46"),
            MonthlyExpenditure = a.f("48"),
            SlowMonthsCount = a.i("49"),
            SlowMonths = a.text("50", multi = true),
            SlowMonthSales = a.f("51"),
            BestMonthSales = a.f("52"),

            HasBankAccount = a.s("55"),
            IdentityDocuments = a.text("56", multi = true),
            PanAadhaarLinked = a.s("57"),
            EverTakenBusinessLoan = a.s("58"),
            HasOutstandingLoan = a.s("59"),
            ActiveLoanCount = a.i("60"),
            LoanSource = a.text("61"),
            LoanPurpose = a.text("62"),
            LoanOriginalAmount = a.f("63"),
            LoanOutstandingBalance = a.f("64"),
            LoanTenureMonths = a.i("65"),
            LoanEmiAmount = a.f("66"),
            LoanEmiFrequency = a.s("67"),
            LoanInterestRate = a.s("68"),
            EmiMissed = a.s("69"),
            LoanRejectedEver = a.s("70"),
            LoanRejectionReasons = a.text("71", multi = true),
            PlansExpansion = a.s("72"),
            NoExpansionReasons = a.text("73", multi = true),
            ExpandIfCreditAvailable = a.s("74"),
            ExpansionType = a.text("75"),
            ExpansionDescription = a.s("76"),
            ExpansionCapitalRequired = a.f("77"),
            ExpansionFinanceMode = a.text("78", multi = true),
            LoanAmountRequired = a.f("79"),
            MaxComfortableEmi = a.f("80"),
            PreferredLoanTenure = a.s("81"),
            InstalmentHoliday = a.s("82"),
            SecurityOffered = a.text("83", multi = true),
            MaxInterestWilling = a.i("84"),
            PreferredLoanSource = a.text("85"),

            KnownLoanSchemes = a.text("86", multi = true),
            KnownFinancialProducts = a.text("87", multi = true),
            AwareOfCibil = a.s("88"),
            CibilScore = a.i("89"),
            LoanChecks = a.text("90", multi = true),
            KnowsBreakEven = a.s("91"),
            KnowsCashFlowPlanning = a.s("92"),
            KnowsInventoryManagement = a.s("93"),
            KeepsRegister = a.s("94"),
            RegisterSeen = a.s("95"),
            MoneyShortageLast3Months = a.s("96"),
            CustomerAcquisitionActions = a.text("97", multi = true),
            SeparateBusinessAccount = a.s("98"),
            TransactionMode = a.s("99"),
            UdyamRegistered = a.s("100"),
            UdyamNotRegisteredReason = a.text("101"),
            WantsUdyamRegistration = a.s("102"),
            ItrFiled = a.s("103"),
            IncomeDecisionMaker = a.s("104"),
            VisitedBankLast6Months = a.s("105"),*/
        )
    }
}