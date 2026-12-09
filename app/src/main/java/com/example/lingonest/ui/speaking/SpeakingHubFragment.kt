package com.example.lingonest.ui.speaking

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
import com.example.lingonest.data.model.Language
import com.example.lingonest.databinding.FragmentSpeakingHubBinding
import com.example.lingonest.utils.applyTopSystemBarPadding
import kotlinx.coroutines.launch

class SpeakingHubFragment : Fragment() {

    private var _binding: FragmentSpeakingHubBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SpeakingHubViewModel by viewModels()
    private lateinit var adapter: SpeakingModuleAdapter

    private var activeLanguage: Language? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSpeakingHubBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.layoutHeader.applyTopSystemBarPadding(extraTopDp = 16)

        adapter = SpeakingModuleAdapter { item ->
            val lang = activeLanguage
            val intent = Intent(requireContext(), SpeakingPracticeActivity::class.java).apply {
                putExtra(SpeakingPracticeActivity.EXTRA_MODULE_ID, item.module.module_id)
                putExtra(SpeakingPracticeActivity.EXTRA_MODULE_TITLE, item.module.judul)
                putExtra(SpeakingPracticeActivity.EXTRA_LANGUAGE_ID, item.module.language_id)
                putExtra(
                    SpeakingPracticeActivity.EXTRA_LOCALE_CODE,
                    lang?.locale_code.orEmpty()
                )
                putExtra(
                    SpeakingPracticeActivity.EXTRA_LANGUAGE_LABEL,
                    lang?.let { "${it.flag_emoji} ${it.nama}".trim() }.orEmpty()
                )
            }
            startActivity(intent)
        }

        binding.rvSpeakingModules.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@SpeakingHubFragment.adapter
        }

        observeState()
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadSpeakingHub()
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    activeLanguage = state.activeLanguage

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
                            "Bahasa aktif: ${lang.flag_emoji} ${lang.nama}".trim()
                    }

                    binding.tvAverageSpeakingScore.text = "${state.averageSpeakingScore}%"
                    binding.tvTrainedModules.text =
                        "${state.trainedModuleCount} / ${state.modules.size} modul"

                    adapter.submitList(state.modules)
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
