package com.pci.dewee_bihar.ui.data.db


import androidx.room.*
import androidx.room.OnConflictStrategy.Companion.REPLACE
import com.pci.dewee_bihar.ui.beneficiaryMoreInfo.creditProfile.CreditProfileEntity
import com.pci.dewee_bihar.ui.beneficiaryMoreInfo.creditProfile.LoanSourceRoomCredit
import com.pci.dewee_bihar.ui.beneficiaryMoreInfo.energyRequirenment.EnergyRequirnmentRoom
import com.pci.dewee_bihar.ui.beneficiaryMoreInfo.installingAndCommisiong.InstalltionEntity
import com.pci.dewee_bihar.ui.clf.CLFInfo
import com.pci.dewee_bihar.ui.clf.CLFWithLocation
import com.pci.dewee_bihar.ui.clf.MeetingSessionHeldEntity
import com.pci.dewee_bihar.ui.data.TypeOfEnterPrise
import com.pci.dewee_bihar.ui.gp.AddGpRoomTable
import com.pci.dewee_bihar.ui.login.BeneficiaryFieldEntity
import com.pci.dewee_bihar.ui.login.Block
import com.pci.dewee_bihar.ui.login.CountsModel
import com.pci.dewee_bihar.ui.login.District
import com.pci.dewee_bihar.ui.login.EducationalAttainmentEntity
import com.pci.dewee_bihar.ui.login.EnterpriseCategoryEntity
import com.pci.dewee_bihar.ui.login.GP
import com.pci.dewee_bihar.ui.login.InstallationEntityBihar
import com.pci.dewee_bihar.ui.login.PMSuryaGharEntity
import com.pci.dewee_bihar.ui.login.State
import com.pci.dewee_bihar.ui.login.TblBeneficiary
import com.pci.dewee_bihar.ui.login.UserMasterResponse
import com.pci.dewee_bihar.ui.login.entrpriseNewBihar.TblBeneficiaryNewBihar
import com.pci.dewee_bihar.ui.refral.AddRefferalSaveModel
import com.pci.dewee_bihar.ui.solar.AddSolarDataSaveRoom
import com.pci.dewee_bihar.ui.suryaSakhi.SuryaSakhiRoomEntity
import com.pci.dewee_bihar.ui.suryaSakhi.SuryaSakhiWithLocation
import kotlinx.coroutines.flow.Flow


@Dao
interface AppDao {

    @Query("SELECT count(*) from User WHERE UserID= :userId and Password= :password limit 1")
    suspend fun getUser(userId: String, password: String): Int

    @Insert(onConflict = REPLACE)
    suspend fun addUser(user: User): Long?

    @Insert(onConflict = REPLACE)
    suspend fun saveState(villageList: List<State>): Array<Long>

    @Insert(onConflict = REPLACE)
    suspend fun savePMSuryaGharALLDataUploaded(villageList: List<PMSuryaGharEntity>): Array<Long>


    @Insert(onConflict = REPLACE)
    suspend fun saveDistrict(villageList: List<District>): Array<Long>

    @Insert(onConflict = REPLACE)
    suspend fun saveBlock(villageList: List<Block>): Array<Long>

    @Insert(onConflict = REPLACE)
    suspend fun saveGP(villageList: List<GP>): Array<Long>

    @Insert(onConflict = REPLACE)
    suspend fun saveUserMaster(villageList: List<UserMasterResponse>): Array<Long>

    @Insert(onConflict = REPLACE)
    suspend fun saveTypeOfEnterprise(villageList: List<TypeOfEnterPrise>): Array<Long>

    @Insert(onConflict = REPLACE)
    suspend fun saveLoanSourceCredtProfile(villageList: List<LoanSourceRoomCredit>): Array<Long>

    @Insert(onConflict = REPLACE)
    suspend fun saveSuryaSakhiLoginData(villageList: List<SuryaSakhiRoomEntity>): Array<Long>

    @Insert(onConflict = REPLACE)
    suspend fun saveMasterCLF(villageList: List<CLFInfo>): Array<Long>

    @Insert(onConflict = REPLACE)
    suspend fun saveBeneficaryMaster(villageList: List<TblBeneficiary>): Array<Long>

    @Insert(onConflict = REPLACE)
    suspend fun saveBeneficaryMasterNewBihar(villageList: List<TblBeneficiaryNewBihar>): Array<Long>

