package com.pci.dewee.ui.beneficiaryMoreInfo.creditProfile

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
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
import com.pci.dewee.R
import com.pci.dewee.databinding.LayoutCreditProfileBinding
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.repositry.Repository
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

import com.pci.dewee.utill.ApiException
import com.pci.dewee.utill.Coroutines
import com.pci.dewee.utill.DialogUtilNew
import com.pci.dewee.utill.NetworkUtils
import com.pci.dewee.utill.NoInternetException
import com.pci.dewee.utill.toast
import com.pixplicity.easyprefs.library.Prefs
import org.json.JSONObject

class CreditProfileAddActivity : AppCompatActivity() {
    private lateinit var repository: Repository
    private lateinit var appDatabase: AppDatabase
    private lateinit var binding: LayoutCreditProfileBinding

    val solarSolutionList = listOf(
        "--select--",
        "Pay full cash / online transfer",
        "Get a loan",
        "Exchange",
        "Other"
    )

    /**
     * Server ko jaane wale SolarSolution ids PURANE hi rakhe gaye hain (option hatne se
     * spinner position badal gayi hai, isliye id ab position se nahi, label se jaati hai).
     */
    private val solarSolutionIds = mapOf(
        "Pay full cash / online transfer" to 1,
        "Get a loan" to 2,
        "Exchange" to 4,
        "Other" to 5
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

    var uuid = ""
    var shgLoanShoucenoShg = ""

    private companion object {
        const val MAX_UNPAID_AMOUNT = 1_000_000L      // ₹10,00,000
        const val MAX_INITIATION_BACK_YEARS = 2       // initiation date max 2 saal peeche
        const val CASH_MODE = "Pay full cash / online transfer"
        const val LOAN_MODE = "Get a loan"
        const val EXCHANGE_MODE = "Exchange"
        const val SHG_SOURCE = "SHG"
        const val DATE_FORMAT = "yyyy-MM-dd"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = LayoutCreditProfileBinding.inflate(layoutInflater)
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

        // Unpaid amount: max 7 digit aur value <= ₹10,00,000
        binding.editUnpaidAmount.filters = arrayOf(
            InputFilter.LengthFilter(7),
            maxValueFilter(MAX_UNPAID_AMOUNT, "Unpaid amount cannot exceed ₹10,00,000")
        )
        // Rate of interest: 0-100, max 2 decimal
        binding.editRateOfInterest.filters = arrayOf(
            InputFilter.LengthFilter(6),
            rateOfInterestFilter()
        )

        if (shgId == "1") {
            binding.textIsMember.text = "Member of SHG : Yes"
            binding.textIsMember.setTextColor(ContextCompat.getColor(this, R.color.green))
            binding.mainLayoutFull.visibility = View.VISIBLE
            binding.layoutLoanSection.visibility = View.GONE
        } else {
            binding.textIsMember.text = "Member of SHG : No"
            binding.textIsMember.setTextColor(ContextCompat.getColor(this, R.color.red_logout))
            binding.mainLayoutFull.visibility = View.VISIBLE
            binding.layoutLoanSection.visibility = View.GONE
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
        var previousLabel = ""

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

                    val label = parent.getItemAtPosition(position).toString()

                    // Get a loan <-> Other ke beech switch par form reset nahi hoga
                    val loanLike = setOf(LOAN_MODE, "Other")
                    val switchingBetweenLoanModes = previousLabel in loanLike && label in loanLike

                    // Credit profile ke 4 fields har mode me hain: mode badalne par bane rahenge
                    val keepCredit = previousLabel.isNotEmpty() &&
                            previousLabel != "--select--" && label != "--select--"
                    val savedIncome = binding.editEstimatedIncome.text.toString()
                    val savedSanctionAmount = binding.editSanctionAmount.text.toString()
                    val savedSanctionDate = binding.editSanctionDate.text.toString()
                    val savedRate = binding.editRateOfInterest.text.toString()

                    if (switchingBetweenLoanModes) {
                        previousPosition = position
                    } else if (isupdate) {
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
                    previousLabel = label
                    if (keepCredit) {
                        binding.editEstimatedIncome.setText(savedIncome)
                        binding.editSanctionAmount.setText(savedSanctionAmount)
                        binding.editSanctionDate.setText(savedSanctionDate)
                        binding.editRateOfInterest.setText(savedRate)
                    }
                    // Credit profile: Cash, Get a loan, Exchange, Other — sab me dikhega
                    binding.creditProfileSection.visibility =
                        if (label == "--select--") View.GONE else View.VISIBLE
                    updateLoanAmountDisbursedVisibility()

                    // Position nahi, label se decide hota hai (option hatne se positions badal gayi hain)
                    when (parent.getItemAtPosition(position).toString()) {
                        LOAN_MODE -> {
                            showLoanRelatedQuestions()
                            binding.otherPurchaseInputLayoutt.visibility = View.GONE
                            binding.editOtherPurchaseModee.setText("")
                        }

                        "Other" -> {
                            binding.otherPurchaseInputLayoutt.visibility = View.VISIBLE
                            showLoanRelatedQuestions()
                        }

                        else -> {   // --select--, Pay full cash, Exchange
                            hideLoanRelatedQuestions()
                            binding.otherPurchaseInputLayoutt.visibility = View.GONE
                            binding.editOtherPurchaseModee.setText("")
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

                    // 4 SHG sawal sirf tab dikhte hain jab loan source = SHG; warna skip + clear
                    if (selectedItem == SHG_SOURCE) {
                        binding.shgOnlyQuestions.visibility = View.VISIBLE
                    } else {
                        binding.shgOnlyQuestions.visibility = View.GONE
                        clearShgOnlyAnswers()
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
                            Log.d("Spinner", "Selected loan source: $selectedItem")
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

        // Loan Process Initiation Date: aaj se max 2 saal peeche tak
        binding.editLoanInitiationDate.setOnClickListener {
            showDatePicker(binding.editLoanInitiationDate, minMillis = initiationMinMillis())
        }

        // Loan Sanction Date: future nahi. Naya sanction date disbursement se bada ho to disbursement clear
        binding.editSanctionDate.setOnClickListener {
            showDatePicker(binding.editSanctionDate) {
                val sanction = parseDate(binding.editSanctionDate.text.toString())
                val disb = parseDate(binding.editDisbursementDate.text.toString())
                if (sanction != null && disb != null && disb.before(sanction)) {
                    binding.editDisbursementDate.setText("")
                    showToast("Disbursement date cleared. It cannot be earlier than the sanction date.")
                }
            }
        }

        // Loan Disbursement Date: Sanction Date se pehle ki date allowed nahi
        binding.editDisbursementDate.setOnClickListener {
            val sanction = parseDate(binding.editSanctionDate.text.toString())
            if (sanction == null) {
                showToast("Please select Loan Sanction Date first.")
            } else {
                showDatePicker(binding.editDisbursementDate, minMillis = sanction.time)
            }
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
                        uploadForm(buildForm())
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

    // ─────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────

    private fun purchaseModeLabel(): String =
        binding.spinnerPurchaseMode.selectedItem?.toString()?.trim().orEmpty()

    private fun isShgLoanSource(): Boolean =
        binding.spinnerLoanSource.selectedItem?.toString()?.trim() == SHG_SOURCE

    private fun parseDate(text: String): Date? = try {
        if (text.isBlank()) null
        else SimpleDateFormat(DATE_FORMAT, Locale.getDefault()).apply { isLenient = false }.parse(text.trim())
    } catch (e: Exception) {
        null
    }

    /** Aaj se 2 saal pehle ki date (din ki shuruaat) */
    private fun initiationMinMillis(): Long = Calendar.getInstance().apply {
        add(Calendar.YEAR, -MAX_INITIATION_BACK_YEARS)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    /** max date hamesha aaj; min date optional */
    private fun showDatePicker(target: EditText, minMillis: Long? = null, onPicked: (() -> Unit)? = null) {
        val calendar = Calendar.getInstance()
        val datePicker = DatePickerDialog(this, { _, y, m, d ->
            val selectedCal = Calendar.getInstance().apply {
                set(Calendar.YEAR, y)
                set(Calendar.MONTH, m)
                set(Calendar.DAY_OF_MONTH, d)
            }
            target.setText(SimpleDateFormat(DATE_FORMAT, Locale.getDefault()).format(selectedCal.time))
            onPicked?.invoke()
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH))
        datePicker.datePicker.maxDate = System.currentTimeMillis()
        if (minMillis != null) datePicker.datePicker.minDate = minMillis
        datePicker.show()
    }

    /** Typing ke dauran value `max` se upar jaane hi nahi deta. */
    private fun maxValueFilter(max: Long, message: String) =
        InputFilter { source, start, end, dest, dstart, dend ->
            val newText = dest.toString().substring(0, dstart) +
                    source.subSequence(start, end) +
                    dest.toString().substring(dend)
            val value = newText.toLongOrNull()
            if (newText.isEmpty() || (value != null && value <= max)) {
                null
            } else {
                showToast(message)
                ""
            }
        }

    /** Rate of interest: 0 se 100, decimal ke baad max 2 digit */
    private fun rateOfInterestFilter() =
        InputFilter { source, start, end, dest, dstart, dend ->
            val newText = dest.toString().substring(0, dstart) +
                    source.subSequence(start, end) +
                    dest.toString().substring(dend)
            when {
                newText.isEmpty() -> null
                !Regex("^\\d{1,3}(\\.\\d{0,2})?$").matches(newText) -> ""
                (newText.toDoubleOrNull() ?: 0.0) > 100.0 -> {
                    showToast("Rate of interest cannot exceed 100%")
                    ""
                }
                else -> null
            }
        }

    /** SHG source se hatne par 4 SHG sawalon ke jawab saaf karo (skip ho jaate hain) */
    private fun clearShgOnlyAnswers() {
        binding.radioAttendMeetings.clearCheck()
        binding.radioPreviousLoan.clearCheck()
        binding.editLoanPurpose.setText("")
        binding.layoutLoanPurpose.visibility = View.GONE
        binding.radioSHGActiveLoan.clearCheck()
        binding.textLoanSource.visibility = View.GONE
        binding.spinnerSHGLoanSource.visibility = View.GONE
        binding.spinnerSHGLoanSource.setSelection(0)
        binding.radioNeedSupport.clearCheck()
    }

    // Common function to decide visibility
    fun updateLoanAmountDisbursedVisibility() {
        val shouldShow = if (shgId != "1") {
            // SHG == 0 case
//            binding.radioLoanTaken.checkedRadioButtonId == binding.radioLoanYes.id
            purchaseModeLabel() == LOAN_MODE
        } else {
            // SHG == 1 case
            purchaseModeLabel() == LOAN_MODE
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

    private fun setupSpinners() {
        setSpinnerAdapter(binding.spinnerPurchaseMode, solarSolutionList)
        setSpinnerAdapter(binding.spinnerLoanSource, loanSources)
        setSpinnerAdapter(binding.spinnerSHGLoanSource, shgLoanStatus)
        setSpinnerAdapter(binding.spinnerRejectedReason, rejectedReasons)
    }

    private fun setSpinnerAdapter(spinner: Spinner, items: List<String>) {
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, items)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter
    }

    // ─────────────────────────────────────────────────────────────
    // Validation (SHG aur non-SHG dono me saare sawal mandatory)
    // ─────────────────────────────────────────────────────────────

    private fun validateForm(): Boolean =
//        if (shgId == "1") validateShgMemberForm() else validateNonMemberForm()
        if (shgId == "1") validateShgMemberForm() else validateShgMemberForm()

    private fun validateShgMemberForm(): Boolean {
        val purchaseMode = purchaseModeLabel()
        if (purchaseMode == "--select--" || purchaseMode.isEmpty()) {
            showToast("Please select how you plan to buy the solar solution.")
            return false
        }
        if (purchaseMode == "Other" && binding.editOtherPurchaseModee.text.toString().trim().isEmpty()) {
            showToast("Please specify how you plan to buy the solar solution.")
            return false
        }

        // Cash / Exchange: loan sawal nahi hote, lekin credit profile ke 4 fields mandatory
        if (purchaseMode == CASH_MODE || purchaseMode == EXCHANGE_MODE) {
            return validateCreditProfileFields()
        }

        // B: Loan source
        val loanSource = binding.spinnerLoanSource.selectedItem?.toString()?.trim()
        if (loanSource == "--select--" || loanSource.isNullOrEmpty()) {
            showToast("Please select where you'll get the loan from.")
            return false
        }
        if (loanSource.equals("Other", ignoreCase = true)) {
            if (binding.editLoanSourceOther.text.toString().trim().isEmpty()) {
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
            val unpaidValue = unpaid.toLongOrNull()
            if (unpaidValue == null || unpaidValue > MAX_UNPAID_AMOUNT) {
                showToast("Unpaid amount cannot exceed ₹10,00,000.")
                return false
            }
        }

        // D–G: SHG-only sawal — sirf jab loan source = SHG
        if (loanSource == SHG_SOURCE) {
            if (binding.radioAttendMeetings.checkedRadioButtonId == -1) {
                showToast("Please select if you attend SHG meetings.")
                return false
            }
            if (binding.radioPreviousLoan.checkedRadioButtonId == -1) {
                showToast("Please select if you've taken a loan from SHG before.")
                return false
            }
            if (binding.prevLoanYes.isChecked &&
                binding.editLoanPurpose.text.toString().trim().isEmpty()
            ) {
                showToast("Please enter the purpose of the previous loan.")
                return false
            }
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
            if (binding.radioNeedSupport.checkedRadioButtonId == -1) {
                showToast("Please select if you need support with SHG loan process.")
                return false
            }
        }

        // H: Checklist – PAN, Aadhaar, Bank Account (teeno mandatory)
        if (!binding.checkboxPan.isChecked ||
            !binding.checkboxAadhaar.isChecked ||
            !binding.checkboxBankAccount.isChecked
        ) {
            showToast("Please select PAN Card, Aadhaar Card and Bank Account.")
            return false
        }

        // I: Loan amount
        val loanAmountText = binding.editLoanAmount.text.toString().trim()
        if (loanAmountText.isEmpty()) {
            showToast("Please enter loan amount required.")
            return false
        } else if (loanAmountText.length < 4) {
            showToast("Loan amount must be at least 4 digits.")
            return false
        }

        // J: Initiation Date (max 2 saal peeche, future nahi)
        val initiationText = binding.editLoanInitiationDate.text.toString().trim()
        if (initiationText.isEmpty()) {
            showToast("Please enter loan initiation date.")
            return false
        }
        val initiation = parseDate(initiationText)
        if (initiation == null ||
            initiation.time < initiationMinMillis() ||
            initiation.time > System.currentTimeMillis()
        ) {
            showToast("Loan initiation date can be at most 2 years back from today.")
            return false
        }

        // Credit Profile: Income, Sanction amount, Sanction date, Rate of interest
        if (!validateCreditProfileFields()) return false
        val sanctionDate = parseDate(binding.editSanctionDate.text.toString()) ?: return false

        // K / K1: Loan outcome (mandatory)
        val outcomeId = binding.radioLoanOutcome.checkedRadioButtonId
        val approved = outcomeId == R.id.loanApproved
        val rejected = outcomeId == R.id.loanRejected
        if (!approved && !rejected) {
            showToast("Please select loan outcome (Approved / Rejected).")
            return false
        }
        if (approved) {
            val disbursement = parseDate(binding.editDisbursementDate.text.toString())
            if (disbursement == null) {
                showToast("Please enter loan disbursement date.")
                return false
            }
            if (disbursement.before(sanctionDate)) {
                showToast("Loan disbursement date cannot be earlier than loan sanction date.")
                return false
            }
        }
        if (rejected) {
            val reason = binding.spinnerRejectedReason.selectedItem?.toString()?.trim()
            if (reason.isNullOrEmpty() || reason == "--select--") {
                showToast("Please select the rejection reason.")
                return false
            }
            if (reason.contains("Other", true) &&
                binding.editOtherRejectedReason.text.toString().trim().isEmpty()
            ) {
                showToast("Please specify the rejection reason.")
                return false
            }
        }

        // L: EMI duration (months, 1-999)
        val monthsText = binding.editEmiDurationMonths.text.toString().trim()
        if (monthsText.isEmpty()) {
            showToast("Please enter EMI duration (in months).")
            return false
        }
        val months = monthsText.toIntOrNull() ?: 0
        if (months < 1 || monthsText.length > 3) {
            showToast("EMI duration must be between 1 and 999 months.")
            return false
        }

        // M: EMI Amount
        if (binding.editEmiAmount.text.toString().trim().isEmpty()) {
            showToast("Please enter EMI amount.")
            return false
        }
        val emiAmount = binding.editEmiAmount.text.toString().toIntOrNull() ?: 0
        val loanAmount = loanAmountText.toIntOrNull() ?: 0
        if (emiAmount > loanAmount) {
            showToast("EMI can't be more than total loan amount")
            return false
        }

        // N: Loan amount disbursed (sirf jab ye field screen par dikh rahi ho)
        if (binding.loanAmountDisbursedInputLayout.isVisible) {
            if (!validateDisbursedAmount()) return false
        }
        return true
    }

    /** Credit profile (sab purchase modes me mandatory): income, sanction amount, sanction date, rate */
    private fun validateCreditProfileFields(): Boolean {
        val income = binding.editEstimatedIncome.text.toString().trim().toLongOrNull()
        if (income == null || income <= 0) {
            showToast("Please enter estimated monthly income.")
            return false
        }
        val sanctionAmountText = binding.editSanctionAmount.text.toString().trim()
        if (sanctionAmountText.isEmpty()) {
            showToast("Please enter loan sanction amount.")
            return false
        } else if (sanctionAmountText.length < 4) {
            showToast("Loan sanction amount must be at least 4 digits.")
            return false
        }
        if (parseDate(binding.editSanctionDate.text.toString()) == null) {
            showToast("Please select loan sanction date.")
            return false
        }
        val rate = binding.editRateOfInterest.text.toString().trim().toDoubleOrNull()
        if (rate == null || rate <= 0.0 || rate > 100.0) {
            showToast("Please enter a valid rate of interest (0 - 100).")
            return false
        }
        return true
    }

    private fun validateNonMemberForm(): Boolean {
        val selectedLoanTakenId = binding.radioLoanTaken.checkedRadioButtonId

        if (selectedLoanTakenId == -1) {
            showToast("Please select whether you took a loan for solar installation")
            return false
        }

        if (selectedLoanTakenId == R.id.radioLoanYes) {
            if (binding.spinnerLoanSourceNoShg.selectedItemPosition == 0) {
                showToast("Please select a loan source")
                return false
            }
            if (!validateDisbursedAmount()) return false
        }
        return true
    }

    private fun validateDisbursedAmount(): Boolean {
        val text = binding.editLoanAmountDisbursed.text.toString().trim()
        return when {
            text.isEmpty() -> {
                showToast("Please enter the loan amount disbursed")
                false
            }
            text.length < 4 -> {
                showToast("Loan amount must be at least 4 digits")
                false
            }
            text.length > 10 -> {
                showToast("Loan amount cannot exceed 10 digits")
                false
            }
            else -> true
        }
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    // Loan wale sawal 2 hisso me hain (beech me Credit Profile section hai jo hamesha dikhta hai)
    private fun showLoanRelatedQuestions() {
        binding.hidunhideTop.visibility = View.VISIBLE
        binding.hidunhideBottom.visibility = View.VISIBLE
    }

    private fun hideLoanRelatedQuestions() {
        binding.hidunhideTop.visibility = View.GONE
        binding.hidunhideBottom.visibility = View.GONE
    }

    // ─────────────────────────────────────────────────────────────
    // Build form (save aur upload dono yahi use karte hain)
    // ─────────────────────────────────────────────────────────────

    private fun buildForm(): CreditProfileEntity {
        val beneficiaryId = beneficiaryuuid
        val recordDateTime =
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        val disbursedAmount = binding.editLoanAmountDisbursed.text.toString().trim()

        // ── SHG member nahi ──
     /*   if (shgId != "1") {
            return CreditProfileEntity(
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
                shgActiveLoan = "",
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
                AreYouAMemberofSHG = "No",
                DidYouTakeAnyLoanForSolarInstallation = if (binding.radioLoanTaken.checkedRadioButtonId == R.id.radioLoanYes) "Yes" else "No",
                FromWhereDidYouTakeTheLoan = shgLoanShoucenoShg,
                LoanAmountDisbursed = disbursedAmount,
                estimatedMonthlyIncome = "",
                loanSanctionAmount = "",
                loanSanctionDate = "",
                rateOfInterest = ""
            )
        }*/

        val mode = purchaseModeLabel()

        // ── SHG member, Cash ya Exchange: loan ke sawal nahi ──
        if (mode == CASH_MODE || mode == EXCHANGE_MODE) {
            return CreditProfileEntity(
                uuid = uuid,
                purchaseMode = mode,
                purchaseModeOther = null,
                loanSource = null,
                loanSourceOther = null,
                activeLoan = "",
                unpaidAmount = "",
                attendMeetings = "",
                previousSHGLoan = "",
                loanPurpose = "",
                shgActiveLoan = "",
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
                LoanAmountDisbursed = disbursedAmount,
                estimatedMonthlyIncome = binding.editEstimatedIncome.text.toString().trim(),
                loanSanctionAmount = binding.editSanctionAmount.text.toString().trim(),
                loanSanctionDate = binding.editSanctionDate.text.toString().trim(),
                rateOfInterest = binding.editRateOfInterest.text.toString().trim()
            )
        }

        // ── SHG member, Get a loan / Other ──
        val docs = mutableListOf<String>()
        if (binding.checkboxPan.isChecked) docs.add("PAN Card")
        if (binding.checkboxAadhaar.isChecked) docs.add("Aadhaar Card")
        if (binding.checkboxBankAccount.isChecked) docs.add("Bank Account")

        // 4 SHG sawal: loan source SHG na ho to khaali (skip)
        val shg = isShgLoanSource()
        val shgLoanSource = if (shg && binding.spinnerSHGLoanSource.isVisible) {
            binding.spinnerSHGLoanSource.selectedItem?.toString()?.trim() ?: ""
        } else ""
        val rejectedReason = if (binding.spinnerRejectedReason.isVisible) {
            binding.spinnerRejectedReason.selectedItem?.toString()?.trim() ?: ""
        } else ""
        val shgActiveLoanText = if (!shg) "" else when (binding.radioSHGActiveLoan.checkedRadioButtonId) {
            R.id.shgLoanYes -> "Yes"
            R.id.shgLoanNo -> "No"
            R.id.shgLoanCantSay -> "Can't Say"
            else -> ""
        }
        val loanOutcomeText = when (binding.radioLoanOutcome.checkedRadioButtonId) {
            R.id.loanApproved -> "Approved"
            R.id.loanRejected -> "Rejected"
            else -> ""
        }

        return CreditProfileEntity(
            uuid = uuid,
            purchaseMode = mode,
            purchaseModeOther = binding.editOtherPurchaseModee.text.toString(),
            loanSource = binding.spinnerLoanSource.selectedItem?.toString(),
            loanSourceOther = binding.editLoanSourceOther.text.toString(),
            activeLoan = if (binding.radioActiveLoan.checkedRadioButtonId == R.id.activeLoanYes) "Yes" else "No",
            unpaidAmount = binding.editUnpaidAmount.text.toString(),
            attendMeetings = if (!shg) "" else if (binding.radioAttendMeetings.checkedRadioButtonId == R.id.attendYes) "Yes" else "No",
            previousSHGLoan = if (!shg) "" else if (binding.radioPreviousLoan.checkedRadioButtonId == R.id.prevLoanYes) "Yes" else "No",
            loanPurpose = if (shg) binding.editLoanPurpose.text.toString() else "",
            shgActiveLoan = shgActiveLoanText,
            shgLoanSource = shgLoanSource,
            needSupport = if (!shg) "" else if (binding.radioNeedSupport.checkedRadioButtonId == R.id.needSupportYes) "Yes" else "No",
            document = docs.joinToString(separator = ","),
            loanAmount = binding.editLoanAmount.text.toString(),
            initiationDate = binding.editLoanInitiationDate.text.toString(),
            disbursementDate = binding.editDisbursementDate.text.toString(),
            loanOutcome = loanOutcomeText,
            applicationRejectedReason = rejectedReason,
            rejectionReasonOther = binding.editOtherRejectedReason.text.toString(),
            emiDuration = binding.editEmiDurationMonths.text.toString().trim(),   // number of months
            emiAmount = binding.editEmiAmount.text.toString(),
            beneficiaryId = beneficiaryId,
            isExported = 0,
            recordDateTime = recordDateTime,
            AreYouAMemberofSHG = shgId,
            DidYouTakeAnyLoanForSolarInstallation = "",
            FromWhereDidYouTakeTheLoan = "",
            LoanAmountDisbursed = disbursedAmount,
            estimatedMonthlyIncome = binding.editEstimatedIncome.text.toString().trim(),
            loanSanctionAmount = binding.editSanctionAmount.text.toString().trim(),
            loanSanctionDate = binding.editSanctionDate.text.toString().trim(),
            rateOfInterest = binding.editRateOfInterest.text.toString().trim()
        )
    }

    // ─────────────────────────────────────────────────────────────
    // Save (draft) / Upload
    // ─────────────────────────────────────────────────────────────

    private fun saveFormData() {
        val form = buildForm()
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

    private fun uploadForm(form: CreditProfileEntity) {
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

                    val response = repository.uploadCreditProfileData(uploadJson)

                    if (response.data != null && response.data.success) {
                        withContext(Dispatchers.IO) {
                            repository.updateIsExportedCreditProfile(form.uuid, 1)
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

    // ─────────────────────────────────────────────────────────────
    // Populate (saved draft wapas dikhana)
    // ─────────────────────────────────────────────────────────────

    private fun populateFormFields(form: CreditProfileEntity) {
        uuid = form.uuid
        if (shgId == "1") {
            // Purane draft me hata hua option ("...or Get a loan") ho to spinner "--select--" par rahega
            setSpinnerSelection(binding.spinnerPurchaseMode, form.purchaseMode)

            // Credit profile ke 4 fields har mode me populate hote hain
            binding.editEstimatedIncome.setText(form.estimatedMonthlyIncome)
            binding.editSanctionAmount.setText(form.loanSanctionAmount)
            binding.editSanctionDate.setText(form.loanSanctionDate)
            binding.editRateOfInterest.setText(form.rateOfInterest)

            if (form.purchaseMode != CASH_MODE && form.purchaseMode != EXCHANGE_MODE) {
                // Loan source set karne par listener SHG sawalon ko dikha/chhupa deta hai
                setSpinnerSelection(binding.spinnerLoanSource, form.loanSource)
                setSpinnerSelection(binding.spinnerRejectedReason, form.applicationRejectedReason)

                // EMI duration ab sirf number (months). Purane records me "Months"/"Weeks" text tha -> ignore
                binding.editEmiDurationMonths.setText(form.emiDuration?.filter { it.isDigit() }.orEmpty())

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

                // SHG-only sawal: khaali ho (non-SHG source) to unchecked rakho
                when (form.attendMeetings) {
                    "Yes" -> binding.radioAttendMeetings.check(R.id.attendYes)
                    "No" -> binding.radioAttendMeetings.check(R.id.attendNo)
                    else -> binding.radioAttendMeetings.clearCheck()
                }
                when (form.previousSHGLoan) {
                    "Yes" -> binding.radioPreviousLoan.check(R.id.prevLoanYes)
                    "No" -> binding.radioPreviousLoan.check(R.id.prevLoanNo)
                    else -> binding.radioPreviousLoan.clearCheck()
                }
                when (form.needSupport) {
                    "Yes" -> binding.radioNeedSupport.check(R.id.needSupportYes)
                    "No" -> binding.radioNeedSupport.check(R.id.needSupportNo)
                    else -> binding.radioNeedSupport.clearCheck()
                }
                when (form.shgActiveLoan) {
                    "Yes" -> binding.radioSHGActiveLoan.check(R.id.shgLoanYes)
                    "No" -> binding.radioSHGActiveLoan.check(R.id.shgLoanNo)
                    "Can't Say" -> binding.radioSHGActiveLoan.check(R.id.shgLoanCantSay)
                    else -> binding.radioSHGActiveLoan.clearCheck()
                }
                setSpinnerSelection(binding.spinnerSHGLoanSource, form.shgLoanSource)

                when (form.loanOutcome) {
                    "Approved" -> binding.radioLoanOutcome.check(R.id.loanApproved)
                    "Rejected" -> binding.radioLoanOutcome.check(R.id.loanRejected)
                    else -> binding.radioLoanOutcome.clearCheck()
                }

                val documentsList = form.document.split(",").map { it.trim() }
                binding.checkboxPan.isChecked = documentsList.contains("PAN Card")
                binding.checkboxAadhaar.isChecked = documentsList.contains("Aadhaar Card")
                binding.checkboxBankAccount.isChecked = documentsList.contains("Bank Account")
            }
        } else {
            /*binding.radioLoanTaken.check(
                if (form.DidYouTakeAnyLoanForSolarInstallation == "Yes") R.id.radioLoanYes else R.id.radioLoanNo
            )
            binding.editLoanAmountDisbursed.setText(form.LoanAmountDisbursed)
            if (form.FromWhereDidYouTakeTheLoan != null && form.FromWhereDidYouTakeTheLoan != "")
                setSpinnerSelectionById(
                    binding.spinnerLoanSourceNoShg,
                    form.FromWhereDidYouTakeTheLoan.toInt()
                )*/

            setSpinnerSelection(binding.spinnerPurchaseMode, form.purchaseMode)

            // Credit profile ke 4 fields har mode me populate hote hain
            binding.editEstimatedIncome.setText(form.estimatedMonthlyIncome)
            binding.editSanctionAmount.setText(form.loanSanctionAmount)
            binding.editSanctionDate.setText(form.loanSanctionDate)
            binding.editRateOfInterest.setText(form.rateOfInterest)

            if (form.purchaseMode != CASH_MODE && form.purchaseMode != EXCHANGE_MODE) {
                // Loan source set karne par listener SHG sawalon ko dikha/chhupa deta hai
                setSpinnerSelection(binding.spinnerLoanSource, form.loanSource)
                setSpinnerSelection(binding.spinnerRejectedReason, form.applicationRejectedReason)

                // EMI duration ab sirf number (months). Purane records me "Months"/"Weeks" text tha -> ignore
                binding.editEmiDurationMonths.setText(form.emiDuration?.filter { it.isDigit() }.orEmpty())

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

                // SHG-only sawal: khaali ho (non-SHG source) to unchecked rakho
                when (form.attendMeetings) {
                    "Yes" -> binding.radioAttendMeetings.check(R.id.attendYes)
                    "No" -> binding.radioAttendMeetings.check(R.id.attendNo)
                    else -> binding.radioAttendMeetings.clearCheck()
                }
                when (form.previousSHGLoan) {
                    "Yes" -> binding.radioPreviousLoan.check(R.id.prevLoanYes)
                    "No" -> binding.radioPreviousLoan.check(R.id.prevLoanNo)
                    else -> binding.radioPreviousLoan.clearCheck()
                }
                when (form.needSupport) {
                    "Yes" -> binding.radioNeedSupport.check(R.id.needSupportYes)
                    "No" -> binding.radioNeedSupport.check(R.id.needSupportNo)
                    else -> binding.radioNeedSupport.clearCheck()
                }
                when (form.shgActiveLoan) {
                    "Yes" -> binding.radioSHGActiveLoan.check(R.id.shgLoanYes)
                    "No" -> binding.radioSHGActiveLoan.check(R.id.shgLoanNo)
                    "Can't Say" -> binding.radioSHGActiveLoan.check(R.id.shgLoanCantSay)
                    else -> binding.radioSHGActiveLoan.clearCheck()
                }
                setSpinnerSelection(binding.spinnerSHGLoanSource, form.shgLoanSource)

                when (form.loanOutcome) {
                    "Approved" -> binding.radioLoanOutcome.check(R.id.loanApproved)
                    "Rejected" -> binding.radioLoanOutcome.check(R.id.loanRejected)
                    else -> binding.radioLoanOutcome.clearCheck()
                }

                val documentsList = form.document.split(",").map { it.trim() }
                binding.checkboxPan.isChecked = documentsList.contains("PAN Card")
                binding.checkboxAadhaar.isChecked = documentsList.contains("Aadhaar Card")
                binding.checkboxBankAccount.isChecked = documentsList.contains("Bank Account")
            }
        }
        if (form.isExported == 1) {
            binding.saveButton.isEnabled = false
            binding.saveandsyncButton.isEnabled = false
            disableAllFieldsIfExported()
        } else {
            binding.saveButton.isEnabled = true
            binding.saveandsyncButton.isEnabled = true
        }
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

    // ─────────────────────────────────────────────────────────────
    // Upload JSON
    // ─────────────────────────────────────────────────────────────

    private fun yesNoToId(value: String): Any = when (value) {
        "Yes" -> 1
        "No" -> 2
        else -> JSONObject.NULL   // SHG sawal skip hue ho to null
    }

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
            putAllLoanFieldsNull(json)
            json.put("SolarSolution", JSONObject.NULL)
            json.put(
                "DidYouTakeAnyLoanForSolarInstallation",
                form.DidYouTakeAnyLoanForSolarInstallation
            )
            json.put("FromWhereDidYouTakeTheLoan", form.FromWhereDidYouTakeTheLoan)
            json.put("LoanAmountDisbursed", form.LoanAmountDisbursed)
            return json
        }

        // ✅ Normal flow for shgId == "1"
        // SolarSolution id label se (option hatne ke baad bhi purane server ids wahi rehte hain)
        val solarSolutionId = solarSolutionIds[purchaseModeLabel()] ?: 0
        val loanSourceId = binding.spinnerLoanSource.selectedItemPosition
        val rejectedReasonId = binding.spinnerRejectedReason.selectedItemPosition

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
        val shgLoanSourceId = shgLoanStatus.indexOf(form.shgLoanSource)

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

        // Cash (1) ya Exchange (4): loan fields null, credit profile ke 4 fields jaate hain
        if (solarSolutionId == 1 || solarSolutionId == 4) {
            putAllLoanFieldsNull(json)
            json.put("CreditP_EstimatedMonthlyIncome", form.estimatedMonthlyIncome)
            json.put("LoanSanctionAmount", form.loanSanctionAmount)
            json.put("LoanSanctionDate", form.loanSanctionDate)
            json.put("RateofInterest", form.rateOfInterest)
            return json
        }

        // ✅ Continue with normal data: Get a loan (2) ya Other (5)
        json.put("SolarSolutionOther", form.purchaseModeOther)
        json.put("Getloan", if (loanSourceId > 0) loanSourceId else JSONObject.NULL)
        json.put("Getloan_Other", if (loanSourceId == 6) form.loanSourceOther else "")
        json.put("ActiveLoan", if (form.activeLoan == "Yes") 1 else 2)
        json.put("UnpaidAmount", form.unpaidAmount)
        // SHG-only 4 sawal (SHG source na ho to null)
        json.put("SHGMeetingsPresent", yesNoToId(form.attendMeetings))
        json.put("LoanSHGPreviously", yesNoToId(form.previousSHGLoan))
        json.put("LoanPurpose", if (form.previousSHGLoan == "Yes") form.loanPurpose else JSONObject.NULL)
        json.put("SHGTaken", shgTaken)
        json.put("shgLoanSource", if (shgLoanSourceId > 0) shgLoanSourceId else JSONObject.NULL)
        json.put("SHGFold", yesNoToId(form.needSupport))
        json.put("IdentificationId", documentIdsCsv)
        json.put("LoanAmount", form.loanAmount)
        json.put("LoanProcessDate", form.initiationDate)
        // Credit profile (Get a loan + Other dono me jaate hain)
        json.put("CreditP_EstimatedMonthlyIncome", form.estimatedMonthlyIncome)
        json.put("LoanSanctionAmount", form.loanSanctionAmount)
        json.put("LoanSanctionDate", form.loanSanctionDate)
        json.put("RateofInterest", form.rateOfInterest)
        json.put(
            "LoanDisbursementDate",
            if (loanOutcome == "Approved") form.disbursementDate else ""
        )
        json.put(
            "ApplicationRejected",
            if (isRejected == 1 && rejectedReasonId > 0) rejectedReasonId else JSONObject.NULL
        )
        json.put("ApplicationRejected_Other", form.rejectionReasonOther ?: "")
        // EMI duration ab months ka number; type hamesha 1 (= Months)
        val emiMonths = form.emiDuration?.trim().orEmpty()
        json.put("EMIMonthDuration", emiMonths)   // max 3 digit (months)
        json.put("EMIDuration", emiMonths)
        json.put("EMIDuration_Type", if (emiMonths.isNotEmpty()) 1 else JSONObject.NULL)
        json.put("EMIAmount", form.emiAmount ?: "")
        json.put("IsApprovedRejected", if (loanOutcome == "Approved") 1 else 2)

        // ✅ These two go only if shgId == 1
        json.put("DidYouTakeAnyLoanForSolarInstallation", JSONObject.NULL)
        json.put("FromFhereDidYouTakeTheLoan", JSONObject.NULL)
        json.put("LoanAmountDisbursed", form.LoanAmountDisbursed)

        return json
    }

    private fun putAllLoanFieldsNull(json: JSONObject) {
        val keys = listOf(
            "SolarSolutionOther", "Getloan", "Getloan_Other", "ActiveLoan", "UnpaidAmount",
            "SHGMeetingsPresent", "LoanSHGPreviously", "LoanPurpose", "SHGTaken", "shgLoanSource",
            "SHGFold", "IdentificationId", "LoanAmount", "LoanProcessDate", "LoanDisbursementDate",
            "ApplicationRejected", "ApplicationRejected_Other", "EMIDuration", "EMIDuration_Type",
            "EMIAmount", "IsApprovedRejected", "EMIMonthDuration", "CreditP_EstimatedMonthlyIncome",
            "LoanSanctionAmount", "LoanSanctionDate", "RateofInterest",
            "DidYouTakeAnyLoanForSolarInstallation", "FromFhereDidYouTakeTheLoan"
        )
        keys.forEach { json.put(it, JSONObject.NULL) }
    }


    private fun disableAllFieldsIfExported() {
        // Disable EditTexts
        binding.editLoanSourceOther.isEnabled = false
        binding.editUnpaidAmount.isEnabled = false
        binding.editLoanPurpose.isEnabled = false
        binding.editLoanAmount.isEnabled = false
        binding.editLoanInitiationDate.isEnabled = false
        binding.editEstimatedIncome.isEnabled = false
        binding.editSanctionAmount.isEnabled = false
        binding.editSanctionDate.isEnabled = false
        binding.editRateOfInterest.isEnabled = false
        binding.editDisbursementDate.isEnabled = false
        binding.editOtherRejectedReason.isEnabled = false
        binding.editEmiDurationMonths.isEnabled = false
        binding.editEmiAmount.isEnabled = false

        // Disable Spinners
        binding.spinnerPurchaseMode.isEnabled = false
        binding.spinnerLoanSourceNoShg.isEnabled = false
        binding.spinnerLoanSource.isEnabled = false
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
        binding.editEstimatedIncome.setText("")
        binding.editSanctionAmount.setText("")
        binding.editSanctionDate.setText("")
        binding.editRateOfInterest.setText("")
        findViewById<EditText>(R.id.editDisbursementDate).setText("")
        findViewById<EditText>(R.id.editOtherRejectedReason).setText("")
        binding.editEmiDurationMonths.setText("")
        findViewById<EditText>(R.id.editEmiAmount).setText("")

        // Reset Spinners (skip spinnerPurchaseMode)
        binding.spinnerLoanSource.setSelection(0)
        findViewById<Spinner>(R.id.spinnerSHGLoanSource).setSelection(0)
        findViewById<Spinner>(R.id.spinnerRejectedReason).setSelection(0)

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
        binding.shgOnlyQuestions.visibility = View.GONE
        findViewById<TextInputLayout>(R.id.layoutLoanPurpose).visibility = View.GONE
        findViewById<TextView>(R.id.textLoanSource).visibility = View.GONE
        findViewById<Spinner>(R.id.spinnerSHGLoanSource).visibility = View.GONE
        findViewById<TextInputLayout>(R.id.layoutDisbursementDate).visibility = View.GONE
        findViewById<LinearLayout>(R.id.layoutRejectedReason).visibility = View.GONE
        findViewById<TextInputLayout>(R.id.layoutOtherReason).visibility = View.GONE
    }

}