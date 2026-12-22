package com.pci.dewee.ui.login.call

import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bumptech.glide.Glide
import com.pci.dewee.R
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.login.TblBeneficiary
import com.pci.dewee.utill.maskMobileNumber
import java.util.Calendar
import java.util.Locale

private val SurveyBar = Color(0xFF4858CE)
private val SurveySection = Color(0xFFE59B49)
private val SurveyReadOnly = Color(0xFFD9E5F1)
private val SurveyInk = Color(0xFF374151)
private val SurveyMuted = Color(0xFF6B7280)
private val SurveyRed = Color(0xFFDC2626)

private val CapacityInput = Regex("^\\d{0,4}(\\.\\d{0,2})?$")

/** Call Survey (sirf QAA role): BeneficiaryListScreen ke "Call Survey" button se khulti hai. */
class CallSurveyActivity : ComponentActivity() {

    private val vm: CallSurveyViewModel by viewModels {
        val repository = Repository(MyApi(NetworkConnectionInterceptor(this)), AppDatabase(this))
        CallSurveyViewModel.Factory(application, repository, leadFromIntent())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                CallSurveyScreen(vm = vm, onClose = { finish() })
            }
        }
    }

    private fun leadFromIntent(): SurveyLead {
        fun extra(key: String) = intent.getStringExtra(key).orEmpty()
        return SurveyLead(
            uuid = extra("uuid"),
            beneficiaryId = extra("beneficiaryId"),
            district = extra("district"),
            block = extra("block"),
            beneficiaryName = extra("name"),
            mobile = extra("mobile"),
            enterpriseName = extra("enterprise"),
            // QAA list se aata hai (purani list se nahi, tab ye khaali aur server / phone se bharte hain)
            enterpriseType = extra("enterpriseType"),
            productiveLoad = extra("productiveLoad"),
            installationDate = extra("installationDate"),
            reportedDate = extra("reportedDate"),
            capacity = extra("capacity"),
            beforeImageUrl = extra("beforeImageUrl"),
            afterImageUrl = extra("afterImageUrl")
        )
    }

    companion object {
        fun start(context: Context, b: TblBeneficiary, district: String, block: String) {
            context.startActivity(
                Intent(context, CallSurveyActivity::class.java)
                    .putExtra("uuid", b.uuid)
                    .putExtra("beneficiaryId", b.BeneficiaryId_pk)
                    .putExtra("district", district)
                    .putExtra("block", block)
                    .putExtra("name", b.NameofEnterpriseOwner)
                    .putExtra("mobile", b.PrimaryMobileNo)
                    .putExtra("enterprise", b.NameofEnterprise)
            )
        }
    }
}

