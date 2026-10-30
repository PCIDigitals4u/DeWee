package com.pci.dewee_bihar.ui

import android.app.ActivityManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.pci.dewee_bihar.ui.clf.ClfListActivity
import com.pci.dewee_bihar.ui.data.db.AppDatabase
import com.pci.dewee_bihar.ui.data.network.MyApi
import com.pci.dewee_bihar.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee_bihar.ui.data.repositry.Repository
import com.pci.dewee_bihar.ui.gp.GPAddActivity
import com.pci.dewee_bihar.ui.login.CustomerProfileActivity
import com.pci.dewee_bihar.ui.login.JeevikaProfileActivity
import com.pci.dewee_bihar.ui.login.TblBeneficiaryActivityCompose
import com.pci.dewee_bihar.ui.login.entrpriseNewBihar.TblBeneficiaryActivityComposeBihar
import com.pci.dewee_bihar.ui.refral.ReffralListActivity
import com.pci.dewee_bihar.ui.refral.ReffralListActivityCompose
import com.pci.dewee_bihar.ui.solar.SolarListActivity
import kotlinx.coroutines.launch
import kotlin.jvm.java

/* ───────────────────────── Theme ───────────────────────── */

private val Forest = Color(0xFF0F4C3A)
private val ForestDeep = Color(0xFF082E23)
private val Paddy = Color(0xFF2E9E6B)
private val Sun = Color(0xFFF2A93B)
private val Sky = Color(0xFF2F80C9)
private val Clay = Color(0xFFD1623F)
private val Plum = Color(0xFF7B4FB3)
private val Teal = Color(0xFF14909A)
private val Canvas = Color(0xFFF4F7F5)
private val Ink = Color(0xFF14231D)
private val InkSoft = Color(0xFF5F6E67)

private val DashColors: ColorScheme = lightColorScheme(
    primary = Forest,
    onPrimary = Color.White,
    background = Canvas,
    surface = Color.White,
    onSurface = Ink,
)

/* ───────────────────────── Models ───────────────────────── */

private data class DashUser(
    val name: String,
    val userName: String,
    val roleId: String?,
    val stateId: Int?,
)

private data class DashItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit,
)

/* ───────────────────────── Activity ───────────────────────── */

class DashboardActivityCompose : AppCompatActivity() {

    private lateinit var repository: Repository
    private lateinit var appDatabase: AppDatabase

    private var dashUser by mutableStateOf<DashUser?>(null)
    private var versionName by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        appDatabase = AppDatabase(this)
        repository = Repository(api, appDatabase)

        versionName = readVersion()

