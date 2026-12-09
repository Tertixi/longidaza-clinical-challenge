package com.example.longidazaquiz.ui

import android.graphics.Paint as AndroidPaint
import android.graphics.RectF
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.withFrameNanos
import com.example.longidazaquiz.game.EntityKind
import com.example.longidazaquiz.game.GameArtAssets
import com.example.longidazaquiz.game.IsoGameWorld
import com.example.longidazaquiz.game.SpriteArchetype
import com.example.longidazaquiz.game.WorldEntitySnapshot
import com.example.longidazaquiz.game.WorldParticle
import com.example.longidazaquiz.game.WorldSnapshot
import com.example.longidazaquiz.game.WorldGameViewModel
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private val CrpgNight = Color(0xFF171522)
private val CrpgPanel = Color(0xFFA8947B)
private val CrpgStone = Color(0xFF7C6A57)
private val CrpgGold = Color(0xFFD4AF37)
private val CrpgGoldLight = Color(0xFFF2D781)
private val CrpgInk = Color(0xFF33281D)
private val CrpgCream = Color(0xFFFFF0D1)
private val CrpgGreen = Color(0xFF4CA13B)
private val CrpgRed = Color(0xFFB63D36)
private val CrpgBlue = Color(0xFF58B8E4)

private enum class WorldRegion(val title: String, val label: String) {
    FOREST("Лесной перевал", "ЛЕС"),
    VILLAGE("Деревня у моста", "ДЕРЕВНЯ")
}

