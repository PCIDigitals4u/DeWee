package com.pci.dewee_bihar.ui.login

import android.app.Application
import android.app.DatePickerDialog
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pci.dewee_bihar.ui.data.db.CustomerProfileEntity
import com.pci.dewee_bihar.ui.data.repositry.Repository
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// ---------------------------------------------------------------------------
// Design tokens — reuses the same blue/table look as the Verification
// Details section so this reads as part of the same app.
// ---------------------------------------------------------------------------
private val AccentBlue = Color(0xFF1976D2)
private val HeaderBand = Color(0xFF5B7FA6)   // the slate-blue "PM Surya Ghar Details" band
private val FieldBg = Color(0xFFF7F9FC)
private val CardBg = Color(0xFFFFFFFF)
private val BorderGrey = Color(0xFFD5DAE2)
private val TableBorder = Color(0xFFD6DBE3)
private val TableLabelBg = Color(0xFFF3F5F9)
private val TableLabelText = Color(0xFF54627A)
private val InputText = Color(0xFF1F2937)
private val HintText = Color(0xFF9AA5B1)
private val ReadOnlyBg = Color(0xFFE9ECEF)
private val RequiredRed = Color(0xFFE53935)
private val SaveGreen = Color(0xFF3E9142)
private val CancelOrange = Color(0xFFEF6C00)
private val ApprovedBannerBg = Color(0xFFE7F5EA)
private val ApprovedBannerText = Color(0xFF2E7D32)
private val SummaryBg = Color(0xFFEAF1FA)

private const val MAX_DOC_SIZE_BYTES = 1L * 1024 * 1024 // 1 MB, matches "Maximum size 1 MB" in the reference

// Share of the table width taken by the grey label column.
private const val LABEL_WEIGHT = 0.40f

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

    // ---- Document pickers: max 1 MB each, copied into app storage ----
    // Aadhaar/Bill/Bank combined document: PDF only.
    val combinedDocLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            handlePickedFile(context, it, allowImages = false) { path, name ->
                viewModel.onCombinedDocumentPicked(path, name)
            }
        }
    }
    // Jeevika ID document: PDF or image (jpg/jpeg/png).
    val jeevikaIdLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            handlePickedFile(context, it, allowImages = true) { path, name ->
                viewModel.onJeevikaIdPicked(path, name)
            }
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

                    // Date picker (dd/MM/yyyy). Defaults to today for a new
                    // record but the user can change it, same as the other
                    // date fields elsewhere in the app.
                    TableDatePickerRow(
                        label = "Date of Registration",
                        required = true,
                        value = state.registrationDate,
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
                        hint = "PDF or image only. Maximum size 1 MB. Mandatory.",
                        fileName = state.jeevikaIdName,
                        error = state.errors["jeevikaIdPath"],
                        onChooseFile = { jeevikaIdLauncher.launch(arrayOf("application/pdf", "image/*")) }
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
// Copies a picked file into app-private storage, enforcing type + 1 MB
// limit. PDF is always allowed; images (jpg/jpeg/png) are allowed only when
// allowImages = true (used for the Jeevika ID row, which accepts either).
// Returns nothing directly — reports the result via onPicked or a Toast.
// ---------------------------------------------------------------------------
private val IMAGE_EXTENSIONS = listOf(".jpg", ".jpeg", ".png")

private fun handlePickedFile(
    context: Context,
    uri: Uri,
    allowImages: Boolean,
    onPicked: (path: String, displayName: String) -> Unit
) {
    val resolver = context.contentResolver

    val displayName = resolver.query(uri, null, null, null, null)?.use { cursor ->
        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (cursor.moveToFirst() && nameIndex >= 0) cursor.getString(nameIndex) else null
    } ?: uri.lastPathSegment ?: "document.pdf"

    val lowerName = displayName.lowercase()
    val isPdf = lowerName.endsWith(".pdf")
    val isImage = allowImages && IMAGE_EXTENSIONS.any { lowerName.endsWith(it) }
    if (!isPdf && !isImage) {
        val message = if (allowImages) "Only PDF or image files are allowed" else "Only PDF files are allowed"
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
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
            color = InputText,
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

/**
 * One table row: grey label column on the left, content on the right.
 *
 * The grey label background and the vertical divider are drawn behind the
 * whole row (drawBehind), so the label column always fills the row's full
 * height no matter how tall the right-hand content is — no intrinsic
 * measurement needed. The required asterisk sits inline with the label text
 * (single AnnotatedString) instead of drifting to the edge of the cell.
 */
@Composable
private fun TableRow(
    label: String,
    required: Boolean,
    content: @Composable ColumnScope.() -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val labelWidth = size.width * LABEL_WEIGHT
                drawRect(color = TableLabelBg, size = Size(labelWidth, size.height))
                drawLine(
                    color = TableBorder,
                    start = Offset(labelWidth, 0f),
                    end = Offset(labelWidth, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = buildAnnotatedString {
                append(label)
                if (required) {
                    withStyle(SpanStyle(color = RequiredRed, fontWeight = FontWeight.Bold)) { append(" *") }
                }
            },
            color = TableLabelText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .weight(LABEL_WEIGHT)
                .padding(horizontal = 12.dp, vertical = 12.dp)
        )
        Column(
            modifier = Modifier
                .weight(1f - LABEL_WEIGHT)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            content = content
        )
    }
}

/**
 * Compact text input (40dp single-line) — replaces the 56dp Material
 * OutlinedTextField, which made every row far taller than the reference.
 */
@Composable
private fun CompactField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    readOnly: Boolean = false,
    isError: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    val shape = RoundedCornerShape(6.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        readOnly = readOnly,
        singleLine = singleLine,
        textStyle = TextStyle(fontSize = 13.sp, color = InputText),
        cursorBrush = SolidColor(AccentBlue),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier,
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (singleLine) 40.dp else 88.dp)
                    .clip(shape)
                    .background(if (readOnly) ReadOnlyBg else Color.White)
                    .border(1.dp, if (isError) RequiredRed else BorderGrey, shape)
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
            ) {
                innerTextField()
            }
        }
    )
}

