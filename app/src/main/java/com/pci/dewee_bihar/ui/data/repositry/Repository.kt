package com.pci.dewee_bihar.ui.data.repositry


import android.util.Log
import com.google.gson.Gson
import com.pci.dewee_bihar.ui.beneficiaryMoreInfo.creditProfile.CreditProfileEntity
import com.pci.dewee_bihar.ui.beneficiaryMoreInfo.creditProfile.LoanSourceRoomCredit
import com.pci.dewee_bihar.ui.beneficiaryMoreInfo.energyRequirenment.EnergyRequirnmentRoom
import com.pci.dewee_bihar.ui.beneficiaryMoreInfo.installingAndCommisiong.InstalltionEntity
import com.pci.dewee_bihar.ui.clf.CLFInfo
import com.pci.dewee_bihar.ui.clf.CLFWithLocation
import com.pci.dewee_bihar.ui.clf.MeetingSessionHeldEntity
import com.pci.dewee_bihar.ui.data.TypeOfEnterPrise
import com.pci.dewee_bihar.ui.data.db.AppDatabase
import com.pci.dewee_bihar.ui.data.db.CustomerProfileEntity
import com.pci.dewee_bihar.ui.data.db.SolarServiceEntity
import com.pci.dewee_bihar.ui.data.db.User
import com.pci.dewee_bihar.ui.data.network.MyApi
import com.pci.dewee_bihar.ui.data.network.Resource
import com.pci.dewee_bihar.ui.data.network.SafeApiRequest
import com.pci.dewee_bihar.ui.gp.AddGpRoomTable
import com.pci.dewee_bihar.ui.login.BeneficiaryFieldEntity
import com.pci.dewee_bihar.ui.login.BeneficiaryModelResponse
import com.pci.dewee_bihar.ui.login.Block
import com.pci.dewee_bihar.ui.login.CountsModel
import com.pci.dewee_bihar.ui.login.CustomerProfileApiResponse
import com.pci.dewee_bihar.ui.login.District
import com.pci.dewee_bihar.ui.login.EducationalAttainmentEntity
import com.pci.dewee_bihar.ui.login.EnterpriseCategoryEntity
import com.pci.dewee_bihar.ui.login.GP
import com.pci.dewee_bihar.ui.login.InstallationEntityBihar
import com.pci.dewee_bihar.ui.login.InstallationUploadResponseBihar
import com.pci.dewee_bihar.ui.login.LoginRequestModel
import com.pci.dewee_bihar.ui.login.LoginResponseModel
import com.pci.dewee_bihar.ui.login.PMSuryaGharEntity
import com.pci.dewee_bihar.ui.login.PMSuryaGharUploadResponse
import com.pci.dewee_bihar.ui.login.State
import com.pci.dewee_bihar.ui.login.TblBeneficiary
import com.pci.dewee_bihar.ui.login.UserMasterResponse
import com.pci.dewee_bihar.ui.login.entrpriseNewBihar.BeneficiaryResponseBihar
import com.pci.dewee_bihar.ui.login.entrpriseNewBihar.EnterprisePicRequest
import com.pci.dewee_bihar.ui.login.entrpriseNewBihar.EnterprisePicResponse
import com.pci.dewee_bihar.ui.login.entrpriseNewBihar.TblBeneficiaryNewBihar
import com.pci.dewee_bihar.ui.login.toApiRequest
import com.pci.dewee_bihar.ui.refral.AddRefferalSaveModel
import com.pci.dewee_bihar.ui.solar.AddSolarDataSaveRoom
import com.pci.dewee_bihar.ui.solar.SolarResponseObject
import com.pci.dewee_bihar.ui.suryaSakhi.SuryaSakhiRoomEntity
import com.pci.dewee_bihar.ui.suryaSakhi.SuryaSakhiWithLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import retrofit2.Response


