package com.example.longidazaquiz.ui

import android.graphics.Paint as AndroidPaint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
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
import com.example.longidazaquiz.game.IsoGameWorld
import com.example.longidazaquiz.game.WorldEntitySnapshot
import com.example.longidazaquiz.game.WorldParticle
import com.example.longidazaquiz.game.WorldSnapshot
import com.example.longidazaquiz.game.WorldGameViewModel
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private val WorldNight = Color(0xFF18263A)
private val WorldPanel = Color(0xFF26364B)
private val WorldCream = Color(0xFFFAF3E0)
private val WorldPurple = Color(0xFF5B4B8A)
private val WorldOrange = Color(0xFFFF8C42)
private val WorldEmerald = Color(0xFF2E8B57)
private val WorldMint = Color(0xFF78D8AE)
private val WorldMuted = Color(0xFFB7C7D5)

@Composable
fun WorldScreen(
    modifier: Modifier = Modifier,
    gameViewModel: WorldGameViewModel = viewModel()
) {
    val snapshot by gameViewModel.snapshot.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    var isResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    var mapVisible by remember { mutableStateOf(false) }
    var infoVisible by remember { mutableStateOf<String?>(null) }
    val currentSnapshot by rememberUpdatedState(snapshot)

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
            .background(WorldNight)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("ДОЛИНА ИССЛЕДОВАТЕЛЕЙ", color = WorldMint, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                Text("Изометрический мир", color = WorldCream, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
            }
            Surface(shape = RoundedCornerShape(12.dp), color = WorldPanel) {
                Text("Ур. " + snapshot.level, color = WorldCream, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(9.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(15.dp),
            color = WorldPanel,
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.09f))
        ) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("♥", color = Color(0xFFFF6B6B), fontSize = 14.sp)
                    Spacer(Modifier.width(6.dp))
                    Text("Здоровье медика", color = WorldCream, fontSize = 10.sp, modifier = Modifier.weight(1f))
                    Text(snapshot.playerHp.roundToInt().toString() + " / " + snapshot.playerMaxHp.roundToInt(), color = WorldCream, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(5.dp))
                LinearProgressIndicator(
                    progress = (snapshot.playerHp / snapshot.playerMaxHp).coerceIn(0f, 1f),
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                    color = if (snapshot.playerHp > 45f) WorldEmerald else Color(0xFFE85F62),
                    trackColor = Color.White.copy(alpha = 0.1f)
                )
                Spacer(Modifier.height(7.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("✦ " + snapshot.knowledgeShards + " осколков знаний", color = WorldOrange, fontSize = 9.sp, modifier = Modifier.weight(1f))
                    Text("⚔ " + snapshot.mobsDefeated + " слизней", color = WorldMuted, fontSize = 9.sp)
                    Spacer(Modifier.width(9.dp))
                    Text("XP " + snapshot.experience, color = WorldMint, fontSize = 9.sp)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(19.dp))
                .border(1.dp, Color.White.copy(alpha = 0.13f), RoundedCornerShape(19.dp))
                .background(WorldNight)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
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
                        }
                    }
            ) {
                drawWorldScene(snapshot)
            }
            Surface(
                modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                shape = RoundedCornerShape(12.dp),
                color = WorldNight.copy(alpha = 0.86f),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
            ) {
                Text(
                    if (snapshot.questComplete) "✓ Задача выполнена" else "ЗАДАНИЕ · СОБЕРИ 5 ОСКОЛКОВ",
                    color = if (snapshot.questComplete) WorldMint else WorldCream,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
            Surface(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(9.dp),
                shape = RoundedCornerShape(13.dp),
                color = WorldNight.copy(alpha = 0.88f),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
            ) {
                Text(
                    snapshot.message,
                    color = WorldCream,
                    fontSize = 9.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                )
            }
        }
        Spacer(Modifier.height(9.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Premium3DButton(
                text = "⌖  Карта",
                onClick = { mapVisible = true },
                modifier = Modifier.weight(1f),
                topColor = Color(0xFFB8A5E8),
                bottomColor = WorldPurple
            )
            Premium3DButton(
                text = "✦  Журнал",
                onClick = { infoVisible = "quest" },
                modifier = Modifier.weight(1f),
                topColor = Color(0xFFFFBC78),
                bottomColor = WorldOrange
            )
            Premium3DButton(
                text = "▣  Сумка",
                onClick = { infoVisible = "bag" },
                modifier = Modifier.weight(1f),
                topColor = Color(0xFF79DDAE),
                bottomColor = WorldEmerald
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "Коснись клетки, чтобы идти. Подойди к артефакту или существу, чтобы взаимодействовать.",
            color = WorldMuted,
            fontSize = 8.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
        )
    }

    if (mapVisible) {
        Dialog(onDismissRequest = { mapVisible = false }) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(25.dp),
                color = WorldNight,
                border = androidx.compose.foundation.BorderStroke(1.dp, WorldMint.copy(alpha = 0.3f))
            ) {
                Column(Modifier.padding(17.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("КАРТА ДОЛИНЫ", color = WorldMint, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.3.sp)
                    Text("Туман войны постепенно раскрывается", color = WorldMuted, fontSize = 9.sp)
                    Spacer(Modifier.height(13.dp))
                    Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
                        drawMiniMap(snapshot)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                        LegendDot(WorldEmerald, "Изучено")
                        LegendDot(Color(0xFF354255), "Неизвестно")
                        LegendDot(WorldOrange, "Медик")
                    }
                    Spacer(Modifier.height(12.dp))
                    Premium3DButton("Вернуться в мир", onClick = { mapVisible = false })
                }
            }
        }
    }

    if (infoVisible != null) {
        val isQuest = infoVisible == "quest"
        AlertDialog(
            onDismissRequest = { infoVisible = null },
            containerColor = WorldPanel,
            title = {
                Text(if (isQuest) "Журнал исследователя" else "Сумка медика", color = WorldCream)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    if (isQuest) {
                        Text("Главная задача", color = WorldMint, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(
                            "Собери 5 осколков знаний, изучи долину и победи теневых слизней. Существа — вымышленные игровые противники, не медицинские диагнозы.",
                            color = WorldMuted,
                            fontSize = 10.sp,
                            lineHeight = 16.sp
                        )
                        Text("Артефакты: " + snapshot.knowledgeShards + " / 5", color = WorldOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("Побеждено существ: " + snapshot.mobsDefeated, color = WorldCream, fontSize = 10.sp)
                    } else {
                        Text("✦ Осколки знаний: " + snapshot.knowledgeShards, color = WorldOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("♥ Медицинские наборы восстанавливают игровое здоровье персонажа.", color = WorldMuted, fontSize = 10.sp, lineHeight = 16.sp)
                        Text("Уровень: " + snapshot.level + " · Опыт: " + snapshot.experience, color = WorldCream, fontSize = 10.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { infoVisible = null }) { Text("Закрыть", color = WorldMint) }
            }
        )
    }
}

@Composable
private fun LegendDot(color: Color, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(5.dp))
        Text(title, color = WorldMuted, fontSize = 8.sp)
    }
}

private fun DrawScope.drawWorldScene(state: WorldSnapshot) {
    drawRect(WorldNight)
    val tileWidth = (size.width / 11.2f).coerceIn(27f, 42f)
    val tileHeight = tileWidth * 0.52f
    val centerX = size.width / 2f
    val centerY = size.height * 0.56f

    fun project(x: Float, y: Float): Offset {
        val dx = x - state.playerX
        val dy = y - state.playerY
        return Offset(centerX + (dx - dy) * tileWidth / 2f, centerY + (dx + dy) * tileHeight / 2f)
    }

    for (diagonal in 0 until IsoGameWorld.MAP_SIZE * 2) {
        for (x in 0 until IsoGameWorld.MAP_SIZE) {
            val y = diagonal - x
            if (y !in 0 until IsoGameWorld.MAP_SIZE) continue
            val point = project(x.toFloat(), y.toFloat())
            if (point.x < -tileWidth || point.x > size.width + tileWidth ||
                point.y < -tileHeight || point.y > size.height + tileHeight) continue

            val index = y * IsoGameWorld.MAP_SIZE + x
            val isKnown = index in state.exploredCells
            val tileVariant = (x * 31 + y * 17 + x * y * 3) % 19
            val color = when {
                tileVariant == 0 -> Color(0xFF6D9A70)
                tileVariant in 1..3 -> Color(0xFF557E60)
                tileVariant == 7 -> Color(0xFF8A866C)
                tileVariant == 13 -> Color(0xFF4F8D79)
                else -> Color(0xFF638B68)
            }
            val path = Path().apply {
                moveTo(point.x, point.y - tileHeight / 2f)
                lineTo(point.x + tileWidth / 2f, point.y)
                lineTo(point.x, point.y + tileHeight / 2f)
                lineTo(point.x - tileWidth / 2f, point.y)
                close()
            }
            drawPath(path, if (isKnown) color else Color(0xFF263449))
            drawPath(path, Color(0xFF142C2D).copy(alpha = if (isKnown) 0.24f else 0.55f), style = Stroke(width = 1f))

            if (isKnown && tileVariant in 2..4) {
                val px = tileWidth / 15f
                drawRect(Color(0xFF9CCB83), Offset(point.x - px, point.y - px * 2), Size(px * 2, px))
                drawRect(Color(0xFFFFD49D), Offset(point.x + px, point.y - px), Size(px, px))
            }
            if (isKnown && tileVariant == 7) {
                drawRect(Color(0xFF9A9D98), Offset(point.x - tileWidth * 0.09f, point.y - tileHeight * 0.18f), Size(tileWidth * 0.18f, tileHeight * 0.17f))
            }
            if (!isKnown) {
                drawPath(path, Color(0xFF101A29).copy(alpha = 0.72f))
            }
        }
    }

    if (state.targetX != null && state.targetY != null) {
        val target = project(state.targetX, state.targetY)
        drawCircle(WorldOrange.copy(alpha = 0.7f), radius = tileWidth * 0.12f, center = target, style = Stroke(width = 2f))
        drawCircle(WorldOrange.copy(alpha = 0.25f), radius = tileWidth * 0.24f, center = target)
    }

    state.entities.sortedBy { it.x + it.y }.forEach { entity ->
        if (entity.x < 0f || entity.y < 0f) return@forEach
        val p = project(entity.x, entity.y)
        if (p.x < -tileWidth || p.x > size.width + tileWidth ||
            p.y < -tileHeight || p.y > size.height + tileHeight) return@forEach
        val cell = entity.y.toInt() * IsoGameWorld.MAP_SIZE + entity.x.toInt()
        if (cell !in state.exploredCells) return@forEach
        when (entity.kind) {
            EntityKind.MOB -> drawPixelMob(entity, p, tileWidth)
            EntityKind.KNOWLEDGE_LOOT -> drawKnowledgeLoot(entity, p, tileWidth, state.worldTime)
            EntityKind.MEDICAL_LOOT -> drawMedicalLoot(p, tileWidth, state.worldTime)
            EntityKind.PLAYER -> Unit
        }
    }

    val playerPoint = project(state.playerX, state.playerY)
    drawPixelMedic(playerPoint, tileWidth, state.worldTime, state.targetX != null)
    state.particles.forEach { drawWorldParticle(it, project(it.x, it.y), tileWidth) }
}

private fun DrawScope.drawPixelMedic(point: Offset, tileWidth: Float, time: Float, moving: Boolean) {
    val px = tileWidth / 14f
    val breath = if (moving) 0f else kotlin.math.sin(time * 2.8f) * px * 0.55f
    drawOval(Color(0x660C1722), topLeft = Offset(point.x - px * 4f, point.y - px * 1.2f), size = Size(px * 8f, px * 2.1f))
    // pixel boots
    drawRect(Color(0xFF382D38), Offset(point.x - px * 3f, point.y - px * 1.2f), Size(px * 2.2f, px * 2f))
    drawRect(Color(0xFF382D38), Offset(point.x + px * 0.8f, point.y - px * 1.2f), Size(px * 2.2f, px * 2f))
    // emerald coat and cream belt
    drawRect(Color(0xFF2E8B57), Offset(point.x - px * 4f, point.y - px * 7f + breath), Size(px * 8f, px * 6f))
    drawRect(Color(0xFF1F6846), Offset(point.x - px * 5f, point.y - px * 4f + breath), Size(px * 2f, px * 4f))
    drawRect(Color(0xFF1F6846), Offset(point.x + px * 3f, point.y - px * 4f + breath), Size(px * 2f, px * 4f))
    drawRect(WorldCream, Offset(point.x - px * 3f, point.y - px * 5f + breath), Size(px * 6f, px * 1.1f))
    // face, hair, medic cap
    drawRect(Color(0xFFE8B68C), Offset(point.x - px * 2.5f, point.y - px * 10f + breath), Size(px * 5f, px * 3.5f))
    drawRect(Color(0xFF392D3A), Offset(point.x - px * 3f, point.y - px * 11f + breath), Size(px * 6f, px * 1.7f))
    drawRect(WorldCream, Offset(point.x - px * 3.5f, point.y - px * 13f + breath), Size(px * 7f, px * 2.3f))
    drawRect(WorldOrange, Offset(point.x - px * 1f, point.y - px * 12.5f + breath), Size(px * 2f, px * 1.2f))
    drawRect(Color(0xFF65E1D2), Offset(point.x - px * 0.55f, point.y - px * 3.6f + breath), Size(px * 1.1f, px * 2.7f))
}

private fun DrawScope.drawPixelMob(entity: WorldEntitySnapshot, point: Offset, tileWidth: Float) {
    val px = tileWidth / 13f
    val body = if (entity.visualSeed % 2 == 0) Color(0xFF9B79C9) else Color(0xFF6C8E91)
    drawOval(Color(0x660C1722), Offset(point.x - px * 4f, point.y - px), Size(px * 8f, px * 2f))
    drawRect(body, Offset(point.x - px * 4f, point.y - px * 5f), Size(px * 8f, px * 4f))
    drawRect(body.copy(red = min(1f, body.red + 0.12f)), Offset(point.x - px * 3f, point.y - px * 7f), Size(px * 6f, px * 2.5f))
    drawRect(Color(0xFF211B31), Offset(point.x - px * 3f, point.y - px * 4f), Size(px * 2f, px * 1.2f))
    drawRect(Color(0xFF211B31), Offset(point.x + px, point.y - px * 4f), Size(px * 2f, px * 1.2f))
    drawRect(Color(0xFFFF9C67), Offset(point.x - px * 2f, point.y - px * 3.7f), Size(px, px))
    drawRect(Color(0xFFFF9C67), Offset(point.x + px * 1f, point.y - px * 3.7f), Size(px, px))
    val barWidth = tileWidth * 0.58f
    val barTop = point.y - px * 9.5f
    drawRect(Color(0xFF342A38), Offset(point.x - barWidth / 2f, barTop), Size(barWidth, px * 1.25f))
    drawRect(Color(0xFFE65F62), Offset(point.x - barWidth / 2f, barTop), Size(barWidth * entity.healthRatio, px * 1.25f))
}

private fun DrawScope.drawKnowledgeLoot(entity: WorldEntitySnapshot, point: Offset, tileWidth: Float, time: Float) {
    val px = tileWidth / 14f
    val pulse = 0.85f + 0.15f * kotlin.math.sin(time * 4f + entity.visualSeed)
    drawCircle(Color(0x5539D9B3), radius = px * 5f * pulse, center = point)
    val crystal = Path().apply {
        moveTo(point.x, point.y - px * 5f)
        lineTo(point.x + px * 3f, point.y - px)
        lineTo(point.x, point.y + px * 3f)
        lineTo(point.x - px * 3f, point.y - px)
        close()
    }
    drawPath(crystal, Color(0xFF70E5D2))
    drawPath(crystal, Color.White.copy(alpha = 0.8f), style = Stroke(width = 1.2f))
}

private fun DrawScope.drawMedicalLoot(point: Offset, tileWidth: Float, time: Float) {
    val px = tileWidth / 14f
    drawCircle(Color(0x55FF8C42), radius = px * (4.3f + kotlin.math.sin(time * 3f) * 0.4f), center = point)
    drawRect(Color(0xFFFFE6B7), Offset(point.x - px * 2.8f, point.y - px * 2.5f), Size(px * 5.6f, px * 5f))
    drawRect(Color(0xFFDA5E58), Offset(point.x - px * 0.8f, point.y - px * 1.8f), Size(px * 1.6f, px * 3.6f))
    drawRect(Color(0xFFDA5E58), Offset(point.x - px * 1.8f, point.y - px * 0.8f), Size(px * 3.6f, px * 1.6f))
}

private fun DrawScope.drawWorldParticle(particle: WorldParticle, point: Offset, tileWidth: Float) {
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

private fun DrawScope.drawMiniMap(state: WorldSnapshot) {
    val tile = size.width / IsoGameWorld.MAP_SIZE
    drawRect(Color(0xFF121D2E))
    for (y in 0 until IsoGameWorld.MAP_SIZE) {
        for (x in 0 until IsoGameWorld.MAP_SIZE) {
            val index = y * IsoGameWorld.MAP_SIZE + x
            val known = index in state.exploredCells
            val variant = (x * 31 + y * 17 + x * y * 3) % 19
            val tileColor = when {
                !known -> Color(0xFF29364A)
                variant == 7 -> Color(0xFF9C9675)
                variant == 13 -> Color(0xFF4F8D79)
                else -> Color(0xFF4F805D)
            }
            drawRect(
                tileColor,
                topLeft = Offset(x * tile, y * tile),
                size = Size(tile + 0.7f, tile + 0.7f)
            )
        }
    }
    state.entities.forEach { entity ->
        val color = when (entity.kind) {
            EntityKind.MOB -> Color(0xFFFF7777)
            EntityKind.KNOWLEDGE_LOOT -> Color(0xFF6CE7D2)
            EntityKind.MEDICAL_LOOT -> WorldOrange
            EntityKind.PLAYER -> WorldCream
        }
        if (entity.y.toInt() * IsoGameWorld.MAP_SIZE + entity.x.toInt() in state.exploredCells) {
            drawCircle(color, radius = tile * 0.22f, center = Offset((entity.x + 0.5f) * tile, (entity.y + 0.5f) * tile))
        }
    }
    drawCircle(
        WorldOrange,
        radius = tile * 0.32f,
        center = Offset((state.playerX + 0.5f) * tile, (state.playerY + 0.5f) * tile)
    )
}
