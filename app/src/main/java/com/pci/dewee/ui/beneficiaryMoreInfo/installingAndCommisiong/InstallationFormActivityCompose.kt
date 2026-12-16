package com.pci.dewee.ui.beneficiaryMoreInfo.installingAndCommisiong

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.Dialog
import android.app.ProgressDialog
import android.content.ContentValues
import android.content.Context
import android.content.ContentUris
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.drawable.ColorDrawable
import android.location.Geocoder
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.util.Log
import android.view.Gravity
import android.view.ViewGroup
import android.view.Window
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.pci.dewee.R
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.network.RetrofitClient
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.login.ImageUploadModelInstall
import com.pci.dewee.ui.login.ImageUploadResponse
import com.pci.dewee.ui.login.LoginRequestModel
import com.pci.dewee.ui.login.OpenImageDocument
import com.pci.dewee.ui.login.PersistentImageStore
import com.pci.dewee.ui.login.failureReason
import com.pci.dewee.ui.login.uploadedPath
import com.pci.dewee.ui.solar.SolarResponseObject
import com.pci.dewee.utill.ApiException
import com.pci.dewee.utill.AppConstant
import com.pci.dewee.utill.Coroutines
import com.pci.dewee.utill.DialogUtilNew
import com.pci.dewee.utill.GPSTracker
import com.pci.dewee.utill.NetworkUtils
import com.pci.dewee.utill.NoInternetException
import com.pixplicity.easyprefs.library.Prefs
import id.zelory.compressor.Compressor
import id.zelory.compressor.constraint.quality
import id.zelory.compressor.constraint.size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

// ── XML ke input filters (android:digits / inputType / maxLength) ──
private val LettersSpace: (String) -> Boolean =
    { s -> s.all { it in 'a'..'z' || it in 'A'..'Z' || it == ' ' } }
