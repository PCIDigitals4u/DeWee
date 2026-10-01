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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

// ---------------------------------------------------------------------------
// UI state
// ---------------------------------------------------------------------------
data class PMSuryaGharCustomerSummary(
    val applicantNo: String = "",
    val applicantName: String = "",
    val recommended: Boolean? = null,
    val verificationDate: String = "",
    val status: String = "Pending"          // Pending | Approved | Rejected
)

data class PMSuryaGharCustomerUiState(
    val summary: PMSuryaGharCustomerSummary = PMSuryaGharCustomerSummary(),

    // PM Surya Ghar details
    val registrationDate: String = "",      // dd/MM/yyyy
    val pmSuryaGharRegistrationId: String = "",
    val consumerNumber: String = "",
    val discomName: String = "",
    val consumerName: String = "",
    val sanctionedLoad: String = "",
    val proposedSolarCapacity: String = "",
    val electricityMeterType: String = "",
    val roofType: String = "",
    val remarks: String = "",

    // Approval
    val decisionApproved: Boolean? = null,
    val combinedDocumentPath: String? = null,
    val combinedDocumentName: String? = null,
    val approvalRemarks: String = "",

    val errors: Map<String, String> = emptyMap(),
    val isSaving: Boolean = false,
    val saveSuccess: Boolean = false,
    val userMessage: String? = null
)

