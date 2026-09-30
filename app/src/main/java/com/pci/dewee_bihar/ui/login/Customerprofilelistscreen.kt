package com.pci.dewee_bihar.ui.login

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Wc
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pci.dewee_bihar.ui.data.db.CustomerProfileEntity
import com.pci.dewee_bihar.ui.data.repositry.Repository

// ---------------------------------------------------------------------------
// Design tokens
// A field data-collection app for rural beneficiary records — earthy and
// trustworthy rather than generic "Material blue on white." Deep teal reads
// as official/on-duty, warm paper background is easy on the eyes for long
// field sessions, amber/moss carry the sync-status meaning throughout.
// ---------------------------------------------------------------------------
private val Teal = Color(0xFF0F6B5C)
private val PaperBg = Color(0xFFF6F4EF)
private val CardBg = Color(0xFFFFFFFF)
private val HairlineGrey = Color(0xFFE7E3D8)
private val InkText = Color(0xFF262420)
private val SubInkText = Color(0xFF6F6A60)
private val MutedText = Color(0xFFA39D8F)

private val SyncedGreen = Color(0xFF3D7A4C)
private val SyncedGreenBg = Color(0xFFE6F0E6)
private val PendingAmber = Color(0xFFC97A2B)
private val PendingAmberBg = Color(0xFFF7E9D6)
private val DangerRed = Color(0xFFB3413A)

// PM Surya Ghar button — solar/saffron orange, distinct from the teal actions
private val SuryaOrange = Color(0xFFE8890C)

// Location chip accent — a soft teal-tinted "place" tag distinct from the
// sync-status colors, so District/Block/Panchayat reads as geography, not status.
private val LocationChipBg = Color(0xFFEAF1EF)
private val LocationChipFg = Color(0xFF2E6E5F)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerProfileListScreen(
    locationRepository: Repository,
    onBack: () -> Unit = {},
    onItemClick: (CustomerProfileEntity) -> Unit = {},
    onEditClick: (CustomerProfileEntity) -> Unit = {},
    onAddClick: () -> Unit = {},
    onPmSuryaGharClick: (CustomerProfileEntity) -> Unit = {}   // NEW: PM Surya Ghar button tap
) {
    val context = LocalContext.current
    val application = context.applicationContext as Application

    val viewModel: CustomerProfileViewModel = viewModel(
        factory = CustomerProfileViewModelFactory(application, locationRepository)
    )
    val uploadEvent by viewModel.uploadEvent.collectAsState()
    val profiles by viewModel.profiles.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isUploading by viewModel.isUploading.collectAsState()
    val uploadingUuids by viewModel.uploadingUuids.collectAsState()


    var pendingDeleteUuid by remember { mutableStateOf<String?>(null) }
    var isErrorSnackbar by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val districtNameMap by viewModel.districtNameMap.collectAsState()
    val blockNameMap by viewModel.blockNameMap.collectAsState()
    val panchayatNameMap by viewModel.panchayatNameMap.collectAsState()
    // Message aate hi Snackbar dikhao, fir clear kar do
    LaunchedEffect(uploadEvent) {
        val event = uploadEvent
        if (event != null) {
            isErrorSnackbar = event is CustomerProfileViewModel.UploadEvent.Failure
            val message = when (event) {
                is CustomerProfileViewModel.UploadEvent.Success -> event.message
                is CustomerProfileViewModel.UploadEvent.Failure -> event.message
            }
            snackbarHostState.showSnackbar(message)
            viewModel.consumeUploadEvent()
        }
    }

    val pendingCount = profiles.count { it.isExported != 1 }
    val syncedCount = profiles.size - pendingCount

    Scaffold(
        containerColor = PaperBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "Customer profiles",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp,
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadProfiles(1) }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Teal,
                    titleContentColor = Color.White
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddClick,
                containerColor = Teal,
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add new profile")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            // ---- Summary strip: field worker's upload backlog at a glance ----
            SummaryStrip(pendingCount = pendingCount, syncedCount = syncedCount)

            // ---- Single upload action, as requested ----
            UploadBar(
                pendingCount = pendingCount,
                isUploading = isUploading,
                onUploadClick = { viewModel.uploadPendingProfiles() }
            )

            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    isLoading && profiles.isEmpty() -> {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center),
                            color = Teal
                        )
                    }
                    profiles.isEmpty() -> {
                        EmptyState(modifier = Modifier.align(Alignment.Center))
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(profiles, key = { it.uuid }) { profile ->
                                CustomerProfileCard(
                                    profile = profile,
                                    districtName = districtNameMap[profile.DistrictId] ?: "District ${profile.DistrictId}",
                                    blockName = blockNameMap[profile.BlockId] ?: "Block ${profile.BlockId}",
                                    panchayatName = panchayatNameMap[profile.PanchayatId] ?: "Panchayat ${profile.PanchayatId}",
                                    isUploading = uploadingUuids.contains(profile.uuid),
                                    onClick = { onItemClick(profile) },
                                    onEditClick = { onEditClick(profile) },
                                    onDeleteClick = { pendingDeleteUuid = profile.uuid },
                                    onUploadClick = { viewModel.uploadSingleProfile(profile.uuid) },
                                    onPmSuryaGharClick = { onPmSuryaGharClick(profile) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteUuid?.let { uuid ->
        AlertDialog(
            onDismissRequest = { pendingDeleteUuid = null },
            title = { Text("Delete this profile?", fontWeight = FontWeight.SemiBold) },
            text = { Text("This removes the locally saved record. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteProfile(uuid)
                    pendingDeleteUuid = null
                }) {
                    Text("Delete", color = DangerRed, fontWeight = FontWeight.Medium)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteUuid = null }) {
                    Text("Cancel", color = SubInkText)
                }
            },
            containerColor = CardBg
        )
    }
}

// ---------------------------------------------------------------------------
// Summary strip — one glance tells the field worker their backlog
// ---------------------------------------------------------------------------
@Composable
private fun SummaryStrip(pendingCount: Int, syncedCount: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Teal)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        StatItem(label = "Pending", value = pendingCount, color = Color(0xFFFFD9A6))
        StatItem(label = "Synced", value = syncedCount, color = Color(0xFFC7E6CC))
    }
}

