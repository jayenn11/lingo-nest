package com.example.lingonest.data.model

import com.google.firebase.Timestamp

data class UserEvaluation(
    val evaluation_id: String = "",
    val user_id: String = "",
    val user_name: String = "",
    val language_id: String = "",
    val rating_learning: Int = 5,
    val rating_engagement: Int = 5,
    val comment: String = "",
    val total_xp_snapshot: Long = 0L,
    val mastered_vocab_count: Int = 0,
    val created_at: Timestamp = Timestamp.now()
)
