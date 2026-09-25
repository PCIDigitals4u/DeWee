package com.pci.dewee_bihar.ui.login

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pci.dewee_bihar.ui.data.db.CustomerProfileEntity
import com.pci.dewee_bihar.ui.data.db.PMSuryaGharEntity
import com.pci.dewee_bihar.ui.data.repositry.Repository
import java.io.File

// ---------------------------------------------------------------------------
// Design tokens — reuses the same blue/table look as the Verification
// Details section so this reads as part of the same app.
// ---------------------------------------------------------------------------
private val AccentBlue = Color(0xFF1976D2)
private val HeaderBand = Color(0xFF5B7FA6)   // the slate-blue "PM Surya Ghar Details" band
private val FieldBg = Color(0xFFF7F9FC)
private val CardBg = Color(0xFFFFFFFF)
private val BorderGrey = Color(0xFFE3E7ED)
private val TableBorder = Color(0xFFD6DBE3)
private val TableLabelBg = Color(0xFFF7F8FA)
private val TableLabelText = Color(0xFF54627A)
private val RequiredRed = Color(0xFFE53935)
private val SaveGreen = Color(0xFF3E9142)
private val CancelOrange = Color(0xFFEF6C00)
private val ApprovedBannerBg = Color(0xFFE7F5EA)
private val ApprovedBannerText = Color(0xFF2E7D32)
private val SummaryBg = Color(0xFFEAF1FA)