    @Insert(onConflict = REPLACE)
    suspend fun saveBenefishery(villageList: TblBeneficiary): Long
    @Insert(onConflict = REPLACE)
    suspend fun saveBenefisheryNewBihar(villageList: TblBeneficiaryNewBihar): Long

    @Insert(onConflict = REPLACE)
    suspend fun saveReffralLocalData(villageList: AddRefferalSaveModel): Long

    @Query("SELECT * FROM State")
    suspend fun getAllStates(): List<State>

    @Query("SELECT * FROM TypeOfEnterPrise")
    suspend fun getAllTypeOfEnterPrise(): List<TypeOfEnterPrise>

    @Query("SELECT * FROM LoanSourceRoomCredit")
    suspend fun getAllLoanSourceCredit(): List<LoanSourceRoomCredit>

    @Query("SELECT * FROM District")
    suspend fun getDistrictsByState(): List<District>

    @Query(
        "SELECT * \n" +
                "FROM Block \n" +
                "WHERE DistrictId_fk = :districtId\n" +
                "ORDER BY LOWER(BlockName) ASC"
    )
    suspend fun getBlocksByDistrict(districtId: Int): List<Block>

    @Query(
        "SELECT * \n" +
                "FROM Block \n" +
                "WHERE BlockId_pk = :districtId\n" +
                "ORDER BY LOWER(BlockName) ASC"
    )
    suspend fun getBlocksById(districtId: Int): List<Block>

    @Query("SELECT * FROM GP WHERE BlockId_fk = :blockId ORDER BY GPName ASC")
    suspend fun getGPsByBlock(blockId: Int): List<GP>

    @Query("SELECT * FROM GP WHERE GPId_pk = :blockId ORDER BY GPName ASC")
    suspend fun getGPsById(blockId: Int): List<GP>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBeneficiary(beneficiary: TblBeneficiary)

    @Query("SELECT * FROM TblBeneficiary ORDER BY RowNo asc")
    suspend fun getAllBeneficiaries(): List<TblBeneficiary>

    @Query("SELECT * FROM TblBeneficiaryNewBihar ORDER BY RowNo asc")
    suspend fun getAllBeneficiariesNewBihar(): List<TblBeneficiaryNewBihar>
    @Query(
        """
SELECT * FROM TblBeneficiary
WHERE BlockId = :block
AND GPId = :gp
ORDER BY RowNo DESC
"""
    )
    suspend fun getFilteredBeneficiaries(
        block: String,
        gp: String
    ): List<TblBeneficiary>
    @Query(
        """
SELECT * FROM TblBeneficiary
WHERE BlockId = :block
AND GPId = :gp
ORDER BY RowNo DESC
"""
    )
    suspend fun getAllBeneficiariesByFilterNewBihar(
        block: String,
        gp: String
    ): List<TblBeneficiaryNewBihar>

    @Query("SELECT * FROM AddRefferalSaveModel ORDER BY marterListidDisfrfesrgads DESC")
    suspend fun getAllReffralData(): List<AddRefferalSaveModel>

    @Query("UPDATE TblBeneficiary SET isExported = :exported WHERE uuid = :uuid")
    suspend fun updateIsExported(uuid: String, exported: Int)


    @Query("UPDATE solar_data SET isExported = :exported WHERE uuid = :uuid")
    suspend fun updateIsExportedSolar(uuid: String, exported: Int)

    @Query("UPDATE clf_info SET isExported = :exported, CLF_Id = :clfId WHERE uuid = :uuid")
    suspend fun updateIsExportedCLF(uuid: String, exported: Int, clfId: Int)

    @Query("UPDATE AddGpTable SET isExported = :exported WHERE uuid = :uuid")
    suspend fun updateIsExportedGP(uuid: String, exported: Int)

    @Query("UPDATE meeting_session_held SET isExported = :exported WHERE CLFId_fk = :uuid")
    suspend fun updateIsExportedCLFSessionHeld(uuid: String, exported: Int)

    @Query("UPDATE suryasakhiroomentity SET isExported = :exported,ID= :dbIdServer WHERE uuid = :uuid")
    suspend fun updateIsExportedSuryaSakhi(uuid: String, exported: Int, dbIdServer: Int)

    @Query("UPDATE credit_profile SET isExported = :exported WHERE uuid = :uuid")
    suspend fun updateIsExportedCreditProfile(uuid: String, exported: Int)

