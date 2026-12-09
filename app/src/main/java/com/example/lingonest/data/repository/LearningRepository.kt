package com.example.lingonest.data.repository

import com.example.lingonest.data.model.Language
import com.example.lingonest.data.model.LearningModule
import com.example.lingonest.data.model.QuizQuestion
import com.example.lingonest.data.model.SpeakingPrompt
import com.example.lingonest.data.model.UserProgress
import com.example.lingonest.data.model.Vocabulary
import com.example.lingonest.data.seeder.CurriculumSeeder
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

class LearningRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    suspend fun getLanguages(): Result<List<Language>> = runCatching {
        val snapshot = firestore.collection(CurriculumSeeder.COLLECTION_LANGUAGES)
            .get()
            .await()

        snapshot.documents
            .mapNotNull { it.toObject(Language::class.java) }
            .sortedWith(compareByDescending<Language> { it.is_active }.thenBy { it.nama })
    }

    suspend fun getModulesByLanguage(languageId: String): Result<List<LearningModule>> = runCatching {
        val snapshot = firestore.collection(CurriculumSeeder.COLLECTION_MODULES)
            .whereEqualTo("language_id", languageId)
            .get()
            .await()

        snapshot.documents
            .mapNotNull { it.toObject(LearningModule::class.java) }
            .sortedBy { it.urutan }
    }

    suspend fun getVocabulariesByModule(moduleId: String): Result<List<Vocabulary>> = runCatching {
        val snapshot = firestore.collection(CurriculumSeeder.COLLECTION_VOCABULARIES)
            .whereEqualTo("module_id", moduleId)
            .get()
            .await()

        snapshot.documents
            .mapNotNull { it.toObject(Vocabulary::class.java) }
            .sortedBy { it.vocab_id }
    }

    suspend fun getVocabulariesByLanguage(languageId: String): Result<List<Vocabulary>> = runCatching {
        val snapshot = firestore.collection(CurriculumSeeder.COLLECTION_VOCABULARIES)
            .whereEqualTo("language_id", languageId)
            .get()
            .await()

        snapshot.documents
            .mapNotNull { it.toObject(Vocabulary::class.java) }
            .sortedBy { it.vocab_id }
    }

    suspend fun getVocabCountsByLanguage(languageId: String): Result<Map<String, Int>> = runCatching {
        val snapshot = firestore.collection(CurriculumSeeder.COLLECTION_VOCABULARIES)
            .whereEqualTo("language_id", languageId)
            .get()
            .await()

        snapshot.documents
            .mapNotNull { it.toObject(Vocabulary::class.java) }
            .groupingBy { it.module_id }
            .eachCount()
    }

    suspend fun getUserProgressForLanguage(
        userId: String,
        languageId: String
    ): Result<Map<String, UserProgress>> = runCatching {
        val snapshot = firestore.collection(COLLECTION_USER_PROGRESS)
            .whereEqualTo("user_id", userId)
            .get()
            .await()

        snapshot.documents
            .mapNotNull { it.toObject(UserProgress::class.java) }
            .filter { it.language_id == languageId }
            .associateBy { it.module_id }
    }

    suspend fun getModuleProgress(userId: String, moduleId: String): Result<UserProgress?> = runCatching {
        val progressId = "${userId}_${moduleId}"
        val snapshot = firestore.collection(COLLECTION_USER_PROGRESS)
            .document(progressId)
            .get()
            .await()
        snapshot.toObject(UserProgress::class.java)
    }

    /**
     * Marks a vocabulary item as mastered for the user and module.
     * Returns true if newly mastered (and XP was added), false if already mastered.
     */
    suspend fun markVocabMastered(
        userId: String,
        languageId: String,
        moduleId: String,
        vocabId: String,
        xpReward: Long = DEFAULT_VOCAB_XP
    ): Result<Boolean> = runCatching {
        val progressId = "${userId}_${moduleId}"
        val progressRef = firestore.collection(COLLECTION_USER_PROGRESS).document(progressId)
        val snapshot = progressRef.get().await()
        val existingProgress = snapshot.toObject(UserProgress::class.java)

        if (existingProgress != null && vocabId in existingProgress.mastered_vocab_ids) {
            return@runCatching false
        }

        val payload = hashMapOf<String, Any>(
            "progress_id" to progressId,
            "user_id" to userId,
            "language_id" to languageId,
            "module_id" to moduleId,
            "mastered_vocab_ids" to FieldValue.arrayUnion(vocabId)
        )
        progressRef.set(payload, SetOptions.merge()).await()

        if (xpReward > 0L) {
            firestore.collection(AuthRepository.COLLECTION_USERS)
                .document(userId)
                .update("total_xp", FieldValue.increment(xpReward))
                .await()
        }

        true
    }

    suspend fun getQuizzesByModule(moduleId: String): Result<List<QuizQuestion>> = runCatching {
        val snapshot = firestore.collection(CurriculumSeeder.COLLECTION_QUIZZES)
            .whereEqualTo("module_id", moduleId)
            .get()
            .await()

        snapshot.documents
            .mapNotNull { it.toObject(QuizQuestion::class.java) }
            .sortedBy { it.quiz_id }
    }

    suspend fun getSpeakingPromptsByModule(moduleId: String): Result<List<SpeakingPrompt>> = runCatching {
        val snapshot = firestore.collection(CurriculumSeeder.COLLECTION_SPEAKING_PROMPTS)
            .whereEqualTo("module_id", moduleId)
            .get()
            .await()

        snapshot.documents
            .mapNotNull { it.toObject(SpeakingPrompt::class.java) }
            .sortedBy { it.prompt_id }
    }

    suspend fun getSpeakingPromptsByLanguage(languageId: String): Result<List<SpeakingPrompt>> = runCatching {
        val snapshot = firestore.collection(CurriculumSeeder.COLLECTION_SPEAKING_PROMPTS)
            .whereEqualTo("language_id", languageId)
            .get()
            .await()

        snapshot.documents
            .mapNotNull { it.toObject(SpeakingPrompt::class.java) }
            .sortedBy { it.prompt_id }
    }

    suspend fun saveQuizResult(
        userId: String,
        languageId: String,
        moduleId: String,
        scorePercent: Int,
        xpEarned: Long
    ): Result<Unit> = saveBestScoreAndXp(
        userId = userId,
        languageId = languageId,
        moduleId = moduleId,
        scoreField = "best_quiz_score",
        scorePercent = scorePercent,
        xpEarned = xpEarned
    ) { it.best_quiz_score }

    suspend fun saveSpeakingResult(
        userId: String,
        languageId: String,
        moduleId: String,
        scorePercent: Int,
        xpEarned: Long
    ): Result<Unit> = saveBestScoreAndXp(
        userId = userId,
        languageId = languageId,
        moduleId = moduleId,
        scoreField = "best_speaking_score",
        scorePercent = scorePercent,
        xpEarned = xpEarned
    ) { it.best_speaking_score }

    private suspend fun saveBestScoreAndXp(
        userId: String,
        languageId: String,
        moduleId: String,
        scoreField: String,
        scorePercent: Int,
        xpEarned: Long,
        currentScoreSelector: (UserProgress) -> Int
    ): Result<Unit> = runCatching {
        val progressId = "${userId}_${moduleId}"
        val progressRef = firestore.collection(COLLECTION_USER_PROGRESS).document(progressId)
        val snapshot = progressRef.get().await()
        val existingProgress = snapshot.toObject(UserProgress::class.java)

        val clampedScore = scorePercent.coerceIn(0, 100)
        val previousBest = existingProgress?.let(currentScoreSelector) ?: 0
        val newBest = maxOf(previousBest, clampedScore)

        val payload = hashMapOf<String, Any>(
            "progress_id" to progressId,
            "user_id" to userId,
            "language_id" to languageId,
            "module_id" to moduleId,
            scoreField to newBest
        )
        progressRef.set(payload, SetOptions.merge()).await()

        if (xpEarned > 0L) {
            firestore.collection(AuthRepository.COLLECTION_USERS)
                .document(userId)
                .update("total_xp", FieldValue.increment(xpEarned))
                .await()
        }
    }

    companion object {
        const val COLLECTION_USER_PROGRESS = "user_progress"
        const val DEFAULT_VOCAB_XP = 5L
    }
}
