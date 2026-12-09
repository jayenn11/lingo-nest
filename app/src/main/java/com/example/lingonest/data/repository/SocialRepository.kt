package com.example.lingonest.data.repository

import com.example.lingonest.data.model.GroupMessage
import com.example.lingonest.data.model.StudyGroup
import com.example.lingonest.data.model.User
import com.example.lingonest.data.model.UserEvaluation
import com.example.lingonest.data.seeder.CurriculumSeeder
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class SocialRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    suspend fun getStudyGroups(languageId: String): Result<List<StudyGroup>> = runCatching {
        val snapshot = firestore.collection(CurriculumSeeder.COLLECTION_STUDY_GROUPS)
            .whereEqualTo("language_id", languageId)
            .get()
            .await()

        snapshot.documents
            .mapNotNull { it.toObject(StudyGroup::class.java) }
            .sortedBy { it.nama_grup }
    }

    suspend fun joinGroupIfNeeded(groupId: String, userId: String): Result<Unit> = runCatching {
        if (groupId.isBlank() || userId.isBlank()) return@runCatching
        firestore.collection(CurriculumSeeder.COLLECTION_STUDY_GROUPS)
            .document(groupId)
            .update("member_ids", FieldValue.arrayUnion(userId))
            .await()
        Unit
    }

    fun observeStudyGroup(groupId: String): Flow<StudyGroup?> = callbackFlow {
        if (groupId.isBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }

        val registration = firestore.collection(CurriculumSeeder.COLLECTION_STUDY_GROUPS)
            .document(groupId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.toObject(StudyGroup::class.java))
            }

        awaitClose { registration.remove() }
    }

    fun observeGroupMessages(groupId: String): Flow<List<GroupMessage>> = callbackFlow {
        if (groupId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val registration = firestore.collection(CurriculumSeeder.COLLECTION_STUDY_GROUPS)
            .document(groupId)
            .collection(CurriculumSeeder.SUBCOLLECTION_MESSAGES)
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val messages = snapshot?.documents
                    ?.mapNotNull { it.toObject(GroupMessage::class.java) }
                    .orEmpty()
                trySend(messages)
            }

        awaitClose { registration.remove() }
    }

    suspend fun sendMessage(
        groupId: String,
        senderId: String,
        senderName: String,
        text: String,
        sharedVocab: String = ""
    ): Result<Unit> = runCatching {
        val cleanText = text.trim()
        val cleanVocab = sharedVocab.trim()
        if (groupId.isBlank() || senderId.isBlank() || (cleanText.isEmpty() && cleanVocab.isEmpty())) {
            return@runCatching
        }

        val messagesRef = firestore.collection(CurriculumSeeder.COLLECTION_STUDY_GROUPS)
            .document(groupId)
            .collection(CurriculumSeeder.SUBCOLLECTION_MESSAGES)
        val docRef = messagesRef.document()

        val message = GroupMessage(
            message_id = docRef.id,
            sender_id = senderId,
            sender_name = senderName.ifBlank { "Pelajar" },
            text = cleanText,
            shared_vocab = cleanVocab,
            timestamp = Timestamp.now()
        )
        docRef.set(message).await()

        firestore.collection(AuthRepository.COLLECTION_USERS)
            .document(senderId)
            .update("total_xp", FieldValue.increment(CHAT_PARTICIPATION_XP))
            .await()
        Unit
    }

    suspend fun getLeaderboard(limit: Long = DEFAULT_LEADERBOARD_LIMIT): Result<List<User>> =
        runCatching {
            val snapshot = firestore.collection(AuthRepository.COLLECTION_USERS)
                .orderBy("total_xp", Query.Direction.DESCENDING)
                .limit(limit)
                .get()
                .await()

            snapshot.documents
                .mapNotNull { it.toObject(User::class.java) }
        }

    suspend fun submitEvaluation(evaluation: UserEvaluation): Result<UserEvaluation> = runCatching {
        val collectionRef = firestore.collection(COLLECTION_USER_EVALUATIONS)
        val docRef = if (evaluation.evaluation_id.isNotBlank()) {
            collectionRef.document(evaluation.evaluation_id)
        } else {
            collectionRef.document()
        }

        val savedEvaluation = evaluation.copy(
            evaluation_id = docRef.id,
            created_at = Timestamp.now()
        )
        docRef.set(savedEvaluation).await()
        savedEvaluation
    }

    suspend fun getUserLatestEvaluation(userId: String): Result<UserEvaluation?> = runCatching {
        if (userId.isBlank()) return@runCatching null
        val snapshot = firestore.collection(COLLECTION_USER_EVALUATIONS)
            .whereEqualTo("user_id", userId)
            .get()
            .await()

        snapshot.documents
            .mapNotNull { it.toObject(UserEvaluation::class.java) }
            .maxByOrNull { it.created_at.seconds }
    }

    companion object {
        const val COLLECTION_USER_EVALUATIONS = "user_evaluations"
        const val DEFAULT_LEADERBOARD_LIMIT = 20L
        const val CHAT_PARTICIPATION_XP = 2L
    }
}
