package com.pci.dewee_bihar.ui.beneficiaryMoreInfo.creditProfile

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.pci.dewee_bihar.R
import com.pci.dewee_bihar.databinding.LayoutCreditProfileBinding
import com.pci.dewee_bihar.ui.data.db.AppDatabase
import com.pci.dewee_bihar.ui.data.network.MyApi
import com.pci.dewee_bihar.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee_bihar.ui.data.repositry.Repository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import androidx.core.view.isVisible
import com.google.android.material.textfield.TextInputLayout

import com.pci.dewee_bihar.utill.ApiException
import com.pci.dewee_bihar.utill.Coroutines
import com.pci.dewee_bihar.utill.DialogUtilNew
import com.pci.dewee_bihar.utill.NetworkUtils
import com.pci.dewee_bihar.utill.NoInternetException
import com.pci.dewee_bihar.utill.toast
import com.pixplicity.easyprefs.library.Prefs
import org.json.JSONObject

class CreditProfileAddActivity : AppCompatActivity() {
    private lateinit var repository: Repository
    private lateinit var appDatabase: AppDatabase
    private lateinit var binding: LayoutCreditProfileBinding // Re
    val solarSolutionList = listOf(
        "--select--",
        "Pay full cash / online transfer",
        "Get a loan",
        "Pay full cash / online transfer or Get a loan",
        "Exchange",
        "Other"
    )

    val shgLoanStatus = listOf(
        "--select--",
        "Bank",
        "VO",
        "CLF"
    )

    val rejectedReasons = listOf(
        "--select--",
        "Invalid documents",
        "Ineligible",
        "Bad debt record",
        "Lack of fund",
        "Other"
    )

    val durationTypes = listOf(
        "--select--",
        "Months",
        "Weeks"
    )

    val loanSources = listOf(
        "--select--",
        "Bank",
        "SHG",
        "Relative/Friend",
        "Local Lender",
        "Private Microfinance",
        "Other"
    )
    var isupdate = false
    var beneficiaryuuid = ""
    var shgId = ""
    val loanSourceOptions =
        listOf("Select", "Bank", "Microfinance", "Family", "Friend", "Local lender", "Other")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = LayoutCreditProfileBinding.inflate(layoutInflater) // Replace with actual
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
        val intent = intent
        beneficiaryuuid = intent.getStringExtra("beneficiaryId") as String
        shgId = intent.getStringExtra("shgId") as String
        setupSpinners()

        if (shgId == "1") {
            binding.textIsMember.text = "Member of SHG : Yes"
            binding.textIsMember.setTextColor(ContextCompat.getColor(this, R.color.green))
            binding.mainLayoutFull.visibility = View.VISIBLE
            binding.layoutLoanSection.visibility = View.GONE
        } else {
            binding.textIsMember.text = "Member of SHG : No"
            binding.textIsMember.setTextColor(ContextCompat.getColor(this, R.color.red_logout))
            binding.mainLayoutFull.visibility = View.GONE
            binding.layoutLoanSection.visibility = View.VISIBLE
        }


