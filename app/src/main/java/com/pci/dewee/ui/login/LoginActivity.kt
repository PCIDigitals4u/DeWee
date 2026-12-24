/*
package com.pci.dewee.ui.login

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.databinding.DataBindingUtil
import com.google.android.material.textfield.TextInputEditText
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.pci.dewee.R
import com.pci.dewee.databinding.ActivityMainBinding
import com.pci.dewee.ui.DashboardScreenCompose
import com.pci.dewee.ui.beneficiaryMoreInfo.creditProfile.CreditProfileEntity
import com.pci.dewee.ui.beneficiaryMoreInfo.creditProfile.CreditProfileResponse
import com.pci.dewee.ui.beneficiaryMoreInfo.energyRequirenment.EnergyRequirementResponse
import com.pci.dewee.ui.beneficiaryMoreInfo.energyRequirenment.EnergyRequirnmentRoom
import com.pci.dewee.ui.beneficiaryMoreInfo.installingAndCommisiong.InstallationCommissionResponse
import com.pci.dewee.ui.beneficiaryMoreInfo.installingAndCommisiong.InstalltionEntity
import com.pci.dewee.ui.data.db.AppDao
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.db.User
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.login.benifisheryFormSamrifhi.SmdLoginLeadMapper
import com.pci.dewee.utill.Coroutines
import com.pci.dewee.utill.DialogUtil
import com.pci.dewee.utill.NetworkUtils
import com.pci.dewee.utill.toast
import com.pixplicity.easyprefs.library.Prefs
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.String

class LoginActivity : AppCompatActivity() {
    var PERMISSION_ALL = 1
    private lateinit var appDatabase: AppDatabase
    private lateinit var repository: Repository

    private val PERMISSIONS = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.CAMERA
        )
    } else {
        arrayOf(
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
            Manifest.permission.READ_EXTERNAL_STORAGE,
            Manifest.permission.CAMERA
        )
    }
    private val REQUEST_CODE_UPDATE = 100
    var binding: ActivityMainBinding? = null
    private lateinit var appUpdateManager: AppUpdateManager
    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_main)
//        setContentView(R.layout.activity_main)
        Prefs.Builder()
            .setContext(this)
            .setMode(ContextWrapper.MODE_PRIVATE)
            .setPrefsName(packageName)
            .setUseDefaultSharedPreference(true)
            .build()
        askDynamicPermission()
//        checkForFlexibleUpdate()
        getVersion()
        // Find views
        val etUsername = findViewById<TextInputEditText>(R.id.etUsername)
        val etPassword = findViewById<TextInputEditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        appDatabase = AppDatabase(this)
        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        repository = Repository(api, appDatabase)
        btnLogin.setOnClickListener {

            val username = etUsername.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (username.isEmpty()) {
                etUsername.error = "Enter Username"
                return@setOnClickListener
            }

            if (password.isEmpty()) {
                etPassword.error = "Enter Password"
                return@setOnClickListener
            }

            if (!isPermissionGranted()) {

                showPermissionDialog()

            } else {

                Coroutines.main {

                    // ==========================================
                    // SINGLE USER LOGIN CHECK
                    // ==========================================
                    // Agar is device par pehle se koi user local DB mein saved hai
                    // aur uska username abhi enter kiye gaye username se alag hai,
                    // to naye/dusre user ko login nahi hone denge.
                    val existingUser = repository.getUser()

                    if (existingUser != null &&
                        !existingUser.UserName.equals(username, ignoreCase = true)
                    ) {

                        AlertDialog.Builder(this@LoginActivity)
                            .setTitle("Already Logged In")
                            .setMessage(
                                "इस डिवाइस में पहले से \"${existingUser.UserName}\" यूज़र लॉगिन है।\n\n" +
                                        "नए यूज़र से लॉगिन करने से पहले कृपया पहले वाले यूज़र को लॉगआउट करें।"
                            )
                            .setPositiveButton("OK", null)
                            .show()

                        return@main
                    }

                    val localUserCount =
                        repository.getUser(username, password)

                    if (localUserCount > 0) {

                        Prefs.putString("userStatus", "1")
                        Prefs.putString("username", username)
                        Prefs.putString("password", password)

                        startActivity(
                            Intent(this@LoginActivity, DashboardScreenCompose::class.java)
                        )

                        finish()

                        return@main
                    }

                    val beneficiaryCount =
                        repository.getPendingBeneficiaryCount()

                    val creditProfileCount =
                        repository.getPendingCreditProfileCount()

                    val installationCount =
                        repository.getPendingInstallationCount()

                    val referralCount = repository.getPendingReferralCount()

                    val energyCount = repository.getPendingEnergyCount()

                    // if any table has local unsynced data
                    if (
                        beneficiaryCount > 0 ||
                        creditProfileCount > 0 ||
                        installationCount > 0 ||
                        referralCount > 0 ||
                        energyCount > 0
                    ) {

                        var message = ""

                        if (beneficiaryCount > 0) {
                            message +=
                                "Beneficiary data pending upload : $beneficiaryCount\n"
                        }

                        if (creditProfileCount > 0) {
                            message +=
                                "Credit Profile pending upload : $creditProfileCount\n"
                        }

                        if (installationCount > 0) {
                            message +=
                                "Installation pending upload : $installationCount\n"
                        }

                        if (referralCount > 0) {
                            message +=
                                "Referral pending upload : $referralCount\n"
                        }
                        if (energyCount > 0) {
                            message +=
                                "Energy Requirement pending upload : $energyCount\n"
                        }

                        message +=
                            "\nPlease upload pending data first."

                        AlertDialog.Builder(this@LoginActivity)
                            .setTitle("Upload Pending")
                            .setMessage(message)
                            .setPositiveButton("OK", null)
                            .show()

                        return@main
                    }

                    // ==========================================
                    // INTERNET CHECK
                    // ==========================================

                    if (!NetworkUtils.isNetworkAvailable(this@LoginActivity)) {

                        toast("Please ensure that you have active internet connection")

                        return@main
                    }

                    DialogUtil.displayProgress(
                        this@LoginActivity,
                        getString(R.string.please_wait_logging_in_to_app)
                    )

                    try {

                        val loginRequestModel =
                            LoginRequestModel(
                                password,
                                true,
                                username
                            )

                        val authResponse =
                            repository.userLoginNewPhase3(
                                loginRequestModel
                            )

                        // ==========================================
                        // INVALID LOGIN
                        // ==========================================

                        if (!authResponse.Message.isNullOrEmpty()) {

                            DialogUtil.stopProgressDisplay()

                            if (authResponse.Message ==
                                "Invalid credentials."
                            ) {

                                toast("Invalid credentials, please login again")

                            } else {

                                Log.e("LoginActivity", "Server message: ${authResponse.Message}")
                                toast("Server Error")
                            }

                            return@main
                        }

                        // ==========================================
                        // EMPTY USER
                        // ==========================================

                        if (authResponse.User.isNullOrEmpty()) {

                            DialogUtil.stopProgressDisplay()

                            toast("यूज़र नहीं मिला। कृपया सही लॉगिन करें")

                            return@main
                        }

                        // ==========================================
                        // SAVE MASTER DATA
                        // ──────────────────────────────────────────
                        // NOTE: switched from `!!` (force-unwrap) to safe
                        // `?.let {}`. Some devices/users were crashing here
                        // with a NullPointerException whenever the server
                        // omitted one of these fields in the response
                        // (e.g. already-onboarded users, partial responses,
                        // server-side conditional payloads). That NPE was
                        // being swallowed by the catch block below and
                        // shown as a generic "Server error, try again"
                        // toast — which is why login worked on some
                        // devices/accounts and silently failed on others
                        // with the exact same code path.
                        // ==========================================

                        authResponse.District?.let { repository.saveDistrict(it) }
                            ?: Log.w("LoginActivity", "District missing in response, skipped")

                        authResponse.Block?.let { repository.saveBlock(it) }
                            ?: Log.w("LoginActivity", "Block missing in response, skipped")

                        authResponse.State?.let { repository.saveState(it) }
                            ?: Log.w("LoginActivity", "State missing in response, skipped")

                        repository.saveUserMaster(authResponse.User)

                        authResponse.GP?.let { repository.saveGP(it) }
                            ?: Log.w("LoginActivity", "GP missing in response, skipped")

                        authResponse.TYPEEnterprise?.let { repository.saveTypeOfEnterprise(it) }
                            ?: Log.w("LoginActivity", "TYPEEnterprise missing in response, skipped")

                        authResponse.LoanSource?.let { repository.saveLoanSourceCredtProfile(it) }
                            ?: Log.w("LoginActivity", "LoanSource missing in response, skipped")

                        authResponse.EducationalAttainment?.let { repository.saveEducationData(it) }
                            ?: Log.w("LoginActivity", "EducationalAttainment missing in response, skipped")

                        authResponse.mstEnterpriseCategory?.let {
                            repository.insertAllEnterpriseCategoryData(it)
                        } ?: Log.w("LoginActivity", "mstEnterpriseCategory missing in response, skipped")


                        // ==========================================
                        // SURYA SAKHI
                        // ==========================================

                        authResponse.SuryaSakhi?.let { list ->

                            val updatedList =
                                list.map {
                                    it.copy(IsExported = 1)
                                }

                            repository.saveSuryaSakhiLoginData(
                                updatedList
                            )
                        }

                        // ==========================================
                        // BENEFICIARY
                        // ==========================================

                       */
