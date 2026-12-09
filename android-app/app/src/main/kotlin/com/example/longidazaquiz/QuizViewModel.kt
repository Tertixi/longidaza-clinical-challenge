package com.example.longidazaquiz

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.longidazaquiz.data.QuizData
import com.example.longidazaquiz.model.AnswerResult
import com.example.longidazaquiz.model.QuizMode
import com.example.longidazaquiz.model.QuizPhase
import com.example.longidazaquiz.model.QuizUiState
import com.example.longidazaquiz.model.RoundHistory
import com.example.longidazaquiz.model.TopicStats
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class QuizViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val PREFS = "longidaza_quiz_v2"
        private const val TIMER_STEP = 100L
        private const val BASE_POINTS = 100
        private const val SPEED_BONUS_PER_SECOND = 5
        private const val STREAK_BONUS = 20
    }

    private val preferences = application.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val _uiState = MutableStateFlow(loadStats())
    val uiState = _uiState.asStateFlow()
    private var timerJob: Job? = null
    private var lastMode: QuizMode = QuizMode.FULL
    private var lastTopic: String? = null

    private fun loadStats(): QuizUiState {
        val history = preferences.getString("history", "").orEmpty()
            .lineSequence()
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val p = line.split("|")
                if (p.size != 6) null else runCatching {
                    RoundHistory(p[0].toLong(), p[1], p[2].toInt(), p[3].toInt(), p[4].toInt(), p[5].toInt())
                }.getOrNull()
            }.take(20).toList()

        val topicStats = preferences.getString("topics", "").orEmpty()
            .lineSequence()
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val p = line.split("|")
                if (p.size != 3) null else runCatching {
                    p[0] to TopicStats(p[1].toInt(), p[2].toInt())
                }.getOrNull()
            }.toMap()

        val wrongIds = preferences.getString("wrong_ids", "").orEmpty()
            .split(",").mapNotNull { it.toIntOrNull() }.toSet()

        return QuizUiState(
            totalScore = preferences.getInt("total_score", 0),
            totalAnswered = preferences.getInt("total_answered", 0),
            totalCorrect = preferences.getInt("total_correct", 0),
            completedRounds = preferences.getInt("rounds", 0),
            bestStreak = preferences.getInt("best_streak", 0),
            history = history,
            topicStats = topicStats,
            wrongQuestionIds = wrongIds
        )
    }

    private fun persist(state: QuizUiState) {
        val historyText = state.history.joinToString("\n") {
            listOf(it.timestamp.toString(), it.mode, it.score.toString(), it.correct.toString(),
                it.total.toString(), it.bestStreak.toString()).joinToString("|")
        }
        val topicsText = state.topicStats.entries.joinToString("\n") { entry ->
            entry.key + "|" + entry.value.attempts + "|" + entry.value.correct
        }
        preferences.edit()
            .putInt("total_score", state.totalScore)
            .putInt("total_answered", state.totalAnswered)
            .putInt("total_correct", state.totalCorrect)
            .putInt("rounds", state.completedRounds)
            .putInt("best_streak", state.bestStreak)
            .putString("history", historyText)
            .putString("topics", topicsText)
            .putString("wrong_ids", state.wrongQuestionIds.joinToString(","))
            .apply()
    }

    fun startQuiz(mode: QuizMode, topic: String? = null) {
        timerJob?.cancel()
        lastMode = mode
        lastTopic = topic

        var source = QuizData.questions
        when (mode) {
            QuizMode.MISTAKES -> source = source.filter { it.id in _uiState.value.wrongQuestionIds }
            QuizMode.TOPIC -> source = source.filter { it.category == topic }
            else -> Unit
        }

        if (source.isEmpty()) {
            _uiState.update {
                it.copy(message = if (mode == QuizMode.MISTAKES)
                    "Пока нет ошибок для повторения. Сначала пройди раунд."
                else "Для этой темы пока нет вопросов.")
            }
            return
        }

        val count = when (mode) {
            QuizMode.DAILY, QuizMode.QUICK, QuizMode.SPRINT -> 5
            QuizMode.MISTAKES, QuizMode.TOPIC -> source.size
            QuizMode.FULL, QuizMode.RELAXED -> 10
        }.coerceAtMost(source.size)

        val shuffled = source.shuffled().take(count)
        val duration = mode.seconds * 1000L

        _uiState.update { old ->
            old.copy(
                phase = QuizPhase.QUESTION,
                questions = shuffled,
                currentIndex = 0,
                selectedOption = null,
                answerResult = null,
                score = 0,
                correctAnswers = 0,
                streak = 0,
                roundBestStreak = 0,
                remainingMillis = duration,
                questionDurationMillis = duration,
                totalQuestions = shuffled.size,
                showExplanation = false,
                eliminatedOptions = emptySet(),
                hintUsed = false,
                isTimerRunning = duration > 0L,
                mode = mode,
                topic = topic,
                message = null
            )
        }
        if (duration > 0L) startTimer()
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(TIMER_STEP)
                val current = _uiState.value
                if (current.phase != QuizPhase.QUESTION || !current.isTimerRunning) break
                val nextTime = (current.remainingMillis - TIMER_STEP).coerceAtLeast(0L)
                _uiState.update { state ->
                    if (state.phase == QuizPhase.QUESTION && state.isTimerRunning)
                        state.copy(remainingMillis = nextTime)
                    else state
                }
                if (nextTime == 0L) {
                    onTimeout()
                    break
                }
            }
        }
    }

    fun selectAnswer(index: Int) {
        val current = _uiState.value
        if (current.phase != QuizPhase.QUESTION || current.answerResult != null) return
        val question = current.currentQuestion ?: return
        if (index !in question.options.indices) return
        timerJob?.cancel()

        val isCorrect = index == question.correctIndex
        val newStreak = if (isCorrect) current.streak + 1 else 0
        val speedBonus = if (current.questionDurationMillis > 0L)
            (current.remainingMillis.coerceAtLeast(0L) / 1000L).toInt() * SPEED_BONUS_PER_SECOND
        else 0
        val earned = if (isCorrect) BASE_POINTS + speedBonus + newStreak * STREAK_BONUS else 0
        val oldTopic = current.topicStats[question.category] ?: TopicStats()
        val newTopic = oldTopic.copy(
            attempts = oldTopic.attempts + 1,
            correct = oldTopic.correct + if (isCorrect) 1 else 0
        )
        val newWrongIds = if (isCorrect) current.wrongQuestionIds - question.id
            else current.wrongQuestionIds + question.id

        val updated = current.copy(
            phase = QuizPhase.FEEDBACK,
            selectedOption = index,
            answerResult = if (isCorrect) AnswerResult.CORRECT else AnswerResult.WRONG,
            score = current.score + earned,
            correctAnswers = current.correctAnswers + if (isCorrect) 1 else 0,
            streak = newStreak,
            roundBestStreak = maxOf(current.roundBestStreak, newStreak),
            totalScore = current.totalScore + earned,
            totalAnswered = current.totalAnswered + 1,
            totalCorrect = current.totalCorrect + if (isCorrect) 1 else 0,
            topicStats = current.topicStats + (question.category to newTopic),
            wrongQuestionIds = newWrongIds,
            isTimerRunning = false,
            showExplanation = true
        )
        _uiState.value = updated
        persist(updated)
    }

    private fun onTimeout() {
        val current = _uiState.value
        if (current.phase != QuizPhase.QUESTION || current.answerResult != null) return
        timerJob?.cancel()
        val question = current.currentQuestion ?: return
        val oldTopic = current.topicStats[question.category] ?: TopicStats()
        val updated = current.copy(
            phase = QuizPhase.FEEDBACK,
            selectedOption = null,
            answerResult = AnswerResult.WRONG,
            streak = 0,
            remainingMillis = 0L,
            isTimerRunning = false,
            showExplanation = true,
            totalAnswered = current.totalAnswered + 1,
            topicStats = current.topicStats + (question.category to oldTopic.copy(attempts = oldTopic.attempts + 1)),
            wrongQuestionIds = current.wrongQuestionIds + question.id
        )
        _uiState.value = updated
        persist(updated)
    }

    fun nextQuestion() {
        timerJob?.cancel()
        val current = _uiState.value
        if (current.phase != QuizPhase.FEEDBACK) return
        val nextIndex = current.currentIndex + 1
        if (nextIndex >= current.questions.size) {
            val entry = RoundHistory(
                timestamp = System.currentTimeMillis(),
                mode = current.mode.title,
                score = current.score,
                correct = current.correctAnswers,
                total = current.totalQuestions,
                bestStreak = current.roundBestStreak
            )
            val updated = current.copy(
                phase = QuizPhase.RESULT,
                isTimerRunning = false,
                completedRounds = current.completedRounds + 1,
                bestStreak = maxOf(current.bestStreak, current.roundBestStreak),
                history = (listOf(entry) + current.history).take(20)
            )
            _uiState.value = updated
            persist(updated)
            return
        }

        val duration = current.mode.seconds * 1000L
        _uiState.update {
            it.copy(
                phase = QuizPhase.QUESTION,
                currentIndex = nextIndex,
                selectedOption = null,
                answerResult = null,
                showExplanation = false,
                eliminatedOptions = emptySet(),
                hintUsed = false,
                remainingMillis = duration,
                questionDurationMillis = duration,
                isTimerRunning = duration > 0L
            )
        }
        if (duration > 0L) startTimer()
    }

    fun useFiftyFifty() {
        val current = _uiState.value
        if (current.phase != QuizPhase.QUESTION || current.hintUsed) return
        val question = current.currentQuestion ?: return
        val eliminated = question.options.indices
            .filter { it != question.correctIndex }
            .shuffled()
            .take(2)
            .toSet()
        _uiState.update {
            if (it.phase == QuizPhase.QUESTION && !it.hintUsed) {
                it.copy(hintUsed = true, eliminatedOptions = eliminated)
            } else it
        }
    }

    fun restart() = startQuiz(lastMode, lastTopic)

    fun pauseTimer() {
        timerJob?.cancel()
        timerJob = null
        _uiState.update { it.copy(isTimerRunning = false) }
    }

    fun resumeTimer() {
        val current = _uiState.value
        if (current.phase == QuizPhase.QUESTION && !current.isTimerRunning &&
            current.remainingMillis > 0L && current.mode.seconds > 0) {
            _uiState.update { it.copy(isTimerRunning = true) }
            startTimer()
        }
    }

    fun resetProgress() {
        timerJob?.cancel()
        val current = _uiState.value
        val updated = current.copy(
            totalScore = 0,
            totalAnswered = 0,
            totalCorrect = 0,
            completedRounds = 0,
            bestStreak = 0,
            history = emptyList(),
            topicStats = emptyMap(),
            wrongQuestionIds = emptySet(),
            message = "Локальная статистика сброшена."
        )
        _uiState.value = updated
        persist(updated)
    }

    fun reloadQuestions() {
        timerJob?.cancel()
        _uiState.update {
            it.copy(
                phase = QuizPhase.WELCOME,
                questions = QuizData.questions,
                totalQuestions = QuizData.questions.size,
                message = null,
                isTimerRunning = false
            )
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}
