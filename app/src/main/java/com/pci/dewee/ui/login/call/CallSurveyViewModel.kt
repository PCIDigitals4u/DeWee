package com.pci.dewee.ui.login.call

import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.pci.dewee.ui.data.network.RetrofitClient
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.login.benifisheryFormSamrifhi.LeadMasters
import com.pci.dewee.ui.login.benifisheryFormSamrifhi.RepositoryLookupData
import com.pci.dewee.utill.NetworkUtils
import com.pixplicity.easyprefs.library.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

internal const val CALL_SURVEY_TOKEN =
    "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg=="

private const val ENTERPRISE_TYPE_QID = "26"        // LeadQuestions me Type of enterprise

/**
 * Call na lagne ka reason. API sample se sirf "Phone switched off" = 6 pakka hai.
 * TODO: baaki 4 id server ke master se mila lein.
 */
enum class NoCallReason(val id: Int, val label: String) {
    INCORRECT_NUMBER(2, "Incorrect Number"),
    NO_RESPONSE(3, "No response"),
    CALL_BACK(4, "Requested a call back"),
    BUSY(5, "Number Busy"),
    SWITCHED_OFF(6, "Phone switched off")
}

/** Call ki common details. uuid ek screen ke liye ek hi rehta hai, taaki Save dobara dabane par wahi jaye. */
data class CallInfo(
    val uuid: String,
    val date: String,                       // yyyy-MM-dd
    val createdBy: String,
    val version: String,
    val application: String                 // DEW / SMD
)

/** "From the data shared": auto-fill, edit nahi hota. Dates yyyy-MM-dd me. */
data class SurveyLead(
    val uuid: String = "",
    val beneficiaryId: String = "",         // BeneficiaryId_pk
    val district: String = "",
    val block: String = "",
    val beneficiaryName: String = "",
    val mobile: String = "",
    val enterpriseType: String = "",
    val enterpriseName: String = "",
    val productiveLoad: String = "",
    val installationDate: String = "",
    val reportedDate: String = "",
    val capacity: String = "",
    val beforeImageUrl: String = "",
    val afterImageUrl: String = ""
)

/** "Call verification" ke jawab. Yes/No me null = abhi chuna nahi. */
data class SurveyForm(
    val connected: Boolean? = null,
    val noReason: NoCallReason? = null,     // connected = No hone par
    val solarInstalled: Boolean? = null,
    val enterpriseType: String = "",
    val enterprise: String = "",
    val capacity: String = "",
    val installationDate: String = "",      // yyyy-MM-dd
    val installReason: String = "",
    val visited: Boolean? = null,
    val supportProvided: String = "",
    val informedBy: String = "",
    val loanTaken: Boolean? = null,
    val loanPurpose: String = "",
    val remarks: String = "",
    val imageRemark: String = ""
) {
    /** Call nahi lagi to baaki sawal nahi dikhte. */
    val showQuestions: Boolean get() = connected != false
    val showInstallation: Boolean get() = showQuestions && solarInstalled != false
    val showSupport: Boolean get() = showQuestions && visited == true
    val showLoanPurpose: Boolean get() = showQuestions && loanTaken == true

    /** Sirf web form ke * wale sawal mandatory hain. key -> error */
    fun validate(): Map<String, String> = buildMap {
        if (connected == null) put("connected", "Please select Yes or No")
        if (connected == false && noReason == null) put("noReason", "Please select a reason")
        if (showQuestions && enterpriseType.isBlank())
            put("enterpriseType", "Please select Type of Enterprise")
    }
}

object CallSurveyLogic {

    /** null / "null" / khali -> "" */
    fun clean(v: Any?): String =
        v?.toString()?.trim()?.takeIf { !it.equals("null", ignoreCase = true) }.orEmpty()

