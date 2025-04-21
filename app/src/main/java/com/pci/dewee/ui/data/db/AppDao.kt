package com.pci.dewee.ui.data.db

import androidx.room.*
import androidx.room.OnConflictStrategy.Companion.REPLACE
import com.pci.dewee.ui.login.Block
import com.pci.dewee.ui.login.District
import com.pci.dewee.ui.login.GP
import com.pci.dewee.ui.login.State
import com.pci.dewee.ui.login.TblBeneficiary
import com.pci.dewee.ui.login.UserMasterResponse


@Dao
interface AppDao {

    @Query("SELECT count(*) from User WHERE UserID= :userId and Password= :password limit 1")
    suspend fun getUser(userId: String, password: String): Int

    @Insert(onConflict = REPLACE)
    suspend fun addUser(user: User): Long?

    @Insert(onConflict = REPLACE)
    suspend fun saveState(villageList: List<State>): Array<Long>

    @Insert(onConflict = REPLACE)
    suspend fun saveDistrict(villageList: List<District>): Array<Long>

    @Insert(onConflict = REPLACE)
    suspend fun saveBlock(villageList: List<Block>): Array<Long>

    @Insert(onConflict = REPLACE)
    suspend fun saveGP(villageList: List<GP>): Array<Long>

    @Insert(onConflict = REPLACE)
    suspend fun saveUserMaster(villageList: List<UserMasterResponse>): Array<Long>

    @Insert(onConflict = REPLACE)
    suspend fun saveBeneficaryMaster(villageList: List<TblBeneficiary>): Array<Long>


    @Insert(onConflict = REPLACE)
    suspend fun saveBenefishery(villageList: TblBeneficiary): Long

    @Query("SELECT * FROM State")
    suspend fun getAllStates(): List<State>

    @Query("SELECT * FROM District")
    suspend fun getDistrictsByState(): List<District>

    @Query("SELECT * FROM Block WHERE DistrictId_fk = :districtId")
    suspend fun getBlocksByDistrict(districtId: Int): List<Block>

    @Query("SELECT * FROM GP WHERE BlockId_fk = :blockId")
    suspend fun getGPsByBlock(blockId: Int): List<GP>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBeneficiary(beneficiary: TblBeneficiary)

    @Query("SELECT * FROM TblBeneficiary ORDER BY marterListidDisfrfesrg DESC")
    suspend fun getAllBeneficiaries(): List<TblBeneficiary>

    @Query("UPDATE TblBeneficiary SET isExported = :exported WHERE uuid = :uuid")
    suspend fun updateIsExported(uuid: String, exported: Int)
    @Query("UPDATE TblBeneficiary SET isExportedImage = :exported WHERE uuid = :uuid")
    suspend fun updateIsExportedImage(uuid: String, exported: Int)

    @Query("DELETE FROM TblBeneficiary WHERE uuid = :uuid AND isExported = 0")
    suspend fun deleteBeneficiaryByUUID(uuid: String)
}