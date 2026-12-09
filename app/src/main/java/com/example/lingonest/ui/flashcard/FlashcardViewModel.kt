package com.example.lingonest.ui.flashcard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lingonest.data.model.Vocabulary
import com.example.lingonest.data.repository.AuthRepository
import com.example.lingonest.data.repository.LearningRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FlashcardUiState(
    val isLoading: Boolean = true,
    val vocabularies: List<Vocabulary> = emptyList(),
    val currentIndex: Int = 0,
    val isFlipped: Boolean = false,
    val masteredVocabIds: Set<String> = emptySet(),
    val sessionXpEarned: Long = 0L,
    val isCompleted: Boolean = false,
    val isSavingMastery: Boolean = false,
    val feedbackBanner: String? = null,
    val errorMessage: String? = null
) {
    val currentVocab: Vocabulary?
        get() = vocabularies.getOrNull(currentIndex)
}

class FlashcardViewModel @JvmOverloads constructor(
    private val authRepository: AuthRepository = AuthRepository(),
    private val learningRepository: LearningRepository = LearningRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(FlashcardUiState())
    val uiState: StateFlow<FlashcardUiState> = _uiState.asStateFlow()

    private var activeModuleId: String = ""
    private var activeLanguageId: String = ""

    fun loadFlashcards(moduleId: String, languageId: String) {
        if (moduleId.isBlank()) {
            _uiState.value = FlashcardUiState(
                isLoading = false,
                errorMessage = "Modul tidak ditemukan."
            )
            return
        }

        activeModuleId = moduleId
        activeLanguageId = languageId

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            val vocabResult = learningRepository.getVocabulariesByModule(moduleId)
            val vocabularies = vocabResult.getOrElse { error ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = error.message ?: "Gagal memuat daftar kosakata."
                )
                return@launch
            }

            if (activeLanguageId.isBlank() && vocabularies.isNotEmpty()) {
                activeLanguageId = vocabularies.first().language_id
            }

            val userId = authRepository.getCurrentUserId()
            val existingProgress = if (!userId.isNullOrBlank()) {
                learningRepository.getModuleProgress(userId, moduleId).getOrNull()
            } else {
                null
            }

            _uiState.value = FlashcardUiState(
                isLoading = false,
                vocabularies = vocabularies,
                currentIndex = 0,
                isFlipped = false,
                masteredVocabIds = existingProgress?.mastered_vocab_ids?.toSet() ?: emptySet(),
                sessionXpEarned = 0L,
                isCompleted = vocabularies.isEmpty(),
                errorMessage = if (vocabularies.isEmpty()) "Belum ada kosakata pada modul ini." else null
            )
        }
    }

    fun toggleFlip() {
        val state = _uiState.value
        if (state.isLoading || state.isCompleted || state.vocabularies.isEmpty()) return
        _uiState.value = state.copy(isFlipped = !state.isFlipped, feedbackBanner = null)
    }

    fun previousCard() {
        val state = _uiState.value
        if (state.currentIndex > 0) {
            _uiState.value = state.copy(
                currentIndex = state.currentIndex - 1,
                isFlipped = false,
                feedbackBanner = null
            )
        }
    }

    fun nextCard() {
        val state = _uiState.value
        if (state.vocabularies.isEmpty()) return
        if (state.currentIndex < state.vocabularies.lastIndex) {
            _uiState.value = state.copy(
                currentIndex = state.currentIndex + 1,
                isFlipped = false,
                feedbackBanner = null
            )
        } else {
            _uiState.value = state.copy(isCompleted = true, isFlipped = false)
        }
    }

    fun studyAgain() {
        val state = _uiState.value
        if (state.vocabularies.isEmpty()) return
        if (state.currentIndex < state.vocabularies.lastIndex) {
            _uiState.value = state.copy(
                currentIndex = state.currentIndex + 1,
                isFlipped = false,
                feedbackBanner = "Ditandai untuk dipelajari lagi."
            )
        } else {
            _uiState.value = state.copy(
                isCompleted = true,
                isFlipped = false,
                feedbackBanner = null
            )
        }
    }

    fun markCurrentAsMastered() {
        val state = _uiState.value
        val currentVocab = state.currentVocab ?: return
        if (state.isSavingMastery) return

        val userId = authRepository.getCurrentUserId()
        if (userId.isNullOrBlank()) {
            _uiState.value = state.copy(errorMessage = "Sesi pengguna tidak ditemukan.")
            return
        }

        val resolvedLanguageId = activeLanguageId.ifBlank { currentVocab.language_id }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSavingMastery = true, errorMessage = null)

            learningRepository.markVocabMastered(
                userId = userId,
                languageId = resolvedLanguageId,
                moduleId = activeModuleId,
                vocabId = currentVocab.vocab_id,
                xpReward = LearningRepository.DEFAULT_VOCAB_XP
            ).onSuccess { newlyMastered ->
                val updatedMastered = _uiState.value.masteredVocabIds + currentVocab.vocab_id
                val xpGain = if (newlyMastered) LearningRepository.DEFAULT_VOCAB_XP else 0L
                val bannerText = if (newlyMastered) {
                    "Hebat! Kosakata hafal (+${LearningRepository.DEFAULT_VOCAB_XP} XP)"
                } else {
                    "Kosakata sudah tercatat hafal!"
                }

                val currentState = _uiState.value
                val isLastCard = currentState.currentIndex >= currentState.vocabularies.lastIndex
                _uiState.value = currentState.copy(
                    masteredVocabIds = updatedMastered,
                    sessionXpEarned = currentState.sessionXpEarned + xpGain,
                    isSavingMastery = false,
                    isFlipped = false,
                    currentIndex = if (isLastCard) currentState.currentIndex else currentState.currentIndex + 1,
                    isCompleted = isLastCard,
                    feedbackBanner = bannerText
                )
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    isSavingMastery = false,
                    errorMessage = error.message ?: "Gagal menyimpan progres kosakata."
                )
            }
        }
    }

    fun restartSession() {
        val state = _uiState.value
        if (state.vocabularies.isEmpty()) return
        _uiState.value = state.copy(
            currentIndex = 0,
            isFlipped = false,
            isCompleted = false,
            feedbackBanner = null
        )
    }

    fun clearFeedback() {
        if (_uiState.value.feedbackBanner != null) {
            _uiState.value = _uiState.value.copy(feedbackBanner = null)
        }
    }
}
