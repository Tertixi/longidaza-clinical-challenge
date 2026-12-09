package com.example.longidazaquiz.model

enum class QuizPhase { WELCOME, QUESTION, FEEDBACK, RESULT }
enum class AnswerResult { CORRECT, WRONG }
enum class QuizMode(val title: String, val questionCount: Int, val seconds: Int) {
    DAILY("Задание дня", 5, 20),
    QUICK("Быстрая практика", 5, 20),
    FULL("Полный раунд", 10, 20),
    SPRINT("Спринт", 5, 12),
    RELAXED("Спокойный режим", 10, 0),
    MISTAKES("Повтор ошибок", 10, 20),
    TOPIC("Тематический раунд", 10, 20)
}
data class Question(
    val id: Int,
    val category: String,
    val text: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)
data class TopicStats(val attempts: Int = 0, val correct: Int = 0)
data class RoundHistory(
    val timestamp: Long,
    val mode: String,
    val score: Int,
    val correct: Int,
    val total: Int,
    val bestStreak: Int
)
data class QuizUiState(
    val phase: QuizPhase = QuizPhase.WELCOME,
    val questions: List<Question> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOption: Int? = null,
    val answerResult: AnswerResult? = null,
    val score: Int = 0,
    val correctAnswers: Int = 0,
    val streak: Int = 0,
    val roundBestStreak: Int = 0,
    val remainingMillis: Long = 20_000L,
    val questionDurationMillis: Long = 20_000L,
    val totalQuestions: Int = 10,
    val showExplanation: Boolean = false,
    val isTimerRunning: Boolean = false,
    val mode: QuizMode = QuizMode.FULL,
    val topic: String? = null,
    val eliminatedOptions: Set<Int> = emptySet(),
    val hintUsed: Boolean = false,
    val totalScore: Int = 0,
    val totalAnswered: Int = 0,
    val totalCorrect: Int = 0,
    val completedRounds: Int = 0,
    val bestStreak: Int = 0,
    val wrongQuestionIds: Set<Int> = emptySet(),
    val topicStats: Map<String, TopicStats> = emptyMap(),
    val history: List<RoundHistory> = emptyList(),
    val message: String? = null
) {
    val currentQuestion: Question?
        get() = questions.getOrNull(currentIndex)
    val progress: Float
        get() = if (totalQuestions > 0) (currentIndex.toFloat() / totalQuestions).coerceIn(0f, 1f) else 0f
    val accuracy: Int
        get() = if (totalAnswered > 0) (totalCorrect * 100f / totalAnswered).toInt() else 0
    val isFinished: Boolean
        get() = phase == QuizPhase.RESULT
}
