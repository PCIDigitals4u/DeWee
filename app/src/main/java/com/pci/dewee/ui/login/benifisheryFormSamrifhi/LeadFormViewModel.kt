/*
package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pci.dewee.ui.data.db.AppDao
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.refral.GPS_ADDRESS_KEY
import com.pci.dewee.ui.refral.REFERRAL_ADDRESS_KEY
import com.pci.dewee.ui.refral.REFERRAL_KEY
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

sealed interface SubmitState {
    data object Idle : SubmitState
    data object Submitting : SubmitState
    data class Success(val synced: Boolean, val message: String) : SubmitState
    data class Failed(val message: String) : SubmitState
}

sealed interface LocationState {
    data object Idle : LocationState
    data object Fetching : LocationState
    data class Success(val lat: Double, val lng: Double) : LocationState
    data class Failed(val message: String) : LocationState
}

class LeadFormViewModel(
    private val lookup: LookupData,
    private val repo: LeadRepository,
    private val editUuid: String? = null,
    private val presetUuid: String? = null,      // consent ka uuid
    private val presetAnswers: Answers = emptyMap(),   // referral se aaya data (sirf naye lead me)
) : ViewModel() {

    val isEdit: Boolean get() = editUuid != null

    val sections: List<Section> = LeadQuestions.build(lookup)
    private val allQuestions = sections.flatMap { it.questions }

    private val _answers = MutableStateFlow<Answers>(
        mapOf("1" to (editUuid ?: presetUuid?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()))
    )
    val answers: StateFlow<Answers> = _answers.asStateFlow()

    private val _errors = MutableStateFlow<Map<String, String>>(emptyMap())
    val errors: StateFlow<Map<String, String>> = _errors.asStateFlow()

    private val _submitState = MutableStateFlow<SubmitState>(SubmitState.Idle)
    val submitState: StateFlow<SubmitState> = _submitState.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _locationState = MutableStateFlow<LocationState>(LocationState.Idle)
    val locationState: StateFlow<LocationState> = _locationState.asStateFlow()

    private val _lookupTick = MutableStateFlow(0)
    val lookupTick: StateFlow<Int> = _lookupTick.asStateFlow()

    private val _editLoadFailed = MutableStateFlow(false)
    val editLoadFailed: StateFlow<Boolean> = _editLoadFailed.asStateFlow()

    val participantId: String get() = _answers.value["1"].orEmpty()

    init {
        viewModelScope.launch {
            lookup.preload()
            lookup.preloadMasters(LeadMasters.BY_QID)
            debugCheckMasters()

            val loaded: Answers? = if (editUuid != null) {
                repo.loadFinal(editUuid)
            } else {
                // Draft tabhi lo jab wo isi consent ka ho
                repo.loadDraft()?.takeIf { presetUuid.isNullOrBlank() || it["1"] == presetUuid }
            }
            val draft = when {
                editUuid != null || presetAnswers.isEmpty() -> loaded
                loaded == null -> presetAnswers
                else -> loaded + presetAnswers.filterKeys { it == REFERRAL_KEY }
            }?.let { LeadMasters.withNewCasteLabel(it) }
            if (editUuid != null) {
                Log.d("LeadEdit", "editUuid=$editUuid, loaded answers=${draft?.size}")
                if (draft.isNullOrEmpty()) _editLoadFailed.value = true
            }

            // block / GP lists pehle load karo (district/block/GP ke naam Room me direct hain)
            draft?.get("3")?.let { d ->
                lookup.loadBlocks(d)
                draft["5"]?.let { b -> lookup.loadGps(d, b) }
            }
            _lookupTick.update { it + 1 }

            // Room se aaye answers me dropdown ki id hai -> label me badlo
            val resolved: Answers? =
                if (draft != null && editUuid != null) resolveRoomIds(draft) else draft

            val start = (resolved ?: _answers.value) +
                    ("1" to participantIdFrom(resolved)) +
                    ("2" to lookup.defaultStateName())

            val normalized = normalize(start, lenient = editUuid != null)
            if (editUuid != null) {
                Log.d("LeadEdit", "restored=${normalized.size} of saved=${start.size}, dropped=${start.keys - normalized.keys}")
            }
            _answers.value = normalized

            val lat = start[LAT_KEY]?.toDoubleOrNull()
            val lng = start[LNG_KEY]?.toDoubleOrNull()
            if (lat != null && lng != null) _locationState.value = LocationState.Success(lat, lng)
            _lookupTick.update { it + 1 }
            _isLoading.value = false
        }
    }

    private fun participantIdFrom(draft: Answers?): String =
        editUuid ?: presetUuid?.takeIf { it.isNotBlank() }
        ?: draft?.get("1") ?: _answers.value["1"].orEmpty()

    fun optionsFor(q: Question, a: Answers): List<String> = q.optionsProvider?.invoke(a) ?: q.options

    private fun debugCheckMasters() {
        allQuestions.forEach { q ->
            val key = LeadMasters.BY_QID[q.id] ?: return@forEach
            val fromMaster = lookup.masterOptions(key)
            if (fromMaster.isEmpty()) {
                Log.w("MasterCheck", "Q${q.id} [$key] master is EMPTY -> using hardcoded options")
                return@forEach
            }
            val missing = q.options.filterNot { it in fromMaster }
            if (missing.isNotEmpty()) Log.w("MasterCheck", "Q${q.id} [$key] hardcoded not in master: $missing")
        }
    }

    fun onAnswer(id: String, value: String?) {
        val old = _answers.value[id]
        val base = if (value.isNullOrBlank()) _answers.value - id else _answers.value + (id to value)
        _answers.value = normalize(base)
        _errors.update { it - id.removeSuffix("_other") }
        saveDraftLocally()

        if (value != null && value != old) {
            when (id) {
                "3" -> viewModelScope.launch { lookup.loadBlocks(value); _lookupTick.update { it + 1 } }
                "5" -> _answers.value["3"]?.let { d ->
                    viewModelScope.launch { lookup.loadGps(d, value); _lookupTick.update { it + 1 } }
                }
            }
        }
    }

    fun onLocationFetching() { _locationState.value = LocationState.Fetching }
    fun onLocationFailed(message: String) { _locationState.value = LocationState.Failed(message) }

    fun onLocationResult(r: LocationResult) {
        val address = r.address ?: String.format(Locale.US, "%.6f, %.6f", r.lat, r.lng)
        // Referral ka address ho to Qn 8 me wahi rahe, GPS address sirf "Location" me jaaye
        val shown = _answers.value[REFERRAL_ADDRESS_KEY] ?: address
        var a = _answers.value + (LAT_KEY to r.lat.toString()) + (LNG_KEY to r.lng.toString()) +
                ("8" to shown) + (GPS_ADDRESS_KEY to address)
        a = if (r.pincode != null) a + ("9" to r.pincode) + (gpsKey("9") to "1") else a - gpsKey("9")
        _answers.value = normalize(a)
        _errors.update { it - "8" - "9" }
        _locationState.value = LocationState.Success(r.lat, r.lng)
        saveDraftLocally()
    }

    private fun saveDraftLocally() {
        if (isEdit) return
        val snapshot = _answers.value
        viewModelScope.launch { repo.saveDraft(snapshot) }
    }

    fun validateSection(index: Int): Boolean {
        val a = _answers.value
        val errs = sections[index].questions
            .filter { it.visibleIf(a) }
            .mapNotNull { q -> q.validateValue(a, optionsFor(q, a))?.let { q.id to it } }
            .toMap()
        _errors.value = errs
        return errs.isEmpty()
    }

    fun firstInvalidSection(): Int? = sections.indices.firstOrNull { !validateSection(it) }

    fun finalSubmit() {
        if (_submitState.value is SubmitState.Submitting) return
        _submitState.value = SubmitState.Submitting
        // Pehle hardcoded fallback, phir API master upar se: dono me ho to API master ki id jeetegi
        val fallback = LeadMasters.withMultiIds(_answers.value)
        val payload = fallback + lookup.multiIdsFor(fallback)
            .map { (qid, list) -> multiIdsKey(qid) to list.joinToString(",") }
        val ids = installationId(payload) + LeadMasters.singleIds(payload) + lookup.idsFor(payload)
        logMissingIds(payload, ids)
        val smdJson = SmdLeadMapper.build(
            a = payload,
            ids = ids,
            optionsOf = { qn -> allQuestions.firstOrNull { it.id == qn }?.let { optionsFor(it, payload) }.orEmpty() }
        )
        viewModelScope.launch {
            val saved = repo.saveFinal(payload, ids, smdJson)
            if (saved.isFailure) {
                _submitState.value = SubmitState.Failed(saved.exceptionOrNull()?.message ?: "Could not save the record.")
                return@launch
            }
            if (!isEdit) repo.clearDraft()
            _submitState.value = SubmitState.Success(
                false,
                if (isEdit) "Record updated on this device. You can upload it later from the list."
                else "Record saved on this device. You can upload it later from the list."
            )
        }
    }

    */
