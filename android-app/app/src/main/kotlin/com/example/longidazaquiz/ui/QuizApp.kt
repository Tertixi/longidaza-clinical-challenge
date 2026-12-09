package com.example.longidazaquiz.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.longidazaquiz.QuizViewModel
import com.example.longidazaquiz.data.QuizData
import com.example.longidazaquiz.model.AnswerResult
import com.example.longidazaquiz.model.QuizMode
import com.example.longidazaquiz.model.QuizPhase
import com.example.longidazaquiz.model.QuizUiState
import com.example.longidazaquiz.model.RoundHistory
import com.example.longidazaquiz.model.TopicStats
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Bg = Color(0xFF0B1220)
private val Panel = Color(0xFF151E32)
private val Panel2 = Color(0xFF1D2941)
private val Teal = Color(0xFF4FD1C5)
private val TealLight = Color(0xFF9AF0E5)
private val Violet = Color(0xFF9B8CFF)
private val Amber = Color(0xFFF6AD55)
private val Green = Color(0xFF38A169)
private val Red = Color(0xFFE53E3E)
private val Ink = Color(0xFFF7FAFC)
private val Muted = Color(0xFFA0AEC0)

private enum class AppTab(val title: String, val symbol: String) {
    HOME("Обзор", "⌂"),
    PRACTICE("Практика", "◈"),
    PROGRESS("Прогресс", "▤"),
    PROFILE("Профиль", "◎"),
    WORLD("Мир", "⚔")
}

private val topicList = listOf(
    "Состав", "Формы", "Механизм", "Показания",
    "Безопасность", "Применение", "Хранение"
)

@Composable
fun QuizApp(quizViewModel: QuizViewModel = viewModel()) {
    val state by quizViewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableStateOf(AppTab.HOME) }
    var hapticsEnabled by remember { mutableStateOf(true) }
    var reducedMotion by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> quizViewModel.pauseTimer()
                Lifecycle.Event.ON_START -> quizViewModel.resumeTimer()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.answerResult, state.currentIndex) {
        if (state.answerResult != null && hapticsEnabled) {
            haptic.performHapticFeedback(
                if (state.answerResult == AnswerResult.CORRECT) {
                    HapticFeedbackType.TextHandleMove
                } else {
                    HapticFeedbackType.LongPress
                }
            )
        }
    }

    BackHandler(enabled = state.phase == QuizPhase.RESULT) {
        quizViewModel.reloadQuestions()
        selectedTab = AppTab.HOME
    }
    BackHandler(enabled = state.phase == QuizPhase.WELCOME && selectedTab != AppTab.HOME) {
        selectedTab = AppTab.HOME
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Teal,
            onPrimary = Bg,
            secondary = Amber,
            background = Bg,
            onBackground = Ink,
            surface = Panel,
            onSurface = Ink,
            error = Red
        )
    ) {
        Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Bg,
            bottomBar = {
                if (state.phase == QuizPhase.WELCOME) {
                    NavigationBar(containerColor = Color(0xFF0F192B)) {
                        AppTab.values().forEach { tab ->
                            NavigationBarItem(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                icon = { Text(tab.symbol, fontSize = 20.sp) },
                                label = { Text(tab.title, fontSize = 10.sp) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = TealLight,
                                    selectedTextColor = TealLight,
                                    indicatorColor = Teal.copy(alpha = 0.16f),
                                    unselectedIconColor = Muted,
                                    unselectedTextColor = Muted
                                )
                            )
                        }
                    }
                }
            }
        ) { padding ->
            when (state.phase) {
                QuizPhase.QUESTION, QuizPhase.FEEDBACK -> QuestionScreen(
                    state = state,
                    modifier = Modifier.padding(padding),
                    onAnswer = quizViewModel::selectAnswer,
                    onHint = quizViewModel::useFiftyFifty,
                    onNext = quizViewModel::nextQuestion,
                    onExit = {
                        quizViewModel.reloadQuestions()
                        selectedTab = AppTab.HOME
                    }
                )
                QuizPhase.RESULT -> ResultScreen(
                    state = state,
                    modifier = Modifier.padding(padding),
                    onRestart = quizViewModel::restart,
                    onHome = {
                        quizViewModel.reloadQuestions()
                        selectedTab = AppTab.HOME
                    }
                )
                QuizPhase.WELCOME -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        AppHeader()
                        when (selectedTab) {
                            AppTab.HOME -> HomeScreen(
                                state = state,
                                onStart = quizViewModel::startQuiz,
                                onTopic = { quizViewModel.startQuiz(QuizMode.TOPIC, it) }
                            )
                            AppTab.PRACTICE -> PracticeScreen(
                                state = state,
                                onStart = quizViewModel::startQuiz,
                                onTopic = { quizViewModel.startQuiz(QuizMode.TOPIC, it) }
                            )
                            AppTab.PROGRESS -> ProgressScreen(state)
                            AppTab.PROFILE -> ProfileScreen(
                                state = state,
                                hapticsEnabled = hapticsEnabled,
                                reducedMotion = reducedMotion,
                                onHapticsChange = { hapticsEnabled = it },
                                onMotionChange = { reducedMotion = it },
                                onReset = { showResetDialog = true }
                            )
                            AppTab.WORLD -> WorldScreen()
                        }
                    }
                }
            }
        }
        if (state.phase == QuizPhase.FEEDBACK && state.answerResult == AnswerResult.CORRECT) {
            ConfettiOverlay(trigger = state.currentIndex)
        }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Сбросить статистику?") },
            text = { Text("Будут удалены локальные результаты, история, ошибки и достижения на этом устройстве.") },
            confirmButton = {
                TextButton(onClick = {
                    quizViewModel.resetProgress()
                    showResetDialog = false
                    selectedTab = AppTab.HOME
                }) { Text("Сбросить", color = Red) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Отмена") }
            },
            containerColor = Panel
        )
    }
}

