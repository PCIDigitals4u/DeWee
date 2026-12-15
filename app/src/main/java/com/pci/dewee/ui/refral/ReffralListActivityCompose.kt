package com.pci.dewee.ui.refral

import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.lifecycleScope
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.network.RetrofitClient
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.login.FormComposeActivity
import com.pci.dewee.utill.NetworkUtils
import com.pci.dewee.utill.maskMobileNumber
import com.pixplicity.easyprefs.library.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val AUTH_TOKEN =
    "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg=="

/** BADLO: jis Activity me SamridhiFlow(...) khulta hai, uska naam yahan likhein. */
private val SMD_LEAD_ACTIVITY: Class<*> = FormComposeActivity::class.java

/* ───────────────────────── Referral View (API) state ───────────────────────── */

private sealed interface ReferralViewState {
    object Loading : ReferralViewState
    data class Success(val rows: List<Pair<String, String>>) : ReferralViewState
    data class Error(val message: String) : ReferralViewState
}

/* ───────────────────────── Theme ───────────────────────── */

private val Forest = Color(0xFF0F4C3A)
private val ForestDeep = Color(0xFF082E23)
private val Paddy = Color(0xFF2E9E6B)
private val Sun = Color(0xFFF2A93B)
private val Sky = Color(0xFF2F80C9)
private val Clay = Color(0xFFD1623F)
private val Canvas = Color(0xFFF4F7F5)
private val Ink = Color(0xFF14231D)
private val InkSoft = Color(0xFF5F6E67)

private val ReferralColors: ColorScheme = lightColorScheme(
    primary = Forest,
    onPrimary = Color.White,
    background = Canvas,
    surface = Color.White,
    onSurface = Ink,
)

/* ───────────────────────── Load result holder ───────────────────────── */

private data class LoadResult(
    val data: List<AddRefferalSaveModel>,
    val used: Set<Int>,
    val districts: Map<Int, String>,
    val blocks: Map<Int, String>,
    val enterprises: Map<Int, String>,
)

/* ───────────────────────── Activity ───────────────────────── */

class ReffralListActivityCompose : AppCompatActivity() {

    private lateinit var repository: Repository
    private lateinit var appDatabase: AppDatabase

    private var referrals by mutableStateOf<List<AddRefferalSaveModel>>(emptyList())

    /** ReferralIds that are already used -> "Upload image" is hidden for these. */
    private var usedReferralIds by mutableStateOf<Set<Int>>(emptySet())
    private var isLoading by mutableStateOf(true)
    private var isUploading by mutableStateOf(false)
    private var versionName by mutableStateOf("")

    /** Id -> display name maps for the filter dropdowns (loaded from Room master tables). */
    private var districtNames by mutableStateOf<Map<Int, String>>(emptyMap())
    private var blockNames by mutableStateOf<Map<Int, String>>(emptyMap())
    private var enterpriseNames by mutableStateOf<Map<Int, String>>(emptyMap())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        appDatabase = AppDatabase(this)
        repository = Repository(api, appDatabase)

        versionName = readVersion()

