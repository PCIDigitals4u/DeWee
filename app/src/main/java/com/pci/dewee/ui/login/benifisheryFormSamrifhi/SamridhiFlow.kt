package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pci.dewee.ui.data.db.AppDao
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.refral.clearLeadPreset
import com.pci.dewee.ui.refral.leadPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

const val TYPE_SMD = "SMD"

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Referral list se aaya data, jo Activity ke intent me hai. */
@Composable
internal fun rememberIntentPreset(): Answers {
    val context = LocalContext.current
    return remember { context.findActivity()?.intent?.leadPreset().orEmpty() }
}

/** List ka ek row. Field names consent table ke columns se match hone chahiye. */
data class SmdConsentRow(
    val uuid: String,
    val leadName: String,
    val address: String,
    val leadUuid: String?          // null = lead form abhi submit nahi hua
)

@Composable
fun SamridhiFlow(
    consents: Flow<List<SmdConsentRow>>,                 // consentDao.observeByType(userId, TYPE_SMD)
    linkLead: suspend (consentUuid: String, leadUuid: String) -> Unit,
    repository: Repository,
    smdDao: AppDao?,
    onExit: () -> Unit,
    presetAnswers: Answers? = null,                      // null = Activity ke intent se (referral)
    // Aapka ConsentGate yahan se call hoga (ye aakhri parameter hi rahe, call { } se hota hai)
    consentScreen: @Composable (onSaved: (String) -> Unit, onBack: () -> Unit) -> Unit
) {
    // Referral se aaye to list nahi: isi beneficiary ka naya consent, warna referral kisi aur se jud jayega
    val activity = LocalContext.current.findActivity()
    var preset by remember { mutableStateOf(presetAnswers ?: activity?.intent?.leadPreset().orEmpty()) }
    val fromReferral = preset.isNotEmpty()
    val rows by consents.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    var linkJob by remember { mutableStateOf<Job?>(null) }

    var route by rememberSaveable { mutableStateOf("start") }
    var consentUuid by rememberSaveable { mutableStateOf("") }
    var editUuid by rememberSaveable { mutableStateOf<String?>(null) }
    var sessionKey by rememberSaveable { mutableStateOf("") }

    // Server par ja chuki leads: edit band, warna dobara upload ho jayengi
    var uploadedLeads by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showUploaded by remember { mutableStateOf(false) }

    suspend fun isUploaded(leadUuid: String): Boolean = withContext(Dispatchers.IO) {
        repository.getBeneficiaryById(leadUuid)?.isExported == 1
    }

    fun openForm(consent: String, lead: String?) {
        consentUuid = consent
        editUuid = lead
        sessionKey = UUID.randomUUID().toString()   // har baar fresh ViewModel
        route = "form"
    }

    // Bahar jaate waqt reset, taaki agli baar form nahi, phir se list / consent check ho
    fun exit() {
        route = "start"
        onExit()
    }

    // Consent hai to list, nahi to seedha naya consent
    LaunchedEffect(rows, route) {
        val data = rows ?: return@LaunchedEffect
        if (route == "start") {
            Log.d("SmdFlow", "SMD consents = ${data.size}")
            route = if (fromReferral || data.isEmpty()) "consent" else "list"
        }
    }
    LaunchedEffect(rows) {
        val data = rows ?: return@LaunchedEffect
        uploadedLeads = data.mapNotNull { it.leadUuid }.filter { isUploaded(it) }.toSet()
    }

    when (route) {
        "list" -> SmdList(
            rows = rows.orEmpty(),
            uploadedLeads = uploadedLeads,
            onNew = { route = "consent" },
            onClick = { row ->
                scope.launch {
                    val lead = row.leadUuid
                    if (lead != null && isUploaded(lead)) showUploaded = true
                    else openForm(row.uuid, lead)
                }
            },
            onBack = { exit() }
        )

        "consent" -> consentScreen(
            { newUuid -> openForm(newUuid, null) },
            { if (fromReferral || rows.isNullOrEmpty()) exit() else route = "list" }
        )

        "form" -> key(sessionKey) {
            LeadFormScreen(
                repository = repository,
                smdDao = smdDao,
                editUuid = editUuid,
                // Naya lead: consent ka uuid. Edit: purana lead uuid.
                presetUuid = editUuid ?: consentUuid,
                presetAnswers = preset,
                sessionKey = sessionKey,
                onSaved = { leadUuid ->
                    val consent = consentUuid
                    linkJob = scope.launch { linkLead(consent, leadUuid) }
                },
                onBack = { if (fromReferral) exit() else route = "list" },
                // Save ke baad list nahi dikhani, seedha flow se bahar
                onFinished = {
                    scope.launch {
                        linkJob?.join()   // consent-lead link poora hone do
                        activity?.intent?.clearLeadPreset()   // referral ka kaam poora
                        preset = emptyMap()
                        exit()
                    }
                }
            )
        }

        else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    }

    if (showUploaded) {
        AlertDialog(
            onDismissRequest = { showUploaded = false },
            title = { Text("Already uploaded") },
            text = { Text("This lead has been uploaded to the server, so it cannot be edited here.") },
            confirmButton = { TextButton(onClick = { showUploaded = false }) { Text("OK") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SmdList(
    rows: List<SmdConsentRow>,
    uploadedLeads: Set<String>,
    onNew: () -> Unit,
    onClick: (SmdConsentRow) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    Scaffold(
        topBar = { TopAppBar(title = { Text("Samridhi Leads") }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onNew) { Text("+ New") }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(rows, key = { it.uuid }) { row ->
                Card(Modifier.fillMaxWidth().clickable { onClick(row) }) {
                    Column(Modifier.padding(12.dp)) {
                        Text(row.leadName, style = MaterialTheme.typography.titleMedium)
                        Text(row.address, style = MaterialTheme.typography.bodySmall)
                        Text(
                            when (row.leadUuid) {
                                null -> "Form pending"
                                in uploadedLeads -> "Uploaded"
                                else -> "Form saved (edit)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}