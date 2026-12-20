package com.example.data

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
import kotlin.math.roundToLong

class LevelUpRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("Signed-in user changed; refusing cross-user operation.")
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun tasksCol(uid: String) = userDoc(uid).collection("tasks")
    private fun habitsCol(uid: String) = userDoc(uid).collection("habits")
    private fun historyCol(uid: String) = userDoc(uid).collection("history")
    private fun journalsCol(uid: String) = userDoc(uid).collection("journals")

    private fun <T> Flow<T>.logFirestoreErrors(
        uid: String,
        operationType: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // --- Real-time Observers ---

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeTasksForDate(userId: String, date: String): Flow<List<MissionTask>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/tasks"
        emitAll(
            tasksCol(uid)
                .whereEqualTo("date", date)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(MissionTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeHabits(userId: String): Flow<List<DailyHabit>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/habits"
        emitAll(
            habitsCol(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DailyHabit::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeHistory(userId: String): Flow<List<DailyHistory>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/history"
        emitAll(
            historyCol(uid)
                .orderBy("date", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DailyHistory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeJournalForDate(userId: String, date: String): Flow<JournalEntry?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/journals/$date"
        emitAll(
            journalsCol(uid).document(date)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(JournalEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    // --- Initialization & Daily Rollover ---

    suspend fun ensureInitializedForToday(
        userId: String,
        displayName: String,
        todayDate: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val safeName = displayName.trim().ifBlank { "Explorer" }.take(80)
            val profileRef = userDoc(uid)
            val profileSnap = profileRef.get().await()

            if (!profileSnap.exists()) {
                val batch = db.batch()
                batch.set(
                    profileRef,
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "totalXp" to 0L,
                        "lastActiveDate" to todayDate,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                DefaultSeeds.missions.forEach { seed ->
                    val ref = tasksCol(uid).document()
                    batch.set(
                        ref,
                        mapOf(
                            "date" to todayDate,
                            "title" to seed.title,
                            "category" to seed.category,
                            "xp" to seed.xp,
                            "done" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                DefaultSeeds.habits.forEach { seed ->
                    val ref = habitsCol(uid).document()
                    batch.set(
                        ref,
                        mapOf(
                            "name" to seed.name,
                            "category" to seed.category,
                            "lastCompletedDate" to "",
                            "streakCount" to 0L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
                return Result.success(Unit)
            }

            val previousDate = profileSnap.getString("lastActiveDate") ?: todayDate
            if (previousDate != todayDate) {
                // Record previous day's performance before rolling over
                val prevTasksSnap = tasksCol(uid).whereEqualTo("date", previousDate).get().await()
                val prevTasks = prevTasksSnap.toObjects(MissionTask::class.java)
                val todayTasksSnap = tasksCol(uid).whereEqualTo("date", todayDate).get().await()

                val batch = db.batch()
                if (prevTasks.isNotEmpty()) {
                    val prevTotal = prevTasks.size.toLong()
                    val prevDone = prevTasks.count { it.done }.toLong()
                    val prevScore = ((prevDone.toDouble() / prevTotal.toDouble()) * 100.0).roundToLong().coerceIn(0L, 100L)
                    val prevXp = prevTasks.filter { it.done }.sumOf { it.xp }
                    val prevHistoryRef = historyCol(uid).document(previousDate)
                    val existingHist = prevHistoryRef.get().await()
                    if (existingHist.exists()) {
                        batch.update(
                            prevHistoryRef,
                            mapOf(
                                "score" to prevScore,
                                "completed" to prevDone,
                                "total" to prevTotal,
                                "xpEarned" to prevXp,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        batch.set(
                            prevHistoryRef,
                            mapOf(
                                "date" to previousDate,
                                "score" to prevScore,
                                "completed" to prevDone,
                                "total" to prevTotal,
                                "xpEarned" to prevXp,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }

                // Seed default missions if today has none yet
                if (todayTasksSnap.isEmpty) {
                    DefaultSeeds.missions.forEach { seed ->
                        val ref = tasksCol(uid).document()
                        batch.set(
                            ref,
                            mapOf(
                                "date" to todayDate,
                                "title" to seed.title,
                                "category" to seed.category,
                                "xp" to seed.xp,
                                "done" to false,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }

                batch.update(
                    profileRef,
                    mapOf(
                        "lastActiveDate" to todayDate,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Mission Mutations ---

    suspend fun toggleTask(
        userId: String,
        task: MissionTask,
        currentTotalXp: Long,
        allTodayTasks: List<MissionTask>
    ): Result<Unit> {
        val path = "users/$userId/tasks/${task.id}"
        return try {
            val uid = requireUserId(userId)
            require(task.id.isNotBlank()) { "Task ID must not be blank" }
            val newDone = !task.done
            val newTotalXp = if (newDone) {
                (currentTotalXp + task.xp).coerceAtMost(100_000_000L)
            } else {
                (currentTotalXp - task.xp).coerceAtLeast(0L)
            }

            val updatedTasks = allTodayTasks.map { if (it.id == task.id) it.copy(done = newDone) else it }
            val total = updatedTasks.size.toLong()
            val completed = updatedTasks.count { it.done }.toLong()
            val score = if (total > 0L) ((completed.toDouble() / total.toDouble()) * 100.0).roundToLong().coerceIn(0L, 100L) else 0L
            val xpEarned = updatedTasks.filter { it.done }.sumOf { it.xp }

            val histRef = historyCol(uid).document(task.date)
            val histSnap = histRef.get().await()

            val batch = db.batch()
            batch.update(
                tasksCol(uid).document(task.id),
                mapOf(
                    "done" to newDone,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userDoc(uid),
                mapOf(
                    "totalXp" to newTotalXp,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (histSnap.exists()) {
                batch.update(
                    histRef,
                    mapOf(
                        "score" to score,
                        "completed" to completed,
                        "total" to total,
                        "xpEarned" to xpEarned,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    histRef,
                    mapOf(
                        "date" to task.date,
                        "score" to score,
                        "completed" to completed,
                        "total" to total,
                        "xpEarned" to xpEarned,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addTask(
        userId: String,
        date: String,
        title: String,
        category: String,
        xp: Long
    ): Result<Unit> {
        val path = "users/$userId/tasks"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim()
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 140) { "Title must be 1 to 140 characters" }
            require(category in GrowthCategory.allowedNames) { "Invalid growth category" }
            val clampedXp = xp.coerceIn(1L, 500L)

            val docRef = tasksCol(uid).document()
            docRef.set(
                mapOf(
                    "date" to date,
                    "title" to cleanTitle,
                    "category" to category,
                    "xp" to clampedXp,
                    "done" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTask(
        userId: String,
        taskId: String,
        title: String,
        category: String,
        xp: Long
    ): Result<Unit> {
        val path = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId(userId)
            require(taskId.isNotBlank()) { "Task ID must not be blank" }
            val cleanTitle = title.trim()
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 140) { "Title must be 1 to 140 characters" }
            require(category in GrowthCategory.allowedNames) { "Invalid growth category" }
            val clampedXp = xp.coerceIn(1L, 500L)

            tasksCol(uid).document(taskId).update(
                mapOf(
                    "title" to cleanTitle,
                    "category" to category,
                    "xp" to clampedXp,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(
        userId: String,
        task: MissionTask,
        currentTotalXp: Long
    ): Result<Unit> {
        val path = "users/$userId/tasks/${task.id}"
        return try {
            val uid = requireUserId(userId)
            require(task.id.isNotBlank()) { "Task ID must not be blank" }
            val batch = db.batch()
            batch.delete(tasksCol(uid).document(task.id))
            if (task.done) {
                batch.update(
                    userDoc(uid),
                    mapOf(
                        "totalXp" to (currentTotalXp - task.xp).coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Habit Mutations ---

    suspend fun addHabit(userId: String, name: String, category: String): Result<Unit> {
        val path = "users/$userId/habits"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim()
            require(cleanName.isNotEmpty() && cleanName.length <= 80) { "Habit name must be 1 to 80 characters" }
            require(category in GrowthCategory.allowedNames) { "Invalid growth category" }
            habitsCol(uid).document().set(
                mapOf(
                    "name" to cleanName,
                    "category" to category,
                    "lastCompletedDate" to "",
                    "streakCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleHabit(userId: String, habit: DailyHabit, todayDate: String): Result<Unit> {
        val path = "users/$userId/habits/${habit.id}"
        return try {
            val uid = requireUserId(userId)
            require(habit.id.isNotBlank()) { "Habit ID must not be blank" }
            val wasDoneToday = habit.isDoneOn(todayDate)
            val yesterday = DateUtils.addDays(todayDate, -1)
            val newLastDate = if (wasDoneToday) "" else todayDate
            val newStreak = when {
                wasDoneToday -> (habit.streakCount - 1L).coerceAtLeast(0L)
                habit.lastCompletedDate == yesterday -> habit.streakCount + 1L
                else -> 1L
            }
            habitsCol(uid).document(habit.id).update(
                mapOf(
                    "lastCompletedDate" to newLastDate,
                    "streakCount" to newStreak,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHabit(userId: String, habitId: String): Result<Unit> {
        val path = "users/$userId/habits/$habitId"
        return try {
            val uid = requireUserId(userId)
            require(habitId.isNotBlank()) { "Habit ID must not be blank" }
            habitsCol(uid).document(habitId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Journal Mutations ---

    suspend fun saveJournal(
        userId: String,
        date: String,
        achieved: String,
        improve: String,
        tomorrow: String
    ): Result<Unit> {
        val path = "users/$userId/journals/$date"
        return try {
            val uid = requireUserId(userId)
            val docRef = journalsCol(uid).document(date)
            val existing = docRef.get().await()
            val cleanAchieved = achieved.take(2000)
            val cleanImprove = improve.take(2000)
            val cleanTomorrow = tomorrow.take(2000)
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "achieved" to cleanAchieved,
                        "improve" to cleanImprove,
                        "tomorrow" to cleanTomorrow,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "date" to date,
                        "achieved" to cleanAchieved,
                        "improve" to cleanImprove,
                        "tomorrow" to cleanTomorrow,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
