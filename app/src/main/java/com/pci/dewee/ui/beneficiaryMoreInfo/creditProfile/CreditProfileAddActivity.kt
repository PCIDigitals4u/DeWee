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
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.*
import androidx.core.view.updateLayoutParams
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.textfield.TextInputLayout
import com.pci.dewee.R
import com.pci.dewee.databinding.LayoutCreditProfileBinding
import com.pci.dewee.ui.beneficiaryMoreInfo.installingAndCommisiong.InstallationLabels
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

    var uuid = ""
    var shgLoanShoucenoShg = ""

    private companion object {
        const val MAX_UNPAID_AMOUNT = 1_000_000L      // ₹10,00,000
        const val MAX_INITIATION_BACK_YEARS = 2       // initiation date max 2 saal peeche
        const val CASH_MODE = "Pay full cash / online transfer"
        const val LOAN_MODE = "Get a loan"
        const val EXCHANGE_MODE = "Exchange"
        const val OTHER_MODE = "Other"
        const val SHG_SOURCE = "SHG"
        const val DATE_FORMAT = "yyyy-MM-dd"
        /** Upload JSON key — backend team se confirm karo */
        const val KEY_TOTAL_CAPITAL = "TotalCapitalRequirement"
        const val LABELS_TOKEN =
            "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg=="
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

        // Keyboard fix: edge-to-edge (setDecorFitsSystemWindows=false) me adjustResize apne aap
        // kaam nahi karta, isliye keyboard field ko dhak leta tha (Loan Amount, Rate, EMI).
        // Ab ScrollView ka bottom = keyboard (ya nav bar) ki height, aur top = status bar.
        // ScrollView chhota hote hi focused field apne aap upar scroll ho jaata hai.
        @Suppress("DEPRECATION")
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            binding.mainLayout.setPadding(0, bars.top, 0, 0)
            view.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                bottomMargin = maxOf(ime.bottom, bars.bottom)
            }
            if (insets.isVisible(WindowInsetsCompat.Type.ime())) {
                // layout pass (naya margin) ke baad scroll karo
                view.postDelayed({ scrollFocusedIntoView() }, 150)
            }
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
        // EMI Monthly Duration: sirf 3 digit
        binding.editEmiDurationMonths.filters = arrayOf(InputFilter.LengthFilter(3))
        // Rate of interest: max 5 characters (0.3, 12.56, 100), 0-100, max 2 decimal
        binding.editRateOfInterest.filters = arrayOf(
            InputFilter.LengthFilter(5),
            rateOfInterestFilter()
        )

        if (shgId == "1") {
            binding.textIsMember.text = "Member of SHG : Yes"
            binding.textIsMember.setTextColor(ContextCompat.getColor(this, R.color.green))
        } else {
            binding.textIsMember.text = "Member of SHG : No"
            binding.textIsMember.setTextColor(ContextCompat.getColor(this, R.color.red_logout))
        }
        loadLanguageAndLabels()
        binding.mainLayoutFull.visibility = View.VISIBLE
        binding.layoutLoanSection.visibility = View.GONE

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

                    // Common sawal (Estimated Monthly Income, Identification, Total Capital)
                    // mode badalne par bane rehte hain; baaki sab reset hota hai
                    val keepIncome = previousLabel.isNotEmpty() &&
                            previousLabel != "--select--" && label != "--select--"
                    val savedIncome = binding.editEstimatedIncome.text.toString()
                    val savedCapital = binding.editTotalCapital.text.toString()
                    val savedPan = binding.checkboxPan.isChecked
                    val savedAadhaar = binding.checkboxAadhaar.isChecked
                    val savedBank = binding.checkboxBankAccount.isChecked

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
                    previousLabel = label
                    if (keepIncome) {
                        binding.editEstimatedIncome.setText(savedIncome)
                        binding.editTotalCapital.setText(savedCapital)
                        binding.checkboxPan.isChecked = savedPan
                        binding.checkboxAadhaar.isChecked = savedAadhaar
                        binding.checkboxBankAccount.isChecked = savedBank
                    }

                    applyPurchaseModeVisibility(label)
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
        binding.radioActiveLoan.setOnCheckedChangeListener { _, checkedId ->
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

        // Loan outcome: Approved -> loan/EMI fields dikhao; Rejected -> sab hide + clear
        binding.radioLoanOutcome.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.loanApproved -> {
                    binding.approvedSection.visibility = View.VISIBLE
                    binding.layoutRejectedReason.visibility = View.GONE
                    binding.spinnerRejectedReason.setSelection(0)
                }

                R.id.loanRejected -> {
                    binding.approvedSection.visibility = View.GONE
                    clearApprovedFields()
                    binding.layoutRejectedReason.visibility = View.VISIBLE
                }

                else -> binding.approvedSection.visibility = View.GONE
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

        // Date rule: Initiation >= Sanction >= Disbursement, future date hamesha disable

        // Loan Process Initiation Date: future nahi, aaj se max 2 saal peeche tak
        binding.editLoanInitiationDate.setOnClickListener {
            showDatePicker(binding.editLoanInitiationDate, minMillis = initiationMinMillis()) {
                val init = parseDate(binding.editLoanInitiationDate.text.toString())
                val sanction = parseDate(binding.editSanctionDate.text.toString())
                if (init != null && sanction != null && sanction.before(init)) {
                    binding.editSanctionDate.setText("")
                    binding.editDisbursementDate.setText("")
                    showToast("Sanction and disbursement dates cleared. Sanction date cannot be before initiation date.")
                }
            }
        }

        // Loan Sanction Date: Initiation Date se aage nahi (aur future nahi)
        binding.editSanctionDate.setOnClickListener {
            val init = parseDate(binding.editLoanInitiationDate.text.toString())
            if (init == null) {
                showToast("Please select Loan Process Initiation Date first.")
            } else {
                showDatePicker(binding.editSanctionDate, minMillis = init.time) {
                    val sanction = parseDate(binding.editSanctionDate.text.toString())
                    val disb = parseDate(binding.editDisbursementDate.text.toString())
                    if (sanction != null && disb != null && disb.before(sanction)) {
                        binding.editDisbursementDate.setText("")
                        showToast("Disbursement date cleared. It cannot be before the sanction date.")
                    }
                }
            }
        }

        // Loan Disbursement Date: Sanction Date se aage nahi (aur future nahi)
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
                val emiAmount = s.toString().toLongOrNull() ?: 0L
                val loanAmount = binding.editLoanAmount.text.toString().toLongOrNull() ?: 0L

                if (emiAmount > loanAmount) {
                    showToast("EMI Amount can't be more than Loan Amount Required")
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        // Loan Amount Disbursed <= Sanction Amount aur <= Loan Amount Required.
        // Sanction Amount bhi Loan Amount Required se zyada nahi ho sakta.
        // Teeno me se koi bhi badle to turant check karke us field par warning dikhao.
        val amountLimitWatcher = object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                binding.editSanctionAmount.error = sanctionLimitError()
                val error = disbursedLimitError()
                binding.editLoanAmountDisbursed.error = error
                if (error != null && binding.editLoanAmountDisbursed.hasFocus()) showToast(error)
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        }
        binding.editLoanAmountDisbursed.addTextChangedListener(amountLimitWatcher)
        binding.editSanctionAmount.addTextChangedListener(amountLimitWatcher)
        binding.editLoanAmount.addTextChangedListener(amountLimitWatcher)
        getVersion()

    }

    // ─────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────

    /** Login wale user ki language me labels: pehle phone se, phir API se. */
    private fun loadLanguageAndLabels() {
        lifecycleScope.launch {
            val userLanguage = repository.getUser()?.Language
            val language = InstallationLabels.toApiLanguage(userLanguage)
            Log.d("INSTALL_LABELS", "Credit: user language='$userLanguage' -> $language")
            // Dropdown: sirf login wali language, badal nahi sakte
            binding.spinnerLanguage.adapter = ArrayAdapter(
                this@CreditProfileAddActivity, android.R.layout.simple_spinner_item, listOf(language)
            )
            binding.spinnerLanguage.isEnabled = false
            applyLabels(InstallationLabels.loadLocal(applicationContext, language))
            if (NetworkUtils.isNetworkAvailable(this@CreditProfileAddActivity)) {
                InstallationLabels.fetch(applicationContext, LABELS_TOKEN, language)
                    ?.let { applyLabels(it) }
            }
        }
    }

    /** Questions par API ke labels ("English / Hindi"). Key na mile to XML wala English text rehta hai. */
    private fun applyLabels(labels: Map<String, String>) {
        fun set(view: TextView, key: String, suffix: String = "") {
            labels[key]?.let { view.text = it + suffix }
        }
        // Input box ka hint (UI wahi, sirf text badalta hai)
        fun setHint(edit: View, key: String, suffix: String = "") {
            val label = labels[key] ?: return
            generateSequence(edit.parent) { it.parent }
                .filterIsInstance<TextInputLayout>().firstOrNull()?.hint = label + suffix
        }
        with(binding) {
            set(labelLanguage, "Language")
            // Title: sirf user ki language (dono likhne par version number par chadh jata hai)
            labels["Section4th"]?.substringAfter(" / ", "")?.takeIf { it.isNotBlank() }
                ?.let { textView3.text = it }
            set(labelCreditProfile, "Section4th")
            set(labelSolarSolution, "SolarSolution")
            setHint(editOtherPurchaseModee, "SolarSolutionOther")
            setHint(editEstimatedIncome, "CreditP_EstimatedMonthlyIncome", " (₹)")
            set(labelGetloan, "Getloan")
            setHint(editLoanSourceOther, "Getloan_Other")
            set(labelActiveLoan, "ActiveLoan")
            setHint(editUnpaidAmount, "UnpaidAmount", " (max ₹10,00,000)")
            set(labelShgMeetings, "SHGMeetingsPresent")
            set(labelLoanShgPreviously, "LoanSHGPreviously")
            setHint(editLoanPurpose, "LoanPurpose")
            set(labelShgTaken, "SHGTaken")
            set(textLoanSource, "shgLoanSourcetitle")
            set(labelShgFold, "SHGFold")
            set(labelIdentification, "IdentificationId")
            setHint(editTotalCapital, "TotalCapitalRequirement", " (₹)")
            setHint(editLoanAmount, "LoanAmount")
            setHint(editLoanInitiationDate, "LoanProcessDate")
            setHint(editOtherRejectedReason, "ApplicationRejected_Other")
            setHint(editSanctionDate, "LoanSanctionDate")
            setHint(editSanctionAmount, "LoanSanctionAmount", " (₹)")
            setHint(editDisbursementDate, "LoanDisbursementDate")
            setHint(editLoanAmountDisbursed, "LoanAmountDisbursed")
            set(labelEmiMonths, "EMIMonthDuration", " (in months)")
            setHint(editRateOfInterest, "RateofInterest", " (% per annum)")
            set(labelEmiAmount, "EMIAmount", " (₹)")
            set(labelLoanForSolar, "DidYouTakeAnyLoanForSolarInstallation")
            set(textLoanSourceLabel, "FromWhereDidYouTakeTheLoan")

            listOf(activeLoanYes, attendYes, prevLoanYes, shgLoanYes, needSupportYes, radioLoanYes)
                .forEach { set(it, "Yes") }
            listOf(activeLoanNo, attendNo, prevLoanNo, shgLoanNo, needSupportNo, radioLoanNo)
                .forEach { set(it, "No") }

            // API label ke ant me " :" hai: "Member of SHG : / ... :" -> "Member of SHG / ... : Yes / हाँ"
            val member = labels["AreYouAMemberofSHG"]?.replace(Regex("\\s*:"), "")
            val answer = labels[if (shgId == "1") "Yes" else "No"]
            if (member != null && answer != null) textIsMember.text = "$member : $answer"
        }
    }

    /** Keyboard khulne par focused field (+ uska hint/error) ScrollView me dikhne layak upar le aao. */
    private fun scrollFocusedIntoView() {
        val focused = currentFocus ?: return
        val scroll = binding.root as? ScrollView ?: return
        val rect = Rect()
        focused.getDrawingRect(rect)
        scroll.offsetDescendantRectToMyCoords(focused, rect)
        val extra = (48 * resources.displayMetrics.density).toInt() // error text ke liye jagah
        val visibleBottom = scroll.scrollY + scroll.height
        if (rect.bottom + extra > visibleBottom) {
            scroll.smoothScrollTo(0, rect.bottom + extra - scroll.height)
        } else if (rect.top < scroll.scrollY) {
            scroll.smoothScrollTo(0, maxOf(0, rect.top - extra))
        }
    }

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

    /** Future date hamesha disable; maxMillis se aur tight limit lag sakti hai; min optional */
    private fun showDatePicker(
        target: EditText,
        minMillis: Long? = null,
        maxMillis: Long = System.currentTimeMillis(),
        onPicked: (() -> Unit)? = null
    ) {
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
        datePicker.datePicker.maxDate = minOf(maxMillis, System.currentTimeMillis())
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

    /** Rate of interest: point se pehle max 2 digit, point ke baad max 2 digit (ex: 0.3, 12.56) */
    private fun rateOfInterestFilter() =
        InputFilter { source, start, end, dest, dstart, dend ->
            val newText = dest.toString().substring(0, dstart) +
                    source.subSequence(start, end) +
                    dest.toString().substring(dend)
            if (newText.isEmpty() || Regex("^\\d{1,2}(\\.\\d{0,2})?$").matches(newText)) null else ""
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

    /**
     * Purchase mode ke hisaab se kya dikhega:
     *  - Get a loan : saare loan fields (+ Approved hone par sanction..EMI section)
     *  - Other      : "specify" field + common sawal, baaki sab hide
     *  - Cash / Exchange : sirf common sawal
     *  Common sawal (har mode): Estimated Monthly Income, Identification checklist,
     *  Total Capital requirement of the DRE solution
     */
    private fun applyPurchaseModeVisibility(label: String) {
        val hasMode = label.isNotEmpty() && label != "--select--"

        // creditProfileSection me Estimated Monthly Income hai
        binding.creditProfileSection.visibility = if (hasMode) View.VISIBLE else View.GONE
        // Identification + Total Capital: har mode me
        binding.identificationSection.visibility = if (hasMode) View.VISIBLE else View.GONE

        if (label == OTHER_MODE) {
            binding.otherPurchaseInputLayoutt.visibility = View.VISIBLE
        } else {
            binding.otherPurchaseInputLayoutt.visibility = View.GONE
            binding.editOtherPurchaseModee.setText("")
        }

        if (label == LOAN_MODE) {
            showLoanRelatedQuestions()
        } else {
            hideLoanRelatedQuestions()
            binding.approvedSection.visibility = View.GONE
            clearApprovedFields()
        }
        updateLoanAmountDisbursedVisibility()
    }

    /** Approved section ke saare fields saaf karo (Reject / mode change par) */
    private fun clearApprovedFields() {
        binding.editSanctionDate.setText("")
        binding.editSanctionAmount.setText("")
        binding.editDisbursementDate.setText("")
        binding.editLoanAmountDisbursed.setText("")
        binding.editEmiDurationMonths.setText("")
        binding.editRateOfInterest.setText("")
        binding.editEmiAmount.setText("")
    }

    // Common function to decide visibility
    fun updateLoanAmountDisbursedVisibility() {
        binding.loanAmountDisbursedInputLayout.visibility =
            if (purchaseModeLabel() == LOAN_MODE) View.VISIBLE else View.GONE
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
    // Validation (field ka naam message me, screen ke order me)
    // ─────────────────────────────────────────────────────────────

    /** Field par error + focus + toast; hamesha false return karta hai */
    private fun fieldError(edit: EditText, message: String): Boolean {
        edit.error = message
        edit.requestFocus()
        showToast(message)
        return false
    }

    private fun validateForm(): Boolean = validateShgMemberForm()

    private fun validateShgMemberForm(): Boolean {
        val purchaseMode = purchaseModeLabel()
        if (purchaseMode == "--select--" || purchaseMode.isEmpty()) {
            showToast("Please select how you plan to buy the solar solution.")
            return false
        }
        if (purchaseMode == OTHER_MODE &&
            binding.editOtherPurchaseModee.text.toString().trim().isEmpty()
        ) {
            return fieldError(
                binding.editOtherPurchaseModee,
                "Please specify how you plan to buy the solar solution."
            )
        }

        // Estimated Monthly Income: har mode me mandatory
        val income = binding.editEstimatedIncome.text.toString().trim().toLongOrNull()
        if (income == null || income <= 0) {
            return fieldError(binding.editEstimatedIncome, "Please enter estimated monthly income.")
        }

        // Cash / Exchange / Other: Identification (optional checklist) + Total Capital, yahin khatam
        if (purchaseMode != LOAN_MODE) return validateTotalCapital()

        // B: Loan source
        val loanSource = binding.spinnerLoanSource.selectedItem?.toString()?.trim()
        if (loanSource == "--select--" || loanSource.isNullOrEmpty()) {
            showToast("Please select where you'll get the loan from.")
            return false
        }
        if (loanSource.equals("Other", ignoreCase = true)) {
            if (binding.editLoanSourceOther.text.toString().trim().isEmpty()) {
                return fieldError(binding.editLoanSourceOther, "Please specify the other loan source.")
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
                return fieldError(binding.editUnpaidAmount, "Please enter the unpaid loan amount.")
            }
            val unpaidValue = unpaid.toLongOrNull()
            if (unpaidValue == null || unpaidValue > MAX_UNPAID_AMOUNT) {
                return fieldError(binding.editUnpaidAmount, "Unpaid amount cannot exceed ₹10,00,000.")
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
                return fieldError(binding.editLoanPurpose, "Please enter the purpose of the previous loan.")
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

        // H1: Total Capital requirement of the DRE solution
        if (!validateTotalCapital()) return false

        // I: Loan Amount Required
        val loanAmountText = binding.editLoanAmount.text.toString().trim()
        if (loanAmountText.isEmpty()) {
            return fieldError(binding.editLoanAmount, "Please enter Loan Amount Required.")
        } else if (loanAmountText.length < 4) {
            return fieldError(binding.editLoanAmount, "Loan Amount Required must be at least 4 digits.")
        }

        // J: Initiation Date (max 2 saal peeche, future nahi)
        val initiationText = binding.editLoanInitiationDate.text.toString().trim()
        if (initiationText.isEmpty()) {
            return fieldError(binding.editLoanInitiationDate, "Please enter Loan Process Initiation Date.")
        }
        val initiation = parseDate(initiationText)
        if (initiation == null ||
            initiation.time < initiationMinMillis() ||
            initiation.time > System.currentTimeMillis()
        ) {
            return fieldError(
                binding.editLoanInitiationDate,
                "Loan Process Initiation Date can be at most 2 years back and cannot be in the future."
            )
        }

        // K: Loan outcome (mandatory)
        val outcomeId = binding.radioLoanOutcome.checkedRadioButtonId
        val approved = outcomeId == R.id.loanApproved
        val rejected = outcomeId == R.id.loanRejected
        if (!approved && !rejected) {
            showToast("Please select loan outcome (Approved / Rejected).")
            return false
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
                return fieldError(binding.editOtherRejectedReason, "Please specify the rejection reason.")
            }
            return true   // Reject: loan / EMI fields screen par hain hi nahi
        }

        // ── Approved: screen ke order me ──

        // 1. Loan Sanction Date (<= Initiation Date)
        val sanction = parseDate(binding.editSanctionDate.text.toString())
            ?: return fieldError(binding.editSanctionDate, "Please select Loan Sanction Date.")
        if (sanction.before(initiation)) {
            return fieldError(
                binding.editSanctionDate,
                "Loan Sanction Date cannot be before Loan Process Initiation Date."
            )
        }
        if (sanction.time > System.currentTimeMillis()) {
            return fieldError(binding.editSanctionDate, "Loan Sanction Date cannot be in the future.")
        }

        // 2. Loan Sanction Amount
        val sanctionAmountText = binding.editSanctionAmount.text.toString().trim()
        if (sanctionAmountText.isEmpty()) {
            return fieldError(binding.editSanctionAmount, "Please enter Loan Sanction Amount.")
        } else if (sanctionAmountText.length < 4) {
            return fieldError(binding.editSanctionAmount, "Loan Sanction Amount must be at least 4 digits.")
        }
        sanctionLimitError()?.let { return fieldError(binding.editSanctionAmount, it) }

        // 3. Loan Disbursement Date (<= Sanction Date)
        val disbursement = parseDate(binding.editDisbursementDate.text.toString())
            ?: return fieldError(binding.editDisbursementDate, "Please select Loan Disbursement Date.")
        if (disbursement.before(sanction)) {
            return fieldError(
                binding.editDisbursementDate,
                "Loan Disbursement Date cannot be before Loan Sanction Date."
            )
        }
        if (disbursement.time > System.currentTimeMillis()) {
            return fieldError(binding.editDisbursementDate, "Loan Disbursement Date cannot be in the future.")
        }

        // 4. Loan Amount Disbursed
        if (binding.loanAmountDisbursedInputLayout.isVisible) {
            if (!validateDisbursedAmount()) return false
        }

        // 5. EMI Monthly Duration (months, 1-999)
        val monthsText = binding.editEmiDurationMonths.text.toString().trim()
        if (monthsText.isEmpty()) {
            return fieldError(binding.editEmiDurationMonths, "Please enter EMI Monthly Duration (in months).")
        }
        val months = monthsText.toIntOrNull() ?: 0
        if (months < 1 || monthsText.length > 3) {
            return fieldError(
                binding.editEmiDurationMonths,
                "EMI Monthly Duration must be between 1 and 999 months."
            )
        }

        // 6. Rate of Interest
        val rate = binding.editRateOfInterest.text.toString().trim().toDoubleOrNull()
        if (rate == null || rate <= 0.0 || rate >= 100.0) {
            return fieldError(
                binding.editRateOfInterest,
                "Please enter a valid Rate of Interest (up to 2 digits before and 2 after the point, e.g. 12.56)."
            )
        }

        // 7. EMI Amount
        val emiText = binding.editEmiAmount.text.toString().trim()
        if (emiText.isEmpty()) {
            return fieldError(binding.editEmiAmount, "Please enter EMI Amount.")
        }
        // Long: 10 digit amount Int me overflow ho jaata tha (toIntOrNull -> null -> 0)
        val emiAmount = emiText.toLongOrNull() ?: 0L
        val loanAmount = loanAmountText.toLongOrNull() ?: 0L
        if (emiAmount > loanAmount) {
            return fieldError(
                binding.editEmiAmount,
                "EMI Amount can't be more than Loan Amount Required."
            )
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
        val edit = binding.editLoanAmountDisbursed
        val text = edit.text.toString().trim()
        return when {
            text.isEmpty() -> fieldError(edit, "Please enter Loan Amount Disbursed.")
            text.length < 4 -> fieldError(edit, "Loan Amount Disbursed must be at least 4 digits.")
            text.length > 10 -> fieldError(edit, "Loan Amount Disbursed cannot exceed 10 digits.")
            else -> disbursedLimitError()?.let { fieldError(edit, it) } ?: true
        }
    }

    /** Sanction Amount, Loan Amount Required se zyada nahi ho sakta. Khaali field ka check skip. */
    private fun sanctionLimitError(): String? {
        val sanctioned = binding.editSanctionAmount.text.toString().trim().toLongOrNull()
            ?: return null
        val required = binding.editLoanAmount.text.toString().trim().toLongOrNull() ?: return null
        return if (sanctioned > required)
            "Loan Sanction Amount cannot be more than Loan Amount Required." else null
    }

    /**
     * Disbursed amount Sanction Amount aur Loan Amount Required se zyada nahi ho sakta.
     * Jo field khaali hai uska check skip hota hai (wo apni validation me pakda jaata hai).
     */
    private fun disbursedLimitError(): String? {
        val disbursed = binding.editLoanAmountDisbursed.text.toString().trim().toDoubleOrNull()
            ?: return null
        val sanctioned = binding.editSanctionAmount.text.toString().trim().toDoubleOrNull()
        val required = binding.editLoanAmount.text.toString().trim().toDoubleOrNull()
        return when {
            sanctioned != null && disbursed > sanctioned ->
                "Loan Amount Disbursed cannot be more than Loan Sanction Amount."
            required != null && disbursed > required ->
                "Loan Amount Disbursed cannot be more than Loan Amount Required."
            else -> null
        }
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    // Loan wale sawal (Get a loan). Approved section alag se radioLoanOutcome se control hota hai
    private fun showLoanRelatedQuestions() {
        binding.hidunhideTop.visibility = View.VISIBLE
        binding.hidunhideLoanDetails.visibility = View.VISIBLE
    }

    private fun hideLoanRelatedQuestions() {
        binding.hidunhideTop.visibility = View.GONE
        binding.hidunhideLoanDetails.visibility = View.GONE
    }

    /** Total Capital requirement of the DRE solution: har mode me mandatory, > 0 */
    private fun validateTotalCapital(): Boolean {
        val text = binding.editTotalCapital.text.toString().trim()
        if (text.isEmpty()) {
            return fieldError(binding.editTotalCapital, "Please enter Total Capital requirement of the DRE solution.")
        }
        val value = text.toLongOrNull()
        if (value == null || value <= 0) {
            return fieldError(binding.editTotalCapital, "Please enter a valid Total Capital requirement of the DRE solution.")
        }
        return true
    }

    private fun selectedDocuments(): String {
        val docs = mutableListOf<String>()
        if (binding.checkboxPan.isChecked) docs.add("PAN Card")
        if (binding.checkboxAadhaar.isChecked) docs.add("Aadhaar Card")
        if (binding.checkboxBankAccount.isChecked) docs.add("Bank Account")
        return docs.joinToString(separator = ",")
    }

    // ─────────────────────────────────────────────────────────────
    // Build form (save aur upload dono yahi use karte hain)
    // ─────────────────────────────────────────────────────────────

    private fun buildForm(): CreditProfileEntity {
        val beneficiaryId = beneficiaryuuid
        val recordDateTime =
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

        val mode = purchaseModeLabel()

        // ── Cash / Exchange / Other: loan ke sawal nahi, sirf Estimated Monthly Income ──
        if (mode == CASH_MODE || mode == EXCHANGE_MODE || mode == OTHER_MODE) {
            return CreditProfileEntity(
                uuid = uuid,
                purchaseMode = mode,
                purchaseModeOther = if (mode == OTHER_MODE)
                    binding.editOtherPurchaseModee.text.toString().trim() else null,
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
                document = selectedDocuments(),
                TotalCapitalRequirement = binding.editTotalCapital.text.toString().trim(),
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
                LoanAmountDisbursed = "",
                estimatedMonthlyIncome = binding.editEstimatedIncome.text.toString().trim(),
                loanSanctionAmount = "",
                loanSanctionDate = "",
                rateOfInterest = ""
            )
        }

        // ── Get a loan ──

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
        // Sanction..EMI fields sirf Approved me jaate hain
        val isApproved = loanOutcomeText == "Approved"

        return CreditProfileEntity(
            uuid = uuid,
            purchaseMode = mode,
            purchaseModeOther = null,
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
            document = selectedDocuments(),
            TotalCapitalRequirement = binding.editTotalCapital.text.toString().trim(),
            loanAmount = binding.editLoanAmount.text.toString(),
            initiationDate = binding.editLoanInitiationDate.text.toString(),
            disbursementDate = if (isApproved) binding.editDisbursementDate.text.toString() else "",
            loanOutcome = loanOutcomeText,
            applicationRejectedReason = rejectedReason,
            rejectionReasonOther = binding.editOtherRejectedReason.text.toString(),
            emiDuration = if (isApproved) binding.editEmiDurationMonths.text.toString().trim() else "",   // number of months
            emiAmount = if (isApproved) binding.editEmiAmount.text.toString() else "",
            beneficiaryId = beneficiaryId,
            isExported = 0,
            recordDateTime = recordDateTime,
            AreYouAMemberofSHG = shgId,
            DidYouTakeAnyLoanForSolarInstallation = "",
            FromWhereDidYouTakeTheLoan = "",
            LoanAmountDisbursed = if (isApproved) binding.editLoanAmountDisbursed.text.toString().trim() else "",
            estimatedMonthlyIncome = binding.editEstimatedIncome.text.toString().trim(),
            loanSanctionAmount = if (isApproved) binding.editSanctionAmount.text.toString().trim() else "",
            loanSanctionDate = if (isApproved) binding.editSanctionDate.text.toString().trim() else "",
            rateOfInterest = if (isApproved) binding.editRateOfInterest.text.toString().trim() else ""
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

        // Purane draft me hata hua option ("...or Get a loan") ho to spinner "--select--" par rahega
        setSpinnerSelection(binding.spinnerPurchaseMode, form.purchaseMode)

        // Common sawal har mode me populate hote hain: Income, Identification, Total Capital
        binding.editEstimatedIncome.setText(form.estimatedMonthlyIncome)
        binding.editTotalCapital.setText(form.TotalCapitalRequirement.orEmpty())
        val documentsList = form.document.split(",").map { it.trim() }
        binding.checkboxPan.isChecked = documentsList.contains("PAN Card")
        binding.checkboxAadhaar.isChecked = documentsList.contains("Aadhaar Card")
        binding.checkboxBankAccount.isChecked = documentsList.contains("Bank Account")

        // Other: "specify" text
        if (form.purchaseMode == OTHER_MODE) {
            binding.editOtherPurchaseModee.setText(form.purchaseModeOther)
        }

        // Baaki sab fields sirf Get a loan me hote hain
        if (form.purchaseMode == LOAN_MODE) {
            // Loan source set karne par listener SHG sawalon ko dikha/chhupa deta hai
            setSpinnerSelection(binding.spinnerLoanSource, form.loanSource)
            setSpinnerSelection(binding.spinnerRejectedReason, form.applicationRejectedReason)

            // EMI duration ab sirf number (months). Purane records me "Months"/"Weeks" text tha -> ignore
            binding.editEmiDurationMonths.setText(form.emiDuration?.filter { it.isDigit() }.orEmpty())

            binding.editLoanSourceOther.setText(form.loanSourceOther.toString())
            binding.editUnpaidAmount.setText(form.unpaidAmount)
            binding.editLoanPurpose.setText(form.loanPurpose)
            binding.editLoanAmount.setText(form.loanAmount)
            binding.editLoanInitiationDate.setText(form.initiationDate)
            binding.editSanctionAmount.setText(form.loanSanctionAmount)
            binding.editSanctionDate.setText(form.loanSanctionDate)
            binding.editRateOfInterest.setText(form.rateOfInterest)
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

            // Outcome check hone par listener approvedSection dikha/chhupa deta hai
            when (form.loanOutcome) {
                "Approved" -> binding.radioLoanOutcome.check(R.id.loanApproved)
                "Rejected" -> binding.radioLoanOutcome.check(R.id.loanRejected)
                else -> binding.radioLoanOutcome.clearCheck()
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

        // Total Capital requirement of the DRE solution: har mode me jaata hai
        // TODO(API): server ka exact key naam confirm karo
        val totalCapital = form.TotalCapitalRequirement?.trim().orEmpty()

        // Cash (1) / Exchange (4) / Other (5): loan fields null; Income, Identification, Total Capital jaate hain
        if (solarSolutionId == 1 || solarSolutionId == 4 || solarSolutionId == 5) {
            putAllLoanFieldsNull(json)
            if (solarSolutionId == 5) {
                json.put("SolarSolutionOther", form.purchaseModeOther)
            }
            json.put("CreditP_EstimatedMonthlyIncome", form.estimatedMonthlyIncome)
            json.put("IdentificationId", documentIdsCsv)
            json.put(KEY_TOTAL_CAPITAL, if (totalCapital.isNotEmpty()) totalCapital else JSONObject.NULL)
            return json
        }

        // ✅ Continue with normal data: Get a loan (2)
        json.put("SolarSolutionOther", JSONObject.NULL)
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
        json.put(KEY_TOTAL_CAPITAL, if (totalCapital.isNotEmpty()) totalCapital else JSONObject.NULL)
        json.put("LoanAmount", form.loanAmount)
        json.put("LoanProcessDate", form.initiationDate)
        // Credit profile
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
            "DidYouTakeAnyLoanForSolarInstallation", "FromFhereDidYouTakeTheLoan",
            KEY_TOTAL_CAPITAL
        )
        keys.forEach { json.put(it, JSONObject.NULL) }
    }


    private fun disableAllFieldsIfExported() {
        // Disable EditTexts
        binding.editEstimatedIncome.isEnabled = false
        binding.editTotalCapital.isEnabled = false
        binding.editOtherPurchaseModee.isEnabled = false
        binding.editLoanSourceOther.isEnabled = false
        binding.editUnpaidAmount.isEnabled = false
        binding.editLoanPurpose.isEnabled = false
        binding.editLoanAmount.isEnabled = false
        binding.editLoanInitiationDate.isEnabled = false
        binding.editSanctionDate.isEnabled = false
        binding.editSanctionAmount.isEnabled = false
        binding.editDisbursementDate.isEnabled = false
        binding.editLoanAmountDisbursed.isEnabled = false
        binding.editEmiDurationMonths.isEnabled = false
        binding.editRateOfInterest.isEnabled = false
        binding.editEmiAmount.isEnabled = false
        binding.editOtherRejectedReason.isEnabled = false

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
        binding.editLoanPurpose.setText("")
        binding.editLoanAmount.setText("")
        binding.editLoanInitiationDate.setText("")
        binding.editEstimatedIncome.setText("")
        binding.editTotalCapital.setText("")
        binding.editOtherRejectedReason.setText("")
        // Sanction date/amount, disbursement date, disbursed amount, EMI months, rate, EMI amount
        clearApprovedFields()

        // Reset Spinners (skip spinnerPurchaseMode)
        binding.spinnerLoanSource.setSelection(0)
        binding.spinnerSHGLoanSource.setSelection(0)
        binding.spinnerRejectedReason.setSelection(0)

        // Reset RadioGroups
        binding.radioActiveLoan.clearCheck()
        binding.radioAttendMeetings.clearCheck()
        binding.radioPreviousLoan.clearCheck()
        binding.radioSHGActiveLoan.clearCheck()
        binding.radioNeedSupport.clearCheck()
        binding.radioLoanOutcome.clearCheck()

        // Reset Checkboxes
        binding.checkboxPan.isChecked = false
        binding.checkboxAadhaar.isChecked = false
        binding.checkboxBankAccount.isChecked = false

        // Reset visibility
        binding.otherPurchaseInputLayoutt.visibility = View.GONE
        binding.loanSourceOtherInputLayout.visibility = View.GONE
        binding.shgOnlyQuestions.visibility = View.GONE
        binding.layoutLoanPurpose.visibility = View.GONE
        binding.textLoanSource.visibility = View.GONE
        binding.spinnerSHGLoanSource.visibility = View.GONE
        binding.approvedSection.visibility = View.GONE
        binding.layoutRejectedReason.visibility = View.GONE
        binding.layoutOtherReason.visibility = View.GONE
    }

}