@Composable
private fun ErrorLine(error: String?) {
    error?.let { Text(it, color = RequiredRed, fontSize = 10.sp, modifier = Modifier.padding(top = 2.dp)) }
}

@Composable
private fun TableDatePickerRow(
    label: String,
    required: Boolean,
    value: String,               // dd/MM/yyyy
    onValueChange: (String) -> Unit,
    error: String? = null
) {
    val context = LocalContext.current
    val formatter = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }

    val dialog = remember(value) {
        val calendar = Calendar.getInstance()
        runCatching { formatter.parse(value) }.getOrNull()?.let { calendar.time = it }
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

    TableRow(label, required) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.White)
                .border(1.dp, if (error != null) RequiredRed else BorderGrey, RoundedCornerShape(6.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { dialog.show() }
                .padding(horizontal = 10.dp, vertical = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = value.ifBlank { "Select date" },
                color = if (value.isBlank()) HintText else InputText,
                fontSize = 13.sp
            )
        }
        ErrorLine(error)
    }
}

@Composable
private fun TableTextRow(
    label: String,
    required: Boolean,
    value: String,
    onValueChange: (String) -> Unit,
    suffix: String? = null,
    readOnly: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    error: String? = null
) {
    TableRow(label, required) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CompactField(
                value = value,
                onValueChange = onValueChange,
                readOnly = readOnly,
                isError = error != null,
                keyboardType = keyboardType,
                modifier = Modifier.weight(1f)
            )
            suffix?.let {
                Spacer(modifier = Modifier.width(6.dp))
                Text(it, color = TableLabelText, fontSize = 12.sp)
            }
        }
        ErrorLine(error)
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
    TableRow(label, required) {
        CompactField(
            value = value,
            onValueChange = onValueChange,
            singleLine = false,
            isError = error != null,
            modifier = Modifier.fillMaxWidth()
        )
        ErrorLine(error)
    }
}

/**
 * Radio group that wraps onto a second line when the options don't fit
 * (e.g. "Single phase / Double phase / Three phase" on a narrow phone),
 * instead of squeezing the last option into a vertical strip.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TableRadioRow(
    label: String,
    required: Boolean,
    options: List<String>,
    selected: String,
    onSelected: (String) -> Unit,
    error: String? = null
) {
    TableRow(label, required) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            options.forEach { option ->
                RadioOption(
                    text = option,
                    selected = selected == option,
                    onClick = { onSelected(option) }
                )
            }
        }
        ErrorLine(error)
    }
}

@Composable
private fun RadioOption(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = null,   // the whole row (radio + text) is the tap target
            colors = RadioButtonDefaults.colors(selectedColor = AccentBlue),
            modifier = Modifier.padding(6.dp)
        )
        Text(text, fontSize = 12.sp, color = InputText)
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
    TableRow(label, required) {
        OutlinedButton(
            onClick = onChooseFile,
            shape = RoundedCornerShape(6.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentBlue),
            modifier = Modifier.heightIn(min = 36.dp)
        ) {
            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Choose file", fontSize = 12.sp)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(hint, color = TableLabelText, fontSize = 10.sp)
        Spacer(modifier = Modifier.height(2.dp))
        if (!fileName.isNullOrBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Description, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(fileName, fontSize = 11.sp, color = AccentBlue, fontWeight = FontWeight.Medium)
            }
        } else {
            Text("No file chosen", fontSize = 11.sp, color = HintText)
        }
        ErrorLine(error)
    }
}