@Composable
fun WorldScreen(
    modifier: Modifier = Modifier,
    gameViewModel: WorldGameViewModel = viewModel()
) {
    val context = LocalContext.current
    val art = remember(context) { GameArtAssets.load(context) }
    val snapshot by gameViewModel.snapshot.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current

    var isResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    var selectedRegion by remember { mutableStateOf(WorldRegion.FOREST) }
    var mapVisible by remember { mutableStateOf(false) }
    var menuVisible by remember { mutableStateOf(false) }
    var infoVisible by remember { mutableStateOf<String?>(null) }
    var hotbarMessage by remember { mutableStateOf("Коснись земли, чтобы пройти к выбранной точке.") }
    val currentSnapshot by rememberUpdatedState(snapshot)
    val mapScale by animateFloatAsState(
        targetValue = if (mapVisible) 1f else 0.96f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "mapOpenScale"
    )

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> isResumed = true
                Lifecycle.Event.ON_STOP, Lifecycle.Event.ON_PAUSE -> isResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(isResumed) {
        if (isResumed) {
            var lastFrame = 0L
            while (true) {
                withFrameNanos { frame ->
                    val delta = if (lastFrame == 0L) 0f
                    else ((frame - lastFrame).coerceAtLeast(0L) / 1_000_000_000f).coerceAtMost(0.05f)
                    lastFrame = frame
                    gameViewModel.frame(delta)
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CrpgNight)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "LONGIDAZA QUEST  ·  PIXEL EXPEDITION",
                    color = CrpgGoldLight,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.1.sp
                )
                Text(
                    selectedRegion.title,
                    color = CrpgCream,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            CrpgChip("УР. " + snapshot.level)
            Spacer(Modifier.width(6.dp))
            CrpgIconButton("☰", "Меню") { menuVisible = true }
        }

        Spacer(Modifier.height(7.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(13.dp),
            color = CrpgStone,
            border = BorderStroke(1.dp, CrpgGold)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CrpgAvatar()
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Медик-исследователь", color = CrpgCream, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("HP", color = Color(0xFFFFE1C0), fontSize = 7.sp, fontWeight = FontWeight.Black)
                        Spacer(Modifier.width(5.dp))
                        LinearProgressIndicator(
                            progress = (snapshot.playerHp / snapshot.playerMaxHp).coerceIn(0f, 1f),
                            modifier = Modifier.weight(1f).height(5.dp).clip(CircleShape),
                            color = if (snapshot.playerHp > 45f) CrpgGreen else CrpgRed,
                            trackColor = Color(0xFF45362B)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            snapshot.playerHp.roundToInt().toString() + "/" + snapshot.playerMaxHp.roundToInt(),
                            color = CrpgCream,
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("XP", color = Color(0xFFFFE1C0), fontSize = 7.sp, fontWeight = FontWeight.Black)
                        Spacer(Modifier.width(5.dp))
                        LinearProgressIndicator(
                            progress = (snapshot.experience.toFloat() / (snapshot.level * 100f)).coerceIn(0f, 1f),
                            modifier = Modifier.weight(1f).height(4.dp).clip(CircleShape),
                            color = CrpgBlue,
                            trackColor = Color(0xFF45362B)
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text("✦ " + snapshot.knowledgeShards, color = CrpgGoldLight, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    Text("⚔ " + snapshot.mobsDefeated, color = CrpgCream, fontSize = 8.sp)
                }
            }
        }

        Spacer(Modifier.height(7.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, CrpgGold, RoundedCornerShape(12.dp))
                .background(Color(0xFF283D2D))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(selectedRegion) {
                        detectTapGestures { point ->
                            val current = currentSnapshot
                            val tileWidth = (size.width / 11.2f).coerceIn(27f, 42f)
                            val tileHeight = tileWidth * 0.52f
                            val centerX = size.width / 2f
                            val centerY = size.height * 0.56f
                            val dx = (point.x - centerX) / (tileWidth / 2f)
                            val dy = (point.y - centerY) / (tileHeight / 2f)
                            val worldX = current.playerX + (dx + dy) / 2f
                            val worldY = current.playerY + (dy - dx) / 2f
                            gameViewModel.moveTo(worldX, worldY)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            hotbarMessage = "Персонаж движется к отмеченной точке."
                        }
                    }
            ) {
                drawCrpgWorld(snapshot, art, selectedRegion)
            }

            // Top-left quest tracker.
            Surface(
                modifier = Modifier.align(Alignment.TopStart).padding(7.dp),
                shape = RoundedCornerShape(8.dp),
                color = Color(0xE51A1820),
                border = BorderStroke(1.dp, CrpgGold.copy(alpha = 0.78f))
            ) {
                Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                    Text("ОСНОВНОЙ КВЕСТ", color = CrpgGoldLight, fontSize = 7.sp, fontWeight = FontWeight.Black)
                    Text(
                        "Собери 5 осколков  ·  " + snapshot.knowledgeShards + "/5",
                        color = CrpgCream,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Circular minimap with entity markers in the lower-right corner.
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(7.dp)
                    .size(75.dp)
                    .clip(CircleShape)
                    .background(Color(0xDD1B1A21))
                    .border(1.5.dp, CrpgGold, CircleShape)
                    .clickable { mapVisible = true }
            ) {
                Canvas(Modifier.fillMaxSize().padding(5.dp)) { drawMinimap(snapshot) }
                Text(
                    "⌕",
                    color = CrpgGoldLight,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(3.dp)
                )
            }

            // Compact event / dialogue bar.
            Surface(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(7.dp),
                shape = RoundedCornerShape(8.dp),
                color = Color(0xE51A1820),
                border = BorderStroke(1.dp, CrpgGold.copy(alpha = 0.65f))
            ) {
                Text(
                    if (snapshot.message.isNotBlank()) snapshot.message else hotbarMessage,
                    color = CrpgCream,
                    fontSize = 8.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                )
            }
        }

        Spacer(Modifier.height(7.dp))

        // Sandstone stone-texture inspired command bar with gold trim.
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(13.dp),
            color = CrpgPanel,
            border = BorderStroke(2.dp, CrpgGold)
        ) {
            Column(Modifier.padding(horizontal = 7.dp, vertical = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "ПАНЕЛЬ ПРИКЛЮЧЕНИЯ",
                        color = CrpgInk,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        selectedRegion.label,
                        color = CrpgInk.copy(alpha = 0.75f),
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Spacer(Modifier.height(5.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    HotbarSlot("✚", "Эликсир", Color(0xFF9B433D), Modifier.weight(1f)) {
                        hotbarMessage = "Эликсир восстановил 35 HP."
                        infoVisible = "potion"
                    }
                    HotbarSlot("✦", "Знания", Color(0xFF478C9B), Modifier.weight(1f)) {
                        infoVisible = "bag"
                    }
                    HotbarSlot("⚔", "Атака", Color(0xFF8A6A3F), Modifier.weight(1f)) {
                        hotbarMessage = "Подойди к Бехолдеру, чтобы начать бой."
                    }
                    HotbarSlot("✧", "Навык", Color(0xFF74619B), Modifier.weight(1f)) {
                        infoVisible = "skills"
                    }
                    HotbarSlot("⌖", "Карта", Color(0xFF557B53), Modifier.weight(1f)) {
                        mapVisible = true
                    }
                    HotbarSlot("▤", "Журнал", Color(0xFF786D58), Modifier.weight(1f)) {
                        infoVisible = "quest"
                    }
                }
            }
        }

        Spacer(Modifier.height(5.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            CrpgWideButton(
                title = "ЛОКАЦИЯ",
                subtitle = if (selectedRegion == WorldRegion.FOREST) "Лес" else "Деревня",
                modifier = Modifier.weight(1f)
            ) {
                selectedRegion = if (selectedRegion == WorldRegion.FOREST) WorldRegion.VILLAGE else WorldRegion.FOREST
                hotbarMessage = if (selectedRegion == WorldRegion.FOREST) "Ты вернулся в лесной перевал." else "Ты прибыл в деревню у моста."
            }
            CrpgWideButton("МИНИКАРТА", "Открыть мир", Modifier.weight(1f)) { mapVisible = true }
            CrpgWideButton("СУМКА", "Предметы", Modifier.weight(1f)) { infoVisible = "bag" }
            CrpgWideButton("ВЫХОД", "Закрыть", Modifier.weight(1f)) { menuVisible = true }
        }
    }

    if (mapVisible) {
        Dialog(onDismissRequest = { mapVisible = false }) {
            Surface(
                modifier = Modifier.fillMaxWidth().scale(mapScale),
                shape = RoundedCornerShape(18.dp),
                color = CrpgPanel,
                border = BorderStroke(2.dp, CrpgGold)
            ) {
                Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("КАРТА МИРА", color = CrpgInk, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 1.3.sp)
                    Text("Туман войны · исследованные территории", color = CrpgInk.copy(alpha = 0.75f), fontSize = 8.sp)
                    Spacer(Modifier.height(9.dp))
                    Canvas(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(10.dp))) {
                        drawMapScreen(snapshot, art, selectedRegion)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MapLegendDot(CrpgGreen, "Союзник")
                        MapLegendDot(CrpgRed, "Враг")
                        MapLegendDot(CrpgGold, "Игрок")
                    }
                    Spacer(Modifier.height(10.dp))
                    CrpgWideButton("ВЕРНУТЬСЯ В ИГРУ", "Закрыть карту", Modifier.fillMaxWidth()) { mapVisible = false }
                }
            }
        }
    }

    if (infoVisible != null) {
        val mode = infoVisible
        AlertDialog(
            onDismissRequest = { infoVisible = null },
            containerColor = CrpgPanel,
            title = {
                Text(
                    when (mode) {
                        "quest" -> "Журнал заданий"
                        "skills" -> "Навыки медика"
                        "potion" -> "Эликсир восстановления"
                        else -> "Сумка персонажа"
                    },
                    color = CrpgInk,
                    fontWeight = FontWeight.Black
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (mode) {
                        "quest" -> {
                            Text("Главное поручение", color = CrpgGreen, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Text("Собери пять осколков знаний, изучи лесной перевал и помоги хранительнице у дороги. Бехолдер — вымышленное игровое существо.", color = CrpgInk, fontSize = 10.sp, lineHeight = 16.sp)
                            Text("Осколки: " + snapshot.knowledgeShards + " / 5", color = CrpgInk, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                            Text("Побеждено существ: " + snapshot.mobsDefeated, color = CrpgInk, fontSize = 9.sp)
                        }
                        "skills" -> {
                            SkillInfo("✚", "Лечебный импульс", "Восстанавливает игровое здоровье персонажа.")
                            SkillInfo("✧", "Свет знаний", "Подсвечивает ближайшие игровые артефакты.")
                            SkillInfo("⚔", "Защитная стойка", "Уменьшает получаемый игровой урон в будущей версии.")
                        }
                        "potion" -> {
                            Text("Игровой предмет", color = CrpgGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("Медицинский набор восстанавливает 35 единиц здоровья игрового персонажа. Он не является настоящим лекарством и не предназначен для применения человеком.", color = CrpgInk, fontSize = 10.sp, lineHeight = 16.sp)
                        }
                        else -> {
                            Text("✦ Осколки знаний: " + snapshot.knowledgeShards, color = CrpgInk, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("Уровень: " + snapshot.level + " · Опыт: " + snapshot.experience, color = CrpgInk, fontSize = 10.sp)
                            Text("Предметы и наборы — вымышленные игровые объекты. Они не связаны с инструкцией к препарату.", color = CrpgInk.copy(alpha = 0.75f), fontSize = 9.sp, lineHeight = 14.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { infoVisible = null }) {
                    Text("Закрыть", color = CrpgGreen, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (menuVisible) {
        AlertDialog(
            onDismissRequest = { menuVisible = false },
            containerColor = CrpgPanel,
            title = { Text("Меню приключения", color = CrpgInk, fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pixel Expedition — автономный одиночный режим.", color = CrpgInk, fontSize = 10.sp)
                    Text("Игровой прогресс сохраняется на этом устройстве. Сетевая MMORPG, PvP и другие игроки в этой версии не реализованы.", color = CrpgInk.copy(alpha = 0.78f), fontSize = 9.sp, lineHeight = 14.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { menuVisible = false }) {
                    Text("Продолжить", color = CrpgGreen, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    gameViewModel.resetWorld()
                    menuVisible = false
                }) {
                    Text("Новая игра", color = CrpgRed)
                }
            }
        )
    }
}

@Composable
private fun CrpgAvatar() {
    Box(
        modifier = Modifier
            .size(37.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(CrpgGoldLight, CrpgStone)))
            .border(1.dp, CrpgGold, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text("⚕", color = CrpgInk, fontSize = 19.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun CrpgChip(value: String) {
    Surface(
        color = CrpgStone,
        shape = RoundedCornerShape(7.dp),
        border = BorderStroke(1.dp, CrpgGold)
    ) {
        Text(value, color = CrpgCream, fontSize = 8.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp))
    }
}

@Composable
private fun CrpgIconButton(symbol: String, description: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.size(36.dp).clickable(onClick = onClick),
        color = CrpgStone,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, CrpgGold)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(symbol, color = CrpgGoldLight, fontSize = 16.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun HotbarSlot(
    icon: String,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF66543D), Color(0xFF3B3027))))
                .border(1.5.dp, CrpgGold, RoundedCornerShape(7.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(icon, color = tint, fontSize = 20.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.height(2.dp))
        Text(label, color = CrpgInk, fontSize = 6.sp, fontWeight = FontWeight.Black, maxLines = 1)
    }
}

@Composable
private fun CrpgWideButton(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.heightIn(min = 40.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = CrpgStone,
        border = BorderStroke(1.dp, CrpgGold)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(title, color = CrpgGoldLight, fontSize = 7.sp, fontWeight = FontWeight.Black)
            Text(subtitle, color = CrpgCream, fontSize = 6.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun MapLegendDot(color: Color, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(4.dp))
        Text(title, color = CrpgInk, fontSize = 7.sp)
    }
}

@Composable
private fun SkillInfo(icon: String, name: String, description: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(icon, fontSize = 17.sp, color = CrpgGold)
        Spacer(Modifier.width(7.dp))
        Column {
            Text(name, color = CrpgInk, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text(description, color = CrpgInk.copy(alpha = 0.75f), fontSize = 8.sp)
        }
    }
}

private data class ProjectedPoint(val point: Offset, val tileWidth: Float)

private fun DrawScope.projectWorld(x: Float, y: Float, state: WorldSnapshot): ProjectedPoint {
    val tileWidth = (size.width / 11.2f).coerceIn(27f, 42f)
    val tileHeight = tileWidth * 0.52f
    val centerX = size.width / 2f
    val centerY = size.height * 0.56f
    val dx = x - state.playerX
    val dy = y - state.playerY
    return ProjectedPoint(
        Offset(centerX + (dx - dy) * tileWidth / 2f, centerY + (dx + dy) * tileHeight / 2f),
        tileWidth
    )
}

private fun DrawScope.drawCrpgWorld(
    state: WorldSnapshot,
    art: GameArtAssets?,
    region: WorldRegion
) {
    drawRect(Color(0xFF1E2B29))
    val native = drawContext.canvas.nativeCanvas
    if (art != null) {
        val save = native.save()
        art.drawBackground(
            native,
            if (region == WorldRegion.FOREST) art.forest else art.village,
            size.width,
            size.height
        )
        native.restoreToCount(save)
    } else {
        drawFallbackTerrain(state)
    }

    // Organic fog mask: unknown isometric cells are covered with an irregular alpha-black contour.
    val tileWidth = (size.width / 11.2f).coerceIn(27f, 42f)
    val tileHeight = tileWidth * 0.52f
    for (y in 0 until IsoGameWorld.MAP_SIZE) {
        for (x in 0 until IsoGameWorld.MAP_SIZE) {
            val index = y * IsoGameWorld.MAP_SIZE + x
            if (index in state.exploredCells) continue
            val projected = projectWorld(x.toFloat(), y.toFloat(), state)
            val p = projected.point
            if (p.x < -tileWidth || p.x > size.width + tileWidth ||
                p.y < -tileHeight || p.y > size.height + tileHeight) continue

            val jitter = ((x * 37 + y * 19) % 7) - 3
            val halfW = tileWidth * (0.53f + jitter * 0.012f)
            val halfH = tileHeight * (0.56f + jitter * 0.009f)
            val path = Path().apply {
                moveTo(p.x, p.y - halfH)
                lineTo(p.x + halfW * 0.72f, p.y - halfH * 0.22f)
                lineTo(p.x + halfW, p.y + halfH * 0.1f)
                lineTo(p.x + halfW * 0.52f, p.y + halfH * 0.78f)
                lineTo(p.x + halfW * 0.06f, p.y + halfH)
                lineTo(p.x - halfW * 0.58f, p.y + halfH * 0.62f)
                lineTo(p.x - halfW, p.y - halfH * 0.05f)
                lineTo(p.x - halfW * 0.63f, p.y - halfH * 0.72f)
                close()
            }
            drawPath(path, Color.Black.copy(alpha = 0.94f))
            // A few uneven protrusions create the ragged map-reveal border.
            if ((x + y) % 3 == 0) {
                drawCircle(Color.Black.copy(alpha = 0.92f), radius = tileWidth * 0.18f, center = Offset(p.x + halfW * 0.76f, p.y + halfH * 0.12f))
            }
        }
    }

    // Ground marker.
    if (state.targetX != null && state.targetY != null) {
        val target = projectWorld(state.targetX, state.targetY, state).point
        drawCircle(CrpgGold, radius = tileWidth * 0.18f, center = target, style = Stroke(width = 2.dp.toPx()))
        drawCircle(CrpgGold.copy(alpha = 0.2f), radius = tileWidth * 0.32f, center = target)
    }

    // Z-sort all dynamic entities by Y and then X to keep near objects in front.
    val objects = state.entities
        .filter { it.kind != EntityKind.KNOWLEDGE_LOOT && it.kind != EntityKind.MEDICAL_LOOT }
        .sortedWith(compareBy<WorldEntitySnapshot> { it.y }.thenBy { it.x })

    objects.forEach { entity ->
        val cell = entity.y.toInt() * IsoGameWorld.MAP_SIZE + entity.x.toInt()
        if (cell !in state.exploredCells) return@forEach
        val projected = projectWorld(entity.x, entity.y, state)
        val p = projected.point

        drawOval(
            color = Color.Black.copy(alpha = 0.42f),
            topLeft = Offset(p.x - projected.tileWidth * 0.24f, p.y - projected.tileWidth * 0.04f),
            size = Size(projected.tileWidth * 0.48f, projected.tileWidth * 0.14f)
        )

        val archetype = entity.spriteArchetype
        if (art != null && archetype != null) {
            art.drawSprite(
                native,
                archetype,
                entity.spriteDirection,
                entity.spriteFrame,
                p.x,
                p.y,
                projected.tileWidth
            )
        } else {
            drawEntityFallback(entity, p, projected.tileWidth)
        }

        if (entity.kind == EntityKind.MOB) {
            val barWidth = projected.tileWidth * 0.58f
            val barY = p.y - projected.tileWidth * 1.52f
            drawRect(Color(0xFF392A2A), Offset(p.x - barWidth / 2f, barY), Size(barWidth, 3.dp.toPx()))
            drawRect(CrpgRed, Offset(p.x - barWidth / 2f, barY), Size(barWidth * entity.healthRatio, 3.dp.toPx()))
            drawContext.canvas.nativeCanvas.drawText(
                "БЕХОЛДЕР",
                p.x,
                barY - 4.dp.toPx(),
                AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.rgb(255, 240, 209)
                    textSize = 7.sp.toPx()
                    textAlign = AndroidPaint.Align.CENTER
                    typeface = android.graphics.Typeface.create("sans-serif-black", android.graphics.Typeface.BOLD)
                }
            )
        }
        if (entity.kind == EntityKind.NPC) {
            drawCircle(CrpgGold, radius = 3.dp.toPx(), center = Offset(p.x, p.y - projected.tileWidth * 1.7f))
        }
    }

    // Loot is sorted separately and placed above the ground but below the player's feet.
    state.entities.filter {
        it.kind == EntityKind.KNOWLEDGE_LOOT || it.kind == EntityKind.MEDICAL_LOOT
    }.sortedWith(compareBy<WorldEntitySnapshot> { it.y }.thenBy { it.x }).forEach { entity ->
        val cell = entity.y.toInt() * IsoGameWorld.MAP_SIZE + entity.x.toInt()
        if (cell !in state.exploredCells) return@forEach
        val projected = projectWorld(entity.x, entity.y, state)
        drawLoot(entity, projected.point, projected.tileWidth, state.worldTime)
    }

    // Player is always drawn last relative to the entities at the same depth.
    val playerProjected = projectWorld(state.playerX, state.playerY, state)
    drawOval(
        color = Color.Black.copy(alpha = 0.45f),
        topLeft = Offset(playerProjected.point.x - playerProjected.tileWidth * 0.28f, playerProjected.point.y - playerProjected.tileWidth * 0.03f),
        size = Size(playerProjected.tileWidth * 0.56f, playerProjected.tileWidth * 0.15f)
    )
    if (art != null) {
        art.drawSprite(
            native,
            SpriteArchetype.MALE_MEDIC,
            state.playerSpriteDirection,
            state.playerSpriteFrame,
            playerProjected.point.x,
            playerProjected.point.y,
            playerProjected.tileWidth
        )
    } else {
        drawPlayerFallback(playerProjected.point, playerProjected.tileWidth, state.worldTime)
    }

    state.particles.forEach { particle ->
        val projected = projectWorld(particle.x, particle.y, state)
        drawParticle(particle, projected.point, projected.tileWidth)
    }
}

private fun DrawScope.drawFallbackTerrain(state: WorldSnapshot) {
    drawRect(Color(0xFF557D45))
    val tileWidth = (size.width / 11.2f).coerceIn(27f, 42f)
    val tileHeight = tileWidth * 0.52f
    for (diagonal in 0 until IsoGameWorld.MAP_SIZE * 2) {
        for (x in 0 until IsoGameWorld.MAP_SIZE) {
            val y = diagonal - x
            if (y !in 0 until IsoGameWorld.MAP_SIZE) continue
            val p = projectWorld(x.toFloat(), y.toFloat(), state).point
            val v = (x * 31 + y * 17 + x * y * 3) % 17
            val path = Path().apply {
                moveTo(p.x, p.y - tileHeight / 2f)
                lineTo(p.x + tileWidth / 2f, p.y)
                lineTo(p.x, p.y + tileHeight / 2f)
                lineTo(p.x - tileWidth / 2f, p.y)
                close()
            }
            drawPath(path, if (v == 4) Color(0xFF8B6B4A) else Color(0xFF4C7A34))
            drawPath(path, Color(0xFF2E4D1F).copy(alpha = 0.24f), style = Stroke(width = 1f))
        }
    }
}

private fun DrawScope.drawEntityFallback(entity: WorldEntitySnapshot, p: Offset, tileWidth: Float) {
    val radius = tileWidth * 0.22f
    drawCircle(if (entity.kind == EntityKind.NPC) CrpgGreen else Color(0xFF8A77A8), radius, p.copy(y = p.y - tileWidth * 0.65f))
    drawCircle(CrpgCream, radius * 0.4f, p.copy(y = p.y - tileWidth * 0.65f))
}

private fun DrawScope.drawPlayerFallback(p: Offset, tileWidth: Float, time: Float) {
    val u = tileWidth / 14f
    val bob = sin(time * 2.8f) * u * 0.5f
    drawRect(Color(0xFF2E8B57), Offset(p.x - u * 4f, p.y - u * 8f + bob), Size(u * 8f, u * 6f))
    drawRect(Color(0xFFE8B68C), Offset(p.x - u * 2.5f, p.y - u * 11f + bob), Size(u * 5f, u * 3.5f))
    drawRect(CrpgCream, Offset(p.x - u * 3.5f, p.y - u * 13f + bob), Size(u * 7f, u * 2f))
}

private fun DrawScope.drawLoot(entity: WorldEntitySnapshot, p: Offset, tileWidth: Float, time: Float) {
    val unit = tileWidth / 14f
    val pulse = 0.8f + 0.2f * sin(time * 4f + entity.visualSeed)
    if (entity.kind == EntityKind.KNOWLEDGE_LOOT) {
        drawCircle(Color(0x5548DCCB), radius = unit * 5f * pulse, center = p)
        val crystal = Path().apply {
            moveTo(p.x, p.y - unit * 5f)
            lineTo(p.x + unit * 3f, p.y - unit)
            lineTo(p.x, p.y + unit * 3f)
            lineTo(p.x - unit * 3f, p.y - unit)
            close()
        }
        drawPath(crystal, Color(0xFF70E5D2))
        drawPath(crystal, Color.White.copy(alpha = 0.85f), style = Stroke(width = 1.dp.toPx()))
    } else {
        drawCircle(Color(0x55FF8C42), radius = unit * 5f * pulse, center = p)
        drawRoundRect(Color(0xFFFFE6B7), Offset(p.x - unit * 3f, p.y - unit * 2.4f), Size(unit * 6f, unit * 4.8f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f))
        drawRect(Color(0xFFDA5E58), Offset(p.x - unit * 0.8f, p.y - unit * 1.8f), Size(unit * 1.6f, unit * 3.6f))
        drawRect(Color(0xFFDA5E58), Offset(p.x - unit * 1.8f, p.y - unit * 0.8f), Size(unit * 3.6f, unit * 1.6f))
    }
}

private fun DrawScope.drawParticle(particle: WorldParticle, point: Offset, tileWidth: Float) {
    val alpha = (particle.life / particle.maxLife).coerceIn(0f, 1f)
    val color = Color(particle.color).copy(alpha = alpha)
    if (particle.text != null) {
        val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            this.color = android.graphics.Color.argb(
                (alpha * 255f).roundToInt().coerceIn(0, 255),
                android.graphics.Color.red(particle.color),
                android.graphics.Color.green(particle.color),
                android.graphics.Color.blue(particle.color)
            )
            textSize = tileWidth * 0.33f
            textAlign = AndroidPaint.Align.CENTER
            typeface = android.graphics.Typeface.create("sans-serif-black", android.graphics.Typeface.BOLD)
        }
        drawContext.canvas.nativeCanvas.drawText(particle.text, point.x, point.y, paint)
    } else {
        val px = max(2f, tileWidth * particle.size)
        drawRect(color, Offset(point.x - px / 2f, point.y - px / 2f), Size(px, px))
    }
}

private fun DrawScope.drawMinimap(state: WorldSnapshot) {
    drawRect(Color(0xFF1D2B2C))
    val n = IsoGameWorld.MAP_SIZE
    val tile = size.width / n
    for (y in 0 until n) {
        for (x in 0 until n) {
            val known = y * n + x in state.exploredCells
            val variant = (x * 31 + y * 17 + x * y * 3) % 19
            val color = when {
                !known -> Color(0xFF171820)
                variant == 7 -> Color(0xFF9B8666)
                variant == 13 -> Color(0xFF4B86A0)
                else -> Color(0xFF4C7A34)
            }
            drawRect(color, Offset(x * tile, y * tile), Size(tile + 0.6f, tile + 0.6f))
        }
    }
    state.entities.forEach { entity ->
        val cell = entity.y.toInt() * n + entity.x.toInt()
        if (cell !in state.exploredCells) return@forEach
        val color = when (entity.kind) {
            EntityKind.MOB -> CrpgRed
            EntityKind.NPC -> CrpgGreen
            EntityKind.KNOWLEDGE_LOOT -> CrpgBlue
            EntityKind.MEDICAL_LOOT -> CrpgGold
            EntityKind.PLAYER -> CrpgGold
        }
        drawCircle(
            color,
            radius = tile * 0.23f,
            center = Offset((entity.x + 0.5f) * tile, (entity.y + 0.5f) * tile)
        )
    }
    drawCircle(
        CrpgGoldLight,
        radius = tile * 0.34f,
        center = Offset((state.playerX + 0.5f) * tile, (state.playerY + 0.5f) * tile)
    )
}

private fun DrawScope.drawMapScreen(
    state: WorldSnapshot,
    art: GameArtAssets?,
    region: WorldRegion
) {
    if (art != null) {
        val native = drawContext.canvas.nativeCanvas
        art.drawBackground(native, if (region == WorldRegion.FOREST) art.forest else art.village, size.width, size.height)
    } else {
        drawRect(Color(0xFF39563A))
    }
    val tile = size.width / IsoGameWorld.MAP_SIZE
    for (y in 0 until IsoGameWorld.MAP_SIZE) {
        for (x in 0 until IsoGameWorld.MAP_SIZE) {
            if (y * IsoGameWorld.MAP_SIZE + x !in state.exploredCells) {
                drawRect(Color.Black.copy(alpha = 0.94f), Offset(x * tile, y * tile), Size(tile + 0.5f, tile + 0.5f))
            }
        }
    }
    state.entities.forEach { entity ->
        if (entity.y.toInt() * IsoGameWorld.MAP_SIZE + entity.x.toInt() !in state.exploredCells) return@forEach
        val color = when (entity.kind) {
            EntityKind.MOB -> CrpgRed
            EntityKind.NPC -> CrpgGreen
            EntityKind.KNOWLEDGE_LOOT -> CrpgBlue
            EntityKind.MEDICAL_LOOT -> CrpgGold
            EntityKind.PLAYER -> CrpgGold
        }
        drawCircle(color, tile * 0.24f, Offset((entity.x + 0.5f) * tile, (entity.y + 0.5f) * tile))
    }
    drawCircle(CrgbGoldFix, tile * 0.34f, Offset((state.playerX + 0.5f) * tile, (state.playerY + 0.5f) * tile))
}

private val CrgbGoldFix = Color(0xFFFFE4A1)
