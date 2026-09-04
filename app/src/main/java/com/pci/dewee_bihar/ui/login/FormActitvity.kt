/*
package com.pci.dewee_bihar.ui.login

import android.Manifest
import android.annotation.SuppressLint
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
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.drawable.ColorDrawable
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
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.RadioGroup
import android.widget.RelativeLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.core.app.ActivityCompat
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.pci.dewee_bihar.R
import com.pci.dewee_bihar.databinding.ActivityFormBinding
import com.pci.dewee_bihar.ui.data.db.AppDatabase
import com.pci.dewee_bihar.ui.data.network.MyApi
import com.pci.dewee_bihar.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee_bihar.ui.data.network.RetrofitClient
import com.pci.dewee_bihar.ui.data.repositry.Repository
import com.pci.dewee_bihar.ui.refral.AddRefferalSaveModel
import com.pci.dewee_bihar.utill.Coroutines
import com.pci.dewee_bihar.utill.DialogUtil
import com.pci.dewee_bihar.utill.GPSTracker
import com.pci.dewee_bihar.utill.NetworkUtils
import com.pci.dewee_bihar.utill.PermissionUtils
import com.pci.dewee_bihar.utill.SearchableSpinner
import com.pci.dewee_bihar.utill.toast
import com.pixplicity.easyprefs.library.Prefs
import id.zelory.compressor.Compressor
import id.zelory.compressor.constraint.quality
import id.zelory.compressor.constraint.size
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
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
    var addRefferalSaveModel: AddRefferalSaveModel? = null
    var editBenefisheryData: TblBeneficiary? = null
    private lateinit var dataBinder: BeneficiaryDataBinder
    private val languages = listOf("Hindi", "English", "Odisha")
    private var isEditMode = false
    @OptIn(DelicateCoroutinesApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide() // hide the title bar
        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        appDatabase = AppDatabase(this)
        repository = Repository(api, appDatabase)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_form)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.show(WindowInsetsCompat.Type.statusBars())
        insetsController.isAppearanceLightStatusBars = false // false = white icons

        // Fully transparent status bar to see content behind it
        window.statusBarColor = Color.TRANSPARENT

        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars =
            true


        // Adjust top UI element to avoid overlap with status bar
        ViewCompat.setOnApplyWindowInsetsListener(binding!!.mainLayout) { view, insets ->
            val top = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top
            view.setPadding(0, top, 0, 0)
            insets
        }



        binding?.backB?.setOnClickListener {
            finish()
        }

        addRefferalSaveModel = if (intent.hasExtra("referralData")) {
            intent.getSerializableExtra("referralData") as? AddRefferalSaveModel
        } else {
            null
        }
        editBenefisheryData = if (intent.hasExtra("EditData")) {
            intent.getSerializableExtra("EditData") as? TblBeneficiary
        } else {
            null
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
                        this@FormActitvity, stringLatitude.toDouble(), stringLongituide.toDouble()
                    )
                    binding!!.tvLocation.text = addressString
                }

            } else {
                gpsTracker.enableLoc() // Prompt user to enable location if GPS data is invalid
            }
        } else {
            gpsTracker.enableLoc() // Prompt user to enable location if GPS is off
        }
        setupLanguageSpinner()
        Coroutines.main {
            val languageLabel = repository.getUser()
            binding!!.etLangaguge.setSelection(languages.indexOf(languageLabel!!.Language))
        }

        bindSppiner()
        loadBusinessTypeData()
        loadEnterpriseCategoryTypeData()
        loadNatureSpaceData()
        loadTypeOfRelativeData()
        loadSolarInstallationData()
        loadSpaceAvailableData()
        bindStateSpinner()
//        bindDistrictSpinner()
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
        binding!!.etRegisterDate.setOnClickListener {
            val calendar = Calendar.getInstance()

            val datePicker = DatePickerDialog(
                this,
                { _, year, month, dayOfMonth ->
                    val selectedDate = "$year-${String.format("%02d", month + 1)}-${
                        String.format(
                            "%02d", dayOfMonth
                        )
                    }"
                    binding!!.etRegisterDate.setText(selectedDate)
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            )

            // Disable future dates
            datePicker.datePicker.maxDate = System.currentTimeMillis()
            datePicker.show()
        }
        binding!!.saveButton.setOnClickListener {
            if (validateFields()) {
//                val shgMisCode = binding!!.editShgMisCode.text.toString().trim()

                val hasRfFund = getRadioGroupValue(
                    binding!!.radioGroupRfFund, R.id.radioRfYes, R.id.radioRfNo
                )


                val isBankLinked = getRadioGroupValue(
                    binding!!.radioGroupBankLinkage,
                    R.id.radioBankLinkageYes,
                    R.id.radioBankLinkageNo
                )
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
                    NameofGuardian = binding!!.nameofgardiuan.text.toString(),
                    NameofSHG = binding!!.etSHGName.text.toString(),
                    NameofSHGMember = binding!!.pariwarmesadhya.text.toString(),
                    NatureofSpaceId = selectedNatureSpaceId,
                    NatureofSpace_other = binding!!.natureofspaceother.text.toString(),
                    OtherSourceEnergyMachineId = "",
                    Pincode = binding!!.pincode.text.toString().toInt(),
                    PrimaryMobileNo = binding!!.primarymobileno.text.toString(),
                    Selection_RegCode = "",
                    SiteAddress1st = "",
                    SiteAddress2nd = "",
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
                    YNFinancialSupport = if (binding!!.radiogrpFinicailsupport.checkedRadioButtonId == R.id.radiogrp_finicailsupportyes) "Yes" else "No",
                    YNGovtSchemessubsidy = if (binding!!.rgSolarSchemes.checkedRadioButtonId == R.id.rgSolarschemeyes) "Yes" else "No",
                    YNGridconnection = if (binding!!.pasGridConnection.checkedRadioButtonId == R.id.pasGridConnectionyes) "Yes" else "No",
                    YNMotorAppliances = if (binding!!.rgMotorAppliances.checkedRadioButtonId == R.id.motoraplincesyesf) "Yes" else "No",
                    YearOfSHG = binding!!.etshgyear.text.toString(),
                    uuid = uploadUuid,
                    isExported = 0,
                    DGAverageExpense = binding?.avragecapacityofdg?.text.toString(),
                    IfYesTypeofMotor = binding?.typeofMotor?.text.toString(),
                    isExportedImage = 0,
                    ReferralId = reffralid,
                    SHGMember = if (binding!!.radioSHGMember.checkedRadioButtonId == R.id.shgmemberYes) 1 else 0,
                    IfYesSHGMISCode = "",
                    SHGReceivedRFFund = hasRfFund.toString(),
                    SHGReceivedCIFFund = "",
                    RepaymentHappening = "",
                    BankLinkageDone = isBankLinked.toString(),
                    RegisterDate = binding!!.etRegisterDate.text.toString(),
                    YesNoEnterprisePwD = if (binding!!.rgDivyang.checkedRadioButtonId == R.id.rbYes) "Yes"
                    else if (binding!!.rgDivyang.checkedRadioButtonId == R.id.rbNo) "No"
                    else null,

                    MonthlyBusinessRevenue = binding!!.monthlyincomeinput.text?.toString()?.trim()
                        ?.toFloatOrNull(),        // Float?

                    BusinessOperatingHistoryYear = binding!!.spinnerYearBusness.selectedItem?.toString()
                        ?.takeIf { it != "Select year" }?.toIntOrNull(),          // Int?

                    BusinessOperatingHistoryTotalYear = binding!!.etTotalBusinessYears.text?.toString()
                        ?.trim()?.toFloatOrNull(),        // Float?

                    DailyOperatingDays = binding!!.etBusinessDays.text?.toString()?.trim()
                        ?.toIntOrNull(),          // Int? (0–7)

                    DailyOperatingHours = binding!!.etBusinessHours.text?.toString()?.trim()
                        ?.toFloatOrNull(),        // Float?

                    NoofEmployeesRegular = binding!!.etTotalPeople.text?.toString()?.trim()
                        ?.toIntOrNull(),          // Int?

                    NoofPaidEmployees = binding!!.etPaidEmployees.text?.toString()?.trim()
                        ?.toIntOrNull(),          // Int?

                    NoofWomenEmployees = binding!!.etFemaleEmployees.text?.toString()?.trim()
                        ?.toIntOrNull(),
                    EducationalAttainmentId = selectedEducationId,
                    OtherEducationalAttainment = binding!!.etOtherEducation.text.toString(),
                    YesNameofscheme = binding!!.etSchemeName.text.toString(),
                    EnterpriseCategory = selectedEnterpriseCategoryId,
                    EnterpriseCategoryOther = binding!!.inputEnterpriseCategoryOther.text.toString(),
                    LoadEnterprisekW = binding!!.editLoadAssessment.text.toString(),
                    Remarks = binding!!.etRemarks.text.toString()
                )


                GlobalScope.launch(Dispatchers.IO) {
//                    val db = AppDatabase.getDatabase(applicationContext)
//                    db.beneficiaryDao().insertBeneficiary(beneficiary)
                    repository.saveBeneficery(beneficiary)
                    runOnUiThread {
                        Toast.makeText(
                            this@FormActitvity, "Data saved successfully!", Toast.LENGTH_SHORT
                        ).show()
                        finish()
                    }
                }
            }
        }
        binding!!.saveandsyncButton.setOnClickListener {
            Coroutines.main {
                if (validateFields()) {
//                    val shgMisCode = binding!!.editShgMisCode.text.toString().trim()

                    val hasRfFund = getRadioGroupValue(
                        binding!!.radioGroupRfFund, R.id.radioRfYes, R.id.radioRfNo
                    )

//                    val hasCifFund = getRadioGroupValue(
//                        binding!!.radioGroupCifFund,
//                        R.id.radioCifYes,
//                        R.id.radioCifNo
//                    )

//                    val isRepayment = getRadioGroupValue(
//                        binding!!.radioGroupRepayment,
//                        R.id.radioRepaymentYes,
//                        R.id.radioRepaymentNo
//                    )

                    val isBankLinked = getRadioGroupValue(
                        binding!!.radioGroupBankLinkage,
                        R.id.radioBankLinkageYes,
                        R.id.radioBankLinkageNo
                    )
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
                        NameofGuardian = binding!!.nameofgardiuan.text.toString(),
                        NameofSHG = binding!!.etSHGName.text.toString(),
                        NameofSHGMember = binding!!.pariwarmesadhya.text.toString(),
                        NatureofSpaceId = selectedNatureSpaceId,
                        NatureofSpace_other = binding!!.natureofspaceother.text.toString(),
                        OtherSourceEnergyMachineId = "",
                        Pincode = binding!!.pincode.text.toString().toInt(),
                        PrimaryMobileNo = binding!!.primarymobileno.text.toString(),
                        Selection_RegCode = "",
                        SiteAddress1st = "",
                        SiteAddress2nd = "",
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
                        YNFinancialSupport = if (binding!!.radiogrpFinicailsupport.checkedRadioButtonId == R.id.radiogrp_finicailsupportyes) "Yes" else "No",
                        YNGovtSchemessubsidy = if (binding!!.rgSolarSchemes.checkedRadioButtonId == R.id.rgSolarschemeyes) "Yes" else "No",
                        YNGridconnection = if (binding!!.pasGridConnection.checkedRadioButtonId == R.id.pasGridConnectionyes) "Yes" else "No",
                        YNMotorAppliances = if (binding!!.rgMotorAppliances.checkedRadioButtonId == R.id.motoraplincesyesf) "Yes" else "No",
                        YearOfSHG = binding!!.etshgyear.text.toString(),
                        uuid = uploadUuid,
                        isExported = 0,
                        DGAverageExpense = binding?.avragecapacityofdg?.text.toString(),
                        IfYesTypeofMotor = binding?.typeofMotor?.text.toString(),
                        isExportedImage = 0,
                        ReferralId = reffralid,
                        SHGMember = if (binding!!.radioSHGMember.checkedRadioButtonId == R.id.shgmemberYes) 1 else 0,
                        IfYesSHGMISCode = "",
                        SHGReceivedRFFund = hasRfFund.toString(),
                        SHGReceivedCIFFund = "",
                        RepaymentHappening = "",
                        BankLinkageDone = isBankLinked.toString(),
                        RegisterDate = binding!!.etRegisterDate.text.toString(),
                        YesNoEnterprisePwD = if (binding!!.rgDivyang.checkedRadioButtonId == R.id.rbYes) "Yes"
                        else if (binding!!.rgDivyang.checkedRadioButtonId == R.id.rbNo) "No"
                        else null,

                        MonthlyBusinessRevenue = binding!!.monthlyincomeinput.text?.toString()
                            ?.trim()?.toFloatOrNull(),        // Float?

                        BusinessOperatingHistoryYear = binding!!.spinnerYearBusness.selectedItem?.toString()
                            ?.takeIf { it != "Select year" }?.toIntOrNull(),          // Int?

                        BusinessOperatingHistoryTotalYear = binding!!.etTotalBusinessYears.text?.toString()
                            ?.trim()?.toFloatOrNull(),        // Float?

                        DailyOperatingDays = binding!!.etBusinessDays.text?.toString()?.trim()
                            ?.toIntOrNull(),          // Int? (0–7)

                        DailyOperatingHours = binding!!.etBusinessHours.text?.toString()?.trim()
                            ?.toFloatOrNull(),        // Float?

                        NoofEmployeesRegular = binding!!.etTotalPeople.text?.toString()?.trim()
                            ?.toIntOrNull(),          // Int?

                        NoofPaidEmployees = binding!!.etPaidEmployees.text?.toString()?.trim()
                            ?.toIntOrNull(),          // Int?

                        NoofWomenEmployees = binding!!.etFemaleEmployees.text?.toString()?.trim()
                            ?.toIntOrNull(),
                        EducationalAttainmentId = selectedEducationId,
                        OtherEducationalAttainment = binding!!.etOtherEducation.text.toString(),
                        YesNameofscheme = binding!!.etSchemeName.text.toString(),
                        EnterpriseCategory = selectedEnterpriseCategoryId,
                        EnterpriseCategoryOther = binding!!.inputEnterpriseCategoryOther.text.toString(),
                        LoadEnterprisekW = binding!!.editLoadAssessment.text.toString(),
                        Remarks = binding!!.etRemarks.text.toString()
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
                                                            beneficiary.uuid, 1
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
        binding!!.layoutTypeOfMotor.setEndIconOnClickListener {
            Toast.makeText(
                this,
                "Type of Motor( motor name- note  up to 2 digits) in HP",
                Toast.LENGTH_SHORT
            ).show()
        }

        if (addRefferalSaveModel != null) {
            binding!!.nameofowner.setText(addRefferalSaveModel!!.NameofOwner)
            binding!!.primarymobileno.setText(addRefferalSaveModel!!.PrimaryMobileNo)
            reffralid = addRefferalSaveModel!!.ReferralId
            bindDistrictSpinner(preselectedDistrictId = addRefferalSaveModel!!.DistrictId)
        } else {
            bindDistrictSpinner()
            reffralid = 0
        }
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val yearList = mutableListOf<String>()

        yearList.add("Select Year")   // 👈 first item

        for (year in 1900..(currentYear + 1)) {
            yearList.add(year.toString())
        }
        val adapter = ArrayAdapter(
            this, android.R.layout.simple_list_item_1, yearList
        )

        binding!!.spinnerYearBusness.setAdapter(adapter)
        Coroutines.main {
            educationEntityList =
                repository.getEducationList() as ArrayList<EducationalAttainmentEntity>

            educationEntityList!!.add(0, EducationalAttainmentEntity(0, "", "शिक्षा स्तर चुनें"))



            val adapterEducation = ArrayAdapter(
                this, android.R.layout.simple_list_item_1, educationEntityList as ArrayList
            )
            adapter.setDropDownViewResource(android.R.layout.simple_list_item_1)
            binding!!.spinnerEducation.adapter = adapterEducation
            if (editBenefisheryData != null) {
                val position =
                    educationEntityList!!.indexOfFirst { it.EducationalAttainmentId == editBenefisheryData!!.EducationalAttainmentId }
                binding!!.spinnerEducation.setSelection(position)
            }
        }


        binding?.shgNetworkLayout?.visibility = View.GONE
        binding!!.radioSHGMember.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.shgmemberYes -> {
                    binding?.shgNetworkLayout?.visibility = View.VISIBLE
                    clearAllShgFields()
                }

                R.id.shgmemberNo -> {
                    clearAllShgFields()
                    binding?.shgNetworkLayout?.visibility = View.GONE
                }
            }
        }
        if (editBenefisheryData != null) {
            isEditMode = true

            uploadUuid = editBenefisheryData!!.uuid.toString()
            // Text fields
            binding!!.etRegisterDate.setText(editBenefisheryData!!.RegisterDate)

            binding!!.alternatemobileno.setText(editBenefisheryData!!.AlternateMobileNo)

            binding!!.etVillage.setText(editBenefisheryData!!.Village)
            binding!!.pincode.setText(editBenefisheryData!!.Pincode.toString())
            binding!!.primarymobileno.setText(editBenefisheryData!!.PrimaryMobileNo)
            binding!!.nameofenterprise.setText(editBenefisheryData!!.NameofEnterprise)
            binding!!.nameofowner.setText(editBenefisheryData!!.NameofEnterpriseOwner)
            binding!!.nameofgardiuan.setText(editBenefisheryData!!.NameofGuardian)
            binding!!.pariwarmesadhya.setText(editBenefisheryData!!.NameofSHGMember)
            binding!!.typeofenterpriseother.setText(editBenefisheryData!!.EnterpriseBusinId_other)
            binding!!.natureofspaceother.setText(editBenefisheryData!!.NatureofSpace_other)
            binding!!.capacityofdg.setText(editBenefisheryData!!.DGCapacity)
            binding!!.etDieselSet.setText(editBenefisheryData!!.DGYesAverageDailyHours)
            binding!!.etDOB.setText(editBenefisheryData!!.DOB)
            binding!!.tvLocation.text = editBenefisheryData!!.Location
//            binding!!.site1address.setText(editBenefisheryData!!.SiteAddress1st)
//            binding!!.site2address.setText(editBenefisheryData!!.SiteAddress2nd)
            binding!!.spaceAvalibleArea.setText(editBenefisheryData!!.SpaceAvailable_Area)
            binding!!.avragecapacityofdg.setText(editBenefisheryData!!.DGAverageExpense)
            binding!!.typeofMotor.setText(editBenefisheryData!!.IfYesTypeofMotor)
            binding!!.seconderymobileno.setText(editBenefisheryData!!.WhatsAppMobileNo)
            binding!!.editLoadAssessment.setText(editBenefisheryData!!.LoadEnterprisekW)
            binding!!.etRemarks.setText(editBenefisheryData!!.Remarks)


            // new feild
            binding!!.monthlyincomeinput.setText(
                editBenefisheryData?.MonthlyBusinessRevenue?.toString() ?: ""
            )

            binding!!.etTotalBusinessYears.setText(
                editBenefisheryData?.BusinessOperatingHistoryTotalYear?.toInt()?.toString() ?: ""
            )

            binding!!.etBusinessDays.setText(
                editBenefisheryData?.DailyOperatingDays?.toString() ?: ""
            )

            binding!!.etBusinessHours.setText(
                editBenefisheryData?.DailyOperatingHours?.toString() ?: ""
            )

            binding!!.etTotalPeople.setText(
                editBenefisheryData?.NoofEmployeesRegular?.toString() ?: ""
            )

            binding!!.etPaidEmployees.setText(
                editBenefisheryData?.NoofPaidEmployees?.toString() ?: ""
            )

            binding!!.etFemaleEmployees.setText(
                editBenefisheryData?.NoofWomenEmployees?.toString() ?: ""
            )
//            binding!!.spinnerEducation.setSelection((editBenefisheryData?.EducationalAttainmentId!!+1))

            if (editBenefisheryData!!.EducationalAttainmentId == 13) {
                binding!!.etOtherEducation.setText(editBenefisheryData!!.OtherEducationalAttainment)
                binding!!.etOtherEducation.visibility = View.VISIBLE
            }
            when (editBenefisheryData?.YesNoEnterprisePwD) {
                "Yes" -> binding!!.rgDivyang.check(R.id.rbYes)
                "No" -> binding!!.rgDivyang.check(R.id.rbNo)
                else -> binding!!.rgDivyang.clearCheck()
            }


// -------------------- BUSINESS START YEAR SPINNER --------------------
            editBenefisheryData?.BusinessOperatingHistoryYear?.let { year ->
                val position = yearList.indexOf(year.toString())
                if (position >= 0) {
                    binding!!.spinnerYearBusness.setSelection(position)
                }
            }


            // old one

            // Gender radio buttons
            if (editBenefisheryData!!.EnterpriseOwner_Gender == "Male") {
                binding!!.radioGroupGender.check(R.id.male)
            } else {
                binding!!.radioGroupGender.check(R.id.female)
            }

            if (editBenefisheryData!!.Guardian_Gender == "Male") {
                binding!!.radioGroupGenderGardian.check(R.id.malegar)
            } else {
                binding!!.radioGroupGenderGardian.check(R.id.femalegar)
            }

            // Yes/No radio groups
            if (editBenefisheryData!!.YNDieselGenerator == "Yes") binding!!.diselUpuog.check(R.id.diselUpuogYes)
            else binding!!.diselUpuog.check(R.id.diselUpuogNo)

            if (editBenefisheryData!!.YNFinancialSupport == "Yes") binding!!.radiogrpFinicailsupport.check(
                R.id.radiogrp_finicailsupportyes
            )
            else binding!!.radiogrpFinicailsupport.check(R.id.radiogrpfinicailsupportno)

            if (editBenefisheryData!!.YNGovtSchemessubsidy == "Yes") {
                binding!!.rgSolarSchemes.check(
                    R.id.rgSolarschemeyes
                )
                binding!!.tilSchemeName.visibility = View.VISIBLE
                binding!!.etSchemeName.setText(editBenefisheryData!!.YesNameofscheme)

            } else {
                binding!!.rgSolarSchemes.check(R.id.rgSolarschemeno)
                binding!!.tilSchemeName.visibility = View.GONE
            }

            if (editBenefisheryData!!.YNGridconnection == "Yes") binding!!.pasGridConnection.check(R.id.pasGridConnectionyes)
            else binding!!.pasGridConnection.check(R.id.pasGridConnectionno)

            if (editBenefisheryData!!.YNMotorAppliances == "Yes") binding!!.rgMotorAppliances.check(
                R.id.motoraplincesyesf
            )
            else binding!!.rgMotorAppliances.check(R.id.motoraplincesno)

            // SHG Member
            if (editBenefisheryData!!.SHGMember == 1) {

                binding!!.radioSHGMember.check(R.id.shgmemberYes)
                binding!!.etCLFName.setText(editBenefisheryData!!.CLF.toString())
                binding!!.etSHGName.setText(editBenefisheryData!!.NameofSHG.toString())
                binding!!.etVOName.setText(editBenefisheryData!!.VO.toString())
                binding!!.etshgyear.setText(editBenefisheryData!!.YearOfSHG.toString())
//                binding!!.editShgMisCode.setText(editBenefisheryData!!.IfYesSHGMISCode)
                if (editBenefisheryData!!.SHGReceivedRFFund == "Yes") binding!!.radioGroupRfFund.check(
                    R.id.radioRfYes
                )
                else binding!!.radioGroupRfFund.check(R.id.radioRfNo)
//                if (editBenefisheryData!!.SHGReceivedCIFFund == "Yes")
//                    binding!!.radioGroupCifFund.check(R.id.radioCifYes)
//                else
//                    binding!!.radioGroupCifFund.check(R.id.radioCifNo)
//                if (editBenefisheryData!!.RepaymentHappening == "Yes")
//                    binding!!.radioGroupRepayment.check(R.id.radioRepaymentYes)
//                else
//                    binding!!.radioGroupRepayment.check(R.id.radioRepaymentNo)
                if (editBenefisheryData!!.BankLinkageDone == "Yes") binding!!.radioGroupBankLinkage.check(
                    R.id.radioBankLinkageYes
                )
                else binding!!.radioGroupBankLinkage.check(R.id.radioBankLinkageNo)
            } else binding!!.radioSHGMember.check(R.id.shgmemberNo)

//            // Dropdowns / Spinners (set selected values)
//            selectedStateId = editBenefisheryData!!.StateId
            selectedDistrictId = editBenefisheryData!!.DistrictId!!
            selectedBlockId = editBenefisheryData!!.BlockId!!
            selectedGPId = editBenefisheryData!!.GPId!!
            stringLatitude = editBenefisheryData!!.Latitude.toString()
            stringLongituide = editBenefisheryData!!.Longitude.toString()
            if (editBenefisheryData!!.PrimaryMobileNo == editBenefisheryData!!.WhatsAppMobileNo) {
                binding!!.checkprimaryorwhatsp.isChecked = true
                binding!!.seconderymobileno.isEnabled = false
            } else {
                binding!!.checkprimaryorwhatsp.isChecked = false
                binding!!.seconderymobileno.isEnabled = true
            }
            adarImageName = editBenefisheryData!!.EnterprisePhotoPath.toString()
            reffralid = editBenefisheryData!!.ReferralId
            binding!!.imvGeoTagDisplay.setImageBitmap(fetchImageBase64(editBenefisheryData!!.EnterprisePhotoPath.toString()))
        } else {
            uploadUuid = UUID.randomUUID().toString()
        }
        binding!!.imgInfoMonthlyIncome.setOnClickListener {
            AlertDialog.Builder(this).setTitle("मासिक कुल बिक्री / Monthly Business Revenue ")
                .setMessage(
                    "• अगर आपको सही रूपए का पक्का पता नहीं है, तो कृपया एक अनुमान बताएं।\n" + "[फील्ड स्टाफ: सबसे हाल ही में पूरे हुए महीने के बारे में पूछें]\n" + "(जैसे, अगर नवंबर में इंटरव्यू ले रहे हैं, तो अक्टूबर के बारे में पूछें)\n\n" + "• अगर उत्तरदाता को उस महीने का याद नहीं है, तो पूछें:\n" + "\"एक आम महीने में, अनुमानित कितनी बिक्री होती है?\"\n\n" + "-----------------------------\n\n" + "• If you are unsure of the exact amount, please provide your best estimate.\n" + "[Field Staff: Ask for the most recently completed month]\n" + "(e.g., if interviewing in November, ask about October)\n\n" + "• If the respondent cannot recall the specific month, ask:\n" + "\"In a typical month, what is the approximate sale?\""
                ).setPositiveButton("ठीक है", null).show()
        }


        binding!!.imgInfoBusinessYears.setOnClickListener {
            AlertDialog.Builder(this).setTitle("रोज़ाना काम के घंटे / Daily Operating Hours")
                .setMessage(

                    "a) पिछले 7 दिनों में आपका यह बिज़नेस कितने दिन खुला या संचालित रहा है?\n" + "जवाब: दिन (0–7) _______\n\n" +

                            "b) जिन दिनों यह बिज़नेस चालू या संचालित रहता है, उन दिनों यह आम तौर पर रोज़ कितने घंटे खुला रहता है? \n" + "जवाब: घंटे प्रति दिन _______\n\n" +

                            "[ फील्ड स्टाफ़: अगर घंटे हर दिन अलग-अलग होते हैं, तो चालू दिनों का औसत पूछें ]\n" + "[ घंटे दशमलव में भी स्वीकार करें (जैसे 8.5, 2.5, 4.5 घंटे) ]\n\n" +


                            "a) During the last 7 days, for how many days was this business operational?\n" + "Response: Days (0–7) _______\n\n" +

                            "b) On the days when this business operates, how many hours per day is it typically open?\n" + "Response: Hours per day _______\n\n" +

                            "[ Field Staff: If hours vary by day, ask for average across operating days ]\n" + "[ Accept fractional hours (e.g., 8.5, 2.5, 4.5 hours) ]"
                ).setPositiveButton("ठीक है", null).show()
        }
        binding!!.imgInfoBusnessOpratingyear.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("बिज़नेस ऑपरेटिंग हिस्ट्री / Business Operating History").setMessage(
                    "a)आपने यह बिज़नेस किस साल में शुरू किया था?\n" + "जवाब: साल (YYYY फॉर्मेट) _______\n\n" +

                            "b) पिछले कितने वर्षों (कुल) से आप अपना बिज़नेस चला रहे हैं ?\n" + "जवाब: केवल कुल साल _______\n" + "(वर्तमान साल और इस साल के महीनों को शामिल न करें)\n\n" +


                            "a) In which year did you start operating this business?\n" + "Response: Year (YYYY format) _______\n\n" +

                            "b) How many complete years has this business been operating?\n" + "Response: ______ years\n" + "(Consider only complete years, not the present year or months)"
                ).setPositiveButton("ठीक है", null).show()
        }
        binding!!.imgEducationInfo.setOnClickListener {
            AlertDialog.Builder(this).setTitle("शैक्षिक योग्यता/Educational Attainment").setMessage(
                "“पूरी की” का मतलब है कि आपने वह स्तर पूरा कर लिया है और आपको सर्टिफिकेट मिला है या आप अगले स्तर पर चले गए हैं।\n\n" +

                        "What is the highest level of education you have completed?\n" + "By \"completed,\" we mean you finished that level and received a certificate or moved to the next level."
            ).setPositiveButton("ठीक है", null).show()
        }
        binding!!.imgInfoKarmchari.setOnClickListener {
            AlertDialog.Builder(this).setTitle("कर्मचारियों की संख्या / Number of Employees")
                .setMessage(

                    "a) अभी इस बिज़नेस में आपको मिला कर और कितने लोग काम करते हैं?\n" + "जवाब: कुल नियमित कर्मचारी _______\n\n" +

                            "b) इन कर्मचारियों में से कितने लोगों को सैलरी मिलती है (आपको छोड़कर)?  \n" + "जवाब: सैलरी पाने वाले कुल कर्मचारी _______\n\n" +

                            "c) सैलरी पाने वाले कर्मचारियों में से कितनी महिलाएं हैं?\n" + "जवाब: कुल महिला कर्मचारी _______\n\n" +

                            "(कभी-कभी काम करने वालों को अपने जवाब में शामिल न करें)\n\n" +


                            "a) How many people are currently working in this business, including yourself?\n" + "Response: Total regular employees _______\n\n" +

                            "b) Of these workers, how many are paid employees (excluding yourself)?\n" + "Response: Total paid employees _______\n\n" +

                            "c) Of the paid employees, how many are women?\n" + "Response: Total women employees _______"
                ).setPositiveButton("ठीक है", null).show()
        }

        binding!!.spinnerEducation.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>, view: View?, position: Int, id: Long
                ) {

                    if (position == 0) {
                        selectedEducationId = null
                        binding!!.layoutOtherEducation.visibility = View.GONE
                        binding!!.etOtherEducation.setText("")
                        otherEducationText = null
                        return
                    }

                    // Entity index = position - 1
                    val entity = educationEntityList!![position]

                    selectedEducationId = entity.EducationalAttainmentId
                    val selectedText =
                        parent.getItemAtPosition(position) as EducationalAttainmentEntity
                    toast(selectedEducationId.toString())
                    if (selectedText.EducationalAttainmentEng == "अन्य औपचारिक शिक्षा") {
                        binding!!.layoutOtherEducation.visibility = View.VISIBLE
                    } else {
                        binding!!.layoutOtherEducation.visibility = View.GONE
                        binding!!.etOtherEducation.setText("")
                        otherEducationText = null
                    }

                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }


        binding!!.etBusinessHours.addTextChangedListener(object : TextWatcher {

            override fun afterTextChanged(s: Editable?) {
                s ?: return

                val text = s.toString()

                // Allow only one decimal point
                if (text.count { it == '.' } > 1) {
                    s.delete(text.length - 1, text.length)
                    return
                }

                // Allow only 1 digit after decimal
                if (text.contains(".")) {
                    val parts = text.split(".")
                    if (parts.size == 2 && parts[1].length > 1) {
                        s.delete(s.length - 1, s.length)
                    }
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        binding!!.rgSolarSchemes.setOnCheckedChangeListener { _, checkedId ->

            when (checkedId) {

                R.id.rgSolarschemeyes -> {
                    binding!!.tilSchemeName.visibility = View.VISIBLE
                }

                R.id.rgSolarschemeno -> {
                    binding!!.tilSchemeName.visibility = View.GONE
                    binding!!.etSchemeName.text?.clear()
                }
            }
        }

        val currentYearshg = Calendar.getInstance().get(Calendar.YEAR) // Gets current year

        binding!!.etshgyear.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                when {
                    s?.length == 4 -> {
                        try {
                            val year = s.toString().toInt()
                            when {
                                year !in 2004..currentYearshg -> {
                                    binding!!.shgYearLayout.error =
                                        "Year must be between 2005 and $currentYearshg"
                                }

                                else -> binding!!.shgYearLayout.error = null
                            }
                        } catch (e: NumberFormatException) {
                            binding!!.shgYearLayout.error = "Invalid year"
                        }
                    }

                    s?.length ?: 0 > 0 -> {
                        binding!!.shgYearLayout.error = "Year must be 4 digits"
                    }

                    else -> binding!!.shgYearLayout.error = null
                }
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        binding!!.etDieselSet.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                when {
                    s.isNullOrBlank() -> {
                        binding!!.layoutDiselSet.error = null
                    }

                    s.toString().toIntOrNull() == null -> {
                        binding!!.layoutDiselSet.error = "Please enter a valid number"
                    }

                    else -> {
                        try {
                            val hours = s.toString().toInt()
                            when {
                                hours < 0 -> {
                                    binding!!.layoutDiselSet.error = "Hours cannot be negative"
                                }

                                hours > 24 -> {
                                    binding!!.layoutDiselSet.error = "Hours cannot exceed 24"
                                    // Optionally replace with 24
                                    // etDieselSet.setText("24")
                                }

                                else -> {
                                    binding!!.layoutDiselSet.error = null
                                }
                            }
                        } catch (e: NumberFormatException) {
                            binding!!.layoutDiselSet.error = "Invalid input"
                        }
                    }
                }
            }

            override fun afterTextChanged(s: Editable?) {}
        })

    }

    private var cachedJsonArray: JSONArray? = null


    private fun setupLanguageSpinner() {

        val adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_item, languages
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        binding!!.etLangaguge.adapter = adapter

        binding!!.etLangaguge.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {

            override fun onItemSelected(
                parent: AdapterView<*>, view: View?, position: Int, id: Long
            ) {

                val selectedLanguage = languages[position]

                Prefs.putString("language", selectedLanguage)

                dataBinder = BeneficiaryDataBinder(
                    this@FormActitvity, selectedLanguage
                )

                // NO API CALL HERE
                cachedJsonArray?.let {

                    dataBinder.bindDataToForm(it)

                } ?: loadLabelsAndBind(selectedLanguage)
            }

            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
    }

    var educationEntityList: ArrayList<EducationalAttainmentEntity>? = null

    var selectedEducationId: Int? = null
    var otherEducationText: String? = null
    private suspend fun saveApiDataToRoom(
        response: List<Map<String, LanguageLabel>>
    ) {

        val list = mutableListOf<BeneficiaryFieldEntity>()

        response.forEach { map ->

            map.forEach { (key, value) ->

                list.add(
                    BeneficiaryFieldEntity(
                        fieldName = key,
                        englishLabel = value.English ?: "",
                        hindiLabel = value.Hindi ?: "",
                        odishaLabel = value.Odisha ?: "",
                        karnatakLabel = value.Karnatak ?: ""
                    )
                )
            }
        }

        repository.deleteAllFields()

        repository.insertAllFields(list)
    }

    private fun roomDataToJsonArray(
        list: List<BeneficiaryFieldEntity>
    ): JSONArray {

        val jsonArray = JSONArray()

        list.forEach { item ->

            val obj = JSONObject()

            val inner = JSONObject()

            inner.put("English", item.englishLabel)
            inner.put("Hindi", item.hindiLabel)
            inner.put("Odisha", item.odishaLabel)
            inner.put("Karnataka", item.karnatakLabel)

            obj.put(item.fieldName, inner)

            jsonArray.put(obj)
        }

        return jsonArray
    }

    private fun <T> getIndexFromId(
        list: List<T>, selectedId: Int?, getId: (T) -> Int
    ): Int {
        if (selectedId == null) return 0
        val index = list.indexOfFirst { getId(it) == selectedId }
        return if (index >= 0) index + 1 else 0
    }



    private fun loadLabelsAndBind(selectedLanguage: String) {

        lifecycleScope.launch(Dispatchers.IO) {

            try {

                // INTERNET AVAILABLE
                if (NetworkUtils.isNetworkAvailable(this@FormActitvity)) {

                    val response = repository.getBeneficiaryModel(selectedLanguage)

                    if (response.Success) {

                        // SAVE ROOM
                        saveApiDataToRoom(response.Data)

                        val jsonArray = convertToJsonArray(response.Data)

                        cachedJsonArray = jsonArray

                        withContext(Dispatchers.Main) {

                            dataBinder.bindDataToForm(jsonArray)
                        }

                    } else {

                        loadFromRoom()
                    }

                } else {

                    // NO INTERNET
                    loadFromRoom()
                }

            } catch (e: Exception) {

                e.printStackTrace()

                loadFromRoom()
            }
        }
    }

    private suspend fun loadFromRoom() {

        val roomData = repository.getAllFields()

        if (roomData.isNotEmpty()) {

            val jsonArray = roomDataToJsonArray(roomData)

            cachedJsonArray = jsonArray

            withContext(Dispatchers.Main) {

                dataBinder.bindDataToForm(jsonArray)
            }

        } else {

            withContext(Dispatchers.Main) {

                Toast.makeText(
                    this@FormActitvity, "No Offline Data Found", Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // =========================
    // CONVERT API → JSONArray
    // =========================
    private fun convertToJsonArray(
        response: List<Map<String, LanguageLabel>>
    ): JSONArray {

        val jsonArray = JSONArray()

        response.forEach { map ->

            val obj = JSONObject()

            map.forEach { (key, value) ->

                val inner = JSONObject()
                inner.put("Hindi", value.Hindi)
                inner.put("English", value.English)
                inner.put("Odisha", value.Odisha)
                inner.put("Karnataka", value.Karnatak)

                obj.put(key, inner)
            }

            jsonArray.put(obj)
        }

        return jsonArray
    }

    // =========================
    // LOAD FROM LOCAL
    // =========================


    private fun clearAllShgFields() {
        // Clear EditTexts
        binding!!.etCLFName.text?.clear()
        binding!!.etSHGName.text?.clear()
        binding!!.etshgyear.text?.clear()
        binding!!.etVOName.text?.clear()
//        binding!!.editShgMisCode.text?.clear()

        // Clear RadioGroups
        binding!!.radioGroupRfFund.clearCheck()
//        binding!!.radioGroupCifFund.clearCheck()
//        binding!!.radioGroupRepayment.clearCheck()
        binding!!.radioGroupBankLinkage.clearCheck()
    }

    private fun getRadioGroupValue(radioGroup: RadioGroup, yesId: Int, noId: Int): Any? {
        return when (radioGroup.checkedRadioButtonId) {
            yesId -> "Yes"
            noId -> "No"
            else -> JSONObject.NULL
        }
    }

    var reffralid: Int? = 0
    private fun getVersionReturn(): String {
        return try {
            val pInfo = packageManager.getPackageInfo(packageName, 0)
            pInfo.versionName
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
            "Unknown Version"
        }.toString()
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
                s: CharSequence?, start: Int, count: Int, after: Int
            ) {
            }

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    var adarImageName = ""

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == CAMERA_REQUEST_CODE1 && resultCode == Activity.RESULT_OK) {

            if (mCurrentPhotoPath.isNullOrEmpty()) {
                Toast.makeText(this, "Image path is empty", Toast.LENGTH_SHORT).show()
                return
            }

            val bitmap = decodeSampledBitmap(mCurrentPhotoPath!!, 1024, 1024)

            if (bitmap == null) {
                Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show()
                return
            }

            // Fix rotation (VERY IMPORTANT for Realme)
//            val rotatedBitmap = getRotatedBitmap(mCurrentPhotoPath!!, bitmap)

            binding?.imvGeoTagDisplay?.setImageBitmap(bitmap)

            adarImageName = fileName

            saveCompressImageToSDCardNew(bitmap)

            dialogPreviewImage(bitmap, CAMERA_REQUEST_CODE1)
        }
    }

    fun decodeSampledBitmap(path: String, reqWidth: Int, reqHeight: Int): Bitmap? {

        val options = BitmapFactory.Options()
        options.inJustDecodeBounds = true
        BitmapFactory.decodeFile(path, options)

        options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
        options.inJustDecodeBounds = false
        options.inPreferredConfig = Bitmap.Config.RGB_565

        return BitmapFactory.decodeFile(path, options)
    }

    fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {

        val height = options.outHeight
        val width = options.outWidth
        var inSampleSize = 1

        if (height > reqHeight || width > reqWidth) {

            val halfHeight = height / 2
            val halfWidth = width / 2

            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }

        return inSampleSize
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
            this, "${this.packageName}.fileprovider", file!!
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
                    parent: AdapterView<*>, view: View?, position: Int, id: Long
                ) {
                    typeOfbuisnessinstall = if (position == 0) {
                        0
                    } else {
                        businessList[position - 1].BusinessInstallation_Id
                    }

                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }

        if (editBenefisheryData != null) {
            val position =
                businessList.indexOfFirst { it.BusinessInstallation_Id == editBenefisheryData!!.CategoryBusinessInstallationId }
            binding!!.typeOfbuisnessinstall.setSelection(position + 1)
        }
        // Handle selection



        binding?.spinnerNatureOfSpace?.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>, view: View?, position: Int, id: Long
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
    var selectedEnterpriseCategoryId = 0*/
