package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class HabitRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user access." }
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun habitsCol(uid: String) = userDoc(uid).collection("habits")
    private fun logsCol(uid: String) = userDoc(uid).collection("habitLogs")
    private fun reviewsCol(uid: String) = userDoc(uid).collection("weeklyReviews")

    suspend fun ensureUserInitialized(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid)
            val snap = docRef.get().await()
            val alreadySeeded = snap.exists() && (snap.getBoolean("starterSeeded") == true)
            if (!snap.exists()) {
                val settingsPayload = mapOf(
                    "userId" to uid,
                    "resetHour" to 0L,
                    "language" to AppLanguage.EN.name,
                    "starterSeeded" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val batch = db.batch()
                batch.set(docRef, settingsPayload)
                seedStarterHabitsInBatch(uid, batch)
                batch.commit().await()
            } else if (!alreadySeeded) {
                val batch = db.batch()
                batch.update(
                    docRef,
                    mapOf(
                        "starterSeeded" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                seedStarterHabitsInBatch(uid, batch)
                batch.commit().await()
            } else {
                // Ensure newly added Smoking starter habit and ml Drinking unit are present for returning users
                val smokingRef = habitsCol(uid).document("starter_smoking")
                val smokingSnap = smokingRef.get().await()
                if (!smokingSnap.exists()) {
                    smokingRef.set(
                        mapOf(
                            "userId" to uid,
                            "title" to "Smoking",
                            "habitType" to "BAD",
                            "unit" to "cigs",
                            "dailyTarget" to 4L,
                            "category" to "Lifestyle",
                            "active" to true,
                            "sortOrder" to 4L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                val drinkingRef = habitsCol(uid).document("starter_drinking")
                val drinkingSnap = drinkingRef.get().await()
                if (drinkingSnap.exists() && drinkingSnap.getString("unit") == "drink") {
                    drinkingRef.update(
                        mapOf(
                            "unit" to "ml",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun seedStarterHabitsInBatch(uid: String, batch: com.google.firebase.firestore.WriteBatch) {
        val starters = listOf(
            Triple("starter_wake_early", "Wake Up Early", Triple("GOOD", "day", 1L)) to ("Routine" to 0L),
            Triple("starter_workout", "Workout", Triple("GOOD", "session", 1L)) to ("Fitness" to 1L),
            Triple("starter_read_chapter", "Read Book Chapter", Triple("GOOD", "chapter", 1L)) to ("Learning" to 2L),
            Triple("starter_drinking", "Drinking", Triple("BAD", "ml", 0L)) to ("Lifestyle" to 3L),
            Triple("starter_smoking", "Smoking", Triple("BAD", "cigs", 4L)) to ("Lifestyle" to 4L)
        )
        for ((core, meta) in starters) {
            val (docId, title, spec) = core
            val (habitType, unit, dailyTarget) = spec
            val (category, sortOrder) = meta
            val habitRef = habitsCol(uid).document(docId)
            batch.set(
                habitRef,
                mapOf(
                    "userId" to uid,
                    "title" to title,
                    "habitType" to habitType,
                    "unit" to unit,
                    "dailyTarget" to dailyTarget,
                    "category" to category,
                    "active" to true,
                    "sortOrder" to sortOrder,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
    }

    fun observeSettings(userId: String): Flow<UserSettings> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            userDoc(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserSettings::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: UserSettings(userId = uid)
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeHabits(userId: String): Flow<List<Habit>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/habits"
        emitAll(
            habitsCol(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Habit::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.sortOrder }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeLogsFrom(userId: String, startDate: String): Flow<List<HabitLog>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/habitLogs"
        emitAll(
            logsCol(uid)
                .whereGreaterThanOrEqualTo("logicalDate", startDate)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        HabitLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeWeeklyReviews(userId: String): Flow<List<WeeklyReview>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/weeklyReviews"
        emitAll(
            reviewsCol(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WeeklyReview::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun addHabit(
        userId: String,
        title: String,
        habitType: HabitType,
        unit: String,
        dailyTarget: Int,
        category: String,
        sortOrder: Int
    ): Result<String> {
        var docPath = "users/$userId/habits"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().take(60)
            val cleanUnit = unit.trim().ifBlank { "times" }.take(20)
            val cleanCategory = category.trim().ifBlank { "Lifestyle" }.take(30)
            require(cleanTitle.isNotEmpty()) { "Habit title cannot be empty." }
            val boundedTarget = dailyTarget.coerceIn(0, 100).toLong()
            val boundedOrder = sortOrder.coerceIn(0, 1000).toLong()

            val docRef = habitsCol(uid).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "habitType" to habitType.name,
                "unit" to cleanUnit,
                "dailyTarget" to boundedTarget,
                "category" to cleanCategory,
                "active" to true,
                "sortOrder" to boundedOrder,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateHabit(
        userId: String,
        habitId: String,
        title: String,
        habitType: HabitType,
        unit: String,
        dailyTarget: Int,
        category: String
    ): Result<Unit> {
        var docPath = "users/$userId/habits/$habitId"
        return try {
            val uid = requireUserId(userId)
            require(habitId.isNotBlank()) { "Habit ID must not be blank." }
            val cleanTitle = title.trim().take(60)
            val cleanUnit = unit.trim().ifBlank { "times" }.take(20)
            val cleanCategory = category.trim().ifBlank { "Lifestyle" }.take(30)
            require(cleanTitle.isNotEmpty()) { "Habit title cannot be empty." }
            val boundedTarget = dailyTarget.coerceIn(0, 100).toLong()

            val docRef = habitsCol(uid).document(habitId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to cleanTitle,
                    "habitType" to habitType.name,
                    "unit" to cleanUnit,
                    "dailyTarget" to boundedTarget,
                    "category" to cleanCategory,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteHabit(userId: String, habitId: String): Result<Unit> {
        var docPath = "users/$userId/habits/$habitId"
        return try {
            val uid = requireUserId(userId)
            require(habitId.isNotBlank()) { "Habit ID must not be blank." }
            val docRef = habitsCol(uid).document(habitId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adjustLogCount(
        userId: String,
        habitId: String,
        logicalDate: String,
        delta: Int
    ): Result<Unit> {
        val logId = "${logicalDate}_${habitId}"
        var docPath = "users/$userId/habitLogs/$logId"
        return try {
            val uid = requireUserId(userId)
            require(habitId.isNotBlank()) { "Habit ID must not be blank." }
            val docRef = logsCol(uid).document(logId)
            docPath = docRef.path

            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (snap.exists()) {
                    val currentCount = snap.getLong("count") ?: 0L
                    val nextCount = (currentCount + delta).coerceIn(0L, 10000L)
                    tx.update(
                        docRef,
                        mapOf(
                            "count" to nextCount,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    val initialCount = delta.toLong().coerceIn(0L, 10000L)
                    tx.set(
                        docRef,
                        mapOf(
                            "userId" to uid,
                            "habitId" to habitId,
                            "logicalDate" to logicalDate,
                            "count" to initialCount,
                            "note" to "",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSettings(
        userId: String,
        resetHour: Int,
        language: AppLanguage
    ): Result<Unit> {
        var docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid)
            docPath = docRef.path
            val boundedHour = resetHour.coerceIn(0, 4).toLong()

            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (snap.exists()) {
                    tx.update(
                        docRef,
                        mapOf(
                            "resetHour" to boundedHour,
                            "language" to language.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        docRef,
                        mapOf(
                            "userId" to uid,
                            "resetHour" to boundedHour,
                            "language" to language.name,
                            "starterSeeded" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveWeeklyReview(
        userId: String,
        weekStart: String,
        weekEnd: String,
        status: WeekStatus,
        insight: GeneratedWeeklyInsight
    ): Result<Unit> {
        var docPath = "users/$userId/weeklyReviews/$weekStart"
        return try {
            val uid = requireUserId(userId)
            val docRef = reviewsCol(uid).document(weekStart)
            docPath = docRef.path

            val safeHeadline = insight.headline.trim().ifBlank { "Weekly Habit Review" }.take(160)
            val safeSummary = insight.summaryText.trim().ifBlank { "Summary generated." }.take(2500)
            val safeHighlights = insight.highlights.map { it.trim().take(180) }.filter { it.isNotEmpty() }.take(10)
            val safeTip = insight.actionTip.trim().ifBlank { "Stay consistent tomorrow." }.take(500)

            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (snap.exists()) {
                    tx.update(
                        docRef,
                        mapOf(
                            "status" to status.name,
                            "headline" to safeHeadline,
                            "summaryText" to safeSummary,
                            "highlights" to safeHighlights,
                            "actionTip" to safeTip,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        docRef,
                        mapOf(
                            "userId" to uid,
                            "weekStart" to weekStart,
                            "weekEnd" to weekEnd,
                            "status" to status.name,
                            "headline" to safeHeadline,
                            "summaryText" to safeSummary,
                            "highlights" to safeHighlights,
                            "actionTip" to safeTip,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
