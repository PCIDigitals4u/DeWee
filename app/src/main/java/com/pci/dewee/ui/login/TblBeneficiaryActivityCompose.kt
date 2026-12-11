package com.pci.dewee.ui.login

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.pci.dewee.ui.beneficiaryMoreInfo.DashboardActivityBeneficiary
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.repositry.ConsentRepository
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.login.benifisheryFormSamrifhi.LeadFormActivity
import com.pci.dewee.utill.SearchableSpinner
import com.pixplicity.easyprefs.library.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// Quick filter ke rules (null isExported ko pending maana gaya hai)
private fun TblBeneficiary.isDataPending() = (isExported ?: 0) == 0
private fun TblBeneficiary.isImagePending() = isExported == 1 && (isExportedImage ?: 0) == 0
private fun TblBeneficiary.isFullyUploaded() = isExported == 1 && isExportedImage == 1

class TblBeneficiaryActivityCompose : ComponentActivity() {

    private lateinit var repository: Repository
    private lateinit var viewModel: TblBeneficiaryViewModel

    // Current list (all / block-GP filtered / date filtered), search aur chips iske upar lagte hain
    private var beneficiaries by mutableStateOf<List<TblBeneficiary>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()          // status bar / insets ab Scaffold sambhalta hai
        super.onCreate(savedInstanceState)
        val db = AppDatabase(this)

        repository = Repository(
            MyApi(NetworkConnectionInterceptor(this)),
            AppDatabase(this)
        )
        val consentRepository = ConsentRepository(db.consentDao())

        viewModel = ViewModelProvider(
            this,
            TblBeneficiaryViewModelFactory(application, repository, consentRepository)
        )[TblBeneficiaryViewModel::class.java]

