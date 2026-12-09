package com.example.lingonest.ui.profile

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.widget.ImageViewCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.lingonest.R
import com.example.lingonest.databinding.BottomSheetEvaluationBinding
import com.example.lingonest.databinding.FragmentProfileBinding
import com.example.lingonest.ui.auth.LoginActivity
import com.example.lingonest.utils.applyBottomImeAndNavBarPadding
import com.example.lingonest.utils.applyTopSystemBarPadding
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ProfileViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.layoutHeader.applyTopSystemBarPadding(extraTopDp = 16)

        binding.btnEvaluate.setOnClickListener {
            showEvaluationBottomSheet()
        }

        binding.btnLogout.setOnClickListener {
            showLogoutConfirmation()
        }

        observeProfile()
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadProfile()
    }

    private fun observeProfile() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.progressBar.visibility =
                        if (state.isLoading || state.isSubmittingEvaluation) View.VISIBLE else View.GONE
                    binding.btnEvaluate.isEnabled = !state.isSubmittingEvaluation

                    if (state.errorMessage != null) {
                        binding.tvError.text = state.errorMessage
                        binding.tvError.visibility = View.VISIBLE
                    } else {
                        binding.tvError.visibility = View.GONE
                    }

                    if (state.evaluationFeedbackMessage != null) {
                        Snackbar.make(
                            binding.root,
                            state.evaluationFeedbackMessage,
                            Snackbar.LENGTH_LONG
                        ).show()
                        viewModel.clearMessages()
                    }

                    state.user?.let { user ->
                        binding.tvUserName.text = user.nama.ifBlank { "Pelajar LingoNest" }
                        binding.tvUserEmail.text = user.email
                        binding.tvTotalXp.text = "${user.total_xp} XP"
                        binding.tvStreakDays.text = "${user.streak_days} hari"
                    }

                    binding.tvMasteredCount.text = if (state.totalVocabInLanguage > 0) {
                        "${state.masteredVocabCount} / ${state.totalVocabInLanguage} kata"
                    } else {
                        "${state.masteredVocabCount} kata"
                    }
                    binding.tvAvgQuizScore.text = "${state.averageQuizScore}%"
                    binding.tvAvgSpeakingScore.text = "${state.averageSpeakingScore}%"

                    binding.tvActiveLanguage.text = state.activeLanguage?.let { lang ->
                        "${lang.flag_emoji} ${lang.nama}".trim()
                    } ?: "-"

                    val latestEval = state.latestEvaluation
                    if (latestEval != null) {
                        val commentSuffix = if (latestEval.comment.isNotBlank()) {
                            "\nCatatan: \"${latestEval.comment}\""
                        } else {
                            ""
                        }
                        binding.tvEvaluationSummary.text =
                            "Evaluasi terakhir: Peningkatan ${latestEval.rating_learning}/5 ★ • " +
                                "Keterlibatan ${latestEval.rating_engagement}/5 ★$commentSuffix"
                        binding.btnEvaluate.text = "Perbarui Evaluasi Belajar"
                    } else {
                        binding.tvEvaluationSummary.text =
                            "Bagikan penilaian Anda mengenai peningkatan belajar dan kemudahan aplikasi LingoNest."
                        binding.btnEvaluate.text = "Isi Evaluasi Belajar"
                    }
                }
            }
        }
    }

    private fun showEvaluationBottomSheet() {
        val dialog = BottomSheetDialog(requireContext())
        val sheetBinding = BottomSheetEvaluationBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)
        sheetBinding.root.applyBottomImeAndNavBarPadding()

        dialog.setOnShowListener {
            val bottomSheet = dialog.findViewById<View>(
                com.google.android.material.R.id.design_bottom_sheet
            ) ?: return@setOnShowListener
            bottomSheet.setBackgroundColor(Color.TRANSPARENT)
            BottomSheetBehavior.from(bottomSheet).apply {
                state = BottomSheetBehavior.STATE_EXPANDED
                skipCollapsed = true
            }
        }

        val existing = viewModel.uiState.value.latestEvaluation
        var learningRating = existing?.rating_learning?.coerceIn(1, 5) ?: 5
        var engagementRating = existing?.rating_engagement?.coerceIn(1, 5) ?: 5

        val learningStars = listOf(
            sheetBinding.ivLearnStar1,
            sheetBinding.ivLearnStar2,
            sheetBinding.ivLearnStar3,
            sheetBinding.ivLearnStar4,
            sheetBinding.ivLearnStar5
        )
        val engagementStars = listOf(
            sheetBinding.ivEngageStar1,
            sheetBinding.ivEngageStar2,
            sheetBinding.ivEngageStar3,
            sheetBinding.ivEngageStar4,
            sheetBinding.ivEngageStar5
        )

        fun bindStarRow(
            stars: List<ImageView>,
            scoreLabel: TextView,
            initialScore: Int,
            onScoreChanged: (Int) -> Unit
        ) {
            updateStarRowUi(stars, scoreLabel, initialScore)
            stars.forEachIndexed { index, starView ->
                starView.setOnClickListener {
                    val chosen = index + 1
                    onScoreChanged(chosen)
                    updateStarRowUi(stars, scoreLabel, chosen)
                }
            }
        }

        bindStarRow(
            stars = learningStars,
            scoreLabel = sheetBinding.tvLearningScoreLabel,
            initialScore = learningRating
        ) { learningRating = it }

        bindStarRow(
            stars = engagementStars,
            scoreLabel = sheetBinding.tvEngagementScoreLabel,
            initialScore = engagementRating
        ) { engagementRating = it }

        sheetBinding.btnSubmitEvaluation.setOnClickListener {
            val selectedChips = mutableListOf<String>()
            for (i in 0 until sheetBinding.chipGroupFeedback.childCount) {
                val chip = sheetBinding.chipGroupFeedback.getChildAt(i) as? Chip ?: continue
                if (chip.isChecked) {
                    selectedChips += chip.text.toString()
                }
            }

            val typedComment = sheetBinding.etComment.text?.toString().orEmpty().trim()
            val combinedComment = when {
                selectedChips.isNotEmpty() && typedComment.isNotEmpty() ->
                    "${selectedChips.joinToString(", ")} — $typedComment"
                selectedChips.isNotEmpty() ->
                    selectedChips.joinToString(", ")
                else ->
                    typedComment
            }

            viewModel.submitEvaluation(learningRating, engagementRating, combinedComment)
            dialog.dismiss()
        }

        sheetBinding.btnDismissEvaluation.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun updateStarRowUi(
        stars: List<ImageView>,
        scoreLabel: TextView,
        score: Int
    ) {
        val context = requireContext()
        val activeColor = ContextCompat.getColorStateList(context, R.color.semantic_xp_gold)
        val inactiveColor = ContextCompat.getColorStateList(context, R.color.star_inactive)

        stars.forEachIndexed { index, imageView ->
            val isActive = index < score
            imageView.setImageResource(
                if (isActive) R.drawable.ic_star_xp else R.drawable.ic_star_outline
            )
            ImageViewCompat.setImageTintList(
                imageView,
                if (isActive) activeColor else inactiveColor
            )
        }

        val statusText = when (score) {
            5 -> "Sangat Baik"
            4 -> "Baik"
            3 -> "Cukup"
            2 -> "Kurang"
            else -> "Perlu Perbaikan"
        }
        scoreLabel.text = "$score/5 • $statusText"
    }

    private fun showLogoutConfirmation() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Keluar dari Akun?")
            .setMessage("Progres belajar Anda tersimpan aman. Anda yakin ingin keluar dari LingoNest?")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Keluar") { _, _ ->
                viewModel.logout()
                val intent = Intent(requireContext(), LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                startActivity(intent)
                requireActivity().finish()
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
