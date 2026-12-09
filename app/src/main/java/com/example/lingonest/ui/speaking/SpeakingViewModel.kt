package com.example.lingonest.ui.speaking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lingonest.data.model.SpeakingPrompt
import com.example.lingonest.data.repository.AuthRepository
import com.example.lingonest.data.repository.LearningRepository
import com.example.lingonest.utils.speech.PronunciationEvaluator
import com.example.lingonest.utils.speech.PronunciationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class SpeakingPracticeUiState(
    val isLoading: Boolean = true,
    val prompts: List<SpeakingPrompt> = emptyList(),
    val currentIndex: Int = 0,
    val latestSpokenText: String = "",
    val latestEvaluation: PronunciationResult? = null,
    val scoresByPromptId: Map<String, Int> = emptyMap(),
    val isCompleted: Boolean = false,
    val averageScore: Int = 0,
    val sessionXpEarned: Long = 0L,
    val isSavingResult: Boolean = false,
    val errorMessage: String? = null
) {
    val currentPrompt: SpeakingPrompt?
        get() = prompts.getOrNull(currentIndex)

    val isLastPrompt: Boolean
        get() = prompts.isNotEmpty() && currentIndex == prompts.lastIndex
}

class SpeakingViewModel @JvmOverloads constructor(
    private val authRepository: AuthRepository = AuthRepository(),
    private val learningRepository: LearningRepository = LearningRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(SpeakingPracticeUiState())
    val uiState: StateFlow<SpeakingPracticeUiState> = _uiState.asStateFlow()

    private var activeModuleId: String = ""
    private var activeLanguageId: String = ""

    fun loadPrompts(moduleId: String, languageId: String) {
        if (moduleId.isBlank()) {
            _uiState.value = SpeakingPracticeUiState(
                isLoading = false,
                errorMessage = "Modul latihan berbicara tidak ditemukan."
            )
            return
        }

        activeModuleId = moduleId
        activeLanguageId = languageId

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            learningRepository.getSpeakingPromptsByModule(moduleId)
                .onSuccess { prompts ->
                    if (activeLanguageId.isBlank() && prompts.isNotEmpty()) {
                        activeLanguageId = prompts.first().language_id
                    }
                    _uiState.value = SpeakingPracticeUiState(
                        isLoading = false,
                        prompts = prompts,
                        currentIndex = 0,
                        errorMessage = if (prompts.isEmpty()) {
                            "Belum ada kalimat latihan berbicara pada modul ini."
                        } else {
                            null
                        }
                    )
                }
                .onFailure { error ->
                    _uiState.value = SpeakingPracticeUiState(
                        isLoading = false,
                        errorMessage = error.message ?: "Gagal memuat kalimat latihan berbicara."
                    )
                }
        }
    }

    fun evaluateSpokenText(spokenText: String) {
        val state = _uiState.value
        val prompt = state.currentPrompt ?: return

        val evaluation = PronunciationEvaluator.evaluate(
            targetSentence = prompt.target_sentence,
            spokenText = spokenText
        )

        val updatedScores = state.scoresByPromptId.toMutableMap()
        val previousBest = updatedScores[prompt.prompt_id] ?: 0
        updatedScores[prompt.prompt_id] = maxOf(previousBest, evaluation.scorePercent)

        _uiState.value = state.copy(
            latestSpokenText = spokenText.trim(),
            latestEvaluation = evaluation,
            scoresByPromptId = updatedScores,
            errorMessage = null
        )
    }

    fun retryCurrentPrompt() {
        val state = _uiState.value
        _uiState.value = state.copy(
            latestSpokenText = "",
            latestEvaluation = null,
            errorMessage = null
        )
    }

    fun nextPromptOrFinish() {
        val state = _uiState.value
        if (state.prompts.isEmpty()) return

        if (!state.isLastPrompt) {
            _uiState.value = state.copy(
                currentIndex = state.currentIndex + 1,
                latestSpokenText = "",
                latestEvaluation = null,
                errorMessage = null
            )
        } else {
            val totalScoreSum = state.prompts.sumOf { prompt ->
                state.scoresByPromptId[prompt.prompt_id] ?: 0
            }
            val avgScore = (totalScoreSum.toDouble() / state.prompts.size)
                .roundToInt()
                .coerceIn(0, 100)
            val xpEarned = state.scoresByPromptId.size * XP_PER_ATTEMPTED_PROMPT

            val completedState = state.copy(
                isCompleted = true,
                averageScore = avgScore,
                sessionXpEarned = xpEarned,
                isSavingResult = true
            )
            _uiState.value = completedState
            saveSpeakingResult(avgScore, xpEarned, state.prompts.firstOrNull()?.language_id.orEmpty())
        }
    }

    private fun saveSpeakingResult(averageScore: Int, xpEarned: Long, fallbackLanguageId: String) {
        val userId = authRepository.getCurrentUserId()
        if (userId.isNullOrBlank()) {
            _uiState.value = _uiState.value.copy(isSavingResult = false)
            return
        }

        val resolvedLanguageId = activeLanguageId.ifBlank { fallbackLanguageId }

        viewModelScope.launch {
            learningRepository.saveSpeakingResult(
                userId = userId,
                languageId = resolvedLanguageId,
                moduleId = activeModuleId,
                scorePercent = averageScore,
                xpEarned = xpEarned
            ).onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    errorMessage = error.message ?: "Gagal menyimpan hasil latihan berbicara."
                )
            }
            _uiState.value = _uiState.value.copy(isSavingResult = false)
        }
    }

    fun restartSession() {
        val state = _uiState.value
        if (state.prompts.isEmpty()) return
        _uiState.value = state.copy(
            currentIndex = 0,
            latestSpokenText = "",
            latestEvaluation = null,
            scoresByPromptId = emptyMap(),
            isCompleted = false,
            averageScore = 0,
            sessionXpEarned = 0L,
            isSavingResult = false,
            errorMessage = null
        )
    }

    private companion object {
        const val XP_PER_ATTEMPTED_PROMPT = 15L
    }
}
