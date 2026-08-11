package com.pci.dewee_bihar.ui.login

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.content.pm.PackageManager
import android.location.Geocoder
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.pci.dewee_bihar.ui.data.db.AppDatabase
import com.pci.dewee_bihar.ui.data.db.CustomerProfileEntity
import com.pci.dewee_bihar.ui.data.network.MyApi
import com.pci.dewee_bihar.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee_bihar.ui.data.repositry.Repository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume

data class RelationshipType(
    val TypeOfRelativeId_pk: Int,
    val TypeOfRelative: String
)

val relationshipOptions = listOf(
    RelationshipType(1, "Father"),
    RelationshipType(2, "Mother"),
    RelationshipType(3, "Brother"),
    RelationshipType(4, "Sister"),
    RelationshipType(5, "Son"),
    RelationshipType(6, "Daughter"),
    RelationshipType(7, "Husband"),
    RelationshipType(8, "Wife"),
    RelationshipType(9, "GrandFather"),
    RelationshipType(10, "GrandMother"),
    RelationshipType(11, "GrandChild"),
    RelationshipType(12, "Uncle"),
    RelationshipType(13, "Aunt"),
    RelationshipType(14, "Cousin"),
    RelationshipType(18, "Friend"),
    RelationshipType(20, "Mother-in-law"),
    RelationshipType(21, "Father-in-law"),
    RelationshipType(22, "Sister-in-law"),
    RelationshipType(23, "Brother-in-law"),
    RelationshipType(24, "Son-in-law"),
    RelationshipType(25, "Daughter-in-law"),
    RelationshipType(27, "Self"),
    RelationshipType(26, "Other")
)

/** Today's calendar date, expressed as UTC-midnight millis (matches Material3 DatePicker's convention). */
private fun todayAsUtcMillis(): Long {
    val local = Calendar.getInstance()
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    utc.set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
    utc.set(Calendar.MILLISECOND, 0)
    return utc.timeInMillis
}

/** Requests a single current GPS fix. Caller must already hold ACCESS_FINE_LOCATION/ACCESS_COARSE_LOCATION. */
@SuppressLint("MissingPermission")
private suspend fun fetchCurrentLocation(context: android.content.Context): android.location.Location? {
    val client = LocationServices.getFusedLocationProviderClient(context)
    return suspendCancellableCoroutine { cont ->
        client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, CancellationTokenSource().token)
            .addOnSuccessListener { location -> if (cont.isActive) cont.resume(location) }
            .addOnFailureListener { if (cont.isActive) cont.resume(null) }
    }
}

/** Reverse-geocodes lat/lng into a human-readable address string. Returns "" on failure. */
@Suppress("DEPRECATION")
private suspend fun reverseGeocodeAddress(context: android.content.Context, lat: Double, lng: Double): String =
    withContext(Dispatchers.IO) {
        runCatching {
            val geocoder = Geocoder(context, Locale.getDefault())
            geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()?.getAddressLine(0).orEmpty()
        }.getOrDefault("")
    }

