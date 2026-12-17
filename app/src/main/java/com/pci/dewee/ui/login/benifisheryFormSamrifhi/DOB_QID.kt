package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import android.app.DatePickerDialog
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.ZoneId

const val DOB_QID = "12"
private const val MIN_OWNER_AGE = 18L

/**
 * Date of birth picker: aaj se theek 18 saal pehle ki date par khulta hai, uske baad ki dates band.
 * Pehle se chuni date (yyyy-MM-dd) ho to usi par khulta hai.
 */
@RequiresApi(Build.VERSION_CODES.O)
fun showDobPicker(context: Context, current: String?, onPicked: (String) -> Unit) {
    val latest = LocalDate.now().minusYears(MIN_OWNER_AGE)
    val start = current
        ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        ?.takeIf { !it.isAfter(latest) }
        ?: latest

    DatePickerDialog(
        context,
        { _, year, month, day -> onPicked(LocalDate.of(year, month + 1, day).toString()) },
        start.year, start.monthValue - 1, start.dayOfMonth
    ).apply {
        datePicker.maxDate = latest.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }.show()
}

/** Date of birth ka field: kahin bhi tap karne par picker khulta hai. */
@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun DobField(value: String?, error: String?, onPicked: (String) -> Unit) {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(
            text = "Date of birth *",
            style = MaterialTheme.typography.bodyLarge
        )
        Box(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            OutlinedTextField(
                value = value.orEmpty(),
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                placeholder = { Text("Select date") },
                isError = error != null,
                modifier = Modifier.fillMaxWidth()
            )
            Box(
                Modifier
                    .matchParentSize()
                    .clickable { showDobPicker(context, value, onPicked) }
            )
        }
        if (error != null) {
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}