    @Query("UPDATE EnergyRequirnmentRoom SET isExported = :exported WHERE uuid = :uuid")
    suspend fun updateIsExportedEnergyRequirnmet(uuid: String, exported: Int)

    @Query("UPDATE InstalltionEntity SET isExported = :exported WHERE uuid = :uuid")
    suspend fun updateIsExportedInstallmentData(uuid: String, exported: Int)

    @Query("UPDATE InstalltionEntity SET Id =:id WHERE uuid = :uuid")
    suspend fun updateIsExportedIdInstallmentData(uuid: String, id: String)

    @Query("UPDATE AddRefferalSaveModel SET isExported = :exported WHERE uuid = :uuid")
    suspend fun updateIsExportedReffralData(uuid: String, exported: Int)

    @Query("UPDATE TblBeneficiary SET isExportedImage = :exported WHERE uuid = :uuid")
    suspend fun updateIsExportedImage(uuid: String, exported: Int)

    @Query("UPDATE InstalltionEntity SET isExportedImage = :exported WHERE uuid = :uuid")
    suspend fun updateIsExportedImageInstalltion(uuid: String, exported: Int)

    @Query("DELETE FROM TblBeneficiary WHERE uuid = :uuid AND isExported = 0")
    suspend fun deleteBeneficiaryByUUID(uuid: String)

    @Query("DELETE FROM AddRefferalSaveModel WHERE uuid = :uuid AND isExported = 0")
    suspend fun deleteReffralByUUID(uuid: String)

    @Query("DELETE FROM clf_info WHERE uuid = :uuid AND isExported = 0")
    suspend fun deleteCLFByUUID(uuid: String)

    @Query("DELETE FROM suryasakhiroomentity WHERE uuid = :uuid AND isExported = 0")
    suspend fun deleteSuryaSakhiByUUID(uuid: String)

    @Query("DELETE FROM solar_data WHERE uuid = :uuid AND isExported = 0")
    suspend fun deleteSolarByUUID(uuid: String)

    @Query("SELECT * FROM TblBeneficiary WHERE ReferralId = :referralId and isExported=1 LIMIT 1")
    suspend fun getBeneficiaryByReferralId(referralId: Int): TblBeneficiary?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSolarData(data: AddSolarDataSaveRoom)

    @Query("SELECT * FROM solar_data WHERE uuid = :uuid")
    suspend fun getSolarDataByUUID(uuid: String): AddSolarDataSaveRoom?

    @Query(
        "SELECT * FROM solar_data ORDER BY  CASE WHEN SynDate IS NULL THEN 1 ELSE 0 END,\n" +
                "        SynDate DESC"
    )
    suspend fun getAllSolarData(): List<AddSolarDataSaveRoom>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCLFInfo(info: CLFInfo)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveGPInfo(info: AddGpRoomTable)

    @Query("SELECT * FROM clf_info LIMIT 1")
    suspend fun getCLFInfo(): CLFInfo?

    @Query("SELECT * FROM AddGpTable where isExported=0 LIMIT 1")
    suspend fun getGPData(): AddGpRoomTable?

    @Query(
        """
        SELECT clf_info.*
        FROM clf_info
        ORDER BY 
        CASE WHEN clf_info.SynDate IS NULL THEN 1 ELSE 0 END,
        clf_info.SynDate DESC
    """
    )
    suspend fun getAllCLFWithLocation(): List<CLFWithLocation>


    @Query(
        """
        SELECT 
    suryasakhiroomentity.*, 
    COALESCE(district.DistrictName, '') AS DistrictName, 
    COALESCE(block.BlockName, '') AS BlockName,
    COALESCE(gp.GPName, '') AS GPName
FROM suryasakhiroomentity
LEFT JOIN district ON suryasakhiroomentity.DistrictId = district.DistrictId_pk
LEFT JOIN block ON suryasakhiroomentity.BlockId = block.BlockId_pk 
LEFT JOIN gp ON suryasakhiroomentity.GPId = gp.GPId_pk 
ORDER BY 
    CASE WHEN suryasakhiroomentity.SynDate IS NULL THEN 1 ELSE 0 END,
    suryasakhiroomentity.SynDate DESC

    """
    )
    suspend fun getAllSuryaSakhiData(): List<SuryaSakhiWithLocation>

    @Query("SELECT * FROM usermasterresponse LIMIT 1")
    suspend fun getUser(): UserMasterResponse?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(form: CreditProfileEntity)

