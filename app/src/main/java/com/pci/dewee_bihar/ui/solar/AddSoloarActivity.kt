package com.pci.dewee_bihar.ui.solar

import android.annotation.SuppressLint
import android.app.Activity
import android.app.Dialog
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.drawable.ColorDrawable
import android.location.Geocoder
import android.media.ExifInterface
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.gson.Gson
import com.pci.dewee_bihar.R
import com.pci.dewee_bihar.databinding.ActivityFormSolarBinding
import com.pci.dewee_bihar.ui.data.db.AppDatabase
import com.pci.dewee_bihar.ui.data.network.MyApi
import com.pci.dewee_bihar.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee_bihar.ui.data.repositry.Repository
import com.pci.dewee_bihar.utill.ApiException
import com.pci.dewee_bihar.utill.Coroutines
import com.pci.dewee_bihar.utill.DialogUtilNew
import com.pci.dewee_bihar.utill.GPSTracker
import com.pci.dewee_bihar.utill.NetworkUtils
import com.pci.dewee_bihar.utill.NoInternetException
import com.pci.dewee_bihar.utill.toast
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
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import androidx.core.view.isVisible

class AddSoloarActivity : AppCompatActivity() {
    private lateinit var repository: Repository
    private lateinit var appDatabase: AppDatabase
    var uuid = ""
    private var stringLatitude = ""
    private var stringLongituide = ""
    private lateinit var binding: ActivityFormSolarBinding
    private var selectedSolarServiceId: Int? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide() // hide the title bar
        binding = ActivityFormSolarBinding.inflate(layoutInflater)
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
        bindStateSpinner()
        bindDistrictSpinner()
//        setupSpinners()
        getVersion()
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
                        this@AddSoloarActivity, stringLatitude.toDouble(),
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
        binding.imvGeoTagDisplay.setOnClickListener {
            takePicture1(1)
        }