        setContent {
            MaterialTheme(colorScheme = ReferralColors) {
                ReferralListScreen(
                    referrals = referrals,
                    usedReferralIds = usedReferralIds,
                    isLoading = isLoading,
                    isUploading = isUploading,
                    version = versionName,
                    districtNames = districtNames,
                    blockNames = blockNames,
                    enterpriseNames = enterpriseNames,
                    onBack = { finish() },
                    onAdd = { startActivity(Intent(this, AddReffralFormCompose::class.java)) },
                    onItemClick = { toast("Selected: ${it.NameofOwner}") },
                    onUploadData = { uploadReferral(it) },
                    onUploadImage = { openImageForm(it) },
                    onEdit = { openEdit(it) },
                    onDelete = { deleteReferral(it) },
                    onFetchReferralView = { fetchReferralView(it) },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadReferrals()
    }

    /* ── Data ── */

    private fun loadReferrals() {
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                val all = repository.getAllReffralData()
                val usedIds = all
                    .filter { repository.isReferralUsed(it.ReferralId) }
                    .map { it.ReferralId }
                    .toSet()

                // District id -> name
                // NOTE: check the field names of your District entity
                val dNames = repository.getDistrictsByState()
                    .associate { it.DistrictId_pk to it.DistrictName }

                // Block id -> name (only for districts present in the saved data)
                // NOTE: check the field names of your Block entity
                val bNames = HashMap<Int, String>()
                all.map { it.DistrictId }.distinct().forEach { dId ->
                    repository.getBlocksByDistrict(dId).forEach { b ->
                        bNames[b.BlockId_pk] = b.BlockName
                    }
                }

                // Type of enterprise id -> name
                // NOTE: check the field names of your TypeOfEnterPrise entity
                val eNames = repository.getAllTypeOfEnterPrise()
                    .associate { it.BusinessType_Id to it.BusinessTypeInEng }

                LoadResult(all, usedIds, dNames, bNames, eNames)
            }

            referrals = result.data
            usedReferralIds = result.used
            districtNames = result.districts
            blockNames = result.blocks
            enterpriseNames = result.enterprises
            isLoading = false
        }
    }

    /* ── Upload data (same flow as the old adapter) ── */

