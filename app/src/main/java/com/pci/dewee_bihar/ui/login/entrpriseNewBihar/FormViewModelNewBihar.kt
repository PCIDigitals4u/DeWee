package com.pci.dewee_bihar.ui.login.entrpriseNewBihar

import android.app.Application
import android.graphics.Bitmap
import android.os.Environment
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.pci.dewee_bihar.ui.data.network.RetrofitClient
import com.pci.dewee_bihar.ui.data.repositry.Repository
import com.pci.dewee_bihar.ui.login.FormRawResources
import com.pci.dewee_bihar.ui.login.ImageUploadModel
import com.pci.dewee_bihar.ui.login.ImageUtils
import com.pci.dewee_bihar.ui.login.PersistentImageStore
import com.pci.dewee_bihar.ui.login.TblBeneficiary
import com.pci.dewee_bihar.ui.login.UploadResponse
import com.pci.dewee_bihar.ui.refral.AddRefferalSaveModel
import com.pci.dewee_bihar.utill.NetworkUtils
import com.pixplicity.easyprefs.library.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class FormUiState(
    val isEditMode: Boolean = false,
    val uploadUuid: String = "",
    val referralId: Int = 0,

    /** Inline errors for dropdowns/radios. Key = fieldKey. */
    val errors: Map<String, String> = emptyMap(),

    // Location
    val latitude: String = "",
    val longitude: String = "",
    val locationText: String = "",
    val locationError: String? = null,

    // Photo (optional)
    val photoFileName: String = "",
    val photoBitmap: Bitmap? = null,
    val photoError: String? = null,

    // Basic
    val registerDate: String = "",
    val registerDateError: String? = null,

    // Geography
    val stateId: Int = 0,
    val stateName: String = "Bihar",
    val districtId: Int = 0,
    val districtError: String? = null,
    val blockId: Int = 0,
    val blockName: String = "Select Block ▾",
    val blockError: String? = null,
    val gpId: Int = 0,
    val gpName: String = "Select GP ▾",
    val gpError: String? = null,
    val village: String = "",
    val villageError: String? = null,
    val pincode: String = "",
    val pincodeError: String? = null,

    // SHG
    val shgMember: Boolean? = null,
    val clfName: String = "",
    val clfError: String? = null,
    val voName: String = "",
    val voError: String? = null,
    val shgName: String = "",
    val shgNameError: String? = null,
    val nameOfShgMemberInFamily: String = "",
    val nameOfShgMemberError: String? = null,

    // Enterprise
    val nameOfEnterprise: String = "",
    val nameOfEnterpriseError: String? = null,
    val selectedBusinessId: Int = 0,
    val selectedBusinessLabel: String = "Select Type Of Enterprise",
    val typeOfEnterpriseOther: String = "",
    val typeOfEnterpriseOtherVisible: Boolean = false,
    val typeOfEnterpriseOtherError: String? = null,
    val selectedEnterpriseCategoryId: Int = 0,
    val selectedEnterpriseCategoryLabel: String = "Select Type Of Enterprise Category",
    val enterpriseCategoryOther: String = "",
    val enterpriseCategoryOtherVisible: Boolean = false,
    val enterpriseCategoryOtherError: String? = null,
    /** true => category Type of Enterprise se auto-set hai aur user badal nahi sakta (sirf new entry me). */
    val enterpriseCategoryLocked: Boolean = false,

    // Owner
    val nameOfOwner: String = "",
    val nameOfOwnerError: String? = null,
    val gender: String? = null,
    val dob: String = "",
    val dobError: String? = null,
    val nameOfGuardian: String = "",
    val nameOfGuardianError: String? = null,
    val primaryMobileNo: String = "",
    val primaryMobileError: String? = null,
    val alternateMobileNo: String = "",

    // Energy
    val gridConnection: String? = null,
    val dieselGenerator: String? = null,
    val dgHours: String = "",
    val dgHoursError: String? = null,
    val dgCapacity: String = "",
    val dgCapacityError: String? = null,
    val dgAvgExpense: String = "",
    val dgAvgExpenseError: String? = null,
    val motorAppliances: String? = null,
    val typeOfMotor: String = "",
    val typeOfMotorError: String? = null,

    // Business numbers
    val monthlyIncome: String = "",
    val monthlyIncomeError: String? = null,
    val businessStartYear: String = "Select Year",
    val totalBusinessYears: String = "",
    val totalBusinessYearsError: String? = null,
    val businessDays: String = "",
    val businessDaysError: String? = null,
    val businessHours: String = "",
    val businessHoursError: String? = null,
    val totalPeople: String = "",
    val totalPeopleError: String? = null,
    val paidEmployees: String = "",
    val paidEmployeesError: String? = null,
    val femaleEmployees: String = "",
    val femaleEmployeesError: String? = null,

    // Education
    val educationId: Int? = null,
    val educationLabel: String = "शिक्षा स्तर चुनें",
    val otherEducation: String = "",
    val otherEducationVisible: Boolean = false,
    val otherEducationError: String? = null,

    val loadAssessmentKw: String = "",
    val loadAssessmentError: String? = null,
    val remarks: String = "",

    // Dropdown options
    val businessTypes: List<Pair<Int, String>> = emptyList(),
    val enterpriseCategories: List<Pair<Int, String>> = emptyList(),
    val educationOptions: List<Pair<Int?, String>> = emptyList(),
    val yearOptions: List<String> = emptyList(),
    val districts: List<Pair<Int, String>> = emptyList(),
    val blocks: List<Pair<Int, String>> = emptyList(),
    val gps: List<Pair<Int, String>> = emptyList(),
    val states: List<Pair<Int, String>> = emptyList(),

    val isSaving: Boolean = false,
    val isUploading: Boolean = false,
    val finished: Boolean = false
)

