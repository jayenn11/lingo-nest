package com.example.lingonest.data.model

data class LearningModule(
    val module_id: String = "",
    val language_id: String = "",
    val judul: String = "",
    val deskripsi: String = "",
    val tingkat: String = "Pemula",
    val urutan: Int = 0,
    val icon_name: String = ""
)