private const val MAX_DOC_SIZE_BYTES = 1L * 1024 * 1024 // 1 MB, matches "Maximum size 1 MB" in the reference

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PMSuryaGharFormScreen(
    locationRepository: Repository,
    profile: CustomerProfileEntity,
    existing: PMSuryaGharEntity? = null,   // pass an existing record to edit it
    onBack: () -> Unit = {},
    onSaved: () -> Unit = {},
    onCancel: () -> Unit = {}
) {
    val context = LocalContext.current
    val application = context.applicationContext as Application

    val viewModel: PMSuryaGharFormViewModel = viewModel(
        factory = PMSuryaGharFormViewModel.Factory(application, locationRepository)
    )

    LaunchedEffect(profile.uuid, existing?.uuid) {
        viewModel.initialize(profile, existing)
    }

    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(state.saveSuccess) {
        if (state.saveSuccess) {
            Toast.makeText(context, "PM Surya Ghar details saved", Toast.LENGTH_SHORT).show()
            viewModel.consumeSaveSuccess()
            onSaved()
            onBack()
        }
    }

    // ---- Document pickers: PDF only, max 1 MB, copied into app storage ----
    val combinedDocLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            handlePickedPdf(context, it) { path, name -> viewModel.onCombinedDocumentPicked(path, name) }
        }
    }
    val jeevikaIdLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            handlePickedPdf(context, it) { path, name -> viewModel.onJeevikaIdPicked(path, name) }
        }
    }

    Scaffold(
        containerColor = FieldBg,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        if (existing != null) "Update PM Surya Ghar Details" else "Add PM Surya Ghar Details",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = AccentBlue)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = CardBg,
                    titleContentColor = Color(0xFF1F2937)
                )
            )
        },
        bottomBar = {
            Surface(color = CardBg, shadowElevation = 8.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { onCancel(); onBack() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CancelOrange)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = { viewModel.onSaveClicked() },
                        enabled = !state.isSaving,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SaveGreen)
                    ) {
                        if (state.isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text(if (existing != null) "UPDATE" else "SAVE", fontWeight = FontWeight.Bold)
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

            // -----------------------------------------------------------
            // Applicant / Verification Summary
            // -----------------------------------------------------------
            Column {
                SectionTitle("Applicant / Verification Summary")
                Spacer(modifier = Modifier.height(8.dp))

                if (state.summary.status != "Pending") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(ApprovedBannerBg)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = ApprovedBannerText, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "This record is ${state.summary.status}.",
                            color = ApprovedBannerText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(SummaryBg)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SummaryLine("Applicant No", state.summary.applicantNo)
                    SummaryLine("Applicant", state.summary.applicantName)
                    SummaryLine(
                        "Recommended",
                        when (state.summary.recommended) {
                            true -> "Yes"
                            false -> "No"
                            null -> "—"
                        }
                    )
                    SummaryLine("Verification Date", state.summary.verificationDate)
                    SummaryLine("Status", state.summary.status)
                }
            }

            // -----------------------------------------------------------
            // PM Surya Ghar Details
            // -----------------------------------------------------------
            Column {
                SectionTitle("PM Surya Ghar Details")
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, TableBorder, RoundedCornerShape(8.dp))
                        .background(CardBg)
                ) {
                    TableHeaderBand("PM Surya Ghar Details")

                    TableTextRow(
                        label = "Date of Registration",
                        required = true,
                        value = state.registrationDate,
                        placeholder = "dd/mm/yyyy",
                        error = state.errors["registrationDate"],
                        onValueChange = viewModel::onRegistrationDateChange
                    )
                    TableDivider()
                    TableTextRow(
                        label = "PM Surya Ghar Registration ID",
                        required = true,
                        value = state.pmSuryaGharRegistrationId,
                        error = state.errors["pmSuryaGharRegistrationId"],
                        onValueChange = viewModel::onPmSuryaGharRegistrationIdChange
                    )
                    TableDivider()
                    TableTextRow(
                        label = "Consumer Number",
                        required = true,
                        value = state.consumerNumber,
                        error = state.errors["consumerNumber"],
                        onValueChange = viewModel::onConsumerNumberChange
                    )
                    TableDivider()
                    TableTextRow(
                        label = "Electricity Distribution Company (DISCOM)",
                        required = true,
                        value = state.discomName,
                        error = state.errors["discomName"],
                        onValueChange = viewModel::onDiscomNameChange
                    )
                    TableDivider()
                    TableTextRow(
                        label = "Consumer Name (As per Electricity Bill)",
                        required = true,
                        value = state.consumerName,
                        error = state.errors["consumerName"],
                        onValueChange = viewModel::onConsumerNameChange
                    )
                    TableDivider()
                    TableTextRow(
                        label = "Sanctioned Load",
                        required = false,
                        value = state.sanctionedLoad,
                        suffix = "kW",
                        keyboardType = KeyboardType.Decimal,
                        onValueChange = viewModel::onSanctionedLoadChange
                    )
                    TableDivider()
                    TableTextRow(
                        label = "Proposed Solar Capacity",
                        required = false,
                        value = state.proposedSolarCapacity,
                        suffix = "kW",
                        keyboardType = KeyboardType.Decimal,
                        onValueChange = viewModel::onProposedSolarCapacityChange
                    )
                    TableDivider()
                    TableRadioRow(
                        label = "Electricity Meter Type",
                        required = true,
                        options = listOf("Single phase", "Double phase", "Three phase"),
                        selected = state.electricityMeterType,
                        onSelected = viewModel::onElectricityMeterTypeChange,
                        error = state.errors["electricityMeterType"]
                    )
                    TableDivider()
                    TableRadioRow(
                        label = "Roof Type",
                        required = true,
                        options = listOf("RCC", "Tin Shed"),
                        selected = state.roofType,
                        onSelected = viewModel::onRoofTypeChange,
                        error = state.errors["roofType"]
                    )
                    TableDivider()
                    TableTextAreaRow(
                        label = "Remarks",
                        required = false,
                        value = state.remarks,
                        onValueChange = viewModel::onRemarksChange
                    )
                }
            }

            // -----------------------------------------------------------
            // Approval Details
            // -----------------------------------------------------------
            Column {
                SectionTitle("Approval Details")
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, TableBorder, RoundedCornerShape(8.dp))
                        .background(CardBg)
                ) {
                    TableHeaderBand("PM Surya Ghar Approval")

                    TableRadioRow(
                        label = "Decision",
                        required = true,
                        options = listOf("Approve", "Reject"),
                        selected = when (state.decisionApproved) {
                            true -> "Approve"
                            false -> "Reject"
                            null -> ""
                        },
                        onSelected = { viewModel.onDecisionChange(it == "Approve") },
                        error = state.errors["decisionApproved"]
                    )
                    TableDivider()
                    TableFileRow(
                        label = "Aadhaar, Electricity Bill and Bank A/c Details",
                        required = true,
                        hint = "PDF only. Maximum size 1 MB.",
                        fileName = state.combinedDocumentName,
                        error = state.errors["combinedDocumentPath"],
                        onChooseFile = { combinedDocLauncher.launch(arrayOf("application/pdf")) }
                    )
                    TableDivider()
                    TableFileRow(
                        label = "Jeevika ID Document",
                        required = true,
                        hint = "PDF only. Maximum size 1 MB. Mandatory.",
                        fileName = state.jeevikaIdName,
                        error = state.errors["jeevikaIdPath"],
                        onChooseFile = { jeevikaIdLauncher.launch(arrayOf("application/pdf")) }
                    )
                    TableDivider()
                    TableTextAreaRow(
                        label = "Approval Remarks",
                        required = true,
                        value = state.approvalRemarks,
                        error = state.errors["approvalRemarks"],
                        onValueChange = viewModel::onApprovalRemarksChange
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// Copies a picked PDF into app-private storage, enforcing type + 1 MB limit.
// Returns nothing directly — reports the result via onPicked or a Toast.
// ---------------------------------------------------------------------------
private fun handlePickedPdf(
    context: Context,
    uri: Uri,
    onPicked: (path: String, displayName: String) -> Unit
) {
    val resolver = context.contentResolver

    val displayName = resolver.query(uri, null, null, null, null)?.use { cursor ->
        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (cursor.moveToFirst() && nameIndex >= 0) cursor.getString(nameIndex) else null
    } ?: uri.lastPathSegment ?: "document.pdf"

    if (!displayName.lowercase().endsWith(".pdf")) {
        Toast.makeText(context, "Only PDF files are allowed", Toast.LENGTH_SHORT).show()
        return
    }

    val sizeBytes = resolver.query(uri, null, null, null, null)?.use { cursor ->
        val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
        if (cursor.moveToFirst() && sizeIndex >= 0) cursor.getLong(sizeIndex) else null
    }
    if (sizeBytes != null && sizeBytes > MAX_DOC_SIZE_BYTES) {
        Toast.makeText(context, "File must be 1 MB or smaller", Toast.LENGTH_SHORT).show()
        return
    }

    try {
        val docsDir = File(context.filesDir, "pm_surya_ghar_docs").apply { mkdirs() }
        val destFile = File(docsDir, "${System.currentTimeMillis()}_$displayName")

        resolver.openInputStream(uri)?.use { input ->
            destFile.outputStream().use { output -> input.copyTo(output) }
        }

        // Enforce the size limit again on the copied file in case the
        // content provider didn't report OpenableColumns.SIZE up front.
        if (destFile.length() > MAX_DOC_SIZE_BYTES) {
            destFile.delete()
            Toast.makeText(context, "File must be 1 MB or smaller", Toast.LENGTH_SHORT).show()
            return
        }

        onPicked(destFile.absolutePath, displayName)
    } catch (e: Exception) {
        Toast.makeText(context, "Couldn't read file: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

// ---------------------------------------------------------------------------
// Reusable table pieces
// ---------------------------------------------------------------------------

@Composable
private fun SectionTitle(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(AccentBlue)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text, color = AccentBlue, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            "$label: ",
            color = TableLabelText,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            value.ifBlank { "—" },
            color = Color(0xFF1F2937),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun TableHeaderBand(title: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(HeaderBand)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun TableDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(TableBorder))
}

@Composable
private fun TableRowLabel(label: String, required: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .background(TableLabelBg)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row {
            Text(label, color = TableLabelText, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            if (required) Text(" *", color = RequiredRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TableTextRow(
    label: String,
    required: Boolean,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String? = null,
    suffix: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    error: String? = null
) {
    Row(modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
        TableRowLabel(label, required, modifier = Modifier.weight(0.42f))
        Column(
            modifier = Modifier
                .weight(0.58f)
                .padding(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    placeholder = { placeholder?.let { Text(it, fontSize = 13.sp) } },
                    singleLine = true,
                    isError = error != null,
                    shape = RoundedCornerShape(6.dp),
                    colors = plainFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                    modifier = Modifier.weight(1f)
                )
                suffix?.let {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(it, color = TableLabelText, fontSize = 12.sp)
                }
            }
            error?.let { Text(it, color = RequiredRed, fontSize = 10.sp, modifier = Modifier.padding(top = 2.dp)) }
        }
    }
}

@Composable
private fun TableTextAreaRow(
    label: String,
    required: Boolean,
    value: String,
    onValueChange: (String) -> Unit,
    error: String? = null
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        TableRowLabel(label, required, modifier = Modifier.weight(0.42f))
        Column(
            modifier = Modifier
                .weight(0.58f)
                .padding(10.dp)
        ) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                minLines = 3,
                isError = error != null,
                shape = RoundedCornerShape(6.dp),
                colors = plainFieldColors(),
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                modifier = Modifier.fillMaxWidth()
            )
            error?.let { Text(it, color = RequiredRed, fontSize = 10.sp, modifier = Modifier.padding(top = 2.dp)) }
        }
    }
}

@Composable
private fun TableRadioRow(
    label: String,
    required: Boolean,
    options: List<String>,
    selected: String,
    onSelected: (String) -> Unit,
    error: String? = null
) {
    Row(modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
        TableRowLabel(label, required, modifier = Modifier.weight(0.42f))
        Column(
            modifier = Modifier
                .weight(0.58f)
                .padding(horizontal = 4.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                options.forEach { option ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        RadioButton(
                            selected = selected == option,
                            onClick = { onSelected(option) },
                            colors = RadioButtonDefaults.colors(selectedColor = AccentBlue),
                            modifier = Modifier.size(30.dp)
                        )
                        Text(option, fontSize = 12.sp, color = Color(0xFF1F2937))
                    }
                }
            }
            error?.let { Text(it, color = RequiredRed, fontSize = 10.sp) }
        }
    }
}

@Composable
private fun TableFileRow(
    label: String,
    required: Boolean,
    hint: String,
    fileName: String?,
    onChooseFile: () -> Unit,
    error: String? = null
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        TableRowLabel(label, required, modifier = Modifier.weight(0.42f))
        Column(
            modifier = Modifier
                .weight(0.58f)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = onChooseFile,
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentBlue)
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Choose file", fontSize = 12.sp)
                }
            }
            Text(hint, color = TableLabelText, fontSize = 10.sp)
            if (!fileName.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Description, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(fileName, fontSize = 11.sp, color = AccentBlue, fontWeight = FontWeight.Medium)
                }
            } else {
                Text("No file chosen", fontSize = 11.sp, color = TableLabelText)
            }
            error?.let { Text(it, color = RequiredRed, fontSize = 10.sp) }
        }
    }
}

@Composable
private fun plainFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AccentBlue,
    unfocusedBorderColor = BorderGrey,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White
)