/* if (!authResponse.BFYD.isNullOrEmpty()) {

                            authResponse.BFYD.forEach {
                                it.isExported = 1
                                it.isExportedImage = if (it.EnterpriseImgPath.isNullOrBlank()) 0 else 1
                            }

                            repository.saveBeneficaryMaster(
                                authResponse.BFYD
                            )
                        }*//*

                        // ==========================================
// BENEFICIARY
// DEWEE: pehle jaisa BFYD se
// SMD:   BFYD nahi, LeadSMD se
// ==========================================

                        val isSmdUser = authResponse.User.firstOrNull()?.TypeOfApplication
                            .equals("SMD", ignoreCase = true)

                        if (isSmdUser) {

                            if (!authResponse.LeadSMD.isNullOrEmpty()) {

                                val leads = SmdLoginLeadMapper.toBeneficiaries(authResponse.LeadSMD)

                                Log.d("LoginActivity", "LeadSMD saved: ${leads.size}")

                                repository.saveBeneficaryMaster(leads)
                            }

                        } else {

                            if (!authResponse.BFYD.isNullOrEmpty()) {

                                authResponse.BFYD.forEach {
                                    it.isExported = 1
                                    it.isExportedImage = if (it.EnterpriseImgPath.isNullOrBlank()) 0 else 1
                                }

                                repository.saveBeneficaryMaster(
                                    authResponse.BFYD
                                )
                            }
                        }

                        // ==========================================
                        // CLF
                        // ==========================================

                        authResponse.CLFMeeting?.forEach { item ->

                            if (!item.uuid.isNullOrEmpty()) {

                                item.isExported = 1

                                repository.saveCLFInfo(item)
                            } else {
                                Log.w(
                                    "CLF_INSERT",
                                    "Skipped item with null or empty uuid: $item"
                                )
                            }
                        }
                        authResponse.mstTypeOfInstallation?.let { list ->
                            repository.insertAlltypeOfInstallton(
                                list
                            )
                        }
                        // ==========================================
                        // SOLAR SHOP
                        // ==========================================

                        authResponse.SolarShop?.forEach { item ->

                            item.isExported = 1

                            repository.insertSolarData(item)
                        }

                        // ==========================================
                        // REFERRAL
                        // ==========================================

                        authResponse.Referral?.forEach { item ->

                            item.isExported = 1

                            repository.saveReffralLocalData(item)
                        }

                        // ==========================================
                        // CREDIT PROFILE
                        // ==========================================

                        authResponse.CreditProfile
                            ?.takeIf { it.isNotEmpty() }
                            ?.let { list ->

                                repository.insertLoanFormList(
                                    list.map { it.toEntity() }
                                )
                            }

                        // ==========================================
                        // ENERGY REQUIREMENT
                        // ==========================================

                        authResponse.EnergyRequirement
                            ?.takeIf { it.isNotEmpty() }
                            ?.let { list ->

                                repository.insertEnergyRequirementsList(
                                    list.map { it.toEntity() }
                                )
                            }

                        // ==========================================
                        // INSTALLATION
                        // ==========================================

                        authResponse.InstallationCommission
                            ?.takeIf { it.isNotEmpty() }
                            ?.let { list ->

                                repository.insertInstallmentsList(
                                    list.map { it.toEntity() }
                                )
                            }

                        repository.saveSmdMasters(authResponse)

                        // ==========================================
                        // SAVE LOGIN USER
                        // ==========================================

                        repository.saveUser1(
                            User(username, password)
                        )

                        Prefs.putString("username", username)
                        Prefs.putString("password", password)
                        Prefs.putString(
                            "userId",
                            authResponse.User[0].Id
                        )

                        DialogUtil.stopProgressDisplay()

                        startActivity(
                            Intent(
                                this@LoginActivity,
                                DashboardScreenCompose::class.java
                            )
                        )

                        finish()

                    } catch (e: Exception) {

                        DialogUtil.stopProgressDisplay()

                        // ── Debug: asli exception ab Logcat mein dikhega ──
                        // Filter karne ke liye: adb logcat | grep LoginActivity
                        Log.e("LoginActivity", "Login failed: ${e.javaClass.simpleName}", e)

                        val errorMessage = when (e) {
                            is java.net.SocketTimeoutException ->
                                "Connection timed out, please try again"

                            is java.net.UnknownHostException ->
                                "No internet connection"

                            is com.google.gson.JsonSyntaxException ->
                                "Server response error, please contact support"

                            is NullPointerException ->
                                "Incomplete data received from server (${e.message})"

                            else -> e.message ?: "Server error, try again"
                        }

                        toast(errorMessage)
                    }
                }
            }
        }
        binding?.textViewfaq2?.setOnClickListener {
            try {
                // clearing app data
                (getSystemService(ACTIVITY_SERVICE) as ActivityManager).clearApplicationUserData() // note: it has a return value!
            } catch (e: java.lang.Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun showPermissionDialog() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Permission Required")
        // ── FIX: purana text "Phone state permission is required" kehta
        // tha, lekin PERMISSIONS array mein READ_PHONE_STATE hai hi nahi —
        // ye location, storage, camera permissions maangta hai. Message
        // ab sahi permissions describe karta hai.
        builder.setMessage("Location, storage and camera permissions are required to continue. Please grant the permissions.")

        builder.setPositiveButton("Grant Permission") { _, _ ->
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            val uri = Uri.fromParts("package", packageName, null)
            intent.data = uri
            startActivity(intent)
        }

        builder.setNegativeButton("Cancel") { dialog, _ -> dialog.dismiss() }

        val dialog = builder.create()
        dialog.show()
    }

    private fun askDynamicPermission() {
        if (!hasPermissions(this, *PERMISSIONS)) {
            ActivityCompat
                .requestPermissions(this, PERMISSIONS, PERMISSION_ALL)
        }
    }

    private fun isPermissionGranted(): Boolean {
        // ── FIX: ab actual runtime permission state check hoti hai,
        // stale "phone_state_permission" pref flag ke bajaye. Pehle
        // agar permissions app-install ke time hi granted ho jaati
        // thi, to askDynamicPermission() kabhi requestPermissions()
        // call nahi karta tha, isliye onRequestPermissionsResult()
        // kabhi fire nahi hota tha, aur ye flag hamesha "false" reh
        // jaati thi — login button hamesha "Permission Required"
        // dialog dikhata rehta tha chahe permissions already granted hon.
        return hasPermissions(this, *PERMISSIONS)
    }

    var user = ""
    var passwordd = ""
    private fun hasPermissions(
        context: Context?,
        vararg permissions: String?,
    ): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && context != null) {
            for (permission in permissions) {
                if (ActivityCompat.checkSelfPermission(
                        context, permission!!
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    return false
                }
            }
        }
        return true
    }

    @SuppressLint("MissingPermission", "HardwareIds")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            PERMISSION_ALL -> {
                // ── FIX: pehle sirf grantResults[0] check hota tha, matlab
                // agar pehli permission (location) allow ho aur baaki
                // (camera/storage) deny ho jaayein, tab bhi "Permission
                // Granted" dikha deta tha. Ab saari requested permissions
                // check hoti hain.
                val allGranted = grantResults.isNotEmpty() &&
                        grantResults.all { it == PackageManager.PERMISSION_GRANTED }

                if (allGranted) {
                    toast("Permission Granted")
                } else {
                    toast("Permission Denied")
                }
            }
        }
    }

    private fun getVersion() {
        try {
            val pInfo = packageManager.getPackageInfo(packageName, 0)
            versionString = pInfo.versionName
            binding?.textViewVersion?.text = "Version : $versionString"
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
        }
    }

    private var versionString: String? = null

    private fun checkForFlexibleUpdate() {
        appUpdateManager = AppUpdateManagerFactory.create(this)
        val appUpdateInfoTask = appUpdateManager.appUpdateInfo

        appUpdateInfoTask.addOnSuccessListener { appUpdateInfo ->
            if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
            ) {
                // Start the update
                appUpdateManager.startUpdateFlowForResult(
                    appUpdateInfo,
                    AppUpdateType.FLEXIBLE,
                    this,
                    REQUEST_CODE_UPDATE
                )
            }
        }

        // Listener to notify when download is done
        appUpdateManager.registerListener(installStateUpdatedListener)
    }

    private val installStateUpdatedListener = InstallStateUpdatedListener { state ->
        if (state.installStatus() == InstallStatus.DOWNLOADED) {
            showUpdateReadyNotification()
        }
    }

    override fun onResume() {
        super.onResume()
//        checkForFlexibleUpdate()
    }

    private fun showUpdateReadyNotification() {
        Toast.makeText(this, "Update downloaded. Restart to apply.", Toast.LENGTH_LONG).show()
        appUpdateManager.completeUpdate() // This restarts the app
    }


    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_UPDATE && resultCode != Activity.RESULT_OK) {
            Toast.makeText(this, "Update flow failed! Result code: $resultCode", Toast.LENGTH_SHORT)
                .show()
        }
    }


    fun CreditProfileResponse.toEntity(): CreditProfileEntity {
        val documentIdMap = mapOf(
            1 to "PAN Card",
            2 to "Aadhaar Card",
            3 to "Bank Account"
        )

        // ✅ If SolarSolution is null, insert minimal data
        if (SolarSolution == 0) {
            return CreditProfileEntity(
                uuid = uuid,
                purchaseMode = "",
                purchaseModeOther = null,
                loanSource = null,
                loanSourceOther = null,
                activeLoan = "",
                unpaidAmount = null,
                attendMeetings = "",
                previousSHGLoan = "",
                loanPurpose = null,
                shgActiveLoan = null,
                shgLoanSource = null,
                needSupport = "",
                document = "",
                loanAmount = "",
                initiationDate = "",
                disbursementDate = null,
                loanOutcome = "",
                applicationRejectedReason = null,
                rejectionReasonOther = null,
                emiDuration = null,
                emiAmount = null,
                beneficiaryId = BeneficiaryId,
                isExported = 1,
                recordDateTime = SynDate,
                AreYouAMemberofSHG = "",
                DidYouTakeAnyLoanForSolarInstallation = DidYouTakeAnyLoanForSolarInstallation,
                FromWhereDidYouTakeTheLoan = FromWhereDidYouTakeTheLoan,
                LoanAmountDisbursed = LoanAmountDisbursed
            )
        }
        val date = Date() // or from DB
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val dateString = formatter.format(date)
        // ✅ If SolarSolution is 1 or 4, return minimal version with mapped purchaseMode
        if (SolarSolution == 1 || SolarSolution == 4) {
            return CreditProfileEntity(
                uuid = uuid ?: UUID.randomUUID().toString(),
                purchaseMode = when (SolarSolution) {
                    1 -> "Pay full cash / online transfer"
                    4 -> "Exchange"
                    else -> "--select--"
                },
                purchaseModeOther = null,
                loanSource = null,
                loanSourceOther = null,
                activeLoan = "",
                unpaidAmount = null,
                attendMeetings = "",
                previousSHGLoan = "",
                loanPurpose = null,
                shgActiveLoan = null,
                shgLoanSource = null,
                needSupport = "",
                document = "",
                loanAmount = "",
                initiationDate = "",
                disbursementDate = null,
                loanOutcome = "",
                applicationRejectedReason = null,
                rejectionReasonOther = null,
                emiDuration = null,
                emiAmount = null,
                beneficiaryId = BeneficiaryId,
                isExported = 1,
                recordDateTime = SynDate ?: dateString,
                AreYouAMemberofSHG = "",
                DidYouTakeAnyLoanForSolarInstallation = "",
                FromWhereDidYouTakeTheLoan = "",
                LoanAmountDisbursed = LoanAmountDisbursed ?:""
            )
        }

        // ✅ Normal processing
        val documentNamesCsv = IdentificationId
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.mapNotNull { documentIdMap[it] }
            ?.joinToString(",") ?: ""

        return CreditProfileEntity(
            uuid = uuid ?: UUID.randomUUID().toString(),
            purchaseMode = when (SolarSolution) {
                1 -> "Pay full cash / online transfer"
                2 -> "Get a loan"
                3 -> "Pay full cash / online transfer or Get a loan"
                4 -> "Exchange"
                5 -> "Other"
                else -> "--select--"
            },
            purchaseModeOther = SolarSolutionOther,
            loanSource = when (Getloan) {
                1 -> "Bank"
                2 -> "SHG"
                3 -> "Relative/Friend"
                4 -> "Local Lender"
                5 -> "Private Microfinance"
                6 -> "Other"
                else -> null
            },
            loanSourceOther = Getloan_Other,
            activeLoan = if (ActiveLoan == "1") "Yes" else "No",
            unpaidAmount = UnpaidAmount,
            attendMeetings = if (SHGMeetingsPresent == "1") "Yes" else "No",
            previousSHGLoan = if (LoanSHGPreviously == "1") "Yes" else "No",
            loanPurpose = LoanPurpose,
            shgActiveLoan = when (SHGTaken ?: "") {
                "1" -> "Yes"
                "2" -> "No"
                "3" -> "Can't Say"
                else -> null
            },
            shgLoanSource = when (shgLoanSource) {
                "1" -> "Bank"
                "2" -> "VO"
                "3" -> "CLF"
                else -> null
            },
            needSupport = if (SHGFold == "1") "Yes" else "No",
            document = documentNamesCsv,
            loanAmount = LoanAmount ?: "",
            initiationDate = LoanProcessDate ?: "",
            disbursementDate = LoanDisbursementDate,
            loanOutcome = if (IsApprovedRejected == 2) "Rejected" else "Approved",
            applicationRejectedReason = when (ApplicationRejected) {
                1 -> "Invalid documents"
                2 -> "Ineligible"
                3 -> "Bad debt record"
                4 -> "Lack of fund"
                5 -> "Other"
                else -> null
            },
            rejectionReasonOther = ApplicationRejected_Other,
            emiDuration = EMIDuration,
            emiAmount = EMIAmount,
            beneficiaryId = BeneficiaryId,
            isExported = 1,
            recordDateTime = SynDate ?: dateString,
            AreYouAMemberofSHG = "",
            DidYouTakeAnyLoanForSolarInstallation = DidYouTakeAnyLoanForSolarInstallation ?: "",
            FromWhereDidYouTakeTheLoan = FromWhereDidYouTakeTheLoan ?: "",
            LoanAmountDisbursed = LoanAmountDisbursed?:""
        )
    }

    val date = Date() // or from DB
    val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
    val dateString = formatter.format(date)
    fun EnergyRequirementResponse.toEntity(): EnergyRequirnmentRoom {
        val assessmentMap = mapOf(
            1 to "Field Officer",
            2 to "Field Supervisor",
            3 to "Vendor Technician",
            4 to "OJAS Engineer",
            5 to "Other"
        )

        val assessmentBy = TechnicalAssessment
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.mapNotNull { assessmentMap[it] }
            ?.joinToString(",") ?: ""

        val proposedBy = when (InstallationProposed) {
            1 -> "Field Officer"
            2 -> "Field Supervisor"
            3 -> "Vendor Technician"
            4 -> "OJAS Engineer"
            5 -> "Other"
            else -> "--select--"
        }

        return EnergyRequirnmentRoom(
            uuid = uuid ?: UUID.randomUUID().toString(),
            technicalLoad = LoadEnterprisekW ?: "",
            assessmentBy = assessmentBy,
            capacityProposed = CapacityInstallation.toString(),
            proposedBy = proposedBy,
            capacityInstalled = SolarPVInstalledkW.toString(),
            recordDate = SynDate ?: dateString,
            isExported = 1,
            beneficiaryID = BeneficiaryId,
            TechnicalAssessment_Other = TechnicalAssessment_Other ?: ""
        )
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
            isExported = 1,
            beneficiaryID = BeneficiaryId,
            enterpriseImagePath = "",

            NoofWomenEntrepreneurs =
                NoofWomenEntrepreneurs?.toString()
                    ?.takeIf { !it.equals("null", true) }
                    ?: "",

            NameofWomenEntrepreneurs =
                NameofWomenEntrepreneurs?.toString()
                    ?.takeIf { !it.equals("null", true) }
                    ?: "",

            isExportedImage = 1,

            NameofLocalProvider =
                NameofLocalProvider?.toString()
                    ?.takeIf { !it.equals("null", true) }
                    ?: "",

            Latitude = Latitude,
            Longitude = Longitude,
            Location = Location,
            ID = ID,
            MonthlyAmountSaved = MonthlyAmountSaved,
            UpdatedBy = UpdatedBy,
            EnterpriseImagePathRoot = EnterpriseImagePathRoot,
            SolarPowerVInstalledkw = SolarPowerVInstalledkw,

            // Existing
            IsBattery = if (
                !BatteryName.isNullOrBlank() ||
                !BatteryWarranty.isNullOrBlank()
            ) 1 else 0,

            // =========================
            // New Fields
            // =========================
            IsInstSptSchemeSubsidy = IsInstSptSchemeSubsidy,

            IfYesSchemeSubsidy =
                IfYesSchemeSubsidy
                    ?.takeIf { !it.equals("null", true) }
                    ?: "",

            TypeOfInstallationId = TypeOfInstallationId
        )
    }


}*/