    /** Server / DB ki kisi bhi format wali date -> yyyy-MM-dd. Samajh na aaye to "". */
    fun toIsoDate(raw: Any?): String {
        val text = clean(raw)
        if (text.isEmpty()) return ""
        val iso = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        Regex("/Date\\((-?\\d+)").find(text)?.groupValues?.get(1)?.toLongOrNull()
            ?.let { return iso.format(Date(it)) }
        // yyyy-MM-dd pehle: "2026-10-15 10:20:30" / "2026-10-15T10:20:30" bhi isi se
        val patterns = listOf("yyyy-MM-dd", "dd-MMM-yyyy", "dd MMM yyyy", "dd-MM-yyyy", "dd/MM/yyyy")
        for (p in patterns) {
            val date = runCatching {
                SimpleDateFormat(p, Locale.US).apply { isLenient = false }.parse(text)
            }.getOrNull()
            if (date != null) return iso.format(date)
        }
        return ""
    }

    /** yyyy-MM-dd -> 15-Oct-2026 */
    fun displayDate(iso: String): String = runCatching {
        SimpleDateFormat("dd-MMM-yyyy", Locale.US)
            .format(SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso)!!)
    }.getOrDefault(iso)

    /**
     * APIServiceToken/PostDataAddCall ka JSON. Keys ki spelling API jaisi hi hai
     * (TypeofEnterpiseId, IFNoCallingRemark), inhe sudharein nahi.
     */
    fun toJson(lead: SurveyLead, f: SurveyForm, typeId: Int?, call: CallInfo): JsonObject {
        fun yesNo(v: Boolean?) = when (v) { true -> "Yes"; false -> "No"; null -> "" }
        fun text(v: String, shown: Boolean = true) = if (shown) v.trim() else ""
        return JsonObject().apply {
            addProperty("CallingId", 0)
            // GetCallingSurveyList me BFYId_fk = BeneficiaryId_pk hai (uuid alag hai)
            addProperty("BFYId_fk", lead.beneficiaryId.ifBlank { lead.uuid })
            if (f.connected == false) {
                addProperty("WasAbleToSpeakWithCaller", "no")
                addProperty("IfNoCallingReasonId", f.noReason?.id)
                addProperty("IFNoCallingRemark", f.noReason?.label)
            } else {
                addProperty("WasAbleToSpeakWithCaller", "yes")
                addProperty("IsSolarInstalled", f.solarInstalled)
                addProperty("TypeofEnterpiseId", typeId)
                addProperty("NameOfEnterprise", text(f.enterprise))
                addProperty("CapacityInstalled", text(f.capacity, f.showInstallation))
                addProperty(
                    "DateOfInstallation",
                    f.installationDate.takeIf { f.showInstallation && it.isNotBlank() }
                )
                addProperty("ReasonForInstallation", text(f.installReason, f.showInstallation))
                addProperty("IsDEWEE_PCIVisit", yesNo(f.visited))
                addProperty("IfYesSupportProvide", text(f.supportProvided, f.showSupport))
                // Ye do sawal web form ke PDF me nahi hain, isliye abhi khali
                addProperty("IfNoDistrictFieldStaff", "")
                addProperty("SupportReceiveFieldStaff", "")
                addProperty("InformedConvincedSolar", text(f.informedBy))
                addProperty("DidYouTakeLoan", yesNo(f.loanTaken))
                addProperty("DidYouTakeLoanIfYes_purpose", text(f.loanPurpose, f.showLoanPurpose))
                addProperty("Remarks", text(f.remarks))
                addProperty("InstallationImageText", text(f.imageRemark))
            }
            addProperty("CallingDate", call.date)
            addProperty("CreatedBy", call.createdBy)
            addProperty("Version", call.version)
            addProperty("uuid", call.uuid)
            addProperty("TypeOfApplication", call.application)
        }
    }

    /** Server saaf "success" bole tabhi true. Pair(success, message). */
    fun parseResponse(text: String): Pair<Boolean, String?> {
        val obj = runCatching { JsonParser.parseString(text).asJsonObject }.getOrNull()
            ?: return false to null
        fun str(key: String): String? = obj.entrySet()
            .firstOrNull { it.key.equals(key, ignoreCase = true) }
            ?.value?.takeIf { it.isJsonPrimitive }?.asString
        val success = str("success")?.lowercase() in listOf("true", "1")
        val code = str("StatusCode")?.toIntOrNull()
        return (success && (code == null || code in 200..299)) to str("message")
    }
}