    private fun uploadReferral(item: AddRefferalSaveModel) {
        if (item.isExported == 1) {
            toast("Data already uploaded!")
            return
        }
        if (!NetworkUtils.isNetworkAvailable(this)) {
            toast("You don't have internet connection")
            return
        }

        lifecycleScope.launch {
            isUploading = true
            try {
                // keep a local JSON copy in Downloads before uploading
                val json = Gson().toJson(item)
                withContext(Dispatchers.IO) {
                    saveTextLocally(
                        json,
                        "beneficiary_data_reffral_${item.NameofOwner}_${item.PrimaryMobileNo}.json"
                    )
                }

                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.uploadReffralData(
                        AUTH_TOKEN, item).execute()
                }

                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        if (body.success) {
                            item.ReferralId = body.ReferralId_pk
                            withContext(Dispatchers.IO) {
                                repository.saveReffralLocalData(item)
                                repository.updateIsExportedReffralData(item.uuid, 1)
                            }
                            item.isExported = 1
                            toast(body.message)
                            loadReferrals()
                        } else {
                            toast(body.message)
                        }
                    }
                } else {
                    toast("Failed to upload data")
                }
            } catch (e: Exception) {
                toast("Error: ${e.message}")
            } finally {
                isUploading = false
            }
        }
    }

    /* ── Referral View: APIServiceToken/ReferralView ── */

    private suspend fun fetchReferralView(item: AddRefferalSaveModel): ReferralViewState {
        if (item.uuid.isBlank()) return ReferralViewState.Error("Invalid referral")
        if (!NetworkUtils.isNetworkAvailable(this)) {
            return ReferralViewState.Error("You don't have internet connection")
        }
        return try {
            val response = withContext(Dispatchers.IO) {
                RetrofitClient.instance.getReferralView(AUTH_TOKEN, item.uuid).execute()
            }
            if (!response.isSuccessful) {
                return ReferralViewState.Error("Failed to load details (HTTP ${response.code()})")
            }
            val root = response.body() ?: return ReferralViewState.Error("Empty response")

            val ok = root.get("success")?.takeIf { it.isJsonPrimitive }?.asBoolean ?: true
            if (!ok) {
                val msg = root.get("message")?.takeIf { it.isJsonPrimitive }?.asString
                return ReferralViewState.Error(msg ?: "No data found")
            }

            // "Data" object / array ke andar ho sakta hai, warna root hi.
            val data = root.entrySet()
                .firstOrNull { it.key.equals("data", ignoreCase = true) }
                ?.value.firstObject() ?: root

            fun api(vararg keys: String) = data.findValue(*keys)
            fun yes(v: String?) = v != null && (v.equals("true", true) || v == "1" || v.equals("yes", true))

            // API value pehle, na mile to phone me saved value
            val state = api("StateName")
                ?: item.StateId?.let { "ID $it" } ?: "-"
            val district = api("DistrictName")
                ?: districtNames[item.DistrictId] ?: "ID ${item.DistrictId}"
            val block = api("BlockName")
                ?: blockNames[item.BlockId] ?: "ID ${item.BlockId}"
            val enterpriseBase = api("TypeofEnterpriseName")
                ?: enterpriseNames[item.TypeofEnterprise] ?: "ID ${item.TypeofEnterprise}"
            val enterpriseOther = api("Other_TypeofEnterprise")
            val enterprise = if (enterpriseOther != null) "$enterpriseBase ($enterpriseOther)" else enterpriseBase
            val addedStatus = api("IsBeneficiaryProcessed")
                ?.let { yes(it) } ?: item.IsBeneficiaryProcessed

            ReferralViewState.Success(
                listOf(
                    "Referral Date" to formatApiDate(api("ReferralDate") ?: item.ReferralDate),
                    "State" to state,
                    "District" to district,
                    "Block" to block,
                    "Address" to (api("Address") ?: item.Address).orDash(),
                    "Name of Owner" to (api("NameofOwner") ?: item.NameofOwner).orDash(),
                    "Type of Enterprise" to enterprise,
                    "Primary Mobile Number" to lastFourDigits(api("PrimaryMobileNo") ?: item.PrimaryMobileNo),
                    "Version" to (api("Version") ?: item.Version).orDash(),
                    "Added Enterprise Status" to if (addedStatus) "Yes" else "No",
                )
            )
        } catch (e: Exception) {
            Log.e("REFERRAL_VIEW", "failed", e)
            ReferralViewState.Error("Error: ${e.message}")
        }
    }

    /* ── Other actions ── */

    private fun openImageForm(item: AddRefferalSaveModel) {
        if (item.isExported == 0) {
            toast("Please upload data first")
            return
        }
        // SMD login: purana form nahi, SMD consent + lead form
        if (Prefs.getString("TypeOfApplication", "").equals("SMD", ignoreCase = true)) {
            startActivity(
                Intent(this, SMD_LEAD_ACTIVITY)
                    .putExtra("referralData", item)
                    .putLeadPreset(
                        referralId = item.ReferralId,
                        ownerName = item.NameofOwner,
                        mobile = item.PrimaryMobileNo,
                        district = districtNames[item.DistrictId],
                        block = blockNames[item.BlockId],
                        enterpriseType = enterpriseNames[item.TypeofEnterprise],
                        address = item.Address,
                    )
            )
            return
        }
        startActivity(
            Intent(this, FormComposeActivity::class.java).putExtra("referralData", item)
        )
    }

    private fun openEdit(item: AddRefferalSaveModel) {
        startActivity(
            Intent(this, AddReffralFormCompose::class.java).putExtra("referralData", item)
        )
    }

    private fun deleteReferral(item: AddRefferalSaveModel) {
        if (item.isExported != 0) {
            toast("Cannot delete exported data!")
            return
        }
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { repository.deleteReffralByUUID(item.uuid) }
            toast("Record deleted successfully!")
            loadReferrals()
        }
    }

    /* ── Helpers ── */

    private fun toast(msg: String?) =
        Toast.makeText(this, msg.orEmpty(), Toast.LENGTH_SHORT).show()

    private fun readVersion(): String = try {
        "v" + packageManager.getPackageInfo(packageName, 0).versionName
    } catch (e: PackageManager.NameNotFoundException) {
        e.printStackTrace()
        ""
    }

    private fun saveTextLocally(textData: String, fileName: String) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                uri?.let {
                    contentResolver.openOutputStream(it)?.use { out ->
                        out.write(textData.toByteArray())
                        out.flush()
                    }
                    Log.d("TXT_SAVE", "TXT saved at: $it")
                } ?: Log.e("TXT_SAVE_ERROR", "Failed to create file")
            } else {
                val file = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    fileName
                )
                file.writeText(textData, Charsets.UTF_8)
                Log.d("TXT_SAVE", "TXT saved at: ${file.absolutePath}")
            }
        } catch (e: Exception) {
            Log.e("TXT_SAVE_ERROR", "Error saving TXT: ${e.message}")
        }
    }
}

