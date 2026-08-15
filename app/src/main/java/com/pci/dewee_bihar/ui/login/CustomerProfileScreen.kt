/*
package com.pci.dewee_bihar.ui.login

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.app.DatePickerDialog
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.widget.Toast
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.pci.dewee_bihar.ui.data.db.CustomerProfileEntity
import com.pci.dewee_bihar.ui.data.repositry.Repository
import com.pci.dewee_bihar.utill.VerhoeffAlgorithm
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Calendar
import java.util.Locale
import kotlin.coroutines.resume

// ---------------------------------------------------------------------------
// Shared design tokens — keeps the "PCI India" look (blue accents, soft grey
// card backgrounds, rounded fields) consistent across the whole screen.
// ---------------------------------------------------------------------------
private val AccentBlue = Color(0xFF1976D2)
private val FieldBg = Color(0xFFF7F9FC)
private val CardBg = Color(0xFFFFFFFF)
private val BorderGrey = Color(0xFFE3E7ED)
// Shows dots instead of the actual digits while typing — used for both
// Aadhaar Number and Confirm Aadhaar Number so the number never appears
// on screen once entered.
private val AadhaarMaskTransformation = VisualTransformation { text ->
    val masked = "•".repeat(text.text.length)
    TransformedText(
        AnnotatedString(masked),
        OffsetMapping.Identity
    )
}
// Standard PAN format: 5 letters, 4 digits, 1 letter (e.g. ABCDE1234F).
// No official checksum algorithm exists for PAN like Verhoeff for Aadhaar,
// so this only validates the structural pattern.
private fun isValidPanFormat(pan: String): Boolean {
    val panRegex = Regex("^[A-Z]{5}[0-9]{4}[A-Z]$")
    return panRegex.matches(pan)
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerProfileScreen(
    locationRepository: Repository,
    editProfile: CustomerProfileEntity? = null,   // <-- NEW: pass an existing profile to edit it
    onSaved: () -> Unit = {},
    onCancel: () -> Unit = {},
    onBack: (() -> Unit)? = null   // was: onBack: () -> Unit = {}
)  {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val scope = rememberCoroutineScope()
    var isFetchingLocation by remember { mutableStateOf(false) }

    val viewModel: CustomerProfileViewModel = viewModel(
        factory = CustomerProfileViewModelFactory(application, locationRepository)
    )

    // Prefill the form when editing an existing profile — or, just as
    // importantly, RESET it when this is a fresh "Add" entry. Without the
    // reset branch, the "+" button reopens whatever form data/editingUuid
    // was left over from the last edit session, since List/Add/Edit all
    // share the same ViewModel instance on this Activity.
    LaunchedEffect(editProfile?.uuid) {
        if (editProfile != null) {
            viewModel.loadProfileForEdit(editProfile)
        } else {
            viewModel.onCancelClicked() // clears uiState + editingUuid back to blank
        }
    }



    suspend fun fetchAndFillLocation() {
        isFetchingLocation = true
        val location = fetchCurrentLocation(context)
        if (location != null) {
            viewModel.onLatitudeChange(location.latitude.toString())
            viewModel.onLongitudeChange(location.longitude.toString())
            val address = reverseGeocodeAddress(context, location.latitude, location.longitude)
            viewModel.onLocationChange(address)
        } else {
            Toast.makeText(
                context,
                "Unable to fetch location. Make sure GPS/location is turned on.",
                Toast.LENGTH_SHORT
            ).show()
        }
        isFetchingLocation = false
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            scope.launch { fetchAndFillLocation() }
        } else {
            Toast.makeText(context, "Location permission is required to auto-fill this field", Toast.LENGTH_SHORT).show()
        }
    }

    fun onFetchLocationClicked() {
        val fineGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted || coarseGranted) {
            scope.launch { fetchAndFillLocation() }
        } else {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    var confirmAadhaar by remember { mutableStateOf("") }
    var confirmAadhaarError by remember { mutableStateOf<String?>(null) }
    var aadhaarLocalError by remember { mutableStateOf<String?>(null) }
    val state by viewModel.uiState.collectAsState()
    val stateOptions by viewModel.states.collectAsState()
    val districtOptions by viewModel.districts.collectAsState()
    val blockOptions by viewModel.blocks.collectAsState()
    val gramPanchayatOptions by viewModel.gramPanchayats.collectAsState()
    var panLocalError by remember { mutableStateOf<String?>(null) }
    // Auto-fetch location as soon as the screen loads (same permission flow
    // as the manual "Use Current Location" button). Runs once per screen entry.
    // Skipped when editing an existing profile — an existing record already
    // has its own saved coordinates and shouldn't be silently overwritten by
    // the device's current GPS fix.
    LaunchedEffect(Unit) {
        if (editProfile != null) return@LaunchedEffect

        val fineGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted || coarseGranted) {
            fetchAndFillLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    val backDispatcherOwner = LocalOnBackPressedDispatcherOwner.current
    val handleBack: () -> Unit = onBack ?: {
        backDispatcherOwner?.onBackPressedDispatcher?.onBackPressed()
    }


// And after a successful save — note the () at the end, a bare `handleBack`
// reference does nothing, it has to be invoked:
    LaunchedEffect(state.saveSuccess) {
        if (state.saveSuccess) {
            Toast.makeText(context, if (editProfile != null) "Profile updated" else "Profile saved", Toast.LENGTH_SHORT).show()
            viewModel.dismissSaveSuccess()
            onSaved()
            handleBack()   // <-- was missing the ()
        }
    }

    Scaffold(
        containerColor = FieldBg,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        if (editProfile != null) "Edit Customer Profile" else "Customer Profile",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = handleBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = AccentBlue
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = CardBg,
                    titleContentColor = Color(0xFF1F2937)
                )
            )
        },
        bottomBar = {
            // Save / Cancel pinned to the bottom, like a footer action bar
            Surface(color = CardBg, shadowElevation = 8.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            viewModel.onCancelClicked()
                            onCancel()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF6C00))
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val aadhaar = state.aadhaarNumber
                            when {
                                !VerhoeffAlgorithm.isValid(aadhaar) -> {
                                    aadhaarLocalError = "Enter a valid 12-digit Aadhaar number"
                                }
                                !VerhoeffAlgorithm.isValid(confirmAadhaar) -> {
                                    confirmAadhaarError = "Enter a valid 12-digit Aadhaar number"
                                }
                                aadhaar != confirmAadhaar -> {
                                    confirmAadhaarError = "Aadhaar numbers do not match"
                                }
                                else -> {
                                    aadhaarLocalError = null
                                    confirmAadhaarError = null
                                    viewModel.onSaveClicked()
                                }
                            }
                        },
                        enabled = !state.isSaving,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF43A047))
                    ) {
                        if (state.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(if (editProfile != null) "UPDATE" else "SAVE", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            SectionCard(title = "Customer Profile") {

                DateField(
                    label = "Application Date",
                    required = true,
                    value = state.applicationDate,
                    error = state.errors["applicationDate"],
                    onValueChange = viewModel::onApplicationDateChange
                )
                LabeledTextField(
                    label = "Applicant Name",
                    required = true,
                    placeholder = "Applicant Name",
                    value = state.applicantName,
                    error = state.errors["applicantName"],
                    onValueChange = viewModel::onApplicantNameChange
                )
                LabeledTextField(
                    label = "Father's / Husband's Name",
                    required = true,
                    placeholder = "Father / Husband Name",
                    value = state.fatherHusbandName,
                    error = state.errors["fatherHusbandName"],
                    onValueChange = viewModel::onFatherHusbandNameChange
                )

                DateField(
                    label = "Date of Birth",
                    required = true,
                    value = state.dateOfBirth,
                    error = state.errors["dateOfBirth"],
                    onValueChange = viewModel::onDateOfBirthChange
                )

                Column {
                    RequiredLabel("Gender")
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = state.gender == "Male",
                            onClick = { viewModel.onGenderChange("Male") },
                            colors = RadioButtonDefaults.colors(selectedColor = AccentBlue)
                        )
                        Text("Male", modifier = Modifier.padding(end = 20.dp))
                        RadioButton(
                            selected = state.gender == "Female",
                            onClick = { viewModel.onGenderChange("Female") },
                            colors = RadioButtonDefaults.colors(selectedColor = AccentBlue)
                        )
                        Text("Female")
                    }
                    state.errors["gender"]?.let { msg -> ErrorText(msg) }
                }

                LabeledTextField(
                    label = "Aadhaar Number",
                    required = true,
                    placeholder = "12-digit Aadhaar",
                    value = state.aadhaarNumber,
                    error = state.errors["aadhaarNumber"] ?: aadhaarLocalError,
                    keyboardType = KeyboardType.Number,
                    visualTransformation = AadhaarMaskTransformation,
                    onValueChange = {
                        viewModel.onAadhaarNumberChange(it)
                        aadhaarLocalError = null
                        confirmAadhaarError = null // re-check match on next attempt
                    }
                )

// Confirm-only field — purely local state, never sent to ViewModel/DB.
                LabeledTextField(
                    label = "Confirm Aadhaar Number",
                    required = true,
                    placeholder = "Re-enter Aadhaar",
                    value = confirmAadhaar,
                    error = confirmAadhaarError,
                    keyboardType = KeyboardType.Number,
                    visualTransformation = AadhaarMaskTransformation,
                    onValueChange = {
                        if (it.length <= 12 && it.all { ch -> ch.isDigit() }) {
                            confirmAadhaar = it
                            confirmAadhaarError = null
                        }
                    }
                )
                LabeledTextField(
                    label = "PAN Number (Optional)",
                    required = false,
                    placeholder = "Optional",
                    value = state.panNumber,
                    error = panLocalError,
                    visualTransformation = AadhaarMaskTransformation,   // reuse same masking
                    onValueChange = { input ->
                        val upper = input.uppercase()
                        viewModel.onPanNumberChange(upper)
                        panLocalError = if (upper.isNotEmpty() && !isValidPanFormat(upper)) {
                            "Enter a valid PAN (e.g. ABCDE1234F)"
                        } else {
                            null
                        }
                    }
                )
                LabeledTextField(
                    label = "Mobile Number",
                    required = true,
                    placeholder = "10-digit mobile",
                    value = state.mobileNumber,
                    error = state.errors["mobileNumber"],
                    keyboardType = KeyboardType.Phone,
                    onValueChange = viewModel::onMobileNumberChange
                )
                LabeledTextField(
                    label = "Alternate Mobile Number",
                    required = false,
                    placeholder = "10-digit alternate",
                    value = state.alternateMobileNumber,
                    keyboardType = KeyboardType.Phone,
                    onValueChange = viewModel::onAlternateMobileNumberChange
                )
                LabeledTextField(
                    label = "Email ID",
                    required = true,
                    placeholder = "Email",
                    value = state.emailId,
                    error = state.errors["emailId"],
                    keyboardType = KeyboardType.Email,
                    onValueChange = viewModel::onEmailIdChange
                )

                Column {
                    RequiredLabel("Registered in PMSGY")
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = state.registeredInPmsgy,
                            onCheckedChange = viewModel::onRegisteredInPmsgyChange,
                            colors = CheckboxDefaults.colors(checkedColor = AccentBlue)
                        )
                        Text("Yes")
                    }
                }

                ObjectDropdownField(
                    label = "State",
                    required = true,
                    value = state.state,
                    options = stateOptions,
                    optionLabel = { it.StateName },
                    error = state.errors["state"],
                    onSelected = viewModel::onStateSelected
                )
                ObjectDropdownField(
                    label = "District",
                    required = true,
                    value = state.district,
                    placeholder = "Select",
                    options = districtOptions,
                    optionLabel = { it.DistrictName },
                    enabled = state.state != null,
                    error = state.errors["district"],
                    onSelected = viewModel::onDistrictSelected
                )
                ObjectDropdownField(
                    label = "Block",
                    required = true,
                    value = state.block,
                    placeholder = "Select",
                    options = blockOptions,
                    optionLabel = { it.BlockName },
                    enabled = state.district != null,
                    error = state.errors["block"],
                    onSelected = viewModel::onBlockSelected
                )
                ObjectDropdownField(
                    label = "Gram Panchayat",
                    required = true,
                    value = state.gramPanchayat,
                    placeholder = "Select",
                    options = gramPanchayatOptions,
                    optionLabel = { it.GPName },
                    enabled = state.block != null,
                    error = state.errors["gramPanchayat"],
                    onSelected = viewModel::onGramPanchayatSelected
                )
                LabeledTextField(
                    label = "Village / Ward",
                    required = true,
                    placeholder = "Village / Ward",
                    value = state.villageWard,
                    error = state.errors["villageWard"],
                    onValueChange = viewModel::onVillageWardChange
                )
                LabeledTextField(
                    label = "Pin Code",
                    required = true,
                    placeholder = "6-digit pin",
                    value = state.pinCode,
                    error = state.errors["pinCode"],
                    keyboardType = KeyboardType.Number,
                    onValueChange = viewModel::onPinCodeChange
                )

                Column {
                    RequiredLabel("Site Address")
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = state.siteAddress,
                        onValueChange = viewModel::onSiteAddressChange,
                        placeholder = { Text("Site Address") },
                        shape = RoundedCornerShape(10.dp),
                        colors = fieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(90.dp),
                        isError = state.errors["siteAddress"] != null
                    )
                    state.errors["siteAddress"]?.let { ErrorText(it) }
                }

                // Auto-fetch latitude / longitude / location from device GPS
                OutlinedButton(
                    onClick = { onFetchLocationClicked() },
                    enabled = !isFetchingLocation,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentBlue),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isFetchingLocation) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = AccentBlue,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Fetching location...")
                    } else {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = AccentBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Use Current Location")
                    }
                }

                LabeledTextField(
                    label = "Latitude",
                    required = true,
                    value = state.latitude,
                    error = state.errors["latitude"],
                    keyboardType = KeyboardType.Decimal,
                    onValueChange = viewModel::onLatitudeChange
                )
                LabeledTextField(
                    label = "Longitude",
                    required = true,
                    value = state.longitude,
                    error = state.errors["longitude"],
                    keyboardType = KeyboardType.Decimal,
                    onValueChange = viewModel::onLongitudeChange
                )
                LabeledTextField(
                    label = "Location",
                    required = true,
                    value = state.location,
                    error = state.errors["location"],
                    onValueChange = viewModel::onLocationChange
                )

                Column {
                    RequiredLabel("SHG Member", required = false)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = state.shgMember,
                            onCheckedChange = viewModel::onShgMemberChange,
                            colors = CheckboxDefaults.colors(checkedColor = AccentBlue)
                        )
                        Text("Yes")
                    }
                }

                // Extra SHG details — only shown once "SHG Member" is ticked
                AnimatedVisibility(visible = state.shgMember) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        LabeledTextField(
                            label = "SHG Name",
                            required = true,
                            placeholder = "SHG Name",
                            value = state.shgName,
                            error = state.errors["shgName"],
                            onValueChange = viewModel::onshgNameChange
                        )
                        LabeledTextField(
                            label = "Member Name",
                            required = true,
                            placeholder = "Member Name",
                            value = state.memberName,
                            error = state.errors["memberName"],
                            onValueChange = viewModel::onMemberNameChange
                        )
                        LabeledTextField(
                            label = "VO Name",
                            required = true,
                            placeholder = "VO Name",
                            value = state.voName,
                            error = state.errors["voName"],
                            onValueChange = viewModel::onVoNameChange
                        )
                        LabeledTextField(
                            label = "CLF Name",
                            required = true,
                            placeholder = "CLF Name",
                            value = state.clfName,
                            error = state.errors["clfName"],
                            onValueChange = viewModel::onClfNameChange
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Footer, matching the "Powered by PCI India" branding in the reference
            Text(
                text = "Powered by PCI India",
                color = Color(0xFF9AA5B1),
                fontSize = 12.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

// ---------------------------------------------------------------------------
// SectionCard: white rounded card with a blue vertical accent bar + heading,
// matching the "Employee Details (Program BFY)" / "Customer Profile" style
// from the reference screenshot. Fields inside stack vertically with spacing.
// ---------------------------------------------------------------------------
@Composable
private fun SectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CardBg)
            .border(1.dp, BorderGrey, RoundedCornerShape(14.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(AccentBlue)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                title,
                color = AccentBlue,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
        }
        content()
    }
}

@Composable
private fun RequiredLabel(text: String, required: Boolean = true) {
    Row {
        Text(text, color = AccentBlue, fontSize = 13.sp)
        if (required) Text(" *", color = Color.Red, fontSize = 13.sp)
    }
}

@Composable
private fun ErrorText(message: String) {
    Text(message, color = Color.Red, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AccentBlue,
    unfocusedBorderColor = BorderGrey,
    focusedContainerColor = FieldBg,
    unfocusedContainerColor = FieldBg
)

// Same look as fieldColors(), but also overrides the "disabled" state colors
// so a field with enabled = false (used for DateField, see below) still
// looks like a normal active field instead of greyed out.
@Composable
private fun dateFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AccentBlue,
    unfocusedBorderColor = BorderGrey,
    focusedContainerColor = FieldBg,
    unfocusedContainerColor = FieldBg,
    disabledBorderColor = BorderGrey,
    disabledContainerColor = FieldBg,
    disabledTextColor = Color(0xFF1F2937),
    disabledPlaceholderColor = Color(0xFF9AA5B1),
    disabledTrailingIconColor = AccentBlue
)

@Composable
private fun LabeledTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    required: Boolean = true,
    placeholder: String? = null,
    error: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    visualTransformation: VisualTransformation = VisualTransformation.None   // <-- NEW
) {
    Column(modifier = modifier.fillMaxWidth()) {
        RequiredLabel(label, required)
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { placeholder?.let { Text(it) } },
            singleLine = true,
            isError = error != null,
            shape = RoundedCornerShape(10.dp),
            colors = fieldColors(),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = visualTransformation,   // <-- NEW
            modifier = Modifier.fillMaxWidth()
        )
        error?.let { ErrorText(it) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    required: Boolean = true,
    error: String? = null
) {
    val context = LocalContext.current
    val calendar = Calendar.getInstance()

    val datePicker = remember {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                onValueChange("%02d/%02d/%04d".format(dayOfMonth, month + 1, year))
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        RequiredLabel(label, required)
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickableNoRipple { datePicker.show() }
        ) {
            // enabled = false so the field itself doesn't swallow the tap
            // (a readOnly field still consumes touch for cursor/focus handling,
            // which stops the Box's clickable from firing). Disabled colors
            // are overridden below so it still looks like a normal active field.
            OutlinedTextField(
                value = value,
                onValueChange = {},
                placeholder = { Text("Select Date") },
                enabled = false,
                isError = error != null,
                shape = RoundedCornerShape(10.dp),
                colors = dateFieldColors(),
                trailingIcon = { Text("▼", color = AccentBlue) },
                modifier = Modifier.fillMaxWidth()
            )
        }
        error?.let { ErrorText(it) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> ObjectDropdownField(
    label: String,
    value: T?,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    required: Boolean = true,
    placeholder: String = "",
    error: String? = null,
    enabled: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }
    val displayText = value?.let(optionLabel) ?: ""

    Column(modifier = modifier.fillMaxWidth()) {
        RequiredLabel(label, required)
        Spacer(modifier = Modifier.height(4.dp))
        ExposedDropdownMenuBox(
            expanded = expanded && enabled,
            onExpandedChange = { if (enabled) expanded = it }
        ) {
            OutlinedTextField(
                value = displayText,
                onValueChange = {},
                readOnly = true,
                enabled = enabled,
                placeholder = { if (placeholder.isNotEmpty()) Text(placeholder) },
                isError = error != null,
                shape = RoundedCornerShape(10.dp),
                colors = fieldColors(),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && enabled) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor()
            )
            ExposedDropdownMenu(expanded = expanded && enabled, onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(optionLabel(option)) },
                        onClick = {
                            onSelected(option)
                            expanded = false
                        }
                    )
                }
            }
        }
        error?.let { ErrorText(it) }
    }
}

// Clickable modifier without the ripple, used so the whole date field opens
// the picker while still looking like a normal text field.
@Composable
private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier = this.then(
    Modifier.clickable(
        indication = null,
        interactionSource = remember { MutableInteractionSource() },
        onClick = onClick
    )
)

// ---------------------------------------------------------------------------
// Location helpers — fetch a fresh device GPS fix via FusedLocationProvider,
// then reverse-geocode it into a human-readable address string.
// Requires ACCESS_FINE_LOCATION / ACCESS_COARSE_LOCATION granted by caller.
// Add to build.gradle: implementation("com.google.android.gms:play-services-location:21.3.0")
// Add to AndroidManifest.xml:
//   <uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
//   <uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
// ---------------------------------------------------------------------------
@SuppressLint("MissingPermission")
private suspend fun fetchCurrentLocation(context: android.content.Context): Location? =
    suspendCancellableCoroutine { cont ->
        val client = LocationServices.getFusedLocationProviderClient(context)
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { location ->
                if (cont.isActive) cont.resume(location)
            }
            .addOnFailureListener {
                if (cont.isActive) cont.resume(null)
            }
    }

private fun reverseGeocodeAddress(context: android.content.Context, lat: Double, lng: Double): String {
    return try {
        val geocoder = Geocoder(context, Locale.getDefault())
        @Suppress("DEPRECATION")
        val addresses = geocoder.getFromLocation(lat, lng, 1)
        addresses?.firstOrNull()?.getAddressLine(0) ?: "$lat, $lng"
    } catch (e: Exception) {
        "$lat, $lng"
    }
}*/

