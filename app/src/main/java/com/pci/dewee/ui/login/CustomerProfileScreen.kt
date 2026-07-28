package com.pci.dewee.ui.login

import android.app.Application
import android.app.DatePickerDialog
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pci.dewee.ui.data.repositry.Repository
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerProfileScreen(
    locationRepository: Repository,
    onSaved: () -> Unit = {},
    onCancel: () -> Unit = {}
) {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val viewModel: CustomerProfileViewModel = viewModel(
        factory = CustomerProfileViewModelFactory(application, locationRepository)
    )

    val state by viewModel.uiState.collectAsState()
    val stateOptions by viewModel.states.collectAsState()
    val districtOptions by viewModel.districts.collectAsState()
    val blockOptions by viewModel.blocks.collectAsState()
    val gramPanchayatOptions by viewModel.gramPanchayats.collectAsState()

    LaunchedEffect(state.saveSuccess) {
        if (state.saveSuccess) {
            Toast.makeText(context, "Profile saved", Toast.LENGTH_SHORT).show()
            viewModel.dismissSaveSuccess()
            onSaved()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Customer Profile", fontWeight = FontWeight.Bold) })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            // Row 1: Application Date | Applicant Name | Father's/Husband's Name
            ThreeFieldRow {
                DateField(
                    label = "Application Date",
                    required = true,
                    value = state.applicationDate,
                    error = state.errors["applicationDate"],
                    onValueChange = viewModel::onApplicationDateChange,
                    modifier = it
                )
                LabeledTextField(
                    label = "Applicant Name",
                    required = true,
                    placeholder = "Applicant Name",
                    value = state.applicantName,
                    error = state.errors["applicantName"],
                    onValueChange = viewModel::onApplicantNameChange,
                    modifier = it
                )
                LabeledTextField(
                    label = "Father's / Husband's Name",
                    required = true,
                    placeholder = "Father / Husband Name",
                    value = state.fatherHusbandName,
                    error = state.errors["fatherHusbandName"],
                    onValueChange = viewModel::onFatherHusbandNameChange,
                    modifier = it
                )
            }

            // Row 2: Date of Birth | Gender
            ThreeFieldRow {
                DateField(
                    label = "Date of Birth",
                    required = true,
                    value = state.dateOfBirth,
                    error = state.errors["dateOfBirth"],
                    onValueChange = viewModel::onDateOfBirthChange,
                    modifier = it
                )
                Column(modifier = it) {
                    RequiredLabel("Gender")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = state.gender == "Male",
                            onClick = { viewModel.onGenderChange("Male") }
                        )
                        Text("Male", modifier = Modifier.padding(end = 12.dp))
                        RadioButton(
                            selected = state.gender == "Female",
                            onClick = { viewModel.onGenderChange("Female") }
                        )
                        Text("Female")
                    }
                    state.errors["gender"]?.let { msg -> ErrorText(msg) }
                }
                Spacer(modifier = it)
            }

            // Row 3: Aadhaar | PAN (optional) | Mobile
            ThreeFieldRow {
                LabeledTextField(
                    label = "Aadhaar Number",
                    required = true,
                    placeholder = "12-digit Aadhaar",
                    value = state.aadhaarNumber,
                    error = state.errors["aadhaarNumber"],
                    keyboardType = KeyboardType.Number,
                    onValueChange = viewModel::onAadhaarNumberChange,
                    modifier = it
                )
                LabeledTextField(
                    label = "PAN Number (Optional)",
                    required = false,
                    placeholder = "Optional",
                    value = state.panNumber,
                    onValueChange = viewModel::onPanNumberChange,
                    modifier = it
                )
                LabeledTextField(
                    label = "Mobile Number",
                    required = true,
                    placeholder = "10-digit mobile",
                    value = state.mobileNumber,
                    error = state.errors["mobileNumber"],
                    keyboardType = KeyboardType.Phone,
                    onValueChange = viewModel::onMobileNumberChange,
                    modifier = it
                )
            }

            // Row 4: Alternate Mobile | Email | Registered in PMSGY
            ThreeFieldRow {
                LabeledTextField(
                    label = "Alternate Mobile Number",
                    required = false,
                    placeholder = "10-digit alternate",
                    value = state.alternateMobileNumber,
                    keyboardType = KeyboardType.Phone,
                    onValueChange = viewModel::onAlternateMobileNumberChange,
                    modifier = it
                )
                LabeledTextField(
                    label = "Email ID",
                    required = true,
                    placeholder = "Email",
                    value = state.emailId,
                    error = state.errors["emailId"],
                    keyboardType = KeyboardType.Email,
                    onValueChange = viewModel::onEmailIdChange,
                    modifier = it
                )
                Column(modifier = it) {
                    RequiredLabel("Registered in PMSGY")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = state.registeredInPmsgy,
                            onCheckedChange = viewModel::onRegisteredInPmsgyChange
                        )
                        Text("Yes")
                    }
                }
            }

            // Row 5: State | District | Block — cascading, sourced from your existing Repository
            ThreeFieldRow {
                ObjectDropdownField(
                    label = "State",
                    required = true,
                    value = state.state,
                    options = stateOptions,
                    optionLabel = { it.StateName },
                    error = state.errors["state"],
                    onSelected = viewModel::onStateSelected,
                    modifier = it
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
                    onSelected = viewModel::onDistrictSelected,
                    modifier = it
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
                    onSelected = viewModel::onBlockSelected,
                    modifier = it
                )
            }

            // Row 6: Gram Panchayat | Village/Ward | Pin Code
            ThreeFieldRow {
                ObjectDropdownField(
                    label = "Gram Panchayat",
                    required = true,
                    value = state.gramPanchayat,
                    placeholder = "Select",
                    options = gramPanchayatOptions,
                    optionLabel = { it.GPName },
                    enabled = state.block != null,
                    error = state.errors["gramPanchayat"],
                    onSelected = viewModel::onGramPanchayatSelected,
                    modifier = it
                )
                LabeledTextField(
                    label = "Village / Ward",
                    required = true,
                    placeholder = "Village / Ward",
                    value = state.villageWard,
                    error = state.errors["villageWard"],
                    onValueChange = viewModel::onVillageWardChange,
                    modifier = it
                )
                LabeledTextField(
                    label = "Pin Code",
                    required = true,
                    placeholder = "6-digit pin",
                    value = state.pinCode,
                    error = state.errors["pinCode"],
                    keyboardType = KeyboardType.Number,
                    onValueChange = viewModel::onPinCodeChange,
                    modifier = it
                )
            }

            // Site Address (full width, multiline)
            Column {
                RequiredLabel("Site Address")
                OutlinedTextField(
                    value = state.siteAddress,
                    onValueChange = viewModel::onSiteAddressChange,
                    placeholder = { Text("Site Address") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(90.dp),
                    isError = state.errors["siteAddress"] != null
                )
                state.errors["siteAddress"]?.let { ErrorText(it) }
            }

            // Row 7: Latitude | Longitude | Location
            ThreeFieldRow {
                LabeledTextField(
                    label = "Latitude",
                    required = true,
                    value = state.latitude,
                    error = state.errors["latitude"],
                    keyboardType = KeyboardType.Decimal,
                    onValueChange = viewModel::onLatitudeChange,
                    modifier = it
                )
                LabeledTextField(
                    label = "Longitude",
                    required = true,
                    value = state.longitude,
                    error = state.errors["longitude"],
                    keyboardType = KeyboardType.Decimal,
                    onValueChange = viewModel::onLongitudeChange,
                    modifier = it
                )
                LabeledTextField(
                    label = "Location",
                    required = true,
                    value = state.location,
                    error = state.errors["location"],
                    onValueChange = viewModel::onLocationChange,
                    modifier = it
                )
            }

            // SHG Member
            Column {
                Text("SHG Member", color = Color(0xFF1976D2), fontSize = 13.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = state.shgMember, onCheckedChange = viewModel::onShgMemberChange)
                    Text("Yes")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Save / Cancel buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(
                    onClick = {
                        viewModel.onCancelClicked()
                        onCancel()
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF6C00))
                ) {
                    Text("Cancel")
                }
                Spacer(modifier = Modifier.width(12.dp))
                Button(
                    onClick = { viewModel.onSaveClicked() },
                    enabled = !state.isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF43A047))
                ) {
                    if (state.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("SAVE")
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Layout helper: lays up to three fields out side by side (as in the
// reference design), each with equal weight and a gap between them.
// Usage: ThreeFieldRow { modifier -> FieldA(...modifier); FieldB(...modifier) }
// ---------------------------------------------------------------------------
@Composable
private fun ThreeFieldRow(content: @Composable RowScope.(Modifier) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        content(Modifier.weight(1f))
    }
}

@Composable
private fun RequiredLabel(text: String, required: Boolean = true) {
    Row {
        Text(text, color = Color(0xFF1976D2), fontSize = 13.sp)
        if (required) Text(" *", color = Color.Red, fontSize = 13.sp)
    }
}

@Composable
private fun ErrorText(message: String) {
    Text(message, color = Color.Red, fontSize = 11.sp)
}

@Composable
private fun LabeledTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    required: Boolean = true,
    placeholder: String? = null,
    error: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    Column(modifier = modifier) {
        RequiredLabel(label, required)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { placeholder?.let { Text(it) } },
            singleLine = true,
            isError = error != null,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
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

    Column(modifier = modifier) {
        RequiredLabel(label, required)
        OutlinedTextField(
            value = value,
            onValueChange = {},
            placeholder = { Text("Select Date") },
            readOnly = true,
            isError = error != null,
            trailingIcon = { Text("▼") },
            modifier = Modifier
                .fillMaxWidth()
                .clickableNoRipple { datePicker.show() }
        )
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

    Column(modifier = modifier) {
        RequiredLabel(label, required)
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