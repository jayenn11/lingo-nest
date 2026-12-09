package com.example.lingonest.ui.group

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lingonest.data.model.Language
import com.example.lingonest.data.model.StudyGroup
import com.example.lingonest.data.model.User
import com.example.lingonest.data.repository.AuthRepository
import com.example.lingonest.data.repository.LearningRepository
import com.example.lingonest.data.repository.SocialRepository
import com.example.lingonest.data.seeder.CurriculumSeeder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class GroupUiState(
    val isLoading: Boolean = true,
    val currentUserId: String = "",
    val activeLanguage: Language? = null,
    val studyGroups: List<StudyGroup> = emptyList(),
    val leaderboard: List<User> = emptyList(),
    val errorMessage: String? = null
)

class GroupViewModel @JvmOverloads constructor(
    private val authRepository: AuthRepository = AuthRepository(),
    private val learningRepository: LearningRepository = LearningRepository(),
    private val socialRepository: SocialRepository = SocialRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(GroupUiState())
    val uiState: StateFlow<GroupUiState> = _uiState.asStateFlow()

    fun loadGroupData() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            withContext(Dispatchers.IO) {
                runCatching { CurriculumSeeder.seedIfEmpty() }
            }

            val currentUser = authRepository.getCurrentUserProfile().getOrElse { error ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = error.message ?: "Gagal memuat profil pengguna."
                )
                return@launch
            }

            val languages = learningRepository.getLanguages().getOrDefault(emptyList())
            val activeLanguage = languages.firstOrNull {
                it.language_id == currentUser.active_language_id && it.is_active
            } ?: languages.firstOrNull { it.is_active } ?: languages.firstOrNull()

            val groups = if (activeLanguage != null) {
                socialRepository.getStudyGroups(activeLanguage.language_id)
                    .getOrElse { error ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            currentUserId = currentUser.user_id,
                            activeLanguage = activeLanguage,
                            errorMessage = error.message ?: "Gagal memuat daftar grup belajar."
                        )
                        return@launch
                    }
            } else {
                emptyList()
            }

            val leaderboard = socialRepository.getLeaderboard(SocialRepository.DEFAULT_LEADERBOARD_LIMIT)
                .getOrElse { emptyList() }

            _uiState.value = GroupUiState(
                isLoading = false,
                currentUserId = currentUser.user_id,
                activeLanguage = activeLanguage,
                studyGroups = groups,
                leaderboard = leaderboard,
                errorMessage = null
            )
        }
    }
}