@Composable
private fun AppHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(TealLight, Teal))),
            contentAlignment = Alignment.Center
        ) {
            Text("L+", color = Bg, fontSize = 18.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text("LONGIDAZA QUIZ", color = Ink, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 1.4.sp)
            Text("НАУЧНЫЙ ТРЕНАЖЁР", color = Muted, fontSize = 9.sp, letterSpacing = 1.sp)
        }
        Surface(shape = CircleShape, color = Teal.copy(alpha = 0.12f), border = BorderStroke(1.dp, Teal.copy(alpha = 0.3f))) {
            Text("ГОСТЬ", modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), color = TealLight, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun HomeScreen(
    state: QuizUiState,
    onStart: (QuizMode, String?) -> Unit,
    onTopic: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 5.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(25.dp),
            color = Panel2,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(Color(0xFF283E5A), Color(0xFF202A43), Color(0xFF443A61))))
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Label("ОБРАЗОВАТЕЛЬНЫЙ ИНТЕРАКТИВ")
                    Spacer(Modifier.height(9.dp))
                    Text("Знания об инструкции.", color = Ink, fontSize = 24.sp, lineHeight = 29.sp, fontWeight = FontWeight.ExtraBold)
                    Text("В игровом формате.", color = TealLight, fontSize = 23.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(8.dp))
                    Text("10 вопросов · 20 секунд · разбор ответов", color = Muted, fontSize = 11.sp)
                    Spacer(Modifier.height(16.dp))
                    Premium3DButton(
                        text = "Начать полный раунд  →",
                        onClick = { onStart(QuizMode.FULL, null) },
                        topColor = TealLight,
                        bottomColor = Teal
                    )
                }
                Spacer(Modifier.width(10.dp))
                ProgressRing(state.accuracy, state.totalAnswered > 0, modifier = Modifier.size(104.dp))
            }
        }

        Spacer(Modifier.height(17.dp))
        SectionHeader("Твоя статистика", "Только реальные результаты на устройстве")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Очки", state.totalScore.toString(), "✦", Modifier.weight(1f))
            StatTile("Верно", state.totalCorrect.toString(), "✓", Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Лучшая серия", state.bestStreak.toString(), "🔥", Modifier.weight(1f))
            StatTile("Раунды", state.completedRounds.toString(), "▣", Modifier.weight(1f))
        }

        Spacer(Modifier.height(18.dp))
        SectionHeader("Ежедневный челлендж", "Короткий учебный ритуал")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(19.dp),
            color = Panel,
            border = BorderStroke(1.dp, Teal.copy(alpha = 0.22f))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("☀", color = Amber, fontSize = 29.sp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("5 вопросов на сегодня", color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Проверь основные факты и пояснения.", color = Muted, fontSize = 10.sp)
                }
                Button(
                    onClick = { onStart(QuizMode.DAILY, null) },
                    contentPadding = PaddingValues(horizontal = 13.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Teal, contentColor = Bg),
                    shape = RoundedCornerShape(13.dp)
                ) { Text("Играть", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
            }
        }

        Spacer(Modifier.height(18.dp))
        SectionHeader("Режимы игры", "Выбери удобный формат")
        ModeTile("⚡", "Быстрая практика", "5 вопросов · 20 секунд", Modifier.fillMaxWidth()) { onStart(QuizMode.QUICK, null) }
        ModeTile("⏱", "Спринт", "5 вопросов · 12 секунд", Modifier.fillMaxWidth()) { onStart(QuizMode.SPRINT, null) }
        ModeTile("☾", "Спокойный режим", "10 вопросов · без таймера", Modifier.fillMaxWidth()) { onStart(QuizMode.RELAXED, null) }
        ModeTile("↻", "Повтор ошибок", state.wrongQuestionIds.size.toString() + " вопросов для повторения", Modifier.fillMaxWidth()) { onStart(QuizMode.MISTAKES, null) }

        Spacer(Modifier.height(18.dp))
        SectionHeader("Категории", "Тематические мини-раунды")
        topicList.forEach { topic ->
            val count = QuizData.questions.count { it.category == topic }
            TopicRow(topic, count) { onTopic(topic) }
        }
        Spacer(Modifier.height(18.dp))
        SectionHeader("Достижения", "Открываются за реальные результаты")
        AchievementRow(state)
        Disclaimer()
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PracticeScreen(
    state: QuizUiState,
    onStart: (QuizMode, String?) -> Unit,
    onTopic: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 7.dp)
    ) {
        Label("ТРЕНИРОВКА")
        Text("Практика и категории", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
        Text("Выбери формат или тему, которую хочешь повторить.", color = Muted, fontSize = 11.sp)
        Spacer(Modifier.height(16.dp))
        ModeTile("⚡", "Быстрая практика", "5 вопросов · 20 секунд", Modifier.fillMaxWidth()) { onStart(QuizMode.QUICK, null) }
        ModeTile("⏱", "Спринт", "5 вопросов · 12 секунд", Modifier.fillMaxWidth()) { onStart(QuizMode.SPRINT, null) }
        ModeTile("☾", "Спокойный режим", "10 вопросов · без таймера", Modifier.fillMaxWidth()) { onStart(QuizMode.RELAXED, null) }
        ModeTile("↻", "Работа над ошибками", state.wrongQuestionIds.size.toString() + " вопросов", Modifier.fillMaxWidth()) { onStart(QuizMode.MISTAKES, null) }
        Spacer(Modifier.height(17.dp))
        SectionHeader("Категории", "Каждая тема запускается отдельным раундом")
        topicList.forEach { topic ->
            TopicRow(topic, QuizData.questions.count { it.category == topic }) { onTopic(topic) }
        }
        Spacer(Modifier.height(15.dp))
        Surface(shape = RoundedCornerShape(18.dp), color = Panel, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))) {
            Column(Modifier.padding(16.dp)) {
                Text("Пояснение после ответа", color = TealLight, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("После каждого выбора показывается разбор формулировки. Используй его для повторения, а не для самостоятельного выбора лечения.", color = Muted, fontSize = 10.sp, lineHeight = 16.sp)
            }
        }
        Disclaimer()
        Spacer(Modifier.height(22.dp))
    }
}

