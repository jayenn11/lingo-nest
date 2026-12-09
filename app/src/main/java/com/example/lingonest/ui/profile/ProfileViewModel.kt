package com.example.lingonest.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lingonest.data.model.Language
import com.example.lingonest.data.model.User
import com.example.lingonest.data.model.UserEvaluation
import com.example.lingonest.data.repository.AuthRepository
import com.example.lingonest.data.repository.LearningRepository
import com.example.lingonest.data.repository.SocialRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class ProfileUiState(
    val isLoading: Boolean = true,
    val user: User? = null,
    val activeLanguage: Language? = null,
    val masteredVocabCount: Int = 0,
    val totalVocabInLanguage: Int = 0,
    val averageQuizScore: Int = 0,
    val averageSpeakingScore: Int = 0,
    val latestEvaluation: UserEvaluation? = null,
    val isSubmittingEvaluation: Boolean = false,
    val evaluationFeedbackMessage: String? = null,
    val errorMessage: String? = null
)

class ProfileViewModel @JvmOverloads constructor(
    private val authRepository: AuthRepository = AuthRepository(),
    private val learningRepository: LearningRepository = LearningRepository(),
    private val socialRepository: SocialRepository = SocialRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    fun loadProfile() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            val userResult = authRepository.getCurrentUserProfile()
            val user = userResult.getOrElse { error ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = error.message ?: "Gagal memuat profil."
                )
                return@launch
            }

            val languages = learningRepository.getLanguages().getOrDefault(emptyList())
            val activeLanguage = languages.firstOrNull {
                it.language_id == user.active_language_id && it.is_active
            } ?: languages.firstOrNull { it.is_active } ?: languages.firstOrNull()

            val progressMap = if (activeLanguage != null) {
                learningRepository
                    .getUserProgressForLanguage(user.user_id, activeLanguage.language_id)
                    .getOrDefault(emptyMap())
            } else {
                emptyMap()
            }

            val vocabCounts = if (activeLanguage != null) {
                learningRepository
                    .getVocabCountsByLanguage(activeLanguage.language_id)
                    .getOrDefault(emptyMap())
            } else {
                emptyMap()
            }

            val totalVocab = vocabCounts.values.sum()
            val masteredCount = progressMap.values.sumOf { it.mastered_vocab_ids.size }
                .let { count -> if (totalVocab > 0) count.coerceAtMost(totalVocab) else count }

            val quizScores = progressMap.values.map { it.best_quiz_score }.filter { it > 0 }
            val avgQuiz = if (quizScores.isEmpty()) {
                0
            } else {
                (quizScores.sum().toDouble() / quizScores.size).roundToInt().coerceIn(0, 100)
            }

            val speakingScores = progressMap.values.map { it.best_speaking_score }.filter { it > 0 }
            val avgSpeaking = if (speakingScores.isEmpty()) {
                0
            } else {
                (speakingScores.sum().toDouble() / speakingScores.size).roundToInt().coerceIn(0, 100)
            }

            val latestEvaluation = socialRepository
                .getUserLatestEvaluation(user.user_id)
                .getOrNull()

            _uiState.value = ProfileUiState(
                isLoading = false,
                user = user,
                activeLanguage = activeLanguage,
                masteredVocabCount = masteredCount,
                totalVocabInLanguage = totalVocab,
                averageQuizScore = avgQuiz,
                averageSpeakingScore = avgSpeaking,
                latestEvaluation = latestEvaluation,
                errorMessage = null
            )
        }
    }

    fun submitEvaluation(ratingLearning: Int, ratingEngagement: Int, comment: String) {
        val state = _uiState.value
        val user = state.user ?: return
        if (state.isSubmittingEvaluation) return

        val evaluation = UserEvaluation(
            user_id = user.user_id,
            user_name = user.nama.ifBlank { "Pelajar" },
            language_id = state.activeLanguage?.language_id ?: user.active_language_id,
            rating_learning = ratingLearning.coerceIn(1, 5),
            rating_engagement = ratingEngagement.coerceIn(1, 5),
            comment = comment.trim(),
            total_xp_snapshot = user.total_xp,
            mastered_vocab_count = state.masteredVocabCount
        )

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isSubmittingEvaluation = true,
                errorMessage = null
            )

            socialRepository.submitEvaluation(evaluation)
                .onSuccess { saved ->
                    _uiState.value = _uiState.value.copy(
                        isSubmittingEvaluation = false,
                        latestEvaluation = saved,
                        evaluationFeedbackMessage = "Terima kasih! Evaluasi belajar Anda berhasil disimpan."
                    )
                }
                .onFailure { error ->
                    _uiState.value = _uiState.value.copy(
                        isSubmittingEvaluation = false,
                        errorMessage = error.message ?: "Gagal mengirim evaluasi belajar."
                    )
                }
        }
    }

    fun clearMessages() {
        if (_uiState.value.evaluationFeedbackMessage != null || _uiState.value.errorMessage != null) {
            _uiState.value = _uiState.value.copy(
                evaluationFeedbackMessage = null,
                errorMessage = null
            )
        }
    }

    fun logout() {
        authRepository.logout()
    }
}
