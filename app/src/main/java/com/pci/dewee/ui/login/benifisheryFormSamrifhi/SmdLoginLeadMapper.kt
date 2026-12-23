package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.pci.dewee.ui.login.TblBeneficiary
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.Period
import java.util.Locale

/**
 * Login response ka "LeadSMD" (server par save SMD leads) -> TblBeneficiary.
 * Fields wahi bharte hain jo LeadMapper.toBeneficiary() lead save karte waqt bharta hai,
 * taaki list, View aur Edit (LeadMapper.toAnswers) pehle jaise chalein.
 * Master wale jawab id me hi rehte hain ("1", "1,2"), jaise phone par save lead me.
 */
object SmdLoginLeadMapper {

    /** Server ki caste id -> form ka label (TblBeneficiary me label save hota hai). */
    private val CASTE = mapOf(
        1 to "General", 2 to "Other Backward Classes", 3 to "Scheduled Castes", 4 to "Scheduled Tribes"
    )

    fun toBeneficiaries(list: List<JsonObject>?): List<TblBeneficiary> =
        list.orEmpty().mapNotNull { runCatching { toBeneficiary(it) }.getOrNull() }

    /** uuid na ho to null (aisa record save nahi karte). */
    fun toBeneficiary(o: JsonObject): TblBeneficiary? {
        fun raw(key: String): JsonElement? = o.get(key)?.takeIf { !it.isJsonNull && it.isJsonPrimitive }

        /** Text; khaali / "null" -> null. Naam me aaye extra space / new line ek space. */
        fun s(key: String): String? = raw(key)?.asString?.trim()
            ?.takeIf { it.isNotEmpty() && !it.equals("null", true) }

        fun name(key: String): String? = s(key)?.replace(Regex("\\s+"), " ")
        fun d(key: String): Double? = s(key)?.toDoubleOrNull()
        fun f(key: String): Float? = d(key)?.toFloat()
        fun i(key: String): Int? = d(key)?.toInt()

        /** Number ko text: 6.0 -> "6", 2.5 -> "2.5" */
        fun num(key: String): String? = d(key)?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }

        /** Id / ids text me: 9 -> "9", "1,2" -> "1,2". 0 = nahi chuna. */
        fun id(key: String): String? = s(key)?.let { v -> v.toDoubleOrNull()?.toLong()?.toString() ?: v }
            ?.takeIf { it != "0" }

        val uuid = s("SMDuuid") ?: return null
        val dob = s("DOB")?.take(10)
        val age = dob?.let {
            runCatching { Period.between(LocalDate.parse(it), LocalDate.now()).years.toString() }.getOrNull()
        }.orEmpty()
        val createdOn = appDate(s("SMDCreatedOn") ?: s("CreatedOn"))
        val shg = raw("SHGMember")?.asString.equals("true", true) || s("SHGMember") == "1"