@Composable
private fun ProgressScreen(state: QuizUiState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 7.dp)
    ) {
        Label("ТВОЯ ТРАЕКТОРИЯ")
        Text("Мой прогресс", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Точность", if (state.totalAnswered > 0) state.accuracy.toString() + "%" else "—", "◎", Modifier.weight(1f))
            StatTile("Раунды", state.completedRounds.toString(), "▣", Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Очки", state.totalScore.toString(), "✦", Modifier.weight(1f))
            StatTile("Лучшая серия", state.bestStreak.toString(), "🔥", Modifier.weight(1f))
        }
        Spacer(Modifier.height(17.dp))
        SectionHeader("Точность по темам", "Локальная статистика ответов")
        Surface(shape = RoundedCornerShape(18.dp), color = Panel) {
            Column(Modifier.padding(15.dp)) {
                topicList.forEach { topic ->
                    val stats = state.topicStats[topic] ?: TopicStats()
                    val pct = if (stats.attempts > 0) stats.correct.toFloat() / stats.attempts else 0f
                    Column(Modifier.padding(vertical = 7.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(topic, color = Ink, fontSize = 11.sp, modifier = Modifier.weight(1f))
                            Text(if (stats.attempts > 0) (pct * 100).toInt().toString() + "%" else "—", color = TealLight, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = pct,
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                            color = Teal,
                            trackColor = Panel2
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(17.dp))
        SectionHeader("Достижения", "Прогресс без фиктивной валюты")
        AchievementRow(state)
        Spacer(Modifier.height(17.dp))
        SectionHeader("История раундов", "Последние завершённые прохождения")
        if (state.history.isEmpty()) {
            EmptyCard("История пока пуста. Первый завершённый раунд появится здесь.")
        } else {
            state.history.forEachIndexed { index, item -> HistoryRow(index + 1, item) }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun ProfileScreen(
    state: QuizUiState,
    hapticsEnabled: Boolean,
    reducedMotion: Boolean,
    onHapticsChange: (Boolean) -> Unit,
    onMotionChange: (Boolean) -> Unit,
    onReset: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 7.dp)
    ) {
        Label("ЛИЧНОЕ ПРОСТРАНСТВО")
        Text("Профиль и настройки", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(15.dp))
        Surface(shape = RoundedCornerShape(20.dp), color = Panel, border = BorderStroke(1.dp, Teal.copy(alpha = 0.2f))) {
            Row(Modifier.fillMaxWidth().padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(52.dp).clip(RoundedCornerShape(17.dp)).background(Teal), contentAlignment = Alignment.Center) {
                    Text("L+", color = Bg, fontWeight = FontWeight.Black, fontSize = 20.sp)
                }
                Spacer(Modifier.width(13.dp))
                Column {
                    Text("Гостевой профиль", color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Пройдено раундов: " + state.completedRounds, color = Muted, fontSize = 10.sp)
                    Text("Точность: " + if (state.totalAnswered > 0) state.accuracy.toString() + "%" else "—", color = Muted, fontSize = 10.sp)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Surface(shape = RoundedCornerShape(18.dp), color = Panel) {
            Column(Modifier.padding(16.dp)) {
                Text("Настройки интерфейса", color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                SettingRow("Тактильный отклик", hapticsEnabled, onHapticsChange)
                SettingRow("Уменьшить анимации", reducedMotion, onMotionChange)
            }
        }
        Spacer(Modifier.height(12.dp))
        Surface(shape = RoundedCornerShape(18.dp), color = Panel) {
            Column(Modifier.padding(16.dp)) {
                Text("О тренажёре", color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.height(7.dp))
                Text("Образовательный квиз по официальной инструкции. Прогресс и история хранятся локально на устройстве. Приложение не запрашивает регистрацию, интернет, доступ к контактам или геолокации.", color = Muted, fontSize = 10.sp, lineHeight = 16.sp)
                Spacer(Modifier.height(8.dp))
                Text("Сведения о возрасте 12–18 лет, способе введения и хранении в вопросах относятся к суппозиториям. Для лиофилизата действует отдельная инструкция.", color = Muted, fontSize = 10.sp, lineHeight = 16.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = onReset,
            modifier = Modifier.fillMaxWidth().height(49.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Red),
            border = BorderStroke(1.dp, Red.copy(alpha = 0.45f))
        ) { Text("Сбросить локальную статистику", fontSize = 11.sp) }
        Disclaimer()
    }
}

@Composable
private fun QuestionScreen(
    state: QuizUiState,
    modifier: Modifier = Modifier,
    onAnswer: (Int) -> Unit,
    onHint: () -> Unit,
    onNext: () -> Unit,
    onExit: () -> Unit
) {
    val question = state.currentQuestion
    if (question == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Вопросы не загружены", color = Ink)
        }
        return
    }
    val progress by animateFloatAsState(
        state.progress,
        spring(dampingRatio = 0.72f, stiffness = 520f),
        label = "quizProgress"
    )
    val shakeOffset = remember(state.currentIndex) { Animatable(0f) }
    var visibleAnswers by remember(state.currentIndex) { mutableIntStateOf(0) }

    LaunchedEffect(state.currentIndex) {
        visibleAnswers = 0
        for (index in question.options.indices) {
            delay(50L)
            visibleAnswers = index + 1
        }
    }

    LaunchedEffect(state.answerResult, state.currentIndex) {
        if (state.answerResult == AnswerResult.WRONG) {
            shakeOffset.snapTo(0f)
            shakeOffset.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 400
                    12f at 80
                    (-9f) at 160
                    7f at 240
                    (-3f) at 320
                    0f at 400
                }
            )
        }
    }
    val timeProgress = if (state.questionDurationMillis > 0L)
        state.remainingMillis.coerceIn(0L, state.questionDurationMillis).toFloat() / state.questionDurationMillis
    else 1f
    val seconds = ((state.remainingMillis + 999L) / 1000L).toInt()
    val timerColor = when {
        seconds <= 5 && state.questionDurationMillis > 0L -> Red
        seconds <= 10 && state.questionDurationMillis > 0L -> Amber
        else -> Teal
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onExit, contentPadding = PaddingValues(horizontal = 6.dp)) {
                Text("← Выйти", color = Muted, fontSize = 10.sp)
            }
            Spacer(Modifier.width(8.dp))
            LinearProgressIndicator(progress = progress, modifier = Modifier.weight(1f).height(6.dp).clip(CircleShape), color = Teal, trackColor = Panel2)
            Spacer(Modifier.width(9.dp))
            Text(state.score.toString(), color = Amber, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }
        Spacer(Modifier.height(13.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Label("ВОПРОС " + (state.currentIndex + 1) + " / " + state.totalQuestions)
                Spacer(Modifier.height(4.dp))
                Text("🔥 Серия: " + state.streak, color = Amber, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            TimerRing(
                seconds = if (state.questionDurationMillis > 0L) seconds.toString() else "∞",
                progress = timeProgress,
                color = timerColor
            )
        }
        Spacer(Modifier.height(17.dp))
        Label(question.category.uppercase(Locale.getDefault()))
        Spacer(Modifier.height(9.dp))
        Text(question.text, color = Ink, fontSize = 23.sp, lineHeight = 29.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(18.dp))

        question.options.forEachIndexed { index, option ->
            val correct = state.phase == QuizPhase.FEEDBACK && index == question.correctIndex
            val wrong = state.phase == QuizPhase.FEEDBACK && index == state.selectedOption && state.answerResult == AnswerResult.WRONG
            val eliminated = index in state.eliminatedOptions && state.phase == QuizPhase.QUESTION
            val targetColor = when {
                correct -> Green.copy(alpha = 0.24f)
                wrong -> Red.copy(alpha = 0.22f)
                eliminated -> Panel.copy(alpha = 0.35f)
                else -> Panel
            }
            val bg by animateColorAsState(targetColor, tween(280), label = "answerColor")
            AnimatedVisibility(
                visible = visibleAnswers > index,
                enter = fadeIn(tween(250)) + slideInVertically(tween(250)) { it / 3 }
            ) {
            val answerScale by animateFloatAsState(
                targetValue = if (correct) 1.035f else 1f,
                animationSpec = spring(dampingRatio = 0.48f, stiffness = 600f),
                label = "answerBounce"
            )
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 9.dp)
                    .heightIn(min = 60.dp)
                    .scale(answerScale)
                    .offset(x = if (wrong) shakeOffset.value.dp else 0.dp)
                    .clickable(
                        enabled = state.phase == QuizPhase.QUESTION &&
                            state.selectedOption == null && !eliminated
                    ) { onAnswer(index) },
                shape = RoundedCornerShape(17.dp),
                color = bg,
                border = BorderStroke(1.dp, when {
                    correct -> Green.copy(alpha = 0.65f)
                    wrong -> Red.copy(alpha = 0.65f)
                    else -> Color.White.copy(alpha = 0.08f)
                })
            ) {
                Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(31.dp).clip(RoundedCornerShape(10.dp)).background(
                            if (correct) Green else if (wrong) Red else Teal.copy(alpha = 0.14f)
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(('A' + index).toString(), color = if (correct || wrong) Color.White else TealLight, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    Spacer(Modifier.width(11.dp))
                    Text(
                        text = if (eliminated) "Вариант исключён подсказкой" else option,
                        modifier = Modifier.weight(1f),
                        color = if (eliminated) Muted.copy(alpha = 0.55f) else Ink,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                    if (correct) Text("✓", color = Green, fontSize = 19.sp, fontWeight = FontWeight.Black)
                    if (wrong) Text("×", color = Red, fontSize = 19.sp, fontWeight = FontWeight.Black)
                }
            }
            }
        }

        if (state.phase == QuizPhase.QUESTION) {
            OutlinedButton(
                onClick = onHint,
                enabled = !state.hintUsed,
                modifier = Modifier.fillMaxWidth().height(45.dp),
                border = BorderStroke(1.dp, Violet.copy(alpha = 0.45f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Violet)
            ) {
                Text(if (state.hintUsed) "Подсказка 50/50 использована" else "✦ Подсказка 50/50", fontSize = 10.sp)
            }
        }

        if (state.showExplanation) {
            Spacer(Modifier.height(12.dp))
            Surface(shape = RoundedCornerShape(18.dp), color = Panel2, border = BorderStroke(1.dp, Teal.copy(alpha = 0.16f))) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        if (state.answerResult == AnswerResult.CORRECT) "✓ Правильно!" else if (state.selectedOption == null) "Время вышло" else "Разбор ответа",
                        color = if (state.answerResult == AnswerResult.CORRECT) Green else Amber,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.height(7.dp))
                    Text(question.explanation, color = Muted, fontSize = 11.sp, lineHeight = 17.sp)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onNext,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(15.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Teal, contentColor = Bg)
                    ) {
                        Text(if (state.currentIndex + 1 >= state.totalQuestions) "Результаты →" else "Далее →", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun ResultScreen(
    state: QuizUiState,
    modifier: Modifier = Modifier,
    onRestart: () -> Unit,
    onHome: () -> Unit
) {
    val context = LocalContext.current
    val score by animateFloatAsState(state.score.toFloat(), tween(800), label = "score")
    val percent = if (state.totalQuestions > 0) state.correctAnswers * 100 / state.totalQuestions else 0
    val grade = when {
        state.correctAnswers <= 4 -> "Стоит перечитать инструкцию"
        state.correctAnswers <= 7 -> "Неплохо, но есть пробелы"
        state.correctAnswers <= 9 -> "Хорошо ориентируешься"
        else -> "Отлично!"
    }
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(14.dp))
        Text("✦", color = Amber, fontSize = 36.sp)
        Label("РАУНД ЗАВЕРШЁН")
        Text("Твой результат", color = Ink, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
        Text(score.toInt().toString(), color = TealLight, fontSize = 58.sp, fontWeight = FontWeight.Black)
        Text("игровых очков", color = Muted, fontSize = 10.sp)
        Spacer(Modifier.height(6.dp))
        Text(grade, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ResultStat(state.correctAnswers.toString() + "/" + state.totalQuestions, "верных ответов", Modifier.weight(1f))
            ResultStat(percent.toString() + "%", "точность", Modifier.weight(1f))
            ResultStat(state.roundBestStreak.toString(), "лучшая серия", Modifier.weight(1f))
        }
        Spacer(Modifier.height(17.dp))
        Button(onClick = onRestart, modifier = Modifier.fillMaxWidth().height(51.dp), colors = ButtonDefaults.buttonColors(containerColor = Teal, contentColor = Bg), shape = RoundedCornerShape(15.dp)) {
            Text("Пройти ещё раз", fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                val text = "Я прошёл образовательный квиз «Лонгидаза: проверь себя»: " +
                    state.correctAnswers + " из " + state.totalQuestions + " правильных ответов и " + state.score + " очков."
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                context.startActivity(Intent.createChooser(intent, "Поделиться результатом"))
            },
            modifier = Modifier.fillMaxWidth().height(49.dp),
            shape = RoundedCornerShape(15.dp)
        ) { Text("Поделиться результатом", fontSize = 11.sp) }
        TextButton(onClick = onHome) { Text("На главную", color = Muted, fontSize = 10.sp) }

        Spacer(Modifier.height(13.dp))
        SectionHeader("Разбор вопросов", "Пояснения к формулировкам инструкции")
        state.questions.forEachIndexed { index, question ->
            Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                shape = RoundedCornerShape(15.dp),
                color = Panel
            ) {
                Column(Modifier.padding(13.dp)) {
                    Text((index + 1).toString() + ". " + question.text, color = Ink, fontSize = 10.sp, fontWeight = FontWeight.Bold, lineHeight = 15.sp)
                    Spacer(Modifier.height(5.dp))
                    Text("Правильный вариант: " + question.options.getOrNull(question.correctIndex).orEmpty(), color = TealLight, fontSize = 9.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(question.explanation, color = Muted, fontSize = 9.sp, lineHeight = 14.sp)
                }
            }
        }
        Disclaimer()
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun TimerRing(seconds: String, progress: Float, color: Color) {
    Box(Modifier.size(74.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawArc(Panel2, -90f, 360f, false, style = Stroke(7.dp.toPx()))
            drawArc(color, -90f, 360f * progress.coerceIn(0f, 1f), false, style = Stroke(7.dp.toPx(), cap = StrokeCap.Round))
        }
        Text(seconds, color = color, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun ProgressRing(value: Int, hasData: Boolean, modifier: Modifier = Modifier) {
    val animated by animateFloatAsState(if (hasData) value / 100f else 0f, tween(700), label = "ring")
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawArc(Color.White.copy(alpha = 0.12f), -90f, 360f, false, style = Stroke(9.dp.toPx()))
            drawArc(Brush.sweepGradient(listOf(Teal, TealLight, Violet)), -90f, 360f * animated, false, style = Stroke(9.dp.toPx(), cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (hasData) value.toString() + "%" else "—", color = Ink, fontSize = 23.sp, fontWeight = FontWeight.Black)
            Text("точность", color = Muted, fontSize = 8.sp)
        }
    }
}

@Composable
private fun StatTile(title: String, value: String, symbol: String, modifier: Modifier = Modifier) {
    Surface(modifier, shape = RoundedCornerShape(17.dp), color = Panel, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.07f))) {
        Column(Modifier.padding(13.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = Muted, fontSize = 9.sp, modifier = Modifier.weight(1f))
                Text(symbol, color = TealLight, fontSize = 15.sp)
            }
            Text(value, color = Ink, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun ResultStat(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(modifier, shape = RoundedCornerShape(15.dp), color = Panel, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.07f))) {
        Column(Modifier.padding(vertical = 13.dp, horizontal = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, color = TealLight, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Text(label, color = Muted, fontSize = 8.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun ModeTile(icon: String, title: String, description: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.padding(bottom = 8.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(17.dp),
        color = Panel,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.07f))
    ) {
        Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(39.dp).clip(RoundedCornerShape(12.dp)).background(Teal.copy(alpha = 0.13f)), contentAlignment = Alignment.Center) {
                Text(icon, fontSize = 18.sp, color = TealLight)
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text(description, color = Muted, fontSize = 9.sp)
            }
            Text("›", color = Teal, fontSize = 22.sp)
        }
    }
}

@Composable
private fun TopicRow(title: String, count: Int, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(bottom = 7.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(15.dp),
        color = Panel
    ) {
        Row(Modifier.padding(horizontal = 13.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(31.dp).clip(RoundedCornerShape(10.dp)).background(Teal.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Text("◈", color = Teal, fontSize = 14.sp)
            }
            Spacer(Modifier.width(10.dp))
            Text(title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.weight(1f))
            Text(count.toString() + " " + when (count) { 1 -> "вопрос"; in 2..4 -> "вопроса"; else -> "вопросов" }, color = Muted, fontSize = 8.sp)
            Spacer(Modifier.width(7.dp))
            Text("›", color = Teal, fontSize = 20.sp)
        }
    }
}

@Composable
private fun AchievementRow(state: QuizUiState) {
    val accuracy = state.accuracy
    val achievements = listOf(
        Triple("🌱", "Первый шаг", state.completedRounds >= 1),
        Triple("🎯", "Точность", state.history.any { it.total > 0 && it.correct * 100 / it.total >= 80 }),
        Triple("⚡", "Серия", state.bestStreak >= 5),
        Triple("🏅", "Без ошибок", state.history.any { it.total > 0 && it.correct == it.total })
    )
    Column {
        achievements.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { item ->
                    Surface(
                        modifier = Modifier.weight(1f).padding(bottom = 8.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = if (item.third) Amber.copy(alpha = 0.12f) else Panel,
                        border = BorderStroke(1.dp, if (item.third) Amber.copy(alpha = 0.38f) else Color.White.copy(alpha = 0.06f))
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(if (item.third) item.first else "🔒", fontSize = 18.sp)
                            Text(item.second, color = Ink, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(if (item.third) "Открыто" else "Ещё впереди", color = Muted, fontSize = 8.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(number: Int, item: RoundHistory) {
    val date = remember(item.timestamp) {
        SimpleDateFormat("d MMM · HH:mm", Locale("ru")).format(Date(item.timestamp))
    }
    Surface(
        modifier = Modifier.fillMaxWidth().padding(bottom = 7.dp),
        shape = RoundedCornerShape(14.dp),
        color = Panel
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(28.dp).clip(RoundedCornerShape(9.dp)).background(Violet.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Text(number.toString(), color = Violet, fontWeight = FontWeight.Bold, fontSize = 10.sp)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(item.mode, color = Ink, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                Text(date + " · " + item.correct + "/" + item.total + " верно", color = Muted, fontSize = 8.sp)
            }
            Text(item.score.toString() + " очк.", color = TealLight, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SettingRow(title: String, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = Ink, fontSize = 10.sp, modifier = Modifier.weight(1f))
        Switch(checked = enabled, onCheckedChange = onChange)
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column(Modifier.padding(bottom = 10.dp)) {
        Text(title, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
        Text(subtitle, color = Muted, fontSize = 9.sp)
    }
}

@Composable
private fun Label(text: String) {
    Text(text, color = TealLight, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
}

@Composable
private fun EmptyCard(text: String) {
    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp), color = Panel) {
        Text(text, color = Muted, modifier = Modifier.padding(18.dp), fontSize = 10.sp)
    }
}

@Composable
private fun Disclaimer() {
    Text(
        "Этот квиз носит образовательный характер и не заменяет консультацию врача. Информация основана на официальной инструкции по применению.",
        color = Muted,
        fontSize = 8.sp,
        lineHeight = 13.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 15.dp)
    )
}


@Composable
private fun ConfettiOverlay(trigger: Int) {
    val progress = remember(trigger) { Animatable(0f) }
    val colors = remember {
        listOf(
            Color(0xFFFFB45C),
            Color(0xFF5BD7CC),
            Color(0xFF9B8CFF),
            Color(0xFF62C68A),
            Color(0xFFFF7B91)
        )
    }
    LaunchedEffect(trigger) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(1050))
    }
    Canvas(Modifier.fillMaxSize()) {
        val p = progress.value
        repeat(34) { index ->
            val seed = (index * 47 + 13) % 97
            val startX = (seed / 97f) * size.width
            val drift = ((index % 5) - 2) * 13f * p
            val fall = ((index * 29) % 83) / 83f * size.height * 0.28f + p * size.height * 0.48f
            val rotationOffset = (index % 3).toFloat()
            val w = 4f + (index % 4) * 1.5f
            val h = 7f + (index % 3) * 2f
            val alpha = (1f - p).coerceIn(0f, 1f)
            val color = colors[index % colors.size].copy(alpha = alpha)
            val x = startX + drift + kotlin.math.sin((p * 7f) + rotationOffset) * 10f
            drawRect(
                color = color,
                topLeft = Offset(x, fall),
                size = Size(w, h)
            )
        }
    }
}
