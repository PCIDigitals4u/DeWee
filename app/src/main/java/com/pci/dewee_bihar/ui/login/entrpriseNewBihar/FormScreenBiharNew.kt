package com.pci.dewee_bihar.ui.login.entrpriseNewBihar

import android.Manifest
import android.app.Application
import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pci.dewee_bihar.ui.data.repositry.Repository
import com.pci.dewee_bihar.ui.login.FormRawResources
import com.pci.dewee_bihar.ui.login.ImageUtils
import com.pci.dewee_bihar.ui.login.PersistentImageStore
import com.pci.dewee_bihar.ui.login.TblBeneficiary
import com.pci.dewee_bihar.ui.refral.AddRefferalSaveModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume

// ---------------------------------------------------------------------------
// Colors
// ---------------------------------------------------------------------------
private val PageBackground = Color(0xFFF5F5F5)
private val SectionHeaderPurple = Color(0xFF6A1B9A)
private val TopBarPurple = Color(0xFF6A1B9A) // TODO: set to your real R.color.purple_700 if different
private val LocationBg = Color(0xFFDFFFD6)
private val LocationText = Color(0xFF33691E)
private val FieldStroke = Color(0xFF6A1B9A)
private val FieldErrorStroke = Color(0xFFFF0000)
private val BoxTextColor = Color(0xFF333333)
private val LabelBlack = Color(0xFF000000)

// ---------------------------------------------------------------------------
// Info dialog texts
// ---------------------------------------------------------------------------
private const val MOTOR_MESSAGE = "Type of Motor( motor name- note  up to 2 digits) in HP"

private const val MONTHLY_REVENUE_TITLE = "मासिक कुल बिक्री / Monthly Business Revenue "
private const val MONTHLY_REVENUE_MESSAGE =
    "• अगर आपको सही रूपए का पक्का पता नहीं है, तो कृपया एक अनुमान बताएं।\n[फील्ड स्टाफ: सबसे हाल ही में पूरे हुए महीने के बारे में पूछें]\n(जैसे, अगर नवंबर में इंटरव्यू ले रहे हैं, तो अक्टूबर के बारे में पूछें)\n\n• अगर उत्तरदाता को उस महीने का याद नहीं है, तो पूछें:\n\"एक आम महीने में, अनुमानित कितनी बिक्री होती है?\"\n\n-----------------------------\n\n• If you are unsure of the exact amount, please provide your best estimate.\n[Field Staff: Ask for the most recently completed month]\n(e.g., if interviewing in November, ask about October)\n\n• If the respondent cannot recall the specific month, ask:\n\"In a typical month, what is the approximate sale?\""

private const val BUSINESS_HISTORY_TITLE = "बिज़नेस ऑपरेटिंग हिस्ट्री / Business Operating History"
private const val BUSINESS_HISTORY_MESSAGE =
    "a)आपने यह बिज़नेस किस साल में शुरू किया था?\nजवाब: साल (YYYY फॉर्मेट) _______\n\nb) पिछले कितने वर्षों (कुल) से आप अपना बिज़नेस चला रहे हैं ?\nजवाब: केवल कुल साल _______\n(वर्तमान साल और इस साल के महीनों को शामिल न करें)\n\na) In which year did you start operating this business?\nResponse: Year (YYYY format) _______\n\nb) How many complete years has this business been operating?\nResponse: ______ years\n(Consider only complete years, not the present year or months)"

private const val OPERATING_HOURS_TITLE = "रोज़ाना काम के घंटे / Daily Operating Hours"
private const val OPERATING_HOURS_MESSAGE =
    "a) पिछले 7 दिनों में आपका यह बिज़नेस कितने दिन खुला या संचालित रहा है?\nजवाब: दिन (0–7) _______\n\nb) जिन दिनों यह बिज़नेस चालू या संचालित रहता है, उन दिनों यह आम तौर पर रोज़ कितने घंटे खुला रहता है? \nजवाब: घंटे प्रति दिन _______\n\n[ फील्ड स्टाफ़: अगर घंटे हर दिन अलग-अलग होते हैं, तो चालू दिनों का औसत पूछें ]\n[ घंटे दशमलव में भी स्वीकार करें (जैसे 8.5, 2.5, 4.5 घंटे) ]\n\na) During the last 7 days, for how many days was this business operational?\nResponse: Days (0–7) _______\n\nb) On the days when this business operates, how many hours per day is it typically open?\nResponse: Hours per day _______\n\n[ Field Staff: If hours vary by day, ask for average across operating days ]\n[ Accept fractional hours (e.g., 8.5, 2.5, 4.5 hours) ]"

private const val EMPLOYEES_TITLE = "कर्मचारियों की संख्या / Number of Employees"
private const val EMPLOYEES_MESSAGE =
    "a) अभी इस बिज़नेस में आपको मिला कर और कितने लोग काम करते हैं?\nजवाब: कुल नियमित कर्मचारी _______\n\nb) इन कर्मचारियों में से कितने लोगों को सैलरी मिलती है (आपको छोड़कर)?  \nजवाब: सैलरी पाने वाले कुल कर्मचारी _______\n\nc) सैलरी पाने वाले कर्मचारियों में से कितनी महिलाएं हैं?\nजवाब: कुल महिला कर्मचारी _______\n\n(कभी-कभी काम करने वालों को अपने जवाब में शामिल न करें)\n\na) How many people are currently working in this business, including yourself?\nResponse: Total regular employees _______\n\nb) Of these workers, how many are paid employees (excluding yourself)?\nResponse: Total paid employees _______\n\nc) Of the paid employees, how many are women?\nResponse: Total women employees _______"

