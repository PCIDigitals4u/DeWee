package com.pci.dewee.ui.login

import android.app.Application
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.pci.dewee.ui.data.network.RetrofitClient
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.utill.NetworkUtils
import com.pixplicity.easyprefs.library.Prefs
import id.zelory.compressor.Compressor
import id.zelory.compressor.constraint.quality
import id.zelory.compressor.constraint.size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

// ─────────────────────────────────────────────────────────────
// ViewModel: saara upload / delete logic yahan (pehle adapter me tha)
// ─────────────────────────────────────────────────────────────
sealed interface BeneficiaryEvent {
    data class ShowToast(val message: String) : BeneficiaryEvent
    object Reload : BeneficiaryEvent        // list dobara load karo (pehle activity restart hoti thi)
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

class TblBeneficiaryViewModel(
    private val app: Application,
    private val repository: Repository
) : AndroidViewModel(app) {

    companion object {
        // Image max size: 1 MB se niche (1 MB = 1,048,576 bytes; thoda margin rakha hai)
        private const val MAX_IMAGE_BYTES = 1_000_000L
    }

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

        val counts = repository.getFinalStatus(b)
        return CardExtras(
            stateName = state,
            districtName = district,
            blockName = block,
            gpName = gp,
            creditUploaded = counts.creditCount > 0,
            energyUploaded = counts.energyCount > 0,
            solarUploaded = counts.installCount > 0,
            solarImageUploaded = counts.installImageCount > 0
        )
    }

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

    fun uploadImage(b: TblBeneficiary) {
        if (_progress.value != null) return                 // double tap par dobara upload na ho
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
                val photoPath = b.EnterprisePhotoPath
                if (photoPath.isNullOrEmpty()) {
                    toast("No image available!")
                    return@launch
                }

                val imageBase64 = fetchImageFromSDCard(photoPath)
                if (imageBase64.isEmpty()) {
                    toast("Failed to encode image!")
                    return@launch
                }
                Log.d("IMG_UPLOAD", "uuid=${b.uuid} path=$photoPath base64Length=${imageBase64.length}")

                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.uploadEnterpriseImage(
                        ImageUploadModel(versionName(), imageBase64, b.uuid!!, "png")
                    ).execute()
                }
                Log.d(
                    "IMG_UPLOAD",
                    "http=${response.code()} body=${Gson().toJson(response.body())} error=${response.errorBody()?.string()}"
                )

                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null && body.Table.isNotEmpty() && body.Table[0].statuscode == "200") {
                        withContext(Dispatchers.IO) {
                            repository.updateIsExportedImage(b.uuid!!, 1)
                        }
                        toast("Image uploaded successfully!")
                        _events.send(BeneficiaryEvent.Reload)
                    } else {
                        toast(body?.Table?.firstOrNull()?.msg ?: "Image upload failed!")
                    }
                } else {
                    toast("Image upload failed! (${response.code()})")
                }
            } catch (e: Throwable) {                         // OutOfMemoryError bhi pakdega
                Log.e("IMG_UPLOAD", "failed", e)
                toast("Error: ${e.message}")
            } finally {
                _progress.value = null
            }
        }
    }

    private suspend fun fetchImageFromSDCard(imageName: String): String =
        withContext(Dispatchers.IO) {
            val imagesDir = app.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
            val imgFile = File(imagesDir, imageName)
            if (!imgFile.exists() || imgFile.length() == 0L) {
                Log.e("IMG_UPLOAD", "Image file missing or empty: ${imgFile.absolutePath}")
                return@withContext ""
            }

            // Pehle quality 80 par compress, phir size constraint quality
            // ghata-ghata kar file ko 1 MB se niche le aata hai
            val compressed = Compressor.compress(app, imgFile) {
                quality(80)
                size(MAX_IMAGE_BYTES)
            }
            if (!compressed.exists() || compressed.length() == 0L) return@withContext ""
            Log.d("IMG_UPLOAD", "original=${imgFile.length()} bytes, compressed=${compressed.length()} bytes")

            // Dobara bitmap decode/compress nahi, bani hui file ke bytes seedha; NO_WRAP = koi newline nahi
            Base64.encodeToString(compressed.readBytes(), Base64.NO_WRAP)
        }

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
//    private suspend fun fetchImageFromSDCard(imageName: String): String =
//        withContext(Dispatchers.IO) {
//            val imagesDir = app.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
//            val imgFile = File("$imagesDir/$imageName")
//            val compressed = Compressor.compress(app, imgFile) {
//                quality(30)
//                size(524_288) // max 512 KB
//            }
//            if (!compressed.exists()) return@withContext ""
//            val bitmap: Bitmap = BitmapFactory.decodeFile(compressed.absolutePath)
//                ?: return@withContext ""
//            val out = ByteArrayOutputStream()
//            bitmap.compress(Bitmap.CompressFormat.JPEG, 30, out)
//            Base64.encodeToString(out.toByteArray(), Base64.DEFAULT)
//        }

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

class TblBeneficiaryViewModelFactory(
    private val app: Application,
    private val repository: Repository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        TblBeneficiaryViewModel(app, repository) as T
}