/* private fun loadBusinessTypeData() {

         Coroutines.main {
             val stateList = repository.getAllTypeOfEnterPrise()
             val districtNames =
                 listOf("Select Type Of Enterprise") + stateList.map { it.BusinessTypeInEng }
             val adapter = ArrayAdapter(
                 this@FormActitvity,
                 android.R.layout.simple_spinner_dropdown_item,
                 districtNames
             )
             binding?.spinnerOptions?.adapter = adapter

             binding?.spinnerOptions?.onItemSelectedListener =
                 object : AdapterView.OnItemSelectedListener {
                     override fun onItemSelected(
                         parent: AdapterView<*>,
                         view: View?,
                         position: Int,
                         id: Long
                     ) {
                         if (position == 0) {
                             // "Select Item" selected, hide the additional field
                             binding?.layoutenterprseother?.visibility = View.GONE
                             selectedBusinessId = 0
                         } else {
                             val selectedNatureSpace = stateList[position - 1]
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
             if (addRefferalSaveModel != null) {
                 val position =
                     stateList.indexOfFirst { it.BusinessType_Id - 1 == addRefferalSaveModel!!.TypeofEnterprise }
                 binding!!.spinnerOptions.setSelection(position)
             }
             if (editBenefisheryData != null) {
                 val position =
                     stateList.indexOfFirst { it.BusinessType_Id == editBenefisheryData!!.TypeofEnterpriseBusinId }
                 binding!!.spinnerOptions.setSelection(position + 1)
             }
         }
     }*//*


    private fun loadBusinessTypeData() {
        Coroutines.main {
            val stateList = repository.getAllTypeOfEnterPrise()
            val districtNames =
                listOf("Select Type Of Enterprise") + stateList.map { it.BusinessTypeInEng }

            // ── Show current selection as text on a Button/TextView ──────────
            var currentSelectedName = "Select Type Of Enterprise"

            // Set initial display text
            binding?.spinnerOptions?.text = currentSelectedName

            // ── Open SearchableSpinner on click ──────────────────────────────
            binding?.spinnerOptions?.setOnClickListener {
                SearchableSpinner.show(
                    context = this@FormActitvity,
                    title = "Select Type Of Enterprise",
                    items = districtNames,
                    selectedItem = currentSelectedName
                ) { index, item ->

                    currentSelectedName = item
                    binding?.spinnerOptions?.text = item

                    if (index == 0) {
                        // "Select Type Of Enterprise" selected
                        binding?.layoutenterprseother?.visibility = View.GONE
                        selectedBusinessId = 0
                    } else {
                        val selectedNatureSpace = stateList[index - 1]
                        toast(selectedNatureSpace.BusinessTypeInEng)
                        selectedBusinessId = selectedNatureSpace.BusinessType_Id
                        toast(selectedNatureSpace.BusinessType_Id.toString())

                        val type = selectedNatureSpace.BusinessTypeInEng

                        when (type.lowercase()) {
                            "other", "cowshed / milk / dairy" -> {
                                binding?.layoutenterprseother?.visibility = View.VISIBLE
                                binding?.typeofenterpriseother?.requestFocus()
                            }

                            else -> {
                                binding?.layoutenterprseother?.visibility = View.GONE
                            }
                        }
                    }
                }
            }

            // ── Pre-select for addRefferalSaveModel ───────────────────────────
            if (addRefferalSaveModel != null) {
                val position = stateList.indexOfFirst {
                    it.BusinessType_Id - 1 == addRefferalSaveModel!!.TypeofEnterprise
                }
                if (position >= 0) {
                    val item = districtNames[position]
                    currentSelectedName = item
                    binding?.spinnerOptions?.text = item

                    val selectedNatureSpace = stateList[position - 1]
                    toast(selectedNatureSpace.BusinessTypeInEng)
                    toast(selectedNatureSpace.BusinessType_Id.toString())

                    selectedBusinessId = selectedNatureSpace.BusinessType_Id

                    if (selectedNatureSpace.BusinessTypeInEng.equals("Other", ignoreCase = true)) {
                        binding?.layoutenterprseother?.visibility = View.VISIBLE
                    } else {
                        binding?.layoutenterprseother?.visibility = View.GONE
                    }
                }
            }

            // ── Pre-select for editBenefisheryData ────────────────────────────
            if (editBenefisheryData != null) {
                val position = stateList.indexOfFirst {
                    it.BusinessType_Id == editBenefisheryData!!.TypeofEnterpriseBusinId
                }
                if (position >= 0) {
                    val item = districtNames[position + 1]
                    currentSelectedName = item
                    binding?.spinnerOptions?.text = item

                    val selectedNatureSpace = stateList[position]
                    selectedBusinessId = selectedNatureSpace.BusinessType_Id
                    toast(selectedNatureSpace.BusinessTypeInEng)
                    toast(selectedNatureSpace.BusinessType_Id.toString())
                    val type = selectedNatureSpace.BusinessTypeInEng.trim()

                    if (type in listOf("Other", "Cowshed / Milk / Dairy")) {
                        binding?.layoutenterprseother?.visibility = View.VISIBLE
                        binding?.typeofenterpriseother?.requestFocus()
                    } else {
                        binding?.layoutenterprseother?.visibility = View.GONE
                    }
                }
            }
        }
    }

    private fun loadEnterpriseCategoryTypeData() {
        Coroutines.main {
            val stateList = repository.getAllEnterpriseCategory()
            val districtNames =
                listOf("Select Type Of Enterprise Category") + stateList.map { it.EnterpriseCategoryEng }

            // ── Show current selection as text on a Button/TextView ──────────
            var currentSelectedName: String? = "Select Type Of Enterprise Category"

            // Set initial display text
            binding?.sppinerEnterpriseCategory?.text = currentSelectedName

            // ── Open SearchableSpinner on click ──────────────────────────────
            binding?.sppinerEnterpriseCategory?.setOnClickListener {
                SearchableSpinner.show(
                    context = this@FormActitvity,
                    title = "Select Type Of Enterprise Category",
                    items = districtNames as List<String>,
                    selectedItem = currentSelectedName
                ) { index, item ->

                    currentSelectedName = item
                    binding?.sppinerEnterpriseCategory?.text = item

                    if (index == 0) {
                        // "Select Type Of Enterprise" selected
                        binding?.layoutEnterpriseCategoryOther?.visibility = View.GONE
                        selectedEnterpriseCategoryId = 0
                    } else {
                        val selectedNatureSpace = stateList[index - 1]
                        toast(selectedNatureSpace.EnterpriseCategoryEng.toString())
                        selectedEnterpriseCategoryId = selectedNatureSpace.EnterpriseCategoryId
                        binding?.inputEnterpriseCategoryOther?.setText("")
                        if (selectedNatureSpace.EnterpriseCategoryEng.equals(
                                "Others", ignoreCase = true
                            )
                        ) {
                            // Show the additional input field if "Other" is selected
                            binding?.layoutEnterpriseCategoryOther?.visibility = View.VISIBLE
                            binding?.layoutEnterpriseCategoryOther?.requestFocus()
                        } else {
                            // Hide the additional input field for other selections
                            binding?.layoutEnterpriseCategoryOther?.visibility = View.GONE
                        }
                    }
                }
            }

            // ── Pre-select for addRefferalSaveModel ───────────────────────────

            // ── Pre-select for editBenefisheryData ────────────────────────────
            if (editBenefisheryData != null) {
                val position = stateList.indexOfFirst {
                    it.EnterpriseCategoryId == editBenefisheryData!!.EnterpriseCategory
                }
                toast(editBenefisheryData!!.EnterpriseCategory.toString())

                if (position >= 0) {
                    toast(position.toString())

                    val item = districtNames[position + 1]   // ✅ FIXED
                    currentSelectedName = item
                    binding?.sppinerEnterpriseCategory?.text = item

                    val selectedNatureSpace = stateList[position]
                    selectedEnterpriseCategoryId = selectedNatureSpace.EnterpriseCategoryId

                    if (selectedNatureSpace.EnterpriseCategoryEng.equals(
                            "Others", ignoreCase = true
                        )
                    ) {
                        binding?.layoutEnterpriseCategoryOther?.visibility = View.VISIBLE
                    } else {
                        binding?.layoutEnterpriseCategoryOther?.visibility = View.GONE
                    }
                }
            }
        }
    }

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
                    parent: AdapterView<*>, view: View?, position: Int, id: Long
                ) {
                    if (position == 0) {
                        // "Select Item" selected, hide the additional field
                        binding?.layoutnatureofspaceother?.visibility = View.GONE
                        selectedNatureSpaceId = -1
                    } else {
                        val selectedNatureSpace = natureSpaceList[position - 1]
                        selectedNatureSpaceId = selectedNatureSpace.NatureSpace_Id

                        if (selectedNatureSpace.NatureSpaceInEng.equals(
                                "Other", ignoreCase = true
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
        if (editBenefisheryData != null) {
            val position =
                natureSpaceList.indexOfFirst { it.NatureSpace_Id == editBenefisheryData!!.NatureofSpaceId }
            binding!!.spinnerNatureOfSpace.setSelection(position + 1)
            binding!!.natureofspaceother.setText(editBenefisheryData!!.NatureofSpace_other)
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

//        val adapter =
//            ArrayAdapter(
//                this,
//                android.R.layout.simple_spinner_dropdown_item,
//                typeOfRelativeNames
//            )
//        binding?.typeOfRelation?.adapter = adapter

//        binding?.typeOfRelation?.onItemSelectedListener =
//            object : AdapterView.OnItemSelectedListener {
//                override fun onItemSelected(
//                    parent: AdapterView<*>,
//                    view: View?,
//                    position: Int,
//                    id: Long
//                ) {
//                    if (position > 0) {
//                        val selectedTypeOfRelative = typeOfRelativeList[position - 1]
//                        selectedTypeOfRelativeId = selectedTypeOfRelative.TypeOfRelativeId_pk
//                        println("Selected Type of Relative ID: $selectedTypeOfRelativeId")
//                    }
//                }
//
//                override fun onNothingSelected(parent: AdapterView<*>) {}
//            }
//        if (editBenefisheryData != null) {
//            val position =
//                typeOfRelativeList.indexOfFirst { it.TypeOfRelativeId_pk == editBenefisheryData!!.TypeofRelative }
//            binding!!.typeOfRelation.setSelection(position + 1)
//        }
    }

    private fun loadSolarInstallationData() {
        val inputStream = resources.openRawResource(R.raw.solar_installation)
        val reader = InputStreamReader(inputStream)
        val type = object : TypeToken<List<SolarInstallation>>() {}.type
        solarInstallationList = Gson().fromJson(reader, type)

        val solarInstallationNames =
            listOf("Select Item") + solarInstallationList.map { it.SolarInstallationInEng }

        val adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, solarInstallationNames
        )
        binding?.spinnerSolarInstallation?.adapter = adapter

        binding?.spinnerSolarInstallation?.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>, view: View?, position: Int, id: Long
                ) {
                    if (position > 0) {
                        val selectedSolarInstallation = solarInstallationList[position - 1]
                        selectedSolarInstallationId = selectedSolarInstallation.SolarInstallation_Id
                        println("Selected Solar Installation ID: $selectedSolarInstallationId")
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }
        if (editBenefisheryData != null) {
            val position =
                solarInstallationList.indexOfFirst { it.SolarInstallation_Id == editBenefisheryData!!.SolarInstallationId }
            binding!!.spinnerSolarInstallation.setSelection(position + 1)
//            binding!!.natureofspaceother.setText(editBenefisheryData!!.NatureofSpace_other)
        }
    }

    private fun loadSpaceAvailableData() {
        val inputStream = resources.openRawResource(R.raw.space_available)
        val reader = InputStreamReader(inputStream)
        val type = object : TypeToken<List<SpaceAvailable>>() {}.type
        spaceAvailableList = Gson().fromJson(reader, type)

        val spaceAvailableNames =
            listOf("Select Item") + spaceAvailableList.map { it.SpaceAvailableInEng }

        val adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, spaceAvailableNames
        )
        binding?.spaceAvalibleSppiner?.adapter = adapter

        binding?.spaceAvalibleSppiner?.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>, view: View?, position: Int, id: Long
                ) {
                    if (position > 0) {
                        val selectedSpaceAvailable = spaceAvailableList[position - 1]
                        selectedSpaceAvailableId = selectedSpaceAvailable.SpaceAvailable_Id
                        println("Selected Space Available ID: $selectedSpaceAvailableId")
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>) {}

            }

        if (editBenefisheryData != null) {
            val position =
                spaceAvailableList.indexOfFirst { it.SpaceAvailable_Id == editBenefisheryData!!.SpaceAvailableId }
            binding!!.spaceAvalibleSppiner.setSelection(position + 1)
//            binding!!.natureofspaceother.setText(editBenefisheryData!!.NatureofSpace_other)
        }
    }


    private fun bindStateSpinner() {
        Coroutines.main {
            val stateList = repository.getAllStates()
            val stateNames = stateList.map { it.StateName }

            val adapter =
                ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, stateNames)
            binding!!.etState.adapter = adapter

            binding!!.etState.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>, view: View?, position: Int, id: Long
                ) {
                    val selectedState = stateList[position]
                    selectedStateId = selectedState.StateId_pk
                    println("Selected State ID: $selectedStateId")

                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }

        }
    }

    var districtList: List<District>? = null
    private fun bindDistrictSpinner(preselectedDistrictId: Int? = null) {
        Coroutines.main {
            districtList = repository.getDistrictsByState()
            val districtNames = listOf("Select District") + districtList!!.map { it.DistrictName }

            val adapter =
                ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, districtNames)
            binding!!.etDistrict.adapter = adapter

            // ⚠️ Wait for Spinner layout before selecting
            binding!!.etDistrict.post {
                if (preselectedDistrictId != null) {
                    val index =
                        districtList!!.indexOfFirst { it.DistrictId_pk == preselectedDistrictId }
                    if (index >= 0) {
                        binding!!.etDistrict.setSelection(index + 1, false)
                    }
                }
            }

            binding!!.etDistrict.onItemSelectedListener =
                object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(
                        parent: AdapterView<*>, view: View?, position: Int, id: Long
                    ) {
                        if (position > 0) {
                            val selectedDistrict = districtList!![position - 1]
                            selectedDistrictId = selectedDistrict.DistrictId_pk
                            bindBlockSpinner(selectedDistrictId)
                        }
                    }

                    override fun onNothingSelected(parent: AdapterView<*>) {}
                }
            if (editBenefisheryData != null) {
                binding!!.etDistrict.setSelection(
                    getIndexFromId(districtList!!, selectedDistrictId) { it.DistrictId_pk })
            }
        }
    }

    var blockList: List<Block>? = null

    var gpList: List<GP>? = null

    private fun setUpLocationListener() {
        val fusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(this)
        // for getting the current location update after every 2 seconds with high accuracy
        val locationRequest = LocationRequest().setInterval(2000).setFastestInterval(2000)
            .setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY)
        if (ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION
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
            locationRequest, object : LocationCallback() {
                override fun onLocationResult(locationResult: LocationResult) {
                    super.onLocationResult(locationResult)
                    for (location in locationResult.locations) {
                        if (!isEditMode) {
                            stringLatitude = location.latitude.toString()
                            stringLongituide = location.longitude.toString()
                        }
                        DialogUtil.stopProgressDisplay()
                    }
                    // Few more things we can do here:
                    // For example: Update the location of user on server
                }

            }, Looper.myLooper()
        )
    }


    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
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
                        this, getString(R.string.location_permission_not_granted), Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private suspend fun getFormattedAddress(
        context: Context, latitude: Double, longitude: Double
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
                    ).filter { it.isNotBlank() }.joinToString(", ")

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
            binding!!.imageView5.text = "v$versionString"
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
        }
    }

    private var stringLatitude = ""
    private var stringLongituide = ""
    private val LOCATION_PERMISSION_REQUEST_CODE = 999


    //    private fun takePicture1(imageNumber: Int) {
//        val file = createFile()
//
//        if (file == null || file.absolutePath.isNullOrEmpty()) {
//            Log.e("Camera", "File creation failed.")
//            Toast.makeText(this, "Unable to create file for image.", Toast.LENGTH_SHORT).show()
//            return
//        }
//
//        fileNameOld = file.name
//        fileName = file.name
//
//        Log.d("Camera", "File path: ${file.absolutePath}")
//
//        val uri = FileProvider.getUriForFile(
//            this,
//            "${applicationContext.packageName}.fileprovider",
//            file
//        )
//
//        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
//            putExtra(MediaStore.EXTRA_OUTPUT, uri)
//            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
//        }
//
//        // Grant URI permissions to all camera apps
//        val resInfoList =
//            packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
//        for (resolveInfo in resInfoList) {
//            val packageName = resolveInfo.activityInfo.packageName
//            grantUriPermission(
//                packageName,
//                uri,
//                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION
//            )
//        }
//
//        when (imageNumber) {
//            CAMERA_REQUEST_CODE1 -> startActivityForResult(intent, CAMERA_REQUEST_CODE1)
//        }
//    }
    private fun takePicture1(imageNumber: Int) {

        val file = createFile()

        if (file == null || file.absolutePath.isEmpty()) {
            Log.e("Camera", "File creation failed.")
            Toast.makeText(this, "Unable to create file for image.", Toast.LENGTH_SHORT).show()
            return
        }

        // 🔥 VERY IMPORTANT FIX
        mCurrentPhotoPath = file.absolutePath

        fileNameOld = file.name
        fileName = file.name

        Log.d("Camera", "File path: $mCurrentPhotoPath")

        val uri = FileProvider.getUriForFile(
            this, "${applicationContext.packageName}.fileprovider", file
        )

        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
            putExtra(MediaStore.EXTRA_OUTPUT, uri)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        // Grant URI permissions to all camera apps (important for Realme, Xiaomi, etc.)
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


    //    private fun createFile(): File? {
//        val isExternalStorageAvailable =
//            Environment.getExternalStorageState() == Environment.MEDIA_MOUNTED
//
//        if (!isExternalStorageAvailable) {
//            Log.e("Vsvsv", "External storage not available.")
//            return null
//        }
//
//        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
//        val fileName = "IMG_FE_${timeStamp}.JPG"
//        val storageDir: File? = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
//
//        if (storageDir == null) {
//            Log.e("fgga", "Storage directory is null.")
//            return null
//        }
//
//        if (!storageDir.exists()) {
//            storageDir.mkdirs()
//        }
//
//        return File(storageDir, fileName).apply {
//            mCurrentPhotoPath = absolutePath
//        }
//    }
    private fun createFile(): File? {

        return try {

            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())

            val storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES)

            if (storageDir == null) {
                toast("Storage directory is null")
                return null
            }

            val imageFile = File.createTempFile(
                "JPEG_${timeStamp}_", ".jpg", storageDir
            )

            mCurrentPhotoPath = imageFile.absolutePath

            toast("Created file path: $mCurrentPhotoPath")

            imageFile

        } catch (e: Exception) {
            e.printStackTrace()
            null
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

    //    private fun validateFields(): Boolean {
//        if (binding!!.etRegisterDate.text.isNullOrBlank()) {
//            showToast("Please select Register Date")
//            return false
//        }
//
//        if (binding!!.tvLocation.text.toString().isBlank()) {
//            Toast.makeText(
//                this,
//                "Please select location or turn on gps to capture location",
//                Toast.LENGTH_SHORT
//            ).show()
//            return false
//        } else {
//            binding!!.tvLocation.error = null
//        }
//
//        if (binding!!.etDistrict.selectedItemPosition == 0) {
//            showToast("Please select a District")
//            return false
//        }
//
//        if (binding!!.etBlock.selectedItemPosition == 0) {
//            showToast("Please select a Block")
//            return false
//        }
//
//        if (binding!!.etGrampanchyat.selectedItemPosition == 0) {
//            showToast("Please select a Gram Panchayat")
//            return false
//        }
//
//        if (binding!!.etVillage.text.isNullOrBlank()) {
//            showToast("Village Name is required")
//            return false
//        }
//
//        if (binding!!.radioSHGMember.checkedRadioButtonId == -1) {
//            showToast("Please select whether the person is a SHG member")
//            return false
//        }
//        // SHG member-specific validation
//        val isShgMember = binding!!.radioSHGMember.checkedRadioButtonId == R.id.shgmemberYes
//
//        if (isShgMember) {
//            if (binding!!.etCLFName.text.isNullOrBlank()) {
//                showToast("CLF Name is required")
//                return false
//            }
//
//            if (binding!!.etVOName.text.isNullOrBlank()) {
//                showToast("VO Name is required")
//                return false
//            }
//
//            if (binding!!.etSHGName.text.isNullOrBlank()) {
//                showToast("SHG Name is required")
//                return false
//            }
//
//            val shgYearText = binding!!.etshgyear.text?.toString()?.trim()
//            if (shgYearText.isNullOrBlank() || shgYearText == "0") {
//                showToast("Establishment Year of SHG is required and cannot be 0")
//                return false
//            }
//            if (binding!!.radioGroupBankLinkage.checkedRadioButtonId == -1) {
//                toast("Please select whether bank linkage is done")
//                return false
//            }
//        }
//
//        if (binding!!.nameofenterprise.text.isNullOrBlank()) {
//            showToast("Name of Enterprise is required")
//            return false
//        }
//
//        if (binding!!.spinnerOptions.selectedItemPosition == 0) {
//            showToast("Select Type of Enterprise")
//            return false
//        }
//
//        val selectedItem = binding!!.spinnerOptions.selectedItem.toString()
//        if (selectedItem == "Other" && binding!!.typeofenterpriseother.text.isNullOrEmpty()) {
//            showToast("Please enter the type of enterprise")
//            return false
//        }
//
////        if (binding!!.pariwarmesadhya.text.isNullOrBlank()) {
////            showToast("Name of SHG Member in family is required")
////            return false
////        }
//
//        if (binding!!.nameofowner.text.isNullOrBlank()) {
//            showToast("Owner Name is required")
//            return false
//        }
//
//        if (binding!!.radioGroupGender.checkedRadioButtonId == -1) {
//            showToast("Select Gender")
//            return false
//        }
//
//        if (binding!!.etDOB.text.isNullOrBlank()) {
//            showToast("Date of Birth is required")
//            return false
//        }
//
//        if (binding!!.nameofgardiuan.text.isNullOrBlank()) {
//            showToast("Guardian Name is required")
//            return false
//        }
//
//        if (binding!!.radioGroupGenderGardian.checkedRadioButtonId == -1) {
//            showToast("Select Gender For Guardian")
//            return false
//        }
//
//        if (binding!!.typeOfRelation.selectedItemPosition == 0) {
//            showToast("Select Type of Relation")
//            return false
//        }
//
//        if (binding!!.primarymobileno.text.isNullOrBlank()) {
//            showToast("Primary Mobile Number is required")
//            return false
//        } else if (!isValidPhoneNumber(binding!!.primarymobileno.text.toString())) {
//            showToast("Enter a valid 10-digit mobile number")
//            return false
//        }
//
//        if (binding!!.site1address.text.isNullOrBlank()) {
//            showToast("Site Address (Line 1) is required")
//            return false
//        }
//
//        if (binding!!.site2address.text.isNullOrBlank()) {
//            showToast("Site Address (Line 2) is required")
//            return false
//        }
//
//        if (binding!!.pincode.text.isNullOrBlank()) {
//            showToast("Pin Code is required")
//            return false
//        }
//
//        if (binding!!.typeOfbuisnessinstall.selectedItemPosition == 0) {
//            showToast("Please select Type of Business Install")
//            return false
//        }
//        if (binding!!.spaceAvalibleSppiner.selectedItemPosition == 0) {
//            showToast("Please select space available")
//            return false
//        }
//        if (binding!!.spaceAvalibleArea.text.toString() == "") {
//            showToast("Please enter Space Available Area (sq.ft)")
//            return false
//        }
//
//        if (binding!!.spinnerNatureOfSpace.selectedItemPosition == 0) {
//            showToast("Please select Nature of Space")
//            return false
//        }
//
//        val selectedItemk = binding!!.spinnerNatureOfSpace.selectedItem.toString()
//        if (selectedItemk.equals("Other", ignoreCase = true)) {
//            if (binding!!.natureofspaceother.text.toString().trim().isEmpty()) {
//                showToast("Please specify Nature of Space")
//                binding!!.natureofspaceother.requestFocus()
//                return false
//            }
//        }
//
//        if (binding!!.pasGridConnection.checkedRadioButtonId == -1) {
//            showToast("Please select Grid Connection option")
//            return false
//        }
//
//        if (binding!!.diselUpuog.checkedRadioButtonId == -1) {
//            showToast("Please select DG Set Usage")
//            return false
//        } else if (binding!!.diselUpuogYes.isChecked) {
//            if (binding!!.etDieselSet.text.isNullOrBlank()) {
//                showToast("Enter daily hours of DG operation")
//                return false
//            }
//            if (binding!!.capacityofdg.text.isNullOrBlank()) {
//                showToast("Enter DG set capacity")
//                return false
//            }
//            if (binding!!.avragecapacityofdg.text.isNullOrBlank()) {
//                showToast("Enter Average diesel expense in a year")
//                return false
//            }
//        }
//
//        if (binding!!.rgMotorAppliances.checkedRadioButtonId == -1) {
//            showToast("Please select Motor Appliances usage")
//            return false
//        } else if (binding!!.motoraplincesyesf.isChecked) {
//            if (binding!!.typeofMotor.text.isNullOrBlank()) {
//                showToast("Enter type of motor")
//                return false
//            }
//        }
//
//        if (binding!!.rgSolarSchemes.checkedRadioButtonId == -1) {
//            showToast("Please select Solar Scheme awareness")
//            return false
//        }
//
//        if (binding!!.spinnerSolarInstallation.selectedItemPosition == 0) {
//            showToast("Please select Solar Installation preference")
//            return false
//        }
//
//        if (binding!!.radiogrpFinicailsupport.checkedRadioButtonId == -1) {
//            showToast("Please select Financial Support preference")
//            return false
//        }
//
//        if (adarImageName == "") {
//            showToast("Please upload a photo")
//            return false
//        }
//
//        return true
//    }
    private fun scrollToView(view: View) {
        binding?.scrollView?.postDelayed({
            val y = view.top - (binding?.scrollView?.height ?: 0) / 3
            binding?.scrollView?.smoothScrollTo(0, if (y > 0) y else 0)
            view.requestFocus()
        }, 150)
    }


    */
