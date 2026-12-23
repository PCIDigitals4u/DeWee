package com.pci.dewee.ui.login.benifisheryListQaa

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.bumptech.glide.Glide
import com.pci.dewee.R
import com.pci.dewee.ui.login.call.CallSurveyActivity
import com.pci.dewee.ui.login.call.CallSurveyLogic
import com.pci.dewee.utill.maskMobileNumber

private val QaaBar = Color(0xFF4858CE)
private val QaaBg = Color(0xFFF4F6FA)
private val QaaInk = Color(0xFF111827)
private val QaaMuted = Color(0xFF6B7280)
private val QaaBlue = Color(0xFF2563EB)
private val QaaBlueBg = Color(0xFFDBEAFE)
private val QaaGreen = Color(0xFF16A34A)
private val QaaRed = Color(0xFFDC2626)

/** QAA role: saare beneficiaries, State / District / Block / Panchayat filter, View Details, call aur Call List. */
class QaaBeneficiaryActivity : ComponentActivity() {

    private val vm: QaaBeneficiaryViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                QaaBeneficiaryScreen(vm, onBack = { finish() }, onLogout = { logout() })
            }
        }
    }

    /** QAA ka pehla page yahi hai, isliye Logout yahin (Dashboard jaisa hi). */
    private fun logout() {
        try {
            (getSystemService(ACTIVITY_SERVICE) as ActivityManager).clearApplicationUserData()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    companion object {
        fun start(context: Context) =
            context.startActivity(Intent(context, QaaBeneficiaryActivity::class.java))
    }
}

@Composable
private fun QaaBeneficiaryScreen(
    vm: QaaBeneficiaryViewModel,
    onBack: () -> Unit,
    onLogout: () -> Unit
) {
    var showLogout by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var details by remember { mutableStateOf<QaaBeneficiary?>(null) }
    var callList by remember { mutableStateOf<QaaBeneficiary?>(null) }

    // Dialer khola: wapas aate hi usi beneficiary ki Call Survey screen
    var calledId by rememberSaveable { mutableStateOf<String?>(null) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val id = calledId ?: return@LifecycleEventObserver
                calledId = null
                vm.all.firstOrNull { it.id == id }?.let { openCallSurvey(context, it) }
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(QaaBar)
            .statusBarsPadding()
            .background(QaaBg)
            .navigationBarsPadding()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(QaaBar)
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
            }
            Text(
                "Beneficiaries",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { showLogout = true }) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, "Logout", tint = Color.White)
            }
        }

        Filters(vm)

        when {
            vm.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(8.dp))
                    Text("Loading beneficiaries...", color = QaaMuted)
                }
            }

            vm.error != null -> Column(
                Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(vm.error.orEmpty(), color = QaaRed)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { vm.load() }) { Text("Retry") }
            }

            vm.shown.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(vm.emptyMessage ?: "No beneficiaries found", color = QaaMuted)
            }

            else -> LazyColumn(
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(vm.shown, key = { it.id }) { b ->
                    QaaCard(
                        b = b,
                        onCall = {
                            try {
                                context.startActivity(
                                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:${b.mobile}"))
                                )
                                calledId = b.id
                            } catch (e: Exception) {
                                Toast.makeText(context, "Dialer not available", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onDetails = { details = b },
                        onCallList = { callList = b }
                    )
                }
            }
        }
    }

    details?.let { DetailsDialog(it) { details = null } }
    callList?.let { QaaCallListDialog(it) { callList = null } }

    if (showLogout) {
        AlertDialog(
            onDismissRequest = { showLogout = false },
            title = { Text("Logout", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "क्या आप सच में लॉगआउट करना चाहते हैं?\n\n" +
                            "लॉगआउट करने के बाद आपका सारा लोकल डेटा और सेव जानकारी डिलीट हो जाएगी।"
                )
            },
            confirmButton = {
                TextButton(onClick = { showLogout = false; onLogout() }) {
                    Text("हाँ", color = QaaRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { showLogout = false }) { Text("नहीं") } }
        )
    }
}

@Composable
private fun Filters(vm: QaaBeneficiaryViewModel) {
    val f = vm.filter
    Column(
        Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OptionFilter("State", f.state, vm.states, Modifier.weight(1f), vm::setState)
            OptionFilter("District", f.district, vm.districts, Modifier.weight(1f), vm::setDistrict)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OptionFilter("Block", f.block, vm.blocks, Modifier.weight(1f), vm::setBlock)
            OptionFilter("Panchayat", f.panchayat, vm.panchayats, Modifier.weight(1f), vm::setPanchayat)
        }
        OptionFilter("Type of Enterprise", f.enterpriseType, vm.enterpriseTypes,
            Modifier.fillMaxWidth(), vm::setEnterpriseType)
        OutlinedTextField(
            value = f.search,
            onValueChange = vm::setSearch,
            placeholder = { Text("Search name / mobile / village / reg. code") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${vm.shown.size} beneficiaries",
                fontSize = 12.sp,
                color = QaaMuted,
                modifier = Modifier.weight(1f)
            )
            if (!vm.isDefaultFilter) TextButton(onClick = vm::clearFilters) { Text("Clear filters") }
        }
    }
}