package com.pci.dewee_bihar.ui.login

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.app.DatePickerDialog
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.widget.Toast
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.pci.dewee_bihar.ui.data.db.CustomerProfileEntity
import com.pci.dewee_bihar.ui.data.repositry.Repository
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Calendar
import java.util.Locale
import kotlin.coroutines.resume

// ---------------------------------------------------------------------------
// Shared design tokens — keeps the "PCI India" look (blue accents, soft grey
// card backgrounds, rounded fields) consistent across the whole screen.
// ---------------------------------------------------------------------------
private val AccentBlue = Color(0xFF1976D2)
private val FieldBg = Color(0xFFF7F9FC)
private val CardBg = Color(0xFFFFFFFF)
private val BorderGrey = Color(0xFFE3E7ED)
// Shows dots instead of the actual digits while typing — used for both
// Aadhaar Number and Confirm Aadhaar Number so the number never appears
// on screen once entered. There's also an eye icon on each field so the
// user can temporarily reveal the digits to double-check what they typed.
private val AadhaarMaskTransformation = VisualTransformation { text ->
    val masked = "•".repeat(text.text.length)
    TransformedText(
        AnnotatedString(masked),
        OffsetMapping.Identity
    )
}
// Standard PAN format: 5 letters, 4 digits, 1 letter (e.g. ABCDE1234F).
// No official checksum algorithm exists for PAN like Verhoeff for Aadhaar,
// so this only validates the structural pattern.
private fun isValidPanFormat(pan: String): Boolean {
    val panRegex = Regex("^[A-Z]{5}[0-9]{4}[A-Z]$")
    return panRegex.matches(pan)
}

