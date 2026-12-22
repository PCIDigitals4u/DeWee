package com.pci.dewee.ui

import android.app.ActivityManager
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Female
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.pci.dewee.ui.beneficiaryMoreInfo.creditProfile.CreditProfileEntity
import com.pci.dewee.ui.beneficiaryMoreInfo.creditProfile.CreditProfileResponse
import com.pci.dewee.ui.beneficiaryMoreInfo.energyRequirenment.EnergyRequirementResponse
import com.pci.dewee.ui.beneficiaryMoreInfo.energyRequirenment.EnergyRequirnmentRoom
import com.pci.dewee.ui.beneficiaryMoreInfo.installingAndCommisiong.InstallationCommissionResponse
import com.pci.dewee.ui.beneficiaryMoreInfo.installingAndCommisiong.InstalltionEntity
import com.pci.dewee.ui.clf.ClfListActivity
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.db.User
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.gp.GPAddActivity
import com.pci.dewee.ui.login.LoginRequestModel
import com.pci.dewee.ui.login.TblBeneficiaryActivityCompose
import com.pci.dewee.ui.login.benifisheryListQaa.QaaBeneficiaryActivity
import com.pci.dewee.ui.refral.ReffralListActivityCompose
import com.pci.dewee.ui.solar.SolarListActivity
import com.pci.dewee.ui.solar.SolarListActivityCompose
import com.pci.dewee.ui.suryaSakhi.SuryaSakhiListActivity
import com.pci.dewee.utill.NetworkUtils
import com.pixplicity.easyprefs.library.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/* ───────────────────────── Theme (same colors as before) ───────────────────────── */

private val Forest = Color(0xFF0F4C3A)
private val ForestDeep = Color(0xFF082E23)
private val Paddy = Color(0xFF2E9E6B)
private val Sun = Color(0xFFF2A93B)
private val Sky = Color(0xFF2F80C9)
private val Clay = Color(0xFFD1623F)
private val Plum = Color(0xFF7B4FB3)
private val Teal = Color(0xFF14909A)
private val Canvas = Color(0xFFF4F7F5)
private val Ink = Color(0xFF14231D)
private val InkSoft = Color(0xFF5F6E67)

private val DashColors: ColorScheme = lightColorScheme(
    primary = Forest,
    onPrimary = Color.White,
    background = Canvas,
    surface = Color.White,
    onSurface = Ink,
)

/* ───────────────────────── Models ───────────────────────── */

private data class DashUser(
    val name: String,
    val userName: String,
    val roleId: String?,
    val roleName: String? = null,
)

private data class DashItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit,
)

/* ───────────────────────── Activity ───────────────────────── */

class DashboardScreenCompose : AppCompatActivity() {

    private lateinit var repository: Repository
    private lateinit var appDatabase: AppDatabase

    private var dashUser by mutableStateOf<DashUser?>(null)
    private var versionName by mutableStateOf("")
    private var isRefreshing by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Prefs safe-init (agar process kill ke baad seedha Dashboard khule)
        Prefs.Builder()
            .setContext(this)
            .setMode(ContextWrapper.MODE_PRIVATE)
            .setPrefsName(packageName)
            .setUseDefaultSharedPreference(true)
            .build()

        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        appDatabase = AppDatabase(this)
        repository = Repository(api, appDatabase)

        versionName = readVersion()

        // QAA: menu nahi, seedha beneficiary list (role pichhle login se Prefs me hai)
        if (isQaa(null)) {
            openQaaList()
            return
        }