/* private fun validateFields(): Boolean {

         if (binding!!.etRegisterDate.text.isNullOrBlank()) {
             binding!!.registrainLayout.error = "Please select Register Date"
             scrollToView(binding!!.etRegisterDate)
             return false
         } else binding!!.registrainLayout.error = null

         if (binding!!.tvLocation.text.toString().isBlank()) {
             binding!!.tvLocation.error = "Please select location or turn on GPS"
             scrollToView(binding!!.tvLocation)
             return false
         } else binding!!.tvLocation.error = null

         if (binding!!.etDistrict.selectedItemPosition == 0) {
             showToast("Please select a District")
             scrollToView(binding!!.etDistrict)
             return false
         }

         if (selectedBlockId == 0) {
             showToast("Please select a Block")
             scrollToView(binding!!.etBlock)
             return false
         }

         if (selectedGPId == 0) {
             showToast("Please select a Gram Panchayat")
             scrollToView(binding!!.etGrampanchyat)
             return false
         }

         if (binding!!.etVillage.text.isNullOrBlank()) {
             binding!!.villageLayout.error = "Village Name is required"
             scrollToView(binding!!.etVillage)
             return false
         } else binding!!.villageLayout.error = null

         if (binding!!.radioSHGMember.checkedRadioButtonId == -1) {
             showToast("Please select whether the person is a SHG member")
             scrollToView(binding!!.radioSHGMember)
             return false
         }

         val isShgMember = binding!!.radioSHGMember.checkedRadioButtonId == R.id.shgmemberYes
         if (isShgMember) {
             if (binding!!.etCLFName.text.isNullOrBlank()) {
                 binding!!.clfLayout.error = "CLF Name is required"
                 scrollToView(binding!!.etCLFName)
                 binding!!.etCLFName.setFocusableInTouchMode(true)
                 binding!!.etCLFName.requestFocus()
                 return false
             } else binding!!.clfLayout.error = null

             if (binding!!.etSHGName.text.isNullOrBlank()) {
                 binding!!.shgLayout.error = "SHG Name is required"
                 scrollToView(binding!!.etSHGName)
                 return false
             } else binding!!.shgLayout.error = null

             val shgYearText = binding!!.etshgyear.text?.toString()?.trim()
             if (binding!!.etSHGName.text.isNullOrBlank()) {
                 binding!!.shgLayout.error = "SHG Name is required"
                 scrollToView(binding!!.etSHGName)
                 return false
             } else {
                 binding!!.shgLayout.error = null
             }
             val yearValidation = validateSHGYear(shgYearText)
             if (!yearValidation.first) {
                 binding!!.shgYearLayout.error = yearValidation.second
                 scrollToView(binding!!.etshgyear)
                 return false
             } else {
                 binding!!.shgYearLayout.error = null
             }


             if (binding!!.pariwarmesadhya.text.isNullOrBlank()) {
                 binding!!.nameofshgmemberLayout.error = "Name of SHG Member in family is required"
                 scrollToView(binding!!.nameofshgmemberLayout)
                 return false
             } else binding!!.nameofshgmemberLayout.error = null
             if (binding!!.etVOName.text.isNullOrBlank()) {
                 binding!!.voLayout.error = "VO Name is required"
                 scrollToView(binding!!.etVOName)
                 return false
             } else binding!!.voLayout.error = null
             if (binding!!.radioGroupBankLinkage.checkedRadioButtonId == -1) {
                 showToast("Please select whether bank linkage is done")
                 scrollToView(binding!!.radioGroupBankLinkage)
                 return false
             }
         }

         if (binding!!.nameofenterprise.text.isNullOrBlank()) {
             binding!!.nameofenterpriseLayout.error = "Name of Enterprise is required"
             scrollToView(binding!!.nameofenterpriseLayout)
             return false
         } else binding!!.nameofenterpriseLayout.error = null

         if (selectedBusinessId == 0) {
             showToast("Select Type of Enterprise")
             scrollToView(binding!!.spinnerOptions)
             return false
         }

         val selectedItem = binding!!.spinnerOptions.text.toString()
         if (selectedItem.equals(
                 "Other", ignoreCase = true
             ) && binding!!.typeofenterpriseother.text.isNullOrEmpty()
         ) {
             binding!!.typeofenterpriseother.error = "Please enter the type of enterprise"
             scrollToView(binding!!.typeofenterpriseother)
             return false
         }

         if (selectedEnterpriseCategoryId == 0) {
             showToast("Select Type of Enterprise Category")
             scrollToView(binding!!.sppinerEnterpriseCategory)
             return false
         }

         val selectedItemCat = binding!!.sppinerEnterpriseCategory.text.toString()
         if (selectedItemCat.equals(
                 "Others", ignoreCase = true
             ) && binding!!.inputEnterpriseCategoryOther.text.isNullOrEmpty()
         ) {
             binding!!.inputEnterpriseCategoryOther.error =
                 "Please enter the type of enterprise category others"
             scrollToView(binding!!.layoutEnterpriseCategoryOther)
             return false
         }

         if (binding!!.nameofowner.text.isNullOrBlank()) {
             binding!!.nameofownerLayout.error = "Owner Name is required"
             scrollToView(binding!!.nameofownerLayout)
             return false
         } else binding!!.nameofownerLayout.error = null

         if (binding!!.radioGroupGender.checkedRadioButtonId == -1) {
             showToast("Select Gender")
             scrollToView(binding!!.radioGroupGender)
             return false
         }

         if (binding!!.etDOB.text.isNullOrBlank()) {
             binding!!.dobLayout.error = "Date of Birth is required"
             scrollToView(binding!!.dobLayout)
             return false
         } else binding!!.dobLayout.error = null

         if (binding!!.nameofgardiuan.text.isNullOrBlank()) {
             binding!!.nameofgardiyanLayout.error = "Guardian Name is required"
             scrollToView(binding!!.nameofgardiyanLayout)
             return false
         } else binding!!.nameofgardiyanLayout.error = null

         if (binding!!.radioGroupGenderGardian.checkedRadioButtonId == -1) {
             showToast("Select Gender for Guardian")
             scrollToView(binding!!.radioGroupGenderGardian)
             return false
         }

 //        if (binding!!.typeOfRelation.selectedItemPosition == 0) {
 //            showToast("Select Type of Relation")
 //            scrollToView(binding!!.typeOfRelation)
 //            return false
 //        }

         if (binding!!.primarymobileno.text.isNullOrBlank()) {
             binding!!.primarymobilenoLayout.error = "Primary Mobile Number is required"
             scrollToView(binding!!.primarymobilenoLayout)
             return false
         } else if (!isValidPhoneNumber(binding!!.primarymobileno.text.toString())) {
             binding!!.primarymobilenoLayout.error = "Enter a valid 10-digit mobile number"
             scrollToView(binding!!.primarymobileno)
             return false
         } else binding!!.primarymobilenoLayout.error = null

 //        if (binding!!.site1address.text.isNullOrBlank()) {
 //            binding!!.site1addressLayout.error = "Site Address (Line 1) is required"
 //            scrollToView(binding!!.site1addressLayout)
 //            return false
 //        } else binding!!.site1addressLayout.error = null

 //        if (binding!!.site2address.text.isNullOrBlank()) {
 //            binding!!.site2addressLayout.error = "Site Address (Line 2) is required"
 //            scrollToView(binding!!.site2addressLayout)
 //            return false
 //        } else binding!!.site2addressLayout.error = null

         if (binding!!.pincode.text.isNullOrBlank()) {
             binding!!.pincodeLayout.error = "Pin Code is required"
             scrollToView(binding!!.pincodeLayout)
             return false
         } else binding!!.pincodeLayout.error = null

         if (binding!!.typeOfbuisnessinstall.selectedItemPosition == 0) {
             showToast("Please select Type of Business Install")
             scrollToView(binding!!.typeOfbuisnessinstall)
             return false
         }

         if (binding!!.spaceAvalibleSppiner.selectedItemPosition == 0) {
             showToast("Please select space available")
             scrollToView(binding!!.spaceAvalibleSppiner)
             return false
         }

         if (binding!!.spaceAvalibleArea.text.toString().trim().isEmpty()) {
             binding!!.spaceAvalibleAreaLayout.error = "Enter Space Available Area (sq.ft)"
             scrollToView(binding!!.spaceAvalibleAreaLayout)
             return false
         } else binding!!.spaceAvalibleAreaLayout.error = null

         if (binding!!.spinnerNatureOfSpace.selectedItemPosition == 0) {
             showToast("Please select Nature of Space")
             scrollToView(binding!!.spinnerNatureOfSpace)
             return false
         }

         val selectedItemk = binding!!.spinnerNatureOfSpace.selectedItem.toString()
         if (selectedItemk.equals(
                 "Other", ignoreCase = true
             ) && binding!!.natureofspaceother.text.toString().trim().isEmpty()
         ) {
             binding!!.natureofspaceother.error = "Please specify Nature of Space"
             scrollToView(binding!!.natureofspaceother)
             return false
         }

         if (binding!!.pasGridConnection.checkedRadioButtonId == -1) {
             showToast("Please select Grid Connection option")
             scrollToView(binding!!.pasGridConnection)
             return false
         }

         if (binding!!.diselUpuog.checkedRadioButtonId == -1) {
             showToast("Please select DG Set Usage")
             scrollToView(binding!!.diselUpuog)
             return false
         } else if (binding!!.diselUpuogYes.isChecked) {
             if (binding!!.etDieselSet.text.isNullOrBlank()) {
                 binding!!.etDieselSet.error = "Enter daily hours of DG operation"
                 scrollToView(binding!!.etDieselSet)
                 return false
             }
             val dieselSetText = binding!!.etDieselSet.text?.toString()?.trim()
             val dieselValidation = validateDieselSetHours(dieselSetText)
             if (!dieselValidation.first) {
                 binding!!.layoutDiselSet.error = dieselValidation.second
                 scrollToView(binding!!.etDieselSet)
                 return false
             } else {
                 binding!!.layoutDiselSet.error = null
             }
             if (binding!!.capacityofdg.text.isNullOrBlank()) {
                 binding!!.capacityofdg.error = "Enter DG set capacity"
                 scrollToView(binding!!.capacityofdg)
                 return false
             }
             if (binding!!.avragecapacityofdg.text.isNullOrBlank()) {
                 binding!!.avragecapacityofdg.error = "Enter Average diesel expense in a year"
                 scrollToView(binding!!.avragecapacityofdg)
                 return false
             }
         }

         if (binding!!.rgMotorAppliances.checkedRadioButtonId == -1) {
             showToast("Please select Motor Appliances usage")
             scrollToView(binding!!.rgMotorAppliances)
             return false
         } else if (binding!!.motoraplincesyesf.isChecked && binding!!.typeofMotor.text.isNullOrBlank()) {
             binding!!.typeofMotor.error = "Enter type of motor"
             scrollToView(binding!!.typeofMotor)
             return false
         }

         // ✅ Radio button validation
         if (binding!!.rgSolarSchemes.checkedRadioButtonId == -1) {
             showToast("Please select Solar Scheme awareness")
             scrollToView(binding!!.rgSolarSchemes)
             return false
         }

 // ✅ Agar YES select hai → scheme name required
         if (binding!!.rgSolarschemeyes.isChecked) {

             val schemeName = binding!!.etSchemeName.text.toString().trim()

             if (schemeName.isEmpty()) {
                 binding!!.tilSchemeName.error = "Please enter scheme name"
                 scrollToView(binding!!.tilSchemeName)
                 return false
             } else {
                 binding!!.tilSchemeName.error = null
             }
         }

         if (binding!!.spinnerSolarInstallation.selectedItemPosition == 0) {
             showToast("Please select Solar Installation preference")
             scrollToView(binding!!.spinnerSolarInstallation)
             return false
         }

         if (binding!!.radiogrpFinicailsupport.checkedRadioButtonId == -1) {
             showToast("Please select Financial Support preference")
             scrollToView(binding!!.radiogrpFinicailsupport)
             return false
         }

         if (adarImageName == "") {
             showToast("Please upload a photo")
             scrollToView(binding!!.saveButton) // or image container
             return false
         }

         if (binding!!.rgDivyang.checkedRadioButtonId == -1) {
             Toast.makeText(this, "कृपया दिव्यांग से संबंधित विकल्प चुनें", Toast.LENGTH_SHORT)
                 .show()
             return false
         }

         // 2️⃣ Monthly Income
         if (binding!!.monthlyincomeinput.text.isNullOrBlank()) {
             binding!!.layoutAMonthlyIncome.error = "यह फ़ील्ड अनिवार्य है"
             binding!!.monthlyincomeinput.requestFocus()
             return false
         } else {
             binding!!.layoutAMonthlyIncome.error = null
         }

         // 3️⃣ Business Start Year Spinner
         if (binding!!.spinnerYearBusness.selectedItemPosition == 0) {
             Toast.makeText(this, "कृपया बिज़नेस शुरू करने का वर्ष चुनें", Toast.LENGTH_SHORT).show()
             binding!!.spinnerYearBusness.requestFocus()
             return false
         }

         // 4️⃣ Total Business Years
         if (binding!!.etTotalBusinessYears.text.isNullOrBlank()) {

             binding!!.layoutBusinessHoursduration.error =
                 "यह फ़ील्ड अनिवार्य है"

             scrollToView(binding!!.layoutBusinessHoursduration)

             binding!!.layoutBusinessHoursduration.requestFocus()

             return false

         } else {
             binding!!.layoutBusinessHoursduration.error = null
         }
         val years = binding!!.etTotalBusinessYears.text.toString().toIntOrNull()

         if (years == null || years > 100) {
             binding!!.etTotalBusinessYears.error = "कृपया 100 से कम वर्ष दर्ज करें"
             return false
         }

         val days = binding!!.etBusinessDays.text.toString().toIntOrNull()
         if (days == null || days !in 0..7) {
             binding!!.etBusinessDays.error = "मान्य मान 0 से 7 के बीच दर्ज करें"
             return false
         }

 // Hours validation
         val hoursText = binding!!.etBusinessHours.text?.toString()?.trim()

         val hours = hoursText?.toDoubleOrNull()

         if (hoursText.isNullOrEmpty()) {
             binding!!.etBusinessHours.error = "कृपया घंटे दर्ज करें"
             return false
         }

         if (hours == null) {
             binding!!.etBusinessHours.error = "कृपया सही संख्या दर्ज करें"
             return false
         }

         if (hours <= 0 || hours > 24) {
             binding!!.etBusinessHours.error = "कृपया 1 से 24 घंटे के बीच मान दर्ज करें"
             return false
         }
         // 5️⃣ Total People
         if (binding!!.etTotalPeople.text.isNullOrBlank()) {
             binding!!.layoutTotalPeople.error = "यह फ़ील्ड अनिवार्य है"
             binding!!.etTotalPeople.requestFocus()
             return false
         } else {
             binding!!.layoutTotalPeople.error = null
         }


         // 6️⃣ Paid Employees
         if (binding!!.etPaidEmployees.text.isNullOrBlank()) {
             binding!!.layoutPaidEmployees.error = "यह फ़ील्ड अनिवार्य है"
             binding!!.etPaidEmployees.requestFocus()
             return false
         } else {
             binding!!.layoutPaidEmployees.error = null
         }

         // 7️⃣ Female Employees
         if (binding!!.etFemaleEmployees.text.isNullOrBlank()) {
             binding!!.layoutFemaleEmployees.error = "यह फ़ील्ड अनिवार्य है"
             binding!!.etFemaleEmployees.requestFocus()
             return false
         } else {
             binding!!.layoutFemaleEmployees.error = null
         }

         // 8️⃣ Education Spinner
         if (binding!!.spinnerEducation.selectedItemPosition == 0) {
             Toast.makeText(this, "कृपया शिक्षा स्तर चुनें", Toast.LENGTH_SHORT).show()
             binding!!.spinnerEducation.requestFocus()
             return false
         }

         // 9️⃣ Other Education (Conditional Mandatory)
         val selectedEducation = binding!!.spinnerEducation.selectedItem.toString()
         if (selectedEducation == "अन्य औपचारिक शिक्षा") {
             if (binding!!.etOtherEducation.text.isNullOrBlank()) {
                 binding!!.layoutOtherEducation.error = "कृपया अन्य शिक्षा दर्ज करें"
                 binding!!.etOtherEducation.requestFocus()
                 return false
             } else {
                 binding!!.layoutOtherEducation.error = null
             }
         }
         if (binding!!.editLoadAssessment.text.isNullOrBlank()) {
             Toast.makeText(this, "Please enter technical load assessment", Toast.LENGTH_SHORT)
                 .show()
             return false
         }

         return true
     }*//*


    private fun validateFields(): Boolean {

        // Register Date
        if (binding!!.etRegisterDate.text.isNullOrBlank()) {
            binding!!.registrainLayout.error = "Please select Register Date"
            scrollToView(binding!!.etRegisterDate)
            return false
        } else {
            binding!!.registrainLayout.error = null
        }

        // Location
        if (binding!!.tvLocation.text.toString().isBlank()) {
            binding!!.tvLocation.error = "Please select location or turn on GPS"
            scrollToView(binding!!.tvLocation)
            return false
        }

        // District
        if (binding!!.etDistrict.selectedItemPosition == 0) {
            showToast("Please select a District")
            scrollToView(binding!!.etDistrict)
            return false
        }

        // Block
        if (selectedBlockId == 0) {
            showToast("Please select a Block")
            scrollToView(binding!!.etBlock)
            return false
        }

        // GP
        if (selectedGPId == 0) {
            showToast("Please select a Gram Panchayat")
            scrollToView(binding!!.etGrampanchyat)
            return false
        }

        // Village
        if (binding!!.etVillage.text.isNullOrBlank()) {
            binding!!.villageLayout.error = "Village Name is required"
            scrollToView(binding!!.etVillage)
            return false
        } else {
            binding!!.villageLayout.error = null
        }

        // SHG Member
        if (binding!!.radioSHGMember.checkedRadioButtonId == -1) {
            showToast("Please select whether the person is a SHG member")
            scrollToView(binding!!.radioSHGMember)
            return false
        }

        val isShgMember =
            binding!!.radioSHGMember.checkedRadioButtonId == R.id.shgmemberYes

        if (isShgMember) {

            if (binding!!.etCLFName.text.isNullOrBlank()) {
                binding!!.clfLayout.error = "CLF Name is required"
                scrollToView(binding!!.etCLFName)
                return false
            } else {
                binding!!.clfLayout.error = null
            }

            if (binding!!.etSHGName.text.isNullOrBlank()) {
                binding!!.shgLayout.error = "SHG Name is required"
                scrollToView(binding!!.etSHGName)
                return false
            } else {
                binding!!.shgLayout.error = null
            }

            val shgYearText = binding!!.etshgyear.text?.toString()?.trim()

            val yearValidation = validateSHGYear(shgYearText)

            if (!yearValidation.first) {
                binding!!.shgYearLayout.error = yearValidation.second
                scrollToView(binding!!.etshgyear)
                return false
            } else {
                binding!!.shgYearLayout.error = null
            }

            if (binding!!.pariwarmesadhya.text.isNullOrBlank()) {
                binding!!.nameofshgmemberLayout.error =
                    "Name of SHG Member in family is required"

                scrollToView(binding!!.nameofshgmemberLayout)
                return false
            } else {
                binding!!.nameofshgmemberLayout.error = null
            }

            if (binding!!.etVOName.text.isNullOrBlank()) {
                binding!!.voLayout.error = "VO Name is required"
                scrollToView(binding!!.etVOName)
                return false
            } else {
                binding!!.voLayout.error = null
            }

            if (binding!!.radioGroupBankLinkage.checkedRadioButtonId == -1) {
                showToast("Please select whether bank linkage is done")
                scrollToView(binding!!.radioGroupBankLinkage)
                return false
            }
        }

        // Enterprise Name
        if (binding!!.nameofenterprise.text.isNullOrBlank()) {
            binding!!.nameofenterpriseLayout.error =
                "Name of Enterprise is required"

            scrollToView(binding!!.nameofenterpriseLayout)
            return false

        } else {
            binding!!.nameofenterpriseLayout.error = null
        }

        // Business Type
        if (selectedBusinessId == 0) {
            showToast("Select Type of Enterprise")
            scrollToView(binding!!.spinnerOptions)
            return false
        }

        val selectedItem = binding!!.spinnerOptions.text.toString()

        if (selectedItem.equals("Other", true)
            && binding!!.typeofenterpriseother.text.isNullOrEmpty()
        ) {

            binding!!.layoutenterprseother.error =
                "Please enter the type of enterprise"

            scrollToView(binding!!.typeofenterpriseother)
            return false

        } else {
            binding!!.layoutenterprseother.error = null
        }

        // Enterprise Category
        if (selectedEnterpriseCategoryId == 0) {
            showToast("Select Type of Enterprise Category")
            scrollToView(binding!!.sppinerEnterpriseCategory)
            return false
        }

        val selectedItemCat =
            binding!!.sppinerEnterpriseCategory.text.toString()

        if (selectedItemCat.equals("Others", true)
            && binding!!.inputEnterpriseCategoryOther.text.isNullOrEmpty()
        ) {

            binding!!.layoutEnterpriseCategoryOther.error =
                "Please enter enterprise category"

            scrollToView(binding!!.layoutEnterpriseCategoryOther)
            return false

        } else {
            binding!!.layoutEnterpriseCategoryOther.error = null
        }

        // Owner Name
        if (binding!!.nameofowner.text.isNullOrBlank()) {
            binding!!.nameofownerLayout.error = "Owner Name is required"
            scrollToView(binding!!.nameofownerLayout)
            return false
        } else {
            binding!!.nameofownerLayout.error = null
        }

        // Gender
        if (binding!!.radioGroupGender.checkedRadioButtonId == -1) {
            showToast("Select Gender")
            scrollToView(binding!!.radioGroupGender)
            return false
        }

        // DOB
        if (binding!!.etDOB.text.isNullOrBlank()) {
            binding!!.dobLayout.error = "Date of Birth is required"
            scrollToView(binding!!.dobLayout)
            return false
        } else {
            binding!!.dobLayout.error = null
        }

        // Guardian Name
        if (binding!!.nameofgardiuan.text.isNullOrBlank()) {
            binding!!.nameofgardiyanLayout.error =
                "Guardian Name is required"

            scrollToView(binding!!.nameofgardiyanLayout)
            return false

        } else {
            binding!!.nameofgardiyanLayout.error = null
        }

        // Guardian Gender
        if (binding!!.radioGroupGenderGardian.checkedRadioButtonId == -1) {
            showToast("Select Gender for Guardian")
            scrollToView(binding!!.radioGroupGenderGardian)
            return false
        }

        // Mobile
        if (binding!!.primarymobileno.text.isNullOrBlank()) {

            binding!!.primarymobilenoLayout.error =
                "Primary Mobile Number is required"

            scrollToView(binding!!.primarymobilenoLayout)
            return false

        } else if (!isValidPhoneNumber(
                binding!!.primarymobileno.text.toString()
            )
        ) {

            binding!!.primarymobilenoLayout.error =
                "Enter valid 10 digit mobile number"

            scrollToView(binding!!.primarymobileno)
            return false

        } else {
            binding!!.primarymobilenoLayout.error = null
        }

        // Pincode
        if (binding!!.pincode.text.isNullOrBlank()) {
            binding!!.pincodeLayout.error = "Pin Code is required"
            scrollToView(binding!!.pincodeLayout)
            return false
        } else {
            binding!!.pincodeLayout.error = null

        }
        if (binding!!.typeOfbuisnessinstall.selectedItemPosition == 0) {
            showToast("Please select Type of Business Install")
            scrollToView(binding!!.typeOfbuisnessinstall)
            return false
        }

        if (binding!!.spaceAvalibleSppiner.selectedItemPosition == 0) {
            showToast("Please select space available")
            scrollToView(binding!!.spaceAvalibleSppiner)
            return false
        }

        if (binding!!.spaceAvalibleArea.text.toString().trim().isEmpty()) {
            binding!!.spaceAvalibleAreaLayout.error = "Enter Space Available Area (sq.ft)"
            scrollToView(binding!!.spaceAvalibleAreaLayout)
            return false
        } else binding!!.spaceAvalibleAreaLayout.error = null

        if (binding!!.spinnerNatureOfSpace.selectedItemPosition == 0) {
            showToast("Please select Nature of Space")
            scrollToView(binding!!.spinnerNatureOfSpace)
            return false
        }

        val selectedItemk = binding!!.spinnerNatureOfSpace.selectedItem.toString()
        if (selectedItemk.equals(
                "Other", ignoreCase = true
            ) && binding!!.natureofspaceother.text.toString().trim().isEmpty()
        ) {
            binding!!.natureofspaceother.error = "Please specify Nature of Space"
            scrollToView(binding!!.natureofspaceother)
            return false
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
        if (binding!!.rgSolarschemeyes.isChecked) {

            val schemeName = binding!!.etSchemeName.text.toString().trim()

            if (schemeName.isEmpty()) {
                binding!!.tilSchemeName.error = "Please enter scheme name"
                scrollToView(binding!!.tilSchemeName)
                return false
            } else {
                binding!!.tilSchemeName.error = null
            }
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
            scrollToView(binding!!.saveButton) // or image container
            return false
        }
        if (binding!!.rgDivyang.checkedRadioButtonId == -1) {
            Toast.makeText(this, "कृपया दिव्यांग से संबंधित विकल्प चुनें", Toast.LENGTH_SHORT)
                .show()
            return false
        }
        if (binding!!.monthlyincomeinput.text.isNullOrBlank()) {
            binding!!.layoutAMonthlyIncome.error = "यह फ़ील्ड अनिवार्य है"
            binding!!.monthlyincomeinput.requestFocus()
            return false
        } else {
            binding!!.layoutAMonthlyIncome.error = null
        }

        // 3️⃣ Business Start Year Spinner
        if (binding!!.spinnerYearBusness.selectedItemPosition == 0) {
            Toast.makeText(this, "कृपया बिज़नेस शुरू करने का वर्ष चुनें", Toast.LENGTH_SHORT).show()
            binding!!.spinnerYearBusness.requestFocus()
            return false
        }

        // Total Business Years
        val yearsText =
            binding!!.etTotalBusinessYears.text.toString().trim()

        if (yearsText.isEmpty()) {

            binding!!.layoutBusinessHoursduration.error =
                "यह फ़ील्ड अनिवार्य है"

            scrollToView(binding!!.layoutBusinessHoursduration)
            binding!!.etTotalBusinessYears.requestFocus()

            return false

        } else {
            binding!!.layoutBusinessHoursduration.error = null
        }

        val years = yearsText.toIntOrNull()

        if (years == null) {

            binding!!.layoutBusinessHoursduration.error =
                "कृपया सही संख्या दर्ज करें"

            scrollToView(binding!!.layoutBusinessHoursduration)

            return false

        } else {
            binding!!.layoutBusinessHoursduration.error = null
        }

        if (years > 100) {

            binding!!.layoutBusinessHoursduration.error =
                "कृपया 100 से कम वर्ष दर्ज करें"

            scrollToView(binding!!.layoutBusinessHoursduration)

            return false

        } else {
            binding!!.layoutBusinessHoursduration.error = null
        }

        // Business Days
        val days =
            binding!!.etBusinessDays.text.toString().trim().toIntOrNull()

        if (days == null) {

            binding!!.layoutBusinessDays.error =
                "कृपया सही संख्या दर्ज करें"

            scrollToView(binding!!.layoutBusinessDays)

            return false

        } else {
            binding!!.layoutBusinessDays.error = null
        }

        if (days !in 0..7) {

            binding!!.layoutBusinessDays.error =
                "मान्य मान 0 से 7 के बीच दर्ज करें"

            scrollToView(binding!!.layoutBusinessDays)

            return false

        } else {
            binding!!.layoutBusinessDays.error = null
        }

        // Business Hours
        val hoursText =
            binding!!.etBusinessHours.text.toString().trim()

        if (hoursText.isEmpty()) {

            binding!!.layoutBusinessHours.error =
                "कृपया घंटे दर्ज करें"

            scrollToView(binding!!.layoutBusinessHours)

            return false

        } else {
            binding!!.layoutBusinessHours.error = null
        }

        val hours = hoursText.toDoubleOrNull()

        if (hours == null) {

            binding!!.layoutBusinessHours.error =
                "कृपया सही संख्या दर्ज करें"

            scrollToView(binding!!.layoutBusinessHours)

            return false

        } else {
            binding!!.layoutBusinessHours.error = null
        }

        if (hours <= 0 || hours > 24) {

            binding!!.layoutBusinessHours.error =
                "कृपया 1 से 24 घंटे के बीच मान दर्ज करें"

            scrollToView(binding!!.layoutBusinessHours)

            return false

        } else {
            binding!!.layoutBusinessHours.error = null
        }

        // Total People
        if (binding!!.etTotalPeople.text.isNullOrBlank()) {

            binding!!.layoutTotalPeople.error =
                "यह फ़ील्ड अनिवार्य है"

            scrollToView(binding!!.layoutTotalPeople)

            return false

        } else {
            binding!!.layoutTotalPeople.error = null
        }

        // Paid Employees
        if (binding!!.etPaidEmployees.text.isNullOrBlank()) {

            binding!!.layoutPaidEmployees.error =
                "यह फ़ील्ड अनिवार्य है"

            scrollToView(binding!!.layoutPaidEmployees)

            return false

        } else {
            binding!!.layoutPaidEmployees.error = null
        }

        // Female Employees
        if (binding!!.etFemaleEmployees.text.isNullOrBlank()) {

            binding!!.layoutFemaleEmployees.error =
                "यह फ़ील्ड अनिवार्य है"

            scrollToView(binding!!.layoutFemaleEmployees)

            return false

        } else {
            binding!!.layoutFemaleEmployees.error = null
        }

        // Education
        if (binding!!.spinnerEducation.selectedItemPosition == 0) {

            Toast.makeText(
                this,
                "कृपया शिक्षा स्तर चुनें",
                Toast.LENGTH_SHORT
            ).show()

            return false
        }

        // Other Education
        val selectedEducation =
            binding!!.spinnerEducation.selectedItem.toString()

        if (selectedEducation == "अन्य औपचारिक शिक्षा") {

            if (binding!!.etOtherEducation.text.isNullOrBlank()) {

                binding!!.layoutOtherEducation.error =
                    "कृपया अन्य शिक्षा दर्ज करें"

                scrollToView(binding!!.layoutOtherEducation)

                return false

            } else {
                binding!!.layoutOtherEducation.error = null
            }
        }

        // Technical Load
        if (binding!!.editLoadAssessment.text.isNullOrBlank()) {

            binding!!.layoutLoadAssessment.error =
                "Please enter technical load assessment"

            scrollToView(binding!!.layoutLoadAssessment)

            return false

        } else {
            binding!!.layoutLoadAssessment.error = null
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

    private fun bindBlockSpinner(districtId: Int) {

        Coroutines.main {

            blockList = repository.getBlocksByDistrict(districtId)
            val blockNames = blockList!!.map { it.BlockName }

            // Reset selection
            selectedBlockId = 0
            binding!!.etBlock.text = "Select Block ▾"
            binding!!.etBlock.setTextColor(Color.parseColor("#999999"))

            // Click pe searchable dialog open
            binding!!.etBlock.setOnClickListener {

                if (blockNames.isEmpty()) {
                    Toast.makeText(this, "No blocks available", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                SearchableSpinner.show(
                    context = this,
                    title = "Select Block",
                    items = blockNames,
                    selectedItem = binding!!.etBlock.text.toString()
                        .takeIf { it != "Select Block ▾" }

                ) { index, item ->

                    val selected = blockList!![index]

                    selectedBlockId = selected.BlockId_pk
                    binding!!.etBlock.text = item
                    binding!!.etBlock.setTextColor(Color.parseColor("#111111"))

                    println("Selected Block ID: $selectedBlockId")

                    // Load GP
                    bindGPSpinner(selectedBlockId)
                }
            }

            // ── Default value for Add model ─────────────────
            addRefferalSaveModel?.let { model ->

                val position = blockList!!.indexOfFirst {
                    it.BlockId_pk == model.BlockId
                }

                if (position >= 0) {
                    val block = blockList!![position]
                    selectedBlockId = block.BlockId_pk
                    binding!!.etBlock.text = block.BlockName
                    binding!!.etBlock.setTextColor(Color.parseColor("#111111"))

                    bindGPSpinner(selectedBlockId)
                }
            }

            // ── Default value for Edit model ────────────────
            editBenefisheryData?.let { model ->

                val position = blockList!!.indexOfFirst {
                    it.BlockId_pk == model.BlockId
                }

                if (position >= 0) {
                    val block = blockList!![position]
                    selectedBlockId = block.BlockId_pk
                    binding!!.etBlock.text = block.BlockName
                    binding!!.etBlock.setTextColor(Color.parseColor("#111111"))

                    bindGPSpinner(selectedBlockId)
                }
            }
        }
    }


    private fun bindGPSpinner(blockId: Int) {

        Coroutines.main {

            gpList = repository.getGPsByBlock(blockId)
            val gpNames = gpList!!.map { it.GPName }

            // Reset GP selection
            selectedGPId = 0
            binding!!.etGrampanchyat.text = "Select GP ▾"
            binding!!.etGrampanchyat.setTextColor(Color.parseColor("#999999"))

            binding!!.etGrampanchyat.setOnClickListener {

                if (gpNames.isEmpty()) {
                    Toast.makeText(this, "No GP available", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                SearchableSpinner.show(
                    context = this,
                    title = "Select GP",
                    items = gpNames,
                    selectedItem = binding!!.etGrampanchyat.text.toString()
                        .takeIf { it != "Select GP ▾" }

                ) { index, item ->

                    val selectedGP = gpList!![index]

                    selectedGPId = selectedGP.GPId_pk
                    binding!!.etGrampanchyat.text = item
                    binding!!.etGrampanchyat.setTextColor(Color.parseColor("#111111"))

                    println("Selected GP ID: $selectedGPId")
                }
            }

            // ── Edit case me GP auto select ─────────────────
            editBenefisheryData?.let {

                val position = gpList!!.indexOfFirst { gp ->
                    gp.GPId_pk == it.GPId
                }

                if (position >= 0) {
                    val gp = gpList!![position]

                    selectedGPId = gp.GPId_pk
                    binding!!.etGrampanchyat.text = gp.GPName
                    binding!!.etGrampanchyat.setTextColor(Color.parseColor("#111111"))
                }
            }
        }
    }

    private fun validateSHGYear(yearText: String?): Pair<Boolean, String?> {
        return when {
            yearText.isNullOrBlank() || yearText == "0" -> {
                Pair(false, "Establishment Year of SHG is required")
            }

            yearText.length != 4 -> {
                Pair(false, "Year must be exactly 4 digits")
            }

            else -> {
                try {
                    val year = yearText.toInt()
                    val currentYear = Calendar.getInstance().get(Calendar.YEAR)

                    when {
                        year < 2004 -> {
                            Pair(false, "Year must be 2005 or later")
                        }

                        year > currentYear -> {
                            Pair(false, "Year cannot be in the future")
                        }

                        else -> Pair(true, null)
                    }
                } catch (e: NumberFormatException) {
                    Pair(false, "Invalid year format")
                }
            }
        }
    }

    private fun validateDieselSetHours(hoursText: String?): Pair<Boolean, String?> {
        return when {
            hoursText.isNullOrBlank() -> {
                Pair(false, "Average daily hours of operation is required")
            }

            hoursText.toIntOrNull() == null -> {
                Pair(false, "Please enter a valid number")
            }

            else -> {
                try {
                    val hours = hoursText.toInt()
                    when {
                        hours < 0 -> {
                            Pair(false, "Hours cannot be negative")
                        }

                        hours > 24 -> {
                            Pair(false, "Hours cannot exceed 24")
                        }

                        else -> Pair(true, null)
                    }
                } catch (e: NumberFormatException) {
                    Pair(false, "Invalid input")
                }
            }
        }
    }
}*/