/* ───────────────────────── JSON / format helpers ───────────────────────── */

private fun String?.orDash(): String = this?.trim()?.takeIf { it.isNotEmpty() && it != "null" } ?: "-"

/** Object ho to wahi, array ho to pehla object, warna null. */
private fun JsonElement?.firstObject(): JsonObject? = when {
    this == null || isJsonNull -> null
    isJsonObject -> asJsonObject
    isJsonArray && asJsonArray.size() > 0 && asJsonArray[0].isJsonObject -> asJsonArray[0].asJsonObject
    else -> null
}

private fun normKey(k: String) = k.replace("_", "").lowercase()

/** Keys case-insensitive; nested objects me bhi dhundta hai. Pehli non-null primitive value deta hai. */
private fun JsonObject.findValue(vararg keys: String): String? {
    for (wanted in keys) {
        val w = normKey(wanted)
        for ((k, v) in entrySet()) {
            if (normKey(k) == w && v.isJsonPrimitive) {
                val text = v.asString.trim()
                if (text.isNotEmpty() && text != "null") return text
            }
        }
    }
    for ((_, v) in entrySet()) {
        val child = if (v.isJsonObject) v.asJsonObject else null
        child?.findValue(*keys)?.let { return it }
    }
    return null
}

/** "/Date(1747333800000)/", "2026-06-12T10:00:00" ya "2026-06-12" -> dd-MMM-yyyy */
private fun formatApiDate(raw: String?): String {
    if (raw.isNullOrBlank()) return "-"
    Regex("/Date\\((-?\\d+)").find(raw)?.groupValues?.get(1)?.toLongOrNull()?.let {
        return SimpleDateFormat("dd-MMM-yyyy", Locale.US).format(Date(it))
    }
    val day = raw.substringBefore("T").trim()
    return try {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(day)
        if (parsed != null) SimpleDateFormat("dd-MMM-yyyy", Locale.US).format(parsed) else day
    } catch (e: Exception) {
        day
    }
}

/** Sirf last 4 digits dikhte hain: ******1234 */
private fun lastFourDigits(raw: String?): String {
    val digits = raw.orEmpty().filter { it.isDigit() }
    return if (digits.length < 4) "-" else "******" + digits.takeLast(4)
}

/* ───────────────────────── Screen ───────────────────────── */

