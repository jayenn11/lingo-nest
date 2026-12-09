package com.example.lingonest.data.model

import com.google.firebase.Timestamp

data class GroupMessage(
    val message_id: String = "",
    val sender_id: String = "",
    val sender_name: String = "",
    val text: String = "",
    val shared_vocab: String = "",
    val timestamp: Timestamp = Timestamp.now()
)
