package com.pci.dewee.ui.login

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.OutlinedTextField
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pci.dewee.utill.maskMobileNumber
import com.pixplicity.easyprefs.library.Prefs

// ─────────────────────────────────────────────────────────────
// Colors
// ─────────────────────────────────────────────────────────────
private val ScreenBg = Color(0xFFF4F6FA)
private val Ink = Color(0xFF111827)
private val Muted = Color(0xFF6B7280)
private val Divider = Color(0xFFE5E7EB)

private val Green = Color(0xFF16A34A)
private val GreenBg = Color(0xFFDCFCE7)
private val Red = Color(0xFFDC2626)
private val RedBg = Color(0xFFFEE2E2)
private val Amber = Color(0xFFD97706)
private val AmberBg = Color(0xFFFEF3C7)
private val Blue = Color(0xFF2563EB)
private val BlueBg = Color(0xFFDBEAFE)
private val GreyFg = Color(0xFF6B7280)
private val GreyBg = Color(0xFFF3F4F6)

// ─────────────────────────────────────────────────────────────
// Screen (list)
// ─────────────────────────────────────────────────────────────
@Composable
fun BeneficiaryListScreen(
    beneficiaries: List<TblBeneficiary>,
    viewModel: TblBeneficiaryViewModel,
    onReload: () -> Unit,                       // list DB se dobara load karo
    onItemClick: (TblBeneficiary) -> Unit = {},
    onEdit: (TblBeneficiary) -> Unit,           // FormComposeActivity, putExtra("EditData", it)
    onMoreInfo: (TblBeneficiary) -> Unit,       // DashboardActivityBeneficiary, putExtra("beneficiaryId", it.uuid)
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val progress by viewModel.progress.collectAsState()

    // Image upload fail hone par Retry popup
    var failedImage by remember { mutableStateOf<BeneficiaryEvent.ImageUploadFailed?>(null) }

    // Image phone me nahi mili (jaise uninstall ke baad): file manager se select karwane ka popup
    var missingFor by remember { mutableStateOf<TblBeneficiary?>(null) }   // popup dikhane ke liye
    var pickFor by remember { mutableStateOf<TblBeneficiary?>(null) }      // picker ke baad kiske liye upload

    val imagePicker = rememberLauncherForActivityResult(OpenImageDocument()) { uri ->
        val b = pickFor
        if (uri != null && b != null) viewModel.importImageAndUpload(b, uri)
        pickFor = null
    }

    // Doosri screen (Add More Info / Edit / Credit, Energy, Solar form) se wapas aane par list
    // DB se dobara load karo, taaki Profile completion aur upload status naya dikhe.
    // Pehla ON_RESUME (screen khulte hi) skip, kyunki list tab load ho hi rahi hoti hai.
    val listLifecycleOwner = LocalLifecycleOwner.current
    val latestOnReload by rememberUpdatedState(onReload)
    DisposableEffect(listLifecycleOwner) {
        var firstResume = true
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (firstResume) firstResume = false else {
                    latestOnReload()
                    viewModel.refreshUploadStatus()   // forms ka upload status bhi dobara padho
                }
            }
        }
        listLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { listLifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is BeneficiaryEvent.ShowToast ->
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                is BeneficiaryEvent.ImageUploadFailed -> failedImage = event
                is BeneficiaryEvent.ImageMissing -> missingFor = event.beneficiary
                BeneficiaryEvent.Reload -> onReload()
            }
        }
    }

    Box(modifier = modifier.background(ScreenBg)) {
        if (beneficiaries.isEmpty()) {
            Text(
                text = "No beneficiaries found",
                color = Muted,
                fontSize = 15.sp,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(beneficiaries, key = { it.uuid ?: it.hashCode() }) { b ->
                    BeneficiaryCard(
                        beneficiary = b,
                        viewModel = viewModel,
                        onClick = { onItemClick(b) },
                        onEdit = { onEdit(b) },
                        onMoreInfo = { onMoreInfo(b) }
                    )
                }
            }
        }
    }

    // ProgressDialog ki jagah
    progress?.let { message ->
        Dialog(onDismissRequest = { /* cancelable = false */ }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(end = 16.dp)
                            .size(28.dp),
                        strokeWidth = 3.dp
                    )
                    Text(message, color = Ink)
                }
            }
        }
    }

    // Image upload fail / EnterpriseImgPath null: dobara upload ka option
    failedImage?.let { failed ->
        AlertDialog(
            onDismissRequest = { failedImage = null },
            title = { Text("Image upload failed") },
            text = { Text("${failed.reason}\n\nDo you want to upload the image again?") },
            confirmButton = {
                TextButton(onClick = {
                    failedImage = null
                    viewModel.uploadImage(failed.beneficiary)
                }) { Text("Retry") }
            },
            dismissButton = {
                TextButton(onClick = { failedImage = null }) { Text("Cancel") }
            }
        )
    }

    // Image nahi mili: file manager (Pictures > DeweeImages) se select karo
    missingFor?.let { b ->
        AlertDialog(
            onDismissRequest = { missingFor = null },
            title = { Text("Image not found") },
            text = { Text("Select the image from file manager (Pictures > DeweeImages).") },
            confirmButton = {
                TextButton(onClick = {
                    pickFor = b
                    missingFor = null
                    imagePicker.launch(arrayOf("image/*"))
                }) { Text("Select Image") }
            },
            dismissButton = {
                TextButton(onClick = { missingFor = null }) { Text("Cancel") }
            }
        )
    }
}

