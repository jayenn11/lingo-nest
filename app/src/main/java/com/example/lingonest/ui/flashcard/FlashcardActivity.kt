package com.example.lingonest.ui.flashcard

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.os.Bundle
import android.view.View
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.lingonest.databinding.ActivityFlashcardBinding
import com.example.lingonest.utils.applyBottomSystemBarPadding
import com.example.lingonest.utils.applyTopSystemBarPadding
import com.example.lingonest.utils.setStatusBarIconStyle
import com.example.lingonest.utils.speech.TtsManager
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class FlashcardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFlashcardBinding
    private val viewModel: FlashcardViewModel by viewModels()
    private lateinit var ttsManager: TtsManager

    private var moduleId: String = ""
    private var moduleTitle: String = ""
    private var languageId: String = ""
    private var intentLocaleCode: String = ""
    private var languageLabel: String = ""

    private var renderedCardIndex: Int = -1
    private var renderedIsFlipped: Boolean = false
    private var isAnimatingFlip: Boolean = false
    private var activeFlipAnimator: Animator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setStatusBarIconStyle(isLightBackground = true)
        binding = ActivityFlashcardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.layoutTopBar.applyTopSystemBarPadding(extraTopDp = 8)
        binding.layoutBottomControls.applyBottomSystemBarPadding(extraBottomDp = 8)
        binding.layoutCompletion.applyBottomSystemBarPadding()

        ttsManager = TtsManager(this)

        moduleId = intent.getStringExtra(EXTRA_MODULE_ID).orEmpty()
        moduleTitle = intent.getStringExtra(EXTRA_MODULE_TITLE).orEmpty().ifBlank { "Flashcards" }
        languageId = intent.getStringExtra(EXTRA_LANGUAGE_ID).orEmpty()
        intentLocaleCode = intent.getStringExtra(EXTRA_LOCALE_CODE).orEmpty()
        languageLabel = intent.getStringExtra(EXTRA_LANGUAGE_LABEL).orEmpty()

        binding.tvModuleTitle.text = moduleTitle
        setup3DCameraDistance()
        setupListeners()
        observeUiState()

        viewModel.loadFlashcards(moduleId, languageId)
    }

    private fun setup3DCameraDistance() {
        val distance = 8000f * resources.displayMetrics.density
        binding.cardFront.cameraDistance = distance
        binding.cardBack.cameraDistance = distance
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener { finish() }
        binding.btnBackHome.setOnClickListener { finish() }
        binding.btnRestartSession.setOnClickListener { viewModel.restartSession() }

        val flipClickListener = View.OnClickListener {
            if (!isAnimatingFlip) {
                viewModel.toggleFlip()
            }
        }
        binding.cardFront.setOnClickListener(flipClickListener)
        binding.cardBack.setOnClickListener(flipClickListener)
        binding.btnFlipCard.setOnClickListener(flipClickListener)

        binding.btnPrevious.setOnClickListener {
            ttsManager.stop()
            viewModel.previousCard()
        }
        binding.btnNext.setOnClickListener {
            ttsManager.stop()
            viewModel.nextCard()
        }
        binding.btnStudyAgain.setOnClickListener {
            ttsManager.stop()
            viewModel.studyAgain()
        }
        binding.btnMastered.setOnClickListener {
            ttsManager.stop()
            viewModel.markCurrentAsMastered()
        }

        binding.btnSpeakNormal.setOnClickListener {
            val vocab = viewModel.uiState.value.currentVocab ?: return@setOnClickListener
            val locale = vocab.locale_code.ifBlank { intentLocaleCode }
            ttsManager.speak(
                text = vocab.target_text,
                localeCode = locale,
                audioUrl = vocab.audio_url,
                speechRate = 0.95f
            )
        }

        binding.btnSpeakSlow.setOnClickListener {
            val vocab = viewModel.uiState.value.currentVocab ?: return@setOnClickListener
            val locale = vocab.locale_code.ifBlank { intentLocaleCode }
            ttsManager.speak(
                text = vocab.target_text,
                localeCode = locale,
                audioUrl = "",
                speechRate = 0.7f
            )
        }

        binding.btnSpeakExample.setOnClickListener {
            val vocab = viewModel.uiState.value.currentVocab ?: return@setOnClickListener
            val locale = vocab.locale_code.ifBlank { intentLocaleCode }
            ttsManager.speak(
                text = vocab.example_sentence,
                localeCode = locale,
                audioUrl = "",
                speechRate = 0.95f
            )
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

                    if (!state.feedbackBanner.isNullOrBlank()) {
                        binding.tvFeedbackBanner.text = state.feedbackBanner
                        binding.tvFeedbackBanner.visibility = View.VISIBLE
                    } else {
                        binding.tvFeedbackBanner.visibility = View.GONE
                    }

                    if (state.isLoading) {
                        binding.layoutStudyArea.visibility = View.GONE
                        binding.layoutCompletion.visibility = View.GONE
                        return@collect
                    }

                    val total = state.vocabularies.size
                    if (state.isCompleted) {
                        binding.layoutStudyArea.visibility = View.GONE
                        binding.layoutCompletion.visibility = View.VISIBLE
                        binding.tvCardCounter.text = "Sesi Selesai ($total kartu)"
                        binding.progressCards.setProgressCompat(100, true)

                        val masteredCount = state.masteredVocabIds.size
                        binding.tvCompletionSummary.text =
                            "Anda telah menguasai $masteredCount dari $total kosakata pada modul $moduleTitle."
                        binding.tvSessionXp.text = "+${state.sessionXpEarned} XP diperoleh sesi ini"
                        return@collect
                    }

                    binding.layoutStudyArea.visibility = View.VISIBLE
                    binding.layoutCompletion.visibility = View.GONE

                    val vocab = state.currentVocab ?: return@collect
                    val cardNumber = state.currentIndex + 1
                    binding.tvCardCounter.text = "Kartu $cardNumber dari $total"
                    val progressPercent = if (total > 0) (cardNumber * 100) / total else 0
                    binding.progressCards.setProgressCompat(progressPercent.coerceIn(0, 100), true)

                    binding.tvLanguageBadge.text = languageLabel.ifBlank {
                        vocab.locale_code.ifBlank { intentLocaleCode }
                    }

                    val isMastered = vocab.vocab_id in state.masteredVocabIds
                    binding.tvMasteredBadge.visibility = if (isMastered) View.VISIBLE else View.GONE

                    binding.tvTargetText.text = vocab.target_text
                    binding.tvPhonetic.text = vocab.phonetic_or_romanization
                    binding.tvTranslation.text = vocab.translation
                    binding.tvExampleSentence.text = vocab.example_sentence
                    binding.tvExampleTranslation.text = vocab.example_translation

                    binding.btnPrevious.isEnabled = state.currentIndex > 0
                    binding.btnMastered.isEnabled = !state.isSavingMastery

                    if (renderedCardIndex != state.currentIndex) {
                        renderedCardIndex = state.currentIndex
                        resetCardToFront()
                    } else if (renderedIsFlipped != state.isFlipped) {
                        animateCardFlip(showBack = state.isFlipped)
                    }
                }
            }
        }
    }

    private fun resetCardToFront() {
        activeFlipAnimator?.cancel()
        activeFlipAnimator = null
        isAnimatingFlip = false
        renderedIsFlipped = false
        binding.cardFront.rotationY = 0f
        binding.cardBack.rotationY = 0f
        binding.cardFront.visibility = View.VISIBLE
        binding.cardBack.visibility = View.GONE
    }

    private fun animateCardFlip(showBack: Boolean) {
        if (isAnimatingFlip) return
        isAnimatingFlip = true
        renderedIsFlipped = showBack

        val outView = if (showBack) binding.cardFront else binding.cardBack
        val inView = if (showBack) binding.cardBack else binding.cardFront

        val flipOut = ObjectAnimator.ofFloat(outView, View.ROTATION_Y, 0f, 90f).apply {
            duration = FLIP_HALF_DURATION_MS
            interpolator = AccelerateInterpolator()
        }

        val flipIn = ObjectAnimator.ofFloat(inView, View.ROTATION_Y, -90f, 0f).apply {
            duration = FLIP_HALF_DURATION_MS
            interpolator = DecelerateInterpolator()
        }

        flipOut.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                if (!isAnimatingFlip) return
                outView.visibility = View.GONE
                outView.rotationY = 0f
                inView.rotationY = -90f
                inView.visibility = View.VISIBLE
                activeFlipAnimator = flipIn
                flipIn.start()
            }
        })

        flipIn.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                isAnimatingFlip = false
                activeFlipAnimator = null
            }
        })

        activeFlipAnimator = flipOut
        flipOut.start()
    }

    override fun onPause() {
        super.onPause()
        ttsManager.stop()
    }

    override fun onDestroy() {
        activeFlipAnimator?.cancel()
        activeFlipAnimator = null
        ttsManager.shutdown()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_MODULE_ID = "extra_module_id"
        const val EXTRA_MODULE_TITLE = "extra_module_title"
        const val EXTRA_LANGUAGE_ID = "extra_language_id"
        const val EXTRA_LOCALE_CODE = "extra_locale_code"
        const val EXTRA_LANGUAGE_LABEL = "extra_language_label"

        private const val FLIP_HALF_DURATION_MS = 160L
    }
}
