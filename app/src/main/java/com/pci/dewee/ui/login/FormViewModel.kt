/*

package com.pci.dewee.ui.login

import android.app.Application
import android.graphics.Bitmap
import android.os.Environment
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.pci.dewee.ui.data.network.RetrofitClient
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.refral.AddRefferalSaveModel
import com.pci.dewee.utill.NetworkUtils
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
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class FormUiState(
    val language: String = "Hindi",
    val isEditMode: Boolean = false,
    val uploadUuid: String = "",
    val referralId: Int = 0,

    *//*

*/
/** API fieldName -> selected language ka final label. *//*
*/
/*

    val labels: Map<String, String> = emptyMap(),

    *//*

*/
/** Inline errors for fields that have no dedicated *Error property (dropdowns, radios). Key = fieldKey. *//*
*/
/*

    val errors: Map<String, String> = emptyMap(),

    val latitude: String = "",
    val longitude: String = "",
    val locationText: String = "",
    val locationError: String? = null,

    val registerDate: String = "",
    val registerDateError: String? = null,
    val nameOfOwner: String = "",
    val nameOfOwnerError: String? = null,
    val gender: String? = null,
    val dob: String = "",
    val dobError: String? = null,
    val nameOfGuardian: String = "",
    val nameOfGuardianError: String? = null,
    val guardianGender: String? = null,
    val primaryMobileNo: String = "",
    val primaryMobileError: String? = null,
    val alternateMobileNo: String = "",
    val whatsAppSameAsPrimary: Boolean = false,
    val whatsAppMobileNo: String = "",

    val stateId: Int = 0,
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

    val shgMember: Boolean? = null,
    val clfName: String = "",
    val clfError: String? = null,
    val shgName: String = "",
    val shgNameError: String? = null,
    val shgYear: String = "",
    val shgYearError: String? = null,
    val nameOfShgMemberInFamily: String = "",
    val nameOfShgMemberError: String? = null,
    val voName: String = "",
    val voError: String? = null,
    val shgReceivedRfFund: String? = null,
    val bankLinkageDone: String? = null,
    val bankLinkageError: String? = null,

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
    *//*

*/
/** true => category Type of Enterprise se auto-set hai aur user badal nahi sakta. *//*
*/
/*

    val enterpriseCategoryLocked: Boolean = false,

    val typeOfBusinessInstallId: Int = 0,
    val typeOfBusinessInstallLabel: String = "Select Business installation",

    val spaceAvailableId: Int = 0,
    val spaceAvailableLabel: String = "Select Item",
    val spaceAvailableArea: String = "",
    val spaceAvailableAreaError: String? = null,

    val natureOfSpaceId: Int = 0,
    val natureOfSpaceLabel: String = "Select Item",
    val natureOfSpaceOther: String = "",
    val natureOfSpaceOtherVisible: Boolean = false,
    val natureOfSpaceOtherError: String? = null,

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

    val solarScheme: String? = null,
    val schemeName: String = "",
    val schemeNameError: String? = null,

    val solarInstallationId: Int = 0,
    val solarInstallationLabel: String = "Select Item",

    val financialSupport: String? = null,
    val enterprisePwD: String? = null,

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

    val educationId: Int? = null,
    val educationLabel: String = "शिक्षा स्तर चुनें",
    val otherEducation: String = "",
    val otherEducationVisible: Boolean = false,
    val otherEducationError: String? = null,

    val loadAssessmentKw: String = "",
    val loadAssessmentError: String? = null,
    val remarks: String = "",

    val photoFileName: String = "",
    val photoBitmap: Bitmap? = null,
    val photoError: String? = null,

    val languages: List<String> = listOf("Hindi", "English", "Odisha","Marathi"),
    val businessTypes: List<Pair<Int, String>> = emptyList(),
    val enterpriseCategories: List<Pair<Int, String>> = emptyList(),
    val businessInstallations: List<Pair<Int, String>> = emptyList(),
    val natureOfSpaceOptions: List<Pair<Int, String>> = emptyList(),
    val solarInstallationOptions: List<Pair<Int, String>> = emptyList(),
    val spaceAvailableOptions: List<Pair<Int, String>> = emptyList(),
    val educationOptions: List<Pair<Int?, String>> = emptyList(),
    val yearOptions: List<String> = emptyList(),
    val districts: List<Pair<Int, String>> = emptyList(),
    val blocks: List<Pair<Int, String>> = emptyList(),
    val gps: List<Pair<Int, String>> = emptyList(),
    val states: List<Pair<Int, String>> = emptyList(),
    val stateName: String = "Bihar",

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

*//*

*/
/** Raw-JSON asset ids, injected so this file has no compile-time dependency on your R class. *//*
*/
/*

data class FormRawResources(
    val businessInstallationJson: Int,
    val natureSpaceJson: Int,
    val solarInstallationJson: Int,
    val spaceAvailableJson: Int
)

class FormViewModel(
    application: Application,
    private val repository: Repository,
    private val rawResources: FormRawResources,
    private val addReferral: AddRefferalSaveModel?,
    private val editData: TblBeneficiary?
) : AndroidViewModel(application) {

    // BusinessType_Id -> EnterpriseCategoryId
    private var typeCategoryMap: Map<Int, Int> = emptyMap()

    private val _state = MutableStateFlow(FormUiState(isEditMode = editData != null))
    val state: StateFlow<FormUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<FormEvent>()
    val events: SharedFlow<FormEvent> = _events.asSharedFlow()

    private var cachedLanguageJson: JSONArray? = null

    init {
        _state.update {
            it.copy(uploadUuid = editData?.uuid?.toString() ?: UUID.randomUUID().toString())
        }
        loadYearOptions()
        viewModelScope.launch {
            loadReferenceData()
            loadEducationOptions()
            prefillFromReferralOrEdit()
            editData?.let { prefillEditMode(it) }
        }
        loadLanguagePreferenceAndLabels()
    }

    // -----------------------------------------------------------------
    // Reference data
    // -----------------------------------------------------------------
    private suspend fun loadReferenceData() {
        val businessTypes = repository.getAllTypeOfEnterPrise()
        val enterpriseCategories = repository.getAllEnterpriseCategory()
        val businessInstallations = readRawList<BusinessInstallation>(rawResources.businessInstallationJson)
        val natureOfSpace = readRawList<NatureSpace>(rawResources.natureSpaceJson)
        val solarInstallations = readRawList<SolarInstallation>(rawResources.solarInstallationJson)
        val spaceAvailable = readRawList<SpaceAvailable>(rawResources.spaceAvailableJson)
        val districts = repository.getDistrictsByState()
        val states = repository.getAllStates()

        // Type of Enterprise -> Category mapping (category auto-set ke liye)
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
                businessInstallations = businessInstallations.map { b -> b.BusinessInstallation_Id to b.BusinessInstallationInEng },
                natureOfSpaceOptions = natureOfSpace.map { n -> n.NatureSpace_Id to n.NatureSpaceInEng },
                solarInstallationOptions = solarInstallations.map { sVal -> sVal.SolarInstallation_Id to sVal.SolarInstallationInEng },
                spaceAvailableOptions = spaceAvailable.map { sp -> sp.SpaceAvailable_Id to sp.SpaceAvailableInEng },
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
    // Language / labels
    // -----------------------------------------------------------------
    private fun loadLanguagePreferenceAndLabels() {
        viewModelScope.launch {
            val user = repository.getUser()
            val lang = user?.Language ?: "Hindi"
            _state.update { it.copy(language = lang) }
            loadLabelsAndBind(lang)
        }
    }

    *//*

*/
/** Dropdown se language badalne par. Cache hai to turant badalta hai. *//*
*/
/*

    fun onLanguageSelected(language: String) {
        Prefs.putString("language", language)
        _state.update { it.copy(language = language) }
        if (cachedLanguageJson != null) applyLabels(language) else loadLabelsAndBind(language)
    }

    *//*

*/
/** BeneficiaryDataBinder wala logic: JSON se selected language ka final label banata hai. *//*
*/
/*

    private fun applyLabels(language: String) {
        val arr = cachedLanguageJson ?: return
        val map = mutableMapOf<String, String>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val key = obj.keys().next()
            val data = obj.getJSONObject(key)
            val english = data.optString("English", "").takeIf { it != "null" }.orEmpty()
            val hindi = data.optString("Hindi", "").takeIf { it != "null" }.orEmpty()
            val odisha = data.optString("Odisha", "").takeIf { it != "null" }.orEmpty()
            val marathi = data.optString("Marathi", "").takeIf { it != "null" }.orEmpty()

            val label = when (language) {
                "Hindi" -> if (hindi.isNotEmpty() && english.isNotEmpty()) "$english / $hindi" else hindi.ifEmpty { english }
                "English" -> english
                "Odisha" -> if (odisha.isNotEmpty() && english.isNotEmpty()) "$english / $odisha" else odisha.ifEmpty { english }
                "Marathi" -> if (marathi.isNotEmpty() && english.isNotEmpty()) "$english / $marathi" else marathi.ifEmpty { english }
                else -> english
            }
            if (label.isNotBlank()) map[key] = label
        }
        _state.update { it.copy(labels = map) }

        Log.d("LABELS", "lang=$language total=${map.size} " +
                "year=${map["BusinessOperatingHistoryYear"]} | " +
                "totalYears=${map["BusinessOperatingHistoryTotalYear"]} | " +
                "days=${map["DailyOperatingDays"]} | " +
                "hours=${map["DailyOperatingHours"]}")
    }

    private fun loadLabelsAndBind(language: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (NetworkUtils.isNetworkAvailable(getApplication())) {
                    val response = repository.getBeneficiaryModel(language)
                    if (response.Success) {
                        Log.d("LABELS", "source=API lang=$language")
                        saveApiDataToRoom(response.Data)
                        cachedLanguageJson = convertToJsonArray(response.Data)
                        applyLabels(language)
                    } else {
                        Log.d("LABELS", "source=ROOM (Success=false) lang=$language")
                        loadFromRoom(language)
                    }
                } else {
                    Log.d("LABELS", "source=ROOM (no network) lang=$language")
                    loadFromRoom(language)
                }
            } catch (e: Exception) {
                Log.e("LABELS", "source=ROOM (exception) lang=$language", e)
                loadFromRoom(language)
            }
        }
    }

    private suspend fun loadFromRoom(language: String) {
        val roomData = repository.getAllFields()
        if (roomData.isNotEmpty()) {
            cachedLanguageJson = roomDataToJsonArray(roomData)
            applyLabels(language)
        } else {
            _events.emit(FormEvent.Toast("No Offline Data Found"))
        }
    }

    private suspend fun saveApiDataToRoom(response: List<Map<String, LanguageLabel>>) {
        val list = mutableListOf<BeneficiaryFieldEntity>()
        response.forEach { map ->
            map.forEach { (key, value) ->
                list.add(
                    BeneficiaryFieldEntity(
                        fieldName = key,
                        englishLabel = value.English ?: "",
                        hindiLabel = value.Hindi ?: "",
                        odishaLabel = value.Odisha ?: "",
                        karnatakLabel = value.Karnatak ?: "",
                        marathiLabel = value.Marathi ?: ""
                    )
                )
            }
        }
        repository.deleteAllFields()
        repository.insertAllFields(list)
    }

    private fun roomDataToJsonArray(list: List<BeneficiaryFieldEntity>): JSONArray {
        val jsonArray = JSONArray()
        list.forEach { item ->
            val inner = JSONObject().apply {
                put("English", item.englishLabel)
                put("Hindi", item.hindiLabel)
                put("Odisha", item.odishaLabel)
                put("Karnataka", item.karnatakLabel)
                put("Marathi", item.marathiLabel)
            }
            jsonArray.put(JSONObject().put(item.fieldName, inner))
        }
        return jsonArray
    }

    private fun convertToJsonArray(response: List<Map<String, LanguageLabel>>): JSONArray {
        val jsonArray = JSONArray()
        response.forEach { map ->
            val obj = JSONObject()
            map.forEach { (key, value) ->
                val inner = JSONObject().apply {
                    put("Hindi", value.Hindi)
                    put("English", value.English)
                    put("Odisha", value.Odisha)
                    put("Karnataka", value.Karnatak)
                    put("Marathi", value.Marathi)
                }
                obj.put(key, inner)
            }
            jsonArray.put(obj)
        }
        return jsonArray
    }

    // -----------------------------------------------------------------
    // Prefill
    // -----------------------------------------------------------------
    private suspend fun prefillFromReferralOrEdit() {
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
                natureOfSpaceOther = data.NatureofSpace_other ?: "",
                dgCapacity = data.DGCapacity ?: "",
                dgHours = data.DGYesAverageDailyHours ?: "",
                dob = data.DOB ?: "",
                locationText = data.Location ?: "",
                spaceAvailableArea = data.SpaceAvailable_Area ?: "",
                dgAvgExpense = data.DGAverageExpense ?: "",
                typeOfMotor = data.IfYesTypeofMotor ?: "",
                whatsAppMobileNo = data.WhatsAppMobileNo ?: "",
                loadAssessmentKw = data.LoadEnterprisekW ?: "",
                remarks = data.Remarks ?: "",
                monthlyIncome = data.MonthlyBusinessRevenue?.toString() ?: "",
                totalBusinessYears = data.BusinessOperatingHistoryTotalYear?.toInt()?.toString() ?: "",
                businessDays = data.DailyOperatingDays?.toString() ?: "",
                businessHours = data.DailyOperatingHours?.toString() ?: "",
                totalPeople = data.NoofEmployeesRegular?.toString() ?: "",
                paidEmployees = data.NoofPaidEmployees?.toString() ?: "",
                femaleEmployees = data.NoofWomenEmployees?.toString() ?: "",
                enterprisePwD = data.YesNoEnterprisePwD,
                businessStartYear = data.BusinessOperatingHistoryYear?.toString() ?: "Select Year",
                gender = data.EnterpriseOwner_Gender,
                guardianGender = data.Guardian_Gender,
                dieselGenerator = data.YNDieselGenerator,
                financialSupport = data.YNFinancialSupport,
                solarScheme = data.YNGovtSchemessubsidy,
                schemeName = data.YesNameofscheme ?: "",
                gridConnection = data.YNGridconnection,
                motorAppliances = data.YNMotorAppliances,
                shgMember = data.SHGMember == 1,
                clfName = data.CLF ?: "",
                shgName = data.NameofSHG ?: "",
                voName = data.VO ?: "",
                shgYear = data.YearOfSHG ?: "",
                shgReceivedRfFund = data.SHGReceivedRFFund,
                bankLinkageDone = data.BankLinkageDone,
                stateId = data.StateId ?: it.stateId,
                stateName = it.states.firstOrNull { s -> s.first == (data.StateId ?: it.stateId) }?.second ?: it.stateName,
                latitude = data.Latitude ?: "",
                longitude = data.Longitude ?: "",
                whatsAppSameAsPrimary = data.PrimaryMobileNo != null && data.PrimaryMobileNo == data.WhatsAppMobileNo,
                photoFileName = data.EnterprisePhotoPath ?: "",
                referralId = data.ReferralId ?: 0,
                selectedBusinessId = data.TypeofEnterpriseBusinId ?: 0,
                selectedBusinessLabel = it.businessTypes.firstOrNull { b -> b.first == data.TypeofEnterpriseBusinId }?.second
                    ?: "Select Type Of Enterprise",
                selectedEnterpriseCategoryId = data.EnterpriseCategory ?: 0,
                selectedEnterpriseCategoryLabel = it.enterpriseCategories.firstOrNull { c -> c.first == data.EnterpriseCategory }?.second
                    ?: "Select Type Of Enterprise Category",
                // saved category ho to disabled; Type of Enterprise badalne par auto-update hogi
                enterpriseCategoryLocked = (data.EnterpriseCategory ?: 0) != 0,
                natureOfSpaceId = data.NatureofSpaceId ?: 0,
                natureOfSpaceLabel = it.natureOfSpaceOptions.firstOrNull { n -> n.first == data.NatureofSpaceId }?.second
                    ?: "Select Item",
                solarInstallationId = data.SolarInstallationId ?: 0,
                solarInstallationLabel = it.solarInstallationOptions.firstOrNull { sVal -> sVal.first == data.SolarInstallationId }?.second
                    ?: "Select Item",
                spaceAvailableId = data.SpaceAvailableId ?: 0,
                spaceAvailableLabel = it.spaceAvailableOptions.firstOrNull { sp -> sp.first == data.SpaceAvailableId }?.second
                    ?: "Select Item",
                typeOfBusinessInstallId = data.CategoryBusinessInstallationId ?: 0,
                typeOfBusinessInstallLabel = it.businessInstallations.firstOrNull { b -> b.first == data.CategoryBusinessInstallationId }?.second
                    ?: "Select Business installation"
            )
        }

        val bmp = fetchImageBase64(data.EnterprisePhotoPath.toString())
        _state.update { it.copy(photoBitmap = bmp) }

        selectDistrict(data.DistrictId, presetBlockId = data.BlockId, presetGpId = data.GPId)
    }

    *//*

*/
/** Loads blocks for a district and (optionally) preselects a block + GP, e.g. for edit mode. *//*
*/
/*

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
    // Field update handlers — called from Compose
    // -----------------------------------------------------------------
    fun onLocationDetected(lat: String, lng: String, address: String) =
        _state.update { it.copy(latitude = lat, longitude = lng, locationText = address, locationError = null) }

    fun onRegisterDateChanged(date: String) = _state.update { it.copy(registerDate = date, registerDateError = null) }
    fun onDobChanged(date: String) = _state.update { it.copy(dob = date, dobError = null) }
    fun onNameOfOwnerChanged(v: String) = _state.update { it.copy(nameOfOwner = v, nameOfOwnerError = null) }
    fun onGenderChanged(v: String) = _state.update { it.copy(gender = v, errors = it.errors - "gender") }
    fun onNameOfGuardianChanged(v: String) = _state.update { it.copy(nameOfGuardian = v, nameOfGuardianError = null) }
    fun onGuardianGenderChanged(v: String) = _state.update { it.copy(guardianGender = v, errors = it.errors - "guardianGender") }

    fun onPrimaryMobileChanged(v: String) = _state.update {
        it.copy(
            primaryMobileNo = v,
            primaryMobileError = null,
            whatsAppMobileNo = if (it.whatsAppSameAsPrimary) v else it.whatsAppMobileNo
        )
    }

    fun onAlternateMobileChanged(v: String) = _state.update { it.copy(alternateMobileNo = v) }

    fun onWhatsAppSameAsPrimaryChanged(checked: Boolean) = _state.update {
        it.copy(whatsAppSameAsPrimary = checked, whatsAppMobileNo = if (checked) it.primaryMobileNo else "")
    }

    fun onWhatsAppMobileChanged(v: String) = _state.update { it.copy(whatsAppMobileNo = v) }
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

    fun onShgMemberChanged(isYes: Boolean) = _state.update {
        it.copy(
            shgMember = isYes,
            clfName = "", shgName = "", voName = "", shgYear = "",
            shgReceivedRfFund = null, bankLinkageDone = null,
            clfError = null, shgNameError = null, voError = null, shgYearError = null,
            errors = it.errors - "shgMember"
        )
    }

    fun onClfNameChanged(v: String) = _state.update { it.copy(clfName = v, clfError = null) }
    fun onShgNameChanged(v: String) = _state.update { it.copy(shgName = v, shgNameError = null) }
    fun onShgMemberInFamilyChanged(v: String) = _state.update { it.copy(nameOfShgMemberInFamily = v, nameOfShgMemberError = null) }
    fun onVoNameChanged(v: String) = _state.update { it.copy(voName = v, voError = null) }

    fun onShgYearChanged(v: String) {
        // Don't show "required/4 digits" while the user is still typing; only flag clearly invalid years once 4 digits are in.
        val error = if (v.length == 4) validateSHGYear(v).second else null
        _state.update { it.copy(shgYear = v, shgYearError = error) }
    }

    fun onRfFundChanged(v: String) = _state.update { it.copy(shgReceivedRfFund = v) }
    fun onBankLinkageChanged(v: String) = _state.update { it.copy(bankLinkageDone = v, bankLinkageError = null, errors = it.errors - "bankLinkage") }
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

                // Category, Type of Enterprise ke EnterpriseCategoryId se auto-set
                selectedEnterpriseCategoryId = cat?.first ?: 0,
                selectedEnterpriseCategoryLabel = cat?.second ?: "Select Type Of Enterprise Category",
                enterpriseCategoryOtherVisible = catOther,
                enterpriseCategoryOther = "",
                enterpriseCategoryOtherError = null,
                // map me category mili to disabled, warna user khud chun sakta hai
                enterpriseCategoryLocked = cat != null,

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

    fun onBusinessInstallSelected(id: Int, label: String) =
        _state.update { it.copy(typeOfBusinessInstallId = id, typeOfBusinessInstallLabel = label, errors = it.errors - "businessInstall") }

    fun onSpaceAvailableSelected(id: Int, label: String) =
        _state.update { it.copy(spaceAvailableId = id, spaceAvailableLabel = label, errors = it.errors - "spaceAvailable") }

    fun onSpaceAvailableAreaChanged(v: String) = _state.update { it.copy(spaceAvailableArea = v, spaceAvailableAreaError = null) }

    fun onNatureOfSpaceSelected(id: Int, label: String) {
        val other = label.equals("Other", true)
        _state.update {
            it.copy(
                natureOfSpaceId = id,
                natureOfSpaceLabel = label,
                natureOfSpaceOtherVisible = other,
                natureOfSpaceOtherError = null,
                errors = it.errors - "natureOfSpace"
            )
        }
    }

    fun onNatureOfSpaceOtherChanged(v: String) = _state.update { it.copy(natureOfSpaceOther = v, natureOfSpaceOtherError = null) }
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

    fun onSolarSchemeChanged(v: String) = _state.update {
        it.copy(
            solarScheme = v,
            schemeName = if (v == "Yes") it.schemeName else "",
            schemeNameError = null,
            errors = it.errors - "solarScheme"
        )
    }

    fun onSchemeNameChanged(v: String) = _state.update { it.copy(schemeName = v, schemeNameError = null) }

    fun onSolarInstallationSelected(id: Int, label: String) =
        _state.update { it.copy(solarInstallationId = id, solarInstallationLabel = label, errors = it.errors - "solarInstallation") }

    fun onFinancialSupportChanged(v: String) = _state.update { it.copy(financialSupport = v, errors = it.errors - "financialSupport") }
    fun onEnterprisePwDChanged(v: String) = _state.update { it.copy(enterprisePwD = v, errors = it.errors - "pwd") }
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
    // Validation
    // -----------------------------------------------------------------
    private fun validateSHGYear(yearText: String?): Pair<Boolean, String?> = when {
        yearText.isNullOrBlank() || yearText == "0" -> false to "Establishment Year of SHG is required"
        yearText.length != 4 -> false to "Year must be exactly 4 digits"
        else -> {
            val year = yearText.toIntOrNull()
            if (year == null) {
                false to "Invalid year format"
            } else {
                val currentYear = Calendar.getInstance().get(Calendar.YEAR)
                when {
                    year < 2004 -> false to "Year must be 2005 or later"
                    year > currentYear -> false to "Year cannot be in the future"
                    else -> true to null
                }
            }
        }
    }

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
            if (s.shgName.isBlank()) return fail({ it.copy(shgNameError = "SHG Name is required") }, "shgName")
            val (valid, err) = validateSHGYear(s.shgYear)
            if (!valid) return fail({ it.copy(shgYearError = err) }, "shgYear")
            if (s.nameOfShgMemberInFamily.isBlank())
                return fail({ it.copy(nameOfShgMemberError = "Name of SHG Member in family is required") }, "shgMemberFamily")
            if (s.voName.isBlank()) return fail({ it.copy(voError = "VO Name is required") }, "vo")
            if (s.bankLinkageDone == null) return fail({ it }, "bankLinkage", "Please select whether bank linkage is done")
        }

        if (s.nameOfEnterprise.isBlank()) return fail({ it.copy(nameOfEnterpriseError = "Name of Enterprise is required") }, "nameOfEnterprise")
        if (s.selectedBusinessId == 0) return fail({ it }, "businessType", "Select Type of Enterprise")
        if (s.typeOfEnterpriseOtherVisible && s.typeOfEnterpriseOther.isBlank())
            return fail({ it.copy(typeOfEnterpriseOtherError = "Please enter the type of enterprise") }, "typeOfEnterpriseOther")

        if (s.selectedEnterpriseCategoryId == 0) return fail({ it }, "enterpriseCategory", "Select Type of Enterprise Category")
        if (s.enterpriseCategoryOtherVisible && s.enterpriseCategoryOther.isBlank())
            return fail({ it.copy(enterpriseCategoryOtherError = "Please enter enterprise category") }, "enterpriseCategoryOther")

        if (s.nameOfOwner.isBlank()) return fail({ it.copy(nameOfOwnerError = "Owner Name is required") }, "nameOfOwner")
        if (s.gender == null) return fail({ it }, "gender", "Select Gender")
        if (s.dob.isBlank()) return fail({ it.copy(dobError = "Date of Birth is required") }, "dob")
        if (s.nameOfGuardian.isBlank()) return fail({ it.copy(nameOfGuardianError = "Guardian Name is required") }, "nameOfGuardian")
        if (s.guardianGender == null) return fail({ it }, "guardianGender", "Select Gender for Guardian")

        if (s.primaryMobileNo.isBlank()) return fail({ it.copy(primaryMobileError = "Primary Mobile Number is required") }, "primaryMobile")
        if (!isValidPhoneNumber(s.primaryMobileNo)) return fail({ it.copy(primaryMobileError = "Enter valid 10 digit mobile number") }, "primaryMobile")

        if (s.pincode.isBlank()) return fail({ it.copy(pincodeError = "Pin Code is required") }, "pincode")
        if (!isValidPincode(s.pincode)) return fail({ it.copy(pincodeError = "PIN code must be exactly 6 digits") }, "pincode")

        if (s.typeOfBusinessInstallId == 0) return fail({ it }, "businessInstall", "Please select Type of Business Install")
        if (s.spaceAvailableId == 0) return fail({ it }, "spaceAvailable", "Please select space available")
        if (s.spaceAvailableArea.trim().isEmpty())
            return fail({ it.copy(spaceAvailableAreaError = "Enter Space Available Area (sq.ft)") }, "spaceAvailableArea")

        if (s.natureOfSpaceId == 0) return fail({ it }, "natureOfSpace", "Please select Nature of Space")
        if (s.natureOfSpaceLabel.equals("Other", true) && s.natureOfSpaceOther.trim().isEmpty())
            return fail({ it.copy(natureOfSpaceOtherError = "Please specify Nature of Space") }, "natureOfSpaceOther")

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

        if (s.solarScheme == null) return fail({ it }, "solarScheme", "Please select Solar Scheme awareness")
        if (s.solarScheme == "Yes" && s.schemeName.trim().isEmpty())
            return fail({ it.copy(schemeNameError = "Please enter scheme name") }, "schemeName")

        if (s.solarInstallationId == 0) return fail({ it }, "solarInstallation", "Please select Solar Installation preference")
        if (s.financialSupport == null) return fail({ it }, "financialSupport", "Please select Financial Support preference")
        if (s.photoFileName.isBlank()) return fail({ it }, "photo", "Please upload a photo")
        if (s.enterprisePwD == null) return fail({ it }, "pwd", "कृपया दिव्यांग से संबंधित विकल्प चुनें")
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
    // buildBeneficiary
    // -----------------------------------------------------------------
    private fun buildBeneficiary(): TblBeneficiary {
        val s = _state.value
        return TblBeneficiary(
            Age = "",
            AlternateMobileNo = s.alternateMobileNo,
            BlockId = s.blockId,
            CLF = s.clfName,
            CaptureDate = formatDate(Date().toString()),
            CategoryBusinessInstallationId = s.typeOfBusinessInstallId,
            CreatedBy = Prefs.getString("userId"),
            CreatedOn = formatDate(Date().toString()),
            DGCapacity = s.dgCapacity,
            DGYesAverageDailyHours = s.dgHours,
            DOB = s.dob,
            DistrictId = s.districtId,
            EnterpriseBusinId_other = s.typeOfEnterpriseOther,
            EnterpriseOwner_Gender = s.gender ?: "Female",
            EnterprisePhotoPath = s.photoFileName,
            GPId = s.gpId,
            Guardian_Gender = s.guardianGender ?: "Female",
            ISMobile = "1",
            IsActive = true,
            IsSamePrimayMobileNo = s.whatsAppSameAsPrimary,
            Latitude = s.latitude,
            Location = s.locationText,
            Longitude = s.longitude,
            NameofEnterprise = s.nameOfEnterprise,
            NameofEnterpriseOwner = s.nameOfOwner,
            NameofGuardian = s.nameOfGuardian,
            NameofSHG = s.shgName,
            NameofSHGMember = s.nameOfShgMemberInFamily,
            NatureofSpaceId = s.natureOfSpaceId,
            NatureofSpace_other = s.natureOfSpaceOther,
            OtherSourceEnergyMachineId = "",
            Pincode = s.pincode.toIntOrNull() ?: 0,
            PrimaryMobileNo = s.primaryMobileNo,
            Selection_RegCode = "",
            SiteAddress1st = "",
            SiteAddress2nd = "",
            SolarInstallationId = s.solarInstallationId,
            SpaceAvailableId = s.spaceAvailableId,
            SpaceAvailable_Area = s.spaceAvailableArea,
            StateId = s.stateId,
            SynDate = "",
            Temp_RegCode = "",
            TypeofEnterpriseBusinId = s.selectedBusinessId,
            TypeofRelative = 0,
            VO = s.voName,
            Village = s.village,
            WhatsAppMobileNo = s.whatsAppMobileNo,
            YNDieselGenerator = s.dieselGenerator ?: "No",
            YNFinancialSupport = s.financialSupport ?: "No",
            YNGovtSchemessubsidy = s.solarScheme ?: "No",
            YNGridconnection = s.gridConnection ?: "No",
            YNMotorAppliances = s.motorAppliances ?: "No",
            YearOfSHG = s.shgYear,
            uuid = s.uploadUuid,
            isExported = 0,
            DGAverageExpense = s.dgAvgExpense,
            IfYesTypeofMotor = s.typeOfMotor,
            isExportedImage = 0,
            ReferralId = s.referralId,
            SHGMember = if (s.shgMember == true) 1 else 0,
            IfYesSHGMISCode = "",
            SHGReceivedRFFund = s.shgReceivedRfFund ?: "",
            SHGReceivedCIFFund = "",
            RepaymentHappening = "",
            BankLinkageDone = s.bankLinkageDone ?: "",
            RegisterDate = s.registerDate,
            YesNoEnterprisePwD = s.enterprisePwD,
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
            YesNameofscheme = s.schemeName,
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
                        withContext(Dispatchers.Main) {
                            _events.emit(FormEvent.Toast("Data uploaded successfully, now uploading image..."))
                        }
                        val photoPath = beneficiary.EnterprisePhotoPath
                        if (!photoPath.isNullOrEmpty()) {
                            val imageBase64 = fetchImageFromSDCard(photoPath)
                            if (imageBase64.isNotEmpty()) {
                                val imageResponse = RetrofitClient.instance.uploadEnterpriseImage(
                                    "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg==",
                                    ImageUploadModel(getVersionReturn(), imageBase64, beneficiary.uuid!!, "png")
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
                            withContext(Dispatchers.Main) { _events.emit(FormEvent.Finish) }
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

    *//*

*/
/** File pehle hi <1MB hai (badi ho to ImageUtils khud compress kar deta hai), seedha base64. *//*
*/
/*

    private suspend fun fetchImageFromSDCard(imageName: String): String = withContext(Dispatchers.IO) {
        val file = PersistentImageStore.getFile(getApplication(), imageName) ?: return@withContext ""
        ImageUtils.fileToBase64(file.absolutePath)
    }

    private fun fetchImageBase64(imageName: String): Bitmap? {
        val imgFile = PersistentImageStore.getFile(getApplication(), imageName) ?: return null
        return ImageUtils.decodeSampledBitmap(imgFile.absolutePath, 1024, 1024)
            ?.let { ImageUtils.rotateByExif(imgFile.absolutePath, it) }
    }

    private inline fun <reified T> readRawList(resId: Int): List<T> {
        val context = getApplication<Application>()
        val inputStream = context.resources.openRawResource(resId)
        val reader = InputStreamReader(inputStream)
        val type = object : TypeToken<List<T>>() {}.type
        return Gson().fromJson(reader, type)
    }

    // -----------------------------------------------------------------
    // Factory — since AndroidViewModel needs a custom constructor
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
            return FormViewModel(application, repository, rawResources, addReferral, editData) as T
        }
    }
}*//*



package com.pci.dewee.ui.login

import android.app.Application
import android.graphics.Bitmap
import android.os.Environment
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.pci.dewee.ui.data.network.RetrofitClient
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.refral.AddRefferalSaveModel
import com.pci.dewee.utill.NetworkUtils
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
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class FormUiState(
    val language: String = "Hindi",
    val isEditMode: Boolean = false,
    val uploadUuid: String = "",
    val referralId: Int = 0,

    */