// ---------------------------------------------------------------------------
// Verhoeff algorithm — used by UIDAI to generate the last check-digit of
// every Aadhaar number. Lets us validate a 12-digit Aadhaar locally, without
// hitting any server.
// ---------------------------------------------------------------------------
private object VerhoeffValidator {
    private val d = arrayOf(
        intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9),
        intArrayOf(1, 2, 3, 4, 0, 6, 7, 8, 9, 5),
        intArrayOf(2, 3, 4, 0, 1, 7, 8, 9, 5, 6),
        intArrayOf(3, 4, 0, 1, 2, 8, 9, 5, 6, 7),
        intArrayOf(4, 0, 1, 2, 3, 9, 5, 6, 7, 8),
        intArrayOf(5, 9, 8, 7, 6, 0, 4, 3, 2, 1),
        intArrayOf(6, 5, 9, 8, 7, 1, 0, 4, 3, 2),
        intArrayOf(7, 6, 5, 9, 8, 2, 1, 0, 4, 3),
        intArrayOf(8, 7, 6, 5, 9, 3, 2, 1, 0, 4),
        intArrayOf(9, 8, 7, 6, 5, 4, 3, 2, 1, 0)
    )

    private val p = arrayOf(
        intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9),
        intArrayOf(1, 5, 7, 6, 2, 8, 3, 0, 9, 4),
        intArrayOf(5, 8, 0, 3, 7, 9, 6, 1, 4, 2),
        intArrayOf(8, 9, 1, 6, 0, 4, 3, 5, 2, 7),
        intArrayOf(9, 4, 5, 3, 1, 2, 6, 8, 7, 0),
        intArrayOf(4, 2, 8, 6, 5, 7, 3, 9, 0, 1),
        intArrayOf(2, 7, 9, 3, 8, 0, 6, 4, 1, 5),
        intArrayOf(7, 0, 4, 6, 9, 1, 3, 2, 5, 8)
    )

    /** true only if [number] is exactly 12 digits AND passes the Verhoeff checksum. */
    fun isValid(number: String): Boolean {
        if (number.length != 12 || !number.all { it.isDigit() }) return false
        var c = 0
        number.reversed().forEachIndexed { i, ch ->
            val digit = ch - '0'
            c = d[c][p[i % 8][digit]]
        }
        return c == 0
    }
}

// PAN has no public checksum algorithm like Verhoeff — only the structural
// format (5 letters, 4 digits, 1 letter) can be validated client-side.
private fun isValidPanFormat(pan: String): Boolean =
    Regex("^[A-Z]{5}[0-9]{4}[A-Z]$").matches(pan)

// Shows dots instead of the actual characters while typing — used for
// Aadhaar / Confirm Aadhaar / PAN fields so the value never appears on
// screen once entered.
private val MaskTransformation = VisualTransformation { text ->
    TransformedText(
        AnnotatedString("•".repeat(text.text.length)),
        OffsetMapping.Identity
    )
}

// ---------------------------------------------------------------------------
// Palette (matches the reference design)
// ---------------------------------------------------------------------------

private val ScreenBg = Color(0xFFF3F4F7)
private val LabelBlue = Color(0xFF1976D2)
private val FieldBg = Color(0xFFEDEFF3)
private val FieldHint = Color(0xFF9AA0A6)
private val FieldText = Color(0xFF2D3033)
private val RequiredRed = Color(0xFFE53935)
private val SaveGreen = Color(0xFF3E9142)
private val CancelOrange = Color(0xFFEF6C00)

