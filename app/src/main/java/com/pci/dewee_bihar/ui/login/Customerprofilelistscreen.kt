package com.pci.dewee_bihar.ui.login

import android.app.Application
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Build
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
private val SuryaPanelBg = Color(0xFFFFF4E0)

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
    // Form list screen ke andar hi khulta hai (JeevikaStaffListScreen jaisa). Ye sirf notification hai.
    onPmSuryaGharClick: (CustomerProfileEntity) -> Unit = {},
    // Upload + Approved ke baad "Installation" button par (optional notify).
    onInstallationClick: (CustomerProfileEntity, PMSuryaGharEntity) -> Unit = { _, _ -> }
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

    // PM Surya Ghar records keyed by record uuid (= CustomerProfileEntity.uuid)
    val suryaGharMap by viewModel.suryaGharByVerificationId.collectAsState()
    val uploadingSuryaUuids by viewModel.uploadingSuryaGharUuids.collectAsState()

    // Installation records keyed by profileUuid (Room Flow, auto-refresh)
    val installMap by viewModel.installationByProfileUuid.collectAsState()
    val uploadingInstallUuids by viewModel.uploadingInstallationUuids.collectAsState()

    var pendingDeleteUuid by remember { mutableStateOf<String?>(null) }
    var isErrorSnackbar by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val districtNameMap by viewModel.districtNameMap.collectAsState()
    val blockNameMap by viewModel.blockNameMap.collectAsState()
    val panchayatNameMap by viewModel.panchayatNameMap.collectAsState()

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

    // Installation form ke liye: (profile, uska PM Surya Ghar record)
    var installationTarget by remember {
        mutableStateOf<Pair<CustomerProfileEntity, PMSuryaGharEntity>?>(null)
    }

    // ---- Installation form (3rd screen) ----
    val installTarget = installationTarget
    if (installTarget != null) {
        BackHandler { installationTarget = null }
        InstallationFormScreenBihar(
            locationRepository = locationRepository,
            profile = installTarget.first,
            pmRecord = installTarget.second,
            onBack = { installationTarget = null }
        )
        return
    }

    // ---- PM Surya Ghar form: list screen ke andar hi khulta hai ----
    var pmSuryaGharProfile by remember { mutableStateOf<CustomerProfileEntity?>(null) }
    val pmProfile = pmSuryaGharProfile
    if (pmProfile != null) {
        BackHandler { pmSuryaGharProfile = null }
        PMSuryaGharCustomerFormScreen(
            locationRepository = locationRepository,
            profile = pmProfile,
            existing = suryaGharMap[pmProfile.uuid],
            onBack = { pmSuryaGharProfile = null }
        )
        return
    }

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
            SummaryStrip(pendingCount = pendingCount, syncedCount = syncedCount)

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
                                val suryaRecord = suryaGharMap[profile.uuid]
                                val installRecord = installMap[profile.uuid]
                                CustomerProfileCard(
                                    profile = profile,
                                    districtName = districtNameMap[profile.DistrictId] ?: "District ${profile.DistrictId}",
                                    blockName = blockNameMap[profile.BlockId] ?: "Block ${profile.BlockId}",
                                    panchayatName = panchayatNameMap[profile.PanchayatId] ?: "Panchayat ${profile.PanchayatId}",
                                    isUploading = uploadingUuids.contains(profile.uuid),
                                    suryaRecord = suryaRecord,
                                    isSuryaUploading = suryaRecord != null && uploadingSuryaUuids.contains(suryaRecord.uuid),
                                    installRecord = installRecord,
                                    isInstallUploading = installRecord != null && uploadingInstallUuids.contains(installRecord.uuid),
                                    onClick = { onItemClick(profile) },
                                    onEditClick = { onEditClick(profile) },
                                    onDeleteClick = { pendingDeleteUuid = profile.uuid },
                                    onUploadClick = { viewModel.uploadSingleProfile(profile.uuid) },
                                    onPmSuryaGharClick = {
                                        pmSuryaGharProfile = profile
                                        onPmSuryaGharClick(profile)
                                    },
                                    onSuryaEditClick = { pmSuryaGharProfile = profile },
                                    onSuryaUploadClick = { suryaRecord?.let { viewModel.uploadPMSuryaGhar(it.uuid) } },
                                    onInstallationClick = {
                                        suryaRecord?.let {
                                            installationTarget = profile to it   // Installation form kholo (edit me prefill)
                                            onInstallationClick(profile, it)     // optional: caller ko notify
                                        }
                                    },
                                    onInstallUploadClick = {
//                                        installRecord?.let { viewModel.uploadInstallation(it.uuid) }
                                    }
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
// Summary strip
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
// Upload bar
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
// Card
// ---------------------------------------------------------------------------
@Composable
private fun CustomerProfileCard(
    profile: CustomerProfileEntity,
    districtName: String,
    blockName: String,
    panchayatName: String,
    isUploading: Boolean,
    suryaRecord: PMSuryaGharEntity?,
    isSuryaUploading: Boolean,
    installRecord: InstallationEntityBihar?,
    isInstallUploading: Boolean,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onUploadClick: () -> Unit,
    onPmSuryaGharClick: () -> Unit,
    onSuryaEditClick: () -> Unit,
    onSuryaUploadClick: () -> Unit,
    onInstallationClick: () -> Unit,
    onInstallUploadClick: () -> Unit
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

            LocationChipRow(
                districtName = districtName,
                blockName = blockName,
                panchayatName = panchayatName
            )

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

            // ---- PM Surya Ghar flow (only for Recommended = Yes profiles) ----
            if (profile.IsRecommended == true) {
                Spacer(modifier = Modifier.height(8.dp))
                if (suryaRecord != null && installRecord != null) {
                    // Installation save ho gaya: 2 tabs
                    SuryaInstallationTabs(
                        pmRecord = suryaRecord,
                        isPmUploading = isSuryaUploading,
                        installRecord = installRecord,
                        isInstallUploading = isInstallUploading,
                        onPmUpload = onSuryaUploadClick,
                        onInstallEdit = onInstallationClick,   // form existing data prefill karta hai
                        onInstallUpload = onInstallUploadClick
                    )
                } else {
                    PmSuryaGharSection(
                        profileSynced = isSynced,
                        record = suryaRecord,
                        isUploading = isSuryaUploading,
                        onOpenForm = onPmSuryaGharClick,
                        onEdit = onSuryaEditClick,
                        onUpload = onSuryaUploadClick,
                        onInstallation = onInstallationClick
                    )
                }
            }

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

// ---------------------------------------------------------------------------
// PM Surya Ghar — Installation save hone se pehle ka panel:
//  record nahi    -> orange "PM Surya Ghar" button (profile upload hone tak disabled)
//  record hai     -> panel: Reg. ID · Approved/Rejected + sync badge, Upload + Edit
//  upload ke baad -> Upload "Uploaded" (disabled), Edit hide, Approved ho to Installation
// ---------------------------------------------------------------------------
@Composable
private fun PmSuryaGharSection(
    profileSynced: Boolean,
    record: PMSuryaGharEntity?,
    isUploading: Boolean,
    onOpenForm: () -> Unit,
    onEdit: () -> Unit,
    onUpload: () -> Unit,
    onInstallation: () -> Unit
) {
    if (record == null) {
        // Form abhi nahi bhara: button, profile upload hone tak disabled
        Button(
            onClick = onOpenForm,
            enabled = profileSynced,
            modifier = Modifier.fillMaxWidth().height(42.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SuryaOrange, disabledContainerColor = HairlineGrey),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
        ) {
            Icon(
                Icons.Filled.WbSunny, contentDescription = null,
                tint = if (profileSynced) Color.White else MutedText,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (profileSynced) "PM Surya Ghar" else "PM Surya Ghar (upload first)",
                color = if (profileSynced) Color.White else MutedText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
        }
        return
    }

    val synced = record.isExported == 1

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(SuryaPanelBg)
            .padding(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.WbSunny, contentDescription = null, tint = SuryaOrange, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("PM Surya Ghar", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = InkText)
                Text(
                    "Reg. ID: ${record.PMSuryaGharRegistrationID} · ${if (record.IsApproved) "Approved" else "Rejected"}",
                    fontSize = 11.sp, color = SubInkText, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            SyncBadge(isSynced = synced)
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            // Upload
            TextButton(
                onClick = onUpload,
                enabled = !synced && !isUploading,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                if (isUploading) {
                    CircularProgressIndicator(modifier = Modifier.size(12.dp), color = SuryaOrange, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Uploading…", color = SuryaOrange, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                } else {
                    val c = if (synced) MutedText else SuryaOrange
                    Icon(
                        if (synced) Icons.Filled.CheckCircle else Icons.Filled.Send,
                        contentDescription = "Upload PM Surya Ghar",
                        tint = c, modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (synced) "Uploaded" else "Upload", color = c, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }

            if (!synced) {
                // Edit: sirf upload se pehle
                TextButton(
                    onClick = onEdit,
                    enabled = !isUploading,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    val c = if (isUploading) MutedText else SuryaOrange
                    Icon(Icons.Filled.Edit, contentDescription = "Edit PM Surya Ghar", tint = c, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit", color = c, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            } else if (record.IsApproved) {
                // Upload ke baad Edit ki jagah Installation
                TextButton(
                    onClick = onInstallation,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Filled.Build, contentDescription = "Installation", tint = Teal, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Installation", color = Teal, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Installation save hone ke baad 2 tab:
//  Tab 1 "PM Surya Ghar": details + Upload
//  Tab 2 "Installation": details + Upload + Edit (upload ke baad Edit hide)
// ---------------------------------------------------------------------------
@Composable
private fun SuryaInstallationTabs(
    pmRecord: PMSuryaGharEntity,
    isPmUploading: Boolean,
    installRecord: InstallationEntityBihar,
    isInstallUploading: Boolean,
    onPmUpload: () -> Unit,
    onInstallEdit: () -> Unit,
    onInstallUpload: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(SuryaPanelBg)
    ) {
        TabRow(
            selectedTabIndex = tab,
            containerColor = Color.Transparent,
            contentColor = SuryaOrange
        ) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("PM Surya Ghar", fontSize = 12.sp) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Installation", fontSize = 12.sp) })
        }

        Column(modifier = Modifier.padding(10.dp)) {
            if (tab == 0) {
                val synced = pmRecord.isExported == 1
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Reg. ID: ${pmRecord.PMSuryaGharRegistrationID}",
                            fontSize = 12.sp, color = InkText, fontWeight = FontWeight.Medium
                        )
                        Text(
                            if (pmRecord.IsApproved) "Approved" else "Rejected",
                            fontSize = 11.sp, color = SubInkText
                        )
                        // NOTE: field ka naam/type apne PMSuryaGharEntity ke hisaab se adjust karo
                        val approval = pmRecord.ApprovalId?.toString().orEmpty()
                        if (approval.isNotBlank()) {
                            Text("Approval ID: $approval", fontSize = 11.sp, color = SubInkText)
                        }
                    }
                    SyncBadge(isSynced = synced)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(
                        onClick = onPmUpload,
                        enabled = !synced && !isPmUploading,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        if (isPmUploading) {
                            CircularProgressIndicator(modifier = Modifier.size(12.dp), color = SuryaOrange, strokeWidth = 2.dp)
                            Spacer(Modifier.width(5.dp))
                            Text("Uploading…", color = SuryaOrange, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        } else {
                            val c = if (synced) MutedText else SuryaOrange
                            Icon(
                                if (synced) Icons.Filled.CheckCircle else Icons.Filled.Send,
                                contentDescription = "Upload PM Surya Ghar",
                                tint = c, modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (synced) "Uploaded" else "Upload", color = c, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            } else {
                val synced = installRecord.isExported == 1
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Brand: ${installRecord.brandName}",
                            fontSize = 12.sp, color = InkText, fontWeight = FontWeight.Medium
                        )
                        Text(
                            "Capacity: ${installRecord.totalInstalledCapacity} kW · Date: ${installRecord.installationDate}",
                            fontSize = 11.sp, color = SubInkText
                        )
                        Text(
                            "Advance: ₹${installRecord.advancePayment} · Dues: ₹${installRecord.duesAmount}",
                            fontSize = 11.sp, color = SubInkText
                        )
                        if (installRecord.emiAmount > 0.0) {
                            Text(
                                "EMI: ₹${installRecord.emiAmount} · ${installRecord.repaymentDuration}",
                                fontSize = 11.sp, color = SubInkText
                            )
                        }
                    }
                    SyncBadge(isSynced = synced)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(
                        onClick = onInstallUpload,
                        enabled = !synced && !isInstallUploading,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        if (isInstallUploading) {
                            CircularProgressIndicator(modifier = Modifier.size(12.dp), color = Teal, strokeWidth = 2.dp)
                            Spacer(Modifier.width(5.dp))
                            Text("Uploading…", color = Teal, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        } else {
                            val c = if (synced) MutedText else Teal
                            Icon(
                                if (synced) Icons.Filled.CheckCircle else Icons.Filled.Send,
                                contentDescription = "Upload Installation",
                                tint = c, modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (synced) "Uploaded" else "Upload", color = c, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    // Upload ke baad Edit hide
                    if (!synced) {
                        TextButton(
                            onClick = onInstallEdit,
                            enabled = !isInstallUploading,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit Installation", tint = Teal, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Edit", color = Teal, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

private fun maskAadhaar(aadhaar: String): String {
    if (aadhaar.length < 4) return aadhaar
    return "XXXX-XXXX-" + aadhaar.takeLast(4)
}

fun maskMobileNumber(number: String?): String {
    if (number.isNullOrBlank()) return ""

    val digitsOnly = number.filter { it.isDigit() }

    return if (digitsOnly.length <= 4) {
        digitsOnly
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

@Composable
private fun LocationChipRow(districtName: String, blockName: String, panchayatName: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LocationChip(label = "Dist", value = districtName, modifier = Modifier.weight(1f))
            LocationChip(label = "Block", value = blockName, modifier = Modifier.weight(1f))
        }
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