/** API fieldName -> selected language ka final label. *//*

    val labels: Map<String, String> = emptyMap(),

    */
/** Inline errors for fields that have no dedicated *Error property (dropdowns, radios). Key = fieldKey. *//*

    val errors: Map<String, String> = emptyMap(),

    val latitude: String = "",
    val longitude: String = "",
    val locationText: String = "",
    val locationError: String? = null,

    val registerDate: String = "",
    val registerDateError: String? = null,
    */
/** Register Date picker ki minimum date (aaj - 30 din, ya referral date agar ye zyada naye ho). *//*

    val registerDateMinMillis: Long = 0L,
    val nameOfOwner: String = "",
    val nameOfOwnerError: String? = null,
    val gender: String? = null,
    val dob: String = "",
    val dobError: String? = null,
    val nameOfGuardian: String = "",
    val nameOfGuardianError: String? = null,
    val guardianGender: String? = null,
    val primaryMobileNo: String = "",
    val primaryMobileError: String? = null,
    val alternateMobileNo: String = "",
    val whatsAppSameAsPrimary: Boolean = false,
    val whatsAppMobileNo: String = "",

    val stateId: Int = 0,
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
    val address: String = "",
    val addressError: String? = null,

    val shgMember: Boolean? = null,
    val clfName: String = "",
    val clfError: String? = null,
    val shgName: String = "",
    val shgNameError: String? = null,
    val shgYear: String = "",
    val shgYearError: String? = null,
    val nameOfShgMemberInFamily: String = "",
    val nameOfShgMemberError: String? = null,
    val voName: String = "",
    val voError: String? = null,
    val shgReceivedRfFund: String? = null,
    val bankLinkageDone: String? = null,
    val bankLinkageError: String? = null,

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
    */
