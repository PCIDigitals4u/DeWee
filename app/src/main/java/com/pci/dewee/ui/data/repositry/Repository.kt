package com.pci.dewee.ui.data.repositry


import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.db.User
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.SafeApiRequest
import com.pci.dewee.ui.login.Block
import com.pci.dewee.ui.login.District
import com.pci.dewee.ui.login.GP
import com.pci.dewee.ui.login.LoginRequestModel
import com.pci.dewee.ui.login.LoginResponseModel
import com.pci.dewee.ui.login.State
import com.pci.dewee.ui.login.TblBeneficiary
import com.pci.dewee.ui.login.UserMasterResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext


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

    suspend fun saveUser1(user: User) = db.getDao().addUser(user)
    suspend fun saveDistrict(user: List<District>) = db.getDao().saveDistrict(user)
    suspend fun saveBlock(user: List<Block>) = db.getDao().saveBlock(user)
    suspend fun saveState(user: List<State>) = db.getDao().saveState(user)
    suspend fun saveGP(user: List<GP>) = db.getDao().saveGP(user)
    suspend fun saveUserMaster(user: List<UserMasterResponse>) = db.getDao().saveUserMaster(user)
    suspend fun saveBeneficaryMaster(user: List<TblBeneficiary>) = db.getDao().saveBeneficaryMaster(user)
    suspend fun saveBeneficery(user: TblBeneficiary) = db.getDao().saveBenefishery(user)
    suspend fun getDistrictsByState(): List<District> = withContext(Dispatchers.IO) {
        db.getDao().getDistrictsByState()
    }

    suspend fun getBlocksByDistrict(districtId: Int): List<Block> = withContext(Dispatchers.IO) {
        db.getDao().getBlocksByDistrict(districtId)
    }

    suspend fun getGPsByBlock(blockId: Int): List<GP> = withContext(Dispatchers.IO) {
        db.getDao().getGPsByBlock(blockId)
    }

    suspend fun getAllStates(): List<State> = withContext(Dispatchers.IO) {
        db.getDao().getAllStates()
    }

    suspend fun getAllBeneficiaries(): List<TblBeneficiary> = withContext(Dispatchers.IO) {
        db.getDao().getAllBeneficiaries()
    }

    suspend fun updateIsExported(uuid: String, exported: Int) {
        db.getDao().updateIsExported(uuid, exported)
    }
    suspend fun updateIsExportedImage(uuid: String, exported: Int) {
        db.getDao().updateIsExportedImage(uuid, exported)
    }

    suspend fun deleteBeneficiaryByUUID(uuid: String) {
        db.getDao().deleteBeneficiaryByUUID(uuid)
    }
    suspend fun resetDb() = withContext(Dispatchers.IO) {
        db.runInTransaction {
            runBlocking {
                db.clearAllTables()
            }
        }
    }

}