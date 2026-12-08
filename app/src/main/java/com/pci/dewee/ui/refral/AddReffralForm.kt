package com.pci.dewee.ui.refral

import android.app.DatePickerDialog
import android.app.ProgressDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.pci.dewee.databinding.ActivityFormReffralBinding
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.network.RetrofitClient
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.login.TblBeneficiary
import com.pci.dewee.utill.Coroutines
import com.pci.dewee.utill.NetworkUtils
import com.pixplicity.easyprefs.library.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class AddReffralForm : AppCompatActivity() {
    private lateinit var binding: ActivityFormReffralBinding
    private lateinit var repository: Repository
    private lateinit var appDatabase: AppDatabase
    var editReferralData: AddRefferalSaveModel? = null
    var uuid = ""

    /** Referral Date, "yyyy-MM-dd" format me. */
    var selectedReferralDate = ""
    private val referralDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide() // hide the title bar

        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        appDatabase = AppDatabase(this)
        repository = Repository(api, appDatabase)
        // Inflate view binding
        binding = ActivityFormReffralBinding.inflate(layoutInflater)
        setContentView(binding.root)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.show(WindowInsetsCompat.Type.statusBars())
        insetsController.isAppearanceLightStatusBars = false // false = white icons

        // Fully transparent status bar to see content behind it
        window.statusBarColor = Color.TRANSPARENT
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars =
            true

        editReferralData = if (intent.hasExtra("referralData")) {
            intent.getSerializableExtra("referralData") as? AddRefferalSaveModel
        } else {
            null
        }
        // Adjust top UI element to avoid overlap with status bar
        ViewCompat.setOnApplyWindowInsetsListener(binding.mainLayout) { view, insets ->
            val top = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top
            view.setPadding(0, top, 0, 0)
            insets
        }
        binding.backB.setOnClickListener {
            finish()
        }
        // Setup Spinners
        bindStateSpinner()
        bindDistrictSpinner()
        setupSpinners()
        setupReferralDate()
        setupValidation()
        getVersion()

        if (editReferralData != null) {
            // 1. Text fields
            binding.etVillage.setText(editReferralData!!.Address)
            binding.etOwnerName.setText(editReferralData!!.NameofOwner)
            binding.etMobileNumber.setText(editReferralData!!.PrimaryMobileNo)
            uuid = editReferralData!!.uuid
            // Purani referral ki date (null ho sakti hai, purane records me)
            setReferralDate(editReferralData!!.ReferralDate.orEmpty())

        } else {
            uuid = UUID.randomUUID().toString()
            // Naye referral par default aaj ki date
            setReferralDate(referralDateFormat.format(Date()))
        }
    }

    // ---------------------------------------------------------------------
    // Referral Date (max 7 din peeche tak, future nahi)
    // ---------------------------------------------------------------------
    private fun setReferralDate(date: String) {
        selectedReferralDate = date
        binding.etReferralDate.setText(date)
        binding.tilReferralDate.error = null
    }

    /** Sabse purani allowed date: aaj se 7 din pehle, din ki shuruaat. */
    private fun minReferralDateMillis(): Long = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, -MAX_BACKDATE_DAYS)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun setupReferralDate() {
        binding.etReferralDate.setOnClickListener {
            val cal = Calendar.getInstance()
            try {
                if (selectedReferralDate.isNotEmpty()) {
                    referralDateFormat.parse(selectedReferralDate)?.let { cal.time = it }
                }
            } catch (_: Exception) {
            }
            DatePickerDialog(
                this,
                { _, y, m, d ->
                    setReferralDate("%04d-%02d-%02d".format(Locale.US, y, m + 1, d))
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).apply {
                datePicker.minDate = minReferralDateMillis()
                datePicker.maxDate = System.currentTimeMillis()
            }.show()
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

    private fun setupValidation() {
        // Handle form submission (e.g., button click)
        binding.saveButton.setOnClickListener {
            if (validateForm()) {
                val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
                val currentDateTime = dateFormat.format(Date())
                val referralData = AddRefferalSaveModel(
                    StateId = selectedStateId,
                    Address = binding.etVillage.text.toString(),
                    BlockId = selectedBlockId,
                    CreatedBy = Prefs.getString("userId"),
                    DistrictId = selectedDistrictId,
                    IsBeneficiaryProcessed = true,
                    IsMobile = true,
                    NameofOwner = binding.etOwnerName.text.toString(),
                    PrimaryMobileNo = binding.etMobileNumber.text.toString(),
                    SynDate = currentDateTime,
                    TypeofEnterprise = selectedTypeOfEnterPriseId,
                    Version = getVersionReturn(),
                    uuid = uuid,
                    isExported = 0,
                    ReferralId = 0,
                    ReferralDate = selectedReferralDate
                )
                GlobalScope.launch(Dispatchers.IO) {

                    repository.saveReffralLocalData(referralData)
                    runOnUiThread {
                        Toast.makeText(
                            this@AddReffralForm,
                            "Data saved successfully!",
                            Toast.LENGTH_SHORT
                        ).show()
                        finish()
                    }
                }
                // You can now save or send the data
            }
        }
        binding.saveandsyncButton.setOnClickListener {
            if (validateForm()) {
                val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
                val currentDateTime = dateFormat.format(Date())
                val referralData = AddRefferalSaveModel(
                    StateId = selectedStateId,
                    Address = binding.etVillage.text.toString(),
                    BlockId = selectedBlockId,
                    CreatedBy = Prefs.getString("userId"),
                    DistrictId = selectedDistrictId,
                    IsBeneficiaryProcessed = true,
                    IsMobile = true,
                    NameofOwner = binding.etOwnerName.text.toString(),
                    PrimaryMobileNo = binding.etMobileNumber.text.toString(),
                    SynDate = currentDateTime,
                    TypeofEnterprise = selectedTypeOfEnterPriseId,
                    Version = getVersionReturn(),
                    uuid = uuid,
                    isExported = 0,
                    ReferralId = 0,
                    ReferralDate = selectedReferralDate
                )
                lifecycleScope.launch(Dispatchers.IO) {
                    repository.saveReffralLocalData(referralData)
                    if (NetworkUtils.isNetworkAvailable(this@AddReffralForm)) {
                        Coroutines.main {
                            val progressDialog = ProgressDialog(this@AddReffralForm)
                            progressDialog.setMessage("Uploading data, please wait...")
                            progressDialog.setCancelable(false)
                            progressDialog.show()

                            try {
                                val dataResponse = withContext(Dispatchers.IO) {
                                    RetrofitClient.instance.uploadReffralData(
                                        "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg==",referralData)
                                        .execute()
                                }

                                if (dataResponse.isSuccessful) {
                                    val responseBody = dataResponse.body()
                                    responseBody?.let {

                                        if (responseBody.success) {
                                            referralData.ReferralId = responseBody.ReferralId_pk
                                            withContext(Dispatchers.IO) {
                                                repository.saveReffralLocalData(
                                                    referralData
                                                )
                                            }
                                            Toast.makeText(
                                                this@AddReffralForm,
                                                responseBody.message,
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            withContext(Dispatchers.IO) {
                                                repository.updateIsExportedReffralData(
                                                    referralData.uuid,
                                                    1
                                                )
                                            }
                                            runOnUiThread {
                                                Toast.makeText(
                                                    this@AddReffralForm,
                                                    "Data uploaded successfully!",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                finish()
                                            }


                                        } else {
                                            Toast.makeText(
                                                this@AddReffralForm,
                                                responseBody.message,
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            progressDialog.dismiss()
                                        }
                                    }
                                } else {
                                    Toast.makeText(
                                        this@AddReffralForm,
                                        "Failed to upload data",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    progressDialog.dismiss()
                                }
                            } catch (e: Exception) {
                                Toast.makeText(
                                    this@AddReffralForm,
                                    "Error: ${e.message}",
                                    Toast.LENGTH_SHORT
                                ).show()
                                progressDialog.dismiss()
                            }
                        }
                    } else {
                        Toast.makeText(
                            this@AddReffralForm,
                            "You don't have internet connection",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    var selectedTypeOfEnterPriseId = 0
    var selectedDistrictId = 0
    var selectedBlockId = 0
    private fun setupSpinners() {
        Coroutines.main {
            val stateList = repository.getAllTypeOfEnterPrise()
            val districtNames =
                listOf("Select Type Of Enterprise") + stateList.map { it.BusinessTypeInEng }
            val adapter = ArrayAdapter(
                this@AddReffralForm,
                android.R.layout.simple_spinner_dropdown_item,
                districtNames
            )
            binding.spinnerEnterpriseType.adapter = adapter

            binding.spinnerEnterpriseType.onItemSelectedListener =
                object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(
                        parent: AdapterView<*>,
                        view: View?,
                        position: Int,
                        id: Long
                    ) {
                        if (position > 0) {
                            val selectedState = stateList[position - 1]
                            selectedTypeOfEnterPriseId = selectedState.BusinessType_Id
                        } else {
                            selectedTypeOfEnterPriseId = 0 // Or set a default value
                        }
                    }

                    override fun onNothingSelected(parent: AdapterView<*>) {}
                }
            if (editReferralData != null) {
                val position =
                    stateList.indexOfFirst { it.BusinessType_Id == editReferralData!!.TypeofEnterprise }
                binding.spinnerEnterpriseType.setSelection(position + 1)
            }
        }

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
            if (editReferralData != null) {
                val position =
                    districtList.indexOfFirst { it.DistrictId_pk == editReferralData!!.DistrictId }
                binding.etDistrict.setSelection(position + 1)
            }
        }
    }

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
                        }
                    }

                    override fun onNothingSelected(parent: AdapterView<*>) {}
                }
            if (editReferralData != null) {
                val position =
                    blockList.indexOfFirst { it.BlockId_pk == editReferralData!!.BlockId }
                binding.etBlock.setSelection(position + 1)
            }
        }
    }

    private fun validateForm(): Boolean {
        var isValid = true

        // Referral Date: required + max 7 din peeche tak (save ke samay bhi check)
        if (selectedReferralDate.isEmpty()) {
            binding.tilReferralDate.error = "Please select Referral Date"
            Toast.makeText(this, "Please select Referral Date", Toast.LENGTH_SHORT).show()
            isValid = false
        } else {
            // Edit me date na badli ho to purani date (7 din se purani ho tab bhi) chalegi
            val unchanged = editReferralData?.ReferralDate == selectedReferralDate
            val picked = try {
                referralDateFormat.parse(selectedReferralDate)?.time
            } catch (e: Exception) {
                null
            }
            val outOfRange = picked == null ||
                    picked > System.currentTimeMillis() ||
                    (!unchanged && picked < minReferralDateMillis())
            if (outOfRange) {
                val msg = "Referral Date aaj se maximum $MAX_BACKDATE_DAYS din purani ho sakti hai"
                binding.tilReferralDate.error = msg
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                isValid = false
            } else {
                binding.tilReferralDate.error = null
            }
        }

        // Owner Name
        val ownerName = binding.etOwnerName.text.toString().trim()
        if (ownerName.isEmpty()) {
            binding.etOwnerName.error = "Please enter Owner Name"
            isValid = false
        } else {
            binding.etOwnerName.error = null
        }

        // Enterprise Type
        if (binding.spinnerEnterpriseType.selectedItemPosition == 0) {
            Toast.makeText(this, "Please select Type of Enterprise", Toast.LENGTH_SHORT).show()
            isValid = false
        }

        // District
        if (binding.etDistrict.selectedItemPosition == 0) {
            Toast.makeText(this, "Please select District", Toast.LENGTH_SHORT).show()
            isValid = false
        }

        // Block
        if (binding.etBlock.selectedItemPosition == 0) {
            Toast.makeText(this, "Please select Block", Toast.LENGTH_SHORT).show()
            isValid = false
        }

        // Full Address
        val address = binding.etVillage.text.toString().trim()
        if (address.isEmpty()) {
            binding.etVillage.error = "Please enter Full Address"
            Toast.makeText(this, "Please enter Full Address", Toast.LENGTH_SHORT).show()
            isValid = false
        } else {
            binding.etVillage.error = null
        }

        // Mobile Number
        val mobile = binding.etMobileNumber.text.toString().trim()
        if (mobile.isEmpty()) {
            binding.etMobileNumber.error = "Please enter Mobile Number"
            Toast.makeText(this, "Please enter Mobile Number", Toast.LENGTH_SHORT).show()

            isValid = false
        } /*else if (mobile.length != 10) {
            binding.etMobileNumber.error = "Enter valid 10-digit Mobile Number"
            Toast.makeText(this, "Enter valid 10-digit Mobile Number", Toast.LENGTH_SHORT).show()

            isValid = false
        } else {
            binding.etMobileNumber.error = null
        }*/
        else if (!isValidPhoneNumber(
                binding.etMobileNumber.text.toString()
            )
        ) {
            binding.etMobileNumber.error = "Enter valid 10-digit Mobile Number"
            Toast.makeText(this, "Enter valid 10-digit Mobile Number", Toast.LENGTH_SHORT).show()
            isValid = false

        } else {
            binding.etMobileNumber.error = null
        }

        return isValid
    }

    private fun isValidPhoneNumber(phone: String): Boolean {
        return phone.length == 10 &&
                phone.all { it.isDigit() } &&
                phone.first() in '6'..'9'
    }

    private companion object {
        const val MAX_BACKDATE_DAYS = 7
    }

}