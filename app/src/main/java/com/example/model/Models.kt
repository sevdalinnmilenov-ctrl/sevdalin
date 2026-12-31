package com.example.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppTab(val label: String) {
    EXPLORE("Keşfet"),
    QUIZZES("Testler"),
    FACTS("Bilgiler"),
    STORE("Mağaza"),
    PROFILE("Profil"),
}

enum class Difficulty(val wireValue: String, val label: String) {
    ALL("all", "Tümü"),
    EASY("easy", "Kolay"),
    MEDIUM("medium", "Orta"),
    HARD("hard", "Zor");

    companion object {
        fun fromWire(value: String?): Difficulty =
            entries.firstOrNull { it.wireValue == value } ?: ALL
    }
}

enum class QuizMode(val wireValue: String, val label: String) {
    STANDARD("standard", "Klasik"),
    TIMED("timed", "Süreli Maraton"),
    REVIEW("review", "Hata Tekrarı");

    companion object {
        fun fromWire(value: String?): QuizMode =
            entries.firstOrNull { it.wireValue == value } ?: STANDARD
    }
}

enum class BookmarkKind(val wireValue: String, val label: String) {
    FACT("fact", "Bilgi"),
    QUESTION("question", "Soru"),
    CUSTOM("custom", "Özel Not");

    companion object {
        fun fromWire(value: String?): BookmarkKind =
            entries.firstOrNull { it.wireValue == value } ?: CUSTOM
    }
}

data class KnowledgeCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val accentColor: Color,
)

data class TriviaQuestion(
    val id: String,
    val categoryId: String,
    val difficulty: Difficulty,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
)

data class FactCard(
    val id: String,
    val categoryId: String,
    val title: String,
    val shortSummary: String,
    val fullStory: String,
    val readTimeLabel: String,
)

data class BadgeItem(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserStats(
    val userId: String = "",
    val displayName: String = "Gezgin",
    val totalXp: Long = 0L,
    val totalQuizzes: Long = 0L,
    val totalAnswered: Long = 0L,
    val totalCorrect: Long = 0L,
    val streakDays: Long = 0L,
    val lastActiveDate: String = "",
    val categoryCorrect: Map<String, Long> = emptyMap(),
    val categoryAnswered: Map<String, Long> = emptyMap(),
    val wrongQuestionIds: List<String> = emptyList(),
    val coins: Long = 100L,
    val proUnlocked: Boolean = false,
    val adsWatched: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val accuracyPercent: Int
        get() = if (totalAnswered <= 0L) 0 else ((totalCorrect * 100L) / totalAnswered).toInt().coerceIn(0, 100)

    val rankTitle: String
        get() = when {
            totalXp >= 2000L -> "Atlas Bilgesi"
            totalXp >= 1000L -> "Kültür Üstadı"
            totalXp >= 400L -> "Bilgi Kâşifi"
            totalXp >= 120L -> "Meraklı Okur"
            else -> "Yeni Gezgin"
        }

    val nextRankXp: Long
        get() = when {
            totalXp >= 2000L -> totalXp
            totalXp >= 1000L -> 2000L
            totalXp >= 400L -> 1000L
            totalXp >= 120L -> 400L
            else -> 120L
        }

    val currentRankFloorXp: Long
        get() = when {
            totalXp >= 2000L -> 2000L
            totalXp >= 1000L -> 1000L
            totalXp >= 400L -> 400L
            totalXp >= 120L -> 120L
            else -> 0L
        }
}

@Keep
@IgnoreExtraProperties
data class QuizResultRecord(
    @DocumentId val id: String = "",
    val categoryId: String = "mixed",
    val difficulty: String = "all",
    val mode: String = "standard",
    val score: Long = 0L,
    val correctCount: Long = 0L,
    val totalQuestions: Long = 0L,
    val xpEarned: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BookmarkRecord(
    @DocumentId val id: String = "",
    val kind: String = "custom",
    val sourceId: String = "",
    val title: String = "",
    val summary: String = "",
    val categoryId: String = "history",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class QuizSession(
    val categoryId: String,
    val title: String,
    val difficulty: Difficulty,
    val mode: QuizMode,
    val questions: List<TriviaQuestion>,
    val currentIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val answers: Map<String, Int> = emptyMap(),
    val correctCount: Int = 0,
    val remainingSeconds: Int = 0,
    val finished: Boolean = false,
    val xpEarned: Int = 0,
    val scorePercent: Int = 0,
    val coinsEarned: Int = 0,
    val eliminatedOptionIndices: Set<Int> = emptySet(),
    val hintRevealed: Boolean = false,
    val fiftyFiftyUsed: Boolean = false,
    val extraTimeUsed: Boolean = false,
) {
    val currentQuestion: TriviaQuestion?
        get() = questions.getOrNull(currentIndex)

    val isAnswered: Boolean
        get() = selectedOptionIndex != null

    val isLastQuestion: Boolean
        get() = currentIndex >= questions.lastIndex
}
