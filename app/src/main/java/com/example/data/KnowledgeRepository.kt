package com.example.data

import com.example.model.BookmarkKind
import com.example.model.BookmarkRecord
import com.example.model.Difficulty
import com.example.model.QuizMode
import com.example.model.QuizResultRecord
import com.example.model.UserStats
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
import java.util.Calendar
import java.util.Date
import java.util.Locale

class KnowledgeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Firestore erişimi için Google girişi gerekli.")
        }
        return uid
    }

    private fun userDocRef(uid: String) = db.collection("users").document(uid)

    fun observeUserStats(userId: String): Flow<UserStats> = flow {
        require(userId.isNotBlank()) { "Kullanıcı kimliği boş olamaz." }
        val path = "users/$userId"
        emitAll(
            userDocRef(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        UserStats(
                            userId = userId,
                            displayName = auth.currentUser?.displayName?.take(80)?.ifBlank { "Gezgin" } ?: "Gezgin",
                        )
                    } else {
                        snapshot.toObject(
                            UserStats::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        ) ?: UserStats(userId = userId)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeQuizResults(userId: String): Flow<List<QuizResultRecord>> = flow {
        require(userId.isNotBlank()) { "Kullanıcı kimliği boş olamaz." }
        val path = "users/$userId/quiz_results"
        emitAll(
            userDocRef(userId)
                .collection("quiz_results")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(25)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        QuizResultRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeBookmarks(userId: String): Flow<List<BookmarkRecord>> = flow {
        require(userId.isNotBlank()) { "Kullanıcı kimliği boş olamaz." }
        val path = "users/$userId/bookmarks"
        emitAll(
            userDocRef(userId)
                .collection("bookmarks")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BookmarkRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(userId: String, displayName: String?): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            val docRef = userDocRef(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val cleanName = (displayName?.trim()?.take(80)).orEmpty().ifBlank { "Gezgin" }
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "totalXp" to 0L,
                    "totalQuizzes" to 0L,
                    "totalAnswered" to 0L,
                    "totalCorrect" to 0L,
                    "streakDays" to 0L,
                    "lastActiveDate" to "",
                    "categoryCorrect" to emptyMap<String, Long>(),
                    "categoryAnswered" to emptyMap<String, Long>(),
                    "wrongQuestionIds" to emptyList<String>(),
                    "coins" to 100L,
                    "proUnlocked" to false,
                    "adsWatched" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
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

    suspend fun recordQuizCompletion(
        userId: String,
        categoryId: String,
        difficulty: Difficulty,
        mode: QuizMode,
        totalQuestions: Int,
        correctCount: Int,
        scorePercent: Int,
        xpEarned: Int,
        coinsEarned: Int,
        categoryAnsweredDelta: Map<String, Int>,
        categoryCorrectDelta: Map<String, Int>,
        newlyWrongIds: List<String>,
        newlyRightIds: List<String>,
        displayName: String?,
    ): Result<Unit> {
        val statsPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            val safeTotal = totalQuestions.coerceIn(1, 50)
            val safeCorrect = correctCount.coerceIn(0, safeTotal)
            val safeScore = scorePercent.coerceIn(0, 100)
            val safeXp = xpEarned.coerceIn(0, 1000)
            val validCat = if (categoryId in VALID_QUIZ_CATEGORIES) categoryId else "mixed"

            val statsRef = userDocRef(uid)
            val resultRef = statsRef.collection("quiz_results").document()
            val today = todayDateString()
            val yesterday = yesterdayDateString()

            val snap = statsRef.get().await()
            val existing = if (snap.exists()) {
                snap.toObject(UserStats::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                null
            }

            val updatedCatCorrect = (existing?.categoryCorrect ?: emptyMap()).toMutableMap()
            categoryCorrectDelta.forEach { (cat, delta) ->
                if (cat in VALID_BOOKMARK_CATEGORIES && delta > 0) {
                    updatedCatCorrect[cat] = (updatedCatCorrect[cat] ?: 0L) + delta.toLong()
                }
            }
            val updatedCatAnswered = (existing?.categoryAnswered ?: emptyMap()).toMutableMap()
            categoryAnsweredDelta.forEach { (cat, delta) ->
                if (cat in VALID_BOOKMARK_CATEGORIES && delta > 0) {
                    updatedCatAnswered[cat] = (updatedCatAnswered[cat] ?: 0L) + delta.toLong()
                }
            }

            val currentWrong = (existing?.wrongQuestionIds ?: emptyList()).toMutableList()
            currentWrong.removeAll(newlyRightIds.toSet())
            newlyWrongIds.forEach { qid ->
                if (qid !in currentWrong) currentWrong.add(0, qid)
            }
            val boundedWrong = currentWrong.take(100)

            val newStreak = when (existing?.lastActiveDate) {
                today -> (existing.streakDays).coerceAtLeast(1L)
                yesterday -> existing.streakDays + 1L
                else -> 1L
            }

            val batch = db.batch()
            val resultPayload = mapOf(
                "categoryId" to validCat,
                "difficulty" to difficulty.wireValue,
                "mode" to mode.wireValue,
                "score" to safeScore.toLong(),
                "correctCount" to safeCorrect.toLong(),
                "totalQuestions" to safeTotal.toLong(),
                "xpEarned" to safeXp.toLong(),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            batch.set(resultRef, resultPayload)

            val safeCoinsDelta = coinsEarned.coerceIn(0, 5000).toLong()
            if (existing == null) {
                val cleanName = (displayName?.trim()?.take(80)).orEmpty().ifBlank { "Gezgin" }
                val createStatsPayload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "totalXp" to safeXp.toLong(),
                    "totalQuizzes" to 1L,
                    "totalAnswered" to safeTotal.toLong(),
                    "totalCorrect" to safeCorrect.toLong(),
                    "streakDays" to newStreak,
                    "lastActiveDate" to today,
                    "categoryCorrect" to updatedCatCorrect,
                    "categoryAnswered" to updatedCatAnswered,
                    "wrongQuestionIds" to boundedWrong,
                    "coins" to (100L + safeCoinsDelta).coerceAtMost(1_000_000L),
                    "proUnlocked" to false,
                    "adsWatched" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                batch.set(statsRef, createStatsPayload)
            } else {
                val updateStatsPayload = mapOf(
                    "totalXp" to (existing.totalXp + safeXp.toLong()),
                    "totalQuizzes" to (existing.totalQuizzes + 1L),
                    "totalAnswered" to (existing.totalAnswered + safeTotal.toLong()),
                    "totalCorrect" to (existing.totalCorrect + safeCorrect.toLong()),
                    "streakDays" to newStreak,
                    "lastActiveDate" to today,
                    "categoryCorrect" to updatedCatCorrect,
                    "categoryAnswered" to updatedCatAnswered,
                    "wrongQuestionIds" to boundedWrong,
                    "coins" to (existing.coins + safeCoinsDelta).coerceAtMost(1_000_000L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                batch.update(statsRef, updateStatsPayload)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, statsPath)
            Result.failure(e)
        }
    }

    suspend fun toggleBookmark(
        userId: String,
        docId: String,
        kind: BookmarkKind,
        sourceId: String,
        title: String,
        summary: String,
        categoryId: String,
        currentlySaved: Boolean,
    ): Result<Boolean> {
        val path = "users/$userId/bookmarks/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            val safeId = docId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
            val docRef = userDocRef(uid).collection("bookmarks").document(safeId)
            if (currentlySaved) {
                docRef.delete().await()
                Result.success(false)
            } else {
                val safeTitle = title.trim().take(120).ifBlank { "Bilgi Notu" }
                val safeSummary = summary.trim().take(800).ifBlank { "-" }
                val safeCat = if (categoryId in VALID_BOOKMARK_CATEGORIES) categoryId else "history"
                val payload = mapOf(
                    "kind" to kind.wireValue,
                    "sourceId" to sourceId.take(64),
                    "title" to safeTitle,
                    "summary" to safeSummary,
                    "categoryId" to safeCat,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCustomNote(
        userId: String,
        existingId: String?,
        title: String,
        summary: String,
        categoryId: String,
    ): Result<Unit> {
        val path = "users/$userId/bookmarks/${existingId ?: "new"}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            val cleanTitle = title.trim().take(120)
            val cleanSummary = summary.trim().take(800)
            require(cleanTitle.isNotEmpty()) { "Başlık boş olamaz." }
            require(cleanSummary.isNotEmpty()) { "Not içeriği boş olamaz." }
            val safeCat = if (categoryId in VALID_BOOKMARK_CATEGORIES) categoryId else "history"

            val col = userDocRef(uid).collection("bookmarks")
            if (existingId.isNullOrBlank()) {
                val docRef = col.document()
                docRef.set(
                    mapOf(
                        "kind" to BookmarkKind.CUSTOM.wireValue,
                        "sourceId" to "",
                        "title" to cleanTitle,
                        "summary" to cleanSummary,
                        "categoryId" to safeCat,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                col.document(existingId).update(
                    mapOf(
                        "title" to cleanTitle,
                        "summary" to cleanSummary,
                        "categoryId" to safeCat,
                        "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun deleteBookmark(userId: String, bookmarkId: String): Result<Unit> {
        val path = "users/$userId/bookmarks/$bookmarkId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            require(bookmarkId.isNotBlank()) { "Kayıt kimliği boş olamaz." }
            userDocRef(uid).collection("bookmarks").document(bookmarkId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun spendCoins(userId: String, amount: Long): Result<Boolean> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            val safeAmount = amount.coerceIn(1L, 10_000L)
            val docRef = userDocRef(uid)
            val success = db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val current = if (snap.exists() && snap.contains("coins")) {
                    (snap.getLong("coins") ?: 0L).coerceAtLeast(0L)
                } else {
                    100L
                }
                if (current < safeAmount) {
                    false
                } else {
                    tx.update(
                        docRef,
                        mapOf(
                            "coins" to (current - safeAmount),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    true
                }
            }.await()
            Result.success(success)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun grantCoins(
        userId: String,
        coinsDelta: Long,
        incrementAdsWatched: Boolean = false,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            val safeDelta = coinsDelta.coerceIn(1L, 10_000L)
            val docRef = userDocRef(uid)
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val currentCoins = if (snap.exists() && snap.contains("coins")) {
                    (snap.getLong("coins") ?: 0L).coerceAtLeast(0L)
                } else {
                    100L
                }
                val currentAds = if (snap.exists() && snap.contains("adsWatched")) {
                    (snap.getLong("adsWatched") ?: 0L).coerceAtLeast(0L)
                } else {
                    0L
                }
                val updates = mutableMapOf<String, Any>(
                    "coins" to (currentCoins + safeDelta).coerceAtMost(1_000_000L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (incrementAdsWatched) {
                    updates["adsWatched"] = (currentAds + 1L).coerceAtMost(100_000L)
                }
                tx.update(docRef, updates)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setProUnlocked(userId: String, unlocked: Boolean): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Oturum değişti." }
            userDocRef(uid).update(
                mapOf(
                    "proUnlocked" to unlocked,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    private fun todayDateString(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return formatter.format(Date())
    }

    private fun yesterdayDateString(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return formatter.format(cal.time)
    }

    private companion object {
        val VALID_BOOKMARK_CATEGORIES = setOf("history", "science", "geography", "art", "sports", "tech")
        val VALID_QUIZ_CATEGORIES = VALID_BOOKMARK_CATEGORIES + "mixed"
    }
}
