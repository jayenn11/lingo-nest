package com.example.lingonest.ui.home

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.lingonest.R
import com.example.lingonest.databinding.ItemModuleCardBinding

class ModuleAdapter(
    private val onModuleClick: (ModuleWithProgress) -> Unit
) : ListAdapter<ModuleWithProgress, ModuleAdapter.ModuleViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ModuleViewHolder {
        val binding = ItemModuleCardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ModuleViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ModuleViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ModuleViewHolder(
        private val binding: ItemModuleCardBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ModuleWithProgress) {
            val module = item.module
            val context = binding.root.context

            binding.tvModuleTitle.text = module.judul
            binding.tvModuleDescription.text = module.deskripsi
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
                else -> R.drawable.ic_nav_learn
            }
            binding.ivModuleIcon.setImageResource(iconRes)

            val total = item.totalVocabCount
            val mastered = item.masteredCount
            binding.tvVocabProgress.text = "$mastered / $total kosakata"

            val percent = if (total > 0) (mastered * 100) / total else 0
            val indicatorColor = if (percent >= 100 && total > 0) {
                R.color.semantic_success
            } else {
                R.color.steel_blue
            }
            binding.progressModule.setIndicatorColor(ContextCompat.getColor(context, indicatorColor))
            binding.tvVocabProgress.setTextColor(ContextCompat.getColor(context, indicatorColor))
            binding.progressModule.setProgressCompat(percent.coerceIn(0, 100), true)

            binding.tvBestQuiz.text = "Skor Kuis: ${item.bestQuizScore}%"
            binding.tvBestSpeaking.text = "Skor Bicara: ${item.bestSpeakingScore}%"

            binding.root.setOnClickListener {
                onModuleClick(item)
            }
        }
    }

    private companion object {
        val DiffCallback = object : DiffUtil.ItemCallback<ModuleWithProgress>() {
            override fun areItemsTheSame(
                oldItem: ModuleWithProgress,
                newItem: ModuleWithProgress
            ): Boolean = oldItem.module.module_id == newItem.module.module_id

            override fun areContentsTheSame(
                oldItem: ModuleWithProgress,
                newItem: ModuleWithProgress
            ): Boolean = oldItem == newItem
        }
    }
}
