package com.pci.dewee_bihar.ui.login.entrpriseNewBihar

import android.app.Application
import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.pci.dewee_bihar.ui.data.repositry.Repository
import com.pci.dewee_bihar.ui.login.ImageUtils
import com.pci.dewee_bihar.ui.login.PersistentImageStore
import com.pci.dewee_bihar.utill.NetworkUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ─────────────────────────────────────────────────────────────
// Events / extras
// ─────────────────────────────────────────────────────────────
sealed interface BeneficiaryEvent {
    data class ShowToast(val message: String) : BeneficiaryEvent

    /** Image upload fail hui (ya server ne success nahi diya): popup me Retry dikhao. */
    data class ImageUploadFailed(
        val beneficiary: TblBeneficiaryNewBihar,
        val reason: String
    ) : BeneficiaryEvent

    /** Image phone me nahi mili (jaise uninstall ke baad): user se file manager se select karwao. */
    data class ImageMissing(val beneficiary: TblBeneficiaryNewBihar) : BeneficiaryEvent

    object Reload : BeneficiaryEvent        // list dobara load karo
}

data class CardExtras(
    val stateName: String = "",
    val districtName: String = "",
    val blockName: String = "",
    val gpName: String = "",
    val creditUploaded: Boolean = false,
    val energyUploaded: Boolean = false,
    val solarUploaded: Boolean = false,
    val solarImageUploaded: Boolean = false
)

