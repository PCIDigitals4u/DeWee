package com.pci.dewee.ui.login

import android.Manifest
import android.app.Activity
import android.app.DatePickerDialog
import android.app.Dialog
import android.app.ProgressDialog
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.location.Address
import android.location.Geocoder
import android.media.ExifInterface
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Looper
import android.provider.MediaStore
import android.text.Editable
import android.text.TextWatcher
import android.util.Base64
import android.util.Log
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.FileProvider
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.pci.dewee.R
import com.pci.dewee.databinding.ActivityFormBinding
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.network.RetrofitClient
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.utill.Coroutines
import com.pci.dewee.utill.DialogUtil
import com.pci.dewee.utill.GPSTracker
import com.pci.dewee.utill.NetworkUtils
import com.pci.dewee.utill.PermissionUtils
import com.pci.dewee.utill.toast
import com.pixplicity.easyprefs.library.Prefs
import id.zelory.compressor.Compressor
import id.zelory.compressor.constraint.quality
import id.zelory.compressor.constraint.size
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStreamReader
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class FormActitvity : AppCompatActivity() {
    private lateinit var repository: Repository
    var binding: ActivityFormBinding? = null
    private lateinit var appDatabase: AppDatabase
    var uploadUuid = ""

    @OptIn(DelicateCoroutinesApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide() // hide the title bar
        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        appDatabase = AppDatabase(this)
        repository = Repository(api, appDatabase)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_form)
        binding?.backB?.setOnClickListener {
            finish()
        }
        uploadUuid = UUID.randomUUID().toString()
        val gpsTracker = GPSTracker(this)
        if (gpsTracker.isGPSTrackingEnabled) {
            val latitude = gpsTracker.latitude
            val longitude = gpsTracker.longitude

            if (longitude != 0.0) {  // Ensure valid GPS coordinates
                val formatter = DecimalFormat("##.#######")
                stringLatitude = formatter.format(latitude).toString()
                stringLongituide = formatter.format(longitude).toString()
                val formattedAddress = getFormattedAddress(
                    this@FormActitvity,
                    stringLatitude.toDouble(),
                    stringLongituide.toDouble()
                )
                binding!!.tvLocation.text = formattedAddress
            } else {
                gpsTracker.enableLoc() // Prompt user to enable location if GPS data is invalid
            }
        } else {
            gpsTracker.enableLoc() // Prompt user to enable location if GPS is off
        }
        bindSppiner()
        loadBusinessTypeData()
        loadNatureSpaceData()
        loadTypeOfRelativeData()
        loadSolarInstallationData()
        loadSpaceAvailableData()
        bindStateSpinner()
//        loadSolarEpanelData()
        getVersion()
        binding!!.imvGeoTagDisplay.setOnClickListener {
            takePicture1(1)
        }
        setupDGVisibility()
        setupCheckboxLogic()
        binding!!.rgMotorAppliances.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == R.id.motoraplincesyesf) {
                binding!!.layoutTypeOfMotor.visibility = View.VISIBLE
            } else {
                binding!!.layoutTypeOfMotor.visibility = View.GONE
                binding!!.typeofMotor.text = null
            }
        }
        binding!!.etDOB.setOnClickListener {
            datePickerStrt()
        }
        binding!!.saveButton.setOnClickListener {
            if (validateFields()) {
                val beneficiary = TblBeneficiary(
                    Age = "",
                    AlternateMobileNo = binding!!.alternatemobileno.text.toString(),
                    BlockId = selectedBlockId,
                    CLF = binding!!.etCLFName.text.toString(),
                    CaptureDate = formatDate(Date().toString()),
                    CategoryBusinessInstallationId = typeOfbuisnessinstall,
                    CreatedBy = Prefs.getString("userId"),
                    CreatedOn = formatDate(Date().toString()),
                    DGCapacity = binding!!.capacityofdg.text.toString(),
                    DGYesAverageDailyHours = binding!!.etDieselSet.text.toString(),
                    DOB = binding!!.etDOB.text.toString(),
                    DistrictId = selectedDistrictId,
                    EnterpriseBusinId_other = binding!!.typeofenterpriseother.text.toString(),
                    EnterpriseOwner_Gender = if (binding!!.radioGroupGender.checkedRadioButtonId == R.id.male) "Male" else "Female",
                    EnterprisePhotoPath = adarImageName,
                    GPId = selectedGPId,
                    Guardian_Gender = if (binding!!.radioGroupGenderGardian.checkedRadioButtonId == R.id.malegar) "Male" else "Female",
                    ISMobile = "1",
                    IsActive = true,
                    IsSamePrimayMobileNo = false,
                    Latitude = stringLatitude,
                    Location = binding!!.tvLocation.text.toString(),
                    Longitude = stringLongituide,
                    NameofEnterprise = binding!!.nameofenterprise.text.toString(),
                    NameofEnterpriseOwner = binding!!.nameofowner.text.toString(),
                    NameofGuardian = binding!!.nameofowner.text.toString(),
                    NameofSHG = binding!!.etSHGName.text.toString(),
                    NameofSHGMember = "",
                    NatureofSpaceId = selectedNatureSpaceId,
                    NatureofSpace_other = binding!!.natureofspaceother.text.toString(),
                    OtherSourceEnergyMachineId = "",
                    Pincode = binding!!.pincode.text.toString().toInt(),
                    PrimaryMobileNo = binding!!.primarymobileno.text.toString(),
                    Selection_RegCode = "",
                    SiteAddress1st = binding!!.site1address.text.toString(),
                    SiteAddress2nd = binding!!.site2address.text.toString(),
                    SolarInstallationId = selectedSolarInstallationId,
                    SpaceAvailableId = selectedSpaceAvailableId,
                    SpaceAvailable_Area = binding!!.spaceAvalibleArea.text.toString(),
                    StateId = selectedStateId,
                    SynDate = "",
                    Temp_RegCode = "",
                    TypeofEnterpriseBusinId = selectedBusinessId,
                    TypeofRelative = selectedTypeOfRelativeId,
                    VO = binding!!.etVOName.text.toString(),
                    Village = binding!!.etVillage.text.toString(),
                    WhatsAppMobileNo = binding!!.seconderymobileno.text.toString(),
                    YNDieselGenerator = if (binding!!.diselUpuog.checkedRadioButtonId == R.id.diselUpuogYes) "Yes" else "No",
                    YNFinancialSupport = if (binding!!.radiogrpFinicailsupport.checkedRadioButtonId == R.id.radiogrp_finicailsupport) "Yes" else "No",
                    YNGovtSchemessubsidy = if (binding!!.rgSolarSchemes.checkedRadioButtonId == R.id.rg_solar_schemes) "Yes" else "No",
                    YNGridconnection = if (binding!!.pasGridConnection.checkedRadioButtonId == R.id.pasGridConnection) "Yes" else "No",
                    YNMotorAppliances = if (binding!!.rgMotorAppliances.checkedRadioButtonId == R.id.rg_motor_appliances) "Yes" else "No",
                    YearOfSHG = binding!!.etshgyear.text.toString().toInt(),
                    uuid = uploadUuid,
                    isExported = 0,
                    DGAverageExpense = binding?.avragecapacityofdg?.text.toString(),
                    TypeofMotor = binding?.typeofMotor?.text.toString(),
                    isExportedImage = 0
                )


                GlobalScope.launch(Dispatchers.IO) {
//                    val db = AppDatabase.getDatabase(applicationContext)
//                    db.beneficiaryDao().insertBeneficiary(beneficiary)
                    repository.saveBeneficery(beneficiary)
                    runOnUiThread {
                        Toast.makeText(
                            this@FormActitvity,
                            "Data saved successfully!",
                            Toast.LENGTH_SHORT
                        ).show()
                        finish()
                    }
                }
            }
        }
        binding!!.saveandsyncButton.setOnClickListener {

            Coroutines.main {
                if (validateFields()) {
                    val progressDialog = ProgressDialog(this@FormActitvity)
                    progressDialog.setMessage("Uploading data, please wait...")
                    progressDialog.setCancelable(false)
                    progressDialog.show()
                    val beneficiary = TblBeneficiary(
                        Age = "",
                        AlternateMobileNo = binding!!.alternatemobileno.text.toString(),
                        BlockId = selectedBlockId,
                        CLF = binding!!.etCLFName.text.toString(),
                        CaptureDate = formatDate(Date().toString()),
                        CategoryBusinessInstallationId = typeOfbuisnessinstall,
                        CreatedBy = Prefs.getString("userId"),
                        CreatedOn = formatDate(Date().toString()),
                        DGCapacity = binding!!.capacityofdg.text.toString(),
                        DGYesAverageDailyHours = binding!!.etDieselSet.text.toString(),
                        DOB = binding!!.etDOB.text.toString(),
                        DistrictId = selectedDistrictId,
                        EnterpriseBusinId_other = binding!!.typeofenterpriseother.text.toString(),
                        EnterpriseOwner_Gender = if (binding!!.radioGroupGender.checkedRadioButtonId == R.id.male) "Male" else "Female",
                        EnterprisePhotoPath = adarImageName,
                        GPId = selectedGPId,
                        Guardian_Gender = if (binding!!.radioGroupGenderGardian.checkedRadioButtonId == R.id.malegar) "Male" else "Female",
                        ISMobile = "1",
                        IsActive = true,
                        IsSamePrimayMobileNo = false,
                        Latitude = stringLatitude,
                        Location = binding!!.tvLocation.text.toString(),
                        Longitude = stringLongituide,
                        NameofEnterprise = binding!!.nameofenterprise.text.toString(),
                        NameofEnterpriseOwner = binding!!.nameofowner.text.toString(),
                        NameofGuardian = binding!!.nameofowner.text.toString(),
                        NameofSHG = binding!!.etSHGName.text.toString(),
                        NameofSHGMember = "",
                        NatureofSpaceId = selectedNatureSpaceId,
                        NatureofSpace_other = binding!!.natureofspaceother.text.toString(),
                        OtherSourceEnergyMachineId = "",
                        Pincode = binding!!.pincode.text.toString().toInt(),
                        PrimaryMobileNo = binding!!.primarymobileno.text.toString(),
                        Selection_RegCode = "",
                        SiteAddress1st = binding!!.site1address.text.toString(),
                        SiteAddress2nd = binding!!.site2address.text.toString(),
                        SolarInstallationId = selectedSolarInstallationId,
                        SpaceAvailableId = selectedSpaceAvailableId,
                        SpaceAvailable_Area = binding!!.spaceAvalibleArea.text.toString(),
                        StateId = selectedStateId,
                        SynDate = "",
                        Temp_RegCode = "",
                        TypeofEnterpriseBusinId = selectedBusinessId,
                        TypeofRelative = selectedTypeOfRelativeId,
                        VO = binding!!.etVOName.text.toString(),
                        Village = binding!!.etVillage.text.toString(),
                        WhatsAppMobileNo = binding!!.seconderymobileno.text.toString(),
                        YNDieselGenerator = if (binding!!.diselUpuog.checkedRadioButtonId == R.id.diselUpuogYes) "Yes" else "No",
                        YNFinancialSupport = if (binding!!.radiogrpFinicailsupport.checkedRadioButtonId == R.id.radiogrp_finicailsupport) "Yes" else "No",
                        YNGovtSchemessubsidy = if (binding!!.rgSolarSchemes.checkedRadioButtonId == R.id.rg_solar_schemes) "Yes" else "No",
                        YNGridconnection = if (binding!!.pasGridConnection.checkedRadioButtonId == R.id.pasGridConnection) "Yes" else "No",
                        YNMotorAppliances = if (binding!!.rgMotorAppliances.checkedRadioButtonId == R.id.rg_motor_appliances) "Yes" else "No",
                        YearOfSHG = binding!!.etshgyear.text.toString().toInt(),
                        uuid = uploadUuid,
                        isExported = 0,
                        DGAverageExpense = binding?.avragecapacityofdg?.text.toString(),
                        TypeofMotor = binding?.typeofMotor?.text.toString(),
                        isExportedImage = 0
                    )


                    lifecycleScope.launch(Dispatchers.IO) {
                        repository.saveBeneficery(beneficiary)
                        if (NetworkUtils.isNetworkAvailable(this@FormActitvity)) {
                            val beneficiaryList = arrayListOf(beneficiary)
                            val jsonData =
                                Gson().toJson(UploadResponse(tbl_Beneficiary = beneficiaryList))
                            saveTextLocally(jsonData, "beneficiary_data.json")
                            try {
                                val response = RetrofitClient.instance.uploadBeneficiaryData(
                                    Prefs.getString("username"),
                                    Prefs.getString("password"),
                                    getVersionReturn(),
                                    jsonData
                                ).execute()

                                if (response.isSuccessful) {
                                    val responseBody = response.body()

                                    if (responseBody?.message?.contains("Success") == true) {
                                        runOnUiThread {
                                            Toast.makeText(
                                                this@FormActitvity,
                                                "Data uploaded successfully, now uploading image...",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }

                                        // ✅ Now Upload Image if Available
                                        if (beneficiary.EnterprisePhotoPath!!.isNotEmpty()) {
                                            val imageBase64 =
                                                fetchImageFromSDCard(beneficiary.EnterprisePhotoPath!!)
                                            if (imageBase64.isNotEmpty()) {
                                                val imageResponse =
                                                    RetrofitClient.instance.uploadEnterpriseImage(
                                                        ImageUploadModel(
                                                            getVersionReturn(),
                                                            imageBase64,
                                                            beneficiary.uuid!!,
                                                            "png"
                                                        )
                                                    ).execute()

                                                if (imageResponse.isSuccessful && imageResponse.body()?.Table?.get(
                                                        0
                                                    )?.statuscode == "200"
                                                ) {
                                                    GlobalScope.launch(Dispatchers.IO) {
                                                        repository.updateIsExported(
                                                            beneficiary.uuid,
                                                            1
                                                        )
                                                    }
                                                    runOnUiThread {
                                                        Toast.makeText(
                                                            this@FormActitvity,
                                                            "Image uploaded successfully!",
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                        finish()
                                                    }
                                                } else {
                                                    runOnUiThread {
                                                        Toast.makeText(
                                                            this@FormActitvity,
                                                            "Image upload failed: ${
                                                                imageResponse.errorBody()?.string()
                                                            }",
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                        finish()
                                                    }
                                                }
                                            } else {
                                                runOnUiThread {
                                                    Toast.makeText(
                                                        this@FormActitvity,
                                                        "Failed to encode image!",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                    finish()
                                                }
                                            }
                                        }
                                    } else {
                                        runOnUiThread {
                                            Toast.makeText(
                                                this@FormActitvity,
                                                "Data upload failed: ${responseBody?.message ?: "Unknown error"}",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            finish()
                                        }
                                    }
                                } else {
                                    val errorResponse = response.errorBody()?.string()
                                    runOnUiThread {
                                        Toast.makeText(
                                            this@FormActitvity,
                                            "Server error: ${errorResponse ?: "Unknown error"}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        finish()
                                    }
                                }
                            } catch (e: Exception) {
                                runOnUiThread {
                                    Toast.makeText(
                                        this@FormActitvity,
                                        "Error uploading data: ${e.message}, Data saved locally",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    finish()
                                }
                            } finally {
                                progressDialog.dismiss()
                            }
                        } else {
                            runOnUiThread {
                                Toast.makeText(
                                    this@FormActitvity,
                                    "You don't have internet connection,data saved locally.Please upload later from list.",
                                    Toast.LENGTH_SHORT
                                ).show()
                                finish()
                            }

                        }
                    }

                }
            }
        }
    }

    private fun getVersionReturn(): String {
        return try {
            val pInfo = packageManager.getPackageInfo(packageName, 0)
            pInfo.versionName
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
            "Unknown Version"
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

    private fun formatDate(inputDate: String): String {
        val inputFormat = SimpleDateFormat("EEE MMM dd HH:mm:ss z yyyy", Locale.ENGLISH)
        val outputFormat = SimpleDateFormat("MMM dd, yyyy hh:mm:ss a", Locale.ENGLISH)

        return try {
            val date: Date = inputFormat.parse(inputDate)!!
            outputFormat.format(date)
        } catch (e: Exception) {
            "Invalid Date"
        }
    }

    private fun setupCheckboxLogic() {
        binding!!.checkprimaryorwhatsp.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                // Copy Primary Mobile to WhatsApp Mobile and disable it
                binding!!.seconderymobileno.setText(binding!!.primarymobileno.text.toString())
                binding!!.seconderymobileno.isEnabled = false
            } else {
                // Enable WhatsApp Mobile for manual entry
                binding!!.seconderymobileno.setText("")
                binding!!.seconderymobileno.isEnabled = true
            }
        }

        // Update WhatsApp field when Primary Mobile changes (if checkbox is checked)
        binding!!.primarymobileno.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                if (binding!!.checkprimaryorwhatsp.isChecked) {
                    binding!!.seconderymobileno.setText(s.toString())
                } else {
                    binding!!.seconderymobileno.setText("")
                }
            }

            override fun beforeTextChanged(
                s: CharSequence?,
                start: Int,
                count: Int,
                after: Int
            ) {
            }

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    var adarImageName = ""
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            CAMERA_REQUEST_CODE1 -> {
                if (resultCode == Activity.RESULT_OK) {
                    val bitmap: Bitmap = BitmapFactory.decodeFile(mCurrentPhotoPath)
                    val bb = getRotateImage(mCurrentPhotoPath, bitmap)
                    binding?.imvGeoTagDisplay!!.setImageBitmap(bb)
                    adarImageName = fileName
                    saveCompressImageToSDCardNew(bb!!)
                }
            }


            else -> {
                Toast.makeText(this, "Unrecognized request code", Toast.LENGTH_SHORT).show()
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
            quality(50)
            size(524_288) // Max 512 KB
        }
        if (compressedImageFile.exists()) {
            val bitmapm: Bitmap = BitmapFactory.decodeFile(compressedImageFile.absolutePath)
            val outputStream = ByteArrayOutputStream()
            bitmapm.compress(Bitmap.CompressFormat.JPEG, 50, outputStream)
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
        var fileName1 = file.name
        fileName = fileName1
        val uri = FileProvider.getUriForFile(
            this,
            "${this.packageName}.fileprovider",
            file
        )

        val bos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 70, bos)
        val bitmapdata = bos.toByteArray()

        var fos: FileOutputStream? = null
        try {
            fos = FileOutputStream(file)
        } catch (e: FileNotFoundException) {
            e.printStackTrace()
        }
        try {
            fos!!.write(bitmapdata)
            fos!!.flush()
            fos!!.close()
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    var typeOfbuisnessinstall = 0
    var spinnerOptionsValue = 0
    var spinnerNatureOfSpaceValue = 0
    private fun bindSppiner() {
        val businessList = getBusinessInstallations(this)
        val businessNames =
            listOf("Select Business installation") + businessList.map { it.BusinessInstallationInEng }

        // Set up Spinner adapter
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, businessNames)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding?.typeOfbuisnessinstall?.adapter = adapter

        // Handle selection
        binding?.typeOfbuisnessinstall?.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    typeOfbuisnessinstall = if (position == 0) {
                        0
                    } else {
                        businessList[position - 1].BusinessInstallation_Id
                    }

                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }


        // Handle selection

        binding?.spinnerOptions?.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    if (position > 0) { // Skip "Select Item"
                        val spinnerOptionsValueg = businessTypeList[position - 1]
                        spinnerOptionsValue = spinnerOptionsValueg.BusinessType_Id
                    } else {
                        spinnerOptionsValue = 0 // Handle case when "Select Item" is selected
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }
        binding?.spinnerNatureOfSpace?.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    spinnerNatureOfSpaceValue = natureSpaceList[position].NatureSpace_Id

                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }
    }

    private lateinit var natureSpaceList: List<NatureSpace>


    private fun readJsonFromRaw(context: Context, resourceId: Int): String {
        val inputStream = context.resources.openRawResource(resourceId)
        return inputStream.bufferedReader().use { it.readText() }
    }

    private lateinit var businessTypeList: List<BusinessType>
    private lateinit var typeOfRelativeList: List<TypeOfRelative>
    private lateinit var solarInstallationList: List<SolarInstallation>
    private lateinit var spaceAvailableList: List<SpaceAvailable>
    private fun getBusinessInstallations(context: Context): List<BusinessInstallation> {
        val jsonString = readJsonFromRaw(context, R.raw.business_installation)
        val gson = Gson()
        val listType = object : TypeToken<List<BusinessInstallation>>() {}.type
        return gson.fromJson(jsonString, listType)
    }

    var selectedBusinessId = 0
    private fun loadBusinessTypeData() {
        val inputStream = resources.openRawResource(R.raw.business_type)
        val reader = InputStreamReader(inputStream)
        val type = object : TypeToken<List<BusinessType>>() {}.type
        businessTypeList = Gson().fromJson(reader, type)

        // Add "Select Item" as the first entry
        val businessNames =
            listOf("Select Item") + businessTypeList.map { it.BusinessTypeInEng }

        val adapter =
            ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, businessNames)
        binding?.spinnerOptions?.adapter = adapter

        binding?.spinnerOptions?.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>,
                    view: View?,
                    position: Int,
                    id: Long
                ) {

                    /*if (position > 0 && position < businessNames.size - 1) {
                        // Normal selection (not "Other")
                        val selectedBusiness = businessTypeList[position - 1]
                        selectedBusinessId = selectedBusiness.BusinessType_Id
                        println("Selected Business Type ID: $selectedBusinessId")

                        // Hide EditText
                        binding?.layoutenterprseother?.visibility = View.GONE
                    } else if (position == businessNames.size - 1) {
                        val selectedBusiness = businessTypeList[position - 1]
                        selectedBusinessId = selectedBusiness.BusinessType_Id
                        // "Other" selected, show EditText
                        binding?.layoutenterprseother?.visibility = View.VISIBLE
                        binding?.typeofenterpriseother?.requestFocus()
                    } else {
                        // Default selection (Select Item)
                        binding?.layoutenterprseother?.visibility = View.GONE
                    }*/

                    if (position == 0) {
                        // "Select Item" selected, hide the additional field
                        binding?.layoutenterprseother?.visibility = View.GONE
                        selectedBusinessId = 0
                    } else {
                        val selectedNatureSpace = businessTypeList[position - 1]
                        selectedBusinessId = selectedNatureSpace.BusinessType_Id

                        if (selectedNatureSpace.BusinessTypeInEng.equals(
                                "Other",
                                ignoreCase = true
                            )
                        ) {
                            // Show the additional input field if "Other" is selected
                            binding?.layoutenterprseother?.visibility = View.VISIBLE
                            binding?.typeofenterpriseother?.requestFocus()
                        } else {
                            // Hide the additional input field for other selections
                            binding?.layoutenterprseother?.visibility = View.GONE
                        }
                    }

                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }
    }


    /* private fun loadNatureSpaceData() {
         val inputStream = resources.openRawResource(R.raw.nature_space)
         val reader = InputStreamReader(inputStream)
         val type = object : TypeToken<List<NatureSpace>>() {}.type
         natureSpaceList = Gson().fromJson(reader, type)

         val natureSpaceNames =
             listOf("Select Item") + natureSpaceList.map { it.NatureSpaceInEng }

         val adapter =
             ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, natureSpaceNames)
         binding?.spinnerNatureOfSpace?.adapter = adapter

         binding?.spinnerNatureOfSpace?.onItemSelectedListener =
             object : AdapterView.OnItemSelectedListener {
                 override fun onItemSelected(
                     parent: AdapterView<*>,
                     view: View?,
                     position: Int,
                     id: Long
                 ) {
                     if (position > 0) {
                         val selectedNatureSpace = natureSpaceList[position - 1]
                         selectedNatureSpaceId = selectedNatureSpace.NatureSpace_Id
                         println("Selected Nature of Space ID: $selectedNatureSpaceId")
                     }
                 }

                 override fun onNothingSelected(parent: AdapterView<*>) {}
             }
     }*/

    private fun loadNatureSpaceData() {
        val inputStream = resources.openRawResource(R.raw.nature_space)
        val reader = InputStreamReader(inputStream)
        val type = object : TypeToken<List<NatureSpace>>() {}.type
        natureSpaceList = Gson().fromJson(reader, type)

        val natureSpaceNames = listOf("Select Item") + natureSpaceList.map { it.NatureSpaceInEng }

        val adapter =
            ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, natureSpaceNames)
        binding?.spinnerNatureOfSpace?.adapter = adapter

        binding?.spinnerNatureOfSpace?.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    if (position == 0) {
                        // "Select Item" selected, hide the additional field
                        binding?.layoutnatureofspaceother?.visibility = View.GONE
                        selectedNatureSpaceId = -1
                    } else {
                        val selectedNatureSpace = natureSpaceList[position - 1]
                        selectedNatureSpaceId = selectedNatureSpace.NatureSpace_Id

                        if (selectedNatureSpace.NatureSpaceInEng.equals(
                                "Other",
                                ignoreCase = true
                            )
                        ) {
                            // Show the additional input field if "Other" is selected
                            binding?.layoutnatureofspaceother?.visibility = View.VISIBLE
                            binding?.natureofspaceother?.requestFocus()
                        } else {
                            // Hide the additional input field for other selections
                            binding?.layoutnatureofspaceother?.visibility = View.GONE
                        }
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }
    }


    var selectedNatureSpaceId = 0
    var selectedTypeOfRelativeId = 0
    var selectedSolarInstallationId = 0
    var selectedSpaceAvailableId = 0
    var selectedStateId = 0
    var selectedDistrictId = 0
    var selectedGPId = 0
    var selectedBlockId = 0
    private fun loadTypeOfRelativeData() {
        val inputStream = resources.openRawResource(R.raw.type_of_relative)
        val reader = InputStreamReader(inputStream)
        val type = object : TypeToken<List<TypeOfRelative>>() {}.type
        typeOfRelativeList = Gson().fromJson(reader, type)

        val typeOfRelativeNames =
            listOf("Select Item") + typeOfRelativeList.map { it.TypeOfRelative }

        val adapter =
            ArrayAdapter(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                typeOfRelativeNames
            )
        binding?.typeOfRelation?.adapter = adapter

        binding?.typeOfRelation?.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    if (position > 0) {
                        val selectedTypeOfRelative = typeOfRelativeList[position - 1]
                        selectedTypeOfRelativeId = selectedTypeOfRelative.TypeOfRelativeId_pk
                        println("Selected Type of Relative ID: $selectedTypeOfRelativeId")
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }
    }

    private fun loadSolarInstallationData() {
        val inputStream = resources.openRawResource(R.raw.solar_installation)
        val reader = InputStreamReader(inputStream)
        val type = object : TypeToken<List<SolarInstallation>>() {}.type
        solarInstallationList = Gson().fromJson(reader, type)

        val solarInstallationNames =
            listOf("Select Item") + solarInstallationList.map { it.SolarInstallationInEng }

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            solarInstallationNames
        )
        binding?.spinnerSolarInstallation?.adapter = adapter

        binding?.spinnerSolarInstallation?.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    if (position > 0) {
                        val selectedSolarInstallation = solarInstallationList[position - 1]
                        selectedSolarInstallationId =
                            selectedSolarInstallation.SolarInstallation_Id
                        println("Selected Solar Installation ID: $selectedSolarInstallationId")
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }
    }

    private fun loadSpaceAvailableData() {
        val inputStream = resources.openRawResource(R.raw.space_available)
        val reader = InputStreamReader(inputStream)
        val type = object : TypeToken<List<SpaceAvailable>>() {}.type
        spaceAvailableList = Gson().fromJson(reader, type)

        val spaceAvailableNames =
            listOf("Select Item") + spaceAvailableList.map { it.SpaceAvailableInEng }

        val adapter =
            ArrayAdapter(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                spaceAvailableNames
            )
        binding?.spaceAvalibleSppiner?.adapter = adapter

        binding?.spaceAvalibleSppiner?.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    if (position > 0) {
                        val selectedSpaceAvailable = spaceAvailableList[position - 1]
                        selectedSpaceAvailableId = selectedSpaceAvailable.SpaceAvailable_Id
                        println("Selected Space Available ID: $selectedSpaceAvailableId")
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }
    }

    private lateinit var solarEpanelList: List<SolarEpanel>
