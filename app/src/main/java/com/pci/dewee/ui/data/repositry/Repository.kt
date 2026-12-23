package com.pci.dewee.ui.data.repositry


import com.pci.dewee.ui.beneficiaryMoreInfo.creditProfile.CreditProfileEntity
import com.pci.dewee.ui.beneficiaryMoreInfo.creditProfile.LoanSourceRoomCredit
import com.pci.dewee.ui.beneficiaryMoreInfo.energyRequirenment.EnergyRequirnmentRoom
import com.pci.dewee.ui.beneficiaryMoreInfo.installingAndCommisiong.InstalltionEntity
import com.pci.dewee.ui.clf.CLFInfo
import com.pci.dewee.ui.clf.CLFWithLocation
import com.pci.dewee.ui.clf.MeetingSessionHeldEntity
import com.pci.dewee.ui.data.TypeOfEnterPrise
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.db.User
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.Resource
import com.pci.dewee.ui.data.network.SafeApiRequest
import com.pci.dewee.ui.gp.AddGpRoomTable
import com.pci.dewee.ui.login.BeneficiaryFieldEntity
import com.pci.dewee.ui.login.BeneficiaryModelResponse
import com.pci.dewee.ui.login.Block
import com.pci.dewee.ui.login.CountsModel
import com.pci.dewee.ui.login.District
import com.pci.dewee.ui.login.EducationalAttainmentEntity
import com.pci.dewee.ui.login.EnterpriseCategoryEntity
import com.pci.dewee.ui.login.GP
import com.pci.dewee.ui.login.LocalUploadStatus
import com.pci.dewee.ui.login.LoginRequestModel
import com.pci.dewee.ui.login.LoginResponseModel
import com.pci.dewee.ui.login.SmdOption
import com.pci.dewee.ui.login.SmdOptionEntity
import com.pci.dewee.ui.login.State
import com.pci.dewee.ui.login.TblBeneficiary
import com.pci.dewee.ui.login.TypeOfInstallationEntity
import com.pci.dewee.ui.login.UserMasterResponse
import com.pci.dewee.ui.refral.AddRefferalSaveModel
import com.pci.dewee.ui.solar.AddSolarDataSaveRoom
import com.pci.dewee.ui.solar.SolarResponseObject
import com.pci.dewee.ui.suryaSakhi.SuryaSakhiRoomEntity
import com.pci.dewee.ui.suryaSakhi.SuryaSakhiWithLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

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
        return apiRequest {
            api.userLoginPhase3New(
                "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg==",
                loginRequestModel
            )
        }
    }

    suspend fun saveUser1(user: User) = db.getDao().addUser(user)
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

    suspend fun saveBeneficery(user: TblBeneficiary) = db.getDao().saveBenefishery(user)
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

    suspend fun getAllBeneficiariesByFilter(blockId: String, gp: String): List<TblBeneficiary> =
        withContext(Dispatchers.IO) {
            db.getDao().getFilteredBeneficiaries(block = blockId, gp)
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
            api.uploadMethodReFifth(
                "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg==",
                data
            )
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
            api.uploadCLFData(
                "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg==",
                data
            )
        }
    }

    suspend fun uploadGPData(
        data: AddGpRoomTable
    ): Resource<SolarResponseObject> {
        return safeApiCallNew {
            api.uploadGPData(
                "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg==",
                data
            )
        }
    }

    suspend fun uploadCLFSessionHeldData(
        data: MeetingSessionHeldEntity
    ): Resource<SolarResponseObject> {
        return safeApiCallNew {
            api.uploadCLFSessionHeldData(
                "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg==",
                data
            )
        }
    }

    suspend fun uploadSuryaSakhiData(
        data: SuryaSakhiRoomEntity
    ): Resource<SolarResponseObject> {
        return safeApiCallNew {
            api.uploadSuryaSakhiData(
                "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg==",
                data
            )
        }
    }

    suspend fun uploadCreditProfileData(json: JSONObject): Resource<SolarResponseObject> {
        val requestBody = json.toString().toRequestBody("application/json".toMediaTypeOrNull())
        return safeApiCallNew {
            api.uploadCreditProfileData(
                "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg==",
                requestBody
            )
        }
    }

    suspend fun uploadEnergyRequiremnt(json: JSONObject): Resource<SolarResponseObject> {
        val requestBody = json.toString().toRequestBody("application/json".toMediaTypeOrNull())
        return safeApiCallNew {
            api.uploadEnergyRequiremnt(
                "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg==",
                requestBody
            )
        }
    }

    suspend fun uploadInstallmentData(json: JSONObject): Resource<SolarResponseObject> {
        val requestBody = json.toString().toRequestBody("application/json".toMediaTypeOrNull())
        return safeApiCallNew {
            api.uploadInstallmentData(
                "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg==",
                requestBody
            )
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

    suspend fun getBeneficiaryById(beneficiaryUuid: String): TblBeneficiary? {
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

    suspend fun getSessionHeldData(clfId: String): MeetingSessionHeldEntity? {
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

    /** Beneficiary list "Profile completion": phone se kaunse form UPLOAD ho chuke hain (draft nahi). */
    suspend fun getLocalUploadStatus(uuid: String): LocalUploadStatus =
        withContext(Dispatchers.IO) {
            db.getDao().getLocalUploadStatus(uuid)
        }

    suspend fun insertAllEnterpriseCategoryData(user: List<EnterpriseCategoryEntity>) =
        db.getDao().insertAllEnterpriseCategoryData(user)

    suspend fun getAllEnterpriseCategory(): List<EnterpriseCategoryEntity> {
        return db.getDao().getAllEnterpriseCategory()
    }

    suspend fun getBeneficiaryModel(
        langauge: String
    ): BeneficiaryModelResponse {
        return apiRequest {
            api.getBeneficiaryModel(
                "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg==",
                langauge
            )
        }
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

    suspend fun insertAlltypeOfInstallton(list: List<TypeOfInstallationEntity>) {
        db.getDao().insertAlInstalltionl(list)
    }

    suspend fun getAlltypeOfInstallton(): List<TypeOfInstallationEntity> {
        return db.getDao().getAll()
    }

    suspend fun saveSmdMasters(r: LoginResponseModel) {
        val all: Map<String, List<SmdOption>?> = mapOf(
            "mstSMDAspirationalDistrict" to r.mstSMDAspirationalDistrict,
            "mstSMDAcceptableInterestRate" to r.mstSMDAcceptableInterestRate,
            "mstSMDAwarenessAnswer" to r.mstSMDAwarenessAnswer,
            "mstSMDBusinessExpansion" to r.mstSMDBusinessExpansion,
            "mstSMDCashShortfall" to r.mstSMDCashShortfall,
            "mstSMDCashShortfallAction" to r.mstSMDCashShortfallAction,
            "mstSMDCommunity" to r.mstSMDCommunity,
            "mstSMDCreditSupport" to r.mstSMDCreditSupport,
            "mstSMDCurrentLoanSource" to r.mstSMDCurrentLoanSource,
            "mstSMDCustomerAcquisition" to r.mstSMDCustomerAcquisition,
            "mstSMDEducation" to r.mstSMDEducation,
            "mstSMDEmiFrequency" to r.mstSMDEmiFrequency,
            "mstSMDEmiPaymentStatus" to r.mstSMDEmiPaymentStatus,
            "mstSMDExpansionBarrier" to r.mstSMDExpansionBarrier,
            "mstSMDFinanceSource" to r.mstSMDFinanceSource,
            "mstSMDFinancialProduct" to r.mstSMDFinancialProduct,
            "mstSMDGovtScheme" to r.mstSMDGovtScheme,
            "mstSMDIncomeDecision" to r.mstSMDIncomeDecision,
            "mstSMDInterestRateKnown" to r.mstSMDInterestRateKnown,
            "mstSMDLoanDecisionFactor" to r.mstSMDLoanDecisionFactor,
            "mstSMDLoanPurpose" to r.mstSMDLoanPurpose,
            "mstSMDLoanSecurity" to r.mstSMDLoanSecurity,
            "mstSMDMoratoriumPeriod" to r.mstSMDMoratoriumPeriod,
            "mstBothIdentification" to r.mstBothIdentification,
            "mstSMDPanAadhaarStatus" to r.mstSMDPanAadhaarStatus,
            "mstSMDPlannedExpense" to r.mstSMDPlannedExpense,
            "mstSMDPreferredLoanSource" to r.mstSMDPreferredLoanSource,
            "mstSMDPreferredLoanTenure" to r.mstSMDPreferredLoanTenure,
            "mstSMDRejectionReason" to r.mstSMDRejectionReason,
            "mstSMDSeen" to r.mstSMDSeen,
            "mstSMDTaxReturnStatus" to r.mstSMDTaxReturnStatus,
            "mstSMDTransactionMode" to r.mstSMDTransactionMode,
            "mstSMDTypeOfInstallation" to r.mstSMDTypeOfInstallation,
            "mstSMDUdyamBarrier" to r.mstSMDUdyamBarrier,
            "mstSMDUdyamIntent" to r.mstSMDUdyamIntent,
            "mstSMDYesNotWare" to r.mstSMDYesNotWare,
        )

        // <-- aur yahan

// saveSmdMasters ke andar
        val rows = all.flatMap { (key, list) ->
            list.orEmpty().mapIndexedNotNull { i, o ->
                val id = o.id?.toString()?.toIntOrNull()
                val name = o.value?.toString()?.trim()
                if (id == null || name.isNullOrEmpty()) null
                else SmdOptionEntity(key, id, name, i)
            }
        }

        android.util.Log.d("Masters", "saving ${rows.size} rows, ${rows.map { it.masterKey }.distinct().size} masters")

        if (rows.isNotEmpty()) {              // server ne kuch nahi bheja to purana data na mitao
            db.getDao().clearSmdOptions()
            db.getDao().insertSmdOptions(rows)
        }
    }
    suspend fun updateBeneficiary(b: TblBeneficiary) = db.getDao().updateBeneficiary(b)

}