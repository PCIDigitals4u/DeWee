package com.pci.dewee_bihar.ui.login

import android.app.Application
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pci.dewee_bihar.ui.data.db.CustomerProfileEntity
import com.pci.dewee_bihar.ui.data.repositry.Repository
import com.pci.dewee_bihar.ui.login.InstallationFormViewModel.Companion.KEY_ADVANCE
import com.pci.dewee_bihar.ui.login.InstallationFormViewModel.Companion.KEY_BRAND
import com.pci.dewee_bihar.ui.login.InstallationFormViewModel.Companion.KEY_CAPACITY
import com.pci.dewee_bihar.ui.login.InstallationFormViewModel.Companion.KEY_DATE
import com.pci.dewee_bihar.ui.login.InstallationFormViewModel.Companion.KEY_DUES
import com.pci.dewee_bihar.ui.login.InstallationFormViewModel.Companion.KEY_DURATION
import com.pci.dewee_bihar.ui.login.InstallationFormViewModel.Companion.KEY_EMI
import com.pci.dewee_bihar.ui.login.InstallationFormViewModel.Companion.KEY_IMAGE
import java.util.Calendar
import java.util.TimeZone

private val Teal = Color(0xFF0F6B5C)
private val PaperBg = Color(0xFFF6F4EF)
private val CardBg = Color(0xFFFFFFFF)
private val HairlineGrey = Color(0xFFE7E3D8)
private val InkText = Color(0xFF262420)
private val SubInkText = Color(0xFF6F6A60)
private val MutedText = Color(0xFFA39D8F)
private val DangerRed = Color(0xFFB3413A)
private val SummaryBg = Color(0xFFE3F1EA)
private val SyncedGreen = Color(0xFF3D7A4C)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstallationFormScreenBihar(
    locationRepository: Repository,
    profile: CustomerProfileEntity,
    pmRecord: PMSuryaGharEntity,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val application = context.applicationContext as Application

    // Har baar form khulne par naya ViewModel (warna pehle profile ka state dusre profile me aa jayega)
    val vmKey = rememberSaveable { "installation_${profile.uuid}_${System.nanoTime()}" }
    val viewModel: InstallationFormViewModel = viewModel(
        key = vmKey,
        factory = InstallationFormViewModel.Factory(application, locationRepository, profile, pmRecord)
    )
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showDatePicker by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        viewModel.onImagePicked(uri)
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    LaunchedEffect(state.saveSuccess) {
        if (state.saveSuccess) {
            Toast.makeText(context, "Installation details saved", Toast.LENGTH_SHORT).show()
            onBack()
        }
    }

    // ---------------- Date picker dialog (max = today) ----------------
    if (showDatePicker) {
        // DatePicker UTC millis use karta hai, isliye aaj ki local date ko UTC midnight me convert karte hain
        val todayUtcMillis = remember {
            val local = Calendar.getInstance()
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(
                    local.get(Calendar.YEAR),
                    local.get(Calendar.MONTH),
                    local.get(Calendar.DAY_OF_MONTH)
                )
            }.timeInMillis
        }
        val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }

        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = todayUtcMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    utcTimeMillis <= todayUtcMillis

                override fun isSelectableYear(year: Int): Boolean = year <= currentYear
            }
        )

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        viewModel.onDateSelected(millis)
                    }
                    showDatePicker = false
                }) { Text("OK", color = Teal, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = SubInkText)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Scaffold(
        containerColor = PaperBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Installation details", fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Teal, titleContentColor = Color.White)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ---------------- Applicant / approval summary ----------------
            SectionTitle("Applicant / Approval summary")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SummaryBg)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SummaryLine("Applicant", profile.ApplicantName)
                SummaryLine("Mobile", maskMobileNumberJeevika(profile.MobileNumber))
                SummaryLine("PM Reg. ID", pmRecord.PMSuryaGharRegistrationID.toString())
                SummaryLine("Status", if (pmRecord.IsApproved) "Approved" else "Rejected", valueColor = SyncedGreen)
            }

            // ---------------- Form ----------------
            SectionTitle("Installation capacity")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardBg)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                FieldBlock(label = "Date of Installation", required = true, error = state.errors[KEY_DATE]) {
                    // Disabled TextField click nahi leta, isliye Box par clickable lagaya hai
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showDatePicker = true }
                    ) {
                        OutlinedTextField(
                            value = state.dateOfInstallation,
                            onValueChange = {},
                            readOnly = true,
                            enabled = false,
                            singleLine = true,
                            placeholder = { Text("dd-MMM-yyyy", fontSize = 13.sp, color = MutedText) },
                            trailingIcon = {
                                Icon(Icons.Filled.DateRange, contentDescription = "Pick date", tint = Teal)
                            },
                            isError = state.errors.containsKey(KEY_DATE),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledContainerColor = CardBg,
                                disabledTextColor = InkText,
                                disabledBorderColor = if (state.errors.containsKey(KEY_DATE)) DangerRed else HairlineGrey,
                                disabledPlaceholderColor = MutedText,
                                disabledTrailingIconColor = Teal
                            )
                        )
                    }
                }

                FieldBlock(label = "Brand Name", required = true, error = state.errors[KEY_BRAND]) {
                    AppTextField(
                        value = state.brandName,
                        onChange = viewModel::onBrandChange,
                        placeholder = "Enter Brand Name",
                        isError = state.errors.containsKey(KEY_BRAND)
                    )
                }

                FieldBlock(label = "Total Installed Capacity", required = true, error = state.errors[KEY_CAPACITY]) {
                    AppTextField(
                        value = state.totalCapacity,
                        onChange = viewModel::onCapacityChange,
                        placeholder = "0.00",
                        keyboardType = KeyboardType.Decimal,
                        suffix = "kW",
                        isError = state.errors.containsKey(KEY_CAPACITY),

                    )
                }

                FieldBlock(label = "Advance Payment", error = state.errors[KEY_ADVANCE]) {
                    AppTextField(
                        value = state.advancePayment,
                        onChange = viewModel::onAdvanceChange,
                        placeholder = "0.00",
                        keyboardType = KeyboardType.Decimal,
                        suffix = "Rs.",
                        isError = state.errors.containsKey(KEY_ADVANCE)
                    )
                }

                FieldBlock(label = "Dues Amount", error = state.errors[KEY_DUES]) {
                    AppTextField(
                        value = state.duesAmount,
                        onChange = viewModel::onDuesChange,
                        placeholder = "0.00",
                        keyboardType = KeyboardType.Decimal,
                        suffix = "Rs.",
                        isError = state.errors.containsKey(KEY_DUES)
                    )
                }

                // Sirf digits, max 3 length
                FieldBlock(label = "Repayment Duration in month", error = state.errors[KEY_DURATION]) {
                    AppTextField(
                        value = state.repaymentDuration,
                        onChange = { input ->
                            viewModel.onDurationChange(input.filter { it.isDigit() }.take(3))
                        },
                        placeholder = "e.g. 12",
                        keyboardType = KeyboardType.Number,
                        suffix = "months",
                        isError = state.errors.containsKey(KEY_DURATION)
                    )
                }

                FieldBlock(label = "EMI Amount", error = state.errors[KEY_EMI]) {
                    AppTextField(
                        value = state.emiAmount,
                        onChange = viewModel::onEmiChange,
                        placeholder = "0.00",
                        keyboardType = KeyboardType.Decimal,
                        suffix = "Rs.",
                        isError = state.errors.containsKey(KEY_EMI)
                    )
                }

                FieldBlock(label = "Installation Image", required = true, error = state.errors[KEY_IMAGE]) {
                    ImagePickerRow(
                        imagePath = state.imagePath,
                        imageName = state.imageName,
                        hasError = state.errors.containsKey(KEY_IMAGE),
                        onPick = { picker.launch("image/*") }
                    )
                    Text(
                        "JPG, JPEG or PNG only. Maximum size 500 KB.",
                        fontSize = 11.sp, color = MutedText, modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            // ---------------- Buttons ----------------
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onBack,
                    enabled = !state.isSaving,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, HairlineGrey)
                ) { Text("Cancel", color = SubInkText, fontWeight = FontWeight.SemiBold) }

                Button(
                    onClick = viewModel::onSave,
                    enabled = !state.isSaving,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Teal)
                ) {
                    if (state.isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text("Save", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

// =====================================================================
// Small pieces
// =====================================================================
@Composable
private fun SectionTitle(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.width(3.dp).height(16.dp).background(Teal))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text, color = Teal, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
private fun SummaryLine(label: String, value: String, valueColor: Color = Teal) {
    Row {
        Text("$label: ", fontSize = 12.sp, color = SubInkText)
        Text(
            value, fontSize = 12.sp, color = valueColor, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FieldBlock(
    label: String,
    required: Boolean = false,
    error: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            buildAnnotatedString {
                append(label)
                if (required) withStyle(SpanStyle(color = DangerRed)) { append(" *") }
            },
            fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SubInkText
        )
        Spacer(modifier = Modifier.height(6.dp))
        content()
        if (error != null) {
            Text(error, color = DangerRed, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun AppTextField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    suffix: String? = null,
    isError: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(placeholder, fontSize = 13.sp, color = MutedText) },
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        trailingIcon = suffix?.let {
            { Text(it, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SubInkText, modifier = Modifier.padding(end = 12.dp)) }
        },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Teal,
            unfocusedBorderColor = HairlineGrey,
            cursorColor = Teal
        )
    )
}

@Composable
private fun ImagePickerRow(
    imagePath: String?,
    imageName: String?,
    hasError: Boolean,
    onPick: () -> Unit
) {
    // Chhota preview (memory bachane ke liye sampled decode)
    val preview = remember(imagePath) { imagePath?.let { decodeSampled(it, 300) } }

    Row(verticalAlignment = Alignment.CenterVertically) {
        if (preview != null) {
            Image(
                bitmap = preview,
                contentDescription = "Installation image",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(8.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            OutlinedButton(
                onClick = onPick,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (hasError) DangerRed else Teal),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = Teal, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (imagePath == null) "Choose image" else "Change image", color = Teal, fontSize = 13.sp)
            }
            Text(
                imageName ?: "No file chosen",
                fontSize = 12.sp, color = SubInkText, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

private fun decodeSampled(path: String, targetPx: Int) = try {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= targetPx && bounds.outHeight / (sample * 2) >= targetPx) sample *= 2
    BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
} catch (e: Exception) {
    null
}