package com.pci.dewee_bihar.ui.login

import android.Manifest
import android.annotation.SuppressLint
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
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.drawable.ColorDrawable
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
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.RadioGroup
import android.widget.RelativeLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.core.app.ActivityCompat
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.pci.dewee_bihar.R
import com.pci.dewee_bihar.databinding.ActivityFormBinding
import com.pci.dewee_bihar.ui.data.db.AppDatabase
import com.pci.dewee_bihar.ui.data.network.MyApi
import com.pci.dewee_bihar.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee_bihar.ui.data.network.RetrofitClient
import com.pci.dewee_bihar.ui.data.repositry.Repository
import com.pci.dewee_bihar.ui.refral.AddRefferalSaveModel
import com.pci.dewee_bihar.utill.Coroutines
import com.pci.dewee_bihar.utill.DialogUtil
import com.pci.dewee_bihar.utill.GPSTracker
import com.pci.dewee_bihar.utill.NetworkUtils
import com.pci.dewee_bihar.utill.PermissionUtils
import com.pci.dewee_bihar.utill.SearchableSpinner
import com.pci.dewee_bihar.utill.toast
import com.pixplicity.easyprefs.library.Prefs
import id.zelory.compressor.Compressor
import id.zelory.compressor.constraint.quality
import id.zelory.compressor.constraint.size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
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