/** id wale option ka dropdown. "All" = filter hata do (null). */
@Composable
private fun OptionFilter(
    label: String,
    value: QaaOption?,
    options: List<QaaOption>,
    modifier: Modifier,
    onSelect: (QaaOption?) -> Unit
) {
    FilterBox(label, value?.name.orEmpty(), options.map { it.name }, modifier) { name ->
        onSelect(if (name.isEmpty()) null else options.firstOrNull { it.name == name })
    }
}

/** Dropdown filter. "All" chunne par filter hat jata hai. */
@Composable
private fun FilterBox(
    label: String,
    value: String,
    options: List<String>,
    modifier: Modifier,
    onSelect: (String) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    Box(modifier) {
        OutlinedTextField(
            value = value.ifEmpty { "All" },
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = { Text("▼", fontSize = 12.sp) },
            modifier = Modifier.fillMaxWidth()
        )
        Box(
            Modifier
                .matchParentSize()
                .clickable(enabled = options.isNotEmpty()) { query = ""; open = true }
        )
    }
    if (open) {
        // Lambi list (jaise saari panchayat) ke liye search wala popup
        Dialog(onDismissRequest = { open = false }) {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(12.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search $label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val list = listOf("") + options.filter { it.contains(query.trim(), true) }
                    LazyColumn(Modifier.heightIn(max = 380.dp)) {
                        items(list) { option ->
                            Text(
                                option.ifEmpty { "All" },
                                color = if (option.equals(value, true)) QaaBlue else QaaInk,
                                fontWeight = if (option.isEmpty()) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelect(option); open = false }
                                    .padding(vertical = 12.dp, horizontal = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QaaCard(
    b: QaaBeneficiary,
    onCall: () -> Unit,
    onDetails: () -> Unit,
    onCallList: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                b.enterprise.ifEmpty { "-" },
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = QaaInk,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Line(Icons.Default.Person, b.owner)
            if (b.mobile.isNotEmpty()) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onCall)
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Call, null, tint = QaaGreen, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(maskMobileNumber(b.mobile), fontSize = 13.sp, color = QaaGreen,
                        fontWeight = FontWeight.Medium)
                }
            }
            Line(Icons.Default.LocationOn,
                listOf(b.village, b.panchayat, b.block, b.district).filter { it.isNotEmpty() }.joinToString(", "))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onDetails,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(Icons.Default.Info, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("View Details", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onCallList,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.List, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Call List", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun Line(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    if (text.isEmpty()) return
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = QaaMuted, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, fontSize = 13.sp, color = QaaInk, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** View Details: is beneficiary ka poora data (API ke saare bhare fields) + dono photo. */
@Composable
private fun DetailsDialog(b: QaaBeneficiary, onDismiss: () -> Unit) {
    val rows = remember(b) { QaaBeneficiaryLogic.detailRows(b) { maskMobileNumber(it) } }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Beneficiary Details", fontSize = 17.sp, fontWeight = FontWeight.Bold,
                        color = QaaInk, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, "Close") }
                }
                LazyColumn(
                    Modifier.heightIn(max = 520.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Photo("Enterprise photo", b["EnterprisePhotoURL"], Modifier.weight(1f))
                            Photo("Installation photo", b["EnterpriseImageURL"], Modifier.weight(1f))
                        }
                    }
                    items(rows) { (label, value) ->
                        if (value.isEmpty()) {
                            Text(
                                label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = QaaBlue,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(QaaBlueBg)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        } else Column {
                            Text(label, fontSize = 11.sp, color = QaaMuted)
                            Text(value, fontSize = 14.sp, color = QaaInk, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                Button(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Close") }
            }
        }
    }
}

@Composable
private fun Photo(title: String, url: String, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, fontSize = 11.sp, color = QaaMuted)
        if (url.isEmpty()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(QaaBg),
                contentAlignment = Alignment.Center
            ) { Text("No photo", fontSize = 12.sp, color = QaaMuted) }
        } else AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(QaaBg),
            factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.CENTER_CROP } },
            update = { Glide.with(it).load(url).error(R.drawable.camera_alt_70).into(it) }
        )
    }
}

/**
 * Aapki CallSurveyActivity kholta hai. TblBeneficiary nahi hai, isliye seedha Intent:
 * keys wahi jo CallSurveyActivity.leadFromIntent() padhta hai (installation wali bhi).
 */
private fun openCallSurvey(context: Context, b: QaaBeneficiary) {
    context.startActivity(
        Intent(context, CallSurveyActivity::class.java)
            .putExtra("uuid", b.uuid)
            .putExtra("beneficiaryId", b.id)
            .putExtra("district", b.district)
            .putExtra("block", b.block)
            .putExtra("name", b.owner)
            .putExtra("mobile", b.mobile)
            .putExtra("enterprise", b.enterprise)
            // Installation ka data bhi isi list se (survey ke upar wale section ke liye)
            .putExtra("enterpriseType", b["TypeofEnterprise"])
            .putExtra("productiveLoad", b["LoadEnterprisekW"])
            .putExtra("installationDate", CallSurveyLogic.toIsoDate(b["DateofInstallation"]))
            .putExtra("reportedDate", CallSurveyLogic.toIsoDate(b["CompletionDate"]))
            .putExtra("capacity", b["SolarPowerVInstalledkw"].ifEmpty { b["SolarPVInstalledkW"] })
            .putExtra("beforeImageUrl", b["EnterprisePhotoURL"])
            .putExtra("afterImageUrl", b["EnterpriseImageURL"])
    )
}