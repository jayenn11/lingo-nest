package com.example.lingonest.ui.group

import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.lingonest.R
import com.example.lingonest.data.model.GroupMessage
import com.example.lingonest.databinding.ItemChatMessageBinding
import java.text.SimpleDateFormat
import java.util.Locale

class GroupMessageAdapter :
    ListAdapter<GroupMessage, GroupMessageAdapter.MessageViewHolder>(DiffCallback) {

    var currentUserId: String = ""
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MessageViewHolder {
        val binding = ItemChatMessageBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return MessageViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MessageViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class MessageViewHolder(
        private val binding: ItemChatMessageBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(message: GroupMessage) {
            val context = binding.root.context
            val isSelf = message.sender_id == currentUserId && currentUserId.isNotBlank()
            val density = context.resources.displayMetrics.density

            binding.layoutRow.gravity = if (isSelf) Gravity.END else Gravity.START

            if (isSelf) {
                binding.cardBubble.setCardBackgroundColor(
                    ContextCompat.getColor(context, R.color.deep_navy)
                )
                binding.cardBubble.strokeWidth = 0
                binding.tvSenderName.visibility = View.GONE
                binding.tvMessageText.setTextColor(ContextCompat.getColor(context, R.color.white))
                binding.tvTimestamp.setTextColor(ContextCompat.getColor(context, R.color.ice_blue))

                binding.cardSharedVocab.setCardBackgroundColor(
                    ContextCompat.getColor(context, R.color.ice_blue)
                )
                binding.cardSharedVocab.strokeWidth = 0
                binding.tvSharedVocabLabel.setTextColor(
                    ContextCompat.getColor(context, R.color.steel_blue)
                )
                binding.tvSharedVocabText.setTextColor(
                    ContextCompat.getColor(context, R.color.deep_navy)
                )
            } else {
                binding.cardBubble.setCardBackgroundColor(
                    ContextCompat.getColor(context, R.color.surface_white)
                )
                binding.cardBubble.strokeColor = ContextCompat.getColor(context, R.color.ice_blue)
                binding.cardBubble.strokeWidth = (1f * density).toInt()
                binding.tvSenderName.visibility = View.VISIBLE
                binding.tvSenderName.text = message.sender_name.ifBlank { "Anggota" }
                binding.tvMessageText.setTextColor(
                    ContextCompat.getColor(context, R.color.deep_navy)
                )
                binding.tvTimestamp.setTextColor(
                    ContextCompat.getColor(context, R.color.text_secondary)
                )

                binding.cardSharedVocab.setCardBackgroundColor(
                    ContextCompat.getColor(context, R.color.canvas_background)
                )
                binding.cardSharedVocab.strokeColor =
                    ContextCompat.getColor(context, R.color.ice_blue)
                binding.cardSharedVocab.strokeWidth = (1f * density).toInt()
                binding.tvSharedVocabLabel.setTextColor(
                    ContextCompat.getColor(context, R.color.steel_blue)
                )
                binding.tvSharedVocabText.setTextColor(
                    ContextCompat.getColor(context, R.color.deep_navy)
                )
            }

            if (message.text.isNotBlank()) {
                binding.tvMessageText.visibility = View.VISIBLE
                binding.tvMessageText.text = message.text
            } else {
                binding.tvMessageText.visibility = View.GONE
            }

            if (message.shared_vocab.isNotBlank()) {
                binding.cardSharedVocab.visibility = View.VISIBLE
                binding.tvSharedVocabText.text = message.shared_vocab
            } else {
                binding.cardSharedVocab.visibility = View.GONE
            }

            binding.tvTimestamp.text = timeFormat.format(message.timestamp.toDate())
        }
    }

    private companion object {
        val DiffCallback = object : DiffUtil.ItemCallback<GroupMessage>() {
            override fun areItemsTheSame(oldItem: GroupMessage, newItem: GroupMessage): Boolean =
                oldItem.message_id == newItem.message_id

            override fun areContentsTheSame(oldItem: GroupMessage, newItem: GroupMessage): Boolean =
                oldItem == newItem
        }
    }
}