        setContent {
            MaterialTheme {          // apni app theme se replace kar sakte ho
                BeneficiaryScreenContent()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadBeneficiaries()
    }

    private fun loadBeneficiaries() {
        lifecycleScope.launch {
            beneficiaries = withContext(Dispatchers.IO) { repository.getAllBeneficiaries() }
        }
    }

    private fun versionText(): String = try {
        "v" + packageManager.getPackageInfo(packageName, 0).versionName
    } catch (e: Exception) {
        ""
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun BeneficiaryScreenContent() {
        val scope = rememberCoroutineScope()

        // ── UI state ─────────────────────────────────────────
        var search by remember { mutableStateOf("") }
        var quickFilter by remember { mutableStateOf("All") }
        var showBlockFilter by remember { mutableStateOf(false) }
        var showDateFilter by remember { mutableStateOf(false) }

        // Block / GP (id, name)
        var blocks by remember { mutableStateOf(emptyList<Pair<Int, String>>()) }
        var gps by remember { mutableStateOf(emptyList<Pair<Int, String>>()) }
        var selectedBlock by remember { mutableStateOf<Pair<Int, String>?>(null) }
        var selectedGp by remember { mutableStateOf<Pair<Int, String>?>(null) }

        // Date range
        var startCal by remember { mutableStateOf<Calendar?>(null) }
        var endCal by remember { mutableStateOf<Calendar?>(null) }
        val dateFormat = remember { SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()) }
        val isoFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
        val typeOfApplication = Prefs.getString("TypeOfApplication")
        // District (pehla) ke blocks load karo
        LaunchedEffect(Unit) {
            val districts = repository.getDistrictsByState()
            if (districts.isNotEmpty()) {
                blocks = repository.getBlocksByDistrict(districts[0].DistrictId_pk)
                    .map { it.BlockId_pk to it.BlockName.orEmpty() }
            }
        }

        // Search: 3+ characters par owner name / mobile se filter, warna poori list
        val searched = remember(beneficiaries, search) {
            if (search.length > 2) {
                val q = search.lowercase()
                beneficiaries.filter {
                    it.NameofEnterpriseOwner.orEmpty().lowercase().contains(q) ||
                            it.PrimaryMobileNo.orEmpty().lowercase().contains(q)
                }
            } else beneficiaries
        }

        // Quick filter chips (search ke upar)
        val shown = remember(searched, quickFilter) {
            when (quickFilter) {
                "Data Pending" -> searched.filter { it.isDataPending() }
                "Image Pending" -> searched.filter { it.isImagePending() }
                "Uploaded" -> searched.filter { it.isFullyUploaded() }
                else -> searched
            }
        }
        val chipCounts = remember(searched) {
            linkedMapOf(
                "All" to searched.size,
                "Data Pending" to searched.count { it.isDataPending() },
                "Image Pending" to searched.count { it.isImagePending() },
                "Uploaded" to searched.count { it.isFullyUploaded() }
            )
        }

        Scaffold(
            containerColor = Color(0xFFF4F6FA),
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("Beneficiary List")
                            Text(versionText(), fontSize = 11.sp)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { finish() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        TextButton(onClick = { showBlockFilter = !showBlockFilter }) {
                            Text("Filter", color = Color.White)
                        }
                        TextButton(onClick = { showDateFilter = !showDateFilter }) {
                            Text("Date", color = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White,
                        actionIconContentColor = Color.White
                    )
                )
            },
            floatingActionButton = {
                FloatingActionButton(onClick = {
                    startActivity(Intent(this, FormComposeActivity::class.java))
                }) {
                    Icon(Icons.Default.Add, contentDescription = "Add")
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
            ) {
                // ── Search ──
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    placeholder = { Text("Search owner name / mobile") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            IconButton(onClick = { search = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )

                // ── Quick filter chips ──
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    chipCounts.forEach { (name, count) ->
                        FilterChip(
                            selected = quickFilter == name,
                            onClick = { quickFilter = name },
                            label = { Text("$name ($count)") }
                        )
                    }
                }

                // ── Block / GP filter ────────────────────────
                AnimatedVisibility(visible = showBlockFilter) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SelectorField(
                                text = selectedBlock?.second ?: "Select Block ▾",
                                selected = selectedBlock != null
                            ) {
                                if (blocks.isEmpty()) {
                                    toast("No blocks available")
                                } else {
                                    SearchableSpinner.show(
                                        context = this@TblBeneficiaryActivityCompose,
                                        title = "Select Block",
                                        items = blocks.map { it.second },
                                        selectedItem = selectedBlock?.second
                                    ) { index, _ ->
                                        val block = blocks[index]
                                        selectedBlock = block
                                        selectedGp = null
                                        gps = emptyList()
                                        scope.launch {
                                            gps = repository.getGPsByBlock(block.first)
                                                .map { it.GPId_pk to it.GPName.orEmpty() }
                                        }
                                    }
                                }
                            }
                            SelectorField(
                                text = selectedGp?.second ?: "Select GP ▾",
                                selected = selectedGp != null
                            ) {
                                if (gps.isEmpty()) {
                                    toast("No GP available")
                                } else {
                                    SearchableSpinner.show(
                                        context = this@TblBeneficiaryActivityCompose,
                                        title = "Select GP",
                                        items = gps.map { it.second },
                                        selectedItem = selectedGp?.second
                                    ) { index, _ -> selectedGp = gps[index] }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    scope.launch {
                                        beneficiaries = withContext(Dispatchers.IO) {
                                            repository.getAllBeneficiariesByFilter(
                                                blockId = (selectedBlock?.first ?: 0).toString(),
                                                gp = (selectedGp?.first ?: 0).toString()
                                            )
                                        }
                                    }
                                }) { Text("Apply") }
                                OutlinedButton(onClick = {
                                    selectedBlock = null
                                    selectedGp = null
                                    gps = emptyList()
                                    loadBeneficiaries()
                                }) { Text("Reset") }
                            }
                        }
                    }
                }

                // ── Date range filter ────────────────────────
                AnimatedVisibility(visible = showDateFilter) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SelectorField(
                                    text = startCal?.let { dateFormat.format(it.time) } ?: "Start Date",
                                    selected = startCal != null,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    showDatePicker(minMillis = null) { picked ->
                                        startCal = picked
                                        endCal = null          // start badalne par end date clear
                                    }
                                }
                                SelectorField(
                                    text = endCal?.let { dateFormat.format(it.time) } ?: "End Date",
                                    selected = endCal != null,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val start = startCal
                                    if (start == null) toast("Please select start date first")
                                    else showDatePicker(minMillis = start.timeInMillis) { endCal = it }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    val start = startCal
                                    val end = endCal
                                    when {
                                        start == null -> toast("Please select Start Date")
                                        end == null -> toast("Please select End Date")
                                        end.before(start) ->
                                            toast("End Date cannot be smaller than Start Date")
                                        else -> scope.launch {
                                            val data = withContext(Dispatchers.IO) {
                                                repository.getBeneficiaryByDateRange(
                                                    isoFormat.format(start.time),
                                                    isoFormat.format(end.time)
                                                )
                                            }
                                            beneficiaries = data
                                            if (data.isEmpty()) toast("No Record Found")
                                        }
                                    }
                                }) { Text("Apply") }
                                OutlinedButton(onClick = {
                                    startCal = null
                                    endCal = null
                                    loadBeneficiaries()
                                }) { Text("Reset") }
                            }
                        }
                    }
                }

                BeneficiaryListScreen(
                    beneficiaries = shown,
                    viewModel = viewModel,
                    onReload = { loadBeneficiaries() },
                    onEdit = { b ->
                        if (Prefs.getString("TypeOfApplication", "").equals("SMD", ignoreCase = true)) {
                            startActivity(
                                Intent(this@TblBeneficiaryActivityCompose, LeadFormActivity::class.java).putExtra("EditUuid", b.uuid)
                            )
                        } else {
                            startActivity(
                                Intent(this@TblBeneficiaryActivityCompose, FormComposeActivity::class.java).putExtra("EditData", b)
                            )
                        }
                    },
                    onMoreInfo = {
                        startActivity(
                            Intent(this@TblBeneficiaryActivityCompose, DashboardActivityBeneficiary::class.java)
                                .putExtra("beneficiaryId", it.uuid)
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    private fun toast(msg: String) =
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    /** Future date allowed nahi; minMillis diya ho to usse pehle ki date bhi nahi. */
    private fun showDatePicker(minMillis: Long?, onPicked: (Calendar) -> Unit) {
        val now = Calendar.getInstance()
        val dialog = DatePickerDialog(
            this,
            { _, year, month, day ->
                val picked = Calendar.getInstance().apply {
                    set(year, month, day, 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                onPicked(picked)
            },
            now.get(Calendar.YEAR),
            now.get(Calendar.MONTH),
            now.get(Calendar.DAY_OF_MONTH)
        )
        minMillis?.let { dialog.datePicker.minDate = it }
        dialog.datePicker.maxDate = System.currentTimeMillis()
        dialog.show()
    }
}

/** Spinner/TextView jaisa tappable field (SearchableSpinner dialog kholne ke liye). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorField(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onClick: () -> Unit
) {
    OutlinedCard(onClick = onClick, modifier = modifier) {
        Text(
            text = text,
            color = if (selected) Color(0xFF111111) else Color(0xFF999999),
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        )
    }
}