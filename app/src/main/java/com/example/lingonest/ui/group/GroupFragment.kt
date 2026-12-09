package com.example.lingonest.ui.group

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.lingonest.databinding.FragmentGroupBinding
import com.example.lingonest.utils.applyTopSystemBarPadding
import com.google.android.material.tabs.TabLayout
import kotlinx.coroutines.launch

class GroupFragment : Fragment() {

    private var _binding: FragmentGroupBinding? = null
    private val binding get() = _binding!!

    private val viewModel: GroupViewModel by viewModels()
    private lateinit var groupAdapter: StudyGroupAdapter
    private lateinit var leaderboardAdapter: LeaderboardAdapter

    private var selectedTabIndex: Int = 0
    private var latestState: GroupUiState = GroupUiState()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGroupBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.layoutHeader.applyTopSystemBarPadding(extraTopDp = 16)

        groupAdapter = StudyGroupAdapter { group ->
            val intent = Intent(requireContext(), GroupChatActivity::class.java).apply {
                putExtra(GroupChatActivity.EXTRA_GROUP_ID, group.group_id)
                putExtra(GroupChatActivity.EXTRA_GROUP_NAME, group.nama_grup)
                putExtra(GroupChatActivity.EXTRA_LANGUAGE_ID, group.language_id)
                putExtra(GroupChatActivity.EXTRA_MEMBER_COUNT, group.member_ids.size)
            }
            startActivity(intent)
        }

        leaderboardAdapter = LeaderboardAdapter()

        binding.rvStudyGroups.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = groupAdapter
        }

        binding.rvLeaderboard.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = leaderboardAdapter
        }

        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                selectedTabIndex = tab.position
                updateVisibleTabContent()
            }

            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })

        observeState()
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadGroupData()
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    latestState = state

                    binding.progressLoading.visibility =
                        if (state.isLoading) View.VISIBLE else View.GONE

                    if (state.errorMessage != null) {
                        binding.tvError.text = state.errorMessage
                        binding.tvError.visibility = View.VISIBLE
                    } else {
                        binding.tvError.visibility = View.GONE
                    }

                    state.activeLanguage?.let { lang ->
                        binding.tvSubtitle.text =
                            "Komunitas belajar: ${lang.flag_emoji} ${lang.nama}".trim()
                    }

                    leaderboardAdapter.currentUserId = state.currentUserId
                    groupAdapter.submitList(state.studyGroups)
                    leaderboardAdapter.submitList(state.leaderboard)

                    updateVisibleTabContent()
                }
            }
        }
    }

    private fun updateVisibleTabContent() {
        if (latestState.isLoading) {
            binding.rvStudyGroups.visibility = View.GONE
            binding.rvLeaderboard.visibility = View.GONE
            binding.tvEmptyState.visibility = View.GONE
            return
        }

        if (selectedTabIndex == 0) {
            binding.rvLeaderboard.visibility = View.GONE
            val isEmpty = latestState.studyGroups.isEmpty()
            binding.rvStudyGroups.visibility = if (isEmpty) View.GONE else View.VISIBLE
            binding.tvEmptyState.visibility = if (isEmpty) View.VISIBLE else View.GONE
            if (isEmpty) {
                binding.tvEmptyState.text = "Belum ada ruang belajar untuk bahasa ini."
            }
        } else {
            binding.rvStudyGroups.visibility = View.GONE
            val isEmpty = latestState.leaderboard.isEmpty()
            binding.rvLeaderboard.visibility = if (isEmpty) View.GONE else View.VISIBLE
            binding.tvEmptyState.visibility = if (isEmpty) View.VISIBLE else View.GONE
            if (isEmpty) {
                binding.tvEmptyState.text = "Belum ada data peringkat pelajar."
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
