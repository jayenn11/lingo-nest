package com.example.lingonest.ui.group

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.lingonest.R
import com.example.lingonest.data.model.User
import com.example.lingonest.databinding.ItemLeaderboardRowBinding

class LeaderboardAdapter : ListAdapter<User, LeaderboardAdapter.LeaderboardViewHolder>(DiffCallback) {

    var currentUserId: String = ""

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LeaderboardViewHolder {
        val binding = ItemLeaderboardRowBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return LeaderboardViewHolder(binding)
    }

    override fun onBindViewHolder(holder: LeaderboardViewHolder, position: Int) {
        holder.bind(getItem(position), position + 1)
    }

    inner class LeaderboardViewHolder(
        private val binding: ItemLeaderboardRowBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(user: User, rank: Int) {
            val context = binding.root.context
            val isCurrentUser = user.user_id == currentUserId && currentUserId.isNotBlank()

            binding.tvRankBadge.text = "#$rank"
            val (badgeBg, badgeText) = when (rank) {
                1 -> R.color.semantic_xp_container to R.color.semantic_xp_gold
                2 -> R.color.ice_blue to R.color.steel_blue
                3 -> R.color.canvas_background to R.color.text_secondary
                else -> R.color.canvas_background to R.color.text_secondary
            }
            binding.tvRankBadge.setBackgroundColor(ContextCompat.getColor(context, badgeBg))
            binding.tvRankBadge.setTextColor(ContextCompat.getColor(context, badgeText))

            val displayName = user.nama.ifBlank { "Pelajar" }
            binding.tvUserName.text = if (isCurrentUser) "$displayName (Anda)" else displayName
            binding.tvStreakInfo.text = "Runtunan ${user.streak_days} hari"
            binding.tvUserXp.text = "${user.total_xp} XP"

            val density = context.resources.displayMetrics.density
            if (isCurrentUser) {
                binding.cardLeaderboard.setCardBackgroundColor(
                    ContextCompat.getColor(context, R.color.ice_blue)
                )
                binding.cardLeaderboard.strokeColor =
                    ContextCompat.getColor(context, R.color.steel_blue)
                binding.cardLeaderboard.strokeWidth = (1.5f * density).toInt()
            } else {
                binding.cardLeaderboard.setCardBackgroundColor(
                    ContextCompat.getColor(context, R.color.surface_white)
                )
                binding.cardLeaderboard.strokeColor =
                    ContextCompat.getColor(context, R.color.ice_blue)
                binding.cardLeaderboard.strokeWidth = (1f * density).toInt()
            }
        }
    }

    private companion object {
        val DiffCallback = object : DiffUtil.ItemCallback<User>() {
            override fun areItemsTheSame(oldItem: User, newItem: User): Boolean =
                oldItem.user_id == newItem.user_id

            override fun areContentsTheSame(oldItem: User, newItem: User): Boolean =
                oldItem == newItem
        }
    }
}