/** Qn 30 ka master nahi hai: option ki position (1, 2, 3) hi id hai. *//*

    private fun installationId(a: Answers): Map<String, Int> {
        val q = allQuestions.firstOrNull { it.id == "30" } ?: return emptyMap()
        val pos = optionsFor(q, a).indexOf(a["30"])
        return if (pos >= 0) mapOf("30" to pos + 1) else emptyMap()
    }

    */
/** Jis master question ka jawab hai par id nahi mili, uska label server par chala jayega -> log me dikhao. *//*

    private fun logMissingIds(a: Answers, ids: Map<String, Int>) {
        LeadMasters.BY_QID.forEach { (qid, key) ->
            if (a[qid].isNullOrBlank()) return@forEach
            val found = if (qid in LeadMasters.MULTI_QIDS) !a[multiIdsKey(qid)].isNullOrBlank() else qid in ids
            if (!found) Log.w("MasterCheck", "Q$qid [$key] id NAHI mili, label='${a[qid]}'")
        }
    }

    fun dismissSubmitError() { _submitState.value = SubmitState.Idle }

    // ───────────── Room ids -> labels ─────────────

    private fun canonical(v: String, opts: List<String>): String? {
        if (v in opts) return v
        val t = v.trim()
        return opts.firstOrNull { it.trim().equals(t, ignoreCase = true) }
    }

    private fun resolveRoomIds(raw: Answers): Answers {
        val out = raw.toMutableMap()
        out.remove("__fromRoom")
        val typed = setOf(QType.DROPDOWN, QType.SINGLE, QType.MULTI, QType.YES_NO)

        for (q in allQuestions) {
            if (q.type !in typed) continue
            val v = out[q.id] ?: continue
            val opts = optionsFor(q, out)
            if (opts.isEmpty()) continue

            fun one(token: String): String? {
                canonical(token, opts)?.let { return it }
                val id = token.trim().toIntOrNull() ?: return null

                lookup.labelForId(q.id, id)?.let { lbl -> return canonical(lbl, opts) ?: lbl }

                if (LeadMasters.BY_QID[q.id] == null && q.type == QType.SINGLE) {
                    opts.getOrNull(id - 1)?.let { return it }     // 0-based ho to (id) karo
                }
                return null
            }

            val tokens = v.split(MULTI_SEP, ",").map { it.trim() }.filter { it.isNotEmpty() }
            val labels = tokens.map { one(it) }
            if (labels.isNotEmpty() && labels.all { it != null }) {
                out[q.id] = labels.joinToString(MULTI_SEP)
            } else {
                Log.w("LeadEdit", "Q${q.id} unresolved raw='$v' options=${opts.take(5)}")
                // out.remove(q.id)  <- hata do, raw value rehne do
            }
        }
        return out
    }

    // ───────────── normalize ─────────────

    */
