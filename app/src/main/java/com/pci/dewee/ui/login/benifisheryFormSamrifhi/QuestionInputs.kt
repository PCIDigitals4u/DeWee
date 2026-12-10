package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import java.io.File
import java.time.Instant
import java.time.ZoneOffset
import kotlin.text.iterator

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuestionItem(
    q: Question,
    answers: Answers,
    options: List<String>,
    error: String?,
    onChange: (id: String, value: String?) -> Unit,
) {
    val value = answers[q.id]
    val isError = error != null

    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Text(
            buildAnnotatedString {
                append("${q.id}. ${q.text}")
                if (q.required && q.type != QType.AUTO)
                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.error)) { append(" *") }
            },
            style = MaterialTheme.typography.bodyLarge
        )
        q.hint?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))

        when (q.type) {
            QType.AUTO -> if (q.manualIfEmpty && answers[gpsKey(q.id)] != "1") {
                // GPS did not return it (e.g. offline geocoder) -> allow manual entry
                TextInput(value.orEmpty(), { onChange(q.id, it.filter(Char::isDigit).take(6)) },
                    isError, KeyboardType.Number, label = "GPS did not return it – enter manually")
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        value ?: "Auto-filled",
                        Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            QType.TEXT -> TextInput(value.orEmpty(), { onChange(q.id, it) }, isError)

            QType.LONG_TEXT -> {
                TextInput(value.orEmpty(), { onChange(q.id, it) }, isError, singleLine = false, minLines = 3)
                q.maxWords?.let {
                    val words = value.orEmpty().trim().split(Regex("\\s+")).count { w -> w.isNotEmpty() }
                    Text("$words / $it words", style = MaterialTheme.typography.bodySmall)
                }
            }

            QType.INTEGER -> TextInput(value.orEmpty(), { onChange(q.id, it.filter(Char::isDigit)) },
                isError, KeyboardType.Number)

            QType.DECIMAL -> TextInput(value.orEmpty(), { onChange(q.id, it.decimalOnly()) },
                isError, KeyboardType.Decimal)

            QType.PHONE -> TextInput(value.orEmpty(), { onChange(q.id, it.filter(Char::isDigit).take(10)) },
                isError, KeyboardType.Phone)

            QType.YEAR -> TextInput(value.orEmpty(), { onChange(q.id, it.filter(Char::isDigit).take(4)) },
                isError, KeyboardType.Number, label = "YYYY")

            QType.DATE -> DateField(value) { onChange(q.id, it) }

            QType.YES_NO, QType.SINGLE -> Column(Modifier.fillMaxWidth()) {
                options.forEach { opt ->
                    Row(
                        Modifier.fillMaxWidth()
                            .selectable(selected = value == opt, role = Role.RadioButton,
                                onClick = { onChange(q.id, opt) })
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = value == opt, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Text(opt)
                    }
                }
            }

            QType.MULTI -> {
                val selected = answers.multi(q.id)
                Column(Modifier.fillMaxWidth()) {
                    options.forEach { opt ->
                        Row(
                            Modifier.fillMaxWidth()
                                .clickable {
                                    val updated = when {
                                        opt in q.exclusive -> if (opt in selected) emptySet() else setOf(opt)
                                        opt in selected -> selected - opt
                                        else -> (selected - q.exclusive) + opt
                                    }
                                    onChange(q.id, options.filter { it in updated }.joinToString(
                                        MULTI_SEP
                                    ))
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = opt in selected, onCheckedChange = null)
                            Spacer(Modifier.width(12.dp))
                            Text(opt)
                        }
                    }
                }
            }

            QType.DROPDOWN -> DropdownField(value, options, isError) { onChange(q.id, it) }

            QType.NUMBER_OR_CHOICE -> {
                val isChoice = value != null && value in q.extraChoices
                TextInput(
                    value = if (isChoice) "" else value.orEmpty(),
                    onValue = { onChange(q.id, it.decimalOnly()) },
                    isError = isError, keyboard = KeyboardType.Decimal,
                    label = if (isChoice) "Using: $value" else null
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    q.extraChoices.forEach { c ->
                        FilterChip(
                            selected = value == c,
                            onClick = { onChange(q.id, if (value == c) null else c) },
                            label = { Text(c) }
                        )
                    }
                }
            }

            QType.IMAGE -> ImageField(value) { onChange(q.id, it) }
        }

        // "Other (please specify)" text box
        val selectedValues = if (q.type == QType.MULTI) answers.multi(q.id) else setOfNotNull(value)
        if (selectedValues.any { it.isOtherOption() }) {
            Spacer(Modifier.height(8.dp))
            TextInput(answers[otherKey(q.id)].orEmpty(), { onChange(otherKey(q.id), it) },
                isError, label = "Please specify")
        }

        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp))
        }
        HorizontalDivider(Modifier.padding(top = 12.dp))
    }
}

