package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale

/** Answer -> typed value helpers used by the mappers (Tab 2 / Tab 3). */
internal fun Answers.str(id: String): String? = this[id]?.trim()?.takeIf { it.isNotEmpty() }
internal fun Answers.intOf(id: String): Int? = this[id]?.trim()?.toIntOrNull()
internal fun Answers.floatOf(id: String): Float? = this[id]?.trim()?.toFloatOrNull()

/** Single-select; "Other (please specify)" becomes "Other: <typed text>". */
internal fun Answers.txt(id: String): String? {
    val raw = str(id) ?: return null
    return if (raw.isOtherOption()) "Other: ${this[otherKey(id)].orEmpty()}" else raw
}

/** Multi-select joined with ", "; "Other (specify)" becomes "Other: <typed text>". */
internal fun Answers.txtMulti(id: String): String? =
    multi(id).joinToString(", ") { if (it.isOtherOption()) "Other: ${this[otherKey(id)].orEmpty()}" else it }
        .ifEmpty { null }

internal fun dateOrNull(s: String?): LocalDate? = s?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

internal fun nowText(): String = SimpleDateFormat("MMM dd, yyyy hh:mm:ss a", Locale.ENGLISH).format(Date())