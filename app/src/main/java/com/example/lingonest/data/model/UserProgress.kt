package com.example.lingonest.data.model

import com.google.firebase.Timestamp

data class UserProgress(
    val progress_id: String = "",
    val user_id: String = "",
    val language_id: String = "",
    val module_id: String = "",
    val mastered_vocab_ids: List<String> = emptyList(),
    val best_quiz_score: Int = 0,
    val best_speaking_score: Int = 0,
    val completed_at: Timestamp? = null
)