        setContent {
            MaterialTheme(colorScheme = DashColors) {
                DashboardScreen(
                    user = dashUser,
                    version = versionName,
                    items = buildItems(dashUser),
                    isRefreshing = isRefreshing,
                    onRefresh = { refreshData() },
                    onLogoutConfirmed = { clearUserData() },
                )
            }
        }
    }

    // Reload name / username / role every time we come back to the dashboard
    override fun onResume() {
        super.onResume()
        loadUser()
    }

    private fun loadUser() {
        lifecycleScope.launch {
            val user = repository.getUser()
            Prefs.putString("RoleName",user?.RoleName)
            Prefs.putString("TypeOfApplication",user?.TypeOfApplication)
            // Pehli baar login (Prefs me role abhi aaya): seedha QAA list
            if (user?.RoleName.equals("QAA", ignoreCase = true)) {
                openQaaList()
                return@launch
            }
            dashUser = user?.let {
                DashUser(
                    name = it.Name.orEmpty(),
                    userName = it.UserName.orEmpty(),
                    roleId = it.UserRoleId?.toString(),
                    roleName = it.RoleName,
                )
            }
        }
    }

    /* ───────────── REFRESH: login API call + local save (sab yahin) ───────────── */

    private fun refreshData() {
        if (isRefreshing) return

        val username = Prefs.getString("username", "") ?: ""
        val password = Prefs.getString("password", "") ?: ""
        if (username.isBlank() || password.isBlank()) {
            toastLong("Credentials nahi mile, dobara login karein")
            return
        }

        if (!NetworkUtils.isNetworkAvailable(this)) {
            toastLong("Please ensure that you have active internet connection")
            return
        }

        lifecycleScope.launch {
            isRefreshing = true
            try {
                // 1) Pending (unsynced) data check — warna server data local ko overwrite kar dega
                val pending = repository.getPendingBeneficiaryCount() +
                        repository.getPendingCreditProfileCount() +
                        repository.getPendingInstallationCount() +
                        repository.getPendingReferralCount() +
                        repository.getPendingEnergyCount()

                if (pending > 0) {
                    toastLong("पहले pending data upload करें ($pending records)")
                    return@launch
                }

                // 2) Login API call
                val authResponse = repository.userLoginNewPhase3(
                    LoginRequestModel(password, true, username)
                )

                if (!authResponse.Message.isNullOrEmpty()) {
                    Log.e("Dashboard", "Server message: ${authResponse.Message}")
                    toastLong(
                        if (authResponse.Message == "Invalid credentials.") "Invalid credentials"
                        else "Server Error"
                    )
                    return@launch
                }

                if (authResponse.User.isNullOrEmpty()) {
                    toastLong("यूज़र नहीं मिला")
                    return@launch
                }

                // 3) Purana saara local data delete (response valid hai, ab safe hai)
                withContext(Dispatchers.IO) {
                    appDatabase.clearAllTables()
                }

                // 4) Fresh data save

                // ── Master data ──
                authResponse.District?.let { repository.saveDistrict(it) }
                authResponse.Block?.let { repository.saveBlock(it) }
                authResponse.State?.let { repository.saveState(it) }
                repository.saveUserMaster(authResponse.User)
                authResponse.GP?.let { repository.saveGP(it) }
                authResponse.TYPEEnterprise?.let { repository.saveTypeOfEnterprise(it) }
                authResponse.LoanSource?.let { repository.saveLoanSourceCredtProfile(it) }
                authResponse.EducationalAttainment?.let { repository.saveEducationData(it) }
                authResponse.mstEnterpriseCategory?.let {
                    repository.insertAllEnterpriseCategoryData(it)
                }

                // ── Surya Sakhi ──
                authResponse.SuryaSakhi?.let { list ->
                    repository.saveSuryaSakhiLoginData(list.map { it.copy(IsExported = 1) })
                }

                // ── Beneficiary ──
                if (!authResponse.BFYD.isNullOrEmpty()) {
                    authResponse.BFYD.forEach {
                        it.isExported = 1
                        it.isExportedImage = if (it.EnterpriseImgPath.isNullOrBlank()) 0 else 1
                    }
                    repository.saveBeneficaryMaster(authResponse.BFYD)
                }

                // ── CLF ──
                authResponse.CLFMeeting?.forEach { item ->
                    if (!item.uuid.isNullOrEmpty()) {
                        item.isExported = 1
                        repository.saveCLFInfo(item)
                    } else {
                        Log.w("CLF_INSERT", "Skipped item with null or empty uuid: $item")
                    }
                }

                // ── Solar shop ──
                authResponse.SolarShop?.forEach { item ->
                    item.isExported = 1
                    repository.insertSolarData(item)
                }

                // ── Referral ──
                authResponse.Referral?.forEach { item ->
                    item.isExported = 1
                    repository.saveReffralLocalData(item)
                }

                // ── Credit profile ──
                authResponse.CreditProfile
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { list -> repository.insertLoanFormList(list.map { it.toEntity() }) }

                // ── Energy requirement ──
                authResponse.EnergyRequirement
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { list ->
                        repository.insertEnergyRequirementsList(list.map { it.toEntity() })
                    }

                // ── Installation ──
                authResponse.InstallationCommission
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { list ->
                        repository.insertInstallmentsList(list.map { it.toEntity() })
                    }

                // ── Login user dobara save (clearAllTables ne ye bhi delete kar diya tha) ──
                repository.saveUser1(User(username, password))
                Prefs.putString("userId", authResponse.User[0].Id)

                loadUser()
                Toast.makeText(
                    this@DashboardScreenCompose,
                    "Data refresh ho gaya ✓",
                    Toast.LENGTH_SHORT
                ).show()

            } catch (e: Exception) {
                Log.e("Dashboard", "Refresh failed", e)
                toastLong(
                    when (e) {
                        is java.net.SocketTimeoutException -> "Connection timed out, please try again"
                        is java.net.UnknownHostException -> "No internet connection"
                        is com.google.gson.JsonSyntaxException ->
                            "Server response error, please contact support"
                        else -> e.message ?: "Server error, try again"
                    }
                )
            } finally {
                isRefreshing = false
            }
        }
    }

    private fun toastLong(msg: String) =
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()

    private fun buildItems(user: DashUser?): List<DashItem> {
        val list = mutableListOf(
            DashItem("Referral", "Refer a household", Icons.Default.Share, Sky) {
                open(ReffralListActivityCompose::class.java)
            },
            DashItem("Beneficiary", "Add & manage", Icons.Default.Person, Paddy) {
                // QAA role: saare beneficiaries ki list (District / Block / Village filter)
                if (isQaa(user)) open(QaaBeneficiaryActivity::class.java)
                else open(TblBeneficiaryActivityCompose::class.java)
            },
            DashItem("Solar", "Solar installations", Icons.Default.WbSunny, Sun) {
                open(SolarListActivityCompose::class.java)
            },
            DashItem("CLF", "Cluster federations", Icons.Default.Place, Teal) {
                open(ClfListActivity::class.java)
            },
            DashItem("Surya Sakhi", "Sakhi network", Icons.Default.Female, Clay) {
                open(SuryaSakhiListActivity::class.java)
            },
            DashItem("Reports", "Progress & numbers", Icons.AutoMirrored.Filled.List, Plum) {
                open(ReportDashboardActivity::class.java)
            },
        )

        // Add GP card only for roles 2, 6, 7 (same as before)
        if (user?.roleId in setOf("2", "6", "7")) {
            list += DashItem("Add GP", "Gram Panchayat", Icons.Default.Add, Forest) {
                open(GPAddActivity::class.java)
            }
        }
        return list
    }

    /** Role DB se (dashUser), na mile to login par save hua Prefs wala. */
    private fun isQaa(user: DashUser?): Boolean =
        (user?.roleName ?: Prefs.getString("RoleName", "")).equals("QAA", ignoreCase = true)

    /** QAA list kholo aur Dashboard band, taaki Back par menu na dikhe. */
    private fun openQaaList() {
        if (isFinishing) return
        startActivity(Intent(this, QaaBeneficiaryActivity::class.java))
        finish()
    }

    private fun open(cls: Class<*>) = startActivity(Intent(this, cls))

    private fun readVersion(): String = try {
        "v" + packageManager.getPackageInfo(packageName, 0).versionName
    } catch (e: PackageManager.NameNotFoundException) {
        e.printStackTrace()
        ""
    }

    private fun clearUserData() {
        try {
            (getSystemService(ACTIVITY_SERVICE) as ActivityManager).clearApplicationUserData()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

/* ───────────────────────── Response → Room entity mappers ─────────────────────────
   (LoginActivity wale hi mappers, yahan private copy)  */

private fun nowString(): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

private fun CreditProfileResponse.toEntity(): CreditProfileEntity {
    val dateString = nowString()
    val documentIdMap = mapOf(
        1 to "PAN Card",
        2 to "Aadhaar Card",
        3 to "Bank Account"
    )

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

private fun EnergyRequirementResponse.toEntity(): EnergyRequirnmentRoom {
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
        recordDate = SynDate ?: nowString(),
        isExported = 1,
        beneficiaryID = BeneficiaryId,
        TechnicalAssessment_Other = TechnicalAssessment_Other ?: ""
    )
}

private fun InstallationCommissionResponse.toEntity(): InstalltionEntity {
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
        recordDate = SynDate ?: nowString(),
        isExported = 1,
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

/* ───────────────────────── Screen ───────────────────────── */

@Composable
private fun DashboardScreen(
    user: DashUser?,
    version: String,
    items: List<DashItem>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onLogoutConfirmed: () -> Unit,
) {
    var showLogout by remember { mutableStateOf(false) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Header(
                    user = user,
                    version = version,
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    onLogout = { showLogout = true },
                )
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    "What would you like to do?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
            }
            itemsIndexed(
                items,
                key = { _, it -> it.title },
                // if the count is odd, the last card stretches across the full width
                span = { index, _ ->
                    if (index == items.lastIndex && items.size % 2 == 1) GridItemSpan(maxLineSpan)
                    else GridItemSpan(1)
                },
            ) { index, item ->
                val isFullWidth = index == items.lastIndex && items.size % 2 == 1
                val isLeft = index % 2 == 0
                MenuCard(
                    item = item,
                    modifier = Modifier.padding(
                        start = if (isFullWidth || isLeft) 20.dp else 0.dp,
                        end = if (isFullWidth || !isLeft) 20.dp else 0.dp,
                    ),
                )
            }
        }
    }

    if (showLogout) {
        AlertDialog(
            onDismissRequest = { showLogout = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = Color.White,
            title = { Text("Logout", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "क्या आप सच में लॉगआउट करना चाहते हैं?\n\n" +
                            "लॉगआउट करने के बाद आपका सारा लोकल डेटा और सेव जानकारी डिलीट हो जाएगी।",
                    color = InkSoft,
                )
            },
            confirmButton = {
                TextButton(onClick = { showLogout = false; onLogoutConfirmed() }) {
                    Text("हाँ", color = Clay, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogout = false }) { Text("नहीं", color = InkSoft) }
            },
        )
    }
}

/* ───────────────────────── Header ───────────────────────── */

@Composable
private fun Header(
    user: DashUser?,
    version: String,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
            .background(Brush.linearGradient(listOf(ForestDeep, Forest, Paddy)))
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 16.dp, bottom = 28.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = user?.name?.trim()?.firstOrNull()?.uppercase() ?: "•",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Welcome back",
                        color = Color.White.copy(alpha = 0.75f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        text = user?.name.orEmpty().ifBlank { "—" },
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // 🔄 Refresh button
                IconButton(
                    onClick = onRefresh,
                    enabled = !isRefreshing,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f)),
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = Color.White,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Refresh data",
                            tint = Color.White,
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))

                // Logout button
                IconButton(
                    onClick = onLogout,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f)),
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = "Logout",
                        tint = Color.White,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(user?.userName.orEmpty().ifBlank { "—" })
                if (version.isNotBlank()) Pill(version)
            }
        }
    }
}

@Composable
private fun Pill(text: String) {
    Text(
        text = text,
        color = Color.White,
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.16f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

/* ───────────────────────── Cards ───────────────────────── */

@Composable
private fun MenuCard(item: DashItem, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = item.onClick),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(18.dp)) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(item.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(item.icon, contentDescription = null, tint = item.accent, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text(
                item.title,
                color = Ink,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                item.subtitle,
                color = InkSoft,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}