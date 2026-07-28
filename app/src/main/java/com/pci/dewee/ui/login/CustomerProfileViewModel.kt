package com.pci.dewee.ui.login

import android.app.Application
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pci.dewee.ui.data.repositry.Repository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Mutable UI state for the form, one field per input on screen. */
data class CustomerProfileFormState(
    val applicationDate: String = "",
    val applicantName: String = "",
    val fatherHusbandName: String = "",
    val dateOfBirth: String = "",
    val gender: String = "",
    val aadhaarNumber: String = "",
    val panNumber: String = "",
    val mobileNumber: String = "",
    val alternateMobileNumber: String = "",
    val emailId: String = "",
    val registeredInPmsgy: Boolean = false,

    // Full entities held (not just names) so we have IDs needed for next dropdown
    val state: State? = null,
    val district: District? = null,
    val block: Block? = null,
    val gramPanchayat: GP? = null,

    val villageWard: String = "",
    val pinCode: String = "",
    val siteAddress: String = "",
    val latitude: String = "",
    val longitude: String = "",
    val location: String = "",
    val shgName: String = "",
    val memberName: String = "",
    val voName: String = "",
    val clfName: String = "",
    val shgMember: Boolean = false,

    val errors: Map<String, String> = emptyMap(),
    val isSaving: Boolean = false,
    val saveSuccess: Boolean = false,

)

/**
 * @param repository Your existing Repository (with getAllStates(), getDistrictsByState(),
 * getBlocksByDistrict(), getGPsByBlock(), saveBeneficery(), etc). Pass in the SAME instance
 * your app already builds elsewhere (Application class / service locator / DI) — do NOT
 * create a new Repository here, since it needs (MyApi, AppDatabase) in its constructor.
 */
