package com.pci.dewee.ui.beneficiaryMoreInfo.energyRequirenment

import android.app.AlertDialog
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.textfield.TextInputLayout
import com.pci.dewee.databinding.LayoutEnergyRequirnmentBinding
import com.pci.dewee.ui.beneficiaryMoreInfo.installingAndCommisiong.InstallationLabels
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.utill.ApiException
import com.pci.dewee.utill.DialogUtilNew
import com.pci.dewee.utill.NetworkUtils
import com.pci.dewee.utill.NoInternetException
import com.pci.dewee.utill.toast
import com.pixplicity.easyprefs.library.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class EnergyRequirnmentForm : AppCompatActivity() {

    private lateinit var binding: LayoutEnergyRequirnmentBinding

    // Dropdown/Spinner options
    private val assessmentOptions = listOf(
        "--select--",
        "Field Officer",
        "Field Supervisor",
        "Vendor Technician",
        "OJAS Engineer",
        "Other"
    )
    var beneficiaryuuid = ""
    var uuid = ""

    private lateinit var repository: Repository
    private lateinit var appDatabase: AppDatabase

    private companion object {
        const val LABELS_TOKEN =
            "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg=="
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = LayoutEnergyRequirnmentBinding.inflate(layoutInflater)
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
        uuid = UUID.randomUUID().toString()
        beneficiaryuuid = intent.getStringExtra("beneficiaryId") as String
        setupSpinner()
        loadLanguageAndLabels()
        setupCapacityProposedWatcher()
        binding.saveButton.setOnClickListener {
            if (validateForm()) {
                saveForm()
            }
        }
        binding.saveandsyncButton.setOnClickListener {
            if (validateForm()) {
                // Show confirmation dialog before upload
                val confirmationDialog = AlertDialog.Builder(this@EnergyRequirnmentForm)
                    .setTitle("Confirm Upload")
                    .setMessage("Once uploaded, you won't be able to change the information. Do you want to proceed?")
                    .setPositiveButton("Yes") { _, _ ->
                        // Save to DB on background thread

                        // existing code to insert + upload data
                        val selectedAssessors = mutableListOf<String>()
                        if (binding.checkboxFieldOfficer.isChecked) selectedAssessors.add("Field Officer")
                        if (binding.checkboxFieldSupervisor.isChecked) selectedAssessors.add("Field Supervisor")
                        if (binding.checkboxVendorTechnician.isChecked) selectedAssessors.add("Vendor Technician")
                        if (binding.checkboxOJASEngineer.isChecked) selectedAssessors.add("OJAS Engineer")
                        if (binding.checkboxOther.isChecked) selectedAssessors.add("Other")

                        val model = EnergyRequirnmentRoom(
                            uuid = uuid,
                            technicalLoad = "",/*binding.editLoadAssessment.text.toString()*/
                            assessmentBy = "",
                            capacityProposed = binding.editCapacityProposed.text.toString(),
                            proposedBy = binding.spinnerPurchaseMode.selectedItem.toString(),
                            capacityInstalled = "",
                            recordDate = SimpleDateFormat(
                                "yyyy-MM-dd HH:mm:ss",
                                Locale.getDefault()
                            ).format(Date()),
                            isExported = 0,
                            beneficiaryID = beneficiaryuuid,
                            TechnicalAssessment_Other = binding.editLoanSourceOther.text.toString()

                        )
                        lifecycleScope.launch {
                            repository.insert(model)
                            val uploadJson = uploadData(model)
                            Log.d("UploadJSON", uploadJson.toString())
                            if (NetworkUtils.isNetworkAvailable(this@EnergyRequirnmentForm)) {
                                try {
                                    DialogUtilNew.displayProgress(
                                        this@EnergyRequirnmentForm,
                                        "Please wait, Data is uploading..."
                                    )

                                    val response = repository.uploadEnergyRequiremnt(uploadJson!!)

                                    if (response.data != null && response.data.success) {
                                        withContext(Dispatchers.IO) {
                                            repository.updateIsExportedEnergyRequirnmet(
                                                model.uuid,
                                                1
                                            )
                                        }
                                        DialogUtilNew.stopProgressDisplayNew(
                                            this@EnergyRequirnmentForm,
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
                                    this@EnergyRequirnmentForm,
                                    "You don't have internet connection, data saved locally. Please upload later from list.",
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
            val data = repository.getByBeneficiaryId(beneficiaryuuid)

            data?.let {
                populateForm(it)
            }
        }
        binding.spinnerPurchaseMode.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    val selected = assessmentOptions[position]
                    binding.loanSourceOtherInputLayout.visibility =
                        if (selected == "Other") View.VISIBLE else View.GONE
                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }

        getVersion()

    }

    /** Login wale user ki language me labels: pehle phone se, phir API se. */
    private fun loadLanguageAndLabels() {
        lifecycleScope.launch {
            val userLanguage = repository.getUser()?.Language
            val language = InstallationLabels.toApiLanguage(userLanguage)
            Log.d("INSTALL_LABELS", "Energy: user language='$userLanguage' -> $language")
            // Dropdown: sirf login wali language, badal nahi sakte
            binding.spinnerLanguage.adapter = ArrayAdapter(
                this@EnergyRequirnmentForm, android.R.layout.simple_spinner_item, listOf(language)
            )
            binding.spinnerLanguage.isEnabled = false
            applyLabels(InstallationLabels.loadLocal(applicationContext, language))
            if (NetworkUtils.isNetworkAvailable(this@EnergyRequirnmentForm)) {
                InstallationLabels.fetch(applicationContext, LABELS_TOKEN, language)
                    ?.let { applyLabels(it) }
            }
        }
    }

    /** Questions par API ke labels ("English / Hindi"). Key na mile to XML wala English text rehta hai. */
    private fun applyLabels(labels: Map<String, String>) {
        fun set(view: TextView, key: String) {
            labels[key]?.let { view.text = it }
        }
        // Input box ka hint (UI wahi, sirf text badalta hai)
        fun setHint(edit: View, key: String, suffix: String = "") {
            val label = labels[key] ?: return
            generateSequence(edit.parent) { it.parent }
                .filterIsInstance<TextInputLayout>().firstOrNull()?.hint = label + suffix
        }
        set(binding.labelLanguage, "Language")
        // Title: sirf user ki language (dono likhne par version number par chadh jata hai)
        labels["Section5th"]?.substringAfter(" / ", "")?.takeIf { it.isNotBlank() }
            ?.let { binding.textView3.text = it }
        setHint(binding.editCapacityProposed, "CapacityInstallation")
        // API me "Who proposed the Installation" ka text "TechnicalAssessment" key par hai
        // ("InstallationProposed" par "Who did the Technical Assessment" likha hai)
        set(binding.sppnerpurchedlabel, "TechnicalAssessment")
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

    private fun populateForm(data: EnergyRequirnmentRoom) {
//        binding.editLoadAssessment.setText(data.technicalLoad)
        binding.editCapacityProposed.setText(data.capacityProposed)
//        binding.editCapacityInstalled.setText(data.capacityInstalled)

        // Set spinner selection for proposedBy

        val index = assessmentOptions.indexOf(data.proposedBy)
        if (index >= 0) {
            binding.spinnerPurchaseMode.setSelection(index)
        }

        // Set checkboxes for assessmentBy
        val selected = data.assessmentBy.split(",").map { it.trim() }
        binding.checkboxFieldOfficer.isChecked = "Field Officer" in selected
        binding.checkboxFieldSupervisor.isChecked = "Field Supervisor" in selected
        binding.checkboxVendorTechnician.isChecked = "Vendor Technician" in selected
        binding.checkboxOJASEngineer.isChecked = "OJAS Engineer" in selected
        binding.checkboxOther.isChecked = "Other" in selected
        binding.editLoanSourceOther.setText(data.TechnicalAssessment_Other)
        if (data.isExported == 1) {
//            binding.editLoadAssessment.isEnabled = false
            binding.editCapacityProposed.isEnabled = false
//            binding.editCapacityInstalled.isEnabled = false
            binding.spinnerPurchaseMode.isEnabled = false

            binding.checkboxFieldOfficer.isEnabled = false
            binding.checkboxFieldSupervisor.isEnabled = false
            binding.checkboxVendorTechnician.isEnabled = false
            binding.checkboxOJASEngineer.isEnabled = false
            binding.checkboxOther.isEnabled = false
            binding.editLoanSourceOther.isEnabled = false

            // Disable submit/upload/save button(s)
            binding.saveButton.isEnabled = false // change to your button ID
            binding.saveandsyncButton.isEnabled = false // change to your button ID
        }
    }

    private fun setupSpinner() {
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            assessmentOptions
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerPurchaseMode.adapter = adapter

        // Hide spinner initially
        binding.spinnerPurchaseMode.visibility = View.GONE
        binding.sppnerpurchedlabel.visibility = View.GONE
    }

    private fun setupCapacityProposedWatcher() {

        // Maximum 2 digits before decimal and 2 digits after decimal
        binding.editCapacityProposed.filters = arrayOf(
            InputFilter { source, start, end, dest, dstart, dend ->

                val newValue = StringBuilder(dest).apply {
                    replace(dstart, dend, source.subSequence(start, end).toString())
                }.toString()

                if (newValue.isEmpty() || newValue.matches(Regex("^\\d{0,2}(\\.\\d{0,2})?$"))) {
                    null
                } else {
                    ""
                }
            }
        )

        binding.editCapacityProposed.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {

                // Show or hide spinner based on whether capacity proposed is filled
                binding.spinnerPurchaseMode.visibility =
                    if (!s.isNullOrBlank()) View.VISIBLE else View.GONE

                binding.sppnerpurchedlabel.visibility =
                    if (!s.isNullOrBlank()) View.VISIBLE else View.GONE
            }

            override fun beforeTextChanged(
                s: CharSequence?, start: Int, count: Int, after: Int
            ) {}

            override fun onTextChanged(
                s: CharSequence?, start: Int, before: Int, count: Int
            ) {}
        })
    }


    private fun validateForm(): Boolean {
        val otherText = binding.editLoanSourceOther.text.toString().trim()

//        if (binding.editLoadAssessment.text.isNullOrBlank()) {
//            Toast.makeText(this, "Please enter technical load assessment", Toast.LENGTH_SHORT)
//                .show()
//            return false
//        }

//        val isAnyChecked = listOf(
//            binding.checkboxFieldOfficer,
//            binding.checkboxFieldSupervisor,
//            binding.checkboxVendorTechnician,
//            binding.checkboxOJASEngineer,
//            binding.checkboxOther
//        ).any { it.isChecked }
//
//        if (!isAnyChecked) {
//            Toast.makeText(
//                this,
//                "Please select who did the technical assessment",
//                Toast.LENGTH_SHORT
//            ).show()
//            return false
//        }

//        val proposedText = binding.editCapacityProposed.text.toString()
//
//        if (proposedText.isBlank()) {
//            Toast.makeText(this, "Please enter proposed capacity", Toast.LENGTH_SHORT).show()
//            return false
//        }

//        val proposedValue = proposedText.toDoubleOrNull()
//        if (proposedValue == null || proposedValue > 50.0) {
//            Toast.makeText(this, "Proposed capacity must be a number not more than 50.0", Toast.LENGTH_SHORT).show()
//            return false
//        }

        if (binding.spinnerPurchaseMode.selectedItem == "--select--") {
            Toast.makeText(this, "Please select who proposed the installation", Toast.LENGTH_SHORT)
                .show()
            return false
        }
        if (binding.spinnerPurchaseMode.selectedItem == "Other" && otherText.isEmpty()) {
            Toast.makeText(this, "Please specify who proposed the installation", Toast.LENGTH_SHORT)
                .show()
            return false
        }

//        val capacityText = binding.editCapacityInstalled.text.toString()
//
//        if (capacityText.isBlank()) {
//            Toast.makeText(this, "Please enter installed capacity", Toast.LENGTH_SHORT).show()
//            return false
//        }

//        val capacityValue = capacityText.toDoubleOrNull()
//        if (capacityValue == null || capacityValue > 50.0) {
//            Toast.makeText(this, "Installed capacity must be a number not more than 50.0", Toast.LENGTH_SHORT).show()
//            return false
//        }

        return true
    }

    private fun saveForm() {
        val selectedAssessors = mutableListOf<String>()
        if (binding.checkboxFieldOfficer.isChecked) selectedAssessors.add("Field Officer")
        if (binding.checkboxFieldSupervisor.isChecked) selectedAssessors.add("Field Supervisor")
        if (binding.checkboxVendorTechnician.isChecked) selectedAssessors.add("Vendor Technician")
        if (binding.checkboxOJASEngineer.isChecked) selectedAssessors.add("OJAS Engineer")
        if (binding.checkboxOther.isChecked) selectedAssessors.add("Other")

        val model = EnergyRequirnmentRoom(
            uuid = uuid,
            technicalLoad =/* binding.editLoadAssessment.text.toString()*/"",
            assessmentBy = "",
            capacityProposed = binding.editCapacityProposed.text.toString(),
            proposedBy = binding.spinnerPurchaseMode.selectedItem.toString(),
            capacityInstalled = "",
            recordDate = SimpleDateFormat(
                "yyyy-MM-dd HH:mm:ss",
                Locale.getDefault()
            ).format(Date()),
            isExported = 0,
            beneficiaryID = beneficiaryuuid,
            TechnicalAssessment_Other = binding.editLoanSourceOther.text.toString()

        )

        lifecycleScope.launch {
            repository.insert(model)
            Toast.makeText(this@EnergyRequirnmentForm, "Saved locally", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun uploadData(form: EnergyRequirnmentRoom): JSONObject? {
        val solarSolutionId = binding.spinnerPurchaseMode.selectedItemPosition

        val isFormEmpty = (
                form.technicalLoad.isBlank() &&
                        solarSolutionId <= 0 &&
                        form.TechnicalAssessment_Other.isBlank() &&
                        form.capacityInstalled.isBlank()
                )

        if (isFormEmpty) {
            Toast.makeText(
                this,
                "Form is empty. Please enter some data before uploading.",
                Toast.LENGTH_SHORT
            ).show()
            return null
        }
        val assessorMap = mapOf(
            "Field Officer" to 1,
            "Field Supervisor" to 2,
            "Vendor Technician" to 3,
            "OJAS Engineer" to 4,
            "Other" to 5
        )
        val documentIds = form.assessmentBy
            .split(",")
            .mapNotNull { doc -> assessorMap[doc.trim()] }

        val documentIdsCsv = documentIds.joinToString(",")
        val json = JSONObject().apply {
//            put("LoadEnterprisekW", form.technicalLoad)
            put(
                "InstallationProposed",
                if (solarSolutionId > 0) solarSolutionId else JSONObject.NULL
            )
//            put(
//                "TechnicalAssessment", documentIdsCsv
//
//            )
//            put(
//                "TechnicalAssessment_Other",
//                if (solarSolutionId == 5) form.TechnicalAssessment_Other else ""
//            )
            put("CapacityInstallation", form.capacityProposed)
//            put("SolarPVInstalledkW", null)

            // Metadata
            put("Version", getVersionReturn())
            put("uuid", form.uuid)
            put("SynDate", getCurrentTimestamp())
            put("IsMobile", 1)
            put("BeneficiaryId", form.beneficiaryID)
            put("CreatedBy", Prefs.getString("userId"))
        }

        return json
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
}