package com.example.lingonest.ui.speaking

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.View
import android.widget.LinearLayout
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.lingonest.R
import com.example.lingonest.databinding.ActivitySpeakingPracticeBinding
import com.example.lingonest.utils.applyBottomSystemBarPadding
import com.example.lingonest.utils.applyTopSystemBarPadding
import com.example.lingonest.utils.setStatusBarIconStyle
import com.example.lingonest.utils.speech.PronunciationResult
import com.example.lingonest.utils.speech.SpeechRecognitionHelper
import com.example.lingonest.utils.speech.SpeechState
import com.example.lingonest.utils.speech.TtsManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch

class SpeakingPracticeActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySpeakingPracticeBinding
    private val viewModel: SpeakingViewModel by viewModels()

    private lateinit var ttsManager: TtsManager
    private lateinit var speechHelper: SpeechRecognitionHelper

    private var moduleTitle: String = "Latihan Berbicara"
    private var intentLocaleCode: String = ""
    private var languageLabel: String = ""

    private val requestMicPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startVoiceCapture()
        } else {
            Snackbar.make(
                binding.root,
                "Izin mikrofon ditolak. Anda tetap dapat berlatih menggunakan Mode Simulasi.",
                Snackbar.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setStatusBarIconStyle(isLightBackground = true)
        binding = ActivitySpeakingPracticeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.layoutTopBar.applyTopSystemBarPadding(extraTopDp = 8)
        binding.layoutBottomControls.applyBottomSystemBarPadding(extraBottomDp = 8)
        binding.layoutCompletion.applyBottomSystemBarPadding()

        ttsManager = TtsManager(this)
        speechHelper = SpeechRecognitionHelper(this)

        val moduleId = intent.getStringExtra(EXTRA_MODULE_ID).orEmpty()
        moduleTitle = intent.getStringExtra(EXTRA_MODULE_TITLE).orEmpty()
            .ifBlank { "Latihan Berbicara" }
        val languageId = intent.getStringExtra(EXTRA_LANGUAGE_ID).orEmpty()
        intentLocaleCode = intent.getStringExtra(EXTRA_LOCALE_CODE).orEmpty()
        languageLabel = intent.getStringExtra(EXTRA_LANGUAGE_LABEL).orEmpty()

        binding.tvModuleTitle.text = moduleTitle

        setupListeners()
        observeUiState()
        observeSpeechState()

        viewModel.loadPrompts(moduleId, languageId)
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener { finish() }
        binding.btnBackFinish.setOnClickListener { finish() }
        binding.btnRestartSession.setOnClickListener {
            speechHelper.cancel()
            resetMicUiToNeutral()
            viewModel.restartSession()
        }

        binding.btnSpeakNormal.setOnClickListener {
            val prompt = viewModel.uiState.value.currentPrompt ?: return@setOnClickListener
            val locale = prompt.locale_code.ifBlank { intentLocaleCode }
            ttsManager.speak(
                text = prompt.target_sentence,
                localeCode = locale,
                audioUrl = prompt.audio_url,
                speechRate = 0.95f
            )
        }

        binding.btnSpeakSlow.setOnClickListener {
            val prompt = viewModel.uiState.value.currentPrompt ?: return@setOnClickListener
            val locale = prompt.locale_code.ifBlank { intentLocaleCode }
            ttsManager.speak(
                text = prompt.target_sentence,
                localeCode = locale,
                audioUrl = "",
                speechRate = 0.7f
            )
        }

        binding.btnMic.setOnClickListener {
            if (speechHelper.state.value is SpeechState.Listening) {
                speechHelper.stopListening()
                return@setOnClickListener
            }

            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED

            if (granted) {
                startVoiceCapture()
            } else {
                requestMicPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }

        binding.btnSimulationMode.setOnClickListener {
            showSimulationInputDialog()
        }

        binding.btnRetry.setOnClickListener {
            speechHelper.cancel()
            resetMicUiToNeutral()
            viewModel.retryCurrentPrompt()
        }

        binding.btnNextPrompt.setOnClickListener {
            ttsManager.stop()
            speechHelper.cancel()
            resetMicUiToNeutral()
            viewModel.nextPromptOrFinish()
        }
    }

    private fun startVoiceCapture() {
        val prompt = viewModel.uiState.value.currentPrompt ?: return
        ttsManager.stop()
        val locale = prompt.locale_code.ifBlank { intentLocaleCode }
        speechHelper.startListening(locale)
    }

    private fun showSimulationInputDialog() {
        val prompt = viewModel.uiState.value.currentPrompt ?: return

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val horizontalPx = (20 * resources.displayMetrics.density).toInt()
            val topPx = (12 * resources.displayMetrics.density).toInt()
            setPadding(horizontalPx, topPx, horizontalPx, 0)
        }

        val textInputLayout = TextInputLayout(this).apply {
            hint = "Ketik ucapan Anda"
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
        }
        val editText = TextInputEditText(textInputLayout.context).apply {
            setText("")
            maxLines = 3
        }
        textInputLayout.addView(editText)
        container.addView(textInputLayout)

        MaterialAlertDialogBuilder(this)
            .setTitle("Mode Simulasi Pengucapan")
            .setMessage("Target: \"${prompt.target_sentence}\"")
            .setView(container)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Evaluasi") { _, _ ->
                val simulatedText = editText.text?.toString().orEmpty()
                viewModel.evaluateSpokenText(simulatedText)
            }
            .show()
    }

    private fun observeSpeechState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                speechHelper.state.collect { speechState ->
                    when (speechState) {
                        is SpeechState.Idle -> {
                            resetMicUiToNeutral()
                        }
                        is SpeechState.Listening -> {
                            binding.btnMic.setCardBackgroundColor(
                                ContextCompat.getColor(this@SpeakingPracticeActivity, R.color.semantic_error)
                            )
                            binding.tvMicStatus.text = "Mendengarkan... Silakan ucapkan"
                            binding.tvMicStatus.setTextColor(
                                ContextCompat.getColor(this@SpeakingPracticeActivity, R.color.semantic_error)
                            )
                        }
                        is SpeechState.Result -> {
                            binding.btnMic.setCardBackgroundColor(
                                ContextCompat.getColor(this@SpeakingPracticeActivity, R.color.deep_navy)
                            )
                            binding.tvMicStatus.text = "Suara diterima! Ketuk mikrofon untuk mengulang"
                            binding.tvMicStatus.setTextColor(
                                ContextCompat.getColor(this@SpeakingPracticeActivity, R.color.semantic_success)
                            )
                            viewModel.evaluateSpokenText(speechState.spokenText)
                        }
                        is SpeechState.Error -> {
                            binding.btnMic.setCardBackgroundColor(
                                ContextCompat.getColor(this@SpeakingPracticeActivity, R.color.deep_navy)
                            )
                            binding.tvMicStatus.text = "Ketuk mikrofon untuk coba lagi atau pakai Mode Simulasi"
                            binding.tvMicStatus.setTextColor(
                                ContextCompat.getColor(this@SpeakingPracticeActivity, R.color.semantic_error)
                            )
                            Snackbar.make(binding.root, speechState.message, Snackbar.LENGTH_LONG).show()
                        }
                    }
                }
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
                        binding.layoutPracticeArea.visibility = View.GONE
                        binding.layoutCompletion.visibility = View.GONE
                        return@collect
                    }

                    val total = state.prompts.size
                    if (total == 0) {
                        binding.layoutPracticeArea.visibility = View.GONE
                        binding.layoutCompletion.visibility = View.GONE
                        return@collect
                    }

                    if (state.isCompleted) {
                        binding.layoutPracticeArea.visibility = View.GONE
                        binding.layoutCompletion.visibility = View.VISIBLE
                        binding.tvPromptCounter.text = "Latihan Selesai ($total kalimat)"
                        binding.progressSpeaking.setProgressCompat(100, true)

                        binding.tvAverageScore.text = "${state.averageScore}%"
                        binding.tvCompletionSummary.text =
                            "Rata-rata akurasi pengucapan dari $total kalimat pada modul $moduleTitle."
                        binding.tvSessionXp.text = "+${state.sessionXpEarned} XP diperoleh sesi ini"
                        return@collect
                    }

                    binding.layoutPracticeArea.visibility = View.VISIBLE
                    binding.layoutCompletion.visibility = View.GONE

                    val prompt = state.currentPrompt ?: return@collect
                    val promptNumber = state.currentIndex + 1
                    binding.tvPromptCounter.text = "Kalimat $promptNumber dari $total"
                    val progressPercent = (promptNumber * 100) / total
                    binding.progressSpeaking.setProgressCompat(progressPercent.coerceIn(0, 100), true)

                    binding.tvLanguageBadge.text = languageLabel.ifBlank {
                        prompt.locale_code.ifBlank { intentLocaleCode }
                    }
                    binding.tvTargetSentence.text = prompt.target_sentence
                    binding.tvPhonetic.text = prompt.phonetic_or_romanization
                    binding.tvTranslation.text = prompt.translation

                    binding.btnNextPrompt.text =
                        if (state.isLastPrompt) "Selesai" else "Kalimat Berikutnya"

                    val evaluation = state.latestEvaluation
                    if (evaluation != null) {
                        renderEvaluationResult(evaluation, state.latestSpokenText)
                    } else {
                        binding.cardResult.visibility = View.GONE
                    }
                }
            }
        }
    }

    private fun renderEvaluationResult(evaluation: PronunciationResult, spokenText: String) {
        binding.cardResult.visibility = View.VISIBLE
        binding.tvScoreBadge.text = "${evaluation.scorePercent}%"
        binding.tvFeedbackMessage.text = evaluation.feedbackMessage
        binding.tvSpokenText.text = if (spokenText.isBlank()) {
            "Terdengar: (kosong)"
        } else {
            "Terdengar: \"$spokenText\""
        }

        val (badgeBgRes, badgeTextRes) = when {
            evaluation.scorePercent >= 85 ->
                R.color.semantic_success_container to R.color.semantic_success
            evaluation.scorePercent >= 60 ->
                R.color.semantic_xp_container to R.color.semantic_xp_gold
            else ->
                R.color.semantic_error_container to R.color.semantic_error
        }
        binding.tvScoreBadge.setBackgroundColor(ContextCompat.getColor(this, badgeBgRes))
        binding.tvScoreBadge.setTextColor(ContextCompat.getColor(this, badgeTextRes))

        val successColor = ContextCompat.getColor(this, R.color.semantic_success)
        val errorColor = ContextCompat.getColor(this, R.color.semantic_error)

        val builder = SpannableStringBuilder()
        evaluation.wordResults.forEachIndexed { index, wordEval ->
            if (index > 0) builder.append(" ")
            val start = builder.length
            builder.append(wordEval.word)
            val end = builder.length

            if (wordEval.isMatched) {
                builder.setSpan(
                    ForegroundColorSpan(successColor),
                    start,
                    end,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                builder.setSpan(
                    StyleSpan(Typeface.BOLD),
                    start,
                    end,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            } else {
                builder.setSpan(
                    ForegroundColorSpan(errorColor),
                    start,
                    end,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        }
        binding.tvWordHighlights.text = builder
    }

    private fun resetMicUiToNeutral() {
        binding.btnMic.setCardBackgroundColor(
            ContextCompat.getColor(this, R.color.deep_navy)
        )
        binding.tvMicStatus.text = "Ketuk mikrofon lalu ucapkan kalimat di atas"
        binding.tvMicStatus.setTextColor(
            ContextCompat.getColor(this, R.color.text_secondary)
        )
    }

    override fun onPause() {
        super.onPause()
        ttsManager.stop()
        speechHelper.cancel()
    }

    override fun onDestroy() {
        ttsManager.shutdown()
        speechHelper.destroy()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_MODULE_ID = "extra_module_id"
        const val EXTRA_MODULE_TITLE = "extra_module_title"
        const val EXTRA_LANGUAGE_ID = "extra_language_id"
        const val EXTRA_LOCALE_CODE = "extra_locale_code"
        const val EXTRA_LANGUAGE_LABEL = "extra_language_label"
    }
}
