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
    val jeevikaOfficeNameAddress: String = "",
    val employeeOfficeLevel: String = ""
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
    val location: String = "",
    val relationshipTypeId: Int? = 0,
    val otherTypeOfRelative: String? = null,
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
    fun onRelationshipIdChange(id: Int?) {
        _uiState.update { it.copy(customer = it.customer.copy(relationshipTypeId = id)) }
    }
    private inline fun updateCustomer(block: CustomerProfileState.() -> CustomerProfileState) {
        _uiState.update { it.copy(customer = it.customer.block()) }
    }
    fun onOtherRelationshipTextChange(text: String?) {
        _uiState.update { it.copy(customer = it.customer.copy(otherTypeOfRelative = text)) }
    }

    // ---------------------------------------------------------------
    // Cascading location: State -> District -> Block -> (GP for customer only)
    // ---------------------------------------------------------------

    private fun loadStatesFor(target: LocationTarget) {
        viewModelScope.launch {
            try {
                // BUG FIX (3 - Same State multiple times in dropdown):
                // repository.getAllStates() was returning duplicate rows
                // (e.g. from repeated seed/sync inserts on the states table
                // or an API response with dupes) and they were assigned
                // straight into `states` with no dedup, so the dropdown
                // rendered "Bihar", "Bihar", "Bihar"... distinctBy on the PK
                // collapses those down to one entry per real state. If your
                // State entity's unique id field isn't StateId_pk, swap it
                // for the correct one (or use StateName if there's no id).
                val states = repository.getAllStates().distinctBy { it.StateId_pk }
                setLocationState(target) { copy(states = states) }
            } catch (e: Exception) {
                // Previously this had no try/catch — any exception here (DB not
                // ready, query error, etc.) would silently kill the coroutine
                // and `states` would stay emptyList() forever with zero visible
                // error, which matches "dropdown never populates" exactly.
                _uiState.update { it.copy(error = "Failed to load states: ${e.message}") }
            }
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

    // BUG FIX (4 - Block dropdown empty the 2nd time "Block" is selected):
    // Previously, switching AWAY from "Block" (to SPMU/BPCU) cleared
    // postingLocation.blocks to emptyList() and never refilled it. Since the
    // District selection doesn't change when the user flips the radio button
    // back to "Block", onDistrictSelected (the only place that fetched
    // blocks) never re-fires — so the dropdown stayed empty forever after
    // the first switch-away. Fix: when switching back to "Block" with a
    // district already selected and blocks currently empty, re-fetch them.
    fun onEmployeeOfficeLevelChange(v: String) {
        _uiState.update {
            it.copy(
                employee = it.employee.copy(
                    employeeOfficeLevel = v
                )
            )
        }
        if (v != "Block") {
            // Clear any previously-picked Block of Posting the moment the
            // level moves away from "Block" — SPMU/BPCU staff shouldn't
            // carry a stale block selection into the payload.
            _uiState.update {
                it.copy(
                    postingLocation = it.postingLocation.copy(
                        selectedBlock = null,
                        blocks = emptyList()
                    )
                )
            }
        } else {
            val district = _uiState.value.postingLocation.selectedDistrict
            val blocksAlreadyLoaded = _uiState.value.postingLocation.blocks.isNotEmpty()
            if (district != null && !blocksAlreadyLoaded) {
                setLocationState(LocationTarget.POSTING) { copy(isLoadingBlocks = true) }
                viewModelScope.launch {
                    val blocks = repository.getBlocksByDistrict(district.DistrictId_pk)
                    setLocationState(LocationTarget.POSTING) {
                        copy(blocks = blocks, isLoadingBlocks = false)
                    }
                }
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
    private var editingUuid: String? = null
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

    private fun calculateAge(dobDdMmYyyy: String): Int = try {
        val dob = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).parse(dobDdMmYyyy)!!
        val today = java.util.Calendar.getInstance()
        val birth = java.util.Calendar.getInstance().apply { time = dob }
        var age = today.get(java.util.Calendar.YEAR) - birth.get(java.util.Calendar.YEAR)
        if (today.get(java.util.Calendar.DAY_OF_YEAR) < birth.get(java.util.Calendar.DAY_OF_YEAR)) age--
        age
    } catch (e: Exception) {
        0
    }
    // ---------------------------------------------------------------
    // Save
    private fun validate(s: JeevikaStaffFormUiState): List<String> {
        val errors = mutableListOf<String>()

        // ---- Employee Details ----
        if (s.employee.name.isBlank()) errors += "Name of Employee is required"
        if (s.employee.employeeOfficeId.isBlank()) errors += "Employee Office ID is required"
        if (s.employee.dateOfJoining.isBlank()) errors += "Date of Joining is required"
        if (s.employee.designation.isBlank()) errors += "Designation is required"

        if (s.postingLocation.selectedState == null) errors += "State of Posting is required"
        if (s.postingLocation.selectedDistrict == null) errors += "District of Posting is required"

        if (s.employee.employeeOfficeLevel.isBlank()) {
            errors += "Employee Office Level is required"
        } else if (s.employee.employeeOfficeLevel == "Block" && s.postingLocation.selectedBlock == null) {
            // Only required when level == "Block" — matches the UI, which hides
            // this field entirely for SPMU/BPCU.
            errors += "Block of Posting is required"
        }

        if (s.employee.officialMobileNo.isBlank()) {
            errors += "Official Mobile No. is required"
        } else if (s.employee.officialMobileNo.length != 10 || !s.employee.officialMobileNo.all { it.isDigit() }) {
            errors += "Official Mobile No. must be 10 digits"
        }

        if (s.employee.officialEmailId.isBlank()) {
            errors += "Official Email ID is required"
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(s.employee.officialEmailId).matches()) {
            errors += "Official Email ID is invalid"
        }

        if (s.employee.jeevikaOfficeNameAddress.isBlank()) errors += "Jeevika Office Name & Address is required"

        // ---- Customer Profile ----
        // BUG FIX (2 - Application Date future date not allowed): the actual
        // date-picker restriction lives in the UI (DatePickerField's
        // disableFutureDates flag on JeevikaStaffFormScreen.kt), so a user
        // can no longer pick a future date from the calendar. This is a
        // server-side-equivalent safety net so a bad value can't sneak
        // through some other path (e.g. a future edit flow) without being
        // caught here too.
        if (s.customer.applicationDate.isBlank()) {
            errors += "Application Date is required"
        } else if (isFutureDate(s.customer.applicationDate)) {
            errors += "Application Date cannot be a future date"
        }
        if (s.customer.applicantName.isBlank()) errors += "Applicant Name is required"
        if (s.customer.fatherHusbandName.isBlank()) errors += "Father's / Husband's Name is required"
        if (s.customer.dateOfBirth.isBlank()) errors += "Date of Birth is required"
        if (s.customer.gender.isBlank()) errors += "Gender is required"
        if (s.customer.relationshipWithEmployee.isBlank()) errors += "Relationship with employee is required"

//        if (s.customer.aadhaarNumber.isBlank()) {
//            errors += "Aadhaar Number is required"
//        } else if (s.customer.aadhaarNumber.length != 12 || !s.customer.aadhaarNumber.all { it.isDigit() }) {
//            errors += "Aadhaar Number must be 12 digits"
//        }
        // PAN Number is optional — no check.

        if (s.customer.mobileNumber.isBlank()) {
            errors += "Mobile Number is required"
        } else if (s.customer.mobileNumber.length != 10 || !s.customer.mobileNumber.all { it.isDigit() }) {
            errors += "Mobile Number must be 10 digits"
        }
        // Alternate Mobile Number is optional, but validate its format if the
        // user did type something in.
        if (s.customer.alternateMobileNumber.isNotBlank() &&
            (s.customer.alternateMobileNumber.length != 10 || !s.customer.alternateMobileNumber.all { it.isDigit() })
        ) {
            errors += "Alternate Mobile Number must be 10 digits"
        }

//        if (s.customer.emailId.isBlank()) {
//            errors += "Email ID is required"
//        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(s.customer.emailId).matches()) {
//            errors += "Email ID is invalid"
//        }

        if (s.customerLocation.selectedState == null) errors += "State is required"
        if (s.customerLocation.selectedDistrict == null) errors += "District is required"
        if (s.customerLocation.selectedBlock == null) errors += "Block is required"
        if (s.customerLocation.selectedGp == null) errors += "Gram Panchayat is required"

        if (s.customer.villageWard.isBlank()) errors += "Village / Ward is required"

        if (s.customer.pinCode.isBlank()) {
            errors += "Pin Code is required"
        } else if (s.customer.pinCode.length != 6 || !s.customer.pinCode.all { it.isDigit() }) {
            errors += "Pin Code must be 6 digits"
        }

        if (s.customer.siteAddress.isBlank()) errors += "Site Address is required"
        if (s.customer.latitude.isBlank()) errors += "Latitude is required"
        if (s.customer.longitude.isBlank()) errors += "Longitude is required"
        if (s.customer.location.isBlank()) errors += "Location is required"

        // BUG FIX (1 - PM SGY optional): Registered in PMSGY is a checkbox
        // with a valid default (false) — no validation needed. The UI label's
        // stray "*" has been removed (JeevikaStaffFormScreen.kt) so the field
        // no longer claims to be required when it isn't.

        return errors
    }

    /** "dd/MM/yyyy" string is strictly after today -> true. Blank/invalid -> false (let the blank/required check catch it). */
    private fun isFutureDate(ddMmYyyy: String): Boolean = try {
        val parts = ddMmYyyy.split("/")
        val day = parts[0].toInt()
        val month = parts[1].toInt()
        val year = parts[2].toInt()
        val entered = java.util.Calendar.getInstance().apply {
            clear()
            set(year, month - 1, day)
        }
        val today = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        entered.after(today)
    } catch (e: Exception) {
        false
    }

    // ---------------------------------------------------------------
// Save
    fun onSave() {
        val s = _uiState.value

        val validationErrors = validate(s)
        if (validationErrors.isNotEmpty()) {
            // Combined into one message since the field composables on this
            // screen don't currently take a per-field `error` param — shows via
            // your existing Snackbar path. First few shown to avoid an
            // enormous wall of text if many fields are missing at once.
            val message = validationErrors.take(3).joinToString("\n") +
                    if (validationErrors.size > 3) "\n+${validationErrors.size - 3} more" else ""
            _uiState.update { it.copy(error = message) }
            return
        }

        _uiState.update { it.copy(isSaving = true, error = null) }

        viewModelScope.launch {
            try {
                val relationshipId = relationshipOptions
                    .find { it.TypeOfRelative == s.customer.relationshipWithEmployee }
                    ?.TypeOfRelativeId_pk ?: 0

                // Computed once and reused below for both `uuid` and
                // `uuidPostinguuid` — the original code called
                // `editingUuid ?: UUID.randomUUID().toString()` separately in
                // two places, which on a NEW save would generate two DIFFERENT
                // random UUIDs instead of the same one. Fixed here.
                val rowUuid = editingUuid ?: UUID.randomUUID().toString()

                val entity = CustomerProfileEntity(
                    uuid = rowUuid,

                    // ---- Employee / Posting (merged into CustomerProfileEntity) ----
                    nameofEmployee = s.employee.name,
                    employeeOfficeId = s.employee.employeeOfficeId,
                    doj = toIsoDate(s.employee.dateOfJoining),
                    designation = s.employee.designation,
                    BlockSPMUBPCU = s.employee.employeeOfficeLevel,
                    stateOfPostingId = s.postingLocation.selectedState?.StateId_pk ?: 0,
                    districtOfPostingId = s.postingLocation.selectedDistrict?.DistrictId_pk ?: 0,
                    blockOfPostingId = if (s.employee.employeeOfficeLevel == "Block")
                        s.postingLocation.selectedBlock?.BlockId_pk else null,
                    officialMobileNo = s.employee.officialMobileNo,
                    officialEmailId = s.employee.officialEmailId,
                    officeAddress = s.employee.jeevikaOfficeNameAddress,
                    uuidPostinguuid = rowUuid,

                    // ---- Customer Profile ----
                    CustomerId = "00000000-0000-0000-0000-000000000000",
                    ApplicationDate = toIsoDate(s.customer.applicationDate),
                    StateId = s.customerLocation.selectedState?.StateId_pk ?: 0,
                    DistrictId = s.customerLocation.selectedDistrict?.DistrictId_pk ?: 0,
                    BlockId = s.customerLocation.selectedBlock?.BlockId_pk ?: 0,
                    PanchayatId = s.customerLocation.selectedGp?.GPId_pk ?: 0,
                    VillageWard = s.customer.villageWard,
                    PinCode = s.customer.pinCode,
                    ApplicantName = s.customer.applicantName,
                    DOB = toIsoDate(s.customer.dateOfBirth),
                    Age = calculateAge(s.customer.dateOfBirth),
                    Gender = s.customer.gender,
                    FatherHusbandName = s.customer.fatherHusbandName,
                    AadhaarNumber = "",
                    PANNumber = s.customer.panNumber.ifBlank { null },
                    MobileNumber = s.customer.mobileNumber,
                    AlternateMobileNumber = s.customer.alternateMobileNumber.ifBlank { null },
                    EmailId = s.customer.emailId,
                    TypeOfProgramId = 2, // TODO: wire to a real selector if this varies
                    TypeOfRelative = relationshipId,
                    Other_TypeOfRelative = s.customer.otherTypeOfRelative,   // null unless "Other" is picked and text typed,
                    IsSHGMember = false, // TODO: wire up if this screen gets an SHG toggle
                    SHGName = null,
                    MemberName = null,
                    VOName = null,
                    CLFName = null,
                    IsRegisteredInPMSGY = s.customer.registeredInPmsgy,
                    SiteAddress = s.customer.siteAddress,
                    Latitude = s.customer.latitude,
                    Longitude = s.customer.longitude,
                    Location = s.customer.location,
                    ProgramBFYId = 0, // TODO: wire to a real selector

                    CreatedBy = Prefs.getString("userId"),
                    SysDate = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault()).format(java.util.Date()),
                    IsVersion = "1",
                    isExported = 0
                )

                repository.insertCustomerProfile(entity)

                loadProfiles(2)
                _uiState.update { it.copy(isSaving = false, saveSuccess = true) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false, error = e.message ?: "Save failed") }
            }
        }
    }
    fun loadProfileForEdit(entity: CustomerProfileEntity) {
        editingUuid = entity.uuid

        viewModelScope.launch {
            // --- Posting location: State -> District -> (Block, only if "Block" level) ---
            val allStates = repository.getAllStates().distinctBy { it.StateId_pk }
            val postingState = allStates.find { it.StateId_pk == entity.stateOfPostingId }
            val postingDistricts = if (postingState != null) repository.getDistrictsByState() else emptyList()
            val postingDistrict = postingDistricts.find { it.DistrictId_pk == entity.districtOfPostingId }
            val postingBlocks = if (entity.BlockSPMUBPCU == "Block" && postingDistrict != null)
                repository.getBlocksByDistrict(postingDistrict.DistrictId_pk) else emptyList()
            val postingBlock = postingBlocks.find { it.BlockId_pk == entity.blockOfPostingId }

            // --- Customer location: State -> District -> Block -> GP ---
            val customerState = allStates.find { it.StateId_pk == entity.StateId }
            val customerDistricts = if (customerState != null) repository.getDistrictsByState() else emptyList()
            val customerDistrict = customerDistricts.find { it.DistrictId_pk == entity.DistrictId }
            val customerBlocks = customerDistrict?.let { repository.getBlocksByDistrict(it.DistrictId_pk) } ?: emptyList()
            val customerBlock = customerBlocks.find { it.BlockId_pk == entity.BlockId }
            val customerGps = customerBlock?.let { repository.getGPsByBlock(it.BlockId_pk) } ?: emptyList()
            val customerGp = customerGps.find { it.GPId_pk == entity.PanchayatId }

            val relationshipLabel = relationshipOptions
                .find { it.TypeOfRelativeId_pk == entity.TypeOfRelative }
                ?.TypeOfRelative ?: ""

            _uiState.update {
                it.copy(
                    employee = it.employee.copy(
                        // All of these are nullable on the merged CustomerProfileEntity
                        // now (a record saved without employee context has them null),
                        // so fall back to blank/false rather than crashing on a
                        // non-null assignment.
                        name = entity.nameofEmployee ?: "",
                        employeeOfficeId = entity.employeeOfficeId ?: "",
                        dateOfJoining = entity.doj?.let { doj -> fromIsoDate(doj) } ?: "",
                        designation = entity.designation ?: "",
                        employeeOfficeLevel = entity.BlockSPMUBPCU ?: "",
                        officialMobileNo = entity.officialMobileNo ?: "",
                        officialEmailId = entity.officialEmailId ?: "",
                        jeevikaOfficeNameAddress = entity.officeAddress ?: ""
                    ),
                    postingLocation = it.postingLocation.copy(
                        selectedState = postingState,
                        districts = postingDistricts,
                        selectedDistrict = postingDistrict,
                        blocks = postingBlocks,
                        selectedBlock = postingBlock
                    ),
                    customer = it.customer.copy(
                        applicationDate = fromIsoDate(entity.ApplicationDate),
                        applicantName = entity.ApplicantName,
                        fatherHusbandName = entity.FatherHusbandName,
                        dateOfBirth = fromIsoDate(entity.DOB),
                        gender = entity.Gender,
                        relationshipWithEmployee = relationshipLabel,
                        aadhaarNumber = entity.AadhaarNumber,
                        panNumber = entity.PANNumber ?: "",
                        mobileNumber = entity.MobileNumber,
                        alternateMobileNumber = entity.AlternateMobileNumber ?: "",
                        emailId = entity.EmailId,
                        registeredInPmsgy = entity.IsRegisteredInPMSGY,
                        villageWard = entity.VillageWard,
                        pinCode = entity.PinCode,
                        siteAddress = entity.SiteAddress,
                        latitude = entity.Latitude,
                        longitude = entity.Longitude,
                        location = entity.Location
                    ),
                    customerLocation = it.customerLocation.copy(
                        selectedState = customerState,
                        districts = customerDistricts,
                        selectedDistrict = customerDistrict,
                        blocks = customerBlocks,
                        selectedBlock = customerBlock,
                        gps = customerGps,
                        selectedGp = customerGp
                    ),
                    error = null
                )
            }
        }
    }

    fun consumeError() = _uiState.update { it.copy(error = null) }
    fun consumeSaveSuccess() = _uiState.update { it.copy(saveSuccess = false) }

    fun resetForNewEntry() {
        editingUuid = null
        _uiState.update { current ->
            // Was: _uiState.value = JeevikaStaffFormUiState() — that wiped
            // postingLocation/customerLocation back to LocationPickerState()'s
            // default (empty `states` list too), permanently losing whatever
            // init { loadStatesFor(...) } had just fetched, since nothing
            // reloads states after this point. Preserving `states` here while
            // still clearing selections/downstream lists like a real reset should.
            JeevikaStaffFormUiState(
                postingLocation = current.postingLocation.copy(
                    selectedState = null,
                    selectedDistrict = null,
                    selectedBlock = null,
                    selectedGp = null,
                    districts = emptyList(),
                    blocks = emptyList(),
                    gps = emptyList()
                    // states intentionally kept as-is
                ),
                customerLocation = current.customerLocation.copy(
                    selectedState = null,
                    selectedDistrict = null,
                    selectedBlock = null,
                    selectedGp = null,
                    districts = emptyList(),
                    blocks = emptyList(),
                    gps = emptyList()
                    // states intentionally kept as-is
                )
            )
        }
    }
    // ----------------------------------------------------------------------
// 5. List support — same shape as CustomerProfileViewModel's list additions.
// ----------------------------------------------------------------------
    private val _profiles = MutableStateFlow<List<CustomerProfileEntity>>(emptyList())
    val profiles: StateFlow<List<CustomerProfileEntity>> = _profiles.asStateFlow()

    private val _isLoadingList = MutableStateFlow(false)
    val isLoadingList: StateFlow<Boolean> = _isLoadingList.asStateFlow()

    private val _uploadingUuids = MutableStateFlow<Set<String>>(emptySet())
    val uploadingUuids: StateFlow<Set<String>> = _uploadingUuids.asStateFlow()

    private val _isBulkUploading = MutableStateFlow(false)
    val isBulkUploading: StateFlow<Boolean> = _isBulkUploading.asStateFlow()
    fun loadProfiles(programBFYId: Int) {
        viewModelScope.launch {
            _isLoadingList.value = true
            try {
                // getAllJeevikaProfiles() no longer exists — Jeevika records now
                // live in the same customer_profile table as Customer records,
                // distinguished only by ProgramBFYId (2 = Jeevika).
                val all = repository.getAllCustomerProfiles(programBFYId)
                _profiles.value = all
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message ?: "Failed to load profiles") }
            } finally {
                _isLoadingList.value = false
            }
        }
    }
    private val _uploadMessage = MutableStateFlow<String?>(null)
    val uploadMessage: StateFlow<String?> = _uploadMessage

    fun consumeUploadMessage() {
        _uploadMessage.value = null
    }
    fun uploadPendingProfiles() {
        val pending = _profiles.value.filter { it.isExported != 1 }
        if (pending.isEmpty()) return
        viewModelScope.launch {
            _isBulkUploading.value = true
            try {
                for (p in pending) uploadOne(p.uuid)
                loadProfiles(2)
            } finally {
                _isBulkUploading.value = false
            }
        }
    }
    private suspend fun uploadOne(uuid: String) {
        try {
            val profile = repository.getCustomerProfileByUuid(uuid)
                ?: throw Exception("No local record found for $uuid")

            val result = repository.uploadJeevikaData(profile)
            result.onSuccess { apiResponse ->
                repository.updateIsExportedCustomerProfile(uuid, exported = 1)
                // Persist the server-assigned CustomerId too, same as onSaveClicked does.
                apiResponse.CustomerId?.let { serverCustomerId ->
                    repository.updateCustomerIdForProfile(uuid, serverCustomerId)
                }

                // 🔔 NEW: success message
                _uploadMessage.value = "Profile uploaded successfully"

            }.onFailure { e ->
                // Rethrow so the outer catch below records it in `errors` — keeps
                // both success and failure paths going through one place.
                throw e
            }
        } catch (e: Exception) {
            val message = e.message ?: "Upload failed for $uuid"

            // 🔔 NEW: failure message (same text also kept in error state,
            // in case something else in the UI still reads uiState.error)
            _uploadMessage.value = message
            _uiState.update { it.copy(error = message) }
        }
    }
    fun uploadSingleProfile(uuid: String) {
        if (_uploadingUuids.value.contains(uuid)) return
        viewModelScope.launch {
            _uploadingUuids.update { it + uuid }
            try {
                uploadOne(uuid)
                loadProfiles(2)
            } finally {
                _uploadingUuids.update { it - uuid }
            }
        }
    }
    fun deleteProfile(uuid: String) {
        viewModelScope.launch {
            try {
                repository.deleteCustomerProfile(uuid)
                _profiles.update { list -> list.filterNot { it.uuid == uuid } }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message ?: "Delete failed") }
                loadProfiles(2)
            }
        }
    }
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