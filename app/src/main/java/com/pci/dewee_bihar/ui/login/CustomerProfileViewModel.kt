package com.pci.dewee_bihar.ui.login

import android.app.Application
import android.content.ContentValues
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.util.Log
import android.util.Patterns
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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID
import kotlin.toString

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

    // ---- Verification Details (null = not selected yet) ----
    val isPhysicalVerificationConducted: Boolean? = null,
    val isRoofVerified: Boolean? = null,
    val isElectricityBillVerified: Boolean? = null,
    val isGeoTaggingCompleted: Boolean? = null,
    val isRecommended: Boolean? = null,
    val verificationRemarks: String? = null,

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
    private val _profiles = MutableStateFlow<List<CustomerProfileEntity>>(emptyList())
    val profiles: StateFlow<List<CustomerProfileEntity>> = _profiles.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()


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
        loadProfiles(3)
    }
    private val _uploadingUuids = MutableStateFlow<Set<String>>(emptySet())
    val uploadingUuids: StateFlow<Set<String>> = _uploadingUuids.asStateFlow()
    sealed class UploadEvent {
        data class Success(val message: String) : UploadEvent()
        data class Failure(val message: String) : UploadEvent()
    }

    private val _uploadEvent = MutableStateFlow<UploadEvent?>(null)
    val uploadEvent: StateFlow<UploadEvent?> = _uploadEvent.asStateFlow()
    private val _districtNameMap = MutableStateFlow<Map<Int, String>>(emptyMap())
    val districtNameMap: StateFlow<Map<Int, String>> = _districtNameMap.asStateFlow()

    private val _blockNameMap = MutableStateFlow<Map<Int, String>>(emptyMap())
    val blockNameMap: StateFlow<Map<Int, String>> = _blockNameMap.asStateFlow()

    private val _panchayatNameMap = MutableStateFlow<Map<Int, String>>(emptyMap())
    val panchayatNameMap: StateFlow<Map<Int, String>> = _panchayatNameMap.asStateFlow()
    fun consumeUploadEvent() {
        _uploadEvent.value = null
    }

    // =========================================================================
    // PM Surya Ghar
    // =========================================================================

    /**
     * Saved PM Surya Ghar records keyed by record uuid — which is the profile's uuid
     * (one record per profile).
     * Room Flow, so the list card updates by itself after save / upload.
     */
    val suryaGharByVerificationId: StateFlow<Map<String, PMSuryaGharEntity>> =
        combine(repository.observePMSuryaGharCustomers(), _profiles) { pmList, profiles ->
            val zeroGuid = "00000000-0000-0000-0000-000000000000"
            val result = mutableMapOf<String, PMSuryaGharEntity>()

            // Fallback: PM row ki apni uuid se bhi lookup chale (purana behaviour)
            pmList.forEach { result[it.uuid] = it }

            for (p in profiles) {
                // 1st: VerificationId (= profile.uuid), 2nd: CustomerId (zero GUID ignore)
                val match = pmList.firstOrNull { it.VerificationId.equals(p.uuid, ignoreCase = true) }
                    ?: pmList.firstOrNull {
                        !p.CustomerId.equals(zeroGuid, ignoreCase = true) &&
                                it.CustomerId.equals(p.CustomerId, ignoreCase = true)
                    }

                if (match != null) {
                    result[p.uuid] = match                          // profile.uuid se lookup
                    if (!p.CustomerId.equals(zeroGuid, ignoreCase = true)) {
                        result[p.CustomerId] = match                // profile.CustomerId se lookup
                    }
                }
            }
            result.toMap()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    private val _uploadingSuryaGharUuids = MutableStateFlow<Set<String>>(emptySet())
    val uploadingSuryaGharUuids: StateFlow<Set<String>> = _uploadingSuryaGharUuids.asStateFlow()

    /**
     * Saved document file ko Base64 (NO_WRAP) string me badalta hai.
     * NO_WRAP zaroori hai: default flag line-break daalta hai jo server reject kar sakta hai.
     * File read + encode heavy hai, isliye IO thread par.
     */
    private suspend fun fileToBase64(path: String?): String = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) throw Exception("Document not attached")
        val file = File(path)
        if (!file.exists() || file.length() == 0L) {
            throw Exception("Document file not found, please attach it again")
        }
        Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
    }

    /**
     * Uploads one saved PM Surya Ghar record. Upload click par document Base64 me convert
     * hokar jaata hai; success par record exported mark hota hai (Edit hide, Installation show).
     */
    fun uploadPMSuryaGhar(uuid: String) {

        if (_uploadingSuryaGharUuids.value.contains(uuid)) return

        viewModelScope.launch {

            _uploadingSuryaGharUuids.update { it + uuid }

            var record: PMSuryaGharEntity? = null

            try {
                // 1. Local database se record nikalo
                record = repository.getPmSuryaGharByUuid(uuid)
                    ?: throw Exception("No local PM Surya Ghar record found")

                // 2. Document ko Base64 mein convert karo
                val documentBase64 = fileToBase64(
                    record.CombinedDocumentPath
                )

                // 3. Server par upload karo
                val result = repository.uploadPmSuryaGharData(
                    record,
                    documentBase64
                )

                result.onSuccess { response ->

                    // 4. Response mein approval ID check karo
                    val approvalId = response.approvalId
                        ?.takeIf { it.isNotBlank() }
                        ?: throw Exception(
                            "Upload response mein approval ID nahi mili"
                        )

                    // 5. Approval ID Room database mein save karo
                    repository.updateApprovalIdPmSuryaGhar(
                        uuid,
                        approvalId
                    )

                    repository.updatePMSuryagharID(uuid, response.pmSuryaGharId.toString())


                    // 6. Export status update karo
                    repository.updateIsExportedPmSuryaGhar(
                        uuid,
                        1
                    )

                    // 7. Success event
                    _uploadEvent.value = UploadEvent.Success(
                        "PM Surya Ghar uploaded successfully. Approval ID: $approvalId"
                    )
                }.onFailure { e ->
                    throw e
                }

            } catch (e: Exception) {

                val msg = e.message
                    ?: "PM Surya Ghar upload failed"

                // Failed record ka debug JSON save karo
                record?.let {
                    saveTextLocally(
                        Gson().toJson(it),
                        "failed_upload_pmsg_$uuid.json"
                    )
                }

                _uploadEvent.value = UploadEvent.Failure(msg)

            } finally {

                _uploadingSuryaGharUuids.update { it - uuid }
            }
        }
    }

    // =========================================================================
    // Installation
    // =========================================================================

    /**
     * Saved installation records keyed by profileUuid (CustomerProfileEntity.uuid).
     * Room Flow, so save / upload ke baad card apne aap 2 tab me badal jata hai.
     *
     * Repository / DAO me add karo:
     *   @Query("SELECT * FROM installation_details_bihar")
     *   fun observeInstallationEntitiesBihar(): Flow<List<InstallationEntityBihar>>
     */
    val installationByProfileUuid: StateFlow<Map<String, InstallationEntityBihar>> =
        repository.observeInstallationEntitiesBihar()
            .map { list -> list.associateBy { it.profileUuid } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    private val _uploadingInstallationUuids = MutableStateFlow<Set<String>>(emptySet())
    val uploadingInstallationUuids: StateFlow<Set<String>> = _uploadingInstallationUuids.asStateFlow()

    /**
     * Uploads one saved installation record. Image Base64 (NO_WRAP) me convert hokar jaati hai.
     * Success par ek hi query me: isExported = 1 + server InstallationId + CustomerId save hota hai
     * (list me Edit hide ho jata hai).
     */
    fun uploadInstallation(uuid: String) {
        if (_uploadingInstallationUuids.value.contains(uuid)) return

        viewModelScope.launch {
            _uploadingInstallationUuids.update { it + uuid }

            var record: InstallationEntityBihar? = null

            try {
                record = repository.getInstallationEntityBiharByUuidUpload(uuid)
                    ?: throw Exception("No local installation record found")

                if (record.isExported == 1) return@launch   // already uploaded

                // Local DB row nahi badalti, sirf payload copy me base64 image jati hai
                val payload = record.copy(
                    applicantId = record.applicantId.lowercase(),
                    pmSuryaGharApprovedId = record.pmSuryaGharApprovedId.lowercase(),
                    installationImagePath = fileToBase64(record.installationImagePath)
                )

                repository.uploadInstallationDataBihar(payload)
                    .onSuccess { response ->
                        // isExported = 1 + InstallationId + CustomerId, ek hi query me
                        repository.updateInstallationUploadResult(
                            uuid = uuid,
                            installationId = response.InstallationId,
                            customerId = response.CustomerId
                        )
                        _uploadEvent.value = UploadEvent.Success(
                            response.Message ?: "Installation uploaded successfully"
                        )
                    }
                    .onFailure { throw it }

            } catch (e: Exception) {
                // Poora base64 file me mat likho, sirf image ka path
                record?.let {
                    val debug = it.copy(installationImagePath = "path=${it.installationImagePath}")
                    saveTextLocally(Gson().toJson(debug), "failed_installation_upload_$uuid.json")
                }
                _uploadEvent.value = UploadEvent.Failure(e.message ?: "Installation upload failed")
            } finally {
                _uploadingInstallationUuids.update { it - uuid }
            }
        }
    }

    // =========================================================================

    fun loadProfiles(programBFYId: Int) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // NOTE: adjust to your actual Repository method name/signature —
                // e.g. repository.getAllCustomerProfiles() returning List<CustomerProfileEntity>
                val all = repository.getAllCustomerProfiles(programBFYId)
                _profiles.value = all
                loadLocationNames(all)
            } catch (e: Exception) {
                // Keep previous list on failure rather than wiping the screen;
                // surface the error via uiState if you want a visible message.
                update { it.copy(errors = mapOf("general" to (e.message ?: "Failed to load profiles"))) }
            } finally {
                _isLoading.value = false
            }
        }
    }
    private fun loadLocationNames(profiles: List<CustomerProfileEntity>) {
        if (profiles.isEmpty()) return
        viewModelScope.launch {
            try {
                // ---- District names ----
                val allDistricts = repository.getDistrictsByState()
                _districtNameMap.value = allDistricts.associate {
                    it.DistrictId_pk to it.DistrictName
                }

                // ---- Block names: distinct DistrictId per profile ----
                val blockMap = mutableMapOf<Int, String>()
                profiles.map { it.DistrictId }.distinct().forEach { districtId ->
                    try {
                        repository.getBlocksByDistrict(districtId).forEach { block ->
                            blockMap[block.BlockId_pk] = block.BlockName
                        }
                    } catch (_: Exception) {
                        // ek district fail ho to baaki resolve hote rahein
                    }
                }
                _blockNameMap.value = blockMap

                // ---- Panchayat names: distinct BlockId per profile ----
                val gpMap = mutableMapOf<Int, String>()
                profiles.map { it.BlockId }.distinct().forEach { blockId ->
                    try {
                        repository.getGPsByBlock(blockId).forEach { gp ->
                            gpMap[gp.GPId_pk] = gp.GPName
                        }
                    } catch (_: Exception) {
                    }
                }
                _panchayatNameMap.value = gpMap
            } catch (e: Exception) {
                // Naam resolve fail ho bhi jaaye to list screen IDs par gracefully fallback karega
            }
        }
    }
    fun uploadSingleProfile(uuid: String) {
        if (_uploadingUuids.value.contains(uuid)) return // already in flight

        viewModelScope.launch {
            _uploadingUuids.update { it + uuid }
            try {
                uploadOne(uuid)
                loadProfiles(3)
            } finally {
                _uploadingUuids.update { it - uuid }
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

                _uploadEvent.value = UploadEvent.Success("Profile uploaded successfully")
            }.onFailure { e ->
                throw e
            }
        } catch (e: Exception) {
            val msg = e.message ?: "Upload failed for $uuid"

            // Fail hone par JSON local Downloads folder me save karo
            profile?.let {
                val json = Gson().toJson(it)
                saveTextLocally(json, "failed_upload_$uuid.json")
            }

            update { it.copy(errors = mapOf("general" to msg)) }
            _uploadEvent.value = UploadEvent.Failure(msg)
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
    private val _isUploading = MutableStateFlow(false)
    val isUploading: StateFlow<Boolean> = _isUploading.asStateFlow()
    /** Deletes a single profile by uuid, then refreshes the list. */
    fun deleteProfile(uuid: String) {
        viewModelScope.launch {
            try {
                // NOTE: adjust to your actual Repository method name —
                // e.g. repository.deleteCustomerProfile(uuid)
                repository.deleteCustomerProfile(uuid)
                // Optimistic local update so the row disappears immediately,
                // no need to wait on a full reload:
                _profiles.update { list -> list.filterNot { it.uuid == uuid } }
            } catch (e: Exception) {
                update { it.copy(errors = mapOf("general" to (e.message ?: "Delete failed"))) }
                // Fall back to a full reload in case the optimistic removal was wrong
                loadProfiles(3)
            }
        }
    }
    fun uploadPendingProfiles() {
        val pending = _profiles.value.filter { it.isExported != 1 }
        if (pending.isEmpty()) return

        viewModelScope.launch {
            _isUploading.value = true
            var successCount = 0
            var failCount = 0
            try {
                for (profile in pending) {
                    try {
                        repository.updateIsExportedCustomerProfile(profile.uuid, 1)
                        successCount++
                    } catch (e: Exception) {
                        failCount++
                    }
                }
                loadProfiles(3)
                _uploadEvent.value = if (failCount == 0) {
                    UploadEvent.Success("Uploaded $successCount profile(s)")
                } else {
                    UploadEvent.Failure("Uploaded $successCount, failed $failCount")
                }
            } finally {
                _isUploading.value = false
            }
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

    // ---- Verification Details field updates ----
    fun onIsPhysicalVerificationConductedChange(v: Boolean) = update { it.copy(isPhysicalVerificationConducted = v) }
    fun onIsRoofVerifiedChange(v: Boolean) = update { it.copy(isRoofVerified = v) }
    fun onIsElectricityBillVerifiedChange(v: Boolean) = update { it.copy(isElectricityBillVerified = v) }
    fun onIsGeoTaggingCompletedChange(v: Boolean) = update { it.copy(isGeoTaggingCompleted = v) }
    fun onIsRecommendedChange(v: Boolean) = update { it.copy(isRecommended = v) }
    fun onVerificationRemarksChange(v: String) = update { it.copy(verificationRemarks = v) }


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
//        if (s.aadhaarNumber.length != 12) errors["aadhaarNumber"] = "Enter 12-digit Aadhaar"
        if (s.mobileNumber.length != 10) errors["mobileNumber"] = "Enter 10-digit mobile"
//        if (s.emailId.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(s.emailId).matches()) {
//            errors["emailId"] = "Enter a valid email"
//        }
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

        // ---- Verification Details ----
        if (s.isPhysicalVerificationConducted == null) errors["isPhysicalVerificationConducted"] = "Required"
        if (s.isRoofVerified == null) errors["isRoofVerified"] = "Required"
        if (s.isElectricityBillVerified == null) errors["isElectricityBillVerified"] = "Required"
        if (s.isGeoTaggingCompleted == null) errors["isGeoTaggingCompleted"] = "Required"
        if (s.isRecommended == null) {
            errors["isRecommended"] = "Required"
        } else if (s.isRecommended == false && s.verificationRemarks.isNullOrBlank()) {
            // Recommended = Yes -> remarks optional. Not Recommended -> mandatory.
            errors["verificationRemarks"] = "Remarks are required when Not Recommended"
        }
        return errors
    }

    // ---- Save ---------------------------------------------------------------
    private fun toIsoDate(ddMmYyyy: String): String {
        return try {
            val input = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val output = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            output.format(input.parse(ddMmYyyy)!!)
        } catch (e: Exception) {
            ddMmYyyy // fall back to raw value rather than crash if format is unexpected
        }
    }

    private fun nowIsoDateTime(): String {
        return SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault()).format(java.util.Date())
    }
    private fun getVersionReturn(): String {
        return try {
            val pInfo = application.packageManager.getPackageInfo(application.packageName, 0)
            pInfo.versionName
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
            "Unknown Version"
        }.toString()
    }
    fun onSaveClicked() {
        val current = _uiState.value
        val errors = validate(current)
        if (errors.isNotEmpty()) {
            update { it.copy(errors = errors) }
            return
        }

        update { it.copy(isSaving = true, errors = emptyMap()) }

        viewModelScope.launch {
            try {
                val createdBy = Prefs.getString("userId")

                val entity = CustomerProfileEntity(
                    uuid = editingUuid ?: UUID.randomUUID().toString(),
                    CustomerId = "00000000-0000-0000-0000-000000000000",
                    ApplicationDate = toIsoDate(current.applicationDate),
                    StateId = current.state?.StateId_pk ?: 0,
                    DistrictId = current.district?.DistrictId_pk ?: 0,
                    BlockId = current.block?.BlockId_pk ?: 0,
                    PanchayatId = current.gramPanchayat?.GPId_pk ?: 0,
                    VillageWard = current.villageWard,
                    PinCode = current.pinCode,
                    ApplicantName = current.applicantName,
                    DOB = toIsoDate(current.dateOfBirth),
                    Gender = current.gender,
                    FatherHusbandName = current.fatherHusbandName,
                    AadhaarNumber = current.aadhaarNumber,
                    PANNumber = current.panNumber.ifBlank { null },
                    MobileNumber = current.mobileNumber,
                    AlternateMobileNumber = current.alternateMobileNumber.ifBlank { null },
                    EmailId = current.emailId,
                    TypeOfProgramId = 3,
                    TypeOfRelative = 0,
                    Other_TypeOfRelative = null,
                    IsSHGMember = current.shgMember,
                    SHGName = current.shgName.ifBlank { null },
                    MemberName = current.memberName.ifBlank { null },
                    VOName = current.voName.ifBlank { null },
                    CLFName = current.clfName.ifBlank { null },
                    IsRegisteredInPMSGY = current.registeredInPmsgy,
                    SiteAddress = current.siteAddress,
                    Latitude = current.latitude,
                    Longitude = current.longitude,
                    Location = current.location,
                    ProgramBFYId = 0,

                    // ---- Verification Details ----
                    IsPhysicalVerificationConducted = current.isPhysicalVerificationConducted,
                    IsRoofVerified = current.isRoofVerified,
                    IsElectricityBillVerified = current.isElectricityBillVerified,
                    IsGeoTaggingCompleted = current.isGeoTaggingCompleted,
                    IsRecommended = current.isRecommended,
                    VerificationRemarks = current.verificationRemarks?.trim()?.ifBlank { null },

                    SysDate = nowIsoDateTime(),
                    IsVersion = getVersionReturn(),
                    CreatedBy = createdBy,
                    // Editing an already-synced record should push it back to
                    // "pending" so the edited data gets re-uploaded, not skipped.
                    isExported = if (editingUuid != null) 0 else 0,
                    VerificationId_pk = "00000000-0000-0000-0000-000000000000"
                )

                if (editingUuid != null) {
                    repository.updateCustomerProfile(entity)
                } else {
                    repository.insertCustomerProfile(entity)
                }

                // Refresh so the list screen (whether it's the same ViewModel
                // instance or a fresh one) shows the newly saved/updated record
                // immediately instead of stale data.
                loadProfiles(3)

                update { it.copy(isSaving = false, saveSuccess = true) }
            } catch (e: Exception) {
                update { it.copy(isSaving = false, errors = mapOf("general" to (e.message ?: "Save failed"))) }
            }
        }
    }

    // -----------------------------------------------------------------------
    // Unticking "SHG Member" clears the dependent fields too, otherwise
    // stale SHG/VO/CLF data could get saved even though the checkbox is off.
    // -----------------------------------------------------------------------
    fun onShgMemberChange(v: Boolean) = update {
        if (v) {
            it.copy(shgMember = true)
        } else {
            it.copy(
                shgMember = false,
                shgName = "",
                memberName = "",
                voName = "",
                clfName = ""
            )
        }
    }

    fun onCancelClicked() {
        editingUuid = null
        // New CustomerProfileFormState() also resets the Verification fields to null.
        _uiState.value = CustomerProfileFormState()
    }
    private var editingUuid: String? = null
    fun loadProfileForEdit(entity: CustomerProfileEntity) {
        editingUuid = entity.uuid

        viewModelScope.launch {
            // Resolve State -> District -> Block -> GP in order, since each
            // level's option list depends on the previous level's selection.
            val allStates = _states.value.ifEmpty { repository.getAllStates().also { _states.value = it } }
            val matchedState = allStates.find { it.StateId_pk == entity.StateId }

            val districtsForState = if (matchedState != null) repository.getDistrictsByState() else emptyList()
            _districts.value = districtsForState
            val matchedDistrict = districtsForState.find { it.DistrictId_pk == entity.DistrictId }

            val blocksForDistrict = matchedDistrict?.let { repository.getBlocksByDistrict(it.DistrictId_pk) } ?: emptyList()
            _blocks.value = blocksForDistrict
            val matchedBlock = blocksForDistrict.find { it.BlockId_pk == entity.BlockId }

            val gpsForBlock = matchedBlock?.let { repository.getGPsByBlock(it.BlockId_pk) } ?: emptyList()
            _gramPanchayats.value = gpsForBlock
            val matchedGP = gpsForBlock.find { it.GPId_pk == entity.PanchayatId }

            update {
                it.copy(
                    applicationDate = fromIsoDate(entity.ApplicationDate),
                    applicantName = entity.ApplicantName,
                    fatherHusbandName = entity.FatherHusbandName,
                    dateOfBirth = fromIsoDate(entity.DOB),
                    gender = entity.Gender,
                    aadhaarNumber = entity.AadhaarNumber,
                    panNumber = entity.PANNumber ?: "",
                    mobileNumber = entity.MobileNumber,
                    alternateMobileNumber = entity.AlternateMobileNumber ?: "",
                    emailId = entity.EmailId,
                    registeredInPmsgy = entity.IsRegisteredInPMSGY,
                    state = matchedState,
                    district = matchedDistrict,
                    block = matchedBlock,
                    gramPanchayat = matchedGP,
                    villageWard = entity.VillageWard,
                    pinCode = entity.PinCode,
                    siteAddress = entity.SiteAddress,
                    latitude = entity.Latitude,
                    longitude = entity.Longitude,
                    location = entity.Location,
                    shgMember = entity.IsSHGMember,
                    shgName = entity.SHGName ?: "",
                    memberName = entity.MemberName ?: "",
                    voName = entity.VOName ?: "",
                    clfName = entity.CLFName ?: "",

                    // ---- Verification Details prefill ----
                    isPhysicalVerificationConducted = entity.IsPhysicalVerificationConducted,
                    isRoofVerified = entity.IsRoofVerified,
                    isElectricityBillVerified = entity.IsElectricityBillVerified,
                    isGeoTaggingCompleted = entity.IsGeoTaggingCompleted,
                    isRecommended = entity.IsRecommended,
                    verificationRemarks = entity.VerificationRemarks,

                    errors = emptyMap()
                )
            }
        }
    }
    private fun fromIsoDate(yyyyMmDd: String): String {
        return try {
            val input = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val output = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            output.format(input.parse(yyyyMmDd)!!)
        } catch (e: Exception) {
            yyyyMmDd // fall back to raw value rather than crash if format is unexpected
        }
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