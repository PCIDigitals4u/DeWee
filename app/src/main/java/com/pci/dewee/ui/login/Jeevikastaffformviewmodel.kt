package com.pci.dewee.ui.login

import android.app.Application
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

/**
 * Cascading location picker state, reused for both:
 *  - "State / District / Block of Posting" (Employee Details)
 *  - "State / District / Block / GP" (Customer Profile)
 */
data class LocationPickerState(
    val states: List<State> = emptyList(),
    val districts: List<District> = emptyList(),
    val blocks: List<Block> = emptyList(),
    val gps: List<GP> = emptyList(),

    val selectedState: State? = null,
    val selectedDistrict: District? = null,
    val selectedBlock: Block? = null,
    val selectedGp: GP? = null,

    val isLoadingDistricts: Boolean = false,
    val isLoadingBlocks: Boolean = false,
    val isLoadingGps: Boolean = false
)

/** Backing fields for "Employee Details (Program BFY)" section */
data class EmployeeDetailsState(
    val name: String = "",
    val employeeOfficeId: String = "",
    val dateOfJoining: String = "",
    val designation: String = "",
    val officialMobileNo: String = "",
    val officialEmailId: String = "",
    val jeevikaOfficeNameAddress: String = ""
)

/** Backing fields for "Customer Profile" section */
data class CustomerProfileState(
    val applicationDate: String = "",
    val applicantName: String = "",
    val fatherHusbandName: String = "",
    val dateOfBirth: String = "",
    val gender: String = "", // "MALE" | "FEMALE"
    val relationshipWithEmployee: String = "",
    val aadhaarNumber: String = "",
    val panNumber: String = "",
    val mobileNumber: String = "",
    val alternateMobileNumber: String = "",
    val emailId: String = "",
    val registeredInPmsgy: Boolean = false,
    val villageWard: String = "",
    val pinCode: String = "",
    val siteAddress: String = "",
    val latitude: String = "",
    val longitude: String = "",
    val location: String = ""
)

data class JeevikaStaffFormUiState(
    val employee: EmployeeDetailsState = EmployeeDetailsState(),
    val postingLocation: LocationPickerState = LocationPickerState(),
    val customer: CustomerProfileState = CustomerProfileState(),
    val customerLocation: LocationPickerState = LocationPickerState(),
    val isSaving: Boolean = false,
    val error: String? = null,
    val saveSuccess: Boolean = false
)

