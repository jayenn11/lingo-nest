package com.example.lingonest.ui.group

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.lingonest.data.model.Vocabulary
import com.example.lingonest.databinding.ActivityGroupChatBinding
import com.example.lingonest.databinding.BottomSheetShareVocabBinding
import com.example.lingonest.databinding.ItemShareVocabBinding
import com.example.lingonest.utils.applyBottomImeAndNavBarPadding
import com.example.lingonest.utils.applyTopSystemBarPadding
import com.example.lingonest.utils.setStatusBarIconStyle
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class GroupChatActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGroupChatBinding
    private val viewModel: GroupChatViewModel by viewModels()
    private lateinit var messageAdapter: GroupMessageAdapter
    private lateinit var layoutManager: LinearLayoutManager

    private var shareableVocabs: List<Vocabulary> = emptyList()
    private var lastMessageCount: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setStatusBarIconStyle(isLightBackground = true)
        binding = ActivityGroupChatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.layoutTopBar.applyTopSystemBarPadding(extraTopDp = 8)
        binding.layoutInputBar.applyBottomImeAndNavBarPadding(extraBottomDp = 4)

        val groupId = intent.getStringExtra(EXTRA_GROUP_ID).orEmpty()
        val groupName = intent.getStringExtra(EXTRA_GROUP_NAME).orEmpty().ifBlank { "Grup Belajar" }
        val languageId = intent.getStringExtra(EXTRA_LANGUAGE_ID).orEmpty()
        val initialMembers = intent.getIntExtra(EXTRA_MEMBER_COUNT, 0)

        binding.tvGroupName.text = groupName
        binding.tvMemberCount.text = "$initialMembers anggota"

        messageAdapter = GroupMessageAdapter()
        layoutManager = LinearLayoutManager(this).apply {
            stackFromEnd = true
        }

        binding.rvMessages.apply {
            layoutManager = this@GroupChatActivity.layoutManager
            adapter = messageAdapter
        }

        setupListeners()
        observeState()

        viewModel.initializeChat(groupId, languageId, initialMembers)
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener { finish() }

        binding.btnSend.setOnClickListener {
            sendCurrentInput()
        }

        binding.etMessage.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendCurrentInput()
                true
            } else {
                false
            }
        }

        binding.btnShareVocab.setOnClickListener {
            if (shareableVocabs.isEmpty()) {
                Snackbar.make(
                    binding.root,
                    "Daftar kosakata sedang dimuat, tunggu sebentar.",
                    Snackbar.LENGTH_SHORT
                ).show()
            } else {
                showShareVocabSheet()
            }
        }
    }

    private fun sendCurrentInput() {
        val text = binding.etMessage.text?.toString().orEmpty().trim()
        if (text.isEmpty()) return
        viewModel.sendTextMessage(text)
        binding.etMessage.setText("")
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.progressLoading.visibility =
                        if (state.isLoading) View.VISIBLE else View.GONE

                    if (state.errorMessage != null) {
                        Snackbar.make(binding.root, state.errorMessage, Snackbar.LENGTH_LONG).show()
                        viewModel.clearError()
                    }

                    state.currentUser?.let { user ->
                        messageAdapter.currentUserId = user.user_id
                    }

                    binding.tvMemberCount.text = "${state.memberCount} anggota"
                    shareableVocabs = state.shareableVocabularies
                    binding.btnSend.isEnabled = !state.isSending

                    val newCount = state.messages.size
                    messageAdapter.submitList(state.messages) {
                        if (newCount > lastMessageCount && newCount > 0) {
                            binding.rvMessages.scrollToPosition(newCount - 1)
                        }
                        lastMessageCount = newCount
                    }
                }
            }
        }
    }

    private fun showShareVocabSheet() {
        val dialog = BottomSheetDialog(this)
        val sheetBinding = BottomSheetShareVocabBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)

        sheetBinding.rvShareVocab.layoutManager = LinearLayoutManager(this)
        sheetBinding.rvShareVocab.adapter = ShareVocabAdapter(shareableVocabs) { vocab ->
            dialog.dismiss()
            viewModel.sendSharedVocab(vocab)
        }

        dialog.show()
    }

    private class ShareVocabAdapter(
        private val items: List<Vocabulary>,
        private val onSelect: (Vocabulary) -> Unit
    ) : RecyclerView.Adapter<ShareVocabAdapter.VocabViewHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VocabViewHolder {
            val binding = ItemShareVocabBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            return VocabViewHolder(binding)
        }

        override fun onBindViewHolder(holder: VocabViewHolder, position: Int) {
            holder.bind(items[position])
        }

        override fun getItemCount(): Int = items.size

        inner class VocabViewHolder(
            private val binding: ItemShareVocabBinding
        ) : RecyclerView.ViewHolder(binding.root) {

            fun bind(vocab: Vocabulary) {
                binding.tvTargetText.text = vocab.target_text
                binding.tvTranslation.text = vocab.translation
                binding.root.setOnClickListener { onSelect(vocab) }
            }
        }
    }

    companion object {
        const val EXTRA_GROUP_ID = "extra_group_id"
        const val EXTRA_GROUP_NAME = "extra_group_name"
        const val EXTRA_LANGUAGE_ID = "extra_language_id"
        const val EXTRA_MEMBER_COUNT = "extra_member_count"
    }
}
