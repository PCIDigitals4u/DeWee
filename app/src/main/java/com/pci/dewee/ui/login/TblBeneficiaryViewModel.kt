package com.pci.dewee.ui.login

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
import com.google.gson.reflect.TypeToken
import com.pci.dewee.ui.data.network.RetrofitClient
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.utill.NetworkUtils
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
import java.util.UUID

private const val AUTH_TOKEN =
    "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg=="

// ─────────────────────────────────────────────────────────────
// ViewModel: saara upload / delete logic yahan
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

class TblBeneficiaryViewModel(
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
                        AUTH_TOKEN,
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

    /**
     * Call ke baad remarks submit karo: APIServiceToken/PostDataAddCall
     * onResult(true) = success (dialog band karo), false = fail (dialog khula rakho, text na jaye).
     */
    fun submitCallRemarks(b: TblBeneficiary, remarks: String, onResult: (Boolean) -> Unit) {
        if (_progress.value != null) return                 // double tap guard
        if (!NetworkUtils.isNetworkAvailable(app)) {
            toast("You don't have internet connection")
            onResult(false)
            return
        }
        viewModelScope.launch {
            _progress.value = "Submitting remarks, please wait..."
            var ok = false
            try {
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val request = AddCallRequest(
                    BFYId_fk = b.BeneficiaryId_pk.orEmpty(),
                    Remarks = remarks.trim(),
                    CallingDate = today,
                    CreatedBy = Prefs.getString("username", ""),
                    CreatedOn = today,
                    Version = versionName(),
                    IsActive = "1",
                    uuid = UUID.randomUUID().toString().uppercase()
                )
                Log.d("CALL_REMARKS", "request=${Gson().toJson(request)}")

                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.postDataAddCall(AUTH_TOKEN, request).execute()
                }
                Log.d("CALL_REMARKS", "http=${response.code()} body=${Gson().toJson(response.body())}")

                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null && body.success) {
                        // server ke response se remark phone me save karo (list me dikhane ke liye)
                        saveRemark(
                            b,
                            CallRemark(
                                callingId = body.CallingId,
                                remarks = body.Remarks ?: remarks.trim(),
                                createdOn = body.CreatedOn
                                    ?: SimpleDateFormat("dd-MMM-yyyy", Locale.US).format(Date())
                            )
                        )
                        toast(body.message ?: "Calling data submitted successfully")
                        ok = true
                    } else {
                        toast(body?.message ?: "Failed to submit remarks")
                    }
                } else {
                    toast("Failed to submit remarks (HTTP ${response.code()})")
                }
            } catch (e: Exception) {
                Log.e("CALL_REMARKS", "failed", e)
                toast("Error: ${e.message}")
            } finally {
                _progress.value = null
                onResult(ok)
            }
        }
    }

    // ── Remarks history (phone me Prefs me save, beneficiary ke hisaab se) ──
    private fun remarkKey(b: TblBeneficiary) = "call_remarks_${b.BeneficiaryId_pk.orEmpty()}"

    /** Is beneficiary ke saare remarks, naya sabse upar. */
    fun getRemarks(b: TblBeneficiary): List<CallRemark> = try {
        val json = Prefs.getString(remarkKey(b), "")
        if (json.isNullOrEmpty()) emptyList()
        else Gson().fromJson<List<CallRemark>>(
            json, object : TypeToken<List<CallRemark>>() {}.type
        ) ?: emptyList()
    } catch (e: Exception) {
        emptyList()
    }

    private fun saveRemark(b: TblBeneficiary, item: CallRemark) {
        val updated = listOf(item) + getRemarks(b)
        Prefs.putString(remarkKey(b), Gson().toJson(updated))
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
                val photoPath = photoName(b)

                // image mili nahi (jaise uninstall ke baad) -> file manager se select karwao
                val found = withContext(Dispatchers.IO) {
                    PersistentImageStore.getFile(app, photoPath) != null
                }
                if (!found) {
                    _events.send(BeneficiaryEvent.ImageMissing(b))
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
                        AUTH_TOKEN,
                        ImageUploadModel(versionName(), imageBase64, b.uuid!!, "png")
                    ).execute()
                }
                Log.d(
                    "IMG_UPLOAD",
                    "http=${response.code()} body=${Gson().toJson(response.body())}"
                )

                if (response.isSuccessful) {
                    val body = response.body()
                    if (body.uploadedPath() != null) {
                        withContext(Dispatchers.IO) {
                            repository.updateIsExportedImage(b.uuid!!, 1)
                        }
                        toast("Image uploaded successfully!")
                        _events.send(BeneficiaryEvent.Reload)
                    } else {
                        // image mark nahi hogi: list me Upload Image button bana rahega + popup
                        _events.send(BeneficiaryEvent.ImageUploadFailed(b, body.failureReason()))
                    }
                } else {
                    _events.send(
                        BeneficiaryEvent.ImageUploadFailed(
                            b, "Image upload failed (HTTP ${response.code()})."
                        )
                    )
                }
            } catch (e: Throwable) {                         // OutOfMemoryError bhi pakdega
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

class TblBeneficiaryViewModelFactory(
    private val app: Application,
    private val repository: Repository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        TblBeneficiaryViewModel(app, repository) as T
}