private const val EDUCATION_TITLE = "शैक्षिक योग्यता/Educational Attainment"
private const val EDUCATION_MESSAGE =
    "“पूरी की” का मतलब है कि आपने वह स्तर पूरा कर लिया है और आपको सर्टिफिकेट मिला है या आप अगले स्तर पर चले गए हैं।\n\nWhat is the highest level of education you have completed?\nBy \"completed,\" we mean you finished that level and received a certificate or moved to the next level."

// ---------------------------------------------------------------------------
// Scroll-to-error registry
// ---------------------------------------------------------------------------
class FieldRegistry {
    val requesters = mutableMapOf<String, BringIntoViewRequester>()
    fun get(key: String) = requesters.getOrPut(key) { BringIntoViewRequester() }
}

private val LocalFieldRegistry = compositionLocalOf { FieldRegistry() }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.anchor(key: String?): Modifier =
    if (key == null) this else this.bringIntoViewRequester(LocalFieldRegistry.current.get(key))

// ===========================================================================
// MAIN SCREEN
// ===========================================================================
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FormScreenBiharNew(
    repository: Repository,
    rawResources: FormRawResources,
    addReferral: AddRefferalSaveModel?,
    editData: TblBeneficiary?,
    onBack: () -> Unit,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val application = context.applicationContext as Application

    val viewModel: FormViewModelNewBihar = viewModel(
        factory = FormViewModelNewBihar.Factory(application, repository, rawResources, addReferral, editData)
    )
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberScrollState()
    val registry = remember { FieldRegistry() }
    val scope = rememberCoroutineScope()

    var pendingPhotoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var showPhotoChooser by remember { mutableStateOf(false) }
    var locationStatus by remember { mutableStateOf("") }

    var motorInfoVisible by remember { mutableStateOf(false) }
    var monthlyIncomeInfoVisible by remember { mutableStateOf(false) }
    var businessHistoryInfoVisible by remember { mutableStateOf(false) }
    var operatingHoursInfoVisible by remember { mutableStateOf(false) }
    var employeesInfoVisible by remember { mutableStateOf(false) }
    var educationInfoVisible by remember { mutableStateOf(false) }

    val versionName = remember {
        try {
            "v" + context.packageManager.getPackageInfo(context.packageName, 0).versionName
        } catch (e: Exception) {
            ""
        }
    }

    // ---- ViewModel events ----
    LaunchedEffect(Unit) {
        // collect (NOT collectLatest) so a Toast is not cancelled by the ScrollToField that follows it
        viewModel.events.collect { event ->
            when (event) {
                is FormEvent.Toast -> launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(event.message)
                }
                is FormEvent.ScrollToField -> {
                    delay(150) // let error state recompose first
                    try {
                        registry.requesters[event.fieldKey]?.bringIntoView()
                    } catch (e: Exception) {
                        // field not currently composed; ignore
                    }
                }
                is FormEvent.Finish -> onFinished()
                is FormEvent.LaunchCamera -> {}
            }
        }
    }

    // ---- Location ----
    fun loadLocation() {
        scope.launch {
            locationStatus = "Fetching location…"
            val result = fetchDeviceLocation(context)
            if (result != null) {
                viewModel.onLocationDetected(result.lat, result.lng, result.address)
            } else {
                locationStatus = "Location not found. Turn on GPS and tap here to retry."
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) loadLocation()
        else locationStatus = "Location permission denied. Tap here to retry."
    }

    fun requestLocation() {
        if (!hasLocationPermission(context)) {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
            return
        }
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        if (!LocationManagerCompat.isLocationEnabled(lm)) {
            locationStatus = "GPS is off. Turn on location, then tap here to retry."
            context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            return
        }
        loadLocation()
    }

    LaunchedEffect(Unit) {
        if (!state.isEditMode) requestLocation()
    }

    // ---- Photo (optional): Camera ya Gallery ----
    suspend fun handlePhotoFile(photoFile: File) {
        isProcessingPhoto = true
        val capturedAt = System.currentTimeMillis()
        val bitmap = withContext(Dispatchers.IO) {
            ImageUtils.processCapturedPhoto(photoFile.absolutePath) // resize + <1MB
        }
        if (bitmap != null) {
            PersistentImageStore.publish(context, photoFile, photoFile.name, null, null, capturedAt)
            viewModel.onPhotoCaptured(photoFile.name, bitmap)
        } else {
            snackbarHostState.showSnackbar("Failed to load image")
        }
        isProcessingPhoto = false
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val path = pendingPhotoPath
        if (!success || path.isNullOrEmpty()) return@rememberLauncherForActivityResult
        scope.launch { handlePhotoFile(File(path)) }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent() // permission ki zaroorat nahi
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isProcessingPhoto = true
            val copied = withContext(Dispatchers.IO) { copyUriToFile(context, uri) }
            if (copied != null) {
                handlePhotoFile(copied)
            } else {
                isProcessingPhoto = false
                snackbarHostState.showSnackbar("Failed to load image")
            }
        }
    }

    fun launchCamera() {
        val file = createImageFile(context)
        pendingPhotoPath = file.absolutePath
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        cameraLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) launchCamera() }

    fun requestCameraCapture() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        if (granted) launchCamera() else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    // ---- Date picker helper ----
    fun showDatePicker(maxMillis: Long, onPicked: (String) -> Unit) {
        val cal = Calendar.getInstance()
        DatePickerDialog(
            context,
            { _, y, m, d -> onPicked("$y-${"%02d".format(m + 1)}-${"%02d".format(d)}") },
            cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)
        ).apply { datePicker.maxDate = maxMillis }.show()
    }

    // ======================= UI =======================
    CompositionLocalProvider(LocalFieldRegistry provides registry) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = PageBackground
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .background(PageBackground)
                    .verticalScroll(scrollState)
            ) {
                // ---- Top bar ----
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .background(TopBarPurple),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text(
                        "Enterprises Form",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        versionName, color = Color.White, fontSize = 16.sp,
                        fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 8.dp)
                    )
                }

                // ---- Location banner ----
                Text(
                    state.locationText.ifBlank { locationStatus },
                    color = LocationText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .anchor("location")
                        .clickable(enabled = state.locationText.isBlank() && !state.isEditMode) { requestLocation() }
                        .background(LocationBg)
                        .padding(12.dp)
                )
                ErrorText(state.locationError)

                Column(modifier = Modifier.padding(8.dp)) {

                    // ---- Photo (optional) ----
                    PhotoPickerCard(
                        bitmap = state.photoBitmap,
                        isProcessing = isProcessingPhoto,
                        error = state.photoError ?: state.errors["photo"],
                        onClick = { showPhotoChooser = true }
                    )
                    if (showPhotoChooser) {
                        PhotoSourceDialog(
                            onCamera = { showPhotoChooser = false; requestCameraCapture() },
                            onGallery = { showPhotoChooser = false; galleryLauncher.launch("image/*") },
                            onDismiss = { showPhotoChooser = false }
                        )
                    }

                    // ---- Register date ----
                    XmlStyleField(
                        label = "Register Date / पंजीकरण की तारीख*",
                        value = state.registerDate,
                        error = state.registerDateError,
                        readOnly = true,
                        fieldKey = "registerDate",
                        onClick = { showDatePicker(System.currentTimeMillis(), viewModel::onRegisterDateChanged) }
                    )

                    // ================= Geographical Background =================
                    SectionCard(title = "Geographical Background") {
                        FieldLabel(" राज्य / STATE *", 18)
                        SpinnerStyleBox(
                            selectedLabel = state.stateName,
                            enabled = false,
                            options = state.states,
                            onSelected = { _, _ -> }
                        )

                        FieldLabel(" जनपद / DISTRICT *", 18)
                        SpinnerStyleBox(
                            selectedLabel = state.districts.firstOrNull { it.first == state.districtId }?.second ?: "Select District",
                            options = state.districts,
                            error = state.districtError,
                            fieldKey = "district",
                            onSelected = { id, _ -> viewModel.onDistrictSelected(id) }
                        )

                        FieldLabel("ब्लॉक / Block *", 18)
                        RoundedClickBox(
                            text = state.blockName,
                            options = state.blocks,
                            error = state.blockError,
                            fieldKey = "block",
                            onSelected = { id, name -> viewModel.onBlockSelected(id, name) }
                        )

                        FieldLabel(" ग्राम पंचायत / GP Name *", 18)
                        RoundedClickBox(
                            text = state.gpName,
                            options = state.gps,
                            error = state.gpError,
                            fieldKey = "gp",
                            onSelected = { id, name -> viewModel.onGpSelected(id, name) }
                        )

                        XmlStyleField(
                            " गांव का नाम / Village Name *", state.village, state.villageError,
                            allowedChars = LettersSpace, fieldKey = "village", onValueChange = viewModel::onVillageChanged
                        )
                    }

                    // ================= SHG membership =================
                    Text(
                        "Are You a member any  SHG?",
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.titleMedium
                    )
                    YesNoRadio(
                        error = state.errors["shgMember"],
                        value = state.shgMember?.let { if (it) "Yes" else "No" },
                        fieldKey = "shgMember"
                    ) { value -> viewModel.onShgMemberChanged(value == "Yes") }

                    if (state.shgMember == true) {
                        SectionCard(title = "SHG Network") {
                            XmlStyleField("CLF Name*", state.clfName, state.clfError, allowedChars = LettersSpace, fieldKey = "clf", onValueChange = viewModel::onClfNameChanged)
                            XmlStyleField("Vo name *", state.voName, state.voError, allowedChars = LettersSpace, fieldKey = "vo", onValueChange = viewModel::onVoNameChanged)
                            XmlStyleField("स्वयं सहायता समूह का नाम / SHG Name *", state.shgName, state.shgNameError, allowedChars = LettersSpace, fieldKey = "shgName", onValueChange = viewModel::onShgNameChanged)
                        }
                    }

                    // ================= Basic Information =================
                    SectionCard(title = "Basic Information") {
                        XmlStyleField("उद्यम का नाम / Name of Enterprise", state.nameOfEnterprise, state.nameOfEnterpriseError, allowedChars = LettersSpace, fieldKey = "nameOfEnterprise", onValueChange = viewModel::onNameOfEnterpriseChanged)

                        FieldLabel(" उद्यम का प्रकार / Type of Enterprise *", 18)
                        RoundedClickBox(
                            text = state.selectedBusinessLabel.ifEmpty { "Select Type Of Enterprise *" },
                            options = state.businessTypes,
                            error = state.errors["businessType"],
                            fieldKey = "businessType",
                            onSelected = { id, label -> viewModel.onBusinessTypeSelected(id, label) }
                        )
                        if (state.typeOfEnterpriseOtherVisible) {
                            XmlStyleField("Type of Enterprise (Other) *", state.typeOfEnterpriseOther, state.typeOfEnterpriseOtherError, allowedChars = LettersSpace, fieldKey = "typeOfEnterpriseOther", onValueChange = viewModel::onTypeOfEnterpriseOtherChanged)
                        }

                        FieldLabel("Type of Enterprise Category *", 18)
                        RoundedClickBox(
                            text = state.selectedEnterpriseCategoryLabel.ifEmpty { "Select Type of Enterprise Category *" },
                            options = state.enterpriseCategories,
                            enabled = !state.enterpriseCategoryLocked,
                            error = state.errors["enterpriseCategory"],
                            fieldKey = "enterpriseCategory",
                            onSelected = { id, label -> viewModel.onEnterpriseCategorySelected(id, label) }
                        )
                        if (state.enterpriseCategoryOtherVisible) {
                            XmlStyleField("Type of Enterprise Category (Other) *", state.enterpriseCategoryOther, state.enterpriseCategoryOtherError, allowedChars = LettersSpace, fieldKey = "enterpriseCategoryOther", onValueChange = viewModel::onEnterpriseCategoryOtherChanged)
                        }

                        // Name of SHG member in family (SHG "Yes" hone par zaroori)
                        XmlStyleField(
                            "परिवार में SHG सदस्य का नाम / Name of SHG Member in family" + if (state.shgMember == true) " *" else "",
                            state.nameOfShgMemberInFamily, state.nameOfShgMemberError,
                            allowedChars = LettersSpace, fieldKey = "shgMemberFamily",
                            onValueChange = viewModel::onShgMemberInFamilyChanged
                        )

                        XmlStyleField("मालिक का नाम / Name of Owner *", state.nameOfOwner, state.nameOfOwnerError, allowedChars = LettersSpace, fieldKey = "nameOfOwner", onValueChange = viewModel::onNameOfOwnerChanged)

                        FieldLabel("Gender")
                        GenderRadio(state.gender, state.errors["gender"], "gender", viewModel::onGenderChanged)

                        XmlStyleField(
                            "मालिक की जन्म तिथि / DOB *", state.dob, state.dobError, readOnly = true,
                            fieldKey = "dob",
                            onClick = { showDatePicker(fifteenYearsAgoMillis(), viewModel::onDobChanged) }
                        )

                        XmlStyleField("अभिभावक का नाम / Name of Guardian *", state.nameOfGuardian, state.nameOfGuardianError, allowedChars = LettersSpace, fieldKey = "nameOfGuardian", onValueChange = viewModel::onNameOfGuardianChanged)

                        XmlStyleField(
                            "मुख्य मोबाइल नंबर / Primary Mobile Number *", state.primaryMobileNo, state.primaryMobileError,
                            keyboardType = KeyboardType.Phone, maxLength = 10, digitsOnly = true,
                            fieldKey = "primaryMobile", onValueChange = viewModel::onPrimaryMobileChanged
                        )
                        XmlStyleField(
                            "वैकल्पिक मोबाइल नंबर / Alternate Mobile Number", state.alternateMobileNo, null,
                            keyboardType = KeyboardType.Phone, maxLength = 10, digitsOnly = true,
                            onValueChange = viewModel::onAlternateMobileChanged
                        )

                        XmlStyleField(
                            "पिन कोड / PIN Code *", state.pincode, state.pincodeError,
                            keyboardType = KeyboardType.Number, maxLength = 6, digitsOnly = true,
                            fieldKey = "pincode", onValueChange = viewModel::onPincodeChanged
                        )

                        // ---- Power / DG / Motor ----
                        FieldLabel("क्या आपके पास पावर ग्रिड कनेक्शन है? / Do you have a grid connection? *")
                        YesNoRadio(state.errors["gridConnection"], state.gridConnection, "gridConnection", viewModel::onGridConnectionChanged)

                        FieldLabel("क्या आप डीजल जनरेटर का उपयोग करते हैं? / Do you use DG (diesel generator) set? *")
                        YesNoRadio(state.errors["dieselGenerator"], state.dieselGenerator, "dieselGenerator", viewModel::onDieselGeneratorChanged)

                        if (state.dieselGenerator == "Yes") {
                            XmlStyleField(
                                "डीजी सेट कितने घंटे चलता है? (औसत) / Average daily hours of operation *", state.dgHours,
                                state.dgHoursError, keyboardType = KeyboardType.Number,
                                digitsOnly = true, maxLength = 2, fieldKey = "dgHours", onValueChange = viewModel::onDgHoursChanged
                            )
                            XmlStyleField(
                                "डीजी सेट क्षमता (hp) / Capacity of DG set *", state.dgCapacity, state.dgCapacityError,
                                keyboardType = KeyboardType.Decimal, maxLength = 3, decimalOnly = true,
                                fieldKey = "dgCapacity", onValueChange = viewModel::onDgCapacityChanged
                            )
                            XmlStyleField(
                                "एक साल में औसत डीजल ख़र्च (रूपए में) / Average diesel expense in a year. *", state.dgAvgExpense,
                                state.dgAvgExpenseError, keyboardType = KeyboardType.Decimal,
                                decimalOnly = true, fieldKey = "dgAvgExpense", maxLength = 5,
                                onValueChange = viewModel::onDgAvgExpenseChanged
                            )
                        }

                        FieldLabel("क्या आप किसी मोटर उपकरण का उपयोग करते हैं? / Do you use any motor appliances? *")
                        YesNoRadio(state.errors["motorAppliances"], state.motorAppliances, "motorAppliances", viewModel::onMotorAppliancesChanged)

                        if (state.motorAppliances == "Yes") {
                            XmlStyleField(
                                "मोटर का प्रकार / Type of Motor( motor name- note  up to 2 digits) *", state.typeOfMotor,
                                state.typeOfMotorError, allowedChars = MotorChars, fieldKey = "typeOfMotor",
                                onValueChange = viewModel::onTypeOfMotorChanged,
                                trailingIcon = {
                                    IconButton(onClick = { motorInfoVisible = true }) {
                                        Icon(Icons.Default.Info, contentDescription = null, tint = SectionHeaderPurple)
                                    }
                                }
                            )
                            if (motorInfoVisible) {
                                InfoDialog(
                                    title = null,
                                    message = MOTOR_MESSAGE,
                                    onDismiss = { motorInfoVisible = false }
                                )
                            }
                        }

                        // ---- Monthly revenue ----
                        InfoRow("मासिक कुल बिक्री(Monthly Business Revenue )") { monthlyIncomeInfoVisible = true }
                        if (monthlyIncomeInfoVisible) {
                            InfoDialog(
                                title = MONTHLY_REVENUE_TITLE,
                                message = MONTHLY_REVENUE_MESSAGE,
                                onDismiss = { monthlyIncomeInfoVisible = false }
                            )
                        }
                        XmlStyleField(
                            "पिछले पूरे महीने में (1-30 या 31 तक), इस बिज़नेस से कुल अनुमानित बिक्री कितनी थी?*", state.monthlyIncome,
                            state.monthlyIncomeError, keyboardType = KeyboardType.Decimal,
                            decimalOnly = true, maxLength = 6, fieldKey = "monthlyIncome",
                            onValueChange = viewModel::onMonthlyIncomeChanged
                        )

                        // ---- Business operating history ----
                        InfoRow("बिज़नेस ऑपरेटिंग हिस्ट्री(Business Operating History)") { businessHistoryInfoVisible = true }
                        if (businessHistoryInfoVisible) {
                            InfoDialog(
                                title = BUSINESS_HISTORY_TITLE,
                                message = BUSINESS_HISTORY_MESSAGE,
                                onDismiss = { businessHistoryInfoVisible = false }
                            )
                        }
                        FieldLabel("आपने यह बिज़नेस किस साल में शुरू किया था? *")
                        SpinnerStyleBox(
                            selectedLabel = state.businessStartYear,
                            options = state.yearOptions.mapIndexed { i, y -> i to y },
                            error = state.errors["businessStartYear"],
                            fieldKey = "businessStartYear",
                            sortAlphabetically = false,
                            onSelected = { _, label -> viewModel.onBusinessStartYearSelected(label) }
                        )
                        XmlStyleField(
                            "पिछले कितने वर्षों (कुल) से आप अपना बिज़नेस चला रहे हैं ? *", state.totalBusinessYears,
                            state.totalBusinessYearsError, keyboardType = KeyboardType.Number,
                            digitsOnly = true, maxLength = 3, fieldKey = "totalBusinessYears",
                            onValueChange = viewModel::onTotalBusinessYearsChanged
                        )

                        // ---- Daily operating hours ----
                        InfoRow("रोज़ाना काम के घंटे(Daily Operating Hours)") { operatingHoursInfoVisible = true }
                        if (operatingHoursInfoVisible) {
                            InfoDialog(
                                title = OPERATING_HOURS_TITLE,
                                message = OPERATING_HOURS_MESSAGE,
                                onDismiss = { operatingHoursInfoVisible = false }
                            )
                        }
                        XmlStyleField(
                            "पिछले 7 दिनों में आपका यह बिज़नेस कितने दिन खुला या संचालित रहा है?(दिन (0-7) ) *", state.businessDays,
                            state.businessDaysError, keyboardType = KeyboardType.Number,
                            digitsOnly = true, maxLength = 1, fieldKey = "businessDays",
                            onValueChange = viewModel::onBusinessDaysChanged
                        )
                        XmlStyleField(
                            "जिन दिनों यह बिज़नेस चालू या संचालित रहता है, उन दिनों यह आम तौर पर रोज़ कितने घंटे खुला रहता है? *", state.businessHours,
                            state.businessHoursError, keyboardType = KeyboardType.Decimal,
                            decimalOnly = true, maxLength = 6, fieldKey = "businessHours",
                            onValueChange = viewModel::onBusinessHoursChanged
                        )

                        // ---- Employees ----
                        InfoRow("कर्मचारियों की संख्या(Number of Employees)") { employeesInfoVisible = true }
                        if (employeesInfoVisible) {
                            InfoDialog(
                                title = EMPLOYEES_TITLE,
                                message = EMPLOYEES_MESSAGE,
                                onDismiss = { employeesInfoVisible = false }
                            )
                        }
                        XmlStyleField(
                            "अभी इस बिज़नेस में आपको मिला कर और कितने लोग काम करते हैं?*", state.totalPeople,
                            state.totalPeopleError, keyboardType = KeyboardType.Number,
                            digitsOnly = true, maxLength = 2, fieldKey = "totalPeople",
                            onValueChange = viewModel::onTotalPeopleChanged
                        )
                        XmlStyleField(
                            "इन कर्मचारियों में से कितने लोगों को सैलरी मिलती है (आपको छोड़कर)?  *", state.paidEmployees,
                            state.paidEmployeesError, keyboardType = KeyboardType.Number,
                            digitsOnly = true, maxLength = 2, fieldKey = "paidEmployees",
                            onValueChange = viewModel::onPaidEmployeesChanged
                        )
                        XmlStyleField(
                            "सैलरी पाने वाले कर्मचारियों में से कितनी महिलाएं हैं *", state.femaleEmployees,
                            state.femaleEmployeesError, keyboardType = KeyboardType.Number,
                            digitsOnly = true, maxLength = 2, fieldKey = "femaleEmployees",
                            onValueChange = viewModel::onFemaleEmployeesChanged
                        )

                        // ---- Education ----
                        InfoRow("शैक्षिक योग्यता") { educationInfoVisible = true }
                        if (educationInfoVisible) {
                            InfoDialog(
                                title = EDUCATION_TITLE,
                                message = EDUCATION_MESSAGE,
                                onDismiss = { educationInfoVisible = false }
                            )
                        }
                        FieldLabel("आपने किस स्तर तक की पढ़ाई पूरी की है?*")
                        SpinnerStyleBox(
                            selectedLabel = state.educationLabel,
                            options = state.educationOptions.map { (it.first ?: -1) to it.second },
                            error = state.errors["education"],
                            fieldKey = "education",
                            sortAlphabetically = false,
                            onSelected = { id, label -> viewModel.onEducationSelected(id.takeIf { it != -1 }, label) }
                        )
                        if (state.otherEducationVisible) {
                            XmlStyleField("अन्य औपचारिक शिक्षा (पूरा लिखें)", state.otherEducation, state.otherEducationError, allowedChars = LettersSpace, fieldKey = "otherEducation", onValueChange = viewModel::onOtherEducationChanged)
                        }

                        XmlStyleField(
                            "Technical load assessment (kW)", state.loadAssessmentKw, state.loadAssessmentError,
                            keyboardType = KeyboardType.Decimal,
                            decimalOnly = true,
                            maxIntDigits = 2,
                            maxFractionDigits = 2,
                            fieldKey = "loadAssessment",
                            onValueChange = viewModel::onLoadAssessmentChanged
                        )
                        XmlStyleField(
                            "Enter Remarks", state.remarks, null, singleLine = false, maxLength = 250, minLines = 3,
                            onValueChange = viewModel::onRemarksChanged
                        )
                    }

                    // ================= Save button =================
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 5.dp, top = 5.dp, end = 5.dp, bottom = 50.dp)
                    ) {
                        Button(
                            onClick = viewModel::onSaveClicked,
                            enabled = !state.isSaving && !state.isUploading,
                            colors = ButtonDefaults.buttonColors(containerColor = SectionHeaderPurple, contentColor = Color.White),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(5.dp)
                        ) {
                            if (state.isSaving) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                            else Text("Save As Draft")
                        }
                    }
                }
            }
        }
    }
}