class JeevikaStaffFormViewModel(
    application: Application,
    private val repository: Repository
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(JeevikaStaffFormUiState())
    val uiState: StateFlow<JeevikaStaffFormUiState> = _uiState.asStateFlow()

    init {
        loadStatesFor(target = LocationTarget.POSTING)
        loadStatesFor(target = LocationTarget.CUSTOMER)
    }

    enum class LocationTarget { POSTING, CUSTOMER }

    // ---------------------------------------------------------------
    // Employee Details field updates
    // ---------------------------------------------------------------
    fun onEmployeeNameChange(v: String) = updateEmployee { copy(name = v) }
    fun onEmployeeOfficeIdChange(v: String) = updateEmployee { copy(employeeOfficeId = v) }
    fun onDateOfJoiningChange(v: String) = updateEmployee { copy(dateOfJoining = v) }
    fun onDesignationChange(v: String) = updateEmployee { copy(designation = v) }
    fun onOfficialMobileChange(v: String) = updateEmployee { copy(officialMobileNo = v) }
    fun onOfficialEmailChange(v: String) = updateEmployee { copy(officialEmailId = v) }
    fun onJeevikaOfficeAddressChange(v: String) = updateEmployee { copy(jeevikaOfficeNameAddress = v) }

    private inline fun updateEmployee(block: EmployeeDetailsState.() -> EmployeeDetailsState) {
        _uiState.update { it.copy(employee = it.employee.block()) }
    }

    // ---------------------------------------------------------------
    // Customer Profile field updates
    // ---------------------------------------------------------------
    fun onApplicationDateChange(v: String) = updateCustomer { copy(applicationDate = v) }
    fun onApplicantNameChange(v: String) = updateCustomer { copy(applicantName = v) }
    fun onFatherHusbandNameChange(v: String) = updateCustomer { copy(fatherHusbandName = v) }
    fun onDateOfBirthChange(v: String) = updateCustomer { copy(dateOfBirth = v) }
    fun onGenderChange(v: String) = updateCustomer { copy(gender = v) }
    fun onRelationshipChange(value: String) {
        _uiState.update { it.copy(customer = it.customer.copy(relationshipWithEmployee = value)) }
    }
    fun onAadhaarChange(v: String) = updateCustomer { copy(aadhaarNumber = v) }
    fun onPanChange(v: String) = updateCustomer { copy(panNumber = v) }
    fun onMobileNumberChange(v: String) = updateCustomer { copy(mobileNumber = v) }
    fun onAlternateMobileChange(v: String) = updateCustomer { copy(alternateMobileNumber = v) }
    fun onCustomerEmailChange(v: String) = updateCustomer { copy(emailId = v) }
    fun onRegisteredInPmsgyChange(v: Boolean) = updateCustomer { copy(registeredInPmsgy = v) }
    fun onVillageWardChange(v: String) = updateCustomer { copy(villageWard = v) }
    fun onPinCodeChange(v: String) = updateCustomer { copy(pinCode = v) }
    fun onSiteAddressChange(v: String) = updateCustomer { copy(siteAddress = v) }
    fun onLatitudeChange(v: String) = updateCustomer { copy(latitude = v) }
    fun onLongitudeChange(v: String) = updateCustomer { copy(longitude = v) }
    fun onLocationChange(v: String) = updateCustomer { copy(location = v) }

    private inline fun updateCustomer(block: CustomerProfileState.() -> CustomerProfileState) {
        _uiState.update { it.copy(customer = it.customer.block()) }
    }

    // ---------------------------------------------------------------
    // Cascading location: State -> District -> Block -> (GP for customer only)
    // ---------------------------------------------------------------

    private fun loadStatesFor(target: LocationTarget) {
        viewModelScope.launch {
            val states = repository.getAllStates()
            setLocationState(target) { copy(states = states) }
        }
    }

    fun onStateSelected(target: LocationTarget, state: State) {
        setLocationState(target) {
            copy(
                selectedState = state,
                selectedDistrict = null,
                selectedBlock = null,
                selectedGp = null,
                districts = emptyList(),
                blocks = emptyList(),
                gps = emptyList(),
                isLoadingDistricts = true
            )
        }
        viewModelScope.launch {
            // TODO: getDistrictsByState() currently takes no stateId parameter in Repository,
            // so it cannot truly filter by the selected state yet. Once you add
            // `getDistrictsByState(stateId: Int)` to the DAO/Repository, pass state.StateId_pk here
            // (or whatever the actual PK field on State is called).
            val districts = repository.getDistrictsByState()
            setLocationState(target) {
                copy(districts = districts, isLoadingDistricts = false)
            }
        }
    }

    fun onDistrictSelected(target: LocationTarget, district: District) {
        setLocationState(target) {
            copy(
                selectedDistrict = district,
                selectedBlock = null,
                selectedGp = null,
                blocks = emptyList(),
                gps = emptyList(),
                isLoadingBlocks = true
            )
        }
        viewModelScope.launch {
            val blocks = repository.getBlocksByDistrict(district.DistrictId_pk)
            setLocationState(target) {
                copy(blocks = blocks, isLoadingBlocks = false)
            }
        }
    }

    fun onBlockSelected(target: LocationTarget, block: Block) {
        setLocationState(target) {
            copy(
                selectedBlock = block,
                selectedGp = null,
                gps = emptyList(),
                isLoadingGps = target == LocationTarget.CUSTOMER
            )
        }
        // GP is only relevant for the Customer Profile section (per the form).
        if (target == LocationTarget.CUSTOMER) {
            viewModelScope.launch {
                val gps = repository.getGPsByBlock(block.BlockId_pk)
                setLocationState(target) {
                    copy(gps = gps, isLoadingGps = false)
                }
            }
        }
    }

    fun onGpSelected(target: LocationTarget, gp: GP) {
        setLocationState(target) { copy(selectedGp = gp) }
    }

    private inline fun setLocationState(
        target: LocationTarget,
        block: LocationPickerState.() -> LocationPickerState
    ) {
        _uiState.update { current ->
            when (target) {
                LocationTarget.POSTING -> current.copy(postingLocation = current.postingLocation.block())
                LocationTarget.CUSTOMER -> current.copy(customerLocation = current.customerLocation.block())
            }
        }
    }

    // ---------------------------------------------------------------
    // Save
    // ---------------------------------------------------------------
    fun onSave() {
        val state = _uiState.value

        // Basic required-field check mirroring the * fields on screen.
        val missingRequired = state.employee.name.isBlank() ||
                state.employee.employeeOfficeId.isBlank() ||
                state.employee.dateOfJoining.isBlank() ||
                state.employee.designation.isBlank() ||
                state.postingLocation.selectedDistrict == null ||
                state.postingLocation.selectedBlock == null ||
                state.customer.applicantName.isBlank() ||
                state.customerLocation.selectedDistrict == null ||
                state.customerLocation.selectedBlock == null ||
                state.customerLocation.selectedGp == null

        if (missingRequired) {
            _uiState.update { it.copy(error = "Please fill all required fields.") }
            return
        }

        _uiState.update { it.copy(isSaving = true, error = null) }

        viewModelScope.launch {
            try {
                // TODO: Repository has no dedicated entity/DAO method for this
                // "Jeevika Staff (Program BFY)" form yet. Map `state` into your
                // Room entity here and call the matching repository.insertX(...)
                // once that entity + DAO are added, e.g.:
                // repository.insertStaffForm(state.toEntity())

                _uiState.update { it.copy(isSaving = false, saveSuccess = true) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false, error = e.message ?: "Save failed") }
            }
        }
    }

    fun consumeError() = _uiState.update { it.copy(error = null) }
    fun consumeSaveSuccess() = _uiState.update { it.copy(saveSuccess = false) }

    /**
     * Plain ViewModelProvider.Factory — no Hilt/Dagger involved.
     * Construct with: JeevikaStaffFormViewModel.Factory(application, repository)
     * e.g. in an Activity/Fragment:
     *   val repository = Repository(application) // or however you build it elsewhere
     *   val viewModel: JeevikaStaffFormViewModel by viewModels {
     *       JeevikaStaffFormViewModel.Factory(application, repository)
     *   }
     */
    class Factory(
        private val application: Application,
        private val repository: Repository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(JeevikaStaffFormViewModel::class.java)) {
                return JeevikaStaffFormViewModel(application, repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}