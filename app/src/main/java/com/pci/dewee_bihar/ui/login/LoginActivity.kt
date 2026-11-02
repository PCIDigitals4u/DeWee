package com.pci.dewee_bihar.ui.login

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
import com.pci.dewee_bihar.R
import com.pci.dewee_bihar.databinding.ActivityMainBinding
import com.pci.dewee_bihar.ui.DashboardActivity
import com.pci.dewee_bihar.ui.DashboardActivityCompose
import com.pci.dewee_bihar.ui.beneficiaryMoreInfo.creditProfile.CreditProfileEntity
import com.pci.dewee_bihar.ui.beneficiaryMoreInfo.creditProfile.CreditProfileResponse
import com.pci.dewee_bihar.ui.beneficiaryMoreInfo.energyRequirenment.EnergyRequirementResponse
import com.pci.dewee_bihar.ui.beneficiaryMoreInfo.energyRequirenment.EnergyRequirnmentRoom
import com.pci.dewee_bihar.ui.beneficiaryMoreInfo.installingAndCommisiong.InstallationCommissionResponse
import com.pci.dewee_bihar.ui.beneficiaryMoreInfo.installingAndCommisiong.InstalltionEntity
import com.pci.dewee_bihar.ui.data.db.AppDatabase
import com.pci.dewee_bihar.ui.data.db.User
import com.pci.dewee_bihar.ui.data.network.MyApi
import com.pci.dewee_bihar.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee_bihar.ui.data.repositry.Repository
import com.pci.dewee_bihar.ui.login.toPMSuryaGharEntities
import com.pci.dewee_bihar.utill.Coroutines
import com.pci.dewee_bihar.utill.DialogUtil
import com.pci.dewee_bihar.utill.NetworkUtils
import com.pci.dewee_bihar.utill.toast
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
        // Login Button Click
        /* btnLogin.setOnClickListener {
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
                 // Proceed with login
                 Coroutines.main {
                     val getUser = repository.getUser(
                         username, password
                     )
                     if (getUser < 1) {

                         DialogUtil.displayProgress(
                             this,
                             getString(R.string.please_wait_logging_in_to_app)
                         )
                         user = username
                         passwordd = password
                         if (NetworkUtils.isNetworkAvailable(this)) {
 //                            try {
                             val loginRequestModel = LoginRequestModel(
                                 passwordd, true, user
                             )
                             val authResponse =
                                 repository.userLoginNewPhase3(
                                     loginRequestModel
                                 )
                             if (!authResponse.Message.isNullOrEmpty()) {

                                 if (authResponse.Message == "Invalid credentials.") {
                                     // logout / session expire
                                     toast("Invalid credentials, please login again")
                                     DialogUtil.stopProgressDisplay()
 //                                    return@main
                                 }else{
                                     toast("Server Error")
                                     DialogUtil.stopProgressDisplay()
                                 }
                             }
                             else {
                                 if (authResponse.User.isNullOrEmpty()) {
                                     toast("यूज़र नहीं मिला। कृपया सही लॉगिन करें")
                                     DialogUtil.stopProgressDisplay()
                                 }else {

                                     repository.saveDistrict(authResponse.District!!)
                                     repository.saveBlock(authResponse.Block!!)
                                     repository.saveState(authResponse.State!!)
                                     repository.saveUserMaster(authResponse.User!!)
                                     repository.saveGP(authResponse.GP!!)
                                     repository.saveTypeOfEnterprise(authResponse.TYPEEnterprise!!)
                                     repository.saveLoanSourceCredtProfile(authResponse.LoanSource!!)
                                     repository.saveEducationData(authResponse.EducationalAttainment!!)
                                     repository.insertAllEnterpriseCategoryData(authResponse.mstEnterpriseCategory!!)
                                     authResponse.SuryaSakhi.let { list ->
                                         val updatedList = list!!.map { it.copy(IsExported = 1) }
                                         repository.saveSuryaSakhiLoginData(updatedList)
                                     }

                                     if (authResponse.BFYD != null && authResponse.BFYD.isNotEmpty()) {
                                         for (i in authResponse.BFYD) {
                                             i.isExported = 1
                                             i.isExportedImage = 1
                                         }
                                         repository.saveBeneficaryMaster(authResponse.BFYD)
                                     }
                                     authResponse.CLFMeeting!!.forEach { item ->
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
                                     authResponse.SolarShop!!.forEach { item ->
                                         item.isExported = 1
                                         repository.insertSolarData(item) // Save each item to the database
                                     }
                                     authResponse.Referral!!.forEach { item ->
                                         item.isExported = 1
                                         repository.saveReffralLocalData(item) // Save each item to the database
                                     }

                                     authResponse.CreditProfile.takeIf { it!!.isNotEmpty() }
                                         ?.let { list ->
                                             val creditEntities = list.map { it.toEntity() }
                                             repository.insertLoanFormList(creditEntities) // Should accept List<CreditProfileEntity>
                                         }

                                     authResponse.EnergyRequirement.takeIf { it!!.isNotEmpty() }
                                         ?.let { list ->
                                             val energyEntities = list.map { it.toEntity() }
                                             repository.insertEnergyRequirementsList(energyEntities) // Should accept List<EnergyRequirementEntity>
                                         }

                                     authResponse.InstallationCommission.takeIf { it!!.isNotEmpty() }
                                         ?.let { list ->
                                             val installEntities = list.map { it.toEntity() }
                                             repository.insertInstallmentsList(installEntities) // Should accept List<InstallationCommissionEntity>
                                         }


                                     val user = User(
                                         username,
                                         password,
                                     )
                                     repository.saveUser1(user)
                                     DialogUtil.stopProgressDisplay()
                                     Prefs.putString("username", username.toString())
                                     Prefs.putString("password", password.toString())
                                     Prefs.putString("userId", authResponse.User[0].Id)
                                     val intent = Intent(this, DashboardActivity::class.java)
                                     startActivity(intent)
                                 }
                             }
                             *//*}
                            catch (e: Exception) {
                                DialogUtil.stopProgressDisplay()
                                toast("Server error, try again")
                            }*//*
                        } else {
                            toast("Please ensure that you have active internet connection")

                        }
                    } else {
                        user = username.toString()
                        passwordd = password.toString()
                        Prefs.putString("userStatus", "1")
                        Prefs.putString("username", username.toString())
                        Prefs.putString("password", password.toString())
                        val intent = Intent(this, DashboardActivity::class.java)
                        startActivity(intent)
                        finish()
                    }
                }
            }


        }*/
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

                       /* startActivity(
                            Intent(this@LoginActivity, DashboardActivity::class.java)
                        )*/
                        startActivity(
                            Intent(this@LoginActivity,
                                DashboardActivityCompose::class.java)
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
                        // ==========================================

                        repository.saveDistrict(authResponse.District!!)
                        repository.saveBlock(authResponse.Block!!)
                        repository.saveState(authResponse.State!!)
                        repository.saveUserMaster(authResponse.User)
                        repository.saveGP(authResponse.GP!!)
                        repository.saveTypeOfEnterprise(authResponse.TYPEEnterprise!!)
                        repository.saveLoanSourceCredtProfile(authResponse.LoanSource!!)
                        repository.saveEducationData(authResponse.EducationalAttainment!!)
                        repository.insertAllEnterpriseCategoryData(
                            authResponse.mstEnterpriseCategory!!
                        )
                        repository.insertAllSolarService(
                            authResponse.mstTypeofSolarServices!!
                        )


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

                        if (!authResponse.BFYD.isNullOrEmpty()) {

                            authResponse.BFYD.forEach {

                                it.isExported = 1
                                it.isExportedImage = 1
                            }

                            repository.saveBeneficaryMasterNewBihar(
                                authResponse.BFYD
                            )
                        }

                        // ==========================================
                        // CLF
                        // ==========================================

                        authResponse.CLFMeeting?.forEach { item ->

                            if (!item.uuid.isNullOrEmpty()) {

                                item.isExported = 1

                                repository.saveCLFInfo(item)
                            }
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

                        // ==========================================
                        // SAVE LOGIN USER
                        // ==========================================

                        repository.saveUser1(
                            User(username, password)
                        )

                        authResponse.CustomerProfile
                            ?.takeIf { it.isNotEmpty() }
                            ?.let { responses ->
                                repository.saveCustomerProfile(
                                    responses.toCustomerProfileEntities()
                                )
                            }
                        authResponse.PMSuryaGhar
                            ?.takeIf { it.isNotEmpty() }
                            ?.let { responses ->
                                repository.savePMSuryaGharALLDataUploaded(
                                    responses.toPMSuryaGharEntities()
                                )
                            }
                        val installations = authResponse.InstallationCapacityBR.orEmpty().toInstallationEntitiesBihar()
                        repository.insertAllInstalltionBihar(installations)

                        Prefs.putString("username", username)
                        Prefs.putString("password", password)
                        Prefs.putString(
                            "userId",
                            authResponse.User[0].Id
                        )

                        DialogUtil.stopProgressDisplay()

                       /* startActivity(
                            Intent(
                                this@LoginActivity,
                                DashboardActivity::class.java
                            )
                        )*/
                        startActivity(
                            Intent(
                                this@LoginActivity,
                                DashboardActivityCompose::class.java
                            )
                        )

                        finish()

                    } catch (e: Exception) {

                        DialogUtil.stopProgressDisplay()

                        toast(
                            e.message ?: "Server error, try again"
                        )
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
        builder.setMessage("Phone state permission is required for login. Please grant the permission.")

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
        return Prefs.getString("phone_state_permission", "false") == "true"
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
            1 -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    //read phone state permission
                    toast("Permission Granted")
                    Prefs.putString("phone_state_permission", "true")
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
            isExported = 1, // Marked as synced
            beneficiaryID = BeneficiaryId,
            enterpriseImagePath = "",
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
            SolarPowerVInstalledkw = SolarPowerVInstalledkw

        )
    }


}