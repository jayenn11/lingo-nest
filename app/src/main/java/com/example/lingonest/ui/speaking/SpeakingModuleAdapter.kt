package com.example.lingonest.ui.speaking

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.lingonest.R
import com.example.lingonest.databinding.ItemSpeakingModuleCardBinding

class SpeakingModuleAdapter(
    private val onModuleClick: (SpeakingModuleItem) -> Unit
) : ListAdapter<SpeakingModuleItem, SpeakingModuleAdapter.SpeakingModuleViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SpeakingModuleViewHolder {
        val binding = ItemSpeakingModuleCardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return SpeakingModuleViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SpeakingModuleViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class SpeakingModuleViewHolder(
        private val binding: ItemSpeakingModuleCardBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: SpeakingModuleItem) {
            val module = item.module
            val context = binding.root.context

            binding.tvModuleTitle.text = module.judul
            binding.tvPromptCount.text = "${item.promptCount} kalimat latihan"
            binding.tvDifficultyBadge.text = module.tingkat

            val isBeginner = module.tingkat.equals("Pemula", ignoreCase = true)
            val badgeBg = if (isBeginner) R.color.ice_blue else R.color.semantic_xp_container
            val badgeText = if (isBeginner) R.color.deep_navy else R.color.semantic_xp_gold
            binding.tvDifficultyBadge.setBackgroundColor(ContextCompat.getColor(context, badgeBg))
            binding.tvDifficultyBadge.setTextColor(ContextCompat.getColor(context, badgeText))

            val iconRes = when (module.icon_name) {
                "ic_greetings" -> R.drawable.ic_greetings
                "ic_campus" -> R.drawable.ic_campus
                "ic_food" -> R.drawable.ic_food
                "ic_travel" -> R.drawable.ic_travel
                else -> R.drawable.ic_nav_speaking
            }
            binding.ivModuleIcon.setImageResource(iconRes)

            val score = item.bestSpeakingScore.coerceIn(0, 100)
            binding.tvBestScore.text = "$score%"
            val scoreColor = if (score >= 85) R.color.semantic_success else R.color.steel_blue
            binding.tvBestScore.setTextColor(ContextCompat.getColor(context, scoreColor))
            binding.progressSpeaking.setIndicatorColor(ContextCompat.getColor(context, scoreColor))
            binding.progressSpeaking.setProgressCompat(score, true)

            binding.root.setOnClickListener {
                onModuleClick(item)
            }
        }
    }

    private companion object {
        val DiffCallback = object : DiffUtil.ItemCallback<SpeakingModuleItem>() {
            override fun areItemsTheSame(
                oldItem: SpeakingModuleItem,
                newItem: SpeakingModuleItem
            ): Boolean = oldItem.module.module_id == newItem.module.module_id

            override fun areContentsTheSame(
                oldItem: SpeakingModuleItem,
                newItem: SpeakingModuleItem
            ): Boolean = oldItem == newItem
        }
    }
}