        binding.radioLoanTaken.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == R.id.radioLoanYes) {
                binding.spinnerLoanSourceNoShg.visibility = View.VISIBLE
                binding.textLoanSourceLabel.visibility = View.VISIBLE
            } else {
                binding.spinnerLoanSourceNoShg.visibility = View.GONE
                binding.textLoanSourceLabel.visibility = View.GONE
                binding.spinnerLoanSourceNoShg.setSelection(0)
            }
            updateLoanAmountDisbursedVisibility()
        }

        var previousPosition = -1

        binding.spinnerPurchaseMode.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    Log.d(
                        "DEBUG",
                        "isupdate=$isupdate, position=$position, previous=$previousPosition"
                    )

                    if (isupdate) {
                        if (previousPosition != -1 && previousPosition != position) {
                            // Second time selection changed during update → reset the form
                            resetFormExceptFirstSpinner()
                        }
                        // Remember the last selected position during update mode
                        previousPosition = position
                    } else {
                        // Normal flow (new record), reset form right away on any selection
                        resetFormExceptFirstSpinner()
                    }
                    updateLoanAmountDisbursedVisibility()
                    when (position) {
                        1, 4 -> {
                            hideLoanRelatedQuestions()
                            binding.otherPurchaseInputLayoutt.visibility = View.GONE
                            binding.editOtherPurchaseModee.setText("")
                        }

                        2, 3 -> {
                            showLoanRelatedQuestions()
                            binding.otherPurchaseInputLayoutt.visibility = View.GONE
                            binding.editOtherPurchaseModee.setText("")
                        }

                        5 -> {
                            binding.otherPurchaseInputLayoutt.visibility = View.VISIBLE
                            showLoanRelatedQuestions()
                        }

                        else -> {
                            hideLoanRelatedQuestions()
                        }
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }

        binding.spinnerLoanSource.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    val selectedItem = parent.getItemAtPosition(position).toString()

                    if (selectedItem == "Other") {
                        binding.loanSourceOtherInputLayout.visibility = View.VISIBLE
                    } else {
                        binding.loanSourceOtherInputLayout.visibility = View.GONE
                        binding.editLoanSourceOther.setText("")

                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }
        binding.radioActiveLoan.setOnCheckedChangeListener { group, checkedId ->
            when (checkedId) {
                R.id.activeLoanYes -> {
                    binding.amountInputLayout.visibility = View.VISIBLE
                }

                R.id.activeLoanNo -> {
                    binding.amountInputLayout.visibility = View.GONE
                    binding.editUnpaidAmount.setText("") // clear input if not needed
                }
            }
        }
        binding.radioPreviousLoan.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.prevLoanYes -> {
                    binding.layoutLoanPurpose.visibility = View.VISIBLE
                }

                R.id.prevLoanNo -> {
                    binding.layoutLoanPurpose.visibility = View.GONE
                    binding.editLoanPurpose.setText("") // clear if hidden
                }
            }
        }
        binding.radioSHGActiveLoan.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == R.id.shgLoanYes) {
                binding.textLoanSource.visibility = View.VISIBLE
                binding.spinnerSHGLoanSource.visibility = View.VISIBLE
            } else {
                binding.textLoanSource.visibility = View.GONE
                binding.spinnerSHGLoanSource.visibility = View.GONE
                binding.spinnerSHGLoanSource.setSelection(0)
            }
        }
        binding.radioLoanOutcome.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == R.id.loanApproved) {
                binding.layoutDisbursementDate.visibility = View.VISIBLE
                binding.layoutRejectedReason.visibility = View.GONE
                binding.spinnerRejectedReason.setSelection(0)
            } else if (checkedId == R.id.loanRejected) {
                binding.layoutDisbursementDate.visibility = View.GONE
                binding.layoutRejectedReason.visibility = View.VISIBLE

                binding.editDisbursementDate.setText("")
            }
        }
        uuid = UUID.randomUUID().toString()
        Coroutines.main {
            val stateList = repository.getAllLoanSourceCredit()
            val districtNames =
                listOf("Select Type Of Loan") + stateList.map { it.LoanSourceInEng }
            val adapter = ArrayAdapter(
                this@CreditProfileAddActivity,
                android.R.layout.simple_spinner_dropdown_item,
                districtNames
            )
            binding.spinnerLoanSourceNoShg.adapter = adapter
            binding.spinnerLoanSourceNoShg.onItemSelectedListener =
                object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(
                        parent: AdapterView<*>?,
                        view: View?,
                        position: Int,
                        id: Long
                    ) {
                        if (position == 0) {
                            shgLoanShoucenoShg = ""
                        } else {
                            val selectedItem = stateList[position - 1]

                            // You can now use selectedItem
                            Log.d("Spinner", "Selected loan source: $selectedItem")

                            // Optional: store in your form object
                            shgLoanShoucenoShg = selectedItem.LoanSource_Id.toString()
                        }
                    }

                    override fun onNothingSelected(parent: AdapterView<*>?) {
                        // Do nothing
                    }

                }
            // This block runs on a background thread by default with Room suspend functions
            val savedForm = repository.getFormByUuid(beneficiaryuuid) // suspend function
            if (savedForm != null) {
                isupdate = true
                populateFormFields(savedForm)
            }

        }
        // Show 'Specify Other' textbox
        binding.spinnerRejectedReason.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    val selected = rejectedReasons[position]
                    if (selected == "Other") {
                        binding.layoutOtherReason.visibility = View.VISIBLE
                    } else {
                        binding.layoutOtherReason.visibility = View.GONE
                        binding.editOtherRejectedReason.setText("")
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }
        binding.editLoanInitiationDate.setOnClickListener {
            val calendar = Calendar.getInstance()
            val year = calendar.get(Calendar.YEAR)
            val month = calendar.get(Calendar.MONTH)
            val day = calendar.get(Calendar.DAY_OF_MONTH)

            val datePicker = DatePickerDialog(this, { _, y, m, d ->
                val selectedCal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, y)
                    set(Calendar.MONTH, m)
                    set(Calendar.DAY_OF_MONTH, d)
                }

                val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val formattedDate = dateFormat.format(selectedCal.time)

                binding.editLoanInitiationDate.setText(formattedDate)
            }, year, month, day)
            datePicker.datePicker.maxDate = System.currentTimeMillis()
            datePicker.show()
        }
        binding.editDisbursementDate.setOnClickListener {
            val calendar = Calendar.getInstance()
            val year = calendar.get(Calendar.YEAR)
            val month = calendar.get(Calendar.MONTH)
            val day = calendar.get(Calendar.DAY_OF_MONTH)

            val datePicker = DatePickerDialog(this, { _, y, m, d ->
                val selectedCal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, y)
                    set(Calendar.MONTH, m)
                    set(Calendar.DAY_OF_MONTH, d)
                }

                val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val formattedDate = dateFormat.format(selectedCal.time)

                binding.editDisbursementDate.setText(formattedDate)
            }, year, month, day)
            datePicker.datePicker.maxDate = System.currentTimeMillis()
            datePicker.show()
        }
        binding.saveButton.setOnClickListener {
            if (validateForm()) {
                saveFormData()
            }
        }
        binding.saveandsyncButton.setOnClickListener {
            if (validateForm()) {
                val confirmationDialog = AlertDialog.Builder(this@CreditProfileAddActivity)
                    .setTitle("Confirm Upload")
                    .setMessage("Once uploaded, you won't be able to change the information. Do you want to proceed?")
                    .setPositiveButton("Yes") { _, _ ->
                        // Save to DB on background thread

                        // existing code to insert + upload data
                        if (shgId == "1") {
                            if (binding.spinnerPurchaseMode.selectedItem.toString() == "Pay full cash / online transfer"
                                || binding.spinnerPurchaseMode.selectedItem.toString() == "Pay full cash / online transfer or Get a loan"
                            ) {
                                val beneficiaryId =
                                    beneficiaryuuid  // Replace with actual beneficiary ID
                                val recordDateTime =
                                    SimpleDateFormat(
                                        "yyyy-MM-dd HH:mm:ss",
                                        Locale.getDefault()
                                    ).format(
                                        Date()
                                    )
                                val form = CreditProfileEntity(
                                    uuid = uuid,
                                    purchaseMode = binding.spinnerPurchaseMode.selectedItem.toString(),
                                    purchaseModeOther = null,
                                    loanSource = null,
                                    loanSourceOther = null,
                                    activeLoan = "",
                                    unpaidAmount = "",
                                    attendMeetings = "",
                                    previousSHGLoan = "",
                                    loanPurpose = "",
                                    shgActiveLoan = "", // You can map selected radio or spinner
                                    shgLoanSource = "",
                                    needSupport = "",
                                    document = "",
                                    loanAmount = "",
                                    initiationDate = "",
                                    disbursementDate = "",
                                    loanOutcome = "",
                                    applicationRejectedReason = "",
                                    rejectionReasonOther = "",
                                    emiDuration = "",
                                    emiAmount = "",
                                    beneficiaryId = beneficiaryId,
                                    isExported = 0,
                                    recordDateTime = recordDateTime,
                                    AreYouAMemberofSHG = shgId,
                                    DidYouTakeAnyLoanForSolarInstallation = "",
                                    FromWhereDidYouTakeTheLoan = "",
                                    LoanAmountDisbursed = binding.editLoanAmountDisbursed.text.toString()
                                        .trim()
                                )


                                // Save to DB on background thread
                                lifecycleScope.launch {
                                    repository.insertLoanForm(form)
                                    val uploadJson = prepareUploadJson(form)

                                    if (uploadJson == null) {
                                        Toast.makeText(
                                            this@CreditProfileAddActivity,
                                            "Nothing to upload. Please fill at least one field.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        return@launch
                                    }

                                    Log.d("UploadJSON", uploadJson.toString())

                                    if (NetworkUtils.isNetworkAvailable(this@CreditProfileAddActivity)) {
                                        try {
                                            DialogUtilNew.displayProgress(
                                                this@CreditProfileAddActivity,
                                                "Please wait, Data is uploading..."
                                            )

                                            val response =
                                                repository.uploadCreditProfileData(uploadJson)

                                            if (response.data != null && response.data.success) {
                                                withContext(Dispatchers.IO) {
                                                    repository.updateIsExportedCreditProfile(
                                                        form.uuid,
                                                        1
                                                    )
                                                }
                                                DialogUtilNew.stopProgressDisplayNew(
                                                    this@CreditProfileAddActivity,
                                                    ""
                                                )
                                                toast(response.data.message.toString())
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
                                            this@CreditProfileAddActivity,
                                            "You don't have internet connection, data saved locally. Please upload later from list.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            } else {
                                val beneficiaryId =
                                    beneficiaryuuid  // Replace with actual beneficiary ID
                                val recordDateTime =
                                    SimpleDateFormat(
                                        "yyyy-MM-dd HH:mm:ss",
                                        Locale.getDefault()
                                    ).format(
                                        Date()
                                    )
                                if (binding.checkboxPan.isChecked) {
                                    selectedDocs.add("PAN Card")
                                }
                                if (binding.checkboxAadhaar.isChecked) {
                                    selectedDocs.add("Aadhaar Card")
                                }
                                if (binding.checkboxBankAccount.isChecked) {
                                    selectedDocs.add("Bank Account")
                                }
                                val documentList = selectedDocs.joinToString(separator = ",")
                                val shgLoanSource = if (binding.spinnerSHGLoanSource.isVisible) {
                                    binding.spinnerSHGLoanSource.selectedItem?.toString()?.trim()
                                        ?: ""
                                } else {
                                    ""
                                }
                                val rejectedReason = if (binding.spinnerRejectedReason.isVisible) {
                                    binding.spinnerRejectedReason.selectedItem?.toString()?.trim()
                                        ?: ""
                                } else {
                                    ""
                                }
                                shgActiveLoan =
                                    when (binding.radioSHGActiveLoan.checkedRadioButtonId) {
                                        R.id.shgLoanYes -> "Yes"
                                        R.id.shgLoanNo -> "No"
                                        R.id.shgLoanCantSay -> "Can't Say"
                                        else -> ""
                                    }
                                loanOutcome = when (binding.radioLoanOutcome.checkedRadioButtonId) {
                                    R.id.loanApproved -> "Approved"
                                    R.id.loanRejected -> "Rejected"
                                    else -> ""
                                }
                                val form = CreditProfileEntity(
                                    uuid = uuid,
                                    purchaseMode = binding.spinnerPurchaseMode.selectedItem.toString(),
                                    purchaseModeOther = binding.editOtherPurchaseModee.text.toString(),
                                    loanSource = binding.spinnerLoanSource.selectedItem?.toString(),
                                    loanSourceOther = binding.editLoanSourceOther.text.toString(),
                                    activeLoan = if (binding.radioSHGActiveLoan.checkedRadioButtonId == R.id.shgLoanYes) "Yes" else "No",
                                    unpaidAmount = binding.editUnpaidAmount.text.toString(),
                                    attendMeetings = if (binding.radioAttendMeetings.checkedRadioButtonId == R.id.attendYes) "Yes" else "No",
                                    previousSHGLoan = if (binding.radioPreviousLoan.checkedRadioButtonId == R.id.prevLoanYes) "Yes" else "No",
                                    loanPurpose = binding.editLoanPurpose.text.toString(),
                                    shgActiveLoan = shgActiveLoan, // You can map selected radio or spinner
                                    shgLoanSource = shgLoanSource,
                                    needSupport = if (binding.radioNeedSupport.checkedRadioButtonId == R.id.needSupportYes) "Yes" else "No",
                                    document = documentList,
                                    loanAmount = binding.editLoanAmount.text.toString(),
                                    initiationDate = binding.editLoanInitiationDate.text.toString(),
                                    disbursementDate = binding.editDisbursementDate.text.toString(),
                                    loanOutcome = loanOutcome,
                                    applicationRejectedReason = rejectedReason,
                                    rejectionReasonOther = binding.editOtherRejectedReason.text.toString(),
                                    emiDuration = binding.dropEmiDuration.selectedItem?.toString(),
                                    emiAmount = binding.editEmiAmount.text.toString(),
                                    beneficiaryId = beneficiaryId,
                                    isExported = 0,
                                    recordDateTime = recordDateTime,
                                    AreYouAMemberofSHG = shgId,
                                    DidYouTakeAnyLoanForSolarInstallation = "",
                                    FromWhereDidYouTakeTheLoan = "",
                                    LoanAmountDisbursed = binding.editLoanAmountDisbursed.text.toString()
                                        .trim()
                                )


                                // Save to DB on background thread
                                lifecycleScope.launch {
                                    repository.insertLoanForm(form)
                                    val uploadJson = prepareUploadJson(form)

                                    if (uploadJson == null) {
                                        Toast.makeText(
                                            this@CreditProfileAddActivity,
                                            "Nothing to upload. Please fill at least one field.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        return@launch
                                    }

                                    Log.d("UploadJSON", uploadJson.toString())

                                    if (NetworkUtils.isNetworkAvailable(this@CreditProfileAddActivity)) {
                                        try {
                                            DialogUtilNew.displayProgress(
                                                this@CreditProfileAddActivity,
                                                "Please wait, Data is uploading..."
                                            )

                                            val response =
                                                repository.uploadCreditProfileData(uploadJson)

                                            if (response.data != null && response.data.success) {
                                                withContext(Dispatchers.IO) {
                                                    repository.updateIsExportedCreditProfile(
                                                        form.uuid,
                                                        1
                                                    )
                                                }
                                                DialogUtilNew.stopProgressDisplayNew(
                                                    this@CreditProfileAddActivity,
                                                    ""
                                                )
                                                toast(response.data.message.toString())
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
                                            this@CreditProfileAddActivity,
                                            "You don't have internet connection, data saved locally. Please upload later from list.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        } else {

                            val beneficiaryId =
                                beneficiaryuuid  // Replace with actual beneficiary ID
                            val recordDateTime =
                                SimpleDateFormat(
                                    "yyyy-MM-dd HH:mm:ss",
                                    Locale.getDefault()
                                ).format(
                                    Date()
                                )
                            val form = CreditProfileEntity(
                                uuid = uuid,
                                purchaseMode = "",
                                purchaseModeOther = null,
                                loanSource = null,
                                loanSourceOther = null,
                                activeLoan = "",
                                unpaidAmount = "",
                                attendMeetings = "",
                                previousSHGLoan = "",
                                loanPurpose = "",
                                shgActiveLoan = "", // You can map selected radio or spinner
                                shgLoanSource = "",
                                needSupport = "",
                                document = "",
                                loanAmount = "",
                                initiationDate = "",
                                disbursementDate = "",
                                loanOutcome = "",
                                applicationRejectedReason = "",
                                rejectionReasonOther = "",
                                emiDuration = "",
                                emiAmount = "",
                                beneficiaryId = beneficiaryId,
                                isExported = 0,
                                recordDateTime = recordDateTime,
                                AreYouAMemberofSHG = if (shgId == "1") "Yes" else "No",
                                DidYouTakeAnyLoanForSolarInstallation = if (binding.radioLoanTaken.checkedRadioButtonId == R.id.radioLoanYes) "Yes" else "No",
                                FromWhereDidYouTakeTheLoan = shgLoanShoucenoShg,
                                LoanAmountDisbursed = binding.editLoanAmountDisbursed.text.toString()
                                    .trim()
                            )


                            // Save to DB on background thread
                            lifecycleScope.launch {
                                repository.insertLoanForm(form)
                                val uploadJson = prepareUploadJson(form)

                                if (uploadJson == null) {
                                    Toast.makeText(
                                        this@CreditProfileAddActivity,
                                        "Nothing to upload. Please fill at least one field.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    return@launch
                                }

                                Log.d("UploadJSON", uploadJson.toString())

                                if (NetworkUtils.isNetworkAvailable(this@CreditProfileAddActivity)) {
                                    try {
                                        DialogUtilNew.displayProgress(
                                            this@CreditProfileAddActivity,
                                            "Please wait, Data is uploading..."
                                        )

                                        val response =
                                            repository.uploadCreditProfileData(uploadJson)

                                        if (response.data != null && response.data.success) {
                                            withContext(Dispatchers.IO) {
                                                repository.updateIsExportedCreditProfile(
                                                    form.uuid,
                                                    1
                                                )
                                            }
                                            DialogUtilNew.stopProgressDisplayNew(
                                                this@CreditProfileAddActivity,
                                                ""
                                            )
                                            toast(response.data.message.toString())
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
                                        this@CreditProfileAddActivity,
                                        "You don't have internet connection, data saved locally. Please upload later from list.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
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
        binding.editEmiAmount.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val emiAmount = s.toString().toIntOrNull() ?: 0
                val loanAmount = binding.editLoanAmount.text.toString().toIntOrNull() ?: 0

                if (emiAmount > loanAmount) {
                    showToast("EMI can't be more than total loan amount")
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
        getVersion()

    }

    // Common function to decide visibility
    fun updateLoanAmountDisbursedVisibility() {
        val shouldShow = if (shgId != "1") {
            // SHG == 0 case
            binding.radioLoanTaken.checkedRadioButtonId == binding.radioLoanYes.id
        } else {
            // SHG == 1 case
            val selected = binding.spinnerPurchaseMode.selectedItem?.toString()
            selected == "Get a loan" ||
                    selected == "Pay full cash / online transfer or Get a loan"
        }

        binding.loanAmountDisbursedInputLayout.visibility =
            if (shouldShow) View.VISIBLE else View.GONE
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

    var uuid = ""
    val selectedDocs = mutableListOf<String>()
    var shgActiveLoan = ""
    var shgLoanShoucenoShg = ""
    var loanOutcome = ""
    private fun setupSpinners() {
        // Sample data for spinners


        // Assign data to spinners
        setSpinnerAdapter(binding.spinnerPurchaseMode, solarSolutionList)
        setSpinnerAdapter(binding.spinnerLoanSource, loanSources)
        setSpinnerAdapter(binding.spinnerSHGLoanSource, shgLoanStatus)
        setSpinnerAdapter(binding.spinnerRejectedReason, rejectedReasons)
        setSpinnerAdapter(binding.dropEmiDuration, durationTypes)
    }

    private fun setSpinnerAdapter(spinner: Spinner, items: List<String>) {
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, items)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter
    }

    private fun validateForm(): Boolean {
        if (shgId == "1") {
            val purchaseMode = binding.spinnerPurchaseMode.selectedItem?.toString()?.trim()
            if (purchaseMode == "--select--" || purchaseMode.isNullOrEmpty()) {
                showToast("Please select how you plan to buy the solar solution.")
                return false
            }

            // If mode is 1 or 4, skip all following validations
            if (purchaseMode == "Pay full cash / online transfer" || purchaseMode == "Exchange") {
                return true
            }

            // B: Loan source only if mode is 2 or 3
            val loanSource = binding.spinnerLoanSource.selectedItem?.toString()?.trim()
            if (loanSource == "--select--" || loanSource.isNullOrEmpty()) {
                showToast("Please select where you'll get the loan from.")
                return false
            }
            if (loanSource.equals("Other", ignoreCase = true)) {
                val otherSource = binding.editLoanSourceOther.text.toString().trim()
                if (otherSource.isEmpty()) {
                    showToast("Please specify the other loan source.")
                    return false
                }
            }

            // C: Active loan Yes/No
            if (binding.radioActiveLoan.checkedRadioButtonId == -1) {
                showToast("Please select if you have any active loan.")
                return false
            }
            if (binding.activeLoanYes.isChecked) {
                val unpaid = binding.editUnpaidAmount.text.toString().trim()
                if (unpaid.isEmpty()) {
                    showToast("Please enter the unpaid loan amount.")
                    return false
                }
            }

            // D: Attend SHG Meetings
            if (binding.radioAttendMeetings.checkedRadioButtonId == -1) {
                showToast("Please select if you attend SHG meetings.")
                return false
            }

            // E: Previous SHG loan
            if (binding.radioPreviousLoan.checkedRadioButtonId == -1) {
                showToast("Please select if you've taken a loan from SHG before.")
                return false
            }
            if (binding.prevLoanYes.isChecked) {
                val purpose = binding.editLoanPurpose.text.toString().trim()
                if (purpose.isEmpty()) {
                    showToast("Please enter the purpose of the previous loan.")
                    return false
                }
            }

            // F: SHG active loan
            if (binding.radioSHGActiveLoan.checkedRadioButtonId == -1) {
                showToast("Please specify if your SHG has any active loan.")
                return false
            }
            if (binding.shgLoanYes.isChecked) {
                val source = binding.spinnerSHGLoanSource.selectedItem?.toString()?.trim()
                if (source == "--select--" || source.isNullOrEmpty()) {
                    showToast("Please select the source of SHG active loan.")
                    return false
                }
            }

            // G: Need support for SHG loan
            if (binding.radioNeedSupport.checkedRadioButtonId == -1) {
                showToast("Please select if you need support with SHG loan process.")
                return false
            }

            // H: Checklist – PAN, Aadhaar, Bank Account
            if (!binding.checkboxPan.isChecked && !binding.checkboxAadhaar.isChecked && !binding.checkboxBankAccount.isChecked) {
                showToast("Please select at least one document from the checklist.")
                return false
            }

            // I: Loan amount
            if (binding.editLoanAmount.text.toString().trim().isEmpty()) {
                showToast("Please enter loan amount required.")
                return false
            } else if (binding.editLoanAmount.text.toString().trim().length < 4) {
                showToast("Loan amount must be at least 4 digits.")
                return false
            }

            // J: Initiation Date
            if (binding.editLoanInitiationDate.text.toString().trim().isEmpty()) {
                showToast("Please enter loan initiation date.")
                return false
            }

            // K/K1: Either disbursement or rejection
            val isKFilled = binding.editDisbursementDate.text.toString().trim().isNotEmpty()
            val isK1Filled =
                binding.spinnerRejectedReason.selectedItem?.toString()?.trim()
                    ?.isNotEmpty() == true &&
                        binding.spinnerRejectedReason.selectedItem?.toString() != "--select--"

            if (!isKFilled && !isK1Filled) {
                showToast("Please either fill loan disbursement date or rejection reason.")
                return false
            }

            if (isK1Filled && binding.spinnerRejectedReason.selectedItem?.toString()
                    ?.contains("Other", true) == true
            ) {
                val otherReason = binding.editOtherRejectedReason.text.toString().trim()
                if (otherReason.isEmpty()) {
                    showToast("Please specify the rejection reason.")
                    return false
                }
            }

            // L: EMI Duration if K filled
            if (isKFilled) {
                if (binding.dropEmiDuration.selectedItem?.toString().isNullOrBlank() ||
                    binding.dropEmiDuration.selectedItem.toString() == "--select--"
                ) {
                    showToast("Please select EMI duration.")
                    return false
                }

                // M: EMI Amount if L filled


            }
            if (binding.editEmiAmount.text.toString().trim().isEmpty()) {
                showToast("Please enter EMI amount.")
                return false
            }
            val emiAmount = binding.editEmiAmount.text.toString().toIntOrNull() ?: 0
            val loanAmount = binding.editLoanAmount.text.toString().toIntOrNull() ?: 0

            if (emiAmount > loanAmount) {
                showToast("EMI can't be more than total loan amount")
                return false
            }
            if (binding.editLoanAmountDisbursed.text.toString().trim().isEmpty()) {
                Toast.makeText(
                    this,
                    "Please enter the loan amount disbursed",
                    Toast.LENGTH_SHORT
                ).show()
                return false
            } else if (binding.editLoanAmountDisbursed.text.toString().trim().length < 4) {
                Toast.makeText(
                    this,
                    "Loan amount must be at least 4 digits",
                    Toast.LENGTH_SHORT
                ).show()
                return false
            } else if (binding.editLoanAmountDisbursed.text.toString().trim().length > 10) {
                Toast.makeText(
                    this,
                    "Loan amount cannot exceed 10 digits",
                    Toast.LENGTH_SHORT
                ).show()
                return false
            }
            return true
        } else {
            val selectedLoanTakenId = binding.radioLoanTaken.checkedRadioButtonId

            if (selectedLoanTakenId == -1) {
                Toast.makeText(
                    this,
                    "Please select whether you took a loan for solar installation",
                    Toast.LENGTH_SHORT
                ).show()
                return false
            }

            val selectedLoanTakenText =
                findViewById<RadioButton>(selectedLoanTakenId).text.toString()

            if (selectedLoanTakenText == "Yes") {
                if (binding.spinnerLoanSourceNoShg.selectedItemPosition == 0) {
                    Toast.makeText(this, "Please select a loan source", Toast.LENGTH_SHORT).show()
                    return false
                } else if (binding.editLoanAmountDisbursed.text.toString().trim().isEmpty()) {
                    Toast.makeText(
                        this,
                        "Please enter the loan amount disbursed",
                        Toast.LENGTH_SHORT
                    ).show()
                    return false
                } else if (binding.editLoanAmountDisbursed.text.toString().trim().length < 4) {
                    Toast.makeText(
                        this,
                        "Loan amount must be at least 4 digits",
                        Toast.LENGTH_SHORT
                    ).show()
                    return false
                } else if (binding.editLoanAmountDisbursed.text.toString().trim().length > 10) {
                    Toast.makeText(
                        this,
                        "Loan amount cannot exceed 10 digits",
                        Toast.LENGTH_SHORT
                    ).show()
                    return false
                }
            }

            return true
        }
    }


    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun showLoanRelatedQuestions() {
        binding.hidunhide.visibility = View.VISIBLE

        // Add other fields as needed
    }

    private fun hideLoanRelatedQuestions() {
        binding.hidunhide.visibility = View.GONE

    }

    private fun saveFormData() {
        if (shgId == "1") {
            if (binding.spinnerPurchaseMode.selectedItem.toString() == "Pay full cash / online transfer"
                || binding.spinnerPurchaseMode.selectedItem.toString() == "Pay full cash / online transfer or Get a loan"
            ) {
                val beneficiaryId = beneficiaryuuid  // Replace with actual beneficiary ID
                val recordDateTime =
                    SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(
                        Date()
                    )
                val form = CreditProfileEntity(
                    uuid = uuid,
                    purchaseMode = binding.spinnerPurchaseMode.selectedItem.toString(),
                    purchaseModeOther = null,
                    loanSource = null,
                    loanSourceOther = null,
                    activeLoan = "",
                    unpaidAmount = "",
                    attendMeetings = "",
                    previousSHGLoan = "",
                    loanPurpose = "",
                    shgActiveLoan = "", // You can map selected radio or spinner
                    shgLoanSource = "",
                    needSupport = "",
                    document = "",
                    loanAmount = "",
                    initiationDate = "",
                    disbursementDate = "",
                    loanOutcome = "",
                    applicationRejectedReason = "",
                    rejectionReasonOther = "",
                    emiDuration = "",
                    emiAmount = "",
                    beneficiaryId = beneficiaryId,
                    isExported = 0,
                    recordDateTime = recordDateTime,
                    AreYouAMemberofSHG = shgId,
                    DidYouTakeAnyLoanForSolarInstallation = "",
                    FromWhereDidYouTakeTheLoan = "",
                    LoanAmountDisbursed = binding.editLoanAmountDisbursed.text.toString().trim()
                )


                // Save to DB on background thread
                lifecycleScope.launch {
                    repository.insertLoanForm(form)
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            this@CreditProfileAddActivity,
                            "Form saved locally",
                            Toast.LENGTH_SHORT
                        ).show()
                        finish() // or navigate
                    }
                }
            } else {
                val beneficiaryId = beneficiaryuuid  // Replace with actual beneficiary ID
                val recordDateTime =
                    SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(
                        Date()
                    )
                if (binding.checkboxPan.isChecked) {
                    selectedDocs.add("PAN Card")
                }
                if (binding.checkboxAadhaar.isChecked) {
                    selectedDocs.add("Aadhaar Card")
                }
                if (binding.checkboxBankAccount.isChecked) {
                    selectedDocs.add("Bank Account")
                }
                val documentList = selectedDocs.joinToString(separator = ",")
                val shgLoanSource = if (binding.spinnerSHGLoanSource.isVisible) {
                    binding.spinnerSHGLoanSource.selectedItem?.toString()?.trim() ?: ""
                } else {
                    ""
                }
                val rejectedReason = if (binding.spinnerRejectedReason.isVisible) {
                    binding.spinnerRejectedReason.selectedItem?.toString()?.trim() ?: ""
                } else {
                    ""
                }
                shgActiveLoan = when (binding.radioSHGActiveLoan.checkedRadioButtonId) {
                    R.id.shgLoanYes -> "Yes"
                    R.id.shgLoanNo -> "No"
                    R.id.shgLoanCantSay -> "Can't Say"
                    else -> ""
                }
                loanOutcome = when (binding.radioLoanOutcome.checkedRadioButtonId) {
                    R.id.loanApproved -> "Approved"
                    R.id.loanRejected -> "Rejected"
                    else -> ""
                }
                val form = CreditProfileEntity(
                    uuid = uuid,
                    purchaseMode = binding.spinnerPurchaseMode.selectedItem.toString(),
                    purchaseModeOther = binding.editOtherPurchaseModee.text.toString(),
                    loanSource = binding.spinnerLoanSource.selectedItem?.toString(),
                    loanSourceOther = binding.editLoanSourceOther.text.toString(),
                    activeLoan = if (binding.radioSHGActiveLoan.checkedRadioButtonId == R.id.shgLoanYes) "Yes" else "No",
                    unpaidAmount = binding.editUnpaidAmount.text.toString(),
                    attendMeetings = if (binding.radioAttendMeetings.checkedRadioButtonId == R.id.attendYes) "Yes" else "No",
                    previousSHGLoan = if (binding.radioPreviousLoan.checkedRadioButtonId == R.id.prevLoanYes) "Yes" else "No",
                    loanPurpose = binding.editLoanPurpose.text.toString(),
                    shgActiveLoan = shgActiveLoan, // You can map selected radio or spinner
                    shgLoanSource = shgLoanSource,
                    needSupport = if (binding.radioNeedSupport.checkedRadioButtonId == R.id.needSupportYes) "Yes" else "No",
                    document = documentList,
                    loanAmount = binding.editLoanAmount.text.toString(),
                    initiationDate = binding.editLoanInitiationDate.text.toString(),
                    disbursementDate = binding.editDisbursementDate.text.toString(),
                    loanOutcome = loanOutcome,
                    applicationRejectedReason = rejectedReason,
                    rejectionReasonOther = binding.editOtherRejectedReason.text.toString(),
                    emiDuration = binding.dropEmiDuration.selectedItem?.toString(),
                    emiAmount = binding.editEmiAmount.text.toString(),
                    beneficiaryId = beneficiaryId,
                    isExported = 0,
                    recordDateTime = recordDateTime,
                    AreYouAMemberofSHG = shgId,
                    DidYouTakeAnyLoanForSolarInstallation = "",
                    FromWhereDidYouTakeTheLoan = "",
                    LoanAmountDisbursed = binding.editLoanAmountDisbursed.text.toString().trim()
                )


                // Save to DB on background thread
                lifecycleScope.launch {
                    repository.insertLoanForm(form)
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            this@CreditProfileAddActivity,
                            "Form saved locally",
                            Toast.LENGTH_SHORT
                        ).show()
                        finish() // or navigate
                    }
                }
            }
        } else {
            val beneficiaryId = beneficiaryuuid  // Replace with actual beneficiary ID
            val recordDateTime =
                SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(
                    Date()
                )
            val form = CreditProfileEntity(
                uuid = uuid,
                purchaseMode = "",
                purchaseModeOther = null,
                loanSource = null,
                loanSourceOther = null,
                activeLoan = "",
                unpaidAmount = "",
                attendMeetings = "",
                previousSHGLoan = "",
                loanPurpose = "",
                shgActiveLoan = "", // You can map selected radio or spinner
                shgLoanSource = "",
                needSupport = "",
                document = "",
                loanAmount = "",
                initiationDate = "",
                disbursementDate = "",
                loanOutcome = "",
                applicationRejectedReason = "",
                rejectionReasonOther = "",
                emiDuration = "",
                emiAmount = "",
                beneficiaryId = beneficiaryId,
                isExported = 0,
                recordDateTime = recordDateTime,
                AreYouAMemberofSHG = if (shgId == "1") "Yes" else "No",
                DidYouTakeAnyLoanForSolarInstallation = if (binding.radioLoanTaken.checkedRadioButtonId == R.id.radioLoanYes) "Yes" else "No",
                FromWhereDidYouTakeTheLoan = shgLoanShoucenoShg,
                LoanAmountDisbursed = binding.editLoanAmountDisbursed.text.toString().trim()
            )


            // Save to DB on background thread
            lifecycleScope.launch {
                repository.insertLoanForm(form)
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@CreditProfileAddActivity,
                        "Form saved locally",
                        Toast.LENGTH_SHORT
                    ).show()
                    finish() // or navigate
                }
            }
        }
    }

    private fun populateFormFields(form: CreditProfileEntity) {
        uuid = form.uuid
        if (shgId == "1") {
            setSpinnerSelection(binding.spinnerPurchaseMode, form.purchaseMode)
            if (binding.spinnerPurchaseMode.selectedItem.toString() == "Pay full cash / online transfer"
                || binding.spinnerPurchaseMode.selectedItem.toString() == "Pay full cash / online transfer or Get a loan"
            ) {

            } else {
                setSpinnerSelection(binding.spinnerLoanSource, form.loanSource)
                setSpinnerSelection(binding.dropEmiDuration, form.emiDuration)
                setSpinnerSelection(binding.spinnerRejectedReason, form.applicationRejectedReason)

                binding.editLoanSourceOther.setText(form.loanSourceOther.toString())
                binding.editOtherPurchaseModee.setText(form.purchaseModeOther)
                binding.editUnpaidAmount.setText(form.unpaidAmount)
                binding.editLoanPurpose.setText(form.loanPurpose)
                binding.editLoanAmount.setText(form.loanAmount)
                binding.editLoanInitiationDate.setText(form.initiationDate)
                binding.editDisbursementDate.setText(form.disbursementDate)
                binding.editOtherRejectedReason.setText(form.rejectionReasonOther)
                binding.editEmiAmount.setText(form.emiAmount)
                binding.editLoanAmountDisbursed.setText(form.LoanAmountDisbursed)

                binding.radioActiveLoan.check(
                    if (form.activeLoan == "Yes") R.id.activeLoanYes else R.id.activeLoanNo
                )
                binding.radioAttendMeetings.check(
                    if (form.attendMeetings == "Yes") R.id.attendYes else R.id.attendNo
                )

                binding.radioPreviousLoan.check(
                    if (form.previousSHGLoan == "Yes") R.id.prevLoanYes else R.id.prevLoanNo
                )

                binding.radioNeedSupport.check(
                    if (form.needSupport == "Yes") R.id.needSupportYes else R.id.needSupportNo
                )
                binding.radioLoanOutcome.check(
                    if (form.loanOutcome == "Approved") R.id.loanApproved else R.id.loanRejected
                )

                when (form.shgActiveLoan) {
                    "Yes" -> binding.radioSHGActiveLoan.check(R.id.shgLoanYes)
                    "No" -> binding.radioSHGActiveLoan.check(R.id.shgLoanNo)
                    "Can't Say" -> binding.radioSHGActiveLoan.check(R.id.shgLoanCantSay)
                    else -> binding.radioSHGActiveLoan.check(R.id.shgLoanCantSay) // handles empty/null/invalid
                }
                setSpinnerSelection(binding.spinnerSHGLoanSource, form.shgLoanSource)
                val documentString = form.document  // e.g. "PAN Card,Aadhaar Card"
                val documentsList = documentString.split(",").map { it.trim() }
                binding.checkboxPan.isChecked = documentsList.contains("PAN Card")
                binding.checkboxAadhaar.isChecked = documentsList.contains("Aadhaar Card")
                binding.checkboxBankAccount.isChecked = documentsList.contains("Bank Account")
            }
        } else {
            binding.radioLoanTaken.check(
                if (form.DidYouTakeAnyLoanForSolarInstallation == "Yes") R.id.radioLoanYes else R.id.radioLoanNo
            )
            binding.editLoanAmountDisbursed.setText(form.LoanAmountDisbursed)
            if (form.FromWhereDidYouTakeTheLoan != null && form.FromWhereDidYouTakeTheLoan != "")
                setSpinnerSelectionById(
                    binding.spinnerLoanSourceNoShg,
                    form.FromWhereDidYouTakeTheLoan.toInt()
                )
//                binding.spinnerLoanSourceNoShg.setSelection(form.FromWhereDidYouTakeTheLoan.toInt())

        }
        if (form.isExported == 1) {
            binding.saveButton.isEnabled = false // change to your button ID
            binding.saveandsyncButton.isEnabled = false
            disableAllFieldsIfExported()
        } else {
            binding.saveButton.isEnabled = true // change to your button ID
            binding.saveandsyncButton.isEnabled = true
        }
        // Handle document list and other complex fields here
    }

    private fun setSpinnerSelection(spinner: Spinner, value: String?) {
        if (value == null) return
        val adapter = spinner.adapter
        for (i in 0 until adapter.count) {
            if (adapter.getItem(i).toString() == value) {
                spinner.setSelection(i)
                break
            }
        }
    }

    private fun setSpinnerSelectionById(spinner: Spinner, id: Int) {
        val adapter = spinner.adapter
        for (i in 0 until adapter.count) {
            val item = adapter.getItem(i).toString()

            // Match based on ID logic
            val match = when (id) {
                1 -> "Bank"
                2 -> "Microfinance"
                3 -> "Family"
                4 -> "Friend"
                5 -> "Local lender"
                6 -> "Other"
                else -> null
            }

            if (item.equals(match, ignoreCase = true)) {
                spinner.setSelection(i)
                break
            }
        }
    }


//    private fun prepareUploadJson(form: CreditProfileEntity): JSONObject? {
//        val solarSolutionId = binding.spinnerPurchaseMode.selectedItemPosition
//        val loanSourceId = binding.spinnerLoanSource.selectedItemPosition
//        val rejectedReasonId = binding.spinnerRejectedReason.selectedItemPosition
//        val durationTypeId = binding.dropEmiDuration.selectedItemPosition
//        val shgLoanStatusId = binding.spinnerSHGLoanSource.selectedItemPosition
//
//        val loanOutcome = when (binding.radioLoanOutcome.checkedRadioButtonId) {
//            R.id.loanApproved -> "Approved"
//            R.id.loanRejected -> "Rejected"
//            else -> ""
//        }
//
//        val isRejected = if (loanOutcome == "Rejected") 1 else 0
//        val shgTaken = when (form.shgActiveLoan) {
//            "Yes" -> 1
//            "No" -> 2
//            "Can't Say" -> 3
//            else -> JSONObject.NULL
//        }
//
//        val documentIdMap = mapOf(
//            "PAN Card" to 1,
//            "Aadhaar Card" to 2,
//            "Bank Account" to 3
//        )
//
//        val documentIds = form.document
//            .split(",")
//            .mapNotNull { doc -> documentIdMap[doc.trim()] }
//
//        val documentIdsCsv = documentIds.joinToString(",")
//
//        val json = JSONObject()
//
//        // ✅ Always add solarSolutionId
//        json.put("SolarSolution", if (solarSolutionId > 0) solarSolutionId else JSONObject.NULL)
//        json.put("Version", getVersionReturn())
//        json.put("uuid", form.uuid)
//        json.put("SynDate", getCurrentTimestamp())
//        json.put("IsMobile", 1)
//        json.put("BeneficiaryId", form.beneficiaryId)
//        json.put("CreatedBy", Prefs.getString("userId"))
//
//        // ✅ Only if solarSolutionId is 1 or 3, skip the rest and set them as nulls
//        if (solarSolutionId == 1 || solarSolutionId == 3) {
//            json.put("Getloan", JSONObject.NULL)
//            json.put("SolarSolutionOther", JSONObject.NULL)
//            json.put("Getloan_Other", JSONObject.NULL)
//            json.put("ActiveLoan", JSONObject.NULL)
//            json.put("UnpaidAmount", JSONObject.NULL)
//            json.put("SHGMeetingsPresent", JSONObject.NULL)
//            json.put("LoanSHGPreviously", JSONObject.NULL)
//            json.put("LoanPurpose", JSONObject.NULL)
//            json.put("SHGTaken", JSONObject.NULL)
//            json.put("shgLoanSource", JSONObject.NULL)
//            json.put("SHGFold", JSONObject.NULL)
//            json.put("IdentificationId", JSONObject.NULL)
//            json.put("LoanAmount", JSONObject.NULL)
//            json.put("LoanProcessDate", JSONObject.NULL)
//            json.put("LoanDisbursementDate", JSONObject.NULL)
//            json.put("ApplicationRejected", JSONObject.NULL)
////            json.put("ApplicationRejected_Reason", JSONObject.NULL)
//            json.put("ApplicationRejected_Other", JSONObject.NULL)
//            json.put("EMIDuration", JSONObject.NULL)
//            json.put("EMIDuration_Type", JSONObject.NULL)
//            json.put("EMIAmount", JSONObject.NULL)
//            json.put("IsApprovedRejected", JSONObject.NULL)
//            return json
//        }
//
//        // ✅ Otherwise, include full details
//        json.put("SolarSolutionOther", form.purchaseModeOther)
//        json.put("Getloan", if (loanSourceId > 0) loanSourceId else JSONObject.NULL)
//        json.put("Getloan_Other", if (loanSourceId == 6) form.loanSourceOther else "")
//        json.put("ActiveLoan", if (form.activeLoan == "Yes") 1 else 2)
//        json.put("UnpaidAmount", form.unpaidAmount)
//        json.put("SHGMeetingsPresent", if (form.attendMeetings == "Yes") 1 else 2)
//        json.put("LoanSHGPreviously", if (form.previousSHGLoan == "Yes") 1 else 2)
//        json.put("LoanPurpose", form.loanPurpose)
//        json.put("SHGTaken", shgTaken)
//        json.put("shgLoanSource", if (shgLoanStatusId > 0) shgLoanStatusId else JSONObject.NULL)
//        json.put("SHGFold", if (form.needSupport == "Yes") 1 else 2)
//        json.put("IdentificationId", documentIdsCsv)
//        json.put("LoanAmount", form.loanAmount)
//        json.put("LoanProcessDate", form.initiationDate)
//        json.put(
//            "LoanDisbursementDate",
//            if (loanOutcome == "Approved") form.disbursementDate else ""
//        )
//        json.put(
//            "ApplicationRejected",
//            if (isRejected == 1 && rejectedReasonId > 0) rejectedReasonId else JSONObject.NULL
//        )
////        json.put(
////            "ApplicationRejected_Reason",
////            if (isRejected == 1 && rejectedReasonId > 0) rejectedReasonId else JSONObject.NULL
////        )
//        json.put("ApplicationRejected_Other", form.rejectionReasonOther ?: "")
//        json.put("EMIDuration", form.emiDuration ?: "")
//        json.put("EMIDuration_Type", if (durationTypeId > 0) durationTypeId else JSONObject.NULL)
//        json.put("EMIAmount", form.emiAmount ?: "")
//        json.put("IsApprovedRejected", if (loanOutcome == "Approved") 1 else 2)
//
//        return json
//    }

    private fun prepareUploadJson(form: CreditProfileEntity): JSONObject? {
        val json = JSONObject()

        // 🔹 Always required fields
        json.put("Version", getVersionReturn())
        json.put("uuid", form.uuid)
        json.put("SynDate", getCurrentTimestamp())
        json.put("IsMobile", 1)
        json.put("BeneficiaryId", form.beneficiaryId)
        json.put("CreatedBy", Prefs.getString("userId"))
        json.put("AreYouAMemberofSHG ", form.AreYouAMemberofSHG)

        // ❌ If SHG ID is not 1, set all other fields to NULL
        if (form.AreYouAMemberofSHG != "1") {
            json.put("SolarSolution", JSONObject.NULL)
            json.put("SolarSolutionOther", JSONObject.NULL)
            json.put("Getloan", JSONObject.NULL)
            json.put("Getloan_Other", JSONObject.NULL)
            json.put("ActiveLoan", JSONObject.NULL)
            json.put("UnpaidAmount", JSONObject.NULL)
            json.put("SHGMeetingsPresent", JSONObject.NULL)
            json.put("LoanSHGPreviously", JSONObject.NULL)
            json.put("LoanPurpose", JSONObject.NULL)
            json.put("SHGTaken", JSONObject.NULL)
            json.put("shgLoanSource", JSONObject.NULL)
            json.put("SHGFold", JSONObject.NULL)
            json.put("IdentificationId", JSONObject.NULL)
            json.put("LoanAmount", JSONObject.NULL)
            json.put("LoanProcessDate", JSONObject.NULL)
            json.put("LoanDisbursementDate", JSONObject.NULL)
            json.put("ApplicationRejected", JSONObject.NULL)
            json.put("ApplicationRejected_Other", JSONObject.NULL)
            json.put("EMIDuration", JSONObject.NULL)
            json.put("EMIDuration_Type", JSONObject.NULL)
            json.put("EMIAmount", JSONObject.NULL)
            json.put("IsApprovedRejected", JSONObject.NULL)
            json.put(
                "DidYouTakeAnyLoanForSolarInstallation",
                form.DidYouTakeAnyLoanForSolarInstallation
            )
            json.put("FromWhereDidYouTakeTheLoan", form.FromWhereDidYouTakeTheLoan)
            json.put("LoanAmountDisbursed", form.LoanAmountDisbursed)
            return json
        }

        // ✅ Normal flow for shgId == "1"
        val solarSolutionId = binding.spinnerPurchaseMode.selectedItemPosition
        val loanSourceId = binding.spinnerLoanSource.selectedItemPosition
        val rejectedReasonId = binding.spinnerRejectedReason.selectedItemPosition
        val durationTypeId = binding.dropEmiDuration.selectedItemPosition
        val shgLoanStatusId = binding.spinnerSHGLoanSource.selectedItemPosition

        val loanOutcome = when (binding.radioLoanOutcome.checkedRadioButtonId) {
            R.id.loanApproved -> "Approved"
            R.id.loanRejected -> "Rejected"
            else -> ""
        }

        val isRejected = if (loanOutcome == "Rejected") 1 else 0
        val shgTaken = when (form.shgActiveLoan) {
            "Yes" -> 1
            "No" -> 2
            "Can't Say" -> 3
            else -> JSONObject.NULL
        }

        val documentIdMap = mapOf(
            "PAN Card" to 1,
            "Aadhaar Card" to 2,
            "Bank Account" to 3
        )
        val documentIds = form.document
            .split(",")
            .mapNotNull { doc -> documentIdMap[doc.trim()] }
        val documentIdsCsv = documentIds.joinToString(",")

        json.put("SolarSolution", if (solarSolutionId > 0) solarSolutionId else JSONObject.NULL)

        if (solarSolutionId == 1 || solarSolutionId == 3) {
            json.put("Getloan", JSONObject.NULL)
            json.put("SolarSolutionOther", JSONObject.NULL)
            json.put("Getloan_Other", JSONObject.NULL)
            json.put("ActiveLoan", JSONObject.NULL)
            json.put("UnpaidAmount", JSONObject.NULL)
            json.put("SHGMeetingsPresent", JSONObject.NULL)
            json.put("LoanSHGPreviously", JSONObject.NULL)
            json.put("LoanPurpose", JSONObject.NULL)
            json.put("SHGTaken", JSONObject.NULL)
            json.put("shgLoanSource", JSONObject.NULL)
            json.put("SHGFold", JSONObject.NULL)
            json.put("IdentificationId", JSONObject.NULL)
            json.put("LoanAmount", JSONObject.NULL)
            json.put("LoanProcessDate", JSONObject.NULL)
            json.put("LoanDisbursementDate", JSONObject.NULL)
            json.put("ApplicationRejected", JSONObject.NULL)
            json.put("ApplicationRejected_Other", JSONObject.NULL)
            json.put("EMIDuration", JSONObject.NULL)
            json.put("EMIDuration_Type", JSONObject.NULL)
            json.put("EMIAmount", JSONObject.NULL)
            json.put("IsApprovedRejected", JSONObject.NULL)
            json.put("DidYouTakeAnyLoanForSolarInstallation", JSONObject.NULL)
            json.put("FromFhereDidYouTakeTheLoan", JSONObject.NULL)
            return json
        }

        // ✅ Continue with normal data if SHG ID == 1 and SolarSolution not 1 or 3
        json.put("SolarSolutionOther", form.purchaseModeOther)
        json.put("Getloan", if (loanSourceId > 0) loanSourceId else JSONObject.NULL)
        json.put("Getloan_Other", if (loanSourceId == 6) form.loanSourceOther else "")
        json.put("ActiveLoan", if (form.activeLoan == "Yes") 1 else 2)
        json.put("UnpaidAmount", form.unpaidAmount)
        json.put("SHGMeetingsPresent", if (form.attendMeetings == "Yes") 1 else 2)
        json.put("LoanSHGPreviously", if (form.previousSHGLoan == "Yes") 1 else 2)
        json.put("LoanPurpose", form.loanPurpose)
        json.put("SHGTaken", shgTaken)
        json.put("shgLoanSource", if (shgLoanStatusId > 0) shgLoanStatusId else JSONObject.NULL)
        json.put("SHGFold", if (form.needSupport == "Yes") 1 else 2)
        json.put("IdentificationId", documentIdsCsv)
        json.put("LoanAmount", form.loanAmount)
        json.put("LoanProcessDate", form.initiationDate)
        json.put(
            "LoanDisbursementDate",
            if (loanOutcome == "Approved") form.disbursementDate else ""
        )
        json.put(
            "ApplicationRejected",
            if (isRejected == 1 && rejectedReasonId > 0) rejectedReasonId else JSONObject.NULL
        )
        json.put("ApplicationRejected_Other", form.rejectionReasonOther ?: "")
        json.put("EMIDuration", form.emiDuration ?: "")
        json.put("EMIDuration_Type", if (durationTypeId > 0) durationTypeId else JSONObject.NULL)
        json.put("EMIAmount", form.emiAmount ?: "")
        json.put("IsApprovedRejected", if (loanOutcome == "Approved") 1 else 2)

        // ✅ These two go only if shgId == 1
        json.put("DidYouTakeAnyLoanForSolarInstallation", JSONObject.NULL)
        json.put("FromFhereDidYouTakeTheLoan", JSONObject.NULL)
        json.put("LoanAmountDisbursed", form.LoanAmountDisbursed)

        return json
    }


    private fun disableAllFieldsIfExported() {
        // Disable EditTextsz
        binding.editLoanSourceOther.isEnabled = false
        binding.editUnpaidAmount.isEnabled = false
        binding.editLoanPurpose.isEnabled = false
        binding.editLoanAmount.isEnabled = false
        binding.editLoanInitiationDate.isEnabled = false
        binding.editDisbursementDate.isEnabled = false
        binding.editOtherRejectedReason.isEnabled = false
        binding.editEmiAmount.isEnabled = false

        // Disable Spinners
        binding.spinnerPurchaseMode.isEnabled = false
        binding.spinnerLoanSourceNoShg.isEnabled = false
        binding.spinnerLoanSource.isEnabled = false
        binding.dropEmiDuration.isEnabled = false
        binding.spinnerSHGLoanSource.isEnabled = false
        binding.spinnerRejectedReason.isEnabled = false

        // Disable Active Loan RadioButtons
        binding.activeLoanYes.isEnabled = false
        binding.activeLoanNo.isEnabled = false

        // Disable other RadioGroups
        for (i in 0 until binding.radioAttendMeetings.childCount) {
            binding.radioAttendMeetings.getChildAt(i).isEnabled = false
        }
        for (i in 0 until binding.radioPreviousLoan.childCount) {
            binding.radioPreviousLoan.getChildAt(i).isEnabled = false
        }
        for (i in 0 until binding.radioNeedSupport.childCount) {
            binding.radioNeedSupport.getChildAt(i).isEnabled = false
        }
        for (i in 0 until binding.radioLoanOutcome.childCount) {
            binding.radioLoanOutcome.getChildAt(i).isEnabled = false
        }
        for (i in 0 until binding.radioSHGActiveLoan.childCount) {
            binding.radioSHGActiveLoan.getChildAt(i).isEnabled = false
        }

        for (i in 0 until binding.radioLoanTaken.childCount) {
            binding.radioLoanTaken.getChildAt(i).isEnabled = false
        }
        // Disable Checkboxes
        binding.checkboxPan.isEnabled = false
        binding.checkboxAadhaar.isEnabled = false
        binding.checkboxBankAccount.isEnabled = false
    }


    // Helper to get current timestamp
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

    private fun resetFormExceptFirstSpinner() {
        // Reset EditTexts
        binding.editOtherPurchaseModee.setText("")
        binding.editLoanSourceOther.setText("")
        binding.editUnpaidAmount.setText("")
        findViewById<EditText>(R.id.editLoanPurpose).setText("")
        findViewById<EditText>(R.id.editLoanAmount).setText("")
        findViewById<EditText>(R.id.editLoanInitiationDate).setText("")
        findViewById<EditText>(R.id.editDisbursementDate).setText("")
        findViewById<EditText>(R.id.editOtherRejectedReason).setText("")
        findViewById<EditText>(R.id.editEmiAmount).setText("")

        // Reset Spinners (skip spinnerPurchaseMode)
        binding.spinnerLoanSource.setSelection(0)
        findViewById<Spinner>(R.id.spinnerSHGLoanSource).setSelection(0)
        findViewById<Spinner>(R.id.spinnerRejectedReason).setSelection(0)
        findViewById<Spinner>(R.id.dropEmiDuration).setSelection(0)

        // Reset RadioGroups
        binding.radioActiveLoan.clearCheck()
        binding.radioAttendMeetings.clearCheck()
        findViewById<RadioGroup>(R.id.radioPreviousLoan).clearCheck()
        findViewById<RadioGroup>(R.id.radioSHGActiveLoan).clearCheck()
        findViewById<RadioGroup>(R.id.radioNeedSupport).clearCheck()
        findViewById<RadioGroup>(R.id.radioLoanOutcome).clearCheck()

        // Reset Checkboxes
        binding.checkboxPan.isChecked = false
        binding.checkboxAadhaar.isChecked = false
        binding.checkboxBankAccount.isChecked = false

        // Reset TextInputLayouts visibility
        binding.otherPurchaseInputLayoutt.visibility = View.GONE
        binding.loanSourceOtherInputLayout.visibility = View.GONE
        findViewById<TextInputLayout>(R.id.layoutLoanPurpose).visibility = View.GONE
        findViewById<TextView>(R.id.textLoanSource).visibility = View.GONE
        findViewById<Spinner>(R.id.spinnerSHGLoanSource).visibility = View.GONE
        findViewById<TextInputLayout>(R.id.layoutDisbursementDate).visibility = View.GONE
        findViewById<LinearLayout>(R.id.layoutRejectedReason).visibility = View.GONE
        findViewById<TextInputLayout>(R.id.layoutOtherReason).visibility = View.GONE
    }

}