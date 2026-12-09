package com.example.lingonest.ui.group

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.lingonest.data.model.StudyGroup
import com.example.lingonest.databinding.ItemStudyGroupBinding

class StudyGroupAdapter(
    private val onEnterGroup: (StudyGroup) -> Unit
) : ListAdapter<StudyGroup, StudyGroupAdapter.GroupViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GroupViewHolder {
        val binding = ItemStudyGroupBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return GroupViewHolder(binding)
    }

    override fun onBindViewHolder(holder: GroupViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class GroupViewHolder(
        private val binding: ItemStudyGroupBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(group: StudyGroup) {
            binding.tvGroupName.text = group.nama_grup
            binding.tvGroupDescription.text = group.deskripsi
            val count = group.member_ids.size
            binding.tvMemberCount.text = "$count anggota"

            binding.btnEnterGroup.setOnClickListener {
                onEnterGroup(group)
            }
            binding.root.setOnClickListener {
                onEnterGroup(group)
            }
        }
    }

    private companion object {
        val DiffCallback = object : DiffUtil.ItemCallback<StudyGroup>() {
            override fun areItemsTheSame(oldItem: StudyGroup, newItem: StudyGroup): Boolean =
                oldItem.group_id == newItem.group_id

            override fun areContentsTheSame(oldItem: StudyGroup, newItem: StudyGroup): Boolean =
                oldItem == newItem
        }
    }
}
