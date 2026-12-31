package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.KnowledgeCatalog
import com.example.data.KnowledgeFacts
import com.example.data.KnowledgeRepository
import com.example.model.BookmarkKind
import com.example.model.BookmarkRecord
import com.example.model.Difficulty
import com.example.monetization.MonetizationConfig
import com.example.model.FactCard
import com.example.model.QuizMode
import com.example.model.QuizResultRecord
import com.example.model.QuizSession
import com.example.model.TriviaQuestion
import com.example.model.UiState
import com.example.model.UserStats
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class KnowledgeViewModel(
    private val repository: KnowledgeRepository,
    private val currentUserId: String,
    private val displayName: String?,
) : ViewModel() {

    val dailyFact: FactCard = KnowledgeFacts.factOfTheDay()

    val userStatsState: StateFlow<UiState<UserStats>> = repository.observeUserStats(currentUserId)
        .map<UserStats, UiState<UserStats>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing user stats", rootError)
            emit(UiState.Error(rootError.message ?: "İstatistikler yüklenemedi."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    val quizResultsState: StateFlow<UiState<List<QuizResultRecord>>> =
        repository.observeQuizResults(currentUserId)
            .map<List<QuizResultRecord>, UiState<List<QuizResultRecord>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing quiz results", rootError)
                emit(UiState.Error(rootError.message ?: "Test geçmişi yüklenemedi."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading,
            )

    val bookmarksState: StateFlow<UiState<List<BookmarkRecord>>> =
        repository.observeBookmarks(currentUserId)
            .map<List<BookmarkRecord>, UiState<List<BookmarkRecord>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing bookmarks", rootError)
                emit(UiState.Error(rootError.message ?: "Kaydedilenler yüklenemedi."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading,
            )

    private val _quizSession = MutableStateFlow<QuizSession?>(null)
    val quizSession: StateFlow<QuizSession?> = _quizSession.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _insufficientCoinsPrompt = MutableStateFlow<Long?>(null)
    val insufficientCoinsPrompt: StateFlow<Long?> = _insufficientCoinsPrompt.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, displayName)
                .onFailure {
                    Log.w(TAG, "Could not ensure initial user profile: ${it.message}")
                }
        }
    }

    fun startQuiz(
        categoryId: String,
        difficulty: Difficulty,
        mode: QuizMode,
        questionCount: Int = 5,
    ) {
        timerJob?.cancel()
        val qs = KnowledgeCatalog.questionsFor(categoryId, difficulty, questionCount)
        if (qs.isEmpty()) {
            emitMessage("Bu seçim için soru bulunamadı.")
            return
        }
        val title = when (mode) {
            QuizMode.TIMED -> "Süreli Maraton"
            QuizMode.REVIEW -> "Hata Tekrarı"
            QuizMode.STANDARD -> KnowledgeCatalog.categoryTitle(categoryId)
        }
        val initialSeconds = if (mode == QuizMode.TIMED) qs.size * SECONDS_PER_TIMED_Q else 0
        _quizSession.value = QuizSession(
            categoryId = categoryId,
            title = title,
            difficulty = difficulty,
            mode = mode,
            questions = qs,
            remainingSeconds = initialSeconds,
        )
        if (mode == QuizMode.TIMED) {
            startTimer()
        }
    }

    fun startReviewQuiz() {
        val stats = (userStatsState.value as? UiState.Success)?.data ?: return
        val wrongIds = stats.wrongQuestionIds
        val qs = KnowledgeCatalog.questionsByIds(wrongIds).take(10)
        if (qs.isEmpty()) {
            emitMessage("Tekrarlanacak yanlış sorun yok. Harikasın!")
            return
        }
        timerJob?.cancel()
        _quizSession.value = QuizSession(
            categoryId = "mixed",
            title = "Yanlışlarını Tekrarla",
            difficulty = Difficulty.ALL,
            mode = QuizMode.REVIEW,
            questions = qs,
        )
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val session = _quizSession.value ?: break
                if (session.finished) break
                val next = (session.remainingSeconds - 1).coerceAtLeast(0)
                if (next <= 0) {
                    finishQuiz(session.copy(remainingSeconds = 0))
                    break
                } else {
                    _quizSession.value = session.copy(remainingSeconds = next)
                }
            }
        }
    }

    fun selectAnswer(optionIndex: Int) {
        val session = _quizSession.value ?: return
        if (session.isAnswered || session.finished) return
        val question = session.currentQuestion ?: return
        val isCorrect = optionIndex == question.correctIndex
        _quizSession.value = session.copy(
            selectedOptionIndex = optionIndex,
            answers = session.answers + (question.id to optionIndex),
            correctCount = if (isCorrect) session.correctCount + 1 else session.correctCount,
        )
    }

    fun dismissInsufficientCoinsPrompt() {
        _insufficientCoinsPrompt.value = null
    }

    fun useFiftyFifty() {
        val session = _quizSession.value ?: return
        if (session.isAnswered || session.finished || session.fiftyFiftyUsed) return
        val question = session.currentQuestion ?: return
        val stats = (userStatsState.value as? UiState.Success)?.data
        val isPro = stats?.proUnlocked == true
        val cost = MonetizationConfig.COST_FIFTY_FIFTY

        if (!isPro && (stats?.coins ?: 0L) < cost) {
            _insufficientCoinsPrompt.value = cost
            return
        }

        val wrongIndices = question.options.indices.filter { it != question.correctIndex }.shuffled().take(2).toSet()
        _quizSession.value = session.copy(
            eliminatedOptionIndices = wrongIndices,
            fiftyFiftyUsed = true,
        )
        if (!isPro) {
            viewModelScope.launch {
                repository.spendCoins(currentUserId, cost).onSuccess { ok ->
                    if (!ok) {
                        emitMessage("Yetersiz altın.")
                    }
                }
            }
        } else {
            emitMessage("Pro avantajı: 50/50 joker ücretsiz!")
        }
    }

    fun useHint() {
        val session = _quizSession.value ?: return
        if (session.isAnswered || session.finished || session.hintRevealed) return
        val stats = (userStatsState.value as? UiState.Success)?.data
        val cost = MonetizationConfig.COST_HINT
        if ((stats?.coins ?: 0L) < cost) {
            _insufficientCoinsPrompt.value = cost
            return
        }
        viewModelScope.launch {
            repository.spendCoins(currentUserId, cost)
                .onSuccess { ok ->
                    if (ok) {
                        _quizSession.value = _quizSession.value?.copy(hintRevealed = true)
                    } else {
                        _insufficientCoinsPrompt.value = cost
                    }
                }
                .onFailure { emitMessage("Altın kullanılamadı, tekrar dene.") }
        }
    }

    fun useExtraTime() {
        val session = _quizSession.value ?: return
        if (session.mode != QuizMode.TIMED || session.isAnswered || session.finished || session.extraTimeUsed) return
        val stats = (userStatsState.value as? UiState.Success)?.data
        val cost = MonetizationConfig.COST_EXTRA_TIME
        if ((stats?.coins ?: 0L) < cost) {
            _insufficientCoinsPrompt.value = cost
            return
        }
        viewModelScope.launch {
            repository.spendCoins(currentUserId, cost)
                .onSuccess { ok ->
                    if (ok) {
                        _quizSession.value = _quizSession.value?.let {
                            it.copy(
                                remainingSeconds = it.remainingSeconds + MonetizationConfig.EXTRA_TIME_SECONDS,
                                extraTimeUsed = true,
                            )
                        }
                        emitMessage("+${MonetizationConfig.EXTRA_TIME_SECONDS} saniye eklendi!")
                    } else {
                        _insufficientCoinsPrompt.value = cost
                    }
                }
                .onFailure { emitMessage("Altın kullanılamadı, tekrar dene.") }
        }
    }

    fun onRewardedAdEarned() {
        val reward = MonetizationConfig.REWARDED_AD_COINS
        viewModelScope.launch {
            repository.grantCoins(
                userId = currentUserId,
                coinsDelta = reward,
                incrementAdsWatched = true,
            ).onSuccess {
                _insufficientCoinsPrompt.value = null
                emitMessage("Teşekkürler! +$reward Altın kazandın.")
            }.onFailure {
                emitMessage("Ödül kaydedilemedi, bağlantını kontrol et.")
            }
        }
    }

    fun onCoinsPurchased(amount: Long) {
        viewModelScope.launch {
            repository.grantCoins(
                userId = currentUserId,
                coinsDelta = amount,
                incrementAdsWatched = false,
            ).onSuccess {
                _insufficientCoinsPrompt.value = null
                emitMessage("Satın alma tamamlandı! +$amount Altın eklendi.")
            }.onFailure {
                emitMessage("Altın bakiyesi güncellenemedi.")
            }
        }
    }

    fun onProPurchased() {
        viewModelScope.launch {
            repository.setProUnlocked(currentUserId, true)
                .onSuccess {
                    emitMessage("Bilgi Atlası Pro aktif! Reklamlar kaldırıldı.")
                }
                .onFailure {
                    emitMessage("Pro durumu güncellenemedi.")
                }
        }
    }

    fun advanceQuestion() {
        val session = _quizSession.value ?: return
        if (!session.isAnswered || session.finished) return
        if (session.isLastQuestion) {
            finishQuiz(session)
        } else {
            _quizSession.value = session.copy(
                currentIndex = session.currentIndex + 1,
                selectedOptionIndex = null,
                eliminatedOptionIndices = emptySet(),
                hintRevealed = false,
                fiftyFiftyUsed = false,
            )
        }
    }

    fun exitQuiz() {
        timerJob?.cancel()
        _quizSession.value = null
    }

    private fun finishQuiz(session: QuizSession) {
        timerJob?.cancel()
        val total = session.questions.size.coerceAtLeast(1)
        val correct = session.correctCount.coerceIn(0, total)
        val scorePercent = ((correct * 100) / total).coerceIn(0, 100)
        val modeBonus = if (session.mode == QuizMode.TIMED) 20 else 0
        val diffBonus = when (session.difficulty) {
            Difficulty.HARD -> 20
            Difficulty.MEDIUM -> 10
            else -> 0
        }
        val xpEarned = (correct * 15) + (if (scorePercent == 100) 25 else 0) + modeBonus + diffBonus
        val stats = (userStatsState.value as? UiState.Success)?.data
        val isPro = stats?.proUnlocked == true
        val baseCoins = (correct * MonetizationConfig.COINS_PER_CORRECT) +
            (if (scorePercent == 100) MonetizationConfig.PERFECT_QUIZ_COIN_BONUS else 0)
        val coinsEarned = if (isPro) baseCoins * 2 else baseCoins

        val completed = session.copy(
            finished = true,
            xpEarned = xpEarned,
            scorePercent = scorePercent,
            coinsEarned = coinsEarned,
        )
        _quizSession.value = completed

        val catAnswered = mutableMapOf<String, Int>()
        val catCorrect = mutableMapOf<String, Int>()
        val wrongIds = mutableListOf<String>()
        val rightIds = mutableListOf<String>()
        session.questions.forEach { q ->
            catAnswered[q.categoryId] = (catAnswered[q.categoryId] ?: 0) + 1
            val chosen = session.answers[q.id]
            if (chosen == q.correctIndex) {
                catCorrect[q.categoryId] = (catCorrect[q.categoryId] ?: 0) + 1
                rightIds.add(q.id)
            } else {
                wrongIds.add(q.id)
            }
        }

        viewModelScope.launch {
            repository.recordQuizCompletion(
                userId = currentUserId,
                categoryId = session.categoryId,
                difficulty = session.difficulty,
                mode = session.mode,
                totalQuestions = total,
                correctCount = correct,
                scorePercent = scorePercent,
                xpEarned = xpEarned,
                coinsEarned = coinsEarned,
                categoryAnsweredDelta = catAnswered,
                categoryCorrectDelta = catCorrect,
                newlyWrongIds = wrongIds,
                newlyRightIds = rightIds,
                displayName = displayName,
            ).onFailure {
                emitMessage("Sonuç buluta kaydedilemedi, bağlantını kontrol et.")
            }
        }
    }

    fun toggleFactBookmark(fact: FactCard, currentlySaved: Boolean) {
        viewModelScope.launch {
            repository.toggleBookmark(
                userId = currentUserId,
                docId = fact.id,
                kind = BookmarkKind.FACT,
                sourceId = fact.id,
                title = fact.title,
                summary = fact.shortSummary,
                categoryId = fact.categoryId,
                currentlySaved = currentlySaved,
            ).onSuccess { saved ->
                emitMessage(if (saved) "Bilgi kaydedildi." else "Kayıtlardan kaldırıldı.")
            }.onFailure {
                emitMessage("İşlem tamamlanamadı. Lütfen tekrar dene.")
            }
        }
    }

    fun toggleQuestionBookmark(question: TriviaQuestion, currentlySaved: Boolean) {
        val correctText = question.options.getOrNull(question.correctIndex).orEmpty()
        viewModelScope.launch {
            repository.toggleBookmark(
                userId = currentUserId,
                docId = question.id,
                kind = BookmarkKind.QUESTION,
                sourceId = question.id,
                title = question.prompt.take(115),
                summary = "Cevap: $correctText — ${question.explanation}".take(790),
                categoryId = question.categoryId,
                currentlySaved = currentlySaved,
            ).onSuccess { saved ->
                emitMessage(if (saved) "Soru notlara eklendi." else "Soru kayıtlardan çıkarıldı.")
            }.onFailure {
                emitMessage("İşlem tamamlanamadı. Lütfen tekrar dene.")
            }
        }
    }

    fun saveCustomNote(
        existingId: String?,
        title: String,
        summary: String,
        categoryId: String,
    ) {
        viewModelScope.launch {
            repository.saveCustomNote(
                userId = currentUserId,
                existingId = existingId,
                title = title,
                summary = summary,
                categoryId = categoryId,
            ).onSuccess {
                emitMessage(if (existingId == null) "Bilgi notu eklendi." else "Bilgi notu güncellendi.")
            }.onFailure { err ->
                emitMessage(err.message ?: "Not kaydedilemedi.")
            }
        }
    }

    fun deleteBookmark(bookmarkId: String) {
        viewModelScope.launch {
            repository.deleteBookmark(currentUserId, bookmarkId)
                .onSuccess { emitMessage("Kayıt silindi.") }
                .onFailure { emitMessage("Kayıt silinemedi.") }
        }
    }

    private fun emitMessage(message: String) {
        _events.tryEmit(message)
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }

    private companion object {
        const val TAG = "KnowledgeVM"
        const val STOP_TIMEOUT_MS = 5000L
        const val SECONDS_PER_TIMED_Q = 15
    }
}
