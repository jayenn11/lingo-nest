package com.example.lingonest.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lingonest.data.model.Language
import com.example.lingonest.data.model.LearningModule
import com.example.lingonest.data.model.User
import com.example.lingonest.data.model.UserProgress
import com.example.lingonest.data.repository.AuthRepository
import com.example.lingonest.data.repository.LearningRepository
import com.example.lingonest.data.seeder.CurriculumSeeder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ModuleWithProgress(
    val module: LearningModule,
    val totalVocabCount: Int,
    val masteredCount: Int,
    val bestQuizScore: Int,
    val bestSpeakingScore: Int
)

data class HomeUiState(
    val isLoading: Boolean = true,
    val user: User? = null,
    val languages: List<Language> = emptyList(),
    val activeLanguage: Language? = null,
    val modules: List<ModuleWithProgress> = emptyList(),
    val totalMasteredVocab: Int = 0,
    val totalVocabInLanguage: Int = 0,
    val errorMessage: String? = null
)

class HomeViewModel @JvmOverloads constructor(
    private val authRepository: AuthRepository = AuthRepository(),
    private val learningRepository: LearningRepository = LearningRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    fun loadHomeData() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            withContext(Dispatchers.IO) {
                runCatching { CurriculumSeeder.seedIfEmpty() }
            }

            val user = authRepository.getCurrentUserProfile().getOrElse { error ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = error.message ?: "Gagal memuat profil pengguna."
                )
                return@launch
            }

            val languages = learningRepository.getLanguages().getOrElse { error ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    user = user,
                    errorMessage = error.message ?: "Gagal memuat daftar bahasa."
                )
                return@launch
            }

            val activeLanguage = languages.firstOrNull {
                it.language_id == user.active_language_id && it.is_active
            } ?: languages.firstOrNull { it.is_active } ?: languages.firstOrNull()

            if (activeLanguage == null) {
                _uiState.value = HomeUiState(
                    isLoading = false,
                    user = user,
                    languages = languages,
                    activeLanguage = null,
                    modules = emptyList(),
                    errorMessage = "Belum ada bahasa tersedia."
                )
                return@launch
            }

            val modulesResult = learningRepository.getModulesByLanguage(activeLanguage.language_id)
            val modules = modulesResult.getOrElse { error ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    user = user,
                    languages = languages,
                    activeLanguage = activeLanguage,
                    errorMessage = error.message ?: "Gagal memuat modul pembelajaran."
                )
                return@launch
            }

            val vocabCounts = learningRepository
                .getVocabCountsByLanguage(activeLanguage.language_id)
                .getOrDefault(emptyMap())

            val progressMap: Map<String, UserProgress> = learningRepository
                .getUserProgressForLanguage(user.user_id, activeLanguage.language_id)
                .getOrDefault(emptyMap())

            val modulesWithProgress = modules.map { module ->
                val progress = progressMap[module.module_id]
                val totalVocab = vocabCounts[module.module_id] ?: 0
                val mastered = progress?.mastered_vocab_ids?.size ?: 0
                ModuleWithProgress(
                    module = module,
                    totalVocabCount = totalVocab,
                    masteredCount = mastered.coerceAtMost(totalVocab.coerceAtLeast(mastered)),
                    bestQuizScore = progress?.best_quiz_score ?: 0,
                    bestSpeakingScore = progress?.best_speaking_score ?: 0
                )
            }

            val totalMastered = modulesWithProgress.sumOf { it.masteredCount }
            val totalVocab = modulesWithProgress.sumOf { it.totalVocabCount }

            _uiState.value = HomeUiState(
                isLoading = false,
                user = user,
                languages = languages,
                activeLanguage = activeLanguage,
                modules = modulesWithProgress,
                totalMasteredVocab = totalMastered,
                totalVocabInLanguage = totalVocab,
                errorMessage = null
            )
        }
    }

    fun selectLanguage(language: Language) {
        if (!language.is_active) return
        viewModelScope.launch {
            authRepository.updateActiveLanguage(language.language_id)
                .onSuccess { loadHomeData() }
                .onFailure { error ->
                    _uiState.value = _uiState.value.copy(
                        errorMessage = error.message ?: "Gagal mengganti bahasa aktif."
                    )
                }
        }
    }
}