sealed interface FormEvent {
    data class Toast(val message: String) : FormEvent
    data class ScrollToField(val fieldKey: String) : FormEvent
    data object LaunchCamera : FormEvent
    data object Finish : FormEvent
}

class FormViewModelNewBihar(
    application: Application,
    private val repository: Repository,
    @Suppress("unused") private val rawResources: FormRawResources,
    private val addReferral: AddRefferalSaveModel?,
    private val editData: TblBeneficiary?
) : AndroidViewModel(application) {

    // BusinessType_Id -> EnterpriseCategoryId
    private var typeCategoryMap: Map<Int, Int> = emptyMap()

    private val _state = MutableStateFlow(FormUiState(isEditMode = editData != null))
    val state: StateFlow<FormUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<FormEvent>()
    val events: SharedFlow<FormEvent> = _events.asSharedFlow()

    init {
        _state.update {
            it.copy(uploadUuid = editData?.uuid?.toString() ?: UUID.randomUUID().toString())
        }
        loadYearOptions()
        viewModelScope.launch {
            loadReferenceData()
            loadEducationOptions()
            prefillFromReferral()
            editData?.let { prefillEditMode(it) }
        }
    }

    // -----------------------------------------------------------------
    // Reference data
    // -----------------------------------------------------------------
    private suspend fun loadReferenceData() {
        val businessTypes = repository.getAllTypeOfEnterPrise()
        val enterpriseCategories = repository.getAllEnterpriseCategory()
        val districts = repository.getDistrictsByState()
        val states = repository.getAllStates()

        typeCategoryMap = businessTypes.associate { it.BusinessType_Id to it.EnterpriseCategoryId }

        val bihar = states.firstOrNull { it.StateName.equals("Bihar", ignoreCase = true) }
            ?: states.firstOrNull()
        val defaultStateId = editData?.StateId ?: bihar?.StateId_pk ?: 0
        val defaultStateName = states.firstOrNull { it.StateId_pk == defaultStateId }?.StateName
            ?: bihar?.StateName
            ?: "Bihar"

        _state.update {
            it.copy(
                businessTypes = businessTypes.map { b -> b.BusinessType_Id to b.BusinessTypeInEng },
                enterpriseCategories = enterpriseCategories.map { c -> c.EnterpriseCategoryId to c.EnterpriseCategoryEng } as List<Pair<Int, String>>,
                districts = districts.map { d -> d.DistrictId_pk to d.DistrictName },
                states = states.map { s -> s.StateId_pk to s.StateName },
                stateId = defaultStateId,
                stateName = defaultStateName
            )
        }
    }

    private fun loadYearOptions() {
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val years = mutableListOf("Select Year")
        for (y in 1900..(currentYear + 1)) years.add(y.toString())
        _state.update { it.copy(yearOptions = years) }
    }

    private suspend fun loadEducationOptions() {
        val list = repository.getEducationList()
        val options = mutableListOf<Pair<Int?, String>>(null to "शिक्षा स्तर चुनें")
        options.addAll(list.map { it.EducationalAttainmentId to it.EducationalAttainmentEng } as Collection<Pair<Int?, String>>)
        _state.update { it.copy(educationOptions = options) }

        editData?.let { data ->
            val match = list.firstOrNull { it.EducationalAttainmentId == data.EducationalAttainmentId }
            if (match != null) {
                _state.update {
                    it.copy(
                        educationId = match.EducationalAttainmentId,
                        educationLabel = match.EducationalAttainmentEng.toString(),
                        otherEducationVisible = match.EducationalAttainmentId == 13,
                        otherEducation = if (match.EducationalAttainmentId == 13)
                            data.OtherEducationalAttainment ?: "" else ""
                    )
                }
            }
        }
    }

    // -----------------------------------------------------------------
    // Prefill
    // -----------------------------------------------------------------
    private suspend fun prefillFromReferral() {
        if (addReferral != null) {
            _state.update {
                it.copy(
                    nameOfOwner = addReferral.NameofOwner ?: "",
                    primaryMobileNo = addReferral.PrimaryMobileNo ?: "",
                    referralId = addReferral.ReferralId ?: 0
                )
            }
            selectDistrict(addReferral.DistrictId, keepBlockGpFromModel = true)
        }
    }

    private suspend fun prefillEditMode(data: TblBeneficiary) {
        _state.update {
            it.copy(
                isEditMode = true,
                uploadUuid = data.uuid.toString(),
                registerDate = data.RegisterDate ?: "",
                alternateMobileNo = data.AlternateMobileNo ?: "",
                village = data.Village ?: "",
                pincode = data.Pincode?.toString() ?: "",
                primaryMobileNo = data.PrimaryMobileNo ?: "",
                nameOfEnterprise = data.NameofEnterprise ?: "",
                nameOfOwner = data.NameofEnterpriseOwner ?: "",
                nameOfGuardian = data.NameofGuardian ?: "",
                nameOfShgMemberInFamily = data.NameofSHGMember ?: "",
                typeOfEnterpriseOther = data.EnterpriseBusinId_other ?: "",
                dgCapacity = data.DGCapacity ?: "",
                dgHours = data.DGYesAverageDailyHours ?: "",
                dob = data.DOB ?: "",
                locationText = data.Location ?: "",
                dgAvgExpense = data.DGAverageExpense ?: "",
                typeOfMotor = data.IfYesTypeofMotor ?: "",
                loadAssessmentKw = data.LoadEnterprisekW ?: "",
                remarks = data.Remarks ?: "",
                monthlyIncome = data.MonthlyBusinessRevenue?.toString() ?: "",
                totalBusinessYears = data.BusinessOperatingHistoryTotalYear?.toInt()?.toString() ?: "",
                businessDays = data.DailyOperatingDays?.toString() ?: "",
                businessHours = data.DailyOperatingHours?.toString() ?: "",
                totalPeople = data.NoofEmployeesRegular?.toString() ?: "",
                paidEmployees = data.NoofPaidEmployees?.toString() ?: "",
                femaleEmployees = data.NoofWomenEmployees?.toString() ?: "",
                businessStartYear = data.BusinessOperatingHistoryYear?.toString() ?: "Select Year",
                gender = data.EnterpriseOwner_Gender,
                dieselGenerator = data.YNDieselGenerator,
                gridConnection = data.YNGridconnection,
                motorAppliances = data.YNMotorAppliances,
                shgMember = data.SHGMember == 1,
                clfName = data.CLF ?: "",
                shgName = data.NameofSHG ?: "",
                voName = data.VO ?: "",
                stateId = data.StateId ?: it.stateId,
                stateName = it.states.firstOrNull { s -> s.first == (data.StateId ?: it.stateId) }?.second ?: it.stateName,
                latitude = data.Latitude ?: "",
                longitude = data.Longitude ?: "",
                photoFileName = data.EnterprisePhotoPath ?: "",
                referralId = data.ReferralId ?: 0,
                selectedBusinessId = data.TypeofEnterpriseBusinId ?: 0,
                selectedBusinessLabel = it.businessTypes.firstOrNull { b -> b.first == data.TypeofEnterpriseBusinId }?.second
                    ?: "Select Type Of Enterprise",
                selectedEnterpriseCategoryId = data.EnterpriseCategory ?: 0,
                selectedEnterpriseCategoryLabel = it.enterpriseCategories.firstOrNull { c -> c.first == data.EnterpriseCategory }?.second
                    ?: "Select Type Of Enterprise Category",
                enterpriseCategoryLocked = false // edit mode me user badal sakta hai
            )
        }

        // Photo optional hai: path khali ho to bitmap load mat karo
        if (!data.EnterprisePhotoPath.isNullOrBlank()) {
            val bmp = fetchImageBase64(data.EnterprisePhotoPath!!)
            _state.update { it.copy(photoBitmap = bmp) }
        }

        selectDistrict(data.DistrictId, presetBlockId = data.BlockId, presetGpId = data.GPId)
    }

    private suspend fun selectDistrict(
        districtId: Int?,
        presetBlockId: Int? = null,
        presetGpId: Int? = null,
        keepBlockGpFromModel: Boolean = false
    ) {
        if (districtId == null || districtId == 0) return
        _state.update { it.copy(districtId = districtId, districtError = null, errors = it.errors - "district") }

        val blockList = repository.getBlocksByDistrict(districtId)
        _state.update { it.copy(blocks = blockList.map { b -> b.BlockId_pk to b.BlockName }) }

        val effectiveBlockId = presetBlockId
            ?: if (keepBlockGpFromModel) addReferral?.BlockId else null

        val blockMatch = blockList.firstOrNull { it.BlockId_pk == effectiveBlockId } ?: return
        _state.update {
            it.copy(blockId = blockMatch.BlockId_pk, blockName = blockMatch.BlockName, blockError = null)
        }

        val gpListLocal = repository.getGPsByBlock(blockMatch.BlockId_pk)
        _state.update { it.copy(gps = gpListLocal.map { g -> g.GPId_pk to g.GPName }) }

        val gpMatch = gpListLocal.firstOrNull { it.GPId_pk == presetGpId } ?: return
        _state.update { it.copy(gpId = gpMatch.GPId_pk, gpName = gpMatch.GPName, gpError = null) }
    }

    // -----------------------------------------------------------------
    // Field handlers
    // -----------------------------------------------------------------
    fun onLocationDetected(lat: String, lng: String, address: String) =
        _state.update { it.copy(latitude = lat, longitude = lng, locationText = address, locationError = null) }

    fun onRegisterDateChanged(date: String) = _state.update { it.copy(registerDate = date, registerDateError = null) }
    fun onDobChanged(date: String) = _state.update { it.copy(dob = date, dobError = null) }
    fun onNameOfOwnerChanged(v: String) = _state.update { it.copy(nameOfOwner = v, nameOfOwnerError = null) }
    fun onGenderChanged(v: String) = _state.update { it.copy(gender = v, errors = it.errors - "gender") }
    fun onNameOfGuardianChanged(v: String) = _state.update { it.copy(nameOfGuardian = v, nameOfGuardianError = null) }
    fun onPrimaryMobileChanged(v: String) = _state.update { it.copy(primaryMobileNo = v, primaryMobileError = null) }
    fun onAlternateMobileChanged(v: String) = _state.update { it.copy(alternateMobileNo = v) }
    fun onVillageChanged(v: String) = _state.update { it.copy(village = v, villageError = null) }
    fun onPincodeChanged(v: String) = _state.update { it.copy(pincode = v, pincodeError = null) }

    fun onDistrictSelected(districtId: Int) {
        viewModelScope.launch { selectDistrict(districtId) }
    }

    fun onBlockSelected(blockId: Int, blockName: String) {
        _state.update {
            it.copy(
                blockId = blockId, blockName = blockName, blockError = null,
                gpId = 0, gpName = "Select GP ▾",
                errors = it.errors - "block"
            )
        }
        viewModelScope.launch {
            val gpListLocal = repository.getGPsByBlock(blockId)
            _state.update { it.copy(gps = gpListLocal.map { g -> g.GPId_pk to g.GPName }) }
        }
    }

    fun onGpSelected(gpId: Int, gpName: String) =
        _state.update { it.copy(gpId = gpId, gpName = gpName, gpError = null, errors = it.errors - "gp") }

    // nameOfShgMemberInFamily yahan clear nahi hota (ye field ab Basic Information me hai)
    fun onShgMemberChanged(isYes: Boolean) = _state.update {
        it.copy(
            shgMember = isYes,
            clfName = "", shgName = "", voName = "",
            clfError = null, shgNameError = null, voError = null,
            errors = it.errors - "shgMember"
        )
    }

    fun onClfNameChanged(v: String) = _state.update { it.copy(clfName = v, clfError = null) }
    fun onVoNameChanged(v: String) = _state.update { it.copy(voName = v, voError = null) }
    fun onShgNameChanged(v: String) = _state.update { it.copy(shgName = v, shgNameError = null) }
    fun onShgMemberInFamilyChanged(v: String) = _state.update { it.copy(nameOfShgMemberInFamily = v, nameOfShgMemberError = null) }

    fun onNameOfEnterpriseChanged(v: String) = _state.update { it.copy(nameOfEnterprise = v, nameOfEnterpriseError = null) }

    fun onBusinessTypeSelected(id: Int, label: String) {
        val other = label.equals("other", true) || label.equals("cowshed / milk / dairy", true)
        val categoryId = typeCategoryMap[id]
        _state.update {
            val cat = it.enterpriseCategories.firstOrNull { c -> c.first == categoryId }
            val catOther = cat?.second.equals("Others", true)
            it.copy(
                selectedBusinessId = id,
                selectedBusinessLabel = label,
                typeOfEnterpriseOtherVisible = other,
                typeOfEnterpriseOtherError = null,

                // Category Type of Enterprise ke EnterpriseCategoryId se auto-set
                selectedEnterpriseCategoryId = cat?.first ?: 0,
                selectedEnterpriseCategoryLabel = cat?.second ?: "Select Type Of Enterprise Category",
                enterpriseCategoryOtherVisible = catOther,
                enterpriseCategoryOther = "",
                enterpriseCategoryOtherError = null,
                // new entry me disabled; edit mode ya map na milne par enabled
                enterpriseCategoryLocked = !it.isEditMode && cat != null,

                errors = it.errors - "businessType" - "enterpriseCategory"
            )
        }
    }

    fun onTypeOfEnterpriseOtherChanged(v: String) = _state.update { it.copy(typeOfEnterpriseOther = v, typeOfEnterpriseOtherError = null) }

    fun onEnterpriseCategorySelected(id: Int, label: String) {
        val other = label.equals("Others", true)
        _state.update {
            it.copy(
                selectedEnterpriseCategoryId = id,
                selectedEnterpriseCategoryLabel = label,
                enterpriseCategoryOtherVisible = other,
                enterpriseCategoryOther = "",
                enterpriseCategoryOtherError = null,
                errors = it.errors - "enterpriseCategory"
            )
        }
    }

    fun onEnterpriseCategoryOtherChanged(v: String) = _state.update { it.copy(enterpriseCategoryOther = v, enterpriseCategoryOtherError = null) }

    fun onGridConnectionChanged(v: String) = _state.update { it.copy(gridConnection = v, errors = it.errors - "gridConnection") }

    fun onDieselGeneratorChanged(v: String) = _state.update {
        it.copy(
            dieselGenerator = v,
            dgHours = if (v == "Yes") it.dgHours else "",
            dgCapacity = if (v == "Yes") it.dgCapacity else "",
            dgAvgExpense = if (v == "Yes") it.dgAvgExpense else "",
            dgHoursError = null, dgCapacityError = null, dgAvgExpenseError = null,
            errors = it.errors - "dieselGenerator"
        )
    }

    fun onDgHoursChanged(v: String) {
        val error = when {
            v.isBlank() -> null
            v.toIntOrNull() == null -> "Please enter a valid number"
            v.toInt() < 0 -> "Hours cannot be negative"
            v.toInt() > 24 -> "Hours cannot exceed 24"
            else -> null
        }
        _state.update { it.copy(dgHours = v, dgHoursError = error) }
    }

    fun onDgCapacityChanged(v: String) = _state.update { it.copy(dgCapacity = v, dgCapacityError = null) }
    fun onDgAvgExpenseChanged(v: String) = _state.update { it.copy(dgAvgExpense = v, dgAvgExpenseError = null) }

    fun onMotorAppliancesChanged(v: String) = _state.update {
        it.copy(
            motorAppliances = v,
            typeOfMotor = if (v == "Yes") it.typeOfMotor else "",
            typeOfMotorError = null,
            errors = it.errors - "motorAppliances"
        )
    }

    fun onTypeOfMotorChanged(v: String) = _state.update { it.copy(typeOfMotor = v, typeOfMotorError = null) }
    fun onMonthlyIncomeChanged(v: String) = _state.update { it.copy(monthlyIncome = v, monthlyIncomeError = null) }

    fun onBusinessStartYearSelected(v: String) =
        _state.update { it.copy(businessStartYear = v, errors = it.errors - "businessStartYear") }

    fun onTotalBusinessYearsChanged(v: String) = _state.update { it.copy(totalBusinessYears = v, totalBusinessYearsError = null) }
    fun onBusinessDaysChanged(v: String) = _state.update { it.copy(businessDays = v, businessDaysError = null) }

    fun onBusinessHoursChanged(v: String) {
        var text = v
        if (text.count { it == '.' } > 1) text = text.dropLast(1)
        if (text.contains(".")) {
            val parts = text.split(".")
            if (parts.size == 2 && parts[1].length > 1) text = text.dropLast(1)
        }
        _state.update { it.copy(businessHours = text, businessHoursError = null) }
    }

    fun onTotalPeopleChanged(v: String) = _state.update { it.copy(totalPeople = v, totalPeopleError = null) }
    fun onPaidEmployeesChanged(v: String) = _state.update { it.copy(paidEmployees = v, paidEmployeesError = null) }
    fun onFemaleEmployeesChanged(v: String) = _state.update { it.copy(femaleEmployees = v, femaleEmployeesError = null) }

    fun onEducationSelected(id: Int?, label: String) {
        val isOther = label == "अन्य औपचारिक शिक्षा"
        _state.update {
            it.copy(
                educationId = id,
                educationLabel = label,
                otherEducationVisible = isOther,
                otherEducation = if (isOther) it.otherEducation else "",
                otherEducationError = null,
                errors = it.errors - "education"
            )
        }
    }

    fun onOtherEducationChanged(v: String) = _state.update { it.copy(otherEducation = v, otherEducationError = null) }
    fun onLoadAssessmentChanged(v: String) = _state.update { it.copy(loadAssessmentKw = v, loadAssessmentError = null) }
    fun onRemarksChanged(v: String) = _state.update { it.copy(remarks = v) }

    fun onPhotoCaptured(fileName: String, bitmap: Bitmap?) =
        _state.update { it.copy(photoFileName = fileName, photoBitmap = bitmap, photoError = null, errors = it.errors - "photo") }

    fun requestCamera() {
        viewModelScope.launch { _events.emit(FormEvent.LaunchCamera) }
    }

    // -----------------------------------------------------------------
    // Validation (photo optional hai, isliye uska check nahi)
    // -----------------------------------------------------------------
    private fun isValidPhoneNumber(phone: String) = phone.length == 10 && phone.all { it.isDigit() }
    private fun isValidPincode(pin: String) = pin.length == 6 && pin.all { it.isDigit() }

    fun validateFields(): Boolean {
        val s = _state.value

        fun fail(update: (FormUiState) -> FormUiState, fieldKey: String, toast: String? = null): Boolean {
            _state.update {
                update(it).copy(errors = if (toast != null) mapOf(fieldKey to toast) else emptyMap())
            }
            viewModelScope.launch {
                toast?.let { _events.emit(FormEvent.Toast(it)) }
                _events.emit(FormEvent.ScrollToField(fieldKey))
            }
            return false
        }

        if (s.registerDate.isBlank()) return fail({ it.copy(registerDateError = "Please select Register Date") }, "registerDate")
        if (s.locationText.isBlank()) return fail({ it.copy(locationError = "Please select location or turn on GPS") }, "location")
        if (s.districtId == 0) return fail({ it.copy(districtError = "Please select a District") }, "district", "Please select a District")
        if (s.blockId == 0) return fail({ it.copy(blockError = "Please select a Block") }, "block", "Please select a Block")
        if (s.gpId == 0) return fail({ it.copy(gpError = "Please select a Gram Panchayat") }, "gp", "Please select a Gram Panchayat")
        if (s.village.isBlank()) return fail({ it.copy(villageError = "Village Name is required") }, "village")
        if (s.shgMember == null) return fail({ it }, "shgMember", "Please select whether the person is a SHG member")

        if (s.shgMember) {
            if (s.clfName.isBlank()) return fail({ it.copy(clfError = "CLF Name is required") }, "clf")
            if (s.voName.isBlank()) return fail({ it.copy(voError = "VO Name is required") }, "vo")
            if (s.shgName.isBlank()) return fail({ it.copy(shgNameError = "SHG Name is required") }, "shgName")
        }

        if (s.nameOfEnterprise.isBlank()) return fail({ it.copy(nameOfEnterpriseError = "Name of Enterprise is required") }, "nameOfEnterprise")
        if (s.selectedBusinessId == 0) return fail({ it }, "businessType", "Select Type of Enterprise")
        if (s.typeOfEnterpriseOtherVisible && s.typeOfEnterpriseOther.isBlank())
            return fail({ it.copy(typeOfEnterpriseOtherError = "Please enter the type of enterprise") }, "typeOfEnterpriseOther")

        if (s.selectedEnterpriseCategoryId == 0) return fail({ it }, "enterpriseCategory", "Select Type of Enterprise Category")
        if (s.enterpriseCategoryOtherVisible && s.enterpriseCategoryOther.isBlank())
            return fail({ it.copy(enterpriseCategoryOtherError = "Please enter enterprise category") }, "enterpriseCategoryOther")

        if (s.shgMember == true && s.nameOfShgMemberInFamily.isBlank())
            return fail({ it.copy(nameOfShgMemberError = "Name of SHG Member in family is required") }, "shgMemberFamily")

        if (s.nameOfOwner.isBlank()) return fail({ it.copy(nameOfOwnerError = "Owner Name is required") }, "nameOfOwner")
        if (s.gender == null) return fail({ it }, "gender", "Select Gender")
        if (s.dob.isBlank()) return fail({ it.copy(dobError = "Date of Birth is required") }, "dob")
        if (s.nameOfGuardian.isBlank()) return fail({ it.copy(nameOfGuardianError = "Guardian Name is required") }, "nameOfGuardian")

        if (s.primaryMobileNo.isBlank()) return fail({ it.copy(primaryMobileError = "Primary Mobile Number is required") }, "primaryMobile")
        if (!isValidPhoneNumber(s.primaryMobileNo)) return fail({ it.copy(primaryMobileError = "Enter valid 10 digit mobile number") }, "primaryMobile")

        if (s.pincode.isBlank()) return fail({ it.copy(pincodeError = "Pin Code is required") }, "pincode")
        if (!isValidPincode(s.pincode)) return fail({ it.copy(pincodeError = "PIN code must be exactly 6 digits") }, "pincode")

        if (s.gridConnection == null) return fail({ it }, "gridConnection", "Please select Grid Connection option")

        if (s.dieselGenerator == null) return fail({ it }, "dieselGenerator", "Please select DG Set Usage")
        if (s.dieselGenerator == "Yes") {
            if (s.dgHours.isBlank()) return fail({ it.copy(dgHoursError = "Enter daily hours of DG operation") }, "dgHours")
            if (s.dgHoursError != null) return fail({ it }, "dgHours")
            if (s.dgCapacity.isBlank()) return fail({ it.copy(dgCapacityError = "Enter DG set capacity") }, "dgCapacity")
            if (s.dgAvgExpense.isBlank()) return fail({ it.copy(dgAvgExpenseError = "Enter average diesel expense in a year") }, "dgAvgExpense")
        }

        if (s.motorAppliances == null) return fail({ it }, "motorAppliances", "Please select Motor Appliances usage")
        if (s.motorAppliances == "Yes" && s.typeOfMotor.isBlank())
            return fail({ it.copy(typeOfMotorError = "Enter type of motor") }, "typeOfMotor")

        if (s.monthlyIncome.isBlank()) return fail({ it.copy(monthlyIncomeError = "यह फ़ील्ड अनिवार्य है") }, "monthlyIncome")
        if (s.businessStartYear == "Select Year") return fail({ it }, "businessStartYear", "कृपया बिज़नेस शुरू करने का वर्ष चुनें")

        val yearsText = s.totalBusinessYears.trim()
        if (yearsText.isEmpty()) return fail({ it.copy(totalBusinessYearsError = "यह फ़ील्ड अनिवार्य है") }, "totalBusinessYears")
        val years = yearsText.toIntOrNull()
            ?: return fail({ it.copy(totalBusinessYearsError = "कृपया सही संख्या दर्ज करें") }, "totalBusinessYears")
        if (years > 100) return fail({ it.copy(totalBusinessYearsError = "कृपया 100 से कम वर्ष दर्ज करें") }, "totalBusinessYears")

        val days = s.businessDays.trim().toIntOrNull()
            ?: return fail({ it.copy(businessDaysError = "कृपया सही संख्या दर्ज करें") }, "businessDays")
        if (days !in 0..7) return fail({ it.copy(businessDaysError = "मान्य मान 0 से 7 के बीच दर्ज करें") }, "businessDays")

        val hoursText = s.businessHours.trim()
        if (hoursText.isEmpty()) return fail({ it.copy(businessHoursError = "कृपया घंटे दर्ज करें") }, "businessHours")
        val hours = hoursText.toDoubleOrNull()
            ?: return fail({ it.copy(businessHoursError = "कृपया सही संख्या दर्ज करें") }, "businessHours")
        if (hours <= 0 || hours > 24) return fail({ it.copy(businessHoursError = "कृपया 1 से 24 घंटे के बीच मान दर्ज करें") }, "businessHours")

        if (s.totalPeople.isBlank()) return fail({ it.copy(totalPeopleError = "यह फ़ील्ड अनिवार्य है") }, "totalPeople")
        if (s.paidEmployees.isBlank()) return fail({ it.copy(paidEmployeesError = "यह फ़ील्ड अनिवार्य है") }, "paidEmployees")
        if (s.femaleEmployees.isBlank()) return fail({ it.copy(femaleEmployeesError = "यह फ़ील्ड अनिवार्य है") }, "femaleEmployees")

        if (s.educationLabel == "शिक्षा स्तर चुनें") return fail({ it }, "education", "कृपया शिक्षा स्तर चुनें")
        if (s.educationLabel == "अन्य औपचारिक शिक्षा" && s.otherEducation.isBlank())
            return fail({ it.copy(otherEducationError = "कृपया अन्य शिक्षा दर्ज करें") }, "otherEducation")

        if (s.loadAssessmentKw.isBlank()) return fail({ it.copy(loadAssessmentError = "Please enter technical load assessment") }, "loadAssessment")

        return true
    }

    // -----------------------------------------------------------------
    // buildBeneficiary (hataye hue fields ko empty/default value jaati hai)
    // -----------------------------------------------------------------
    private fun buildBeneficiary(): TblBeneficiary {
        val s = _state.value
        return TblBeneficiary(
            Age = "",
            AlternateMobileNo = s.alternateMobileNo,
            BlockId = s.blockId,
            CLF = s.clfName,
            CaptureDate = formatDate(Date().toString()),
            CategoryBusinessInstallationId = 0,
            CreatedBy = Prefs.getString("userId"),
            CreatedOn = formatDate(Date().toString()),
            DGCapacity = s.dgCapacity,
            DGYesAverageDailyHours = s.dgHours,
            DOB = s.dob,
            DistrictId = s.districtId,
            EnterpriseBusinId_other = s.typeOfEnterpriseOther,
            EnterpriseOwner_Gender = s.gender ?: "Female",
            EnterprisePhotoPath = s.photoFileName, // optional: "" ho sakta hai
            GPId = s.gpId,
            Guardian_Gender = "",
            ISMobile = "1",
            IsActive = true,
            IsSamePrimayMobileNo = false,
            Latitude = s.latitude,
            Location = s.locationText,
            Longitude = s.longitude,
            NameofEnterprise = s.nameOfEnterprise,
            NameofEnterpriseOwner = s.nameOfOwner,
            NameofGuardian = s.nameOfGuardian,
            NameofSHG = s.shgName,
            NameofSHGMember = s.nameOfShgMemberInFamily,
            NatureofSpaceId = 0,
            NatureofSpace_other = "",
            OtherSourceEnergyMachineId = "",
            Pincode = s.pincode.toIntOrNull() ?: 0,
            PrimaryMobileNo = s.primaryMobileNo,
            Selection_RegCode = "",
            SiteAddress1st = "",
            SiteAddress2nd = "",
            SolarInstallationId = 0,
            SpaceAvailableId = 0,
            SpaceAvailable_Area = "",
            StateId = s.stateId,
            SynDate = "",
            Temp_RegCode = "",
            TypeofEnterpriseBusinId = s.selectedBusinessId,
            TypeofRelative = 0,
            VO = s.voName,
            Village = s.village,
            WhatsAppMobileNo = "",
            YNDieselGenerator = s.dieselGenerator ?: "No",
            YNFinancialSupport = "No",
            YNGovtSchemessubsidy = "No",
            YNGridconnection = s.gridConnection ?: "No",
            YNMotorAppliances = s.motorAppliances ?: "No",
            YearOfSHG = "",
            uuid = s.uploadUuid,
            isExported = 0,
            DGAverageExpense = s.dgAvgExpense,
            IfYesTypeofMotor = s.typeOfMotor,
            isExportedImage = 0,
            ReferralId = s.referralId,
            SHGMember = if (s.shgMember == true) 1 else 0,
            IfYesSHGMISCode = "",
            SHGReceivedRFFund = "",
            SHGReceivedCIFFund = "",
            RepaymentHappening = "",
            BankLinkageDone = "",
            RegisterDate = s.registerDate,
            YesNoEnterprisePwD = null,
            MonthlyBusinessRevenue = s.monthlyIncome.trim().toFloatOrNull(),
            BusinessOperatingHistoryYear = s.businessStartYear.takeIf { it != "Select Year" }?.toIntOrNull(),
            BusinessOperatingHistoryTotalYear = s.totalBusinessYears.trim().toFloatOrNull(),
            DailyOperatingDays = s.businessDays.trim().toIntOrNull(),
            DailyOperatingHours = s.businessHours.trim().toFloatOrNull(),
            NoofEmployeesRegular = s.totalPeople.trim().toIntOrNull(),
            NoofPaidEmployees = s.paidEmployees.trim().toIntOrNull(),
            NoofWomenEmployees = s.femaleEmployees.trim().toIntOrNull(),
            EducationalAttainmentId = s.educationId,
            OtherEducationalAttainment = s.otherEducation,
            YesNameofscheme = "",
            EnterpriseCategory = s.selectedEnterpriseCategoryId,
            EnterpriseCategoryOther = s.enterpriseCategoryOther,
            LoadEnterprisekW = s.loadAssessmentKw,
            Remarks = s.remarks
        )
    }

    private fun formatDate(inputDate: String): String {
        val inputFormat = SimpleDateFormat("EEE MMM dd HH:mm:ss z yyyy", Locale.ENGLISH)
        val outputFormat = SimpleDateFormat("MMM dd, yyyy hh:mm:ss a", Locale.ENGLISH)
        return try {
            outputFormat.format(inputFormat.parse(inputDate)!!)
        } catch (e: Exception) {
            "Invalid Date"
        }
    }

    // -----------------------------------------------------------------
    // Save / Save & Sync
    // -----------------------------------------------------------------
    fun onSaveClicked() {
        if (!validateFields()) return
        val beneficiary = buildBeneficiary()
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveBeneficery(beneficiary)
            withContext(Dispatchers.Main) {
                _state.update { it.copy(isSaving = false, finished = true) }
                _events.emit(FormEvent.Toast("Data saved successfully!"))
                _events.emit(FormEvent.Finish)
            }
        }
    }

    fun onSaveAndSyncClicked() {
        if (!validateFields()) return
        val beneficiary = buildBeneficiary()
        _state.update { it.copy(isUploading = true) }

        viewModelScope.launch(Dispatchers.IO) {
            repository.saveBeneficery(beneficiary)
            val context = getApplication<Application>()

            if (!NetworkUtils.isNetworkAvailable(context)) {
                withContext(Dispatchers.Main) {
                    _state.update { it.copy(isUploading = false) }
                    _events.emit(FormEvent.Toast("You don't have internet connection, data saved locally. Please upload later from list."))
                    _events.emit(FormEvent.Finish)
                }
                return@launch
            }

            val beneficiaryList = arrayListOf(beneficiary)
            val jsonData = Gson().toJson(UploadResponse(tbl_Beneficiary = beneficiaryList))
            saveTextLocally(jsonData, "beneficiary_data.json")

            try {
                val response = RetrofitClient.instance.uploadBeneficiaryData(
                    Prefs.getString("username"),
                    Prefs.getString("password"),
                    getVersionReturn(),
                    jsonData
                ).execute()

                if (response.isSuccessful) {
                    val responseBody = response.body()
                    if (responseBody?.message?.contains("Success") == true) {
                        val photoPath = beneficiary.EnterprisePhotoPath
                        if (!photoPath.isNullOrEmpty()) {
                            withContext(Dispatchers.Main) {
                                _events.emit(FormEvent.Toast("Data uploaded successfully, now uploading image..."))
                            }
                            val imageBase64 = fetchImageFromSDCard(photoPath)
                            if (imageBase64.isNotEmpty()) {
                                val imageResponse = RetrofitClient.instance.uploadEnterpriseImage(
                                    ImageUploadModel(
                                        getVersionReturn(),
                                        imageBase64,
                                        beneficiary.uuid!!,
                                        "png"
                                    )
                                ).execute()

                                if (imageResponse.isSuccessful && imageResponse.body()?.Table?.get(0)?.statuscode == "200") {
                                    repository.updateIsExported(beneficiary.uuid, 1)
                                    withContext(Dispatchers.Main) {
                                        _events.emit(FormEvent.Toast("Image uploaded successfully!"))
                                        _events.emit(FormEvent.Finish)
                                    }
                                } else {
                                    withContext(Dispatchers.Main) {
                                        _events.emit(FormEvent.Toast("Image upload failed: ${imageResponse.errorBody()?.string()}"))
                                        _events.emit(FormEvent.Finish)
                                    }
                                }
                            } else {
                                withContext(Dispatchers.Main) {
                                    _events.emit(FormEvent.Toast("Failed to encode image!"))
                                    _events.emit(FormEvent.Finish)
                                }
                            }
                        } else {
                            // Photo nahi hai (optional) -> data upload ho gaya, bas exported mark karo
                            repository.updateIsExported(beneficiary.uuid.toString(), 1)
                            withContext(Dispatchers.Main) {
                                _events.emit(FormEvent.Toast("Data uploaded successfully!"))
                                _events.emit(FormEvent.Finish)
                            }
                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            _events.emit(FormEvent.Toast("Data upload failed: ${responseBody?.message ?: "Unknown error"}"))
                            _events.emit(FormEvent.Finish)
                        }
                    }
                } else {
                    val errorResponse = response.errorBody()?.string()
                    withContext(Dispatchers.Main) {
                        _events.emit(FormEvent.Toast("Server error: ${errorResponse ?: "Unknown error"}"))
                        _events.emit(FormEvent.Finish)
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _events.emit(FormEvent.Toast("Error uploading data: ${e.message}, Data saved locally"))
                    _events.emit(FormEvent.Finish)
                }
            } finally {
                withContext(Dispatchers.Main) { _state.update { it.copy(isUploading = false) } }
            }
        }
    }

    private fun getVersionReturn(): String {
        val context = getApplication<Application>()
        return try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName.toString()
        } catch (e: Exception) {
            "Unknown Version"
        }
    }

    private fun saveTextLocally(textData: String, fileName: String) {
        try {
            val context = getApplication<Application>()
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
            val file = File(dir, fileName)
            file.writeText(textData, Charsets.UTF_8)
            Log.d("TXT_SAVE", "TXT saved at: ${file.absolutePath}")
        } catch (e: Exception) {
            Log.e("TXT_SAVE_ERROR", "Error saving TXT: ${e.message}")
        }
    }

    /** File pehle hi <1MB hai (badi ho to ImageUtils khud compress kar deta hai), seedha base64. */
    private suspend fun fetchImageFromSDCard(imageName: String): String = withContext(Dispatchers.IO) {
        val file = PersistentImageStore.getFile(getApplication(), imageName) ?: return@withContext ""
        ImageUtils.fileToBase64(file.absolutePath)
    }

    private fun fetchImageBase64(imageName: String): Bitmap? {
        val imgFile = PersistentImageStore.getFile(getApplication(), imageName) ?: return null
        return ImageUtils.decodeSampledBitmap(imgFile.absolutePath, 1024, 1024)
            ?.let { ImageUtils.rotateByExif(imgFile.absolutePath, it) }
    }

    // -----------------------------------------------------------------
    // Factory
    // -----------------------------------------------------------------
    class Factory(
        private val application: Application,
        private val repository: Repository,
        private val rawResources: FormRawResources,
        private val addReferral: AddRefferalSaveModel?,
        private val editData: TblBeneficiary?
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FormViewModelNewBihar(application, repository, rawResources, addReferral, editData) as T
        }
    }
}