/**
 * NOTE ON CLEANUP DONE IN THIS PASS
 * ----------------------------------
 * 1. All large blocks of commented-out / dead code (old versions of loadBusinessTypeData,
 *    takePicture1, createFile, and two previous drafts of validateFields) were removed.
 *    They were unreachable and only added noise / merge-conflict risk.
 * 2. GlobalScope.launch(...) was replaced everywhere with lifecycleScope.launch(...).
 *    GlobalScope is not tied to the Activity lifecycle, so a configuration change or
 *    finish() while the coroutine was still running could leak the Activity or crash
 *    when it tried to touch UI after the Activity was destroyed. The `finish()` calls
 *    that used to run inside GlobalScope callbacks are now safe because lifecycleScope
 *    cancels automatically when the Activity is destroyed.
 * 3. The two nearly-identical ~90 line blocks that built a `TblBeneficiary` (one in the
 *    "Save" click listener, one in the "Save & Sync" click listener) were extracted into
 *    a single `buildBeneficiary()` function. This removes duplicated logic that had to be
 *    kept in sync by hand and was a common source of the two buttons silently drifting
 *    apart (e.g. the Save button was missing the DGYesAverageDailyHours/DGCapacity fix
 *    that only existed in one copy).
 * 4. `LocationRequest()` (deprecated constructor + deprecated setInterval/setPriority
 *    chain) was replaced with the modern `LocationRequest.Builder` API.
 * 5. `@OptIn(DelicateCoroutinesApi::class)` and the now-unused GlobalScope/DelicateCoroutinesApi
 *    imports were removed since GlobalScope is no longer used.
 *
 * Everything else (XML-bound view names, business/domain logic, validation rules, Hindi
 * copy in dialogs, etc.) was intentionally left unchanged so this stays a drop-in
 * replacement for the same activity_form.xml layout and does not alter behaviour that
 * downstream screens may depend on.
 */
