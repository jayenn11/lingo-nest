package com.example.lingonest.ui.group

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lingonest.data.model.GroupMessage
import com.example.lingonest.data.model.User
import com.example.lingonest.data.model.Vocabulary
import com.example.lingonest.data.repository.AuthRepository
import com.example.lingonest.data.repository.LearningRepository
import com.example.lingonest.data.repository.SocialRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class GroupChatUiState(
    val isLoading: Boolean = true,
    val currentUser: User? = null,
    val memberCount: Int = 0,
    val messages: List<GroupMessage> = emptyList(),
    val shareableVocabularies: List<Vocabulary> = emptyList(),
    val isSending: Boolean = false,
    val errorMessage: String? = null
)

class GroupChatViewModel @JvmOverloads constructor(
    private val authRepository: AuthRepository = AuthRepository(),
    private val learningRepository: LearningRepository = LearningRepository(),
    private val socialRepository: SocialRepository = SocialRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(GroupChatUiState())
    val uiState: StateFlow<GroupChatUiState> = _uiState.asStateFlow()

    private var activeGroupId: String = ""
    private var messagesJob: Job? = null
    private var groupObserverJob: Job? = null

    fun initializeChat(groupId: String, languageId: String, initialMemberCount: Int) {
        if (groupId.isBlank()) {
            _uiState.value = GroupChatUiState(
                isLoading = false,
                errorMessage = "Ruang obrolan grup tidak ditemukan."
            )
            return
        }

        if (activeGroupId == groupId && messagesJob?.isActive == true) return
        activeGroupId = groupId

        _uiState.value = _uiState.value.copy(
            isLoading = true,
            memberCount = initialMemberCount,
            errorMessage = null
        )

        viewModelScope.launch {
            val user = authRepository.getCurrentUserProfile().getOrElse { error ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = error.message ?: "Gagal memuat profil pengguna."
                )
                return@launch
            }

            _uiState.value = _uiState.value.copy(currentUser = user)

            socialRepository.joinGroupIfNeeded(groupId, user.user_id)

            val resolvedLanguageId = languageId.ifBlank { user.active_language_id }
            val vocabs = learningRepository.getVocabulariesByLanguage(resolvedLanguageId)
                .getOrDefault(emptyList())
            _uiState.value = _uiState.value.copy(shareableVocabularies = vocabs)

            observeGroupMetadata(groupId)
            observeMessages(groupId)
        }
    }

    private fun observeGroupMetadata(groupId: String) {
        groupObserverJob?.cancel()
        groupObserverJob = viewModelScope.launch {
            socialRepository.observeStudyGroup(groupId)
                .catch { /* Abaikan error metadata non-fatal */ }
                .collect { group ->
                    if (group != null) {
                        _uiState.value = _uiState.value.copy(memberCount = group.member_ids.size)
                    }
                }
        }
    }

    private fun observeMessages(groupId: String) {
        messagesJob?.cancel()
        messagesJob = viewModelScope.launch {
            socialRepository.observeGroupMessages(groupId)
                .catch { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Gagal memuat pesan obrolan."
                    )
                }
                .collect { messages ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        messages = messages,
                        errorMessage = null
                    )
                }
        }
    }

    fun sendTextMessage(text: String) {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return
        dispatchMessage(text = cleanText, sharedVocab = "")
    }

    fun sendSharedVocab(vocab: Vocabulary) {
        val formattedVocab = "${vocab.target_text} — ${vocab.translation}"
        dispatchMessage(
            text = "Berbagi kosakata baru:",
            sharedVocab = formattedVocab
        )
    }

    private fun dispatchMessage(text: String, sharedVocab: String) {
        val state = _uiState.value
        val user = state.currentUser ?: return
        if (state.isSending || activeGroupId.isBlank()) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSending = true, errorMessage = null)
            socialRepository.sendMessage(
                groupId = activeGroupId,
                senderId = user.user_id,
                senderName = user.nama,
                text = text,
                sharedVocab = sharedVocab
            ).onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    errorMessage = error.message ?: "Gagal mengirim pesan."
                )
            }
            _uiState.value = _uiState.value.copy(isSending = false)
        }
    }

    fun clearError() {
        if (_uiState.value.errorMessage != null) {
            _uiState.value = _uiState.value.copy(errorMessage = null)
        }
    }
}
