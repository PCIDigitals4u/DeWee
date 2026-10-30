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
import com.pci.dewee_bihar.ui.data.network.RetrofitClient
import com.pci.dewee_bihar.ui.data.repositry.Repository
import com.pci.dewee_bihar.ui.login.ImageUtils
import com.pci.dewee_bihar.ui.login.PersistentImageStore
import com.pci.dewee_bihar.ui.login.TableResponse
import com.pci.dewee_bihar.ui.login.TblBeneficiary
import com.pci.dewee_bihar.ui.login.UploadResponse
import com.pci.dewee_bihar.utill.NetworkUtils
import com.pixplicity.easyprefs.library.Prefs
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
import kotlin.jvm.java

// ─────────────────────────────────────────────────────────────
// Events / extras
// ─────────────────────────────────────────────────────────────
sealed interface BeneficiaryEvent {
    data class ShowToast(val message: String) : BeneficiaryEvent

    /** Image upload fail hui (ya server ne path nahi diya): popup me Retry dikhao. */
    data class ImageUploadFailed(
        val beneficiary: TblBeneficiary,
        val reason: String
    ) : BeneficiaryEvent

    /** Image phone me nahi mili (jaise uninstall ke baad): user se file manager se select karwao. */
    data class ImageMissing(val beneficiary: TblBeneficiary) : BeneficiaryEvent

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
    suspend fun loadExtras(b: TblBeneficiary): CardExtras {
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

    // ── Data upload ──────────────────────────────────────────
    fun uploadData(b: TblBeneficiary) {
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
                val jsonData = Gson().toJson(UploadResponse(tbl_Beneficiary = arrayListOf(b)))
                saveTextLocally(jsonData, "beneficiary_data_${b.PrimaryMobileNo}.json")

                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.uploadBeneficiaryDataNew(
                        Prefs.getString("username"),
                        Prefs.getString("password"),
                        versionName(),
                        jsonData
                    ).execute()
                }

                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        val table = Gson().fromJson(body.message, TableResponse::class.java)
                        if (table.table.isNotEmpty() && table.table[0].retValue == "Success") {
                            withContext(Dispatchers.IO) {
                                repository.updateIsExported(b.uuid!!, 1)
                            }
                            toast("Data uploaded successfully!")
                            _events.send(BeneficiaryEvent.Reload)
                        } else {
                            toast(table.table.firstOrNull()?.retValue ?: "Data upload failed!")
                        }
                    } else {
                        toast("Empty response from server")
                    }
                } else {
                    toast("Failed to upload data")
                }
            } catch (e: Exception) {
                toast("Error: ${e.message}")
            } finally {
                _progress.value = null
            }
        }
    }

    // ── Image upload ─────────────────────────────────────────
    /**
     * [photoNameOverride]: abhi-abhi add hui image ka naam. Card ka `b` purana hota hai
     * (usme EnterprisePhotoPath khali hota hai), isliye naam alag se pass hota hai.
     */
    fun uploadImage(b: TblBeneficiary, photoNameOverride: String? = null) {
        if (_progress.value != null) return
        if ((b.isExported ?: 0) == 0) {
            toast("Please upload data first")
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
                    uuid = b.uuid!!,
                    BeneficiaryId_pk = b.uuid.orEmpty(),   // <-- apne model ka field naam check karein
                    Base64 = "data:image/jpeg;base64,$rawBase64",
                    FilePathExtension = ".jpg"
                )
                Log.d("IMG_UPLOAD", "uuid=${b.uuid} path=$photoPath base64Length=${rawBase64.length}")

                val response = withContext(Dispatchers.IO) {
                    repository.uploadEnterprisePic(request)
                }
                val body = response.body()
                Log.d("IMG_UPLOAD", "http=${response.code()} body=${Gson().toJson(body)}")

                if (response.isSuccessful && body?.Success == true && (body.StatusCode ?: 200) == 200) {
                    withContext(Dispatchers.IO) { repository.updateIsExportedImage(b.uuid!!, 1) }
                    toast(body.Message ?: "Image uploaded successfully!")
                    _events.send(BeneficiaryEvent.Reload)
                } else {
                    val reason = body?.Message
                        ?: "Image upload failed (HTTP ${response.code()})."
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
    private fun photoName(b: TblBeneficiary): String =
        b.EnterprisePhotoPath?.takeIf { it.isNotEmpty() } ?: "${b.uuid}.jpg"

    /**
     * File manager se chuni hui image ko app ke folder me us naam se copy karo
     * jo record me hai, phir seedha upload shuru karo.
     */
    fun importImageAndUpload(b: TblBeneficiary, uri: Uri) {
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
    fun newImageFile(b: TblBeneficiary): File {
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val dir = app.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        return File(dir, "IMG_${b.uuid}_$ts.jpg")
    }

    /** Gallery se chuni image ko app ke folder me copy karke attach karo. */
    fun addImageFromUri(b: TblBeneficiary, uri: Uri) {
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
    fun attachImage(b: TblBeneficiary, file: File) {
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
                        repository.updateEnterprisePhotoPath(b.uuid!!, file.name)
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
    fun delete(b: TblBeneficiary) {
        viewModelScope.launch {
            if (b.isExported == 0) {
                withContext(Dispatchers.IO) { repository.deleteBeneficiaryByUUID(b.uuid!!) }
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

    private fun versionName(): String = try {
        app.packageManager.getPackageInfo(app.packageName, 0).versionName.toString()
    } catch (e: Exception) {
        "Unknown Version"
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