// Parses a "dd/MM/yyyy" date string (the format produced by DateField) and
// checks that it is at least 18 years before today. Returns false for any
// blank/unparseable input so the caller treats it as "not yet valid".
private fun isAtLeast18YearsOld(dateStr: String): Boolean {
    if (dateStr.isBlank()) return false
    return try {
        val parts = dateStr.split("/")
        if (parts.size != 3) return false
        val day = parts[0].toInt()
        val month = parts[1].toInt()
        val year = parts[2].toInt()

        val dob = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, day)
        }
        val eighteenYearsAgo = Calendar.getInstance().apply {
            add(Calendar.YEAR, -18)
        }
        // DOB must be on/before the date exactly 18 years ago.
        !dob.after(eighteenYearsAgo)
    } catch (e: Exception) {
        false
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerProfileScreen(
    locationRepository: Repository,
    editProfile: CustomerProfileEntity? = null,   // <-- NEW: pass an existing profile to edit it
    onSaved: () -> Unit = {},
    onCancel: () -> Unit = {},
    onBack: (() -> Unit)? = null   // was: onBack: () -> Unit = {}
)  {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val scope = rememberCoroutineScope()
    var isFetchingLocation by remember { mutableStateOf(false) }

    val viewModel: CustomerProfileViewModel = viewModel(
        factory = CustomerProfileViewModelFactory(application, locationRepository)
    )

    // Prefill the form when editing an existing profile — or, just as
    // importantly, RESET it when this is a fresh "Add" entry. Without the
    // reset branch, the "+" button reopens whatever form data/editingUuid
    // was left over from the last edit session, since List/Add/Edit all
    // share the same ViewModel instance on this Activity.
    LaunchedEffect(editProfile?.uuid) {
        if (editProfile != null) {
            viewModel.loadProfileForEdit(editProfile)
        } else {
            viewModel.onCancelClicked() // clears uiState + editingUuid back to blank
        }
    }



    suspend fun fetchAndFillLocation() {
        isFetchingLocation = true
        val location = fetchCurrentLocation(context)
        if (location != null) {
            viewModel.onLatitudeChange(location.latitude.toString())
            viewModel.onLongitudeChange(location.longitude.toString())
            val address = reverseGeocodeAddress(context, location.latitude, location.longitude)
            viewModel.onLocationChange(address)
        } else {
            Toast.makeText(
                context,
                "Unable to fetch location. Make sure GPS/location is turned on.",
                Toast.LENGTH_SHORT
            ).show()
        }
        isFetchingLocation = false
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            scope.launch { fetchAndFillLocation() }
        } else {
            Toast.makeText(context, "Location permission is required to auto-fill this field", Toast.LENGTH_SHORT).show()
        }
    }

    fun onFetchLocationClicked() {
        val fineGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted || coarseGranted) {
            scope.launch { fetchAndFillLocation() }
        } else {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    var dobLocalError by remember { mutableStateOf<String?>(null) }
    val state by viewModel.uiState.collectAsState()
    val stateOptions by viewModel.states.collectAsState()
    val districtOptions by viewModel.districts.collectAsState()
    val blockOptions by viewModel.blocks.collectAsState()
    val gramPanchayatOptions by viewModel.gramPanchayats.collectAsState()
    var panLocalError by remember { mutableStateOf<String?>(null) }
    // Auto-fetch location as soon as the screen loads (same permission flow
    // as the manual "Use Current Location" button). Runs once per screen entry.
    // Skipped when editing an existing profile — an existing record already
    // has its own saved coordinates and shouldn't be silently overwritten by
    // the device's current GPS fix.
    LaunchedEffect(Unit) {
        if (editProfile != null) return@LaunchedEffect

        val fineGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted || coarseGranted) {
            fetchAndFillLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    val backDispatcherOwner = LocalOnBackPressedDispatcherOwner.current
    val handleBack: () -> Unit = onBack ?: {
        backDispatcherOwner?.onBackPressedDispatcher?.onBackPressed()
    }


// And after a successful save — note the () at the end, a bare `handleBack`
// reference does nothing, it has to be invoked:
    LaunchedEffect(state.saveSuccess) {
        if (state.saveSuccess) {
            Toast.makeText(context, if (editProfile != null) "Profile updated" else "Profile saved", Toast.LENGTH_SHORT).show()
            viewModel.dismissSaveSuccess()
            onSaved()
            handleBack()   // <-- was missing the ()
        }
    }

    Scaffold(
        containerColor = FieldBg,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        if (editProfile != null) "Edit Customer Profile" else "Customer Profile",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = handleBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = AccentBlue
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = CardBg,
                    titleContentColor = Color(0xFF1F2937)
                )
            )
        },
        bottomBar = {
            // Save / Cancel pinned to the bottom, like a footer action bar
            Surface(color = CardBg, shadowElevation = 8.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            viewModel.onCancelClicked()
                            onCancel()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF6C00))
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = onClick@{
                            // --- 1) Required-field check -------------------------------------
                            // Quick client-side sweep so the user immediately sees which
                            // mandatory (*) fields are still empty, instead of only finding
                            // out after the save call round-trips through the ViewModel.
                            val missingRequiredFields = buildList {
                                if (state.applicationDate.isBlank()) add("Application Date")
                                if (state.applicantName.isBlank()) add("Applicant Name")
                                if (state.fatherHusbandName.isBlank()) add("Father's/Husband's Name")
                                if (state.dateOfBirth.isBlank()) add("Date of Birth")
                                if (state.gender.isBlank()) add("Gender")
                                if (state.mobileNumber.isBlank()) add("Mobile Number")
                                if (state.emailId.isBlank()) add("Email ID")
                                if (state.state == null) add("State")
                                if (state.district == null) add("District")
                                if (state.block == null) add("Block")
                                if (state.gramPanchayat == null) add("Gram Panchayat")
                                if (state.villageWard.isBlank()) add("Village/Ward")
                                if (state.pinCode.isBlank()) add("Pin Code")
                                if (state.siteAddress.isBlank()) add("Site Address")
                                if (state.latitude.isBlank()) add("Latitude")
                                if (state.longitude.isBlank()) add("Longitude")
                                if (state.location.isBlank()) add("Location")
                            }
                            if (missingRequiredFields.isNotEmpty()) {
                                Toast.makeText(
                                    context,
                                    "Please fill all required (*) fields: ${missingRequiredFields.joinToString(", ")}",
                                    Toast.LENGTH_LONG
                                ).show()
                                return@onClick
                            }

                            // --- 2) Date of Birth: must be 18+ -------------------------------
                            if (!isAtLeast18YearsOld(state.dateOfBirth)) {
                                dobLocalError = "Applicant must be at least 18 years old"
                                return@onClick
                            }
                            dobLocalError = null

                            // --- 3) Save --------------------------------------------------------
                            viewModel.onSaveClicked()
                        },
                        enabled = !state.isSaving,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF43A047))
                    ) {
                        if (state.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(if (editProfile != null) "UPDATE" else "SAVE", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            SectionCard(title = "Customer Profile") {

                DateField(
                    label = "Application Date",
                    required = true,
                    value = state.applicationDate,
                    error = state.errors["applicationDate"],
                    onValueChange = viewModel::onApplicationDateChange
                )
                LabeledTextField(
                    label = "Applicant Name",
                    required = true,
                    placeholder = "Applicant Name",
                    value = state.applicantName,
                    error = state.errors["applicantName"],
                    onValueChange = viewModel::onApplicantNameChange
                )
                LabeledTextField(
                    label = "Father's / Husband's Name",
                    required = true,
                    placeholder = "Father / Husband Name",
                    value = state.fatherHusbandName,
                    error = state.errors["fatherHusbandName"],
                    onValueChange = viewModel::onFatherHusbandNameChange
                )

                // Date of Birth: the calendar picker itself is capped at
                // "18 years ago" so a user simply can't scroll to a more
                // recent date, and we also re-validate on every change so
                // the error message shows up immediately if it's ever
                // reachable a different way (e.g. edit-profile prefill).
                DateField(
                    label = "Date of Birth",
                    required = true,
                    value = state.dateOfBirth,
                    error = state.errors["dateOfBirth"] ?: dobLocalError,
                    maxDateMillis = remember {
                        Calendar.getInstance().apply { add(Calendar.YEAR, -18) }.timeInMillis
                    },
                    onValueChange = { date ->
                        viewModel.onDateOfBirthChange(date)
                        dobLocalError = if (!isAtLeast18YearsOld(date)) {
                            "Applicant must be at least 18 years old"
                        } else {
                            null
                        }
                    }
                )

                Column {
                    RequiredLabel("Gender")
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = state.gender == "Male",
                            onClick = { viewModel.onGenderChange("Male") },
                            colors = RadioButtonDefaults.colors(selectedColor = AccentBlue)
                        )
                        Text("Male", modifier = Modifier.padding(end = 20.dp))
                        RadioButton(
                            selected = state.gender == "Female",
                            onClick = { viewModel.onGenderChange("Female") },
                            colors = RadioButtonDefaults.colors(selectedColor = AccentBlue)
                        )
                        Text("Female")
                    }
                    state.errors["gender"]?.let { msg -> ErrorText(msg) }
                }

                // Aadhaar Number / Confirm Aadhaar Number: removed from this
                // form entirely — field is not shown, and no Aadhaar data is
                // collected or sent to the ViewModel/DB.
                LabeledTextField(
                    label = "PAN Number (Optional)",
                    required = false,
                    placeholder = "Optional",
                    value = state.panNumber,
                    error = panLocalError,
                    visualTransformation = AadhaarMaskTransformation,   // reuse same masking
                    onValueChange = { input ->
                        val upper = input.uppercase()
                        viewModel.onPanNumberChange(upper)
                        panLocalError = if (upper.isNotEmpty() && !isValidPanFormat(upper)) {
                            "Enter a valid PAN (e.g. ABCDE1234F)"
                        } else {
                            null
                        }
                    }
                )
                LabeledTextField(
                    label = "Mobile Number",
                    required = true,
                    placeholder = "10-digit mobile",
                    value = state.mobileNumber,
                    error = state.errors["mobileNumber"],
                    keyboardType = KeyboardType.Phone,
                    onValueChange = viewModel::onMobileNumberChange
                )
                LabeledTextField(
                    label = "Alternate Mobile Number",
                    required = false,
                    placeholder = "10-digit alternate",
                    value = state.alternateMobileNumber,
                    keyboardType = KeyboardType.Phone,
                    onValueChange = viewModel::onAlternateMobileNumberChange
                )
                LabeledTextField(
                    label = "Email ID",
                    required = true,
                    placeholder = "Email",
                    value = state.emailId,
                    error = state.errors["emailId"],
                    keyboardType = KeyboardType.Email,
                    onValueChange = viewModel::onEmailIdChange
                )

                Column {
                    RequiredLabel("Registered in PMSGY")
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = state.registeredInPmsgy,
                            onCheckedChange = viewModel::onRegisteredInPmsgyChange,
                            colors = CheckboxDefaults.colors(checkedColor = AccentBlue)
                        )
                        Text("Yes")
                    }
                }

                ObjectDropdownField(
                    label = "State",
                    required = true,
                    value = state.state,
                    options = stateOptions,
                    optionLabel = { it.StateName },
                    error = state.errors["state"],
                    onSelected = viewModel::onStateSelected
                )
                ObjectDropdownField(
                    label = "District",
                    required = true,
                    value = state.district,
                    placeholder = "Select",
                    options = districtOptions,
                    optionLabel = { it.DistrictName },
                    enabled = state.state != null,
                    error = state.errors["district"],
                    onSelected = viewModel::onDistrictSelected
                )
                ObjectDropdownField(
                    label = "Block",
                    required = true,
                    value = state.block,
                    placeholder = "Select",
                    options = blockOptions,
                    optionLabel = { it.BlockName },
                    enabled = state.district != null,
                    error = state.errors["block"],
                    onSelected = viewModel::onBlockSelected
                )
                ObjectDropdownField(
                    label = "Gram Panchayat",
                    required = true,
                    value = state.gramPanchayat,
                    placeholder = "Select",
                    options = gramPanchayatOptions,
                    optionLabel = { it.GPName },
                    enabled = state.block != null,
                    error = state.errors["gramPanchayat"],
                    onSelected = viewModel::onGramPanchayatSelected
                )
                LabeledTextField(
                    label = "Village / Ward",
                    required = true,
                    placeholder = "Village / Ward",
                    value = state.villageWard,
                    error = state.errors["villageWard"],
                    onValueChange = viewModel::onVillageWardChange
                )
                LabeledTextField(
                    label = "Pin Code",
                    required = true,
                    placeholder = "6-digit pin",
                    value = state.pinCode,
                    error = state.errors["pinCode"],
                    keyboardType = KeyboardType.Number,
                    onValueChange = viewModel::onPinCodeChange
                )

                // Site Address: enlarged multi-line box (was a fixed 90.dp
                // single block) so longer addresses are easier to read/edit.
                Column {
                    RequiredLabel("Site Address")
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = state.siteAddress,
                        onValueChange = viewModel::onSiteAddressChange,
                        placeholder = { Text("Site Address") },
                        shape = RoundedCornerShape(10.dp),
                        colors = fieldColors(),
                        singleLine = false,
                        minLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp),
                        isError = state.errors["siteAddress"] != null
                    )
                    state.errors["siteAddress"]?.let { ErrorText(it) }
                }

                // Auto-fetch latitude / longitude / location from device GPS
                OutlinedButton(
                    onClick = { onFetchLocationClicked() },
                    enabled = !isFetchingLocation,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentBlue),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isFetchingLocation) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = AccentBlue,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Fetching location...")
                    } else {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = AccentBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Use Current Location")
                    }
                }

                LabeledTextField(
                    label = "Latitude",
                    required = true,
                    value = state.latitude,
                    error = state.errors["latitude"],
                    keyboardType = KeyboardType.Decimal,
                    onValueChange = viewModel::onLatitudeChange
                )
                LabeledTextField(
                    label = "Longitude",
                    required = true,
                    value = state.longitude,
                    error = state.errors["longitude"],
                    keyboardType = KeyboardType.Decimal,
                    onValueChange = viewModel::onLongitudeChange
                )
                // Location (reverse-geocoded address text): also enlarged to
                // a multi-line field so full addresses aren't cramped into
                // a single row.
                LabeledTextField(
                    label = "Location",
                    required = true,
                    value = state.location,
                    error = state.errors["location"],
                    singleLine = false,
                    minLines = 3,
                    onValueChange = viewModel::onLocationChange
                )

                Column {
                    RequiredLabel("SHG Member", required = false)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = state.shgMember,
                            onCheckedChange = viewModel::onShgMemberChange,
                            colors = CheckboxDefaults.colors(checkedColor = AccentBlue)
                        )
                        Text("Yes")
                    }
                }

                // Extra SHG details — only shown once "SHG Member" is ticked
                AnimatedVisibility(visible = state.shgMember) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        LabeledTextField(
                            label = "SHG Name",
                            required = true,
                            placeholder = "SHG Name",
                            value = state.shgName,
                            error = state.errors["shgName"],
                            onValueChange = viewModel::onshgNameChange
                        )
                        LabeledTextField(
                            label = "Member Name",
                            required = true,
                            placeholder = "Member Name",
                            value = state.memberName,
                            error = state.errors["memberName"],
                            onValueChange = viewModel::onMemberNameChange
                        )
                        LabeledTextField(
                            label = "VO Name",
                            required = true,
                            placeholder = "VO Name",
                            value = state.voName,
                            error = state.errors["voName"],
                            onValueChange = viewModel::onVoNameChange
                        )
                        LabeledTextField(
                            label = "CLF Name",
                            required = true,
                            placeholder = "CLF Name",
                            value = state.clfName,
                            error = state.errors["clfName"],
                            onValueChange = viewModel::onClfNameChange
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Footer, matching the "Powered by PCI India" branding in the reference
            Text(
                text = "Powered by PCI India",
                color = Color(0xFF9AA5B1),
                fontSize = 12.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

// ---------------------------------------------------------------------------
// SectionCard: white rounded card with a blue vertical accent bar + heading,
// matching the "Employee Details (Program BFY)" / "Customer Profile" style
// from the reference screenshot. Fields inside stack vertically with spacing.
// ---------------------------------------------------------------------------
@Composable
private fun SectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CardBg)
            .border(1.dp, BorderGrey, RoundedCornerShape(14.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(AccentBlue)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                title,
                color = AccentBlue,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
        }
        content()
    }
}

