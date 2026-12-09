package com.example.lingonest.data.model

data class StudyGroup(
    val group_id: String = "",
    val nama_grup: String = "",
    val deskripsi: String = "",
    val language_id: String = "",
    val member_ids: List<String> = emptyList()
)
