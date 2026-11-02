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
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.app.ActivityCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.pci.dewee_bihar.R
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
import com.pci.dewee_bihar.utill.NetworkUtils
import com.pci.dewee_bihar.utill.toast
import com.pixplicity.easyprefs.library.Prefs
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/* ───────────────────────── Theme ───────────────────────── */

private val Forest = Color(0xFF0F4C3A)
private val ForestDeep = Color(0xFF082E23)
private val Paddy = Color(0xFF2E9E6B)
private val Clay = Color(0xFFC03A2B)
private val Ink = Color(0xFF14231D)
private val InkSoft = Color(0xFF5F6E67)

private val LoginColors: ColorScheme = lightColorScheme(
    primary = Forest,
    onPrimary = Color.White,
    surface = Color.White,
    onSurface = Ink,
)

private data class InfoDialog(val title: String, val message: String)

/* ───────────────────────── Activity ───────────────────────── */

class LoginActivityCompose : AppCompatActivity() {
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
    private lateinit var appUpdateManager: AppUpdateManager

    // UI state
    private var isLoggingIn by mutableStateOf(false)
    private var loadingMessage by mutableStateOf("")
    private var infoDialog by mutableStateOf<InfoDialog?>(null)
    private var showPermissionDialog by mutableStateOf(false)
    private var versionText by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        Prefs.Builder()
            .setContext(this)
            .setMode(ContextWrapper.MODE_PRIVATE)
            .setPrefsName(packageName)
            .setUseDefaultSharedPreference(true)
            .build()
        askDynamicPermission()
//        checkForFlexibleUpdate()
        getVersion()

        appDatabase = AppDatabase(this)
        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        repository = Repository(api, appDatabase)