/** lenient = true sirf edit restore ke time: match na ho to bhi saved answer rakho. *//*

    private fun normalize(start: Answers, lenient: Boolean = false): Answers {
        var current = start
        while (true) {
            var next = current
            next = if (next["3"] != null)
                next + ("4" to if (lookup.isAspirational(next["3"])) "Yes" else "No")
            else next - "4"

            val category = lookup.categoryOf(next["26"])
            next = if (category != null) next + ("27" to category) else next - "27"

            for (q in allQuestions) {
                if (!q.visibleIf(next)) {
                    next = next - q.id - otherKey(q.id)
                } else if (q.optionsProvider != null) {
                    val v = next[q.id] ?: continue
                    val opts = q.optionsProvider.invoke(next)
                    if (q.type == QType.MULTI) {
                        val mapped = v.split(MULTI_SEP).filter { it.isNotBlank() }.map { canonical(it, opts) }
                        if (mapped.all { it != null }) {
                            val joined = mapped.joinToString(MULTI_SEP)
                            if (joined != v) next = next + (q.id to joined)
                        } else if (!lenient) next = next - q.id
                    } else {
                        val c = canonical(v, opts)
                        if (c != null) { if (c != v) next = next + (q.id to c) }
                        else if (!lenient) next = next - q.id
                    }
                }
            }
            if (next == current) return next
            current = next
        }
    }

    class Factory(
        private val repository: Repository,
        private val leadRepository: LeadRepository,
        private val smdDao: AppDao?,
        private val editUuid: String? = null,
        private val presetUuid: String? = null,
        private val presetAnswers: Answers = emptyMap(),
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            LeadFormViewModel(RepositoryLookupData(repository, smdDao), leadRepository, editUuid, presetUuid, presetAnswers) as T
    }
}*/