        setContent {
            MaterialTheme(colorScheme = DashColors) {
                DashboardScreen(
                    user = dashUser,
                    version = versionName,
                    items = buildItems(dashUser),
                    onApplicantProgram = { jeevika ->
                        if (jeevika) open(JeevikaProfileActivity::class.java)
                        else open(CustomerProfileActivity::class.java)
                    },
                    onLogoutConfirmed = { clearUserData() },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            val user = repository.getUser()
            dashUser = user?.let {
                DashUser(
                    name = it.Name.orEmpty(),
                    userName = it.UserName.orEmpty(),
                    roleId = it.UserRoleId?.toString(),
                    stateId = it.StateId,
                )
            }
        }
    }

    /* ── Menu cards (same visibility rules as the old XML screen) ── */

    private fun buildItems(user: DashUser?): List<DashItem> {
        val list = mutableListOf(
            DashItem("Beneficiary", "Add & manage", Icons.Default.Person, Paddy) {
                open(TblBeneficiaryActivityComposeBihar::class.java)
            },
            DashItem("Referral", "Refer a household", Icons.Default.Share, Sky) {
                open(ReffralListActivityCompose::class.java)
            },
            DashItem("Solar", "Solar installations", Icons.Default.Star, Sun) {
                open(SolarListActivity::class.java)
            },
            DashItem("CLF", "Cluster federations", Icons.Default.Place, Teal) {
                open(ClfListActivity::class.java)
            },
            DashItem("Reports", "Progress & numbers", Icons.AutoMirrored.Filled.List, Plum) {
                open(ReportDashboardActivity::class.java)
            },

        )

        if (user?.roleId in setOf("2", "6", "7")) {
            list += DashItem("Add GP", "Gram Panchayat", Icons.Default.Add, Clay) {
                open(GPAddActivity::class.java)
            }
        }
        // Applicant card is hidden only for StateId == 1 (same as before)
        if (user?.stateId != 1) {
            list += DashItem("Applicant", "Jeevika / Customer", Icons.Default.Face, Forest) {
                /* handled inside the screen via dialog */
            }
        }
        return list
    }

    private fun open(cls: Class<*>) = startActivity(Intent(this, cls))

    private fun readVersion(): String = try {
        "v" + packageManager.getPackageInfo(packageName, 0).versionName
    } catch (e: PackageManager.NameNotFoundException) {
        e.printStackTrace()
        ""
    }

    private fun clearUserData() {
        try {
            (getSystemService(ACTIVITY_SERVICE) as ActivityManager).clearApplicationUserData()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

/* ───────────────────────── Screen ───────────────────────── */

@Composable
private fun DashboardScreen(
    user: DashUser?,
    version: String,
    items: List<DashItem>,
    onApplicantProgram: (jeevika: Boolean) -> Unit,
    onLogoutConfirmed: () -> Unit,
) {
    var showLogout by remember { mutableStateOf(false) }
    var showProgram by remember { mutableStateOf(false) }

    // Cards are enabled only when StateId == 14 (same as before)
    val enabled = user?.stateId == 14

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Header(user, version, onLogout = { showLogout = true })
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    "What would you like to do?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
            }
            items(items, key = { it.title }) { item ->
                MenuCard(
                    item = item,
                    enabled = enabled,
                    modifier = Modifier.padding(
                        start = if (items.indexOf(item) % 2 == 0) 20.dp else 0.dp,
                        end = if (items.indexOf(item) % 2 == 0) 0.dp else 20.dp,
                    ),
                    onClick = {
                        if (item.title == "Applicant") showProgram = true else item.onClick()
                    },
                )
            }
        }
    }

    if (showProgram) {
        ProgramDialog(
            onDismiss = { showProgram = false },
            onConfirm = { jeevika ->
                showProgram = false
                onApplicantProgram(jeevika)
            },
        )
    }

    if (showLogout) {
        AlertDialog(
            onDismissRequest = { showLogout = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = Color.White,
            title = { Text("Logout", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "क्या आप सच में लॉगआउट करना चाहते हैं?\n\n" +
                            "लॉगआउट करने के बाद आपका सारा लोकल डेटा और सेव जानकारी डिलीट हो जाएगी।",
                    color = InkSoft,
                )
            },
            confirmButton = {
                TextButton(onClick = { showLogout = false; onLogoutConfirmed() }) {
                    Text("हाँ", color = Clay, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogout = false }) { Text("नहीं", color = InkSoft) }
            },
        )
    }
}

/* ───────────────────────── Header ───────────────────────── */

@Composable
private fun Header(user: DashUser?, version: String, onLogout: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
            .background(Brush.linearGradient(listOf(ForestDeep, Forest, Paddy)))
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 16.dp, bottom = 28.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = user?.name?.trim()?.firstOrNull()?.uppercase() ?: "•",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Welcome back",
                        color = Color.White.copy(alpha = 0.75f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        text = user?.name.orEmpty().ifBlank { "—" },
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = onLogout,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f)),
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = "Logout",
                        tint = Color.White,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(user?.userName.orEmpty().ifBlank { "—" })
                if (version.isNotBlank()) Pill(version)
            }
        }
    }
}

@Composable
private fun Pill(text: String) {
    Text(
        text = text,
        color = Color.White,
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.16f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

/* ───────────────────────── Cards ───────────────────────── */

@Composable
private fun MenuCard(
    item: DashItem,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.4f)
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(18.dp)) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(item.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(item.icon, contentDescription = null, tint = item.accent, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text(
                item.title,
                color = Ink,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                item.subtitle,
                color = InkSoft,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/* ───────────────────────── Program dialog ───────────────────────── */

@Composable
private fun ProgramDialog(onDismiss: () -> Unit, onConfirm: (jeevika: Boolean) -> Unit) {
    // null = nothing picked yet, true = Jeevika, false = Applicant
    var selected by remember { mutableStateOf<Boolean?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = Color.White,
        title = { Text("Select program type", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ProgramOption("Jeevika", selected == true) { selected = true }
                ProgramOption("Applicant", selected == false) { selected = false }
            }
        },
        confirmButton = {
            TextButton(onClick = { selected?.let(onConfirm) }, enabled = selected != null) {
                Text("OK", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = InkSoft) } },
    )
}

@Composable
private fun ProgramOption(label: String, checked: Boolean, onClick: () -> Unit) {
    val border = if (checked) Forest else Color(0xFFD9E0DC)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (checked) Forest.copy(alpha = 0.07f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp)
            .then(Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.Transparent,
            border = BorderStroke(1.5.dp, border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = checked, onClick = onClick)
                Text(
                    label,
                    color = if (checked) Forest else Color(0xFF616161),
                    fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}