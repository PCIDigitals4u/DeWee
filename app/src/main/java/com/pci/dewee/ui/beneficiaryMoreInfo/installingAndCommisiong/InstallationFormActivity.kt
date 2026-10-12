package com.pci.dewee.ui.beneficiaryMoreInfo.installingAndCommisiong

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.Dialog
import android.app.ProgressDialog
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
import android.text.InputFilter
import android.util.Base64
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.addTextChangedListener
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.pci.dewee.R
import com.pci.dewee.databinding.LayoutInstallationInfoBinding
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.network.RetrofitClient
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.login.ImageUploadModel
import com.pci.dewee.ui.login.ImageUploadModelInstall
import com.pci.dewee.ui.login.LoginRequestModel
import com.pci.dewee.utill.ApiException
import com.pci.dewee.utill.AppConstant
import com.pci.dewee.utill.Coroutines
import com.pci.dewee.utill.DialogUtilNew
import com.pci.dewee.utill.GPSTracker
import com.pci.dewee.utill.NetworkUtils
import com.pci.dewee.utill.NoInternetException
import com.pixplicity.easyprefs.library.Prefs
import id.zelory.compressor.Compressor
import id.zelory.compressor.constraint.quality
import id.zelory.compressor.constraint.size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.String

class InstallationFormActivity : AppCompatActivity() {
    var beneficiaryuuid = ""
    var uuid = ""

