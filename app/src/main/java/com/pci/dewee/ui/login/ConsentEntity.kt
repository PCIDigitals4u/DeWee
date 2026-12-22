package com.pci.dewee.ui.login

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "tbl_consent")
data class ConsentEntity(
    @PrimaryKey val uuid: String,
    val userId: String,
    val leadName: String,
    val address: String,
    val isConsentStatus: Int,
    val recordingPath: String,
    val locationAuto: String,
    val latitude: String,
    val longitude: String,
    val version: String,
    val createdBy: String,
    val createdOn: Long = System.currentTimeMillis(),
    val isSynced: Int = 0,          // 0 = pending, 1 = uploaded
    val consentFormId: Int = 0,
    val consentCode: String? = null,
    val isLinked: Int = 0,          // 1 = form se map ho chuka
    val typeOfApplication: String? = "",
    val stateId: Int? = null,       // getAllStates() ki pehli state
    val referralId: Int? = null     // referral se aaya ho tabhi, warna null
)

@Dao
interface ConsentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(c: ConsentEntity)

    @Query("SELECT * FROM tbl_consent WHERE isSynced = 0")
    suspend fun getPending(): List<ConsentEntity>

    @Query("SELECT * FROM tbl_consent ORDER BY rowid DESC LIMIT 1")
    suspend fun getByUuid(): ConsentEntity?

    @Query("SELECT * FROM tbl_consent WHERE uuid = :uuid LIMIT 1")
    suspend fun getById(uuid: String): ConsentEntity?

    @Query("SELECT * FROM tbl_consent ORDER BY createdOn DESC LIMIT 1")
    suspend fun getLatest(): ConsentEntity?

    // Purani list: Samridhi (SMD) records isme nahi aayenge
    @Query(
        """SELECT * FROM tbl_consent
           WHERE userId = :userId AND isConsentStatus = 1 AND isLinked = 0
           AND IFNULL(typeOfApplication, '') != 'SMD'
           ORDER BY createdOn DESC"""
    )
    suspend fun getAvailable(userId: String): List<ConsentEntity>

    // Samridhi list: linked aur pending dono
    @Query(
        """SELECT * FROM tbl_consent
           WHERE userId = :userId AND isConsentStatus = 1 AND typeOfApplication = :type
           ORDER BY createdOn DESC"""
    )
    fun observeByType(userId: String, type: String): Flow<List<ConsentEntity>>

    @Query("UPDATE tbl_consent SET isLinked = 1 WHERE uuid = :uuid")
    suspend fun markLinked(uuid: String)

    @Query("UPDATE tbl_consent SET isSynced = 1 WHERE uuid = :uuid")
    suspend fun markSynced(uuid: String)

    @Query("UPDATE tbl_consent SET isSynced = 1, consentFormId = :formId, consentCode = :code WHERE uuid = :uuid")
    suspend fun markUploaded(uuid: String, formId: Int, code: String?)
}

data class ConsentUploadModel(
    val UserId: String,
    val LeadName: String,
    val Address: String,
    val IsConsentStatus: Int,
    val Consentbase64: String,
    val LocationAuto: String,
    val Latitude: String,
    val Longitude: String,
    val uuid: String,
    val Version: String,
    val CreatedBY: String,
    val TypeOfApplication: String?,
    val StateId: Int?,
    val ReferralId_fk: Int?          // referral na ho to null
)

data class ConsentUploadResponse(
    val success: Boolean = false,
    val message: String? = null,
    val ConsentFormId_pk: Int? = null,
    val ConsentCode: String? = null,
    val StatusCode: Int? = null
)