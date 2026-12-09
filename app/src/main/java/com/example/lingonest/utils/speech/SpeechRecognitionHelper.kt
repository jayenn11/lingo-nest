package com.example.lingonest.utils.speech

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed class SpeechState {
    data object Idle : SpeechState()
    data object Listening : SpeechState()
    data class Result(val spokenText: String) : SpeechState()
    data class Error(val message: String) : SpeechState()
}

class SpeechRecognitionHelper(context: Context) {

    private val appContext = context.applicationContext
    private var speechRecognizer: SpeechRecognizer? = null
    private var isActivelyListening = false
    private var isIntentionalCancel = false

    private val _state = MutableStateFlow<SpeechState>(SpeechState.Idle)
    val state: StateFlow<SpeechState> = _state.asStateFlow()

    private val recognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            if (!isIntentionalCancel) {
                isActivelyListening = true
                _state.value = SpeechState.Listening
            }
        }

        override fun onBeginningOfSpeech() = Unit

        override fun onRmsChanged(rmsdB: Float) = Unit

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() = Unit

        override fun onError(error: Int) {
            val wasListening = isActivelyListening
            val wasCanceled = isIntentionalCancel
            isActivelyListening = false
            isIntentionalCancel = false

            if (wasCanceled || (error == SpeechRecognizer.ERROR_CLIENT && !wasListening)) {
                _state.value = SpeechState.Idle
                return
            }

            _state.value = SpeechState.Error(mapErrorMessage(error))
        }

        override fun onResults(results: Bundle?) {
            val wasCanceled = isIntentionalCancel
            isActivelyListening = false
            isIntentionalCancel = false

            if (wasCanceled) {
                _state.value = SpeechState.Idle
                return
            }

            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val spoken = matches?.firstOrNull { it.isNotBlank() }?.trim()
            if (!spoken.isNullOrEmpty()) {
                _state.value = SpeechState.Result(spoken)
            } else {
                _state.value = SpeechState.Error(
                    "Suara tidak dapat dikenali. Coba ucapkan lebih jelas atau gunakan Mode Simulasi."
                )
            }
        }

        override fun onPartialResults(partialResults: Bundle?) = Unit

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    fun startListening(localeCode: String) {
        val hasAudioPermission = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasAudioPermission) {
            _state.value = SpeechState.Error(
                "Izin mikrofon belum diberikan. Aktifkan izin mikrofon atau gunakan Mode Simulasi."
            )
            return
        }

        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            _state.value = SpeechState.Error(
                "Layanan pengenalan suara tidak tersedia di perangkat ini. Silakan gunakan Mode Simulasi."
            )
            return
        }

        val recognizer = getOrCreateRecognizer()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            if (localeCode.isNotBlank()) {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeCode)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeCode)
            }
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        isIntentionalCancel = false
        isActivelyListening = true
        _state.value = SpeechState.Listening
        try {
            recognizer.startListening(intent)
        } catch (e: Exception) {
            isActivelyListening = false
            _state.value = SpeechState.Error(
                "Gagal memulai pengenalan suara. Silakan coba lagi atau gunakan Mode Simulasi."
            )
        }
    }

    fun cancel() {
        if (isActivelyListening) {
            isIntentionalCancel = true
            isActivelyListening = false
            try {
                speechRecognizer?.cancel()
            } catch (_: Exception) {
                // Abaikan jika recognizer sudah berhenti.
            }
        } else {
            isIntentionalCancel = false
        }
        _state.value = SpeechState.Idle
    }

    fun stopListening() {
        cancel()
    }

    fun resetState() {
        cancel()
    }

    fun destroy() {
        isIntentionalCancel = true
        isActivelyListening = false
        speechRecognizer?.let { recognizer ->
            try {
                recognizer.cancel()
            } catch (_: Exception) {
                // Abaikan jika recognizer sudah berhenti.
            }
            recognizer.destroy()
        }
        speechRecognizer = null
        _state.value = SpeechState.Idle
    }

    private fun getOrCreateRecognizer(): SpeechRecognizer {
        return speechRecognizer ?: SpeechRecognizer.createSpeechRecognizer(appContext).apply {
            setRecognitionListener(recognitionListener)
            speechRecognizer = this
        }
    }

    private fun mapErrorMessage(errorCode: Int): String = when (errorCode) {
        SpeechRecognizer.ERROR_NO_MATCH ->
            "Suara tidak terdengar atau tidak cocok. Coba ucapkan lebih jelas atau gunakan Mode Simulasi."
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
            "Tidak ada suara terdeteksi. Pastikan mikrofon aktif atau gunakan Mode Simulasi."
        SpeechRecognizer.ERROR_NETWORK,
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            "Koneksi internet bermasalah untuk layanan suara. Periksa jaringan atau gunakan Mode Simulasi."
        SpeechRecognizer.ERROR_AUDIO ->
            "Terjadi gangguan pada mikrofon perangkat. Silakan gunakan Mode Simulasi."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
            "Izin mikrofon tidak mencukupi. Izinkan akses mikrofon atau gunakan Mode Simulasi."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
            "Layanan suara sedang sibuk. Tunggu sebentar lalu coba lagi."
        SpeechRecognizer.ERROR_SERVER,
        SpeechRecognizer.ERROR_SERVER_DISCONNECTED ->
            "Layanan pengenalan suara sedang tidak dapat dijangkau. Coba lagi atau gunakan Mode Simulasi."
        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
            "Paket bahasa suara belum tersedia di perangkat. Gunakan Mode Simulasi untuk berlatih."
        SpeechRecognizer.ERROR_CLIENT ->
            "Perekaman suara dibatalkan. Tekan tombol mikrofon untuk mencoba lagi."
        else ->
            "Terjadi kendala saat mengenali suara (kode $errorCode). Silakan coba lagi atau gunakan Mode Simulasi."
    }
}
