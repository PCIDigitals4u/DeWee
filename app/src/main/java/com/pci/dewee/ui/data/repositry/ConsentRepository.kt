package com.pci.dewee.ui.data.repositry

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.util.Base64
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.gson.Gson
import com.pci.dewee.ui.data.network.RetrofitClient
import com.pci.dewee.ui.login.ConsentDao
import com.pci.dewee.ui.login.ConsentEntity
import com.pci.dewee.ui.login.ConsentUploadModel
import com.pixplicity.easyprefs.library.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

private const val AUTH_TOKEN =
    "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg=="

class ConsentRepository(private val dao: ConsentDao) {

    // ---------------- Local save ----------------

    suspend fun saveConsent(
        uuid: String,
        userId: String,
        leadName: String,
        address: String,
        isConsentStatus: Int,
        recordingPath: String,
        locationAuto: String,
        latitude: String,
        longitude: String,
        version: String,
        createdBy: String,
        typeOfApplication: String,
        stateId: Int? = null,
        referralId: Int? = null           // sirf referral se aaya ho tab, warna null
    ) = withContext(Dispatchers.IO) {
        dao.insert(
            ConsentEntity(
                uuid = uuid,
                userId = userId,
                leadName = leadName,
                address = address,
                isConsentStatus = isConsentStatus,
                recordingPath = recordingPath,
                locationAuto = locationAuto,
                latitude = latitude,
                longitude = longitude,
                version = version,
                createdBy = createdBy,
                createdOn = System.currentTimeMillis(),
                isSynced = 0,
                typeOfApplication = typeOfApplication,
                stateId = stateId,
                referralId = referralId?.takeIf { it > 0 }
            )
        )
    }

    suspend fun getAvailable(userId: String) = dao.getAvailable(userId)
    suspend fun getById(uuid: String) = dao.getById(uuid)
    suspend fun markLinked(uuid: String) = dao.markLinked(uuid)
    suspend fun getALL() = dao.getByUuid()


    // ---------------- Upload ----------------

    /** Consent + audio server par bhejta hai. Success par isSynced = 1. */
    /** Success par ConsentFormId_pk return karta hai, fail par null. */
    suspend fun uploadConsent(consent: ConsentEntity): Int? = withContext(Dispatchers.IO) {
        try {
            val audioFile = File(consent.recordingPath)
            if (!audioFile.exists() || audioFile.length() == 0L) {
                Log.e("CONSENT_UPLOAD", "Audio file missing: ${consent.recordingPath}")
                return@withContext null
            }

            // NO_WRAP: base64 me newline nahi aayegi (JSON ke liye zaroori)
            val audioBase64 = Base64.encodeToString(audioFile.readBytes(), Base64.NO_WRAP)

            val request = ConsentUploadModel(
                UserId = Prefs.getString("userId"),
                LeadName = consent.leadName,
                Address = consent.address,
                IsConsentStatus = consent.isConsentStatus,               // Int -> Boolean
                Consentbase64 = audioBase64,
                LocationAuto = consent.locationAuto,
                Latitude = consent.latitude,          // String -> Double
                Longitude = consent.longitude,
                uuid = consent.uuid,
                Version = consent.version,
                CreatedBY = Prefs.getString("userId"),
                TypeOfApplication = consent.typeOfApplication,
                StateId = consent.stateId,
                ReferralId_fk = consent.referralId?.takeIf { it > 0 }
            )

            val response = RetrofitClient.instance
                .postJsonConsent(AUTH_TOKEN, request)
                .execute()
            val data = Gson().toJson(request)
            val body = response.body()
            // audio base64 log me nahi jaata, sirf response
            Log.d("CONSENT_UPLOAD", "http=${response.code()} body=$body")

            val formId = body?.ConsentFormId_pk
            if (response.isSuccessful && body?.success == true && formId != null && formId > 0) {
                dao.markUploaded(consent.uuid, formId, body.ConsentCode)
                formId
            } else {
                null
            }
        } catch (e: Throwable) {          // OutOfMemoryError bhi pakdega
            Log.e("CONSENT_UPLOAD", "failed", e)
            null
        }
    }


    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(context: Context): Location? {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(
                    context, Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return null

        val client = LocationServices.getFusedLocationProviderClient(context)
        val cts = CancellationTokenSource()

        val fresh: Location? = suspendCancellableCoroutine { cont ->
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                .addOnSuccessListener { if (cont.isActive) cont.resume(it) }
                .addOnFailureListener { if (cont.isActive) cont.resume(null) }
            cont.invokeOnCancellation { cts.cancel() }
        }
        if (fresh != null) return fresh

        // Fallback: last known location
        return suspendCancellableCoroutine { cont ->
            client.lastLocation
                .addOnSuccessListener { if (cont.isActive) cont.resume(it) }
                .addOnFailureListener { if (cont.isActive) cont.resume(null) }
        }
    }
}