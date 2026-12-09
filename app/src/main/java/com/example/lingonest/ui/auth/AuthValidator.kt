package com.example.lingonest.ui.auth

object AuthValidator {

    private val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun validateLogin(email: String, password: String): String? {
        val cleanEmail = email.trim()
        return when {
            cleanEmail.isEmpty() -> "Email wajib diisi."
            !emailRegex.matches(cleanEmail) -> "Format email tidak valid."
            password.isEmpty() -> "Kata sandi wajib diisi."
            password.length < 6 -> "Kata sandi minimal 6 karakter."
            else -> null
        }
    }

    fun validateRegister(
        nama: String,
        email: String,
        password: String,
        confirmPassword: String
    ): String? {
        val cleanName = nama.trim()
        val cleanEmail = email.trim()
        return when {
            cleanName.isEmpty() -> "Nama lengkap wajib diisi."
            cleanName.length < 2 -> "Nama lengkap minimal 2 karakter."
            cleanEmail.isEmpty() -> "Email wajib diisi."
            !emailRegex.matches(cleanEmail) -> "Format email tidak valid."
            password.isEmpty() -> "Kata sandi wajib diisi."
            password.length < 6 -> "Kata sandi minimal 6 karakter."
            confirmPassword.isEmpty() -> "Konfirmasi kata sandi wajib diisi."
            password != confirmPassword -> "Konfirmasi kata sandi tidak cocok."
            else -> null
        }
    }
}
