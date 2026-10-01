package com.pci.dewee_bihar.ui.login

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pci.dewee_bihar.ui.data.db.CustomerProfileEntity
import com.pci.dewee_bihar.ui.data.repositry.Repository
import com.pixplicity.easyprefs.library.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

// ---------------------------------------------------------------------------
// Validation constants — adjust the regexes to the real PM Surya Ghar / DISCOM
// formats, or relax them to "required only" if formats vary too much.
// ---------------------------------------------------------------------------
private const val DOC_MAX_BYTES = 1L * 1024 * 1024
private const val EMPTY_GUID = "00000000-0000-0000-0000-000000000000"
private val REG_ID_REGEX = Regex("^[A-Za-z0-9/_-]{4,30}$")
private val CONSUMER_NO_REGEX = Regex("^[A-Za-z0-9/-]{4,20}$")
private val NAME_REGEX = Regex("^\\p{L}[\\p{L}\\p{M} .'-]{1,79}$")   // \p{M} lets Hindi matras through
private val DECIMAL_INPUT_REGEX = Regex("^\\d{0,4}(\\.\\d{0,2})?$")  // up to 4 digits, 2 decimals
private val METER_TYPES = setOf("Single phase", "Double phase", "Three phase")
private val ROOF_TYPES = setOf("RCC", "Tin Shed")
private val IMAGE_EXT = listOf(".jpg", ".jpeg", ".png")

/** Read-only "Applicant / Verification Summary" banner at the top of the form. */
data class ApplicantSummary(
    val applicantNo: String = "",
    val applicantName: String = "",
    val recommended: Boolean? = null,
    val verificationDate: String = "",     // dd-MMM-yyyy, display only
    // "Approved" | "Rejected" | "Pending"
    val status: String = "Pending"
)

/** Backing fields for the "PM Surya Ghar Details" + "Approval Details" sections. */
data class PMSuryaGharFormState(
    val summary: ApplicantSummary = ApplicantSummary(),

    val registrationDate: String = "",              // dd/MM/yyyy in UI, yyyy-MM-dd on save
    val pmSuryaGharRegistrationId: String = "",
    val consumerNumber: String = "",
    val discomName: String = "",
    val consumerName: String = "",
    val sanctionedLoad: String = "",                 // kW, optional
    val proposedSolarCapacity: String = "",          // kW, optional
    val electricityMeterType: String = "",
    val roofType: String = "",
    val remarks: String = "",

    val decisionApproved: Boolean? = null,           // Approve = true, Reject = false
    val combinedDocumentPath: String? = null,
    val combinedDocumentName: String? = null,
    val jeevikaIdPath: String? = null,
    val jeevikaIdName: String? = null,
    val approvalRemarks: String = "",

    val errors: Map<String, String> = emptyMap(),
    val userMessage: String? = null,                 // one-shot toast text
    val isSaving: Boolean = false,
    val saveSuccess: Boolean = false
)

