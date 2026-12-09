package com.pci.dewee.ui.login

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query

@Entity(tableName = "tbl_consent")
data class ConsentEntity(
    @PrimaryKey val uuid: String,
    val userId: String,
    val leadName: String,
    val address: String,
    val isConsentStatus: Int,
    val recordingPath: String,      // base64 abhi nahi, sirf file path (video badi hoti hai)
    val locationAuto: String,
    val latitude: String,
    val longitude: String,
    val version: String,
    val createdBy: String,
    val createdOn: Long = System.currentTimeMillis(),
    val isSynced: Int = 0,          // 0 = pending, 1 = uploaded
    val consentFormId: Int = 0,
    val consentCode: String? = null,
    val isLinked: Int = 0           // NEW: 1 = kisi beneficiary se map ho chuka hai
)

@Dao
interface ConsentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(c: ConsentEntity)

    @Query("SELECT * FROM tbl_consent WHERE isSynced = 0")
    suspend fun getPending(): List<ConsentEntity>

    // Purana (naam galat hai, ye latest row deta hai). Repository me use ho raha ho to rehne do.
    @Query("SELECT * FROM tbl_consent ORDER BY rowid DESC LIMIT 1")
    suspend fun getByUuid(): ConsentEntity?

    // NEW: uuid se consent
    @Query("SELECT * FROM tbl_consent WHERE uuid = :uuid LIMIT 1")
    suspend fun getById(uuid: String): ConsentEntity?

    // NEW: sabse naya consent
    @Query("SELECT * FROM tbl_consent ORDER BY createdOn DESC LIMIT 1")
    suspend fun getLatest(): ConsentEntity?

    // NEW: list screen ke liye, jo consents abhi kisi beneficiary se map nahi hue
    @Query(
        """SELECT * FROM tbl_consent
           WHERE userId = :userId AND isConsentStatus = 1 AND isLinked = 0
           ORDER BY createdOn DESC"""
    )
    suspend fun getAvailable(userId: String): List<ConsentEntity>

    // NEW: beneficiary save hone par consent ko linked mark karo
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
    val CreatedBY: String
)

data class ConsentUploadResponse(
    val success: Boolean = false,
    val message: String? = null,
    val ConsentFormId_pk: Int? = null,
    val ConsentCode: String? = null,
    val StatusCode: Int? = null
)