package com.example.data

import com.example.core.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StudentRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun todayIso(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    // --- Profile ---
    fun observeProfile(userId: String): Flow<StudentProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(StudentProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    suspend fun ensureProfileInitialized(
        userId: String,
        displayName: String,
        email: String,
        photoUrl: String?,
        defaultLanguage: AppLanguage
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed." }
            val docRef = db.collection("users").document(userId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "Student" }.take(100)
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email.take(200),
                    "photoUrl" to photoUrl?.take(1000),
                    "language" to defaultLanguage.code,
                    "country" to "Pakistan",
                    "educationBoard" to "Federal Board (FBISE)",
                    "classGrade" to 10,
                    "academicGroup" to "Science",
                    "themeMode" to "SYSTEM",
                    "voiceSpeed" to 1.0,
                    "learningPoints" to 0L,
                    "streakDays" to 1L,
                    "totalQuestionsAsked" to 0L,
                    "totalMathSolved" to 0L,
                    "totalNotesCreated" to 0L,
                    "totalTestsTaken" to 0L,
                    "totalStudyMinutes" to 0L,
                    "lastActiveDate" to todayIso(),
                    "parentPinEnabled" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileSettings(
        userId: String,
        displayName: String? = null,
        language: AppLanguage? = null,
        country: String? = null,
        educationBoard: String? = null,
        classGrade: Int? = null,
        academicGroup: String? = null,
        themeMode: String? = null,
        voiceSpeed: Double? = null,
        parentPinEnabled: Boolean? = null,
        parentPin: String? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed." }
            val updates = mutableMapOf<String, Any?>(
                "displayName" to displayName?.trim()?.ifBlank { "Student" }?.take(100),
                "language" to language?.code,
                "country" to country?.take(80),
                "educationBoard" to educationBoard?.take(100),
                "classGrade" to classGrade?.coerceIn(1, 12)?.toLong(),
                "academicGroup" to academicGroup?.take(80),
                "themeMode" to themeMode?.takeIf { it in listOf("SYSTEM", "LIGHT", "DARK") },
                "voiceSpeed" to voiceSpeed?.coerceIn(0.5, 2.0),
                "parentPinEnabled" to parentPinEnabled,
                "parentPin" to parentPin?.take(8),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            db.collection("users").document(userId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordLearningActivity(
        userId: String,
        pointsDelta: Long,
        questionsDelta: Long = 0L,
        mathDelta: Long = 0L,
        notesDelta: Long = 0L,
        testsDelta: Long = 0L,
        minutesDelta: Long = 2L
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed." }
            val docRef = db.collection("users").document(userId)
            val snap = docRef.get().await()
            val today = todayIso()
            val lastActive = snap.getString("lastActiveDate").orEmpty()
            val updates = mutableMapOf<String, Any>(
                "learningPoints" to FieldValue.increment(pointsDelta.coerceAtLeast(0L)),
                "totalQuestionsAsked" to FieldValue.increment(questionsDelta.coerceAtLeast(0L)),
                "totalMathSolved" to FieldValue.increment(mathDelta.coerceAtLeast(0L)),
                "totalNotesCreated" to FieldValue.increment(notesDelta.coerceAtLeast(0L)),
                "totalTestsTaken" to FieldValue.increment(testsDelta.coerceAtLeast(0L)),
                "totalStudyMinutes" to FieldValue.increment(minutesDelta.coerceAtLeast(0L)),
                "lastActiveDate" to today,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (lastActive.isNotBlank() && lastActive != today) {
                updates["streakDays"] = FieldValue.increment(1L)
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Conversations ---
    fun observeConversations(userId: String): Flow<List<ConversationEntry>> = flow {
        val path = "users/$userId/conversations"
        emitAll(
            db.collection("users").document(userId).collection("conversations")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ConversationEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun saveConversation(
        userId: String,
        title: String,
        subject: String,
        language: AppLanguage,
        mode: String,
        prompt: String,
        response: String,
        hasAttachment: Boolean
    ): Result<Unit> {
        var path = "users/$userId/conversations"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed." }
            val docRef = db.collection("users").document(userId).collection("conversations").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().ifBlank { "AI Lesson" }.take(160),
                "subject" to subject.trim().ifBlank { "General" }.take(80),
                "language" to language.code,
                "mode" to mode.take(40),
                "prompt" to prompt.trim().ifBlank { "(Attachment)" }.take(8000),
                "response" to response.take(24000),
                "hasAttachment" to hasAttachment,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteConversation(userId: String, convId: String): Result<Unit> {
        val path = "users/$userId/conversations/$convId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed." }
            db.collection("users").document(userId).collection("conversations").document(convId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Study Notes ---
    fun observeNotes(userId: String): Flow<List<StudyNote>> = flow {
        val path = "users/$userId/notes"
        emitAll(
            db.collection("users").document(userId).collection("notes")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(60)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudyNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun addNote(
        userId: String,
        title: String,
        category: String,
        subject: String,
        language: AppLanguage,
        classGrade: Int,
        content: String
    ): Result<Unit> {
        var path = "users/$userId/notes"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed." }
            val docRef = db.collection("users").document(userId).collection("notes").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().ifBlank { "Study Note" }.take(160),
                "category" to category.trim().ifBlank { "Notes" }.take(40),
                "subject" to subject.trim().ifBlank { "General" }.take(80),
                "language" to language.code,
                "classGrade" to classGrade.coerceIn(1, 12).toLong(),
                "content" to content.trim().ifBlank { "-" }.take(30000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            recordLearningActivity(userId = userId, pointsDelta = 15L, notesDelta = 1L, minutesDelta = 3L)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(userId: String, noteId: String): Result<Unit> {
        val path = "users/$userId/notes/$noteId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed." }
            db.collection("users").document(userId).collection("notes").document(noteId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Test Results ---
    fun observeTestResults(userId: String): Flow<List<TestResult>> = flow {
        val path = "users/$userId/testResults"
        emitAll(
            db.collection("users").document(userId).collection("testResults")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TestResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun saveTestResult(
        userId: String,
        subject: String,
        topic: String,
        board: String,
        classGrade: Int,
        language: AppLanguage,
        difficulty: String,
        totalMarks: Int,
        obtainedMarks: Int,
        correctCount: Int,
        incorrectCount: Int,
        timeTakenSeconds: Int,
        weakTopics: List<String>
    ): Result<Unit> {
        var path = "users/$userId/testResults"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed." }
            val docRef = db.collection("users").document(userId).collection("testResults").document()
            path = docRef.path
            val safeTotal = totalMarks.coerceIn(1, 200)
            val safeObtained = obtainedMarks.coerceIn(0, safeTotal)
            val pct = (safeObtained.toDouble() / safeTotal.toDouble()) * 100.0
            val payload = mapOf(
                "userId" to uid,
                "subject" to subject.trim().ifBlank { "General" }.take(80),
                "topic" to topic.trim().ifBlank { "Mixed" }.take(160),
                "board" to board.trim().ifBlank { "General" }.take(100),
                "classGrade" to classGrade.coerceIn(1, 12).toLong(),
                "language" to language.code,
                "difficulty" to difficulty.take(30),
                "totalMarks" to safeTotal.toLong(),
                "obtainedMarks" to safeObtained.toLong(),
                "percentage" to pct,
                "correctCount" to correctCount.coerceIn(0, 200).toLong(),
                "incorrectCount" to incorrectCount.coerceIn(0, 200).toLong(),
                "timeTakenSeconds" to timeTakenSeconds.coerceIn(0, 14400).toLong(),
                "weakTopics" to weakTopics.distinct().take(10),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            val pts = 25L + (safeObtained * 5L)
            val mins = (timeTakenSeconds / 60L).coerceAtLeast(2L)
            recordLearningActivity(userId = userId, pointsDelta = pts, testsDelta = 1L, minutesDelta = mins)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Study Plan Tasks ---
    fun observeStudyTasks(userId: String): Flow<List<StudyTask>> = flow {
        val path = "users/$userId/studyTasks"
        emitAll(
            db.collection("users").document(userId).collection("studyTasks")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudyTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun addStudyTask(
        userId: String,
        title: String,
        subject: String,
        dayLabel: String,
        timeLabel: String
    ): Result<Unit> {
        var path = "users/$userId/studyTasks"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed." }
            val docRef = db.collection("users").document(userId).collection("studyTasks").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().ifBlank { "Study session" }.take(160),
                "subject" to subject.trim().ifBlank { "General" }.take(80),
                "dayLabel" to dayLabel.trim().ifBlank { "Today" }.take(40),
                "timeLabel" to timeLabel.trim().ifBlank { "5:00 PM" }.take(40),
                "completed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleStudyTask(userId: String, taskId: String, completed: Boolean): Result<Unit> {
        val path = "users/$userId/studyTasks/$taskId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed." }
            db.collection("users").document(userId).collection("studyTasks").document(taskId)
                .update(
                    mapOf(
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            if (completed) {
                recordLearningActivity(userId = userId, pointsDelta = 10L, minutesDelta = 15L)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStudyTask(userId: String, taskId: String): Result<Unit> {
        val path = "users/$userId/studyTasks/$taskId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed." }
            db.collection("users").document(userId).collection("studyTasks").document(taskId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Platform Config (read by all signed-in users, write by verified admin only) ---
    fun observePlatformConfig(): Flow<PlatformConfig?> = flow {
        val path = "platformConfig/global"
        val uid = auth.currentUser?.uid ?: return@flow
        emitAll(
            db.collection("platformConfig").document("global")
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(PlatformConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    suspend fun savePlatformConfig(
        announcement: String,
        schoolOnlyModeEnabled: Boolean,
        freeDailyQuestionLimit: Int,
        premiumPriceLabel: String,
        supportedBoardsSummary: String
    ): Result<Unit> {
        val path = "platformConfig/global"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "announcement" to announcement.trim().take(500),
                "schoolOnlyModeEnabled" to schoolOnlyModeEnabled,
                "freeDailyQuestionLimit" to freeDailyQuestionLimit.coerceIn(1, 500).toLong(),
                "premiumPriceLabel" to premiumPriceLabel.trim().ifBlank { "PKR 499 / month" }.take(40),
                "supportedBoardsSummary" to supportedBoardsSummary.trim().take(400),
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("platformConfig").document("global").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val ex = firestoreError ?: (error as? Exception) ?: return
        if (auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(ex, op, path)
        }
    }
}