@Composable
private fun ReferralListScreen(
    referrals: List<AddRefferalSaveModel>,
    usedReferralIds: Set<Int>,
    isLoading: Boolean,
    isUploading: Boolean,
    version: String,
    districtNames: Map<Int, String>,
    blockNames: Map<Int, String>,
    enterpriseNames: Map<Int, String>,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onItemClick: (AddRefferalSaveModel) -> Unit,
    onUploadData: (AddRefferalSaveModel) -> Unit,
    onUploadImage: (AddRefferalSaveModel) -> Unit,
    onEdit: (AddRefferalSaveModel) -> Unit,
    onDelete: (AddRefferalSaveModel) -> Unit,
    onFetchReferralView: suspend (AddRefferalSaveModel) -> ReferralViewState,
) {
    var query by remember { mutableStateOf("") }
    var pendingUpload by remember { mutableStateOf<AddRefferalSaveModel?>(null) }
    var pendingDelete by remember { mutableStateOf<AddRefferalSaveModel?>(null) }

    // Dropdown filter selections (IDs)
    var selDistrict by remember { mutableStateOf<Int?>(null) }
    var selBlock by remember { mutableStateOf<Int?>(null) }
    var selEnterprise by remember { mutableStateOf<Int?>(null) }

    // Dropdown options (unique IDs from saved data), sorted by display name
    val districtOptions = remember(referrals, districtNames) {
        referrals.map { it.DistrictId }.distinct()
            .sortedBy { districtNames[it] ?: "District $it" }
    }
    // Block list depends on the selected district
    val blockOptions = remember(referrals, selDistrict, blockNames) {
        referrals
            .filter { selDistrict == null || it.DistrictId == selDistrict }
            .map { it.BlockId }
            .distinct()
            .sortedBy { blockNames[it] ?: "Block $it" }
    }
    val enterpriseOptions = remember(referrals, enterpriseNames) {
        referrals.map { it.TypeofEnterprise }.distinct()
            .sortedBy { enterpriseNames[it] ?: "Type $it" }
    }

    val hasFilters = selDistrict != null || selBlock != null || selEnterprise != null

    // Search (name / mobile, only when query > 2 chars) AND all dropdown filters
    val filtered = remember(referrals, query, selDistrict, selBlock, selEnterprise) {
        val q = query.trim().lowercase()
        referrals.filter {
            val matchSearch = q.length <= 2 ||
                    it.NameofOwner.lowercase().contains(q) ||
                    it.PrimaryMobileNo.lowercase().contains(q)
            val matchDistrict = selDistrict == null || it.DistrictId == selDistrict
            val matchBlock = selBlock == null || it.BlockId == selBlock
            val matchEnterprise = selEnterprise == null || it.TypeofEnterprise == selEnterprise
            matchSearch && matchDistrict && matchBlock && matchEnterprise
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                Header(
                    total = referrals.size,
                    version = version,
                    query = query,
                    onQueryChange = { query = it },
                    onBack = onBack,
                )

                FilterBar(
                    district = selDistrict,
                    block = selBlock,
                    enterprise = selEnterprise,
                    districtOptions = districtOptions,
                    blockOptions = blockOptions,
                    enterpriseOptions = enterpriseOptions,
                    districtLabel = { districtNames[it] ?: "District $it" },
                    blockLabel = { blockNames[it] ?: "Block $it" },
                    enterpriseLabel = { enterpriseNames[it] ?: "Type $it" },
                    onDistrict = { selDistrict = it; selBlock = null }, // district change -> reset block
                    onBlock = { selBlock = it },
                    onEnterprise = { selEnterprise = it },
                    onClear = { selDistrict = null; selBlock = null; selEnterprise = null },
                )

                when {
                    isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Forest)
                    }

                    filtered.isEmpty() -> EmptyState(
                        isSearching = query.trim().length > 2 || hasFilters
                    )

                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 20.dp, end = 20.dp, top = 4.dp, bottom = 120.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(filtered, key = { it.uuid }) { item ->
                            ReferralCard(
                                item = item,
                                showUploadImage = item.ReferralId !in usedReferralIds,
                                onClick = { onItemClick(item) },
                                onUploadData = { pendingUpload = item },
                                onUploadImage = { onUploadImage(item) },
                                onEdit = { onEdit(item) },
                                onDelete = { pendingDelete = item },
                                onFetchReferralView = onFetchReferralView,
                            )
                        }
                    }
                }
            }

            ExtendedFloatingActionButton(
                onClick = onAdd,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add referral", fontWeight = FontWeight.SemiBold) },
                containerColor = Forest,
                contentColor = Color.White,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(20.dp),
            )
        }
    }

    /* Confirm upload */
    pendingUpload?.let { item ->
        AlertDialog(
            onDismissRequest = {},
            shape = RoundedCornerShape(24.dp),
            containerColor = Color.White,
            title = { Text("Confirm upload", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Once uploaded, you won't be able to change this record. Do you want to continue?",
                    color = InkSoft,
                )
            },
            confirmButton = {
                TextButton(onClick = { pendingUpload = null; onUploadData(item) }) {
                    Text("Yes", color = Forest, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingUpload = null }) { Text("Cancel", color = InkSoft) }
            },
        )
    }

    /* Confirm delete */
    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = Color.White,
            title = { Text("Delete record?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "${item.NameofOwner}'s referral will be removed from this device.",
                    color = InkSoft,
                )
            },
            confirmButton = {
                TextButton(onClick = { pendingDelete = null; onDelete(item) }) {
                    Text("Delete", color = Clay, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel", color = InkSoft) }
            },
        )
    }

    /* Uploading */
    if (isUploading) {
        AlertDialog(
            onDismissRequest = {},
            shape = RoundedCornerShape(24.dp),
            containerColor = Color.White,
            confirmButton = {},
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        color = Forest,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(32.dp),
                    )
                    Spacer(Modifier.width(18.dp))
                    Text("Uploading data, please wait…", color = Ink)
                }
            },
        )
    }
}