@Composable
private fun RequiredLabel(text: String, required: Boolean = true) {
    Row {
        Text(text, color = AccentBlue, fontSize = 13.sp)
        if (required) Text(" *", color = Color.Red, fontSize = 13.sp)
    }
}

@Composable
private fun ErrorText(message: String) {
    Text(message, color = Color.Red, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AccentBlue,
    unfocusedBorderColor = BorderGrey,
    focusedContainerColor = FieldBg,
    unfocusedContainerColor = FieldBg
)

// Same look as fieldColors(), but also overrides the "disabled" state colors
// so a field with enabled = false (used for DateField, see below) still
// looks like a normal active field instead of greyed out.
@Composable
private fun dateFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AccentBlue,
    unfocusedBorderColor = BorderGrey,
    focusedContainerColor = FieldBg,
    unfocusedContainerColor = FieldBg,
    disabledBorderColor = BorderGrey,
    disabledContainerColor = FieldBg,
    disabledTextColor = Color(0xFF1F2937),
    disabledPlaceholderColor = Color(0xFF9AA5B1),
    disabledTrailingIconColor = AccentBlue
)

@Composable
private fun LabeledTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    required: Boolean = true,
    placeholder: String? = null,
    error: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    singleLine: Boolean = true,          // <-- NEW: set false for multi-line fields
    minLines: Int = 1,                   // <-- NEW: used together with singleLine = false
    trailingIcon: (@Composable () -> Unit)? = null   // <-- NEW: e.g. show/hide eye icon
) {
    Column(modifier = modifier.fillMaxWidth()) {
        RequiredLabel(label, required)
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { placeholder?.let { Text(it) } },
            singleLine = singleLine,
            minLines = minLines,
            isError = error != null,
            shape = RoundedCornerShape(10.dp),
            colors = fieldColors(),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = visualTransformation,
            trailingIcon = trailingIcon,
            modifier = Modifier.fillMaxWidth()
        )
        error?.let { ErrorText(it) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    required: Boolean = true,
    error: String? = null,
    maxDateMillis: Long? = null   // <-- NEW: caps the pickable date, e.g. "18 years ago" for DOB
) {
    val context = LocalContext.current
    val calendar = Calendar.getInstance()

    val datePickerDialog = remember(maxDateMillis) {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                onValueChange("%02d/%02d/%04d".format(dayOfMonth, month + 1, year))
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).also { dialog ->
            // dialog.datePicker is the underlying android.widget.DatePicker
            // widget; capping its maxDate is what actually stops the user
            // from scrolling to a date less than 18 years ago.
            maxDateMillis?.let { dialog.datePicker.maxDate = it }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        RequiredLabel(label, required)
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickableNoRipple { datePickerDialog.show() }
        ) {
            // enabled = false so the field itself doesn't swallow the tap
            // (a readOnly field still consumes touch for cursor/focus handling,
            // which stops the Box's clickable from firing). Disabled colors
            // are overridden below so it still looks like a normal active field.
            OutlinedTextField(
                value = value,
                onValueChange = {},
                placeholder = { Text("Select Date") },
                enabled = false,
                isError = error != null,
                shape = RoundedCornerShape(10.dp),
                colors = dateFieldColors(),
                trailingIcon = { Text("▼", color = AccentBlue) },
                modifier = Modifier.fillMaxWidth()
            )
        }
        error?.let { ErrorText(it) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> ObjectDropdownField(
    label: String,
    value: T?,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    required: Boolean = true,
    placeholder: String = "",
    error: String? = null,
    enabled: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }
    val displayText = value?.let(optionLabel) ?: ""

    Column(modifier = modifier.fillMaxWidth()) {
        RequiredLabel(label, required)
        Spacer(modifier = Modifier.height(4.dp))
        ExposedDropdownMenuBox(
            expanded = expanded && enabled,
            onExpandedChange = { if (enabled) expanded = it }
        ) {
            OutlinedTextField(
                value = displayText,
                onValueChange = {},
                readOnly = true,
                enabled = enabled,
                placeholder = { if (placeholder.isNotEmpty()) Text(placeholder) },
                isError = error != null,
                shape = RoundedCornerShape(10.dp),
                colors = fieldColors(),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && enabled) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor()
            )
            ExposedDropdownMenu(expanded = expanded && enabled, onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(optionLabel(option)) },
                        onClick = {
                            onSelected(option)
                            expanded = false
                        }
                    )
                }
            }
        }
        error?.let { ErrorText(it) }
    }
}