        binding.saveButton.setOnClickListener {
            if (validateFields()) {
                val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
                val currentDateTime = dateFormat.format(Date())
                val solarData = AddSolarDataSaveRoom(
                    StateId = selectedStateId,
                    BlockId = selectedBlockId,
                    CreatedBy = Prefs.getString("userId"),
                    DistrictId = selectedDistrictId,
                    Iflinked = if (binding.rgLinked.checkedRadioButtonId == R.id.rbYes) "Yes" else "No",
                    IsMobile = true,
                    Latitude = stringLatitude.toDouble(),
                    Location = binding.tvLocation.text.toString(),
                    Longitude = stringLongituide.toDouble(),
                    NameofEnterprise = binding.etEnterpriseName.text.toString(),
                    NameofOwner = binding.etOwnerName.text.toString(),

                    // Existing
                    Other_TypeofEnterprise = "",
                    TypeofEnterprise = 0,

                    // New
                    TypeOfSolarServices = selectedSolarServiceId,
                    OtherTypeOfSolarServices =
                        if (binding.layoutOtherSolarService.visibility == View.VISIBLE)
                            binding.etOtherSolarService.text.toString().trim()
                        else
                            "",

                    PrimaryMobileNo = binding.etMobileNumber.text.toString(),
                    SiteAddress = binding.etVillage.text.toString(),
                    SolarShopEnterprisebase64 = adarImageName,
                    SynDate = currentDateTime,
                    Version = getVersionReturn(),
                    isExported = 0,
                    uuid = uuid
                )
                GlobalScope.launch(Dispatchers.IO) {
                    repository.insertSolarData(solarData)
                    runOnUiThread {
                        Toast.makeText(
                            this@AddSoloarActivity,
                            "Data Saved Successfully! 🎯",
                            Toast.LENGTH_SHORT
                        ).show()
                        finish()
                    }
                }


            }
        }
        binding.saveandsyncButton.setOnClickListener {
            if (validateFields()) {
                val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
                val currentDateTime = dateFormat.format(Date())
                val solarData = AddSolarDataSaveRoom(
                    StateId = selectedStateId,
                    BlockId = selectedBlockId,
                    CreatedBy = Prefs.getString("userId"),
                    DistrictId = selectedDistrictId,
                    Iflinked = if (binding.rgLinked.checkedRadioButtonId == R.id.rbYes) "Yes" else "No",
                    IsMobile = true,
                    Latitude = stringLatitude.toDouble(),
                    Location = binding.tvLocation.text.toString(),
                    Longitude = stringLongituide.toDouble(),
                    NameofEnterprise = binding.etEnterpriseName.text.toString(),
                    NameofOwner = binding.etOwnerName.text.toString(),

                    // Existing
                    Other_TypeofEnterprise = currentDateTime,
                    TypeofEnterprise = 0,

                    // New
                    TypeOfSolarServices = selectedSolarServiceId,
                    OtherTypeOfSolarServices =
                        if (binding.layoutOtherSolarService.visibility == View.VISIBLE)
                            binding.etOtherSolarService.text.toString().trim()
                        else
                            "",

                    PrimaryMobileNo = binding.etMobileNumber.text.toString(),
                    SiteAddress = binding.etVillage.text.toString(),
                    SolarShopEnterprisebase64 = adarImageName,
                    SynDate = "",
                    Version = getVersionReturn(),
                    isExported = 0,
                    uuid = uuid
                )
                GlobalScope.launch(Dispatchers.IO) {
                    repository.insertSolarData(solarData)
                    lifecycleScope.launch {

                        val updatedData = solarData.copy(
                            isExported = 1,
                            SolarShopEnterprisebase64 = fetchImageFromSDCard(
                                solarData.SolarShopEnterprisebase64.toString()
                            )
                        )

                        val datas = Gson().toJson(updatedData)
                        print("dfdsf" + datas)
                        saveTextLocally(
                            datas,
                            "beneficiary_data_solar${solarData.NameofOwner}_${solarData.PrimaryMobileNo}.json"
                        )
                        if (NetworkUtils.isNetworkAvailable(this@AddSoloarActivity)) {
                            try {
                                println(
                                    "UPLOAD getUploadData====${Gson().toJson(updatedData)}"
                                )
                                DialogUtilNew.displayProgress(
                                    this@AddSoloarActivity,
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
                                                        solarData.uuid,
                                                        1
                                                    )
                                                }
                                                DialogUtilNew.stopProgressDisplayNew(
                                                    this@AddSoloarActivity,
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
                                    this@AddSoloarActivity,
                                    "You don't have internet connection,data saved locally.Please upload later from list.",
                                    Toast.LENGTH_SHORT
                                ).show()

                            }
                        }
                    }
                }


            }
        }
        Coroutines.main {
            val languageLabel = repository.getUser()
            when (languageLabel?.StateId) {
                1 -> {
                    binding.linkedojastext.text = "Linked to OJAS/SHG? / क्या ओजस/एसएचजी से जुड़े हैं? *"
                }
                14 -> {
                    binding.linkedojastext.text = "Linked to J-Wire/SHG? / क्या जे-वायर/एसएचजी से जुड़े हैं? *"
                }
                else -> {
                    binding.linkedojastext.text = "Linked to SHG? / क्या एसएचजी से जुड़े हैं? *"
                }
            }
        }
        lifecycleScope.launch {

            val solarServiceList = repository.getAllSolarService()

            val serviceNames = solarServiceList.map { it.TypeofSolarServicesName }   // serviceName apne field ka naam use karein

            val adapter = ArrayAdapter(
                this@AddSoloarActivity,
                android.R.layout.simple_spinner_item,
                serviceNames
            )

            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            binding.spinnerSolarServices.adapter = adapter

            binding.spinnerSolarServices.onItemSelectedListener =
                object : AdapterView.OnItemSelectedListener {

                    override fun onItemSelected(
                        parent: AdapterView<*>?,
                        view: View?,
                        position: Int,
                        id: Long
                    ) {

                        val item = solarServiceList[position]
                        selectedSolarServiceId = item.TypeofSolarSId

                        if (item.TypeofSolarServicesName.equals("Others Specify", true) ||
                            item.TypeofSolarServicesName.equals("Other", true)) {

                            binding.layoutOtherSolarService.visibility = View.VISIBLE

                        } else {

                            binding.layoutOtherSolarService.visibility = View.GONE
                            binding.etOtherSolarService.setText("")
                        }
                    }

                    override fun onNothingSelected(parent: AdapterView<*>?) {}
                }
        }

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

    private fun takePicture1(imageNumber: Int) {
        val file = createFile()

        if (file == null || file.absolutePath.isNullOrEmpty()) {
            Log.e("Camera", "File creation failed.")
            Toast.makeText(this, "Unable to create file for image.", Toast.LENGTH_SHORT).show()
            return
        }

        fileNameOld = file.name
        fileName = file.name

        Log.d("Camera", "File path: ${file.absolutePath}")

        val uri = FileProvider.getUriForFile(
            this,
            "${applicationContext.packageName}.fileprovider",
            file
        )

        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
            putExtra(MediaStore.EXTRA_OUTPUT, uri)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        // Grant URI permissions to all camera apps
        val resInfoList =
            packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        for (resolveInfo in resInfoList) {
            val packageName = resolveInfo.activityInfo.packageName
            grantUriPermission(
                packageName,
                uri,
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }

        when (imageNumber) {
            CAMERA_REQUEST_CODE1 -> startActivityForResult(intent, CAMERA_REQUEST_CODE1)
        }
    }


    var fileName: String = ""
    var fileNameOld: String = ""
    private var mCurrentPhotoPath: String? = null


    private fun createFile(): File? {
        val isExternalStorageAvailable =
            Environment.getExternalStorageState() == Environment.MEDIA_MOUNTED

        if (!isExternalStorageAvailable) {
            Log.e("Vsvsv", "External storage not available.")
            return null
        }

        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val fileName = "IMG_FE_${timeStamp}.JPG"
        val storageDir: File? = getExternalFilesDir(Environment.DIRECTORY_PICTURES)

        if (storageDir == null) {
            Log.e("fgga", "Storage directory is null.")
            return null
        }

        if (!storageDir.exists()) {
            storageDir.mkdirs()
        }

        return File(storageDir, fileName).apply {
            mCurrentPhotoPath = absolutePath
        }
    }

    private val CAMERA_REQUEST_CODE1 = 1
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

    var selectedTypeOfEnterPriseId = 0
    var selectedDistrictId = 0
    var selectedBlockId = 0
    /*private fun setupSpinners() {
        Coroutines.main {
            val stateList = repository.getAllTypeOfEnterPrise()
            val districtNames =
                listOf("Select Type Of Enterprise") + stateList.map { it.BusinessTypeInEng }
            val adapter =
                ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, districtNames)
            binding.spinnerEnterpriseType.adapter = adapter

            binding.spinnerEnterpriseType.onItemSelectedListener =
                object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(
                        parent: AdapterView<*>,
                        view: View?,
                        position: Int,
                        id: Long
                    ) {
                        val selectedState = stateList[position]
                        selectedTypeOfEnterPriseId = selectedState.BusinessType_Id
                    }

                    override fun onNothingSelected(parent: AdapterView<*>) {}
                }
        }
    }*/

    private fun bindDistrictSpinner() {
        Coroutines.main {
            val districtList = repository.getDistrictsByState()
            val districtNames = listOf("Select District") + districtList.map { it.DistrictName }

            val adapter =
                ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, districtNames)
            binding!!.etDistrict.adapter = adapter

            binding!!.etDistrict.onItemSelectedListener =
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
        }
    }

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
        }
    }

    private fun validateFields(): Boolean {
        var isValid = true
        if (binding.tvLocation.text.toString().isBlank()) {
            Toast.makeText(
                this,
                "Please select location or turn on gps to capture location",
                Toast.LENGTH_SHORT
            ).show()
            return false
        } else {
            binding.tvLocation.error = null
        }
        if (binding.etEnterpriseName.text.isNullOrEmpty()) {
            binding.etEnterpriseName.error = "Please enter Enterprise Name"
            isValid = false
        }

        if (binding.etOwnerName.text.isNullOrEmpty()) {
            binding.etOwnerName.error = "Please enter Owner Name"
            isValid = false
        }

        if (binding.etVillage.text.isNullOrEmpty()) {
            binding.etVillage.error = "Please enter Site Address Line 1"
            isValid = false
        }

        if (binding.etDistrict.selectedItemPosition == 0) {
            Toast.makeText(this, "Please select District", Toast.LENGTH_SHORT).show()
            isValid = false
        }

        if (binding.etBlock.selectedItemPosition == 0) {
            Toast.makeText(this, "Please select Block", Toast.LENGTH_SHORT).show()
            isValid = false
        }

        // Solar Service Spinner Validation
        if (binding.spinnerSolarServices.selectedItemPosition == 0) {
            Toast.makeText(this, "Please select Type of Solar Services", Toast.LENGTH_SHORT).show()
            isValid = false
        }

// Other Solar Service Validation
         if (binding.layoutOtherSolarService.isVisible &&
            binding.etOtherSolarService.text.toString().trim().isEmpty()) {

            binding.etOtherSolarService.error = "Please enter Other Type of Solar Service"
            binding.etOtherSolarService.requestFocus()
            isValid = false
        }

        val mobile = binding.etMobileNumber.text.toString()
        if (mobile.isEmpty() || mobile.length != 10) {
            binding.etMobileNumber.error = "Enter valid 10-digit Mobile Number"
            isValid = false
        }

        if (binding.rgLinked.checkedRadioButtonId == -1) {
            Toast.makeText(this, "Please select if linked to OJAS/SHG", Toast.LENGTH_SHORT).show()
            isValid = false
        }

        if (adarImageName == "") {
            Toast.makeText(this, "Please attach a photo", Toast.LENGTH_SHORT).show()
            isValid = false
        }


        return isValid
    }

    var adarImageName = ""
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == CAMERA_REQUEST_CODE1 && resultCode == Activity.RESULT_OK) {
            val bitmap: Bitmap = BitmapFactory.decodeFile(mCurrentPhotoPath)
            val rotatedBitmap = getRotateImage(mCurrentPhotoPath, bitmap)

            rotatedBitmap?.let {
                binding?.imvGeoTagDisplay?.setImageBitmap(it)
                adarImageName = fileName
                dialogPreviewImage(it, CAMERA_REQUEST_CODE1)
            } ?: run {
                Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show()
            }
        }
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

    @Throws(IOException::class)
    fun getRotateImage(photoPath: String?, bitmap: Bitmap): Bitmap? {
        val ei = ExifInterface(photoPath!!)
        val orientation = ei.getAttributeInt(
            ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_UNDEFINED
        )
        var rotatedBitmap: Bitmap? = null
        rotatedBitmap = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> rotateImage(bitmap, 90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> rotateImage(bitmap, 180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> rotateImage(bitmap, 270f)
            ExifInterface.ORIENTATION_NORMAL -> bitmap
            else -> bitmap
        }
        return rotatedBitmap
    }

    private fun rotateImage(source: Bitmap, angle: Float): Bitmap? {
        val matrix = Matrix()
        matrix.postRotate(angle)
        return Bitmap.createBitmap(
            source, 0, 0, source.width, source.height, matrix, true
        )
    }

    private fun saveCompressImageToSDCardNew(bitmap: Bitmap) {

        val file = createFile()
        var fileName1 = file?.name
        fileName = fileName1!!
        val uri = FileProvider.getUriForFile(
            this,
            "${this.packageName}.fileprovider",
            file!!
        )

        val bos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 30, bos)
        val bitmapdata = bos.toByteArray()

        var fos: FileOutputStream? = null
        try {
            fos = FileOutputStream(file)
        } catch (e: FileNotFoundException) {
            e.printStackTrace()
        }
        try {
            fos!!.write(bitmapdata)
            fos.flush()
            fos.close()
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    @SuppressLint("SetTextI18n")
    private fun dialogPreviewImage(bitmap: Bitmap, ids: Int) {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setCancelable(false)
        dialog.setContentView(R.layout.dialog_image_layout)
        dialog.window?.setBackgroundDrawable(ColorDrawable(0))
        dialog.window?.attributes?.windowAnimations = R.style.DialogAnimation
        dialog.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        val container: RelativeLayout = dialog.findViewById(R.id.container)
        val imageViewPre: ImageView = dialog.findViewById(R.id.imageViewPre)
        val cancelButton: AppCompatButton = dialog.findViewById(R.id.cancelButton)
        val confirmButton: AppCompatButton = dialog.findViewById(R.id.confirmButton)

        imageViewPre.setImageBitmap(bitmap)


        confirmButton.setOnClickListener {
//            toastShort("कृपया प्रतीक्षा करें...")
            val bitmapl = getScreenShotFromView(container)
            if (bitmapl != null) {
                // Current Site
                if (ids == CAMERA_REQUEST_CODE1) {
                    binding?.imvGeoTagDisplay?.setImageBitmap(bitmapl)
                    saveCompressImageToSDCardNew(bitmapl, 50)
                    adarImageName = fileName

                    // Proposed Site
                }

                dialog.dismiss()
            } else {
                toast("Failed to capture image")
            }
        }

        cancelButton.setOnClickListener {
            dialog.dismiss()
        }
        dialog.show()
        val window: Window = dialog.window!!
        window.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        window.setGravity(Gravity.CENTER)
    }

    private fun getScreenShotFromView(view: RelativeLayout): Bitmap? {
        var screenshot: Bitmap? = null
        try {
            val screenBtmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            screenshot = screenBtmp.copy(Bitmap.Config.ARGB_8888, true)
            val canvas = Canvas(screenshot)
            view.draw(canvas)
        } catch (e: Exception) {
            Log.e("", "Failed to capture screenshot because:" + e.message)
        }
        return screenshot
    }

    private fun saveCompressImageToSDCardNew(bitmap: Bitmap, quality: Int) {

        var file: File? = null
        val imagesDir: File? = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        file = File("$imagesDir/$fileName")
        if (file.exists()) {
            fileName = file.name
            Log.e("ffs", "saveCompressImageToSDCardNew createFile: $fileName")
            val uri = FileProvider.getUriForFile(
                this, "${this.packageName}.fileprovider", file
            )

            val bos = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, bos)
            val bitmapdata = bos.toByteArray()

            var fos: FileOutputStream? = null
            try {
                fos = FileOutputStream(file)
            } catch (e: FileNotFoundException) {
                e.printStackTrace()
            }
            try {
                fos!!.write(bitmapdata)
                fos.flush()
                fos.close()
            } catch (e: IOException) {
                e.printStackTrace()
            }
        }
    }
}