@Composable
private fun TextInput(
    value: String,
    onValue: (String) -> Unit,
    isError: Boolean,
    keyboard: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    minLines: Int = 1,
    label: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        modifier = Modifier.fillMaxWidth(),
        singleLine = singleLine,
        minLines = minLines,
        isError = isError,
        label = label?.let { l -> @Composable { Text(l) } },
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
    )
}

private fun String.decimalOnly(): String {
    val sb = StringBuilder()
    var dot = false
    for (c in this) {
        if (c.isDigit()) sb.append(c)
        else if (c == '.' && !dot) { sb.append(c); dot = true }
    }
    return sb.toString()
}

@Composable
private fun DropdownField(value: String?, options: List<String>, isError: Boolean, onPick: (String) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(
        onClick = { open = true },
        enabled = options.isNotEmpty(),
        modifier = Modifier.fillMaxWidth(),
        colors = if (isError) ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
        else ButtonDefaults.outlinedButtonColors()
    ) {
        Text(
            value ?: if (options.isEmpty()) "No options (select previous field)" else "Select",
            modifier = Modifier.weight(1f),
            maxLines = 1
        )
        Icon(Icons.Default.Search, contentDescription = "Search")
    }
    if (open) {
        SearchableListDialog(
            options = options,
            selected = value,
            onDismiss = { open = false },
            onPick = { onPick(it); open = false }
        )
    }
}

/** Dropdown list with a search box (case-insensitive "contains" match). Used by every DROPDOWN question. */
@Composable
private fun SearchableListDialog(
    options: List<String>,
    selected: String?,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, options) {
        val q = query.trim()
        if (q.isEmpty()) options else options.filter { it.contains(q, ignoreCase = true) }
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.large, tonalElevation = 6.dp) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Search") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                    }
                )
                Spacer(Modifier.height(8.dp))
                if (filtered.isEmpty()) {
                    Text(
                        "No results",
                        modifier = Modifier.padding(vertical = 16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(Modifier.heightIn(max = 360.dp)) {
                        items(filtered) { opt ->
                            val isSelected = opt == selected
                            Row(
                                Modifier.fillMaxWidth().clickable { onPick(opt) }.padding(vertical = 12.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    opt,
                                    modifier = Modifier.weight(1f),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                                if (isSelected) Icon(Icons.Default.Check, contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary)
                            }
                            HorizontalDivider()
                        }
                    }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("Cancel") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateField(value: String?, onPick: (String) -> Unit) {
    var show by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { show = true }, modifier = Modifier.fillMaxWidth()) {
        Text(value ?: "Select date")
    }
    if (show) {
        val state = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { show = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString())
                    }
                    show = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { show = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }
}

/** Qn 106 – needs FileProvider (authority "<applicationId>.fileprovider"), see setup notes. */
@Composable
private fun ImageField(value: String?, onCaptured: (String) -> Unit) {
    val ctx = LocalContext.current
    var pending by rememberSaveable { mutableStateOf<String?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) pending?.let(onCaptured)
    }
    Button(onClick = {
        val dir = File(ctx.cacheDir, "images").apply { mkdirs() }
        val file = File(dir, "enterprise_${System.currentTimeMillis()}.jpg")
        val uri: Uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        pending = uri.toString()
        launcher.launch(uri)
    }) { Text(if (value == null) "Capture photo" else "Retake photo") }
    if (value != null) Text("Photo captured ✓", modifier = Modifier.padding(top = 4.dp))
}