// ---------------------------------------------------------------------------
// Screen
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JeevikaStaffFormScreen(
    viewModel: JeevikaStaffFormViewModel = run {
        val context = LocalContext.current.applicationContext
        val application = context as Application
        // TODO: adjust these to your actual singleton names/signatures if different
        val repository = remember {
            Repository(
                api = MyApi(NetworkConnectionInterceptor(context)),
                db = AppDatabase(context)
            )
        }
        viewModel(factory = JeevikaStaffFormViewModel.Factory(application, repository))
    },
    editProfile: CustomerProfileEntity? = null,   // <-- NEW: pass an existing profile to edit it
    onBackClick: (() -> Unit)? = null,
    onSaved: () -> Unit = {},
    onCancel: (() -> Unit)? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val backDispatcherOwner = LocalOnBackPressedDispatcherOwner.current
    val handleBack: () -> Unit = onBackClick ?: {
        backDispatcherOwner?.onBackPressedDispatcher?.onBackPressed()
    }
    val handleCancel: () -> Unit = onCancel ?: handleBack

    // Confirm-Aadhaar is intentionally local-only state — it never touches
    // the ViewModel/uiState/DB. It exists purely so we can cross-check the
    // user typed the same Aadhaar twice before allowing Save.
    var confirmAadhaar by remember { mutableStateOf("") }
    var confirmAadhaarError by remember { mutableStateOf<String?>(null) }
    var aadhaarLocalError by remember { mutableStateOf<String?>(null) }
    var panLocalError by remember { mutableStateOf<String?>(null) }
    var isOtherRelationship by remember { mutableStateOf(false) }
    var customRelationshipText by remember { mutableStateOf("") }
    // Prefill when editing — or RESET when this is a fresh "Add" entry, so
    // leftover state from a previous edit session (editingUuid + form data)
    // doesn't leak into a new form when "+" is tapped. Same fix as
    // CustomerProfileScreen, needed because List/Add/Edit share one
    // ViewModel instance on this Activity.
    LaunchedEffect(editProfile?.uuid) {
        if (editProfile != null) {
            viewModel.loadProfileForEdit(editProfile)
        } else {
            viewModel.resetForNewEntry()
        }
        // Reset the local confirm-Aadhaar state too, otherwise leftover
        // text from a previous session could sit in this field.
        confirmAadhaar = ""
        confirmAadhaarError = null
        aadhaarLocalError = null
        panLocalError = null
        val savedRelation = uiState.customer.relationshipWithEmployee
        val isKnownOption = relationshipOptions.any { it.TypeOfRelative == savedRelation }
        if (savedRelation.isNotBlank() && !isKnownOption) {
            isOtherRelationship = true
            customRelationshipText = savedRelation
        } else {
            isOtherRelationship = false
            customRelationshipText = ""
        }
    }

    LaunchedEffect(uiState.error) {
        uiState.error?.let { message ->
            scope.launch { snackbarHostState.showSnackbar(message) }
            viewModel.consumeError()
        }
    }

    LaunchedEffect(uiState.saveSuccess) {
        if (uiState.saveSuccess) {
            viewModel.consumeSaveSuccess()
            onSaved()
        }
    }

    Scaffold(
        containerColor = ScreenBg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (editProfile != null) "Edit Profile" else "Jeevika Profile",
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF1B1F23)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = handleBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = LabelBlue
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                    titleContentColor = Color(0xFF1B1F23)
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) { Snackbar(it) } },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = handleCancel,
                    enabled = !uiState.isSaving,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CancelOrange),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD9DBDF))
                ) {
                    Text("Cancel", fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = {
                        val aadhaar = uiState.customer.aadhaarNumber
                        val pan = uiState.customer.panNumber
                        when {
                            !VerhoeffValidator.isValid(aadhaar) -> {
                                aadhaarLocalError = "Enter a valid 12-digit Aadhaar number"
                            }
                            !VerhoeffValidator.isValid(confirmAadhaar) -> {
                                confirmAadhaarError = "Enter a valid 12-digit Aadhaar number"
                            }
                            aadhaar != confirmAadhaar -> {
                                confirmAadhaarError = "Aadhaar numbers do not match"
                            }
                            !pan.isNullOrEmpty() && !isValidPanFormat(pan) -> {
                                panLocalError = "Enter a valid PAN (e.g. ABCDE1234F)"
                            }
                            else -> {
                                aadhaarLocalError = null
                                confirmAadhaarError = null
                                panLocalError = null
                                viewModel.onSave()
                            }
                        }
                    },
                    enabled = !uiState.isSaving,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SaveGreen)
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Text("SAVE", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ScreenBg)
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // -----------------------------------------------------------
            // Employee Details (Program BFY)
            // -----------------------------------------------------------
            FormCard(title = "Employee Details (Program BFY)") {
                LabeledField("Name of Employee", true, uiState.employee.name, "Enter Full Name", onValueChange = viewModel::onEmployeeNameChange)
                LabeledField("Employee Office ID", true, uiState.employee.employeeOfficeId, "Employee Office ID", onValueChange = viewModel::onEmployeeOfficeIdChange)
                DatePickerField("Date of Joining", true, uiState.employee.dateOfJoining, onValueChange = viewModel::onDateOfJoiningChange)
                LabeledField("Designation", true, uiState.employee.designation, "Designation", onValueChange = viewModel::onDesignationChange)

                LocationDropdown(
                    label = "State of Posting",
                    required = true,
                    items = uiState.postingLocation.states,
                    selectedLabel = uiState.postingLocation.selectedState?.StateName,
                    itemLabel = { it.StateName },
                    onItemSelected = { viewModel.onStateSelected(JeevikaStaffFormViewModel.LocationTarget.POSTING, it) }
                )
                LocationDropdown(
                    label = "District of Posting",
                    required = true,
                    items = uiState.postingLocation.districts,
                    selectedLabel = uiState.postingLocation.selectedDistrict?.DistrictName,
                    itemLabel = { it.DistrictName },
                    enabled = uiState.postingLocation.selectedState != null,
                    isLoading = uiState.postingLocation.isLoadingDistricts,
                    onItemSelected = { viewModel.onDistrictSelected(JeevikaStaffFormViewModel.LocationTarget.POSTING, it) }
                )

                // ---- Employee Office Level: Block / SPMU / BPCU ----
                // Business rule: "Block of Posting" (the dropdown just below)
                // only makes sense for staff posted at Block level. SPMU/BPCU
                // staff aren't tied to a single block, so that field is
                // hidden entirely for those two options.
                EmployeeOfficeLevelSelector(
                    selected = uiState.employee.employeeOfficeLevel,
                    onSelected = viewModel::onEmployeeOfficeLevelChange
                )

                AnimatedVisibility(visible = uiState.employee.employeeOfficeLevel == "Block") {
                    LocationDropdown(
                        label = "Block of Posting",
                        required = true,
                        items = uiState.postingLocation.blocks,
                        selectedLabel = uiState.postingLocation.selectedBlock?.BlockName,
                        itemLabel = { it.BlockName },
                        enabled = uiState.postingLocation.selectedDistrict != null,
                        isLoading = uiState.postingLocation.isLoadingBlocks,
                        onItemSelected = { viewModel.onBlockSelected(JeevikaStaffFormViewModel.LocationTarget.POSTING, it) }
                    )
                }

                LabeledField(
                    "Official Mobile No.", true, uiState.employee.officialMobileNo, "10-digit number",
                    KeyboardType.Phone, digitsOnly = true, maxLength = 10,
                    onValueChange = viewModel::onOfficialMobileChange
                )
                LabeledField("Official Email ID", true, uiState.employee.officialEmailId, "name@jeevika.in", KeyboardType.Email, onValueChange = viewModel::onOfficialEmailChange)
                LabeledField(
                    label = "Jeevika Office Name & Address",
                    required = true,
                    value = uiState.employee.jeevikaOfficeNameAddress,
                    placeholder = "Jeevika Office Name & Address",
                    singleLine = false,
                    onValueChange = viewModel::onJeevikaOfficeAddressChange
                )
            }

            // -----------------------------------------------------------
            // Customer Profile
            // -----------------------------------------------------------
            FormCard(title = "Customer Profile") {
                DatePickerField(
                    "Date of Birth",
                    true,
                    uiState.customer.dateOfBirth,
                    onValueChange = viewModel::onDateOfBirthChange,
                    disableFutureDates = true
                )
                LabeledField("Applicant Name", true, uiState.customer.applicantName, "Applicant Name", onValueChange = viewModel::onApplicantNameChange)
                LabeledField("Father's / Husband's Name", true, uiState.customer.fatherHusbandName, "Father / Husband Name", onValueChange = viewModel::onFatherHusbandNameChange)
                DatePickerField("Date of Birth", true, uiState.customer.dateOfBirth, onValueChange = viewModel::onDateOfBirthChange)
                GenderSelector(selected = uiState.customer.gender, onSelected = viewModel::onGenderChange)
//                LabeledField("Relationship with employee", true, uiState.customer.relationshipWithEmployee, "Select", onValueChange = viewModel::onRelationshipChange)
                LocationDropdown(
                    label = "Relationship with employee",
                    required = true,
                    items = relationshipOptions,
                    selectedLabel = if (isOtherRelationship) "Other" else uiState.customer.relationshipWithEmployee.ifBlank { null },
                    itemLabel = { it.TypeOfRelative },
                    onItemSelected = { selected ->
                        val isOther = selected.TypeOfRelative == "Other"
                        isOtherRelationship = isOther
                        customRelationshipText = ""
                        viewModel.onRelationshipChange(selected.TypeOfRelative)      // "Other" ya normal name
                        viewModel.onRelationshipIdChange(selected.TypeOfRelativeId_pk) // Other=26, ya real ID
                        viewModel.onOtherRelationshipTextChange(null)                 // <-- reset, cleared on every selection
                    }
                )

                AnimatedVisibility(visible = isOtherRelationship) {
                    LabeledField(
                        label = "Specify Relationship",
                        required = true,
                        value = customRelationshipText,
                        placeholder = "e.g. Nephew, Neighbor",
                        onValueChange = {
                            customRelationshipText = it
                            viewModel.onOtherRelationshipTextChange(it.ifBlank { null })  // <-- actual custom text, null when empty
                        }
                    )
                }
                LabeledField(
                    "Aadhaar Number", true, uiState.customer.aadhaarNumber, "12-digit Aadhaar",
                    KeyboardType.Number, digitsOnly = true, maxLength = 12,
                    visualTransformation = MaskTransformation,
                    error = aadhaarLocalError,
                    onValueChange = {
                        viewModel.onAadhaarChange(it)
                        aadhaarLocalError = null
                        confirmAadhaarError = null
                    }
                )
                LabeledField(
                    "Confirm Aadhaar Number", true, confirmAadhaar, "Re-enter Aadhaar",
                    KeyboardType.Number, digitsOnly = true, maxLength = 12,
                    visualTransformation = MaskTransformation,
                    error = confirmAadhaarError,
                    onValueChange = {
                        confirmAadhaar = it
                        confirmAadhaarError = null
                    }
                )
                LabeledField(
                    "PAN Number (Optional)", false, uiState.customer.panNumber, "Optional",
                    visualTransformation = MaskTransformation,
                    error = panLocalError,
                    onValueChange = { input ->
                        val upper = input.uppercase()
                        viewModel.onPanChange(upper)
                        panLocalError = if (upper.isNotEmpty() && !isValidPanFormat(upper)) {
                            "Enter a valid PAN (e.g. ABCDE1234F)"
                        } else {
                            null
                        }
                    }
                )
                LabeledField(
                    "Mobile Number", true, uiState.customer.mobileNumber, "10-digit mobile",
                    KeyboardType.Phone, digitsOnly = true, maxLength = 10,
                    onValueChange = viewModel::onMobileNumberChange
                )
                LabeledField(
                    "Alternate Mobile Number", false, uiState.customer.alternateMobileNumber, "10-digit alternate",
                    KeyboardType.Phone, digitsOnly = true, maxLength = 10,
                    onValueChange = viewModel::onAlternateMobileChange
                )
                LabeledField("Email ID", true, uiState.customer.emailId, "Email", KeyboardType.Email, onValueChange = viewModel::onCustomerEmailChange)

                Column {
                    Text("Registered in PMSGY *", color = LabelBlue, fontSize = 14.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = uiState.customer.registeredInPmsgy,
                            onCheckedChange = viewModel::onRegisteredInPmsgyChange,
                            colors = CheckboxDefaults.colors(checkedColor = LabelBlue)
                        )
                        Text("Yes", color = FieldText)
                    }
                }

                LocationDropdown(
                    label = "State",
                    required = true,
                    items = uiState.customerLocation.states,
                    selectedLabel = uiState.customerLocation.selectedState?.StateName,
                    itemLabel = { it.StateName },
                    onItemSelected = { viewModel.onStateSelected(JeevikaStaffFormViewModel.LocationTarget.CUSTOMER, it) }
                )
                LocationDropdown(
                    label = "District",
                    required = true,
                    items = uiState.customerLocation.districts,
                    selectedLabel = uiState.customerLocation.selectedDistrict?.DistrictName,
                    itemLabel = { it.DistrictName },
                    enabled = uiState.customerLocation.selectedState != null,
                    isLoading = uiState.customerLocation.isLoadingDistricts,
                    onItemSelected = { viewModel.onDistrictSelected(JeevikaStaffFormViewModel.LocationTarget.CUSTOMER, it) }
                )
                LocationDropdown(
                    label = "Block",
                    required = true,
                    items = uiState.customerLocation.blocks,
                    selectedLabel = uiState.customerLocation.selectedBlock?.BlockName,
                    itemLabel = { it.BlockName },
                    enabled = uiState.customerLocation.selectedDistrict != null,
                    isLoading = uiState.customerLocation.isLoadingBlocks,
                    onItemSelected = { viewModel.onBlockSelected(JeevikaStaffFormViewModel.LocationTarget.CUSTOMER, it) }
                )
                LocationDropdown(
                    label = "Gram Panchayat",
                    required = true,
                    items = uiState.customerLocation.gps,
                    selectedLabel = uiState.customerLocation.selectedGp?.GPName,
                    itemLabel = { it.GPName },
                    enabled = uiState.customerLocation.selectedBlock != null,
                    isLoading = uiState.customerLocation.isLoadingGps,
                    onItemSelected = { viewModel.onGpSelected(JeevikaStaffFormViewModel.LocationTarget.CUSTOMER, it) }
                )

                LabeledField("Village / Ward", true, uiState.customer.villageWard, "Village / Ward", onValueChange = viewModel::onVillageWardChange)
                LabeledField(
                    "Pin Code", true, uiState.customer.pinCode, "6-digit pin",
                    KeyboardType.Number, digitsOnly = true, maxLength = 6,
                    onValueChange = viewModel::onPinCodeChange
                )
                LabeledField(
                    label = "Site Address",
                    required = true,
                    value = uiState.customer.siteAddress,
                    placeholder = "Site Address",
                    singleLine = false,
                    onValueChange = viewModel::onSiteAddressChange
                )
                LocationAutoFetchButton { lat, lng, address ->
                    viewModel.onLatitudeChange(lat)
                    viewModel.onLongitudeChange(lng)
                    if (address.isNotBlank()) viewModel.onLocationChange(address)
                }
                LabeledField("Latitude", true, uiState.customer.latitude, "Latitude", KeyboardType.Decimal, onValueChange = viewModel::onLatitudeChange)
                LabeledField("Longitude", true, uiState.customer.longitude, "Longitude", KeyboardType.Decimal, onValueChange = viewModel::onLongitudeChange)
                LabeledField("Location", true, uiState.customer.location, "Resolved address", onValueChange = viewModel::onLocationChange)
            }

            // bottom spacing so last field isn't hidden behind the sticky bar
            Box(Modifier.height(4.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// Reusable pieces
// ---------------------------------------------------------------------------

@Composable
private fun FormCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE7E8EC))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .width(4.dp)
                        .height(18.dp)
                        .background(LabelBlue, RoundedCornerShape(2.dp))
                )
                Box(Modifier.width(8.dp))
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = LabelBlue
                )
            }
            content()
        }
    }
}