    private lateinit var repository: Repository
    private lateinit var appDatabase: AppDatabase
    private lateinit var binding: LayoutInstallationInfoBinding
    private val calendar = Calendar.getInstance()
    private var stringLatitude = ""
    private var stringLongituide = ""
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = LayoutInstallationInfoBinding.inflate(layoutInflater)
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
                        this@InstallationFormActivity, stringLatitude.toDouble(),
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
        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        appDatabase = AppDatabase(this)
        repository = Repository(api, appDatabase)
        binding.backB.setOnClickListener {
            finish()
        }
        val intent = intent
        beneficiaryuuid = intent.getStringExtra("beneficiaryId") as String
        uuid = UUID.randomUUID().toString()
        setupDatePickers()
        setupDynamicFieldVisibility()
        setupWarrantyFieldTriggers()
        binding.saveButton.setOnClickListener {
            if (validateForm()) {
                saveFormData()
            }
        }
        binding.generateFieldsBtn.setOnClickListener {
            // hide from new requiremnt 29/4/26
            val number = binding.numberInput.text.toString().toIntOrNull()
            if (number == null || number <= 0) {
                Toast.makeText(this, "Please enter a valid number", Toast.LENGTH_SHORT).show()
            } else {
                addDynamicFields(number)
            }
        }
        binding.uploadData.setOnClickListener {
            if (validateForm()) {
                val confirmationDialog = AlertDialog.Builder(this@InstallationFormActivity)
                    .setTitle("Confirm Upload")
                    .setMessage("Once uploaded, you won't be able to change the information. Do you want to proceed?")
                    .setPositiveButton("Yes") { dialog, _ ->
                        dialog.dismiss() // Optional: close the dialog

                        val dynamicNames = getDynamicFieldValues()
                        val form = InstalltionEntity(
                            uuid = uuid,
                            installationDate = binding.editInstallationDate.text.toString(),
                            vendorName = binding.editVendorName.text?.toString(),
                            commissioningDate = binding.editCommissioningDate.text.toString(),
                            trainingDate = binding.editTrainingDate.text.toString(),
                            ghgEmission = binding.editGHGEmission.text.toString(),
                            womenCount = binding.editWomenCount.text.toString(),
                            inverterName = binding.editInverterName.text?.toString(),
                            inverterWarranty = binding.editInverterWarranty.text?.toString(),
                            batteryName = binding.editBatteryName.text?.toString(),
                            batteryWarranty = binding.editBatteryWarranty.text?.toString(),
                            solarName = binding.editSolarName.text?.toString(),
                            solarWarranty = binding.editSolarWarranty.text?.toString(),
                            vfbMotorName = binding.editvfgmotorName.text?.toString(),
                            vfbWarranty = binding.editvfbWarranty.text?.toString(),
                            maintenanceDue = binding.editMaintenanceDue.text.toString(),
                            customerContact = binding.editCustomerContact.text.toString(),
                            handoverDate = binding.editHandoverDate.text.toString(),
                            recordDate = SimpleDateFormat(
                                "yyyy-MM-dd HH:mm:ss", Locale.getDefault()
                            ).format(Date()),
                            isExported = 0,
                            beneficiaryID = beneficiaryuuid,
                            enterpriseImagePath = adarImageName,
                            NoofWomenEntrepreneurs = binding.numberInput.text.toString(),
                            NameofWomenEntrepreneurs = dynamicNames,
                            isExportedImage = 0,
                            NameofLocalProvider = binding.editLocalInstallerName.text.toString(),
                            Latitude = stringLatitude,
                            Longitude = stringLatitude,
                            Location = binding.tvLocation.text.toString(),
                            ID = 0,
                            MonthlyAmountSaved = binding.editMonthlySavedAmount.text.toString(),
                            UpdatedBy = Prefs.getString("userId"),
                            EnterpriseImagePathRoot = "",
                            SolarPowerVInstalledkw = binding.editCapacityInstalled.text.toString()

                        )

                        lifecycleScope.launch {
                            repository.insertInstallment(form)
                            val uploadJson = createInstallationJsonOrNull(form)
                            Log.d("UploadJSON", uploadJson.toString())
                            if (NetworkUtils.isNetworkAvailable(this@InstallationFormActivity)) {
                                try {
                                    DialogUtilNew.displayProgress(
                                        this@InstallationFormActivity,
                                        "Please wait, Data is uploading..."
                                    )

                                    val response = repository.uploadInstallmentData(uploadJson!!)

                                    if (response.data != null && response.data.success) {
                                        withContext(Dispatchers.IO) {
                                            /*repository.updateIsExportedInstallmentData(
                                                form.uuid,
                                                1
                                            )
                                            repository.updateIsExportedIdInstallmentData(
                                                form.uuid,
                                                response.Id.toString()
                                            )*/
                                            val loginRequestModel = LoginRequestModel(
                                                Prefs.getString("password"),
                                                true, Prefs.getString("username")
                                            )
                                            val authResponse =
                                                repository.userLoginNewPhase3(
                                                    loginRequestModel
                                                )
                                            if (authResponse != null) {
                                                if (authResponse.BFYD != null && authResponse.BFYD.isNotEmpty()) {
                                                    for (i in authResponse.BFYD) {
                                                        i.isExported = 1
                                                        i.isExportedImage = 1
                                                    }
                                                    repository.saveBeneficaryMaster(authResponse.BFYD)
                                                }
                                                authResponse.InstallationCommission.takeIf { it!!.isNotEmpty() }
                                                    ?.let { list ->
                                                        val installEntities =
                                                            list.map { it.toEntity() }
                                                        repository.insertInstallmentsList(
                                                            installEntities
                                                        ) // Should accept List<InstallationCommissionEntity>
                                                    }

                                            }

                                        }
                                        DialogUtilNew.stopProgressDisplayNew(
                                            this@InstallationFormActivity, ""
                                        )
                                        toast(response.data.message)
                                        finish()
                                    } else {
                                        toast(response.data?.message ?: "Upload failed.")
                                        DialogUtilNew.stopProgressDisplay()
                                    }

                                } catch (e: ApiException) {
                                    toast(e.message ?: "API Error")
                                    DialogUtilNew.stopProgressDisplay()
                                } catch (e: NoInternetException) {
                                    toast(e.message ?: "No internet")
                                    DialogUtilNew.stopProgressDisplay()
                                } catch (e: Exception) {
                                    toast("Error in calling upload data")
                                    DialogUtilNew.stopProgressDisplay()
                                }
                            } else {
                                Toast.makeText(
                                    this@InstallationFormActivity,
                                    "You don't have internet connection, data saved locally.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }

                    }
                    .setNegativeButton("Cancel") { dialog, _ ->
                        dialog.dismiss() // explicitly dismiss on cancel
                    }
                    .create()

                confirmationDialog.setCancelable(false) // disable back button
                confirmationDialog.setCanceledOnTouchOutside(false) // disable outside touch
                confirmationDialog.show()
            }

        }
        binding.uploadImage.setOnClickListener {
            formData?.let {
                if (it.isExported == 0) {
                    Toast.makeText(this, "Please upload data first", Toast.LENGTH_SHORT)
                        .show()
                } else if (it.enterpriseImagePath == "" && adarImageName == "") {
                    Toast.makeText(
                        this,
                        "Please clear data re insert data first",
                        Toast.LENGTH_SHORT
                    )
                        .show()
                } else if (it.enterpriseImagePath == "" && adarImageName != "") {
                    if (NetworkUtils.isNetworkAvailable(this)) {

                        val progressDialog = ProgressDialog(this)
                        progressDialog.setMessage("Uploading image, please wait...")
                        progressDialog.setCancelable(false)
                        progressDialog.show()
                        Coroutines.main {
                            try {
                                if (adarImageName.isEmpty()) {
                                    Toast.makeText(
                                        this,
                                        "No image available!",
                                        Toast.LENGTH_SHORT
                                    )
                                        .show()
                                    progressDialog.dismiss()
                                    return@main
                                }

                                val imageBase64 =
                                    fetchImageFromSDCard(adarImageName)
                                if (imageBase64.isEmpty()) {
                                    Toast.makeText(
                                        this,
                                        "Failed to encode image!",
                                        Toast.LENGTH_SHORT
                                    )
                                        .show()
                                    progressDialog.dismiss()
                                    return@main
                                }
                                toast(formData!!.ID.toString())
                                val imageResponse = withContext(Dispatchers.IO) {
                                    RetrofitClient.instance.JsonPostInstallationImage(
                                        "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg==",
                                        ImageUploadModelInstall(
                                            getVersionReturn(),
                                            imageBase64,
                                            formData!!.beneficiaryID,
                                            "png",
                                            formData!!.ID.toString()
                                        )
                                    ).execute()
                                }
                                saveTextLocally(
                                    imageBase64,
                                    "beneficiary_data_image_${formData!!.vendorName}_${formData!!.uuid}.json"
                                )
                                if (imageResponse.isSuccessful) {
                                    val responseBody = imageResponse.body()
                                    if (responseBody != null && responseBody.Table.isNotEmpty() && responseBody.Table[0].statuscode == "200") {
                                        withContext(Dispatchers.IO) {
                                            val loginRequestModel = LoginRequestModel(
                                                Prefs.getString("password"),
                                                true, Prefs.getString("username")
                                            )
                                            val authResponse =
                                                repository.userLoginNewPhase3(
                                                    loginRequestModel
                                                )
                                            if (authResponse != null) {
                                                if (authResponse.BFYD != null && authResponse.BFYD.isNotEmpty()) {
                                                    for (i in authResponse.BFYD) {
                                                        i.isExported = 1
                                                        i.isExportedImage = 1
                                                    }
                                                    repository.saveBeneficaryMaster(authResponse.BFYD)
                                                }
                                                authResponse.InstallationCommission.takeIf { it!!.isNotEmpty() }
                                                    ?.let { list ->
                                                        val installEntities =
                                                            list.map { it.toEntityy() }
                                                        repository.insertInstallmentsList(
                                                            installEntities
                                                        ) // Should accept List<InstallationCommissionEntity>
                                                    }

                                            }
                                        }
                                        AppConstant.imageUploadedOrNot = 1

                                        Toast.makeText(
                                            this,
                                            "Image uploaded successfully!",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        finish()
                                    } else {
                                        Toast.makeText(
                                            this,
                                            responseBody!!.Table[0].msg,
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                } else {
                                    Toast.makeText(
                                        this,
                                        "Image upload failed!",
                                        Toast.LENGTH_SHORT
                                    )
                                        .show()
                                }
                            } catch (e: Exception) {
                                Toast.makeText(
                                    this,
                                    "Error: ${e.message}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } finally {
                                progressDialog.dismiss()
                            }
                        }
                    } else {
                        Toast.makeText(
                            this,
                            "You don't have internet connection",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } else {
                    // Upload image code
                    if (NetworkUtils.isNetworkAvailable(this)) {

                        val progressDialog = ProgressDialog(this)
                        progressDialog.setMessage("Uploading image, please wait...")
                        progressDialog.setCancelable(false)
                        progressDialog.show()
                        Coroutines.main {
                            try {
                                if (formData!!.enterpriseImagePath.isEmpty()) {
                                    Toast.makeText(
                                        this,
                                        "No image available!",
                                        Toast.LENGTH_SHORT
                                    )
                                        .show()
                                    progressDialog.dismiss()
                                    return@main
                                }

                                val imageBase64 =
                                    fetchImageFromSDCard(formData!!.enterpriseImagePath)
                                if (imageBase64.isEmpty()) {
                                    Toast.makeText(
                                        this,
                                        "Failed to encode image!",
                                        Toast.LENGTH_SHORT
                                    )
                                        .show()
                                    progressDialog.dismiss()
                                    return@main
                                }
                                toast(formData!!.ID.toString())
                                val imageResponse = withContext(Dispatchers.IO) {
                                    RetrofitClient.instance.JsonPostInstallationImage(
                                        "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg==",
                                        ImageUploadModelInstall(
                                            getVersionReturn(),
                                            imageBase64,
                                            formData!!.beneficiaryID,
                                            "png",
                                            formData!!.ID.toString()
                                        )
                                    ).execute()
                                }
                                saveTextLocally(
                                    imageBase64,
                                    "beneficiary_data_image_${formData!!.vendorName}_${formData!!.uuid}.json"
                                )
                                if (imageResponse.isSuccessful) {
                                    val responseBody = imageResponse.body()
                                    if (responseBody != null && responseBody.Table.isNotEmpty() && responseBody.Table[0].statuscode == "200") {
                                        withContext(Dispatchers.IO) {
                                            val loginRequestModel = LoginRequestModel(
                                                Prefs.getString("password"),
                                                true, Prefs.getString("username")
                                            )
                                            val authResponse =
                                                repository.userLoginNewPhase3(
                                                    loginRequestModel
                                                )
                                            if (authResponse != null) {
                                                if (authResponse.BFYD != null && authResponse.BFYD.isNotEmpty()) {
                                                    for (i in authResponse.BFYD) {
                                                        i.isExported = 1
                                                        i.isExportedImage = 1
                                                    }
                                                    repository.saveBeneficaryMaster(authResponse.BFYD)
                                                }
                                                authResponse.InstallationCommission.takeIf { it!!.isNotEmpty() }
                                                    ?.let { list ->
                                                        val installEntities =
                                                            list.map { it.toEntityy() }
                                                        repository.insertInstallmentsList(
                                                            installEntities
                                                        ) // Should accept List<InstallationCommissionEntity>
                                                    }

                                            }
                                        }
                                        AppConstant.imageUploadedOrNot = 1
                                        Toast.makeText(
                                            this,
                                            "Image uploaded successfully!",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        finish()
                                    } else {
                                        Toast.makeText(
                                            this,
                                            responseBody!!.Table[0].msg,
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                } else {
                                    Toast.makeText(
                                        this,
                                        "Image upload failed!",
                                        Toast.LENGTH_SHORT
                                    )
                                        .show()
                                }
                            } catch (e: Exception) {
                                Toast.makeText(
                                    this,
                                    "Error: ${e.message}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } finally {
                                progressDialog.dismiss()
                            }
                        }
                    } else {
                        Toast.makeText(
                            this,
                            "You don't have internet connection",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
        binding.updateData.setOnClickListener {
            if (binding.editMonthlySavedAmount.text.toString() == "" || binding.editMonthlySavedAmount.text.toString() == null) {
                showErrorUpdate(
                    binding.layoutMonthlySavedAmount,
                    "Please enter monthly saved amount"
                )
//                toast("Please enter monthly saved amount")
            } else {
                val dynamicNames = getDynamicFieldValues()
                val form = InstalltionEntity(
                    uuid = uuid,
                    installationDate = binding.editInstallationDate.text.toString(),
                    vendorName = binding.editVendorName.text?.toString(),
                    commissioningDate = binding.editCommissioningDate.text.toString(),
                    trainingDate = binding.editTrainingDate.text.toString(),
                    ghgEmission = binding.editGHGEmission.text.toString(),
                    womenCount = binding.editWomenCount.text.toString(),
                    inverterName = binding.editInverterName.text?.toString(),
                    inverterWarranty = binding.editInverterWarranty.text?.toString(),
                    batteryName = binding.editBatteryName.text?.toString(),
                    batteryWarranty = binding.editBatteryWarranty.text?.toString(),
                    solarName = binding.editSolarName.text?.toString(),
                    solarWarranty = binding.editSolarWarranty.text?.toString(),
                    vfbMotorName = binding.editvfgmotorName.text?.toString(),
                    vfbWarranty = binding.editvfbWarranty.text?.toString(),
                    maintenanceDue = binding.editMaintenanceDue.text.toString(),
                    customerContact = binding.editCustomerContact.text.toString(),
                    handoverDate = binding.editHandoverDate.text.toString(),
                    recordDate = SimpleDateFormat(
                        "yyyy-MM-dd HH:mm:ss", Locale.getDefault()
                    ).format(Date()),
                    isExported = 1,
                    beneficiaryID = beneficiaryuuid,
                    enterpriseImagePath = adarImageName,
                    NoofWomenEntrepreneurs = binding.numberInput.text.toString(),
                    NameofWomenEntrepreneurs = dynamicNames,
                    isExportedImage = 1,
                    NameofLocalProvider = binding.editLocalInstallerName.text.toString(),
                    Latitude = stringLatitude,
                    Longitude = stringLatitude,
                    Location = binding.tvLocation.text.toString(),
                    ID = formData!!.ID,
                    MonthlyAmountSaved = binding.editMonthlySavedAmount.text.toString(),
                    UpdatedBy = Prefs.getString("userId"),
                    EnterpriseImagePathRoot = "",
                    SolarPowerVInstalledkw = binding.editCapacityInstalled.text.toString()


                )
                Coroutines.main {
                    repository.insertInstallment(form)

                }
                val confirmationDialog = AlertDialog.Builder(this@InstallationFormActivity)
                    .setTitle("Confirm Upload")
                    .setMessage("Once uploaded, you won't be able to change the information. Do you want to proceed?")
                    .setPositiveButton("Yes") { dialog, _ ->
                        dialog.dismiss() // Optional: close the dialog


                        lifecycleScope.launch {

                            val uploadJson = createInstallationJsonOrNull1(form)
                            Log.d("UploadJSON", uploadJson.toString())
                            if (NetworkUtils.isNetworkAvailable(this@InstallationFormActivity)) {
                                try {
                                    DialogUtilNew.displayProgress(
                                        this@InstallationFormActivity,
                                        "Please wait, Data is uploading..."
                                    )

                                    val response = repository.uploadInstallmentData(uploadJson!!)

                                    if (response.data != null && response.data.success) {

                                        DialogUtilNew.stopProgressDisplayNew(
                                            this@InstallationFormActivity, ""
                                        )
                                        toast(response.data.message)
                                        finish()
                                    } else {
                                        toast(response.data?.message ?: "Upload failed.")
                                        DialogUtilNew.stopProgressDisplay()
                                    }

                                } catch (e: ApiException) {
                                    toast(e.message ?: "API Error")
                                    DialogUtilNew.stopProgressDisplay()
                                } catch (e: NoInternetException) {
                                    toast(e.message ?: "No internet")
                                    DialogUtilNew.stopProgressDisplay()
                                } catch (e: Exception) {
                                    toast("Error in calling upload data")
                                    DialogUtilNew.stopProgressDisplay()
                                }
                            } else {
                                Toast.makeText(
                                    this@InstallationFormActivity,
                                    "You don't have internet connection, data saved locally.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }

                    }
                    .setNegativeButton("Cancel") { dialog, _ ->
                        dialog.dismiss() // explicitly dismiss on cancel
                    }
                    .create()

                confirmationDialog.setCancelable(false) // disable back button
                confirmationDialog.setCanceledOnTouchOutside(false) // disable outside touch
                confirmationDialog.show()


            }
        }
        lifecycleScope.launch {
            formData = repository.getAllInstallnmentData(beneficiaryuuid)
            if (formData != null) {
                populateForm(formData!!)

//                adarImageName =fetchImageFromSDCard(formData.EnterpriseImagePath)


                if (formData?.isExported == 1) {
                    if (!formData!!.EnterpriseImagePathRoot.isNullOrEmpty()) {

                        Glide.with(this@InstallationFormActivity)
                            .load(formData!!.EnterpriseImagePathRoot)
                            .placeholder(R.drawable.camera_alt_70) // optional // optional
                            .into(binding.imvGeoTagDisplay)
                    }

                    disableAllInstallationForm()
                } else {
                    if (formData!!.enterpriseImagePath != "") {
                        adarImageName = formData!!.enterpriseImagePath
                        binding.imvGeoTagDisplay.setImageBitmap(fetchImageBase64(formData!!.enterpriseImagePath))
                    }
                }
            }
        }
        getVersion()
        binding.imvGeoTagDisplay.setOnClickListener {
            takePicture1(0)
        }
        binding.editMaintenanceDue.isEnabled = false
        binding.editMaintenanceDue.isFocusable = false
        binding.editMaintenanceDue.isClickable = false
        setupCapacityInstalledWatcher()
    }
    private fun setupCapacityInstalledWatcher() {

        binding.editCapacityInstalled.filters = arrayOf(
            InputFilter { source, start, end, dest, dstart, dend ->

                val newValue = StringBuilder(dest).apply {
                    replace(dstart, dend, source.subSequence(start, end).toString())
                }.toString()

                if (newValue.isEmpty() ||
                    newValue.matches(Regex("^\\d{0,2}(\\.\\d{0,2})?$"))
                ) {
                    null
                } else {
                    ""
                }
            }
        )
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

    var formData: InstalltionEntity? = null
    private fun takePicture1(imageNumber: Int) {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        val file = createFile()
        fileNameOld = file.name
        fileName = file.name
        Log.e("", "takePicture1 fileName: $fileName")
        Log.e("", "takePicture1 fileNameOld: $fileNameOld")
        val uri = FileProvider.getUriForFile(
            this@InstallationFormActivity, "${this.packageName}.fileprovider", file
        )
        when (imageNumber) {
            CAMERA_REQUEST_CODE -> {
                intent.putExtra(MediaStore.EXTRA_OUTPUT, uri)
                startActivityForResult(intent, CAMERA_REQUEST_CODE)
            }


        }
    }

    var fileName: String = ""
    var fileNameOld: String = ""
    private var mCurrentPhotoPath: String? = null

    @Throws(IOException::class)
    private fun createFile(): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val uuid = UUID.randomUUID().toString().substring(0, 8)

        val finalName = "IMG_FE_${timeStamp}_${uuid}.JPG"

        fileName = finalName
        fileNameOld = finalName

        Log.e("FILE_NAME", "createFile fileName: $fileName")

        val storageDir: File? = getExternalFilesDir(Environment.DIRECTORY_PICTURES)

        return File.createTempFile(
            "IMG_FE_${timeStamp}_${uuid}_",  // prefix
            ".JPG",
            storageDir
        ).apply {
            mCurrentPhotoPath = absolutePath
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


    private fun setupWarrantyFieldTriggers() {
        binding.editInverterName.addTextChangedListener {
            binding.layoutInverterWarranty.visibility =
                if (!it.isNullOrBlank()) View.VISIBLE else View.GONE
        }

        binding.editBatteryName.addTextChangedListener {
            binding.layoutBatteryWarranty.visibility =
                if (!it.isNullOrBlank()) View.VISIBLE else View.GONE
        }

        binding.editSolarName.addTextChangedListener {
            binding.layoutSolarWarranty.visibility =
                if (!it.isNullOrBlank()) View.VISIBLE else View.GONE
        }
        binding.editvfgmotorName.addTextChangedListener {
            binding.layoutvfbWarranty.visibility =
                if (!it.isNullOrBlank()) View.VISIBLE else View.GONE
        }
    }

    private fun setupDatePickers() {
        binding.editInstallationDate.setOnClickListener {
            showDatePickerInstalling(maxDate = System.currentTimeMillis()) { date ->
                binding.editInstallationDate.setText(date)
                binding.layoutVendorName.visibility = View.VISIBLE
                binding.editCommissioningDate.setText("")

                // Calculate maintenance due date (1 year later)
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val installDate = sdf.parse(date)

                val oneYearLater = Calendar.getInstance().apply {
                    time = installDate!!
                    add(Calendar.YEAR, 1)
                }

                val maintenanceDueDate = sdf.format(oneYearLater.time)
                binding.editMaintenanceDue.setText(maintenanceDueDate)
                binding.editMaintenanceDue.isEnabled = false
                binding.editMaintenanceDue.isFocusable = false
                binding.editMaintenanceDue.isClickable = false
            }
        }


        binding.editCommissioningDate.setOnClickListener {
            showCommissioningDatePicker { selectedDate ->
                binding.editCommissioningDate.setText(selectedDate)
            }
        }

        binding.editTrainingDate.setOnClickListener {
            showDatePicker { date -> binding.editTrainingDate.setText(date) }
        }

        binding.editHandoverDate.setOnClickListener {
            showDatePicker { date -> binding.editHandoverDate.setText(date) }
        }
    }

    private fun showDatePickerInstalling(
        maxDate: Long? = null,  // ✅ Optional max date
        onDateSelected: (String) -> Unit
    ) {
        val today = Calendar.getInstance()
        val year = today.get(Calendar.YEAR)
        val month = today.get(Calendar.MONTH)
        val day = today.get(Calendar.DAY_OF_MONTH)

        val datePickerDialog = DatePickerDialog(
            this,
            { _, y, m, d ->
                val selectedDate = Calendar.getInstance().apply {
                    set(y, m, d)
                }
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                onDateSelected(sdf.format(selectedDate.time))
            },
            year,
            month,
            day
        )

        // ✅ DISABLE FUTURE DATES
        maxDate?.let {
            datePickerDialog.datePicker.maxDate = it  // Today only
        }

        datePickerDialog.show()
    }

    private fun showDatePicker(onDateSelected: (String) -> Unit) {
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        DatePickerDialog(this, { _, y, m, d ->
            val selectedDate = Calendar.getInstance().apply { set(y, m, d) }
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            onDateSelected(sdf.format(selectedDate.time))
        }, year, month, day).show()
    }

    private fun showCommissioningDatePicker(onDateSelected: (String) -> Unit) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        // Parse installation date from EditText
        val installationDateStr = binding.editInstallationDate.text.toString()

        if (installationDateStr.isEmpty()) {
            Toast.makeText(this, "Please enter installation date first", Toast.LENGTH_SHORT).show()
            return
        }

        val installationCalendar = Calendar.getInstance()
        try {
            val installationDate = sdf.parse(installationDateStr)
            installationCalendar.time = installationDate!!
        } catch (e: Exception) {
            Toast.makeText(this, "Invalid installation date format", Toast.LENGTH_SHORT).show()
            return
        }

        val year = installationCalendar.get(Calendar.YEAR)
        val month = installationCalendar.get(Calendar.MONTH)
        val day = installationCalendar.get(Calendar.DAY_OF_MONTH)

        val datePickerDialog = DatePickerDialog(this, { _, y, m, d ->
            val selectedCalendar = Calendar.getInstance().apply { set(y, m, d) }
            onDateSelected(sdf.format(selectedCalendar.time))
        }, year, month, day)

        // ✅ Commissioning date installation date se pehle nahi ho sakti
        datePickerDialog.datePicker.minDate = installationCalendar.timeInMillis

        // ✅ (Optional) Commissioning date future mein bhi nahi honi chahiye
//        datePickerDialog.datePicker.maxDate = System.currentTimeMillis()

        datePickerDialog.show()
    }

    private fun setupDynamicFieldVisibility() {
        // Show Vendor Name when Installation Date is filled
        binding.editInstallationDate.doAfterTextChanged {
            binding.layoutVendorName.isVisible = !it.isNullOrBlank()
        }

    }

    //    private fun validateForm(): Boolean {
//        if (binding.editInstallationDate.text.isNullOrBlank()) {
//            toast("Please select Date of Installation")
//            return false
//        }
//
//        if (binding.editVendorName.text.isNullOrBlank()) {
//            toast("Please enter Vendor Name")
//            return false
//        }
//        if (binding.editLocalInstallerName.text.isNullOrBlank()) {
//            toast("Please enter Local Installer Name")
//            return false
//        }
//
//        if (binding.editCommissioningDate.text.isNullOrBlank()) {
//            toast("Please select Date of Commissioning")
//            return false
//        }
//
//        if (binding.editTrainingDate.text.isNullOrBlank()) {
//            toast("Please select Date of Training")
//            return false
//        }
//
////        if (binding.editGHGEmission.text.isNullOrBlank()) {
////            toast("Please enter GHG Emission Offset")
////            return false
////        }
//
//        if (binding.editWomenCount.text.isNullOrBlank()) {
//            toast("Please enter number of SHG women benefited")
//            return false
//        }
//        if (binding.editMonthlySavedAmount.text.isNullOrBlank()) {
//            toast("Please enter monthly saved amount")
//            return false
//        }
//
//        if (binding.editMaintenanceDue.text.isNullOrBlank()) {
//            toast("Please enter Annual Maintenance Due")
//            return false
//        }
//
//        if (binding.editCustomerContact.text.isNullOrBlank()) {
//            toast("Please enter Customer Service Contact")
//            return false
//        }
//
//        if (binding.editHandoverDate.text.isNullOrBlank()) {
//            toast("Please select Handover Form Completion Date")
//            return false
//        }
//
//        if (adarImageName.isBlank()) {
//            Toast.makeText(this, "Please attach a photo", Toast.LENGTH_SHORT).show()
//            return false
//        }
//
//        // ✅ Validate dynamic fields based on women count
//        val expectedCountText = binding.numberInput.text.toString().trim()
//
//        if (expectedCountText.isEmpty()) {
//            // If count is not entered, skip validation (optional field)
//            return true
//        }
//
//        val expectedCount = expectedCountText.toIntOrNull()
//
//        if (expectedCount == null || expectedCount <= 0) {
//            toast("Please enter a valid number of women entrepreneurs")
//            return false
//        }
//
//        val dynamicContainer = binding.dynamicFieldsContainer
//        var actualCount = 0
//
//        for (i in 1..expectedCount) {
//            val editText = dynamicContainer.findViewWithTag<TextInputEditText>("dynamicEditText$i")
//            val inputLayout = editText?.parent?.parent as? TextInputLayout
//
//            val text = editText?.text?.toString()?.trim() ?: ""
//
//            if (text.isEmpty()) {
//                inputLayout?.error = "Please enter name $i"
//            } else {
//                inputLayout?.error = null
//                actualCount++
//            }
//        }
//
//        if (actualCount != expectedCount) {
//            toast("Please enter exactly $expectedCount names of SHG women")
//            return false
//        }
//
//        return true
//
//
//        return true
//    }
    fun showErrorUpdate(inputLayout: TextInputLayout, message: String) {
        inputLayout.error = message
        inputLayout.isErrorEnabled = true
        inputLayout.requestFocus()

    }

    private fun validateForm(): Boolean {

        var isValid = true

        fun showError(inputLayout: TextInputLayout, message: String) {
            inputLayout.error = message
            inputLayout.isErrorEnabled = true
            isValid = false
        }

        fun clearError(inputLayout: TextInputLayout) {
            inputLayout.error = null
            inputLayout.isErrorEnabled = false
        }

        // 🔹 Installation Date
        if (binding.editInstallationDate.text.isNullOrBlank()) {
            showError(binding.layoutInstallationDate, "Please select Date of Installation")
        } else clearError(binding.layoutInstallationDate)

        // 🔹 Vendor Name
        if (binding.editVendorName.text.isNullOrBlank()) {
            showError(binding.layoutVendorName, "Please enter Vendor Name")
        } else clearError(binding.layoutVendorName)

        // 🔹 Local Installer Name
        if (binding.editLocalInstallerName.text.isNullOrBlank()) {
            showError(binding.layoutLocalInstallerName, "Please enter Local Installer Name")
        } else clearError(binding.layoutLocalInstallerName)

        // 🔹 Commissioning Date
        if (binding.editCommissioningDate.text.isNullOrBlank()) {
            showError(binding.layoutCommissioningDate, "Please select Date of Commissioning")
        } else clearError(binding.layoutCommissioningDate)

        // 🔹 Training Date
        if (binding.editTrainingDate.text.isNullOrBlank()) {
            showError(binding.layoutTrainingDate, "Please select Date of Training")
        } else clearError(binding.layoutTrainingDate)

        // 🔹 SHG Women Count
//        if (binding.editWomenCount.text.isNullOrBlank()) {
//            showError(binding.layoutWomenCount, "Please enter number of SHG women benefited")
//        } else clearError(binding.layoutWomenCount)

        // 🔹 Monthly Saved Amount
        if (binding.editMonthlySavedAmount.text.isNullOrBlank()) {
            showError(binding.layoutMonthlySavedAmount, "Please enter monthly saved amount")
        } else clearError(binding.layoutMonthlySavedAmount)

        if (binding.editCapacityInstalled.text.isNullOrBlank()) {
            showError(
                binding.layoutSolarPVInstaledLayout,
                "Please enter Solar PV capacity installed (kW)"
            )
        } else clearError(binding.layoutSolarPVInstaledLayout)

        // 🔹 Maintenance Due
        if (binding.editMaintenanceDue.text.isNullOrBlank()) {
            showError(binding.layoutMaintenanceDue, "Please enter Annual Maintenance Due")
        } else clearError(binding.layoutMaintenanceDue)

        // 🔹 Customer Contact
        if (binding.editCustomerContact.text.isNullOrBlank()) {
            showError(binding.layoutCustomerContact, "Please enter Customer Service Contact")
        } else clearError(binding.layoutCustomerContact)

        // 🔹 Handover Form Completion Date
        if (binding.editHandoverDate.text.isNullOrBlank()) {
            showError(binding.layoutHandoverDate, "Please select Handover Form Completion Date")
        } else clearError(binding.layoutHandoverDate)


        // 🔹 Photo
        if (adarImageName.isBlank()) {
            Toast.makeText(this, "Please attach a photo", Toast.LENGTH_SHORT).show()
            isValid = false
        }
        if (binding.numberInput.text.isNullOrBlank()) {
            showError(
                binding.numberInputLayout,
                "Please enter No. of Additional Women Entrepreneurs engaged"
            )
        } else clearError(binding.numberInputLayout)
        // 🔹 Dynamic women names validation
       /* val expectedCount = binding.numberInput.text.toString().trim().toIntOrNull() ?: 0
        val dynamicContainer = binding.dynamicFieldsContainer
        var actualCount = 0

        for (i in 1..expectedCount) {
            val editText = dynamicContainer.findViewWithTag<TextInputEditText>("dynamicEditText$i")
            val inputLayout = editText?.parent?.parent as? TextInputLayout
            val text = editText?.text?.toString()?.trim() ?: ""

            if (text.isEmpty()) {
                inputLayout?.error = "Please enter name $i"
                inputLayout?.isErrorEnabled = true
            } else {
                inputLayout?.error = null
                inputLayout?.isErrorEnabled = false
                actualCount++
            }
        }

        if (expectedCount > 0 && actualCount != expectedCount) {
            Toast.makeText(
                this,
                "Please enter exactly $expectedCount names of SHG women",
                Toast.LENGTH_SHORT
            ).show()
            isValid = false
        }*/

        return isValid
    }


    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun saveFormData() {
        if (formData != null) {
            if (formData!!.isExported == 1) {
                val dynamicNames = getDynamicFieldValues()
                val form = InstalltionEntity(
                    uuid = uuid,
                    installationDate = binding.editInstallationDate.text.toString(),
                    vendorName = binding.editVendorName.text?.toString(),
                    commissioningDate = binding.editCommissioningDate.text.toString(),
                    trainingDate = binding.editTrainingDate.text.toString(),
                    ghgEmission = binding.editGHGEmission.text.toString(),
                    womenCount = binding.editWomenCount.text.toString(),
                    inverterName = binding.editInverterName.text?.toString(),
                    inverterWarranty = binding.editInverterWarranty.text?.toString(),
                    batteryName = binding.editBatteryName.text?.toString(),
                    batteryWarranty = binding.editBatteryWarranty.text?.toString(),
                    solarName = binding.editSolarName.text?.toString(),
                    solarWarranty = binding.editSolarWarranty.text?.toString(),
                    vfbMotorName = binding.editvfgmotorName.text?.toString(),
                    vfbWarranty = binding.editvfbWarranty.text?.toString(),
                    maintenanceDue = binding.editMaintenanceDue.text.toString(),
                    customerContact = binding.editCustomerContact.text.toString(),
                    handoverDate = binding.editHandoverDate.text.toString(),
                    recordDate = SimpleDateFormat(
                        "yyyy-MM-dd HH:mm:ss", Locale.getDefault()
                    ).format(Date()),
                    isExported = 1,
                    beneficiaryID = beneficiaryuuid,
                    enterpriseImagePath = adarImageName,
                    NoofWomenEntrepreneurs = binding.numberInput.text.toString(),
                    NameofWomenEntrepreneurs = dynamicNames,
                    isExportedImage = 0,
                    NameofLocalProvider = binding.editLocalInstallerName.text.toString(),
                    Latitude = stringLatitude,
                    Longitude = stringLatitude,
                    Location = binding.tvLocation.text.toString(),
                    ID = formData!!.ID,
                    MonthlyAmountSaved = binding.editMonthlySavedAmount.text.toString(),
                    UpdatedBy = Prefs.getString("userId"),
                    EnterpriseImagePathRoot = "",
                    SolarPowerVInstalledkw = binding.editCapacityInstalled.text.toString()

                )
                Coroutines.main {
                    repository.insertInstallment(form)
                    toast("Form saved locally")
                    finish()
                }
            } else {
                val dynamicNames = getDynamicFieldValues()
                val form = InstalltionEntity(
                    uuid = uuid,
                    installationDate = binding.editInstallationDate.text.toString(),
                    vendorName = binding.editVendorName.text?.toString(),
                    commissioningDate = binding.editCommissioningDate.text.toString(),
                    trainingDate = binding.editTrainingDate.text.toString(),
                    ghgEmission = binding.editGHGEmission.text.toString(),
                    womenCount = binding.editWomenCount.text.toString(),
                    inverterName = binding.editInverterName.text?.toString(),
                    inverterWarranty = binding.editInverterWarranty.text?.toString(),
                    batteryName = binding.editBatteryName.text?.toString(),
                    batteryWarranty = binding.editBatteryWarranty.text?.toString(),
                    solarName = binding.editSolarName.text?.toString(),
                    solarWarranty = binding.editSolarWarranty.text?.toString(),
                    vfbMotorName = binding.editvfgmotorName.text?.toString(),
                    vfbWarranty = binding.editvfbWarranty.text?.toString(),
                    maintenanceDue = binding.editMaintenanceDue.text.toString(),
                    customerContact = binding.editCustomerContact.text.toString(),
                    handoverDate = binding.editHandoverDate.text.toString(),
                    recordDate = SimpleDateFormat(
                        "yyyy-MM-dd HH:mm:ss", Locale.getDefault()
                    ).format(Date()),
                    isExported = 0,
                    beneficiaryID = beneficiaryuuid,
                    enterpriseImagePath = adarImageName,
                    NoofWomenEntrepreneurs = binding.numberInput.text.toString(),
                    NameofWomenEntrepreneurs = dynamicNames,
                    isExportedImage = 0,
                    NameofLocalProvider = binding.editLocalInstallerName.text.toString(),
                    Latitude = stringLatitude,
                    Longitude = stringLatitude,
                    Location = binding.tvLocation.text.toString(),
                    ID = 0,
                    MonthlyAmountSaved = binding.editMonthlySavedAmount.text.toString(),
                    UpdatedBy = Prefs.getString("userId"),
                    EnterpriseImagePathRoot = "",
                    SolarPowerVInstalledkw = binding.editCapacityInstalled.text.toString()

                )
                Coroutines.main {
                    repository.insertInstallment(form)
                    toast("Form saved locally")
                    finish()
                }
            }
        } else {
            val dynamicNames = getDynamicFieldValues()
            val form = InstalltionEntity(
                uuid = uuid,
                installationDate = binding.editInstallationDate.text.toString(),
                vendorName = binding.editVendorName.text?.toString(),
                commissioningDate = binding.editCommissioningDate.text.toString(),
                trainingDate = binding.editTrainingDate.text.toString(),
                ghgEmission = binding.editGHGEmission.text.toString(),
                womenCount = binding.editWomenCount.text.toString(),
                inverterName = binding.editInverterName.text?.toString(),
                inverterWarranty = binding.editInverterWarranty.text?.toString(),
                batteryName = binding.editBatteryName.text?.toString(),
                batteryWarranty = binding.editBatteryWarranty.text?.toString(),
                solarName = binding.editSolarName.text?.toString(),
                solarWarranty = binding.editSolarWarranty.text?.toString(),
                vfbMotorName = binding.editvfgmotorName.text?.toString(),
                vfbWarranty = binding.editvfbWarranty.text?.toString(),
                maintenanceDue = binding.editMaintenanceDue.text.toString(),
                customerContact = binding.editCustomerContact.text.toString(),
                handoverDate = binding.editHandoverDate.text.toString(),
                recordDate = SimpleDateFormat(
                    "yyyy-MM-dd HH:mm:ss", Locale.getDefault()
                ).format(Date()),
                isExported = 0,
                beneficiaryID = beneficiaryuuid,
                enterpriseImagePath = adarImageName,
                NoofWomenEntrepreneurs = binding.numberInput.text.toString(),
                NameofWomenEntrepreneurs = dynamicNames,
                isExportedImage = 0,
                NameofLocalProvider = binding.editLocalInstallerName.text.toString(),
                Latitude = stringLatitude,
                Longitude = stringLatitude,
                Location = binding.tvLocation.text.toString(),
                ID = 0,
                MonthlyAmountSaved = binding.editMonthlySavedAmount.text.toString(),
                UpdatedBy = Prefs.getString("userId"),
                EnterpriseImagePathRoot = "",
                SolarPowerVInstalledkw = binding.editCapacityInstalled.text.toString()


            )
            Coroutines.main {
                repository.insertInstallment(form)
                toast("Form saved locally")
                finish()
            }
        }

        // Save to DB

    }

    private fun populateForm(data: InstalltionEntity) {
        binding.editInstallationDate.setText(data.installationDate)
        binding.editVendorName.setText(data.vendorName)
        binding.editCommissioningDate.setText(data.commissioningDate)
        binding.editTrainingDate.setText(data.trainingDate)
        binding.editGHGEmission.setText(data.ghgEmission)
        binding.editWomenCount.setText(data.womenCount)
        binding.editInverterName.setText(data.inverterName)
        binding.editMonthlySavedAmount.setText(data.MonthlyAmountSaved)
        binding.editInverterWarranty.setText(data.inverterWarranty)
        binding.editBatteryName.setText(data.batteryName)
        binding.editBatteryWarranty.setText(data.batteryWarranty)
        binding.editSolarName.setText(data.solarName)
        binding.editSolarWarranty.setText(data.solarWarranty)
        binding.editvfgmotorName.setText(data.vfbMotorName)
        binding.editvfbWarranty.setText(data.vfbWarranty)
        binding.editMaintenanceDue.setText(data.maintenanceDue)
        binding.editCustomerContact.setText(data.customerContact)
        binding.editHandoverDate.setText(data.handoverDate)
        binding.editCapacityInstalled.setText(data.SolarPowerVInstalledkw)
        if (data.NoofWomenEntrepreneurs != "null") {
            binding.numberInput.setText(data.NoofWomenEntrepreneurs)
            populateDynamicFieldsFromData(data.NameofWomenEntrepreneurs)

        }
        binding.editLocalInstallerName.setText(data.NameofLocalProvider)

        // Conditionally show hidden fields
        binding.layoutVendorName.visibility =
            if (!data.vendorName.isNullOrEmpty()) View.VISIBLE else View.GONE
        binding.layoutInverterWarranty.visibility =
            if (!data.inverterWarranty.isNullOrEmpty()) View.VISIBLE else View.GONE
        binding.layoutBatteryWarranty.visibility =
            if (!data.batteryWarranty.isNullOrEmpty()) View.VISIBLE else View.GONE
        binding.layoutSolarWarranty.visibility =
            if (!data.solarWarranty.isNullOrEmpty()) View.VISIBLE else View.GONE
        binding.layoutvfbWarranty.visibility =
            if (!data.vfbWarranty.isNullOrEmpty()) View.VISIBLE else View.GONE
        if (data.isExported == 1) {
            binding.tvLocation.visibility = View.GONE
        }
    }

    private fun disableAllInstallationForm() {
        // Disable all views inside the layoutInstallationForm
        disableAllViews(binding.layoutInstallationForm, binding.editMonthlySavedAmount)

        // Hide action buttons
        formData?.let { data ->
            if (data.isExportedImage == 1) {
                // ✅ If image is uploaded, hide everything

                if (AppConstant.imageUploadedOrNot == 0) {
                    binding.uploadImage.visibility = View.VISIBLE
                    binding.saveButton.visibility = View.GONE
                    binding.uploadData.visibility = View.GONE
                    binding.updateData.visibility = View.VISIBLE
                    binding.imvGeoTagDisplay.isClickable = true
                    binding.imvGeoTagDisplay.isEnabled = true
                } else if (AppConstant.imageUploadedOrNot == 1) {
                    binding.uploadImage.visibility = View.GONE
                    binding.saveButton.visibility = View.GONE
                    binding.uploadData.visibility = View.GONE
                    binding.updateData.visibility = View.VISIBLE
                    binding.imvGeoTagDisplay.isClickable = false
                    binding.imvGeoTagDisplay.isEnabled = false
                }
            } else if (data.isExported == 1) {
                // ✅ If data is uploaded, hide only the image upload button
                binding.uploadImage.visibility = View.VISIBLE
                binding.saveButton.visibility = View.GONE
                binding.uploadData.visibility = View.GONE
                binding.updateData.visibility = View.GONE
                binding.imvGeoTagDisplay.isClickable = true
                binding.imvGeoTagDisplay.isEnabled = true
            } else if (data.isExported == 1 && data.isExportedImage == 1) {
                // ✅ If data is uploaded, hide only the image upload button
                binding.uploadImage.visibility = View.GONE
                binding.saveButton.visibility = View.GONE
                binding.uploadData.visibility = View.GONE
                binding.updateData.visibility = View.VISIBLE
//                binding.imvGeoTagDisplay.isClickable = true
//                binding.imvGeoTagDisplay.isEnabled = true
                binding.imvGeoTagDisplay.isClickable = true
                binding.imvGeoTagDisplay.isEnabled = true
            } else if (data.isExported == 1 && AppConstant.imageUploadedOrNot == 0) {
                binding.uploadImage.visibility = View.VISIBLE
                binding.saveButton.visibility = View.GONE
                binding.uploadData.visibility = View.GONE
                binding.updateData.visibility = View.GONE
            } else if (data.isExported == 1 && AppConstant.imageUploadedOrNot == 1) {
                binding.uploadImage.visibility = View.GONE
                binding.saveButton.visibility = View.GONE
                binding.uploadData.visibility = View.GONE
                binding.updateData.visibility = View.GONE
            }
        }


    }

    // Recursively disable all views
//    private fun disableAllViews(view: View) {
//        if (view is ViewGroup) {
//            for (i in 0 until view.childCount) {
//                disableAllViews(view.getChildAt(i))
//            }
//        } else {
//            view.isEnabled = false
//            view.isFocusable = false
//            view.isClickable = false
//        }
//    }

    private fun disableAllViews(view: View, exceptionView: View? = null) {
        if (view == exceptionView) return // skip this one

        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                disableAllViews(view.getChildAt(i), exceptionView)
            }
        } else {
            view.isEnabled = false
            view.isFocusable = false
            view.isClickable = false
        }
    }


    private suspend fun createInstallationJsonOrNull(form: InstalltionEntity): JSONObject? {
        val isFormEmpty =
            form.vendorName.isNullOrBlank() && form.installationDate.isBlank() && form.commissioningDate!!.isBlank() && form.trainingDate!!.isBlank() && form.ghgEmission!!.isBlank() && form.womenCount!!.isBlank() && form.inverterName.isNullOrBlank() && form.inverterWarranty.isNullOrBlank() && // also used for WarrantyPeriodInstallation
                    form.batteryName.isNullOrBlank() && form.batteryWarranty.isNullOrBlank() && form.solarName.isNullOrBlank() && form.solarWarranty.isNullOrBlank() && form.vfbMotorName.isNullOrBlank() && form.vfbWarranty.isNullOrBlank() && form.maintenanceDue!!.isBlank() && form.customerContact!!.isBlank() && form.handoverDate!!.isBlank()

        if (isFormEmpty) {
            Toast.makeText(
                this, "Please fill at least one field before uploading.", Toast.LENGTH_SHORT
            ).show()
            return null
        }

        return JSONObject().apply {
            put("BeneficiaryId", form.beneficiaryID)
            put("NameofVendor", form.vendorName ?: JSONObject.NULL)
            put("DateofInstallation", form.installationDate)
            put("DateofCommissioning", form.commissioningDate)
            put("DateofTraining", form.trainingDate)
            put("GHGEmissionYearlyKgs", form.ghgEmission)
            put("Numberofwomenemployed", form.womenCount)

            put("AnnualMaintenanceDue", form.maintenanceDue)
            put("ServiceContact", form.customerContact)
            put("CompletionDate", form.handoverDate)
            put("uuid", form.uuid)
            put("SynDate", getCurrentTimestamp())
            put("IsMobile", 1)
            put("CreatedBy", Prefs.getString("userId"))
            put("InverterWarranty", form.inverterWarranty ?: JSONObject.NULL)
            put("InverterName", form.inverterName ?: JSONObject.NULL)
            put("BatteryName", form.batteryName ?: JSONObject.NULL)
            put("BatteryWarranty", form.batteryWarranty ?: JSONObject.NULL)
            put("SolarName", form.solarName ?: JSONObject.NULL)
            put("SolarWarranty", form.solarWarranty ?: JSONObject.NULL)
            put("VfbMotorName", form.vfbMotorName ?: JSONObject.NULL)
            put("VfbWarranty", form.vfbWarranty ?: JSONObject.NULL)
            put("Version", getVersionReturn())
//            put("EnterpriseImagePath", fetchImageFromSDCard(form.enterpriseImagePath))
            put("NoofWomenEntrepreneurs", form.NoofWomenEntrepreneurs)
            put("NameofWomenEntrepreneurs", form.NameofWomenEntrepreneurs)
            put("NameofLocalProvider", form.NameofLocalProvider)
            put("Latitude", form.Latitude)
            put("Longitude", form.Longitude)
            put("Location", form.Location)
            put("MonthlyAmountSaved", form.MonthlyAmountSaved)
            put("UpdatedBy", form.UpdatedBy)
            put("ID", form.ID)
            put("SolarPowerVInstalledkw", form.SolarPowerVInstalledkw)


        }
    }

    private suspend fun createInstallationJsonOrNull1(form: InstalltionEntity): JSONObject? {


        return JSONObject().apply {

            put("MonthlyAmountSaved", form.MonthlyAmountSaved)
            put("UpdatedBy", form.UpdatedBy)
            put("ID", form.ID)


        }
    }

    private suspend fun fetchImageFromSDCard(imageName: String): String {
        var WorkPhotoBase64 = ""
        var imgFile: File? = null
        val imagesDir: File? =
            applicationContext.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        imgFile = File("$imagesDir/$imageName")

        val compressedImageFile = Compressor.compress(applicationContext, imgFile) {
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

    private fun getCurrentTimestamp(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
        return formatter.format(Date())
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

    var adarImageName = ""
    private val CAMERA_REQUEST_CODE = 0

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode == Activity.RESULT_OK) {
            val bitmap: Bitmap = BitmapFactory.decodeFile(mCurrentPhotoPath)
            val bb = getRotateImage(mCurrentPhotoPath, bitmap)
            dialogPreviewImage(bb!!, CAMERA_REQUEST_CODE)
        }
    }

    private fun fetchImageBase64(imageName: String): Bitmap {
        var bitmapm: Bitmap? = null
        var imgFile: File? = null
        val imagesDir: File? = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        imgFile = File("$imagesDir/$imageName")
        if (imgFile.exists()) {
            bitmapm = BitmapFactory.decodeFile(imgFile.absolutePath)
            val outputStream = ByteArrayOutputStream()
            bitmapm?.compress(Bitmap.CompressFormat.JPEG, 50, outputStream)

        }

        return bitmapm!!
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
                if (ids == CAMERA_REQUEST_CODE) {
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

    private fun addDynamicFields(count: Int) {
        binding.dynamicFieldsContainer.removeAllViews() // clear old fields

        for (i in 1..count) {
            val textInputLayout = TextInputLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = 8.dpToPx()
                }
                hint = "Enter Name $i"
            }

            val editText = TextInputEditText(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                )
                inputType = android.text.InputType.TYPE_CLASS_TEXT
                tag = "dynamicEditText$i"
            }

            textInputLayout.addView(editText)
            binding.dynamicFieldsContainer.addView(textInputLayout)
        }
    }

    // Extension to convert dp to pixels
    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()

    private fun getDynamicFieldValues(): String {
        val enteredNames = mutableListOf<String>()

        // Iterate over each child of the container
        for (i in 0 until binding.dynamicFieldsContainer.childCount) {
            val textInputLayout = binding.dynamicFieldsContainer.getChildAt(i) as? TextInputLayout
            val editText = textInputLayout?.editText
            val text = editText?.text?.toString()?.trim()

            if (!text.isNullOrEmpty()) {
                enteredNames.add(text)
            }
        }

        return enteredNames.joinToString(separator = ",")
    }

    private fun populateDynamicFieldsFromData(existingData: String) {
        // Split the comma-separated data into a list of names
        val names = existingData.split(",").map { it.trim() }.filter { it.isNotEmpty() }

        // Clear any previous dynamic fields
        binding.dynamicFieldsContainer.removeAllViews()

        // Create one field per name and set its value
        for ((index, name) in names.withIndex()) {
            val textInputLayout = TextInputLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = 8.dpToPx()
                }
                hint = "Enter Name ${index + 1}"
            }

            val editText = TextInputEditText(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                inputType = android.text.InputType.TYPE_CLASS_TEXT
                tag = "dynamicEditText${index + 1}"

                setText(name) // set existing name
            }

            textInputLayout.addView(editText)
            binding.dynamicFieldsContainer.addView(textInputLayout)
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
                    contentResolver.insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        contentValues
                    )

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

    fun InstallationCommissionResponse.toEntity(): InstalltionEntity {
        return InstalltionEntity(
            uuid = uuid ?: UUID.randomUUID().toString(),
            installationDate = DateofInstallation,
            vendorName = NameofVendor,
            commissioningDate = DateofCommissioning,
            trainingDate = DateofTraining,
            ghgEmission = GHGEmissionYearlyKgs.toString(),
            womenCount = Numberofwomenemployed.toString(),
            inverterName = InverterName,
            inverterWarranty = InverterWarranty,
            batteryName = BatteryName,
            batteryWarranty = BatteryWarranty,
            solarName = SolarName,
            solarWarranty = SolarWarranty,
            vfbMotorName = VfbMotorName,
            vfbWarranty = VfbWarranty,
            maintenanceDue = AnnualMaintenanceDue ?: "",
            customerContact = ServiceContact,
            handoverDate = CompletionDate,
            recordDate = SynDate ?: dateString,
            isExported = 1, // Marked as synced
            beneficiaryID = BeneficiaryId,
            enterpriseImagePath = adarImageName,
            NoofWomenEntrepreneurs = NoofWomenEntrepreneurs.toString(),
            NameofWomenEntrepreneurs = NameofWomenEntrepreneurs.toString(),
            isExportedImage = 0,
            NameofLocalProvider = NameofLocalProvider.toString(),
            Latitude = Latitude,
            Longitude = Longitude,
            Location = Location,
            ID = ID,
            MonthlyAmountSaved = MonthlyAmountSaved,
            UpdatedBy = UpdatedBy,
            EnterpriseImagePathRoot = EnterpriseImagePathRoot,
            SolarPowerVInstalledkw = binding.editCapacityInstalled.text.toString()

        )
    }

    fun InstallationCommissionResponse.toEntityy(): InstalltionEntity {
        return InstalltionEntity(
            uuid = uuid ?: UUID.randomUUID().toString(),
            installationDate = DateofInstallation,
            vendorName = NameofVendor,
            commissioningDate = DateofCommissioning,
            trainingDate = DateofTraining,
            ghgEmission = GHGEmissionYearlyKgs.toString(),
            womenCount = Numberofwomenemployed.toString(),
            inverterName = InverterName,
            inverterWarranty = InverterWarranty,
            batteryName = BatteryName,
            batteryWarranty = BatteryWarranty,
            solarName = SolarName,
            solarWarranty = SolarWarranty,
            vfbMotorName = VfbMotorName,
            vfbWarranty = VfbWarranty,
            maintenanceDue = AnnualMaintenanceDue ?: "",
            customerContact = ServiceContact,
            handoverDate = CompletionDate,
            recordDate = SynDate ?: dateString,
            isExported = 1, // Marked as synced
            beneficiaryID = BeneficiaryId,
            enterpriseImagePath = adarImageName,
            NoofWomenEntrepreneurs = NoofWomenEntrepreneurs.toString(),
            NameofWomenEntrepreneurs = NameofWomenEntrepreneurs.toString(),
            isExportedImage = 1,
            NameofLocalProvider = NameofLocalProvider.toString(),
            Latitude = Latitude,
            Longitude = Longitude,
            Location = Location,
            ID = ID,
            MonthlyAmountSaved = MonthlyAmountSaved,
            UpdatedBy = UpdatedBy,
            EnterpriseImagePathRoot = EnterpriseImagePathRoot,
            SolarPowerVInstalledkw = binding.editCapacityInstalled.text.toString()
        )
    }

    val date = Date() // or from DB
    val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
    val dateString = formatter.format(date)
}


