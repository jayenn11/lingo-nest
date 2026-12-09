package com.example.lingonest.ui.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidatorTest {

    @Test
    fun `validateLogin returns error for empty or invalid email`() {
        assertEquals("Email wajib diisi.", AuthValidator.validateLogin("", "123456"))
        assertEquals("Format email tidak valid.", AuthValidator.validateLogin("bukan-email", "123456"))
    }

    @Test
    fun `validateLogin returns error for empty or short password`() {
        assertEquals("Kata sandi wajib diisi.", AuthValidator.validateLogin("user@lingonest.id", ""))
        assertEquals(
            "Kata sandi minimal 6 karakter.",
            AuthValidator.validateLogin("user@lingonest.id", "12345")
        )
    }

    @Test
    fun `validateLogin returns null when valid`() {
        assertNull(AuthValidator.validateLogin(" user@lingonest.id ", "123456"))
    }

    @Test
    fun `validateRegister validates name, email, password, and confirmation`() {
        assertEquals(
            "Nama lengkap wajib diisi.",
            AuthValidator.validateRegister("", "user@lingonest.id", "123456", "123456")
        )
        assertEquals(
            "Nama lengkap minimal 2 karakter.",
            AuthValidator.validateRegister("A", "user@lingonest.id", "123456", "123456")
        )
        assertEquals(
            "Konfirmasi kata sandi tidak cocok.",
            AuthValidator.validateRegister("Budi", "user@lingonest.id", "123456", "654321")
        )
        assertNull(
            AuthValidator.validateRegister("Budi Santoso", "user@lingonest.id", "123456", "123456")
        )
    }
}
