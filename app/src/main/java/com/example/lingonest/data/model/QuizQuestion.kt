package com.example.lingonest.data.model

data class QuizQuestion(
    val quiz_id: String = "",
    val module_id: String = "",
    val language_id: String = "",
    val pertanyaan: String = "",
    val options: List<String> = emptyList(),
    val correct_index: Int = 0,
    val explanation: String = "",
    val xp_reward: Int = 15
)
