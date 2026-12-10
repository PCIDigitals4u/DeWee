package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import java.time.LocalDate

enum class QType {
    AUTO,              // read-only, filled by app (Qn 1, 2, 4, 8, 9, 27)
    TEXT, LONG_TEXT,
    INTEGER, DECIMAL,
    PHONE, YEAR, DATE,
    YES_NO, SINGLE, MULTI, DROPDOWN,
    NUMBER_OR_CHOICE,  // number OR one of extraChoices (e.g. "Not Applicable")
    IMAGE
}

/** All answers as strings, keyed by question id (e.g. "13.a"). MULTI values are joined with MULTI_SEP. */
typealias Answers = Map<String, String>

const val MULTI_SEP = "|"
const val MIN_YEAR = 1950

fun Answers.multi(id: String): Set<String> =
    this[id]?.split(MULTI_SEP)?.filter { it.isNotBlank() }?.toSet() ?: emptySet()

fun Answers.int(id: String): Int? = this[id]?.toIntOrNull()
fun Answers.isYes(id: String): Boolean = this[id] == "Yes"
fun otherKey(id: String) = "${id}_other"

/** GPS values stored next to the answers (not questions). */
const val LAT_KEY = "latitude"
const val LNG_KEY = "longitude"
/** "<id>_gps" = "1" when that AUTO field was filled from GPS. */
fun gpsKey(id: String) = "${id}_gps"

/** Options like "Other (please specify)" / "Other (specify)" get an extra text box. */
fun String.isOtherOption() = contains("specify", ignoreCase = true)

data class Question(
    val id: String,                       // matches "Qn No." in the sheet
    val text: String,
    val type: QType,
    val options: List<String> = emptyList(),
    val optionsProvider: ((Answers) -> List<String>)? = null, // dynamic dropdowns
    val required: Boolean = true,
    val manualIfEmpty: Boolean = false,   // AUTO field becomes editable if GPS did not provide it
    val hint: String? = null,
    val min: Double? = null,
    val max: Double? = null,
    val maxWords: Int? = null,
    val extraChoices: List<String> = emptyList(),
    val exclusive: Set<String> = emptySet(), // MULTI: "None" style options
    val visibleIf: (Answers) -> Boolean = { true },
    val validate: ((Answers) -> String?)? = null,
)

data class Section(val title: String, val questions: List<Question>)

/** Returns an error message or null if valid. Call only for visible questions. */
fun Question.validateValue(a: Answers, resolvedOptions: List<String>): String? {
    val v = a[id]?.trim().orEmpty()
    if (v.isEmpty()) return if (required) "Required" else null

    when (type) {
        QType.PHONE -> if (!Regex("\\d{10}").matches(v)) return "Enter a 10 digit number"
        QType.YEAR -> {
            val y = v.toIntOrNull()
            if (y == null || y !in MIN_YEAR..LocalDate.now().year) return "Enter a valid year"
        }
        QType.INTEGER, QType.DECIMAL -> numberError(v)?.let { return it }
        QType.NUMBER_OR_CHOICE -> if (v !in extraChoices) numberError(v)?.let { return it }
        QType.LONG_TEXT -> {
            val words = v.split(Regex("\\s+")).size
            if (maxWords != null && words > maxWords) return "Max $maxWords words ($words entered)"
        }
        QType.SINGLE, QType.YES_NO, QType.DROPDOWN ->
            if (v !in resolvedOptions) return "Select a valid option"
        else -> Unit
    }

    val selected = if (type == QType.MULTI) a.multi(id) else setOf(v)
    if (selected.any { it.isOtherOption() } && a[otherKey(id)].isNullOrBlank()) return "Please specify"

    return validate?.invoke(a)
}

private fun Question.numberError(v: String): String? {
    val d = v.toDoubleOrNull() ?: return "Enter a number"
    if (min != null && d < min) return "Minimum is ${min.toBigDecimal().stripTrailingZeros().toPlainString()}"
    if (max != null && d > max) return "Maximum is ${max.toBigDecimal().stripTrailingZeros().toPlainString()}"
    return null
}