package com.pci.dewee.ui.login

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.databinding.DataBindingUtil
import com.google.android.material.textfield.TextInputEditText
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.pci.dewee.R
import com.pci.dewee.databinding.ActivityMainBinding
import com.pci.dewee.ui.DashboardScreenCompose
import com.pci.dewee.ui.beneficiaryMoreInfo.creditProfile.CreditProfileEntity
import com.pci.dewee.ui.beneficiaryMoreInfo.creditProfile.CreditProfileResponse
import com.pci.dewee.ui.beneficiaryMoreInfo.energyRequirenment.EnergyRequirementResponse
import com.pci.dewee.ui.beneficiaryMoreInfo.energyRequirenment.EnergyRequirnmentRoom
import com.pci.dewee.ui.beneficiaryMoreInfo.installingAndCommisiong.InstallationCommissionResponse
import com.pci.dewee.ui.beneficiaryMoreInfo.installingAndCommisiong.InstalltionEntity
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.db.User
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.login.benifisheryFormSamrifhi.SmdLoginLeadMapper
import com.pci.dewee.utill.Coroutines
import com.pci.dewee.utill.DialogUtil
import com.pci.dewee.utill.NetworkUtils
import com.pci.dewee.utill.toast
import com.pixplicity.easyprefs.library.Prefs
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.String