/** true => category Type of Enterprise se auto-set hai aur user badal nahi sakta. *//*

    val enterpriseCategoryLocked: Boolean = false,

    val typeOfBusinessInstallId: Int = 0,
    val typeOfBusinessInstallLabel: String = "Select Business installation",

    val spaceAvailableId: Int = 0,
    val spaceAvailableLabel: String = "Select Item",
    val spaceAvailableArea: String = "",
    val spaceAvailableAreaError: String? = null,

    val natureOfSpaceId: Int = 0,
    val natureOfSpaceLabel: String = "Select Item",
    val natureOfSpaceOther: String = "",
    val natureOfSpaceOtherVisible: Boolean = false,
    val natureOfSpaceOtherError: String? = null,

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

    val solarScheme: String? = null,
    val schemeName: String = "",
    val schemeNameError: String? = null,

    val solarInstallationId: Int = 0,
    val solarInstallationLabel: String = "Select Item",

    val financialSupport: String? = null,
    val enterprisePwD: String? = null,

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

    val educationId: Int? = null,
    val educationLabel: String = "शिक्षा स्तर चुनें",
    val otherEducation: String = "",
    val otherEducationVisible: Boolean = false,
    val otherEducationError: String? = null,

    val loadAssessmentKw: String = "",
    val loadAssessmentError: String? = null,
    val remarks: String = "",

    val photoFileName: String = "",
    val photoBitmap: Bitmap? = null,
    val photoError: String? = null,

    val languages: List<String> = listOf("Hindi", "English", "Odisha","Marathi"),
    val businessTypes: List<Pair<Int, String>> = emptyList(),
    val enterpriseCategories: List<Pair<Int, String>> = emptyList(),
    val businessInstallations: List<Pair<Int, String>> = emptyList(),
    val natureOfSpaceOptions: List<Pair<Int, String>> = emptyList(),
    val solarInstallationOptions: List<Pair<Int, String>> = emptyList(),
    val spaceAvailableOptions: List<Pair<Int, String>> = emptyList(),
    val educationOptions: List<Pair<Int?, String>> = emptyList(),
    val yearOptions: List<String> = emptyList(),
    val districts: List<Pair<Int, String>> = emptyList(),
    val blocks: List<Pair<Int, String>> = emptyList(),
    val gps: List<Pair<Int, String>> = emptyList(),
    val states: List<Pair<Int, String>> = emptyList(),
    val stateName: String = "Bihar",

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

*/
/** Raw-JSON asset ids, injected so this file has no compile-time dependency on your R class. *//*

data class FormRawResources(
    val businessInstallationJson: Int,
    val natureSpaceJson: Int,
    val solarInstallationJson: Int,
    val spaceAvailableJson: Int
)

class FormViewModel(
    application: Application,
    private val repository: Repository,
    private val rawResources: FormRawResources,
    private val addReferral: AddRefferalSaveModel?,
    private val editData: TblBeneficiary?
) : AndroidViewModel(application) {

    // BusinessType_Id -> EnterpriseCategoryId
    private var typeCategoryMap: Map<Int, Int> = emptyMap()

    private val _state = MutableStateFlow(FormUiState(isEditMode = editData != null))
    val state: StateFlow<FormUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<FormEvent>()
    val events: SharedFlow<FormEvent> = _events.asSharedFlow()

    private var cachedLanguageJson: JSONArray? = null

    init {
        _state.update {
            it.copy(uploadUuid = editData?.uuid?.toString() ?: UUID.randomUUID().toString())
        }
        _state.update { it.copy(registerDateMinMillis = minRegisterDateMillis()) }
        loadYearOptions()
        viewModelScope.launch {
            loadReferenceData()
            loadEducationOptions()
            prefillFromReferralOrEdit()
            editData?.let { prefillEditMode(it) }
        }
        loadLanguagePreferenceAndLabels()
    }

    // -----------------------------------------------------------------
    // Reference data
    // -----------------------------------------------------------------
    private suspend fun loadReferenceData() {
        val businessTypes = repository.getAllTypeOfEnterPrise()
        val enterpriseCategories = repository.getAllEnterpriseCategory()
        val businessInstallations = readRawList<BusinessInstallation>(rawResources.businessInstallationJson)
        val natureOfSpace = readRawList<NatureSpace>(rawResources.natureSpaceJson)
        val solarInstallations = readRawList<SolarInstallation>(rawResources.solarInstallationJson)
        val spaceAvailable = readRawList<SpaceAvailable>(rawResources.spaceAvailableJson)
        val districts = repository.getDistrictsByState()
        val states = repository.getAllStates()

        // Type of Enterprise -> Category mapping (category auto-set ke liye)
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
                businessInstallations = businessInstallations.map { b -> b.BusinessInstallation_Id to b.BusinessInstallationInEng },
                natureOfSpaceOptions = natureOfSpace.map { n -> n.NatureSpace_Id to n.NatureSpaceInEng },
                solarInstallationOptions = solarInstallations.map { sVal -> sVal.SolarInstallation_Id to sVal.SolarInstallationInEng },
                spaceAvailableOptions = spaceAvailable.map { sp -> sp.SpaceAvailable_Id to sp.SpaceAvailableInEng },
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
    // Language / labels
    // -----------------------------------------------------------------
    private fun loadLanguagePreferenceAndLabels() {
        viewModelScope.launch {
            val user = repository.getUser()
            val lang = user?.Language ?: "Hindi"
            _state.update { it.copy(language = lang) }
            loadLabelsAndBind(lang)
        }
    }

    */
/** Dropdown se language badalne par. Cache hai to turant badalta hai. *//*

    fun onLanguageSelected(language: String) {
        Prefs.putString("language", language)
        _state.update { it.copy(language = language) }
        if (cachedLanguageJson != null) applyLabels(language) else loadLabelsAndBind(language)
    }

    */