// Clickable modifier without the ripple, used so the whole date field opens
// the picker while still looking like a normal text field.
@Composable
private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier = this.then(
    Modifier.clickable(
        indication = null,
        interactionSource = remember { MutableInteractionSource() },
        onClick = onClick
    )
)

// ---------------------------------------------------------------------------
// Location helpers — fetch a fresh device GPS fix via FusedLocationProvider,
// then reverse-geocode it into a human-readable address string.
// Requires ACCESS_FINE_LOCATION / ACCESS_COARSE_LOCATION granted by caller.
// Add to build.gradle: implementation("com.google.android.gms:play-services-location:21.3.0")
// Add to AndroidManifest.xml:
//   <uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
//   <uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
// ---------------------------------------------------------------------------
@SuppressLint("MissingPermission")
private suspend fun fetchCurrentLocation(context: android.content.Context): Location? =
    suspendCancellableCoroutine { cont ->
        val client = LocationServices.getFusedLocationProviderClient(context)
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { location ->
                if (cont.isActive) cont.resume(location)
            }
            .addOnFailureListener {
                if (cont.isActive) cont.resume(null)
            }
    }

private fun reverseGeocodeAddress(context: android.content.Context, lat: Double, lng: Double): String {
    return try {
        val geocoder = Geocoder(context, Locale.getDefault())
        @Suppress("DEPRECATION")
        val addresses = geocoder.getFromLocation(lat, lng, 1)
        addresses?.firstOrNull()?.getAddressLine(0) ?: "$lat, $lng"
    } catch (e: Exception) {
        "$lat, $lng"
    }
}