@Composable
private fun FieldLabel(text: String, required: Boolean) {
    Row {
        Text(text = text, color = LabelBlue, fontSize = 14.sp)
        if (required) {
            Text(text = " *", color = RequiredRed, fontSize = 14.sp)
        }
    }
}

private val flatFieldColors: @Composable () -> androidx.compose.material3.TextFieldColors = {
    TextFieldDefaults.colors(
        focusedContainerColor = FieldBg,
        unfocusedContainerColor = FieldBg,
        disabledContainerColor = FieldBg,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,
        focusedTextColor = FieldText,
        unfocusedTextColor = FieldText,
        disabledTextColor = FieldText,
        disabledPlaceholderColor = FieldHint,
        disabledTrailingIconColor = LabelBlue,
        cursorColor = LabelBlue
    )
}

@Composable
private fun LabeledField(
    label: String,
    required: Boolean,
    value: String,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    maxLength: Int? = null,          // 🔒 max character limit
    digitsOnly: Boolean = false,     // 🔒 allow only 0-9
    visualTransformation: VisualTransformation = VisualTransformation.None,  // 🔒 NEW: masking (Aadhaar/PAN)
    error: String? = null,                                                    // 🔒 NEW: inline validation message
    onValueChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FieldLabel(label, required)
        OutlinedTextField(
            value = value,
            onValueChange = { newValue ->
                var filtered = newValue
                if (digitsOnly) {
                    filtered = filtered.filter { it.isDigit() }
                }
                if (maxLength != null && filtered.length > maxLength) {
                    filtered = filtered.take(maxLength)
                }
                onValueChange(filtered)
            },
            placeholder = { Text(placeholder, color = FieldHint, fontSize = 15.sp) },
            singleLine = singleLine,
            isError = error != null,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = visualTransformation,
            shape = RoundedCornerShape(10.dp),
            colors = flatFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        error?.let { Text(it, color = RequiredRed, fontSize = 11.sp) }
    }
}