// ===========================================================================
// Reusable components
// ===========================================================================

@Composable
private fun ErrorText(msg: String?) {
    msg?.let {
        Text(it, color = FieldErrorStroke, fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp, top = 2.dp))
    }
}

@Composable
private fun FieldLabel(text: String, fontSize: Int = 16) {
    Text(text, color = LabelBlack, fontSize = fontSize.sp, modifier = Modifier.padding(5.dp))
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .background(SectionHeaderPurple),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                title,
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 10.dp)
            )
        }
        Column(modifier = Modifier.padding(5.dp), content = content)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun XmlStyleField(
    label: String,
    value: String,
    error: String?,
    readOnly: Boolean = false,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    maxLength: Int? = null,
    digitsOnly: Boolean = false,
    decimalOnly: Boolean = false,
    maxIntDigits: Int? = null,        // '.' se pehle kitne digit
    maxFractionDigits: Int? = null,   // '.' ke baad kitne digit
    allowedChars: ((Char) -> Boolean)? = null,
    minLines: Int = 1,
    fieldKey: String? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    onValueChange: ((String) -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    if (onClick != null) {
        LaunchedEffect(interactionSource) {
            interactionSource.interactions.collect { interaction ->
                if (interaction is PressInteraction.Release) onClick()
            }
        }
    }

    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            var filtered = input
            if (digitsOnly) filtered = filtered.filter { it in '0'..'9' }
            if (decimalOnly) {
                filtered = if (maxIntDigits != null && maxFractionDigits != null)
                    filterDecimalLimited(filtered, maxIntDigits, maxFractionDigits)
                else
                    filterDecimal(filtered)
            }
            if (allowedChars != null) filtered = filtered.filter(allowedChars)
            if (maxLength != null) filtered = filtered.take(maxLength)
            onValueChange?.invoke(filtered)
        },
        label = { Text(label) },
        readOnly = readOnly || onClick != null,
        enabled = enabled,
        singleLine = singleLine,
        isError = error != null,
        trailingIcon = trailingIcon,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        supportingText = { error?.let { Text(it, color = FieldErrorStroke) } },
        interactionSource = interactionSource,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = FieldStroke,
            unfocusedBorderColor = FieldStroke.copy(alpha = 0.6f),
            errorBorderColor = FieldErrorStroke,
            focusedLabelColor = FieldStroke,
            cursorColor = FieldStroke
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(5.dp)
            .heightIn(min = if (minLines > 1) (56 + (minLines - 1) * 24).dp else 0.dp)
            .anchor(fieldKey)
    )
}

