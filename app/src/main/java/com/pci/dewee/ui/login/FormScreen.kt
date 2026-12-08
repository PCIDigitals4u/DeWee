/*
package com.pci.dewee.ui.login

import android.Manifest
import android.app.Application
import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.refral.AddRefferalSaveModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import java.io.File
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val PageBackground = Color(0xFFF5F5F5)
private val SectionHeaderPurple = Color(0xFF6A1B9A)
private val TopBarPurple =
    Color(0xFF6A1B9A) // TODO: set to your real R.color.purple_700 if different
private val LocationBg = Color(0xFFDFFFD6)
private val LocationText = Color(0xFF33691E)
private val FieldStroke = Color(0xFF6A1B9A)
private val FieldErrorStroke = Color(0xFFFF0000)
private val BoxTextColor = Color(0xFF333333)
private val LabelBlack = Color(0xFF000000)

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

@Composable
private fun ErrorText(msg: String?) {
    msg?.let {
        Text(
            it,
            color = FieldErrorStroke,
            fontSize = 12.sp,
            modifier = Modifier.padding(start = 8.dp, top = 2.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FormScreen(
    repository: Repository,
    rawResources: FormRawResources,
    addReferral: AddRefferalSaveModel?,
    editData: TblBeneficiary?,
    onBack: () -> Unit,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val application = context.applicationContext as Application

    val viewModel: FormViewModel = viewModel(
        factory = FormViewModel.Factory(
            application,
            repository,
            rawResources,
            addReferral,
            editData
        )
    )
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberScrollState()
    val registry = remember { FieldRegistry() }
    var pendingPhotoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    val versionName = remember {
        try {
            "v" + context.packageManager.getPackageInfo(context.packageName, 0).versionName
        } catch (e: Exception) {
            ""
        }
    }

    // API label mile to wo, warna hardcoded default. required=true par " *" lagta hai.
    fun lbl(key: String, default: String, required: Boolean = false): String {
        val api = state.labels[key] ?: return default
        return if (required) "$api *" else api
    }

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

    // ---- Location: ask permission, then fetch a fresh fix (with fallbacks) ----
    val scope = rememberCoroutineScope()
    var locationStatus by remember { mutableStateOf("") }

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
        val hasPermission =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
        if (!hasPermission) {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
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

    // ---- Camera plumbing ----
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val path = pendingPhotoPath
        if (!success || path.isNullOrEmpty()) return@rememberLauncherForActivityResult

        scope.launch {
            isProcessingPhoto = true
            val photoFile = File(path)
            val capturedAt = System.currentTimeMillis()

            // Normal photo: image par Lat/Long/Date stamp nahi, EXIF me GPS bhi nahi
            val bitmap = withContext(Dispatchers.IO) {
                ImageUtils.processCapturedPhoto(path)                               // resize + <1MB
            }

            if (bitmap != null) {
                // Pictures/DeweeImages (uninstall ke baad bhi rehta hai), bina GPS ke
                PersistentImageStore.publish(
                    context,
                    photoFile,
                    photoFile.name,
                    null,
                    null,
                    capturedAt
                )
                viewModel.onPhotoCaptured(photoFile.name, bitmap)
            } else {
                snackbarHostState.showSnackbar("Failed to load image")
            }
            isProcessingPhoto = false
        }
    }

    fun launchCamera() {
        val file = createImageFile(context)
        pendingPhotoPath = file.absolutePath
        val uri: Uri =
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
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

    var motorInfoVisible by remember { mutableStateOf(false) }
    var monthlyIncomeInfoVisible by remember { mutableStateOf(false) }
    var businessHistoryInfoVisible by remember { mutableStateOf(false) }
    var operatingHoursInfoVisible by remember { mutableStateOf(false) }
    var employeesInfoVisible by remember { mutableStateOf(false) }
    var educationInfoVisible by remember { mutableStateOf(false) }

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
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Text(
                        "Enterprises Form",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        versionName,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(end = 8.dp)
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

                    XmlStyleField(
                        label = lbl("RegisterDate", "Register Date / पंजीकरण की तारीख*", true),
                        value = state.registerDate,
                        error = state.registerDateError,
                        readOnly = true,
                        fieldKey = "registerDate",
                        onClick = {
                            val cal = Calendar.getInstance()
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    viewModel.onRegisterDateChanged(
                                        "$y-${
                                            "%02d".format(
                                                m + 1
                                            )
                                        }-${"%02d".format(d)}"
                                    )
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            ).apply { datePicker.maxDate = System.currentTimeMillis() }.show()
                        }
                    )

                    // ---- Language dropdown (ab enabled) ----
                    Text(
                        " Language *",
                        color = LabelBlack,
                        fontSize = 18.sp,
                        modifier = Modifier.padding(5.dp)
                    )
                    SpinnerStyleBox(
                        selectedLabel = state.language,
                        options = state.languages.mapIndexed { i, s -> i to s },
                        sortAlphabetically = false,
                        onSelected = { _, label -> viewModel.onLanguageSelected(label) }
                    )

                    // ================= Geographical Background =================
                    SectionCard(title = "Geographical Background") {
                        Text(
                            lbl("StateId", " राज्य / STATE *", true),
                            color = LabelBlack,
                            fontSize = 18.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        SpinnerStyleBox(
                            selectedLabel = state.stateName,
                            enabled = false,
                            options = state.states,
                            onSelected = { _, _ -> }
                        )

                        Text(
                            lbl("DistrictId", " जनपद / DISTRICT *", true),
                            color = LabelBlack,
                            fontSize = 18.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        SpinnerStyleBox(
                            selectedLabel = state.districts.firstOrNull { it.first == state.districtId }?.second
                                ?: "Select District",
                            options = state.districts,
                            error = state.districtError,
                            fieldKey = "district",
                            onSelected = { id, _ -> viewModel.onDistrictSelected(id) }
                        )

                        Text(
                            lbl("BlockId", "ब्लॉक / Block *", true),
                            color = LabelBlack,
                            fontSize = 18.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        RoundedClickBox(
                            text = state.blockName,
                            options = state.blocks,
                            error = state.blockError,
                            fieldKey = "block",
                            onSelected = { id, name -> viewModel.onBlockSelected(id, name) }
                        )

                        Text(
                            lbl("GPId", " ग्राम पंचायत / GP Name *", true),
                            color = LabelBlack,
                            fontSize = 18.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        RoundedClickBox(
                            text = state.gpName,
                            options = state.gps,
                            error = state.gpError,
                            fieldKey = "gp",
                            onSelected = { id, name -> viewModel.onGpSelected(id, name) }
                        )

                        XmlStyleField(
                            lbl("Village", " गांव का नाम / Village Name *", true),
                            state.village,
                            state.villageError,
                            allowedChars = LettersSpace,
                            fieldKey = "village",
                            onValueChange = viewModel::onVillageChanged
                        )
                    }

                    // ================= SHG membership =================
                    Text(
                        lbl("SHGMember", "Are You a member any  SHG?"),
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
                            XmlStyleField(
                                lbl("CLF", "CLF Name*", true),
                                state.clfName,
                                state.clfError,
                                allowedChars = LettersSpace,
                                fieldKey = "clf",
                                onValueChange = viewModel::onClfNameChanged
                            )
                            XmlStyleField(
                                lbl(
                                    "NameofSHG",
                                    "स्वयं सहायता समूह का नाम / SHG Name *",
                                    true
                                ),
                                state.shgName,
                                state.shgNameError,
                                allowedChars = LettersSpace,
                                fieldKey = "shgName",
                                onValueChange = viewModel::onShgNameChanged
                            )
                            XmlStyleField(
                                lbl(
                                    "YearOfSHG",
                                    "SHG की स्थापना वर्ष / Establishment Year of SHG *",
                                    true
                                ),
                                state.shgYear,
                                state.shgYearError,
                                keyboardType = KeyboardType.Number,
                                maxLength = 4,
                                digitsOnly = true,
                                fieldKey = "shgYear",
                                onValueChange = viewModel::onShgYearChanged
                            )
                            XmlStyleField(
                                lbl(
                                    "NameofSHGMember",
                                    "परिवार में SHG सदस्य का नाम / Name of SHG Member in family *",
                                    true
                                ),
                                state.nameOfShgMemberInFamily,
                                state.nameOfShgMemberError,
                                allowedChars = LettersSpace,
                                fieldKey = "shgMemberFamily",
                                onValueChange = viewModel::onShgMemberInFamilyChanged
                            )
                            XmlStyleField(
                                "Vo name *",
                                state.voName,
                                state.voError,
                                allowedChars = LettersSpace,
                                fieldKey = "vo",
                                onValueChange = viewModel::onVoNameChanged
                            )

                            Text(
                                lbl("SHGReceivedRFFund", "Has SHG Received RF?"),
                                modifier = Modifier.padding(top = 16.dp)
                            )
                            YesNoRadio(
                                error = null,
                                value = state.shgReceivedRfFund,
                                onChanged = viewModel::onRfFundChanged
                            )

                            Text(
                                lbl("BankLinkageDone", "Is bank linkage done?"),
                                modifier = Modifier.padding(top = 16.dp)
                            )
                            YesNoRadio(
                                error = state.bankLinkageError ?: state.errors["bankLinkage"],
                                value = state.bankLinkageDone,
                                fieldKey = "bankLinkage",
                                onChanged = viewModel::onBankLinkageChanged
                            )
                        }
                    }

                    // ================= Basic Information =================
                    SectionCard(title = "Basic Information") {
                        XmlStyleField(
                            lbl("NameofEnterprise", "उद्यम का नाम / Name of Enterprise"),
                            state.nameOfEnterprise,
                            state.nameOfEnterpriseError,
                            allowedChars = LettersSpace,
                            fieldKey = "nameOfEnterprise",
                            onValueChange = viewModel::onNameOfEnterpriseChanged
                        )

                        Text(
                            lbl(
                                "TypeofEnterpriseBusinId",
                                " उद्यम का प्रकार / Type of Enterprise *",
                                true
                            ), fontSize = 18.sp, modifier = Modifier.padding(5.dp)
                        )
                        RoundedClickBox(
                            text = state.selectedBusinessLabel.ifEmpty { "Select Type Of Enterprise *" },
                            options = state.businessTypes,
                            error = state.errors["businessType"],
                            fieldKey = "businessType",
                            onSelected = { id, label ->
                                viewModel.onBusinessTypeSelected(
                                    id,
                                    label
                                )
                            }
                        )
                        if (state.typeOfEnterpriseOtherVisible) {
                            XmlStyleField(
                                lbl(
                                    "EnterpriseBusinId_other",
                                    "Type of Enterprise (Other) *",
                                    true
                                ),
                                state.typeOfEnterpriseOther,
                                state.typeOfEnterpriseOtherError,
                                allowedChars = LettersSpace,
                                fieldKey = "typeOfEnterpriseOther",
                                onValueChange = viewModel::onTypeOfEnterpriseOtherChanged
                            )
                        }

                        Text(
                            lbl("EnterpriseCategory", "Type of Enterprise Category *", true),
                            fontSize = 18.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        // Category Type of Enterprise se auto-set hoti hai; lock hone par user badal nahi sakta
                        RoundedClickBox(
                            text = state.selectedEnterpriseCategoryLabel.ifEmpty { "Select Type of Enterprise Category *" },
                            options = state.enterpriseCategories,
                            enabled = !state.enterpriseCategoryLocked,
                            error = state.errors["enterpriseCategory"],
                            fieldKey = "enterpriseCategory",
                            onSelected = { id, label ->
                                viewModel.onEnterpriseCategorySelected(
                                    id,
                                    label
                                )
                            }
                        )
                        if (state.enterpriseCategoryOtherVisible) {
                            XmlStyleField(
                                lbl(
                                    "EnterpriseCategoryOther",
                                    "Type of Enterprise Category (Other) *",
                                    true
                                ),
                                state.enterpriseCategoryOther,
                                state.enterpriseCategoryOtherError,
                                allowedChars = LettersSpace,
                                fieldKey = "enterpriseCategoryOther",
                                onValueChange = viewModel::onEnterpriseCategoryOtherChanged
                            )
                        }

                        XmlStyleField(
                            lbl(
                                "NameofEnterpriseOwner",
                                "मालिक का नाम / Name of Owner *",
                                true
                            ),
                            state.nameOfOwner,
                            state.nameOfOwnerError,
                            allowedChars = LettersSpace,
                            fieldKey = "nameOfOwner",
                            onValueChange = viewModel::onNameOfOwnerChanged
                        )

                        Text(
                            lbl("EnterpriseOwner_Gender", "Gender"),
                            color = LabelBlack,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        GenderRadio(
                            state.gender,
                            state.errors["gender"],
                            "gender",
                            viewModel::onGenderChanged
                        )

                        XmlStyleField(
                            lbl("DOB", "मालिक की जन्म तिथि / DOB *", true),
                            state.dob,
                            state.dobError,
                            readOnly = true,
                            fieldKey = "dob",
                            onClick = {
                                val cal = Calendar.getInstance()
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        viewModel.onDobChanged(
                                            "$y-${"%02d".format(m + 1)}-${
                                                "%02d".format(
                                                    d
                                                )
                                            }"
                                        )
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).apply { datePicker.maxDate = fifteenYearsAgoMillis() }.show()
                            }
                        )

                        XmlStyleField(
                            lbl(
                                "NameofGuardian",
                                "अभिभावक का नाम / Name of Guardian *",
                                true
                            ),
                            state.nameOfGuardian,
                            state.nameOfGuardianError,
                            allowedChars = LettersSpace,
                            fieldKey = "nameOfGuardian",
                            onValueChange = viewModel::onNameOfGuardianChanged
                        )

                        Text(
                            lbl("Guardian_Gender", "Gender"),
                            color = LabelBlack,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        GenderRadio(
                            state.guardianGender,
                            state.errors["guardianGender"],
                            "guardianGender",
                            viewModel::onGuardianGenderChanged
                        )

                        XmlStyleField(
                            lbl(
                                "PrimaryMobileNo",
                                "मुख्य मोबाइल नंबर / Primary Mobile Number *",
                                true
                            ),
                            state.primaryMobileNo,
                            state.primaryMobileError,
                            keyboardType = KeyboardType.Phone,
                            maxLength = 10,
                            digitsOnly = true,
                            fieldKey = "primaryMobile",
                            onValueChange = viewModel::onPrimaryMobileChanged
                        )
                        XmlStyleField(
                            lbl(
                                "AlternateMobileNo",
                                "वैकल्पिक मोबाइल नंबर / Alternate Mobile Number"
                            ),
                            state.alternateMobileNo,
                            null,
                            keyboardType = KeyboardType.Phone,
                            maxLength = 10,
                            digitsOnly = true,
                            onValueChange = viewModel::onAlternateMobileChanged
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(5.dp)
                        ) {
                            Checkbox(
                                checked = state.whatsAppSameAsPrimary,
                                onCheckedChange = viewModel::onWhatsAppSameAsPrimaryChanged
                            )
                            Text("Is Primary Mobile Number same as whatsApp mobile number?")
                        }
                        XmlStyleField(
                            lbl(
                                "WhatsAppMobileNo",
                                "व्हाट्सएप मोबाइल नंबर / WhatsApp Mobile Number"
                            ),
                            state.whatsAppMobileNo,
                            null,
                            keyboardType = KeyboardType.Phone,
                            maxLength = 10,
                            digitsOnly = true,
                            enabled = !state.whatsAppSameAsPrimary,
                            onValueChange = viewModel::onWhatsAppMobileChanged
                        )

                        XmlStyleField(
                            lbl("Pincode", "पिन कोड / PIN Code *", true),
                            state.pincode,
                            state.pincodeError,
                            keyboardType = KeyboardType.Number,
                            maxLength = 6,
                            digitsOnly = true,
                            fieldKey = "pincode",
                            onValueChange = viewModel::onPincodeChanged
                        )

                        Text(
                            lbl(
                                "CategoryBusinessInstallationId",
                                "व्यवसाय स्थापना की श्रेणी / Category of Business Installation *",
                                true
                            ), fontSize = 18.sp, modifier = Modifier.padding(5.dp)
                        )
                        SpinnerStyleBox(
                            selectedLabel = state.typeOfBusinessInstallLabel,
                            options = state.businessInstallations,
                            error = state.errors["businessInstall"],
                            fieldKey = "businessInstall",
                            onSelected = { id, label ->
                                viewModel.onBusinessInstallSelected(
                                    id,
                                    label
                                )
                            }
                        )

                        Text(
                            lbl("SpaceAvailableId", "उपलब्ध स्थान / Space Available *", true),
                            fontSize = 18.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        SpinnerStyleBox(
                            selectedLabel = state.spaceAvailableLabel,
                            options = state.spaceAvailableOptions,
                            error = state.errors["spaceAvailable"],
                            fieldKey = "spaceAvailable",
                            onSelected = { id, label ->
                                viewModel.onSpaceAvailableSelected(
                                    id,
                                    label
                                )
                            }
                        )

                        XmlStyleField(
                            lbl(
                                "SpaceAvailable_Area",
                                "उपलब्ध स्थान क्षेत्र (वर्ग फुट) / Space Available Area (sq.ft) *",
                                true
                            ),
                            state.spaceAvailableArea,
                            state.spaceAvailableAreaError,
                            keyboardType = KeyboardType.Decimal,
                            decimalOnly = true,
                            maxLength = 10,
                            fieldKey = "spaceAvailableArea",
                            onValueChange = viewModel::onSpaceAvailableAreaChanged
                        )

                        Text(
                            lbl(
                                "NatureofSpaceId",
                                "उपलब्ध स्थान की प्रकृति / Nature of Space *",
                                true
                            ),
                            color = LabelBlack,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        SpinnerStyleBox(
                            selectedLabel = state.natureOfSpaceLabel,
                            options = state.natureOfSpaceOptions,
                            error = state.errors["natureOfSpace"],
                            fieldKey = "natureOfSpace",
                            onSelected = { id, label ->
                                viewModel.onNatureOfSpaceSelected(
                                    id,
                                    label
                                )
                            }
                        )
                        if (state.natureOfSpaceOtherVisible) {
                            XmlStyleField(
                                lbl(
                                    "NatureofSpace_other",
                                    " Nature of Space (Other) *",
                                    true
                                ),
                                state.natureOfSpaceOther,
                                state.natureOfSpaceOtherError,
                                allowedChars = LettersSpace,
                                fieldKey = "natureOfSpaceOther",
                                onValueChange = viewModel::onNatureOfSpaceOtherChanged
                            )
                        }

                        Text(
                            lbl(
                                "YNGridconnection",
                                "क्या आपके पास पावर ग्रिड कनेक्शन है? / Do you have a grid connection? *",
                                true
                            ),
                            color = LabelBlack,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        YesNoRadio(
                            state.errors["gridConnection"],
                            state.gridConnection,
                            "gridConnection",
                            viewModel::onGridConnectionChanged
                        )

                        Text(
                            lbl(
                                "YNDieselGenerator",
                                "क्या आप डीजल जनरेटर का उपयोग करते हैं? / Do you use DG (diesel generator) set? *",
                                true
                            ),
                            color = LabelBlack,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        YesNoRadio(
                            state.errors["dieselGenerator"],
                            state.dieselGenerator,
                            "dieselGenerator",
                            viewModel::onDieselGeneratorChanged
                        )

                        if (state.dieselGenerator == "Yes") {
                            XmlStyleField(
                                lbl(
                                    "DGYesAverageDailyHours",
                                    "डीजी सेट कितने घंटे चलता है? (औसत) / Average daily hours of operation *",
                                    true
                                ),
                                state.dgHours,
                                state.dgHoursError,
                                keyboardType = KeyboardType.Number,
                                digitsOnly = true,
                                maxLength = 2,
                                fieldKey = "dgHours",
                                onValueChange = viewModel::onDgHoursChanged
                            )
                            XmlStyleField(
                                lbl(
                                    "DGCapacity",
                                    "डीजी सेट क्षमता (hp) / Capacity of DG set *",
                                    true
                                ),
                                state.dgCapacity,
                                state.dgCapacityError,
                                keyboardType = KeyboardType.Decimal,
                                maxLength = 3,
                                decimalOnly = true,
                                fieldKey = "dgCapacity",
                                onValueChange = viewModel::onDgCapacityChanged
                            )
                            XmlStyleField(
                                lbl(
                                    "DGAverageExpense",
                                    "एक साल में औसत डीजल ख़र्च (रूपए में) / Average diesel expense in a year. *",
                                    true
                                ),
                                state.dgAvgExpense,
                                state.dgAvgExpenseError,
                                keyboardType = KeyboardType.Decimal,
                                decimalOnly = true,
                                fieldKey = "dgAvgExpense",
                                maxLength = 5,
                                onValueChange = viewModel::onDgAvgExpenseChanged
                            )
                        }

                        Text(
                            lbl(
                                "YNMotorAppliances",
                                "क्या आप किसी मोटर उपकरण का उपयोग करते हैं? / Do you use any motor appliances? *",
                                true
                            ),
                            color = LabelBlack,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        YesNoRadio(
                            state.errors["motorAppliances"],
                            state.motorAppliances,
                            "motorAppliances",
                            viewModel::onMotorAppliancesChanged
                        )

                        if (state.motorAppliances == "Yes") {
                            XmlStyleField(
                                lbl(
                                    "IfYesTypeofMotor",
                                    "मोटर का प्रकार / Type of Motor( motor name- note  up to 2 digits) *",
                                    true
                                ),
                                state.typeOfMotor,
                                state.typeOfMotorError,
                                allowedChars = MotorChars,
                                fieldKey = "typeOfMotor",
                                onValueChange = viewModel::onTypeOfMotorChanged,
                                trailingIcon = {
                                    IconButton(onClick = { motorInfoVisible = true }) {
                                        Icon(
                                            Icons.Default.Info,
                                            contentDescription = null,
                                            tint = SectionHeaderPurple
                                        )
                                    }
                                }
                            )
                            if (motorInfoVisible) {
                                InfoDialog(
                                    title = null,
                                    message = "Type of Motor( motor name- note  up to 2 digits) in HP",
                                    onDismiss = { motorInfoVisible = false }
                                )
                            }
                        }

                        Text(
                            lbl(
                                "YNGovtSchemessubsidy",
                                "क्या आप सौर ऊर्जा से संबंधित किसी सरकारी योजना/सब्सिडी के बारे में जानते हैं? / Are you aware of any govt. schemes / subsidy related to solar energy? *",
                                true
                            ),
                            color = LabelBlack, fontSize = 16.sp, modifier = Modifier.padding(5.dp)
                        )
                        YesNoRadio(
                            state.errors["solarScheme"],
                            state.solarScheme,
                            "solarScheme",
                            viewModel::onSolarSchemeChanged
                        )
                        if (state.solarScheme == "Yes") {
                            XmlStyleField(
                                lbl("YesNameofscheme", "Enter Scheme Name"),
                                state.schemeName,
                                state.schemeNameError,
                                fieldKey = "schemeName",
                                onValueChange = viewModel::onSchemeNameChanged
                            )
                        }

                        Text(
                            lbl(
                                "SolarInstallationId",
                                "क्या आप सौर ऊर्जा की स्थापना चाहते हैं? / Do you want a solar installation? *",
                                true
                            ),
                            color = LabelBlack,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        SpinnerStyleBox(
                            selectedLabel = state.solarInstallationLabel,
                            options = state.solarInstallationOptions,
                            error = state.errors["solarInstallation"],
                            fieldKey = "solarInstallation",
                            onSelected = { id, label ->
                                viewModel.onSolarInstallationSelected(
                                    id,
                                    label
                                )
                            }
                        )

                        Text(
                            lbl(
                                "YNFinancialSupport",
                                "क्या आपको वित्तीय सहायता की आवश्यकता है? / Do you need financial support? *",
                                true
                            ),
                            color = LabelBlack,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        YesNoRadio(
                            state.errors["financialSupport"],
                            state.financialSupport,
                            "financialSupport",
                            viewModel::onFinancialSupportChanged
                        )

                        // ---- Photo capture card ----
                        Column(modifier = Modifier.anchor("photo")) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .padding(top = 10.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Take Snapshort of enterprise",
                                    modifier = Modifier
                                        .weight(0.5f)
                                        .padding(8.dp),
                                    textAlign = TextAlign.Center,
                                    fontWeight = FontWeight.Bold
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(0.5f)
                                        .fillMaxHeight(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(150.dp)
                                            .clickable(
                                                indication = null,
                                                interactionSource = remember { MutableInteractionSource() }
                                            ) { requestCameraCapture() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isProcessingPhoto) {
                                            CircularProgressIndicator()
                                        } else if (state.photoBitmap != null) {
                                            Image(
                                                bitmap = state.photoBitmap!!.asImageBitmap(),
                                                contentDescription = "Enterprise photo",
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                Icons.Default.CameraAlt,
                                                contentDescription = null,
                                                modifier = Modifier.size(70.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            ErrorText(state.photoError ?: state.errors["photo"])
                        }

                        Text(
                            lbl("YesNoEnterprisePwD", "क्या उद्यम के मालिक या कोई कर्मचारी दिव्यांग हैं?/Is the owner/ any employee at the enterprise a PwD? *", true),
                            color = LabelBlack, fontSize = 16.sp, modifier = Modifier.padding(5.dp)
                        )
                        Column(modifier = Modifier.anchor("pwd")) {
                            Row {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(
                                        selected = state.enterprisePwD == "Yes",
                                        onClick = { viewModel.onEnterprisePwDChanged("Yes") })
                                    Text("हाँ")
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 16.dp)
                                ) {
                                    RadioButton(
                                        selected = state.enterprisePwD == "No",
                                        onClick = { viewModel.onEnterprisePwDChanged("No") })
                                    Text("नहीं")
                                }
                            }
                            ErrorText(state.errors["pwd"])
                        }

                        InfoRow("मासिक कुल बिक्री(Monthly Business Revenue )") {
                            monthlyIncomeInfoVisible = true
                        }
                        if (monthlyIncomeInfoVisible) {
                            InfoDialog(
                                title = "मासिक कुल बिक्री / Monthly Business Revenue ",
                                message = "• अगर आपको सही रूपए का पक्का पता नहीं है, तो कृपया एक अनुमान बताएं।\n[फील्ड स्टाफ: सबसे हाल ही में पूरे हुए महीने के बारे में पूछें]\n(जैसे, अगर नवंबर में इंटरव्यू ले रहे हैं, तो अक्टूबर के बारे में पूछें)\n\n• अगर उत्तरदाता को उस महीने का याद नहीं है, तो पूछें:\n\"एक आम महीने में, अनुमानित कितनी बिक्री होती है?\"\n\n-----------------------------\n\n• If you are unsure of the exact amount, please provide your best estimate.\n[Field Staff: Ask for the most recently completed month]\n(e.g., if interviewing in November, ask about October)\n\n• If the respondent cannot recall the specific month, ask:\n\"In a typical month, what is the approximate sale?\"",
                                onDismiss = { monthlyIncomeInfoVisible = false }
                            )
                        }
                        XmlStyleField(
                            lbl("MonthlyBusinessRevenue", "पिछले पूरे महीने में (1-30 या 31 तक), इस बिज़नेस से कुल अनुमानित बिक्री कितनी थी?", true),
                            state.monthlyIncome,
                            state.monthlyIncomeError,
                            keyboardType = KeyboardType.Decimal,
                            decimalOnly = true,
                            maxLength = 6,
                            fieldKey = "monthlyIncome",
                            onValueChange = viewModel::onMonthlyIncomeChanged
                        )

                        InfoRow("बिज़नेस ऑपरेटिंग हिस्ट्री(Business Operating History)") {
                            businessHistoryInfoVisible = true
                        }
                        if (businessHistoryInfoVisible) {
                            InfoDialog(
                                title = "बिज़नेस ऑपरेटिंग हिस्ट्री / Business Operating History",
                                message = "a)आपने यह बिज़नेस किस साल में शुरू किया था?\nजवाब: साल (YYYY फॉर्मेट) _______\n\nb) पिछले कितने वर्षों (कुल) से आप अपना बिज़नेस चला रहे हैं ?\nजवाब: केवल कुल साल _______\n(वर्तमान साल और इस साल के महीनों को शामिल न करें)\n\na) In which year did you start operating this business?\nResponse: Year (YYYY format) _______\n\nb) How many complete years has this business been operating?\nResponse: ______ years\n(Consider only complete years, not the present year or months)",
                                onDismiss = { businessHistoryInfoVisible = false }
                            )
                        }
                        Text(
                            lbl("BusinessOperatingHistoryYear",  "आपने यह बिज़नेस किस साल में शुरू किया था? *", true),

                            color = LabelBlack,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        SpinnerStyleBox(
                            selectedLabel = state.businessStartYear,
                            options = state.yearOptions.mapIndexed { i, y -> i to y },
                            error = state.errors["businessStartYear"],
                            fieldKey = "businessStartYear",
                            sortAlphabetically = false, // keep ViewModel's year order
                            onSelected = { _, label -> viewModel.onBusinessStartYearSelected(label) }
                        )
                        XmlStyleField(
                            lbl("BusinessOperatingHistoryTotalYear", "पिछले कितने वर्षों (कुल) से आप अपना बिज़नेस चला रहे हैं ? *", true),

                            state.totalBusinessYears,
                            state.totalBusinessYearsError,
                            keyboardType = KeyboardType.Number,
                            digitsOnly = true,
                            maxLength = 3,
                            fieldKey = "totalBusinessYears",
                            onValueChange = viewModel::onTotalBusinessYearsChanged
                        )

                        InfoRow("रोज़ाना काम के घंटे(Daily Operating Hours)") {
                            operatingHoursInfoVisible = true
                        }
                        if (operatingHoursInfoVisible) {
                            InfoDialog(
                                title = "रोज़ाना काम के घंटे / Daily Operating Hours",
                                message = "a) पिछले 7 दिनों में आपका यह बिज़नेस कितने दिन खुला या संचालित रहा है?\nजवाब: दिन (0–7) _______\n\nb) जिन दिनों यह बिज़नेस चालू या संचालित रहता है, उन दिनों यह आम तौर पर रोज़ कितने घंटे खुला रहता है? \nजवाब: घंटे प्रति दिन _______\n\n[ फील्ड स्टाफ़: अगर घंटे हर दिन अलग-अलग होते हैं, तो चालू दिनों का औसत पूछें ]\n[ घंटे दशमलव में भी स्वीकार करें (जैसे 8.5, 2.5, 4.5 घंटे) ]\n\na) During the last 7 days, for how many days was this business operational?\nResponse: Days (0–7) _______\n\nb) On the days when this business operates, how many hours per day is it typically open?\nResponse: Hours per day _______\n\n[ Field Staff: If hours vary by day, ask for average across operating days ]\n[ Accept fractional hours (e.g., 8.5, 2.5, 4.5 hours) ]",
                                onDismiss = { operatingHoursInfoVisible = false }
                            )
                        }
                        XmlStyleField(
                            lbl("DailyOperatingDays","पिछले 7 दिनों में आपका यह बिज़नेस कितने दिन खुला या संचालित रहा है?(दिन (0-7) ) *",true),
                            state.businessDays,
                            state.businessDaysError,
                            keyboardType = KeyboardType.Number,
                            digitsOnly = true,
                            maxLength = 1,
                            fieldKey = "businessDays",
                            onValueChange = viewModel::onBusinessDaysChanged
                        )
                        XmlStyleField(
                            lbl("DailyOperatingHours","जिन दिनों यह बिज़नेस चालू या संचालित रहता है, उन दिनों यह आम तौर पर रोज़ कितने घंटे खुला रहता है? *",true),
                            state.businessHours,
                            state.businessHoursError,
                            keyboardType = KeyboardType.Decimal,
                            decimalOnly = true,
                            maxLength = 6,
                            fieldKey = "businessHours",
                            onValueChange = viewModel::onBusinessHoursChanged
                        )

                        InfoRow("कर्मचारियों की संख्या(Number of Employees)") {
                            employeesInfoVisible = true
                        }
                        if (employeesInfoVisible) {
                            InfoDialog(
                                title = "कर्मचारियों की संख्या / Number of Employees",
                                message = "a) अभी इस बिज़नेस में आपको मिला कर और कितने लोग काम करते हैं?\nजवाब: कुल नियमित कर्मचारी _______\n\nb) इन कर्मचारियों में से कितने लोगों को सैलरी मिलती है (आपको छोड़कर)?  \nजवाब: सैलरी पाने वाले कुल कर्मचारी _______\n\nc) सैलरी पाने वाले कर्मचारियों में से कितनी महिलाएं हैं?\nजवाब: कुल महिला कर्मचारी _______\n\n(कभी-कभी काम करने वालों को अपने जवाब में शामिल न करें)\n\na) How many people are currently working in this business, including yourself?\nResponse: Total regular employees _______\n\nb) Of these workers, how many are paid employees (excluding yourself)?\nResponse: Total paid employees _______\n\nc) Of the paid employees, how many are women?\nResponse: Total women employees _______",
                                onDismiss = { employeesInfoVisible = false }
                            )
                        }
                        XmlStyleField(
                            lbl("NoofEmployeesRegular","अभी इस बिज़नेस में आपको मिला कर और कितने लोग काम करते हैं?*",true),
                            state.totalPeople,
                            state.totalPeopleError,
                            keyboardType = KeyboardType.Number,
                            digitsOnly = true,
                            maxLength = 2,
                            fieldKey = "totalPeople",
                            onValueChange = viewModel::onTotalPeopleChanged
                        )
                        XmlStyleField(
                            lbl("NoofPaidEmployees","इन कर्मचारियों में से कितने लोगों को सैलरी मिलती है (आपको छोड़कर)?  *",true),
                            state.paidEmployees,
                            state.paidEmployeesError,
                            keyboardType = KeyboardType.Number,
                            digitsOnly = true,
                            maxLength = 2,
                            fieldKey = "paidEmployees",
                            onValueChange = viewModel::onPaidEmployeesChanged
                        )
                        XmlStyleField(
                            lbl("NoofWomenEmployees","सैलरी पाने वाले कर्मचारियों में से कितनी महिलाएं हैं *",true),
                            state.femaleEmployees,
                            state.femaleEmployeesError,
                            keyboardType = KeyboardType.Number,
                            digitsOnly = true,
                            maxLength = 2,
                            fieldKey = "femaleEmployees",
                            onValueChange = viewModel::onFemaleEmployeesChanged
                        )

                        InfoRow("शैक्षिक योग्यता") { educationInfoVisible = true }
                        if (educationInfoVisible) {
                            InfoDialog(
                                title = "शैक्षिक योग्यता/Educational Attainment",
                                message = "“पूरी की” का मतलब है कि आपने वह स्तर पूरा कर लिया है और आपको सर्टिफिकेट मिला है या आप अगले स्तर पर चले गए हैं।\n\nWhat is the highest level of education you have completed?\nBy \"completed,\" we mean you finished that level and received a certificate or moved to the next level.",
                                onDismiss = { educationInfoVisible = false }
                            )
                        }
                        Text(
                            lbl("EducationalAttainmentId",
                                "आपने किस स्तर तक की पढ़ाई पूरी की है?*",true),
                            color = LabelBlack,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        SpinnerStyleBox(
                            selectedLabel = state.educationLabel,
                            options = state.educationOptions.map { (it.first ?: -1) to it.second },
                            error = state.errors["education"],
                            fieldKey = "education",
                            sortAlphabetically = false, // keep logical order (Primary -> Graduate)
                            onSelected = { id, label ->
                                viewModel.onEducationSelected(
                                    id.takeIf { it != -1 },
                                    label
                                )
                            }
                        )
                        if (state.otherEducationVisible) {
                            XmlStyleField(
                                lbl("OtherEducationalAttainment",
                                    "अन्य औपचारिक शिक्षा (पूरा लिखें)",true),
                                state.otherEducation,
                                state.otherEducationError,
                                allowedChars = LettersSpace,
                                fieldKey = "otherEducation",
                                onValueChange = viewModel::onOtherEducationChanged
                            )
                        }

                        XmlStyleField(
                            "Technical load assessment (kW)",
                            state.loadAssessmentKw,
                            state.loadAssessmentError,
                            keyboardType = KeyboardType.Decimal,
                            decimalOnly = true,
                            maxIntDigits = 2,
                            maxFractionDigits = 2,
                            fieldKey = "loadAssessment",
                            onValueChange = viewModel::onLoadAssessmentChanged
                        )
                        XmlStyleField(
                            "Enter Remarks",
                            state.remarks,
                            null,
                            singleLine = false,
                            maxLength = 250,
                            minLines = 3,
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
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SectionHeaderPurple,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(5.dp)
                        ) {
                            if (state.isSaving) CircularProgressIndicator(
                                modifier = Modifier.size(
                                    18.dp
                                ), strokeWidth = 2.dp, color = Color.White
                            )
                            else Text("Save As Draft")
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Reusable components
// ---------------------------------------------------------------------------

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
                if (interaction is PressInteraction.Release) {
                    onClick()
                }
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

*/
/** Decimal with limited digits: maxInt digits before '.', maxFrac digits after. *//*

private fun filterDecimalLimited(s: String, maxInt: Int, maxFrac: Int): String {
    val sb = StringBuilder()
    var dot = false
    var intCount = 0
    var fracCount = 0
    for (c in s) {
        if (c in '0'..'9') {
            if (!dot) {
                if (intCount < maxInt) {
                    sb.append(c); intCount++
                }
            } else {
                if (fracCount < maxFrac) {
                    sb.append(c); fracCount++
                }
            }
        } else if (c == '.' && !dot) {
            sb.append(c)
            dot = true
        }
    }
    return sb.toString()
}

// ---- Input filters matching the old XML (android:digits / inputType / maxLength) ----
private val LettersSpace: (Char) -> Boolean = { it in 'a'..'z' || it in 'A'..'Z' || it == ' ' }
private val MotorChars: (Char) -> Boolean =
    { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' || it == ',' || it == '-' || it == '.' || it == ' ' }

*/
/** Digits with at most one '.', like android:inputType="numberDecimal". *//*

private fun filterDecimal(s: String): String {
    val sb = StringBuilder()
    var dot = false
    for (c in s) {
        if (c in '0'..'9') sb.append(c)
        else if (c == '.' && !dot) {
            sb.append(c); dot = true
        }
    }
    return sb.toString()
}

// ---------------------------------------------------------------------------
// Searchable + sorted dropdown (used by every spinner)
// ---------------------------------------------------------------------------

private val NaturalChunk = Regex("\\d+|\\D+")

*/
/** "District 2" < "District 10", case-insensitive natural order. *//*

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
    Column(modifier = Modifier
        .padding(5.dp)
        .anchor(fieldKey)) {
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
            Text(
                text,
                color = BoxTextColor,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
    Column(modifier = Modifier
        .padding(5.dp)
        .anchor(fieldKey)) {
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
            Text(
                selectedLabel,
                color = BoxTextColor,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 16.dp)
            ) {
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 16.dp)
            ) {
                RadioButton(selected = value == "Female", onClick = { onChanged("Female") })
                Text("Female")
            }
        }
        ErrorText(error)
    }
}

@Composable
private fun InfoRow(label: String, onInfoClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            color = LabelBlack,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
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

// ---------------------------------------------------------------------------
// Helpers ported from the original Activity
// ---------------------------------------------------------------------------

private fun createImageFile(context: Context): File {
    val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
    val storageDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
    return File.createTempFile("JPEG_${timeStamp}_", ".jpg", storageDir)
}

private fun fifteenYearsAgoMillis(): Long =
    Calendar.getInstance().apply { add(Calendar.YEAR, -18) }.timeInMillis

private class DeviceLocation(val lat: String, val lng: String, val address: String)

*/
/** Fresh fix from GPS, then network (10 s each); falls back to the newest last-known location. *//*

@Suppress("MissingPermission")
private suspend fun fetchDeviceLocation(context: Context): DeviceLocation? {
    val hasFine =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
    val hasCoarse =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
    if (!hasFine && !hasCoarse) return null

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
            val addresses = Geocoder(context, Locale.getDefault()).getFromLocation(
                loc.latitude,
                loc.longitude,
                1
            )
            if (!addresses.isNullOrEmpty()) {
                val a = addresses[0]
                val full = listOfNotNull(
                    a.thoroughfare,
                    a.subLocality,
                    a.locality,
                    a.subAdminArea,
                    a.adminArea,
                    a.postalCode,
                    a.countryName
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
private suspend fun currentLocation(
    context: Context,
    lm: LocationManager,
    provider: String
): Location? =
    suspendCancellableCoroutine { cont ->
        val signal = CancellationSignal()
        cont.invokeOnCancellation { signal.cancel() }
        LocationManagerCompat.getCurrentLocation(
            lm, provider, signal, ContextCompat.getMainExecutor(context)
        ) { loc -> if (cont.isActive) cont.resume(loc) }
    }*/