class LoginActivity : AppCompatActivity() {
    var PERMISSION_ALL = 1
    private lateinit var appDatabase: AppDatabase
    private lateinit var repository: Repository

    private val PERMISSIONS = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.CAMERA
        )
    } else {
        arrayOf(
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
            Manifest.permission.READ_EXTERNAL_STORAGE,
            Manifest.permission.CAMERA
        )
    }
    private val REQUEST_CODE_UPDATE = 100
    var binding: ActivityMainBinding? = null
    private lateinit var appUpdateManager: AppUpdateManager
    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_main)
//        setContentView(R.layout.activity_main)
        Prefs.Builder()
            .setContext(this)
            .setMode(ContextWrapper.MODE_PRIVATE)
            .setPrefsName(packageName)
            .setUseDefaultSharedPreference(true)
            .build()
        askDynamicPermission()
//        checkForFlexibleUpdate()
        getVersion()
        // Find views
        val etUsername = findViewById<TextInputEditText>(R.id.etUsername)
        val etPassword = findViewById<TextInputEditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        appDatabase = AppDatabase(this)
        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        repository = Repository(api, appDatabase)
        btnLogin.setOnClickListener {

            val username = etUsername.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (username.isEmpty()) {
                etUsername.error = "Enter Username"
                return@setOnClickListener
            }

            if (password.isEmpty()) {
                etPassword.error = "Enter Password"
                return@setOnClickListener
            }

            if (!isPermissionGranted()) {

                showPermissionDialog()

            } else {

                Coroutines.main {

                    // ==========================================
                    // SINGLE USER LOGIN CHECK
                    // ==========================================
                    // Agar is device par pehle se koi user local DB mein saved hai
                    // aur uska username abhi enter kiye gaye username se alag hai,
                    // to naye/dusre user ko login nahi hone denge.
                    val existingUser = repository.getUser()

                    if (existingUser != null &&
                        !existingUser.UserName.equals(username, ignoreCase = true)
                    ) {

                        AlertDialog.Builder(this@LoginActivity)
                            .setTitle("Already Logged In")
                            .setMessage(
                                "इस डिवाइस में पहले से \"${existingUser.UserName}\" यूज़र लॉगिन है।\n\n" +
                                        "नए यूज़र से लॉगिन करने से पहले कृपया पहले वाले यूज़र को लॉगआउट करें।"
                            )
                            .setPositiveButton("OK", null)
                            .show()

                        return@main
                    }

                    val localUserCount =
                        repository.getUser(username, password)

                    if (localUserCount > 0) {

                        Prefs.putString("userStatus", "1")
                        Prefs.putString("username", username)
                        Prefs.putString("password", password)

                        startActivity(
                            Intent(this@LoginActivity, DashboardScreenCompose::class.java)
                        )

                        finish()

                        return@main
                    }

                    val beneficiaryCount =
                        repository.getPendingBeneficiaryCount()

                    val creditProfileCount =
                        repository.getPendingCreditProfileCount()

                    val installationCount =
                        repository.getPendingInstallationCount()

                    val referralCount = repository.getPendingReferralCount()

                    val energyCount = repository.getPendingEnergyCount()

                    // if any table has local unsynced data
                    if (
                        beneficiaryCount > 0 ||
                        creditProfileCount > 0 ||
                        installationCount > 0 ||
                        referralCount > 0 ||
                        energyCount > 0
                    ) {

                        var message = ""

                        if (beneficiaryCount > 0) {
                            message +=
                                "Beneficiary data pending upload : $beneficiaryCount\n"
                        }

                        if (creditProfileCount > 0) {
                            message +=
                                "Credit Profile pending upload : $creditProfileCount\n"
                        }

                        if (installationCount > 0) {
                            message +=
                                "Installation pending upload : $installationCount\n"
                        }

                        if (referralCount > 0) {
                            message +=
                                "Referral pending upload : $referralCount\n"
                        }
                        if (energyCount > 0) {
                            message +=
                                "Energy Requirement pending upload : $energyCount\n"
                        }

                        message +=
                            "\nPlease upload pending data first."

                        AlertDialog.Builder(this@LoginActivity)
                            .setTitle("Upload Pending")
                            .setMessage(message)
                            .setPositiveButton("OK", null)
                            .show()

                        return@main
                    }

                    // ==========================================
                    // INTERNET CHECK
                    // ==========================================

                    if (!NetworkUtils.isNetworkAvailable(this@LoginActivity)) {

                        toast("Please ensure that you have active internet connection")

                        return@main
                    }

                    DialogUtil.displayProgress(
                        this@LoginActivity,
                        getString(R.string.please_wait_logging_in_to_app)
                    )

                    try {

                        val loginRequestModel =
                            LoginRequestModel(
                                password,
                                true,
                                username
                            )

                        val authResponse =
                            repository.userLoginNewPhase3(
                                loginRequestModel
                            )

                        // ==========================================
                        // INVALID LOGIN
                        // ==========================================

                        if (!authResponse.Message.isNullOrEmpty()) {

                            DialogUtil.stopProgressDisplay()

                            if (authResponse.Message ==
                                "Invalid credentials."
                            ) {

                                toast("Invalid credentials, please login again")

                            } else {

                                Log.e("LoginActivity", "Server message: ${authResponse.Message}")
                                toast("Server Error")
                            }

                            return@main
                        }

                        // ==========================================
                        // EMPTY USER
                        // ==========================================

                        if (authResponse.User.isNullOrEmpty()) {

                            DialogUtil.stopProgressDisplay()

                            toast("यूज़र नहीं मिला। कृपया सही लॉगिन करें")

                            return@main
                        }

                        // ==========================================
                        // FLAVOR CHECK
                        // Samriddhi app: sirf SMD user
                        // DEWEE app:     sirf DEWEE (non-SMD) user
                        // Masters / data save hone se PEHLE, taaki galat user ka
                        // kuch bhi phone me save na ho.
                        // ==========================================

                        // Dono flavor ka package (applicationId) alag hai: usi se pehchante hain.
                        // BuildConfig ki zaroorat nahi.
                        val isSmdApp = isSamriddhiApp()

                        val userType = authResponse.User.firstOrNull()
                            ?.TypeOfApplication?.trim().orEmpty()
                        val isSmdUserLogin = userType.equals("SMD", ignoreCase = true)

                        if (isSmdApp != isSmdUserLogin) {

                            DialogUtil.stopProgressDisplay()

                            Log.w(
                                "LoginActivity",
                                "Wrong app: package=$packageName userType=$userType"
                            )

                            AlertDialog.Builder(this@LoginActivity)
                                .setTitle("Login Not Allowed")
                                .setMessage(
                                    if (isSmdApp)
                                        "यह Samriddhi ऐप है। इसमें सिर्फ SMD यूज़र लॉगिन कर सकते हैं।\n\n" +
                                                "कृपया DEWEE ऐप से लॉगिन करें।"
                                    else
                                        "यह DEWEE ऐप है। SMD यूज़र इसमें लॉगिन नहीं कर सकते।\n\n" +
                                                "कृपया Samriddhi ऐप से लॉगिन करें।"
                                )
                                .setPositiveButton("OK", null)
                                .show()

                            return@main
                        }

                        // ==========================================
                        // SAVE MASTER DATA
                        // ──────────────────────────────────────────
                        // NOTE: switched from `!!` (force-unwrap) to safe
                        // `?.let {}`. Some devices/users were crashing here
                        // with a NullPointerException whenever the server
                        // omitted one of these fields in the response
                        // (e.g. already-onboarded users, partial responses,
                        // server-side conditional payloads). That NPE was
                        // being swallowed by the catch block below and
                        // shown as a generic "Server error, try again"
                        // toast — which is why login worked on some
                        // devices/accounts and silently failed on others
                        // with the exact same code path.
                        // ==========================================

                        authResponse.District?.let { repository.saveDistrict(it) }
                            ?: Log.w("LoginActivity", "District missing in response, skipped")

                        authResponse.Block?.let { repository.saveBlock(it) }
                            ?: Log.w("LoginActivity", "Block missing in response, skipped")

                        authResponse.State?.let { repository.saveState(it) }
                            ?: Log.w("LoginActivity", "State missing in response, skipped")

                        repository.saveUserMaster(authResponse.User)

                        authResponse.GP?.let { repository.saveGP(it) }
                            ?: Log.w("LoginActivity", "GP missing in response, skipped")

                        authResponse.TYPEEnterprise?.let { repository.saveTypeOfEnterprise(it) }
                            ?: Log.w("LoginActivity", "TYPEEnterprise missing in response, skipped")

                        authResponse.LoanSource?.let { repository.saveLoanSourceCredtProfile(it) }
                            ?: Log.w("LoginActivity", "LoanSource missing in response, skipped")

                        authResponse.EducationalAttainment?.let { repository.saveEducationData(it) }
                            ?: Log.w("LoginActivity", "EducationalAttainment missing in response, skipped")

                        authResponse.mstEnterpriseCategory?.let {
                            repository.insertAllEnterpriseCategoryData(it)
                        } ?: Log.w("LoginActivity", "mstEnterpriseCategory missing in response, skipped")


                        // ==========================================
                        // SURYA SAKHI
                        // ==========================================

                        authResponse.SuryaSakhi?.let { list ->

                            val updatedList =
                                list.map {
                                    it.copy(IsExported = 1)
                                }

                            repository.saveSuryaSakhiLoginData(
                                updatedList
                            )
                        }

                        // ==========================================
                        // BENEFICIARY
                        // DEWEE: pehle jaisa BFYD se
                        // SMD:   BFYD nahi, LeadSMD se
                        // (isSmdUserLogin upar FLAVOR CHECK me bana hai)
                        // ==========================================
                        if (isSmdUserLogin) {

                            if (!authResponse.LeadSMD.isNullOrEmpty()) {

                                val leads = SmdLoginLeadMapper.toBeneficiaries(authResponse.LeadSMD)

                                Log.d("LoginActivity", "LeadSMD saved: ${leads.size}")

                                repository.saveBeneficaryMaster(leads)
                            }

                        } else {

                            if (!authResponse.BFYD.isNullOrEmpty()) {

                                authResponse.BFYD.forEach {
                                    it.isExported = 1
                                    it.isExportedImage = if (it.EnterpriseImgPath.isNullOrBlank()) 0 else 1
                                }

                                repository.saveBeneficaryMaster(
                                    authResponse.BFYD
                                )
                            }
                        }

                        // ==========================================
                        // CLF
                        // ==========================================

                        authResponse.CLFMeeting?.forEach { item ->

                            if (!item.uuid.isNullOrEmpty()) {

                                item.isExported = 1

                                repository.saveCLFInfo(item)
                            } else {
                                Log.w(
                                    "CLF_INSERT",
                                    "Skipped item with null or empty uuid: $item"
                                )
                            }
                        }
                        authResponse.mstTypeOfInstallation?.let { list ->
                            repository.insertAlltypeOfInstallton(
                                list
                            )
                        }
                        // ==========================================
                        // SOLAR SHOP
                        // ==========================================

                        authResponse.SolarShop?.forEach { item ->

                            item.isExported = 1

                            repository.insertSolarData(item)
                        }

                        // ==========================================
                        // REFERRAL
                        // ==========================================

                        authResponse.Referral?.forEach { item ->

                            item.isExported = 1

                            repository.saveReffralLocalData(item)
                        }

                        // ==========================================
                        // CREDIT PROFILE
                        // ==========================================

                        authResponse.CreditProfile
                            ?.takeIf { it.isNotEmpty() }
                            ?.let { list ->

                                repository.insertLoanFormList(
                                    list.map { it.toEntity() }
                                )
                            }

                        // ==========================================
                        // ENERGY REQUIREMENT
                        // ==========================================

                        authResponse.EnergyRequirement
                            ?.takeIf { it.isNotEmpty() }
                            ?.let { list ->

                                repository.insertEnergyRequirementsList(
                                    list.map { it.toEntity() }
                                )
                            }

                        // ==========================================
                        // INSTALLATION
                        // ==========================================

                        authResponse.InstallationCommission
                            ?.takeIf { it.isNotEmpty() }
                            ?.let { list ->

                                repository.insertInstallmentsList(
                                    list.map { it.toEntity() }
                                )
                            }

                        repository.saveSmdMasters(authResponse)

                        // ==========================================
                        // SAVE LOGIN USER
                        // ==========================================

                        repository.saveUser1(
                            User(username, password)
                        )

                        Prefs.putString("username", username)
                        Prefs.putString("password", password)
                        Prefs.putString(
                            "userId",
                            authResponse.User[0].Id
                        )

                        DialogUtil.stopProgressDisplay()

                        startActivity(
                            Intent(
                                this@LoginActivity,
                                DashboardScreenCompose::class.java
                            )
                        )

                        finish()

                    } catch (e: Exception) {

                        DialogUtil.stopProgressDisplay()

                        // ── Debug: asli exception ab Logcat mein dikhega ──
                        // Filter karne ke liye: adb logcat | grep LoginActivity
                        Log.e("LoginActivity", "Login failed: ${e.javaClass.simpleName}", e)

                        val errorMessage = when (e) {
                            is java.net.SocketTimeoutException ->
                                "Connection timed out, please try again"

                            is java.net.UnknownHostException ->
                                "No internet connection"

                            is com.google.gson.JsonSyntaxException ->
                                "Server response error, please contact support"

                            is NullPointerException ->
                                "Incomplete data received from server (${e.message})"

                            else -> e.message ?: "Server error, try again"
                        }

                        toast(errorMessage)
                    }
                }
            }
        }
        binding?.textViewfaq2?.setOnClickListener {
            try {
                // clearing app data
                (getSystemService(ACTIVITY_SERVICE) as ActivityManager).clearApplicationUserData() // note: it has a return value!
            } catch (e: java.lang.Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * Samriddhi (SMD) app hai ya DEWEE: app ke package naam se.
     * Samriddhi ke applicationId me "samri" / "smd" na ho to SMD_PACKAGES me uska poora naam likhein.
     */
    private fun isSamriddhiApp(): Boolean {
        val pkg = packageName.lowercase(Locale.US)
        return pkg in SMD_PACKAGES || pkg.contains("samri") || pkg.contains("smd")
    }

    private val SMD_PACKAGES = setOf<String>(
        // "com.pci.samriddhi"     <- Samriddhi ka asli applicationId yahan
    )

    private fun showPermissionDialog() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Permission Required")
        // ── FIX: purana text "Phone state permission is required" kehta
        // tha, lekin PERMISSIONS array mein READ_PHONE_STATE hai hi nahi —
        // ye location, storage, camera permissions maangta hai. Message
        // ab sahi permissions describe karta hai.
        builder.setMessage("Location, storage and camera permissions are required to continue. Please grant the permissions.")

        builder.setPositiveButton("Grant Permission") { _, _ ->
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            val uri = Uri.fromParts("package", packageName, null)
            intent.data = uri
            startActivity(intent)
        }

        builder.setNegativeButton("Cancel") { dialog, _ -> dialog.dismiss() }

        val dialog = builder.create()
        dialog.show()
    }

    private fun askDynamicPermission() {
        if (!hasPermissions(this, *PERMISSIONS)) {
            ActivityCompat
                .requestPermissions(this, PERMISSIONS, PERMISSION_ALL)
        }
    }

    private fun isPermissionGranted(): Boolean {
        // ── FIX: ab actual runtime permission state check hoti hai,
        // stale "phone_state_permission" pref flag ke bajaye. Pehle
        // agar permissions app-install ke time hi granted ho jaati
        // thi, to askDynamicPermission() kabhi requestPermissions()
        // call nahi karta tha, isliye onRequestPermissionsResult()
        // kabhi fire nahi hota tha, aur ye flag hamesha "false" reh
        // jaati thi — login button hamesha "Permission Required"
        // dialog dikhata rehta tha chahe permissions already granted hon.
        return hasPermissions(this, *PERMISSIONS)
    }

    var user = ""
    var passwordd = ""
    private fun hasPermissions(
        context: Context?,
        vararg permissions: String?,
    ): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && context != null) {
            for (permission in permissions) {
                if (ActivityCompat.checkSelfPermission(
                        context, permission!!
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    return false
                }
            }
        }
        return true
    }

    @SuppressLint("MissingPermission", "HardwareIds")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            PERMISSION_ALL -> {
                // ── FIX: pehle sirf grantResults[0] check hota tha, matlab
                // agar pehli permission (location) allow ho aur baaki
                // (camera/storage) deny ho jaayein, tab bhi "Permission
                // Granted" dikha deta tha. Ab saari requested permissions
                // check hoti hain.
                val allGranted = grantResults.isNotEmpty() &&
                        grantResults.all { it == PackageManager.PERMISSION_GRANTED }

                if (allGranted) {
                    toast("Permission Granted")
                } else {
                    toast("Permission Denied")
                }
            }
        }
    }

    private fun getVersion() {
        try {
            val pInfo = packageManager.getPackageInfo(packageName, 0)
            versionString = pInfo.versionName
            binding?.textViewVersion?.text = "Version : $versionString"
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
        }
    }

    private var versionString: String? = null

    private fun checkForFlexibleUpdate() {
        appUpdateManager = AppUpdateManagerFactory.create(this)
        val appUpdateInfoTask = appUpdateManager.appUpdateInfo

        appUpdateInfoTask.addOnSuccessListener { appUpdateInfo ->
            if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
            ) {
                // Start the update
                appUpdateManager.startUpdateFlowForResult(
                    appUpdateInfo,
                    AppUpdateType.FLEXIBLE,
                    this,
                    REQUEST_CODE_UPDATE
                )
            }
        }

        // Listener to notify when download is done
        appUpdateManager.registerListener(installStateUpdatedListener)
    }

    private val installStateUpdatedListener = InstallStateUpdatedListener { state ->
        if (state.installStatus() == InstallStatus.DOWNLOADED) {
            showUpdateReadyNotification()
        }
    }

    override fun onResume() {
        super.onResume()
//        checkForFlexibleUpdate()
    }

    private fun showUpdateReadyNotification() {
        Toast.makeText(this, "Update downloaded. Restart to apply.", Toast.LENGTH_LONG).show()
        appUpdateManager.completeUpdate() // This restarts the app
    }


    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_UPDATE && resultCode != Activity.RESULT_OK) {
            Toast.makeText(this, "Update flow failed! Result code: $resultCode", Toast.LENGTH_SHORT)
                .show()
        }
    }


    fun CreditProfileResponse.toEntity(): CreditProfileEntity {
        val documentIdMap = mapOf(
            1 to "PAN Card",
            2 to "Aadhaar Card",
            3 to "Bank Account"
        )

        // ✅ If SolarSolution is null, insert minimal data
        if (SolarSolution == 0) {
            return CreditProfileEntity(
                uuid = uuid,
                purchaseMode = "",
                purchaseModeOther = null,
                loanSource = null,
                loanSourceOther = null,
                activeLoan = "",
                unpaidAmount = null,
                attendMeetings = "",
                previousSHGLoan = "",
                loanPurpose = null,
                shgActiveLoan = null,
                shgLoanSource = null,
                needSupport = "",
                document = "",
                loanAmount = "",
                initiationDate = "",
                disbursementDate = null,
                loanOutcome = "",
                applicationRejectedReason = null,
                rejectionReasonOther = null,
                emiDuration = null,
                emiAmount = null,
                beneficiaryId = BeneficiaryId,
                isExported = 1,
                recordDateTime = SynDate,
                AreYouAMemberofSHG = "",
                DidYouTakeAnyLoanForSolarInstallation = DidYouTakeAnyLoanForSolarInstallation,
                FromWhereDidYouTakeTheLoan = FromWhereDidYouTakeTheLoan,
                LoanAmountDisbursed = LoanAmountDisbursed
            )
        }
        val date = Date() // or from DB
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val dateString = formatter.format(date)
        // ✅ If SolarSolution is 1 or 4, return minimal version with mapped purchaseMode
        if (SolarSolution == 1 || SolarSolution == 4) {
            return CreditProfileEntity(
                uuid = uuid ?: UUID.randomUUID().toString(),
                purchaseMode = when (SolarSolution) {
                    1 -> "Pay full cash / online transfer"
                    4 -> "Exchange"
                    else -> "--select--"
                },
                purchaseModeOther = null,
                loanSource = null,
                loanSourceOther = null,
                activeLoan = "",
                unpaidAmount = null,
                attendMeetings = "",
                previousSHGLoan = "",
                loanPurpose = null,
                shgActiveLoan = null,
                shgLoanSource = null,
                needSupport = "",
                document = "",
                loanAmount = "",
                initiationDate = "",
                disbursementDate = null,
                loanOutcome = "",
                applicationRejectedReason = null,
                rejectionReasonOther = null,
                emiDuration = null,
                emiAmount = null,
                beneficiaryId = BeneficiaryId,
                isExported = 1,
                recordDateTime = SynDate ?: dateString,
                AreYouAMemberofSHG = "",
                DidYouTakeAnyLoanForSolarInstallation = "",
                FromWhereDidYouTakeTheLoan = "",
                LoanAmountDisbursed = LoanAmountDisbursed ?:""
            )
        }

        // ✅ Normal processing
        val documentNamesCsv = IdentificationId
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.mapNotNull { documentIdMap[it] }
            ?.joinToString(",") ?: ""

        return CreditProfileEntity(
            uuid = uuid ?: UUID.randomUUID().toString(),
            purchaseMode = when (SolarSolution) {
                1 -> "Pay full cash / online transfer"
                2 -> "Get a loan"
                3 -> "Pay full cash / online transfer or Get a loan"
                4 -> "Exchange"
                5 -> "Other"
                else -> "--select--"
            },
            purchaseModeOther = SolarSolutionOther,
            loanSource = when (Getloan) {
                1 -> "Bank"
                2 -> "SHG"
                3 -> "Relative/Friend"
                4 -> "Local Lender"
                5 -> "Private Microfinance"
                6 -> "Other"
                else -> null
            },
            loanSourceOther = Getloan_Other,
            activeLoan = if (ActiveLoan == "1") "Yes" else "No",
            unpaidAmount = UnpaidAmount,
            attendMeetings = if (SHGMeetingsPresent == "1") "Yes" else "No",
            previousSHGLoan = if (LoanSHGPreviously == "1") "Yes" else "No",
            loanPurpose = LoanPurpose,
            shgActiveLoan = when (SHGTaken ?: "") {
                "1" -> "Yes"
                "2" -> "No"
                "3" -> "Can't Say"
                else -> null
            },
            shgLoanSource = when (shgLoanSource) {
                "1" -> "Bank"
                "2" -> "VO"
                "3" -> "CLF"
                else -> null
            },
            needSupport = if (SHGFold == "1") "Yes" else "No",
            document = documentNamesCsv,
            loanAmount = LoanAmount ?: "",
            initiationDate = LoanProcessDate ?: "",
            disbursementDate = LoanDisbursementDate,
            loanOutcome = if (IsApprovedRejected == 2) "Rejected" else "Approved",
            applicationRejectedReason = when (ApplicationRejected) {
                1 -> "Invalid documents"
                2 -> "Ineligible"
                3 -> "Bad debt record"
                4 -> "Lack of fund"
                5 -> "Other"
                else -> null
            },
            rejectionReasonOther = ApplicationRejected_Other,
            emiDuration = EMIDuration,
            emiAmount = EMIAmount,
            beneficiaryId = BeneficiaryId,
            isExported = 1,
            recordDateTime = SynDate ?: dateString,
            AreYouAMemberofSHG = "",
            DidYouTakeAnyLoanForSolarInstallation = DidYouTakeAnyLoanForSolarInstallation ?: "",
            FromWhereDidYouTakeTheLoan = FromWhereDidYouTakeTheLoan ?: "",
            LoanAmountDisbursed = LoanAmountDisbursed?:""
        )
    }

    val date = Date() // or from DB
    val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
    val dateString = formatter.format(date)
    fun EnergyRequirementResponse.toEntity(): EnergyRequirnmentRoom {
        val assessmentMap = mapOf(
            1 to "Field Officer",
            2 to "Field Supervisor",
            3 to "Vendor Technician",
            4 to "OJAS Engineer",
            5 to "Other"
        )

        val assessmentBy = TechnicalAssessment
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.mapNotNull { assessmentMap[it] }
            ?.joinToString(",") ?: ""

        val proposedBy = when (InstallationProposed) {
            1 -> "Field Officer"
            2 -> "Field Supervisor"
            3 -> "Vendor Technician"
            4 -> "OJAS Engineer"
            5 -> "Other"
            else -> "--select--"
        }

        return EnergyRequirnmentRoom(
            uuid = uuid ?: UUID.randomUUID().toString(),
            technicalLoad = LoadEnterprisekW ?: "",
            assessmentBy = assessmentBy,
            capacityProposed = CapacityInstallation.toString(),
            proposedBy = proposedBy,
            capacityInstalled = SolarPVInstalledkW.toString(),
            recordDate = SynDate ?: dateString,
            isExported = 1,
            beneficiaryID = BeneficiaryId,
            TechnicalAssessment_Other = TechnicalAssessment_Other ?: ""
        )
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
            isExported = 1,
            beneficiaryID = BeneficiaryId,
            enterpriseImagePath = "",

            NoofWomenEntrepreneurs =
                NoofWomenEntrepreneurs?.toString()
                    ?.takeIf { !it.equals("null", true) }
                    ?: "",

            NameofWomenEntrepreneurs =
                NameofWomenEntrepreneurs?.toString()
                    ?.takeIf { !it.equals("null", true) }
                    ?: "",

            isExportedImage = 1,

            NameofLocalProvider =
                NameofLocalProvider?.toString()
                    ?.takeIf { !it.equals("null", true) }
                    ?: "",

            Latitude = Latitude,
            Longitude = Longitude,
            Location = Location,
            ID = ID,
            MonthlyAmountSaved = MonthlyAmountSaved,
            UpdatedBy = UpdatedBy,
            EnterpriseImagePathRoot = EnterpriseImagePathRoot,
            SolarPowerVInstalledkw = SolarPowerVInstalledkw,

            // Existing
            IsBattery = if (
                !BatteryName.isNullOrBlank() ||
                !BatteryWarranty.isNullOrBlank()
            ) 1 else 0,

            // =========================
            // New Fields
            // =========================
            IsInstSptSchemeSubsidy = IsInstSptSchemeSubsidy,

            IfYesSchemeSubsidy =
                IfYesSchemeSubsidy
                    ?.takeIf { !it.equals("null", true) }
                    ?: "",

            TypeOfInstallationId = TypeOfInstallationId
        )
    }


}