@Composable
private fun CallSurveyScreen(vm: CallSurveyViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    val lead = vm.lead
    val form = vm.form

    Column(
        Modifier
            .fillMaxSize()
            .background(SurveyBar)
            .statusBarsPadding()
            .background(Color.White)
            .navigationBarsPadding()
            .imePadding()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(SurveyBar)
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text("Call Survey", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }

        if (vm.loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Column
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "Application: DEWEE / PCI" +
                        if (vm.language.isNotEmpty()) " (Language: ${vm.language})" else "",
                fontSize = 13.sp,
                color = SurveyMuted
            )
            vm.loadWarning?.let { Text(it, fontSize = 13.sp, color = SurveyRed) }

            // ── From the data shared (auto-fill, read only) ──
            SectionHeader("From the data shared")
            ReadOnlyRow("District", lead.district, "Block", lead.block)
            ReadOnlyRow(
                "Beneficiary name", lead.beneficiaryName,
                "Mobile no.", if (lead.mobile.isEmpty()) "" else maskMobileNumber(lead.mobile)
            )
            ReadOnlyRow(
                "Type of Enterprise", lead.enterpriseType,
                "Productive load", lead.productiveLoad
            )
            ReadOnlyRow(
                "Installation date", CallSurveyLogic.displayDate(lead.installationDate),
                "Installation Commission Reported Date", CallSurveyLogic.displayDate(lead.reportedDate)
            )

            // ── Call verification ──
            SectionHeader("Call verification")
            YesNo(
                "Did you connect with the entrepreneur? Yes/No", form.connected,
                required = true, error = vm.errors["connected"]
            ) { v -> vm.update("connected") { copy(connected = v) } }
            if (form.connected == false) {
                ReasonQuestion(form.noReason, vm.errors["noReason"]) { r ->
                    vm.update("noReason") { copy(noReason = r) }
                }
            }

            if (form.showQuestions) {
                YesNo("Is solar installed", form.solarInstalled) { v ->
                    vm.update("solarInstalled") { copy(solarInstalled = v) }
                }
                EnterpriseTypeField(
                    value = form.enterpriseType,
                    options = vm.enterpriseTypes.keys.toList(),
                    error = vm.errors["enterpriseType"]
                ) { v -> vm.update("enterpriseType") { copy(enterpriseType = v) } }
                Input("Enterprise", form.enterprise) { v ->
                    vm.update("enterprise") { copy(enterprise = v) }
                }
                ReadOnly("Productive load", lead.productiveLoad)
            }
            if (form.showInstallation) {
                Input("Capacity installed", form.capacity, keyboardType = KeyboardType.Decimal) { v ->
                    if (CapacityInput.matches(v)) vm.update("capacity") { copy(capacity = v) }
                }
                PickerField(
                    "Date of Installation", CallSurveyLogic.displayDate(form.installationDate)
                ) {
                    pickDate(context, form.installationDate) { d ->
                        vm.update("installationDate") { copy(installationDate = d) }
                    }
                }
                Input("Reason for installation", form.installReason, lines = 2) { v ->
                    vm.update("installReason") { copy(installReason = v) }
                }
            }
            if (form.showQuestions) {
                YesNo("Did anyone from DEWEE / PCI visit?", form.visited) { v ->
                    vm.update("visited") { copy(visited = v) }
                }
                if (form.showSupport) {
                    Input("If Yes, what support did they provide", form.supportProvided, lines = 2) { v ->
                        vm.update("supportProvided") { copy(supportProvided = v) }
                    }
                }
                Input("Who informed/convinced you for installation", form.informedBy, lines = 2) { v ->
                    vm.update("informedBy") { copy(informedBy = v) }
                }
                YesNo("Did they take any loan?", form.loanTaken) { v ->
                    vm.update("loanTaken") { copy(loanTaken = v) }
                }
                if (form.showLoanPurpose) {
                    Input("If yes, for what purpose?", form.loanPurpose, lines = 2) { v ->
                        vm.update("loanPurpose") { copy(loanPurpose = v) }
                    }
                }
            }
            if (form.showQuestions) {
                Input(
                    "Remarks - Details of support received in what stages (before installation, " +
                            "vendor connect, loan application, installation, aftersales)",
                    form.remarks, lines = 3
                ) { v -> vm.update("remarks") { copy(remarks = v) } }

                // ── Images ──
                QuestionLabel(
                    "Image of installation - Check whether beneficiary or the enterprise is clearly " +
                            "visible in the after installation image and the productive load is visible " +
                            "in the before installation image"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SurveyImage("Before installation", lead.beforeImageUrl, Modifier.weight(1f))
                    SurveyImage("After installation", lead.afterImageUrl, Modifier.weight(1f))
                }
                Input("Image remark", form.imageRemark, lines = 2) { v ->
                    vm.update("imageRemark") { copy(imageRemark = v) }
                }
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        vm.save(
                            onMessage = { Toast.makeText(context, it, Toast.LENGTH_LONG).show() },
                            onSaved = onClose
                        )
                    },
                    enabled = !vm.saving,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    if (vm.saving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Text("Save")
                }
                // Web par ye Lead Call ki list kholta hai; app me wahi pichhli list hai
                OutlinedButton(
                    onClick = onClose,
                    enabled = !vm.saving,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) { Text("Lead Call") }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────
// Building blocks
// ─────────────────────────────────────────────────────────────
@Composable
private fun SectionHeader(title: String) {
    Text(
        title,
        color = Color.White,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .fillMaxWidth()
            .background(SurveySection)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    )
}

@Composable
private fun QuestionLabel(text: String, required: Boolean = false) {
    Text(
        buildAnnotatedString {
            append(text)
            if (required) withStyle(SpanStyle(color = SurveyRed)) { append(" *") }
        },
        fontSize = 14.sp,
        color = SurveyInk
    )
}

@Composable
private fun ErrorText(error: String?) {
    if (error != null) Text(error, fontSize = 12.sp, color = SurveyRed)
}

@Composable
private fun ReadOnly(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontSize = 13.sp, color = SurveyMuted)
        Text(
            value.ifEmpty { "-" },
            fontSize = 14.sp,
            color = SurveyInk,
            modifier = Modifier
                .fillMaxWidth()
                .background(SurveyReadOnly)
                .padding(horizontal = 10.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun ReadOnlyRow(label1: String, value1: String, label2: String, value2: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        ReadOnly(label1, value1, Modifier.weight(1f))
        ReadOnly(label2, value2, Modifier.weight(1f))
    }
}

@Composable
private fun YesNo(
    question: String,
    value: Boolean?,
    required: Boolean = false,
    error: String? = null,
    onSelect: (Boolean) -> Unit
) {
    Column {
        QuestionLabel(question, required)
        Row(verticalAlignment = Alignment.CenterVertically) {
            for ((option, text) in listOf(true to "Yes", false to "No")) {
                Row(
                    Modifier.clickable { onSelect(option) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = value == option, onClick = { onSelect(option) })
                    Text(text, fontSize = 14.sp, color = SurveyInk)
                }
                Spacer(Modifier.width(20.dp))
            }
        }
        ErrorText(error)
    }
}

/** Call nahi lagi to wajah (mandatory). */
@Composable
private fun ReasonQuestion(
    selected: NoCallReason?,
    error: String?,
    onSelect: (NoCallReason) -> Unit
) {
    Column {
        QuestionLabel("If No, reason", required = true)
        NoCallReason.values().forEach { reason ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(reason) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = selected == reason, onClick = { onSelect(reason) })
                Text(reason.label, fontSize = 14.sp, color = SurveyInk)
            }
        }
        ErrorText(error)
    }
}

@Composable
private fun Input(
    label: String,
    value: String,
    lines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
    onChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        QuestionLabel(label)
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            singleLine = lines == 1,
            minLines = lines,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Tap karne par kuch khulta hai (date picker / dropdown). */
@Composable
private fun PickerField(
    label: String,
    value: String,
    required: Boolean = false,
    error: String? = null,
    onClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        QuestionLabel(label, required)
        Box {
            OutlinedTextField(
                value = value,
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                isError = error != null,
                placeholder = { Text("Select") },
                trailingIcon = { Text("▼", fontSize = 12.sp) },
                modifier = Modifier.fillMaxWidth()
            )
            Box(
                Modifier
                    .matchParentSize()
                    .clickable(onClick = onClick)
            )
        }
        ErrorText(error)
    }
}

@Composable
private fun EnterpriseTypeField(
    value: String,
    options: List<String>,
    error: String?,
    onSelect: (String) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box {
        PickerField("Type of Enterprise", value, required = true, error = error) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        open = false
                        onSelect(option)
                    }
                )
            }
        }
    }
}

