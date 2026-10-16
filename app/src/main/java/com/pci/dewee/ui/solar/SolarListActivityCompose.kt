package com.pci.dewee.ui.solar

import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.google.gson.Gson
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.utill.ApiException
import com.pci.dewee.utill.DialogUtilNew
import com.pci.dewee.utill.NetworkUtils
import com.pci.dewee.utill.NoInternetException
import id.zelory.compressor.Compressor
import id.zelory.compressor.constraint.quality
import id.zelory.compressor.constraint.size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

class SolarListActivityCompose : AppCompatActivity() {

    private lateinit var database: AppDatabase
    private lateinit var repository: Repository

    // Compose observes this; updating it re-renders the list
    private var solarList by mutableStateOf<List<AddSolarDataSaveRoom>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val api = MyApi(NetworkConnectionInterceptor(this))
        database = AppDatabase(this)
        repository = Repository(api, database)

        setContent {
            MaterialTheme {
                SolarListScreenCompose(
                    items = solarList,
                    versionName = getVersion(),
                    onBack = { finish() },
                    onAddClick = {
                        startActivity(Intent(this, AddSoloarActivityCompose::class.java))
                    },
                    onUpload = { uploadDataToServer(it) },
                    onDelete = { deleteRecord(it) }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadSolarDataFromDb()
    }

    private fun loadSolarDataFromDb() {
        lifecycleScope.launch(Dispatchers.IO) {
            val list = repository.getAllSolarData()
            withContext(Dispatchers.Main) { solarList = list }
        }
    }

    private fun deleteRecord(item: AddSolarDataSaveRoom) {
        if (item.isExported != 0) {
            Toast.makeText(this, "Cannot delete exported data!", Toast.LENGTH_SHORT).show()
            return
        }
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { repository.deleteSolarByUUID(item.uuid) }
            Toast.makeText(this@SolarListActivityCompose, "Record deleted successfully!", Toast.LENGTH_SHORT).show()
            loadSolarDataFromDb() // no need to finish() + restart the activity anymore
        }
    }

    private fun getVersion(): String = try {
        packageManager.getPackageInfo(packageName, 0).versionName ?: ""
    } catch (e: PackageManager.NameNotFoundException) {
        ""
    }

    private fun saveTextLocally(textData: String, fileName: String) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val contentValues = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                uri?.let {
                    contentResolver.openOutputStream(it)?.use { os ->
                        os.write(textData.toByteArray())
                        os.flush()
                    }
                    Log.d("TXT_SAVE", "TXT saved at: $it")
                } ?: Log.e("TXT_SAVE_ERROR", "Failed to create file")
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

    private fun uploadDataToServer(data: AddSolarDataSaveRoom) {
        if (data.isExported == 1) {
            Toast.makeText(this, "Data already uploaded!", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            val imageBase64 = withContext(Dispatchers.IO) {
                fetchImageFromSDCard(data.SolarShopEnterprisebase64.toString())
            }
            val updatedData = data.copy(isExported = 1, SolarShopEnterprisebase64 = imageBase64)

            withContext(Dispatchers.IO) {
                saveTextLocally(
                    Gson().toJson(updatedData),
                    "beneficiary_data_solar_${data.NameofOwner}_${data.PrimaryMobileNo}.json"
                )
            }

            if (!NetworkUtils.isNetworkAvailable(this@SolarListActivityCompose)) {
                Toast.makeText(
                    this@SolarListActivityCompose,
                    "You don't have internet connection, data saved locally. Please upload later from list.",
                    Toast.LENGTH_SHORT
                ).show()
                return@launch
            }

            try {
                DialogUtilNew.displayProgress(this@SolarListActivityCompose, "Please wait, Data is uploading...")
                val response = repository.uploadMethodReFifth(updatedData)

                if (response.data != null) {
                    if (response.data.success) {
                        withContext(Dispatchers.IO) { repository.updateIsExportedSolar(data.uuid, 1) }
                        DialogUtilNew.stopProgressDisplayNew(this@SolarListActivityCompose, response.data.message)
                        showToast(response.data.message)
                        loadSolarDataFromDb()
                    } else {
                        showToast(response.data.message)
                        DialogUtilNew.stopProgressDisplay()
                    }
                } else {
                    showToast(response.message)
                    DialogUtilNew.stopProgressDisplay()
                }
            } catch (e: ApiException) {
                DialogUtilNew.stopProgressDisplay()
                showToast(e.message)
            } catch (e: NoInternetException) {
                DialogUtilNew.stopProgressDisplay()
                showToast(e.message)
            } catch (e: Exception) {
                DialogUtilNew.stopProgressDisplay()
                showToast("Server error, try again.")
            }
        }
    }

    private fun showToast(msg: String?) {
        Toast.makeText(this, msg ?: "Something went wrong", Toast.LENGTH_SHORT).show()
    }

    private suspend fun fetchImageFromSDCard(imageName: String): String {
        val imagesDir: File? = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        val imgFile = File("$imagesDir/$imageName")

        val compressed = Compressor.compress(this, imgFile) {
            quality(30)
            size(524_288) // Max 512 KB
        }
        if (!compressed.exists()) return ""

        val bitmap: Bitmap = BitmapFactory.decodeFile(compressed.absolutePath)
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 30, out)
        return Base64.encodeToString(out.toByteArray(), Base64.DEFAULT)
    }
}