package com.pci.dewee.ui.gp

import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.gson.Gson
import com.pci.dewee.R
import com.pci.dewee.databinding.ActivityGpFormBinding
import com.pci.dewee.ui.clf.CLFInfo
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.login.LoginRequestModel
import com.pci.dewee.utill.ApiException
import com.pci.dewee.utill.Coroutines
import com.pci.dewee.utill.DialogUtilNew
import com.pci.dewee.utill.NetworkUtils
import com.pci.dewee.utill.NoInternetException
import com.pci.dewee.utill.toast
import com.pixplicity.easyprefs.library.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class GPAddActivity : AppCompatActivity() {
    private lateinit var repository: Repository
    private lateinit var appDatabase: AppDatabase
    private lateinit var binding: ActivityGpFormBinding // Replace with actual binding class
    var uuid = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGpFormBinding.inflate(layoutInflater) // Replace with actual
        setContentView(binding.root)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.show(WindowInsetsCompat.Type.statusBars())
        insetsController.isAppearanceLightStatusBars = false // false = white icons

        // Fully transparent status bar to see content behind it
        window.statusBarColor = Color.TRANSPARENT
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars =
            true


        // Adjust top UI element to avoid overlap with status bar
        ViewCompat.setOnApplyWindowInsetsListener(binding.mainLayout) { view, insets ->
            val top = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top
            view.setPadding(0, top, 0, 0)
            insets
        }
        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        appDatabase = AppDatabase(this)
        repository = Repository(api, appDatabase)
        binding.backB.setOnClickListener {
            finish()
        }
//        uuid = UUID.randomUUID().toString()
        bindStateSpinner()
        bindDistrictSpinner()
        getVersion()
        binding.saveButton.setOnClickListener {
            if (validateInputs()) {
                val addGpRoomTable = AddGpRoomTable(
                    StateId = selectedStateId,
                    BlockId_fk = selectedBlockId,
                    CreatedBy = Prefs.getString("userId"),
                    DistrictId_fk = selectedDistrictId,
                    GPName = binding.etGPName.text.toString(),
                    Version = getVersionReturn(),
                    isExported = 0,
                    uuid = uuid
                )
                GlobalScope.launch(Dispatchers.IO) {
                    repository.saveGPInfo(addGpRoomTable)
                    runOnUiThread {
                        Toast.makeText(
                            this@GPAddActivity,
                            "Data Saved Successfully! 🎯",
                            Toast.LENGTH_SHORT
                        ).show()
                        finish()
                    }
                }
            }
        }
        binding.saveandsyncButton.setOnClickListener {
            if (validateInputs()) {
                val addGpRoomTable = AddGpRoomTable(
                    StateId = selectedStateId,
                    BlockId_fk = selectedBlockId,
                    CreatedBy = Prefs.getString("userId"),
                    DistrictId_fk = selectedDistrictId,
                    GPName = binding.etGPName.text.toString(),
                    Version = getVersionReturn(),
                    isExported = 0,
                    uuid = uuid
                )
                GlobalScope.launch(Dispatchers.IO) {
                    repository.saveGPInfo(addGpRoomTable)
                    lifecycleScope.launch {

                        val updatedData = addGpRoomTable.copy(isExported = 1)

                        val datas = Gson().toJson(updatedData)
                        print("dfdsffg$datas")
                        saveTextLocally(datas, "beneficiary_data_GP.json")
                        if (NetworkUtils.isNetworkAvailable(this@GPAddActivity)) {
                            try {
                                println(
                                    "UPLOAD getUploadData====${Gson().toJson(updatedData)}"
                                )
                                DialogUtilNew.displayProgress(
                                    this@GPAddActivity,
                                    "Please wait, Data is uploading..."
                                )
                                try {
                                    Coroutines.main {

                                        val response =
                                            repository.uploadGPData(
                                                updatedData
                                            )
                                        if (response.data != null) {
                                            val value = response.data.success
                                            if (value) {
                                                GlobalScope.launch(Dispatchers.IO) {
                                                    repository.updateIsExportedGP(
                                                        addGpRoomTable.uuid,
                                                        1
                                                    )
                                                }

                                                val loginRequestModel = LoginRequestModel(
                                                    Prefs.getString("password"),
                                                    true, Prefs.getString("username")
                                                )
                                                val authResponse =
                                                    repository.userLoginNewPhase3(
                                                        loginRequestModel
                                                    )
                                                if (authResponse != null) {

                                                    repository.saveDistrict(authResponse.District!!)
                                                    repository.saveBlock(authResponse.Block!!)
                                                    repository.saveGP(authResponse.GP!!)
                                                    repository.saveTypeOfEnterprise(authResponse.TYPEEnterprise!!)
                                                    repository.saveLoanSourceCredtProfile(
                                                        authResponse.LoanSource!!
                                                    )
                                                }
                                                DialogUtilNew.stopProgressDisplayNew(
                                                    this@GPAddActivity,
                                                    ""
                                                )
                                                toast(response.data.message.toString())
                                                finish()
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
                                    this@GPAddActivity,
                                    "You don't have internet connection,data saved locally.Please upload later from list.",
                                    Toast.LENGTH_SHORT
                                ).show()

                            }
                        }
                    }
                }
            }
        }
        loadGPInfo()

    }
    var selectedStateId = 0
    private fun bindStateSpinner() {
        Coroutines.main {
            val stateList = repository.getAllStates()
            val stateNames = stateList.map { it.StateName }

            val adapter =
                ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, stateNames)
            binding!!.etState.adapter = adapter

            binding!!.etState.onItemSelectedListener =
                object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(
                        parent: AdapterView<*>,
                        view: View?,
                        position: Int,
                        id: Long
                    ) {
                        val selectedState = stateList[position]
                        selectedStateId = selectedState.StateId_pk
                        println("Selected State ID: $selectedStateId")

                    }

                    override fun onNothingSelected(parent: AdapterView<*>) {}
                }

        }
    }
    var clfData: AddGpRoomTable? = null
    private fun loadGPInfo() {
        lifecycleScope.launch(Dispatchers.IO) {
            val data = repository.getGPData()
            clfData = data
            if (data != null) {
                uuid = data.uuid
            } else {
                uuid = UUID.randomUUID().toString()
            }
            withContext(Dispatchers.Main) {
                data?.let {
                    // Set spinner selections
                    binding.etGPName.setText(it.GPName)


                }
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

    private fun getVersionReturn(): String {
        return try {
            val pInfo = packageManager.getPackageInfo(packageName, 0)
            pInfo.versionName
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
            "Unknown Version"
        }.toString()
    }

    private fun bindDistrictSpinner() {
        Coroutines.main {
            val districtList = repository.getDistrictsByState()
            val districtNames = listOf("Select District") + districtList.map { it.DistrictName }

            val adapter =
                ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, districtNames)
            binding.etDistrict.adapter = adapter

            binding.etDistrict.onItemSelectedListener =
                object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(
                        parent: AdapterView<*>,
                        view: View?,
                        position: Int,
                        id: Long
                    ) {
                        if (position > 0) {
                            val selectedDistrict = districtList[position - 1]
                            selectedDistrictId = selectedDistrict.DistrictId_pk
                            bindBlockSpinner(selectedDistrict.DistrictId_pk)
                        }
                    }

                    override fun onNothingSelected(parent: AdapterView<*>) {}
                }
            if (clfData != null) {
                val position =
                    districtList.indexOfFirst { it.DistrictId_pk == clfData!!.DistrictId_fk }
                binding.etDistrict.setSelection(position + 1)
            }

        }
    }

    var selectedDistrictId = 0
    var selectedBlockId = 0
    private fun bindBlockSpinner(districtId: Int) {
        Coroutines.main {
            val blockList = repository.getBlocksByDistrict(districtId)
            val blockNames = listOf("Select Block") + blockList.map { it.BlockName }

            val adapter =
                ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, blockNames)
            binding.etBlock.adapter = adapter

            binding.etBlock.onItemSelectedListener =
                object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(
                        parent: AdapterView<*>,
                        view: View?,
                        position: Int,
                        id: Long
                    ) {
                        if (position > 0) {
                            val selectedBlock = blockList[position - 1]
                            selectedBlockId = selectedBlock.BlockId_pk
                            println("Selected Block ID: $selectedBlockId")
                            loadPanchyatList()
                        }
                    }


                    override fun onNothingSelected(parent: AdapterView<*>) {}
                }
            if (clfData != null) {
                val position =
                    blockList.indexOfFirst { it.BlockId_pk == clfData!!.BlockId_fk }
                binding.etBlock.setSelection(position + 1)
            }
        }
    }

    private fun loadPanchyatList() {
        Coroutines.main {
            val gpList = repository.getGPsByBlock(selectedBlockId)
            val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
            recyclerView.layoutManager = LinearLayoutManager(this)
            recyclerView.adapter = PanchayatAdapter(gpList)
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

    private fun validateInputs(): Boolean {
        with(binding) {

            if (etDistrict.selectedItemPosition == 0) {
                showToast("Please select a District")
                return false
            }

            if (etBlock.selectedItemPosition == 0) {
                showToast("Please select a Block")
                return false
            }

            if (etGPName.text.isNullOrBlank()) {
                showToast("Please enter clf name")
                return false
            } else {
                layoutCLFName.error = null
            }


        }

        return true
    }

    private fun showToast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }


}