/**
 * Read-only "Select Date" field styled like a dropdown (gray fill + chevron),
 * matching the reference design. Opens a Material3 DatePickerDialog on tap.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickerField(
    label: String,
    required: Boolean,
    value: String,
    onValueChange: (String) -> Unit,
    disableFutureDates: Boolean = false   // <-- NEW: pass true only for Date of Birth
) {
    var showDialog by remember { mutableStateOf(false) }
    val formatter = remember {
        SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }
    val interactionSource = remember { MutableInteractionSource() }
    val todayMillis = remember { todayAsUtcMillis() }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FieldLabel(label, required)
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = value,
                onValueChange = {},
                readOnly = true,
                enabled = false,
                placeholder = { Text("Select Date", color = FieldHint, fontSize = 15.sp) },
                trailingIcon = {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Pick date", tint = LabelBlue)
                },
                shape = RoundedCornerShape(10.dp),
                colors = flatFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            // Disabling the field above stops it from stealing the tap for its own
            // focus/cursor handling; this transparent overlay reliably catches the tap instead.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null
                    ) { showDialog = true }
            )
        }
    }

    if (showDialog) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = runCatching { formatter.parse(value)?.time }
                .getOrNull()
                ?: todayMillis,
            selectableDates = if (disableFutureDates) {
                object : SelectableDates {
                    // Grays out / blocks any date after today in the calendar UI
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                        return utcTimeMillis <= todayMillis
                    }
                    override fun isSelectableYear(year: Int): Boolean {
                        return year <= Calendar.getInstance().get(Calendar.YEAR)
                    }
                }
            } else {
                DatePickerDefaults.AllDates
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        onValueChange(formatter.format(Date(millis)))
                    }
                    showDialog = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun LocationAutoFetchButton(
    onLocationFetched: (lat: String, lng: String, address: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isFetching by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    fun runFetch() {
        scope.launch {
            isFetching = true
            errorText = null
            val location = fetchCurrentLocation(context)
            if (location != null) {
                val address = reverseGeocodeAddress(context, location.latitude, location.longitude)
                onLocationFetched(location.latitude.toString(), location.longitude.toString(), address)
            } else {
                errorText = "Couldn't get location. Make sure GPS is on and try again."
            }
            isFetching = false
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            runFetch()
        } else {
            errorText = "Location permission is required to auto-fill this."
        }
    }

    fun requestOrFetch() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            runFetch()
        } else {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    // Auto-fetch as soon as this section appears on screen; the button below
    // still lets the user retry manually (e.g. after moving to a better GPS spot).
    LaunchedEffect(Unit) {
        requestOrFetch()
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(
            onClick = { requestOrFetch() },
            enabled = !isFetching,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = LabelBlue)
        ) {
            if (isFetching) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = LabelBlue)
                Spacer(Modifier.width(8.dp))
                Text("Fetching location...")
            } else {
                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = LabelBlue)
                Spacer(Modifier.width(8.dp))
                Text("Use Current Location", fontWeight = FontWeight.SemiBold)
            }
        }
        errorText?.let {
            Text(it, color = RequiredRed, fontSize = 12.sp)
        }
    }
}


@Composable
private fun GenderSelector(selected: String, onSelected: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FieldLabel("Gender", true)
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(
                selected = selected == "MALE",
                onClick = { onSelected("MALE") },
                colors = RadioButtonDefaults.colors(selectedColor = LabelBlue)
            )
            Text("Male", modifier = Modifier.padding(end = 20.dp), color = FieldText)
            RadioButton(
                selected = selected == "FEMALE",
                onClick = { onSelected("FEMALE") },
                colors = RadioButtonDefaults.colors(selectedColor = LabelBlue)
            )
            Text("Female", color = FieldText)
        }
    }
}

/**
 * "Employee Office Level" — Block / SPMU / BPCU. Matches the reference
 * screenshot's inline radio group. Drives whether "Block of Posting" is
 * shown further down (only relevant when "Block" is selected).
 */