        setContent {
            MaterialTheme(colorScheme = LoginColors) {
                LoginScreen(
                    version = versionText,
                    isLoggingIn = isLoggingIn,
                    loadingMessage = loadingMessage,
                    infoDialog = infoDialog,
                    showPermissionDialog = showPermissionDialog,
                    onLogin = { u, p -> attemptLogin(u, p) },
                    onDismissInfo = { infoDialog = null },
                    onGrantPermission = {
                        showPermissionDialog = false
                        openAppSettings()
                    },
                    onDismissPermission = { showPermissionDialog = false },
                    onClearData = { clearAppData() },
                )
            }
        }
    }

    /* ───────────── Login (same logic as before) ───────────── */

    private fun attemptLogin(username: String, password: String) {

        if (!isPermissionGranted()) {
            showPermissionDialog = true
            return
        }

        lifecycleScope.launch {

            // ==========================================
            // SINGLE USER LOGIN CHECK
            // ==========================================
            // If another user is already saved in the local DB on this device,
            // don't let a different username log in.
            val existingUser = repository.getUser()

            if (existingUser != null &&
                !existingUser.UserName.equals(username, ignoreCase = true)
            ) {
                infoDialog = InfoDialog(
                    "Already Logged In",
                    "इस डिवाइस में पहले से \"${existingUser.UserName}\" यूज़र लॉगिन है।\n\n" +
                            "नए यूज़र से लॉगिन करने से पहले कृपया पहले वाले यूज़र को लॉगआउट करें।"
                )
                return@launch
            }

            val localUserCount = repository.getUser(username, password)

            if (localUserCount > 0) {
                Prefs.putString("userStatus", "1")
                Prefs.putString("username", username)
                Prefs.putString("password", password)

                startActivity(Intent(this@LoginActivityCompose, DashboardActivityCompose::class.java))
                finish()
                return@launch
            }

            val beneficiaryCount = repository.getPendingBeneficiaryCount()
            val creditProfileCount = repository.getPendingCreditProfileCount()
            val installationCount = repository.getPendingInstallationCount()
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

                if (beneficiaryCount > 0) message += "Beneficiary data pending upload : $beneficiaryCount\n"
                if (creditProfileCount > 0) message += "Credit Profile pending upload : $creditProfileCount\n"
                if (installationCount > 0) message += "Installation pending upload : $installationCount\n"
                if (referralCount > 0) message += "Referral pending upload : $referralCount\n"
                if (energyCount > 0) message += "Energy Requirement pending upload : $energyCount\n"

                message += "\nPlease upload pending data first."

                infoDialog = InfoDialog("Upload Pending", message)
                return@launch
            }

            // ==========================================
            // INTERNET CHECK
            // ==========================================
            if (!NetworkUtils.isNetworkAvailable(this@LoginActivityCompose)) {
                toast("Please ensure that you have active internet connection")
                return@launch
            }

            loadingMessage = getString(R.string.please_wait_logging_in_to_app)
            isLoggingIn = true

            try {
                val loginRequestModel = LoginRequestModel(password, true, username)

                val authResponse = repository.userLoginNewPhase3(loginRequestModel)

                // ==========================================
                // INVALID LOGIN
                // ==========================================
                if (!authResponse.Message.isNullOrEmpty()) {
                    if (authResponse.Message == "Invalid credentials.") {
                        toast("Invalid credentials, please login again")
                    } else {
                        toast("Server Error")
                    }
                    return@launch
                }

                // ==========================================
                // EMPTY USER
                // ==========================================
                if (authResponse.User.isNullOrEmpty()) {
                    toast("यूज़र नहीं मिला। कृपया सही लॉगिन करें")
                    return@launch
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
                repository.insertAllEnterpriseCategoryData(authResponse.mstEnterpriseCategory!!)
                repository.insertAllSolarService(authResponse.mstTypeofSolarServices!!)

                // SURYA SAKHI
                authResponse.SuryaSakhi?.let { list ->
                    val updatedList = list.map { it.copy(IsExported = 1) }
                    repository.saveSuryaSakhiLoginData(updatedList)
                }

                // BENEFICIARY
                if (!authResponse.BFYD.isNullOrEmpty()) {
                    authResponse.BFYD.forEach {
                        it.isExported = 1
                        it.isExportedImage = 1
                    }
                    repository.saveBeneficaryMasterNewBihar(authResponse.BFYD)
                }

                // CLF
                authResponse.CLFMeeting?.forEach { item ->
                    if (!item.uuid.isNullOrEmpty()) {
                        item.isExported = 1
                        repository.saveCLFInfo(item)
                    }
                }

                // SOLAR SHOP
                authResponse.SolarShop?.forEach { item ->
                    item.isExported = 1
                    repository.insertSolarData(item)
                }

                // REFERRAL
                authResponse.Referral?.forEach { item ->
                    item.isExported = 1
                    repository.saveReffralLocalData(item)
                }

                // CREDIT PROFILE
                authResponse.CreditProfile
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { list ->
                        repository.insertLoanFormList(list.map { it.toEntity() })
                    }

                // ENERGY REQUIREMENT
                authResponse.EnergyRequirement
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { list ->
                        repository.insertEnergyRequirementsList(list.map { it.toEntity() })
                    }

                // INSTALLATION
                authResponse.InstallationCommission
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { list ->
                        repository.insertInstallmentsList(list.map { it.toEntity() })
                    }

                // SAVE LOGIN USER
                repository.saveUser1(User(username, password))

                authResponse.CustomerProfile
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { responses ->
                        repository.saveCustomerProfile(responses.toCustomerProfileEntities())
                    }
                authResponse.PMSuryaGhar
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { responses ->
                        repository.savePMSuryaGharALLDataUploaded(responses.toPMSuryaGharEntities())
                    }
                val installations =
                    authResponse.InstallationCapacityBR.orEmpty().toInstallationEntitiesBihar()
                repository.insertAllInstalltionBihar(installations)

                Prefs.putString("username", username)
                Prefs.putString("password", password)
                Prefs.putString("userId", authResponse.User[0].Id)

                isLoggingIn = false

                startActivity(Intent(this@LoginActivityCompose, DashboardActivityCompose::class.java))
                finish()

            } catch (e: Exception) {
                toast(e.message ?: "Server error, try again")
            } finally {
                isLoggingIn = false
            }
        }
    }

    /* ───────────── Permissions / misc ───────────── */

    private fun clearAppData() {
        try {
            // clearing app data
            (getSystemService(ACTIVITY_SERVICE) as ActivityManager).clearApplicationUserData()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        intent.data = Uri.fromParts("package", packageName, null)
        startActivity(intent)
    }

    private fun askDynamicPermission() {
        if (!hasPermissions(this, *PERMISSIONS)) {
            ActivityCompat.requestPermissions(this, PERMISSIONS, PERMISSION_ALL)
        }
    }

    private fun isPermissionGranted(): Boolean {
        return Prefs.getString("phone_state_permission", "false") == "true"
    }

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
            versionText = "Version : ${pInfo.versionName}"
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
        }
    }

    /* ───────────── In-app update (currently not called, kept as before) ───────────── */

    private fun checkForFlexibleUpdate() {
        appUpdateManager = AppUpdateManagerFactory.create(this)
        val appUpdateInfoTask = appUpdateManager.appUpdateInfo

        appUpdateInfoTask.addOnSuccessListener { appUpdateInfo ->
            if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
            ) {
                appUpdateManager.startUpdateFlowForResult(
                    appUpdateInfo,
                    AppUpdateType.FLEXIBLE,
                    this,
                    REQUEST_CODE_UPDATE
                )
            }
        }
        appUpdateManager.registerListener(installStateUpdatedListener)
    }

    private val installStateUpdatedListener = InstallStateUpdatedListener { state ->
        if (state.installStatus() == InstallStatus.DOWNLOADED) {
            showUpdateReadyNotification()
        }
    }

    private fun showUpdateReadyNotification() {
        Toast.makeText(this, "Update downloaded. Restart to apply.", Toast.LENGTH_LONG).show()
        appUpdateManager.completeUpdate()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_UPDATE && resultCode != Activity.RESULT_OK) {
            Toast.makeText(this, "Update flow failed! Result code: $resultCode", Toast.LENGTH_SHORT)
                .show()
        }
    }

    /* ───────────── Server → Room mappers (unchanged) ───────────── */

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
                LoanAmountDisbursed = LoanAmountDisbursed ?: ""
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
            LoanAmountDisbursed = LoanAmountDisbursed ?: ""
        )
    }

    val date = Date() // or from DB
    val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
    val dateString: String = formatter.format(date)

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