    @Query("SELECT * FROM credit_profile where beneficiaryId=:beneficiaryuuid LIMIT 1")
    suspend fun getByUuid(beneficiaryuuid: String): CreditProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(data: EnergyRequirnmentRoom)

    @Query("SELECT * FROM EnergyRequirnmentRoom WHERE beneficiaryID = :beneficiaryID Limit 1")
    suspend fun getByEnergyBeneficiaryID(beneficiaryID: String): EnergyRequirnmentRoom?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInstallment(form: InstalltionEntity)

    @Query("SELECT * FROM InstalltionEntity where beneficiaryID=:beneficiaryUuid LIMIT 1")
    suspend fun getAllInstallnmentData(beneficiaryUuid: String): InstalltionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoanFormsList(forms: List<CreditProfileEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEnergyRequirementsList(items: List<EnergyRequirnmentRoom>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInstallmentsList(items: List<InstalltionEntity>)

    @Query("SELECT * FROM TblBeneficiaryNewBihar WHERE uuid = :id")
    suspend fun getBeneficiaryById(id: String): TblBeneficiaryNewBihar?

    @Query("SELECT * FROM EnergyRequirnmentRoom WHERE beneficiaryID = :beneficiaryId and isExported = 1  LIMIT 1")
    suspend fun getByBeneficiaryIdChecckForInstl(beneficiaryId: String): EnergyRequirnmentRoom?

    @Query("SELECT * FROM credit_profile WHERE beneficiaryID = :beneficiaryId and isExported = 1  LIMIT 1")
    suspend fun getCreditProfileDataById(beneficiaryId: String): CreditProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)  // ABORT to respect your unique constraint
    suspend fun insertSuryaSakhi(entity: SuryaSakhiRoomEntity)

    @Query("SELECT count(*) from AddRefferalSaveModel")
    suspend fun getReffralCount(): Int

    @Query("SELECT count(*) from solar_data")
    suspend fun getSolarCount(): Int

    @Query("SELECT count(*) from TblBeneficiary ")
    suspend fun getBenefisheryCount(): Int

    @Query("SELECT count(*) from CLF_INFO")
    suspend fun getClfCount(): Int

    @Query("SELECT count(*) from credit_profile")
    suspend fun getCreditCount(): Int

    @Query("SELECT count(*) from installtionentity")
    suspend fun getInstallingCount(): Int

    @Query("SELECT count(*) from energyrequirnmentroom ")
    suspend fun getEnergyRequirnmCount(): Int

    @Query("SELECT count(*) from suryasakhiroomentity")
    suspend fun getSuryaSakhiCount(): Int

    @Query("SELECT * FROM InstalltionEntity ORDER BY recordDate DESC")
    suspend fun getAllInsatllmentDataReport(): List<InstalltionEntity>

    @Query("SELECT tb.NameofEnterprise FROM TblBeneficiary tb WHERE uuid = :beneficiaryId")
    suspend fun getBenefisheryNameById(beneficiaryId: String): String

    @Query("SELECT * FROM meeting_session_held tb WHERE CLFId_fk = :beneficiaryId")
    suspend fun getSessionHeldData(beneficiaryId: Int): MeetingSessionHeldEntity

    @Query("SELECT * FROM credit_profile ORDER BY recordDateTime DESC")
    suspend fun getAllCreditDataReport(): List<CreditProfileEntity>

    @Query("SELECT * FROM EnergyRequirnmentRoom ORDER BY recordDate DESC")
    suspend fun getAllEnergyDataReport(): List<EnergyRequirnmentRoom>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeeting(meeting: MeetingSessionHeldEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllEducationData(list: List<EducationalAttainmentEntity>)

    @Query("SELECT * FROM EducationalAttainment ORDER BY EducationalAttainmentId ASC")
    suspend fun getAllEducationData(): List<EducationalAttainmentEntity>

    // new
    @Query(
        """
SELECT 
    (SELECT COUNT(*) FROM credit_profile WHERE beneficiaryId = :uuid) AS creditCount,
    (SELECT COUNT(*) FROM installtionentity WHERE beneficiaryId = :uuid) AS installCount,
    (SELECT COUNT(*) FROM energyrequirnmentroom WHERE beneficiaryId = :uuid) AS energyCount,
     (SELECT COUNT(*) FROM installtionentity WHERE beneficiaryId = :uuid AND isExportedImage = 1) AS installImageCount
"""
    )
    suspend fun getAllCounts(uuid: String): CountsModel

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllEnterpriseCategoryData(list: List<EnterpriseCategoryEntity>)

    @Query("SELECT * FROM EnterpriseCategoryEntity ORDER BY EnterpriseCategoryEng ASC")
    suspend fun getAllEnterpriseCategory(): List<EnterpriseCategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(
        list: List<BeneficiaryFieldEntity>
    )

    // GET ALL DATA
    @Query("SELECT * FROM beneficiary_fields")
    suspend fun getAllFields(): List<BeneficiaryFieldEntity>

    // DELETE ALL
    @Query("DELETE FROM beneficiary_fields")
    suspend fun deleteAll()

    @Query(
        """
    SELECT * FROM TblBeneficiary
    WHERE registerDate BETWEEN :startDate AND :endDate
"""
    )
    suspend fun getBeneficiaryByDateRange(
        startDate: String,
        endDate: String
    ): List<TblBeneficiary>
    @Query(
        """
    SELECT * FROM TblBeneficiaryNewBihar
    WHERE registerDate BETWEEN :startDate AND :endDate
"""
    )
    suspend fun getBeneficiaryByDateRangenewBihar(
        startDate: String,
        endDate: String
    ): List<TblBeneficiaryNewBihar>

    @Query("SELECT COUNT(*) FROM TblBeneficiary WHERE isExported = 0")
    suspend fun getPendingBeneficiaryCount(): Int

    @Query("SELECT COUNT(*) FROM credit_profile WHERE isExported = 0")
    suspend fun getPendingCreditProfileCount(): Int

    @Query("SELECT COUNT(*) FROM installtionentity WHERE isExported = 0")
    suspend fun getPendingInstallationCount(): Int

    @Query("SELECT COUNT(*) FROM addrefferalsavemodel WHERE isExported = 0")
    suspend fun getPendingReferralCount(): Int

    @Query("SELECT COUNT(*) FROM energyrequirnmentroom WHERE isExported = 0")
    suspend fun getPendingEnergyCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomerProfile(data: CustomerProfileEntity)

    @Query("SELECT * FROM customer_profile WHERE uuid = :uuid LIMIT 1")
    suspend fun getCustomerProfileByUuid(uuid: String): CustomerProfileEntity?

    //    @Query("SELECT * FROM customer_profile where TypeOfProgramId=:value")
//    suspend fun getAllCustomerProfiles(value: Int): List<CustomerProfileEntity>
    @Query("SELECT * FROM customer_profile WHERE TypeOfProgramId = :value ORDER BY rowid DESC")
    suspend fun getAllCustomerProfiles(value: Int): List<CustomerProfileEntity>

    @Query("SELECT * FROM customer_profile WHERE isExported = 0")
    suspend fun getPendingCustomerProfiles(): List<CustomerProfileEntity>

    @Query("UPDATE customer_profile SET isExported = :exported WHERE uuid = :uuid")
    suspend fun updateIsExportedCustomerProfile(uuid: String, exported: Int)

    @Query("DELETE FROM customer_profile WHERE uuid = :uuid")
    suspend fun deleteCustomerProfile(uuid: String)

    @Query("UPDATE customer_profile SET CustomerId = :serverCustomerId WHERE uuid = :uuid")
    suspend fun updateCustomerIdForProfile(uuid: String, serverCustomerId: String)

    @Query("UPDATE customer_profile SET VerificationId_pk = :serverVerificationId WHERE uuid = :uuid")
    suspend fun updateVerificationIdForProfile(uuid: String, serverVerificationId: String)

    @Update
    suspend fun updateCustomerProfile(entity: CustomerProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllSolarService(serviceList: List<SolarServiceEntity>)

    @Query("SELECT * FROM solar_service_table")
    suspend fun getAllSolarService(): List<SolarServiceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllCustomerProfile(profiles: List<CustomerProfileEntity>)

    @Query("SELECT COUNT(*) FROM customer_profile WHERE isExported = 0")
    suspend fun getPendingCustomerProfileCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePMSuryaGhar(entity: PMSuryaGharEntity)

    @Query("SELECT * FROM pm_surya_ghar WHERE VerificationId = :verificationId LIMIT 1")
    suspend fun getByVerificationId(verificationId: String): PMSuryaGharEntity?

    @Query("SELECT COUNT(*) FROM pm_surya_ghar WHERE PMSuryaGharRegistrationID = :regId AND uuid != :excludeUuid")
    suspend fun countByRegistrationId(regId: String, excludeUuid: String): Int

    @Query("SELECT * FROM pm_surya_ghar WHERE uuid = :uuid LIMIT 1")
    suspend fun getPmSuryaGharByUuid(uuid: String): PMSuryaGharEntity?

    @Query("UPDATE pm_surya_ghar SET isExported = :exported WHERE uuid = :uuid")
    suspend fun updatePmSuryaGharExported(uuid: String, exported: Int)

    @Query("SELECT * FROM pm_surya_ghar")
    suspend fun getAllPmSuryaGhar(): List<PMSuryaGharEntity>

    @Query("SELECT * FROM pm_surya_ghar")
    fun observeAll(): kotlinx.coroutines.flow.Flow<List<PMSuryaGharEntity>>

    // DAO
    @Query("UPDATE pm_surya_ghar SET ApprovalId = :approvalId WHERE uuid = :uuid")
    suspend fun updateApprovalId(uuid: String, approvalId: String)

    @Query("UPDATE pm_surya_ghar SET PMSuryaGharId = :approvalId WHERE uuid = :uuid")
    suspend fun updatePMSuryagharID(uuid: String, approvalId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInstallationEntityBihar(entity: InstallationEntityBihar)

    @Query("SELECT * FROM installation_details_bihar WHERE profileUuid = :profileUuid LIMIT 1")
    suspend fun getInstallationEntityBiharByProfileUuid(profileUuid: String): InstallationEntityBihar?

    @Query("SELECT * FROM installation_details_bihar")
    suspend fun getAllInstallationEntityBihar(): List<InstallationEntityBihar>

    @Query("SELECT * FROM installation_details_bihar where uuid=:uuid ")
    suspend fun getInstallationEntityBiharByUuid(uuid: String): List<InstallationEntityBihar>

    @Query("SELECT * FROM installation_details_bihar where uuid=:uuid ")
    suspend fun getInstallationEntityBiharByUuidUpload(uuid: String): InstallationEntityBihar?

    @Query("SELECT * FROM installation_details_bihar")
    fun observeInstallationEntitiesBihar(): Flow<List<InstallationEntityBihar>>

    @Query("UPDATE installation_details_bihar SET isExported = :exported WHERE uuid = :uuid")
    suspend fun updateIsExportedInstallationBihar(uuid: String, exported: Int)

    @Query(
        """UPDATE installation_details_bihar
       SET isExported = 1,
           installationId = :installationId,
           applicantId = COALESCE(:customerId, applicantId)
       WHERE uuid = :uuid"""
    )
    suspend fun updateInstallationUploadResult(
        uuid: String,
        installationId: String?,
        customerId: String?
    )

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllInstallBihar(list: List<InstallationEntityBihar>)

    @Query("UPDATE TblBeneficiary SET EnterprisePhotoPath = :path WHERE uuid = :uuid")
    suspend fun updateEnterprisePhotoPath(uuid: String, path: String)

    @Query(
        """
    UPDATE TblBeneficiaryNewBihar
    SET isExported = 1,
        BeneficiaryId_pk = :beneficiaryId,
        uuid = :serverUuid
    WHERE uuid = :uuid
"""
    )
    suspend fun markDataUploaded(uuid: String, beneficiaryId: String, serverUuid: String?)
    @Query("""
    UPDATE TblBeneficiaryNewBihar
    SET isExportedImage = 1,
        EnterpriseImgPath = :serverPath
    WHERE uuid = :uuid
""")
    suspend fun markImageUploadedNewBihar(uuid: String, serverPath: String?)

    @Query("UPDATE TblBeneficiaryNewBihar SET EnterprisePhotoPath = :path WHERE uuid = :uuid")
    suspend fun updateEnterprisePhotoPathNewBihar(uuid: String, path: String)
    @Query("DELETE FROM TblBeneficiaryNewBihar WHERE uuid = :uuid")
    suspend fun deleteBeneficiaryByUuidNewBihar(uuid: String)
    @Query("""
    UPDATE TblBeneficiaryNewBihar
    SET isExported = 1,
        BeneficiaryId_pk = :beneficiaryId,
        ServerUuid = :serverUuid
    WHERE uuid = :uuid
""")
    suspend fun markDataUploadedNewBihar(uuid: String, beneficiaryId: String, serverUuid: String?)

}