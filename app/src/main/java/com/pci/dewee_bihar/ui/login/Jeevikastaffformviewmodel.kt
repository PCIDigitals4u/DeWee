package com.pci.dewee_bihar.ui.login

import android.app.Application
import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.application
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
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

    // ---- Verification Details (null = not selected yet) ----
    val isPhysicalVerificationConducted: Boolean? = null,
    val isRoofVerified: Boolean? = null,
    val isElectricityBillVerified: Boolean? = null,
    val isGeoTaggingCompleted: Boolean? = null,
    val isRecommended: Boolean? = null,
    val verificationRemarks: String? = null,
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

    companion object {
        /** Profile me ProgramBFYId 0 save hota hai, to server wali valid value use karo. */
        private const val DEFAULT_PROGRAM_BFY_ID = 27
    }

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
    // Verification Details field updates
    // ---------------------------------------------------------------
    fun onIsPhysicalVerificationConductedChange(v: Boolean) = updateCustomer { copy(isPhysicalVerificationConducted = v) }
    fun onIsRoofVerifiedChange(v: Boolean) = updateCustomer { copy(isRoofVerified = v) }
    fun onIsElectricityBillVerifiedChange(v: Boolean) = updateCustomer { copy(isElectricityBillVerified = v) }
    fun onIsGeoTaggingCompletedChange(v: Boolean) = updateCustomer { copy(isGeoTaggingCompleted = v) }
    fun onIsRecommendedChange(v: Boolean) = updateCustomer { copy(isRecommended = v) }
    fun onVerificationRemarksChange(v: String) = updateCustomer { copy(verificationRemarks = v) }

    // ---------------------------------------------------------------
    // Cascading location: State -> District -> Block -> (GP for customer only)
    // ---------------------------------------------------------------

    private fun loadStatesFor(target: LocationTarget) {
        viewModelScope.launch {
            try {
                val states = repository.getAllStates().distinctBy { it.StateId_pk }
                setLocationState(target) { copy(states = states) }
            } catch (e: Exception) {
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
            val districts = repository.getDistrictsByState()
            setLocationState(target) {
                copy(districts = districts, isLoadingDistricts = false)
            }
        }
    }

    fun onEmployeeOfficeLevelChange(v: String) {
        _uiState.update {
            it.copy(
                employee = it.employee.copy(
                    employeeOfficeLevel = v
                )
            )
        }
        if (v != "Block") {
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
    // Validation
    // ---------------------------------------------------------------
    private fun validate(s: JeevikaStaffFormUiState): List<String> {
        val errors = mutableListOf<String>()

        if (s.employee.name.isBlank()) errors += "Name of Employee is required"
        if (s.employee.employeeOfficeId.isBlank()) errors += "Employee Office ID is required"
        if (s.employee.dateOfJoining.isBlank()) errors += "Date of Joining is required"
        if (s.employee.designation.isBlank()) errors += "Designation is required"

        if (s.postingLocation.selectedState == null) errors += "State of Posting is required"
        if (s.postingLocation.selectedDistrict == null) errors += "District of Posting is required"

        if (s.employee.employeeOfficeLevel.isBlank()) {
            errors += "Employee Office Level is required"
        } else if (s.employee.employeeOfficeLevel == "Block" && s.postingLocation.selectedBlock == null) {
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

        if (s.customer.mobileNumber.isBlank()) {
            errors += "Mobile Number is required"
        } else if (s.customer.mobileNumber.length != 10 || !s.customer.mobileNumber.all { it.isDigit() }) {
            errors += "Mobile Number must be 10 digits"
        }
        if (s.customer.alternateMobileNumber.isNotBlank() &&
            (s.customer.alternateMobileNumber.length != 10 || !s.customer.alternateMobileNumber.all { it.isDigit() })
        ) {
            errors += "Alternate Mobile Number must be 10 digits"
        }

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

        // ---- Verification Details ----
        if (s.customer.isPhysicalVerificationConducted == null) errors += "Physical Verification Conducted is required"
        if (s.customer.isRoofVerified == null) errors += "Roof Verified is required"
        if (s.customer.isElectricityBillVerified == null) errors += "Electricity Bill Verified is required"
        if (s.customer.isGeoTaggingCompleted == null) errors += "Geo-tagging Completed is required"
        if (s.customer.isRecommended == null) {
            errors += "Recommendation is required"
        } else if (s.customer.isRecommended == false && s.customer.verificationRemarks.isNullOrBlank()) {
            // Recommended = Yes -> remarks optional. Not Recommended -> mandatory.
            errors += "Remarks are required when Not Recommended"
        }

        return errors
    }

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
    // ---------------------------------------------------------------
    fun onSave() {
        val s = _uiState.value

        val validationErrors = validate(s)
        if (validationErrors.isNotEmpty()) {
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

                val rowUuid = editingUuid ?: UUID.randomUUID().toString()

                val entity = CustomerProfileEntity(
                    uuid = rowUuid,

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
                    TypeOfProgramId = 2,
                    TypeOfRelative = relationshipId,
                    Other_TypeOfRelative = s.customer.otherTypeOfRelative,
                    IsSHGMember = false,
                    SHGName = null,
                    MemberName = null,
                    VOName = null,
                    CLFName = null,
                    IsRegisteredInPMSGY = s.customer.registeredInPmsgy,
                    SiteAddress = s.customer.siteAddress,
                    Latitude = s.customer.latitude,
                    Longitude = s.customer.longitude,
                    Location = s.customer.location,
                    ProgramBFYId = 0,

                    // ---- Verification Details ----
                    IsPhysicalVerificationConducted = s.customer.isPhysicalVerificationConducted,
                    IsRoofVerified = s.customer.isRoofVerified,
                    IsElectricityBillVerified = s.customer.isElectricityBillVerified,
                    IsGeoTaggingCompleted = s.customer.isGeoTaggingCompleted,
                    IsRecommended = s.customer.isRecommended,
                    VerificationRemarks = s.customer.verificationRemarks?.trim()?.ifBlank { null },

                    CreatedBy = Prefs.getString("userId"),
                    SysDate = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault()).format(java.util.Date()),
                    IsVersion = "1",
                    isExported = 0,
                    VerificationId_pk = "00000000-0000-0000-0000-000000000000"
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
            val allStates = repository.getAllStates().distinctBy { it.StateId_pk }
            val postingState = allStates.find { it.StateId_pk == entity.stateOfPostingId }
            val postingDistricts = if (postingState != null) repository.getDistrictsByState() else emptyList()
            val postingDistrict = postingDistricts.find { it.DistrictId_pk == entity.districtOfPostingId }
            val postingBlocks = if (entity.BlockSPMUBPCU == "Block" && postingDistrict != null)
                repository.getBlocksByDistrict(postingDistrict.DistrictId_pk) else emptyList()
            val postingBlock = postingBlocks.find { it.BlockId_pk == entity.blockOfPostingId }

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
                        location = entity.Location,

                        // ---- Verification Details prefill ----
                        isPhysicalVerificationConducted = entity.IsPhysicalVerificationConducted,
                        isRoofVerified = entity.IsRoofVerified,
                        isElectricityBillVerified = entity.IsElectricityBillVerified,
                        isGeoTaggingCompleted = entity.IsGeoTaggingCompleted,
                        isRecommended = entity.IsRecommended,
                        verificationRemarks = entity.VerificationRemarks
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
            // New JeevikaStaffFormUiState() also resets the Verification fields to null.
            JeevikaStaffFormUiState(
                postingLocation = current.postingLocation.copy(
                    selectedState = null,
                    selectedDistrict = null,
                    selectedBlock = null,
                    selectedGp = null,
                    districts = emptyList(),
                    blocks = emptyList(),
                    gps = emptyList()
                ),
                customerLocation = current.customerLocation.copy(
                    selectedState = null,
                    selectedDistrict = null,
                    selectedBlock = null,
                    selectedGp = null,
                    districts = emptyList(),
                    blocks = emptyList(),
                    gps = emptyList()
                )
            )
        }
    }

    // ----------------------------------------------------------------------
    // List support
    // ----------------------------------------------------------------------
    private val _profiles = MutableStateFlow<List<CustomerProfileEntity>>(emptyList())
    val profiles: StateFlow<List<CustomerProfileEntity>> = _profiles.asStateFlow()

    private val _isLoadingList = MutableStateFlow(false)
    val isLoadingList: StateFlow<Boolean> = _isLoadingList.asStateFlow()

    private val _uploadingUuids = MutableStateFlow<Set<String>>(emptySet())
    val uploadingUuids: StateFlow<Set<String>> = _uploadingUuids.asStateFlow()

    private val _isBulkUploading = MutableStateFlow(false)
    val isBulkUploading: StateFlow<Boolean> = _isBulkUploading.asStateFlow()

    // ---------------------------------------------------------------
    // District / Block / GP name lookup for the list screen.
    // ---------------------------------------------------------------
    data class ProfileLocationNames(
        val districtName: String = "",
        val blockName: String = "",
        val gpName: String = ""
    )

    private val _profileLocationNames = MutableStateFlow<Map<String, ProfileLocationNames>>(emptyMap())
    val profileLocationNames: StateFlow<Map<String, ProfileLocationNames>> = _profileLocationNames.asStateFlow()

    private suspend fun resolveLocationNames(
        list: List<CustomerProfileEntity>
    ): Map<String, ProfileLocationNames> {
        val allDistricts = repository.getDistrictsByState()
        val districtNameById = allDistricts.associateBy({ it.DistrictId_pk }, { it.DistrictName })

        val blocksByDistrict = mutableMapOf<Int, List<Block>>()
        val gpsByBlock = mutableMapOf<Int, List<GP>>()

        val result = mutableMapOf<String, ProfileLocationNames>()

        for (p in list) {
            val districtName = districtNameById[p.DistrictId] ?: ""

            val blocks = blocksByDistrict.getOrPut(p.DistrictId) {
                repository.getBlocksByDistrict(p.DistrictId)
            }
            val blockName = blocks.find { it.BlockId_pk == p.BlockId }?.BlockName ?: ""

            val gps = gpsByBlock.getOrPut(p.BlockId) {
                repository.getGPsByBlock(p.BlockId)
            }
            val gpName = gps.find { it.GPId_pk == p.PanchayatId }?.GPName ?: ""

            result[p.uuid] = ProfileLocationNames(
                districtName = districtName,
                blockName = blockName,
                gpName = gpName
            )
        }

        return result
    }

    fun loadProfiles(programBFYId: Int) {
        viewModelScope.launch {
            _isLoadingList.value = true
            try {
                val all = repository.getAllCustomerProfiles(programBFYId)
                _profiles.value = all
                loadPmRecords()        // PM Surya Ghar records bhi refresh
                loadInstallRecords()   // Installation records bhi refresh
                _profileLocationNames.value = resolveLocationNames(all)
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
        var profile: CustomerProfileEntity? = null
        try {
            profile = repository.getCustomerProfileByUuid(uuid)
                ?: throw Exception("No local record found for $uuid")

            val result = repository.uploadJeevikaData(profile)
            result.onSuccess { apiResponse ->
                repository.updateIsExportedCustomerProfile(uuid, exported = 1)
                apiResponse.CustomerId?.let { serverCustomerId ->
                    repository.updateCustomerIdForProfile(uuid, serverCustomerId)
                }

                apiResponse.VerificationId_pk?.let { serverVerificationId ->
                    repository.updateVerificationIdForProfile(uuid, serverVerificationId)
                }

                _uploadMessage.value = "Profile uploaded successfully"

            }.onFailure { e ->
                throw e
            }
        } catch (e: Exception) {
            val message = e.message ?: "Upload failed for $uuid"

            // Fail hone par JSON local Downloads folder me save karo
            profile?.let {
                val json = Gson().toJson(it)
                saveTextLocally(json, "failed_upload_$uuid.json")
            }

            _uploadMessage.value = message
            _uiState.update { it.copy(error = message) }
        }
    }

    private fun saveTextLocally(textData: String, fileName: String) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // Scoped Storage - Save in Downloads Folder (Android 10+)
                val contentValues = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }

                val uri = application.contentResolver.insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues
                )

                uri?.let {
                    application.contentResolver.openOutputStream(it)?.use { outputStream ->
                        outputStream.write(textData.toByteArray())
                        outputStream.flush()
                    }
                    Log.d("TXT_SAVE", "TXT saved at: $it")
                } ?: Log.e("TXT_SAVE_ERROR", "Failed to create file")
            } else {
                // Older Android Versions (Below 10)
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
                _profileLocationNames.update { it - uuid }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message ?: "Delete failed") }
                loadProfiles(2)
            }
        }
    }

    // ----------------------------------------------------------------------
    // PM Surya Ghar list support
    // ----------------------------------------------------------------------
    // key = CustomerProfileEntity.uuid
    // (PMSuryaGharFormViewModel isi ko PMSuryaGharEntity.VerificationId me save karta hai)
    private val _pmRecords = MutableStateFlow<Map<String, PMSuryaGharEntity>>(emptyMap())
    val pmRecords: StateFlow<Map<String, PMSuryaGharEntity>> = _pmRecords.asStateFlow()

    private val _uploadingPmUuids = MutableStateFlow<Set<String>>(emptySet())
    val uploadingPmUuids: StateFlow<Set<String>> = _uploadingPmUuids.asStateFlow()

    fun loadPmRecords() {
        viewModelScope.launch {
            try {
                val zeroGuid = "00000000-0000-0000-0000-000000000000"
                val allPm = repository.getAllPmSuryaGhar()
                val result = mutableMapOf<String, PMSuryaGharEntity>()

                for (p in _profiles.value) {
                    // 1st: VerificationId (= profile.uuid), 2nd: CustomerId (zero GUID ignore)
                    val match = allPm.firstOrNull { it.VerificationId.equals(p.uuid, ignoreCase = true) }
                        ?: allPm.firstOrNull {
                            !p.CustomerId.equals(zeroGuid, ignoreCase = true) &&
                                    it.CustomerId.equals(p.CustomerId, ignoreCase = true)
                        }

                    if (match != null) {
                        result[p.uuid] = match                       // uuid se lookup
                        if (!p.CustomerId.equals(zeroGuid, ignoreCase = true)) {
                            result[p.CustomerId] = match             // CustomerId se lookup
                        }
                    }
                }
                _pmRecords.value = result
            } catch (e: Exception) {
                _uploadMessage.value = e.message ?: "Failed to load PM Surya Ghar records"
            }
        }
    }

    /** File ko Base64 string me badlo (NO_WRAP: line breaks nahi, "data:...;base64," prefix nahi). */
    private suspend fun fileToBase64(path: String?): String = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) throw Exception("Document not attached")
        val file = File(path)
        if (!file.exists() || file.length() == 0L) {
            throw Exception("Document file not found, please attach it again")
        }
        Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
    }

    /**
     * Local entity + linked profile se server payload banao.
     * Same PMSuryaGharEntity return hota hai (copy), local DB row nahi badalti.
     */
    private suspend fun buildPmPayload(
        local: PMSuryaGharEntity,
        profile: CustomerProfileEntity
    ): PMSuryaGharEntity = local.copy(
        CustomerId = profile.CustomerId.lowercase(),
        VerificationId = profile.VerificationId_pk.toString().lowercase(),
        ProgramBFYId = profile.ProgramBFYId.takeIf { it != 0 } ?: DEFAULT_PROGRAM_BFY_ID,
        Remarks = local.Remarks.orEmpty(),
        ApprovalRemarks = local.ApprovalRemarks.orEmpty(),
        CombinedDocumentPath = fileToBase64(local.CombinedDocumentPath),
        JeevikaIdPath = fileToBase64(local.JeevikaIdPath)
    )

    fun uploadPmSuryaGhar(uuid: String) {
        if (_uploadingPmUuids.value.contains(uuid)) return
        viewModelScope.launch {
            _uploadingPmUuids.update { it + uuid }
            var local: PMSuryaGharEntity? = null
            try {
                local = repository.getPmSuryaGharByUuid(uuid)
                    ?: throw Exception("No local PM Surya Ghar record found")
                if (local.isExported == 1) return@launch   // already uploaded

                // Local VerificationId = profile.uuid. Server ko real IDs chahiye.
                val profile = repository.getCustomerProfileByUuid(local.VerificationId)
                    ?: throw Exception("Linked customer profile not found")
                if (profile.isExported != 1) throw Exception("Pehle customer profile upload karo")

                val payload = buildPmPayload(local, profile)

                repository.uploadPmSuryaGharData(payload)
                    .onSuccess { response ->
                        repository.updateIsExportedPmSuryaGhar(uuid, 1)
                        // Server se mila ApprovalId local entity me save karo
                        response.approvalId?.let { approvalId ->
                            repository.updateApprovalIdPmSuryaGhar(uuid, approvalId)
                        }
                        response.pmSuryaGharId?.let { approvalId ->
                            repository.updatePMSuryagharID(uuid, approvalId)
                        }
                        _uploadMessage.value = response.message
                            ?: "PM Surya Ghar uploaded successfully"
                    }
                    .onFailure { throw it }
            } catch (e: Exception) {
                // Poora base64 file me mat likho, sirf length (debug ke liye kaafi hai)
                local?.let {
                    val debug = it.copy(
                        CombinedDocumentPath = "base64(len=${it.CombinedDocumentPath?.length ?: 0})",
                        JeevikaIdPath = "base64(len=${it.JeevikaIdPath?.length ?: 0})"
                    )
                    saveTextLocally(Gson().toJson(debug), "failed_pm_upload_$uuid.json")
                }
                _uploadMessage.value = e.message ?: "PM Surya Ghar upload failed"
            } finally {
                _uploadingPmUuids.update { it - uuid }
                loadPmRecords()
            }
        }
    }

    // ----------------------------------------------------------------------
    // Installation list + upload support
    // ----------------------------------------------------------------------
    // key = CustomerProfileEntity.uuid (InstallationEntityBihar.profileUuid)
    private val _installRecords = MutableStateFlow<Map<String, InstallationEntityBihar>>(emptyMap())
    val installRecords: StateFlow<Map<String, InstallationEntityBihar>> = _installRecords.asStateFlow()

    private val _uploadingInstallUuids = MutableStateFlow<Set<String>>(emptySet())
    val uploadingInstallUuids: StateFlow<Set<String>> = _uploadingInstallUuids.asStateFlow()

    fun loadInstallRecords() {
        viewModelScope.launch {
            try {
                _installRecords.value = repository.getAllInstallationEntitiesBihar()
                    .associateBy { it.profileUuid }
            } catch (e: Exception) {
                _uploadMessage.value = e.message ?: "Failed to load installation records"
            }
        }
    }

    /**
     * Server payload: installation image ko Base64 string me badlo (installationImagePath field me).
     * Local DB row nahi badalti, sirf copy bhejte hain.
     * applicantId / pmSuryaGharApprovedId save ke time hi real server IDs se bhare ja chuke hain.
     */
    private suspend fun buildInstallPayload(local: InstallationEntityBihar): InstallationEntityBihar =
        local.copy(
            applicantId = local.applicantId.lowercase(),
            pmSuryaGharApprovedId = local.pmSuryaGharApprovedId.lowercase(),
            installationImagePath = fileToBase64(local.installationImagePath)
        )

    fun uploadInstallation(uuid: String) {
        if (_uploadingInstallUuids.value.contains(uuid)) return
        viewModelScope.launch {
            _uploadingInstallUuids.update { it + uuid }
            var local: InstallationEntityBihar? = null
            try {
                local = repository.getInstallationEntityBiharByUuidUpload(uuid)
                    ?: throw Exception("No local installation record found")
                if (local.isExported == 1) return@launch   // already uploaded

                // Image Base64 me convert hokar payload me jayegi
                val payload = buildInstallPayload(local)

                repository.uploadInstallationDataBihar(payload)
                    .onSuccess { response ->
                        // isExported = 1 + server InstallationId + CustomerId, ek hi query me
                        repository.updateInstallationUploadResult(
                            uuid = uuid,
                            installationId = response.InstallationId,
                            customerId = response.CustomerId
                        )
                        _uploadMessage.value = response.Message
                            ?: "Installation uploaded successfully"
                    }
                    .onFailure { throw it }
            } catch (e: Exception) {
                // Poora base64 file me mat likho, sirf path (debug ke liye kaafi hai)
                local?.let {
                    val debug = it.copy(installationImagePath = "path=${it.installationImagePath}")
                    saveTextLocally(Gson().toJson(debug), "failed_installation_upload_$uuid.json")
                }
                _uploadMessage.value = e.message ?: "Installation upload failed"
            } finally {
                _uploadingInstallUuids.update { it - uuid }
                loadInstallRecords()
            }
        }
    }

    /**
     * Plain ViewModelProvider.Factory — no Hilt/Dagger involved.
     * Construct with: JeevikaStaffFormViewModel.Factory(application, repository)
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