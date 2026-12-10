package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import android.app.Application
import android.net.Uri
import android.os.Environment
import com.google.gson.Gson
import com.pci.dewee.ui.data.network.RetrofitClient
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.login.ImageUploadModel
import com.pci.dewee.ui.login.ImageUtils
import com.pci.dewee.ui.login.PersistentImageStore
import com.pci.dewee.ui.login.TableResponse
import com.pci.dewee.ui.login.TblBeneficiary
import com.pci.dewee.ui.login.UploadResponse
import com.pci.dewee.ui.login.uploadedPath
import com.pci.dewee.utill.NetworkUtils
import com.pixplicity.easyprefs.library.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

private const val AUTH_TOKEN =
    "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg=="

/**
 * Flow:
 *  - while filling: saveDraft() -> LOCAL FILE only (nothing in Room, nothing on server)
 *  - Final Submit : saveFinal() -> row in Room (isExported = 0)  then  sync() -> server
 *  If sync() fails the row is still in Room; user can upload it later from the list screen.
 */
interface LeadRepository {
    suspend fun saveDraft(answers: Answers)
    suspend fun loadDraft(): Answers?
    suspend fun clearDraft()

    suspend fun saveFinal(answers: Answers, ids: Map<String, Int>): Result<TblBeneficiary>
    suspend fun sync(b: TblBeneficiary): Result<Unit>
}

class RoomLeadRepository(
    private val app: Application,
    private val repository: Repository,
) : LeadRepository {

    private val draftFile = File(app.filesDir, "lead_baseline_draft.json")

    // ── draft (local file) ──
    override suspend fun saveDraft(answers: Answers) = withContext(Dispatchers.IO) {
        draftFile.writeText(JSONObject(answers as Map<*, *>).toString())
    }

    override suspend fun loadDraft(): Answers? = withContext(Dispatchers.IO) {
        if (!draftFile.exists()) return@withContext null
        runCatching {
            val o = JSONObject(draftFile.readText())
            o.keys().asSequence().associateWith { o.getString(it) }
        }.getOrNull()
    }

    override suspend fun clearDraft() = withContext(Dispatchers.IO) { draftFile.delete(); Unit }

    // ── final submit step 1: save in Room ──
    override suspend fun saveFinal(answers: Answers, ids: Map<String, Int>): Result<TblBeneficiary> =
        withContext(Dispatchers.IO) {
            runCatching {
                val uuid = answers["1"] ?: error("Participant ID missing")
                val photo = importPhoto(uuid, answers["106"])
                    ?: error("Couldn't save the photo. Please retake it (Qn 106).")
                val b = LeadMapper.toBeneficiary(answers, ids, photo)
                repository.saveBeneficery(b)
                b
            }
        }

    /** Copies the camera photo to the app Pictures folder as <uuid>.jpg (same place the list screen's image upload reads from). */
    private fun importPhoto(uuid: String, uriString: String?): String? {
        if (uriString.isNullOrBlank()) return null
        val dir = app.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: return null
        val name = "$uuid.jpg"
        val target = File(dir, name)
        return runCatching {
            app.contentResolver.openInputStream(Uri.parse(uriString))!!.use { input ->
                target.outputStream().use { out -> input.copyTo(out) }
            }
            if (target.length() > 0) name else null
        }.getOrNull()
    }

    // ── final submit step 2: upload (same calls as TblBeneficiaryViewModel.uploadData / uploadImage) ──
    override suspend fun sync(b: TblBeneficiary): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!NetworkUtils.isNetworkAvailable(app)) error("No internet connection.")

            val json = Gson().toJson(UploadResponse(tbl_Beneficiary = arrayListOf(b)))
            val response = RetrofitClient.instance.uploadBeneficiaryDataNew(
                AUTH_TOKEN, Prefs.getString("username"), Prefs.getString("password"), versionName(), json
            ).execute()
            if (!response.isSuccessful) error("Server error (HTTP ${response.code()}).")
            val body = response.body() ?: error("Empty response from server.")
            val table = Gson().fromJson(body.message, TableResponse::class.java)
            val ret = table.table.firstOrNull()?.retValue
            if (ret != "Success") error(ret ?: "Data upload failed.")
            repository.updateIsExported(b.uuid!!, 1)

            val photo = b.EnterprisePhotoPath
            if (!photo.isNullOrEmpty()) {
                val file = PersistentImageStore.getFile(app, photo) ?: error("Data uploaded, but the photo file was not found.")
                val base64 = ImageUtils.fileToBase64(file.absolutePath)
                val ir = RetrofitClient.instance.uploadEnterpriseImage(
                    AUTH_TOKEN, ImageUploadModel(versionName(), base64, b.uuid!!, "png")
                ).execute()
                if (!ir.isSuccessful || ir.body().uploadedPath() == null) error("Data uploaded, but image upload failed.")
                repository.updateIsExportedImage(b.uuid!!, 1)
            }
        }
    }

    private fun versionName(): String = try {
        app.packageManager.getPackageInfo(app.packageName, 0).versionName.toString()
    } catch (e: Exception) { "Unknown Version" }
}