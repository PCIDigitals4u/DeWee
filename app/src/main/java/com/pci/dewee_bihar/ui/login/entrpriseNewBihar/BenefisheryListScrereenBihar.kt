package com.pci.dewee_bihar.ui.login.entrpriseNewBihar

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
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
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.pci.dewee_bihar.ui.login.OpenImageDocument
import com.pci.dewee_bihar.ui.login.maskMobileNumber
import java.io.File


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
fun BeneficiaryListScreenBihar(
    beneficiaries: List<TblBeneficiaryNewBihar>,
    viewModel: TblBeneficiaryViewModelBihar,
    onReload: () -> Unit,                               // list DB se dobara load karo
    onItemClick: (TblBeneficiaryNewBihar) -> Unit = {},
    onEdit: (TblBeneficiaryNewBihar) -> Unit,           // FormComposeActivity, putExtra("EditData", it)
    onMoreInfo: (TblBeneficiaryNewBihar) -> Unit,       // DashboardActivityBeneficiary, putExtra("beneficiaryId", it.uuid)
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val progress by viewModel.progress.collectAsState()

    // Image upload fail hone par Retry popup
    var failedImage by remember { mutableStateOf<BeneficiaryEvent.ImageUploadFailed?>(null) }

    // Image phone me nahi mili (jaise uninstall ke baad): file manager se select karwane ka popup
    var missingFor by remember { mutableStateOf<TblBeneficiaryNewBihar?>(null) }   // popup dikhane ke liye
    var pickFor by remember { mutableStateOf<TblBeneficiaryNewBihar?>(null) }      // picker ke baad kiske liye upload

    val imagePicker = rememberLauncherForActivityResult(OpenImageDocument()) { uri ->
        val b = pickFor
        if (uri != null && b != null) viewModel.importImageAndUpload(b, uri)
        pickFor = null
    }

    // ── Jiska image nahi hai: Add Image (Camera / Gallery) ──
    var chooserFor by remember { mutableStateOf<TblBeneficiaryNewBihar?>(null) }   // Camera/Gallery popup
    var targetFor by remember { mutableStateOf<TblBeneficiaryNewBihar?>(null) }    // kiske liye image add ho rahi hai
    var cameraFile by remember { mutableStateOf<File?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        val b = targetFor
        if (uri != null && b != null) viewModel.addImageFromUri(b, uri)
        targetFor = null
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val b = targetFor
        val f = cameraFile
        if (success && b != null && f != null) viewModel.attachImage(b, f)
        targetFor = null
        cameraFile = null
    }

    fun launchCamera(b: TblBeneficiaryNewBihar) {
        val file = viewModel.newImageFile(b)
        cameraFile = file
        targetFor = b
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        cameraLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val b = targetFor
        if (granted && b != null) launchCamera(b)
        else {
            Toast.makeText(context, "Camera permission denied", Toast.LENGTH_SHORT).show()
            targetFor = null
        }
    }

    fun startCamera(b: TblBeneficiaryNewBihar) {
        targetFor = b
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        if (granted) launchCamera(b) else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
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
                        onMoreInfo = { onMoreInfo(b) },
                        onAddImage = { chooserFor = b }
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

    // Image upload fail: dobara upload ka option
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

    // Add Image: Camera ya Gallery
    chooserFor?.let { b ->
        AlertDialog(
            onDismissRequest = { chooserFor = null },
            title = { Text("Add Image") },
            text = {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                chooserFor = null
                                startCamera(b)
                            }
                            .padding(vertical = 12.dp)
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Blue)
                        Spacer(Modifier.width(12.dp))
                        Text("Camera", fontSize = 16.sp)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                chooserFor = null
                                targetFor = b
                                galleryLauncher.launch("image/*")
                            }
                            .padding(vertical = 12.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = Blue)
                        Spacer(Modifier.width(12.dp))
                        Text("Gallery", fontSize = 16.sp)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { chooserFor = null }) { Text("Cancel") }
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
    beneficiary: TblBeneficiaryNewBihar,
    viewModel: TblBeneficiaryViewModelBihar,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onMoreInfo: () -> Unit,
    onAddImage: () -> Unit
) {
    val b = beneficiary
    var showUploadConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }

    // state/district/block/gp + credit/energy/solar status; upload ke baad reload hone par dobara aata hai
    val extras by produceState(
        CardExtras(),
        b.uuid, b.isExported, b.isExportedImage,
        b.IsCRD, b.IsER, b.IsIC, b.IsICImage
    ) {
        value = viewModel.loadExtras(b)
    }

    // Server par image hai (EnterpriseImgPath me data) to image uploaded maanenge
    val hasServerImage = !b.EnterpriseImgPath.isNullOrBlank()

    // Server image hai to data bhi server par ja chuka hai
    val dataExported = b.isExported == 1 || hasServerImage
    val dataPending = !dataExported

    val imageExported = b.isExportedImage == 1 || hasServerImage
    val imagePending = !imageExported

    // Na local image, na server image
    val noImage = b.EnterprisePhotoPath.isNullOrBlank() && !hasServerImage

    // 4 steps me se kitne ho gaye
    val stepsDone = listOf(
        extras.creditUploaded,
        extras.energyUploaded,
        extras.solarUploaded,
        extras.solarImageUploaded
    ).count { it }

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

            // ── Header: name (left) + More Info (right, data aur image upload hone ke baad) ──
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
                        Text("More Info", fontSize = 12.sp)
                    }
                }
            }

            if (b.ReferralId != null && b.ReferralId != 0) {
                Pill("Beneficiary Added Through Referral", Blue, BlueBg)
            }

            // ── Basic info ──
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                IconLine(Icons.Default.Person, b.NameofEnterpriseOwner.orEmpty())
                IconLine(Icons.Default.Call, maskMobileNumber(b.PrimaryMobileNo))
                IconLine(Icons.Default.LocationOn, b.Location.orEmpty())
                IconLine(Icons.Default.DateRange, "Entry: ${b.CreatedOn.orEmpty()}")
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
                    progress = stepsDone / 4f,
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
                    listOf(extras.stateName, extras.districtName, extras.blockName, extras.gpName)
                        .filter { it.isNotEmpty() }
                        .forEach { Pill(it, GreyFg, GreyBg) }
                }

                // Category / Approved by
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LabelValue(
                        label = "Enterprise Category",
                        value = if (!b.EnterpriseCategoryOtherData.isNullOrEmpty())
                            "${b.EnterpriseCategoryInEng}(${b.EnterpriseCategoryOtherData})"
                        else b.EnterpriseCategoryInEng ?: "-",
                        modifier = Modifier.weight(1f)
                    )
                    LabelValue(
                        label = "Approved By",
                        value = b.ApprovedByName ?: "-",
                        modifier = Modifier.weight(1f)
                    )
                }

                Separator()

                // Progress chips
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill("Credit Profile", extras.creditUploaded)
                    StatusPill("Energy Data", extras.energyUploaded)
                    StatusPill("Solar Data", extras.solarUploaded)
                    StatusPill("Solar Image", extras.solarImageUploaded)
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
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Pill(
                    if (dataExported) "Data Uploaded" else "Data Pending",
                    if (dataExported) Green else Amber,
                    if (dataExported) GreenBg else AmberBg
                )
                if (noImage) {
                    Pill("No Image", Red, RedBg)
                } else {
                    Pill(
                        if (imageExported) "Image Uploaded" else "Image Pending",
                        if (imageExported) Green else Amber,
                        if (imageExported) GreenBg else AmberBg
                    )
                }
            }

            // ── Add Image (jiska image nahi hai) ──
            if (noImage) {
                OutlinedButton(
                    onClick = onAddImage,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.CameraAlt, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Image")
                }
            }

            // ── Pending upload buttons ──
            // Image fail hone par isExportedImage 0 hi rehta hai, to Upload Image yahan wapas dikhta hai
            if (dataPending || (imagePending && !noImage)) {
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
                    if (imagePending && !noImage) {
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

@Composable
private fun IconLine(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = Muted, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(text = text, fontSize = 13.sp, color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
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