/** BeneficiaryDataBinder wala logic: JSON se selected language ka final label banata hai. *//*

    private fun applyLabels(language: String) {
        val arr = cachedLanguageJson ?: return
        val map = mutableMapOf<String, String>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val key = obj.keys().next()
            val data = obj.getJSONObject(key)
            val english = data.optString("English", "").takeIf { it != "null" }.orEmpty()
            val hindi = data.optString("Hindi", "").takeIf { it != "null" }.orEmpty()
            val odisha = data.optString("Odisha", "").takeIf { it != "null" }.orEmpty()
            val marathi = data.optString("Marathi", "").takeIf { it != "null" }.orEmpty()

            val label = when (language) {
                "Hindi" -> if (hindi.isNotEmpty() && english.isNotEmpty()) "$english / $hindi" else hindi.ifEmpty { english }
                "English" -> english
                "Odisha" -> if (odisha.isNotEmpty() && english.isNotEmpty()) "$english / $odisha" else odisha.ifEmpty { english }
                "Marathi" -> if (marathi.isNotEmpty() && english.isNotEmpty()) "$english / $marathi" else marathi.ifEmpty { english }
                else -> english
            }
            if (label.isNotBlank()) map[key] = label
        }
        _state.update { it.copy(labels = map) }

        Log.d("LABELS", "lang=$language total=${map.size} " +
                "year=${map["BusinessOperatingHistoryYear"]} | " +
                "totalYears=${map["BusinessOperatingHistoryTotalYear"]} | " +
                "days=${map["DailyOperatingDays"]} | " +
                "hours=${map["DailyOperatingHours"]}")
    }

    private fun loadLabelsAndBind(language: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (NetworkUtils.isNetworkAvailable(getApplication())) {
                    val response = repository.getBeneficiaryModel(language)
                    if (response.Success) {
                        Log.d("LABELS", "source=API lang=$language")
                        saveApiDataToRoom(response.Data)
                        cachedLanguageJson = convertToJsonArray(response.Data)
                        applyLabels(language)
                    } else {
                        Log.d("LABELS", "source=ROOM (Success=false) lang=$language")
                        loadFromRoom(language)
                    }
                } else {
                    Log.d("LABELS", "source=ROOM (no network) lang=$language")
                    loadFromRoom(language)
                }
            } catch (e: Exception) {
                Log.e("LABELS", "source=ROOM (exception) lang=$language", e)
                loadFromRoom(language)
            }
        }
    }

    private suspend fun loadFromRoom(language: String) {
        val roomData = repository.getAllFields()
        if (roomData.isNotEmpty()) {
            cachedLanguageJson = roomDataToJsonArray(roomData)
            applyLabels(language)
        } else {
            _events.emit(FormEvent.Toast("No Offline Data Found"))
        }
    }

    private suspend fun saveApiDataToRoom(response: List<Map<String, LanguageLabel>>) {
        val list = mutableListOf<BeneficiaryFieldEntity>()
        response.forEach { map ->
            map.forEach { (key, value) ->
                list.add(
                    BeneficiaryFieldEntity(
                        fieldName = key,
                        englishLabel = value.English ?: "",
                        hindiLabel = value.Hindi ?: "",
                        odishaLabel = value.Odisha ?: "",
                        karnatakLabel = value.Karnatak ?: "",
                        marathiLabel = value.Marathi ?: ""
                    )
                )
            }
        }
        repository.deleteAllFields()
        repository.insertAllFields(list)
    }

    private fun roomDataToJsonArray(list: List<BeneficiaryFieldEntity>): JSONArray {
        val jsonArray = JSONArray()
        list.forEach { item ->
            val inner = JSONObject().apply {
                put("English", item.englishLabel)
                put("Hindi", item.hindiLabel)
                put("Odisha", item.odishaLabel)
                put("Karnataka", item.karnatakLabel)
                put("Marathi", item.marathiLabel)
            }
            jsonArray.put(JSONObject().put(item.fieldName, inner))
        }
        return jsonArray
    }

    private fun convertToJsonArray(response: List<Map<String, LanguageLabel>>): JSONArray {
        val jsonArray = JSONArray()
        response.forEach { map ->
            val obj = JSONObject()
            map.forEach { (key, value) ->
                val inner = JSONObject().apply {
                    put("Hindi", value.Hindi)
                    put("English", value.English)
                    put("Odisha", value.Odisha)
                    put("Karnataka", value.Karnatak)
                    put("Marathi", value.Marathi)
                }
                obj.put(key, inner)
            }
            jsonArray.put(obj)
        }
        return jsonArray
    }

    // -----------------------------------------------------------------
    // Prefill
    // -----------------------------------------------------------------
    private suspend fun prefillFromReferralOrEdit() {
        if (addReferral != null) {
            _state.update {
                it.copy(
                    nameOfOwner = addReferral.NameofOwner ?: "",
                    primaryMobileNo = addReferral.PrimaryMobileNo ?: "",
                    referralId = addReferral.ReferralId ?: 0
                )
            }

            // Referral ka Type of Enterprise preselect karo.
            // businessTypes loadReferenceData() me pehle hi load ho chuke hain.
            val typeId = addReferral.TypeofEnterprise
            val typeLabel = _state.value.businessTypes
                .firstOrNull { it.first == typeId }?.second
            if (typeId != 0 && typeLabel != null) {
                onBusinessTypeSelected(typeId, typeLabel)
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
                address = data.SiteAddress1st ?: "",
                primaryMobileNo = data.PrimaryMobileNo ?: "",
                nameOfEnterprise = data.NameofEnterprise ?: "",
                nameOfOwner = data.NameofEnterpriseOwner ?: "",
                nameOfGuardian = data.NameofGuardian ?: "",
                nameOfShgMemberInFamily = data.NameofSHGMember ?: "",
                typeOfEnterpriseOther = data.EnterpriseBusinId_other ?: "",
                natureOfSpaceOther = data.NatureofSpace_other ?: "",
                dgCapacity = data.DGCapacity ?: "",
                dgHours = data.DGYesAverageDailyHours ?: "",
                dob = data.DOB ?: "",
                locationText = data.Location ?: "",
                spaceAvailableArea = data.SpaceAvailable_Area ?: "",
                dgAvgExpense = data.DGAverageExpense ?: "",
                typeOfMotor = data.IfYesTypeofMotor ?: "",
                whatsAppMobileNo = data.WhatsAppMobileNo ?: "",
                loadAssessmentKw = data.LoadEnterprisekW ?: "",
                remarks = data.Remarks ?: "",
                monthlyIncome = data.MonthlyBusinessRevenue?.toString() ?: "",
                totalBusinessYears = data.BusinessOperatingHistoryTotalYear?.toInt()?.toString() ?: "",
                businessDays = data.DailyOperatingDays?.toString() ?: "",
                businessHours = data.DailyOperatingHours?.toString() ?: "",
                totalPeople = data.NoofEmployeesRegular?.toString() ?: "",
                paidEmployees = data.NoofPaidEmployees?.toString() ?: "",
                femaleEmployees = data.NoofWomenEmployees?.toString() ?: "",
                enterprisePwD = data.YesNoEnterprisePwD,
                businessStartYear = data.BusinessOperatingHistoryYear?.toString() ?: "Select Year",
                gender = data.EnterpriseOwner_Gender,
                guardianGender = data.Guardian_Gender,
                dieselGenerator = data.YNDieselGenerator,
                financialSupport = data.YNFinancialSupport,
                solarScheme = data.YNGovtSchemessubsidy,
                schemeName = data.YesNameofscheme ?: "",
                gridConnection = data.YNGridconnection,
                motorAppliances = data.YNMotorAppliances,
                shgMember = data.SHGMember == 1,
                clfName = data.CLF ?: "",
                shgName = data.NameofSHG ?: "",
                voName = data.VO ?: "",
                shgYear = data.YearOfSHG ?: "",
                shgReceivedRfFund = data.SHGReceivedRFFund,
                bankLinkageDone = data.BankLinkageDone,
                stateId = data.StateId ?: it.stateId,
                stateName = it.states.firstOrNull { s -> s.first == (data.StateId ?: it.stateId) }?.second ?: it.stateName,
                latitude = data.Latitude ?: "",
                longitude = data.Longitude ?: "",
                whatsAppSameAsPrimary = data.PrimaryMobileNo != null && data.PrimaryMobileNo == data.WhatsAppMobileNo,
                photoFileName = data.EnterprisePhotoPath ?: "",
                referralId = data.ReferralId ?: 0,
                selectedBusinessId = data.TypeofEnterpriseBusinId ?: 0,
                selectedBusinessLabel = it.businessTypes.firstOrNull { b -> b.first == data.TypeofEnterpriseBusinId }?.second
                    ?: "Select Type Of Enterprise",
                selectedEnterpriseCategoryId = data.EnterpriseCategory ?: 0,
                selectedEnterpriseCategoryLabel = it.enterpriseCategories.firstOrNull { c -> c.first == data.EnterpriseCategory }?.second
                    ?: "Select Type Of Enterprise Category",
                // saved category ho to disabled; Type of Enterprise badalne par auto-update hogi
                enterpriseCategoryLocked = (data.EnterpriseCategory ?: 0) != 0,
                natureOfSpaceId = data.NatureofSpaceId ?: 0,
                natureOfSpaceLabel = it.natureOfSpaceOptions.firstOrNull { n -> n.first == data.NatureofSpaceId }?.second
                    ?: "Select Item",
                solarInstallationId = data.SolarInstallationId ?: 0,
                solarInstallationLabel = it.solarInstallationOptions.firstOrNull { sVal -> sVal.first == data.SolarInstallationId }?.second
                    ?: "Select Item",
                spaceAvailableId = data.SpaceAvailableId ?: 0,
                spaceAvailableLabel = it.spaceAvailableOptions.firstOrNull { sp -> sp.first == data.SpaceAvailableId }?.second
                    ?: "Select Item",
                typeOfBusinessInstallId = data.CategoryBusinessInstallationId ?: 0,
                typeOfBusinessInstallLabel = it.businessInstallations.firstOrNull { b -> b.first == data.CategoryBusinessInstallationId }?.second
                    ?: "Select Business installation"
            )
        }

        val bmp = fetchImageBase64(data.EnterprisePhotoPath.toString())
        _state.update { it.copy(photoBitmap = bmp) }

        selectDistrict(data.DistrictId, presetBlockId = data.BlockId, presetGpId = data.GPId)
    }

    */
/** Loads blocks for a district and (optionally) preselects a block + GP, e.g. for edit mode. *//*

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
    // Field update handlers — called from Compose
    // -----------------------------------------------------------------
    fun onLocationDetected(lat: String, lng: String, address: String) =
        _state.update { it.copy(latitude = lat, longitude = lng, locationText = address, locationError = null) }

    // ---- Register Date rules: max 30 din purani, aur referral date ke baad (agar referral se aaya ho) ----
    private fun startOfDay(millis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun parseDateMillis(text: String?): Long? {
        if (text.isNullOrBlank()) return null
        val patterns = listOf(
            "yyyy-MM-dd", "yyyy-M-d", "dd-MM-yyyy", "dd/MM/yyyy", "dd-MMM-yyyy",
            "yyyy-MM-dd'T'HH:mm:ss", "MMM dd, yyyy hh:mm:ss a"
        )
        for (p in patterns) {
            try {
                val d = SimpleDateFormat(p, Locale.ENGLISH).apply { isLenient = false }.parse(text.trim())
                if (d != null) return startOfDay(d.time)
            } catch (_: Exception) { }
        }
        return null
    }

    */
/** Referral date (millis, din ki shuruaat). TODO: AddRefferalSaveModel me jo field referral date ka hai, uska naam yahan likho. *//*

    private fun referralDateMillis(): Long? = parseDateMillis(addReferral?.ReferralDate)

    private fun thirtyDaysAgoMillis(): Long = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, -MAX_BACKDATE_DAYS)
    }.timeInMillis.let { startOfDay(it) }

    */
/** Allowed sabse purani Register Date. *//*

    private fun minRegisterDateMillis(): Long {
        val limit = thirtyDaysAgoMillis()
        val ref = referralDateMillis()
        return if (ref != null) maxOf(limit, ref) else limit
    }

    fun onRegisterDateChanged(date: String) = _state.update { it.copy(registerDate = date, registerDateError = null) }
    fun onDobChanged(date: String) = _state.update { it.copy(dob = date, dobError = null) }
    fun onNameOfOwnerChanged(v: String) = _state.update { it.copy(nameOfOwner = v, nameOfOwnerError = null) }
    fun onGenderChanged(v: String) = _state.update { it.copy(gender = v, errors = it.errors - "gender") }
    fun onNameOfGuardianChanged(v: String) = _state.update { it.copy(nameOfGuardian = v, nameOfGuardianError = null) }
    fun onGuardianGenderChanged(v: String) = _state.update { it.copy(guardianGender = v, errors = it.errors - "guardianGender") }

    fun onPrimaryMobileChanged(v: String) = _state.update {
        it.copy(
            primaryMobileNo = v,
            primaryMobileError = null,
            whatsAppMobileNo = if (it.whatsAppSameAsPrimary) v else it.whatsAppMobileNo
        )
    }

    fun onAlternateMobileChanged(v: String) = _state.update { it.copy(alternateMobileNo = v) }

    fun onWhatsAppSameAsPrimaryChanged(checked: Boolean) = _state.update {
        it.copy(whatsAppSameAsPrimary = checked, whatsAppMobileNo = if (checked) it.primaryMobileNo else "")
    }

    fun onWhatsAppMobileChanged(v: String) = _state.update { it.copy(whatsAppMobileNo = v) }
    fun onVillageChanged(v: String) = _state.update { it.copy(village = v, villageError = null) }
    fun onAddressChanged(v: String) = _state.update { it.copy(address = v, addressError = null) }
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

    fun onShgMemberChanged(isYes: Boolean) = _state.update {
        it.copy(
            shgMember = isYes,
            clfName = "", shgName = "", voName = "", shgYear = "",
            shgReceivedRfFund = null, bankLinkageDone = null,
            clfError = null, shgNameError = null, voError = null, shgYearError = null,
            errors = it.errors - "shgMember"
        )
    }

    fun onClfNameChanged(v: String) = _state.update { it.copy(clfName = v, clfError = null) }
    fun onShgNameChanged(v: String) = _state.update { it.copy(shgName = v, shgNameError = null) }
    fun onShgMemberInFamilyChanged(v: String) = _state.update { it.copy(nameOfShgMemberInFamily = v, nameOfShgMemberError = null) }
    fun onVoNameChanged(v: String) = _state.update { it.copy(voName = v, voError = null) }

    fun onShgYearChanged(v: String) {
        // Don't show "required/4 digits" while the user is still typing; only flag clearly invalid years once 4 digits are in.
        val error = if (v.length == 4) validateSHGYear(v).second else null
        _state.update { it.copy(shgYear = v, shgYearError = error) }
    }

    fun onRfFundChanged(v: String) = _state.update { it.copy(shgReceivedRfFund = v) }
    fun onBankLinkageChanged(v: String) = _state.update { it.copy(bankLinkageDone = v, bankLinkageError = null, errors = it.errors - "bankLinkage") }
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

                // Category, Type of Enterprise ke EnterpriseCategoryId se auto-set
                selectedEnterpriseCategoryId = cat?.first ?: 0,
                selectedEnterpriseCategoryLabel = cat?.second ?: "Select Type Of Enterprise Category",
                enterpriseCategoryOtherVisible = catOther,
                enterpriseCategoryOther = "",
                enterpriseCategoryOtherError = null,
                // map me category mili to disabled, warna user khud chun sakta hai
                enterpriseCategoryLocked = cat != null,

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

    fun onBusinessInstallSelected(id: Int, label: String) =
        _state.update { it.copy(typeOfBusinessInstallId = id, typeOfBusinessInstallLabel = label, errors = it.errors - "businessInstall") }

    fun onSpaceAvailableSelected(id: Int, label: String) =
        _state.update { it.copy(spaceAvailableId = id, spaceAvailableLabel = label, errors = it.errors - "spaceAvailable") }

    fun onSpaceAvailableAreaChanged(v: String) = _state.update { it.copy(spaceAvailableArea = v, spaceAvailableAreaError = null) }

    fun onNatureOfSpaceSelected(id: Int, label: String) {
        val other = label.equals("Other", true)
        _state.update {
            it.copy(
                natureOfSpaceId = id,
                natureOfSpaceLabel = label,
                natureOfSpaceOtherVisible = other,
                natureOfSpaceOtherError = null,
                errors = it.errors - "natureOfSpace"
            )
        }
    }

    fun onNatureOfSpaceOtherChanged(v: String) = _state.update { it.copy(natureOfSpaceOther = v, natureOfSpaceOtherError = null) }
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

    fun onSolarSchemeChanged(v: String) = _state.update {
        it.copy(
            solarScheme = v,
            schemeName = if (v == "Yes") it.schemeName else "",
            schemeNameError = null,
            errors = it.errors - "solarScheme"
        )
    }

    fun onSchemeNameChanged(v: String) = _state.update { it.copy(schemeName = v, schemeNameError = null) }

    fun onSolarInstallationSelected(id: Int, label: String) =
        _state.update { it.copy(solarInstallationId = id, solarInstallationLabel = label, errors = it.errors - "solarInstallation") }

    fun onFinancialSupportChanged(v: String) = _state.update { it.copy(financialSupport = v, errors = it.errors - "financialSupport") }
    fun onEnterprisePwDChanged(v: String) = _state.update { it.copy(enterprisePwD = v, errors = it.errors - "pwd") }
    fun onMonthlyIncomeChanged(v: String) = _state.update { it.copy(monthlyIncome = v, monthlyIncomeError = null) }

   */
/* fun onBusinessStartYearSelected(v: String) =
        _state.update { it.copy(businessStartYear = v, errors = it.errors - "businessStartYear") }*//*

   fun onBusinessStartYearSelected(v: String) {
       val startYear = v.toIntOrNull()                       // "Select Year" par null
       val currentYear = Calendar.getInstance().get(Calendar.YEAR)
       _state.update {
           it.copy(
               businessStartYear = v,
               // chuna hua saal -> niche "kitne varsh" me apne aap likh jayega
               totalBusinessYears = if (startYear != null)
                   (currentYear - startYear).coerceAtLeast(0).toString()
               else "",
               totalBusinessYearsError = null,
               errors = it.errors - "businessStartYear"
           )
       }
   }

    fun onTotalBusinessYearsChanged(v: String) = _state.update { it.copy(totalBusinessYears = v, totalBusinessYearsError = null) }
    fun onBusinessDaysChanged(v: String) = _state.update { it.copy(businessDays = v, businessDaysError = null) }

    */
/** Max 15 ghante. 15 se zyada likhte hi turant error dikhta hai. *//*

    fun onBusinessHoursChanged(v: String) {
        var text = v
        if (text.count { it == '.' } > 1) text = text.dropLast(1)
        if (text.contains(".")) {
            val parts = text.split(".")
            if (parts.size == 2 && parts[1].length > 1) text = text.dropLast(1)
        }
        val num = text.toDoubleOrNull()
        val error = if (num != null && num > MAX_OPERATING_HOURS) "अधिकतम 15 घंटे ही दर्ज करें" else null
        _state.update { it.copy(businessHours = text, businessHoursError = error) }
    }

    // ---- Employees: salaried / women <= total people (auto-check) ----
    private fun paidEmployeesError(total: String, paid: String): String? {
        val t = total.toIntOrNull() ?: return null
        val p = paid.toIntOrNull() ?: return null
        return if (p > t) "सैलरी पाने वाले कर्मचारी कुल लोगों ($t) से ज़्यादा नहीं हो सकते" else null
    }

   */