/** URL wali image. Tap karne par badi dikhti hai. */
@Composable
private fun SurveyImage(title: String, url: String, modifier: Modifier = Modifier) {
    var zoom by remember { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SurveyInk)
        if (url.isEmpty()) {
            Text("No image", fontSize = 13.sp, color = SurveyMuted)
        } else {
            Box {
                GlideImage(
                    url,
                    Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(SurveyReadOnly)
                )
                Box(
                    Modifier
                        .matchParentSize()
                        .clickable { zoom = true }
                )
            }
        }
    }
    if (zoom) {
        Dialog(
            onDismissRequest = { zoom = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                GlideImage(url, Modifier.fillMaxSize())
                Box(
                    Modifier
                        .matchParentSize()
                        .clickable { zoom = false }
                )
            }
        }
    }
}

@Composable
private fun GlideImage(url: String, modifier: Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { ctx -> ImageView(ctx).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
        update = { view ->
            Glide.with(view).load(url).error(R.drawable.camera_alt_70).into(view)
        }
    )
}

/** Installation date: aaj tak, future nahi. yyyy-MM-dd deta hai. */
private fun pickDate(context: Context, current: String, onPicked: (String) -> Unit) {
    val start = Calendar.getInstance()
    val parts = current.split("-").mapNotNull { it.toIntOrNull() }
    if (parts.size == 3) start.set(parts[0], parts[1] - 1, parts[2])
    DatePickerDialog(
        context,
        { _, y, m, d -> onPicked(String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)) },
        start.get(Calendar.YEAR), start.get(Calendar.MONTH), start.get(Calendar.DAY_OF_MONTH)
    ).apply { datePicker.maxDate = System.currentTimeMillis() }.show()
}