// ─────────────────────────────────────────────────────────────
// Card
// ─────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun BeneficiaryCard(
    beneficiary: TblBeneficiary,
    viewModel: TblBeneficiaryViewModel,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onMoreInfo: () -> Unit
) {
    val b = beneficiary
    val context = LocalContext.current

    // Sirf "QAA" role ko call button chalega
    val isQAA = remember {
        Prefs.getString("RoleName", "").equals("QAA", ignoreCase = true)
    }

    // SMD role: sirf Upload Data, image ka step nahi
    val isSMD = remember {
        Prefs.getString("TypeOfApplication", "").equals("SMD", ignoreCase = true)
    }

    // Call ke baad remarks box
    val busy by viewModel.progress.collectAsState()
    var waitingForCall by rememberSaveable(b.uuid) { mutableStateOf(false) }
    var showRemarks by rememberSaveable(b.uuid) { mutableStateOf(false) }
    var remarksText by rememberSaveable(b.uuid) { mutableStateOf("") }

    // Remarks history (list button + popup)
    var remarkList by remember(b.uuid) { mutableStateOf(viewModel.getRemarks(b)) }
    var showRemarkList by remember { mutableStateOf(false) }

    // Dialer se app me wapas aate hi (call khatam hone par) remarks box kholo
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && waitingForCall) {
                waitingForCall = false
                showRemarks = true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var showUploadConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    var showDetails by remember { mutableStateOf(false) }   // View Details popup (API se data)

    // Upload status (Credit / Energy / Solar / Solar Image): server flags + phone me upload hue forms.
    // Shuru me cache / server flags turant (0/4 flash nahi), phir DB se pakka status.
    // Doosri screen se wapas aane par statusRefresh badhta hai -> dobara padha jaata hai.
    val statusRefresh by viewModel.statusRefresh.collectAsState()
    val flags by produceState(
        viewModel.uploadFlags(b),
        b.uuid, b.IsCRD, b.IsER, b.IsIC, b.IsICImage, statusRefresh
    ) {
        value = viewModel.loadUploadFlags(b)
    }

    // State / District / Block / GP naam (DB se, sirf expanded details me dikhte hain)
    val geo by produceState(CardExtras(), b.uuid, b.BlockId, b.GPId) {
        value = viewModel.loadExtras(b)
    }

    // null ko 0 (pending) maana gaya hai, taaki buttons gayab na hon
    // SMD user ke liye image step hai hi nahi: kabhi pending nahi, hamesha "done"
    val dataPending = (b.isExported ?: 0) == 0
    val imagePending = !isSMD && (b.isExportedImage ?: 0) == 0
    val dataExported = b.isExported == 1
    val imageExported = isSMD || b.isExportedImage == 1

    // 4 steps me se kitne ho gaye
    val stepsDone = listOf(
        flags.creditUploaded,
        flags.energyUploaded,
        flags.solarUploaded,
        flags.solarImageUploaded
    ).count { it }
    val progressAnim by animateFloatAsState(
        targetValue = stepsDone / 4f,
        animationSpec = tween(durationMillis = 400),
        label = "profileProgress"
    )

    val (statusFg, statusBg) = when (b.IsAppovedEnterpriseCategory) {
        1 -> Green to GreenBg     // Approved
        2 -> Red to RedBg         // Rejected
        else -> Amber to AmberBg  // Pending
    }

    Card(
        onClick = {
            expanded = !expanded
            onClick()
        },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
                .drawBehind {
                    // left status strip (card ki poori height tak)
                    drawRect(color = statusFg, size = Size(5.dp.toPx(), size.height))
                }
                .padding(start = 19.dp, top = 14.dp, end = 14.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            // ── Header: name (left) + More Info (right, sirf image upload hone ke baad) ──
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = b.NameofEnterprise.orEmpty(),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (dataExported && imageExported) {
                    Button(
                        onClick = onMoreInfo,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Icon(Icons.Default.Info, null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add More Info", fontSize = 12.sp)
                    }
                }
            }

            if (b.ReferralId != null && b.ReferralId != 0) {
                Pill("Beneficiary Added Through Referral", Blue, BlueBg)
            }

            // ── Basic info ──
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                IconLine(Icons.Default.Person, b.NameofEnterpriseOwner.orEmpty())

                // QAA role: click karne par dialer khulega (asli mobile number ke saath)
                IconLine(
                    icon = Icons.Default.Call,
                    text = maskMobileNumber(b.PrimaryMobileNo),
                    onClick = if (isQAA && b.PrimaryMobileNo.orEmpty().isNotBlank()) {
                        {
                            try {
                                context.startActivity(
                                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:${b.PrimaryMobileNo}"))
                                )
                                waitingForCall = true   // wapas aane par remarks box khulega
                            } catch (e: Exception) {
                                Toast.makeText(context, "Dialer not available", Toast.LENGTH_SHORT).show()
                            }
                        }
                    } else null
                )

                IconLine(Icons.Default.LocationOn, b.Location.orEmpty())
                IconLine(Icons.Default.DateRange, "Entry: ${b.CreatedOn.orEmpty()}")

                // Buttons row: View Details (sabke liye) + Remarks (sirf QAA)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showDetails = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Icon(Icons.Default.Info, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("View Details", fontSize = 12.sp)
                    }

                    // QAA role: remarks list button
                    if (isQAA) {
                        OutlinedButton(
                            onClick = {
                                remarkList = viewModel.getRemarks(b)
                                showRemarkList = true
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.List, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Remarks (${remarkList.size})", fontSize = 12.sp)
                        }
                    }
                }
            }

            // ── Progress ──
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Profile completion", fontSize = 11.sp, color = Muted)
                    Text(
                        "$stepsDone / 4",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink
                    )
                }
                LinearProgressIndicator(
                    progress = { progressAnim },
                    color = if (stepsDone == 4) Green else Blue,
                    trackColor = Divider,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                )
            }

            // ── Details (sirf expanded me) ──
            if (expanded) {
                // Geography pills
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(geo.stateName, geo.districtName, geo.blockName, geo.gpName)
                        .filter { it.isNotEmpty() }
                        .forEach { Pill(it, GreyFg, GreyBg) }
                }

                // Category / Approved by
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp))
                {
                    LabelValue(
                        label = "Enterprise Category",
                        value = if (!b.EnterpriseCategoryOtherData.isNullOrEmpty())
                            "${b.EnterpriseCategoryInEng}(${b.EnterpriseCategoryOtherData})"
                        else b.EnterpriseCategoryInEng ?: "-",
                        modifier = Modifier.weight(1f)
                    )
                    /*LabelValue(
                        label = "Approved By",
                        value = b.ApprovedByName ?: "-",
                        modifier = Modifier.weight(1f)
                    )*/
                }

                Separator()

                // Progress chips
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill("Credit Profile", flags.creditUploaded)
                    StatusPill("Energy Data", flags.energyUploaded)
                    StatusPill("Solar Data", flags.solarUploaded)
                    StatusPill("Solar Image", flags.solarImageUploaded)
                    StatusPill("SHG Member", b.SHGMember == 1)
                }
            }

            // ── Show / Hide details toggle ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (expanded) "Hide details" else "Show details",
                    fontSize = 12.sp,
                    color = Blue
                )
                Icon(
                    if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = Blue,
                    modifier = Modifier.size(18.dp)
                )
            }

            // ── Export status ──
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Pill(
                    if (dataExported) "Data Uploaded" else "Data Pending",
                    if (dataExported) Green else Amber,
                    if (dataExported) GreenBg else AmberBg
                )
                // SMD user ke liye image status hi nahi dikhega
                if (!isSMD) {
                    Pill(
                        if (imageExported) "Image Uploaded" else "Image Pending",
                        if (imageExported) Green else Amber,
                        if (imageExported) GreenBg else AmberBg
                    )
                }
            }

            // ── Pending upload buttons ──
            // Image fail hone par isExportedImage 0 hi rehta hai, to Upload Image yahan wapas dikhta hai
            // SMD ke liye imagePending hamesha false hai, to sirf Upload Data dikhega
            if (dataPending || imagePending) {
                Separator()
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (dataPending) {
                        Button(
                            onClick = { showUploadConfirm = true },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) { Text("Upload Data") }
                    }
                    if (imagePending) {
                        Button(
                            onClick = { viewModel.uploadImage(b) },
                            enabled = dataExported,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) { Text("Upload Image") }
                    }
                }
            }

            // ── Edit / Delete (sirf data pending me) ──
            if (dataPending) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onEdit,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Edit")
                    }
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Red),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Delete")
                    }
                }
            }
        }
    }

    // ── View Details popup: khulte hi API call (Loading / Error+Retry / Data) ──
    if (showDetails) {
        var retryKey by remember { mutableStateOf(0) }
        val detailState by produceState<DetailState>(DetailState.Loading, b.uuid, retryKey) {
            value = DetailState.Loading
            value = viewModel.fetchLeadView(b.uuid)
        }

        Dialog(
            onDismissRequest = { showDetails = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Beneficiary Details",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Ink,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { showDetails = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                    Separator()

                    when (val s = detailState) {
                        DetailState.Loading -> Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) { CircularProgressIndicator() }

                        is DetailState.Error -> Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(s.message, color = Red, fontSize = 14.sp)
                            OutlinedButton(onClick = { retryKey++ }) { Text("Retry") }
                        }

                        is DetailState.Success -> LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 480.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            // Enterprise photo (sabse upar)
                            item {
                                LeadPhoto(url = s.photoUrl, viewModel = viewModel)
                            }
                            items(s.rows) { (label, value) ->
                                // value khaali = section heading (SMD details me "Owner & Enterprise" jaise)
                                if (value.isEmpty()) {
                                    Text(
                                        label,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Blue,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(BlueBg)
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                    return@items
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(label, fontSize = 11.sp, color = Muted)
                                    Text(
                                        value,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Ink
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Separator()
                                }
                            }
                        }
                    }

                    TextButton(
                        onClick = { showDetails = false },
                        modifier = Modifier.align(Alignment.End)
                    ) { Text("Close") }
                }
            }
        }
    }

    if (showUploadConfirm) {
        AlertDialog(
            onDismissRequest = { /* cancelable = false */ },
            title = { Text("Confirm Upload") },
            text = { Text("Once uploaded, you won't be able to change this record. Do you want to continue?") },
            confirmButton = {
                TextButton(onClick = {
                    showUploadConfirm = false
                    viewModel.uploadData(b)
                }) { Text("Yes") }
            },
            dismissButton = {
                TextButton(onClick = { showUploadConfirm = false }) { Text("Cancel") }
            }
        )
    }

    // Call ke baad remarks box
    if (showRemarks) {
        AlertDialog(
            onDismissRequest = { /* bahar tap se band nahi hoga */ },
            title = { Text("Call remarks") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${b.NameofEnterpriseOwner.orEmpty()} se kya baat hui, yahan likhein.",
                        fontSize = 13.sp,
                        color = Muted
                    )
                    OutlinedTextField(
                        value = remarksText,
                        onValueChange = { remarksText = it },
                        placeholder = { Text("Enter remarks") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = remarksText.isNotBlank() && busy == null,
                    onClick = {
                        viewModel.submitCallRemarks(b, remarksText) { ok ->
                            if (ok) {
                                showRemarks = false
                                remarksText = ""
                                remarkList = viewModel.getRemarks(b)   // list refresh
                            }
                        }
                    }
                ) { Text("Submit") }
            },
            dismissButton = {
                TextButton(
                    enabled = busy == null,
                    onClick = {
                        showRemarks = false
                        remarksText = ""
                    }
                ) { Text("Cancel") }
            }
        )
    }

    // Remarks history popup
    if (showRemarkList) {
        AlertDialog(
            onDismissRequest = { showRemarkList = false },
            title = { Text("Remarks") },
            text = {
                if (remarkList.isEmpty()) {
                    Text("No remarks added yet.", color = Muted)
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(remarkList) { r ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(r.createdOn, fontSize = 11.sp, color = Muted)
                                Text(r.remarks, fontSize = 14.sp, color = Ink)
                                Spacer(Modifier.height(6.dp))
                                Separator()
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRemarkList = false }) { Text("Close") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Record") },
            text = { Text("This record will be deleted permanently. Do you want to continue?") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    viewModel.delete(b)
                }) { Text("Delete", color = Red) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

// ─────────────────────────────────────────────────────────────
// Small building blocks
// ─────────────────────────────────────────────────────────────
@Composable
private fun Pill(
    text: String,
    fg: Color,
    bg: Color,
    icon: ImageVector? = null
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(text = text, color = fg, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

/** URL se enterprise photo dikhata hai: loading / fail / image. */
@Composable
private fun LeadPhoto(url: String?, viewModel: TblBeneficiaryViewModel) {
    if (url == null) return
    var failed by remember(url) { mutableStateOf(false) }
    val bitmap by produceState<android.graphics.Bitmap?>(null, url) {
        value = viewModel.loadPhoto(url)
        if (value == null) failed = true
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(GreyBg),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        when {
            bmp != null -> Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Enterprise photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(200.dp)
            )
            failed -> Text("Photo not available", color = Muted, fontSize = 13.sp)
            else -> CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
        }
    }
}

/** Yes ho to green + tick, nahi to grey + cross. */
@Composable
private fun StatusPill(label: String, done: Boolean) {
    Pill(
        text = label,
        fg = if (done) Green else GreyFg,
        bg = if (done) GreenBg else GreyBg,
        icon = if (done) Icons.Default.CheckCircle else Icons.Default.Close
    )
}

/** onClick diya ho to row clickable + green dikhegi (jaise QAA ka call button). */
@Composable
private fun IconLine(
    icon: ImageVector,
    text: String,
    onClick: (() -> Unit)? = null
) {
    val clickable = onClick != null
    Row(
        modifier = if (onClick != null)
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onClick)
                .padding(vertical = 2.dp)
        else Modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (clickable) Green else Muted,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            fontSize = 13.sp,
            color = if (clickable) Green else Ink,
            fontWeight = if (clickable) FontWeight.Medium else FontWeight.Normal,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LabelValue(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(text = label, fontSize = 11.sp, color = Muted)
        Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Ink)
    }
}

@Composable
private fun Separator() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Divider)
    )
}