/* ───────────────────────── Header + search ───────────────────────── */

@Composable
private fun Header(
    total: Int,
    version: String,
    query: String,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(Brush.linearGradient(listOf(ForestDeep, Forest, Paddy)))
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f)),
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Referrals", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (total == 1) "1 referral saved" else "$total referrals saved",
                    color = Color.White.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (version.isNotBlank()) {
                Text(
                    text = version,
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.16f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            placeholder = { Text("Search by name or mobile", color = InkSoft) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = InkSoft) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear", tint = InkSoft)
                    }
                }
            },
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                focusedTextColor = Ink,
                unfocusedTextColor = Ink,
                cursorColor = Forest,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/* ───────────────────────── Filters ───────────────────────── */

@Composable
private fun FilterBar(
    district: Int?,
    block: Int?,
    enterprise: Int?,
    districtOptions: List<Int>,
    blockOptions: List<Int>,
    enterpriseOptions: List<Int>,
    districtLabel: (Int) -> String,
    blockLabel: (Int) -> String,
    enterpriseLabel: (Int) -> String,
    onDistrict: (Int?) -> Unit,
    onBlock: (Int?) -> Unit,
    onEnterprise: (Int?) -> Unit,
    onClear: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilterDropdown("District", district, districtOptions, districtLabel, onDistrict)
        FilterDropdown("Block", block, blockOptions, blockLabel, onBlock)
        FilterDropdown("Type of enterprise", enterprise, enterpriseOptions, enterpriseLabel, onEnterprise)
        if (district != null || block != null || enterprise != null) {
            TextButton(onClick = onClear) {
                Text("Clear", color = Clay, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun FilterDropdown(
    label: String,
    selected: Int?,
    options: List<Int>,
    labelOf: (Int) -> String,
    onSelect: (Int?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val active = selected != null

    Box {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (active) Forest else Color.White)
                .border(
                    1.dp,
                    if (active) Forest else Color(0xFFD0D9D4),
                    RoundedCornerShape(50),
                )
                .clickable { expanded = true }
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = selected?.let(labelOf) ?: label,
                color = if (active) Color.White else Ink,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 150.dp),
            )
            Icon(
                Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = if (active) Color.White else InkSoft,
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = Color.White,
        ) {
            DropdownMenuItem(
                text = { Text("All", color = InkSoft) },
                onClick = { onSelect(null); expanded = false },
            )
            options.forEach { opt ->
                DropdownMenuItem(
                    text = {
                        Text(
                            labelOf(opt),
                            color = Ink,
                            fontWeight = if (opt == selected) FontWeight.Bold else FontWeight.Normal,
                        )
                    },
                    onClick = { onSelect(opt); expanded = false },
                )
            }
        }
    }
}

/* ───────────────────────── Card ───────────────────────── */

@Composable
private fun ReferralCard(
    item: AddRefferalSaveModel,
    showUploadImage: Boolean,
    onClick: () -> Unit,
    onUploadData: () -> Unit,
    onUploadImage: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onFetchReferralView: suspend (AddRefferalSaveModel) -> ReferralViewState,
) {
    val exported = item.isExported == 1
    var showDetails by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Forest.copy(alpha = 0.10f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = item.NameofOwner.trim().firstOrNull()?.uppercase() ?: "•",
                        color = Forest,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Spacer(Modifier.width(14.dp))

                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            item.NameofOwner,
                            color = Ink,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        StatusChip(exported)
                    }

                    Spacer(Modifier.height(8.dp))
                    InfoRow(Icons.Default.Phone, maskMobileNumber(item.PrimaryMobileNo))
                    Spacer(Modifier.height(4.dp))
                    InfoRow(
                        Icons.Default.DateRange,
                        "Entry date: " + (item.SynDate?.substringBefore("T")?.ifBlank { null } ?: "—"),
                    )
                }
            }

            // ── View More (sirf upload hone ke baad) ──
            // Pending records par bhi chahiye to `if (exported)` hata do.
            if (exported) {
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { showDetails = true },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Forest.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        tint = Forest,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("View More", color = Forest, fontWeight = FontWeight.SemiBold)
                }
            }

            // ── Actions (same visibility rules as the old adapter) ──
            if (!exported || showUploadImage) {
                Spacer(Modifier.height(14.dp))
            }

            if (!exported) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onEdit,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color(0xFFD0D9D4)),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp), tint = Ink)
                        Spacer(Modifier.width(6.dp))
                        Text("Edit", color = Ink)
                    }
                    OutlinedButton(
                        onClick = onDelete,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Clay.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp), tint = Clay)
                        Spacer(Modifier.width(6.dp))
                        Text("Delete", color = Clay)
                    }
                    Button(
                        onClick = onUploadData,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Forest),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Upload data", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }

            if (showUploadImage) {
                if (!exported) Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onUploadImage,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (exported) Sky else Color(0xFFD0D9D4)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = null,
                        tint = if (exported) Sky else InkSoft,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Add Beneficiary",
                        color = if (exported) Sky else InkSoft,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }

    if (showDetails) {
        // popup khulte hi API call; Retry par retryKey badhta hai to dobara call hota hai
        var retryKey by remember { mutableStateOf(0) }
        val viewState by produceState<ReferralViewState>(
            ReferralViewState.Loading, item.uuid, retryKey
        ) {
            value = ReferralViewState.Loading
            value = onFetchReferralView(item)
        }
        ReferralDetailsDialog(
            state = viewState,
            onRetry = { retryKey++ },
            onDismiss = { showDetails = false },
        )
    }
}