// ---- Input filters ----
private val LettersSpace: (Char) -> Boolean = { it in 'a'..'z' || it in 'A'..'Z' || it == ' ' }
private val MotorChars: (Char) -> Boolean =
    { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' || it == ',' || it == '-' || it == '.' || it == ' ' }

/** Digits with at most one '.', like android:inputType="numberDecimal". */
private fun filterDecimal(s: String): String {
    val sb = StringBuilder()
    var dot = false
    for (c in s) {
        if (c in '0'..'9') sb.append(c)
        else if (c == '.' && !dot) { sb.append(c); dot = true }
    }
    return sb.toString()
}

/** Decimal with limited digits: maxInt digits before '.', maxFrac digits after. */
private fun filterDecimalLimited(s: String, maxInt: Int, maxFrac: Int): String {
    val sb = StringBuilder()
    var dot = false
    var intCount = 0
    var fracCount = 0
    for (c in s) {
        if (c in '0'..'9') {
            if (!dot) {
                if (intCount < maxInt) { sb.append(c); intCount++ }
            } else {
                if (fracCount < maxFrac) { sb.append(c); fracCount++ }
            }
        } else if (c == '.' && !dot) {
            sb.append(c)
            dot = true
        }
    }
    return sb.toString()
}

// ---- Natural sort ----
private val NaturalChunk = Regex("\\d+|\\D+")

/** "District 2" < "District 10", case-insensitive natural order. */
private fun naturalCompare(a: String, b: String): Int {
    val x = NaturalChunk.findAll(a.trim()).map { it.value }.toList()
    val y = NaturalChunk.findAll(b.trim()).map { it.value }.toList()
    for (i in 0 until minOf(x.size, y.size)) {
        val p = x[i]
        val q = y[i]
        val c = if (p[0].isDigit() && q[0].isDigit()) {
            val n1 = p.trimStart('0').ifEmpty { "0" }
            val n2 = q.trimStart('0').ifEmpty { "0" }
            if (n1.length != n2.length) n1.length - n2.length else n1.compareTo(n2)
        } else p.compareTo(q, ignoreCase = true)
        if (c != 0) return c
    }
    return x.size - y.size
}

// ---- Searchable dropdowns ----
@Composable
private fun SearchableSelectDialog(
    options: List<Pair<Int, String>>,
    sortAlphabetically: Boolean,
    onSelected: (Int, String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }

    val ordered = remember(options, sortAlphabetically) {
        if (sortAlphabetically) options.sortedWith { a, b -> naturalCompare(a.second, b.second) }
        else options
    }
    val filtered = remember(ordered, query) {
        val q = query.trim()
        if (q.isEmpty()) ordered else ordered.filter { it.second.contains(q, ignoreCase = true) }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(12.dp), color = Color.White) {
            Column(modifier = Modifier.padding(12.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search / खोजें") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FieldStroke,
                        unfocusedBorderColor = FieldStroke.copy(alpha = 0.6f),
                        cursorColor = FieldStroke
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                if (filtered.isEmpty()) {
                    Text(
                        "No results found",
                        color = BoxTextColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        textAlign = TextAlign.Center
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 350.dp)) {
                        items(filtered) { (id, label) ->
                            Text(
                                text = label,
                                color = BoxTextColor,
                                fontSize = 15.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelected(id, label)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 12.dp)
                            )
                            HorizontalDivider(color = Color(0xFFEEEEEE)) // use Divider(...) on older Material3
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundedClickBox(
    text: String,
    options: List<Pair<Int, String>>,
    enabled: Boolean = true,
    error: String? = null,
    fieldKey: String? = null,
    sortAlphabetically: Boolean = true,
    onSelected: (Int, String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = Modifier.padding(5.dp).anchor(fieldKey)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (enabled) Color.White else Color(0xFFEEEEEE))
                .border(
                    1.dp,
                    if (error != null) FieldErrorStroke else Color(0xFFCCCCCC),
                    RoundedCornerShape(6.dp)
                )
                .let {
                    if (enabled) it.clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { expanded = true } else it
                }
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(text, color = BoxTextColor, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        ErrorText(error)
    }
    if (enabled && expanded) {
        SearchableSelectDialog(
            options = options,
            sortAlphabetically = sortAlphabetically,
            onSelected = onSelected,
            onDismiss = { expanded = false }
        )
    }
}

@Composable
private fun SpinnerStyleBox(
    selectedLabel: String,
    options: List<Pair<Int, String>>,
    enabled: Boolean = true,
    error: String? = null,
    fieldKey: String? = null,
    sortAlphabetically: Boolean = true,
    onSelected: (Int, String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = Modifier.padding(5.dp).anchor(fieldKey)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (enabled) Color.White else Color(0xFFEEEEEE))
                .border(
                    1.dp,
                    if (error != null) FieldErrorStroke else Color(0xFFCCCCCC),
                    RoundedCornerShape(4.dp)
                )
                .let {
                    if (enabled) it.clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { expanded = true } else it
                }
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(selectedLabel, color = BoxTextColor, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        ErrorText(error)
    }
    if (enabled && expanded) {
        SearchableSelectDialog(
            options = options,
            sortAlphabetically = sortAlphabetically,
            onSelected = onSelected,
            onDismiss = { expanded = false }
        )
    }
}

// ---- Radios ----
@Composable
private fun YesNoRadio(
    error: String?,
    value: String?,
    fieldKey: String? = null,
    onChanged: (String) -> Unit
) {
    Column(modifier = Modifier.anchor(fieldKey)) {
        Row(modifier = Modifier.padding(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = value == "Yes", onClick = { onChanged("Yes") })
                Text("Yes")
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp)) {
                RadioButton(selected = value == "No", onClick = { onChanged("No") })
                Text("No")
            }
        }
        ErrorText(error)
    }
}

@Composable
private fun GenderRadio(
    value: String?,
    error: String? = null,
    fieldKey: String? = null,
    onChanged: (String) -> Unit
) {
    Column(modifier = Modifier.anchor(fieldKey)) {
        Row(modifier = Modifier.padding(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = value == "Male", onClick = { onChanged("Male") })
                Text("Male")
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp)) {
                RadioButton(selected = value == "Female", onClick = { onChanged("Female") })
                Text("Female")
            }
        }
        ErrorText(error)
    }
}

// ---- Info row + dialog ----
@Composable
private fun InfoRow(label: String, onInfoClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = LabelBlack, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        IconButton(onClick = onInfoClick) {
            Icon(Icons.Default.Info, contentDescription = "Info", tint = SectionHeaderPurple)
        }
    }
}

@Composable
private fun InfoDialog(title: String?, message: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("ठीक है") } },
        title = title?.let { { Text(it) } },
        text = { Text(message) }
    )
}

