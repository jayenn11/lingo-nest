package com.example.lingonest.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.lingonest.R
import com.example.lingonest.data.model.Language
import com.example.lingonest.databinding.BottomSheetLanguagePickerBinding
import com.example.lingonest.databinding.BottomSheetLearningModeBinding
import com.example.lingonest.databinding.FragmentHomeBinding
import com.example.lingonest.databinding.ItemLanguageOptionBinding
import com.example.lingonest.ui.flashcard.FlashcardActivity
import com.example.lingonest.ui.quiz.QuizActivity
import com.example.lingonest.ui.speaking.SpeakingPracticeActivity
import com.example.lingonest.utils.applyTopSystemBarPadding
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HomeViewModel by viewModels()
    private lateinit var moduleAdapter: ModuleAdapter

    private var currentLanguages: List<Language> = emptyList()
    private var currentActiveLanguage: Language? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.layoutHeader.applyTopSystemBarPadding(extraTopDp = 16)

        moduleAdapter = ModuleAdapter { moduleItem ->
            showLearningModeSheet(moduleItem)
        }

        binding.rvModules.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = moduleAdapter
        }

        binding.btnLanguagePicker.setOnClickListener {
            if (currentLanguages.isNotEmpty()) {
                showLanguagePickerSheet()
            }
        }

        observeHomeState()
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadHomeData()
    }

    private fun observeHomeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    currentLanguages = state.languages
                    currentActiveLanguage = state.activeLanguage

                    binding.progressLoading.visibility =
                        if (state.isLoading) View.VISIBLE else View.GONE

                    if (state.errorMessage != null) {
                        binding.tvError.text = state.errorMessage
                        binding.tvError.visibility = View.VISIBLE
                    } else {
                        binding.tvError.visibility = View.GONE
                    }

                    state.user?.let { user ->
                        val firstName = user.nama.trim().ifBlank { "Pelajar" }
                        binding.tvGreeting.text = "Halo, $firstName!"
                        binding.tvTotalXp.text = "${user.total_xp} XP"
                    }

                    state.activeLanguage?.let { lang ->
                        binding.tvActiveLanguagePill.text = "${lang.flag_emoji} ${lang.nama}".trim()
                    }

                    val mastered = state.totalMasteredVocab
                    val total = state.totalVocabInLanguage
                    binding.tvOverallMastered.text = "$mastered / $total kata"
                    val overallPercent = if (total > 0) (mastered * 100) / total else 0
                    val overallColor = if (overallPercent >= 100 && total > 0) {
                        R.color.semantic_success
                    } else {
                        R.color.steel_blue
                    }
                    binding.progressOverall.setIndicatorColor(
                        ContextCompat.getColor(requireContext(), overallColor)
                    )
                    binding.progressOverall.setProgressCompat(overallPercent.coerceIn(0, 100), true)

                    moduleAdapter.submitList(state.modules)
                }
            }
        }
    }

    private fun showLanguagePickerSheet() {
        val dialog = BottomSheetDialog(requireContext())
        val sheetBinding = BottomSheetLanguagePickerBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)

        val context = requireContext()
        currentLanguages.forEach { language ->
            val optionBinding = ItemLanguageOptionBinding.inflate(
                layoutInflater,
                sheetBinding.containerLanguages,
                false
            )

            optionBinding.tvFlag.text = language.flag_emoji
            optionBinding.tvLanguageName.text = language.nama
            optionBinding.tvNativeName.text = language.native_name

            val isSelected = language.language_id == currentActiveLanguage?.language_id

            if (language.is_active) {
                if (isSelected) {
                    optionBinding.tvStatusBadge.text = "Aktif"
                    optionBinding.tvStatusBadge.setBackgroundColor(
                        ContextCompat.getColor(context, R.color.semantic_success_container)
                    )
                    optionBinding.tvStatusBadge.setTextColor(
                        ContextCompat.getColor(context, R.color.semantic_success)
                    )
                    optionBinding.root.strokeColor =
                        ContextCompat.getColor(context, R.color.steel_blue)
                } else {
                    optionBinding.tvStatusBadge.text = "Tersedia"
                    optionBinding.tvStatusBadge.setBackgroundColor(
                        ContextCompat.getColor(context, R.color.ice_blue)
                    )
                    optionBinding.tvStatusBadge.setTextColor(
                        ContextCompat.getColor(context, R.color.deep_navy)
                    )
                    optionBinding.root.strokeColor =
                        ContextCompat.getColor(context, R.color.ice_blue)
                }
            } else {
                optionBinding.tvStatusBadge.text = getString(R.string.coming_soon_badge)
                optionBinding.tvStatusBadge.setBackgroundColor(
                    ContextCompat.getColor(context, R.color.semantic_xp_container)
                )
                optionBinding.tvStatusBadge.setTextColor(
                    ContextCompat.getColor(context, R.color.semantic_xp_gold)
                )
                optionBinding.root.alpha = 0.85f
            }

            optionBinding.root.setOnClickListener {
                if (language.is_active) {
                    dialog.dismiss()
                    if (!isSelected) {
                        viewModel.selectLanguage(language)
                    }
                } else {
                    dialog.dismiss()
                    Snackbar.make(
                        binding.root,
                        "Kurikulum ${language.nama} (${language.native_name}) siap ditambahkan pada pembaruan berikutnya!",
                        Snackbar.LENGTH_LONG
                    ).show()
                }
            }

            sheetBinding.containerLanguages.addView(optionBinding.root)
        }

        dialog.show()
    }

    private fun showLearningModeSheet(item: ModuleWithProgress) {
        val dialog = BottomSheetDialog(requireContext())
        val sheetBinding = BottomSheetLearningModeBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)

        sheetBinding.tvSelectedModuleTitle.text = item.module.judul

        sheetBinding.cardFlashcards.setOnClickListener {
            dialog.dismiss()
            val activeLang = currentActiveLanguage
            val intent = Intent(requireContext(), FlashcardActivity::class.java).apply {
                putExtra(FlashcardActivity.EXTRA_MODULE_ID, item.module.module_id)
                putExtra(FlashcardActivity.EXTRA_MODULE_TITLE, item.module.judul)
                putExtra(FlashcardActivity.EXTRA_LANGUAGE_ID, item.module.language_id)
                putExtra(FlashcardActivity.EXTRA_LOCALE_CODE, activeLang?.locale_code.orEmpty())
                putExtra(
                    FlashcardActivity.EXTRA_LANGUAGE_LABEL,
                    activeLang?.let { "${it.flag_emoji} ${it.nama}".trim() }.orEmpty()
                )
            }
            startActivity(intent)
        }

        sheetBinding.cardQuiz.setOnClickListener {
            dialog.dismiss()
            val intent = Intent(requireContext(), QuizActivity::class.java).apply {
                putExtra(QuizActivity.EXTRA_MODULE_ID, item.module.module_id)
                putExtra(QuizActivity.EXTRA_MODULE_TITLE, item.module.judul)
                putExtra(QuizActivity.EXTRA_LANGUAGE_ID, item.module.language_id)
            }
            startActivity(intent)
        }

        sheetBinding.cardSpeaking.setOnClickListener {
            dialog.dismiss()
            val activeLang = currentActiveLanguage
            val intent = Intent(requireContext(), SpeakingPracticeActivity::class.java).apply {
                putExtra(SpeakingPracticeActivity.EXTRA_MODULE_ID, item.module.module_id)
                putExtra(SpeakingPracticeActivity.EXTRA_MODULE_TITLE, item.module.judul)
                putExtra(SpeakingPracticeActivity.EXTRA_LANGUAGE_ID, item.module.language_id)
                putExtra(
                    SpeakingPracticeActivity.EXTRA_LOCALE_CODE,
                    activeLang?.locale_code.orEmpty()
                )
                putExtra(
                    SpeakingPracticeActivity.EXTRA_LANGUAGE_LABEL,
                    activeLang?.let { "${it.flag_emoji} ${it.nama}".trim() }.orEmpty()
                )
            }
            startActivity(intent)
        }

        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