// ---------------------------------------------------------------------------
// ViewModel
// ---------------------------------------------------------------------------
class PMSuryaGharCustomerFormViewModel(
    application: Application,
    private val repository: Repository
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(PMSuryaGharCustomerUiState())
    val uiState: StateFlow<PMSuryaGharCustomerUiState> = _uiState.asStateFlow()

    private var profile: CustomerProfileEntity? = null
    private var existing: PMSuryaGharEntity? = null
    private var initializedKey: String? = null

    private val uiDateFormat get() = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { isLenient = false }
    private val dbDateFormat get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val sysDateFormat get() = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)

    // -----------------------------------------------------------------------
    // Initialisation (called from LaunchedEffect; guarded so it runs once per key)
    // -----------------------------------------------------------------------
    fun initialize(profile: CustomerProfileEntity, existing: PMSuryaGharEntity?) {
        val key = "${profile.uuid}|${existing?.uuid}"
        if (initializedKey == key) return
        initializedKey = key

        this.profile = profile
        this.existing = existing

        val summary = PMSuryaGharCustomerSummary(
            applicantNo = profile.applicantNo(),
            applicantName = profile.applicantName(),
            recommended = profile.isRecommended(),
            verificationDate = profile.verificationDate(),
            status = when (existing?.IsApproved) {
                true -> "Approved"
                false -> "Rejected"
                null -> "Pending"
            }
        )

        _uiState.value = if (existing == null) {
            PMSuryaGharCustomerUiState(
                summary = summary,
                // sensible prefill from profile; user can still edit
//                consumerName = profile.applicantName()
            )
        } else {
            PMSuryaGharCustomerUiState(
                summary = summary,
                registrationDate = dbToUiDate(existing.RegistrationDate),
                pmSuryaGharRegistrationId = existing.PMSuryaGharRegistrationID,
                consumerNumber = existing.ConsumerNumber,
                discomName = existing.DISCOMName,
                consumerName = existing.ConsumerName,
                sanctionedLoad = existing.SanctionedLoad?.let(::formatDecimal).orEmpty(),
                proposedSolarCapacity = existing.ProposedSolarCapacity?.let(::formatDecimal).orEmpty(),
                electricityMeterType = existing.ElectricityMeterType,
                roofType = existing.RoofType,
                remarks = existing.Remarks.orEmpty(),
                decisionApproved = existing.IsApproved,
                combinedDocumentPath = existing.CombinedDocumentPath,
                combinedDocumentName = existing.CombinedDocumentPath?.let { displayNameFromPath(it) },
                approvalRemarks = existing.ApprovalRemarks
            )
        }
    }

    // -----------------------------------------------------------------------
    // Field change handlers (each clears that field's error)
    // -----------------------------------------------------------------------
    fun onRegistrationDateChange(v: String) = update("registrationDate") { copy(registrationDate = v) }

    fun onPmSuryaGharRegistrationIdChange(v: String) =
        update("pmSuryaGharRegistrationId") { copy(pmSuryaGharRegistrationId = v.take(40)) }

    fun onConsumerNumberChange(v: String) =
        update("consumerNumber") { copy(consumerNumber = v.take(30)) }

    fun onDiscomNameChange(v: String) = update("discomName") { copy(discomName = v.take(100)) }

    fun onConsumerNameChange(v: String) = update("consumerName") { copy(consumerName = v.take(100)) }

    fun onSanctionedLoadChange(v: String) =
        update("sanctionedLoad") { copy(sanctionedLoad = v.filter { it.isDigit() || it == '.' }.take(7)) }

    fun onProposedSolarCapacityChange(v: String) =
        update("proposedSolarCapacity") { copy(proposedSolarCapacity = v.filter { it.isDigit() || it == '.' }.take(7)) }

    fun onElectricityMeterTypeChange(v: String) =
        update("electricityMeterType") { copy(electricityMeterType = v) }

    fun onRoofTypeChange(v: String) = update("roofType") { copy(roofType = v) }

    fun onRemarksChange(v: String) = update("remarks") { copy(remarks = v.take(500)) }

    fun onDecisionChange(approved: Boolean) = update("decisionApproved") { copy(decisionApproved = approved) }

    fun onApprovalRemarksChange(v: String) = update("approvalRemarks") { copy(approvalRemarks = v.take(500)) }

    fun onCombinedDocumentPicked(path: String, name: String) {
        // Remove the previously picked temp copy (but never the already-saved one until Save)
        val old = _uiState.value.combinedDocumentPath
        if (old != null && old != existing?.CombinedDocumentPath) runCatching { File(old).delete() }
        update("combinedDocumentPath") { copy(combinedDocumentPath = path, combinedDocumentName = name) }
    }

    fun consumeSaveSuccess() = _uiState.update { it.copy(saveSuccess = false) }
    fun consumeUserMessage() = _uiState.update { it.copy(userMessage = null) }

    private inline fun update(errorKey: String, crossinline block: PMSuryaGharCustomerUiState.() -> PMSuryaGharCustomerUiState) {
        _uiState.update { it.block().copy(errors = it.errors - errorKey) }
    }

    // -----------------------------------------------------------------------
    // Validation
    // -----------------------------------------------------------------------
    private fun validate(s: PMSuryaGharCustomerUiState): Map<String, String> {
        val errors = linkedMapOf<String, String>()

        // Registration date
        if (s.registrationDate.isBlank()) {
            errors["registrationDate"] = "Registration date is required"
        } else {
            val parsed = runCatching { uiDateFormat.parse(s.registrationDate) }.getOrNull()
            when {
                parsed == null -> errors["registrationDate"] = "Invalid date"
                parsed.after(Date()) -> errors["registrationDate"] = "Date can't be in the future"
            }
        }

        // Registration ID
        val regId = s.pmSuryaGharRegistrationId.trim()
        if (regId.isEmpty()) {
            errors["pmSuryaGharRegistrationId"] = "Registration ID is required"
        } else if (!ID_REGEX.matches(regId)) {
            errors["pmSuryaGharRegistrationId"] = "Only letters, numbers, - and / allowed (4–40 chars)"
        }

        // Consumer number
        val consumerNo = s.consumerNumber.trim()
        if (consumerNo.isEmpty()) {
            errors["consumerNumber"] = "Consumer number is required"
        } else if (!CONSUMER_NO_REGEX.matches(consumerNo)) {
            errors["consumerNumber"] = "Enter a valid consumer number (3–30 letters/digits)"
        }

        // DISCOM
        if (s.discomName.isBlank()) errors["discomName"] = "DISCOM is required"
        else if (s.discomName.trim().length < 2) errors["discomName"] = "Enter a valid DISCOM name"

        // Consumer name
        if (s.consumerName.isBlank()) errors["consumerName"] = "Consumer name is required"
        else if (s.consumerName.trim().length < 2) errors["consumerName"] = "Enter a valid name"

        // Optional decimals
        validateOptionalKw(s.sanctionedLoad)?.let { errors["sanctionedLoad"] = it }
        validateOptionalKw(s.proposedSolarCapacity)?.let { errors["proposedSolarCapacity"] = it }

        // Radios
        if (s.electricityMeterType.isBlank()) errors["electricityMeterType"] = "Select meter type"
        if (s.roofType.isBlank()) errors["roofType"] = "Select roof type"
        if (s.decisionApproved == null) errors["decisionApproved"] = "Select a decision"

        // Document
        val docPath = s.combinedDocumentPath
        if (docPath.isNullOrBlank()) {
            errors["combinedDocumentPath"] = "Please upload the document (PDF)"
        } else if (!File(docPath).exists()) {
            errors["combinedDocumentPath"] = "File missing, please upload again"
        }

        // Approval remarks
        if (s.approvalRemarks.isBlank()) errors["approvalRemarks"] = "Approval remarks are required"
        else if (s.approvalRemarks.trim().length < 3) errors["approvalRemarks"] = "Please enter at least 3 characters"

        return errors
    }

    private fun validateOptionalKw(raw: String): String? {
        val t = raw.trim()
        if (t.isEmpty()) return null
        if (!KW_REGEX.matches(t)) return "Enter a valid value (max 2 decimals)"
        val d = t.toDoubleOrNull() ?: return "Enter a valid number"
        if (d <= 0.0) return "Must be greater than 0"
        if (d > 1000.0) return "Value too large"
        return null
    }

    // -----------------------------------------------------------------------
    // Save
    // -----------------------------------------------------------------------
    fun onSaveClicked() {
        val s = _uiState.value
        if (s.isSaving) return

        val p = profile
        if (p == null) {
            _uiState.update { it.copy(userMessage = "Customer profile not loaded. Please go back and retry.") }
            return
        }

        val errors = validate(s)
        if (errors.isNotEmpty()) {
            _uiState.update {
                it.copy(errors = errors, userMessage = "Please fix ${errors.size} highlighted field(s)")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errors = emptyMap()) }
            try {
                // PM record ka uuid = profile ka uuid -> ek profile ka ek hi record, lookup hamesha sahi
                val uuid = existing?.uuid ?: p.uuid

                // Duplicate registration ID check (local)
                val duplicates = withContext(Dispatchers.IO) {
                    repository.countPMSuryaGharByRegistrationId(s.pmSuryaGharRegistrationId.trim(), uuid)
                }
                if (duplicates > 0) {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errors = mapOf("pmSuryaGharRegistrationId" to "This registration ID is already saved"),
                            userMessage = "Duplicate registration ID"
                        )
                    }
                    return@launch
                }

                val entity = buildEntity(uuid, s, p)
                withContext(Dispatchers.IO) { repository.savePMSuryaGhar(entity) }

                _uiState.update { it.copy(isSaving = false, saveSuccess = true) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isSaving = false, userMessage = "Save failed: ${e.message ?: "unknown error"}")
                }
            }
        }
    }

    private fun buildEntity(uuid: String, s: PMSuryaGharCustomerUiState, p: CustomerProfileEntity): PMSuryaGharEntity {
        val old = existing
        return PMSuryaGharEntity(
            uuid = uuid,
            CustomerId = old?.CustomerId ?: p.customerIdOrUuid(),
            VerificationId = (old?.VerificationId ?: p.VerificationId_pk).toString(),
            ProgramBFYId = old?.ProgramBFYId ?: p.programBfyId(),

            RegistrationDate = uiToDbDate(s.registrationDate),
            PMSuryaGharRegistrationID = s.pmSuryaGharRegistrationId.trim(),
            ConsumerNumber = s.consumerNumber.trim(),
            DISCOMName = s.discomName.trim(),
            ConsumerName = s.consumerName.trim(),
            SanctionedLoad = s.sanctionedLoad.trim().toDoubleOrNull(),
            ProposedSolarCapacity = s.proposedSolarCapacity.trim().toDoubleOrNull(),
            ElectricityMeterType = s.electricityMeterType,
            RoofType = s.roofType,
            Remarks = s.remarks.trim().ifBlank { null },

            IsApproved = s.decisionApproved == true,
            ApprovalRemarks = s.approvalRemarks.trim(),
            CombinedDocumentPath = s.combinedDocumentPath,

            CreatedBy = old?.CreatedBy ?: p.createdBy(),
            IsVersion = old?.IsVersion ?: currentAppVersion(),
            SysDate = sysDateFormat.format(Date()),

            isExported = 0,                       // new or edited -> needs (re)upload
            JeevikaIdPath = "",
            ApprovalId = UUID.randomUUID().toString()    // local only; upload payload mein NAHI bhejna
        )
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------
    private fun uiToDbDate(ui: String): String =
        dbDateFormat.format(uiDateFormat.parse(ui)!!)

    private fun dbToUiDate(db: String): String =
        runCatching { uiDateFormat.format(dbDateFormat.parse(db.take(10))!!) }.getOrDefault("")

    private fun formatDecimal(d: Double): String =
        if (d % 1.0 == 0.0) d.toLong().toString() else d.toString()

    /** Stored file names are "<millis>_<original>"; show only the original part. */
    private fun displayNameFromPath(path: String): String =
        File(path).name.replace(Regex("^\\d{10,}_"), "")

    private fun currentAppVersion(): String = runCatching {
        val app = getApplication<Application>()
        app.packageManager.getPackageInfo(app.packageName, 0).versionName
    }.getOrNull() ?: "1.0"

    // =======================================================================
    // Adapter to CustomerProfileEntity.
    // CustomerId / VerificationId_pk are the SERVER ids written back after the
    // profile upload — the PM Surya Ghar button is only enabled once synced.
    // =======================================================================
    private fun CustomerProfileEntity.customerIdOrUuid(): String = CustomerId.ifBlank { uuid }
    private fun CustomerProfileEntity.applicantNo(): String = ""   // no such field on the profile; shows "—"
    private fun CustomerProfileEntity.applicantName(): String = ApplicantName
    private fun CustomerProfileEntity.isRecommended(): Boolean? = IsRecommended
    private fun CustomerProfileEntity.verificationDate(): String = ApplicationDate
    private fun CustomerProfileEntity.programBfyId(): Int = ProgramBFYId
    private fun CustomerProfileEntity.createdBy(): String = Prefs.getString("userId")

    // -----------------------------------------------------------------------
    class Factory(
        private val application: Application,
        private val repository: Repository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(PMSuryaGharCustomerFormViewModel::class.java))
            return PMSuryaGharCustomerFormViewModel(application, repository) as T
        }
    }

    private companion object {
        val ID_REGEX = Regex("^[A-Za-z0-9/-]{4,40}$")
        val CONSUMER_NO_REGEX = Regex("^[A-Za-z0-9]{3,30}$")
        val KW_REGEX = Regex("^\\d{1,4}(\\.\\d{1,2})?$")
    }
}