package com.pci.dewee.ui.clf

import android.app.DatePickerDialog
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.location.Geocoder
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
import com.google.gson.Gson
import com.pci.dewee.databinding.ActivityClfFormBinding
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.utill.ApiException
import com.pci.dewee.utill.Coroutines
import com.pci.dewee.utill.DialogUtilNew
import com.pci.dewee.utill.GPSTracker
import com.pci.dewee.utill.NetworkUtils
import com.pci.dewee.utill.NoInternetException
import com.pci.dewee.utill.toast
import com.pixplicity.easyprefs.library.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class CLFMeetingActivity : AppCompatActivity() {
    private lateinit var repository: Repository
    private lateinit var appDatabase: AppDatabase
    private lateinit var binding: ActivityClfFormBinding // Replace with actual binding class
    var uuid = ""
    private var stringLatitude = ""
    private var stringLongituide = ""
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityClfFormBinding.inflate(layoutInflater) // Replace with actual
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
        val gpsTracker = GPSTracker(this)
        if (gpsTracker.isGPSTrackingEnabled) {
            val latitude = gpsTracker.latitude
            val longitude = gpsTracker.longitude

            if (longitude != 0.0) {  // Ensure valid GPS coordinates
                val formatter = DecimalFormat("##.#######")
                stringLatitude = formatter.format(latitude).toString()
                stringLongituide = formatter.format(longitude).toString()
                lifecycleScope.launch {
                    val addressString = getFormattedAddress(
                        this@CLFMeetingActivity, stringLatitude.toDouble(),
                        stringLongituide.toDouble()
                    )
                    binding.tvLocation.text = addressString
                }
            } else {
                gpsTracker.enableLoc() // Prompt user to enable location if GPS data is invalid
            }
        } else {
            gpsTracker.enableLoc() // Prompt user to enable location if GPS is off
        }
        uuid = UUID.randomUUID().toString()
        bindStateSpinner()
        bindDistrictSpinner()
        setupListeners()
        setupDatePickers()
        getVersion()
        binding.saveButton.setOnClickListener {
            if (validateInputs()) {
                val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
                val currentDateTime = dateFormat.format(Date())
                val clfInfo = CLFInfo(
                    StateId = selectedStateId,
                    CLF_Id = 0,
                    DistrictId = selectedDistrictId,
                    BlockId = selectedBlockId,
                    NameofCLF = binding.etCLFName.text.toString(),
                    CLFAddress = binding.etCLFAddress.text.toString(),
                    FirstMeetingDate = binding.etFirstMeetingDate.text.toString(),
                    SecondMeetingDate = binding.etSecondMeetingDate.text.toString(),
                    NameofBMM = binding.etBMMName.text.toString(),
                    BMMContactNo = binding.etBMMContact.text.toString(),
                    Latitude = stringLatitude,
                    Longitude = stringLongituide,
                    Location = binding.tvLocation.text.toString(),
                    SynDate = currentDateTime,
                    Version = getVersionReturn(),
                    NameofBookkeeper = binding.etBookkeeperName.text.toString(),
                    BookKeeperContactNo = binding.etBookkeeperContact.text.toString(),
                    uuid = uuid,
                    IsCLF = 1,
                    CreatedBy = Prefs.getString("userId"),
                    isExported = 0
                )
                GlobalScope.launch(Dispatchers.IO) {
                    repository.saveCLFInfo(clfInfo)
                    runOnUiThread {
                        Toast.makeText(
                            this@CLFMeetingActivity,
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
                val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
                val currentDateTime = dateFormat.format(Date())
                val clfInfo = CLFInfo(
                    StateId = selectedStateId,
                    CLF_Id = 0,
                    DistrictId = selectedDistrictId,
                    BlockId = selectedBlockId,
                    NameofCLF = binding.etCLFName.text.toString(),
                    CLFAddress = binding.etCLFAddress.text.toString(),
                    FirstMeetingDate = binding.etFirstMeetingDate.text.toString(),
                    SecondMeetingDate = binding.etSecondMeetingDate.text.toString(),
                    NameofBMM = binding.etBMMName.text.toString(),
                    BMMContactNo = binding.etBMMContact.text.toString(),
                    Latitude = stringLatitude,
                    Longitude = stringLongituide,
                    Location = binding.tvLocation.text.toString(),
                    SynDate = currentDateTime,
                    Version = getVersionReturn(),
                    NameofBookkeeper = binding.etBookkeeperName.text.toString(),
                    BookKeeperContactNo = binding.etBookkeeperContact.text.toString(),
                    uuid = uuid,
                    IsCLF = 1,
                    CreatedBy = Prefs.getString("userId"),
                    isExported = 0
                )
                GlobalScope.launch(Dispatchers.IO) {
                    repository.saveCLFInfo(clfInfo)
                    lifecycleScope.launch {

                        val updatedData = clfInfo.copy(isExported = 1)

                        val datas = Gson().toJson(updatedData)
                        print("dfdsffg" + datas)
                        saveTextLocally(datas, "beneficiary_data_clf.json")
                        if (NetworkUtils.isNetworkAvailable(this@CLFMeetingActivity)) {
                            try {
                                println(
                                    "UPLOAD getUploadData====${Gson().toJson(updatedData)}"
                                )
                                DialogUtilNew.displayProgress(
                                    this@CLFMeetingActivity,
                                    "Please wait, Data is uploading..."
                                )
                                try {
                                    Coroutines.main {

                                        val response =
                                            repository.uploadCLFData(
                                                updatedData
                                            )
                                        if (response.data != null) {
                                            val value = response.data.success
                                            if (value) {
                                                GlobalScope.launch(Dispatchers.IO) {
                                                    repository.updateIsExportedCLF(
                                                        clfInfo.uuid,
                                                        1, 0
                                                    )
                                                }
                                                DialogUtilNew.stopProgressDisplayNew(
                                                    this@CLFMeetingActivity,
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
                                    this@CLFMeetingActivity,
                                    "You don't have internet connection,data saved locally.Please upload later from list.",
                                    Toast.LENGTH_SHORT
                                ).show()

                            }
                        }
                    }
                }


            }
        }

//        loadCLFInfo()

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

    var clfData: CLFInfo? = null
    private fun loadCLFInfo() {
        lifecycleScope.launch(Dispatchers.IO) {
            val data = repository.getCLF()
            clfData = data
            if (data != null) {
                uuid = data.uuid
            } else {
                uuid = UUID.randomUUID().toString()
            }
            withContext(Dispatchers.Main) {
                data?.let {
                    // Set spinner selections

                    binding.etCLFName.setText(it.NameofCLF)
                    binding.etCLFAddress.setText(it.CLFAddress)
                    binding.etFirstMeetingDate.setText(it.FirstMeetingDate)
                    binding.etSecondMeetingDate.setText(it.SecondMeetingDate)
                    binding.etBMMName.setText(it.NameofBMM)
                    binding.etBMMContact.setText(it.BMMContactNo)
                    binding.etBookkeeperName.setText(it.NameofBookkeeper)
                    binding.etBookkeeperContact.setText(it.BookKeeperContactNo)
                    binding.tvLocation.text = it.Location

                    // Hide buttons if exported
                    if (it.isExported == 1) {
                        binding.saveButton.visibility = View.GONE
                        binding.saveandsyncButton.visibility = View.GONE
                    } else {
                        binding.saveButton.visibility = View.VISIBLE
                        binding.saveandsyncButton.visibility = View.VISIBLE
                    }
                }
            }
        }
    }


    private suspend fun getFormattedAddress(
        context: Context,
        latitude: Double,
        longitude: Double
    ): String {
        return withContext(Dispatchers.IO) {
            try {
                val geocoder = Geocoder(context, Locale.getDefault())
                val addresses = geocoder.getFromLocation(latitude, longitude, 1)

                if (!addresses.isNullOrEmpty()) {
                    val address = addresses[0]
                    val fullAddress = listOfNotNull(
                        address.thoroughfare,
                        address.subLocality,
                        address.locality,
                        address.subAdminArea,
                        address.adminArea,
                        address.postalCode,
                        address.countryName
                    ).filter { it.isNotBlank() }
                        .joinToString(", ")

                    "Lat: $latitude, Lng: $longitude\nAddress: $fullAddress"
                } else {
                    "Lat: $latitude, Lng: $longitude\nAddress: Not Found"
                }
            } catch (e: IOException) {
                e.printStackTrace()
                "Lat: $latitude, Lng: $longitude\nAddress: Not Found"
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
                    districtList.indexOfFirst { it.DistrictId_pk == clfData!!.DistrictId }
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
            binding!!.etBlock.adapter = adapter

            binding!!.etBlock.onItemSelectedListener =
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
                        }
                    }

                    override fun onNothingSelected(parent: AdapterView<*>) {}
                }
            if (clfData != null) {
                val position =
                    blockList.indexOfFirst { it.BlockId_pk == clfData!!.BlockId }
                binding.etBlock.setSelection(position + 1)
            }
        }
    }

    private fun setupListeners() {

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
            if (tvLocation.text.toString().isBlank()) {
                showToast("Please select location or turn on gps to capture location")
                return false
            } else {
                tvLocation.error = null
            }
            if (etDistrict.selectedItemPosition == 0) {
                showToast("Please select a District")
                return false
            }

            if (etBlock.selectedItemPosition == 0) {
                showToast("Please select a Block")
                return false
            }

            if (etCLFName.text.isNullOrBlank()) {
                showToast("Please enter clf name")
                return false
            } else {
                layoutCLFName.error = null
            }

            if (etCLFAddress.text.isNullOrBlank()) {
                showToast("Please enter clf address")
                return false
            } else {
                layoutCLFAddress.error = null
            }

            if (etFirstMeetingDate.text.isNullOrBlank()) {
                showToast("Please enter first meeting date")
                return false
            } else {
                layoutCLFAddress.error = null
            }

            if (etSecondMeetingDate.text.isNullOrBlank()) {
                showToast("Please enter second meeting date")
                return false
            } else {
                layoutCLFAddress.error = null
            }

            if (etBMMName.text.isNullOrBlank()) {
                showToast("Please enter BMM name")
                return false
            } else {
                layoutBMMName.error = null
            }

            if (!etBMMContact.text.toString().matches(Regex("^\\d{10}$"))) {
                showToast("Please enter BMM valid contact no.")
                return false
            } else {
                layoutBMMContact.error = null
            }

            if (etBookkeeperName.text.isNullOrBlank()) {
                showToast("Please enter Book Keeper name")
                return false
            } else {
                layoutBookkeeperName.error = null
            }

            if (!etBookkeeperContact.text.toString().matches(Regex("^\\d{10}$"))) {
                showToast("Please enter Book keeper valid contact no.")
                return false
            } else {
                layoutBookkeeperContact.error = null
            }

        }

        return true
    }

    private fun showToast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    private val dateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private fun setupDatePickers() {
        binding.etFirstMeetingDate.setOnClickListener {
            showDatePickerFirst { selectedDate ->
                binding.etFirstMeetingDate.setText(dateFormatter.format(selectedDate))
                // Clear second meeting date when first is changed
                binding.etSecondMeetingDate.text = null
            }
        }

//        binding.etSecondMeetingDate.setOnClickListener {
//            val firstDateStr = binding.etFirstMeetingDate.text.toString()
//            if (firstDateStr.isBlank()) {
//                showToast("Please select First Meeting Date first")
//                return@setOnClickListener
//            }
//
//            val minDate = try {
//                dateFormatter.parse(firstDateStr)
//            } catch (e: Exception) {
//                null
//            }
//
//            showDatePicker(minDate) { selectedDate ->
//                binding.etSecondMeetingDate.setText(dateFormatter.format(selectedDate))
//            }
//        }

        binding.etSecondMeetingDate.setOnClickListener {
            val firstDateStr = binding.etFirstMeetingDate.text.toString()
            if (firstDateStr.isBlank()) {
                showToast("Please select First Meeting Date first")
                return@setOnClickListener
            }

            val firstMeetingDate = try {
                dateFormatter.parse(firstDateStr)
            } catch (e: Exception) {
                showToast("Invalid First Meeting Date")
                return@setOnClickListener
            }

            // Add 10 days to firstMeetingDate
            val cal = Calendar.getInstance().apply {
                time = firstMeetingDate
                add(Calendar.DAY_OF_MONTH, 10)
            }

            val minSecondMeetingDate = cal.time

            showDatePicker(minDate = minSecondMeetingDate) { selectedDate ->
                binding.etSecondMeetingDate.setText(dateFormatter.format(selectedDate))
            }
        }

    }

    private fun showDatePicker(minDate: Date? = null, onDateSelected: (Date) -> Unit) {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val datePicker = DatePickerDialog(this, { _, y, m, d ->
            val selectedCalendar = Calendar.getInstance()
            selectedCalendar.set(y, m, d)
            onDateSelected(selectedCalendar.time)
        }, year, month, day)

        // Set minimum date if provided
        minDate?.let {
            datePicker.datePicker.minDate = it.time
        }

        datePicker.show()
    }

    private fun showDatePickerFirst(onDateSelected: (Date) -> Unit) {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val datePicker = DatePickerDialog(this, { _, y, m, d ->
            if (d in 1..15) {
                val selectedCalendar = Calendar.getInstance()
                selectedCalendar.set(y, m, d)
                onDateSelected(selectedCalendar.time)
            } else {
                Toast.makeText(
                    this,
                    "Please select a date between 1st and 15th",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }, year, month, day)


        // Set minimum date if provided

        datePicker.show()
    }


}