// ---- Photo card (optional) + Camera/Gallery chooser ----
@Composable
private fun PhotoPickerCard(
    bitmap: Bitmap?,
    isProcessing: Boolean,
    error: String?,
    onClick: () -> Unit
) {
    Column(modifier = Modifier.anchor("photo")) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Enterprise Image (Optional)\nCamera ya Gallery se",
                modifier = Modifier.weight(0.5f).padding(8.dp),
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold
            )
            Box(
                modifier = Modifier.weight(0.5f).fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(150.dp)
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ) { onClick() },
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isProcessing -> CircularProgressIndicator()
                        bitmap != null -> Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Enterprise photo",
                            modifier = Modifier.fillMaxSize()
                        )
                        else -> Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(70.dp))
                    }
                }
            }
        }
        ErrorText(error)
    }
}

@Composable
private fun PhotoSourceDialog(
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Image / फोटो चुनें") },
        text = {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCamera() }
                        .padding(vertical = 12.dp)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, tint = SectionHeaderPurple)
                    Spacer(Modifier.width(12.dp))
                    Text("Camera", fontSize = 16.sp)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onGallery() }
                        .padding(vertical = 12.dp)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = SectionHeaderPurple)
                    Spacer(Modifier.width(12.dp))
                    Text("Gallery", fontSize = 16.sp)
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ===========================================================================
// Helpers (date / photo / location)
// ===========================================================================