package com.pci.dewee.ui.login

import android.Manifest
import android.app.Application
import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.refral.AddRefferalSaveModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import java.io.File
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val PageBackground = Color(0xFFF5F5F5)
private val SectionHeaderPurple = Color(0xFF6A1B9A)
private val TopBarPurple =
    Color(0xFF6A1B9A) // TODO: set to your real R.color.purple_700 if different
private val LocationBg = Color(0xFFDFFFD6)
private val LocationText = Color(0xFF33691E)
private val FieldStroke = Color(0xFF6A1B9A)
private val FieldErrorStroke = Color(0xFFFF0000)
private val BoxTextColor = Color(0xFF333333)
private val LabelBlack = Color(0xFF000000)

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

@Composable
private fun ErrorText(msg: String?) {
    msg?.let {
        Text(
            it,
            color = FieldErrorStroke,
            fontSize = 12.sp,
            modifier = Modifier.padding(start = 8.dp, top = 2.dp)
        )
    }
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FormScreen(
    repository: Repository,
    rawResources: FormRawResources,
    addReferral: AddRefferalSaveModel?,
    editData: TblBeneficiary?,
    onBack: () -> Unit,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val application = context.applicationContext as Application

    val viewModel: FormViewModel = viewModel(
        factory = FormViewModel.Factory(
            application,
            repository,
            rawResources,
            addReferral,
            editData
        )
    )
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberScrollState()
    val registry = remember { FieldRegistry() }
    var pendingPhotoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    val versionName = remember {
        try {
            "v" + context.packageManager.getPackageInfo(context.packageName, 0).versionName
        } catch (e: Exception) {
            ""
        }
    }


    // API label mile to wo, warna hardcoded default. required=true par " *" lagta hai.
    fun lbl(key: String, default: String, required: Boolean = false): String {
        val api = state.labels[key] ?: return default
        return if (required) "$api *" else api
    }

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

    // ---- Location: ask permission, then fetch a fresh fix (with fallbacks) ----
    val scope = rememberCoroutineScope()
    var locationStatus by remember { mutableStateOf("") }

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
        val hasPermission =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
        if (!hasPermission) {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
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
    LaunchedEffect(state.consentAccepted) {
        if (state.consentAccepted && !state.isEditMode)
            requestLocation()
    }

// CompositionLocalProvider(...) se theek pehle:
    if (!state.consentAccepted) {
        ConsentDialog(
            investigatorName = state.investigatorName,
            initialName = state.nameOfOwner,
            initialPlace = state.village,
            onAccepted = viewModel::onConsentAccepted,
            onDecline = onBack
        )
    }

    // ---- Camera plumbing ----
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val path = pendingPhotoPath
        if (!success || path.isNullOrEmpty()) return@rememberLauncherForActivityResult

        scope.launch {
            isProcessingPhoto = true
            val photoFile = File(path)
            val capturedAt = System.currentTimeMillis()

            // Normal photo: image par Lat/Long/Date stamp nahi, EXIF me GPS bhi nahi
            val bitmap = withContext(Dispatchers.IO) {
                ImageUtils.processCapturedPhoto(path)                               // resize + <1MB
            }

            if (bitmap != null) {
                // Pictures/DeweeImages (uninstall ke baad bhi rehta hai), bina GPS ke
                PersistentImageStore.publish(
                    context,
                    photoFile,
                    photoFile.name,
                    null,
                    null,
                    capturedAt
                )
                viewModel.onPhotoCaptured(photoFile.name, bitmap)
            } else {
                snackbarHostState.showSnackbar("Failed to load image")
            }
            isProcessingPhoto = false
        }
    }

    fun launchCamera() {
        val file = createImageFile(context)
        pendingPhotoPath = file.absolutePath
        val uri: Uri =
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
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

    var motorInfoVisible by remember { mutableStateOf(false) }
    var monthlyIncomeInfoVisible by remember { mutableStateOf(false) }
    var businessHistoryInfoVisible by remember { mutableStateOf(false) }
    var operatingHoursInfoVisible by remember { mutableStateOf(false) }
    var employeesInfoVisible by remember { mutableStateOf(false) }
    var educationInfoVisible by remember { mutableStateOf(false) }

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
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Text(
                        "Enterprises Form",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        versionName,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(end = 8.dp)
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

                    XmlStyleField(
                        label = lbl("RegisterDate", "Register Date / पंजीकरण की तारीख*", true),
                        value = state.registerDate,
                        error = state.registerDateError,
                        readOnly = true,
                        fieldKey = "registerDate",
                        onClick = {
                            val cal = Calendar.getInstance()
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    viewModel.onRegisterDateChanged(
                                        "$y-${
                                            "%02d".format(
                                                m + 1
                                            )
                                        }-${"%02d".format(d)}"
                                    )
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            ).apply {
                                val now = System.currentTimeMillis()
                                datePicker.maxDate = now
                                // max 30 din peeche, ya referral date se pehle ki date nahi
                                datePicker.minDate = minOf(state.registerDateMinMillis, now)
                            }.show()
                        }
                    )

                    // ---- Language dropdown (ab enabled) ----
                    Text(
                        " Language *",
                        color = LabelBlack,
                        fontSize = 18.sp,
                        modifier = Modifier.padding(5.dp)
                    )
                    SpinnerStyleBox(
                        selectedLabel = state.language,
                        options = state.languages.mapIndexed { i, s -> i to s },
                        sortAlphabetically = false,
                        onSelected = { _, label -> viewModel.onLanguageSelected(label) }
                    )

                    // ================= Geographical Background =================
                    SectionCard(title = "Geographical Background") {
                        Text(
                            lbl("StateId", " राज्य / STATE *", true),
                            color = LabelBlack,
                            fontSize = 18.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        SpinnerStyleBox(
                            selectedLabel = state.stateName,
                            enabled = false,
                            options = state.states,
                            onSelected = { _, _ -> }
                        )

                        Text(
                            lbl("DistrictId", " जनपद / DISTRICT *", true),
                            color = LabelBlack,
                            fontSize = 18.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        SpinnerStyleBox(
                            selectedLabel = state.districts.firstOrNull { it.first == state.districtId }?.second
                                ?: "Select District",
                            options = state.districts,
                            error = state.districtError,
                            fieldKey = "district",
                            onSelected = { id, _ -> viewModel.onDistrictSelected(id) }
                        )

                        Text(
                            lbl("BlockId", "ब्लॉक / Block *", true),
                            color = LabelBlack,
                            fontSize = 18.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        RoundedClickBox(
                            text = state.blockName,
                            options = state.blocks,
                            error = state.blockError,
                            fieldKey = "block",
                            onSelected = { id, name -> viewModel.onBlockSelected(id, name) }
                        )

                        Text(
                            lbl("GPId", " ग्राम पंचायत / GP Name *", true),
                            color = LabelBlack,
                            fontSize = 18.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        RoundedClickBox(
                            text = state.gpName,
                            options = state.gps,
                            error = state.gpError,
                            fieldKey = "gp",
                            onSelected = { id, name -> viewModel.onGpSelected(id, name) }
                        )

                        XmlStyleField(
                            lbl("Village", " गांव का नाम / Village Name *", true),
                            state.village,
                            state.villageError,
                            allowedChars = LettersSpace,
                            fieldKey = "village",
                            onValueChange = viewModel::onVillageChanged
                        )
                    }

                    // ================= SHG membership =================
                    Text(
                        lbl("SHGMember", "Are You a member any  SHG?"),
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
                            XmlStyleField(
                                lbl("CLF", "CLF Name*", true),
                                state.clfName,
                                state.clfError,
                                allowedChars = LettersSpace,
                                fieldKey = "clf",
                                onValueChange = viewModel::onClfNameChanged
                            )
                            XmlStyleField(
                                lbl(
                                    "NameofSHG",
                                    "स्वयं सहायता समूह का नाम / SHG Name *",
                                    true
                                ),
                                state.shgName,
                                state.shgNameError,
                                allowedChars = LettersSpace,
                                fieldKey = "shgName",
                                onValueChange = viewModel::onShgNameChanged
                            )
                            XmlStyleField(
                                lbl(
                                    "YearOfSHG",
                                    "SHG की स्थापना वर्ष / Establishment Year of SHG *",
                                    true
                                ),
                                state.shgYear,
                                state.shgYearError,
                                keyboardType = KeyboardType.Number,
                                maxLength = 4,
                                digitsOnly = true,
                                fieldKey = "shgYear",
                                onValueChange = viewModel::onShgYearChanged
                            )
                            XmlStyleField(
                                lbl(
                                    "NameofSHGMember",
                                    "परिवार में SHG सदस्य का नाम / Name of SHG Member in family *",
                                    true
                                ),
                                state.nameOfShgMemberInFamily,
                                state.nameOfShgMemberError,
                                allowedChars = LettersSpace,
                                fieldKey = "shgMemberFamily",
                                onValueChange = viewModel::onShgMemberInFamilyChanged
                            )
                            XmlStyleField(
                                "Vo name *",
                                state.voName,
                                state.voError,
                                allowedChars = LettersSpace,
                                fieldKey = "vo",
                                onValueChange = viewModel::onVoNameChanged
                            )

                            Text(
                                lbl("SHGReceivedRFFund", "Has SHG Received RF?"),
                                modifier = Modifier.padding(top = 16.dp)
                            )
                            YesNoRadio(
                                error = null,
                                value = state.shgReceivedRfFund,
                                onChanged = viewModel::onRfFundChanged
                            )

                            Text(
                                lbl("BankLinkageDone", "Is bank linkage done?"),
                                modifier = Modifier.padding(top = 16.dp)
                            )
                            YesNoRadio(
                                error = state.bankLinkageError ?: state.errors["bankLinkage"],
                                value = state.bankLinkageDone,
                                fieldKey = "bankLinkage",
                                onChanged = viewModel::onBankLinkageChanged
                            )
                        }
                    }

                    // ================= Basic Information =================
                    SectionCard(title = "Basic Information") {
                        XmlStyleField(
                            lbl("NameofEnterprise", "उद्यम का नाम / Name of Enterprise"),
                            state.nameOfEnterprise,
                            state.nameOfEnterpriseError,
                            allowedChars = LettersSpace,
                            fieldKey = "nameOfEnterprise",
                            onValueChange = viewModel::onNameOfEnterpriseChanged
                        )

                        Text(
                            lbl(
                                "TypeofEnterpriseBusinId",
                                " उद्यम का प्रकार / Type of Enterprise *",
                                true
                            ), fontSize = 18.sp, modifier = Modifier.padding(5.dp)
                        )
                        RoundedClickBox(
                            text = state.selectedBusinessLabel.ifEmpty { "Select Type Of Enterprise *" },
                            options = state.businessTypes,
                            error = state.errors["businessType"],
                            fieldKey = "businessType",
                            onSelected = { id, label ->
                                viewModel.onBusinessTypeSelected(
                                    id,
                                    label
                                )
                            }
                        )
                        if (state.typeOfEnterpriseOtherVisible) {
                            XmlStyleField(
                                lbl(
                                    "EnterpriseBusinId_other",
                                    "Type of Enterprise (Other) *",
                                    true
                                ),
                                state.typeOfEnterpriseOther,
                                state.typeOfEnterpriseOtherError,
                                allowedChars = LettersSpace,
                                fieldKey = "typeOfEnterpriseOther",
                                onValueChange = viewModel::onTypeOfEnterpriseOtherChanged
                            )
                        }

                        Text(
                            lbl("EnterpriseCategory", "Type of Enterprise Category *", true),
                            fontSize = 18.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        // Category Type of Enterprise se auto-set hoti hai; lock hone par user badal nahi sakta
                        RoundedClickBox(
                            text = state.selectedEnterpriseCategoryLabel.ifEmpty { "Select Type of Enterprise Category *" },
                            options = state.enterpriseCategories,
                            enabled = !state.enterpriseCategoryLocked,
                            error = state.errors["enterpriseCategory"],
                            fieldKey = "enterpriseCategory",
                            onSelected = { id, label ->
                                viewModel.onEnterpriseCategorySelected(
                                    id,
                                    label
                                )
                            }
                        )
                        if (state.enterpriseCategoryOtherVisible) {
                            XmlStyleField(
                                lbl(
                                    "EnterpriseCategoryOther",
                                    "Type of Enterprise Category (Other) *",
                                    true
                                ),
                                state.enterpriseCategoryOther,
                                state.enterpriseCategoryOtherError,
                                allowedChars = LettersSpace,
                                fieldKey = "enterpriseCategoryOther",
                                onValueChange = viewModel::onEnterpriseCategoryOtherChanged
                            )
                        }

                        XmlStyleField(
                            lbl(
                                "NameofEnterpriseOwner",
                                "मालिक का नाम / Name of Owner *",
                                true
                            ),
                            state.nameOfOwner,
                            state.nameOfOwnerError,
                            allowedChars = LettersSpace,
                            fieldKey = "nameOfOwner",
                            onValueChange = viewModel::onNameOfOwnerChanged
                        )

                        Text(
                            lbl("EnterpriseOwner_Gender", "Gender"),
                            color = LabelBlack,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        GenderRadio(
                            state.gender,
                            state.errors["gender"],
                            "gender",
                            viewModel::onGenderChanged
                        )

                        XmlStyleField(
                            lbl("DOB", "मालिक की जन्म तिथि / DOB *", true),
                            state.dob,
                            state.dobError,
                            readOnly = true,
                            fieldKey = "dob",
                            onClick = {
                                val cal = Calendar.getInstance()
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        viewModel.onDobChanged(
                                            "$y-${"%02d".format(m + 1)}-${
                                                "%02d".format(
                                                    d
                                                )
                                            }"
                                        )
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).apply { datePicker.maxDate = fifteenYearsAgoMillis() }.show()
                            }
                        )

                        XmlStyleField(
                            lbl(
                                "NameofGuardian",
                                "अभिभावक का नाम / Name of Guardian *",
                                true
                            ),
                            state.nameOfGuardian,
                            state.nameOfGuardianError,
                            allowedChars = LettersSpace,
                            fieldKey = "nameOfGuardian",
                            onValueChange = viewModel::onNameOfGuardianChanged
                        )

                        Text(
                            lbl("Guardian_Gender", "Gender"),
                            color = LabelBlack,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        GenderRadio(
                            state.guardianGender,
                            state.errors["guardianGender"],
                            "guardianGender",
                            viewModel::onGuardianGenderChanged
                        )

                        XmlStyleField(
                            lbl(
                                "PrimaryMobileNo",
                                "मुख्य मोबाइल नंबर / Primary Mobile Number *",
                                true
                            ),
                            state.primaryMobileNo,
                            state.primaryMobileError,
                            keyboardType = KeyboardType.Phone,
                            maxLength = 10,
                            digitsOnly = true,
                            fieldKey = "primaryMobile",
                            onValueChange = viewModel::onPrimaryMobileChanged
                        )
                        XmlStyleField(
                            lbl(
                                "AlternateMobileNo",
                                "वैकल्पिक मोबाइल नंबर / Alternate Mobile Number"
                            ),
                            state.alternateMobileNo,
                            null,
                            keyboardType = KeyboardType.Phone,
                            maxLength = 10,
                            digitsOnly = true,
                            onValueChange = viewModel::onAlternateMobileChanged
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(5.dp)
                        ) {
                            Checkbox(
                                checked = state.whatsAppSameAsPrimary,
                                onCheckedChange = viewModel::onWhatsAppSameAsPrimaryChanged
                            )
                            Text("Is Primary Mobile Number same as whatsApp mobile number?")
                        }
                        XmlStyleField(
                            lbl(
                                "WhatsAppMobileNo",
                                "व्हाट्सएप मोबाइल नंबर / WhatsApp Mobile Number"
                            ),
                            state.whatsAppMobileNo,
                            null,
                            keyboardType = KeyboardType.Phone,
                            maxLength = 10,
                            digitsOnly = true,
                            enabled = !state.whatsAppSameAsPrimary,
                            onValueChange = viewModel::onWhatsAppMobileChanged
                        )

                        // Address: manual entry, letters + numerals + special characters sab allowed
                        XmlStyleField(
                            lbl("SiteAddress1st", "पता / Address *", true),
                            state.address,
                            state.addressError,
                            singleLine = false,
                            minLines = 2,
                            maxLength = 200,
                            fieldKey = "address",
                            onValueChange = viewModel::onAddressChanged
                        )

                        XmlStyleField(
                            lbl("Pincode", "पिन कोड / PIN Code *", true),
                            state.pincode,
                            state.pincodeError,
                            keyboardType = KeyboardType.Number,
                            maxLength = 6,
                            digitsOnly = true,
                            fieldKey = "pincode",
                            onValueChange = viewModel::onPincodeChanged
                        )

                        Text(
                            lbl(
                                "CategoryBusinessInstallationId",
                                "व्यवसाय स्थापना की श्रेणी / Category of Business Installation *",
                                true
                            ), fontSize = 18.sp, modifier = Modifier.padding(5.dp)
                        )
                        SpinnerStyleBox(
                            selectedLabel = state.typeOfBusinessInstallLabel,
                            options = state.businessInstallations,
                            error = state.errors["businessInstall"],
                            fieldKey = "businessInstall",
                            onSelected = { id, label ->
                                viewModel.onBusinessInstallSelected(
                                    id,
                                    label
                                )
                            }
                        )

                        Text(
                            lbl("SpaceAvailableId", "उपलब्ध स्थान / Space Available *", true),
                            fontSize = 18.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        SpinnerStyleBox(
                            selectedLabel = state.spaceAvailableLabel,
                            options = state.spaceAvailableOptions,
                            error = state.errors["spaceAvailable"],
                            fieldKey = "spaceAvailable",
                            onSelected = { id, label ->
                                viewModel.onSpaceAvailableSelected(
                                    id,
                                    label
                                )
                            }
                        )

                        // "No space available" chunne par Area field chhup jata hai
                        if (!state.spaceAvailableLabel.contains("no space", ignoreCase = true)) {
                            XmlStyleField(
                                lbl(
                                    "SpaceAvailable_Area",
                                    "उपलब्ध स्थान क्षेत्र (वर्ग फुट) / Space Available Area (sq.ft) *",
                                    true
                                ),
                                state.spaceAvailableArea,
                                state.spaceAvailableAreaError,
                                keyboardType = KeyboardType.Decimal,
                                decimalOnly = true,
                                maxLength = 10,
                                fieldKey = "spaceAvailableArea",
                                onValueChange = viewModel::onSpaceAvailableAreaChanged
                            )
                        }

                        Text(
                            lbl(
                                "NatureofSpaceId",
                                "उपलब्ध स्थान की प्रकृति / Nature of Space *",
                                true
                            ),
                            color = LabelBlack,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        SpinnerStyleBox(
                            selectedLabel = state.natureOfSpaceLabel,
                            options = state.natureOfSpaceOptions,
                            error = state.errors["natureOfSpace"],
                            fieldKey = "natureOfSpace",
                            onSelected = { id, label ->
                                viewModel.onNatureOfSpaceSelected(
                                    id,
                                    label
                                )
                            }
                        )
                        if (state.natureOfSpaceOtherVisible) {
                            XmlStyleField(
                                lbl(
                                    "NatureofSpace_other",
                                    " Nature of Space (Other) *",
                                    true
                                ),
                                state.natureOfSpaceOther,
                                state.natureOfSpaceOtherError,
                                allowedChars = LettersSpace,
                                fieldKey = "natureOfSpaceOther",
                                onValueChange = viewModel::onNatureOfSpaceOtherChanged
                            )
                        }

                        Text(
                            lbl(
                                "YNGridconnection",
                                "क्या आपके पास पावर ग्रिड कनेक्शन है? / Do you have a grid connection? *",
                                true
                            ),
                            color = LabelBlack,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        YesNoRadio(
                            state.errors["gridConnection"],
                            state.gridConnection,
                            "gridConnection",
                            viewModel::onGridConnectionChanged
                        )

                        Text(
                            lbl(
                                "YNDieselGenerator",
                                "क्या आप डीजल जनरेटर का उपयोग करते हैं? / Do you use DG (diesel generator) set? *",
                                true
                            ),
                            color = LabelBlack,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        YesNoRadio(
                            state.errors["dieselGenerator"],
                            state.dieselGenerator,
                            "dieselGenerator",
                            viewModel::onDieselGeneratorChanged
                        )

                        if (state.dieselGenerator == "Yes") {
                            XmlStyleField(
                                lbl(
                                    "DGYesAverageDailyHours",
                                    "डीजी सेट कितने घंटे चलता है? (औसत) / Average daily hours of operation *",
                                    true
                                ),
                                state.dgHours,
                                state.dgHoursError,
                                keyboardType = KeyboardType.Number,
                                digitsOnly = true,
                                maxLength = 2,
                                fieldKey = "dgHours",
                                onValueChange = viewModel::onDgHoursChanged
                            )
                            XmlStyleField(
                                lbl(
                                    "DGCapacity",
                                    "डीजी सेट क्षमता (hp) / Capacity of DG set *",
                                    true
                                ),
                                state.dgCapacity,
                                state.dgCapacityError,
                                keyboardType = KeyboardType.Decimal,
                                maxLength = 3,
                                decimalOnly = true,
                                fieldKey = "dgCapacity",
                                onValueChange = viewModel::onDgCapacityChanged
                            )
                            XmlStyleField(
                                lbl(
                                    "DGAverageExpense",
                                    "एक साल में औसत डीजल ख़र्च (रूपए में) / Average diesel expense in a year. *",
                                    true
                                ),
                                state.dgAvgExpense,
                                state.dgAvgExpenseError,
                                keyboardType = KeyboardType.Decimal,
                                decimalOnly = true,
                                fieldKey = "dgAvgExpense",
                                maxLength = 5,
                                onValueChange = viewModel::onDgAvgExpenseChanged
                            )
                        }

                        Text(
                            lbl(
                                "YNMotorAppliances",
                                "क्या आप किसी मोटर उपकरण का उपयोग करते हैं? / Do you use any motor appliances? *",
                                true
                            ),
                            color = LabelBlack,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        YesNoRadio(
                            state.errors["motorAppliances"],
                            state.motorAppliances,
                            "motorAppliances",
                            viewModel::onMotorAppliancesChanged
                        )

                        if (state.motorAppliances == "Yes") {
                            XmlStyleField(
                                lbl(
                                    "IfYesTypeofMotor",
                                    "मोटर का प्रकार / Type of Motor( motor name- note  up to 2 digits) *",
                                    true
                                ),
                                state.typeOfMotor,
                                state.typeOfMotorError,
                                allowedChars = MotorChars,
                                fieldKey = "typeOfMotor",
                                onValueChange = viewModel::onTypeOfMotorChanged,
                                trailingIcon = {
                                    IconButton(onClick = { motorInfoVisible = true }) {
                                        Icon(
                                            Icons.Default.Info,
                                            contentDescription = null,
                                            tint = SectionHeaderPurple
                                        )
                                    }
                                }
                            )
                            if (motorInfoVisible) {
                                InfoDialog(
                                    title = null,
                                    message = "Type of Motor( motor name- note  up to 2 digits) in HP",
                                    onDismiss = { motorInfoVisible = false }
                                )
                            }
                        }

                        Text(
                            lbl(
                                "YNGovtSchemessubsidy",
                                "क्या आप सौर ऊर्जा से संबंधित किसी सरकारी योजना/सब्सिडी के बारे में जानते हैं? / Are you aware of any govt. schemes / subsidy related to solar energy? *",
                                true
                            ),
                            color = LabelBlack, fontSize = 16.sp, modifier = Modifier.padding(5.dp)
                        )
                        YesNoRadio(
                            state.errors["solarScheme"],
                            state.solarScheme,
                            "solarScheme",
                            viewModel::onSolarSchemeChanged
                        )
                        if (state.solarScheme == "Yes") {
                            XmlStyleField(
                                lbl("YesNameofscheme", "Enter Scheme Name"),
                                state.schemeName,
                                state.schemeNameError,
                                fieldKey = "schemeName",
                                onValueChange = viewModel::onSchemeNameChanged
                            )
                        }

                        Text(
                            lbl(
                                "SolarInstallationId",
                                "क्या आप सौर ऊर्जा की स्थापना चाहते हैं? / Do you want a solar installation? *",
                                true
                            ),
                            color = LabelBlack,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        SpinnerStyleBox(
                            selectedLabel = state.solarInstallationLabel,
                            options = state.solarInstallationOptions,
                            error = state.errors["solarInstallation"],
                            fieldKey = "solarInstallation",
                            onSelected = { id, label ->
                                viewModel.onSolarInstallationSelected(
                                    id,
                                    label
                                )
                            }
                        )

                        Text(
                            lbl(
                                "YNFinancialSupport",
                                "क्या आपको वित्तीय सहायता की आवश्यकता है? / Do you need financial support? *",
                                true
                            ),
                            color = LabelBlack,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        YesNoRadio(
                            state.errors["financialSupport"],
                            state.financialSupport,
                            "financialSupport",
                            viewModel::onFinancialSupportChanged
                        )

                        Text(
                            lbl("YesNoEnterprisePwD", "क्या उद्यम के मालिक या कोई कर्मचारी दिव्यांग हैं?/Is the owner/ any employee at the enterprise a PwD? *", true),
                            color = LabelBlack, fontSize = 16.sp, modifier = Modifier.padding(5.dp)
                        )
                        Column(modifier = Modifier.anchor("pwd")) {
                            Row {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(
                                        selected = state.enterprisePwD == "Yes",
                                        onClick = { viewModel.onEnterprisePwDChanged("Yes") })
                                    Text("हाँ")
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 16.dp)
                                ) {
                                    RadioButton(
                                        selected = state.enterprisePwD == "No",
                                        onClick = { viewModel.onEnterprisePwDChanged("No") })
                                    Text("नहीं")
                                }
                            }
                            ErrorText(state.errors["pwd"])
                        }

                        InfoRow("मासिक कुल बिक्री(Monthly Business Revenue )") {
                            monthlyIncomeInfoVisible = true
                        }
                        if (monthlyIncomeInfoVisible) {
                            InfoDialog(
                                title = "मासिक कुल बिक्री / Monthly Business Revenue ",
                                message = "• अगर आपको सही रूपए का पक्का पता नहीं है, तो कृपया एक अनुमान बताएं।\n[फील्ड स्टाफ: सबसे हाल ही में पूरे हुए महीने के बारे में पूछें]\n(जैसे, अगर नवंबर में इंटरव्यू ले रहे हैं, तो अक्टूबर के बारे में पूछें)\n\n• अगर उत्तरदाता को उस महीने का याद नहीं है, तो पूछें:\n\"एक आम महीने में, अनुमानित कितनी बिक्री होती है?\"\n\n-----------------------------\n\n• If you are unsure of the exact amount, please provide your best estimate.\n[Field Staff: Ask for the most recently completed month]\n(e.g., if interviewing in November, ask about October)\n\n• If the respondent cannot recall the specific month, ask:\n\"In a typical month, what is the approximate sale?\"",
                                onDismiss = { monthlyIncomeInfoVisible = false }
                            )
                        }
                        XmlStyleField(
                            lbl("MonthlyBusinessRevenue", "पिछले पूरे महीने में (1-30 या 31 तक), इस बिज़नेस से कुल अनुमानित बिक्री कितनी थी?", true),
                            state.monthlyIncome,
                            state.monthlyIncomeError,
                            keyboardType = KeyboardType.Decimal,
                            decimalOnly = true,
                            maxLength = 6,
                            fieldKey = "monthlyIncome",
                            onValueChange = viewModel::onMonthlyIncomeChanged
                        )

                        InfoRow("बिज़नेस ऑपरेटिंग हिस्ट्री(Business Operating History)") {
                            businessHistoryInfoVisible = true
                        }
                        if (businessHistoryInfoVisible) {
                            InfoDialog(
                                title = "बिज़नेस ऑपरेटिंग हिस्ट्री / Business Operating History",
                                message = "a)आपने यह बिज़नेस किस साल में शुरू किया था?\nजवाब: साल (YYYY फॉर्मेट) _______\n\nb) पिछले कितने वर्षों (कुल) से आप अपना बिज़नेस चला रहे हैं ?\nजवाब: केवल कुल साल _______\n(वर्तमान साल और इस साल के महीनों को शामिल न करें)\n\na) In which year did you start operating this business?\nResponse: Year (YYYY format) _______\n\nb) How many complete years has this business been operating?\nResponse: ______ years\n(Consider only complete years, not the present year or months)",
                                onDismiss = { businessHistoryInfoVisible = false }
                            )
                        }
                        Text(
                            lbl("BusinessOperatingHistoryYear",  "आपने यह बिज़नेस किस साल में शुरू किया था? *", true),

                            color = LabelBlack,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        SpinnerStyleBox(
                            selectedLabel = state.businessStartYear,
                            options = state.yearOptions.mapIndexed { i, y -> i to y },
                            error = state.errors["businessStartYear"],
                            fieldKey = "businessStartYear",
                            sortAlphabetically = false, // keep ViewModel's year order
                            onSelected = { _, label -> viewModel.onBusinessStartYearSelected(label) }
                        )
                        XmlStyleField(
                            lbl("BusinessOperatingHistoryTotalYear", "पिछले कितने वर्षों (कुल) से आप अपना बिज़नेस चला रहे हैं ? *", true),

                            state.totalBusinessYears,
                            state.totalBusinessYearsError,
                            keyboardType = KeyboardType.Number,
                            digitsOnly = true,
                            maxLength = 3,
                            fieldKey = "totalBusinessYears",
                            onValueChange = viewModel::onTotalBusinessYearsChanged
                        )

                        // Heading badli: "Operating Hours on a normal day of operation"
                        InfoRow("Operating Hours on a normal day of operation") {
                            operatingHoursInfoVisible = true
                        }
                        if (operatingHoursInfoVisible) {
                            InfoDialog(
                                title = "Operating Hours on a normal day of operation",
                                message = "a) पिछले 7 दिनों में आपका यह बिज़नेस कितने दिन खुला या संचालित रहा है?\nजवाब: दिन (0–7) _______\n\nb) जिन दिनों यह बिज़नेस चालू या संचालित रहता है, उन दिनों यह आम तौर पर रोज़ कितने घंटे खुला रहता है? \nजवाब: घंटे प्रति दिन _______\n\n[ फील्ड स्टाफ़: अगर घंटे हर दिन अलग-अलग होते हैं, तो चालू दिनों का औसत पूछें ]\n[ घंटे दशमलव में भी स्वीकार करें (जैसे 8.5, 2.5, 4.5 घंटे) ]\n\na) During the last 7 days, for how many days was this business operational?\nResponse: Days (0–7) _______\n\nb) On the days when this business operates, how many hours per day is it typically open?\nResponse: Hours per day _______\n\n[ Field Staff: If hours vary by day, ask for average across operating days ]\n[ Accept fractional hours (e.g., 8.5, 2.5, 4.5 hours) ]",
                                onDismiss = { operatingHoursInfoVisible = false }
                            )
                        }
                        XmlStyleField(
                            lbl("DailyOperatingDays","पिछले 7 दिनों में आपका यह बिज़नेस कितने दिन खुला या संचालित रहा है?(दिन (0-7) ) *",true),
                            state.businessDays,
                            state.businessDaysError,
                            keyboardType = KeyboardType.Number,
                            digitsOnly = true,
                            maxLength = 1,
                            fieldKey = "businessDays",
                            onValueChange = viewModel::onBusinessDaysChanged
                        )
                        XmlStyleField(
                            lbl("DailyOperatingHours","जिन दिनों यह बिज़नेस चालू या संचालित रहता है, उन दिनों यह आम तौर पर रोज़ कितने घंटे खुला रहता है? (अधिकतम 15) *",true),
                            state.businessHours,
                            state.businessHoursError,
                            keyboardType = KeyboardType.Decimal,
                            decimalOnly = true,
                            maxLength = 4,
                            fieldKey = "businessHours",
                            onValueChange = viewModel::onBusinessHoursChanged
                        )

                        InfoRow("कर्मचारियों की संख्या(Number of Employees)") {
                            employeesInfoVisible = true
                        }
                        if (employeesInfoVisible) {
                            InfoDialog(
                                title = "कर्मचारियों की संख्या / Number of Employees",
                                message = "a) अभी इस बिज़नेस में आपको मिला कर और कितने लोग काम करते हैं?\nजवाब: कुल नियमित कर्मचारी _______\n\nb) इन कर्मचारियों में से कितने लोगों को सैलरी मिलती है (आपको छोड़कर)?  \nजवाब: सैलरी पाने वाले कुल कर्मचारी _______\n\nc) सैलरी पाने वाले कर्मचारियों में से कितनी महिलाएं हैं?\nजवाब: कुल महिला कर्मचारी _______\n\n(कभी-कभी काम करने वालों को अपने जवाब में शामिल न करें)\n\na) How many people are currently working in this business, including yourself?\nResponse: Total regular employees _______\n\nb) Of these workers, how many are paid employees (excluding yourself)?\nResponse: Total paid employees _______\n\nc) Of the paid employees, how many are women?\nResponse: Total women employees _______",
                                onDismiss = { employeesInfoVisible = false }
                            )
                        }
                        XmlStyleField(
                            lbl("NoofEmployeesRegular","अभी इस बिज़नेस में आपको मिला कर और कितने लोग काम करते हैं?*",true),
                            state.totalPeople,
                            state.totalPeopleError,
                            keyboardType = KeyboardType.Number,
                            digitsOnly = true,
                            maxLength = 2,
                            fieldKey = "totalPeople",
                            onValueChange = viewModel::onTotalPeopleChanged
                        )
                        XmlStyleField(
                            lbl("NoofPaidEmployees","इन कर्मचारियों में से कितने लोगों को सैलरी मिलती है (आपको छोड़कर)?  *",true),
                            state.paidEmployees,
                            state.paidEmployeesError,
                            keyboardType = KeyboardType.Number,
                            digitsOnly = true,
                            maxLength = 2,
                            fieldKey = "paidEmployees",
                            onValueChange = viewModel::onPaidEmployeesChanged
                        )
                        XmlStyleField(
                            lbl("NoofWomenEmployees","सैलरी पाने वाले कर्मचारियों में से कितनी महिलाएं हैं *",true),
                            state.femaleEmployees,
                            state.femaleEmployeesError,
                            keyboardType = KeyboardType.Number,
                            digitsOnly = true,
                            maxLength = 2,
                            fieldKey = "femaleEmployees",
                            onValueChange = viewModel::onFemaleEmployeesChanged
                        )

                        InfoRow("शैक्षिक योग्यता") { educationInfoVisible = true }
                        if (educationInfoVisible) {
                            InfoDialog(
                                title = "शैक्षिक योग्यता/Educational Attainment",
                                message = "“पूरी की” का मतलब है कि आपने वह स्तर पूरा कर लिया है और आपको सर्टिफिकेट मिला है या आप अगले स्तर पर चले गए हैं।\n\nWhat is the highest level of education you have completed?\nBy \"completed,\" we mean you finished that level and received a certificate or moved to the next level.",
                                onDismiss = { educationInfoVisible = false }
                            )
                        }
                        Text(
                            lbl("EducationalAttainmentId",
                                "आपने किस स्तर तक की पढ़ाई पूरी की है?*",true),
                            color = LabelBlack,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(5.dp)
                        )
                        SpinnerStyleBox(
                            selectedLabel = state.educationLabel,
                            options = state.educationOptions.map { (it.first ?: -1) to it.second },
                            error = state.errors["education"],
                            fieldKey = "education",
                            sortAlphabetically = false, // keep logical order (Primary -> Graduate)
                            onSelected = { id, label ->
                                viewModel.onEducationSelected(
                                    id.takeIf { it != -1 },
                                    label
                                )
                            }
                        )
                        if (state.otherEducationVisible) {
                            XmlStyleField(
                                lbl("OtherEducationalAttainment",
                                    "अन्य औपचारिक शिक्षा (पूरा लिखें)",true),
                                state.otherEducation,
                                state.otherEducationError,
                                allowedChars = LettersSpace,
                                fieldKey = "otherEducation",
                                onValueChange = viewModel::onOtherEducationChanged
                            )
                        }

                        // Naya heading: Load Assessment
                        Text(
                            "Load Assessment",
                            color = LabelBlack,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 5.dp, top = 10.dp, end = 5.dp, bottom = 2.dp)
                        )
                        XmlStyleField(
                            "Technical load assessment (kW)",
                            state.loadAssessmentKw,
                            state.loadAssessmentError,
                            keyboardType = KeyboardType.Decimal,
                            decimalOnly = true,
                            maxIntDigits = 2,
                            maxFractionDigits = 2,
                            fieldKey = "loadAssessment",
                            onValueChange = viewModel::onLoadAssessmentChanged
                        )
                        XmlStyleField(
                            "Enter Remarks",
                            state.remarks,
                            null,
                            singleLine = false,
                            maxLength = 250,
                            minLines = 3,
                            onValueChange = viewModel::onRemarksChanged
                        )

                        // ---- Photo capture card (ab form ke bilkul end me) ----
                        Column(modifier = Modifier.anchor("photo")) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .padding(top = 10.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Take Snapshort of enterprise",
                                    modifier = Modifier
                                        .weight(0.5f)
                                        .padding(8.dp),
                                    textAlign = TextAlign.Center,
                                    fontWeight = FontWeight.Bold
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(0.5f)
                                        .fillMaxHeight(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(150.dp)
                                            .clickable(
                                                indication = null,
                                                interactionSource = remember { MutableInteractionSource() }
                                            ) { requestCameraCapture() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isProcessingPhoto) {
                                            CircularProgressIndicator()
                                        } else if (state.photoBitmap != null) {
                                            Image(
                                                bitmap = state.photoBitmap!!.asImageBitmap(),
                                                contentDescription = "Enterprise photo",
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                Icons.Default.CameraAlt,
                                                contentDescription = null,
                                                modifier = Modifier.size(70.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            ErrorText(state.photoError ?: state.errors["photo"])
                        }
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
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SectionHeaderPurple,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(5.dp)
                        ) {
                            if (state.isSaving) CircularProgressIndicator(
                                modifier = Modifier.size(
                                    18.dp
                                ), strokeWidth = 2.dp, color = Color.White
                            )
                            else Text("Save As Draft")
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Reusable components
// ---------------------------------------------------------------------------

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
                if (interaction is PressInteraction.Release) {
                    onClick()
                }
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

/** Decimal with limited digits: maxInt digits before '.', maxFrac digits after. */
private fun filterDecimalLimited(s: String, maxInt: Int, maxFrac: Int): String {
    val sb = StringBuilder()
    var dot = false
    var intCount = 0
    var fracCount = 0
    for (c in s) {
        if (c in '0'..'9') {
            if (!dot) {
                if (intCount < maxInt) {
                    sb.append(c); intCount++
                }
            } else {
                if (fracCount < maxFrac) {
                    sb.append(c); fracCount++
                }
            }
        } else if (c == '.' && !dot) {
            sb.append(c)
            dot = true
        }
    }
    return sb.toString()
}

// ---- Input filters matching the old XML (android:digits / inputType / maxLength) ----
private val LettersSpace: (Char) -> Boolean = { it in 'a'..'z' || it in 'A'..'Z' || it == ' ' }
private val MotorChars: (Char) -> Boolean =
    { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' || it == ',' || it == '-' || it == '.' || it == ' ' }

/** Digits with at most one '.', like android:inputType="numberDecimal". */
private fun filterDecimal(s: String): String {
    val sb = StringBuilder()
    var dot = false
    for (c in s) {
        if (c in '0'..'9') sb.append(c)
        else if (c == '.' && !dot) {
            sb.append(c); dot = true
        }
    }
    return sb.toString()
}

// ---------------------------------------------------------------------------
// Searchable + sorted dropdown (used by every spinner)
// ---------------------------------------------------------------------------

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
    Column(modifier = Modifier
        .padding(5.dp)
        .anchor(fieldKey)) {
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
            Text(
                text,
                color = BoxTextColor,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
    Column(modifier = Modifier
        .padding(5.dp)
        .anchor(fieldKey)) {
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
            Text(
                selectedLabel,
                color = BoxTextColor,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 16.dp)
            ) {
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 16.dp)
            ) {
                RadioButton(selected = value == "Female", onClick = { onChanged("Female") })
                Text("Female")
            }
        }
        ErrorText(error)
    }
}

@Composable
private fun InfoRow(label: String, onInfoClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            color = LabelBlack,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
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

// ---------------------------------------------------------------------------
// Helpers ported from the original Activity
// ---------------------------------------------------------------------------

private fun createImageFile(context: Context): File {
    val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
    val storageDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
    return File.createTempFile("JPEG_${timeStamp}_", ".jpg", storageDir)
}

private fun fifteenYearsAgoMillis(): Long =
    Calendar.getInstance().apply { add(Calendar.YEAR, -18) }.timeInMillis

private class DeviceLocation(val lat: String, val lng: String, val address: String)

/** Fresh fix from GPS, then network (10 s each); falls back to the newest last-known location. */
@Suppress("MissingPermission")
private suspend fun fetchDeviceLocation(context: Context): DeviceLocation? {
    val hasFine =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
    val hasCoarse =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
    if (!hasFine && !hasCoarse) return null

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
            val addresses = Geocoder(context, Locale.getDefault()).getFromLocation(
                loc.latitude,
                loc.longitude,
                1
            )
            if (!addresses.isNullOrEmpty()) {
                val a = addresses[0]
                val full = listOfNotNull(
                    a.thoroughfare,
                    a.subLocality,
                    a.locality,
                    a.subAdminArea,
                    a.adminArea,
                    a.postalCode,
                    a.countryName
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
private suspend fun currentLocation(
    context: Context,
    lm: LocationManager,
    provider: String
): Location? =
    suspendCancellableCoroutine { cont ->
        val signal = CancellationSignal()
        cont.invokeOnCancellation { signal.cancel() }
        LocationManagerCompat.getCurrentLocation(
            lm, provider, signal, ContextCompat.getMainExecutor(context)
        ) { loc -> if (cont.isActive) cont.resume(loc) }
    }