class CallSurveyViewModel(
    private val app: Application,
    private val repository: Repository,
    initial: SurveyLead                      // list se aaya data, API na chale to bhi dikhta hai
) : AndroidViewModel(app) {

    var lead by mutableStateOf(initial)
        private set
    var form by mutableStateOf(SurveyForm())
        private set
    var errors by mutableStateOf<Map<String, String>>(emptyMap())
        private set
    var enterpriseTypes by mutableStateOf<Map<String, Int>>(emptyMap())
        private set
    var language by mutableStateOf("")
        private set
    var loading by mutableStateOf(true)
        private set
    var loadWarning by mutableStateOf<String?>(null)
        private set
    var saving by mutableStateOf(false)
        private set

    private val callUuid = UUID.randomUUID().toString()

    init {
        viewModelScope.launch {
            loadInstallation()
            loadLeadFromServer()
            language = runCatching { repository.getUser()?.Language?.toString() }.getOrNull().orEmpty()
            enterpriseTypes = loadEnterpriseTypes()
            form = SurveyForm(
                // Lead ka type master me ho tabhi pehle se chuna aata hai (id bhejni zaroori hai)
                enterpriseType = enterpriseTypes.keys
                    .firstOrNull { it.trim().equals(lead.enterpriseType, ignoreCase = true) }.orEmpty(),
                enterprise = lead.enterpriseName,
                capacity = lead.capacity,
                installationDate = lead.installationDate
            )
            loading = false
        }
    }

    /**
     * Installation ka data phone ke DB se. List (QAA) se aaya data pehle se ho to wahi rehta hai,
     * phone wala sirf khaali jagah bharta hai.
     */
    private suspend fun loadInstallation() {
        try {
            val d = repository.getAllInstallnmentData(lead.uuid) ?: return
            lead = lead.copy(
                installationDate = lead.installationDate
                    .ifEmpty { CallSurveyLogic.toIsoDate(d.installationDate) },
                reportedDate = lead.reportedDate.ifEmpty { CallSurveyLogic.toIsoDate(d.recordDate) },
                capacity = lead.capacity.ifEmpty { CallSurveyLogic.clean(d.SolarPowerVInstalledkw) },
                afterImageUrl = lead.afterImageUrl
                    .ifEmpty { CallSurveyLogic.clean(d.EnterpriseImagePathRoot) }
            )
        } catch (e: Exception) {
            Log.e("CALL_SURVEY", "installation load failed", e)
        }
    }

    /** Lead ki details server se (wahi API jo View Details use karta hai). */
    private suspend fun loadLeadFromServer() {
        if (!NetworkUtils.isNetworkAvailable(app)) {
            loadWarning = "No internet. Some details may be missing."
            return
        }
        try {
            val response = withContext(Dispatchers.IO) {
                RetrofitClient.instance.getEnterpriseLeadView(CALL_SURVEY_TOKEN, lead.uuid).execute()
            }
            val b = response.body()?.data?.beneficiary
            if (!response.isSuccessful || b == null) {
                loadWarning = "Lead details could not be loaded from server."
                return
            }
            // List se aaya data pehle, server sirf khaali jagah bharta hai
            fun pick(server: Any?, local: String) = local.ifEmpty { CallSurveyLogic.clean(server) }
            lead = lead.copy(
                district = pick(b.DistrictName, lead.district),
                block = pick(b.BlockName, lead.block),
                beneficiaryName = pick(b.NameofEnterpriseOwner, lead.beneficiaryName),
                enterpriseType = pick(b.TypeofEnterpriseName, lead.enterpriseType),
                enterpriseName = pick(b.NameofEnterprise, lead.enterpriseName),
                productiveLoad = pick(b.LoadEnterprisekW, lead.productiveLoad),
                beforeImageUrl = pick(b.EnterprisePhotoURL, lead.beforeImageUrl)
            )
        } catch (e: Exception) {
            Log.e("CALL_SURVEY", "lead load failed", e)
            loadWarning = "Lead details could not be loaded from server."
        }
    }

    /** Lead form wala hi master: type ka naam -> id. Jiski id nahi mili wo list me nahi aata. */
    private suspend fun loadEnterpriseTypes(): Map<String, Int> = try {
        val lookup = RepositoryLookupData(repository, null)
        lookup.preload()
        lookup.preloadMasters(LeadMasters.BY_QID)
        lookup.enterpriseTypes().mapNotNull { label ->
            val answer = mapOf(ENTERPRISE_TYPE_QID to label)
            val id = (LeadMasters.singleIds(answer) + lookup.idsFor(answer))[ENTERPRISE_TYPE_QID]
            if (id == null) Log.w("CALL_SURVEY", "enterprise type id nahi mili: $label")
            id?.let { label to it }
        }.toMap()
    } catch (e: Exception) {
        Log.e("CALL_SURVEY", "enterprise types load failed", e)
        emptyMap()
    }

    fun update(key: String, change: SurveyForm.() -> SurveyForm) {
        form = form.change()
        errors = errors - key
    }

    fun save(onMessage: (String) -> Unit, onSaved: () -> Unit) {
        if (saving) return
        errors = form.validate()
        if (form.showQuestions && enterpriseTypes.isEmpty())
            errors = errors + ("enterpriseType" to "Enterprise type list not found. Please login again.")
        if (errors.isNotEmpty()) {
            onMessage(errors.values.first())
            return
        }
        if (!NetworkUtils.isNetworkAvailable(app)) {
            onMessage("You don't have internet connection")
            return
        }
        saving = true
        viewModelScope.launch {
            try {
                val json = CallSurveyLogic.toJson(
                    lead, form, enterpriseTypes[form.enterpriseType],
                    CallInfo(
                        uuid = callUuid,
                        date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
                        createdBy = Prefs.getString("userId", ""),
                        version = versionName(),
                        application = if (Prefs.getString("TypeOfApplication", "")
                                .equals("SMD", ignoreCase = true)
                        ) "SMD" else "DEW"
                    )
                )
                val body = json.toString().toRequestBody("application/json".toMediaType())
                val (httpCode, text) = withContext(Dispatchers.IO) {
                    val r = RetrofitClient.instance.postCallSurvey(CALL_SURVEY_TOKEN, body).execute()
                    r.code() to (r.body()?.string() ?: r.errorBody()?.string().orEmpty())
                }
                Log.d("CALL_SURVEY", "http=$httpCode body=$text")
                val (success, message) = CallSurveyLogic.parseResponse(text)
                if (httpCode in 200..299 && success) {
                    onMessage(message ?: "Call survey saved successfully")
                    onSaved()
                } else {
                    onMessage(message ?: "Failed to save call survey (HTTP $httpCode)")
                }
            } catch (e: Exception) {
                Log.e("CALL_SURVEY", "save failed", e)
                onMessage("Error: ${e.message}")
            } finally {
                saving = false
            }
        }
    }

    private fun versionName(): String = try {
        app.packageManager.getPackageInfo(app.packageName, 0).versionName.toString()
    } catch (e: Exception) {
        "Unknown Version"
    }

    class Factory(
        private val app: Application,
        private val repository: Repository,
        private val initial: SurveyLead
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            CallSurveyViewModel(app, repository, initial) as T
    }
}