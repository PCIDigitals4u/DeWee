package com.pci.dewee.ui.login

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.content.ContentValues
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.RetrofitClient
import com.pci.dewee.ui.data.repositry.ConsentRepository
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.login.benifisheryFormSamrifhi.SmdLeadMapper
import com.pci.dewee.ui.login.benifisheryFormSamrifhi.SmdUploadResponse
import com.pci.dewee.ui.login.benifisheryFormSamrifhi.TYPE_SMD
import com.pci.dewee.utill.NetworkUtils
import com.pci.dewee.utill.maskMobileNumber
import com.pixplicity.easyprefs.library.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val AUTH_TOKEN =
    "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg=="

// ─────────────────────────────────────────────────────────────
// ViewModel: saara upload / delete logic yahan
// ─────────────────────────────────────────────────────────────
sealed interface BeneficiaryEvent {
    data class ShowToast(val message: String) : BeneficiaryEvent

    /** Image upload fail hui (ya server ne path nahi diya): popup me Retry dikhao. */
    data class ImageUploadFailed(
        val beneficiary: TblBeneficiary,
        val reason: String
    ) : BeneficiaryEvent

    /** Image phone me nahi mili (jaise uninstall ke baad): user se file manager se select karwao. */
    data class ImageMissing(val beneficiary: TblBeneficiary) : BeneficiaryEvent

    object Reload : BeneficiaryEvent        // list dobara load karo
}

data class CardExtras(
    val stateName: String = "",
    val districtName: String = "",
    val blockName: String = "",
    val gpName: String = "",
    val creditUploaded: Boolean = false,
    val energyUploaded: Boolean = false,
    val solarUploaded: Boolean = false,
    val solarImageUploaded: Boolean = false
)

/** AppDao.getLocalUploadStatus() ka result: phone me kaunse form upload ho chuke hain (1/0). */
data class LocalUploadStatus(
    val creditDone: Int = 0,
    val energyDone: Int = 0,
    val solarDone: Int = 0,
    val solarImageDone: Int = 0
)