/* private fun femaleEmployeesError(total: String, female: String): String? {
        val t = total.toIntOrNull() ?: return null
        val f = female.toIntOrNull() ?: return null
        return if (f > t) "महिला कर्मचारी कुल लोगों ($t) से ज़्यादा नहीं हो सकतीं" else null
    }*//*

   private fun femaleEmployeesError(paid: String, female: String): String? {
       val p = paid.toIntOrNull() ?: return null
       val f = female.toIntOrNull() ?: return null
       return if (f > p) "महिला कर्मचारी सैलरी पाने वाले कर्मचारियों ($p) से ज़्यादा नहीं हो सकतीं" else null
   }

    */
/** Total badalne par paid aur women dono dobara check hote hain. *//*

   */
/* fun onTotalPeopleChanged(v: String) = _state.update {
        it.copy(
            totalPeople = v,
            totalPeopleError = null,
            paidEmployeesError = paidEmployeesError(v, it.paidEmployees),
            femaleEmployeesError = femaleEmployeesError(v, it.femaleEmployees)
        )
    }

    fun onPaidEmployeesChanged(v: String) = _state.update {
        it.copy(paidEmployees = v, paidEmployeesError = paidEmployeesError(it.totalPeople, v))
    }

    fun onFemaleEmployeesChanged(v: String) = _state.update {
        it.copy(femaleEmployees = v, femaleEmployeesError = femaleEmployeesError(it.totalPeople, v))
    }*//*


    */
/** Total badalne par sirf paid dobara check hota hai (women ab paid se compare hoti hain). *//*

    fun onTotalPeopleChanged(v: String) = _state.update {
        it.copy(
            totalPeople = v,
            totalPeopleError = null,
            paidEmployeesError = paidEmployeesError(v, it.paidEmployees)
        )
    }

    */
/** Paid badalne par women dobara check hoti hain. *//*

    fun onPaidEmployeesChanged(v: String) = _state.update {
        it.copy(
            paidEmployees = v,
            paidEmployeesError = paidEmployeesError(it.totalPeople, v),
            femaleEmployeesError = femaleEmployeesError(v, it.femaleEmployees)
        )
    }

    fun onFemaleEmployeesChanged(v: String) = _state.update {
        it.copy(
            femaleEmployees = v,
            femaleEmployeesError = femaleEmployeesError(it.paidEmployees, v)
        )
    }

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
    // Validation
    // -----------------------------------------------------------------
    private fun validateSHGYear(yearText: String?): Pair<Boolean, String?> = when {
        yearText.isNullOrBlank() || yearText == "0" -> false to "Establishment Year of SHG is required"
        yearText.length != 4 -> false to "Year must be exactly 4 digits"
        else -> {
            val year = yearText.toIntOrNull()
            if (year == null) {
                false to "Invalid year format"
            } else {
                val currentYear = Calendar.getInstance().get(Calendar.YEAR)
                when {
                    year < 2004 -> false to "Year must be 2005 or later"
                    year > currentYear -> false to "Year cannot be in the future"
                    else -> true to null
                }
            }
        }
    }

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

        // Register Date: max 30 din purani; referral se aaya ho to referral date ke baad. Edit me date na badli ho to skip.
        val dateUnchanged = s.isEditMode && editData?.RegisterDate == s.registerDate
        if (!dateUnchanged) {
            val reg = parseDateMillis(s.registerDate)
            if (reg != null && reg < minRegisterDateMillis()) {
                val ref = referralDateMillis()
                val msg = if (ref != null && ref >= thirtyDaysAgoMillis())
                    "Register Date referral date (${SimpleDateFormat("dd-MMM-yyyy", Locale.ENGLISH).format(Date(ref))}) ya uske baad ki honi chahiye"
                else
                    "Register Date 30 din se purani nahi ho sakti"
                return fail({ it.copy(registerDateError = msg) }, "registerDate", msg)
            }
        }
        if (s.locationText.isBlank()) return fail({ it.copy(locationError = "Please select location or turn on GPS") }, "location")
        if (s.districtId == 0) return fail({ it.copy(districtError = "Please select a District") }, "district", "Please select a District")
        if (s.blockId == 0) return fail({ it.copy(blockError = "Please select a Block") }, "block", "Please select a Block")
        if (s.gpId == 0) return fail({ it.copy(gpError = "Please select a Gram Panchayat") }, "gp", "Please select a Gram Panchayat")
        if (s.village.isBlank()) return fail({ it.copy(villageError = "Village Name is required") }, "village")
        if (s.shgMember == null) return fail({ it }, "shgMember", "Please select whether the person is a SHG member")

        if (s.shgMember) {
            if (s.clfName.isBlank()) return fail({ it.copy(clfError = "CLF Name is required") }, "clf")
            if (s.shgName.isBlank()) return fail({ it.copy(shgNameError = "SHG Name is required") }, "shgName")
            val (valid, err) = validateSHGYear(s.shgYear)
            if (!valid) return fail({ it.copy(shgYearError = err) }, "shgYear")
            if (s.nameOfShgMemberInFamily.isBlank())
                return fail({ it.copy(nameOfShgMemberError = "Name of SHG Member in family is required") }, "shgMemberFamily")
            if (s.voName.isBlank()) return fail({ it.copy(voError = "VO Name is required") }, "vo")
            if (s.bankLinkageDone == null) return fail({ it }, "bankLinkage", "Please select whether bank linkage is done")
        }

        if (s.nameOfEnterprise.isBlank()) return fail({ it.copy(nameOfEnterpriseError = "Name of Enterprise is required") }, "nameOfEnterprise")
        if (s.selectedBusinessId == 0) return fail({ it }, "businessType", "Select Type of Enterprise")
        if (s.typeOfEnterpriseOtherVisible && s.typeOfEnterpriseOther.isBlank())
            return fail({ it.copy(typeOfEnterpriseOtherError = "Please enter the type of enterprise") }, "typeOfEnterpriseOther")

        if (s.selectedEnterpriseCategoryId == 0) return fail({ it }, "enterpriseCategory", "Select Type of Enterprise Category")
        if (s.enterpriseCategoryOtherVisible && s.enterpriseCategoryOther.isBlank())
            return fail({ it.copy(enterpriseCategoryOtherError = "Please enter enterprise category") }, "enterpriseCategoryOther")

        if (s.nameOfOwner.isBlank()) return fail({ it.copy(nameOfOwnerError = "Owner Name is required") }, "nameOfOwner")
        if (s.gender == null) return fail({ it }, "gender", "Select Gender")
        if (s.dob.isBlank()) return fail({ it.copy(dobError = "Date of Birth is required") }, "dob")
        if (s.nameOfGuardian.isBlank()) return fail({ it.copy(nameOfGuardianError = "Guardian Name is required") }, "nameOfGuardian")
        if (s.guardianGender == null) return fail({ it }, "guardianGender", "Select Gender for Guardian")

        if (s.primaryMobileNo.isBlank()) return fail({ it.copy(primaryMobileError = "Primary Mobile Number is required") }, "primaryMobile")
        if (!isValidPhoneNumber(s.primaryMobileNo)) return fail({ it.copy(primaryMobileError = "Enter valid 10 digit mobile number") }, "primaryMobile")

        if (s.address.isBlank()) return fail({ it.copy(addressError = "Address is required") }, "address")
        if (s.pincode.isBlank()) return fail({ it.copy(pincodeError = "Pin Code is required") }, "pincode")
        if (!isValidPincode(s.pincode)) return fail({ it.copy(pincodeError = "PIN code must be exactly 6 digits") }, "pincode")

        if (s.typeOfBusinessInstallId == 0) return fail({ it }, "businessInstall", "Please select Type of Business Install")
        if (s.spaceAvailableId == 0) return fail({ it }, "spaceAvailable", "Please select space available")
        if (s.spaceAvailableArea.trim().isEmpty())
            return fail({ it.copy(spaceAvailableAreaError = "Enter Space Available Area (sq.ft)") }, "spaceAvailableArea")

        if (s.natureOfSpaceId == 0) return fail({ it }, "natureOfSpace", "Please select Nature of Space")
        if (s.natureOfSpaceLabel.equals("Other", true) && s.natureOfSpaceOther.trim().isEmpty())
            return fail({ it.copy(natureOfSpaceOtherError = "Please specify Nature of Space") }, "natureOfSpaceOther")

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

        if (s.solarScheme == null) return fail({ it }, "solarScheme", "Please select Solar Scheme awareness")
        if (s.solarScheme == "Yes" && s.schemeName.trim().isEmpty())
            return fail({ it.copy(schemeNameError = "Please enter scheme name") }, "schemeName")

        if (s.solarInstallationId == 0) return fail({ it }, "solarInstallation", "Please select Solar Installation preference")
        if (s.financialSupport == null) return fail({ it }, "financialSupport", "Please select Financial Support preference")
        // (photo ka check ab sabse end me hai, kyunki Capture Image form ke last me aa gaya hai)
        if (s.enterprisePwD == null) return fail({ it }, "pwd", "कृपया दिव्यांग से संबंधित विकल्प चुनें")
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
        if (hours <= 0 || hours > MAX_OPERATING_HOURS)
            return fail({ it.copy(businessHoursError = "कृपया 1 से 15 घंटे के बीच मान दर्ज करें") }, "businessHours")

        if (s.totalPeople.isBlank()) return fail({ it.copy(totalPeopleError = "यह फ़ील्ड अनिवार्य है") }, "totalPeople")
        if (s.paidEmployees.isBlank()) return fail({ it.copy(paidEmployeesError = "यह फ़ील्ड अनिवार्य है") }, "paidEmployees")
        if (s.femaleEmployees.isBlank()) return fail({ it.copy(femaleEmployeesError = "यह फ़ील्ड अनिवार्य है") }, "femaleEmployees")

        // Salaried / Women employees kul logon se zyada nahi ho sakte
        paidEmployeesError(s.totalPeople, s.paidEmployees)?.let { msg ->
            return fail({ it.copy(paidEmployeesError = msg) }, "paidEmployees")
        }
        femaleEmployeesError(s.totalPeople, s.femaleEmployees)?.let { msg ->
            return fail({ it.copy(femaleEmployeesError = msg) }, "femaleEmployees")
        }

        if (s.educationLabel == "शिक्षा स्तर चुनें") return fail({ it }, "education", "कृपया शिक्षा स्तर चुनें")
        if (s.educationLabel == "अन्य औपचारिक शिक्षा" && s.otherEducation.isBlank())
            return fail({ it.copy(otherEducationError = "कृपया अन्य शिक्षा दर्ज करें") }, "otherEducation")

        if (s.loadAssessmentKw.isBlank()) return fail({ it.copy(loadAssessmentError = "Please enter technical load assessment") }, "loadAssessment")

        // Photo form ke end me hai, isliye check bhi sabse last me
        if (s.photoFileName.isBlank()) return fail({ it }, "photo", "Please upload a photo")

        return true
    }

    // -----------------------------------------------------------------
    // buildBeneficiary
    // -----------------------------------------------------------------
    private fun buildBeneficiary(): TblBeneficiary {
        val s = _state.value
        return TblBeneficiary(
            Age = "",
            AlternateMobileNo = s.alternateMobileNo,
            BlockId = s.blockId,
            CLF = s.clfName,
            CaptureDate = formatDate(Date().toString()),
            CategoryBusinessInstallationId = s.typeOfBusinessInstallId,
            CreatedBy = Prefs.getString("userId"),
            CreatedOn = formatDate(Date().toString()),
            DGCapacity = s.dgCapacity,
            DGYesAverageDailyHours = s.dgHours,
            DOB = s.dob,
            DistrictId = s.districtId,
            EnterpriseBusinId_other = s.typeOfEnterpriseOther,
            EnterpriseOwner_Gender = s.gender ?: "Female",
            EnterprisePhotoPath = s.photoFileName,
            GPId = s.gpId,
            Guardian_Gender = s.guardianGender ?: "Female",
            ISMobile = "1",
            IsActive = true,
            IsSamePrimayMobileNo = s.whatsAppSameAsPrimary,
            Latitude = s.latitude,
            Location = s.locationText,
            Longitude = s.longitude,
            NameofEnterprise = s.nameOfEnterprise,
            NameofEnterpriseOwner = s.nameOfOwner,
            NameofGuardian = s.nameOfGuardian,
            NameofSHG = s.shgName,
            NameofSHGMember = s.nameOfShgMemberInFamily,
            NatureofSpaceId = s.natureOfSpaceId,
            NatureofSpace_other = s.natureOfSpaceOther,
            OtherSourceEnergyMachineId = "",
            Pincode = s.pincode.toIntOrNull() ?: 0,
            PrimaryMobileNo = s.primaryMobileNo,
            Selection_RegCode = "",
            SiteAddress1st = s.address.trim(),
            SiteAddress2nd = "",
            SolarInstallationId = s.solarInstallationId,
            SpaceAvailableId = s.spaceAvailableId,
            SpaceAvailable_Area = s.spaceAvailableArea,
            StateId = s.stateId,
            SynDate = "",
            Temp_RegCode = "",
            TypeofEnterpriseBusinId = s.selectedBusinessId,
            TypeofRelative = 0,
            VO = s.voName,
            Village = s.village,
            WhatsAppMobileNo = s.whatsAppMobileNo,
            YNDieselGenerator = s.dieselGenerator ?: "No",
            YNFinancialSupport = s.financialSupport ?: "No",
            YNGovtSchemessubsidy = s.solarScheme ?: "No",
            YNGridconnection = s.gridConnection ?: "No",
            YNMotorAppliances = s.motorAppliances ?: "No",
            YearOfSHG = s.shgYear,
            uuid = s.uploadUuid,
            isExported = 0,
            DGAverageExpense = s.dgAvgExpense,
            IfYesTypeofMotor = s.typeOfMotor,
            isExportedImage = 0,
            ReferralId = s.referralId,
            SHGMember = if (s.shgMember == true) 1 else 0,
            IfYesSHGMISCode = "",
            SHGReceivedRFFund = s.shgReceivedRfFund ?: "",
            SHGReceivedCIFFund = "",
            RepaymentHappening = "",
            BankLinkageDone = s.bankLinkageDone ?: "",
            RegisterDate = s.registerDate,
            YesNoEnterprisePwD = s.enterprisePwD,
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
            YesNameofscheme = s.schemeName,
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
                        withContext(Dispatchers.Main) {
                            _events.emit(FormEvent.Toast("Data uploaded successfully, now uploading image..."))
                        }
                        val photoPath = beneficiary.EnterprisePhotoPath
                        if (!photoPath.isNullOrEmpty()) {
                            val imageBase64 = fetchImageFromSDCard(photoPath)
                            if (imageBase64.isNotEmpty()) {
                                val imageResponse = RetrofitClient.instance.uploadEnterpriseImage(
                                    "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg==",
                                    ImageUploadModel(getVersionReturn(), imageBase64, beneficiary.uuid!!, "png")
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
                            withContext(Dispatchers.Main) { _events.emit(FormEvent.Finish) }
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

    */