/* ───────────────────────── Screen ───────────────────────── */

@Composable
private fun LoginScreen(
    version: String,
    isLoggingIn: Boolean,
    loadingMessage: String,
    infoDialog: InfoDialog?,
    showPermissionDialog: Boolean,
    onLogin: (username: String, password: String) -> Unit,
    onDismissInfo: () -> Unit,
    onGrantPermission: () -> Unit,
    onDismissPermission: () -> Unit,
    onClearData: () -> Unit,
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var usernameError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

    fun submit() {
        val u = username.trim()
        val p = password.trim()
        usernameError = if (u.isEmpty()) "Enter Username" else null
        passwordError = if (p.isEmpty()) "Enter Password" else null
        if (u.isNotEmpty() && p.isNotEmpty()) onLogin(u, p)
    }

    Box(Modifier.fillMaxSize()) {
        // Background image + dark scrim so the card and text stay readable
        Image(
            painter = painterResource(R.drawable.login_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(ForestDeep.copy(alpha = 0.55f), ForestDeep.copy(alpha = 0.25f), ForestDeep.copy(alpha = 0.65f))
                    )
                )
        )

        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            BoxWithConstraints(Modifier.weight(1f)) {
                val minH = maxHeight
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = minH)
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Card(
                        modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth(),
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Image(
                                painter = painterResource(R.drawable.login_logo_jwire),
                                contentDescription = "PCI Logo",
                                modifier = Modifier.size(88.dp),
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                stringResource(R.string.app_name),
                                color = Ink,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Sign in to continue",
                                color = InkSoft,
                                style = MaterialTheme.typography.bodyMedium,
                            )

                            Spacer(Modifier.height(22.dp))

                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it; usernameError = null },
                                label = { Text("Username") },
                                singleLine = true,
                                isError = usernameError != null,
                                supportingText = { usernameError?.let { Text(it) } },
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors(),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                modifier = Modifier.fillMaxWidth(),
                            )

                            Spacer(Modifier.height(6.dp))

                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it; passwordError = null },
                                label = { Text("Password") },
                                singleLine = true,
                                isError = passwordError != null,
                                supportingText = { passwordError?.let { Text(it) } },
                                visualTransformation =
                                    if (showPassword) VisualTransformation.None
                                    else PasswordVisualTransformation(),
                                trailingIcon = {
                                    TextButton(onClick = { showPassword = !showPassword }) {
                                        Text(
                                            if (showPassword) "Hide" else "Show",
                                            color = Forest,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors(),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(onDone = { submit() }),
                                modifier = Modifier.fillMaxWidth(),
                            )

                            Spacer(Modifier.height(14.dp))

                            Button(
                                onClick = { submit() },
                                enabled = !isLoggingIn,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Forest),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                            ) {
                                Text("Log in", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    if (version.isNotBlank()) {
                        Text(
                            version,
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.18f))
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                        Spacer(Modifier.height(14.dp))
                    }

                    OutlinedButton(
                        onClick = { showClearConfirm = true },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White,
                            contentColor = Clay,
                        ),
                    ) {
                        Text("Clear App Local Data", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Warning banner (always visible at the bottom)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFFFF4E0))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    tint = Color(0xFFD97706),
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    "सबसे पहले, अन-अपलोड किए गए डेटा को अपलोड करें, फिर रीसेट के लिए Clear App Local Data दबाएं",
                    color = Color(0xFF9A2A1B),
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }

    /* ── Dialogs ── */

    infoDialog?.let { d ->
        AlertDialog(
            onDismissRequest = onDismissInfo,
            shape = RoundedCornerShape(24.dp),
            containerColor = Color.White,
            title = { Text(d.title, fontWeight = FontWeight.Bold) },
            text = { Text(d.message, color = InkSoft) },
            confirmButton = {
                TextButton(onClick = onDismissInfo) {
                    Text("OK", color = Forest, fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    if (showPermissionDialog) {
        AlertDialog(
            onDismissRequest = onDismissPermission,
            shape = RoundedCornerShape(24.dp),
            containerColor = Color.White,
            title = { Text("Permission Required", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Phone state permission is required for login. Please grant the permission.",
                    color = InkSoft,
                )
            },
            confirmButton = {
                TextButton(onClick = onGrantPermission) {
                    Text("Grant Permission", color = Forest, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissPermission) { Text("Cancel", color = InkSoft) }
            },
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = Color.White,
            title = { Text("Clear App Local Data?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "सारा लोकल डेटा डिलीट हो जाएगा। कृपया पहले अन-अपलोड किया हुआ डेटा अपलोड कर लें।",
                    color = InkSoft,
                )
            },
            confirmButton = {
                TextButton(onClick = { showClearConfirm = false; onClearData() }) {
                    Text("Clear", color = Clay, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel", color = InkSoft) }
            },
        )
    }

    if (isLoggingIn) {
        Dialog(onDismissRequest = {}) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
            ) {
                Row(
                    modifier = Modifier.padding(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(
                        color = Forest,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(32.dp),
                    )
                    Spacer(Modifier.width(18.dp))
                    Text(loadingMessage, color = Ink)
                }
            }
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Forest,
    focusedLabelColor = Forest,
    cursorColor = Forest,
    focusedTextColor = Ink,
    unfocusedTextColor = Ink,
)