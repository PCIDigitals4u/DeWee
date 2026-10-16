package com.pci.dewee.ui.solar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pci.dewee.R
import com.pci.dewee.utill.maskMobileNumber

private val SyncedGreen = Color(0xFF2E7D32)
private val SyncedGreenBg = Color(0xFFE8F5E9)
private val PendingOrange = Color(0xFFE65100)
private val PendingOrangeBg = Color(0xFFFFF3E0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SolarListScreenCompose(
    items: List<AddSolarDataSaveRoom>,
    versionName: String,
    onBack: () -> Unit,
    onAddClick: () -> Unit,
    onUpload: (AddSolarDataSaveRoom) -> Unit,
    onDelete: (AddSolarDataSaveRoom) -> Unit
) {
    val primary = colorResource(R.color.purple_700)
    var query by rememberSaveable { mutableStateOf("") }
    var uploadTarget by remember { mutableStateOf<AddSolarDataSaveRoom?>(null) }
    var deleteTarget by remember { mutableStateOf<AddSolarDataSaveRoom?>(null) }

    val filtered = remember(items, query) {
        if (query.isBlank()) items
        else items.filter {
            (it.NameofOwner ?: "").contains(query, ignoreCase = true) ||
                    (it.NameofEnterprise ?: "").contains(query, ignoreCase = true) ||
                    (it.PrimaryMobileNo ?: "").contains(query)
        }
    }
    val pendingCount = remember(items) { items.count { it.isExported != 1 } }

    Scaffold(
        containerColor = Color(0xFFF5F5FA),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Solar Shop List", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text(
                            "${items.size} records • $pendingCount pending",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Text(
                        "v$versionName",
                        modifier = Modifier.padding(end = 16.dp),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = primary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddClick,
                containerColor = primary,
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add Shop") }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                placeholder = { Text("Search by owner, enterprise or mobile no.") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    AnimatedVisibility(visible = query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                keyboardOptions = KeyboardOptions.Default,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = primary,
                    unfocusedBorderColor = Color(0xFFDDDDE6)
                )
            )

            if (filtered.isEmpty()) {
                EmptyState(isSearching = query.isNotBlank())
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filtered, key = { it.uuid }) { item ->
                        SolarItemCard(
                            item = item,
                            primary = primary,
                            onUploadClick = { uploadTarget = item },
                            onDeleteClick = { deleteTarget = item }
                        )
                    }
                }
            }
        }
    }

    uploadTarget?.let { target ->
        AlertDialog(
            onDismissRequest = {},
            icon = { Icon(Icons.Default.CloudUpload, contentDescription = null, tint = primary) },
            title = { Text("Confirm Upload") },
            text = { Text("Once uploaded, you won't be able to change this record. Do you want to continue?") },
            confirmButton = {
                TextButton(onClick = { uploadTarget = null; onUpload(target) }) { Text("Yes") }
            },
            dismissButton = {
                TextButton(onClick = { uploadTarget = null }) { Text("Cancel") }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            icon = { Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFC62828)) },
            title = { Text("Delete record?") },
            text = { Text("This will permanently delete the record for ${target.NameofOwner ?: "this owner"}.") },
            confirmButton = {
                TextButton(onClick = { deleteTarget = null; onDelete(target) }) {
                    Text("Delete", color = Color(0xFFC62828))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SolarItemCard(
    item: AddSolarDataSaveRoom,
    primary: Color,
    onUploadClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val synced = item.isExported == 1

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Store, contentDescription = null, tint = primary)
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = item.NameofEnterprise ?: "-",
                    modifier = Modifier.weight(1f),
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(8.dp))
                StatusChip(synced)
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = Color(0xFFEEEEF3))
            Spacer(Modifier.height(12.dp))

            InfoRow(Icons.Default.Person, item.NameofOwner ?: "-")
            Spacer(Modifier.height(6.dp))
            InfoRow(Icons.Default.Phone, maskMobileNumber(item.PrimaryMobileNo))
            Spacer(Modifier.height(6.dp))
            InfoRow(Icons.Default.LocationOn, item.Location ?: "-")

            if (!synced) {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onUploadClick,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = primary)
                    ) {
                        Icon(Icons.Default.CloudUpload, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Upload")
                    }
                    OutlinedButton(
                        onClick = onDeleteClick,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFC62828)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFC62828))
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, fontSize = 14.sp, color = Color(0xFF424242), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StatusChip(synced: Boolean) {
    val fg = if (synced) SyncedGreen else PendingOrange
    val bg = if (synced) SyncedGreenBg else PendingOrangeBg
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            if (synced) Icons.Default.CheckCircle else Icons.Default.Schedule,
            contentDescription = null, tint = fg, modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            if (synced) "Synced" else "Pending",
            color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun EmptyState(isSearching: Boolean) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            if (isSearching) Icons.Default.SearchOff else Icons.Default.Store,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = Color(0xFFB0B0C0)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            if (isSearching) "No matching records" else "No solar shops added yet",
            fontWeight = FontWeight.SemiBold, fontSize = 16.sp
        )
        Spacer(Modifier.height(4.dp))
        Text(
            if (isSearching) "Try a different name or mobile number" else "Tap “Add Shop” to create one",
            color = Color.Gray, fontSize = 13.sp
        )
    }
}