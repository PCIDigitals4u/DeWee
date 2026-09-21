package com.pci.dewee.ui.solar

import android.app.ProgressDialog
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Base64
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.gson.Gson
import com.pci.dewee.R
import com.pci.dewee.databinding.SolarListPageBinding
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.network.RetrofitClient
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.login.ImageUploadModel
import com.pci.dewee.ui.login.UploadResponse
import com.pci.dewee.ui.refral.ReffralListActivity
import com.pci.dewee.utill.ApiException
import com.pci.dewee.utill.Coroutines
import com.pci.dewee.utill.DialogUtilNew
import com.pci.dewee.utill.NetworkUtils
import com.pci.dewee.utill.NoInternetException
import com.pci.dewee.utill.toast
import com.pixplicity.easyprefs.library.Prefs
import id.zelory.compressor.Compressor
import id.zelory.compressor.constraint.quality
import id.zelory.compressor.constraint.size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

class SolarListActivity : AppCompatActivity() {
    private lateinit var binding: SolarListPageBinding
    private lateinit var recyclerView: RecyclerView
    private lateinit var addSoloar: FloatingActionButton
    private lateinit var adapter: SolarDataAdapter
    private lateinit var database: AppDatabase
    private lateinit var repository: Repository
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = SolarListPageBinding.inflate(layoutInflater)
        setContentView(binding.root)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.show(WindowInsetsCompat.Type.statusBars())
        insetsController.isAppearanceLightStatusBars = false // false = white icons

        // Fully transparent status bar to see content behind it
        window.statusBarColor = Color.TRANSPARENT
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = true


        // Adjust top UI element to avoid overlap with status bar
        ViewCompat.setOnApplyWindowInsetsListener(binding.mainLayout) { view, insets ->
            val top = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top
            view.setPadding(0, top, 0, 0)
            insets
        }
        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        database = AppDatabase(this)
        repository = Repository(api, database)
        recyclerView = findViewById(R.id.recyclerSolarData)
        addSoloar = findViewById(R.id.fabAddSolaor)
        recyclerView.layoutManager = LinearLayoutManager(this)

        val searchView: SearchView = findViewById(R.id.searchView)
        getVersion()
        adapter = SolarDataAdapter(this, repository, emptyList()) { data ->
            uploadDataToServer(data)
        }
        recyclerView.adapter = adapter
        binding.backB.setOnClickListener {
            finish()
        }

        addSoloar.setOnClickListener {
            val intent = Intent(this, AddSoloarActivityCompose::class.java)
            startActivity(intent)
        }
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                adapter.filter(query.orEmpty())
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                adapter.filter(newText.orEmpty())
                return true
            }
        })
    }

    private fun loadSolarDataFromDb() {
        lifecycleScope.launch(Dispatchers.IO) {
            val solarDataList = repository.getAllSolarData()
            withContext(Dispatchers.Main) {
                adapter.updateList(solarDataList)
            }
        }
    }

    private fun getVersion() {
        try {
            val pInfo = packageManager.getPackageInfo(packageName, 0)
            val versionString = pInfo.versionName
            binding.imageView5.text = "v$versionString"
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
        }
    }

    private fun saveTextLocally(textData: String, fileName: String) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // ✅ Scoped Storage - Save in Downloads Folder (Android 10+)
                val contentValues = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }

                val uri =
                    contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)

                uri?.let {
                    contentResolver.openOutputStream(it)?.use { outputStream ->
                        outputStream.write(textData.toByteArray())
                        outputStream.flush()
                    }
                    Log.d("TXT_SAVE", "TXT saved at: $it")
                } ?: Log.e("TXT_SAVE_ERROR", "Failed to create file")
            } else {
                // ✅ Older Android Versions (Below 10)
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
            Toast.makeText(this, "Data already uploaded!", Toast.LENGTH_SHORT)
                .show()
            return
        }
        lifecycleScope.launch {

            val updatedData = data.copy(
                isExported = 1,
                SolarShopEnterprisebase64 = fetchImageFromSDCard(
                    data.SolarShopEnterprisebase64.toString()
                )
            )

            val datas = Gson().toJson(updatedData)
            print("dfdsf" + datas)
            saveTextLocally(
                datas,
                "beneficiary_data_solar_${data.NameofOwner}_${data.PrimaryMobileNo}.json"
            )
            if (NetworkUtils.isNetworkAvailable(this@SolarListActivity)) {
                try {
                    println(
                        "UPLOAD getUploadData====${Gson().toJson(updatedData)}"
                    )
                    DialogUtilNew.displayProgress(
                        this@SolarListActivity,
                        "Please wait, Data is uploading..."
                    )
                    try {
                        Coroutines.main {

                            val response =
                                repository.uploadMethodReFifth(
                                    updatedData
                                )
                            if (response.data != null) {
                                val value = response.data.success
                                if (value) {
                                    GlobalScope.launch(Dispatchers.IO) {
                                        repository.updateIsExportedSolar(
                                            data.uuid,
                                            1
                                        )
                                    }
                                    DialogUtilNew.stopProgressDisplayNew(
                                        this@SolarListActivity,
                                        response.data.message
                                    )
                                    toast(response.data.message.toString())
                                   onResume()
                                } else {
                                    toast(response.data.message)
                                    DialogUtilNew.stopProgressDisplay()

                                }
                            } else {
                                toast(response.message!!)
                                DialogUtilNew.stopProgressDisplay()
                            }
                        }


                    } catch (e: ApiException) {
                        toast(
                            e.message!!
                        )
                        DialogUtilNew.stopProgressDisplay()
                    } catch (e: NoInternetException) {
                        toast(
                            e.message!!
                        )
                        DialogUtilNew.stopProgressDisplay()
                    } catch (e: Exception) {
                        toast(
                            "error in  calling upload data"
                        )
                        DialogUtilNew.stopProgressDisplay()
                    }

                } catch (e: ApiException) {
                    DialogUtilNew.stopProgressDisplay()
                    toast(e.message!!)
                } catch (e: NoInternetException) {
                    DialogUtilNew.stopProgressDisplay()
                    toast(e.message!!)
                } catch (e: Exception) {
                    DialogUtilNew.stopProgressDisplay()
                    toast("Server error try again. Once again")
                }
            } else {
                runOnUiThread {
                    Toast.makeText(
                        this@SolarListActivity,
                        "You don't have internet connection,data saved locally.Please upload later from list.",
                        Toast.LENGTH_SHORT
                    ).show()

                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadSolarDataFromDb()
    }

    private suspend fun fetchImageFromSDCard(imageName: String): String {
        var WorkPhotoBase64 = ""
//        GlobalScope.launch {
        var imgFile: File? = null
        val imagesDir: File? = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        imgFile = File("$imagesDir/$imageName")

        val compressedImageFile = Compressor.compress(this, imgFile) {
            quality(30)
            size(524_288) // Max 512 KB
        }
        if (compressedImageFile.exists()) {
            val bitmapm: Bitmap = BitmapFactory.decodeFile(compressedImageFile.absolutePath)
            val outputStream = ByteArrayOutputStream()
            bitmapm.compress(Bitmap.CompressFormat.JPEG, 30, outputStream)
            WorkPhotoBase64 = Base64.encodeToString(outputStream.toByteArray(), Base64.DEFAULT)

        }
//        }
        return WorkPhotoBase64
    }


}