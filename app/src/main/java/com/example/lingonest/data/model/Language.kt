package com.example.lingonest.data.model

import com.google.firebase.firestore.PropertyName

data class Language(
    val language_id: String = "",
    val nama: String = "",
    val native_name: String = "",
    val locale_code: String = "",
    val flag_emoji: String = "",
    val level_count: Int = 0,
    @get:PropertyName("is_active")
    @set:PropertyName("is_active")
    var is_active: Boolean = false
)