class TblBeneficiaryViewModel(
    private val app: Application,
    private val repository: Repository,
    private val consentRepository: ConsentRepository
) : AndroidViewModel(app) {

    private val _events = Channel<BeneficiaryEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val _progress = MutableStateFlow<String?>(null)
    val progress: StateFlow<String?> = _progress

    private fun toast(msg: String) {
        _events.trySend(BeneficiaryEvent.ShowToast(msg))
    }

    /** SMD lead hai to upload SMDLeadPostJsonData se hoga, aur edit Lead form me. */
    /** SMD lead hai to upload SMDLeadPostJsonData se hoga. Type login ke time Prefs me save hota hai. */
    private fun isSmd(): Boolean =
        Prefs.getString("TypeOfApplication", "").equals("SMD", ignoreCase = true)

    // State / District / Block / GP naam + Credit/Energy/Solar status
    suspend fun loadExtras(b: TblBeneficiary): CardExtras {
        val state = b.stateName?.takeIf { it.isNotEmpty() }
            ?: repository.getAllStates().firstOrNull()?.StateName.orEmpty()
        val district = b.districtName?.takeIf { it.isNotEmpty() }
            ?: repository.getDistrictsByState().firstOrNull()?.DistrictName.orEmpty()
        val block = b.blockName?.takeIf { it.isNotEmpty() }
            ?: b.BlockId?.let { repository.getBlocksById(it).firstOrNull()?.BlockName }.orEmpty()
        val gp = b.gpName?.takeIf { it.isNotEmpty() }
            ?: b.GPId?.let { repository.getGPsById(it).firstOrNull()?.GPName }.orEmpty()

        return CardExtras(
            stateName = state,
            districtName = district,
            blockName = block,
            gpName = gp,
            creditUploaded = b.IsCRD.isOne(),
            energyUploaded = b.IsER.isOne(),
            solarUploaded = b.IsIC.isOne(),
            solarImageUploaded = b.IsICImage.isOne()
        )
    }

    // ── Profile completion (Credit / Energy / Solar / Solar Image) ──
    // Step done = server ne bataya (IsCRD / IsER / IsIC / IsICImage)
    //          YA phone se form upload ho chuka (credit_profile / energy / installation table).
    // Pehle sirf server flags dekhe jaate the, isliye phone se upload ke baad bhi bar nahi badhta tha.

    /** Card wapas aane (scroll / reload) par pichhla result turant dikhe, 0/4 flash na ho. */
    private val uploadStatusCache = mutableMapOf<String, CardExtras>()

    /** Har ON_RESUME par badhta hai -> cards apna status dobara padhte hain. */
    private val _statusRefresh = MutableStateFlow(0)
    val statusRefresh: StateFlow<Int> = _statusRefresh

    fun refreshUploadStatus() {
        _statusRefresh.value++
    }

    private fun serverFlags(b: TblBeneficiary) = CardExtras(
        creditUploaded = b.IsCRD.isOne(),
        energyUploaded = b.IsER.isOne(),
        solarUploaded = b.IsIC.isOne(),
        solarImageUploaded = b.IsICImage.isOne()
    )

    /** Turant (DB ke bina): cache me ho to wahi, nahi to server flags. */
    fun uploadFlags(b: TblBeneficiary): CardExtras =
        b.uuid?.let { uploadStatusCache[it] } ?: serverFlags(b)

    /** Server flags + phone me upload hue forms. Result cache hota hai. */
    suspend fun loadUploadFlags(b: TblBeneficiary): CardExtras {
        val server = serverFlags(b)
        val uuid = b.uuid?.takeIf { it.isNotBlank() } ?: return server
        val local = try {
            withContext(Dispatchers.IO) { repository.getLocalUploadStatus(uuid) }
        } catch (e: Exception) {
            Log.e("PROFILE_PROGRESS", "local status failed", e)
            null
        }
        val merged = CardExtras(
            creditUploaded = server.creditUploaded || (local?.creditDone ?: 0) == 1,
            energyUploaded = server.energyUploaded || (local?.energyDone ?: 0) == 1,
            solarUploaded = server.solarUploaded || (local?.solarDone ?: 0) == 1,
            solarImageUploaded = server.solarImageUploaded || (local?.solarImageDone ?: 0) == 1
        )
        uploadStatusCache[uuid] = merged
        return merged
    }

    // IsXXX ka type Int?, String? ya Boolean? ho, teeno handle ho jayenge. null/0 = false
    private fun Any?.isOne(): Boolean = when (this) {
        is Int -> this == 1
        is Long -> this == 1L
        is Boolean -> this
        is String -> trim() == "1" || trim().equals("true", ignoreCase = true)
        else -> false
    }

    // ── View Details: server se lead view ────────────────────

    /** GetEnterpiresLeadView API call karke popup ke liye rows banata hai. */
    suspend fun fetchLeadView(uuid: String?): DetailState {
        if (uuid.isNullOrEmpty()) return DetailState.Error("Invalid record")
        if (!NetworkUtils.isNetworkAvailable(app))
            return DetailState.Error("You don't have internet connection")

        // SMD user: APIServiceToken/GetJsonSMDList?uuid=... se details
        if (isSmd()) return fetchSmdLeadView(uuid.trim())

        return try {
            val response = withContext(Dispatchers.IO) {
                RetrofitClient.instance.getEnterpriseLeadView(AUTH_TOKEN, uuid).execute()
            }
            if (!response.isSuccessful)
                return DetailState.Error("Failed to load details (HTTP ${response.code()})")

            val body = response.body()
            val data = body?.data
            val beneficiary = data?.beneficiary
            if (body == null || !body.success || data == null || beneficiary == null)
                return DetailState.Error(body?.message ?: "No data found")

            DetailState.Success(
                rows = leadBeneficiaryRows(beneficiary),
                photoUrl = beneficiary.EnterprisePhotoURL?.trim()?.takeIf { it.isNotEmpty() }
            )
        } catch (e: Exception) {
            Log.e("LEAD_VIEW", "failed", e)
            DetailState.Error("Error: ${e.message}")
        }
    }

    // ── View Details (SMD): GetJsonSMDList ───────────────────

    /**
     * SMD lead ki details. Response ka format fix nahi pata, isliye JSON ko generic padhte hain:
     * "data" (object, ya array ka pehla item) ya root object -> har field ek row.
     */
    private suspend fun fetchSmdLeadView(uuid: String): DetailState {
        return try {
            val response = withContext(Dispatchers.IO) {
                RetrofitClient.instance.getSmdLeadView(AUTH_TOKEN, uuid).execute()
            }
            val text = withContext(Dispatchers.IO) {
                response.body()?.string() ?: response.errorBody()?.string().orEmpty()
            }
            Log.d("SMD_VIEW", "http=${response.code()} length=${text.length}")
            if (!response.isSuccessful)
                return DetailState.Error("Failed to load details (HTTP ${response.code()})")
            if (text.isBlank()) return DetailState.Error("No data found")

            val root = JsonParser.parseString(text)
            val rootObj = if (root.isJsonObject) root.asJsonObject else null

            // success:false -> server ka message dikhao
            val successFlag = rootObj?.entrySet()
                ?.firstOrNull { it.key.equals("success", ignoreCase = true) }
                ?.value?.takeIf { it.isJsonPrimitive }?.asString
            if (successFlag != null && successFlag.equals("false", ignoreCase = true)) {
                val msg = rootObj.entrySet()
                    .firstOrNull { it.key.equals("message", ignoreCase = true) }
                    ?.value?.takeIf { it.isJsonPrimitive }?.asString
                return DetailState.Error(msg ?: "No data found")
            }

            val record = smdRecord(root) ?: return DetailState.Error("No data found")
            // GetJsonSMDList ke fields saaf labels + sections me; kuch na mile to generic fallback
            val rows = smdLeadRows(record).ifEmpty { smdRows(record) }
            if (rows.isEmpty()) return DetailState.Error("No data found")

            DetailState.Success(rows = rows, photoUrl = smdPhotoUrl(record))
        } catch (e: Exception) {
            Log.e("SMD_VIEW", "failed", e)
            DetailState.Error("Error: ${e.message}")
        }
    }

    /** Response me se asli lead record: data / Data / Table / list ka pehla item / root. */
    private fun smdRecord(root: JsonElement): JsonObject? {
        fun firstObj(e: JsonElement?): JsonObject? = when {
            e == null || e.isJsonNull -> null
            e.isJsonObject -> e.asJsonObject
            e.isJsonArray -> e.asJsonArray.firstOrNull { it.isJsonObject }?.asJsonObject
            e.isJsonPrimitive && e.asJsonPrimitive.isString ->            // JSON string ke andar JSON
                runCatching { firstObj(JsonParser.parseString(e.asString)) }.getOrNull()

            else -> null
        }
        if (root.isJsonArray) return firstObj(root)
        val obj = root.takeIf { it.isJsonObject }?.asJsonObject ?: return null
        for (key in listOf(
            "data",
            "Data",
            "Table",
            "table",
            "result",
            "Result",
            "beneficiary",
            "lead"
        )) {
            val inner = obj.entrySet().firstOrNull { it.key.equals(key, ignoreCase = true) }?.value
            val found = firstObj(inner) ?: continue
            // data ke andar bhi "beneficiary"/"lead" ho sakta hai
            val nested = listOf("beneficiary", "lead", "Table").firstNotNullOfOrNull { k ->
                found.entrySet().firstOrNull { it.key.equals(k, ignoreCase = true) }?.value
                    ?.let { firstObj(it) }
            }
            return nested ?: found
        }
        return obj
    }

    /**
     * GetJsonSMDList ke record se popup ki rows, sections me (Id wale fields ki jagah unke Name wale).
     * Section header = (title, "") : UI isse heading ki tarah dikhata hai.
     * Khaali (null) sawal nahi dikhte, aur jis section me kuch na ho uska header bhi nahi.
     */
    private fun smdLeadRows(o: JsonObject): List<Pair<String, String>> {
        fun raw(key: String): String? = o.get(key)
            ?.takeIf { it.isJsonPrimitive }?.asString?.trim()
            ?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }

        fun text(key: String): String? = raw(key)?.let {
            when (it.lowercase()) {
                "true" -> "Yes"
                "false" -> "No"
                else -> it
            }
        }

        fun date(key: String): String? = raw(key)?.let { v ->
            val ms = Regex("-?\\d+").find(v)?.value?.toLongOrNull() ?: return@let null
            SimpleDateFormat("dd-MMM-yyyy", Locale.US).format(Date(ms))
        }

        fun phone(key: String): String? = raw(key)?.let { v ->
            Regex("\\d{10}").find(v)?.value?.let { maskMobileNumber(it) } ?: v
        }

        fun rupees(key: String): String? = raw(key)?.let { "₹ $it" }

        /** "Main (Other)" jaise Type of Enterprise + other text */
        fun withOther(main: String, other: String): String? {
            val m = text(main)
            val x = text(other)
            return when {
                m != null && x != null -> "$m ($x)"
                else -> m ?: x
            }
        }

        val sections = listOf<Pair<String, List<Pair<String, String?>>>>(
            /*"Lead" to listOf(
                "Lead Registration Code" to text("LeadRegCode"),
                "Register Date" to date("RegisterDate"),
                "Status" to text("TypeOfApplication")
            ),*/
            "Owner & Enterprise" to listOf(
                "Name of Enterprise" to text("NameofEnterprise"),
                "Owner Name" to text("NameofEnterpriseOwner"),
                "Owner Gender" to (text("EnterpriseOwner_Gender") ?: text("GenderName")),
                "Date of Birth" to date("DOB"),
                "Guardian Name" to text("NameofGuardian"),
                "Guardian Gender" to text("Guardian_Gender"),
                "Highest Education" to text("HighestEducation"),
                "Community" to text("Community"),
                "Caste Category" to text("CasteCategory"),
                "Primary Mobile" to phone("PrimaryMobileNo"),
                "Alternate Mobile" to phone("AlternateMobileNo")
            ),
            "SHG" to listOf(
                "SHG Member" to text("SHGMember"),
                "SHG Name" to text("NameofSHG"),
                "Year of SHG" to text("YearOfSHG"),
                "SHG MIS Code" to text("IfYesSHGMISCode"),
                "SHG Member Name" to text("NameofSHGMember"),
                "CLF" to text("CLF"),
                "VO" to text("VO")
            ),
            "Address" to listOf(
                "State" to text("StateName"),
                "District" to text("DistrictName"),
                "Aspirational District" to (
                        if (text("IsAspirationalDistrict") == "Yes")
                            text("AspirationalDistrict")?.let { "Yes ($it)" } ?: "Yes"
                        else text("IsAspirationalDistrict")
                        ),
                "Block" to text("BlockName"),
                "GP" to text("GPName"),
                "GP Other" to text("GPOther"),
                "Village" to text("Village"),
                "Pincode" to text("Pincode"),
                "Site Address" to text("SiteAddress"),
                "Location" to text("Location"),
                "Accuracy (m)" to text("Accuracy")
            ),
            "Enterprise" to listOf(
                "Type of Enterprise" to withOther("TypeofEnterprise", "EnterpriseBusinId_other"),
                "Enterprise Category" to withOther(
                    "EnterpriseCategoryName",
                    "EnterpriseCategoryOther"
                ),
                "Category of Business Installation" to text("CategoryBusinessInstallation"),
                "Enterprise owned by PwD" to text("YesNoEnterprisePwD")
            ),
            "Energy" to listOf(
                "Grid Connection" to text("YNGridconnection"),
                "Electricity Units Last Month" to text("EenterpriselastMonthUnit"),
                "Electricity Bill Last Month" to rupees("ElectricityBilllastMonth"),
                "Diesel Generator" to text("YNDieselGenerator"),
                "DG Average Daily Hours" to text("DGYesAverageDailyHours"),
                "DG Capacity" to text("DGCapacity"),
                "DG Average Monthly Expense" to rupees("DGAverageExpenseMonth"),
                "Motor Appliances" to text("YNMotorAppliances"),
                "Machines / Equipment" to text("IfYesMachineEquipment"),
                "Motor HP" to text("IFYesMotorAplHPNumber"),
                "Weeks Motor Not Working" to text("IFYesMotorAplWeeknotworking")
            ),
            "Business" to listOf(
                "Monthly Business Revenue" to rupees("MonthlyBusinessRevenue"),
                "Business Operating Since (Year)" to text("BusinessOperatingHistoryYear"),
                "Business Operating History (Years)" to text("BusinessOperatingHistoryTotalYear"),
                "Operating Days (last 7 days)" to text("DailyOperatingDays"),
                "Operating Hours per Day" to text("DailyOperatingHours"),
                "Employees (Regular)" to text("NoofEmployeesRegular"),
                "Employees (Paid)" to text("NoofPaidEmployees"),
                "Women Employees" to text("NoofWomenEmployees"),
                "Units Processed per Hour" to text("UnitsProcessedPerHour"),
                "Waste Generation (kg)" to text("CurrentWasteGenerationKg"),
                "Average Monthly Expenditure" to rupees("AvgMonthlyExpenditure"),
                "No. of Slow Sales Months" to text("SlowSalesMonthsCount"),
                "Slowest Months" to text("SlowestMonths"),
                "Sales in Slow Month" to rupees("SlowMonthSales"),
                "Sales in Best Month" to rupees("BestMonthSales")
            ),
            "Bank & Loans" to listOf(
                "Bank Account" to text("IsBankAccount"),
                "Separate Business Bank Account" to text("SeparateBusinessBankAccount"),
                "Identity Documents" to text("IdentityDocuments"),
                "PAN-Aadhaar Status" to text("PanAadhaarStatus"),
                "Ever Taken Business Loan" to text("EverTakenBusinessLoan"),
                "Business Loan Outstanding" to text("CurrentlyBusinessOutstandingLoan"),
                "No. of Active Loans" to text("NoOfActiveLoansCount"),
                "Loan Source" to text("LoanSource"),
                "Loan Purpose" to text("LoanPurpose"),
                "Original Loan Amount" to rupees("OriginalLoanAmount"),
                "Outstanding Loan Amount" to rupees("OutstandingLoanAmount"),
                "Loan Tenure (months)" to text("LoanTenureInMonth"),
                "EMI Amount" to rupees("EMIInstalmentAmountInMonth"),
                "EMI Frequency" to text("EMIFrequency"),
                "Interest Rate (% per year)" to text("LoanInterestRateInYear"),
                "EMI Missed" to text("EmiMissed"),
                "Loan Application Rejected" to text("LoanApplicationRejected"),
                "Reasons for Rejection" to text("ReasonsForRejection")
            ),
            "Expansion & Credit Need" to listOf(
                "Plan to Expand" to text("PlanToExpandName"),
                "Reasons for Not Expanding" to text("ReasonsNotExpand"),
                "Would Expand with Credit Support" to text("CreditSupport"),
                "Type of Expansion" to text("TypeOfExpansion"),
                "Planned Expenses" to text("PlannedExpenses"),
                "Estimated Capital Required" to rupees("EstimatedCapitalRequired"),
                "Expansion Finance Plan" to text("ExpansionFinancePlan"),
                "Loan Amount Required" to rupees("LoanAmountRequired"),
                "Highest Affordable Monthly Instalment" to rupees("HighestMonthlyInstalment"),
                "Preferred Loan Duration" to text("PreferredLoanDurationName"),
                "Instalment Break at Start" to text("InstalmentBreak"),
                "Loan Security Offered" to text("LoanSecurity"),
                "Acceptable Interest Rate" to text("WillingInterestRate"),
                "Preferred Loan Source" to text("PreferredLoanSource")
            ),
            "Financial Awareness" to listOf(
                "Heard of Business Loan Schemes" to text("HeardBusinessLoansSchemes"),
                "Heard of Financial Products" to text("HeardFinancialProducts"),
                "Aware of CIBIL Score" to text("AwareOfCibilScore"),
                "CIBIL Score" to text("CibilScore"),
                "Checks Before Taking a Loan" to text("CheckBeforeLoan"),
                "Knows Break-even" to text("KnowBreakEvenName"),
                "Knows Cash Flow Planning" to text("KnowCashFlowPlanName"),
                "Knows Stock Management" to text("KnowStockManageName"),
                "Keeps Transaction Register" to text("KeepTransactionRegister"),
                "Register Seen by Field Worker" to text("RegisterSeenByFieldWorkerName"),
                "Cash Shortfall for Stock" to text("CashShortfall"),
                "Action on Cash Shortfall" to text("CashShortfallAction"),
                "Transaction Mode" to text("TransactionMode"),
                "Who Decides Income Spending" to text("WhoDecidesIncomeSpend"),
                "Visited Bank on Own" to text("VisitedBankOnOwn")
            ),
            "Registration & Tax" to listOf(
                "Udyam Registered" to text("UdyamRegistered"),
                "Why Not Udyam Registered" to text("WhyNotUdyamRegistered"),
                "Want Udyam in Future" to text("UdyamIntent"),
                "Filed ITR" to text("FiledITR")
            ),
            "Other" to listOf(
                "Remarks" to text("Remarks"),
                "Added Through Referral" to (if ((raw("ReferralId")?.toIntOrNull()
                        ?: 0) != 0
                ) "Yes" else null),
                "Created On" to date("CreatedOn"),
                "Last Updated" to date("UpdatedOn")
            )
        )

        val rows = mutableListOf<Pair<String, String>>()
        for ((title, fields) in sections) {
            val filled = fields.mapNotNull { (label, value) -> value?.let { label to it } }
            if (filled.isEmpty()) continue
            rows += title to ""                 // section header
            rows += filled
        }
        return rows
    }

    /** Record ke har field se (label, value). Khaali, id/uuid aur photo base64 wale skip. */
    private fun smdRows(obj: JsonObject, prefix: String = ""): List<Pair<String, String>> {
        val skip = Regex(
            "(?i)^(success|message|statuscode|uuid|.*_pk|.*_fk|.*base64.*|createdby|updatedby|isactive|version|syndate|ismobile)$"
        )
        val rows = mutableListOf<Pair<String, String>>()
        for ((key, value) in obj.entrySet()) {
            if (skip.matches(key) || value == null || value.isJsonNull) continue
            val label = prefix + prettyLabel(key)
            when {
                value.isJsonPrimitive -> {
                    val v = smdValue(key, value.asString) ?: continue
                    rows += label to v
                }

                value.isJsonArray -> {
                    val parts = value.asJsonArray.mapNotNull { item ->
                        when {
                            item.isJsonPrimitive -> item.asString.trim().takeIf { it.isNotEmpty() }
                            item.isJsonObject -> item.asJsonObject.entrySet()
                                .mapNotNull { (_, v) -> v.takeIf { it.isJsonPrimitive }?.asString?.trim() }
                                .filter { it.isNotEmpty() }
                                .joinToString(" - ")
                                .takeIf { it.isNotEmpty() }

                            else -> null
                        }
                    }
                    if (parts.isNotEmpty()) rows += label to parts.joinToString(", ")
                }

                value.isJsonObject && prefix.isEmpty() ->               // ek level tak nested
                    rows += smdRows(value.asJsonObject, "$label: ")
            }
        }
        return rows
    }

    /** Value saaf karo: "/Date(..)/" -> date, mobile -> masked, true/false -> Yes/No. */
    private fun smdValue(key: String, raw: String): String? {
        val v = raw.trim()
        if (v.isEmpty() || v.equals("null", ignoreCase = true)) return null
        if (v.startsWith("/Date(")) {
            val ms = Regex("-?\\d+").find(v)?.value?.toLongOrNull() ?: return null
            return SimpleDateFormat("dd-MMM-yyyy", Locale.US).format(Date(ms))
        }
        if (key.contains("mobile", ignoreCase = true) || key.contains("phone", ignoreCase = true)) {
            val digits = Regex("\\d{10}").find(v)?.value
            return if (digits != null) maskMobileNumber(digits) else v
        }
        if (key.contains("photo", ignoreCase = true) || key.contains(
                "image",
                ignoreCase = true
            )
        ) return null
        return when (v.lowercase()) {
            "true" -> "Yes"
            "false" -> "No"
            else -> v
        }
    }

    /** "NameofEnterpriseOwner" / "Primary_Mobile_No" -> "Nameof Enterprise Owner" / "Primary Mobile No" */
    private fun prettyLabel(key: String): String =
        key.replace('_', ' ')
            .replace(Regex("(?<=[a-z0-9])(?=[A-Z])"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .replaceFirstChar { it.uppercase() }

    /** Photo: http se shuru hone wala URL (EnterprisePhotoURL / ...PhotoPath / ImageURL). */
    private fun smdPhotoUrl(obj: JsonObject): String? = obj.entrySet()
        .filter {
            (it.key.contains("photo", ignoreCase = true) || it.key.contains(
                "image",
                ignoreCase = true
            )) &&
                    !it.key.contains("base64", ignoreCase = true)
        }
        .mapNotNull { it.value.takeIf { v -> v.isJsonPrimitive }?.asString?.trim() }
        .firstOrNull { it.startsWith("http", ignoreCase = true) }

    fun leadBeneficiaryRows(b: LeadBeneficiary): List<Pair<String, String>> {
        fun Any?.s() = this?.toString()?.trim()?.takeIf { it.isNotBlank() } ?: "-"
        fun yesNo(v: Boolean?) = when (v) {
            true -> "Yes"
            false -> "No"
            null -> "-"
        }

        // API kabhi "[7317746696](tel:...)" format me deti hai to number nikaal lo
        fun phone(v: String?): String {
            val digits = Regex("\\d{10}").find(v.orEmpty())?.value
            return if (digits == null) "-" else maskMobileNumber(digits)
        }

        // "/Date(1747333800000)/" -> 16-May-2025
        fun date(v: String?): String {
            val ms = Regex("-?\\d+").find(v.orEmpty())?.value?.toLongOrNull() ?: return "-"
            return SimpleDateFormat("dd-MMM-yyyy", Locale.US).format(Date(ms))
        }

        fun withOther(main: String?, other: String?): String {
            val m = main.s()
            return if (!other.isNullOrBlank()) "$m (${other.trim()})" else m
        }

        return listOf(
            // Owner / enterprise
            "Register Date" to date(b.RegisterDate),
            "Name of Enterprise" to b.NameofEnterprise.s(),
            "Owner Name" to b.NameofEnterpriseOwner.s(),
            "Owner Gender" to b.EnterpriseOwner_Gender.s(),
            "Date of Birth" to date(b.DOB),
            "Age" to b.Age.s(),
            "Guardian Name" to b.NameofGuardian.s(),
            "Guardian Gender" to b.Guardian_Gender.s(),

            // Contact
            "Primary Mobile" to phone(b.PrimaryMobileNo),
            "Alternate Mobile" to phone(b.AlternateMobileNo),
            "WhatsApp Mobile" to phone(b.WhatsAppMobileNo),
            "Primary Mobile Same As Owner's" to yesNo(b.IsSamePrimayMobileNo),

            // SHG
            "SHG Member" to yesNo(b.SHGMember),
            "SHG Name" to b.NameofSHG.s(),
            "SHG Member Name" to b.NameofSHGMember.s(),
            "CLF" to b.CLF.s(),
            "VO" to b.VO.s(),
            "Year of SHG" to b.YearOfSHG.s(),
            "SHG Received RF Fund" to b.SHGReceivedRFFund.s(),
            "Repayment Happening" to b.RepaymentHappening.s(),
            "Bank Linkage Done" to b.BankLinkageDone.s(),

            // Address / location
            "State" to b.StateName.s(),
            "District" to b.DistrictName.s(),
            "Block" to b.BlockName.s(),
            "GP" to b.GPName.s(),
            "GP Other" to b.GPOther.s(),
            "Village" to b.Village.s(),
            "Pincode" to b.Pincode.s(),
            "Site Address 1" to b.SiteAddress1st.s(),
            "Location" to b.Location.s(),
            /* "Latitude" to b.Latitude.s(),
             "Longitude" to b.Longitude.s(),*/
            "Accuracy" to b.Accuracy.s(),

            // Enterprise / site
            "Enterprise Category" to withOther(b.EnterpriseCategoryName, b.EnterpriseCategoryOther),
            "Type of Enterprise" to b.TypeofEnterpriseName.s(),
            "Other Business Type" to b.EnterpriseBusinId_other.s(),
            "Category of Business Installation" to b.CategoryBusinessInstallationName.s(),
            "Space Available" to b.SpaceAvailableName.s(),
            "Space Area" to b.SpaceAvailable_Area.s(),
            "Nature of Space" to withOther(b.NatureofSpaceName, b.NatureofSpace_other),

            // Energy
            "Grid Connection" to b.YNGridconnection.s(),
            "Diesel Generator" to b.YNDieselGenerator.s(),
            "DG Average Daily Hours" to b.DGYesAverageDailyHours.s(),
            "DG Capacity" to b.DGCapacity.s(),
            "DG Average Expense" to b.DGAverageExpense.s(),
            "Motor Appliances" to b.YNMotorAppliances.s(),
            "Type of Motor" to b.IfYesTypeofMotor.s(),
            "Other Energy Source Machine" to b.OtherSourceEnergyMachineName.s(),
            "Govt. Scheme / Subsidy" to b.YNGovtSchemessubsidy.s(),
            "Name of Scheme" to b.YesNameofscheme.s(),
            "Solar Installation Plan" to b.SolarInstallationName.s(),
            "Financial Support" to b.YNFinancialSupport.s(),
            "Enterprise PwD" to b.YesNoEnterprisePwD.s(),
            "Technical Load Assessment(kW)" to b.LoadEnterprisekW.s(),

            // Business
            "Monthly Business Revenue" to b.MonthlyBusinessRevenue.s(),
            "Business Operating Since (Year)" to b.BusinessOperatingHistoryYear.s(),
            "Business Operating History (Years)" to b.BusinessOperatingHistoryTotalYear.s(),
            "Daily Operating Days" to b.DailyOperatingDays.s(),
            "Operating Hours on a normal day of operation" to b.DailyOperatingHours.s(),
            "Employees (Regular)" to b.NoofEmployeesRegular.s(),
            "Employees (Paid)" to b.NoofPaidEmployees.s(),
            "Women Employees" to b.NoofWomenEmployees.s(),
            "Educational Attainment" to withOther(
                b.EducationalAttainmentName,
                b.OtherEducationalAttainment
            ),

            // Other
            "Remarks" to b.Remarks.s(),
            "Active" to yesNo(b.IsActive),
            "Added Through Referral" to if ((b.ReferralId ?: 0) != 0) "Yes" else "No",

            )
    }

    /** Enterprise photo URL se bitmap download karo (chhota karke, memory bachane ke liye). */
    suspend fun loadPhoto(url: String): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 15000
            conn.readTimeout = 15000
            val bytes = conn.inputStream.use { it.readBytes() }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 1080) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        } catch (e: Throwable) {
            Log.e("LEAD_VIEW", "photo load failed", e)
            null
        }
    }

    // ── Consent pehle, beneficiary baad me ───────────────────

    /**
     * Beneficiary upload se pehle consent upload karta hai.
     * Return: ConsentFormId_pk (success). null = rukna hai (toast dikha diya gaya).
     */
    private suspend fun uploadConsentFirst(b: TblBeneficiary): Int? {
        val uuid = b.uuid ?: return null

        val consent = withContext(Dispatchers.IO) {
            if (isSmd()) smdConsentFor(uuid) else consentRepository.getALL()
        }
        if (consent == null) {
            // Purane records (jinka consent liya hi nahi gaya) bina consent upload karne hon
            // to yahan toast hatakar "return 0" kar dein.
            toast("Consent record nahi mila. Pehle consent lena zaroori hai.")
            return null
        }

        // Pehle upload ho chuka aur id save hai -> dobara upload nahi
        val savedId = consent.consentFormId ?: 0
        if (consent.isSynced == 1 && savedId > 0) return savedId
        _progress.value = "Uploading consent, please wait..."
        val formId = consentRepository.uploadConsent(consent)     // Int? (withContext andar hi hai)
        if (formId == null) {
            toast("Consent upload failed. Beneficiary data upload nahi hoga.")
            return null
        }
        return formId
    }

    /** Sirf ISI lead ka consent: uuid same ho, ya SamridhiScreen ne "smd_lead_<consent uuid>" me joda ho. */
    private suspend fun smdConsentFor(leadUuid: String) =
        AppDatabase(app).consentDao()
            .observeByType(Prefs.getString("userId"), TYPE_SMD)
            .first()
            .firstOrNull {
                it.uuid.equals(leadUuid.trim(), ignoreCase = true) ||
                        Prefs.getString("smd_lead_${it.uuid}", "")
                            .equals(leadUuid.trim(), ignoreCase = true)
            }

    fun uploadData(b: TblBeneficiary) {
        if (b.isExported == 1) {
            toast("Data already uploaded!")
            return
        }
        if (!NetworkUtils.isNetworkAvailable(app)) {
            toast("You don't have internet connection")
            return
        }
        // SMD lead: alag API (SMDLeadPostJsonData). Wahan bhi pehle consent, phir lead data
        if (isSmd()) {
            uploadSmdLead(b)
            return
        }
        viewModelScope.launch {
            _progress.value = "Uploading data, please wait..."
            try {
                // ---- STEP 1: pehle consent upload, ConsentFormId_pk lo ----
                val consentFormId = uploadConsentFirst(b) ?: return@launch

                // ---- STEP 2: beneficiary me consent id jodkar upload ----
                _progress.value = "Uploading data, please wait..."
                b.ConsentFormId_fk = consentFormId

                val jsonData = Gson().toJson(
                    UploadResponse(tbl_Beneficiary = arrayListOf(b))
                )
                saveTextLocally(jsonData, "beneficiary_data_${b.PrimaryMobileNo}.json")

                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.uploadBeneficiaryDataNew(
                        AUTH_TOKEN,
                        Prefs.getString("username"),
                        Prefs.getString("password"),
                        versionName(),
                        jsonData
                    ).execute()
                }

                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        val table = Gson().fromJson(body.message, TableResponse::class.java)
                        if (table.table.isNotEmpty() && table.table[0].retValue == "Success") {
                            withContext(Dispatchers.IO) {
                                repository.updateIsExported(b.uuid!!, 1)
                            }
                            toast("Data uploaded successfully!")
                            _events.send(BeneficiaryEvent.Reload)
                        } else {
                            toast(table.table.firstOrNull()?.retValue ?: "Data upload failed!")
                        }
                    } else {
                        toast("Empty response from server")
                    }
                } else {
                    toast("Failed to upload data")
                }
            } catch (e: Exception) {
                toast("Error: ${e.message}")
            } finally {
                _progress.value = null
            }
        }
    }

    /**
     * SMD lead upload: Final Submit par bani lead_smd_<uuid>.json + image (base64) ek hi JSON me
     * APIServiceToken/SMDLeadPostJsonData par jaati hai. Success par data aur image dono exported=1.
     */

    /*fun uploadSmdLead(b: TblBeneficiary) {
        if (_progress.value != null) return                 // double tap guard
        val uuid = b.uuid?.trim() ?: return
        _progress.value = "Please wait..."
        viewModelScope.launch {
            try {
                // ── 1) Pehle local check, abhi server par kuch nahi jaata ──
                val file = File(app.filesDir, SmdLeadMapper.fileName(uuid))
                if (!file.exists()) {
                    toast("Lead data not found. Open Edit and submit the lead again.")
                    return@launch
                }
                val img = withContext(Dispatchers.IO) { PersistentImageStore.getFile(app, photoName(b)) }
                if (img == null) {
                    _events.send(BeneficiaryEvent.ImageMissing(b))
                    return@launch
                }
                val b64 = withContext(Dispatchers.IO) { ImageUtils.fileToBase64(img.absolutePath) }
                if (b64.isEmpty()) {
                    toast("Failed to encode image!")
                    return@launch
                }

                // ── 2) Consent ──
                // null = consent nahi gaya (toast andar hi dikh chuka) -> lead data NAHI jaayega
                val consentFormId = uploadConsentFirst(b) ?: return@launch

                // ── 3) Lead data ──
                _progress.value = "Uploading data, please wait..."
                val obj = withContext(Dispatchers.IO) {
                    JsonParser.parseString(file.readText()).asJsonObject
                }
                obj.addProperty(
                    "EnterprisePhotobase64",
                    if (b64.startsWith("data:")) b64 else "data:image/jpeg;base64,$b64"
                )
                // ...Id wali keys + ReferralId, ConsentId, Remarks, TypeOfApplication
                SmdLeadMapper.addServerKeys(obj)
                // ConsentId = consent upload se mila ConsentFormId_pk.
                // addServerKeys ke BAAD set karna zaroori hai, warna wo apni (null/purani) value daal deta hai.
                obj.addProperty("ConsentId", consentFormId)
                obj.addProperty("ConsentFormId_fk", consentFormId)
                obj.addProperty("Version", versionName())
                obj.addProperty("CreatedBy", Prefs.getString("userId", ""))

                logFullJson(obj)                             // sirf debug build me

                val body = obj.toString().toRequestBody("application/json".toMediaType())
                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.postSmdLead(AUTH_TOKEN, body).execute()
                }
                val text = withContext(Dispatchers.IO) {
                    response.body()?.string() ?: response.errorBody()?.string().orEmpty()
                }
                Log.d("SMD_UPLOAD", "http=${response.code()} body=$text")

                // Pehle sirf text.contains("success") check hota tha. Error response
                // {"success":false,"message":"..."} me bhi "success" shabd hota hai,
                // isliye error par bhi "uploaded" dikhta tha aur record exported mark ho jaata tha.
                val result = parseSmdUploadResult(text)
                if (response.isSuccessful && result.success) {
                    withContext(Dispatchers.IO) {
                        repository.updateIsExported(uuid, 1)
                        repository.updateIsExportedImage(uuid, 1)        // image isi JSON me gayi
                    }
                    toast(result.message?.takeIf { it.isNotBlank() } ?: "Data uploaded successfully!")
                    _events.send(BeneficiaryEvent.Reload)
                } else {
                    toast(
                        result.message?.takeIf { it.isNotBlank() }?.take(150)
                            ?: "Upload failed (HTTP ${response.code()})"
                    )
                }
            } catch (e: Throwable) {                         // OutOfMemoryError bhi pakdega
                Log.e("SMD_UPLOAD", "failed", e)
                toast("Error: ${e.message}")
            } finally {
                _progress.value = null
            }
        }
    }*/


    fun uploadSmdLead(b: TblBeneficiary) {
        if (_progress.value != null) return                 // double tap guard
        val uuid = b.uuid?.trim() ?: return
        _progress.value = "Please wait..."
        viewModelScope.launch {
            try {
                // ── 1) Pehle local check, abhi server par kuch nahi jaata ──
                val file = File(app.filesDir, SmdLeadMapper.fileName(uuid))
                if (!file.exists()) {
                    toast("Lead data not found. Open Edit and submit the lead again.")
                    return@launch
                }
                val img = withContext(Dispatchers.IO) { PersistentImageStore.getFile(app, photoName(b)) }
                if (img == null) {
                    _events.send(BeneficiaryEvent.ImageMissing(b))
                    return@launch
                }
                val b64 = withContext(Dispatchers.IO) { ImageUtils.fileToBase64(img.absolutePath) }
                if (b64.isEmpty()) {
                    toast("Failed to encode image!")
                    return@launch
                }

                // ── 2) Consent ──
                // null = consent nahi gaya (toast andar hi dikh chuka) -> lead data NAHI jaayega
                val consentFormId = uploadConsentFirst(b) ?: return@launch

                // ── 3) Lead data ──
                _progress.value = "Uploading data, please wait..."
                val obj = withContext(Dispatchers.IO) {
                    JsonParser.parseString(file.readText()).asJsonObject
                }
                obj.addProperty(
                    "EnterprisePhotobase64",
                    if (b64.startsWith("data:")) b64 else "data:image/jpeg;base64,$b64"
                )
                // ...Id wali keys + ReferralId, ConsentId, Remarks, TypeOfApplication
                SmdLeadMapper.addServerKeys(obj)
                // ConsentId = consent upload se mila ConsentFormId_pk.
                // addServerKeys ke BAAD set karna zaroori hai, warna wo apni (null/purani) value daal deta hai.
                obj.addProperty("ConsentId", consentFormId)
                obj.addProperty("ConsentFormId_fk", consentFormId)
                obj.addProperty("Version", versionName())
                obj.addProperty("CreatedBy", Prefs.getString("userId", ""))

                logFullJson(obj)                             // sirf debug build me

                val body = obj.toString().toRequestBody("application/json".toMediaType())
                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.postSmdLead(AUTH_TOKEN, body).execute()
                }
                val text = withContext(Dispatchers.IO) {
                    response.body()?.string() ?: response.errorBody()?.string().orEmpty()
                }
                Log.d("SMD_UPLOAD", "http=${response.code()} body=$text")

                // Pehle sirf text.contains("success") check hota tha. Error response
                // {"success":false,"message":"..."} me bhi "success" shabd hota hai,
                // isliye error par bhi "uploaded" dikhta tha aur record exported mark ho jaata tha.
                val result = parseSmdUploadResult(text)
                if (response.isSuccessful && result.success) {
                    // Server ke diye fields: SMDID_pk, LeadRegCode, UniqueId, CreatedOn
                    val info = SmdUploadResponse.parse(text)
                    Log.d("SMD_UPLOAD", "server fields=$info")
                    withContext(Dispatchers.IO) {
                        // Screen wala `b` nahi badalte: usi object ko badalne se nayi list purani ke
                        // barabar lagti thi aur list refresh nahi hoti thi. Isliye copy banakar update.
                        val updated = Gson().fromJson(Gson().toJson(b), TblBeneficiary::class.java)
                        if (info != null) {
                            info.smdId?.let { updated.BeneficiaryId_pk = it }          // SMDID_pk
                            info.leadRegCode?.let { updated.Temp_RegCode = it }       // LeadRegCode
                            info.createdOn?.let { updated.CreatedOn = it }            // data.CreatedOn
                            // UniqueId / EnterprisePhotoPath: lead ki JSON file me
                            SmdUploadResponse.saveToLeadFile(file, info)
                        }
                        updated.isExported = 1
                        updated.isExportedImage = 1                                  // image isi JSON me gayi
                        repository.updateBeneficiary(updated)
                        // Pakka: purane flag wale functions bhi chala do (agar @Update kisi wajah se match na kare)
                        repository.updateIsExported(uuid, 1)
                        repository.updateIsExportedImage(uuid, 1)
                    }
                    toast(result.message?.takeIf { it.isNotBlank() } ?: "Data uploaded successfully!")
                    _events.send(BeneficiaryEvent.Reload)
                } else {
                    toast(
                        result.message?.takeIf { it.isNotBlank() }?.take(150)
                            ?: "Upload failed (HTTP ${response.code()})"
                    )
                }
            } catch (e: Throwable) {                         // OutOfMemoryError bhi pakdega
                Log.e("SMD_UPLOAD", "failed", e)
                toast("Error: ${e.message}")
            } finally {
                _progress.value = null
            }
        }
    }

    private data class SmdUploadResult(val success: Boolean, val message: String?)

    /**
     * SMD upload ka response padhta hai. Success tabhi maana jaata hai jab server saaf bole:
     *  - {"success": true} / {"Success": true} / {"status": true}  (true, 1, "true", "1", "success")
     *  - ya retValue == "Success" (seedha, ya "message" ke andar wali JSON string ke Table[0] me,
     *    jaise beneficiary upload API deti hai)
     *  - ya poora response sirf "Success" ho
     * Baaki sab (error, khaali, samajh na aaye) = FAIL, taaki record galti se exported mark na ho.
     */
    private fun parseSmdUploadResult(text: String): SmdUploadResult {
        val raw = text.trim()
        if (raw.isEmpty()) return SmdUploadResult(false, null)

        // Plain text response, jaise "Success" ya "\"Success\""
        val plain = raw.trim('"').trim()
        if (plain.equals("success", ignoreCase = true)) return SmdUploadResult(true, null)

        val root = try {
            JsonParser.parseString(raw)
        } catch (e: Exception) {
            return SmdUploadResult(
                false,
                raw
            )                  // JSON nahi hai -> error text dikhao
        }
        val obj = when {
            root.isJsonObject -> root.asJsonObject
            root.isJsonArray && root.asJsonArray.size() > 0 && root.asJsonArray[0].isJsonObject ->
                root.asJsonArray[0].asJsonObject

            else -> return SmdUploadResult(false, raw)
        }

        fun JsonObject.str(vararg keys: String): String? = keys.firstNotNullOfOrNull { k ->
            entrySet().firstOrNull { it.key.equals(k, ignoreCase = true) }?.value
                ?.takeIf { it.isJsonPrimitive }?.asString
        }

        fun truthy(v: String?): Boolean? = when (v?.trim()?.lowercase()) {
            "true", "1", "success", "ok" -> true
            "false", "0", "fail", "failed", "failure", "error" -> false
            else -> null
        }

        // retValue: top level, ya "message" ke andar JSON string (Table / table [0].retValue)
        fun retValueOf(o: JsonObject): String? {
            o.str("retValue", "RetValue")?.let { return it }
            val table =
                o.entrySet().firstOrNull { it.key.equals("table", ignoreCase = true) }?.value
            if (table != null && table.isJsonArray && table.asJsonArray.size() > 0 &&
                table.asJsonArray[0].isJsonObject
            ) return table.asJsonArray[0].asJsonObject.str("retValue", "RetValue")
            return null
        }

        val message = obj.str("message", "Message", "msg", "error", "Error")
        val nestedRet = message?.let {
            try {
                val inner = JsonParser.parseString(it)
                if (inner.isJsonObject) retValueOf(inner.asJsonObject) else null
            } catch (e: Exception) {
                null
            }
        }
        val retValue = retValueOf(obj) ?: nestedRet
        val flag = truthy(obj.str("success", "Success", "status", "Status", "IsSuccess"))

        // SMD API body me "StatusCode": 200 bhi bhejti hai; 2xx ke alawa kuch ho to fail
        val statusCode = obj.str("StatusCode")?.trim()?.toIntOrNull()

        val ok = when {
            flag == false -> false                              // server ne saaf fail bola
            statusCode != null && statusCode !in 200..299 -> false
            retValue != null -> retValue.trim().equals("success", ignoreCase = true)
            flag == true -> true
            else -> false                                       // kuch pata nahi -> fail
        }
        val shownMessage = if (ok) {
            message.takeIf { nestedRet == null }                // JSON string ho to default success msg
        } else {
            retValue ?: message ?: raw                          // asli error reason
        }
        return SmdUploadResult(ok, shownMessage)
    }

    /**
     * Server ko jaane wala poora JSON Logcat me (tag: SMD_JSON), null fields ke saath.
     * Photo ki jagah sirf uski length. Personal data hai, isliye release build me nahi chalta.
     */
    private fun logFullJson(obj: JsonObject) {
        val debuggable = (app.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (!debuggable) return
        val copy = obj.deepCopy()
        val photoLength = copy.get("EnterprisePhotobase64")?.asString?.length ?: 0
        copy.addProperty("EnterprisePhotobase64", "<photo, $photoLength characters>")
        val text = GsonBuilder().setPrettyPrinting().serializeNulls().create().toJson(copy)
        text.lines().chunked(40)
            .forEach { Log.d("SMD_JSON", it.joinToString("\n")) }   // Logcat ki limit
        Log.d(
            "SMD_JSON",
            "null fields = ${obj.entrySet().filter { it.value.isJsonNull }.map { it.key }}"
        )
    }

    /**
     * Call ke baad remarks submit karo: APIServiceToken/PostDataAddCall
     * onResult(true) = success (dialog band karo), false = fail (dialog khula rakho, text na jaye).
     */
    fun submitCallRemarks(b: TblBeneficiary, remarks: String, onResult: (Boolean) -> Unit) {
        if (_progress.value != null) return                 // double tap guard
        if (!NetworkUtils.isNetworkAvailable(app)) {
            toast("You don't have internet connection")
            onResult(false)
            return
        }
        viewModelScope.launch {
            _progress.value = "Submitting remarks, please wait..."
            var ok = false
            try {
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val request = AddCallRequest(
                    BFYId_fk = b.BeneficiaryId_pk.orEmpty(),
                    Remarks = remarks.trim(),
                    CallingDate = today,
                    CreatedBy = Prefs.getString("username", ""),
                    CreatedOn = today,
                    Version = versionName(),
                    IsActive = "1",
                    uuid = UUID.randomUUID().toString().uppercase()
                )
                Log.d("CALL_REMARKS", "request=${Gson().toJson(request)}")

                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.postDataAddCall(AUTH_TOKEN, request).execute()
                }
                Log.d(
                    "CALL_REMARKS",
                    "http=${response.code()} body=${Gson().toJson(response.body())}"
                )

                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null && body.success) {
                        // server ke response se remark phone me save karo (list me dikhane ke liye)
                        saveRemark(
                            b,
                            CallRemark(
                                callingId = body.CallingId,
                                remarks = body.Remarks ?: remarks.trim(),
                                createdOn = body.CreatedOn
                                    ?: SimpleDateFormat("dd-MMM-yyyy", Locale.US).format(Date())
                            )
                        )
                        toast(body.message ?: "Calling data submitted successfully")
                        ok = true
                    } else {
                        toast(body?.message ?: "Failed to submit remarks")
                    }
                } else {
                    toast("Failed to submit remarks (HTTP ${response.code()})")
                }
            } catch (e: Exception) {
                Log.e("CALL_REMARKS", "failed", e)
                toast("Error: ${e.message}")
            } finally {
                _progress.value = null
                onResult(ok)
            }
        }
    }

    // ── Remarks history (phone me Prefs me save, beneficiary ke hisaab se) ──
    private fun remarkKey(b: TblBeneficiary) = "call_remarks_${b.BeneficiaryId_pk.orEmpty()}"

    /** Is beneficiary ke saare remarks, naya sabse upar. */
    fun getRemarks(b: TblBeneficiary): List<CallRemark> = try {
        val json = Prefs.getString(remarkKey(b), "")
        if (json.isNullOrEmpty()) emptyList()
        else Gson().fromJson<List<CallRemark>>(
            json, object : TypeToken<List<CallRemark>>() {}.type
        ) ?: emptyList()
    } catch (e: Exception) {
        emptyList()
    }

    private fun saveRemark(b: TblBeneficiary, item: CallRemark) {
        val updated = listOf(item) + getRemarks(b)
        Prefs.putString(remarkKey(b), Gson().toJson(updated))
    }

    fun uploadImage(b: TblBeneficiary) {
        if (_progress.value != null) return                 // double tap par dobara upload na ho
        if ((b.isExported ?: 0) == 0) {
            toast("Please upload data first")
            return
        }
        if (!NetworkUtils.isNetworkAvailable(app)) {
            toast("You don't have internet connection")
            return
        }
        viewModelScope.launch {
            _progress.value = "Uploading image, please wait..."
            try {
                val photoPath = photoName(b)

                // image mili nahi (jaise uninstall ke baad) -> file manager se select karwao
                val found = withContext(Dispatchers.IO) {
                    PersistentImageStore.getFile(app, photoPath) != null
                }
                if (!found) {
                    _events.send(BeneficiaryEvent.ImageMissing(b))
                    return@launch
                }

                val imageBase64 = fetchImageFromSDCard(photoPath)
                if (imageBase64.isEmpty()) {
                    toast("Failed to encode image!")
                    return@launch
                }
                Log.d(
                    "IMG_UPLOAD",
                    "uuid=${b.uuid} path=$photoPath base64Length=${imageBase64.length}"
                )

                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.uploadEnterpriseImage(
                        AUTH_TOKEN,
                        ImageUploadModel(versionName(), imageBase64, b.uuid!!, "png")
                    ).execute()
                }
                Log.d(
                    "IMG_UPLOAD",
                    "http=${response.code()} body=${Gson().toJson(response.body())}"
                )

                if (response.isSuccessful) {
                    val body = response.body()
                    if (body.uploadedPath() != null) {
                        withContext(Dispatchers.IO) {
                            repository.updateIsExportedImage(b.uuid!!, 1)
                        }
                        toast("Image uploaded successfully!")
                        _events.send(BeneficiaryEvent.Reload)
                    } else {
                        // image mark nahi hogi: list me Upload Image button bana rahega + popup
                        _events.send(BeneficiaryEvent.ImageUploadFailed(b, body.failureReason()))
                    }
                } else {
                    _events.send(
                        BeneficiaryEvent.ImageUploadFailed(
                            b, "Image upload failed (HTTP ${response.code()})."
                        )
                    )
                }
            } catch (e: Throwable) {                         // OutOfMemoryError bhi pakdega
                Log.e("IMG_UPLOAD", "failed", e)
                _events.send(BeneficiaryEvent.ImageUploadFailed(b, "Error: ${e.message}"))
            } finally {
                _progress.value = null
            }
        }
    }

    /** Image ka naam: record me ho to wahi, nahi to uuid.jpg */
    private fun photoName(b: TblBeneficiary): String =
        b.EnterprisePhotoPath?.takeIf { it.isNotEmpty() } ?: "${b.uuid}.jpg"

    /**
     * File manager se chuni hui image ko app ke folder me us naam se copy karo
     * jo record me hai, phir seedha upload shuru karo (SMD lead ho to SMD upload).
     */
    fun importImageAndUpload(b: TblBeneficiary, uri: Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    val dir = app.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                    val target = File(dir, photoName(b))
                    val input = app.contentResolver.openInputStream(uri) ?: return@withContext false
                    input.use { i -> target.outputStream().use { o -> i.copyTo(o) } }
                    target.length() > 0
                } catch (e: Exception) {
                    Log.e("IMG_UPLOAD", "import failed", e)
                    false
                }
            }
            if (ok) {
                if (isSmd()) uploadSmdLead(b) else uploadImage(b)
            } else toast("Selected image could not be read")
        }
    }

    fun delete(b: TblBeneficiary) {
        viewModelScope.launch {
            if (b.isExported == 0) {
                withContext(Dispatchers.IO) { repository.deleteBeneficiaryByUUID(b.uuid!!) }
                toast("Record deleted successfully!")
                _events.send(BeneficiaryEvent.Reload)
            } else {
                toast("Cannot delete exported data!")
            }
        }
    }

    // ── helpers ──────────────────────────────────────────────

    /**
     * Pehle public folder (Pictures/DeweeImages, uninstall ke baad bhi rehta hai),
     * nahi mile to app ka purana folder. Badi ho to ImageUtils khud compress karta hai.
     */
    private suspend fun fetchImageFromSDCard(imageName: String): String =
        withContext(Dispatchers.IO) {
            val imgFile = PersistentImageStore.getFile(app, imageName)
            if (imgFile == null) {
                Log.e("IMG_UPLOAD", "Image file missing: $imageName")
                return@withContext ""
            }
            ImageUtils.fileToBase64(imgFile.absolutePath)
        }

    private fun versionName(): String = try {
        app.packageManager.getPackageInfo(app.packageName, 0).versionName.toString()
    } catch (e: Exception) {
        "Unknown Version"
    }

    private suspend fun saveTextLocally(textData: String, fileName: String) =
        withContext(Dispatchers.IO) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    }
                    val uri = app.contentResolver.insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI, values
                    )
                    if (uri != null) {
                        app.contentResolver.openOutputStream(uri)?.use {
                            it.write(textData.toByteArray())
                            it.flush()
                        }
                        Log.d("TXT_SAVE", "TXT saved at: $uri")
                    } else {
                        Log.e("TXT_SAVE_ERROR", "Failed to create file")
                    }
                } else {
                    val file = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                        fileName
                    )
                    file.writeText(textData, Charsets.UTF_8)
                    Log.d("TXT_SAVE", "TXT saved at: ${file.absolutePath}")
                }
            } catch (e: Exception) {
                Log.e("TXT_SAVE_ERROR", "Error saving TXT: ${e.message}")
            }
        }
}

class TblBeneficiaryViewModelFactory(
    private val app: Application,
    private val repository: Repository,
    private val consentRepository: ConsentRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        TblBeneficiaryViewModel(app, repository, consentRepository) as T
}