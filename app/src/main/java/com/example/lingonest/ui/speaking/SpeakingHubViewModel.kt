package com.example.lingonest.ui.speaking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lingonest.data.model.Language
import com.example.lingonest.data.model.LearningModule
import com.example.lingonest.data.repository.AuthRepository
import com.example.lingonest.data.repository.LearningRepository
import com.example.lingonest.data.seeder.CurriculumSeeder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

data class SpeakingModuleItem(
    val module: LearningModule,
    val promptCount: Int,
    val bestSpeakingScore: Int
)

data class SpeakingHubUiState(
    val isLoading: Boolean = true,
    val activeLanguage: Language? = null,
    val modules: List<SpeakingModuleItem> = emptyList(),
    val averageSpeakingScore: Int = 0,
    val trainedModuleCount: Int = 0,
    val errorMessage: String? = null
)

class SpeakingHubViewModel @JvmOverloads constructor(
    private val authRepository: AuthRepository = AuthRepository(),
    private val learningRepository: LearningRepository = LearningRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(SpeakingHubUiState())
    val uiState: StateFlow<SpeakingHubUiState> = _uiState.asStateFlow()

    fun loadSpeakingHub() {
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
                    errorMessage = error.message ?: "Gagal memuat daftar bahasa."
                )
                return@launch
            }

            val activeLanguage = languages.firstOrNull {
                it.language_id == user.active_language_id && it.is_active
            } ?: languages.firstOrNull { it.is_active } ?: languages.firstOrNull()

            if (activeLanguage == null) {
                _uiState.value = SpeakingHubUiState(
                    isLoading = false,
                    errorMessage = "Belum ada bahasa aktif."
                )
                return@launch
            }

            val modules = learningRepository.getModulesByLanguage(activeLanguage.language_id)
                .getOrElse { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        activeLanguage = activeLanguage,
                        errorMessage = error.message ?: "Gagal memuat modul latihan suara."
                    )
                    return@launch
                }

            val promptCounts = learningRepository
                .getSpeakingPromptsByLanguage(activeLanguage.language_id)
                .getOrDefault(emptyList())
                .groupingBy { it.module_id }
                .eachCount()

            val progressMap = learningRepository
                .getUserProgressForLanguage(user.user_id, activeLanguage.language_id)
                .getOrDefault(emptyMap())

            val items = modules.map { module ->
                val bestScore = progressMap[module.module_id]?.best_speaking_score ?: 0
                val promptCount = promptCounts[module.module_id] ?: 0
                SpeakingModuleItem(
                    module = module,
                    promptCount = promptCount,
                    bestSpeakingScore = bestScore
                )
            }

            val trainedItems = items.filter { it.bestSpeakingScore > 0 }
            val avgScore = if (trainedItems.isEmpty()) {
                0
            } else {
                (trainedItems.sumOf { it.bestSpeakingScore }.toDouble() / trainedItems.size)
                    .roundToInt()
                    .coerceIn(0, 100)
            }

            _uiState.value = SpeakingHubUiState(
                isLoading = false,
                activeLanguage = activeLanguage,
                modules = items,
                averageSpeakingScore = avgScore,
                trainedModuleCount = trainedItems.size,
                errorMessage = null
            )
        }
    }
}