class CustomerProfileViewModel(
    application: Application,
    private val repository: Repository
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(CustomerProfileFormState())
    val uiState: StateFlow<CustomerProfileFormState> = _uiState.asStateFlow()

    // ---- Cascading dropdown option lists ---------------------------------------

    private val _states = MutableStateFlow<List<State>>(emptyList())
    val states: StateFlow<List<State>> = _states.asStateFlow()

    private val _districts = MutableStateFlow<List<District>>(emptyList())
    val districts: StateFlow<List<District>> = _districts.asStateFlow()

    private val _blocks = MutableStateFlow<List<Block>>(emptyList())
    val blocks: StateFlow<List<Block>> = _blocks.asStateFlow()

    private val _gramPanchayats = MutableStateFlow<List<GP>>(emptyList())
    val gramPanchayats: StateFlow<List<GP>> = _gramPanchayats.asStateFlow()

    init {
        viewModelScope.launch {
            _states.value = repository.getAllStates()
        }
    }

    // ---- Location selection (cascading) ----------------------------------------

    fun onStateSelected(selected: State) {
        update { it.copy(state = selected, district = null, block = null, gramPanchayat = null) }
        _districts.value = emptyList()
        _blocks.value = emptyList()
        _gramPanchayats.value = emptyList()

        viewModelScope.launch {
            // NOTE: getDistrictsByState() currently takes no stateId param in your DAO,
            // so it returns all districts. Add a stateId filter in Repository/DAO if needed.
            _districts.value = repository.getDistrictsByState()
        }
    }

    fun onDistrictSelected(selected: District) {
        update { it.copy(district = selected, block = null, gramPanchayat = null) }
        _blocks.value = emptyList()
        _gramPanchayats.value = emptyList()

        viewModelScope.launch {
            _blocks.value = repository.getBlocksByDistrict(selected.DistrictId_pk)
        }
    }

    fun onBlockSelected(selected: Block) {
        update { it.copy(block = selected, gramPanchayat = null) }
        _gramPanchayats.value = emptyList()

        viewModelScope.launch {
            _gramPanchayats.value = repository.getGPsByBlock(selected.BlockId_pk)
        }
    }

    fun onGramPanchayatSelected(selected: GP) {
        update { it.copy(gramPanchayat = selected) }
    }

    // ---- Other field update helpers --------------------------------------------

    fun onApplicationDateChange(v: String) = update { it.copy(applicationDate = v) }
    fun onApplicantNameChange(v: String) = update { it.copy(applicantName = v) }
    fun onFatherHusbandNameChange(v: String) = update { it.copy(fatherHusbandName = v) }
    fun onDateOfBirthChange(v: String) = update { it.copy(dateOfBirth = v) }
    fun onGenderChange(v: String) = update { it.copy(gender = v) }
    fun onAadhaarNumberChange(v: String) {
        if (v.length <= 12 && v.all { it.isDigit() }) update { it.copy(aadhaarNumber = v) }
    }
    fun onPanNumberChange(v: String) = update { it.copy(panNumber = v.uppercase()) }
    fun onMobileNumberChange(v: String) {
        if (v.length <= 10 && v.all { it.isDigit() }) update { it.copy(mobileNumber = v) }
    }
    fun onAlternateMobileNumberChange(v: String) {
        if (v.length <= 10 && v.all { it.isDigit() }) update { it.copy(alternateMobileNumber = v) }
    }
    fun onEmailIdChange(v: String) = update { it.copy(emailId = v) }
    fun onRegisteredInPmsgyChange(v: Boolean) = update { it.copy(registeredInPmsgy = v) }
    fun onVillageWardChange(v: String) = update { it.copy(villageWard = v) }
    fun onPinCodeChange(v: String) {
        if (v.length <= 6 && v.all { it.isDigit() }) update { it.copy(pinCode = v) }
    }
    fun onSiteAddressChange(v: String) = update { it.copy(siteAddress = v) }
    fun onshgNameChange(v: String) = update { it.copy(shgName = v) }
    fun onMemberNameChange(v: String) = update { it.copy(memberName = v) }
    fun onVoNameChange(v: String) = update { it.copy(voName = v) }
    fun onClfNameChange(v: String) = update { it.copy(clfName = v) }
    fun onLatitudeChange(v: String) = update { it.copy(latitude = v) }
    fun onLongitudeChange(v: String) = update { it.copy(longitude = v) }
    fun onLocationChange(v: String) = update { it.copy(location = v) }
    fun onShgMemberChange(v: Boolean) = update { it.copy(shgMember = v) }

    fun dismissSaveSuccess() = update { it.copy(saveSuccess = false) }

    private inline fun update(block: (CustomerProfileFormState) -> CustomerProfileFormState) {
        _uiState.update(block)
    }

    // ---- Validation -------------------------------------------------------------

    private fun validate(s: CustomerProfileFormState): Map<String, String> {
        val errors = mutableMapOf<String, String>()
        if (s.applicationDate.isBlank()) errors["applicationDate"] = "Required"
        if (s.applicantName.isBlank()) errors["applicantName"] = "Required"
        if (s.fatherHusbandName.isBlank()) errors["fatherHusbandName"] = "Required"
        if (s.dateOfBirth.isBlank()) errors["dateOfBirth"] = "Required"
        if (s.gender.isBlank()) errors["gender"] = "Required"
        if (s.aadhaarNumber.length != 12) errors["aadhaarNumber"] = "Enter 12-digit Aadhaar"
        if (s.mobileNumber.length != 10) errors["mobileNumber"] = "Enter 10-digit mobile"
        if (s.emailId.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(s.emailId).matches()) {
            errors["emailId"] = "Enter a valid email"
        }
        if (s.state == null) errors["state"] = "Required"
        if (s.district == null) errors["district"] = "Required"
        if (s.block == null) errors["block"] = "Required"
        if (s.gramPanchayat == null) errors["gramPanchayat"] = "Required"
        if (s.villageWard.isBlank()) errors["villageWard"] = "Required"
        if (s.pinCode.length != 6) errors["pinCode"] = "Enter 6-digit pin"
        if (s.siteAddress.isBlank()) errors["siteAddress"] = "Required"
        if (s.latitude.isBlank()) errors["latitude"] = "Required"
        if (s.longitude.isBlank()) errors["longitude"] = "Required"
        if (s.location.isBlank()) errors["location"] = "Required"
        return errors
    }

    // ---- Save ---------------------------------------------------------------

    fun onSaveClicked() {
        val current = _uiState.value
        val errors = validate(current)
        if (errors.isNotEmpty()) {
            update { it.copy(errors = errors) }
            return
        }

        update { it.copy(isSaving = true, errors = emptyMap()) }

        viewModelScope.launch {
            // TODO: Map these fields onto YOUR actual TblBeneficiary constructor
            // (or whatever entity your DB table for this form actually is) and
            // call the matching repository.save... method, e.g.:
            //
            // val entity = TblBeneficiary(
            //     applicantName = current.applicantName,
            //     ...
            //     state = current.state?.StateName ?: "",
            //     district = current.district?.DistrictName ?: "",
            //     block = current.block?.BlockName ?: "",
            //     gp = current.gramPanchayat?.GPName ?: "",
            //     ...
            // )
            // repository.saveBeneficery(entity)

            update { it.copy(isSaving = false, saveSuccess = true) }
        }
    }

    fun onCancelClicked() {
        _uiState.value = CustomerProfileFormState()
    }
}

/**
 * Factory needed because CustomerProfileViewModel takes two constructor params
 * (Application + Repository). Use it like:
 *
 * val viewModel: CustomerProfileViewModel = viewModel(
 *     factory = CustomerProfileViewModelFactory(application, repositoryInstance)
 * )
 */
class CustomerProfileViewModelFactory(
    private val application: Application,
    private val repository: Repository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return CustomerProfileViewModel(application, repository) as T
    }
}