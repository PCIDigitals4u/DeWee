package com.pci.dewee_bihar.ui.login

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pci.dewee_bihar.ui.data.db.CustomerProfileEntity
import com.pci.dewee_bihar.ui.data.repositry.Repository
import com.pixplicity.easyprefs.library.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

data class InstallationFormState(
    val dateOfInstallation: String = "",     // display: dd-MMM-yyyy (date picker se set hota hai)
    val brandName: String = "",
    val totalCapacity: String = "",
    val advancePayment: String = "",
    val duesAmount: String = "",
    val repaymentDuration: String = "",      // months, sirf digits, max 3
    val emiAmount: String = "",
    val imagePath: String? = null,           // app ke private folder me copy ki hui image
    val imageName: String? = null,
    val errors: Map<String, String> = emptyMap(),
    val message: String? = null,             // snackbar
    val isSaving: Boolean = false,
    val saveSuccess: Boolean = false
)

class InstallationFormViewModel(
    application: Application,
    private val repository: Repository,
    private val profile: CustomerProfileEntity,
    private val pmRecord: PMSuryaGharEntity
) : AndroidViewModel(application) {

    companion object {
        const val KEY_DATE = "date"
        const val KEY_BRAND = "brand"
        const val KEY_CAPACITY = "capacity"
        const val KEY_ADVANCE = "advance"
        const val KEY_DUES = "dues"
        const val KEY_DURATION = "duration"
        const val KEY_EMI = "emi"
        const val KEY_IMAGE = "image"

        private const val MAX_IMAGE_BYTES = 500 * 1024L
        private val ALLOWED_MIME = setOf("image/jpeg", "image/jpg", "image/png")

        private val ISO_DATE = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
        private val DISPLAY_DATE = SimpleDateFormat("dd-MMM-yyyy", Locale.ENGLISH)
        private val ISO_DATE_TIME = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.ENGLISH)
    }

    private val _state = MutableStateFlow(
        InstallationFormState(dateOfInstallation = DISPLAY_DATE.format(Date()))
    )
    val state: StateFlow<InstallationFormState> = _state.asStateFlow()

    private var existing: InstallationEntityBihar? = null
    private var installDateIso: String = ISO_DATE.format(Date())

    /** PM Surya Ghar upload ke baad server se mila approval id. */
    // NOTE: field ka naam apne PMSuryaGharEntity ke hisaab se badal lena (ApprovalId assume kiya hai).
    private val approvedId: String = pmRecord.ApprovalId?.toString().orEmpty()

    init {
        loadExisting()
    }

    // ---------------------------------------------------------------
    // Edit mode: pehle se saved record ho to prefill
    // ---------------------------------------------------------------
    private fun loadExisting() {
        viewModelScope.launch {
            val e = repository.getInstallationEntityBiharByProfileUuid(profile.uuid) ?: return@launch
            existing = e
            installDateIso = e.installationDate
            _state.update {
                it.copy(
                    dateOfInstallation = runCatching { DISPLAY_DATE.format(ISO_DATE.parse(e.installationDate)!!) }
                        .getOrDefault(it.dateOfInstallation),
                    brandName = e.brandName,
                    totalCapacity = e.totalInstalledCapacity.toInput().take(3),
                    advancePayment = e.advancePayment.toInput(),
                    duesAmount = e.duesAmount.toInput(),
                    // purana data "12 months" jaisa ho sakta hai, isliye sirf digits rakhte hain
                    repaymentDuration = e.repaymentDuration.filter { c -> c.isDigit() }.take(3),
                    emiAmount = e.emiAmount.toInput(),
                    imagePath = e.installationImagePath.takeIf { p -> File(p).exists() },
                    imageName = File(e.installationImagePath).name
                )
            }
        }
    }

    // ---------------------------------------------------------------
    // Date picker: DatePicker UTC midnight millis deta hai
    // ---------------------------------------------------------------
    fun onDateSelected(utcMillis: Long) {
        // UTC se y/m/d nikal ke local date banate hain, taaki timezone se din aage-peeche na ho
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
        val picked = Calendar.getInstance().apply {
            clear()
            set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH))
        }.time

        if (picked.after(endOfToday())) {
            _state.update { it.copy(errors = it.errors + (KEY_DATE to "Future date is not allowed")) }
            return
        }

        installDateIso = ISO_DATE.format(picked)
        _state.update {
            it.copy(dateOfInstallation = DISPLAY_DATE.format(picked), errors = it.errors - KEY_DATE)
        }
    }

    private fun endOfToday(): Date = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.time

    // ---------------------------------------------------------------
    // Field updates (type karte hi us field ka error hat jata hai)
    // ---------------------------------------------------------------
    fun onBrandChange(v: String) = _state.update {
        it.copy(brandName = v.take(50), errors = it.errors - KEY_BRAND)
    }

    /** Decimal allowed, total max 3 characters (jaise 5, 10, 5.5, 99). */
    fun onCapacityChange(v: String) = _state.update {
        it.copy(totalCapacity = v.sanitizeDecimal().take(3), errors = it.errors - KEY_CAPACITY)
    }

    fun onAdvanceChange(v: String) = _state.update {
        it.copy(advancePayment = v.sanitizeDecimal(), errors = it.errors - KEY_ADVANCE)
    }

    fun onDuesChange(v: String) = _state.update {
        it.copy(duesAmount = v.sanitizeDecimal(), errors = it.errors - KEY_DUES)
    }

    /** Sirf digits, max 3 length (months). */
    fun onDurationChange(v: String) = _state.update {
        it.copy(
            repaymentDuration = v.filter { c -> c.isDigit() }.take(3),
            errors = it.errors - KEY_DURATION
        )
    }

    fun onEmiChange(v: String) = _state.update {
        it.copy(emiAmount = v.sanitizeDecimal(), errors = it.errors - KEY_EMI - KEY_DURATION)
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }

    // ---------------------------------------------------------------
    // Image: JPG / JPEG / PNG only, max 500 KB
    // ---------------------------------------------------------------
    fun onImagePicked(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { copyPickedImage(uri) }
                .onSuccess { (path, name) ->
                    _state.update {
                        it.copy(imagePath = path, imageName = name, errors = it.errors - KEY_IMAGE)
                    }
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(errors = it.errors + (KEY_IMAGE to (e.message ?: "Invalid image")))
                    }
                }
        }
    }

    private fun copyPickedImage(uri: Uri): Result<Pair<String, String>> = runCatching {
        val ctx = getApplication<Application>()
        val cr = ctx.contentResolver

        val mime = cr.getType(uri).orEmpty().lowercase(Locale.ENGLISH)
        require(mime in ALLOWED_MIME) { "Sirf JPG, JPEG ya PNG image allowed hai" }

        var displayName = "installation_image"
        cr.query(uri, null, null, null, null)?.use { c ->
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && c.moveToFirst()) displayName = c.getString(idx) ?: displayName
        }

        val dir = File(ctx.filesDir, "installation_images").apply { mkdirs() }
        val tmp = File(dir, "installation_${profile.uuid}.tmp")
        cr.openInputStream(uri)?.use { input -> tmp.outputStream().use { input.copyTo(it) } }
            ?: throw IllegalStateException("Image read nahi ho payi")

        if (tmp.length() > MAX_IMAGE_BYTES) {
            tmp.delete()
            throw IllegalArgumentException("Image 500 KB se badi hai")
        }

        // purani image hatao, nayi final naam se rakho
        val ext = if (mime == "image/png") "png" else "jpg"
        dir.listFiles { f -> f.name.startsWith("installation_${profile.uuid}.") && f.extension != "tmp" }
            ?.forEach { it.delete() }
        val finalFile = File(dir, "installation_${profile.uuid}.$ext")
        tmp.renameTo(finalFile)

        finalFile.absolutePath to displayName
    }

    // ---------------------------------------------------------------
    // Validation
    // ---------------------------------------------------------------
    private fun validate(s: InstallationFormState): Map<String, String> {
        val e = linkedMapOf<String, String>()

        // Date: required aur aaj se aage ki nahi
        val parsedDate = runCatching { ISO_DATE.parse(installDateIso) }.getOrNull()
        when {
            s.dateOfInstallation.isBlank() || parsedDate == null -> e[KEY_DATE] = "Date of Installation is required"
            parsedDate.after(endOfToday()) -> e[KEY_DATE] = "Future date is not allowed"
        }

        when {
            s.brandName.isBlank() -> e[KEY_BRAND] = "Brand Name is required"
            s.brandName.trim().length < 2 -> e[KEY_BRAND] = "Brand Name is too short"
        }

        val capacity = s.totalCapacity.toDoubleOrNull()
        when {
            s.totalCapacity.isBlank() -> e[KEY_CAPACITY] = "Total Installed Capacity is required"
            capacity == null || capacity <= 0.0 -> e[KEY_CAPACITY] = "Capacity must be greater than 0"
        }

        if (s.advancePayment.isNotBlank() && s.advancePayment.toDoubleOrNull() == null)
            e[KEY_ADVANCE] = "Enter a valid amount"
        if (s.duesAmount.isNotBlank() && s.duesAmount.toDoubleOrNull() == null)
            e[KEY_DUES] = "Enter a valid amount"
        if (s.emiAmount.isNotBlank() && s.emiAmount.toDoubleOrNull() == null)
            e[KEY_EMI] = "Enter a valid amount"

        // Duration: bhari ho to 1-999 months
        if (s.repaymentDuration.isNotBlank()) {
            val months = s.repaymentDuration.toIntOrNull()
            if (months == null || months <= 0) e[KEY_DURATION] = "Enter duration in months (1-999)"
        }
        // EMI bhari hai to duration zaroori
        if ((s.emiAmount.toDoubleOrNull() ?: 0.0) > 0.0 && s.repaymentDuration.isBlank())
            e[KEY_DURATION] = "Repayment Duration is required when EMI is entered"

        val path = s.imagePath
        when {
            path.isNullOrBlank() -> e[KEY_IMAGE] = "Installation Image is required"
            !File(path).exists() -> e[KEY_IMAGE] = "Image file not found, dobara select karo"
        }

        return e
    }

    // ---------------------------------------------------------------
    // Save (sirf local DB me)
    // ---------------------------------------------------------------
    fun onSave() {
        val s = _state.value
        if (s.isSaving) return

        if (approvedId.isBlank()) {
            _state.update { it.copy(message = "Approval ID nahi mila. PM Surya Ghar record dobara sync karo.") }
            return
        }

        val errors = validate(s)
        if (errors.isNotEmpty()) {
            val extra = errors.size - 1
            _state.update {
                it.copy(
                    errors = errors,
                    message = errors.values.first() + if (extra > 0) " (+$extra more)" else ""
                )
            }
            return
        }

        _state.update { it.copy(isSaving = true, errors = emptyMap(), message = null) }

        viewModelScope.launch {
            try {
                val capacity = s.totalCapacity.toDouble()
                val entity = InstallationEntityBihar(
                    uuid = existing?.uuid ?: UUID.randomUUID().toString(),
                    profileUuid = profile.uuid,
                    applicantId = profile.CustomerId.lowercase(),
                    pmSuryaGharApprovedId = approvedId.lowercase(),
                    installationDate = installDateIso,
                    brandName = s.brandName.trim(),
                    actualInstalledCapacity = capacity,   // form me ek hi capacity field hai
                    totalInstalledCapacity = capacity,
                    advancePayment = s.advancePayment.toDoubleOrNull() ?: 0.0,
                    duesAmount = s.duesAmount.toDoubleOrNull() ?: 0.0,
                    repaymentDuration = s.repaymentDuration.trim(),
                    emiAmount = s.emiAmount.toDoubleOrNull() ?: 0.0,
                    installationImagePath = s.imagePath!!,
                    createdBy = Prefs.getString("userId"),
                    isVersion = "1",
                    sysDate = ISO_DATE_TIME.format(Date()),
                    isExported = 0
                )
                repository.insertInstallationEntityBihar(entity)
                existing = entity
                _state.update { it.copy(isSaving = false, saveSuccess = true) }
            } catch (e: Exception) {
                _state.update { it.copy(isSaving = false, message = e.message ?: "Save failed") }
            }
        }
    }

    // ---------------------------------------------------------------
    private fun Double.toInput(): String =
        if (this == 0.0) "" else BigDecimal.valueOf(this).stripTrailingZeros().toPlainString()

    /** Sirf digits + ek dot, max 2 decimal, max 10 chars. */
    private fun String.sanitizeDecimal(): String {
        var seenDot = false
        val sb = StringBuilder()
        for (c in this) {
            when {
                c.isDigit() -> sb.append(c)
                c == '.' && !seenDot -> { seenDot = true; sb.append(c) }
            }
        }
        val s = sb.toString()
        val dot = s.indexOf('.')
        val limited = if (dot >= 0 && s.length - dot - 1 > 2) s.substring(0, dot + 3) else s
        return limited.take(10)
    }

    class Factory(
        private val application: Application,
        private val repository: Repository,
        private val profile: CustomerProfileEntity,
        private val pmRecord: PMSuryaGharEntity
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(InstallationFormViewModel::class.java)) {
                return InstallationFormViewModel(application, repository, profile, pmRecord) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}