class PMSuryaGharFormViewModel(
    application: Application,
    private val repository: Repository
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(PMSuryaGharFormState())
    val uiState: StateFlow<PMSuryaGharFormState> = _uiState.asStateFlow()

    private var editingUuid: String? = null
    private var linkedCustomerProfile: CustomerProfileEntity? = null

    // NEW: record server par upload ho chuka hai to edit/save band
    private var isLocked: Boolean = false

    /**
     * Call right after navigating in. Pass the CustomerProfileEntity the
     * "PM Surya Ghar" button was tapped from, and an existing
     * PMSuryaGharEntity for edit mode (null for a new record).
     */
    fun initialize(profile: CustomerProfileEntity, existing: PMSuryaGharEntity?) {
        linkedCustomerProfile = profile
        editingUuid = existing?.uuid
        isLocked = existing?.isExported == 1   // NEW

        val summary = ApplicantSummary(
            applicantNo = profile.CustomerId.takeIf {
                it.isNotBlank() && it != EMPTY_GUID
            } ?: "Not yet assigned (upload profile first)",
            applicantName = profile.ApplicantName,
            recommended = profile.IsRecommended,
            verificationDate = fromIsoDateDisplay(profile.ApplicationDate),
            status = when (existing?.IsApproved) {
                true -> "Approved"
                false -> "Rejected"
                null -> "Pending"
            }
        )

        if (existing != null) {
            _uiState.update {
                it.copy(
                    summary = summary,
                    registrationDate = fromIsoDate(existing.RegistrationDate),
                    pmSuryaGharRegistrationId = existing.PMSuryaGharRegistrationID,
                    consumerNumber = existing.ConsumerNumber,
                    discomName = existing.DISCOMName,
                    consumerName = existing.ConsumerName,
                    sanctionedLoad = existing.SanctionedLoad?.toString() ?: "",
                    proposedSolarCapacity = existing.ProposedSolarCapacity?.toString() ?: "",
                    electricityMeterType = existing.ElectricityMeterType,
                    roofType = existing.RoofType,
                    remarks = existing.Remarks ?: "",
                    decisionApproved = existing.IsApproved,
                    combinedDocumentPath = existing.CombinedDocumentPath,
                    combinedDocumentName = existing.CombinedDocumentPath?.let { p -> File(p).name },
                    jeevikaIdPath = existing.JeevikaIdPath,
                    jeevikaIdName = existing.JeevikaIdPath?.let { p -> File(p).name },
                    approvalRemarks = existing.ApprovalRemarks,
                    errors = emptyMap()
                )
            }
        } else {
            val today = SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date())
            _uiState.update { PMSuryaGharFormState(summary = summary, registrationDate = today) }
        }
    }

    // ---------------------------------------------------------------
    // Field updates — editing a field clears only that field's error
    // ---------------------------------------------------------------
    private inline fun edit(errorKey: String, block: PMSuryaGharFormState.() -> PMSuryaGharFormState) {
        _uiState.update { s -> s.block().let { it.copy(errors = it.errors - errorKey) } }
    }

    fun onRegistrationDateChange(v: String) = edit("registrationDate") { copy(registrationDate = v) }
    fun onPmSuryaGharRegistrationIdChange(v: String) =
        edit("pmSuryaGharRegistrationId") { copy(pmSuryaGharRegistrationId = v) }
    fun onConsumerNumberChange(v: String) = edit("consumerNumber") { copy(consumerNumber = v) }
    fun onDiscomNameChange(v: String) = edit("discomName") { copy(discomName = v) }
    fun onConsumerNameChange(v: String) = edit("consumerName") { copy(consumerName = v) }
    fun onSanctionedLoadChange(v: String) {
        if (v.isEmpty() || DECIMAL_INPUT_REGEX.matches(v)) edit("sanctionedLoad") { copy(sanctionedLoad = v) }
    }
    fun onProposedSolarCapacityChange(v: String) {
        if (v.isEmpty() || DECIMAL_INPUT_REGEX.matches(v)) edit("proposedSolarCapacity") { copy(proposedSolarCapacity = v) }
    }
    fun onElectricityMeterTypeChange(v: String) = edit("electricityMeterType") { copy(electricityMeterType = v) }
    fun onRoofTypeChange(v: String) = edit("roofType") { copy(roofType = v) }
    fun onRemarksChange(v: String) = edit("remarks") { copy(remarks = v) }
    fun onDecisionChange(approved: Boolean) = edit("decisionApproved") { copy(decisionApproved = approved) }
    fun onApprovalRemarksChange(v: String) = edit("approvalRemarks") { copy(approvalRemarks = v) }

    fun onCombinedDocumentPicked(path: String, displayName: String) =
        edit("combinedDocumentPath") { copy(combinedDocumentPath = path, combinedDocumentName = displayName) }

    fun onJeevikaIdPicked(path: String, displayName: String) =
        edit("jeevikaIdPath") { copy(jeevikaIdPath = path, jeevikaIdName = displayName) }

    fun consumeUserMessage() = _uiState.update { it.copy(userMessage = null) }
    fun consumeSaveSuccess() = _uiState.update { it.copy(saveSuccess = false) }

    // ---------------------------------------------------------------
    // Validation (synchronous, no I/O)
    // ---------------------------------------------------------------
    private fun parseDate(s: String): Date? = try {
        SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { isLenient = false }.parse(s)
    } catch (e: ParseException) {
        null
    }

    private fun validate(s: PMSuryaGharFormState): MutableMap<String, String> {
        val e = mutableMapOf<String, String>()

        // Date
        val date = parseDate(s.registrationDate.trim())
        when {
            s.registrationDate.isBlank() -> e["registrationDate"] = "Required"
            date == null -> e["registrationDate"] = "Invalid date"
            date.after(Date()) -> e["registrationDate"] = "Cannot be a future date"
        }

        // Identifiers
        val regId = s.pmSuryaGharRegistrationId.trim()
        if (regId.isEmpty()) e["pmSuryaGharRegistrationId"] = "Required"
        else if (!REG_ID_REGEX.matches(regId)) e["pmSuryaGharRegistrationId"] = "4–30 letters/digits only"

        val consumerNo = s.consumerNumber.trim()
        if (consumerNo.isEmpty()) e["consumerNumber"] = "Required"
        else if (!CONSUMER_NO_REGEX.matches(consumerNo)) e["consumerNumber"] = "4–20 letters/digits only"

        if (s.discomName.isBlank()) e["discomName"] = "Required"

        val name = s.consumerName.trim()
        if (name.isEmpty()) e["consumerName"] = "Required"
        else if (!NAME_REGEX.matches(name)) e["consumerName"] = "Enter a valid name"

        // Optional numerics: validated only when entered
        val load = s.sanctionedLoad.toDoubleOrNull()
        val solar = s.proposedSolarCapacity.toDoubleOrNull()
        if (s.sanctionedLoad.isNotBlank() && (load == null || load <= 0.0))
            e["sanctionedLoad"] = "Must be greater than 0"
        if (s.proposedSolarCapacity.isNotBlank() && (solar == null || solar <= 0.0))
            e["proposedSolarCapacity"] = "Must be greater than 0"
        if (load != null && solar != null && load > 0 && solar > load && "proposedSolarCapacity" !in e)
            e["proposedSolarCapacity"] = "Cannot exceed sanctioned load"

        // Choices
        if (s.electricityMeterType.isBlank()) e["electricityMeterType"] = "Required"
        else if (s.electricityMeterType !in METER_TYPES) e["electricityMeterType"] = "Invalid selection"
        if (s.roofType.isBlank()) e["roofType"] = "Required"
        else if (s.roofType !in ROOF_TYPES) e["roofType"] = "Invalid selection"

        // Approval
        if (s.decisionApproved == null) e["decisionApproved"] = "Required"
        val remarks = s.approvalRemarks.trim()
        if (remarks.isEmpty()) e["approvalRemarks"] = "Required"
        else if (remarks.length < 5) e["approvalRemarks"] = "Enter at least 5 characters"

        if (s.combinedDocumentPath.isNullOrBlank()) e["combinedDocumentPath"] = "Required"
        if (s.jeevikaIdPath.isNullOrBlank()) e["jeevikaIdPath"] = "Required"

        return e
    }

    // ---------------------------------------------------------------
    // Validation that touches disk / database (run on IO)
    // ---------------------------------------------------------------
    private fun checkFile(path: String?, allowImages: Boolean): String? {
        if (path.isNullOrBlank()) return "Required"
        val f = File(path)
        if (!f.exists() || !f.isFile) return "File is missing, please choose it again"
        if (f.length() == 0L) return "File is empty"
        if (f.length() > DOC_MAX_BYTES) return "File must be 1 MB or smaller"
        val n = f.name.lowercase()
        val ok = n.endsWith(".pdf") || (allowImages && IMAGE_EXT.any { n.endsWith(it) })
        return if (ok) null else if (allowImages) "Only PDF or image allowed" else "Only PDF allowed"
    }

    private suspend fun validateAsync(
        s: PMSuryaGharFormState,
        profile: CustomerProfileEntity,
        rowUuid: String
    ): Map<String, String> = withContext(Dispatchers.IO) {
        val e = mutableMapOf<String, String>()

        checkFile(s.combinedDocumentPath, allowImages = false)?.let { e["combinedDocumentPath"] = it }
        checkFile(s.jeevikaIdPath, allowImages = true)?.let { e["jeevikaIdPath"] = it }

        if (repository.countPMSuryaGharByRegistrationId(s.pmSuryaGharRegistrationId.trim(), rowUuid) > 0)
            e["pmSuryaGharRegistrationId"] = "Already used by another record"

        if (editingUuid == null && repository.getPMSuryaGharForVerification(profile.uuid) != null)
            e["general"] = "A PM Surya Ghar record already exists for this applicant"

        e
    }

    // ---------------------------------------------------------------
    // Date helpers
    // ---------------------------------------------------------------
    private fun toIsoDate(ddMmYyyy: String): String = try {
        val input = SimpleDateFormat("dd/MM/yyyy", Locale.US)
        val output = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        output.format(input.parse(ddMmYyyy)!!)
    } catch (e: Exception) {
        ddMmYyyy
    }

    private fun fromIsoDate(yyyyMmDd: String): String = try {
        val input = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val output = SimpleDateFormat("dd/MM/yyyy", Locale.US)
        output.format(input.parse(yyyyMmDd)!!)
    } catch (e: Exception) {
        yyyyMmDd
    }

    private fun fromIsoDateDisplay(yyyyMmDd: String): String = try {
        val input = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val output = SimpleDateFormat("dd-MMM-yyyy", Locale.getDefault())
        output.format(input.parse(yyyyMmDd)!!)
    } catch (e: Exception) {
        yyyyMmDd
    }

    // ---------------------------------------------------------------
    // Save
    // ---------------------------------------------------------------
    fun onSaveClicked() {
        val s = _uiState.value
        if (s.isSaving) return                       // ignore double taps

        // NEW: upload ho chuka record edit nahi hoga
        if (isLocked) {
            _uiState.update { it.copy(userMessage = "Uploaded record ko edit nahi kar sakte") }
            return
        }

        val profile = linkedCustomerProfile
        if (profile == null) {
            _uiState.update { it.copy(userMessage = "No linked customer profile, please go back and retry") }
            return
        }
        val userId = Prefs.getString("userId", "")
        if (userId.isBlank()) {
            _uiState.update { it.copy(userMessage = "Session expired, please log in again") }
            return
        }

        val syncErrors = validate(s)
        if (syncErrors.isNotEmpty()) {
            _uiState.update { it.copy(errors = syncErrors, userMessage = "Please fix the highlighted fields") }
            return
        }

        _uiState.update { it.copy(isSaving = true, errors = emptyMap()) }

        viewModelScope.launch {
            try {
                val rowUuid = editingUuid ?: UUID.randomUUID().toString()

                val asyncErrors = validateAsync(s, profile, rowUuid)
                if (asyncErrors.isNotEmpty()) {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errors = asyncErrors - "general",
                            userMessage = asyncErrors["general"] ?: "Please fix the highlighted fields"
                        )
                    }
                    return@launch
                }

                val entity = PMSuryaGharEntity(
                    uuid = rowUuid,
                    CustomerId = profile.CustomerId.takeIf {
                        it.isNotBlank() && it != EMPTY_GUID
                    } ?: profile.uuid,
                    VerificationId = profile.uuid,
                    ProgramBFYId = profile.ProgramBFYId,

                    RegistrationDate = toIsoDate(s.registrationDate.trim()),
                    PMSuryaGharRegistrationID = s.pmSuryaGharRegistrationId.trim(),
                    ConsumerNumber = s.consumerNumber.trim(),
                    DISCOMName = s.discomName.trim(),
                    ConsumerName = s.consumerName.trim(),
                    SanctionedLoad = s.sanctionedLoad.toDoubleOrNull(),
                    ProposedSolarCapacity = s.proposedSolarCapacity.toDoubleOrNull(),
                    ElectricityMeterType = s.electricityMeterType,
                    RoofType = s.roofType,
                    Remarks = s.remarks.trim().ifBlank { null },

                    IsApproved = s.decisionApproved == true,
                    ApprovalRemarks = s.approvalRemarks.trim(),
                    CombinedDocumentPath = s.combinedDocumentPath,
                    JeevikaIdPath = s.jeevikaIdPath,

                    CreatedBy = userId,
                    IsVersion = "1",
                    SysDate = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date()),
                    isExported = 0     ,
                    ApprovalId = UUID.randomUUID().toString()// edits are re-queued for upload
                )

                withContext(Dispatchers.IO) {
                    repository.savePMSuryaGhar(entity)   // upsert: insert or update by uuid
                }

                _uiState.update { it.copy(isSaving = false, saveSuccess = true) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isSaving = false, userMessage = "Save failed: ${e.message ?: "unknown error"}")
                }
            }
        }
    }

    class Factory(
        private val application: Application,
        private val repository: Repository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(PMSuryaGharFormViewModel::class.java)) {
                return PMSuryaGharFormViewModel(application, repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}