private fun fifteenYearsAgoMillis(): Long =
    Calendar.getInstance().apply { add(Calendar.YEAR, -15) }.timeInMillis

/** Camera ke liye temp file (app-specific Pictures folder me). */
private fun createImageFile(context: Context): File {
    val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
    val storageDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
    return File.createTempFile("JPEG_${timeStamp}_", ".jpg", storageDir)
}

/** Gallery se chuni hui image ko app ki file me copy karta hai (IO thread par call karein). */
private fun copyUriToFile(context: Context, uri: Uri): File? {
    return try {
        val file = createImageFile(context)
        context.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        } ?: return null
        file
    } catch (e: Exception) {
        null
    }
}

private class DeviceLocation(val lat: String, val lng: String, val address: String)

private fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

/** Fresh fix from GPS, then network (10 s each); falls back to the newest last-known location. */
@Suppress("MissingPermission")
private suspend fun fetchDeviceLocation(context: Context): DeviceLocation? {
    if (!hasLocationPermission(context)) return null

    val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        .filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
    if (providers.isEmpty()) return null

    var location: Location? = null
    for (p in providers) {
        location = withTimeoutOrNull(10_000) { currentLocation(context, lm, p) }
        if (location != null) break
    }
    if (location == null) {
        location = providers
            .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
    }
    val loc = location ?: return null

    val formatter = DecimalFormat("##.#######")
    val lat = formatter.format(loc.latitude)
    val lng = formatter.format(loc.longitude)

    // Geocoder does network I/O -> keep it off the main thread
    val address = withContext(Dispatchers.IO) {
        try {
            @Suppress("DEPRECATION")
            val addresses = Geocoder(context, Locale.getDefault()).getFromLocation(loc.latitude, loc.longitude, 1)
            if (!addresses.isNullOrEmpty()) {
                val a = addresses[0]
                val full = listOfNotNull(
                    a.thoroughfare, a.subLocality, a.locality, a.subAdminArea, a.adminArea, a.postalCode, a.countryName
                ).filter { it.isNotBlank() }.joinToString(", ")
                "Lat: $lat, Lng: $lng\nAddress: $full"
            } else {
                "Lat: $lat, Lng: $lng\nAddress: Not Found"
            }
        } catch (e: Exception) {
            "Lat: $lat, Lng: $lng\nAddress: Not Found"
        }
    }
    return DeviceLocation(lat, lng, address)
}

@Suppress("MissingPermission")
private suspend fun currentLocation(context: Context, lm: LocationManager, provider: String): Location? =
    suspendCancellableCoroutine { cont ->
        val signal = CancellationSignal()
        cont.invokeOnCancellation { signal.cancel() }
        LocationManagerCompat.getCurrentLocation(
            lm, provider, signal, ContextCompat.getMainExecutor(context)
        ) { loc -> if (cont.isActive) cont.resume(loc) }
    }