/** File pehle hi <1MB hai (badi ho to ImageUtils khud compress kar deta hai), seedha base64. *//*

    private suspend fun fetchImageFromSDCard(imageName: String): String = withContext(Dispatchers.IO) {
        val file = PersistentImageStore.getFile(getApplication(), imageName) ?: return@withContext ""
        ImageUtils.fileToBase64(file.absolutePath)
    }

    private fun fetchImageBase64(imageName: String): Bitmap? {
        val imgFile = PersistentImageStore.getFile(getApplication(), imageName) ?: return null
        return ImageUtils.decodeSampledBitmap(imgFile.absolutePath, 1024, 1024)
            ?.let { ImageUtils.rotateByExif(imgFile.absolutePath, it) }
    }

    private inline fun <reified T> readRawList(resId: Int): List<T> {
        val context = getApplication<Application>()
        val inputStream = context.resources.openRawResource(resId)
        val reader = InputStreamReader(inputStream)
        val type = object : TypeToken<List<T>>() {}.type
        return Gson().fromJson(reader, type)
    }

    // -----------------------------------------------------------------
    // Factory — since AndroidViewModel needs a custom constructor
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
            return FormViewModel(application, repository, rawResources, addReferral, editData) as T
        }
    }

    private companion object {
        const val MAX_OPERATING_HOURS = 15.0
        const val MAX_BACKDATE_DAYS = 30
    }
}*/



package com.pci.dewee.ui.login

import android.app.Application
import android.graphics.Bitmap
import android.os.Environment
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.pci.dewee.ui.data.network.RetrofitClient
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.refral.AddRefferalSaveModel
import com.pci.dewee.utill.NetworkUtils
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
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class FormUiState(
    val language: String = "Hindi",
    val isEditMode: Boolean = false,
    val uploadUuid: String = "",
    val referralId: Int = 0,

    /** API fieldName -> selected language ka final label. */
    val labels: Map<String, String> = emptyMap(),

    /** Inline errors for fields that have no dedicated *Error property (dropdowns, radios). Key = fieldKey. */
    val errors: Map<String, String> = emptyMap(),

    val latitude: String = "",
    val longitude: String = "",
    val locationText: String = "",
    val locationError: String? = null,

    val registerDate: String = "",
    val registerDateError: String? = null,
    /** Register Date picker ki minimum date (aaj - 30 din, ya referral date agar ye zyada naye ho). */
    val registerDateMinMillis: Long = 0L,
    val nameOfOwner: String = "",
    val nameOfOwnerError: String? = null,
    val gender: String? = null,
    val dob: String = "",
    val dobError: String? = null,
    val nameOfGuardian: String = "",
    val nameOfGuardianError: String? = null,
    val guardianGender: String? = null,
    val primaryMobileNo: String = "",
    val primaryMobileError: String? = null,
    val alternateMobileNo: String = "",
    val whatsAppSameAsPrimary: Boolean = false,
    val whatsAppMobileNo: String = "",

    val stateId: Int = 0,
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
    val address: String = "",
    val addressError: String? = null,

    val shgMember: Boolean? = null,
    val clfName: String = "",
    val clfError: String? = null,
    val shgName: String = "",
    val shgNameError: String? = null,
    val shgYear: String = "",
    val shgYearError: String? = null,
    val nameOfShgMemberInFamily: String = "",
    val nameOfShgMemberError: String? = null,
    val voName: String = "",
    val voError: String? = null,
    val shgReceivedRfFund: String? = null,
    val bankLinkageDone: String? = null,
    val bankLinkageError: String? = null,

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
    /** true => category Type of Enterprise se auto-set hai aur user badal nahi sakta. */
    val enterpriseCategoryLocked: Boolean = false,

    val typeOfBusinessInstallId: Int = 0,
    val typeOfBusinessInstallLabel: String = "Select Business installation",

    val spaceAvailableId: Int = 0,
    val spaceAvailableLabel: String = "Select Item",
    val spaceAvailableArea: String = "",
    val spaceAvailableAreaError: String? = null,

    val natureOfSpaceId: Int = 0,
    val natureOfSpaceLabel: String = "Select Item",
    val natureOfSpaceOther: String = "",
    val natureOfSpaceOtherVisible: Boolean = false,
    val natureOfSpaceOtherError: String? = null,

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

    val solarScheme: String? = null,
    val schemeName: String = "",
    val schemeNameError: String? = null,

    val solarInstallationId: Int = 0,
    val solarInstallationLabel: String = "Select Item",

    val financialSupport: String? = null,
    val enterprisePwD: String? = null,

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

    val educationId: Int? = null,
    val educationLabel: String = "शिक्षा स्तर चुनें",
    val otherEducation: String = "",
    val otherEducationVisible: Boolean = false,
    val otherEducationError: String? = null,

    val loadAssessmentKw: String = "",
    val loadAssessmentError: String? = null,
    val remarks: String = "",

    val photoFileName: String = "",
    val photoBitmap: Bitmap? = null,
    val photoError: String? = null,

    val languages: List<String> = listOf("Hindi", "English", "Odisha", "Marathi"),
    val businessTypes: List<Pair<Int, String>> = emptyList(),
    val enterpriseCategories: List<Pair<Int, String>> = emptyList(),
    val businessInstallations: List<Pair<Int, String>> = emptyList(),
    val natureOfSpaceOptions: List<Pair<Int, String>> = emptyList(),
    val solarInstallationOptions: List<Pair<Int, String>> = emptyList(),
    val spaceAvailableOptions: List<Pair<Int, String>> = emptyList(),
    val educationOptions: List<Pair<Int?, String>> = emptyList(),
    val yearOptions: List<String> = emptyList(),
    val districts: List<Pair<Int, String>> = emptyList(),
    val blocks: List<Pair<Int, String>> = emptyList(),
    val gps: List<Pair<Int, String>> = emptyList(),
    val states: List<Pair<Int, String>> = emptyList(),
    val stateName: String = "Bihar",

    val isSaving: Boolean = false,
    val isUploading: Boolean = false,
    val finished: Boolean = false,

    /** Sahmati (consent) popup: jab tak false hai form kaam nahi karega. Edit mode me true. */
    val consentAccepted: Boolean = false,
    /** Jaanchkarta (logged-in user) ka naam, user table se. */
    val investigatorName: String = ""
)

sealed interface FormEvent {
    data class Toast(val message: String) : FormEvent
    data class ScrollToField(val fieldKey: String) : FormEvent
    data object LaunchCamera : FormEvent
    data object Finish : FormEvent
}

/** Raw-JSON asset ids, injected so this file has no compile-time dependency on your R class. */
data class FormRawResources(
    val businessInstallationJson: Int,
    val natureSpaceJson: Int,
    val solarInstallationJson: Int,
    val spaceAvailableJson: Int
)

