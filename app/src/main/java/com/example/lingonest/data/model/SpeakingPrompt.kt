package com.example.lingonest.data.model

data class SpeakingPrompt(
    val prompt_id: String = "",
    val module_id: String = "",
    val language_id: String = "",
    val target_sentence: String = "",
    val phonetic_or_romanization: String = "",
    val translation: String = "",
    val audio_url: String = "",
    val locale_code: String = ""
)