@Composable
private fun StatItem(label: String, value: Int, color: Color) {
    Column {
        Text(
            value.toString(),
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            label,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// ---------------------------------------------------------------------------
// Upload bar — the one requested upload button
// ---------------------------------------------------------------------------
@Composable
private fun UploadBar(
    pendingCount: Int,
    isUploading: Boolean,
    onUploadClick: () -> Unit
) {
    val hasPending = pendingCount > 0

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = CardBg,
        shadowElevation = 2.dp
    ) {
        Button(
            onClick = onUploadClick,
            enabled = hasPending && !isUploading,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .height(48.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Teal,
                disabledContainerColor = HairlineGrey
            )
        ) {
            if (isUploading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Uploading…", color = Color.White, fontWeight = FontWeight.SemiBold)
            } else {
                Icon(
                    Icons.Filled.Send,
                    contentDescription = null,
                    tint = if (hasPending) Color.White else MutedText,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (hasPending) "Upload $pendingCount pending profile${if (pendingCount == 1) "" else "s"}" else "All profiles uploaded",
                    color = if (hasPending) Color.White else MutedText,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Empty state
// ---------------------------------------------------------------------------
@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(HairlineGrey),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.Inbox, contentDescription = null, tint = MutedText, modifier = Modifier.size(28.dp))
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            "No profiles yet",
            color = InkText,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            "Tap + to record your first customer profile.",
            color = SubInkText,
            fontSize = 13.sp
        )
    }
}

// ---------------------------------------------------------------------------
// Card — signature element: initials avatar + status accent bar
// ---------------------------------------------------------------------------
@Composable
private fun CustomerProfileCard(
    profile: CustomerProfileEntity,
    districtName: String,
    blockName: String,
    panchayatName: String,
    isUploading: Boolean,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onUploadClick: () -> Unit,
    onPmSuryaGharClick: () -> Unit
) {
    val isSynced = profile.isExported == 1
    val accent = if (isSynced) SyncedGreen else PendingAmber
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CardBg)
            .clickable { onClick() }
    ) {
        // Status accent bar
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(accent)
        )

        Column(
            modifier = Modifier
                .padding(14.dp)
                .weight(1f)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                InitialsAvatar(name = profile.ApplicantName, color = accent)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.ApplicantName,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = InkText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "S/O, D/O ${profile.FatherHusbandName}",
                        fontSize = 12.sp,
                        color = SubInkText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SyncBadge(isSynced = isSynced)
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = HairlineGrey, thickness = 1.dp)
            Spacer(modifier = Modifier.height(10.dp))

            InfoRow(
                icon = Icons.Filled.Phone,
                text = maskMobileNumber(profile.MobileNumber)
            )
            Spacer(modifier = Modifier.height(4.dp))
            InfoRow(icon = Icons.Filled.LocationOn, text = "${profile.VillageWard} · PIN ${profile.PinCode}")

            Spacer(modifier = Modifier.height(8.dp))

            // ---- District / Block / Panchayat — shown as small location chips ----
            LocationChipRow(
                districtName = districtName,
                blockName = blockName,
                panchayatName = panchayatName
            )

            // ---- Expanded details: PAN, email, DOB, gender, address, SHG info ----
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(10.dp))
                    if (!profile.PANNumber.isNullOrBlank()) {
                        InfoRow(icon = Icons.Filled.Badge, text = "PAN: ${profile.PANNumber}")
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    InfoRow(icon = Icons.Filled.Email, text = profile.EmailId)
                    Spacer(modifier = Modifier.height(4.dp))
                    InfoRow(icon = Icons.Filled.Wc, text = "${profile.Gender} · DOB ${profile.DOB}")
                    if (!profile.AlternateMobileNumber.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        InfoRow(
                            icon = Icons.Filled.Phone,
                            text = profile.AlternateMobileNumber?.takeIf { it.isNotBlank() }
                                ?.let { "Alt: ${maskMobileNumber(it)}" }
                                ?: "Alt: Not available"
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    InfoRow(icon = Icons.Filled.Home, text = profile.SiteAddress)
                    if (profile.IsSHGMember) {
                        Spacer(modifier = Modifier.height(4.dp))
                        val shgLine = listOfNotNull(
                            profile.SHGName?.takeIf { it.isNotBlank() },
                            profile.VOName?.takeIf { it.isNotBlank() },
                            profile.CLFName?.takeIf { it.isNotBlank() }
                        ).joinToString(" · ")
                        InfoRow(
                            icon = Icons.Filled.Groups,
                            text = if (shgLine.isNotBlank()) "SHG: $shgLine" else "SHG member"
                        )
                    }
                    if (profile.IsRegisteredInPMSGY) {
                        Spacer(modifier = Modifier.height(4.dp))
                        InfoRow(icon = Icons.Filled.CheckCircle, text = "Registered in PMSGY")
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ---- Expand / collapse toggle ----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (expanded) "Less details" else "More details",
                    fontSize = 12.sp,
                    color = Teal,
                    fontWeight = FontWeight.Medium
                )
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = Teal,
                    modifier = Modifier.size(16.dp)
                )
            }

            // ---- PM Surya Ghar: only for saved profiles where Recommendation = Yes ----
            // (IsRecommended is Boolean? — null / false profiles don't get this button.)
            // Button stays visible once Recommended = Yes, but is disabled (greyed
            // out) until the profile is actually uploaded/synced, so the field
            // worker can see it's coming but can't tap it before the data is on
            // the server.
           /* if (profile.IsRecommended == true) {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onPmSuryaGharClick,
                    enabled = isSynced,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SuryaOrange,
                        disabledContainerColor = HairlineGrey
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                ) {
                    Icon(
                        Icons.Filled.WbSunny,
                        contentDescription = null,
                        tint = if (isSynced) Color.White else MutedText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isSynced) "PM Surya Ghar" else "PM Surya Ghar (upload first)",
                        color = if (isSynced) Color.White else MutedText,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }*/

            Spacer(modifier = Modifier.height(4.dp))
            HorizontalDivider(color = HairlineGrey, thickness = 1.dp)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.DateRange,
                        contentDescription = null,
                        tint = MutedText,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(profile.ApplicationDate, fontSize = 12.sp, color = MutedText)
                }

                // ---- Upload / Edit / Delete — all hidden once the profile is synced ----
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isSynced) {
                        TextButton(
                            onClick = onUploadClick,
                            enabled = !isUploading,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            if (isUploading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(12.dp),
                                    color = Teal,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Uploading…", color = Teal, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            } else {
                                Icon(
                                    Icons.Filled.Send,
                                    contentDescription = "Upload this profile",
                                    tint = Teal,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Upload", color = Teal, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                        }

                        TextButton(
                            onClick = onEditClick,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                Icons.Filled.Edit,
                                contentDescription = "Edit",
                                tint = Teal,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit", color = Teal, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }

                        TextButton(
                            onClick = onDeleteClick,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Delete",
                                tint = DangerRed,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Delete", color = DangerRed, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

/** Shows only the last 4 digits — full Aadhaar shouldn't sit exposed in a scrollable list. */
private fun maskAadhaar(aadhaar: String): String {
    if (aadhaar.length < 4) return aadhaar
    return "XXXX-XXXX-" + aadhaar.takeLast(4)
}
fun maskMobileNumber(number: String?): String {
    if (number.isNullOrBlank()) return ""

    val digitsOnly = number.filter { it.isDigit() }

    return if (digitsOnly.length <= 4) {
        digitsOnly // agar 4 ya usse kam digits hain, mask karne ki zaroorat nahi
    } else {
        val lastFour = digitsOnly.takeLast(4)
        val maskedPart = "X".repeat(digitsOnly.length - 4)
        "$maskedPart$lastFour"
    }
}

@Composable
private fun InitialsAvatar(name: String, color: Color) {
    val initials = name.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "?" }

    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Text(initials, color = color, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable
private fun InfoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = SubInkText, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text, fontSize = 13.sp, color = SubInkText, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ---------------------------------------------------------------------------
// Location chips — District / Block / Panchayat, wrapped in a scroll-free
// row of small pills so the card stays readable even on narrow screens.
// ---------------------------------------------------------------------------
@Composable
private fun LocationChipRow(districtName: String, blockName: String, panchayatName: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // District + Block share the row — usually short names
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LocationChip(label = "Dist", value = districtName, modifier = Modifier.weight(1f))
            LocationChip(label = "Block", value = blockName, modifier = Modifier.weight(1f))
        }

        // Panchayat gets the full width — names here tend to run longer
        LocationChip(
            label = "Panchayat",
            value = panchayatName,
            modifier = Modifier.fillMaxWidth()
        )
    }
}


@Composable
private fun LocationChip(label: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(LocationChipBg)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Filled.LocationOn,
            contentDescription = null,
            tint = LocationChipFg,
            modifier = Modifier.size(11.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Column(modifier = Modifier.weight(1f, fill = false)) {
            Text(
                label,
                fontSize = 9.sp,
                color = LocationChipFg.copy(alpha = 0.75f),
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
            Text(
                value,
                fontSize = 12.sp,
                color = LocationChipFg,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SyncBadge(isSynced: Boolean) {
    val bg = if (isSynced) SyncedGreenBg else PendingAmberBg
    val fg = if (isSynced) SyncedGreen else PendingAmber

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isSynced) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = fg, modifier = Modifier.size(11.dp))
            Spacer(modifier = Modifier.width(3.dp))
        }
        Text(
            if (isSynced) "Synced" else "Pending",
            color = fg,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}