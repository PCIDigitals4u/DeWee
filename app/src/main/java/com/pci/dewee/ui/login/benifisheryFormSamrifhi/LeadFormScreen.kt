package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import android.Manifest
import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pci.dewee.ui.data.repositry.Repository
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Entry point – call it exactly like FormScreen:
 *
 * LeadFormScreen(
 *     repository = repository,
 *     onBack = { finish() },
 *     onFinished = { finish() }
 * )
 */
@Composable
fun LeadFormScreen(
    repository: Repository,
    onBack: () -> Unit,
    onFinished: () -> Unit,
    leadRepository: LeadRepository? = null,                         // default = RoomLeadRepository (draft file + Room + sync)
) {
    val app = LocalContext.current.applicationContext as Application
    val leadRepo = leadRepository ?: remember { RoomLeadRepository(app, repository) }
    val vm: LeadFormViewModel = viewModel(factory = LeadFormViewModel.Factory(repository, leadRepo))
    LeadFormContent(vm = vm, onBack = onBack, onFinished = onFinished)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeadFormContent(
    vm: LeadFormViewModel,
    onBack: () -> Unit,
    onFinished: () -> Unit,                      // called after successful final sync
) {
    val answers by vm.answers.collectAsState()
    val errors by vm.errors.collectAsState()
    val submitState by vm.submitState.collectAsState()
    val loading by vm.isLoading.collectAsState()
    val locationState by vm.locationState.collectAsState()
    val tick by vm.lookupTick.collectAsState()   // re-read dropdown options when blocks/GPs finish loading

    var step by rememberSaveable { mutableIntStateOf(0) }
    var showConfirm by rememberSaveable { mutableStateOf(false) }
    val lastStep = vm.sections.lastIndex
    val isLast = step == lastStep
    val section = vm.sections[step]
    val visible = section.questions.filter { it.visibleIf(answers) }
    val submitting = submitState is SubmitState.Submitting

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    // System back / toolbar arrow: previous section first, leave screen from Section A.
    // Draft is already saved locally, so leaving never loses data (and never syncs).
    val goBack: () -> Unit = {
        if (step > 0) { step--; scope.launch { listState.scrollToItem(0) } } else onBack()
    }
    BackHandler(enabled = !submitting) { goBack() }

    // ---- GPS: lat/long + address (Qn 8) + pincode (Qn 9) ----
    val ctx = LocalContext.current
    val locationHelper = remember { LocationHelper(ctx.applicationContext) }

    fun startLocation() {
        scope.launch {
            vm.onLocationFetching()
            val r = locationHelper.getCurrent()
            if (r != null) vm.onLocationResult(r)
            else vm.onLocationFailed("Couldn't get location. Turn on GPS and try again.")
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res.values.any { it }) startLocation() else vm.onLocationFailed("Location permission is required.")
    }

    fun requestLocation() {
        if (locationHelper.hasPermission()) startLocation()
        else permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    // fetch automatically when the form opens (after draft is restored), unless the draft already has a location
    LaunchedEffect(loading) {
        if (!loading && vm.answers.value[LAT_KEY] == null) requestLocation()
    }

    fun scrollToFirstError() = scope.launch {
        val bad = vm.errors.value.keys
        val idx = vm.sections[step].questions.filter { it.visibleIf(vm.answers.value) }
            .indexOfFirst { it.id in bad }
        val headerItems = if (step == 0) 2 else 1      // header (+ location card on Section A)
        if (idx >= 0) listState.animateScrollToItem(idx + headerItems)
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text("Lead (baseline)")
                            Text("Participant ID: ${vm.participantId.take(8)}",
                                style = MaterialTheme.typography.labelSmall)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = goBack, enabled = !submitting) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
                LinearProgressIndicator(
                    progress = { (step + 1f) / vm.sections.size },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Column(Modifier.navigationBarsPadding().padding(12.dp)) {
                    Text(
                        if (isLast) "Final Submit saves the record on this device, then uploads it"
                        else "Saved on this device only – not synced yet",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { step--; scope.launch { listState.scrollToItem(0) } },
                            enabled = step > 0 && !submitting
                        ) { Text("Back") }

                        Text("Section ${'A' + step}", style = MaterialTheme.typography.labelLarge)

                        if (!isLast) {
                            // Section A and B: validate and move on. NO sync.
                            Button(onClick = {
                                if (vm.validateSection(step)) {
                                    step++; scope.launch { listState.scrollToItem(0) }
                                } else scrollToFirstError()
                            }) { Text("Next") }
                        } else {
                            // Section C: the only place with Final Submit.
                            Button(
                                enabled = !submitting,
                                onClick = {
                                    val bad = vm.firstInvalidSection()
                                    if (bad == null) showConfirm = true
                                    else { step = bad; scope.launch { scrollToFirstError() } }
                                }
                            ) {
                                if (submitting) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                else Text("Final Submit")
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        if (loading) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) {
            item(key = "header") {
                Text(section.title, style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(vertical = 8.dp))
            }
            if (step == 0) {
                item(key = "location_card") {
                    LocationCard(locationState, onRefresh = { requestLocation() })
                }
            }
            items(visible, key = { it.id }) { q ->
                val options = remember(tick, answers) { vm.optionsFor(q, answers) }
                QuestionItem(q, answers, options, errors[q.id], vm::onAnswer)
            }
        }
    }

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text("Final Submit?") },
            text = { Text("The record will be saved and uploaded now. You can't edit it after submitting.") },
            confirmButton = { TextButton(onClick = { showConfirm = false; vm.finalSubmit() }) { Text("Submit") } },
            dismissButton = { TextButton(onClick = { showConfirm = false }) { Text("Cancel") } }
        )
    }

    (submitState as? SubmitState.Success)?.let { done ->
        AlertDialog(
            onDismissRequest = { /* must press OK */ },
            title = { Text(if (done.synced) "Submitted" else "Saved on this device") },
            text = { Text(done.message) },
            confirmButton = { TextButton(onClick = onFinished) { Text("OK") } }
        )
    }

    (submitState as? SubmitState.Failed)?.let { failed ->
        AlertDialog(
            onDismissRequest = vm::dismissSubmitError,
            title = { Text("Sync failed") },
            text = { Text("${failed.message}\n\nYour answers are saved on this device. Please retry.") },
            confirmButton = { TextButton(onClick = vm::dismissSubmitError) { Text("OK") } }
        )
    }
}


@Composable
private fun LocationCard(state: LocationState, onRefresh: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("GPS location", style = MaterialTheme.typography.titleSmall)
                when (state) {
                    LocationState.Idle -> Text("Not captured yet", style = MaterialTheme.typography.bodySmall)
                    LocationState.Fetching -> Text("Getting location…", style = MaterialTheme.typography.bodySmall)
                    is LocationState.Success -> Text(
                        String.format(Locale.US, "Lat %.6f, Long %.6f", state.lat, state.lng),
                        style = MaterialTheme.typography.bodySmall
                    )
                    is LocationState.Failed -> Text(
                        state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            if (state == LocationState.Fetching) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            else TextButton(onClick = onRefresh) { Text(if (state is LocationState.Success) "Refresh" else "Get location") }
        }
    }
}