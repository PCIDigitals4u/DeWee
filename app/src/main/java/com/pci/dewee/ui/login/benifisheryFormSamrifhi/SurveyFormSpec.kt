package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.collections.iterator

/** Everything that differs between Tab 2 and Tab 3. */
class SurveyFormSpec(
    val title: String,
    val sections: List<Section>,
    /** Auto values (e.g. instalments due). Editable: once the user edits one, it is not overwritten. */
    val derive: (Answers) -> Map<String, String> = { emptyMap() },
    val derivedIds: Set<String> = emptySet(),
)

interface FollowUpRepository {
    suspend fun saveDraft(a: Answers)
    suspend fun loadDraft(): Answers?
    suspend fun clearDraft()
    /** Final Submit step 1: insert into Room. Returns the new record's uuid. */
    suspend fun saveFinal(a: Answers): Result<String>
    /** Final Submit step 2: upload (only if an uploader was provided). */
    suspend fun sync(uuid: String): Result<Unit>
}

/** Generic form engine for the follow-up forms (skip logic, validation, local draft, final submit). */
class SurveyFormViewModel(
    val spec: SurveyFormSpec,
    private val repo: FollowUpRepository,
) : ViewModel() {

    val sections: List<Section> = spec.sections
    private val allQuestions = sections.flatMap { it.questions }

    private val _answers = MutableStateFlow<Answers>(normalize(emptyMap()))
    val answers: StateFlow<Answers> = _answers.asStateFlow()

    private val _errors = MutableStateFlow<Map<String, String>>(emptyMap())
    val errors: StateFlow<Map<String, String>> = _errors.asStateFlow()

    private val _submitState = MutableStateFlow<SubmitState>(SubmitState.Idle)
    val submitState: StateFlow<SubmitState> = _submitState.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        viewModelScope.launch {
            repo.loadDraft()?.let { _answers.value = normalize(it) }
            _isLoading.value = false
        }
    }

    fun optionsFor(q: Question, a: Answers): List<String> = q.optionsProvider?.invoke(a) ?: q.options

    fun onAnswer(id: String, value: String?) {
        var base = if (value.isNullOrBlank()) _answers.value - id else _answers.value + (id to value)
        if (id in spec.derivedIds) base = base + ("${id}_manual" to "1")      // user took over this value
        _answers.value = normalize(base)
        _errors.update { it - id.removeSuffix("_other") }
        val snapshot = _answers.value
        viewModelScope.launch { repo.saveDraft(snapshot) }                    // LOCAL only
    }

    fun validateSection(section: Section): Boolean {
        val a = _answers.value
        val errs = section.questions.filter { it.visibleIf(a) }
            .mapNotNull { q -> q.validateValue(a, optionsFor(q, a))?.let { q.id to it } }.toMap()
        _errors.value = errs
        return errs.isEmpty()
    }

    fun firstInvalidSection(): Section? = sections.firstOrNull { !validateSection(it) }

    fun finalSubmit() {
        if (_submitState.value is SubmitState.Submitting) return
        _submitState.value = SubmitState.Submitting
        val payload = _answers.value
        viewModelScope.launch {
            val saved = repo.saveFinal(payload)                              // 1) Room
            if (saved.isFailure) {
                _submitState.value = SubmitState.Failed(saved.exceptionOrNull()?.message ?: "Could not save the record.")
                return@launch
            }
            repo.clearDraft()
            repo.sync(saved.getOrThrow())                                    // 2) server (after Final Submit only)
                .onSuccess { _submitState.value = SubmitState.Success(true, "Data uploaded successfully.") }
                .onFailure {
                    _submitState.value = SubmitState.Success(
                        false,
                        "Saved on this device.\n${it.message ?: "Upload failed."}\nYou can upload it later from the list."
                    )
                }
        }
    }

    fun dismissSubmitError() { _submitState.value = SubmitState.Idle }

    /** Derived values + skip logic + options cleanup, repeated until stable. */
    private fun normalize(start: Answers): Answers {
        var current = start
        while (true) {
            var next = current
            for ((id, v) in spec.derive(next)) {
                if (next["${id}_manual"] != "1" && next[id] != v) next = next + (id to v)
            }
            for (q in allQuestions) {
                if (!q.visibleIf(next)) {
                    next = next - q.id - otherKey(q.id)
                } else if (q.optionsProvider != null) {
                    val opts = q.optionsProvider.invoke(next)
                    if (q.type == QType.MULTI) {
                        val kept = opts.filter { it in next.multi(q.id) }
                        next = if (kept.isEmpty()) next - q.id else next + (q.id to kept.joinToString(
                            MULTI_SEP
                        ))
                    } else {
                        val v = next[q.id]
                        if (v != null && v !in opts) next = next - q.id
                    }
                }
            }
            if (next == current) return next
            current = next
        }
    }

    companion object {
        fun factory(spec: SurveyFormSpec, repo: FollowUpRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = SurveyFormViewModel(spec, repo) as T
        }
    }
}