@Composable
private fun EmployeeOfficeLevelSelector(selected: String, onSelected: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FieldLabel("Employee Office Level", true)
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(
                selected = selected == "Block",
                onClick = { onSelected("Block") },
                colors = RadioButtonDefaults.colors(selectedColor = LabelBlue)
            )
            Text("Block", modifier = Modifier.padding(end = 16.dp), color = FieldText)
            RadioButton(
                selected = selected == "SPMU",
                onClick = { onSelected("SPMU") },
                colors = RadioButtonDefaults.colors(selectedColor = LabelBlue)
            )
            Text("SPMU", modifier = Modifier.padding(end = 16.dp), color = FieldText)
            RadioButton(
                selected = selected == "BPCU",
                onClick = { onSelected("BPCU") },
                colors = RadioButtonDefaults.colors(selectedColor = LabelBlue)
            )
            Text("BPCU", color = FieldText)
        }
    }
}

/**
 * Generic exposed-dropdown for a cascading picker level, styled to match
 * the flat gray fields used elsewhere on this screen.
 * NOTE: assumes State/District/Block/GP expose `StateName`, `DistrictName`,
 * `BlockName`, `GPName` respectively — adjust if your entities differ.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> LocationDropdown(
    label: String,
    items: List<T>,
    selectedLabel: String?,
    itemLabel: (T) -> String,
    onItemSelected: (T) -> Unit,
    required: Boolean = false,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
    var expanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FieldLabel(label, required)
        ExposedDropdownMenuBox(
            expanded = expanded && enabled,
            onExpandedChange = { if (enabled) expanded = it }
        ) {
            OutlinedTextField(
                value = selectedLabel ?: "",
                onValueChange = {},
                readOnly = true,
                enabled = enabled,
                placeholder = { Text(if (isLoading) "Loading..." else "Select", color = FieldHint, fontSize = 15.sp) },
                trailingIcon = {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = LabelBlue)
                    }
                },
                shape = RoundedCornerShape(10.dp),
                colors = flatFieldColors(),
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
                    .wrapContentSize(Alignment.TopStart)
            )
            ExposedDropdownMenu(
                expanded = expanded && enabled,
                onDismissRequest = { expanded = false }
            ) {
                items.forEach { item ->
                    DropdownMenuItem(
                        text = { Text(itemLabel(item)) },
                        onClick = {
                            onItemSelected(item)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}