class FormViewModel(
    application: Application,
    private val repository: Repository,
    private val rawResources: FormRawResources,
    private val addReferral: AddRefferalSaveModel?,
    private val editData: TblBeneficiary?
) : AndroidViewModel(application) {

    // BusinessType_Id -> EnterpriseCategoryId
    private var typeCategoryMap: Map<Int, Int> = emptyMap()

    // Edit mode (purana saved form) me sahmati pehle se maani jaati hai
    private val _state = MutableStateFlow(
        FormUiState(isEditMode = editData != null, consentAccepted = editData != null)
    )
    val state: StateFlow<FormUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<FormEvent>()
    val events: SharedFlow<FormEvent> = _events.asSharedFlow()

    private var cachedLanguageJson: JSONArray? = null

    init {
        _state.update {
            it.copy(uploadUuid = editData?.uuid?.toString() ?: UUID.randomUUID().toString())
        }
        _state.update { it.copy(registerDateMinMillis = minRegisterDateMillis()) }
        loadYearOptions()
        viewModelScope.launch {
            loadReferenceData()
            loadEducationOptions()
            prefillFromReferralOrEdit()
            editData?.let { prefillEditMode(it) }
        }
        loadLanguagePreferenceAndLabels()
    }

    // -----------------------------------------------------------------
    // Reference data
    // -----------------------------------------------------------------
    private suspend fun loadReferenceData() {
        val businessTypes = repository.getAllTypeOfEnterPrise()
        val enterpriseCategories = repository.getAllEnterpriseCategory()
        val businessInstallations = readRawList<BusinessInstallation>(rawResources.businessInstallationJson)
        val natureOfSpace = readRawList<NatureSpace>(rawResources.natureSpaceJson)
        val solarInstallations = readRawList<SolarInstallation>(rawResources.solarInstallationJson)
        val spaceAvailable = readRawList<SpaceAvailable>(rawResources.spaceAvailableJson)
        val districts = repository.getDistrictsByState()
        val states = repository.getAllStates()

        // Type of Enterprise -> Category mapping (category auto-set ke liye)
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
                businessInstallations = businessInstallations.map { b -> b.BusinessInstallation_Id to b.BusinessInstallationInEng },
                natureOfSpaceOptions = natureOfSpace.map { n -> n.NatureSpace_Id to n.NatureSpaceInEng },
                solarInstallationOptions = solarInstallations.map { sVal -> sVal.SolarInstallation_Id to sVal.SolarInstallationInEng },
                spaceAvailableOptions = spaceAvailable.map { sp -> sp.SpaceAvailable_Id to sp.SpaceAvailableInEng },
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
    // Language / labels
    // -----------------------------------------------------------------
    private fun loadLanguagePreferenceAndLabels() {
        viewModelScope.launch {
            val user = repository.getUser()
            val lang = user?.Language ?: "Hindi"
            _state.update {
                it.copy(
                    language = lang,
                    // TODO: user entity me naam ka jo field hai wo likho (Name / UserName / FullName ...)
                    investigatorName = user?.Name?.toString().orEmpty()
                )
            }
            loadLabelsAndBind(lang)
        }
    }

    /** Dropdown se language badalne par. Cache hai to turant badalta hai. */
    fun onLanguageSelected(language: String) {
        Prefs.putString("language", language)
        _state.update { it.copy(language = language) }
        if (cachedLanguageJson != null) applyLabels(language) else loadLabelsAndBind(language)
    }

    /** BeneficiaryDataBinder wala logic: JSON se selected language ka final label banata hai. */
    private fun applyLabels(language: String) {
        val arr = cachedLanguageJson ?: return
        val map = mutableMapOf<String, String>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val key = obj.keys().next()
            val data = obj.getJSONObject(key)
            val english = data.optString("English", "").takeIf { it != "null" }.orEmpty()
            val hindi = data.optString("Hindi", "").takeIf { it != "null" }.orEmpty()
            val odisha = data.optString("Odisha", "").takeIf { it != "null" }.orEmpty()
            val marathi = data.optString("Marathi", "").takeIf { it != "null" }.orEmpty()

            val label = when (language) {
                "Hindi" -> if (hindi.isNotEmpty() && english.isNotEmpty()) "$english / $hindi" else hindi.ifEmpty { english }
                "English" -> english
                "Odisha" -> if (odisha.isNotEmpty() && english.isNotEmpty()) "$english / $odisha" else odisha.ifEmpty { english }
                "Marathi" -> if (marathi.isNotEmpty() && english.isNotEmpty()) "$english / $marathi" else marathi.ifEmpty { english }
                else -> english
            }
            if (label.isNotBlank()) map[key] = label
        }
        _state.update { it.copy(labels = map) }

        Log.d(
            "LABELS", "lang=$language total=${map.size} " +
                    "year=${map["BusinessOperatingHistoryYear"]} | " +
                    "totalYears=${map["BusinessOperatingHistoryTotalYear"]} | " +
                    "days=${map["DailyOperatingDays"]} | " +
                    "hours=${map["DailyOperatingHours"]}"
        )
    }

    private fun loadLabelsAndBind(language: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (NetworkUtils.isNetworkAvailable(getApplication())) {
                    val response = repository.getBeneficiaryModel(language)
                    if (response.Success) {
                        Log.d("LABELS", "source=API lang=$language")
                        saveApiDataToRoom(response.Data)
                        cachedLanguageJson = convertToJsonArray(response.Data)
                        applyLabels(language)
                    } else {
                        Log.d("LABELS", "source=ROOM (Success=false) lang=$language")
                        loadFromRoom(language)
                    }
                } else {
                    Log.d("LABELS", "source=ROOM (no network) lang=$language")
                    loadFromRoom(language)
                }
            } catch (e: Exception) {
                Log.e("LABELS", "source=ROOM (exception) lang=$language", e)
                loadFromRoom(language)
            }
        }
    }

    private suspend fun loadFromRoom(language: String) {
        val roomData = repository.getAllFields()
        if (roomData.isNotEmpty()) {
            cachedLanguageJson = roomDataToJsonArray(roomData)
            applyLabels(language)
        } else {
            _events.emit(FormEvent.Toast("No Offline Data Found"))
        }
    }

    private suspend fun saveApiDataToRoom(response: List<Map<String, LanguageLabel>>) {
        val list = mutableListOf<BeneficiaryFieldEntity>()
        response.forEach { map ->
            map.forEach { (key, value) ->
                list.add(
                    BeneficiaryFieldEntity(
                        fieldName = key,
                        englishLabel = value.English ?: "",
                        hindiLabel = value.Hindi ?: "",
                        odishaLabel = value.Odisha ?: "",
                        karnatakLabel = value.Karnatak ?: "",
                        marathiLabel = value.Marathi ?: ""
                    )
                )
            }
        }
        repository.deleteAllFields()
        repository.insertAllFields(list)
    }

    private fun roomDataToJsonArray(list: List<BeneficiaryFieldEntity>): JSONArray {
        val jsonArray = JSONArray()
        list.forEach { item ->
            val inner = JSONObject().apply {
                put("English", item.englishLabel)
                put("Hindi", item.hindiLabel)
                put("Odisha", item.odishaLabel)
                put("Karnataka", item.karnatakLabel)
                put("Marathi", item.marathiLabel)
            }
            jsonArray.put(JSONObject().put(item.fieldName, inner))
        }
        return jsonArray
    }

    private fun convertToJsonArray(response: List<Map<String, LanguageLabel>>): JSONArray {
        val jsonArray = JSONArray()
        response.forEach { map ->
            val obj = JSONObject()
            map.forEach { (key, value) ->
                val inner = JSONObject().apply {
                    put("Hindi", value.Hindi)
                    put("English", value.English)
                    put("Odisha", value.Odisha)
                    put("Karnataka", value.Karnatak)
                    put("Marathi", value.Marathi)
                }
                obj.put(key, inner)
            }
            jsonArray.put(obj)
        }
        return jsonArray
    }

    // -----------------------------------------------------------------
    // Prefill
    // -----------------------------------------------------------------
    private suspend fun prefillFromReferralOrEdit() {
        if (addReferral != null) {
            _state.update {
                it.copy(
                    nameOfOwner = addReferral.NameofOwner ?: "",
                    primaryMobileNo = addReferral.PrimaryMobileNo ?: "",
                    referralId = addReferral.ReferralId ?: 0
                )
            }

            // Referral ka Type of Enterprise preselect karo.
            // businessTypes loadReferenceData() me pehle hi load ho chuke hain.
            val typeId = addReferral.TypeofEnterprise
            val typeLabel = _state.value.businessTypes
                .firstOrNull { it.first == typeId }?.second
            if (typeId != 0 && typeLabel != null) {
                onBusinessTypeSelected(typeId, typeLabel)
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
                address = data.SiteAddress1st ?: "",
                primaryMobileNo = data.PrimaryMobileNo ?: "",
                nameOfEnterprise = data.NameofEnterprise ?: "",
                nameOfOwner = data.NameofEnterpriseOwner ?: "",
                nameOfGuardian = data.NameofGuardian ?: "",
                nameOfShgMemberInFamily = data.NameofSHGMember ?: "",
                typeOfEnterpriseOther = data.EnterpriseBusinId_other ?: "",
                natureOfSpaceOther = data.NatureofSpace_other ?: "",
                dgCapacity = data.DGCapacity ?: "",
                dgHours = data.DGYesAverageDailyHours ?: "",
                dob = data.DOB ?: "",
                locationText = data.Location ?: "",
                spaceAvailableArea = data.SpaceAvailable_Area ?: "",
                dgAvgExpense = data.DGAverageExpense ?: "",
                typeOfMotor = data.IfYesTypeofMotor ?: "",
                whatsAppMobileNo = data.WhatsAppMobileNo ?: "",
                loadAssessmentKw = data.LoadEnterprisekW ?: "",
                remarks = data.Remarks ?: "",
                monthlyIncome = data.MonthlyBusinessRevenue?.toString() ?: "",
                totalBusinessYears = data.BusinessOperatingHistoryTotalYear?.toInt()?.toString() ?: "",
                businessDays = data.DailyOperatingDays?.toString() ?: "",
                businessHours = data.DailyOperatingHours?.toString() ?: "",
                totalPeople = data.NoofEmployeesRegular?.toString() ?: "",
                paidEmployees = data.NoofPaidEmployees?.toString() ?: "",
                femaleEmployees = data.NoofWomenEmployees?.toString() ?: "",
                enterprisePwD = data.YesNoEnterprisePwD,
                businessStartYear = data.BusinessOperatingHistoryYear?.toString() ?: "Select Year",
                gender = data.EnterpriseOwner_Gender,
                guardianGender = data.Guardian_Gender,
                dieselGenerator = data.YNDieselGenerator,
                financialSupport = data.YNFinancialSupport,
                solarScheme = data.YNGovtSchemessubsidy,
                schemeName = data.YesNameofscheme ?: "",
                gridConnection = data.YNGridconnection,
                motorAppliances = data.YNMotorAppliances,
                shgMember = data.SHGMember == 1,
                clfName = data.CLF ?: "",
                shgName = data.NameofSHG ?: "",
                voName = data.VO ?: "",
                shgYear = data.YearOfSHG ?: "",
                shgReceivedRfFund = data.SHGReceivedRFFund,
                bankLinkageDone = data.BankLinkageDone,
                stateId = data.StateId ?: it.stateId,
                stateName = it.states.firstOrNull { s -> s.first == (data.StateId ?: it.stateId) }?.second ?: it.stateName,
                latitude = data.Latitude ?: "",
                longitude = data.Longitude ?: "",
                whatsAppSameAsPrimary = data.PrimaryMobileNo != null && data.PrimaryMobileNo == data.WhatsAppMobileNo,
                photoFileName = data.EnterprisePhotoPath ?: "",
                referralId = data.ReferralId ?: 0,
                selectedBusinessId = data.TypeofEnterpriseBusinId ?: 0,
                selectedBusinessLabel = it.businessTypes.firstOrNull { b -> b.first == data.TypeofEnterpriseBusinId }?.second
                    ?: "Select Type Of Enterprise",
                selectedEnterpriseCategoryId = data.EnterpriseCategory ?: 0,
                selectedEnterpriseCategoryLabel = it.enterpriseCategories.firstOrNull { c -> c.first == data.EnterpriseCategory }?.second
                    ?: "Select Type Of Enterprise Category",
                // saved category ho to disabled; Type of Enterprise badalne par auto-update hogi
                enterpriseCategoryLocked = (data.EnterpriseCategory ?: 0) != 0,
                natureOfSpaceId = data.NatureofSpaceId ?: 0,
                natureOfSpaceLabel = it.natureOfSpaceOptions.firstOrNull { n -> n.first == data.NatureofSpaceId }?.second
                    ?: "Select Item",
                solarInstallationId = data.SolarInstallationId ?: 0,
                solarInstallationLabel = it.solarInstallationOptions.firstOrNull { sVal -> sVal.first == data.SolarInstallationId }?.second
                    ?: "Select Item",
                spaceAvailableId = data.SpaceAvailableId ?: 0,
                spaceAvailableLabel = it.spaceAvailableOptions.firstOrNull { sp -> sp.first == data.SpaceAvailableId }?.second
                    ?: "Select Item",
                typeOfBusinessInstallId = data.CategoryBusinessInstallationId ?: 0,
                typeOfBusinessInstallLabel = it.businessInstallations.firstOrNull { b -> b.first == data.CategoryBusinessInstallationId }?.second
                    ?: "Select Business installation"
            )
        }

        val bmp = fetchImageBase64(data.EnterprisePhotoPath.toString())
        _state.update { it.copy(photoBitmap = bmp) }

        selectDistrict(data.DistrictId, presetBlockId = data.BlockId, presetGpId = data.GPId)
    }

    /** Loads blocks for a district and (optionally) preselects a block + GP, e.g. for edit mode. */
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
    // Field update handlers — called from Compose
    // -----------------------------------------------------------------
    fun onLocationDetected(lat: String, lng: String, address: String) =
        _state.update { it.copy(latitude = lat, longitude = lng, locationText = address, locationError = null) }

    /**
     * Sahmati popup me "सहमति दें" dabane par: consent accept + hitgrahi ka naam aur gaon
     * form ke Owner Name / Village me chale jaate hain.
     */
    fun onConsentAccepted(name: String, place: String) = _state.update {
        it.copy(
            consentAccepted = true,
            nameOfOwner = name, nameOfOwnerError = null,
            village = place, villageError = null
        )
    }

    // ---- Register Date rules: max 30 din purani, aur referral date ke baad (agar referral se aaya ho) ----
    private fun startOfDay(millis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun parseDateMillis(text: String?): Long? {
        if (text.isNullOrBlank()) return null
        val patterns = listOf(
            "yyyy-MM-dd", "yyyy-M-d", "dd-MM-yyyy", "dd/MM/yyyy", "dd-MMM-yyyy",
            "yyyy-MM-dd'T'HH:mm:ss", "MMM dd, yyyy hh:mm:ss a"
        )
        for (p in patterns) {
            try {
                val d = SimpleDateFormat(p, Locale.ENGLISH).apply { isLenient = false }.parse(text.trim())
                if (d != null) return startOfDay(d.time)
            } catch (_: Exception) {
            }
        }
        return null
    }

    /** Referral date (millis, din ki shuruaat). TODO: AddRefferalSaveModel me jo field referral date ka hai, uska naam yahan likho. */
    private fun referralDateMillis(): Long? = parseDateMillis(addReferral?.ReferralDate)

    private fun thirtyDaysAgoMillis(): Long = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, -MAX_BACKDATE_DAYS)
    }.timeInMillis.let { startOfDay(it) }

    /** Allowed sabse purani Register Date. */
    private fun minRegisterDateMillis(): Long {
        val limit = thirtyDaysAgoMillis()
        val ref = referralDateMillis()
        return if (ref != null) maxOf(limit, ref) else limit
    }

    fun onRegisterDateChanged(date: String) = _state.update { it.copy(registerDate = date, registerDateError = null) }
    fun onDobChanged(date: String) = _state.update { it.copy(dob = date, dobError = null) }
    fun onNameOfOwnerChanged(v: String) = _state.update { it.copy(nameOfOwner = v, nameOfOwnerError = null) }
    fun onGenderChanged(v: String) = _state.update { it.copy(gender = v, errors = it.errors - "gender") }
    fun onNameOfGuardianChanged(v: String) = _state.update { it.copy(nameOfGuardian = v, nameOfGuardianError = null) }
    fun onGuardianGenderChanged(v: String) = _state.update { it.copy(guardianGender = v, errors = it.errors - "guardianGender") }

    fun onPrimaryMobileChanged(v: String) = _state.update {
        it.copy(
            primaryMobileNo = v,
            primaryMobileError = null,
            whatsAppMobileNo = if (it.whatsAppSameAsPrimary) v else it.whatsAppMobileNo
        )
    }

    fun onAlternateMobileChanged(v: String) = _state.update { it.copy(alternateMobileNo = v) }

    fun onWhatsAppSameAsPrimaryChanged(checked: Boolean) = _state.update {
        it.copy(whatsAppSameAsPrimary = checked, whatsAppMobileNo = if (checked) it.primaryMobileNo else "")
    }

    fun onWhatsAppMobileChanged(v: String) = _state.update { it.copy(whatsAppMobileNo = v) }
    fun onVillageChanged(v: String) = _state.update { it.copy(village = v, villageError = null) }
    fun onAddressChanged(v: String) = _state.update { it.copy(address = v, addressError = null) }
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

    fun onShgMemberChanged(isYes: Boolean) = _state.update {
        it.copy(
            shgMember = isYes,
            clfName = "", shgName = "", voName = "", shgYear = "",
            shgReceivedRfFund = null, bankLinkageDone = null,
            clfError = null, shgNameError = null, voError = null, shgYearError = null,
            errors = it.errors - "shgMember"
        )
    }

    fun onClfNameChanged(v: String) = _state.update { it.copy(clfName = v, clfError = null) }
    fun onShgNameChanged(v: String) = _state.update { it.copy(shgName = v, shgNameError = null) }
    fun onShgMemberInFamilyChanged(v: String) = _state.update { it.copy(nameOfShgMemberInFamily = v, nameOfShgMemberError = null) }
    fun onVoNameChanged(v: String) = _state.update { it.copy(voName = v, voError = null) }

    fun onShgYearChanged(v: String) {
        // Don't show "required/4 digits" while the user is still typing; only flag clearly invalid years once 4 digits are in.
        val error = if (v.length == 4) validateSHGYear(v).second else null
        _state.update { it.copy(shgYear = v, shgYearError = error) }
    }

    fun onRfFundChanged(v: String) = _state.update { it.copy(shgReceivedRfFund = v) }
    fun onBankLinkageChanged(v: String) = _state.update { it.copy(bankLinkageDone = v, bankLinkageError = null, errors = it.errors - "bankLinkage") }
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

                // Category, Type of Enterprise ke EnterpriseCategoryId se auto-set
                selectedEnterpriseCategoryId = cat?.first ?: 0,
                selectedEnterpriseCategoryLabel = cat?.second ?: "Select Type Of Enterprise Category",
                enterpriseCategoryOtherVisible = catOther,
                enterpriseCategoryOther = "",
                enterpriseCategoryOtherError = null,
                // map me category mili to disabled, warna user khud chun sakta hai
                enterpriseCategoryLocked = cat != null,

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

    fun onBusinessInstallSelected(id: Int, label: String) =
        _state.update { it.copy(typeOfBusinessInstallId = id, typeOfBusinessInstallLabel = label, errors = it.errors - "businessInstall") }

    fun onSpaceAvailableSelected(id: Int, label: String) {
        val noSpace = label.contains("no space", ignoreCase = true)
        _state.update {
            it.copy(
                spaceAvailableId = id,
                spaceAvailableLabel = label,
                spaceAvailableArea = if (noSpace) "" else it.spaceAvailableArea,
                spaceAvailableAreaError = null,
                errors = it.errors - "spaceAvailable"
            )
        }
    }

    fun onSpaceAvailableAreaChanged(v: String) = _state.update { it.copy(spaceAvailableArea = v, spaceAvailableAreaError = null) }

    fun onNatureOfSpaceSelected(id: Int, label: String) {
        val other = label.equals("Other", true)
        _state.update {
            it.copy(
                natureOfSpaceId = id,
                natureOfSpaceLabel = label,
                natureOfSpaceOtherVisible = other,
                natureOfSpaceOtherError = null,
                errors = it.errors - "natureOfSpace"
            )
        }
    }

    fun onNatureOfSpaceOtherChanged(v: String) = _state.update { it.copy(natureOfSpaceOther = v, natureOfSpaceOtherError = null) }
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

    fun onSolarSchemeChanged(v: String) = _state.update {
        it.copy(
            solarScheme = v,
            schemeName = if (v == "Yes") it.schemeName else "",
            schemeNameError = null,
            errors = it.errors - "solarScheme"
        )
    }

    fun onSchemeNameChanged(v: String) = _state.update { it.copy(schemeName = v, schemeNameError = null) }

    fun onSolarInstallationSelected(id: Int, label: String) =
        _state.update { it.copy(solarInstallationId = id, solarInstallationLabel = label, errors = it.errors - "solarInstallation") }

    fun onFinancialSupportChanged(v: String) = _state.update { it.copy(financialSupport = v, errors = it.errors - "financialSupport") }
    fun onEnterprisePwDChanged(v: String) = _state.update { it.copy(enterprisePwD = v, errors = it.errors - "pwd") }
    fun onMonthlyIncomeChanged(v: String) = _state.update { it.copy(monthlyIncome = v, monthlyIncomeError = null) }

    /**
     * Business start year chunte hi "kitne varsh se business chala rahe hain" apne aap bhar jata hai
     * (is saal - chuna hua saal). "Select Year" par field khaali ho jata hai.
     */
    fun onBusinessStartYearSelected(v: String) {
        val startYear = v.toIntOrNull()                       // "Select Year" par null
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        _state.update {
            it.copy(
                businessStartYear = v,
                totalBusinessYears = if (startYear != null)
                    (currentYear - startYear).coerceAtLeast(0).toString()
                else "",
                totalBusinessYearsError = null,
                errors = it.errors - "businessStartYear"
            )
        }
    }

    fun onTotalBusinessYearsChanged(v: String) = _state.update { it.copy(totalBusinessYears = v, totalBusinessYearsError = null) }
    fun onBusinessDaysChanged(v: String) = _state.update { it.copy(businessDays = v, businessDaysError = null) }

    /** Max 15 ghante. 15 se zyada likhte hi turant error dikhta hai. */
    fun onBusinessHoursChanged(v: String) {
        var text = v
        if (text.count { it == '.' } > 1) text = text.dropLast(1)
        if (text.contains(".")) {
            val parts = text.split(".")
            if (parts.size == 2 && parts[1].length > 1) text = text.dropLast(1)
        }
        val num = text.toDoubleOrNull()
        val error = if (num != null && num > MAX_OPERATING_HOURS) "अधिकतम 15 घंटे ही दर्ज करें" else null
        _state.update { it.copy(businessHours = text, businessHoursError = error) }
    }

    // ---- Employees: salaried <= total people, women <= salaried (auto-check) ----
    private fun paidEmployeesError(total: String, paid: String): String? {
        val t = total.toIntOrNull() ?: return null
        val p = paid.toIntOrNull() ?: return null
        return if (p > t) "सैलरी पाने वाले कर्मचारी कुल लोगों ($t) से ज़्यादा नहीं हो सकते" else null
    }

    /** Women, "kitne logon ko salary milti hai" (paid) se zyada nahi ho sakti. */
    private fun femaleEmployeesError(paid: String, female: String): String? {
        val p = paid.toIntOrNull() ?: return null
        val f = female.toIntOrNull() ?: return null
        return if (f > p) "महिला कर्मचारी सैलरी पाने वाले कर्मचारियों ($p) से ज़्यादा नहीं हो सकतीं" else null
    }

    /** Total badalne par sirf paid dobara check hota hai (women ab paid se compare hoti hain). */
    fun onTotalPeopleChanged(v: String) = _state.update {
        it.copy(
            totalPeople = v,
            totalPeopleError = null,
            paidEmployeesError = paidEmployeesError(v, it.paidEmployees)
        )
    }

    /** Paid badalne par women dobara check hoti hain. */
    fun onPaidEmployeesChanged(v: String) = _state.update {
        it.copy(
            paidEmployees = v,
            paidEmployeesError = paidEmployeesError(it.totalPeople, v),
            femaleEmployeesError = femaleEmployeesError(v, it.femaleEmployees)
        )
    }

    fun onFemaleEmployeesChanged(v: String) = _state.update {
        it.copy(
            femaleEmployees = v,
            femaleEmployeesError = femaleEmployeesError(it.paidEmployees, v)
        )
    }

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
    // Validation
    // -----------------------------------------------------------------
    private fun validateSHGYear(yearText: String?): Pair<Boolean, String?> = when {
        yearText.isNullOrBlank() || yearText == "0" -> false to "Establishment Year of SHG is required"
        yearText.length != 4 -> false to "Year must be exactly 4 digits"
        else -> {
            val year = yearText.toIntOrNull()
            if (year == null) {
                false to "Invalid year format"
            } else {
                val currentYear = Calendar.getInstance().get(Calendar.YEAR)
                when {
                    year < 2004 -> false to "Year must be 2005 or later"
                    year > currentYear -> false to "Year cannot be in the future"
                    else -> true to null
                }
            }
        }
    }

    private fun isValidPhoneNumber(phone: String) = phone.length == 10 && phone.all { it.isDigit() }

    private fun isValidPincode(pin: String) = pin.length == 6 && pin.all { it.isDigit() }

    fun validateFields(): Boolean {
        val s = _state.value

        // Sahmati ke bina save / sync nahi ho sakta (popup ke saath double safety)
        if (!s.consentAccepted) {
            viewModelScope.launch { _events.emit(FormEvent.Toast("पहले सहमति प्रपत्र स्वीकार करें")) }
            return false
        }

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

        // Register Date: max 30 din purani; referral se aaya ho to referral date ke baad. Edit me date na badli ho to skip.
        val dateUnchanged = s.isEditMode && editData?.RegisterDate == s.registerDate
        if (!dateUnchanged) {
            val reg = parseDateMillis(s.registerDate)
            if (reg != null && reg < minRegisterDateMillis()) {
                val ref = referralDateMillis()
                val msg = if (ref != null && ref >= thirtyDaysAgoMillis())
                    "Register Date referral date (${SimpleDateFormat("dd-MMM-yyyy", Locale.ENGLISH).format(Date(ref))}) ya uske baad ki honi chahiye"
                else
                    "Register Date 30 din se purani nahi ho sakti"
                return fail({ it.copy(registerDateError = msg) }, "registerDate", msg)
            }
        }
        if (s.locationText.isBlank()) return fail({ it.copy(locationError = "Please select location or turn on GPS") }, "location")
        if (s.districtId == 0) return fail({ it.copy(districtError = "Please select a District") }, "district", "Please select a District")
        if (s.blockId == 0) return fail({ it.copy(blockError = "Please select a Block") }, "block", "Please select a Block")
        if (s.gpId == 0) return fail({ it.copy(gpError = "Please select a Gram Panchayat") }, "gp", "Please select a Gram Panchayat")
        if (s.village.isBlank()) return fail({ it.copy(villageError = "Village Name is required") }, "village")
        if (s.shgMember == null) return fail({ it }, "shgMember", "Please select whether the person is a SHG member")

        if (s.shgMember) {
            if (s.clfName.isBlank()) return fail({ it.copy(clfError = "CLF Name is required") }, "clf")
            if (s.shgName.isBlank()) return fail({ it.copy(shgNameError = "SHG Name is required") }, "shgName")
            val (valid, err) = validateSHGYear(s.shgYear)
            if (!valid) return fail({ it.copy(shgYearError = err) }, "shgYear")
            if (s.nameOfShgMemberInFamily.isBlank())
                return fail({ it.copy(nameOfShgMemberError = "Name of SHG Member in family is required") }, "shgMemberFamily")
            if (s.voName.isBlank()) return fail({ it.copy(voError = "VO Name is required") }, "vo")
            if (s.bankLinkageDone == null) return fail({ it }, "bankLinkage", "Please select whether bank linkage is done")
        }

        if (s.nameOfEnterprise.isBlank()) return fail({ it.copy(nameOfEnterpriseError = "Name of Enterprise is required") }, "nameOfEnterprise")
        if (s.selectedBusinessId == 0) return fail({ it }, "businessType", "Select Type of Enterprise")
        if (s.typeOfEnterpriseOtherVisible && s.typeOfEnterpriseOther.isBlank())
            return fail({ it.copy(typeOfEnterpriseOtherError = "Please enter the type of enterprise") }, "typeOfEnterpriseOther")

        if (s.selectedEnterpriseCategoryId == 0) return fail({ it }, "enterpriseCategory", "Select Type of Enterprise Category")
        if (s.enterpriseCategoryOtherVisible && s.enterpriseCategoryOther.isBlank())
            return fail({ it.copy(enterpriseCategoryOtherError = "Please enter enterprise category") }, "enterpriseCategoryOther")

        if (s.nameOfOwner.isBlank()) return fail({ it.copy(nameOfOwnerError = "Owner Name is required") }, "nameOfOwner")
        if (s.gender == null) return fail({ it }, "gender", "Select Gender")
        if (s.dob.isBlank()) return fail({ it.copy(dobError = "Date of Birth is required") }, "dob")
        if (s.nameOfGuardian.isBlank()) return fail({ it.copy(nameOfGuardianError = "Guardian Name is required") }, "nameOfGuardian")
        if (s.guardianGender == null) return fail({ it }, "guardianGender", "Select Gender for Guardian")

        if (s.primaryMobileNo.isBlank()) return fail({ it.copy(primaryMobileError = "Primary Mobile Number is required") }, "primaryMobile")
        if (!isValidPhoneNumber(s.primaryMobileNo)) return fail({ it.copy(primaryMobileError = "Enter valid 10 digit mobile number") }, "primaryMobile")

        if (s.address.isBlank()) return fail({ it.copy(addressError = "Address is required") }, "address")
        if (s.pincode.isBlank()) return fail({ it.copy(pincodeError = "Pin Code is required") }, "pincode")
        if (!isValidPincode(s.pincode)) return fail({ it.copy(pincodeError = "PIN code must be exactly 6 digits") }, "pincode")

        if (s.typeOfBusinessInstallId == 0) return fail({ it }, "businessInstall", "Please select Type of Business Install")
        if (s.spaceAvailableId == 0) return fail({ it }, "spaceAvailable", "Please select space available")
        if (s.spaceAvailableArea.trim().isEmpty())
            return fail({ it.copy(spaceAvailableAreaError = "Enter Space Available Area (sq.ft)") }, "spaceAvailableArea")

        if (s.natureOfSpaceId == 0) return fail({ it }, "natureOfSpace", "Please select Nature of Space")
        if (s.natureOfSpaceLabel.equals("Other", true) && s.natureOfSpaceOther.trim().isEmpty())
            return fail({ it.copy(natureOfSpaceOtherError = "Please specify Nature of Space") }, "natureOfSpaceOther")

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

        if (s.solarScheme == null) return fail({ it }, "solarScheme", "Please select Solar Scheme awareness")
        if (s.solarScheme == "Yes" && s.schemeName.trim().isEmpty())
            return fail({ it.copy(schemeNameError = "Please enter scheme name") }, "schemeName")

        if (s.solarInstallationId == 0) return fail({ it }, "solarInstallation", "Please select Solar Installation preference")
        if (s.financialSupport == null) return fail({ it }, "financialSupport", "Please select Financial Support preference")
        // (photo ka check ab sabse end me hai, kyunki Capture Image form ke last me aa gaya hai)
        if (s.enterprisePwD == null) return fail({ it }, "pwd", "कृपया दिव्यांग से संबंधित विकल्प चुनें")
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
        if (hours <= 0 || hours > MAX_OPERATING_HOURS)
            return fail({ it.copy(businessHoursError = "कृपया 1 से 15 घंटे के बीच मान दर्ज करें") }, "businessHours")

        if (s.totalPeople.isBlank()) return fail({ it.copy(totalPeopleError = "यह फ़ील्ड अनिवार्य है") }, "totalPeople")
        if (s.paidEmployees.isBlank()) return fail({ it.copy(paidEmployeesError = "यह फ़ील्ड अनिवार्य है") }, "paidEmployees")
        if (s.femaleEmployees.isBlank()) return fail({ it.copy(femaleEmployeesError = "यह फ़ील्ड अनिवार्य है") }, "femaleEmployees")

        // Salaried <= kul log, aur women <= salaried
        paidEmployeesError(s.totalPeople, s.paidEmployees)?.let { msg ->
            return fail({ it.copy(paidEmployeesError = msg) }, "paidEmployees")
        }
        femaleEmployeesError(s.paidEmployees, s.femaleEmployees)?.let { msg ->
            return fail({ it.copy(femaleEmployeesError = msg) }, "femaleEmployees")
        }

        if (s.educationLabel == "शिक्षा स्तर चुनें") return fail({ it }, "education", "कृपया शिक्षा स्तर चुनें")
        if (s.educationLabel == "अन्य औपचारिक शिक्षा" && s.otherEducation.isBlank())
            return fail({ it.copy(otherEducationError = "कृपया अन्य शिक्षा दर्ज करें") }, "otherEducation")

        if (s.loadAssessmentKw.isBlank()) return fail({ it.copy(loadAssessmentError = "Please enter technical load assessment") }, "loadAssessment")

        // Photo form ke end me hai, isliye check bhi sabse last me
        if (s.photoFileName.isBlank()) return fail({ it }, "photo", "Please upload a photo")

        return true
    }

    // -----------------------------------------------------------------
    // buildBeneficiary
    // -----------------------------------------------------------------
    private fun buildBeneficiary(): TblBeneficiary {
        val s = _state.value
        return TblBeneficiary(
            Age = "",
            AlternateMobileNo = s.alternateMobileNo,
            BlockId = s.blockId,
            CLF = s.clfName,
            CaptureDate = formatDate(Date().toString()),
            CategoryBusinessInstallationId = s.typeOfBusinessInstallId,
            CreatedBy = Prefs.getString("userId"),
            CreatedOn = formatDate(Date().toString()),
            DGCapacity = s.dgCapacity,
            DGYesAverageDailyHours = s.dgHours,
            DOB = s.dob,
            DistrictId = s.districtId,
            EnterpriseBusinId_other = s.typeOfEnterpriseOther,
            EnterpriseOwner_Gender = s.gender ?: "Female",
            EnterprisePhotoPath = s.photoFileName,
            GPId = s.gpId,
            Guardian_Gender = s.guardianGender ?: "Female",
            ISMobile = "1",
            IsActive = true,
            IsSamePrimayMobileNo = s.whatsAppSameAsPrimary,
            Latitude = s.latitude,
            Location = s.locationText,
            Longitude = s.longitude,
            NameofEnterprise = s.nameOfEnterprise,
            NameofEnterpriseOwner = s.nameOfOwner,
            NameofGuardian = s.nameOfGuardian,
            NameofSHG = s.shgName,
            NameofSHGMember = s.nameOfShgMemberInFamily,
            NatureofSpaceId = s.natureOfSpaceId,
            NatureofSpace_other = s.natureOfSpaceOther,
            OtherSourceEnergyMachineId = "",
            Pincode = s.pincode.toIntOrNull() ?: 0,
            PrimaryMobileNo = s.primaryMobileNo,
            Selection_RegCode = "",
            SiteAddress1st = s.address.trim(),
            SiteAddress2nd = "",
            SolarInstallationId = s.solarInstallationId,
            SpaceAvailableId = s.spaceAvailableId,
            SpaceAvailable_Area = s.spaceAvailableArea,
            StateId = s.stateId,
            SynDate = "",
            Temp_RegCode = "",
            TypeofEnterpriseBusinId = s.selectedBusinessId,
            TypeofRelative = 0,
            VO = s.voName,
            Village = s.village,
            WhatsAppMobileNo = s.whatsAppMobileNo,
            YNDieselGenerator = s.dieselGenerator ?: "No",
            YNFinancialSupport = s.financialSupport ?: "No",
            YNGovtSchemessubsidy = s.solarScheme ?: "No",
            YNGridconnection = s.gridConnection ?: "No",
            YNMotorAppliances = s.motorAppliances ?: "No",
            YearOfSHG = s.shgYear,
            uuid = s.uploadUuid,
            isExported = 0,
            DGAverageExpense = s.dgAvgExpense,
            IfYesTypeofMotor = s.typeOfMotor,
            isExportedImage = 0,
            ReferralId = s.referralId,
            SHGMember = if (s.shgMember == true) 1 else 0,
            IfYesSHGMISCode = "",
            SHGReceivedRFFund = s.shgReceivedRfFund ?: "",
            SHGReceivedCIFFund = "",
            RepaymentHappening = "",
            BankLinkageDone = s.bankLinkageDone ?: "",
            RegisterDate = s.registerDate,
            YesNoEnterprisePwD = s.enterprisePwD,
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
            YesNameofscheme = s.schemeName,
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
                        withContext(Dispatchers.Main) {
                            _events.emit(FormEvent.Toast("Data uploaded successfully, now uploading image..."))
                        }
                        val photoPath = beneficiary.EnterprisePhotoPath
                        if (!photoPath.isNullOrEmpty()) {
                            val imageBase64 = fetchImageFromSDCard(photoPath)
                            if (imageBase64.isNotEmpty()) {
                                val imageResponse = RetrofitClient.instance.uploadEnterpriseImage(
                                    "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg==",
                                    ImageUploadModel(getVersionReturn(), imageBase64, beneficiary.uuid!!, "png")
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
                            withContext(Dispatchers.Main) { _events.emit(FormEvent.Finish) }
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

    private inline fun <reified T> readRawList(resId: Int): List<T> {
        val context = getApplication<Application>()
        val inputStream = context.resources.openRawResource(resId)
        val reader = InputStreamReader(inputStream)
        val type = object : TypeToken<List<T>>() {}.type
        return Gson().fromJson(reader, type)
    }

    // -----------------------------------------------------------------
    // Factory — since AndroidViewModel needs a custom constructor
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
            return FormViewModel(application, repository, rawResources, addReferral, editData) as T
        }
    }

    private companion object {
        const val MAX_OPERATING_HOURS = 15.0
        const val MAX_BACKDATE_DAYS = 30
    }
}