class FormActitvity : AppCompatActivity() {
    private lateinit var repository: Repository
    var binding: ActivityFormBinding? = null
    private lateinit var appDatabase: AppDatabase
    var uploadUuid = ""
    var addRefferalSaveModel: AddRefferalSaveModel? = null
    var editBenefisheryData: TblBeneficiary? = null
    private lateinit var dataBinder: BeneficiaryDataBinder
    private val languages = listOf("Hindi", "English", "Odisha")
    private var isEditMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide() // hide the title bar
        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        appDatabase = AppDatabase(this)
        repository = Repository(api, appDatabase)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_form)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.show(WindowInsetsCompat.Type.statusBars())
        insetsController.isAppearanceLightStatusBars = false // false = white icons

        // Fully transparent status bar to see content behind it
        window.statusBarColor = Color.TRANSPARENT

        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars =
            true

        // Adjust top UI element to avoid overlap with status bar
        ViewCompat.setOnApplyWindowInsetsListener(binding!!.mainLayout) { view, insets ->
            val top = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top
            view.setPadding(0, top, 0, 0)
            insets
        }

        binding?.backB?.setOnClickListener {
            finish()
        }

        addRefferalSaveModel = if (intent.hasExtra("referralData")) {
            intent.getSerializableExtra("referralData") as? AddRefferalSaveModel
        } else {
            null
        }
        editBenefisheryData = if (intent.hasExtra("EditData")) {
            intent.getSerializableExtra("EditData") as? TblBeneficiary
        } else {
            null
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
                        this@FormActitvity, stringLatitude.toDouble(), stringLongituide.toDouble()
                    )
                    binding!!.tvLocation.text = addressString
                }

            } else {
                gpsTracker.enableLoc() // Prompt user to enable location if GPS data is invalid
            }
        } else {
            gpsTracker.enableLoc() // Prompt user to enable location if GPS is off
        }
        setupLanguageSpinner()
        Coroutines.main {
            val languageLabel = repository.getUser()
            binding!!.etLangaguge.setSelection(languages.indexOf(languageLabel!!.Language))
        }

        bindSppiner()
        loadBusinessTypeData()
        loadEnterpriseCategoryTypeData()
        loadNatureSpaceData()
        loadTypeOfRelativeData()
        loadSolarInstallationData()
        loadSpaceAvailableData()
        bindStateSpinner()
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
        binding!!.etRegisterDate.setOnClickListener {
            val calendar = Calendar.getInstance()

            val datePicker = DatePickerDialog(
                this,
                { _, year, month, dayOfMonth ->
                    val selectedDate = "$year-${String.format("%02d", month + 1)}-${
                        String.format(
                            "%02d", dayOfMonth
                        )
                    }"
                    binding!!.etRegisterDate.setText(selectedDate)
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            )

            // Disable future dates
            datePicker.datePicker.maxDate = System.currentTimeMillis()
            datePicker.show()
        }

        binding!!.saveButton.setOnClickListener {
            if (validateFields()) {
                val hasRfFund = getRadioGroupValue(
                    binding!!.radioGroupRfFund, R.id.radioRfYes, R.id.radioRfNo
                )
                val isBankLinked = getRadioGroupValue(
                    binding!!.radioGroupBankLinkage,
                    R.id.radioBankLinkageYes,
                    R.id.radioBankLinkageNo
                )
                val beneficiary = buildBeneficiary(hasRfFund, isBankLinked)

                lifecycleScope.launch(Dispatchers.IO) {
                    repository.saveBeneficery(beneficiary)
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            this@FormActitvity, "Data saved successfully!", Toast.LENGTH_SHORT
                        ).show()
                        finish()
                    }
                }
            }
        }

        binding!!.saveandsyncButton.setOnClickListener {
            Coroutines.main {
                if (validateFields()) {
                    val hasRfFund = getRadioGroupValue(
                        binding!!.radioGroupRfFund, R.id.radioRfYes, R.id.radioRfNo
                    )
                    val isBankLinked = getRadioGroupValue(
                        binding!!.radioGroupBankLinkage,
                        R.id.radioBankLinkageYes,
                        R.id.radioBankLinkageNo
                    )
                    val progressDialog = ProgressDialog(this@FormActitvity)
                    progressDialog.setMessage("Uploading data, please wait...")
                    progressDialog.setCancelable(false)
                    progressDialog.show()

                    val beneficiary = buildBeneficiary(hasRfFund, isBankLinked)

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
                                        withContext(Dispatchers.Main) {
                                            Toast.makeText(
                                                this@FormActitvity,
                                                "Data uploaded successfully, now uploading image...",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }

                                        // Now upload image if available
                                        val photoPath = beneficiary.EnterprisePhotoPath
                                        if (!photoPath.isNullOrEmpty()) {
                                            val imageBase64 = fetchImageFromSDCard(photoPath)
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
                                                    repository.updateIsExported(beneficiary.uuid, 1)
                                                    withContext(Dispatchers.Main) {
                                                        Toast.makeText(
                                                            this@FormActitvity,
                                                            "Image uploaded successfully!",
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                        finish()
                                                    }
                                                } else {
                                                    withContext(Dispatchers.Main) {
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
                                                withContext(Dispatchers.Main) {
                                                    Toast.makeText(
                                                        this@FormActitvity,
                                                        "Failed to encode image!",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                    finish()
                                                }
                                            }
                                        } else {
                                            withContext(Dispatchers.Main) { finish() }
                                        }
                                    } else {
                                        withContext(Dispatchers.Main) {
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
                                    withContext(Dispatchers.Main) {
                                        Toast.makeText(
                                            this@FormActitvity,
                                            "Server error: ${errorResponse ?: "Unknown error"}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        finish()
                                    }
                                }
                            } catch (e: Exception) {
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(
                                        this@FormActitvity,
                                        "Error uploading data: ${e.message}, Data saved locally",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    finish()
                                }
                            } finally {
                                withContext(Dispatchers.Main) { progressDialog.dismiss() }
                            }
                        } else {
                            withContext(Dispatchers.Main) {
                                progressDialog.dismiss()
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

        binding!!.layoutTypeOfMotor.setEndIconOnClickListener {
            Toast.makeText(
                this,
                "Type of Motor( motor name- note  up to 2 digits) in HP",
                Toast.LENGTH_SHORT
            ).show()
        }

        if (addRefferalSaveModel != null) {
            binding!!.nameofowner.setText(addRefferalSaveModel!!.NameofOwner)
            binding!!.primarymobileno.setText(addRefferalSaveModel!!.PrimaryMobileNo)
            reffralid = addRefferalSaveModel!!.ReferralId
            bindDistrictSpinner(preselectedDistrictId = addRefferalSaveModel!!.DistrictId)
        } else {
            bindDistrictSpinner()
            reffralid = 0
        }
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val yearList = mutableListOf<String>()

        yearList.add("Select Year")   // first item

        for (year in 1900..(currentYear + 1)) {
            yearList.add(year.toString())
        }
        val adapter = ArrayAdapter(
            this, android.R.layout.simple_list_item_1, yearList
        )

        binding!!.spinnerYearBusness.setAdapter(adapter)
        Coroutines.main {
            educationEntityList =
                repository.getEducationList() as ArrayList<EducationalAttainmentEntity>

            educationEntityList!!.add(0, EducationalAttainmentEntity(0, "", "शिक्षा स्तर चुनें"))

            val adapterEducation = ArrayAdapter(
                this, android.R.layout.simple_list_item_1, educationEntityList as ArrayList
            )
            adapter.setDropDownViewResource(android.R.layout.simple_list_item_1)
            binding!!.spinnerEducation.adapter = adapterEducation
            if (editBenefisheryData != null) {
                val position =
                    educationEntityList!!.indexOfFirst { it.EducationalAttainmentId == editBenefisheryData!!.EducationalAttainmentId }
                binding!!.spinnerEducation.setSelection(position)
            }
        }

        binding?.shgNetworkLayout?.visibility = View.GONE
        binding!!.radioSHGMember.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.shgmemberYes -> {
                    binding?.shgNetworkLayout?.visibility = View.VISIBLE
                    clearAllShgFields()
                }

                R.id.shgmemberNo -> {
                    clearAllShgFields()
                    binding?.shgNetworkLayout?.visibility = View.GONE
                }
            }
        }
        if (editBenefisheryData != null) {
            isEditMode = true

            uploadUuid = editBenefisheryData!!.uuid.toString()
            // Text fields
            binding!!.etRegisterDate.setText(editBenefisheryData!!.RegisterDate)

            binding!!.alternatemobileno.setText(editBenefisheryData!!.AlternateMobileNo)

            binding!!.etVillage.setText(editBenefisheryData!!.Village)
            binding!!.pincode.setText(editBenefisheryData!!.Pincode.toString())
            binding!!.primarymobileno.setText(editBenefisheryData!!.PrimaryMobileNo)
            binding!!.nameofenterprise.setText(editBenefisheryData!!.NameofEnterprise)
            binding!!.nameofowner.setText(editBenefisheryData!!.NameofEnterpriseOwner)
            binding!!.nameofgardiuan.setText(editBenefisheryData!!.NameofGuardian)
            binding!!.pariwarmesadhya.setText(editBenefisheryData!!.NameofSHGMember)
            binding!!.typeofenterpriseother.setText(editBenefisheryData!!.EnterpriseBusinId_other)
            binding!!.natureofspaceother.setText(editBenefisheryData!!.NatureofSpace_other)
            binding!!.capacityofdg.setText(editBenefisheryData!!.DGCapacity)
            binding!!.etDieselSet.setText(editBenefisheryData!!.DGYesAverageDailyHours)
            binding!!.etDOB.setText(editBenefisheryData!!.DOB)
            binding!!.tvLocation.text = editBenefisheryData!!.Location
            binding!!.spaceAvalibleArea.setText(editBenefisheryData!!.SpaceAvailable_Area)
            binding!!.avragecapacityofdg.setText(editBenefisheryData!!.DGAverageExpense)
            binding!!.typeofMotor.setText(editBenefisheryData!!.IfYesTypeofMotor)
            binding!!.seconderymobileno.setText(editBenefisheryData!!.WhatsAppMobileNo)
            binding!!.editLoadAssessment.setText(editBenefisheryData!!.LoadEnterprisekW)
            binding!!.etRemarks.setText(editBenefisheryData!!.Remarks)

            // new fields
            binding!!.monthlyincomeinput.setText(
                editBenefisheryData?.MonthlyBusinessRevenue?.toString() ?: ""
            )

            binding!!.etTotalBusinessYears.setText(
                editBenefisheryData?.BusinessOperatingHistoryTotalYear?.toInt()?.toString() ?: ""
            )

            binding!!.etBusinessDays.setText(
                editBenefisheryData?.DailyOperatingDays?.toString() ?: ""
            )

            binding!!.etBusinessHours.setText(
                editBenefisheryData?.DailyOperatingHours?.toString() ?: ""
            )

            binding!!.etTotalPeople.setText(
                editBenefisheryData?.NoofEmployeesRegular?.toString() ?: ""
            )

            binding!!.etPaidEmployees.setText(
                editBenefisheryData?.NoofPaidEmployees?.toString() ?: ""
            )

            binding!!.etFemaleEmployees.setText(
                editBenefisheryData?.NoofWomenEmployees?.toString() ?: ""
            )

            if (editBenefisheryData!!.EducationalAttainmentId == 13) {
                binding!!.etOtherEducation.setText(editBenefisheryData!!.OtherEducationalAttainment)
                binding!!.etOtherEducation.visibility = View.VISIBLE
            }
            when (editBenefisheryData?.YesNoEnterprisePwD) {
                "Yes" -> binding!!.rgDivyang.check(R.id.rbYes)
                "No" -> binding!!.rgDivyang.check(R.id.rbNo)
                else -> binding!!.rgDivyang.clearCheck()
            }

            // -------------------- BUSINESS START YEAR SPINNER --------------------
            editBenefisheryData?.BusinessOperatingHistoryYear?.let { year ->
                val position = yearList.indexOf(year.toString())
                if (position >= 0) {
                    binding!!.spinnerYearBusness.setSelection(position)
                }
            }

            // Gender radio buttons
            if (editBenefisheryData!!.EnterpriseOwner_Gender == "Male") {
                binding!!.radioGroupGender.check(R.id.male)
            } else {
                binding!!.radioGroupGender.check(R.id.female)
            }

            if (editBenefisheryData!!.Guardian_Gender == "Male") {
                binding!!.radioGroupGenderGardian.check(R.id.malegar)
            } else {
                binding!!.radioGroupGenderGardian.check(R.id.femalegar)
            }

            // Yes/No radio groups
            if (editBenefisheryData!!.YNDieselGenerator == "Yes") binding!!.diselUpuog.check(R.id.diselUpuogYes)
            else binding!!.diselUpuog.check(R.id.diselUpuogNo)

            if (editBenefisheryData!!.YNFinancialSupport == "Yes") binding!!.radiogrpFinicailsupport.check(
                R.id.radiogrp_finicailsupportyes
            )
            else binding!!.radiogrpFinicailsupport.check(R.id.radiogrpfinicailsupportno)

            if (editBenefisheryData!!.YNGovtSchemessubsidy == "Yes") {
                binding!!.rgSolarSchemes.check(
                    R.id.rgSolarschemeyes
                )
                binding!!.tilSchemeName.visibility = View.VISIBLE
                binding!!.etSchemeName.setText(editBenefisheryData!!.YesNameofscheme)

            } else {
                binding!!.rgSolarSchemes.check(R.id.rgSolarschemeno)
                binding!!.tilSchemeName.visibility = View.GONE
            }

            if (editBenefisheryData!!.YNGridconnection == "Yes") binding!!.pasGridConnection.check(R.id.pasGridConnectionyes)
            else binding!!.pasGridConnection.check(R.id.pasGridConnectionno)

            if (editBenefisheryData!!.YNMotorAppliances == "Yes") binding!!.rgMotorAppliances.check(
                R.id.motoraplincesyesf
            )
            else binding!!.rgMotorAppliances.check(R.id.motoraplincesno)

            // SHG Member
            if (editBenefisheryData!!.SHGMember == 1) {

                binding!!.radioSHGMember.check(R.id.shgmemberYes)
                binding!!.etCLFName.setText(editBenefisheryData!!.CLF.toString())
                binding!!.etSHGName.setText(editBenefisheryData!!.NameofSHG.toString())
                binding!!.etVOName.setText(editBenefisheryData!!.VO.toString())
                binding!!.etshgyear.setText(editBenefisheryData!!.YearOfSHG.toString())
                if (editBenefisheryData!!.SHGReceivedRFFund == "Yes") binding!!.radioGroupRfFund.check(
                    R.id.radioRfYes
                )
                else binding!!.radioGroupRfFund.check(R.id.radioRfNo)
                if (editBenefisheryData!!.BankLinkageDone == "Yes") binding!!.radioGroupBankLinkage.check(
                    R.id.radioBankLinkageYes
                )
                else binding!!.radioGroupBankLinkage.check(R.id.radioBankLinkageNo)
            } else binding!!.radioSHGMember.check(R.id.shgmemberNo)

            selectedDistrictId = editBenefisheryData!!.DistrictId!!
            selectedBlockId = editBenefisheryData!!.BlockId!!
            selectedGPId = editBenefisheryData!!.GPId!!
            stringLatitude = editBenefisheryData!!.Latitude.toString()
            stringLongituide = editBenefisheryData!!.Longitude.toString()
            if (editBenefisheryData!!.PrimaryMobileNo == editBenefisheryData!!.WhatsAppMobileNo) {
                binding!!.checkprimaryorwhatsp.isChecked = true
                binding!!.seconderymobileno.isEnabled = false
            } else {
                binding!!.checkprimaryorwhatsp.isChecked = false
                binding!!.seconderymobileno.isEnabled = true
            }
            adarImageName = editBenefisheryData!!.EnterprisePhotoPath.toString()
            reffralid = editBenefisheryData!!.ReferralId
            binding!!.imvGeoTagDisplay.setImageBitmap(fetchImageBase64(editBenefisheryData!!.EnterprisePhotoPath.toString()))
        } else {
            uploadUuid = UUID.randomUUID().toString()
        }
        binding!!.imgInfoMonthlyIncome.setOnClickListener {
            AlertDialog.Builder(this).setTitle("मासिक कुल बिक्री / Monthly Business Revenue ")
                .setMessage(
                    "• अगर आपको सही रूपए का पक्का पता नहीं है, तो कृपया एक अनुमान बताएं।\n" + "[फील्ड स्टाफ: सबसे हाल ही में पूरे हुए महीने के बारे में पूछें]\n" + "(जैसे, अगर नवंबर में इंटरव्यू ले रहे हैं, तो अक्टूबर के बारे में पूछें)\n\n" + "• अगर उत्तरदाता को उस महीने का याद नहीं है, तो पूछें:\n" + "\"एक आम महीने में, अनुमानित कितनी बिक्री होती है?\"\n\n" + "-----------------------------\n\n" + "• If you are unsure of the exact amount, please provide your best estimate.\n" + "[Field Staff: Ask for the most recently completed month]\n" + "(e.g., if interviewing in November, ask about October)\n\n" + "• If the respondent cannot recall the specific month, ask:\n" + "\"In a typical month, what is the approximate sale?\""
                ).setPositiveButton("ठीक है", null).show()
        }

        binding!!.imgInfoBusinessYears.setOnClickListener {
            AlertDialog.Builder(this).setTitle("रोज़ाना काम के घंटे / Daily Operating Hours")
                .setMessage(
                    "a) पिछले 7 दिनों में आपका यह बिज़नेस कितने दिन खुला या संचालित रहा है?\n" + "जवाब: दिन (0–7) _______\n\n" +
                            "b) जिन दिनों यह बिज़नेस चालू या संचालित रहता है, उन दिनों यह आम तौर पर रोज़ कितने घंटे खुला रहता है? \n" + "जवाब: घंटे प्रति दिन _______\n\n" +
                            "[ फील्ड स्टाफ़: अगर घंटे हर दिन अलग-अलग होते हैं, तो चालू दिनों का औसत पूछें ]\n" + "[ घंटे दशमलव में भी स्वीकार करें (जैसे 8.5, 2.5, 4.5 घंटे) ]\n\n" +
                            "a) During the last 7 days, for how many days was this business operational?\n" + "Response: Days (0–7) _______\n\n" +
                            "b) On the days when this business operates, how many hours per day is it typically open?\n" + "Response: Hours per day _______\n\n" +
                            "[ Field Staff: If hours vary by day, ask for average across operating days ]\n" + "[ Accept fractional hours (e.g., 8.5, 2.5, 4.5 hours) ]"
                ).setPositiveButton("ठीक है", null).show()
        }
        binding!!.imgInfoBusnessOpratingyear.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("बिज़नेस ऑपरेटिंग हिस्ट्री / Business Operating History").setMessage(
                    "a)आपने यह बिज़नेस किस साल में शुरू किया था?\n" + "जवाब: साल (YYYY फॉर्मेट) _______\n\n" +
                            "b) पिछले कितने वर्षों (कुल) से आप अपना बिज़नेस चला रहे हैं ?\n" + "जवाब: केवल कुल साल _______\n" + "(वर्तमान साल और इस साल के महीनों को शामिल न करें)\n\n" +
                            "a) In which year did you start operating this business?\n" + "Response: Year (YYYY format) _______\n\n" +
                            "b) How many complete years has this business been operating?\n" + "Response: ______ years\n" + "(Consider only complete years, not the present year or months)"
                ).setPositiveButton("ठीक है", null).show()
        }
        binding!!.imgEducationInfo.setOnClickListener {
            AlertDialog.Builder(this).setTitle("शैक्षिक योग्यता/Educational Attainment").setMessage(
                "“पूरी की” का मतलब है कि आपने वह स्तर पूरा कर लिया है और आपको सर्टिफिकेट मिला है या आप अगले स्तर पर चले गए हैं।\n\n" +
                        "What is the highest level of education you have completed?\n" + "By \"completed,\" we mean you finished that level and received a certificate or moved to the next level."
            ).setPositiveButton("ठीक है", null).show()
        }
        binding!!.imgInfoKarmchari.setOnClickListener {
            AlertDialog.Builder(this).setTitle("कर्मचारियों की संख्या / Number of Employees")
                .setMessage(
                    "a) अभी इस बिज़नेस में आपको मिला कर और कितने लोग काम करते हैं?\n" + "जवाब: कुल नियमित कर्मचारी _______\n\n" +
                            "b) इन कर्मचारियों में से कितने लोगों को सैलरी मिलती है (आपको छोड़कर)?  \n" + "जवाब: सैलरी पाने वाले कुल कर्मचारी _______\n\n" +
                            "c) सैलरी पाने वाले कर्मचारियों में से कितनी महिलाएं हैं?\n" + "जवाब: कुल महिला कर्मचारी _______\n\n" +
                            "(कभी-कभी काम करने वालों को अपने जवाब में शामिल न करें)\n\n" +
                            "a) How many people are currently working in this business, including yourself?\n" + "Response: Total regular employees _______\n\n" +
                            "b) Of these workers, how many are paid employees (excluding yourself)?\n" + "Response: Total paid employees _______\n\n" +
                            "c) Of the paid employees, how many are women?\n" + "Response: Total women employees _______"
                ).setPositiveButton("ठीक है", null).show()
        }

        binding!!.spinnerEducation.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>, view: View?, position: Int, id: Long
                ) {
                    if (position == 0) {
                        selectedEducationId = null
                        binding!!.layoutOtherEducation.visibility = View.GONE
                        binding!!.etOtherEducation.setText("")
                        otherEducationText = null
                        return
                    }

                    // Entity index = position - 1
                    val entity = educationEntityList!![position]

                    selectedEducationId = entity.EducationalAttainmentId
                    val selectedText =
                        parent.getItemAtPosition(position) as EducationalAttainmentEntity
                    toast(selectedEducationId.toString())
                    if (selectedText.EducationalAttainmentEng == "अन्य औपचारिक शिक्षा") {
                        binding!!.layoutOtherEducation.visibility = View.VISIBLE
                    } else {
                        binding!!.layoutOtherEducation.visibility = View.GONE
                        binding!!.etOtherEducation.setText("")
                        otherEducationText = null
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }

        binding!!.etBusinessHours.addTextChangedListener(object : TextWatcher {

            override fun afterTextChanged(s: Editable?) {
                s ?: return

                val text = s.toString()

                // Allow only one decimal point
                if (text.count { it == '.' } > 1) {
                    s.delete(text.length - 1, text.length)
                    return
                }

                // Allow only 1 digit after decimal
                if (text.contains(".")) {
                    val parts = text.split(".")
                    if (parts.size == 2 && parts[1].length > 1) {
                        s.delete(s.length - 1, s.length)
                    }
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        binding!!.rgSolarSchemes.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.rgSolarschemeyes -> {
                    binding!!.tilSchemeName.visibility = View.VISIBLE
                }

                R.id.rgSolarschemeno -> {
                    binding!!.tilSchemeName.visibility = View.GONE
                    binding!!.etSchemeName.text?.clear()
                }
            }
        }

        val currentYearshg = Calendar.getInstance().get(Calendar.YEAR) // Gets current year

        binding!!.etshgyear.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                when {
                    s?.length == 4 -> {
                        try {
                            val year = s.toString().toInt()
                            when {
                                year !in 2004..currentYearshg -> {
                                    binding!!.shgYearLayout.error =
                                        "Year must be between 2005 and $currentYearshg"
                                }

                                else -> binding!!.shgYearLayout.error = null
                            }
                        } catch (e: NumberFormatException) {
                            binding!!.shgYearLayout.error = "Invalid year"
                        }
                    }

                    (s?.length ?: 0) > 0 -> {
                        binding!!.shgYearLayout.error = "Year must be 4 digits"
                    }

                    else -> binding!!.shgYearLayout.error = null
                }
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        binding!!.etDieselSet.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                when {
                    s.isNullOrBlank() -> {
                        binding!!.layoutDiselSet.error = null
                    }

                    s.toString().toIntOrNull() == null -> {
                        binding!!.layoutDiselSet.error = "Please enter a valid number"
                    }

                    else -> {
                        try {
                            val hours = s.toString().toInt()
                            when {
                                hours < 0 -> {
                                    binding!!.layoutDiselSet.error = "Hours cannot be negative"
                                }

                                hours > 24 -> {
                                    binding!!.layoutDiselSet.error = "Hours cannot exceed 24"
                                }

                                else -> {
                                    binding!!.layoutDiselSet.error = null
                                }
                            }
                        } catch (e: NumberFormatException) {
                            binding!!.layoutDiselSet.error = "Invalid input"
                        }
                    }
                }
            }

            override fun afterTextChanged(s: Editable?) {}
        })
    }

    /**
     * Single source of truth for building a [TblBeneficiary] from the current form state.
     * Both the "Save" and "Save & Sync" buttons call this instead of duplicating ~90 lines
     * of field mapping, which previously made it easy for the two flows to drift apart.
     */
    private fun buildBeneficiary(hasRfFund: Any?, isBankLinked: Any?): TblBeneficiary {
        return TblBeneficiary(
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
            NameofGuardian = binding!!.nameofgardiuan.text.toString(),
            NameofSHG = binding!!.etSHGName.text.toString(),
            NameofSHGMember = binding!!.pariwarmesadhya.text.toString(),
            NatureofSpaceId = selectedNatureSpaceId,
            NatureofSpace_other = binding!!.natureofspaceother.text.toString(),
            OtherSourceEnergyMachineId = "",
            Pincode = binding!!.pincode.text.toString().toInt(),
            PrimaryMobileNo = binding!!.primarymobileno.text.toString(),
            Selection_RegCode = "",
            SiteAddress1st = "",
            SiteAddress2nd = "",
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
            YNFinancialSupport = if (binding!!.radiogrpFinicailsupport.checkedRadioButtonId == R.id.radiogrp_finicailsupportyes) "Yes" else "No",
            YNGovtSchemessubsidy = if (binding!!.rgSolarSchemes.checkedRadioButtonId == R.id.rgSolarschemeyes) "Yes" else "No",
            YNGridconnection = if (binding!!.pasGridConnection.checkedRadioButtonId == R.id.pasGridConnectionyes) "Yes" else "No",
            YNMotorAppliances = if (binding!!.rgMotorAppliances.checkedRadioButtonId == R.id.motoraplincesyesf) "Yes" else "No",
            YearOfSHG = binding!!.etshgyear.text.toString(),
            uuid = uploadUuid,
            isExported = 0,
            DGAverageExpense = binding?.avragecapacityofdg?.text.toString(),
            IfYesTypeofMotor = binding?.typeofMotor?.text.toString(),
            isExportedImage = 0,
            ReferralId = reffralid,
            SHGMember = if (binding!!.radioSHGMember.checkedRadioButtonId == R.id.shgmemberYes) 1 else 0,
            IfYesSHGMISCode = "",
            SHGReceivedRFFund = hasRfFund.toString(),
            SHGReceivedCIFFund = "",
            RepaymentHappening = "",
            BankLinkageDone = isBankLinked.toString(),
            RegisterDate = binding!!.etRegisterDate.text.toString(),
            YesNoEnterprisePwD = if (binding!!.rgDivyang.checkedRadioButtonId == R.id.rbYes) "Yes"
            else if (binding!!.rgDivyang.checkedRadioButtonId == R.id.rbNo) "No"
            else null,

            MonthlyBusinessRevenue = binding!!.monthlyincomeinput.text?.toString()?.trim()
                ?.toFloatOrNull(),        // Float?

            BusinessOperatingHistoryYear = binding!!.spinnerYearBusness.selectedItem?.toString()
                ?.takeIf { it != "Select year" }?.toIntOrNull(),          // Int?

            BusinessOperatingHistoryTotalYear = binding!!.etTotalBusinessYears.text?.toString()
                ?.trim()?.toFloatOrNull(),        // Float?

            DailyOperatingDays = binding!!.etBusinessDays.text?.toString()?.trim()
                ?.toIntOrNull(),          // Int? (0–7)

            DailyOperatingHours = binding!!.etBusinessHours.text?.toString()?.trim()
                ?.toFloatOrNull(),        // Float?

            NoofEmployeesRegular = binding!!.etTotalPeople.text?.toString()?.trim()
                ?.toIntOrNull(),          // Int?

            NoofPaidEmployees = binding!!.etPaidEmployees.text?.toString()?.trim()
                ?.toIntOrNull(),          // Int?

            NoofWomenEmployees = binding!!.etFemaleEmployees.text?.toString()?.trim()
                ?.toIntOrNull(),
            EducationalAttainmentId = selectedEducationId,
            OtherEducationalAttainment = binding!!.etOtherEducation.text.toString(),
            YesNameofscheme = binding!!.etSchemeName.text.toString(),
            EnterpriseCategory = selectedEnterpriseCategoryId,
            EnterpriseCategoryOther = binding!!.inputEnterpriseCategoryOther.text.toString(),
            LoadEnterprisekW = binding!!.editLoadAssessment.text.toString(),
            Remarks = binding!!.etRemarks.text.toString()
        )
    }

    private var cachedJsonArray: JSONArray? = null

    private fun setupLanguageSpinner() {

        val adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_item, languages
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        binding!!.etLangaguge.adapter = adapter

        binding!!.etLangaguge.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {

            override fun onItemSelected(
                parent: AdapterView<*>, view: View?, position: Int, id: Long
            ) {

                val selectedLanguage = languages[position]

                Prefs.putString("language", selectedLanguage)

                dataBinder = BeneficiaryDataBinder(
                    this@FormActitvity, selectedLanguage
                )

                // NO API CALL HERE
                cachedJsonArray?.let {
                    dataBinder.bindDataToForm(it)
                } ?: loadLabelsAndBind(selectedLanguage)
            }

            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
    }

    var educationEntityList: ArrayList<EducationalAttainmentEntity>? = null

    var selectedEducationId: Int? = null
    var otherEducationText: String? = null
    private suspend fun saveApiDataToRoom(
        response: List<Map<String, LanguageLabel>>
    ) {

        val list = mutableListOf<BeneficiaryFieldEntity>()

        response.forEach { map ->
            map.forEach { (key, value) ->
                list.add(
                    BeneficiaryFieldEntity(
                        fieldName = key,
                        englishLabel = value.English ?: "",
                        hindiLabel = value.Hindi ?: "",
                        odishaLabel = value.Odisha ?: "",
                        karnatakLabel = value.Karnatak ?: ""
                    )
                )
            }
        }

        repository.deleteAllFields()

        repository.insertAllFields(list)
    }

    private fun roomDataToJsonArray(
        list: List<BeneficiaryFieldEntity>
    ): JSONArray {

        val jsonArray = JSONArray()

        list.forEach { item ->
            val obj = JSONObject()
            val inner = JSONObject()

            inner.put("English", item.englishLabel)
            inner.put("Hindi", item.hindiLabel)
            inner.put("Odisha", item.odishaLabel)
            inner.put("Karnataka", item.karnatakLabel)

            obj.put(item.fieldName, inner)

            jsonArray.put(obj)
        }

        return jsonArray
    }

    private fun <T> getIndexFromId(
        list: List<T>, selectedId: Int?, getId: (T) -> Int
    ): Int {
        if (selectedId == null) return 0
        val index = list.indexOfFirst { getId(it) == selectedId }
        return if (index >= 0) index + 1 else 0
    }

    private fun loadLabelsAndBind(selectedLanguage: String) {

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                // INTERNET AVAILABLE
                if (NetworkUtils.isNetworkAvailable(this@FormActitvity)) {

                    val response = repository.getBeneficiaryModel(selectedLanguage)

                    if (response.Success) {

                        // SAVE ROOM
                        saveApiDataToRoom(response.Data)

                        val jsonArray = convertToJsonArray(response.Data)

                        cachedJsonArray = jsonArray

                        withContext(Dispatchers.Main) {
                            dataBinder.bindDataToForm(jsonArray)
                        }

                    } else {
                        loadFromRoom()
                    }

                } else {
                    // NO INTERNET
                    loadFromRoom()
                }

            } catch (e: Exception) {
                e.printStackTrace()
                loadFromRoom()
            }
        }
    }

    private suspend fun loadFromRoom() {

        val roomData = repository.getAllFields()

        if (roomData.isNotEmpty()) {

            val jsonArray = roomDataToJsonArray(roomData)

            cachedJsonArray = jsonArray

            withContext(Dispatchers.Main) {
                dataBinder.bindDataToForm(jsonArray)
            }

        } else {
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    this@FormActitvity, "No Offline Data Found", Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // =========================
    // CONVERT API → JSONArray
    // =========================
    private fun convertToJsonArray(
        response: List<Map<String, LanguageLabel>>
    ): JSONArray {

        val jsonArray = JSONArray()

        response.forEach { map ->
            val obj = JSONObject()

            map.forEach { (key, value) ->
                val inner = JSONObject()
                inner.put("Hindi", value.Hindi)
                inner.put("English", value.English)
                inner.put("Odisha", value.Odisha)
                inner.put("Karnataka", value.Karnatak)

                obj.put(key, inner)
            }

            jsonArray.put(obj)
        }

        return jsonArray
    }

    private fun clearAllShgFields() {
        // Clear EditTexts
        binding!!.etCLFName.text?.clear()
        binding!!.etSHGName.text?.clear()
        binding!!.etshgyear.text?.clear()
        binding!!.etVOName.text?.clear()

        // Clear RadioGroups
        binding!!.radioGroupRfFund.clearCheck()
        binding!!.radioGroupBankLinkage.clearCheck()
    }

    private fun getRadioGroupValue(radioGroup: RadioGroup, yesId: Int, noId: Int): Any? {
        return when (radioGroup.checkedRadioButtonId) {
            yesId -> "Yes"
            noId -> "No"
            else -> JSONObject.NULL
        }
    }

    var reffralid: Int? = 0
    private fun getVersionReturn(): String {
        return try {
            val pInfo = packageManager.getPackageInfo(packageName, 0)
            pInfo.versionName
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
            "Unknown Version"
        }.toString()
    }

    private fun saveTextLocally(textData: String, fileName: String) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // Scoped Storage - Save in Downloads Folder (Android 10+)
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
                // Older Android Versions (Below 10)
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
                s: CharSequence?, start: Int, count: Int, after: Int
            ) {
            }

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    var adarImageName = ""

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        // Low-RAM devices can kill this Activity while the camera app is in the
        // foreground. Without saving these, onActivityResult comes back to a freshly
        // recreated Activity with mCurrentPhotoPath/fileName reset to null/"" and the
        // photo pipeline crashes or silently fails on exactly those devices.
        outState.putString("mCurrentPhotoPath", mCurrentPhotoPath)
        outState.putString("fileName", fileName)
        outState.putString("fileNameOld", fileNameOld)
        outState.putString("adarImageName", adarImageName)
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        mCurrentPhotoPath = savedInstanceState.getString("mCurrentPhotoPath")
        fileName = savedInstanceState.getString("fileName") ?: ""
        fileNameOld = savedInstanceState.getString("fileNameOld") ?: ""
        adarImageName = savedInstanceState.getString("adarImageName") ?: adarImageName
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode != CAMERA_REQUEST_CODE1 || resultCode != Activity.RESULT_OK) {
            return
        }

        try {
            if (mCurrentPhotoPath.isNullOrEmpty()) {
                Toast.makeText(
                    this,
                    "Could not find the captured photo. Please try taking the photo again.",
                    Toast.LENGTH_SHORT
                ).show()
                return
            }

            val bitmap = decodeSampledBitmap(mCurrentPhotoPath!!, 1024, 1024)

            if (bitmap == null) {
                Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show()
                return
            }

            binding?.imvGeoTagDisplay?.setImageBitmap(bitmap)

            adarImageName = fileName

            saveCompressImageToSDCardNew(bitmap)

            dialogPreviewImage(bitmap, CAMERA_REQUEST_CODE1)
        } catch (e: OutOfMemoryError) {
            Log.e("Camera", "OutOfMemoryError while processing captured photo: ${e.message}")
            Toast.makeText(
                this,
                "This device ran out of memory processing the photo. Please try again.",
                Toast.LENGTH_LONG
            ).show()
        } catch (e: Exception) {
            // Last-resort safety net: on the handful of devices/ROMs that behave
            // unexpectedly here (odd camera intents, storage quirks, etc.) we now show
            // a message instead of taking the whole Activity down.
            Log.e("Camera", "Unexpected error handling camera result: ${e.message}", e)
            Toast.makeText(this, "Something went wrong loading the photo. Please try again.", Toast.LENGTH_LONG).show()
        }
    }

    fun decodeSampledBitmap(path: String, reqWidth: Int, reqHeight: Int): Bitmap? {

        val srcFile = File(path)
        if (!srcFile.exists() || srcFile.length() == 0L) {
            // Some OEM camera apps write to a different path than the one we handed
            // them via FileProvider, or write it a moment after RESULT_OK is delivered.
            // Decoding a missing/empty file used to throw here and crash the app;
            // now we fail safely and let the caller show "Failed to load image".
            Log.e("Camera", "Photo file missing or empty at: $path")
            return null
        }

        return try {
            val options = BitmapFactory.Options()
            options.inJustDecodeBounds = true
            BitmapFactory.decodeFile(path, options)

            if (options.outWidth <= 0 || options.outHeight <= 0) {
                // decodeFile couldn't even read bounds -> corrupt/partial file.
                Log.e("Camera", "Could not decode image bounds for: $path")
                return null
            }

            options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
            options.inJustDecodeBounds = false
            options.inPreferredConfig = Bitmap.Config.RGB_565

            BitmapFactory.decodeFile(path, options)
        } catch (e: OutOfMemoryError) {
            // Some devices hand back very large camera images; if we still run out of
            // memory even after downsampling, fail safely instead of crashing.
            Log.e("Camera", "OutOfMemoryError decoding photo: ${e.message}")
            null
        } catch (e: Exception) {
            Log.e("Camera", "Error decoding photo: ${e.message}")
            null
        }
    }

    fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {

        val height = options.outHeight
        val width = options.outWidth
        var inSampleSize = 1

        if (height > reqHeight || width > reqWidth) {

            val halfHeight = height / 2
            val halfWidth = width / 2

            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }

        return inSampleSize
    }

    private suspend fun fetchImageFromSDCard(imageName: String): String {
        var workPhotoBase64 = ""
        val imagesDir: File? = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        val imgFile = File("$imagesDir/$imageName")

        val compressedImageFile = Compressor.compress(this, imgFile) {
            quality(30)
            size(524_288) // Max 512 KB
        }
        if (compressedImageFile.exists()) {
            val bitmapm: Bitmap = BitmapFactory.decodeFile(compressedImageFile.absolutePath)
            val outputStream = ByteArrayOutputStream()
            bitmapm.compress(Bitmap.CompressFormat.JPEG, 30, outputStream)
            workPhotoBase64 = Base64.encodeToString(outputStream.toByteArray(), Base64.DEFAULT)
        }
        return workPhotoBase64
    }

    @Throws(IOException::class)
    fun getRotateImage(photoPath: String?, bitmap: Bitmap): Bitmap? {
        val ei = ExifInterface(photoPath!!)
        val orientation = ei.getAttributeInt(
            ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_UNDEFINED
        )
        return when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> rotateImage(bitmap, 90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> rotateImage(bitmap, 180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> rotateImage(bitmap, 270f)
            ExifInterface.ORIENTATION_NORMAL -> bitmap
            else -> bitmap
        }
    }

    private fun rotateImage(source: Bitmap, angle: Float): Bitmap? {
        val matrix = Matrix()
        matrix.postRotate(angle)
        return Bitmap.createBitmap(
            source, 0, 0, source.width, source.height, matrix, true
        )
    }

    private fun saveCompressImageToSDCardNew(bitmap: Bitmap) {

        val file = createFile() ?: run {
            Log.e("Camera", "File creation failed while saving compressed image.")
            return
        }
        fileName = file.name

        try {
            val bos = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 30, bos)
            val bitmapdata = bos.toByteArray()

            var fos: FileOutputStream? = null
            try {
                fos = FileOutputStream(file)
                fos.write(bitmapdata)
                fos.flush()
            } finally {
                try {
                    fos?.close()
                } catch (e: IOException) {
                    e.printStackTrace()
                }
            }
        } catch (e: IllegalStateException) {
            // bitmap.compress() throws this if the Bitmap was already recycled by the
            // system (can happen under memory pressure right after a camera capture).
            Log.e("Camera", "Bitmap already recycled, could not save image: ${e.message}")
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
                    parent: AdapterView<*>, view: View?, position: Int, id: Long
                ) {
                    typeOfbuisnessinstall = if (position == 0) {
                        0
                    } else {
                        businessList[position - 1].BusinessInstallation_Id
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }

        if (editBenefisheryData != null) {
            val position =
                businessList.indexOfFirst { it.BusinessInstallation_Id == editBenefisheryData!!.CategoryBusinessInstallationId }
            binding!!.typeOfbuisnessinstall.setSelection(position + 1)
        }

        binding?.spinnerNatureOfSpace?.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>, view: View?, position: Int, id: Long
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
    var selectedEnterpriseCategoryId = 0

    private fun loadBusinessTypeData() {
        Coroutines.main {
            val stateList = repository.getAllTypeOfEnterPrise()
            val districtNames =
                listOf("Select Type Of Enterprise") + stateList.map { it.BusinessTypeInEng }

            // Show current selection as text on a Button/TextView
            var currentSelectedName = "Select Type Of Enterprise"

            // Set initial display text
            binding?.spinnerOptions?.text = currentSelectedName

            // Open SearchableSpinner on click
            binding?.spinnerOptions?.setOnClickListener {
                SearchableSpinner.show(
                    context = this@FormActitvity,
                    title = "Select Type Of Enterprise",
                    items = districtNames,
                    selectedItem = currentSelectedName
                ) { index, item ->

                    currentSelectedName = item
                    binding?.spinnerOptions?.text = item

                    if (index == 0) {
                        // "Select Type Of Enterprise" selected
                        binding?.layoutenterprseother?.visibility = View.GONE
                        selectedBusinessId = 0
                    } else {
                        val selectedNatureSpace = stateList[index - 1]
                        selectedBusinessId = selectedNatureSpace.BusinessType_Id

                        val type = selectedNatureSpace.BusinessTypeInEng

                        when (type.lowercase()) {
                            "other", "cowshed / milk / dairy" -> {
                                binding?.layoutenterprseother?.visibility = View.VISIBLE
                                binding?.typeofenterpriseother?.requestFocus()
                            }

                            else -> {
                                binding?.layoutenterprseother?.visibility = View.GONE
                            }
                        }
                    }
                }
            }

            // Pre-select for addRefferalSaveModel
            if (addRefferalSaveModel != null) {
                val position = stateList.indexOfFirst {
                    it.BusinessType_Id - 1 == addRefferalSaveModel!!.TypeofEnterprise
                }
                if (position >= 1) {
                    val item = districtNames[position]
                    currentSelectedName = item
                    binding?.spinnerOptions?.text = item

                    val selectedNatureSpace = stateList[position - 1]
                    selectedBusinessId = selectedNatureSpace.BusinessType_Id

                    if (selectedNatureSpace.BusinessTypeInEng.equals("Other", ignoreCase = true)) {
                        binding?.layoutenterprseother?.visibility = View.VISIBLE
                    } else {
                        binding?.layoutenterprseother?.visibility = View.GONE
                    }
                }
            }

            // Pre-select for editBenefisheryData
            if (editBenefisheryData != null) {
                val position = stateList.indexOfFirst {
                    it.BusinessType_Id == editBenefisheryData!!.TypeofEnterpriseBusinId
                }
                if (position >= 0) {
                    val item = districtNames[position + 1]
                    currentSelectedName = item
                    binding?.spinnerOptions?.text = item

                    val selectedNatureSpace = stateList[position]
                    selectedBusinessId = selectedNatureSpace.BusinessType_Id
                    val type = selectedNatureSpace.BusinessTypeInEng.trim()

                    if (type in listOf("Other", "Cowshed / Milk / Dairy")) {
                        binding?.layoutenterprseother?.visibility = View.VISIBLE
                        binding?.typeofenterpriseother?.requestFocus()
                    } else {
                        binding?.layoutenterprseother?.visibility = View.GONE
                    }
                }
            }
        }
    }

    private fun loadEnterpriseCategoryTypeData() {
        Coroutines.main {
            val stateList = repository.getAllEnterpriseCategory()
            val districtNames =
                listOf("Select Type Of Enterprise Category") + stateList.map { it.EnterpriseCategoryEng }

            // Show current selection as text on a Button/TextView
            var currentSelectedName: String? = "Select Type Of Enterprise Category"

            // Set initial display text
            binding?.sppinerEnterpriseCategory?.text = currentSelectedName

            // Open SearchableSpinner on click
            binding?.sppinerEnterpriseCategory?.setOnClickListener {
                SearchableSpinner.show(
                    context = this@FormActitvity,
                    title = "Select Type Of Enterprise Category",
                    items = districtNames as List<String>,
                    selectedItem = currentSelectedName
                ) { index, item ->

                    currentSelectedName = item
                    binding?.sppinerEnterpriseCategory?.text = item

                    if (index == 0) {
                        // "Select Type Of Enterprise" selected
                        binding?.layoutEnterpriseCategoryOther?.visibility = View.GONE
                        selectedEnterpriseCategoryId = 0
                    } else {
                        val selectedNatureSpace = stateList[index - 1]
                        selectedEnterpriseCategoryId = selectedNatureSpace.EnterpriseCategoryId
                        binding?.inputEnterpriseCategoryOther?.setText("")
                        if (selectedNatureSpace.EnterpriseCategoryEng.equals(
                                "Others", ignoreCase = true
                            )
                        ) {
                            // Show the additional input field if "Other" is selected
                            binding?.layoutEnterpriseCategoryOther?.visibility = View.VISIBLE
                            binding?.layoutEnterpriseCategoryOther?.requestFocus()
                        } else {
                            // Hide the additional input field for other selections
                            binding?.layoutEnterpriseCategoryOther?.visibility = View.GONE
                        }
                    }
                }
            }

            // Pre-select for editBenefisheryData
            if (editBenefisheryData != null) {
                val position = stateList.indexOfFirst {
                    it.EnterpriseCategoryId == editBenefisheryData!!.EnterpriseCategory
                }

                if (position >= 0) {
                    val item = districtNames[position + 1]
                    currentSelectedName = item
                    binding?.sppinerEnterpriseCategory?.text = item

                    val selectedNatureSpace = stateList[position]
                    selectedEnterpriseCategoryId = selectedNatureSpace.EnterpriseCategoryId

                    if (selectedNatureSpace.EnterpriseCategoryEng.equals(
                            "Others", ignoreCase = true
                        )
                    ) {
                        binding?.layoutEnterpriseCategoryOther?.visibility = View.VISIBLE
                    } else {
                        binding?.layoutEnterpriseCategoryOther?.visibility = View.GONE
                    }
                }
            }
        }
    }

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
                    parent: AdapterView<*>, view: View?, position: Int, id: Long
                ) {
                    if (position == 0) {
                        // "Select Item" selected, hide the additional field
                        binding?.layoutnatureofspaceother?.visibility = View.GONE
                        selectedNatureSpaceId = -1
                    } else {
                        val selectedNatureSpace = natureSpaceList[position - 1]
                        selectedNatureSpaceId = selectedNatureSpace.NatureSpace_Id

                        if (selectedNatureSpace.NatureSpaceInEng.equals(
                                "Other", ignoreCase = true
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
        if (editBenefisheryData != null) {
            val position =
                natureSpaceList.indexOfFirst { it.NatureSpace_Id == editBenefisheryData!!.NatureofSpaceId }
            binding!!.spinnerNatureOfSpace.setSelection(position + 1)
            binding!!.natureofspaceother.setText(editBenefisheryData!!.NatureofSpace_other)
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
        // NOTE: the UI spinner for "type of relative" is currently not present in the
        // layout (it was removed upstream), so this only loads the reference data that
        // other parts of the form still read via `typeOfRelativeList`.
    }

    private fun loadSolarInstallationData() {
        val inputStream = resources.openRawResource(R.raw.solar_installation)
        val reader = InputStreamReader(inputStream)
        val type = object : TypeToken<List<SolarInstallation>>() {}.type
        solarInstallationList = Gson().fromJson(reader, type)

        val solarInstallationNames =
            listOf("Select Item") + solarInstallationList.map { it.SolarInstallationInEng }

        val adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, solarInstallationNames
        )
        binding?.spinnerSolarInstallation?.adapter = adapter

        binding?.spinnerSolarInstallation?.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>, view: View?, position: Int, id: Long
                ) {
                    if (position > 0) {
                        val selectedSolarInstallation = solarInstallationList[position - 1]
                        selectedSolarInstallationId = selectedSolarInstallation.SolarInstallation_Id
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }
        if (editBenefisheryData != null) {
            val position =
                solarInstallationList.indexOfFirst { it.SolarInstallation_Id == editBenefisheryData!!.SolarInstallationId }
            binding!!.spinnerSolarInstallation.setSelection(position + 1)
        }
    }

    private fun loadSpaceAvailableData() {
        val inputStream = resources.openRawResource(R.raw.space_available)
        val reader = InputStreamReader(inputStream)
        val type = object : TypeToken<List<SpaceAvailable>>() {}.type
        spaceAvailableList = Gson().fromJson(reader, type)

        val spaceAvailableNames =
            listOf("Select Item") + spaceAvailableList.map { it.SpaceAvailableInEng }

        val adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, spaceAvailableNames
        )
        binding?.spaceAvalibleSppiner?.adapter = adapter

        binding?.spaceAvalibleSppiner?.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>, view: View?, position: Int, id: Long
                ) {
                    if (position > 0) {
                        val selectedSpaceAvailable = spaceAvailableList[position - 1]
                        selectedSpaceAvailableId = selectedSpaceAvailable.SpaceAvailable_Id
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }

        if (editBenefisheryData != null) {
            val position =
                spaceAvailableList.indexOfFirst { it.SpaceAvailable_Id == editBenefisheryData!!.SpaceAvailableId }
            binding!!.spaceAvalibleSppiner.setSelection(position + 1)
        }
    }

    private fun bindStateSpinner() {
        Coroutines.main {
            val stateList = repository.getAllStates()
            val stateNames = stateList.map { it.StateName }

            val adapter =
                ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, stateNames)
            binding!!.etState.adapter = adapter

            binding!!.etState.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>, view: View?, position: Int, id: Long
                ) {
                    val selectedState = stateList[position]
                    selectedStateId = selectedState.StateId_pk
                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }
        }
    }

    var districtList: List<District>? = null
    private fun bindDistrictSpinner(preselectedDistrictId: Int? = null) {
        Coroutines.main {
            districtList = repository.getDistrictsByState()
            val districtNames = listOf("Select District") + districtList!!.map { it.DistrictName }

            val adapter =
                ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, districtNames)
            binding!!.etDistrict.adapter = adapter

            // Wait for Spinner layout before selecting
            binding!!.etDistrict.post {
                if (preselectedDistrictId != null) {
                    val index =
                        districtList!!.indexOfFirst { it.DistrictId_pk == preselectedDistrictId }
                    if (index >= 0) {
                        binding!!.etDistrict.setSelection(index + 1, false)
                    }
                }
            }

            binding!!.etDistrict.onItemSelectedListener =
                object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(
                        parent: AdapterView<*>, view: View?, position: Int, id: Long
                    ) {
                        if (position > 0) {
                            val selectedDistrict = districtList!![position - 1]
                            selectedDistrictId = selectedDistrict.DistrictId_pk
                            bindBlockSpinner(selectedDistrictId)
                        }
                    }

                    override fun onNothingSelected(parent: AdapterView<*>) {}
                }
            if (editBenefisheryData != null) {
                binding!!.etDistrict.setSelection(
                    getIndexFromId(districtList!!, selectedDistrictId) { it.DistrictId_pk })
            }
        }
    }

    var blockList: List<Block>? = null

    var gpList: List<GP>? = null

    private fun setUpLocationListener() {
        val fusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(this)
        // Get the current location update every 2 seconds with high accuracy.
        val locationRequest =
            LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000L)
                .setMinUpdateIntervalMillis(2000L)
                .build()

        if (ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            // Permission not granted; the caller is expected to request it and retry.
            return
        }

        fusedLocationProviderClient.requestLocationUpdates(
            locationRequest, object : LocationCallback() {
                override fun onLocationResult(locationResult: LocationResult) {
                    super.onLocationResult(locationResult)
                    for (location in locationResult.locations) {
                        if (!isEditMode) {
                            stringLatitude = location.latitude.toString()
                            stringLongituide = location.longitude.toString()
                        }
                        DialogUtil.stopProgressDisplay()
                    }
                }
            }, Looper.myLooper()
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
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
                        this, getString(R.string.location_permission_not_granted), Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private suspend fun getFormattedAddress(
        context: Context, latitude: Double, longitude: Double
    ): String {
        return withContext(Dispatchers.IO) {
            try {
                val geocoder = Geocoder(context, Locale.getDefault())
                @Suppress("DEPRECATION")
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
                    ).filter { it.isNotBlank() }.joinToString(", ")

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
            binding!!.imageView5.text = "v$versionString"
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
        }
    }

    private var stringLatitude = ""
    private var stringLongituide = ""
    private val LOCATION_PERMISSION_REQUEST_CODE = 999

    private fun takePicture1(imageNumber: Int) {

        val file = createFile()

        if (file == null || file.absolutePath.isEmpty()) {
            Log.e("Camera", "File creation failed.")
            Toast.makeText(this, "Unable to create file for image.", Toast.LENGTH_SHORT).show()
            return
        }

        mCurrentPhotoPath = file.absolutePath

        fileNameOld = file.name
        fileName = file.name

        Log.d("Camera", "File path: $mCurrentPhotoPath")

        val uri = try {
            FileProvider.getUriForFile(
                this, "${applicationContext.packageName}.fileprovider", file
            )
        } catch (e: IllegalArgumentException) {
            // Thrown when res/xml/file_paths.xml doesn't declare the folder the file was
            // created in (e.g. getExternalFilesDir(Pictures) missing an
            // <external-files-path> entry on some OEM storage layouts). This used to
            // crash the app the moment the camera button was tapped on those devices.
            Log.e("Camera", "FileProvider could not resolve a URI for $file: ${e.message}")
            Toast.makeText(this, "Unable to open camera: storage path not configured.", Toast.LENGTH_SHORT).show()
            return
        }

        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
            putExtra(MediaStore.EXTRA_OUTPUT, uri)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        if (intent.resolveActivity(packageManager) == null) {
            // No camera app available on this device/build.
            Toast.makeText(this, "No camera app found on this device.", Toast.LENGTH_SHORT).show()
            return
        }

        // Grant URI permissions to all camera apps (important for Realme, Xiaomi, etc.)
        val resInfoList =
            packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)

        for (resolveInfo in resInfoList) {
            val pkgName = resolveInfo.activityInfo.packageName
            grantUriPermission(
                pkgName,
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
        return try {
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())

            val storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES)

            if (storageDir == null) {
                toast("Storage directory is null")
                return null
            }

            val imageFile = File.createTempFile(
                "JPEG_${timeStamp}_", ".jpg", storageDir
            )

            mCurrentPhotoPath = imageFile.absolutePath

            imageFile

        } catch (e: Exception) {
            e.printStackTrace()
            null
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
        val alYear = c.get(Calendar.YEAR)
        val alMonthOfYear = c.get(Calendar.MONTH)
        val alDayOfMonth = c.get(Calendar.DAY_OF_MONTH)
        val dpd = DatePickerDialog(
            this, DatePickerDialog.OnDateSetListener { _, year, monthOfYear, dayOfMonth ->
                datePicker = true
                val dateSelected =
                    year.toString() + "-" + getProperFormat(monthOfYear + 1) + "-" + (getProperFormat(
                        dayOfMonth
                    ))
                binding?.etDOB?.setText(dateSelected)
            }, alYear, alMonthOfYear, alDayOfMonth
        )
        val fifteenYearsAgo = Calendar.getInstance().apply {
            add(Calendar.YEAR, -15)
        }

        dpd.datePicker.maxDate = fifteenYearsAgo.timeInMillis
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

    private fun scrollToView(view: View) {
        binding?.scrollView?.postDelayed({
            val y = view.top - (binding?.scrollView?.height ?: 0) / 3
            binding?.scrollView?.smoothScrollTo(0, if (y > 0) y else 0)
            view.requestFocus()
        }, 150)
    }

    private fun validateFields(): Boolean {

        // Register Date
        if (binding!!.etRegisterDate.text.isNullOrBlank()) {
            binding!!.registrainLayout.error = "Please select Register Date"
            scrollToView(binding!!.etRegisterDate)
            return false
        } else {
            binding!!.registrainLayout.error = null
        }

        // Location
        if (binding!!.tvLocation.text.toString().isBlank()) {
            binding!!.tvLocation.error = "Please select location or turn on GPS"
            scrollToView(binding!!.tvLocation)
            return false
        }

        // District
        if (binding!!.etDistrict.selectedItemPosition == 0) {
            showToast("Please select a District")
            scrollToView(binding!!.etDistrict)
            return false
        }

        // Block
        if (selectedBlockId == 0) {
            showToast("Please select a Block")
            scrollToView(binding!!.etBlock)
            return false
        }

        // GP
        if (selectedGPId == 0) {
            showToast("Please select a Gram Panchayat")
            scrollToView(binding!!.etGrampanchyat)
            return false
        }

        // Village
        if (binding!!.etVillage.text.isNullOrBlank()) {
            binding!!.villageLayout.error = "Village Name is required"
            scrollToView(binding!!.etVillage)
            return false
        } else {
            binding!!.villageLayout.error = null
        }

        // SHG Member
        if (binding!!.radioSHGMember.checkedRadioButtonId == -1) {
            showToast("Please select whether the person is a SHG member")
            scrollToView(binding!!.radioSHGMember)
            return false
        }

        val isShgMember =
            binding!!.radioSHGMember.checkedRadioButtonId == R.id.shgmemberYes

        if (isShgMember) {

            if (binding!!.etCLFName.text.isNullOrBlank()) {
                binding!!.clfLayout.error = "CLF Name is required"
                scrollToView(binding!!.etCLFName)
                return false
            } else {
                binding!!.clfLayout.error = null
            }

            if (binding!!.etSHGName.text.isNullOrBlank()) {
                binding!!.shgLayout.error = "SHG Name is required"
                scrollToView(binding!!.etSHGName)
                return false
            } else {
                binding!!.shgLayout.error = null
            }

            val shgYearText = binding!!.etshgyear.text?.toString()?.trim()

            val yearValidation = validateSHGYear(shgYearText)

            if (!yearValidation.first) {
                binding!!.shgYearLayout.error = yearValidation.second
                scrollToView(binding!!.etshgyear)
                return false
            } else {
                binding!!.shgYearLayout.error = null
            }

            if (binding!!.pariwarmesadhya.text.isNullOrBlank()) {
                binding!!.nameofshgmemberLayout.error =
                    "Name of SHG Member in family is required"

                scrollToView(binding!!.nameofshgmemberLayout)
                return false
            } else {
                binding!!.nameofshgmemberLayout.error = null
            }

            if (binding!!.etVOName.text.isNullOrBlank()) {
                binding!!.voLayout.error = "VO Name is required"
                scrollToView(binding!!.etVOName)
                return false
            } else {
                binding!!.voLayout.error = null
            }

            if (binding!!.radioGroupBankLinkage.checkedRadioButtonId == -1) {
                showToast("Please select whether bank linkage is done")
                scrollToView(binding!!.radioGroupBankLinkage)
                return false
            }
        }

        // Enterprise Name
        if (binding!!.nameofenterprise.text.isNullOrBlank()) {
            binding!!.nameofenterpriseLayout.error =
                "Name of Enterprise is required"

            scrollToView(binding!!.nameofenterpriseLayout)
            return false

        } else {
            binding!!.nameofenterpriseLayout.error = null
        }

        // Business Type
        if (selectedBusinessId == 0) {
            showToast("Select Type of Enterprise")
            scrollToView(binding!!.spinnerOptions)
            return false
        }

        val selectedItem = binding!!.spinnerOptions.text.toString()

        if (selectedItem.equals("Other", true)
            && binding!!.typeofenterpriseother.text.isNullOrEmpty()
        ) {
            binding!!.layoutenterprseother.error =
                "Please enter the type of enterprise"

            scrollToView(binding!!.typeofenterpriseother)
            return false

        } else {
            binding!!.layoutenterprseother.error = null
        }

        // Enterprise Category
        if (selectedEnterpriseCategoryId == 0) {
            showToast("Select Type of Enterprise Category")
            scrollToView(binding!!.sppinerEnterpriseCategory)
            return false
        }

        val selectedItemCat =
            binding!!.sppinerEnterpriseCategory.text.toString()

        if (selectedItemCat.equals("Others", true)
            && binding!!.inputEnterpriseCategoryOther.text.isNullOrEmpty()
        ) {
            binding!!.layoutEnterpriseCategoryOther.error =
                "Please enter enterprise category"

            scrollToView(binding!!.layoutEnterpriseCategoryOther)
            return false

        } else {
            binding!!.layoutEnterpriseCategoryOther.error = null
        }

        // Owner Name
        if (binding!!.nameofowner.text.isNullOrBlank()) {
            binding!!.nameofownerLayout.error = "Owner Name is required"
            scrollToView(binding!!.nameofownerLayout)
            return false
        } else {
            binding!!.nameofownerLayout.error = null
        }

        // Gender
        if (binding!!.radioGroupGender.checkedRadioButtonId == -1) {
            showToast("Select Gender")
            scrollToView(binding!!.radioGroupGender)
            return false
        }

        // DOB
        if (binding!!.etDOB.text.isNullOrBlank()) {
            binding!!.dobLayout.error = "Date of Birth is required"
            scrollToView(binding!!.dobLayout)
            return false
        } else {
            binding!!.dobLayout.error = null
        }

        // Guardian Name
        if (binding!!.nameofgardiuan.text.isNullOrBlank()) {
            binding!!.nameofgardiyanLayout.error =
                "Guardian Name is required"

            scrollToView(binding!!.nameofgardiyanLayout)
            return false

        } else {
            binding!!.nameofgardiyanLayout.error = null
        }

        // Guardian Gender
        if (binding!!.radioGroupGenderGardian.checkedRadioButtonId == -1) {
            showToast("Select Gender for Guardian")
            scrollToView(binding!!.radioGroupGenderGardian)
            return false
        }

        // Mobile
        if (binding!!.primarymobileno.text.isNullOrBlank()) {
            binding!!.primarymobilenoLayout.error =
                "Primary Mobile Number is required"

            scrollToView(binding!!.primarymobilenoLayout)
            return false

        } else if (!isValidPhoneNumber(
                binding!!.primarymobileno.text.toString()
            )
        ) {
            binding!!.primarymobilenoLayout.error =
                "Enter valid 10 digit mobile number"

            scrollToView(binding!!.primarymobileno)
            return false

        } else {
            binding!!.primarymobilenoLayout.error = null
        }

        // Pincode
        if (binding!!.pincode.text.isNullOrBlank()) {
            binding!!.pincodeLayout.error = "Pin Code is required"
            scrollToView(binding!!.pincodeLayout)
            return false
        } else {
            binding!!.pincodeLayout.error = null
        }
        if (binding!!.typeOfbuisnessinstall.selectedItemPosition == 0) {
            showToast("Please select Type of Business Install")
            scrollToView(binding!!.typeOfbuisnessinstall)
            return false
        }

        if (binding!!.spaceAvalibleSppiner.selectedItemPosition == 0) {
            showToast("Please select space available")
            scrollToView(binding!!.spaceAvalibleSppiner)
            return false
        }

        if (binding!!.spaceAvalibleArea.text.toString().trim().isEmpty()) {
            binding!!.spaceAvalibleAreaLayout.error = "Enter Space Available Area (sq.ft)"
            scrollToView(binding!!.spaceAvalibleAreaLayout)
            return false
        } else binding!!.spaceAvalibleAreaLayout.error = null

        if (binding!!.spinnerNatureOfSpace.selectedItemPosition == 0) {
            showToast("Please select Nature of Space")
            scrollToView(binding!!.spinnerNatureOfSpace)
            return false
        }

        val selectedItemk = binding!!.spinnerNatureOfSpace.selectedItem.toString()
        if (selectedItemk.equals(
                "Other", ignoreCase = true
            ) && binding!!.natureofspaceother.text.toString().trim().isEmpty()
        ) {
            binding!!.natureofspaceother.error = "Please specify Nature of Space"
            scrollToView(binding!!.natureofspaceother)
            return false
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
        if (binding!!.rgSolarschemeyes.isChecked) {
            val schemeName = binding!!.etSchemeName.text.toString().trim()

            if (schemeName.isEmpty()) {
                binding!!.tilSchemeName.error = "Please enter scheme name"
                scrollToView(binding!!.tilSchemeName)
                return false
            } else {
                binding!!.tilSchemeName.error = null
            }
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
            scrollToView(binding!!.saveButton) // or image container
            return false
        }
        if (binding!!.rgDivyang.checkedRadioButtonId == -1) {
            Toast.makeText(this, "कृपया दिव्यांग से संबंधित विकल्प चुनें", Toast.LENGTH_SHORT)
                .show()
            return false
        }
        if (binding!!.monthlyincomeinput.text.isNullOrBlank()) {
            binding!!.layoutAMonthlyIncome.error = "यह फ़ील्ड अनिवार्य है"
            binding!!.monthlyincomeinput.requestFocus()
            return false
        } else {
            binding!!.layoutAMonthlyIncome.error = null
        }

        // Business Start Year Spinner
        if (binding!!.spinnerYearBusness.selectedItemPosition == 0) {
            Toast.makeText(this, "कृपया बिज़नेस शुरू करने का वर्ष चुनें", Toast.LENGTH_SHORT).show()
            binding!!.spinnerYearBusness.requestFocus()
            return false
        }

        // Total Business Years
        val yearsText =
            binding!!.etTotalBusinessYears.text.toString().trim()

        if (yearsText.isEmpty()) {
            binding!!.layoutBusinessHoursduration.error =
                "यह फ़ील्ड अनिवार्य है"

            scrollToView(binding!!.layoutBusinessHoursduration)
            binding!!.etTotalBusinessYears.requestFocus()

            return false

        } else {
            binding!!.layoutBusinessHoursduration.error = null
        }

        val years = yearsText.toIntOrNull()

        if (years == null) {
            binding!!.layoutBusinessHoursduration.error =
                "कृपया सही संख्या दर्ज करें"

            scrollToView(binding!!.layoutBusinessHoursduration)

            return false

        } else {
            binding!!.layoutBusinessHoursduration.error = null
        }

        if (years > 100) {
            binding!!.layoutBusinessHoursduration.error =
                "कृपया 100 से कम वर्ष दर्ज करें"

            scrollToView(binding!!.layoutBusinessHoursduration)

            return false

        } else {
            binding!!.layoutBusinessHoursduration.error = null
        }

        // Business Days
        val days =
            binding!!.etBusinessDays.text.toString().trim().toIntOrNull()

        if (days == null) {
            binding!!.layoutBusinessDays.error =
                "कृपया सही संख्या दर्ज करें"

            scrollToView(binding!!.layoutBusinessDays)

            return false

        } else {
            binding!!.layoutBusinessDays.error = null
        }

        if (days !in 0..7) {
            binding!!.layoutBusinessDays.error =
                "मान्य मान 0 से 7 के बीच दर्ज करें"

            scrollToView(binding!!.layoutBusinessDays)

            return false

        } else {
            binding!!.layoutBusinessDays.error = null
        }

        // Business Hours
        val hoursText =
            binding!!.etBusinessHours.text.toString().trim()

        if (hoursText.isEmpty()) {
            binding!!.layoutBusinessHours.error =
                "कृपया घंटे दर्ज करें"

            scrollToView(binding!!.layoutBusinessHours)

            return false

        } else {
            binding!!.layoutBusinessHours.error = null
        }

        val hours = hoursText.toDoubleOrNull()

        if (hours == null) {
            binding!!.layoutBusinessHours.error =
                "कृपया सही संख्या दर्ज करें"

            scrollToView(binding!!.layoutBusinessHours)

            return false

        } else {
            binding!!.layoutBusinessHours.error = null
        }

        if (hours <= 0 || hours > 24) {
            binding!!.layoutBusinessHours.error =
                "कृपया 1 से 24 घंटे के बीच मान दर्ज करें"

            scrollToView(binding!!.layoutBusinessHours)

            return false

        } else {
            binding!!.layoutBusinessHours.error = null
        }

        // Total People
        if (binding!!.etTotalPeople.text.isNullOrBlank()) {
            binding!!.layoutTotalPeople.error =
                "यह फ़ील्ड अनिवार्य है"

            scrollToView(binding!!.layoutTotalPeople)

            return false

        } else {
            binding!!.layoutTotalPeople.error = null
        }

        // Paid Employees
        if (binding!!.etPaidEmployees.text.isNullOrBlank()) {
            binding!!.layoutPaidEmployees.error =
                "यह फ़ील्ड अनिवार्य है"

            scrollToView(binding!!.layoutPaidEmployees)

            return false

        } else {
            binding!!.layoutPaidEmployees.error = null
        }

        // Female Employees
        if (binding!!.etFemaleEmployees.text.isNullOrBlank()) {
            binding!!.layoutFemaleEmployees.error =
                "यह फ़ील्ड अनिवार्य है"

            scrollToView(binding!!.layoutFemaleEmployees)

            return false

        } else {
            binding!!.layoutFemaleEmployees.error = null
        }

        // Education
        if (binding!!.spinnerEducation.selectedItemPosition == 0) {
            Toast.makeText(
                this,
                "कृपया शिक्षा स्तर चुनें",
                Toast.LENGTH_SHORT
            ).show()

            return false
        }

        // Other Education
        val selectedEducation =
            binding!!.spinnerEducation.selectedItem.toString()

        if (selectedEducation == "अन्य औपचारिक शिक्षा") {
            if (binding!!.etOtherEducation.text.isNullOrBlank()) {
                binding!!.layoutOtherEducation.error =
                    "कृपया अन्य शिक्षा दर्ज करें"

                scrollToView(binding!!.layoutOtherEducation)

                return false

            } else {
                binding!!.layoutOtherEducation.error = null
            }
        }

        // Technical Load
        if (binding!!.editLoadAssessment.text.isNullOrBlank()) {
            binding!!.layoutLoadAssessment.error =
                "Please enter technical load assessment"

            scrollToView(binding!!.layoutLoadAssessment)

            return false

        } else {
            binding!!.layoutLoadAssessment.error = null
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
            val bitmapl = getScreenShotFromView(container)
            if (bitmapl != null) {
                if (ids == CAMERA_REQUEST_CODE1) {
                    binding?.imvGeoTagDisplay?.setImageBitmap(bitmapl)
                    saveCompressImageToSDCardNew(bitmapl, 50)
                    adarImageName = fileName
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
        // On some devices the confirm button can be tapped before the dialog has
        // completed its first layout pass, so view.width/height are still 0 here.
        // Bitmap.createBitmap(0, 0, ...) throws IllegalArgumentException and used to
        // crash the app right after taking a photo. Force a measure/layout pass first
        // and bail out safely if the view still has no size.
        if (view.width <= 0 || view.height <= 0) {
            view.measure(
                View.MeasureSpec.makeMeasureSpec(view.width, View.MeasureSpec.UNSPECIFIED),
                View.MeasureSpec.makeMeasureSpec(view.height, View.MeasureSpec.UNSPECIFIED)
            )
            view.layout(0, 0, view.measuredWidth, view.measuredHeight)
        }
        if (view.width <= 0 || view.height <= 0) {
            Log.e("FormActitvity", "Cannot capture screenshot: view has zero size")
            return null
        }

        var screenshot: Bitmap? = null
        try {
            val screenBtmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            screenshot = screenBtmp.copy(Bitmap.Config.ARGB_8888, true)
            val canvas = Canvas(screenshot)
            view.draw(canvas)
        } catch (e: OutOfMemoryError) {
            Log.e("FormActitvity", "OutOfMemoryError capturing screenshot: ${e.message}")
        } catch (e: Exception) {
            Log.e("FormActitvity", "Failed to capture screenshot because: ${e.message}")
        }
        return screenshot
    }

    private fun saveCompressImageToSDCardNew(bitmap: Bitmap, quality: Int) {

        val imagesDir: File? = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        val file = File("$imagesDir/$fileName")
        if (file.exists()) {
            fileName = file.name

            val bos = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, bos)
            val bitmapdata = bos.toByteArray()

            var fos: FileOutputStream? = null
            try {
                fos = FileOutputStream(file)
                fos.write(bitmapdata)
                fos.flush()
            } catch (e: FileNotFoundException) {
                e.printStackTrace()
            } catch (e: IOException) {
                e.printStackTrace()
            } finally {
                try {
                    fos?.close()
                } catch (e: IOException) {
                    e.printStackTrace()
                }
            }
        }
    }

    private fun fetchImageBase64(imageName: String): Bitmap? {
        val imagesDir: File? = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        val imgFile = File("$imagesDir/$imageName")
        return if (imgFile.exists()) {
            BitmapFactory.decodeFile(imgFile.absolutePath)
        } else {
            null
        }
    }

    private fun bindBlockSpinner(districtId: Int) {

        Coroutines.main {

            blockList = repository.getBlocksByDistrict(districtId)
            val blockNames = blockList!!.map { it.BlockName }

            // Reset selection
            selectedBlockId = 0
            binding!!.etBlock.text = "Select Block ▾"
            binding!!.etBlock.setTextColor(Color.parseColor("#999999"))

            // Click pe searchable dialog open
            binding!!.etBlock.setOnClickListener {

                if (blockNames.isEmpty()) {
                    Toast.makeText(this, "No blocks available", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                SearchableSpinner.show(
                    context = this,
                    title = "Select Block",
                    items = blockNames,
                    selectedItem = binding!!.etBlock.text.toString()
                        .takeIf { it != "Select Block ▾" }

                ) { index, item ->

                    val selected = blockList!![index]

                    selectedBlockId = selected.BlockId_pk
                    binding!!.etBlock.text = item
                    binding!!.etBlock.setTextColor(Color.parseColor("#111111"))

                    // Load GP
                    bindGPSpinner(selectedBlockId)
                }
            }

            // Default value for Add model
            addRefferalSaveModel?.let { model ->
                val position = blockList!!.indexOfFirst {
                    it.BlockId_pk == model.BlockId
                }

                if (position >= 0) {
                    val block = blockList!![position]
                    selectedBlockId = block.BlockId_pk
                    binding!!.etBlock.text = block.BlockName
                    binding!!.etBlock.setTextColor(Color.parseColor("#111111"))

                    bindGPSpinner(selectedBlockId)
                }
            }

            // Default value for Edit model
            editBenefisheryData?.let { model ->
                val position = blockList!!.indexOfFirst {
                    it.BlockId_pk == model.BlockId
                }

                if (position >= 0) {
                    val block = blockList!![position]
                    selectedBlockId = block.BlockId_pk
                    binding!!.etBlock.text = block.BlockName
                    binding!!.etBlock.setTextColor(Color.parseColor("#111111"))

                    bindGPSpinner(selectedBlockId)
                }
            }
        }
    }

    private fun bindGPSpinner(blockId: Int) {

        Coroutines.main {

            gpList = repository.getGPsByBlock(blockId)
            val gpNames = gpList!!.map { it.GPName }

            // Reset GP selection
            selectedGPId = 0
            binding!!.etGrampanchyat.text = "Select GP ▾"
            binding!!.etGrampanchyat.setTextColor(Color.parseColor("#999999"))

            binding!!.etGrampanchyat.setOnClickListener {

                if (gpNames.isEmpty()) {
                    Toast.makeText(this, "No GP available", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                SearchableSpinner.show(
                    context = this,
                    title = "Select GP",
                    items = gpNames,
                    selectedItem = binding!!.etGrampanchyat.text.toString()
                        .takeIf { it != "Select GP ▾" }

                ) { index, item ->

                    val selectedGP = gpList!![index]

                    selectedGPId = selectedGP.GPId_pk
                    binding!!.etGrampanchyat.text = item
                    binding!!.etGrampanchyat.setTextColor(Color.parseColor("#111111"))
                }
            }

            // Edit case: GP auto select
            editBenefisheryData?.let {
                val position = gpList!!.indexOfFirst { gp ->
                    gp.GPId_pk == it.GPId
                }

                if (position >= 0) {
                    val gp = gpList!![position]

                    selectedGPId = gp.GPId_pk
                    binding!!.etGrampanchyat.text = gp.GPName
                    binding!!.etGrampanchyat.setTextColor(Color.parseColor("#111111"))
                }
            }
        }
    }

    private fun validateSHGYear(yearText: String?): Pair<Boolean, String?> {
        return when {
            yearText.isNullOrBlank() || yearText == "0" -> {
                Pair(false, "Establishment Year of SHG is required")
            }

            yearText.length != 4 -> {
                Pair(false, "Year must be exactly 4 digits")
            }

            else -> {
                try {
                    val year = yearText.toInt()
                    val currentYear = Calendar.getInstance().get(Calendar.YEAR)

                    when {
                        year < 2004 -> {
                            Pair(false, "Year must be 2005 or later")
                        }

                        year > currentYear -> {
                            Pair(false, "Year cannot be in the future")
                        }

                        else -> Pair(true, null)
                    }
                } catch (e: NumberFormatException) {
                    Pair(false, "Invalid year format")
                }
            }
        }
    }

    private fun validateDieselSetHours(hoursText: String?): Pair<Boolean, String?> {
        return when {
            hoursText.isNullOrBlank() -> {
                Pair(false, "Average daily hours of operation is required")
            }

            hoursText.toIntOrNull() == null -> {
                Pair(false, "Please enter a valid number")
            }

            else -> {
                try {
                    val hours = hoursText.toInt()
                    when {
                        hours < 0 -> {
                            Pair(false, "Hours cannot be negative")
                        }

                        hours > 24 -> {
                            Pair(false, "Hours cannot exceed 24")
                        }

                        else -> Pair(true, null)
                    }
                } catch (e: NumberFormatException) {
                    Pair(false, "Invalid input")
                }
            }
        }
    }
}