class Repository(
    private val api: MyApi,
    private val db: AppDatabase
) : SafeApiRequest() {

    suspend fun getUser(userId: String, password: String) =
        db.getDao().getUser(userId, password)

    suspend fun userLoginNewPhase2(
        loginRequestModel: LoginRequestModel
    ): LoginResponseModel {
        return apiRequest { api.userLoginPhase2New(loginRequestModel) }
    }

    suspend fun userLoginNewPhase3(
        loginRequestModel: LoginRequestModel
    ): LoginResponseModel {
        return apiRequest { api.userLoginPhase3New(loginRequestModel) }
    }

    fun observePMSuryaGharCustomers() = db.getDao().observeAll()
    suspend fun saveUser1(user: User) = db.getDao().addUser(user)
    suspend fun savePMSuryaGharALLDataUploaded(user: List<PMSuryaGharEntity>) =
        db.getDao().savePMSuryaGharALLDataUploaded(user)

    suspend fun saveDistrict(user: List<District>) = db.getDao().saveDistrict(user)
    suspend fun saveBlock(user: List<Block>) = db.getDao().saveBlock(user)
    suspend fun saveState(user: List<State>) = db.getDao().saveState(user)
    suspend fun saveGP(user: List<GP>) = db.getDao().saveGP(user)
    suspend fun saveTypeOfEnterprise(user: List<TypeOfEnterPrise>) =
        db.getDao().saveTypeOfEnterprise(user)

    suspend fun saveEducationData(user: List<EducationalAttainmentEntity>) =
        db.getDao().insertAllEducationData(user)

    suspend fun saveLoanSourceCredtProfile(user: List<LoanSourceRoomCredit>) =
        db.getDao().saveLoanSourceCredtProfile(user)

    suspend fun saveSuryaSakhiLoginData(user: List<SuryaSakhiRoomEntity>) =
        db.getDao().saveSuryaSakhiLoginData(user)

    suspend fun saveMasterCLF(user: List<CLFInfo>) =
        db.getDao().saveMasterCLF(user)

    suspend fun saveUserMaster(user: List<UserMasterResponse>) = db.getDao().saveUserMaster(user)
    suspend fun saveBeneficaryMaster(user: List<TblBeneficiary>) =
        db.getDao().saveBeneficaryMaster(user)
    suspend fun saveBeneficaryMasterNewBihar(user: List<TblBeneficiaryNewBihar>) =
        db.getDao().saveBeneficaryMasterNewBihar(user)

    suspend fun saveBeneficery(user: TblBeneficiary) = db.getDao().saveBenefishery(user)
    suspend fun saveBeneficeryNewBihar(user: TblBeneficiaryNewBihar) = db.getDao().saveBenefisheryNewBihar(user)
    suspend fun saveReffralLocalData(user: AddRefferalSaveModel) =
        db.getDao().saveReffralLocalData(user)

    suspend fun getDistrictsByState(): List<District> = withContext(Dispatchers.IO) {
        db.getDao().getDistrictsByState()
    }

    suspend fun getBlocksByDistrict(districtId: Int): List<Block> = withContext(Dispatchers.IO) {
        db.getDao().getBlocksByDistrict(districtId)
    }

    suspend fun getBlocksById(BlockId: Int): List<Block> = withContext(Dispatchers.IO) {
        db.getDao().getBlocksById(BlockId)
    }

    suspend fun getGPsByBlock(blockId: Int): List<GP> = withContext(Dispatchers.IO) {
        db.getDao().getGPsByBlock(blockId)
    }

    suspend fun getGPsById(blockId: Int): List<GP> = withContext(Dispatchers.IO) {
        db.getDao().getGPsById(blockId)
    }

    suspend fun getAllStates(): List<State> = withContext(Dispatchers.IO) {
        db.getDao().getAllStates()
    }

    suspend fun getAllTypeOfEnterPrise(): List<TypeOfEnterPrise> = withContext(Dispatchers.IO) {
        db.getDao().getAllTypeOfEnterPrise()
    }

    suspend fun getAllLoanSourceCredit(): List<LoanSourceRoomCredit> = withContext(Dispatchers.IO) {
        db.getDao().getAllLoanSourceCredit()
    }

    suspend fun getAllBeneficiaries(): List<TblBeneficiary> = withContext(Dispatchers.IO) {
        db.getDao().getAllBeneficiaries()
    }
    suspend fun getAllBeneficiariesNewBihar(): List<TblBeneficiaryNewBihar> = withContext(Dispatchers.IO) {
        db.getDao().getAllBeneficiariesNewBihar()
    }

    suspend fun getAllBeneficiariesByFilter(blockId: String, gp: String): List<TblBeneficiary> =
        withContext(Dispatchers.IO) {
            db.getDao().getFilteredBeneficiaries(block = blockId, gp)
        }
    suspend fun getAllBeneficiariesByFilterNewBihar(blockId: String, gp: String): List<TblBeneficiaryNewBihar> =
        withContext(Dispatchers.IO) {
            db.getDao().getAllBeneficiariesByFilterNewBihar(block = blockId, gp)
        }

    suspend fun getAllReffralData(): List<AddRefferalSaveModel> = withContext(Dispatchers.IO) {
        db.getDao().getAllReffralData()
    }

    suspend fun updateIsExported(uuid: String, exported: Int) {
        db.getDao().updateIsExported(uuid, exported)
    }

    suspend fun updateIsExportedSolar(uuid: String, exported: Int) {
        db.getDao().updateIsExportedSolar(uuid, exported)
    }

    suspend fun updateIsExportedCLF(uuid: String, exported: Int, clfId: Int) {
        db.getDao().updateIsExportedCLF(uuid, exported, clfId)
    }

    suspend fun updateIsExportedGP(uuid: String, exported: Int) {
        db.getDao().updateIsExportedGP(uuid, exported)
    }


    suspend fun updateIsExportedCLFSessionHeld(uuid: String, exported: Int) {
        db.getDao().updateIsExportedCLFSessionHeld(uuid, exported)
    }

    suspend fun updateIsExportedSuryaSakhi(uuid: String, exported: Int, dbIdServer: Int) {
        db.getDao().updateIsExportedSuryaSakhi(uuid, exported, dbIdServer)
    }

    suspend fun updateIsExportedCreditProfile(uuid: String, exported: Int) {
        db.getDao().updateIsExportedCreditProfile(uuid, exported)
    }

    suspend fun updateIsExportedEnergyRequirnmet(uuid: String, exported: Int) {
        db.getDao().updateIsExportedEnergyRequirnmet(uuid, exported)
    }

    suspend fun updateIsExportedInstallmentData(uuid: String, exported: Int) {
        db.getDao().updateIsExportedInstallmentData(uuid, exported)
    }

    suspend fun updateIsExportedIdInstallmentData(uuid: String, id: String) {
        db.getDao().updateIsExportedIdInstallmentData(uuid, id)
    }

    suspend fun updateIsExportedReffralData(uuid: String, exported: Int) {
        db.getDao().updateIsExportedReffralData(uuid, exported)
    }

    suspend fun updateIsExportedImage(uuid: String, exported: Int) {
        db.getDao().updateIsExportedImage(uuid, exported)
    }

    suspend fun updateIsExportedImageInstalltion(uuid: String, exported: Int) {
        db.getDao().updateIsExportedImageInstalltion(uuid, exported)
    }

    suspend fun deleteBeneficiaryByUUID(uuid: String) {
        db.getDao().deleteBeneficiaryByUUID(uuid)
    }

    suspend fun deleteReffralByUUID(uuid: String) {
        db.getDao().deleteReffralByUUID(uuid)
    }

    suspend fun deleteCLFByUUID(uuid: String) {
        db.getDao().deleteCLFByUUID(uuid)
    }

    suspend fun deleteSuryaSakhiByUUID(uuid: String) {
        db.getDao().deleteSuryaSakhiByUUID(uuid)
    }

    suspend fun deleteSolarByUUID(uuid: String) {
        db.getDao().deleteSolarByUUID(uuid)
    }

    suspend fun isReferralUsed(referralId: Int): Boolean {
        return db.getDao().getBeneficiaryByReferralId(referralId) != null
    }

    suspend fun insertSolarData(data: AddSolarDataSaveRoom) {
        db.getDao().insertSolarData(data)
    }

    // Get Solar Data By UUID
    suspend fun getSolarDataByUUID(uuid: String): AddSolarDataSaveRoom? {
        return db.getDao().getSolarDataByUUID(uuid)
    }

    // Get All Solar Data
    suspend fun getAllSolarData(): List<AddSolarDataSaveRoom> {
        return db.getDao().getAllSolarData()
    }

    suspend fun resetDb() = withContext(Dispatchers.IO) {
        db.runInTransaction {
            runBlocking {
                db.clearAllTables()
            }
        }
    }

    suspend fun uploadMethodReFifth(
        data: AddSolarDataSaveRoom
    ): Resource<SolarResponseObject> {
        return safeApiCallNew {
            api.uploadMethodReFifth(data)
        }
    }

    suspend fun saveCLFInfo(clfInfo: CLFInfo) {
        db.getDao().insertCLFInfo(clfInfo) // Replaces existing due to singleton UUID
    }

    suspend fun saveGPInfo(clfInfo: AddGpRoomTable) {
        db.getDao().saveGPInfo(clfInfo) // Replaces existing due to singleton UUID
    }

    suspend fun getCLF(): CLFInfo? {
        return db.getDao().getCLFInfo()
    }

    suspend fun getGPData(): AddGpRoomTable? {
        return db.getDao().getGPData()
    }

    suspend fun getAllCLFWithLocation(): List<CLFWithLocation> = withContext(Dispatchers.IO) {
        db.getDao().getAllCLFWithLocation()
    }

    suspend fun getAllSuryaSakhiData(): List<SuryaSakhiWithLocation> = withContext(Dispatchers.IO) {
        db.getDao().getAllSuryaSakhiData()
    }

    suspend fun getUser(): UserMasterResponse? {
        return db.getDao().getUser()
    }

    suspend fun uploadCLFData(
        data: CLFInfo
    ): Resource<SolarResponseObject> {
        return safeApiCallNew {
            api.uploadCLFData(data)
        }
    }

    suspend fun uploadGPData(
        data: AddGpRoomTable
    ): Resource<SolarResponseObject> {
        return safeApiCallNew {
            api.uploadGPData(data)
        }
    }

    suspend fun uploadCLFSessionHeldData(
        data: MeetingSessionHeldEntity
    ): Resource<SolarResponseObject> {
        return safeApiCallNew {
            api.uploadCLFSessionHeldData(data)
        }
    }

    suspend fun uploadSuryaSakhiData(
        data: SuryaSakhiRoomEntity
    ): Resource<SolarResponseObject> {
        return safeApiCallNew {
            api.uploadSuryaSakhiData(data)
        }
    }

    suspend fun uploadCreditProfileData(json: JSONObject): Resource<SolarResponseObject> {
        val requestBody = json.toString().toRequestBody("application/json".toMediaTypeOrNull())
        return safeApiCallNew {
            api.uploadCreditProfileData(requestBody)
        }
    }

    suspend fun uploadEnergyRequiremnt(json: JSONObject): Resource<SolarResponseObject> {
        val requestBody = json.toString().toRequestBody("application/json".toMediaTypeOrNull())
        return safeApiCallNew {
            api.uploadEnergyRequiremnt(requestBody)
        }
    }

    suspend fun uploadInstallmentData(json: JSONObject): Resource<SolarResponseObject> {
        val requestBody = json.toString().toRequestBody("application/json".toMediaTypeOrNull())
        return safeApiCallNew {
            api.uploadInstallmentData(requestBody)
        }
    }

    suspend fun insertLoanForm(form: CreditProfileEntity) {
        db.getDao().insert(form)
    }

    suspend fun getFormByUuid(beneficiaryuuid: String): CreditProfileEntity? {
        return db.getDao().getByUuid(beneficiaryuuid)
    }

    suspend fun insert(data: EnergyRequirnmentRoom) {
        db.getDao().insert(data)
    }

    suspend fun getByBeneficiaryId(beneficiaryId: String): EnergyRequirnmentRoom? {
        return db.getDao().getByEnergyBeneficiaryID(beneficiaryId)
    }

    suspend fun insertInstallment(data: InstalltionEntity) {
        db.getDao().insertInstallment(data)
    }

    suspend fun getAllInstallnmentData(beneficiaryUuid: String): InstalltionEntity? {
        return db.getDao().getAllInstallnmentData(beneficiaryUuid)
    }

    suspend fun insertLoanFormList(user: List<CreditProfileEntity>) =
        db.getDao().insertLoanFormsList(user)

    suspend fun insertEnergyRequirementsList(user: List<EnergyRequirnmentRoom>) =
        db.getDao().insertEnergyRequirementsList(user)

    suspend fun insertInstallmentsList(user: List<InstalltionEntity>) =
        db.getDao().insertInstallmentsList(user)

    suspend fun getBeneficiaryById(beneficiaryUuid: String): TblBeneficiaryNewBihar? {
        return db.getDao().getBeneficiaryById(beneficiaryUuid)
    }

    suspend fun getByBeneficiaryIdChecckForInstl(beneficiaryUuid: String): EnergyRequirnmentRoom? {
        return db.getDao().getByBeneficiaryIdChecckForInstl(beneficiaryUuid)
    }

    suspend fun getCreditProfileDataById(beneficiaryUuid: String): CreditProfileEntity? {
        return db.getDao().getCreditProfileDataById(beneficiaryUuid)
    }

    suspend fun insertSuryaSakhi(entity: SuryaSakhiRoomEntity) {
        db.getDao().insertSuryaSakhi(entity)
    }

    suspend fun getReffralCount(): Int? {
        return db.getDao().getReffralCount()
    }

    suspend fun getSolarCount(): Int? {
        return db.getDao().getSolarCount()
    }

    suspend fun getBenefisheryCount(): Int? {
        return db.getDao().getBenefisheryCount()
    }

    suspend fun getClfCount(): Int? {
        return db.getDao().getClfCount()
    }

    suspend fun getCreditCount(): Int? {
        return db.getDao().getCreditCount()
    }

    suspend fun getInstallingCount(): Int? {
        return db.getDao().getInstallingCount()
    }

    suspend fun getEnergyRequirnmCount(): Int? {
        return db.getDao().getEnergyRequirnmCount()
    }

    suspend fun getSuryaSakhiCount(): Int? {
        return db.getDao().getSuryaSakhiCount()
    }

    suspend fun getAllInsatllmentDataReport(): List<InstalltionEntity> =
        withContext(Dispatchers.IO) {
            db.getDao().getAllInsatllmentDataReport()
        }

    suspend fun getBenefisheryNameById(beneficiaryId: String): String {
        return db.getDao().getBenefisheryNameById(beneficiaryId)
    }

    suspend fun getSessionHeldData(clfId: String): MeetingSessionHeldEntity {
        return db.getDao().getSessionHeldData(clfId.toInt())
    }

    suspend fun getAllCreditDataReport(): List<CreditProfileEntity> = withContext(Dispatchers.IO) {
        db.getDao().getAllCreditDataReport()
    }

    suspend fun getAllEnergyDataReport(): List<EnergyRequirnmentRoom> =
        withContext(Dispatchers.IO) {
            db.getDao().getAllEnergyDataReport()
        }

    suspend fun insertMeeting(meeting: MeetingSessionHeldEntity) =
        db.getDao().insertMeeting(meeting)

    suspend fun getEducationList(): List<EducationalAttainmentEntity> {
        return db.getDao().getAllEducationData()
    }

    suspend fun getCountsByUuid(uuid: String): CountsModel {
        return db.getDao().getAllCounts(uuid)
    }

    suspend fun getFinalStatus(item: TblBeneficiary): CountsModel {

        val localCounts = db.getDao().getAllCounts(item.uuid.toString())

        return CountsModel(
            creditCount = if (item.IsCRD == 1) 1 else localCounts.creditCount,
            energyCount = if (item.IsER == 1) 1 else localCounts.energyCount,
            installCount = if (item.IsIC == 1) 1 else localCounts.installCount,
            installImageCount = if (item.IsICImage == 1) 1 else localCounts.installImageCount
        )
    }

    suspend fun insertAllEnterpriseCategoryData(user: List<EnterpriseCategoryEntity>) =
        db.getDao().insertAllEnterpriseCategoryData(user)

    suspend fun getAllEnterpriseCategory(): List<EnterpriseCategoryEntity> {
        return db.getDao().getAllEnterpriseCategory()
    }

    suspend fun getBeneficiaryModel(
        langauge: String
    ): BeneficiaryModelResponse {
        return apiRequest { api.getBeneficiaryModel(langauge) }
    }

    suspend fun insertAllFields(list: List<BeneficiaryFieldEntity>) {
        db.getDao().insertAll(list)
    }

    // ROOM GET
    suspend fun getAllFields(): List<BeneficiaryFieldEntity> {
        return db.getDao().getAllFields()
    }

    // ROOM DELETE
    suspend fun deleteAllFields() {
        db.getDao().deleteAll()
    }

    suspend fun getBeneficiaryByDateRange(
        startDate: String,
        endDate: String
    ): List<TblBeneficiary> {

        return db.getDao().getBeneficiaryByDateRange(
            startDate,
            endDate
        )
    }
    suspend fun getBeneficiaryByDateRangenewBihar(
        startDate: String,
        endDate: String
    ): List<TblBeneficiaryNewBihar> {

        return db.getDao().getBeneficiaryByDateRangenewBihar(
            startDate,
            endDate
        )
    }

    suspend fun getPendingBeneficiaryCount(): Int {
        return db.getDao().getPendingBeneficiaryCount()
    }

    suspend fun getPendingCreditProfileCount(): Int {
        return db.getDao().getPendingCreditProfileCount()
    }

    suspend fun getPendingInstallationCount(): Int {
        return db.getDao().getPendingInstallationCount()
    }

    suspend fun getPendingReferralCount(): Int {
        return db.getDao().getPendingReferralCount()
    }

    suspend fun getPendingEnergyCount(): Int {
        return db.getDao().getPendingEnergyCount()
    }

    suspend fun insertCustomerProfile(data: CustomerProfileEntity) {
        db.getDao().insertCustomerProfile(data)
    }

    suspend fun getCustomerProfileByUuid(uuid: String): CustomerProfileEntity? {
        return db.getDao().getCustomerProfileByUuid(uuid)
    }

    suspend fun getAllCustomerProfiles(value: Int): List<CustomerProfileEntity> =
        withContext(Dispatchers.IO) {
            db.getDao().getAllCustomerProfiles(value)
        }

    suspend fun getPendingCustomerProfiles(): List<CustomerProfileEntity> =
        withContext(Dispatchers.IO) {
            db.getDao().getPendingCustomerProfiles()
        }

    suspend fun updateIsExportedCustomerProfile(uuid: String, exported: Int) {
        db.getDao().updateIsExportedCustomerProfile(uuid, exported)
    }

    suspend fun deleteCustomerProfile(uuid: String) {
        db.getDao().deleteCustomerProfile(uuid)
    }

    suspend fun uploadCustomerProfile(entity: CustomerProfileEntity): Result<CustomerProfileApiResponse> {
        return try {
            // named argument required here: `authorization` is the first param
            // (with a default), `body` is second and has no default — a bare
            // positional call would try to bind entity.toApiRequest() to
            // `authorization` and fail to compile.
            val response = api.postCustomer(body = entity.toApiRequest())
            val body = response.body()

            if (response.isSuccessful && body?.Success == true) {
                Result.success(body)
            } else {
                val reason = body?.Message ?: "HTTP ${response.code()} ${response.message()}"
                Result.failure(Exception("Upload failed: $reason"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadJeevikaData(entity: CustomerProfileEntity): Result<CustomerProfileApiResponse> {
        return try {
            // named argument required here: `authorization` is the first param
            // (with a default), `body` is second and has no default — a bare
            // positional call would try to bind entity.toApiRequest() to
            // `authorization` and fail to compile.
            val response = api.postCustomerJeevika(body = entity.toApiRequest())
            val body = response.body()

            if (response.isSuccessful && body?.Success == true) {
                Result.success(body)
            } else {
                val reason = body?.Message ?: "HTTP ${response.code()} ${response.message()}"
                Result.failure(Exception("Upload failed: $reason"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateCustomerIdForProfile(uuid: String, serverCustomerId: String) {
        db.getDao().updateCustomerIdForProfile(uuid, serverCustomerId)
    }

    suspend fun updateCustomerProfile(entity: CustomerProfileEntity) {
        db.getDao().updateCustomerProfile(entity)
    }

    suspend fun insertAllSolarService(list: List<SolarServiceEntity>) {
        db.getDao().insertAllSolarService(list)
    }

    suspend fun getAllSolarService(): List<SolarServiceEntity> {
        return db.getDao().getAllSolarService()
    }

    suspend fun saveCustomerProfile(profiles: List<CustomerProfileEntity>) {
        db.getDao().insertAllCustomerProfile(profiles)
    }

    suspend fun getPendingCustomerProfileCount(): Int =
        db.getDao().getPendingCustomerProfileCount()

    suspend fun updateVerificationIdForProfile(uuid: String, serverVerificationId: String) {
        db.getDao().updateVerificationIdForProfile(uuid, serverVerificationId)
    }

    suspend fun savePMSuryaGhar(profiles: PMSuryaGharEntity) {
        db.getDao().savePMSuryaGhar(profiles)
    }

    suspend fun getPMSuryaGharForVerification(verificationId: String) =
        db.getDao().getByVerificationId(verificationId)

    suspend fun countPMSuryaGharByRegistrationId(regId: String, excludeUuid: String) =
        db.getDao().countByRegistrationId(regId, excludeUuid)

    suspend fun getPmSuryaGharByUuid(uuid: String) = db.getDao().getPmSuryaGharByUuid(uuid)
    suspend fun updateIsExportedPmSuryaGhar(uuid: String, exported: Int) =
        db.getDao().updatePmSuryaGharExported(uuid, exported)

    suspend fun getAllPmSuryaGhar(): List<PMSuryaGharEntity> = db.getDao().getAllPmSuryaGhar()
    suspend fun uploadPmSuryaGharData(
        entity: PMSuryaGharEntity
    ): Result<PMSuryaGharUploadResponse> {
        return try {
            // named argument required here if authorization is the first parameter
            val response = api.uploadPmSuryaGhar(
                entity = entity
            )

            val body = response.body()

            if (response.isSuccessful && body?.success == true) {
                Result.success(body)
            } else {
                val reason = body?.message
                    ?: "HTTP ${response.code()} ${response.message()}"

                Result.failure(
                    Exception("Upload failed: $reason")
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadPmSuryaGharData(
        entity: PMSuryaGharEntity,
        documentBase64: String
    ): Result<PMSuryaGharUploadResponse> {

        return try {
            val uploadEntity = entity.copy(
                CombinedDocumentPath = documentBase64
            )

            // Convert entity to JSON
            val gson = Gson()
            val jsonData = gson.toJson(uploadEntity)

            // Print JSON in Logcat
            Log.d("PMSuryaGharJSON", jsonData)

            // API upload
            val response = api.uploadPmSuryaGhar(
                entity = uploadEntity
            )

            val body = response.body()

            if (response.isSuccessful && body?.success == true) {
                Result.success(body)
            } else {
                val reason = body?.message
                    ?: "HTTP ${response.code()} ${response.message()}"

                Result.failure(
                    Exception("Upload failed: $reason")
                )
            }

        } catch (e: Exception) {
            Log.e("PMSuryaGharJSON", "Upload error", e)
            Result.failure(e)
        }
    }

    // Repository
    suspend fun updateApprovalIdPmSuryaGhar(uuid: String, approvalId: String) =
        db.getDao().updateApprovalId(uuid, approvalId)

    suspend fun updatePMSuryagharID(uuid: String, approvalId: String) =
        db.getDao().updatePMSuryagharID(uuid, approvalId)

    // ----------------------------------------------------------------------
    // Installation (Bihar)
    // ----------------------------------------------------------------------
    suspend fun insertInstallationEntityBihar(intsll: InstallationEntityBihar) =
        db.getDao().insertInstallationEntityBihar(intsll)

    suspend fun getInstallationEntityBiharByProfileUuid(profileuuid: String) =
        db.getDao().getInstallationEntityBiharByProfileUuid(profileuuid)

    suspend fun getInstallationEntityBiharByUuid(profileuuid: String) =
        db.getDao().getInstallationEntityBiharByUuid(profileuuid)

    suspend fun getAllInstallationEntitiesBihar() =
        db.getDao().getAllInstallationEntityBihar()

    fun observeInstallationEntitiesBihar(): Flow<List<InstallationEntityBihar>> =
        db.getDao().observeInstallationEntitiesBihar()

    /**
     * Installation upload. payload.installationImagePath me image Base64 string aati hai
     * (JeevikaStaffFormViewModel.buildInstallPayload se).
     */
    suspend fun uploadInstallationDataBihar(
        payload: InstallationEntityBihar
    ): Result<InstallationUploadResponseBihar> {
        return try {
            val response = api.uploadInstallationBihar(entity = payload)
            val body = response.body()

            if (response.isSuccessful && body?.Success == true) {
                Result.success(body)
            } else {
                val reason = body?.Message
                    ?: "HTTP ${response.code()} ${response.message()}"
                Result.failure(Exception("Upload failed: $reason"))
            }
        } catch (e: Exception) {
            Log.e("InstallationUpload", "Upload error", e)
            Result.failure(e)
        }
    }

    suspend fun updateIsExportedInstallationBihar(uuid: String, exported: Int) =
        db.getDao().updateIsExportedInstallationBihar(uuid, exported)

    suspend fun getInstallationEntityBiharByUuidUpload(profileuuid: String) =
        db.getDao().getInstallationEntityBiharByUuidUpload(profileuuid)

    /** Upload success ke baad: isExported = 1, server InstallationId aur CustomerId local row me save. */
    suspend fun updateInstallationUploadResult(
        uuid: String,
        installationId: String?,
        customerId: String?
    ) = db.getDao().updateInstallationUploadResult(
        uuid = uuid,
        installationId = installationId?.lowercase(),
        customerId = customerId?.lowercase()
    )

    suspend fun insertAllInstalltionBihar(list: List<InstallationEntityBihar>) {
        db.getDao().insertAllInstallBihar(list)
    }

    suspend fun updateEnterprisePhotoPath(uuid: String, path: String) =
        db.getDao().updateEnterprisePhotoPath(uuid, path)

    fun uploadEnterprisePic(request: EnterprisePicRequest): Response<EnterprisePicResponse> =
        api.uploadEnterprisePic("Bearer Bihar_DeWee_API_Bearer_Token_7f3a9c2e8b1d4f6a5e9c3b7d2f8a4e6c",request).execute()
    fun postBrbfyData(request: TblBeneficiaryNewBihar): Response<BeneficiaryResponseBihar> =
        api.postBrbfyData("Bearer Bihar_DeWee_API_Bearer_Token_7f3a9c2e8b1d4f6a5e9c3b7d2f8a4e6c",request).execute()
    suspend fun markDataUploaded(uuid: String, beneficiaryId: String, serverUuid: String?) =
        db.getDao().markDataUploaded(uuid, beneficiaryId, serverUuid)

    suspend fun markDataUploadedNewBihar(uuid: String, beneficiaryId: String, serverUuid: String?) =
        db.getDao().markDataUploadedNewBihar(uuid, beneficiaryId, serverUuid)

    suspend fun markImageUploadedNewBihar(uuid: String, serverPath: String?) =
        db.getDao().markImageUploadedNewBihar(uuid, serverPath)

    suspend fun updateEnterprisePhotoPathNewBihar(uuid: String, path: String) =
        db.getDao().updateEnterprisePhotoPathNewBihar(uuid, path)

    suspend fun deleteBeneficiaryByUuidNewBihar(uuid: String) =
        db.getDao().deleteBeneficiaryByUuidNewBihar(uuid)
}