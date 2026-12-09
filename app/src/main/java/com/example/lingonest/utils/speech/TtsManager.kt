package com.example.lingonest.utils.speech

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

class TtsManager(context: Context) : TextToSpeech.OnInitListener {

    private data class SpeechRequest(
        val text: String,
        val localeCode: String,
        val speechRate: Float
    )

    private val appContext = context.applicationContext
    private var textToSpeech: TextToSpeech? = TextToSpeech(appContext, this)
    private var mediaPlayer: MediaPlayer? = null
    private var isTtsReady = false
    private var pendingRequest: SpeechRequest? = null

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isTtsReady = true
            pendingRequest?.let { request ->
                pendingRequest = null
                speakWithTts(request.text, request.localeCode, request.speechRate)
            }
        } else {
            isTtsReady = false
            pendingRequest = null
            Log.e(TAG, "Inisialisasi TextToSpeech gagal dengan status: $status")
        }
    }

    fun speak(
        text: String,
        localeCode: String,
        audioUrl: String = "",
        speechRate: Float = 0.95f
    ) {
        if (text.isBlank() && audioUrl.isBlank()) return
        stop()

        if (audioUrl.isNotBlank()) {
            playAudioUrlWithFallback(
                audioUrl = audioUrl,
                fallbackText = text,
                localeCode = localeCode,
                speechRate = speechRate
            )
        } else {
            speakWithTts(text, localeCode, speechRate)
        }
    }

    private fun playAudioUrlWithFallback(
        audioUrl: String,
        fallbackText: String,
        localeCode: String,
        speechRate: Float
    ) {
        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(audioUrl)
                setOnPreparedListener { mp -> mp.start() }
                setOnCompletionListener { releaseMediaPlayer() }
                setOnErrorListener { _, what, extra ->
                    Log.w(TAG, "MediaPlayer error ($what/$extra), beralih ke Android TTS.")
                    releaseMediaPlayer()
                    if (fallbackText.isNotBlank()) {
                        speakWithTts(fallbackText, localeCode, speechRate)
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (e: Exception) {
            Log.w(TAG, "Gagal memutar audioUrl ($audioUrl), beralih ke Android TTS.", e)
            releaseMediaPlayer()
            if (fallbackText.isNotBlank()) {
                speakWithTts(fallbackText, localeCode, speechRate)
            }
        }
    }

    private fun speakWithTts(text: String, localeCode: String, speechRate: Float) {
        if (text.isBlank()) return
        val tts = textToSpeech ?: return
        if (!isTtsReady) {
            pendingRequest = SpeechRequest(text, localeCode, speechRate)
            return
        }

        val locale = if (localeCode.isNotBlank()) {
            Locale.forLanguageTag(localeCode)
        } else {
            Locale.getDefault()
        }
        val langResult = tts.setLanguage(locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA ||
            langResult == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            Log.w(TAG, "Bahasa TTS untuk locale '$localeCode' tidak didukung penuh pada perangkat.")
        }

        tts.setSpeechRate(speechRate.coerceIn(0.5f, 2.0f))
        val utteranceId = "lingonest_${System.currentTimeMillis()}"
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stop() {
        pendingRequest = null
        releaseMediaPlayer()
        textToSpeech?.stop()
    }

    fun shutdown() {
        stop()
        textToSpeech?.shutdown()
        textToSpeech = null
        isTtsReady = false
    }

    private fun releaseMediaPlayer() {
        mediaPlayer?.let { player ->
            try {
                if (player.isPlaying) {
                    player.stop()
                }
            } catch (_: IllegalStateException) {
                // Abaikan jika MediaPlayer belum berada pada state yang valid untuk stop.
            } finally {
                player.release()
            }
        }
        mediaPlayer = null
    }

    private companion object {
        const val TAG = "TtsManager"
    }
}
