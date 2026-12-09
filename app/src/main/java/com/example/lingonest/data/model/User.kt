package com.example.lingonest.data.model

import com.google.firebase.Timestamp

data class User(
    val user_id: String = "",
    val nama: String = "",
    val email: String = "",
    val active_language_id: String = "lang_en",
    val total_xp: Long = 0L,
    val streak_days: Int = 1,
    val created_at: Timestamp = Timestamp.now()
)
