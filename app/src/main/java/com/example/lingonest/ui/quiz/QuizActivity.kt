package com.example.lingonest.ui.quiz

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.lingonest.R
import com.example.lingonest.databinding.ActivityQuizBinding
import com.example.lingonest.utils.applyBottomSystemBarPadding
import com.example.lingonest.utils.applyTopSystemBarPadding
import com.example.lingonest.utils.setStatusBarIconStyle
import com.google.android.material.card.MaterialCardView
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class QuizActivity : AppCompatActivity() {

    private data class OptionRow(
        val card: MaterialCardView,
        val badge: TextView,
        val text: TextView
    )

    private lateinit var binding: ActivityQuizBinding
    private val viewModel: QuizViewModel by viewModels()
    private lateinit var optionRows: List<OptionRow>

    private var moduleTitle: String = "Kuis Interaktif"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setStatusBarIconStyle(isLightBackground = true)
        binding = ActivityQuizBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.layoutTopBar.applyTopSystemBarPadding(extraTopDp = 8)
        binding.layoutBottomBar.applyBottomSystemBarPadding(extraBottomDp = 8)
        binding.layoutCompletion.applyBottomSystemBarPadding()

        val moduleId = intent.getStringExtra(EXTRA_MODULE_ID).orEmpty()
        moduleTitle = intent.getStringExtra(EXTRA_MODULE_TITLE).orEmpty().ifBlank { "Kuis Interaktif" }
        val languageId = intent.getStringExtra(EXTRA_LANGUAGE_ID).orEmpty()

        binding.tvModuleTitle.text = moduleTitle

        optionRows = listOf(
            OptionRow(binding.cardOption0, binding.tvOptionBadge0, binding.tvOptionText0),
            OptionRow(binding.cardOption1, binding.tvOptionBadge1, binding.tvOptionText1),
            OptionRow(binding.cardOption2, binding.tvOptionBadge2, binding.tvOptionText2),
            OptionRow(binding.cardOption3, binding.tvOptionBadge3, binding.tvOptionText3)
        )

        setupListeners()
        observeUiState()

        viewModel.loadQuiz(moduleId, languageId)
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener { finish() }
        binding.btnBackHome.setOnClickListener { finish() }
        binding.btnRestartQuiz.setOnClickListener { viewModel.restartQuiz() }
        binding.btnNext.setOnClickListener { viewModel.nextQuestion() }

        optionRows.forEachIndexed { index, row ->
            row.card.setOnClickListener {
                viewModel.selectOption(index)
            }
        }
    }

    private fun observeUiState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.progressLoading.visibility =
                        if (state.isLoading) View.VISIBLE else View.GONE

                    if (state.errorMessage != null) {
                        Snackbar.make(binding.root, state.errorMessage, Snackbar.LENGTH_LONG).show()
                    }

                    if (state.isLoading) {
                        binding.layoutQuizArea.visibility = View.GONE
                        binding.layoutCompletion.visibility = View.GONE
                        return@collect
                    }

                    val total = state.questions.size
                    if (total == 0) {
                        binding.layoutQuizArea.visibility = View.GONE
                        binding.layoutCompletion.visibility = View.GONE
                        return@collect
                    }

                    if (state.isCompleted) {
                        binding.layoutQuizArea.visibility = View.GONE
                        binding.layoutCompletion.visibility = View.VISIBLE
                        binding.tvQuestionCounter.text = "Kuis Selesai ($total soal)"
                        binding.progressQuiz.setProgressCompat(100, true)

                        binding.tvFinalScore.text = "${state.scorePercent}%"
                        binding.tvCorrectSummary.text =
                            "${state.correctCount} dari $total soal dijawab benar"
                        binding.tvQuizXpEarned.text = "+${state.totalXpEarned} XP diperoleh"
                        return@collect
                    }

                    binding.layoutQuizArea.visibility = View.VISIBLE
                    binding.layoutCompletion.visibility = View.GONE

                    val question = state.currentQuestion ?: return@collect
                    val questionNumber = state.currentIndex + 1
                    binding.tvQuestionCounter.text = "Soal $questionNumber dari $total"
                    val progressPercent = (questionNumber * 100) / total
                    binding.progressQuiz.setProgressCompat(progressPercent.coerceIn(0, 100), true)

                    binding.tvQuestion.text = question.pertanyaan
                    renderOptions(
                        options = question.options,
                        correctIndex = question.correct_index,
                        selectedIndex = state.selectedOptionIndex
                    )

                    val isAnswered = state.selectedOptionIndex != null
                    binding.btnNext.isEnabled = isAnswered
                    binding.btnNext.text = if (state.isLastQuestion) "Lihat Hasil" else "Lanjut"

                    if (isAnswered) {
                        val isCorrect = state.selectedOptionIndex == question.correct_index
                        binding.cardExplanation.visibility = View.VISIBLE
                        binding.tvExplanationStatus.text = if (isCorrect) {
                            "Jawaban Benar! (+${question.xp_reward} XP)"
                        } else {
                            "Kurang Tepat"
                        }
                        binding.tvExplanationStatus.setTextColor(
                            ContextCompat.getColor(
                                this@QuizActivity,
                                if (isCorrect) R.color.semantic_success else R.color.semantic_error
                            )
                        )
                        binding.tvExplanation.text = question.explanation
                    } else {
                        binding.cardExplanation.visibility = View.GONE
                    }
                }
            }
        }
    }

    private fun renderOptions(
        options: List<String>,
        correctIndex: Int,
        selectedIndex: Int?
    ) {
        val density = resources.displayMetrics.density
        val defaultStrokePx = (1f * density).toInt()
        val highlightStrokePx = (1.5f * density).toInt()

        optionRows.forEachIndexed { index, row ->
            val optionText = options.getOrNull(index)
            if (optionText == null) {
                row.card.visibility = View.GONE
                return@forEachIndexed
            }

            row.card.visibility = View.VISIBLE
            row.text.text = optionText
            row.card.isClickable = selectedIndex == null

            if (selectedIndex == null) {
                row.card.alpha = 1f
                row.card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.surface_white))
                row.card.strokeColor = ContextCompat.getColor(this, R.color.ice_blue)
                row.card.strokeWidth = defaultStrokePx
                row.badge.setBackgroundColor(ContextCompat.getColor(this, R.color.ice_blue))
                row.badge.setTextColor(ContextCompat.getColor(this, R.color.deep_navy))
            } else when {
                index == correctIndex -> {
                    row.card.alpha = 1f
                    row.card.setCardBackgroundColor(
                        ContextCompat.getColor(this, R.color.semantic_success_container)
                    )
                    row.card.strokeColor = ContextCompat.getColor(this, R.color.semantic_success)
                    row.card.strokeWidth = highlightStrokePx
                    row.badge.setBackgroundColor(
                        ContextCompat.getColor(this, R.color.semantic_success)
                    )
                    row.badge.setTextColor(ContextCompat.getColor(this, R.color.white))
                }
                index == selectedIndex -> {
                    row.card.alpha = 1f
                    row.card.setCardBackgroundColor(
                        ContextCompat.getColor(this, R.color.semantic_error_container)
                    )
                    row.card.strokeColor = ContextCompat.getColor(this, R.color.semantic_error)
                    row.card.strokeWidth = highlightStrokePx
                    row.badge.setBackgroundColor(
                        ContextCompat.getColor(this, R.color.semantic_error)
                    )
                    row.badge.setTextColor(ContextCompat.getColor(this, R.color.white))
                }
                else -> {
                    row.card.alpha = 0.65f
                    row.card.setCardBackgroundColor(
                        ContextCompat.getColor(this, R.color.surface_white)
                    )
                    row.card.strokeColor = ContextCompat.getColor(this, R.color.ice_blue)
                    row.card.strokeWidth = defaultStrokePx
                    row.badge.setBackgroundColor(ContextCompat.getColor(this, R.color.ice_blue))
                    row.badge.setTextColor(ContextCompat.getColor(this, R.color.deep_navy))
                }
            }
        }
    }

    companion object {
        const val EXTRA_MODULE_ID = "extra_module_id"
        const val EXTRA_MODULE_TITLE = "extra_module_title"
        const val EXTRA_LANGUAGE_ID = "extra_language_id"
    }
}