private val LettersDigitsSpace: (String) -> Boolean =
    { s -> s.all { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' || it == ' ' } }

private val CapacityRegex =
    Regex("^\\d{0,2}(\\.\\d{0,2})?$")   // setupCapacityInstalledWatcher wala filter
private val DecimalRegex = Regex("^\\d*\\.?\\d*$")              // numberDecimal
private val DigitsRegex = Regex("^\\d*$")                       // number
private const val MAX_SOLAR_WARRANTY_YEARS = 40                  // Solar Warranty: saal me

private const val API_TOKEN =
    "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg=="

private val ScreenBg = Color(0xFFF5F5F5)

// ─────────────────────────────────────────────────────────────
// Form state (XML ke views ki jagah)
// ─────────────────────────────────────────────────────────────
private class FormState {
    var locationText by mutableStateOf("")                 // tvLocation

    var installationDate by mutableStateOf("")
    var vendorName by mutableStateOf("")
    var localInstaller by mutableStateOf("")
    var commissioningDate by mutableStateOf("")
    var trainingDate by mutableStateOf("")
    var ghgEmission by mutableStateOf("")                  // XML me gone, par entity me jata hai
    var womenCount by mutableStateOf("")                   // XML me gone, par entity me jata hai
    var monthlySaved by mutableStateOf("")
    var capacity by mutableStateOf("")

    var womenEntCount by mutableStateOf("")                // numberInput
    val womenNames = mutableStateListOf<String>()          // dynamicFieldsContainer

    var inverterName by mutableStateOf("")
    var inverterWarranty by mutableStateOf("")

    // "Have you installed battery?" sawal hata diya gaya. Battery sirf Off Grid (2) / Hybrid (3) me hoti hai.
    var batteryName by mutableStateOf("")
    var batteryWarranty by mutableStateOf("")

    /** Battery Warranty sirf Off Grid / Hybrid me poochi jaati hai (mandatory). */
    fun needsBattery(): Boolean = installationTypeId == 2 || installationTypeId == 3

    /** Entity/server ke liye IsBattery: installation type se. 1 = Off Grid/Hybrid, 0 = On Grid/VFD, null = type chuna nahi */
    fun isBatteryValue(): Int? = when {
        installationTypeId == null -> null
        needsBattery() -> 1
        else -> 0
    }

    var solarName by mutableStateOf("")
    var solarWarranty by mutableStateOf("")
    var vfbName by mutableStateOf("")
    var vfbWarranty by mutableStateOf("")

    var maintenanceDue by mutableStateOf("")
    var customerContact by mutableStateOf("")

    // Handover Completion Date ab form me nahi dikhti; purani value entity/JSON ke liye bachi rehti hai
    var handoverDate by mutableStateOf("")

    // XML me initially visibility="gone" wale layouts (listeners aur populateForm inhe badalte hain)
    var showVendor by mutableStateOf(false)
    var showInverterW by mutableStateOf(false)
    var showVfbW by mutableStateOf(false)
    // Solar Name + Warranty ab mandatory hain, dono hamesha dikhte hain (showSolarW ki zaroorat nahi)

    var photoName by mutableStateOf("")                    // adarImageName
    var photoBitmap by mutableStateOf<Bitmap?>(null)       // imvGeoTagDisplay
    var remoteImageUrl by mutableStateOf("")               // EnterpriseImagePathRoot (Glide)
    val errors = mutableStateMapOf<String, String>()
    // Scheme / Subsidy
    var schemeSupported by mutableStateOf<Boolean?>(null)

    var schemeName by mutableStateOf("")

    // Type Of Installation
// 1 = On Grid
// 2 = Off Grid
// 3 = Hybrid
// 4 = VFD
    var installationTypeId by mutableStateOf<Int?>(null)

    /** Purana populateForm() */
    fun populate(data: InstalltionEntity) {
        installationDate = data.installationDate
        vendorName = data.vendorName.orEmpty()
        commissioningDate = data.commissioningDate.orEmpty()
        trainingDate = data.trainingDate.orEmpty()
        ghgEmission = data.ghgEmission.orEmpty()
        womenCount = data.womenCount.orEmpty()
        inverterName = data.inverterName.orEmpty()
        monthlySaved = data.MonthlyAmountSaved.orEmpty()
        inverterWarranty = data.inverterWarranty.orEmpty()
        batteryName = data.batteryName.orEmpty()
        batteryWarranty = data.batteryWarranty.orEmpty()
        solarName = data.solarName.orEmpty()
        solarWarranty = data.solarWarranty.orEmpty()
        vfbName = data.vfbMotorName.orEmpty()
        vfbWarranty = data.vfbWarranty.orEmpty()
        maintenanceDue = data.maintenanceDue.orEmpty()
        customerContact = data.customerContact.orEmpty()
        handoverDate = data.handoverDate.orEmpty()
        capacity = data.SolarPowerVInstalledkw.orEmpty()
        if (data.NoofWomenEntrepreneurs != "null") {
            womenEntCount = data.NoofWomenEntrepreneurs
            populateDynamicFieldsFromData(data.NameofWomenEntrepreneurs)
        }
        // "null" string ko empty bana do
        localInstaller = data.NameofLocalProvider.takeIf { !it.equals("null", true) } ?: ""

        // Conditionally show hidden fields (setText ke listeners ko ye override karta hai)
        showVendor = !data.vendorName.isNullOrEmpty()
        showInverterW = !data.inverterWarranty.isNullOrEmpty()
        showVfbW = !data.vfbWarranty.isNullOrEmpty()

        schemeSupported = data.IsInstSptSchemeSubsidy
        schemeName = data.IfYesSchemeSubsidy.orEmpty()
        installationTypeId = data.TypeOfInstallationId
    }

    /** "null" / empty naam ignore karta hai, taaki UI me "null" wala field na bane. */
    private fun populateDynamicFieldsFromData(existingData: String?) {
        val names = existingData.orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
        womenNames.clear()
        womenNames.addAll(names)
    }

    /** Purana getDynamicFieldValues() */
    fun getDynamicFieldValues(): String =
        womenNames.map { it.trim() }
            .filter { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
            .joinToString(separator = ",")
}

/** disableAllInstallationForm() ka nateeja: kya editable hai aur kaun se buttons dikhenge. */
private class Mode(
    val editable: Boolean,
    val showSave: Boolean,
    val showUploadData: Boolean,
    val showUploadImage: Boolean,
    val showUpdate: Boolean,
    val photoClickable: Boolean
)

private fun computeMode(d: InstalltionEntity?): Mode = when {
    // default (XML): save, uploadData, uploadImage visible; updateData gone
    d == null || d.isExported != 1 -> Mode(true, true, true, true, false, true)
    d.isExportedImage == 1 -> when (AppConstant.imageUploadedOrNot) {
        0 -> Mode(false, false, false, true, true, true)
        1 -> Mode(false, false, false, false, true, false)
        else -> Mode(false, false, false, false, false, false)
    }

    else -> Mode(false, false, false, true, false, true)     // data upload ho gaya, image baaki
}

// ─────────────────────────────────────────────────────────────
// Activity
// ─────────────────────────────────────────────────────────────
class InstallationFormActivityCompose : AppCompatActivity() {
    var beneficiaryuuid = ""
    var uuid = ""

    private lateinit var repository: Repository
    private lateinit var appDatabase: AppDatabase
    private val calendar = Calendar.getInstance()
    private var stringLatitude = ""
    private var stringLongituide = ""

    /** Beneficiary ki registration (entry) date, millis me. Installation date ki lower limit isi se banti hai. */
    private var registrationDateMillis: Long? = null

    private val f = FormState()
    private var formData by mutableStateOf<InstalltionEntity?>(null)

    // Questions ke labels (API key -> text) aur login wali language
    private var labels by mutableStateOf<Map<String, String>>(emptyMap())
    private var language by mutableStateOf("")

    /** API ka label; na mile to purana English text. */
    private fun label(key: String, fallback: String): String =
        labels[key]?.takeIf { it.isNotBlank() } ?: fallback

    /** Mandatory question: label ke aage " *". */
    private fun req(key: String, fallback: String): String = label(key, fallback) + " *"

    // purane fields
    var fileName: String = ""
    var fileNameOld: String = ""
    private var mCurrentPhotoPath: String? = null
    private val CAMERA_REQUEST_CODE = 0

    // Image na mile (jaise uninstall ke baad) to file manager se chunne ke liye (list screen jaisa hi contract)
    private val imagePicker = registerForActivityResult(OpenImageDocument()) { uri ->
        if (uri != null) handlePickedImage(uri)
    }

    /** Purana `var adarImageName`; ab FormState me rakha hai. */
    var adarImageName: String
        get() = f.photoName
        set(value) {
            f.photoName = value
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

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
                        this@InstallationFormActivityCompose, stringLatitude.toDouble(),
                        stringLongituide.toDouble()
                    )
                    f.locationText = addressString
                }
            } else {
                gpsTracker.enableLoc() // Prompt user to enable location if GPS data is invalid
            }
        } else {
            gpsTracker.enableLoc() // Prompt user to enable location if GPS is off
        }

        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        appDatabase = AppDatabase(this)
        repository = Repository(api, appDatabase)

        val intent = intent
        beneficiaryuuid = intent.getStringExtra("beneficiaryId") as String
        uuid = UUID.randomUUID().toString()


        // Activity recreate ho (rotation / low memory) to camera ka path wapas laao
        savedInstanceState?.let {
            mCurrentPhotoPath = it.getString("photoPath")
            fileName = it.getString("fileName") ?: ""
            fileNameOld = it.getString("fileNameOld") ?: ""
            uuid = it.getString("uuid") ?: uuid
            stringLatitude = it.getString("lat") ?: stringLatitude
            stringLongituide = it.getString("lng") ?: stringLongituide
        }

        lifecycleScope.launch {
            formData = repository.getAllInstallnmentData(beneficiaryuuid)
            formData?.let { data ->
                f.populate(data)

                // local image name hamesha set rakho (Upload Image / Update Data ke liye zaroori)
                if (data.enterpriseImagePath.isNotEmpty()) {
                    adarImageName = data.enterpriseImagePath
                }

                if (data.isExported == 1) {
                    if (!data.EnterpriseImagePathRoot.isNullOrBlank() &&
                        !data.EnterpriseImagePathRoot.equals("null", ignoreCase = true)
                    ) {
                        // server par image hai -> URL se dikhao
                        f.remoteImageUrl = data.EnterpriseImagePathRoot!!
                    } else if (data.enterpriseImagePath.isNotEmpty()) {
                        // abhi image upload nahi hui -> local image, na mile (uninstall ke baad) to gallery se
                        f.photoBitmap = fetchImageBase64(data.enterpriseImagePath)
                            ?: restoreImageFromGallery(data.enterpriseImagePath)
                    }
                } else {
                    if (data.enterpriseImagePath.isNotEmpty()) {
                        f.photoBitmap = fetchImageBase64(data.enterpriseImagePath)
                            ?: restoreImageFromGallery(data.enterpriseImagePath)
                    }
                }
            }

            // Registration date (installation date ki lower limit)
            registrationDateMillis = try {
                val beneficiary = withContext(Dispatchers.IO) {
                    repository.getBeneficiaryById(beneficiaryuuid)
                }

                parseRegistrationDate(beneficiary?.RegisterDate)

            } catch (e: Exception) {
                Log.e("INSTALL_DATE", "registration date load failed", e)
                null
            }
        }

        // Labels: pehle local (offline bhi chale), phir API se naye
        lifecycleScope.launch {
            // Login wale user ki language
            language = InstallationLabels.toApiLanguage(repository.getUser()?.Language)
            labels = InstallationLabels.loadLocal(applicationContext, language)
            if (NetworkUtils.isNetworkAvailable(this@InstallationFormActivityCompose)) {
                InstallationLabels.fetch(applicationContext, API_TOKEN, language)
                    ?.let { labels = it }
            }
        }

        setContent {
            MaterialTheme {
                InstallationScreen()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("photoPath", mCurrentPhotoPath)
        outState.putString("fileName", fileName)
        outState.putString("fileNameOld", fileNameOld)
        outState.putString("uuid", uuid)
        outState.putString("lat", stringLatitude)
        outState.putString("lng", stringLongituide)
    }

    private var captureTime: Date = Date()

    // ─────────────────────────────────────────────────────────
    // UI
    // ─────────────────────────────────────────────────────────
    @Composable
    private fun InstallationScreen() {
        val mode = computeMode(formData)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ScreenBg)
                .statusBarsPadding()
        ) {
            // ── Top bar (XML: 60dp, purple_700, back + title + version) ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .background(colorResource(R.color.purple_700)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { finish() }) {
                    Icon(
                        painter = painterResource(R.drawable.arrow_cal),
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Text(
                    text = " " + label("InstallationCommission", "Installation & Commissioning"),
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 5.dp)
                )
                Text(
                    text = versionText(),
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(10.dp)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                // Language: login wali language selected, hamesha disabled
                LanguageDropdown()

                // tvLocation (data upload hone ke baad GONE)
                if (mode.editable) {
                    Text(
                        text = f.locationText,
                        color = Color(0xFF33691E),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFDFFFD6))
                            .padding(12.dp)
                    )
                }

                // A. Date of Installation
                //    Range: beneficiary registration date ya uske baad, aaj tak (future date nahi)
                DateField(
                    label("DateofInstallation", "Date of Installation"),
                    "installationDate",
                    f.installationDate,
                    mode.editable
                ) {
                    showDatePickerInstalling(
                        minDate = installationMinMillis(),
                        maxDate = installationMaxMillis()
                    ) { date ->
                        f.installationDate = date
                        f.showVendor = true
                        // Commissioning aur Training installation par depend karti hain, dobara chunni padegi
                        f.commissioningDate = ""
                        f.trainingDate = ""
                        f.errors.remove("installationDate")

                        // Calculate maintenance due date (1 year later)
                        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                        val installDate = sdf.parse(date)
                        val oneYearLater = Calendar.getInstance().apply {
                            time = installDate!!
                            add(Calendar.YEAR, 1)
                        }
                        f.maintenanceDue = sdf.format(oneYearLater.time)
                        f.errors.remove("maintenanceDue")
                    }
                }

                // Vendor Name (Visible after installation date filled)
                if (f.showVendor) {
                    Field(
                        label("NameofVendor", "Name of Vendor"),
                        "vendorName",
                        f.vendorName,
                        { f.vendorName = it },
                        mode.editable
                    )
                }

                Field(
                    label("NameofLocalProvider", "Name of Local Installer"), "localInstaller", f.localInstaller,
                    { f.localInstaller = it }, mode.editable, allow = LettersSpace
                )

                // B. Date of Commissioning (installation date ya uske baad, future nahi)
                DateField(
                    label("DateofCommissioning", "Date of Commissioning"),
                    "commissioningDate",
                    f.commissioningDate,
                    mode.editable
                ) {
                    showCommissioningDatePicker { selectedDate ->
                        f.commissioningDate = selectedDate
                        f.errors.remove("commissioningDate")
                        // Training date commissioning se pehle ki ho gayi to hata do (dobara chunni padegi)
                        if (f.trainingDate.isNotEmpty() && f.trainingDate < selectedDate) {
                            f.trainingDate = ""
                        }
                    }
                }

                // C. Date of Training (commissioning date ya uske baad, future nahi)
                DateField(
                    label("DateofTraining", "Date of Training (Entrepreneur)"),
                    "trainingDate",
                    f.trainingDate,
                    mode.editable
                ) {
                    showTrainingDatePicker { date ->
                        f.trainingDate = date
                        f.errors.remove("trainingDate")
                    }
                }

                // ======================================================
// Question 1
// ======================================================
                YesNoQuestion(
                    question = req("IsInstSptSchemeSubsidy", "Is the installation supported under any scheme/subsidy?"),
                    key = "schemeSupported",
                    value = f.schemeSupported,
                    enabled = mode.editable
                ) { selected ->

                    f.schemeSupported = selected
                    f.errors.remove("schemeSupported")

                    if (!selected) {
                        f.schemeName = ""
                        f.errors.remove("schemeName")
                    }
                }

// ======================================================
// Question 2
// ======================================================
                if (f.schemeSupported == true) {
                    Field(
                        label = req("IfYesSchemeSubsidy", "Specify Scheme/Subsidy"),
                        key = "schemeName",
                        value = f.schemeName,
                        set = {
                            f.schemeName = it
                            f.errors.remove("schemeName")
                        },
                        enabled = mode.editable
                    )
                }

// ======================================================
// Question 3
// ======================================================
                InstallationTypeQuestion(
                    selectedId = f.installationTypeId,
                    enabled = mode.editable
                ) {
                    f.installationTypeId = it
                    f.errors.remove("installationType")
                    if (!f.needsBattery()) {
                        // On Grid / VFD: battery nahi hoti -> battery ka data saaf
                        f.batteryName = ""
                        f.batteryWarranty = ""
                        f.errors.remove("batteryName")
                        f.errors.remove("batteryWarranty")
                    }
                }

                // D / E (GHG, SHG women count): XML me visibility=gone, isliye UI me nahi

                // exported hone par bhi enabled (Update Data ke liye)
                Field(
                    label("MonthlyAmountSaved", "Monthly Amount Saved"),
                    "monthlySaved",
                    f.monthlySaved,
                    { f.monthlySaved = it },
                    enabled = true,
                    keyboardType = KeyboardType.Decimal,
                    maxLength = 8,
                    allow = { DecimalRegex.matches(it) }
                )

                Field(
                    req("SolarPowerVInstalledkw", "Solar PV capacity installed (kW)"), "capacity", f.capacity,
                    { f.capacity = it }, mode.editable,
                    keyboardType = KeyboardType.Decimal, allow = { CapacityRegex.matches(it) }
                )

                // F. Solution Description (pehle "Warranty Period (months)" tha)
                Text(
                    text = "Solution Description",
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 10.dp, bottom = 5.dp)
                )

                Field(
                    label("InverterName", "Inverter Name"), "inverterName", f.inverterName,
                    { f.inverterName = it; f.showInverterW = it.isNotBlank() },
                    mode.editable, allow = LettersSpace
                )
                if (f.showInverterW) {
                    Field(
                        label("InverterWarranty", "Inverter Warranty (months)"), "inverterWarranty", f.inverterWarranty,
                        { f.inverterWarranty = it }, mode.editable,
                        keyboardType = KeyboardType.Number,
                        maxLength = 3,                                  // warranty: max 3 digit
                        allow = { DigitsRegex.matches(it) }
                    )
                }

                // Sirf Battery Warranty: Off Grid / Hybrid installation me dikhti hai aur mandatory hai.
                // ("Have you installed battery?" sawal aur Battery Name field hata diye gaye)
                if (f.needsBattery()) {
                    Field(
                        req("BatteryWarranty", "Battery Warranty (months)"),
                        "batteryWarranty",
                        f.batteryWarranty,
                        { f.batteryWarranty = it },
                        mode.editable,
                        keyboardType = KeyboardType.Number,
                        maxLength = 3,
                        allow = { DigitsRegex.matches(it) }
                    )
                }

                // Solar PV Module Name + Warranty: dono mandatory, hamesha dikhte hain
                Field(
                    req("SolarNames", "Solar PV Module Name"), "solarName", f.solarName,
                    { f.solarName = it },
                    mode.editable, allow = LettersDigitsSpace
                )
                Field(
                    req("SolarWarranty", "Solar Warranty (years)"),
                    "solarWarranty",
                    f.solarWarranty,
                    { f.solarWarranty = it },
                    mode.editable,
                    keyboardType = KeyboardType.Number,
                    maxLength = 2,                                      // years: max 2 digit
                    allow = { DigitsRegex.matches(it) }
                )

                Field(
                    label("VfbMotorName", "VFD Motor Name"), "vfbName", f.vfbName,
                    { f.vfbName = it; f.showVfbW = it.isNotBlank() },
                    mode.editable, allow = LettersSpace
                )
                if (f.showVfbW) {
                    Field(
                        label("VfbWarranty", "VFD Motor Warranty (months)"),
                        "vfbWarranty",
                        f.vfbWarranty,
                        { f.vfbWarranty = it },
                        mode.editable,
                        keyboardType = KeyboardType.Number,
                        maxLength = 3,
                        allow = { DigitsRegex.matches(it) }
                    )
                }

                // G. Annual Maintenance Due (installation date se auto, hamesha disabled)
                Field(
                    label("AnnualMaintenanceDue", "Annual Maintenance Due"), "maintenanceDue", f.maintenanceDue,
                    { f.maintenanceDue = it }, enabled = false
                )

                // H. Customer Service Contact
                Field(
                    label("ServiceContact", "Customer Service Contact"), "customerContact", f.customerContact,
                    { f.customerContact = it }, mode.editable,
                    keyboardType = KeyboardType.Phone, maxLength = 11
                )

                // I. Handover Form Completion Date: HATA DIYA GAYA (ab form me nahi dikhta)

                // ── Solar Panel Image card (XML: 150dp, elevation 5dp) ──
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .padding(horizontal = 5.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label("EnterpriseImagePath", "Solar Panel Image"),
                            color = Color.Black,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(150.dp)
                                    .clickable(enabled = mode.photoClickable) { onPhotoClick() },
                                contentAlignment = Alignment.Center
                            ) {
                                val bmp = f.photoBitmap
                                when {
                                    bmp != null -> Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Photo",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    f.remoteImageUrl.isNotEmpty() -> AndroidView(
                                        modifier = Modifier.fillMaxSize(),
                                        factory = { ctx ->
                                            ImageView(ctx).apply {
                                                scaleType = ImageView.ScaleType.FIT_CENTER
                                            }
                                        },
                                        update = { view ->
                                            Glide.with(view)
                                                .load(f.remoteImageUrl)
                                                .placeholder(R.drawable.camera_alt_70)
                                                .into(view)
                                        }
                                    )

                                    else -> Image(
                                        painter = painterResource(R.drawable.camera_alt_70),
                                        contentDescription = "Capture photo",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }

                // ── No. of Additional Women Entrepreneurs (XML: number, maxLength 2) ──
                Field(
                    label("NoofWomenEntrepreneurs", "No. of Additional Women Entrepreneurs engaged with the Enterprise"),
                    "womenEntCount",
                    f.womenEntCount,
                    { f.womenEntCount = it },
                    mode.editable,
                    keyboardType = KeyboardType.Number,
                    maxLength = 2,
                    allow = { DigitsRegex.matches(it) }
                )
                // Generate Fields button XML me gone; saved data ke naam dynamicFieldsContainer me dikhte hain
                // "null" naam wala field hide rehta hai
                f.womenNames.forEachIndexed { index, name ->
                    if (!name.equals("null", ignoreCase = true) &&
                        (name.isNotBlank() || mode.editable)
                    ) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { f.womenNames[index] = it },
                            label = { Text("${label("NameofWomenEntrepreneurs", "Enter Name")} ${index + 1}") },
                            enabled = mode.editable,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // ── Buttons (XML: 60dp, cornerRadius 8dp, weight 1) ──
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 5.dp, top = 5.dp, end = 5.dp, bottom = 50.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (mode.showSave) ActionButton("Save As Draft") { onSaveClick() }
                    if (mode.showUploadData) ActionButton("Upload Data") { onUploadDataClick() }
                    if (mode.showUploadImage) ActionButton("Upload Image") { onUploadImageClick() }
                    if (mode.showUpdate) ActionButton("Update Data") { onUpdateDataClick() }
                }
            }
        }
    }

    // ── field helpers ───────────────────────────────────────
    /** Dropdown jaisa field; language sirf login se aati hai, isliye disabled (menu khulta hi nahi). */
    @Composable
    private fun LanguageDropdown() {
        OutlinedTextField(
            value = language,
            onValueChange = {},
            readOnly = true,
            enabled = false,
            label = { Text(label("Language", "Language")) },
            trailingIcon = { Text("▼", fontSize = 12.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }

    @Composable
    private fun RowScope.ActionButton(text: String, onClick: () -> Unit) {
        Button(
            onClick = onClick,
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 4.dp),
            modifier = Modifier
                .weight(1f)
                .height(60.dp)
        ) {
            Text(text, color = Color.White, fontSize = 13.sp, maxLines = 1)
        }
    }
    @Composable
    private fun InstallationTypeQuestion(
        selectedId: Int?,
        enabled: Boolean,
        onSelected: (Int) -> Unit
    ) {

        Column(
            modifier = Modifier.fillMaxWidth()
        ) {

            Text(
                text = req("TypeOfInstallationId", "What type of installation is this?"),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )

            val installationTypes = listOf(
                1 to "On Grid",
                2 to "Off Grid",
                3 to "Hybrid",
                4 to "VFD"
            )

            installationTypes.forEach { (id, title) ->

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    RadioButton(
                        selected = selectedId == id,
                        enabled = enabled,
                        onClick = {
                            onSelected(id)
                        }
                    )

                    Text(title)
                }
            }

            f.errors["installationType"]?.let {

                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp
                )
            }
        }
    }
    /** Yes / No sawal, error ke saath. */
    @Composable
    private fun YesNoQuestion(
        question: String,
        key: String,
        value: Boolean?,
        enabled: Boolean,
        onSelect: (Boolean) -> Unit
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = question,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 5.dp)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(
                    selected = value == true,
                    enabled = enabled,
                    onClick = { onSelect(true) }
                )
                Text(label("Yes", "Yes"))
                Spacer(Modifier.width(16.dp))
                RadioButton(
                    selected = value == false,
                    enabled = enabled,
                    onClick = { onSelect(false) }
                )
                Text(label("No", "No"))
            }
            f.errors[key]?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }

    @Composable
    private fun Field(
        label: String,
        key: String,
        value: String,
        set: (String) -> Unit,
        enabled: Boolean,
        keyboardType: KeyboardType = KeyboardType.Text,
        maxLength: Int? = null,
        allow: ((String) -> Boolean)? = null
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = { new ->
                if ((maxLength == null || new.length <= maxLength) && (allow == null || allow(new))) {
                    set(new)
                    f.errors.remove(key)
                }
            },
            label = { Text(label) },
            enabled = enabled,
            isError = f.errors[key] != null,
            supportingText = { f.errors[key]?.let { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }

    @Composable
    private fun DateField(
        label: String,
        key: String,
        value: String,
        enabled: Boolean,
        onClick: () -> Unit
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = value,
                onValueChange = {},
                readOnly = true,
                enabled = enabled,
                label = { Text(label) },
                isError = f.errors[key] != null,
                supportingText = { f.errors[key]?.let { Text(it) } },
                modifier = Modifier.fillMaxWidth()
            )
            // tap kahin bhi ho, picker khule
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable(enabled = enabled, onClick = onClick)
            )
        }
    }

    // ─────────────────────────────────────────────────────────
    // Entity builder (pehle 5 jagah same InstalltionEntity(...) likha tha; ab ek jagah)
    // ─────────────────────────────────────────────────────────
    private fun buildEntity(
        isExported: Int,
        isExportedImage: Int,
        existing: InstalltionEntity?,   // null = naya record (ID 0)
        imageRoot: String
    ): InstalltionEntity {
        return InstalltionEntity(
            uuid = uuid,
            installationDate = f.installationDate,
            vendorName = f.vendorName,
            commissioningDate = f.commissioningDate,
            trainingDate = f.trainingDate,
            ghgEmission = f.ghgEmission,
            womenCount = f.womenCount,
            inverterName = f.inverterName,
            inverterWarranty = f.inverterWarranty,
            batteryName = f.batteryName,
            batteryWarranty = f.batteryWarranty,
            solarName = f.solarName,
            solarWarranty = f.solarWarranty,
            vfbMotorName = f.vfbName,
            vfbWarranty = f.vfbWarranty,
            maintenanceDue = f.maintenanceDue,
            customerContact = f.customerContact,
            handoverDate = f.handoverDate,
            recordDate = SimpleDateFormat(
                "yyyy-MM-dd HH:mm:ss", Locale.getDefault()
            ).format(Date()),
            isExported = isExported,
            beneficiaryID = beneficiaryuuid,
            enterpriseImagePath = adarImageName,
            NoofWomenEntrepreneurs = f.womenEntCount,
            NameofWomenEntrepreneurs = f.getDynamicFieldValues(),
            isExportedImage = isExportedImage,
            NameofLocalProvider = f.localInstaller,
            Latitude = stringLatitude,
            Longitude = stringLatitude,   // NOTE: purane code me bhi Longitude = stringLatitude hi tha
            Location = f.locationText,
            ID = existing?.ID ?: 0,
            MonthlyAmountSaved = f.monthlySaved,
            UpdatedBy = Prefs.getString("userId"),
            EnterpriseImagePathRoot = imageRoot,
            SolarPowerVInstalledkw = f.capacity,
            IsBattery = f.isBatteryValue(),
            IsInstSptSchemeSubsidy = f.schemeSupported,

            IfYesSchemeSubsidy = f.schemeName,

            TypeOfInstallationId = f.installationTypeId,
        )
    }

    // ─────────────────────────────────────────────────────────
    // Button handlers (purane click listeners)
    // ─────────────────────────────────────────────────────────

    // binding.saveButton
    private fun onSaveClick() {
        if (validateForm()) {
            saveFormData()
        }
    }

    // binding.uploadData
    private fun onUploadDataClick() {
        if (validateForm()) {
            val confirmationDialog = AlertDialog.Builder(this@InstallationFormActivityCompose)
                .setTitle("Confirm Upload")
                .setMessage("Once uploaded, you won't be able to change the information. Do you want to proceed?")
                .setPositiveButton("Yes") { dialog, _ ->
                    dialog.dismiss() // Optional: close the dialog

                    val form = buildEntity(
                        isExported = 0,
                        isExportedImage = 0,
                        existing = null,
                        imageRoot = ""
                    )

                    lifecycleScope.launch {
                        repository.insertInstallment(form)
                        val uploadJson = createInstallationJsonOrNull(form)
                        Log.d("UploadJSON", uploadJson.toString())
                        if (NetworkUtils.isNetworkAvailable(this@InstallationFormActivityCompose)) {
                            try {
                                DialogUtilNew.displayProgress(
                                    this@InstallationFormActivityCompose,
                                    "Please wait, Data is uploading..."
                                )

                                val response = repository.uploadInstallmentData(uploadJson!!)

                                Log.d(
                                    "UploadResponse",
                                    "success=${response.data?.success}, code=${response.data?.StatusCode}, msg=${response.data?.message}"
                                )

                                // success == true  YA  StatusCode == 302 -> dono success maane jayenge
                                if (isUploadSuccess(response.data)) {
                                    withContext(Dispatchers.IO) {
                                        val loginRequestModel = LoginRequestModel(
                                            Prefs.getString("password"),
                                            true, Prefs.getString("username")
                                        )
                                        val authResponse =
                                            repository.userLoginNewPhase3(
                                                loginRequestModel
                                            )
                                        if (authResponse != null) {
                                            if (authResponse.BFYD != null && authResponse.BFYD.isNotEmpty()) {
                                                for (i in authResponse.BFYD) {
                                                    i.isExported = 1
                                                    i.isExportedImage = 1
                                                }
                                                repository.saveBeneficaryMaster(authResponse.BFYD)
                                            }
                                            authResponse.InstallationCommission.takeIf { it!!.isNotEmpty() }
                                                ?.let { list ->
                                                    val installEntities =
                                                        list.map {
                                                            it.toEntity(
                                                                false,
                                                                adarImageName,
                                                                f.capacity
                                                            )
                                                        }
                                                    repository.insertInstallmentsList(
                                                        installEntities
                                                    ) // Should accept List<InstallationCommissionEntity>
                                                }
                                        }
                                    }
                                    DialogUtilNew.stopProgressDisplayNew(
                                        this@InstallationFormActivityCompose, ""
                                    )
                                    toast(response.data?.message ?: "Uploaded successfully")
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
                                this@InstallationFormActivityCompose,
                                "You don't have internet connection, data saved locally.",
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

    // binding.uploadImage
    private fun onUploadImageClick() {
        val data = formData ?: return
        if (data.isExported == 0) {
            toast("Please upload data first")
            return
        }
        val name =
            if (data.enterpriseImagePath.isNotEmpty()) data.enterpriseImagePath else adarImageName
        if (name.isEmpty()) {
            // uninstall ke baad naam yaad nahi -> file manager se image chuno
            showImageNotFoundDialog()
            return
        }
        lifecycleScope.launch {
            if (!localImageFile(name).exists()) {
                val bmp = restoreImageFromGallery(name)
                if (bmp == null) {
                    showImageNotFoundDialog()
                    return@launch
                }
                f.photoBitmap = bmp
            }
            adarImageName = name
            uploadImageFlow(name)
        }
    }

    /**
     * Image upload flow.
     * Image tabhi "uploaded" maani jaati hai jab statuscode == "200" AUR server ne
     * EnterpriseImgPathInstalled (ya EnterpriseImgPath) diya ho (uploadedPath() != null).
     * Null aaye to DB nahi badalta, isExportedImage = 0 rehta hai aur "Upload Image" button dikhta rehta hai.
     */
    private fun uploadImageFlow(imageName: String) {
        if (!NetworkUtils.isNetworkAvailable(this)) {
            toast("You don't have internet connection")
            return
        }

        val progressDialog = ProgressDialog(this).apply {
            setMessage("Uploading image, please wait...")
            setCancelable(false)
            show()
        }

        Coroutines.main {
            try {
                if (imageName.isEmpty()) {
                    toast("No image available!")
                    return@main
                }

                val imageBase64 = fetchImageFromSDCard(imageName)
                if (imageBase64.isEmpty()) {
                    toast("Failed to encode image!")
                    return@main
                }

                val imageResponse = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.JsonPostInstallationImage(
                        API_TOKEN,
                        ImageUploadModelInstall(

                            getVersionReturn(),
                            imageBase64,
                            formData!!.beneficiaryID,
                            "png",
                            formData!!.ID.toString()
                        )
                    ).execute()
                }

                saveTextLocally(
                    imageBase64,
                    "beneficiary_data_image_${formData!!.vendorName}_${formData!!.uuid}.json"
                )

                if (!imageResponse.isSuccessful) {
                    showUploadFailedDialog("Image upload failed (HTTP ${imageResponse.code()}).")
                    return@main
                }

                val body: ImageUploadResponse? = imageResponse.body()
                val serverPath = body.uploadedPath()

                if (serverPath == null) {
                    // statuscode 200 nahi hai, ya image path empty / "null" hai
                    showUploadFailedDialog(body.failureReason())
                    return@main
                }

                // ✅ serverPath null nahi hai => EnterpriseImgPathInstalled mila
                withContext(Dispatchers.IO) {
                    val loginRequestModel = LoginRequestModel(
                        Prefs.getString("password"),
                        true, Prefs.getString("username")
                    )
                    val authResponse = repository.userLoginNewPhase3(loginRequestModel)
                    if (authResponse != null) {
                        if (!authResponse.BFYD.isNullOrEmpty()) {
                            for (i in authResponse.BFYD) {
                                i.isExported = 1
                                i.isExportedImage = 1
                            }
                            repository.saveBeneficaryMaster(authResponse.BFYD)
                        }
                        authResponse.InstallationCommission
                            ?.takeIf { it.isNotEmpty() }
                            ?.let { list ->
                                val installEntities =
                                    list.map {
                                        it.toEntity(
                                            true,
                                            imageName,
                                            f.capacity,
                                            serverPath
                                        )
                                    }
                                repository.insertInstallmentsList(installEntities)
                            }
                    }
                }

                f.remoteImageUrl = serverPath      // screen par URL se image
                f.photoBitmap = null
                AppConstant.imageUploadedOrNot = 1
                toast("Image uploaded successfully!")
                finish()

            } catch (e: Exception) {
                showUploadFailedDialog("Error: ${e.message ?: "Something went wrong."}")
            } finally {
                progressDialog.dismiss()
            }
        }
    }

    /** Popup: image upload fail hone par wajah dikhata hai. */
    private fun showUploadFailedDialog(reason: String) {
        if (isFinishing || isDestroyed) return
        AlertDialog.Builder(this)
            .setTitle("Image Upload Failed")
            .setMessage(reason)
            .setPositiveButton("OK") { d, _ -> d.dismiss() }
            .setCancelable(false)
            .show()
    }

    // binding.updateData
    private fun onUpdateDataClick() {
        if (f.monthlySaved == "") {
            f.errors["monthlySaved"] = "Please enter monthly saved amount"      // showErrorUpdate
        } else {
            f.errors.remove("monthlySaved")
            val form = buildEntity(
                isExported = 1,
                isExportedImage = 1,
                existing = formData,
                imageRoot = formData?.EnterpriseImagePathRoot ?: ""   // URL mitna nahi chahiye
            )
            Coroutines.main {
                repository.insertInstallment(form)
            }
            val confirmationDialog = AlertDialog.Builder(this@InstallationFormActivityCompose)
                .setTitle("Confirm Upload")
                .setMessage("Once uploaded, you won't be able to change the information. Do you want to proceed?")
                .setPositiveButton("Yes") { dialog, _ ->
                    dialog.dismiss() // Optional: close the dialog

                    lifecycleScope.launch {

                        val uploadJson = createInstallationJsonOrNull1(form)
                        Log.d("UploadJSON", uploadJson.toString())
                        if (NetworkUtils.isNetworkAvailable(this@InstallationFormActivityCompose)) {
                            try {
                                DialogUtilNew.displayProgress(
                                    this@InstallationFormActivityCompose,
                                    "Please wait, Data is uploading..."
                                )

                                val response = repository.uploadInstallmentData(uploadJson!!)

                                Log.d(
                                    "UploadResponse",
                                    "success=${response.data?.success}, code=${response.data?.StatusCode}, msg=${response.data?.message}"
                                )

                                // success == true  YA  StatusCode == 302 -> dono success maane jayenge
                                if (isUploadSuccess(response.data)) {

                                    DialogUtilNew.stopProgressDisplayNew(
                                        this@InstallationFormActivityCompose, ""
                                    )
                                    toast(response.data?.message ?: "Updated successfully")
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
                                this@InstallationFormActivityCompose,
                                "You don't have internet connection, data saved locally.",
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

    // ─────────────────────────────────────────────────────────
    // Camera (purana startActivityForResult flow)
    // ─────────────────────────────────────────────────────────
    @Suppress("DEPRECATION")
    private fun takePicture1(imageNumber: Int) {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        val file = createFile()
        fileNameOld = file.name
        fileName = file.name
        Log.e("", "takePicture1 fileName: $fileName")
        Log.e("", "takePicture1 fileNameOld: $fileNameOld")
        val uri = FileProvider.getUriForFile(
            this@InstallationFormActivityCompose, "${this.packageName}.fileprovider", file
        )
        when (imageNumber) {
            CAMERA_REQUEST_CODE -> {
                intent.putExtra(MediaStore.EXTRA_OUTPUT, uri)
                startActivityForResult(intent, CAMERA_REQUEST_CODE)
            }
        }
    }

    @Throws(IOException::class)
    private fun createFile(): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val uuid = UUID.randomUUID().toString().substring(0, 8)

        val finalName = "IMG_FE_${timeStamp}_${uuid}.JPG"

        fileName = finalName
        fileNameOld = finalName

        Log.e("FILE_NAME", "createFile fileName: $fileName")

        val storageDir: File? = getExternalFilesDir(Environment.DIRECTORY_PICTURES)

        return File.createTempFile(
            "IMG_FE_${timeStamp}_${uuid}_",  // prefix
            ".JPG",
            storageDir
        ).apply {
            mCurrentPhotoPath = absolutePath
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != Activity.RESULT_OK) return
        when (requestCode) {
            CAMERA_REQUEST_CODE -> {
                val path = mCurrentPhotoPath
                if (path == null || !File(path).exists()) {
                    toast("Photo not found, please try again")
                    return
                }
                val bitmap = BitmapFactory.decodeFile(path)
                if (bitmap == null) {
                    toast("Failed to load photo, please try again")
                    return
                }

                // fileName recreate ke baad khali ho sakta hai, path se wapas nikaal lo
                if (fileName.isBlank()) fileName = File(path).name

                val bb = try {
                    getRotateImage(path, bitmap) ?: bitmap
                } catch (e: Exception) {
                    Log.e("CAMERA", "Rotate failed: ${e.message}")
                    bitmap
                }

                captureTime = Date()
                // Normal photo: koi Lat/Long ya Date stamp nahi
                dialogPreviewImage(bb, CAMERA_REQUEST_CODE)
            }
        }
    }

    // ─────────────────────────────────────────────────────────
    // Gallery restore (uninstall / reinstall ke baad)
    // ─────────────────────────────────────────────────────────
    private fun localImageFile(name: String) =
        File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), name)

    private fun copyUriToLocal(uri: Uri, dest: File) {
        contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(dest).use { output -> input.copyTo(output) }
        }
    }

    /** Photo card tap: data upload ho chuka ho to Camera / Gallery ka option do. */
    private fun onPhotoClick() {
        val d = formData
        if (d != null && d.isExported == 1) {
            AlertDialog.Builder(this)
                .setTitle(label("EnterpriseImagePath", "Solar Panel Image"))
                .setItems(arrayOf("Camera", "Gallery")) { _, which ->
                    if (which == 0) takePicture1(0) else pickFromGallery()
                }
                .show()
        } else {
            takePicture1(0)
        }
    }

    private fun pickFromGallery() {
        imagePicker.launch(arrayOf("image/*"))
    }

    /** Image nahi mili: file manager (Pictures > DeweeImages) se select karwane ka popup. */
    private fun showImageNotFoundDialog() {
        if (isFinishing || isDestroyed) return
        AlertDialog.Builder(this)
            .setTitle("Image not found")
            .setMessage("Select the image from file manager (Pictures > DeweeImages).")
            .setPositiveButton("Select Image") { _, _ -> pickFromGallery() }
            .setNegativeButton("Cancel") { d, _ -> d.dismiss() }
            .show()
    }

    /** Gallery se chuni image ko app folder me copy karke form me set karta hai. */
    private fun handlePickedImage(uri: Uri) {
        lifecycleScope.launch {
            val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val name = "IMG_FE_${ts}_${UUID.randomUUID().toString().substring(0, 8)}.JPG"
            val dest = localImageFile(name)
            val bmp = withContext(Dispatchers.IO) {
                try {
                    copyUriToLocal(uri, dest)
                    BitmapFactory.decodeFile(dest.absolutePath)
                } catch (e: Exception) {
                    null
                }
            }
            if (bmp == null) {
                toast("Failed to load image")
                return@launch
            }
            fileName = name
            adarImageName = name
            f.photoBitmap = bmp
        }
    }

    /**
     * App folder me file ho to wahi, warna gallery (MediaStore) me naam se dhundh kar
     * app folder me copy kar deta hai taaki upload chal sake. Na mile to null.
     */
    private suspend fun restoreImageFromGallery(imageName: String): Bitmap? =
        withContext(Dispatchers.IO) {
            try {
                val dest = localImageFile(imageName)
                if (dest.exists()) return@withContext BitmapFactory.decodeFile(dest.absolutePath)

                val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                    MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
                else MediaStore.Images.Media.EXTERNAL_CONTENT_URI

                contentResolver.query(
                    collection,
                    arrayOf(MediaStore.Images.Media._ID),
                    "${MediaStore.Images.Media.DISPLAY_NAME} = ?",
                    arrayOf(imageName),
                    null
                )?.use { c ->
                    if (c.moveToFirst()) {
                        val uri = ContentUris.withAppendedId(collection, c.getLong(0))
                        copyUriToLocal(uri, dest)
                        return@withContext BitmapFactory.decodeFile(dest.absolutePath)
                    }
                }
                null
            } catch (e: Exception) {
                Log.e("RESTORE_IMG", "Gallery restore failed: ${e.message}")
                null
            }
        }

    // ─────────────────────────────────────────────────────────
    // Registration date + Installation date range
    // Order: Beneficiary Registration <= Installation <= Commissioning <= Training <= aaj
    // ─────────────────────────────────────────────────────────

    /** CreatedOn kisi bhi common format me ho sakta hai; sab try karta hai. */
    private fun parseRegistrationDate(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        // "/Date(1747333800000)/"
        Regex("/Date\\((-?\\d+)\\)/").find(raw)?.groupValues?.get(1)?.toLongOrNull()
            ?.let { return it }
        val patterns = listOf(
            "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd'T'HH:mm:ss", "yyyy-MM-dd",
            "dd-MM-yyyy HH:mm:ss", "dd-MM-yyyy", "dd/MM/yyyy", "dd-MMM-yyyy"
        )
        for (p in patterns) {
            try {
                val sdf = SimpleDateFormat(p, Locale.getDefault()).apply { isLenient = false }
                sdf.parse(raw.trim())?.let { return it.time }
            } catch (_: Exception) {
            }
        }
        return null
    }

    /** Millis ko us din ke 00:00:00.000 par le jata hai. */
    private fun startOfDay(millis: Long): Long =
        Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    /**
     * Installation date ki min limit: beneficiary registration date (din ki shuruaat).
     * Registration date na mile to null (koi lower limit nahi).
     */
    private fun installationMinMillis(): Long? {
        val reg = registrationDateMillis ?: return null
        return minOf(startOfDay(reg), installationMaxMillis())
    }

    /** Installation date ki max limit: abhi tak. Future date allowed nahi. */
    private fun installationMaxMillis(): Long = System.currentTimeMillis()

    /** Warranty: 1 se 999 months, max 3 digit. */
    private fun isValidWarranty(text: String): Boolean =
        text.length in 1..3 && text.all { it.isDigit() } && text.toInt() >= 1

    /** Solar Warranty: saal me, 1 se 40 years (2 digit). */
    private fun isValidWarrantyYears(text: String): Boolean =
        text.length in 1..2 && text.all { it.isDigit() } && text.toInt() in 1..MAX_SOLAR_WARRANTY_YEARS

    // ─────────────────────────────────────────────────────────
    // Date pickers
    // ─────────────────────────────────────────────────────────
    private fun showDatePickerInstalling(
        minDate: Long? = null,
        maxDate: Long? = null,
        onDateSelected: (String) -> Unit
    ) {
        val today = Calendar.getInstance()

        val datePickerDialog = DatePickerDialog(
            this,
            { _, y, m, d ->
                val selectedDate = Calendar.getInstance().apply { set(y, m, d) }
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                onDateSelected(sdf.format(selectedDate.time))
            },
            today.get(Calendar.YEAR),
            today.get(Calendar.MONTH),
            today.get(Calendar.DAY_OF_MONTH)
        )

        maxDate?.let { datePickerDialog.datePicker.maxDate = it }   // future date band
        minDate?.let { datePickerDialog.datePicker.minDate = it }   // registration date se pehle band

        datePickerDialog.show()
    }

    private fun showDatePicker(onDateSelected: (String) -> Unit) {
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        DatePickerDialog(this, { _, y, m, d ->
            val selectedDate = Calendar.getInstance().apply { set(y, m, d) }
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            onDateSelected(sdf.format(selectedDate.time))
        }, year, month, day).show()
    }

    private fun showCommissioningDatePicker(onDateSelected: (String) -> Unit) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        // Parse installation date
        val installationDateStr = f.installationDate

        if (installationDateStr.isEmpty()) {
            Toast.makeText(this, "Please enter installation date first", Toast.LENGTH_SHORT).show()
            return
        }

        val installationCalendar = Calendar.getInstance()
        try {
            val installationDate = sdf.parse(installationDateStr)
            installationCalendar.time = installationDate!!
        } catch (e: Exception) {
            Toast.makeText(this, "Invalid installation date format", Toast.LENGTH_SHORT).show()
            return
        }

        val year = installationCalendar.get(Calendar.YEAR)
        val month = installationCalendar.get(Calendar.MONTH)
        val day = installationCalendar.get(Calendar.DAY_OF_MONTH)

        val datePickerDialog = DatePickerDialog(this, { _, y, m, d ->
            val selectedCalendar = Calendar.getInstance().apply { set(y, m, d) }
            onDateSelected(sdf.format(selectedCalendar.time))
        }, year, month, day)

        // ✅ Commissioning date installation date se pehle nahi ho sakti, aur future nahi
        datePickerDialog.datePicker.minDate = installationCalendar.timeInMillis
        datePickerDialog.datePicker.maxDate = System.currentTimeMillis()

        datePickerDialog.show()
    }

    /** Training date, commissioning date se pehle ki nahi ho sakti, aur future nahi. */
    private fun showTrainingDatePicker(onDateSelected: (String) -> Unit) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        if (f.commissioningDate.isEmpty()) {
            Toast.makeText(this, "Please select Date of Commissioning first", Toast.LENGTH_SHORT).show()
            return
        }

        val minCalendar = Calendar.getInstance()
        try {
            minCalendar.time = sdf.parse(f.commissioningDate)!!
        } catch (e: Exception) {
            Toast.makeText(this, "Invalid commissioning date format", Toast.LENGTH_SHORT).show()
            return
        }

        // Picker pehle se chuni training date par khule, warna commissioning date par
        val startCalendar = Calendar.getInstance().apply { timeInMillis = minCalendar.timeInMillis }
        if (f.trainingDate.isNotEmpty()) {
            try {
                sdf.parse(f.trainingDate)?.let { startCalendar.time = it }
            } catch (_: Exception) {
            }
        }

        DatePickerDialog(
            this,
            { _, y, m, d ->
                val selected = Calendar.getInstance().apply { set(y, m, d) }
                onDateSelected(sdf.format(selected.time))
            },
            startCalendar.get(Calendar.YEAR),
            startCalendar.get(Calendar.MONTH),
            startCalendar.get(Calendar.DAY_OF_MONTH)
        ).apply {
            // Commissioning date se pehle ki dates band, future dates band
            datePicker.minDate = minCalendar.timeInMillis
            datePicker.maxDate = System.currentTimeMillis()
        }.show()
    }

    // ─────────────────────────────────────────────────────────
    // Validation (purana active validateForm)
    // ─────────────────────────────────────────────────────────
    private fun validateForm(): Boolean {
        var isValid = true
        val e = f.errors
        e.clear()

        fun showError(key: String, message: String) {
            e[key] = message
            isValid = false
        }

        // yyyy-MM-dd format hai, isliye string compare date compare jaisa hi chalta hai
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

        // 🔹 Installation Date: beneficiary registration date ya uske baad, future nahi
        // (saved draft me purani date ho sakti hai, isliye yahan bhi check)
        if (f.installationDate.isBlank()) {
            showError("installationDate", "Please select Date of Installation")
        } else {
            val picked = try {
                SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    .parse(f.installationDate)?.time
            } catch (_: Exception) {
                null
            }
            val min = installationMinMillis()
            if (f.installationDate > today) {
                showError("installationDate", "Date of Installation cannot be in the future")
            } else if (picked != null && min != null && picked < min) {
                showError(
                    "installationDate",
                    "Date of Installation cannot be before the beneficiary registration date"
                )
            }
        }

        // 🔹 Vendor Name
        if (f.vendorName.isBlank()) {
            showError("vendorName", "Please enter Vendor Name")
        }

        // 🔹 Local Installer Name
        if (f.localInstaller.isBlank()) {
            showError("localInstaller", "Please enter Local Installer Name")
        }

        // 🔹 Commissioning Date: installation date ya uske baad, future nahi
        if (f.commissioningDate.isBlank()) {
            showError("commissioningDate", "Please select Date of Commissioning")
        } else if (f.installationDate.isNotBlank() && f.commissioningDate < f.installationDate) {
            showError(
                "commissioningDate",
                "Date of Commissioning cannot be earlier than Date of Installation"
            )
        } else if (f.commissioningDate > today) {
            showError("commissioningDate", "Date of Commissioning cannot be in the future")
        }

        // 🔹 Training Date: commissioning date ya uske baad, future nahi
        if (f.trainingDate.isBlank()) {
            showError("trainingDate", "Please select Date of Training")
        } else if (f.commissioningDate.isNotBlank() && f.trainingDate < f.commissioningDate) {
            showError("trainingDate", "Date of Training cannot be earlier than Date of Commissioning")
        } else if (f.trainingDate > today) {
            showError("trainingDate", "Date of Training cannot be in the future")
        }
        // =============================================
// Scheme Subsidy
// =============================================
        when (f.schemeSupported) {

            null -> {
                showError(
                    "schemeSupported",
                    "Please select scheme/subsidy option"
                )
            }

            true -> {

                if (f.schemeName.isBlank()) {

                    showError(
                        "schemeName",
                        "Please specify scheme/subsidy"
                    )
                }
            }

            false -> Unit
        }

// =============================================
// Type Of Installation
// =============================================
        if (f.installationTypeId == null) {

            showError(
                "installationType",
                "Please select type of installation"
            )
        }
        // 🔹 SHG Women Count: purane code me comment me tha

        // 🔹 Monthly Saved Amount
        if (f.monthlySaved.isBlank()) {
            showError("monthlySaved", "Please enter monthly saved amount")
        }

        if (f.capacity.isBlank()) {
            showError("capacity", "Please enter Solar PV capacity installed (kW)")
        }

        // 🔹 Inverter / VFD warranty: optional, par bhare to max 3 digit
        if (f.inverterWarranty.isNotBlank() && !isValidWarranty(f.inverterWarranty)) {
            showError("inverterWarranty", "Inverter Warranty must be 1 to 3 digits (1 - 999 months)")
        }
        if (f.vfbWarranty.isNotBlank() && !isValidWarranty(f.vfbWarranty)) {
            showError("vfbWarranty", "VFD Motor Warranty must be 1 to 3 digits (1 - 999 months)")
        }

        // 🔹 Battery Warranty: sirf Off Grid / Hybrid me, mandatory (1 - 999 months)
        if (f.needsBattery()) {
            if (f.batteryWarranty.isBlank()) {
                showError("batteryWarranty", "Please enter Battery Warranty (months)")
            } else if (!isValidWarranty(f.batteryWarranty)) {
                showError("batteryWarranty", "Battery Warranty must be 1 to 3 digits (1 - 999 months)")
            }
        }

        // 🔹 Solar PV Module Name + Warranty (mandatory, warranty saal me)
        if (f.solarName.isBlank()) {
            showError("solarName", "Please enter Solar PV Module Name")
        }
        if (f.solarWarranty.isBlank()) {
            showError("solarWarranty", "Please enter Solar Warranty (years)")
        } else if (!isValidWarrantyYears(f.solarWarranty)) {
            showError("solarWarranty", "Solar Warranty must be in years (1 - $MAX_SOLAR_WARRANTY_YEARS)")
        }

        // 🔹 Maintenance Due
        if (f.maintenanceDue.isBlank()) {
            showError("maintenanceDue", "Please enter Annual Maintenance Due")
        }

        // 🔹 Customer Contact
        if (f.customerContact.isBlank()) {
            showError("customerContact", "Please enter Customer Service Contact")
        }

        // 🔹 Handover Form Completion Date: field hata diya gaya, isliye validation bhi nahi

        // 🔹 Photo
        if (adarImageName.isBlank()) {
            Toast.makeText(this, "Please attach a photo", Toast.LENGTH_SHORT).show()
            isValid = false
        }
        if (f.womenEntCount.isBlank()) {
            showError("womenEntCount", "Please enter No. of Additional Women Entrepreneurs engaged")
        }
        // 🔹 Dynamic women names validation: purane code me comment me tha

        return isValid
    }

    // ─────────────────────────────────────────────────────────
    // Save draft (purana saveFormData: 3 branches)
    // ─────────────────────────────────────────────────────────
    private fun saveFormData() {
        val existing = formData
        val form = if (existing != null && existing.isExported == 1) {
            // data upload ho chuka hai, image baaki
            buildEntity(
                isExported = 1,
                isExportedImage = 0,
                existing = existing,
                imageRoot = existing.EnterpriseImagePathRoot ?: ""   // URL mitna nahi chahiye
            )
        } else {
            buildEntity(
                isExported = 0,
                isExportedImage = 0,
                existing = null,
                imageRoot = ""
            )
        }
        Coroutines.main {
            repository.insertInstallment(form)
            toast("Form saved locally")
            finish()
        }
    }

    // ─────────────────────────────────────────────────────────
    // JSON
    // ─────────────────────────────────────────────────────────
    private  fun createInstallationJsonOrNull(form: InstalltionEntity): JSONObject? {
        val isFormEmpty =
            form.vendorName.isNullOrBlank() && form.installationDate.isBlank() && form.commissioningDate!!.isBlank() && form.trainingDate!!.isBlank() && form.ghgEmission!!.isBlank() && form.womenCount!!.isBlank() && form.inverterName.isNullOrBlank() && form.inverterWarranty.isNullOrBlank() && // also used for WarrantyPeriodInstallation
                    form.batteryName.isNullOrBlank() && form.batteryWarranty.isNullOrBlank() && form.solarName.isNullOrBlank() && form.solarWarranty.isNullOrBlank() && form.vfbMotorName.isNullOrBlank() && form.vfbWarranty.isNullOrBlank() && form.maintenanceDue!!.isBlank() && form.customerContact!!.isBlank() && form.handoverDate!!.isBlank()

        if (isFormEmpty) {
            Toast.makeText(
                this, "Please fill at least one field before uploading.", Toast.LENGTH_SHORT
            ).show()
            return null
        }

        return JSONObject().apply {
            put("BeneficiaryId", form.beneficiaryID)
            put("NameofVendor", form.vendorName ?: JSONObject.NULL)
            put("DateofInstallation", form.installationDate)
            put("DateofCommissioning", form.commissioningDate)
            put("DateofTraining", form.trainingDate)
            put("GHGEmissionYearlyKgs", form.ghgEmission)
            put("Numberofwomenemployed", form.womenCount)

            put("AnnualMaintenanceDue", form.maintenanceDue)
            put("ServiceContact", form.customerContact)
            put("CompletionDate", form.handoverDate)
            put("uuid", form.uuid)
            put("SynDate", getCurrentTimestamp())
            put("IsMobile", 1)
            put("CreatedBy", Prefs.getString("userId"))
            put("InverterWarranty", form.inverterWarranty ?: JSONObject.NULL)
            put("InverterName", form.inverterName ?: JSONObject.NULL)
            put("BatteryName", form.batteryName ?: JSONObject.NULL)
            put("BatteryWarranty", form.batteryWarranty ?: JSONObject.NULL)
            put("IsBattery", form.IsBattery ?: JSONObject.NULL)
            put("SolarName", form.solarName ?: JSONObject.NULL)
            put("SolarWarranty", form.solarWarranty ?: JSONObject.NULL)
            put("VfbMotorName", form.vfbMotorName ?: JSONObject.NULL)
            put("VfbWarranty", form.vfbWarranty ?: JSONObject.NULL)
            put("Version", getVersionReturn())
            put("NoofWomenEntrepreneurs", form.NoofWomenEntrepreneurs)
            put("NameofWomenEntrepreneurs", form.NameofWomenEntrepreneurs)
            put("NameofLocalProvider", form.NameofLocalProvider)
            put("Latitude", form.Latitude)
            put("Longitude", form.Longitude)
            put("Location", form.Location)
            put("MonthlyAmountSaved", form.MonthlyAmountSaved)
            put("UpdatedBy", form.UpdatedBy)
            put("ID", form.ID)
            put("SolarPowerVInstalledkw", form.SolarPowerVInstalledkw)
            put(
                "IsInstSptSchemeSubsidy",
                form.IsInstSptSchemeSubsidy ?: JSONObject.NULL
            )

            put(
                "IfYesSchemeSubsidy",
                form.IfYesSchemeSubsidy ?: JSONObject.NULL
            )

            put(
                "TypeOfInstallationId",
                form.TypeOfInstallationId ?: JSONObject.NULL
            )
        }
    }

    private  fun createInstallationJsonOrNull1(form: InstalltionEntity): JSONObject? {
        return JSONObject().apply {
            put("MonthlyAmountSaved", form.MonthlyAmountSaved)
            put("UpdatedBy", form.UpdatedBy)
            put("ID", form.ID)
            put("uuid", form.uuid)
            put("BeneficiaryId", form.beneficiaryID)
        }
    }

    // ─────────────────────────────────────────────────────────
    // Image helpers (purane code jaise)
    // ─────────────────────────────────────────────────────────
    private suspend fun fetchImageFromSDCard(imageName: String): String {
        var WorkPhotoBase64 = ""
        var imgFile: File? = null
        val imagesDir: File? =
            applicationContext.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        imgFile = File("$imagesDir/$imageName")

        val compressedImageFile = Compressor.compress(applicationContext, imgFile) {
            quality(50)
            size(524_288) // Max 512 KB
        }
        if (compressedImageFile.exists()) {
            val bitmapm: Bitmap = BitmapFactory.decodeFile(compressedImageFile.absolutePath)
            val outputStream = ByteArrayOutputStream()
            bitmapm.compress(Bitmap.CompressFormat.JPEG, 50, outputStream)
            WorkPhotoBase64 = Base64.encodeToString(outputStream.toByteArray(), Base64.DEFAULT)
        }
        return WorkPhotoBase64
    }

    /** Saved photo: file na mile to null (placeholder) aata hai. */
    private fun fetchImageBase64(imageName: String): Bitmap? {
        val imagesDir: File? = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        val imgFile = File("$imagesDir/$imageName")
        return if (imgFile.exists()) BitmapFactory.decodeFile(imgFile.absolutePath) else null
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

    /** Purana preview dialog (R.layout.dialog_image_layout): container ka screenshot save hota hai. */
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
                // Current Site
                if (ids == CAMERA_REQUEST_CODE) {
                    f.photoBitmap = bitmapl                // imvGeoTagDisplay.setImageBitmap
                    saveCompressImageToSDCardNew(bitmapl, 50)
                    adarImageName = fileName

                    // gallery (Pictures/DeweeImages) me save (GPS EXIF nahi, sirf normal photo)
                    val savedFile =
                        File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), fileName)
                    lifecycleScope.launch {
                        PersistentImageStore.publish(
                            this@InstallationFormActivityCompose, savedFile, savedFile.name,
                            null, null, captureTime.time
                        )
                    }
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

    // ─────────────────────────────────────────────────────────
    // Misc helpers
    // ─────────────────────────────────────────────────────────

    /** success == true YA StatusCode == 302 -> upload success maana jayega. */
    private fun isUploadSuccess(r: SolarResponseObject?): Boolean =
        r != null && (r.success || r.StatusCode == 302)

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun getCurrentTimestamp(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
        return formatter.format(Date())
    }

    private fun versionText(): String = try {
        val pInfo = packageManager.getPackageInfo(packageName, 0)
        "v${pInfo.versionName}"
    } catch (e: PackageManager.NameNotFoundException) {
        e.printStackTrace()
        ""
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

    private suspend fun getFormattedAddress(
        context: Context,
        latitude: Double,
        longitude: Double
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
                    ).filter { it.isNotBlank() }
                        .joinToString(", ")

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
                    contentResolver.insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        contentValues
                    )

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
}

/**
 * Purane toEntity() / toEntityy() ek me:
 * imageUploaded = false => isExportedImage = 0 (toEntity, data upload ke baad)
 * imageUploaded = true  => isExportedImage = 1 (toEntityy, image upload ke baad)
 * imageUrl = server se mila EnterpriseImgPathInstalled (image upload ke baad), warna response ka purana URL
 */
private fun InstallationCommissionResponse.toEntity(
    imageUploaded: Boolean,
    imageName: String,
    capacity: String,
    imageUrl: String? = null
): InstalltionEntity {
    val dateString = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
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
        enterpriseImagePath = imageName,

        NoofWomenEntrepreneurs = NoofWomenEntrepreneurs?.toString()
            ?.takeIf { !it.equals("null", true) } ?: "",

        NameofWomenEntrepreneurs = NameofWomenEntrepreneurs?.toString()
            ?.takeIf { !it.equals("null", true) } ?: "",

        isExportedImage = if (imageUploaded) 1 else 0,

        NameofLocalProvider = NameofLocalProvider?.toString()
            ?.takeIf { !it.equals("null", true) } ?: "",

        Latitude = Latitude,
        Longitude = Longitude,
        Location = Location,
        ID = ID,
        MonthlyAmountSaved = MonthlyAmountSaved,
        UpdatedBy = UpdatedBy,
        EnterpriseImagePathRoot = imageUrl ?: EnterpriseImagePathRoot,
        SolarPowerVInstalledkw = capacity,

        IsBattery = if (
            !BatteryName.isNullOrBlank() ||
            !BatteryWarranty.isNullOrBlank()
        ) 1 else 0,

        // ==========================
        // NEW FIELDS
        // ==========================
        IsInstSptSchemeSubsidy = IsInstSptSchemeSubsidy,

        IfYesSchemeSubsidy = IfYesSchemeSubsidy
            ?.takeIf { !it.equals("null", true) }
            ?: "",

        TypeOfInstallationId = TypeOfInstallationId
    )
}