//    private fun loadSolarEpanelData() {
//        // Read JSON from raw folder
//        val inputStream = resources.openRawResource(R.raw.solar_epanel)
//        val reader = InputStreamReader(inputStream)
//        val type = object : TypeToken<List<SolarEpanel>>() {}.type
//        solarEpanelList = Gson().fromJson(reader, type)
//
//        // Extract names for the Spinner
//        val solarEpanelNames = solarEpanelList.map { it.SolarEpanelInEng }
//
//        // Set adapter for the Spinner
//        val adapter =
//            ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, solarEpanelNames)
////        spinnerSolarEpanel.adapter = adapter
//    }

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
                        bindDistrictSpinner()
                    }

                    override fun onNothingSelected(parent: AdapterView<*>) {}
                }
        }
    }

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
                            bindGPSpinner(selectedBlockId)
                        }
                    }

                    override fun onNothingSelected(parent: AdapterView<*>) {}
                }
        }
    }

    private fun bindGPSpinner(blockId: Int) {
        Coroutines.main {
            val gpList = repository.getGPsByBlock(blockId)
            val gpNames = listOf("Select GP") + gpList.map { it.GPName }

            val adapter =
                ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, gpNames)
            binding!!.etGrampanchyat.adapter = adapter

            binding!!.etGrampanchyat.onItemSelectedListener =
                object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(
                        parent: AdapterView<*>,
                        view: View?,
                        position: Int,
                        id: Long
                    ) {
                        if (position > 0) {
                            val selectedGP = gpList[position - 1]
                            selectedGPId = selectedGP.GPId_pk
                            println("Selected GP ID: $selectedGPId")
                        }
                    }

                    override fun onNothingSelected(parent: AdapterView<*>) {}
                }
        }
    }

    private fun setUpLocationListener() {
        val fusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(this)
        // for getting the current location update after every 2 seconds with high accuracy
        val locationRequest = LocationRequest().setInterval(2000).setFastestInterval(2000)
            .setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY)
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            // TODO: Consider calling
            //    ActivityCompat#requestPermissions
            // here to request the missing permissions, and then overriding
            //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
            //                                          int[] grantResults)
            // to handle the case where the user grants the permission. See the documentation
            // for ActivityCompat#requestPermissions for more details.
            return
        }


        fusedLocationProviderClient.requestLocationUpdates(
            locationRequest,
            object : LocationCallback() {
                override fun onLocationResult(locationResult: LocationResult) {
                    super.onLocationResult(locationResult)
                    for (location in locationResult.locations) {
                        stringLatitude = location.latitude.toString()
                        stringLongituide = location.longitude.toString()
                        val formattedAddress = getFormattedAddress(
                            this@FormActitvity,
                            stringLatitude.toDouble(),
                            stringLongituide.toDouble()
                        )
                        binding!!.tvLocation.text = formattedAddress
                        DialogUtil.stopProgressDisplay()
                    }
                    // Few more things we can do here:
                    // For example: Update the location of user on server
                }

            },
            Looper.myLooper()
        )
    }

    /*override fun onStart() {
        super.onStart()
        DialogUtil.displayProgress(this, "Please wait we are getting current location")
        when {
            PermissionUtils.isAccessFineLocationGranted(this) -> {
                when {
                    PermissionUtils.isLocationEnabled(this) -> {
                        setUpLocationListener()
                    }

                    else -> {
                        PermissionUtils.showGPSNotEnabledDialog(this)
                    }
                }
            }

            else -> {
                PermissionUtils.requestAccessFineLocationPermission(
                    this,
                    LOCATION_PERMISSION_REQUEST_CODE
                )
            }
        }
    }*/

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            LOCATION_PERMISSION_REQUEST_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    when {
                        PermissionUtils.isLocationEnabled(this) -> {
                            setUpLocationListener()
                        }

                        else -> {
                            PermissionUtils.showGPSNotEnabledDialog(this)
                        }
                    }
                } else {
                    Toast.makeText(
                        this,
                        getString(R.string.location_permission_not_granted),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    fun getFormattedAddress(context: Context, latitude: Double, longitude: Double): String {
        val geocoder = Geocoder(context, Locale.getDefault())
        return try {
            val addresses: List<Address>? = geocoder.getFromLocation(latitude, longitude, 1)
            if (!addresses.isNullOrEmpty()) {
                val address = addresses[0]

                val street = address.thoroughfare ?: ""
                val subLocality = address.subLocality ?: ""
                val city = address.locality ?: ""
                val district = address.subAdminArea ?: ""
                val state = address.adminArea ?: ""
                val postalCode = address.postalCode ?: ""
                val country = address.countryName ?: ""

                val fullAddress =
                    listOf(street, subLocality, city, district, state, postalCode, country)
                        .filter { it.isNotEmpty() }
                        .joinToString(", ")

                "Lat: $latitude, Lng: $longitude\nAddress: $fullAddress"
            } else {
                "Lat: $latitude, Lng: $longitude\nAddress: Not Found"
            }
        } catch (e: IOException) {
            e.printStackTrace()
            "Lat: $latitude, Lng: $longitude\nAddress: Error Fetching Address"
        }
    }


    private fun getVersion() {
        try {
            val pInfo = packageManager.getPackageInfo(packageName, 0)
            val versionString = pInfo.versionName
            binding!!.imageView5.text = "v$versionString"
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
        }
    }

    private var stringLatitude = ""
    private var stringLongituide = ""
    private val LOCATION_PERMISSION_REQUEST_CODE = 999
    private fun takePicture1(imageNumber: Int) {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        val file = createFile()
        fileNameOld = file.name
        fileName = file.name
        Log.e("", "takePicture1 fileName: $fileName")
        Log.e("", "takePicture1 fileNameOld: $fileNameOld")
        val uri = FileProvider.getUriForFile(
            this@FormActitvity,
            "${this.packageName}.fileprovider",
            file
        )
        when (imageNumber) {
            CAMERA_REQUEST_CODE1 -> {
                intent.putExtra(MediaStore.EXTRA_OUTPUT, uri)
                startActivityForResult(intent, CAMERA_REQUEST_CODE1)
            }

        }
    }

    var fileName: String = ""
    var fileNameOld: String = ""
    private var mCurrentPhotoPath: String? = null

    @Throws(IOException::class)
    private fun createFile(): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        fileName = "IMG_FE_${timeStamp}.JPG"
        fileNameOld = "IMG_FE_${timeStamp}.JPG"
        Log.e("", "createFile fileName: $fileName")
        val storageDir: File? =
            getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        return File.createTempFile(
            "IMG_FE_${timeStamp}_", /* prefix */
            ".JPG", /* suffix */
            storageDir /* directory */
        ).apply {
            // Save a file: path for use with ACTION_VIEW intents
            mCurrentPhotoPath = absolutePath
        }

    }

    private val CAMERA_REQUEST_CODE1 = 1
    private fun setupDGVisibility() {
        binding!!.diselUpuog.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == R.id.diselUpuogYes) {
                binding!!.layoutDiselSet.visibility = View.VISIBLE
                binding!!.layoutCapacityDiesel.visibility = View.VISIBLE
                binding!!.layoutAvrageDiesel.visibility = View.VISIBLE
            } else {
                binding!!.layoutDiselSet.visibility = View.GONE
                binding!!.layoutCapacityDiesel.visibility = View.GONE
                binding!!.layoutAvrageDiesel.visibility = View.GONE
                binding!!.etDieselSet.text = null
                binding!!.capacityofdg.text = null
                binding!!.avragecapacityofdg.text = null
            }
        }
    }

    var datePicker = false
    private fun datePickerStrt(): Dialog {
        datePicker = false
        val c = Calendar.getInstance(Locale.ENGLISH)
        val ALyear = c.get(Calendar.YEAR)
        val ALmonthOfYear = c.get(Calendar.MONTH)
        val ALdayOfMonth = c.get(Calendar.DAY_OF_MONTH)
        val dpd = DatePickerDialog(
            this, DatePickerDialog.OnDateSetListener { view, year, monthOfYear, dayOfMonth ->
                datePicker = true
                val dateSelected =
                    year.toString() + "-" + getProperFormat(monthOfYear + 1) + "-" + (getProperFormat(
                        dayOfMonth
                    ))
                binding?.etDOB?.setText(dateSelected.toString())


            }, ALyear, ALmonthOfYear, ALdayOfMonth
        )
        val eighteenYearsAgo = Calendar.getInstance().apply {
            add(Calendar.YEAR, -15)
        }

        val yourDate = eighteenYearsAgo.timeInMillis
        c.add(Calendar.YEAR, 5)
        dpd.datePicker.maxDate = yourDate
//        dpd.datePicker.minDate = yourDate
        dpd.setCancelable(false)
        dpd.setCanceledOnTouchOutside(false)
        dpd.show()
        return dpd
    }

    private fun getProperFormat(hhORmm: Int): String {
        var temp = hhORmm.toString()
        if (temp.length == 1) {
            temp = "0$temp"
        }
        return temp
    }

    private fun validateFields(): Boolean {
        if (binding!!.etDistrict.selectedItemPosition == 0) {
            showToast("Please select a District")
            return false
        }

        if (binding!!.etBlock.selectedItemPosition == 0) {
            showToast("Please select a Block")
            return false
        }

        if (binding!!.etGrampanchyat.selectedItemPosition == 0) {
            showToast("Please select a Gram Panchayat")
            return false
        }

        if (binding!!.etVillage.text.isNullOrBlank()) {
            showToast("Village Name is required")
            return false
        }

        if (binding!!.etCLFName.text.isNullOrBlank()) {
            showToast("CLF Name is required")
            return false
        }

        if (binding!!.etVOName.text.isNullOrBlank()) {
            showToast("VO Name is required")
            return false
        }

        if (binding!!.etSHGName.text.isNullOrBlank()) {
            showToast("SHG Name is required")
            return false
        }

        if (binding!!.etshgyear.text.isNullOrBlank()) {
            showToast("Establishment Year of SHG is required")
            return false
        }

        if (binding!!.nameofenterprise.text.isNullOrBlank()) {
            showToast("Name of Enterprise is required")
            return false
        }

        /* if (binding!!.spinnerOptions.selectedItemPosition == 0) {
             showToast("Select Type of Enterprise")
             return false
         }*/
        if (binding!!.spinnerOptions.selectedItemPosition == 0) {
            showToast("Select Type of Enterprise")
            return false
        }

        // Get the selected item
        val selectedItem = binding!!.spinnerOptions.selectedItem.toString()

// Check if "Other" is selected and ensure the EditText is not empty
        if (selectedItem == "Other" && binding!!.typeofenterpriseother.text.isNullOrEmpty()) {
            showToast("Please enter the type of enterprise")
            return false
        }

        if (binding!!.pariwarmesadhya.text.isNullOrBlank()) {
            showToast("Name of SHG Member in family is required")
            return false
        }
        if (binding!!.nameofowner.text.isNullOrBlank()) {
            showToast("Owner Name is required")
            return false
        }

        if (binding!!.radioGroupGender.checkedRadioButtonId == -1) {
            showToast("Select Gender")
            return false
        }

        if (binding!!.etDOB.text.isNullOrBlank()) {
            showToast("Date of Birth is required")
            return false
        }
        if (binding!!.nameofgardiuan.text.isNullOrBlank()) {
            showToast("Guardian Name is required")
            return false
        }
        if (binding!!.radioGroupGenderGardian.checkedRadioButtonId == -1) {
            showToast("Select Gender For Guardian")
            return false
        }
        if (binding!!.typeOfRelation.selectedItemPosition == 0) {
            showToast("Select Type of Relation")
            return false
        }

        if (binding!!.primarymobileno.text.isNullOrBlank()) {
            showToast("Primary Mobile Number is required")
            return false
        } else if (!isValidPhoneNumber(binding!!.primarymobileno.text.toString())) {
            showToast("Enter a valid 10-digit mobile number")
            return false
        }

//        if (!binding!!.checkprimaryorwhatsp.isChecked) {
//            if (binding!!.seconderymobileno.text.isNullOrBlank()) {
//                showToast("WhatsApp Mobile Number is required")
//                return false
//            } else if (!isValidPhoneNumber(binding!!.seconderymobileno.text.toString())) {
//                showToast("Enter a valid 10-digit mobile number")
//                return false
//            }
//        }

        if (binding!!.site1address.text.isNullOrBlank()) {
            showToast("Site Address (Line 1) is required")
            return false
        }

        if (binding!!.site2address.text.isNullOrBlank()) {
            showToast("Site Address (Line 2) is required")
            return false
        }

        if (binding!!.pincode.text.isNullOrBlank()) {
            showToast("Pin Code is required")
            return false
        }

        if (binding!!.typeOfbuisnessinstall.selectedItemPosition == 0) {
            showToast("Please select Type of Business Install")
            return false
        }

        if (binding!!.spinnerNatureOfSpace.selectedItemPosition == 0) {
            showToast("Please select Nature of Space")
            return false
        }

// Get selected item
        val selectedItemk = binding!!.spinnerNatureOfSpace.selectedItem.toString()

// Check if "Other" is selected
        if (selectedItemk.equals("Other", ignoreCase = true)) {
            if (binding!!.natureofspaceother.text.toString().trim().isEmpty()) {
                showToast("Please specify Nature of Space")
                binding!!.natureofspaceother.requestFocus()
                return false
            }
        }

        if (binding!!.pasGridConnection.checkedRadioButtonId == -1) {
            showToast("Please select Grid Connection option")
            return false
        }

        if (binding!!.diselUpuog.checkedRadioButtonId == -1) {
            showToast("Please select DG Set Usage")
            return false
        } else if (binding!!.diselUpuogYes.isChecked) {
            if (binding!!.etDieselSet.text.isNullOrBlank()) {
                showToast("Enter daily hours of DG operation")
                return false
            }
            if (binding!!.capacityofdg.text.isNullOrBlank()) {
                showToast("Enter DG set capacity")
                return false
            }
            if (binding!!.avragecapacityofdg.text.isNullOrBlank()) {
                showToast("Enter Average diesel expense in a year")
                return false
            }
        }

        if (binding!!.rgMotorAppliances.checkedRadioButtonId == -1) {
            showToast("Please select Motor Appliances usage")
            return false
        } else if (binding!!.motoraplincesyesf.isChecked) {
            if (binding!!.typeofMotor.text.isNullOrBlank()) {
                showToast("Enter type of motor")
                return false
            }
        }

        if (binding!!.rgSolarSchemes.checkedRadioButtonId == -1) {
            showToast("Please select Solar Scheme awareness")
            return false
        }

        if (binding!!.spinnerSolarInstallation.selectedItemPosition == 0) {
            showToast("Please select Solar Installation preference")
            return false
        }

        if (binding!!.radiogrpFinicailsupport.checkedRadioButtonId == -1) {
            showToast("Please select Financial Support preference")
            return false
        }

        if (adarImageName == "") {
            showToast("Please upload a photo")
            return false
        }

        return true
    }

    // Function to show Toast messages
    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }


    private fun isValidPhoneNumber(phone: String): Boolean {
        return phone.length == 10 && phone.all { it.isDigit() }
    }
}