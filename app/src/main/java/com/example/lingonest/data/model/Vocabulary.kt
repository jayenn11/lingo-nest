package com.example.lingonest.data.model

data class Vocabulary(
    val vocab_id: String = "",
    val module_id: String = "",
    val language_id: String = "",
    val target_text: String = "",
    val phonetic_or_romanization: String = "",
    val translation: String = "",
    val example_sentence: String = "",
    val example_translation: String = "",
    val audio_url: String = "",
    val locale_code: String = ""
)
