package com.pci.dewee_bihar.ui.login

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pci.dewee_bihar.ui.data.db.CustomerProfileEntity
 import com.pci.dewee_bihar.ui.data.repositry.Repository
import com.pixplicity.easyprefs.library.Prefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID

/** Read-only "Applicant / Verification Summary" banner at the top of the form. */
data class ApplicantSummary(
    val applicantNo: String = "",
    val applicantName: String = "",
    val recommended: Boolean? = null,
    val verificationDate: String = "",     // dd-MMM-yyyy, display only
    // "Approved" | "Rejected" | "Pending" — derived from an existing
    // PMSuryaGharEntity's IsApproved, or "Pending" for a brand-new record.
    val status: String = "Pending"
)

/** Backing fields for the "PM Surya Ghar Details" + "Approval Details" sections. */
data class PMSuryaGharFormState(
    val summary: ApplicantSummary = ApplicantSummary(),

    val registrationDate: String = "",              // dd/MM/yyyy in the UI, converted to yyyy-MM-dd on save
    val pmSuryaGharRegistrationId: String = "",
    val consumerNumber: String = "",
    val discomName: String = "",
    val consumerName: String = "",
    val sanctionedLoad: String = "",                 // kW, optional
    val proposedSolarCapacity: String = "",           // kW, optional
    val electricityMeterType: String = "",            // "Single phase" | "Double phase" | "Three phase"
    val roofType: String = "",                        // "RCC" | "Tin Shed"
    val remarks: String = "",

    val decisionApproved: Boolean? = null,             // Approve = true, Reject = false
    // Local on-device file paths (copied into app storage by the screen's
    // document picker) — uploaded to the server as CombinedDocumentPath /
    // JeevikaIdPath on save.
    val combinedDocumentPath: String? = null,
    val combinedDocumentName: String? = null,
    val jeevikaIdPath: String? = null,
    val jeevikaIdName: String? = null,
    val approvalRemarks: String = "",

    val errors: Map<String, String> = emptyMap(),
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

    /**
     * Call right after navigating in, passing the CustomerProfileEntity the
     * "PM Surya Ghar" button was tapped from (fills the read-only summary
     * banner), and an existing PMSuryaGharEntity if one was already saved
     * for this customer (edit mode) — pass null for a brand-new record.
     */
    fun initialize(profile: CustomerProfileEntity, existing: PMSuryaGharEntity?) {
        linkedCustomerProfile = profile
        editingUuid = existing?.uuid

        val summary = ApplicantSummary(
            // Applicant No now shows the profile's real server CustomerId
            // (falls back to a "not yet assigned" placeholder for a profile
            // that hasn't been uploaded/synced yet, since CustomerId stays
            // the all-zero GUID until then).
            applicantNo = profile.CustomerId.takeIf {
                it.isNotBlank() && it != "00000000-0000-0000-0000-000000000000"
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
                    combinedDocumentName = existing.CombinedDocumentPath,
                    jeevikaIdPath = existing.JeevikaIdPath,
                    jeevikaIdName = existing.JeevikaIdPath,
                    approvalRemarks = existing.ApprovalRemarks,
                    errors = emptyMap()
                )
            }
        } else {
            // New record: Date of Registration is auto-filled with today's date
            // (shown read-only on the form, same as the reference screen).
            val today = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(java.util.Date())
            _uiState.update { PMSuryaGharFormState(summary = summary, registrationDate = today) }
        }
    }

    // ---------------------------------------------------------------
    // Field updates
    // ---------------------------------------------------------------
    fun onRegistrationDateChange(v: String) = update { copy(registrationDate = v) }
    fun onPmSuryaGharRegistrationIdChange(v: String) = update { copy(pmSuryaGharRegistrationId = v) }
    fun onConsumerNumberChange(v: String) = update { copy(consumerNumber = v) }
    fun onDiscomNameChange(v: String) = update { copy(discomName = v) }
    fun onConsumerNameChange(v: String) = update { copy(consumerName = v) }
    fun onSanctionedLoadChange(v: String) {
        if (v.isEmpty() || v.matches(Regex("^\\d*\\.?\\d*$"))) update { copy(sanctionedLoad = v) }
    }
    fun onProposedSolarCapacityChange(v: String) {
        if (v.isEmpty() || v.matches(Regex("^\\d*\\.?\\d*$"))) update { copy(proposedSolarCapacity = v) }
    }
    fun onElectricityMeterTypeChange(v: String) = update { copy(electricityMeterType = v) }
    fun onRoofTypeChange(v: String) = update { copy(roofType = v) }
    fun onRemarksChange(v: String) = update { copy(remarks = v) }
    fun onDecisionChange(approved: Boolean) = update { copy(decisionApproved = approved) }
    fun onApprovalRemarksChange(v: String) = update { copy(approvalRemarks = v) }

    /** Called by the screen once it has copied the picked PDF into app storage. */
    fun onCombinedDocumentPicked(path: String, displayName: String) =
        update { copy(combinedDocumentPath = path, combinedDocumentName = displayName) }

    fun onJeevikaIdPicked(path: String, displayName: String) =
        update { copy(jeevikaIdPath = path, jeevikaIdName = displayName) }

    private inline fun update(block: PMSuryaGharFormState.() -> PMSuryaGharFormState) {
        _uiState.update { it.block() }
    }

    // ---------------------------------------------------------------
    // Validation — mirrors the required (*) fields in the reference screen
    // ---------------------------------------------------------------
    private fun validate(s: PMSuryaGharFormState): Map<String, String> {
        val errors = mutableMapOf<String, String>()

        if (s.registrationDate.isBlank()) errors["registrationDate"] = "Required"
        if (s.pmSuryaGharRegistrationId.isBlank()) errors["pmSuryaGharRegistrationId"] = "Required"
        if (s.consumerNumber.isBlank()) errors["consumerNumber"] = "Required"
        if (s.discomName.isBlank()) errors["discomName"] = "Required"
        if (s.consumerName.isBlank()) errors["consumerName"] = "Required"
        if (s.electricityMeterType.isBlank()) errors["electricityMeterType"] = "Required"
        if (s.roofType.isBlank()) errors["roofType"] = "Required"

        if (s.decisionApproved == null) errors["decisionApproved"] = "Required"
        if (s.combinedDocumentPath.isNullOrBlank()) errors["combinedDocumentPath"] = "Required"
        if (s.jeevikaIdPath.isNullOrBlank()) errors["jeevikaIdPath"] = "Required"
        if (s.approvalRemarks.isBlank()) errors["approvalRemarks"] = "Required"

        return errors
    }

    // ---------------------------------------------------------------
    // Save
    // ---------------------------------------------------------------
    private fun toIsoDate(ddMmYyyy: String): String = try {
        val input = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val output = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        output.format(input.parse(ddMmYyyy)!!)
    } catch (e: Exception) {
        ddMmYyyy
    }

    private fun fromIsoDate(yyyyMmDd: String): String = try {
        val input = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val output = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        output.format(input.parse(yyyyMmDd)!!)
    } catch (e: Exception) {
        yyyyMmDd
    }

    private fun fromIsoDateDisplay(yyyyMmDd: String): String = try {
        val input = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val output = SimpleDateFormat("dd-MMM-yyyy", Locale.getDefault())
        output.format(input.parse(yyyyMmDd)!!)
    } catch (e: Exception) {
        yyyyMmDd
    }

    fun onSaveClicked() {
        val s = _uiState.value
        val profile = linkedCustomerProfile
        if (profile == null) {
            _uiState.update { it.copy(errors = mapOf("general" to "No linked customer profile — call initialize() first")) }
            return
        }

        val errors = validate(s)
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(errors = errors) }
            return
        }

        _uiState.update { it.copy(isSaving = true, errors = emptyMap()) }

        viewModelScope.launch {
            try {
                val rowUuid = editingUuid ?: UUID.randomUUID().toString()

                val entity = PMSuryaGharEntity(
                    uuid = rowUuid,
                    // Server hasn't assigned a real CustomerId until the linked
                    // profile is uploaded — fall back to the profile's local
                    // uuid so this row still ties back to it either way.
                    CustomerId = profile.CustomerId.takeIf {
                        it.isNotBlank() && it != "00000000-0000-0000-0000-000000000000"
                    } ?: profile.uuid,
                    VerificationId = profile.uuid,
                    ProgramBFYId = profile.ProgramBFYId,

                    RegistrationDate = toIsoDate(s.registrationDate),
                    PMSuryaGharRegistrationID = s.pmSuryaGharRegistrationId,
                    ConsumerNumber = s.consumerNumber,
                    DISCOMName = s.discomName,
                    ConsumerName = s.consumerName,
                    SanctionedLoad = s.sanctionedLoad.toDoubleOrNull(),
                    ProposedSolarCapacity = s.proposedSolarCapacity.toDoubleOrNull(),
                    ElectricityMeterType = s.electricityMeterType,
                    RoofType = s.roofType,
                    Remarks = s.remarks.ifBlank { null },

                    IsApproved = s.decisionApproved ?: false,
                    ApprovalRemarks = s.approvalRemarks,
                    CombinedDocumentPath = s.combinedDocumentPath,
                    JeevikaIdPath = s.jeevikaIdPath,

                    CreatedBy = Prefs.getString("userId"),
                    IsVersion = "1",
                    SysDate = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault()).format(java.util.Date()),
                    isExported = 0
                )

                // TODO: Repository doesn't currently expose PM Surya Ghar
                // persistence methods. Add these (same shape as
                // insertCustomerProfile / updateCustomerProfile) and a Room
                // DAO for PMSuryaGharEntity, then swap the line below in:
                //
                //   if (editingUuid != null) repository.updatePMSuryaGhar(entity)
                //   else repository.insertPMSuryaGhar(entity)
                //
                // repository.insertPMSuryaGhar(entity)

                _uiState.update { it.copy(isSaving = false, saveSuccess = true) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false, errors = mapOf("general" to (e.message ?: "Save failed"))) }
            }
        }
    }

    fun consumeSaveSuccess() = _uiState.update { it.copy(saveSuccess = false) }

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