// ─────────────────────────────────────────────────────────────
// ViewModel: saara upload / delete / add-image logic yahan
// ─────────────────────────────────────────────────────────────
class TblBeneficiaryViewModelBihar(
    private val app: Application,
    private val repository: Repository
) : AndroidViewModel(app) {

    private val _events = Channel<BeneficiaryEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val _progress = MutableStateFlow<String?>(null)
    val progress: StateFlow<String?> = _progress

    private fun toast(msg: String) {
        _events.trySend(BeneficiaryEvent.ShowToast(msg))
    }

    // State / District / Block / GP naam + Credit/Energy/Solar status
    suspend fun loadExtras(b: TblBeneficiaryNewBihar): CardExtras {
        val state = b.stateName?.takeIf { it.isNotEmpty() }
            ?: repository.getAllStates().firstOrNull()?.StateName.orEmpty()
        val district = b.districtName?.takeIf { it.isNotEmpty() }
            ?: repository.getDistrictsByState().firstOrNull()?.DistrictName.orEmpty()
        val block = b.blockName?.takeIf { it.isNotEmpty() }
            ?: b.BlockId?.let { repository.getBlocksById(it).firstOrNull()?.BlockName }.orEmpty()
        val gp = b.gpName?.takeIf { it.isNotEmpty() }
            ?: b.GPId?.let { repository.getGPsById(it).firstOrNull()?.GPName }.orEmpty()

        return CardExtras(
            stateName = state,
            districtName = district,
            blockName = block,
            gpName = gp,
            creditUploaded     = b.IsCRD.isOne(),
            energyUploaded     = b.IsER.isOne(),
            solarUploaded      = b.IsIC.isOne(),
            solarImageUploaded = b.IsICImage.isOne()
        )
    }

    // IsXXX ka type Int?, String? ya Boolean? ho, teeno handle ho jayenge. null/0 = false
    private fun Any?.isOne(): Boolean = when (this) {
        is Int -> this == 1
        is Long -> this == 1L
        is Boolean -> this
        is String -> trim() == "1" || trim().equals("true", ignoreCase = true)
        else -> false
    }

    // ── Data upload (APIBRState/PostBRBFYPostData) ───────────
    fun uploadData(b: TblBeneficiaryNewBihar) {
        if (b.isExported == 1) {
            toast("Data already uploaded!")
            return
        }
        if (!NetworkUtils.isNetworkAvailable(app)) {
            toast("You don't have internet connection")
            return
        }
        viewModelScope.launch {
            _progress.value = "Uploading data, please wait..."
            try {
                val jsonData = Gson().toJson(UploadResponseNewBihar(tbl_Beneficiary = arrayListOf(b)))
                saveTextLocally(jsonData, "beneficiary_data_${b.PrimaryMobileNo}.json")

                val response = withContext(Dispatchers.IO) { repository.postBrbfyData(b) }
                val body = response.body()
                Log.d("DATA_UPLOAD", "http=${response.code()} body=${Gson().toJson(body)}")

                val beneficiaryId = body?.BeneficiaryId
                if (response.isSuccessful && body?.Success == true && !beneficiaryId.isNullOrBlank()) {
                    // isExported = 1 + BeneficiaryId_pk + ServerUuid (TblBeneficiaryNewBihar me)
                    withContext(Dispatchers.IO) {
                        repository.markDataUploadedNewBihar(b.uuid!!, beneficiaryId, body.uuid)
                    }
                    toast(body.Message ?: "Data uploaded successfully!")
                    _events.send(BeneficiaryEvent.Reload)
                } else {
                    toast(body?.Message ?: "Data upload failed (HTTP ${response.code()})")
                }
            } catch (e: Exception) {
                toast("Error: ${e.message}")
            } finally {
                _progress.value = null
            }
        }
    }

    // ── Image upload (APIBRState/PostDataUploadEnterprisePIC) ─
    /**
     * [photoNameOverride]: abhi-abhi add hui image ka naam. Card ka `b` purana hota hai
     * (usme EnterprisePhotoPath khali hota hai), isliye naam alag se pass hota hai.
     */
    fun uploadImage(b: TblBeneficiaryNewBihar, photoNameOverride: String? = null) {
        if (_progress.value != null) return
        if ((b.isExported ?: 0) == 0) {
            toast("Please upload data first")
            return
        }
        if (b.BeneficiaryId_pk.isNullOrBlank()) {
            toast("BeneficiaryId missing, please upload data again")
            return
        }
        if (!NetworkUtils.isNetworkAvailable(app)) {
            toast("You don't have internet connection")
            return
        }
        viewModelScope.launch {
            _progress.value = "Uploading image, please wait..."
            try {
                val photoPath = photoNameOverride ?: photoName(b)

                val file = withContext(Dispatchers.IO) { PersistentImageStore.getFile(app, photoPath) }
                if (file == null) {
                    _events.send(BeneficiaryEvent.ImageMissing(b))
                    return@launch
                }

                val rawBase64 = fetchImageFromSDCard(photoPath).replace("\n", "").replace("\r", "")
                if (rawBase64.isEmpty()) {
                    toast("Failed to encode image!")
                    return@launch
                }

                // processCapturedPhoto / fileToBase64 JPEG banate hain
                val request = EnterprisePicRequest(
                    uuid = b.uuid.orEmpty(),
                    BeneficiaryId_pk = b.BeneficiaryId_pk.orEmpty(),
                    Base64 = "data:image/jpeg;base64,$rawBase64",
                    FilePathExtension = ".jpg"
                )
                Log.d(
                    "IMG_UPLOAD",
                    "uuid=${request.uuid} benId=${request.BeneficiaryId_pk} path=$photoPath base64Length=${rawBase64.length}"
                )

                val response = withContext(Dispatchers.IO) {
                    repository.uploadEnterprisePic(request)
                }

                // 2xx me body, 4xx/5xx me JSON errorBody se parse
                val body: EnterprisePicResponse? = response.body() ?: withContext(Dispatchers.IO) {
                    try {
                        response.errorBody()?.string()
                            ?.let { Gson().fromJson(it, EnterprisePicResponse::class.java) }
                    } catch (e: Exception) {
                        null
                    }
                }
                Log.d("IMG_UPLOAD", "http=${response.code()} body=${Gson().toJson(body)}")

                val statusCode = body?.StatusCode ?: 0
                val msg = body?.Message.orEmpty()

                val uploadedNow = body?.Success == true && statusCode == 200
                // 302 / "already exists" = server par image pehle se hai, to aage badhenge
                val alreadyExists = statusCode == 302 ||
                        response.code() == 302 ||
                        msg.contains("already exists", ignoreCase = true)

                if (uploadedNow || alreadyExists) {
                    // isExportedImage = 1 + server path (EnterpriseImgPath) TblBeneficiaryNewBihar me save
                    withContext(Dispatchers.IO) {
                        repository.markImageUploadedNewBihar(b.uuid!!, body?.EnterprisePhotoPath)
                    }
                    toast(
                        if (alreadyExists) "Image already uploaded on server"
                        else body?.Message ?: "Image uploaded successfully!"
                    )
                    _events.send(BeneficiaryEvent.Reload)
                } else {
                    val reason = body?.Message ?: "Image upload failed (HTTP ${response.code()})."
                    _events.send(BeneficiaryEvent.ImageUploadFailed(b, reason))
                }
            } catch (e: Throwable) {
                Log.e("IMG_UPLOAD", "failed", e)
                _events.send(BeneficiaryEvent.ImageUploadFailed(b, "Error: ${e.message}"))
            } finally {
                _progress.value = null
            }
        }
    }

    /** Image ka naam: record me ho to wahi, nahi to uuid.jpg */
    private fun photoName(b: TblBeneficiaryNewBihar): String =
        b.EnterprisePhotoPath?.takeIf { it.isNotEmpty() } ?: "${b.uuid}.jpg"

    /**
     * File manager se chuni hui image ko app ke folder me us naam se copy karo
     * jo record me hai, phir seedha upload shuru karo.
     */
    fun importImageAndUpload(b: TblBeneficiaryNewBihar, uri: Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    val dir = app.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                    val target = File(dir, photoName(b))
                    val input = app.contentResolver.openInputStream(uri) ?: return@withContext false
                    input.use { i -> target.outputStream().use { o -> i.copyTo(o) } }
                    target.length() > 0
                } catch (e: Exception) {
                    Log.e("IMG_UPLOAD", "import failed", e)
                    false
                }
            }
            if (ok) uploadImage(b) else toast("Selected image could not be read")
        }
    }

    // ── Add Image (jiska image nahi hai) ─────────────────────

    /** Camera ke liye nayi file (app ke Pictures folder me). */
    fun newImageFile(b: TblBeneficiaryNewBihar): File {
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val dir = app.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        return File(dir, "IMG_${b.uuid}_$ts.jpg")
    }

    /** Gallery se chuni image ko app ke folder me copy karke attach karo. */
    fun addImageFromUri(b: TblBeneficiaryNewBihar, uri: Uri) {
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                try {
                    val f = newImageFile(b)
                    val input = app.contentResolver.openInputStream(uri) ?: return@withContext null
                    input.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
                    if (f.length() > 0) f else null
                } catch (e: Exception) {
                    Log.e("IMG_ADD", "copy failed", e)
                    null
                }
            }
            if (file != null) attachImage(b, file) else toast("Selected image could not be read")
        }
    }

    /**
     * Image process karo (resize <1MB), public folder me rakho, DB me path save karo.
     * Data pehle se upload ho chuka ho to image bhi turant upload karo.
     */
    fun attachImage(b: TblBeneficiaryNewBihar, file: File) {
        viewModelScope.launch {
            _progress.value = "Saving image, please wait..."
            val ok = withContext(Dispatchers.IO) {
                try {
                    val bmp = ImageUtils.processCapturedPhoto(file.absolutePath)
                    if (bmp == null) {
                        false
                    } else {
                        PersistentImageStore.publish(
                            app, file, file.name, null, null, System.currentTimeMillis()
                        )
                        repository.updateEnterprisePhotoPathNewBihar(b.uuid!!, file.name)
                        true
                    }
                } catch (e: Exception) {
                    Log.e("IMG_ADD", "attach failed", e)
                    false
                }
            }
            _progress.value = null
            if (!ok) {
                toast("Failed to load image")
                return@launch
            }
            toast("Image added")
            _events.send(BeneficiaryEvent.Reload)
            if ((b.isExported ?: 0) == 1) uploadImage(b, file.name)
        }
    }

    // ── Delete ───────────────────────────────────────────────
    fun delete(b: TblBeneficiaryNewBihar) {
        viewModelScope.launch {
            if ((b.isExported ?: 0) == 0) {
                withContext(Dispatchers.IO) { repository.deleteBeneficiaryByUuidNewBihar(b.uuid!!) }
                toast("Record deleted successfully!")
                _events.send(BeneficiaryEvent.Reload)
            } else {
                toast("Cannot delete exported data!")
            }
        }
    }

    // ── helpers ──────────────────────────────────────────────

    /**
     * Pehle public folder (Pictures/DeweeImages, uninstall ke baad bhi rehta hai),
     * nahi mile to app ka purana folder. Badi ho to ImageUtils khud compress karta hai.
     */
    private suspend fun fetchImageFromSDCard(imageName: String): String =
        withContext(Dispatchers.IO) {
            val imgFile = PersistentImageStore.getFile(app, imageName)
            if (imgFile == null) {
                Log.e("IMG_UPLOAD", "Image file missing: $imageName")
                return@withContext ""
            }
            ImageUtils.fileToBase64(imgFile.absolutePath)
        }

    private suspend fun saveTextLocally(textData: String, fileName: String) =
        withContext(Dispatchers.IO) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    }
                    val uri = app.contentResolver.insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI, values
                    )
                    if (uri != null) {
                        app.contentResolver.openOutputStream(uri)?.use {
                            it.write(textData.toByteArray())
                            it.flush()
                        }
                        Log.d("TXT_SAVE", "TXT saved at: $uri")
                    } else {
                        Log.e("TXT_SAVE_ERROR", "Failed to create file")
                    }
                } else {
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
}

class TblBeneficiaryViewModelFactoryBihar(
    private val app: Application,
    private val repository: Repository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        TblBeneficiaryViewModelBihar(app, repository) as T
}