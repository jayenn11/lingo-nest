package com.example.lingonest.ui.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lingonest.data.model.QuizQuestion
import com.example.lingonest.data.repository.AuthRepository
import com.example.lingonest.data.repository.LearningRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class QuizUiState(
    val isLoading: Boolean = true,
    val questions: List<QuizQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val correctCount: Int = 0,
    val totalXpEarned: Long = 0L,
    val isCompleted: Boolean = false,
    val isSavingResult: Boolean = false,
    val errorMessage: String? = null
) {
    val currentQuestion: QuizQuestion?
        get() = questions.getOrNull(currentIndex)

    val isLastQuestion: Boolean
        get() = questions.isNotEmpty() && currentIndex == questions.lastIndex

    val scorePercent: Int
        get() = if (questions.isEmpty()) {
            0
        } else {
            ((correctCount * 100.0) / questions.size).roundToInt().coerceIn(0, 100)
        }
}

class QuizViewModel @JvmOverloads constructor(
    private val authRepository: AuthRepository = AuthRepository(),
    private val learningRepository: LearningRepository = LearningRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuizUiState())
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    private var activeModuleId: String = ""
    private var activeLanguageId: String = ""

    fun loadQuiz(moduleId: String, languageId: String) {
        if (moduleId.isBlank()) {
            _uiState.value = QuizUiState(
                isLoading = false,
                errorMessage = "Modul kuis tidak ditemukan."
            )
            return
        }

        activeModuleId = moduleId
        activeLanguageId = languageId

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            learningRepository.getQuizzesByModule(moduleId)
                .onSuccess { questions ->
                    if (activeLanguageId.isBlank() && questions.isNotEmpty()) {
                        activeLanguageId = questions.first().language_id
                    }
                    _uiState.value = QuizUiState(
                        isLoading = false,
                        questions = questions,
                        currentIndex = 0,
                        selectedOptionIndex = null,
                        correctCount = 0,
                        totalXpEarned = 0L,
                        isCompleted = false,
                        errorMessage = if (questions.isEmpty()) {
                            "Belum ada soal kuis untuk modul ini."
                        } else {
                            null
                        }
                    )
                }
                .onFailure { error ->
                    _uiState.value = QuizUiState(
                        isLoading = false,
                        errorMessage = error.message ?: "Gagal memuat soal kuis."
                    )
                }
        }
    }

    fun selectOption(optionIndex: Int) {
        val state = _uiState.value
        val question = state.currentQuestion ?: return
        if (state.selectedOptionIndex != null || state.isCompleted) return

        val isCorrect = optionIndex == question.correct_index
        val xpGain = if (isCorrect) question.xp_reward.toLong().coerceAtLeast(0L) else 0L

        _uiState.value = state.copy(
            selectedOptionIndex = optionIndex,
            correctCount = if (isCorrect) state.correctCount + 1 else state.correctCount,
            totalXpEarned = state.totalXpEarned + xpGain
        )
    }

    fun nextQuestion() {
        val state = _uiState.value
        if (state.selectedOptionIndex == null || state.questions.isEmpty()) return

        if (!state.isLastQuestion) {
            _uiState.value = state.copy(
                currentIndex = state.currentIndex + 1,
                selectedOptionIndex = null
            )
        } else {
            val completedState = state.copy(isCompleted = true, isSavingResult = true)
            _uiState.value = completedState
            saveQuizResult(completedState)
        }
    }

    private fun saveQuizResult(state: QuizUiState) {
        val userId = authRepository.getCurrentUserId()
        if (userId.isNullOrBlank()) {
            _uiState.value = _uiState.value.copy(isSavingResult = false)
            return
        }

        val resolvedLanguageId = activeLanguageId.ifBlank {
            state.questions.firstOrNull()?.language_id.orEmpty()
        }

        viewModelScope.launch {
            learningRepository.saveQuizResult(
                userId = userId,
                languageId = resolvedLanguageId,
                moduleId = activeModuleId,
                scorePercent = state.scorePercent,
                xpEarned = state.totalXpEarned
            ).onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    errorMessage = error.message ?: "Gagal menyimpan hasil kuis."
                )
            }
            _uiState.value = _uiState.value.copy(isSavingResult = false)
        }
    }

    fun restartQuiz() {
        val state = _uiState.value
        if (state.questions.isEmpty()) return
        _uiState.value = state.copy(
            currentIndex = 0,
            selectedOptionIndex = null,
            correctCount = 0,
            totalXpEarned = 0L,
            isCompleted = false,
            isSavingResult = false,
            errorMessage = null
        )
    }
}