        return TblBeneficiary(
            // ── Section A ──
            uuid = uuid,
            StateId = i("SMDStateId") ?: i("StateId"),
            DistrictId = i("SMDDistrictId") ?: i("DistrictId"),
            BlockId = i("SMDBlockId") ?: i("BlockId"),
            GPId = i("SMDGPId") ?: i("GPId"),
            stateName = name("StateName").orEmpty(),
            districtName = name("DistrictName").orEmpty(),
            blockName = name("BlockName").orEmpty(),
            gpName = name("GPName").orEmpty(),
            Village = s("SMDVillage"),
            Location = s("SMDLocation") ?: s("SiteAddress"),
            Latitude = s("SMDLatitude"),
            Longitude = s("SMDLongitude"),
            Pincode = i("Pincode"),
            NameofEnterpriseOwner = s("NameofEnterpriseOwner"),
            EnterpriseOwner_Gender = s("EnterpriseOwner_Gender"),
            DOB = dob,
            Age = age,
            PrimaryMobileNo = s("PrimaryMobileNo"),
            AlternateMobileNo = s("AlternateMobileNo"),
            NameofGuardian = s("NameofGuardian"),
            EducationalAttainmentId = i("HighestEducationId"),
            YesNoEnterprisePwD = s("YesNoEnterprisePwD"),
            SHGMember = if (shg) 1 else 0,
            NameofSHGMember = s("NameofSHGMember"),
            NameofSHG = s("NameofSHG"),
            YearOfSHG = id("YearOfSHG"),
            VO = s("SMDVO"),
            CLF = s("SMDCLF"),
            NameofEnterprise = s("SMDNameofEnterprise") ?: s("NameofEnterprise"),
            TypeofEnterpriseBusinId = i("TypeofEnterpriseBusinId"),
            EnterpriseCategory = i("EnterpriseCategory"),
            EnterpriseCategoryOther = s("EnterpriseCategoryOther"),
            CategoryBusinessInstallationId = i("CategoryBusinessInstallationId") ?: 0,
            YNGridconnection = s("YNGridconnection"),
            YNDieselGenerator = s("YNDieselGenerator"),
            DGYesAverageDailyHours = s("DGYesAverageDailyHours"),
            DGCapacity = s("DGCapacity"),
            DGAverageExpense = num("DGAverageExpenseMonth"),
            YNMotorAppliances = s("YNMotorAppliances"),
            IfYesTypeofMotor = s("IfYesMachineEquipment"),
            BusinessOperatingHistoryYear = i("BusinessOperatingHistoryYear"),
            BusinessOperatingHistoryTotalYear = f("BusinessOperatingHistoryTotalYear"),
            DailyOperatingDays = i("DailyOperatingDays"),
            DailyOperatingHours = f("DailyOperatingHours"),
            MonthlyBusinessRevenue = f("MonthlyBusinessRevenue"),
            NoofPaidEmployees = i("NoofPaidEmployees"),
            NoofWomenEmployees = i("NoofWomenEmployees"),
            NoofEmployeesRegular = i("NoofEmployeesRegular") ?: i("NoofPaidEmployees"),
            // Server ka path ("~/Uploads/..."), phone ki file nahi: local path khaali
            EnterprisePhotoPath = null,

            // ── bookkeeping: server se aaya, isliye uploaded ──
            Temp_RegCode = s("SMDLeadRegCode") ?: "",
            CreatedBy = s("SMDCreatedBy") ?: s("UserID"),
            CreatedOn = createdOn,
            CaptureDate = createdOn,
            RegisterDate = s("RegisterDate")?.take(10).orEmpty(),
            Version = s("VersionLeadSMD"),
            TypeOfApplication = "SMD",
            ISMobile = "1",
            IsActive = true,
            IsSamePrimayMobileNo = false,
            isExported = 1,
            isExportedImage = 1,                 // SMD me image lead ke saath hi jaati hai
            ReferralId = i("ReferralId") ?: 0,
            SolarInstallationId = 0,
            SpaceAvailableId = 0,
            NatureofSpaceId = 0,
            TypeofRelative = 0,
            OtherSourceEnergyMachineId = "",
            Selection_RegCode = "",
            SiteAddress1st = s("SiteAddress") ?: "",
            SiteAddress2nd = "",
            SynDate = s("SMDSynDate") ?: "",

            // ── Section A (baaki) ──
            UnitsProcessedPerHour = s("UnitsProcessedPerHour"),
            WasteGenerationKg = num("CurrentWasteGenerationKg"),
            SlowSalesMonthsCount = i("SlowSalesMonthsCount"),
            SlowestMonths = s("SlowestMonthsId"),                 // "1,2" = January, February
            SlowMonthSales = d("SlowMonthSales"),
            BestMonthSales = d("BestMonthSales"),

            // ── Section B ──
            PanAadhaarLinked = id("PanAadhaarLinkedYesNotId"),
            EverTakenBusinessLoan = s("EverTakenBusinessLoan"),
            ActiveLoansCount = i("NoOfActiveLoansCount"),
            LoanSource = id("LoanSourceId"),
            LoanPurpose = id("LoanMainPurposeId"),
            OriginalLoanAmount = d("OriginalLoanAmount"),
            LoanApplicationRejected = s("LoanApplicationRejected"),
            PlanToExpand = id("PlanToExpand"),
            ReasonsNotExpand = s("ReasonsNotExpandId"),
            ConsiderExpansionIfSupport = id("CreditExpanedIfSupport"),
            ExpansionType = id("TypeOfExpansionPlannedId"),
            ExpansionDescription = s("ExpansionDescription"),
            EstimatedCapitalRequired = d("EstimatedCapitalRequired"),
            ExpansionFinancePlan = s("ExpansionFinancePlanId"),
            HighestMonthlyInstalment = d("HighestMonthlyInstalment"),
            PreferredLoanDuration = id("PreferredLoanDuration"),
            InstalmentBreakAtStart = id("InstalmentBreakAtStart"),
            LoanSecurityOffer = s("LoanSecurityOfferId"),
            WillingInterestRate = i("WillingInterestRate"),
            PreferredLoanSource = id("PreferredLoanSourceId"),

            // ── Section C ──
            HeardBusinessLoansSchemes = s("HeardBusinessLoansSchemesId"),
            HeardFinancialProducts = s("HeardFinancialProductsId"),
            AwareOfCibilScore = s("AwareOfCibilScore"),
            CibilScore = i("CibilScore"),
            CheckBeforeLoan = s("CheckBeforeLoanId"),
            KnowBreakEven = id("KnowBreakEven"),
            KnowCashFlowPlan = id("KnowCashFlowPlan"),
            KnowStockManage = id("KnowStockManage"),
            KeepTransactionRegister = s("KeepTransactionRegister"),
            RegisterSeenByFieldWorker = id("RegisterSeenByFieldWorker"),
            ShortOfMoneyForStock = id("ShortOfMoneyForStockId"),
            CustomerAcquisitionLast3Months = s("CustomerAcquisitionLast3MonthsId"),
            SeparateBusinessBankAccount = s("SeparateBusinessBankAccount"),
            TransactionMode = id("TransactionModeId"),
            UdyamRegistered = s("UdyamRegistered"),
            WhyNotUdyamRegistered = id("WhyNotUdyamRegisteredId"),
            WantUdyamFuture = id("WantUdyamFuture"),
            FiledITR = id("FiledITRId"),
            WhoDecidesIncomeSpend = id("WhoDecidesIncomeSpendId"),
            VisitedBankOnOwn = s("VisitedBankOnOwn"),

            // ── Lead questions ──
            IsAspirationalDistrict = s("IsAspirationalDistrict") ?: "No",
            Community = id("CommunityId"),
            CasteCategory = i("CasteCategoryId")?.let { CASTE[it] },
            ElectricityUnitsLastMonth = d("EenterpriselastMonthUnit"),
            ElectricityBillLastMonth = d("ElectricityBilllastMonth"),
            MotorCapacityHp = d("IFYesMotorAplHPNumber"),
            MachineDowntimeHoursPerWeek = i("IFYesMotorAplWeeknotworking"),
            MonthlyExpenditure = d("AvgMonthlyExpenditure"),
            HasBankAccount = s("IsBankAccount"),
            IdentityDocuments = s("IdentityPanAadhaarLinkedId"),
            HasOutstandingLoan = s("CurrentlyBusinessOutstandingLoan"),
            LoanOutstandingBalance = d("OutstandingLoanAmount"),
            LoanTenureMonths = i("LoanTenureInMonth"),
            LoanEmiAmount = d("EMIInstalmentAmountInMonth"),
            LoanEmiFrequency = id("EMIFrequencyId"),
            LoanInterestRate = num("LoanInterestRateInYear"),
            EmiMissed = id("EmiMissedId"),
            LoanRejectionReasons = s("ReasonForRejectionId"),
            LoanAmountRequired = d("LoanAmountRequired"),
        ).apply {
            // Server ki lead id (SMDID_pk): Call List / upload ke baad wala hi field
            BeneficiaryId_pk = s("SMDID_pk")?.lowercase()
        }
    }

    /** "2026-12-22T23:18:31" -> "Dec 22, 2026 11:18:31 PM" (lead save wala format). */
    private fun appDate(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val date = runCatching {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).parse(raw.take(19))
        }.getOrNull() ?: return raw
        return SimpleDateFormat("MMM dd, yyyy hh:mm:ss a", Locale.ENGLISH).format(date)
    }
}