/* ───────────────────────── View More popup ───────────────────────── */

@Composable
private fun ReferralDetailsDialog(
    state: ReferralViewState,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Referral View",
                        color = Ink,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = InkSoft)
                    }
                }

                when (state) {
                    ReferralViewState.Loading -> Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentAlignment = Alignment.Center,
                    ) { CircularProgressIndicator(color = Forest) }

                    is ReferralViewState.Error -> Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(state.message, color = Clay, fontSize = 14.sp)
                        OutlinedButton(onClick = onRetry) { Text("Retry", color = Forest) }
                    }

                    is ReferralViewState.Success -> LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 480.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 10.dp),
                    ) {
                        items(state.rows) { (label, value) ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(label, color = InkSoft, fontSize = 11.sp)
                                Text(
                                    value,
                                    color = Ink,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                                Spacer(Modifier.height(4.dp))
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(Color(0xFFE3E9E6))
                                )
                            }
                        }
                    }
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End),
                ) { Text("Close", color = Forest, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun InfoRow(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = InkSoft, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text,
            color = InkSoft,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StatusChip(exported: Boolean) {
    val accent = if (exported) Paddy else Sun
    Text(
        text = if (exported) "Exported" else "Not exported",
        color = if (exported) Forest else Color(0xFF8A5A00),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(accent.copy(alpha = 0.18f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/* ───────────────────────── Empty state ───────────────────────── */

@Composable
private fun EmptyState(isSearching: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(Sky.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (isSearching) Icons.Default.Search else Icons.Default.Add,
                contentDescription = null,
                tint = Sky,
                modifier = Modifier.size(34.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            if (isSearching) "No matching referrals" else "No referrals yet",
            color = Ink,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            if (isSearching) "Try a different name, mobile number or filter."
            else "Tap Add referral to create the first one.",
            color = InkSoft,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}