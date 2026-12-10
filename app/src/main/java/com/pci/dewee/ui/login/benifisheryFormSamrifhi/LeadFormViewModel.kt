package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pci.dewee.ui.data.repositry.Repository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import kotlin.collections.minus
import kotlin.getOrThrow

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
) : ViewModel() {

    val sections: List<Section> = LeadQuestions.build(lookup)   // A: Qn 2–54, B: 55–85, C: 86–106
    private val allQuestions = sections.flatMap { it.questions }

    private val _answers = MutableStateFlow<Answers>(mapOf("1" to UUID.randomUUID().toString()))
    val answers: StateFlow<Answers> = _answers.asStateFlow()

    private val _errors = MutableStateFlow<Map<String, String>>(emptyMap())
    val errors: StateFlow<Map<String, String>> = _errors.asStateFlow()

    private val _submitState = MutableStateFlow<SubmitState>(SubmitState.Idle)
    val submitState: StateFlow<SubmitState> = _submitState.asStateFlow()

    /** true until districts/types etc. (and draft's block/GP lists) are loaded from Room. */
    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _locationState = MutableStateFlow<LocationState>(LocationState.Idle)
    val locationState: StateFlow<LocationState> = _locationState.asStateFlow()

    /** Bumps whenever lookup caches change (blocks/GPs loaded) so the UI re-reads dropdown options. */
    private val _lookupTick = MutableStateFlow(0)
    val lookupTick: StateFlow<Int> = _lookupTick.asStateFlow()

    val participantId: String get() = _answers.value["1"].orEmpty()

    init {
        viewModelScope.launch {
            lookup.preload()
            val draft = repo.loadDraft()
            // restore block / GP lists first, otherwise normalize() would drop the saved block & GP
            draft?.get("3")?.let { d ->
                lookup.loadBlocks(d)
                draft["5"]?.let { b -> lookup.loadGps(d, b) }
            }
            val start = (draft ?: _answers.value) + ("2" to lookup.defaultStateName())   // Qn 2 auto
            _answers.value = normalize(start)
            val lat = start[LAT_KEY]?.toDoubleOrNull(); val lng = start[LNG_KEY]?.toDoubleOrNull()
            if (lat != null && lng != null) _locationState.value = LocationState.Success(lat, lng)
            _lookupTick.update { it + 1 }
            _isLoading.value = false
        }
    }

    fun optionsFor(q: Question, a: Answers): List<String> = q.optionsProvider?.invoke(a) ?: q.options

    fun onAnswer(id: String, value: String?) {
        val old = _answers.value[id]
        val base = if (value.isNullOrBlank()) _answers.value - id else _answers.value + (id to value)
        _answers.value = normalize(base)
        _errors.update { it - id.removeSuffix("_other") }
        saveDraftLocally()

        // Dependent loading, same as selectDistrict() / onBlockSelected()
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

    /** GPS result: stores lat/long and fills Qn 8 (address) and Qn 9 (pincode). */
    fun onLocationResult(r: LocationResult) {
        val address = r.address ?: String.format(Locale.US, "%.6f, %.6f", r.lat, r.lng)
        var a = _answers.value + (LAT_KEY to r.lat.toString()) + (LNG_KEY to r.lng.toString()) + ("8" to address)
        a = if (r.pincode != null) a + ("9" to r.pincode) + (gpsKey("9") to "1") else a - gpsKey("9")
        _answers.value = normalize(a)
        _errors.update { it - "8" - "9" }
        _locationState.value = LocationState.Success(r.lat, r.lng)
        saveDraftLocally()
    }

    /** LOCAL save only – no network. */
    private fun saveDraftLocally() {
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

    /** Called only from Section C "Final Submit" – the ONLY place data is synced. */
    fun finalSubmit() {
        if (_submitState.value is SubmitState.Submitting) return
        _submitState.value = SubmitState.Submitting
        val payload = _answers.value
        val ids = lookup.idsFor(payload)
        viewModelScope.launch {
            // 1) save in Room (offline-safe)
            val saved = repo.saveFinal(payload, ids)
            if (saved.isFailure) {
                _submitState.value = SubmitState.Failed(saved.exceptionOrNull()?.message ?: "Could not save the record.")
                return@launch                                    // draft is kept, user can retry
            }
            repo.clearDraft()

            // 2) sync to server (only now, after Final Submit)
            repo.sync(saved.getOrThrow())
                .onSuccess {
                    _submitState.value = SubmitState.Success(true, "Data and image uploaded successfully.")
                }
                .onFailure {
                    _submitState.value = SubmitState.Success(
                        false,
                        "Saved on this device.\n${it.message ?: "Upload failed."}\nYou can upload it later from the list."
                    )
                }
        }
    }

    fun dismissSubmitError() { _submitState.value = SubmitState.Idle }

    private fun normalize(start: Answers): Answers {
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
                    val v = next[q.id]
                    if (v != null && v !in q.optionsProvider.invoke(next)) next = next - q.id
                }
            }
            if (next == current) return next
            current = next
        }
    }

    class Factory(
        private val repository: Repository,
        private val leadRepository: LeadRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            LeadFormViewModel(RepositoryLookupData(repository), leadRepository) as T
    }
}