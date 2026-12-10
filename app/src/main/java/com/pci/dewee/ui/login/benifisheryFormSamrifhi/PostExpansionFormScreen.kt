package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pci.dewee.ui.login.TblBeneficiary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ═════════════════════════ Entry points (call like FormScreen) ═════════════════════════

/**
 * Tab 2 – Post business expansion.
 *
 * PostExpansionFormScreen(
 *     beneficiary = lead,            // the Lead (TblBeneficiary) this expansion belongs to
 *     followUpDao = db.followUpDao(),
 *     onBack = { finish() },
 *     onFinished = { finish() }
 * )
 *
 * onSolarDreSelected: called after submit if "Solar or DRE" was ticked in Qn 3 (open the DEWEE installation form here).
 * uploader: your upload API call (gets the record uuid). null = saved on device only.
 */
@Composable
fun PostExpansionFormScreen(
    beneficiary: TblBeneficiary,
    followUpDao: FollowUpDao,
    onBack: () -> Unit,
    onFinished: () -> Unit,
    onSolarDreSelected: (() -> Unit)? = null,
    uploader: (suspend (recordUuid: String) -> Result<Unit>)? = null,
) {
    val app = LocalContext.current.applicationContext as Application
    val leadUuid = beneficiary.uuid.orEmpty()
    val spec = remember(leadUuid) {
        SurveyFormSpec(
            "Post business expansion",
            PostExpansionQuestions.build(beneficiary)
        )
    }
    val repo = remember(leadUuid) { PostExpansionRepository(app, followUpDao, leadUuid, uploader) }
    val vm: SurveyFormViewModel = viewModel(key = "post_expansion_$leadUuid", factory = SurveyFormViewModel.factory(spec, repo))

    SurveyFormContent(
        vm = vm,
        title = spec.title,
        subtitle = beneficiary.NameofEnterprise,
        onBack = onBack,
        onOk = {
            val solar = "Solar or DRE" in vm.answers.value.multi("3")
            if (solar) onSolarDreSelected?.invoke()
            onFinished()
        }
    )
}

/**
 * Tab 3 – After 6 months.
 *
 * AfterSixMonthsFormScreen(
 *     beneficiary = lead,
 *     followUpDao = db.followUpDao(),     // also used to find the Post-expansion record (Section G needs it)
 *     onBack = { finish() },
 *     onFinished = { finish() }
 * )
 */
@Composable
fun AfterSixMonthsFormScreen(
    beneficiary: TblBeneficiary,
    followUpDao: FollowUpDao,
    onBack: () -> Unit,
    onFinished: () -> Unit,
    uploader: (suspend (recordUuid: String) -> Result<Unit>)? = null,
) {
    val leadUuid = beneficiary.uuid.orEmpty()
    var loaded by remember(leadUuid) { mutableStateOf(false) }
    var post by remember(leadUuid) { mutableStateOf<TblPostExpansion?>(null) }

    LaunchedEffect(leadUuid) {
        post = withContext(Dispatchers.IO) { followUpDao.getPostExpansion(leadUuid) }
        loaded = true
    }

    if (!loaded) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
    } else {
        val app = LocalContext.current.applicationContext as Application
        val spec = remember(leadUuid, post) {
            SurveyFormSpec(
                title = "After 6 months",
                sections = AfterSixMonthsQuestions.build(beneficiary, post),
                derive = AfterSixMonthsQuestions.derive(post),
                derivedIds = AfterSixMonthsQuestions.derivedIds
            )
        }
        val repo = remember(leadUuid) {
            AfterSixMonthsRepository(
                app,
                followUpDao,
                leadUuid,
                uploader
            )
        }
        val vm: SurveyFormViewModel = viewModel(key = "after_six_months_$leadUuid", factory = SurveyFormViewModel.factory(spec, repo))
        SurveyFormContent(vm, spec.title, beneficiary.NameofEnterprise, onBack, onOk = onFinished)
    }
}

// ═════════════════════════ Shared screen ═════════════════════════

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurveyFormContent(
    vm: SurveyFormViewModel,
    title: String,
    subtitle: String?,
    onBack: () -> Unit,
    onOk: () -> Unit,                       // OK on the "Submitted / Saved on this device" dialog
) {
    val answers by vm.answers.collectAsState()
    val errors by vm.errors.collectAsState()
    val submitState by vm.submitState.collectAsState()
    val loading by vm.isLoading.collectAsState()

    // sections with nothing to ask (e.g. Section G when no loan was disbursed) are skipped
    val active = vm.sections.filter { s -> s.questions.any { it.visibleIf(answers) } }
    var step by rememberSaveable { mutableIntStateOf(0) }
    val current = step.coerceIn(0, (active.size - 1).coerceAtLeast(0))
    val section = active.getOrNull(current)
    val isLast = current == active.lastIndex
    val visible = section?.questions?.filter { it.visibleIf(answers) }.orEmpty()
    var showConfirm by rememberSaveable { mutableStateOf(false) }
    val submitting = submitState is SubmitState.Submitting

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val goBack: () -> Unit = {
        if (current > 0) { step = current - 1; scope.launch { listState.scrollToItem(0) } } else onBack()
    }
    BackHandler(enabled = !submitting) { goBack() }

    fun scrollToFirstError() = scope.launch {
        val bad = vm.errors.value.keys
        val idx = visible.indexOfFirst { it.id in bad }
        if (idx >= 0) listState.animateScrollToItem(idx + 1)               // +1 = section header item
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(title)
                            if (!subtitle.isNullOrBlank()) Text(subtitle, style = MaterialTheme.typography.labelSmall)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = goBack, enabled = !submitting) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
                LinearProgressIndicator(
                    progress = { (current + 1f) / active.size.coerceAtLeast(1) },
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
                        OutlinedButton(onClick = goBack, enabled = current > 0 && !submitting) { Text("Back") }
                        Text("Step ${current + 1} / ${active.size.coerceAtLeast(1)}", style = MaterialTheme.typography.labelLarge)

                        if (!isLast) {
                            Button(onClick = {
                                if (section != null && vm.validateSection(section)) {
                                    step = current + 1; scope.launch { listState.scrollToItem(0) }
                                } else scrollToFirstError()
                            }) { Text("Next") }
                        } else {
                            Button(
                                enabled = !submitting,
                                onClick = {
                                    val bad = vm.firstInvalidSection()
                                    if (bad == null) showConfirm = true
                                    else {
                                        step = active.indexOf(bad).coerceAtLeast(0)
                                        scope.launch { listState.scrollToItem(0) }
                                    }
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
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) {
            item(key = "header") {
                Text(section?.title ?: "Nothing to fill for this record", style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(vertical = 8.dp))
            }
            items(visible, key = { it.id }) { q ->
                val options = remember(answers) { vm.optionsFor(q, answers) }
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
            confirmButton = { TextButton(onClick = onOk) { Text("OK") } }
        )
    }

    (submitState as? SubmitState.Failed)?.let { failed ->
        AlertDialog(
            onDismissRequest = vm::dismissSubmitError,
            title = { Text("Could not submit") },
            text = { Text("${failed.message}\n\nYour answers are saved on this device. Please retry.") },
            confirmButton = { TextButton(onClick = vm::dismissSubmitError) { Text("OK") } }
        )
    }
}