package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pci.dewee.ui.data.db.AppDao
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.refral.GPS_ADDRESS_KEY
import com.pci.dewee.ui.refral.REFERRAL_ADDRESS_KEY
import com.pci.dewee.ui.refral.REFERRAL_KEY
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

sealed interface SubmitState {
    data object Idle : SubmitState
    data object Submitting : SubmitState
    data class Success(val synced: Boolean, val message: String) : SubmitState
    data class Failed(val message: String) : SubmitState
}

sealed interface LocationState {
    data object Idle : LocationState
    data object Fetching : LocationState
    data class Success(val lat: Double, val lng: Double) : LocationState
    data class Failed(val message: String) : LocationState
}

class LeadFormViewModel(
    private val lookup: LookupData,
    private val repo: LeadRepository,
    private val editUuid: String? = null,
    private val presetUuid: String? = null,      // consent ka uuid
    private val presetAnswers: Answers = emptyMap(),   // referral se aaya data (sirf naye lead me)
) : ViewModel() {

    val isEdit: Boolean get() = editUuid != null

    val sections: List<Section> = LeadQuestions.build(lookup)
    private val allQuestions = sections.flatMap { it.questions }

    private val _answers = MutableStateFlow<Answers>(
        mapOf("1" to (editUuid ?: presetUuid?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()))
    )
    val answers: StateFlow<Answers> = _answers.asStateFlow()

    private val _errors = MutableStateFlow<Map<String, String>>(emptyMap())
    val errors: StateFlow<Map<String, String>> = _errors.asStateFlow()

    private val _submitState = MutableStateFlow<SubmitState>(SubmitState.Idle)
    val submitState: StateFlow<SubmitState> = _submitState.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _locationState = MutableStateFlow<LocationState>(LocationState.Idle)
    val locationState: StateFlow<LocationState> = _locationState.asStateFlow()

    private val _lookupTick = MutableStateFlow(0)
    val lookupTick: StateFlow<Int> = _lookupTick.asStateFlow()

    private val _editLoadFailed = MutableStateFlow(false)
    val editLoadFailed: StateFlow<Boolean> = _editLoadFailed.asStateFlow()

    val participantId: String get() = _answers.value["1"].orEmpty()

    init {
        viewModelScope.launch {
            lookup.preload()
            lookup.preloadMasters(LeadMasters.BY_QID)
            debugCheckMasters()

            val loaded: Answers? = if (editUuid != null) {
                repo.loadFinal(editUuid)
            } else {
                // Draft tabhi lo jab wo isi consent ka ho
                repo.loadDraft()?.takeIf { presetUuid.isNullOrBlank() || it["1"] == presetUuid }
            }
            val draft = when {
                editUuid != null || presetAnswers.isEmpty() -> loaded
                loaded == null -> presetAnswers
                else -> loaded + presetAnswers.filterKeys { it == REFERRAL_KEY }
            }?.let { LeadMasters.withNewCasteLabel(it) }
            if (editUuid != null) {
                Log.d("LeadEdit", "editUuid=$editUuid, loaded answers=${draft?.size}")
                if (draft.isNullOrEmpty()) _editLoadFailed.value = true
            }

            // block / GP lists pehle load karo (district/block/GP ke naam Room me direct hain)
            draft?.get("3")?.let { d ->
                lookup.loadBlocks(d)
                draft["5"]?.let { b -> lookup.loadGps(d, b) }
            }
            _lookupTick.update { it + 1 }

            // Room se aaye answers me dropdown ki id hai -> label me badlo
            val resolved: Answers? =
                if (draft != null && editUuid != null) resolveRoomIds(draft) else draft

            val start = (resolved ?: _answers.value) +
                    ("1" to participantIdFrom(resolved)) +
                    ("2" to lookup.defaultStateName())

            val normalized = normalize(start, lenient = editUuid != null)
            if (editUuid != null) {
                Log.d("LeadEdit", "restored=${normalized.size} of saved=${start.size}, dropped=${start.keys - normalized.keys}")
            }
            _answers.value = normalized

            val lat = start[LAT_KEY]?.toDoubleOrNull()
            val lng = start[LNG_KEY]?.toDoubleOrNull()
            if (lat != null && lng != null) _locationState.value = LocationState.Success(lat, lng)
            _lookupTick.update { it + 1 }
            _isLoading.value = false
        }
    }

    private fun participantIdFrom(draft: Answers?): String =
        editUuid ?: presetUuid?.takeIf { it.isNotBlank() }
        ?: draft?.get("1") ?: _answers.value["1"].orEmpty()

    fun optionsFor(q: Question, a: Answers): List<String> = q.optionsProvider?.invoke(a) ?: q.options

    private fun debugCheckMasters() {
        allQuestions.forEach { q ->
            val key = LeadMasters.BY_QID[q.id] ?: return@forEach
            val fromMaster = lookup.masterOptions(key)
            if (fromMaster.isEmpty()) {
                Log.w("MasterCheck", "Q${q.id} [$key] master is EMPTY -> using hardcoded options")
                return@forEach
            }
            val missing = q.options.filterNot { it in fromMaster }
            if (missing.isNotEmpty()) Log.w("MasterCheck", "Q${q.id} [$key] hardcoded not in master: $missing")
        }
    }

    fun onAnswer(id: String, rawValue: String?) {
        val value = zeroIfNotApplicable(id, rawValue)
        val old = _answers.value[id]
        val base = if (value.isNullOrBlank()) _answers.value - id else _answers.value + (id to value)
        _answers.value = normalize(base)
        _errors.update { liveErrors(it, id) }
        saveDraftLocally()

        if (value != null && value != old) {
            when (id) {
                "3" -> viewModelScope.launch { lookup.loadBlocks(value); _lookupTick.update { it + 1 } }
                "5" -> _answers.value["3"]?.let { d ->
                    viewModelScope.launch { lookup.loadGps(d, value); _lookupTick.update { it + 1 } }
                }
            }
        }
    }

    /** Number wale sawal me "Not Applicable" / "Not Available" dabane par input me 0 aata hai. */
    private fun zeroIfNotApplicable(id: String, value: String?): String? {
        val q = allQuestions.firstOrNull { it.id == id } ?: return value
        val notApplicable = q.type == QType.NUMBER_OR_CHOICE &&
                NOT_APPLICABLE.any { it.equals(value?.trim(), ignoreCase = true) }
        return if (notApplicable) "0" else value
    }

    /**
     * Submit wale saare errors form bharte waqt hi (wahi validateValue). Check hote hain:
     * - abhi badla gaya sawal aur usi section me usse upar ke saare sawal (chhoda hua "required" bhi)
     * - jin par pehle se error hai, aur bhare hue typing wale sawal (53 badle to 54 bhi)
     * Neeche ke sawal, jahan user abhi pahuncha nahi, unpar error nahi aata.
     */
    private fun liveErrors(current: Map<String, String>, changedKey: String): Map<String, String> {
        val a = _answers.value
        val changedId = changedKey.removeSuffix("_other")
        val reached = sections.firstOrNull { s -> s.questions.any { it.id == changedId } }
            ?.questions.orEmpty()
            .let { qs -> qs.take(qs.indexOfFirst { it.id == changedId } + 1) }
            .map { it.id }.toSet()
        val fetchingLocation = _locationState.value is LocationState.Fetching
        val result = mutableMapOf<String, String>()
        for (q in allQuestions) {
            if (!q.visibleIf(a)) continue
            // GPS abhi aa raha hai: Address / Pincode ka error tab tak nahi
            if (q.type == QType.AUTO && fetchingLocation && q.id != changedId) continue
            val answered = !a[q.id].isNullOrBlank()
            // Option abhi chuna hai: "Other" ka text likhne se pehle hi error na dikhe
            if (q.id == changedKey && q.type in CHOICE_TYPES && answered) continue
            val check = q.id in reached || q.id in current || (answered && q.type in TYPED_TYPES)
            if (check) q.validateValue(a, optionsFor(q, a))?.let { result[q.id] = it }
        }
        return result
    }

    fun onLocationFetching() { _locationState.value = LocationState.Fetching }
    fun onLocationFailed(message: String) { _locationState.value = LocationState.Failed(message) }

    fun onLocationResult(r: LocationResult) {
        val address = r.address ?: String.format(Locale.US, "%.6f, %.6f", r.lat, r.lng)
        // Referral ka address ho to Qn 8 me wahi rahe, GPS address sirf "Location" me jaaye
        val shown = _answers.value[REFERRAL_ADDRESS_KEY] ?: address
        var a = _answers.value + (LAT_KEY to r.lat.toString()) + (LNG_KEY to r.lng.toString()) +
                ("8" to shown) + (GPS_ADDRESS_KEY to address)
        a = if (r.pincode != null) a + ("9" to r.pincode) + (gpsKey("9") to "1") else a - gpsKey("9")
        _answers.value = normalize(a)
        _errors.update { it - "8" - "9" }
        _locationState.value = LocationState.Success(r.lat, r.lng)
        saveDraftLocally()
    }

    private fun saveDraftLocally() {
        if (isEdit) return
        val snapshot = _answers.value
        viewModelScope.launch { repo.saveDraft(snapshot) }
    }

    fun validateSection(index: Int): Boolean {
        val a = _answers.value
        val errs = sections[index].questions
            .filter { it.visibleIf(a) }
            .mapNotNull { q -> q.validateValue(a, optionsFor(q, a))?.let { q.id to it } }
            .toMap()
        _errors.value = errs
        return errs.isEmpty()
    }

    fun firstInvalidSection(): Int? = sections.indices.firstOrNull { !validateSection(it) }

    fun finalSubmit() {
        if (_submitState.value is SubmitState.Submitting) return
        _submitState.value = SubmitState.Submitting
        // Pehle hardcoded fallback, phir API master upar se: dono me ho to API master ki id jeetegi
        val fallback = LeadMasters.withMultiIds(_answers.value)
        val payload = fallback + lookup.multiIdsFor(fallback)
            .map { (qid, list) -> multiIdsKey(qid) to list.joinToString(",") }
        val ids = installationId(payload) + LeadMasters.singleIds(payload) + lookup.idsFor(payload)
        logMissingIds(payload, ids)
        val smdJson = SmdLeadMapper.build(
            a = payload,
            ids = ids,
            optionsOf = { qn -> allQuestions.firstOrNull { it.id == qn }?.let { optionsFor(it, payload) }.orEmpty() }
        )
        viewModelScope.launch {
            val saved = repo.saveFinal(payload, ids, smdJson)
            if (saved.isFailure) {
                _submitState.value = SubmitState.Failed(saved.exceptionOrNull()?.message ?: "Could not save the record.")
                return@launch
            }
            if (!isEdit) repo.clearDraft()
            _submitState.value = SubmitState.Success(
                false,
                if (isEdit) "Record updated on this device. You can upload it later from the list."
                else "Record saved on this device. You can upload it later from the list."
            )
        }
    }

    /** Qn 30 ka master nahi hai: option ki position (1, 2, 3) hi id hai. */
    private fun installationId(a: Answers): Map<String, Int> {
        val q = allQuestions.firstOrNull { it.id == "30" } ?: return emptyMap()
        val pos = optionsFor(q, a).indexOf(a["30"])
        return if (pos >= 0) mapOf("30" to pos + 1) else emptyMap()
    }

    /** Jis master question ka jawab hai par id nahi mili, uska label server par chala jayega -> log me dikhao. */
    private fun logMissingIds(a: Answers, ids: Map<String, Int>) {
        LeadMasters.BY_QID.forEach { (qid, key) ->
            if (a[qid].isNullOrBlank()) return@forEach
            val found = if (qid in LeadMasters.MULTI_QIDS) !a[multiIdsKey(qid)].isNullOrBlank() else qid in ids
            if (!found) Log.w("MasterCheck", "Q$qid [$key] id NAHI mili, label='${a[qid]}'")
        }
    }

    fun dismissSubmitError() { _submitState.value = SubmitState.Idle }

    // ───────────── Room ids -> labels ─────────────

    private fun canonical(v: String, opts: List<String>): String? {
        if (v in opts) return v
        val t = v.trim()
        return opts.firstOrNull { it.trim().equals(t, ignoreCase = true) }
    }

    private fun resolveRoomIds(raw: Answers): Answers {
        val out = raw.toMutableMap()
        out.remove("__fromRoom")
        for (q in allQuestions) {
            if (q.type !in CHOICE_TYPES) continue
            val v = out[q.id] ?: continue
            val opts = optionsFor(q, out)
            if (opts.isEmpty()) continue

            fun one(token: String): String? {
                canonical(token, opts)?.let { return it }
                val id = token.trim().toIntOrNull() ?: return null

                lookup.labelForId(q.id, id)?.let { lbl -> return canonical(lbl, opts) ?: lbl }

                if (LeadMasters.BY_QID[q.id] == null && q.type == QType.SINGLE) {
                    opts.getOrNull(id - 1)?.let { return it }     // 0-based ho to (id) karo
                }
                return null
            }

            val tokens = v.split(MULTI_SEP, ",").map { it.trim() }.filter { it.isNotEmpty() }
            val labels = tokens.map { one(it) }
            if (labels.isNotEmpty() && labels.all { it != null }) {
                out[q.id] = labels.joinToString(MULTI_SEP)
            } else {
                Log.w("LeadEdit", "Q${q.id} unresolved raw='$v' options=${opts.take(5)}")
                // out.remove(q.id)  <- hata do, raw value rehne do
            }
        }
        return out
    }

    // ───────────── normalize ─────────────

    /** lenient = true sirf edit restore ke time: match na ho to bhi saved answer rakho. */
    private fun normalize(start: Answers, lenient: Boolean = false): Answers {
        var current = start
        while (true) {
            var next = current
            next = if (next["3"] != null)
                next + ("4" to if (lookup.isAspirational(next["3"])) "Yes" else "No")
            else next - "4"

            val category = lookup.categoryOf(next["26"])
            next = if (category != null) next + ("27" to category) else next - "27"

            for (q in allQuestions) {
                if (!q.visibleIf(next)) {
                    next = next - q.id - otherKey(q.id)
                } else if (q.optionsProvider != null) {
                    val v = next[q.id] ?: continue
                    val opts = q.optionsProvider.invoke(next)
                    if (q.type == QType.MULTI) {
                        val mapped = v.split(MULTI_SEP).filter { it.isNotBlank() }.map { canonical(it, opts) }
                        if (mapped.all { it != null }) {
                            val joined = mapped.joinToString(MULTI_SEP)
                            if (joined != v) next = next + (q.id to joined)
                        } else if (!lenient) next = next - q.id
                    } else {
                        val c = canonical(v, opts)
                        if (c != null) { if (c != v) next = next + (q.id to c) }
                        else if (!lenient) next = next - q.id
                    }
                }
            }
            if (next == current) return next
            current = next
        }
    }

    private companion object {
        val NOT_APPLICABLE = listOf("Not Applicable", "Not Available")
        val CHOICE_TYPES = setOf(QType.DROPDOWN, QType.SINGLE, QType.MULTI, QType.YES_NO)
        val TYPED_TYPES = setOf(
            QType.TEXT, QType.LONG_TEXT, QType.PHONE, QType.DATE, QType.YEAR,
            QType.INTEGER, QType.DECIMAL, QType.NUMBER_OR_CHOICE
        )
    }

    class Factory(
        private val repository: Repository,
        private val leadRepository: LeadRepository,
        private val smdDao: AppDao?,
        private val editUuid: String? = null,
        private val presetUuid: String? = null,
        private val presetAnswers: Answers = emptyMap(),
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            LeadFormViewModel(RepositoryLookupData(repository, smdDao), leadRepository, editUuid, presetUuid, presetAnswers) as T
    }
}