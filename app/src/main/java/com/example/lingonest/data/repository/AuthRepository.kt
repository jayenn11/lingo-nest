package com.example.lingonest.data.repository

import com.example.lingonest.data.model.User
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    fun isLoggedIn(): Boolean = auth.currentUser != null

    fun getCurrentUserId(): String? = auth.currentUser?.uid

    suspend fun login(email: String, password: String): Result<User> = runCatching {
        val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
        val firebaseUser = result.user
            ?: throw IllegalStateException("Gagal memuat akun setelah login.")

        val userDoc = firestore.collection(COLLECTION_USERS)
            .document(firebaseUser.uid)
            .get()
            .await()

        val existingUser = userDoc.toObject(User::class.java)
        if (existingUser != null) {
            existingUser
        } else {
            val fallbackName = firebaseUser.displayName
                ?.takeIf { it.isNotBlank() }
                ?: firebaseUser.email?.substringBefore("@").orEmpty().ifBlank { "Pelajar" }
            val newProfile = User(
                user_id = firebaseUser.uid,
                nama = fallbackName,
                email = firebaseUser.email ?: email.trim(),
                active_language_id = DEFAULT_LANGUAGE_ID,
                total_xp = 0L,
                streak_days = 1,
                created_at = Timestamp.now()
            )
            firestore.collection(COLLECTION_USERS)
                .document(firebaseUser.uid)
                .set(newProfile)
                .await()
            newProfile
        }
    }.recoverCatching { throwable ->
        throw IllegalStateException(mapAuthError(throwable), throwable)
    }

    suspend fun register(nama: String, email: String, password: String): Result<User> = runCatching {
        val cleanName = nama.trim()
        val cleanEmail = email.trim()

        val result = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
        val firebaseUser = result.user
            ?: throw IllegalStateException("Gagal membuat akun pengguna.")

        val profileUpdates = UserProfileChangeRequest.Builder()
            .setDisplayName(cleanName)
            .build()
        firebaseUser.updateProfile(profileUpdates).await()

        val newUser = User(
            user_id = firebaseUser.uid,
            nama = cleanName,
            email = cleanEmail,
            active_language_id = DEFAULT_LANGUAGE_ID,
            total_xp = 0L,
            streak_days = 1,
            created_at = Timestamp.now()
        )

        firestore.collection(COLLECTION_USERS)
            .document(firebaseUser.uid)
            .set(newUser)
            .await()

        newUser
    }.recoverCatching { throwable ->
        throw IllegalStateException(mapAuthError(throwable), throwable)
    }

    suspend fun getCurrentUserProfile(): Result<User> = runCatching {
        val firebaseUser = auth.currentUser
            ?: throw IllegalStateException("Sesi pengguna belum login.")
        val snapshot = firestore.collection(COLLECTION_USERS)
            .document(firebaseUser.uid)
            .get()
            .await()

        snapshot.toObject(User::class.java) ?: User(
            user_id = firebaseUser.uid,
            nama = firebaseUser.displayName?.takeIf { it.isNotBlank() }
                ?: firebaseUser.email?.substringBefore("@").orEmpty().ifBlank { "Pelajar" },
            email = firebaseUser.email.orEmpty(),
            active_language_id = DEFAULT_LANGUAGE_ID,
            total_xp = 0L,
            streak_days = 1,
            created_at = Timestamp.now()
        )
    }

    suspend fun updateActiveLanguage(languageId: String): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Sesi pengguna belum login.")
        firestore.collection(COLLECTION_USERS)
            .document(uid)
            .update("active_language_id", languageId)
            .await()
        Unit
    }

    suspend fun addUserXp(xpDelta: Long): Result<Unit> = runCatching {
        if (xpDelta <= 0L) return@runCatching
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Sesi pengguna belum login.")
        firestore.collection(COLLECTION_USERS)
            .document(uid)
            .update("total_xp", FieldValue.increment(xpDelta))
            .await()
        Unit
    }

    fun logout() {
        auth.signOut()
    }

    private fun mapAuthError(throwable: Throwable): String = when (throwable) {
        is FirebaseAuthInvalidUserException ->
            "Akun tidak ditemukan. Silakan periksa email atau daftar akun baru."
        is FirebaseAuthInvalidCredentialsException ->
            "Email atau kata sandi tidak sesuai. Silakan periksa kembali."
        is FirebaseAuthUserCollisionException ->
            "Email ini sudah terdaftar. Silakan masuk menggunakan akun Anda."
        is FirebaseAuthWeakPasswordException ->
            "Kata sandi terlalu lemah. Gunakan minimal 6 karakter."
        is FirebaseNetworkException ->
            "Koneksi internet tidak tersedia. Periksa jaringan Anda lalu coba lagi."
        else -> throwable.localizedMessage ?: "Terjadi kesalahan autentikasi. Silakan coba lagi."
    }

    companion object {
        const val COLLECTION_USERS = "users"
        const val DEFAULT_LANGUAGE_ID = "lang_en"
    }
}
