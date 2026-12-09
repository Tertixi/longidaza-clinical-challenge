package com.example.longidazaquiz.game

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.util.Base64
import kotlin.math.atan2
import kotlin.math.roundToInt

open class GameObject(open val objectId: Int)

enum class SpriteState { IDLE, WALK, ATTACK, DIE }
enum class SpriteArchetype(val rowGroup: Int) {
    FEMALE_RANGER(0),
    MALE_MEDIC(1),
    BEHOLDER(2)
}
enum class Direction8(val column: Int) {
    NORTH(0), NORTH_EAST(1), EAST(2), SOUTH_EAST(3),
    SOUTH(4), SOUTH_WEST(5), WEST(6), NORTH_WEST(7);

    companion object {
        fun fromVelocity(vx: Float, vy: Float, fallback: Direction8 = SOUTH): Direction8 {
            if (kotlin.math.abs(vx) + kotlin.math.abs(vy) < 0.001f) return fallback
            val sector = (atan2(vy, vx) / (Math.PI / 4.0)).roundToInt()
            return values()[(2 + sector + 8) % 8]
        }
    }
}

/**
 * Eight-direction sprite controller.
 * Atlas layout: 8 columns (directions) × 4 rows per archetype (animation frames).
 * Frames advance at 10 FPS to retain a classic CRPG animation cadence.
 */
class IsometricSprite(
    override val objectId: Int,
    val archetype: SpriteArchetype
) : GameObject(objectId) {
    companion object {
        const val FRAME_WIDTH = 32
        const val FRAME_HEIGHT = 40
        const val FRAMES_PER_DIRECTION = 4
        const val FRAME_RATE = 10f
    }

    var state: SpriteState = SpriteState.IDLE
        private set
    var direction: Direction8 = Direction8.SOUTH
        private set
    var frame: Int = 0
        private set

    private var frameAccumulator = 0f
    private var actionElapsed = 0f
    private var idleClock = 0f
    var animationFinished: Boolean = false
        private set

    fun triggerAttack() {
        if (state == SpriteState.DIE) return
        state = SpriteState.ATTACK
        frame = 0
        frameAccumulator = 0f
        actionElapsed = 0f
        animationFinished = false
    }

    fun triggerDeath() {
        state = SpriteState.DIE
        frame = 0
        frameAccumulator = 0f
        actionElapsed = 0f
        animationFinished = false
    }

    fun reset() {
        state = SpriteState.IDLE
        direction = Direction8.SOUTH
        frame = 0
        frameAccumulator = 0f
        actionElapsed = 0f
        idleClock = 0f
        animationFinished = false
    }

    fun update(deltaSeconds: Float, velocityX: Float, velocityY: Float) {
        val dt = deltaSeconds.coerceIn(0f, 0.05f)
        direction = Direction8.fromVelocity(velocityX, velocityY, direction)

        if (state == SpriteState.DIE) {
            actionElapsed += dt
            if (actionElapsed >= 0.42f) {
                frame = FRAMES_PER_DIRECTION - 1
                animationFinished = true
            } else {
                advanceFrame(dt)
            }
            return
        }

        if (state == SpriteState.ATTACK) {
            actionElapsed += dt
            advanceFrame(dt)
            if (actionElapsed >= 0.42f) {
                state = SpriteState.IDLE
                frame = 0
                frameAccumulator = 0f
            }
            return
        }

        if (kotlin.math.abs(velocityX) + kotlin.math.abs(velocityY) > 0.02f) {
            state = SpriteState.WALK
            advanceFrame(dt)
        } else {
            state = SpriteState.IDLE
            idleClock += dt
            if (idleClock >= 0.62f) {
                idleClock = 0f
                frame = if (frame == 0) 1 else 0
            }
        }
    }

    private fun advanceFrame(dt: Float) {
        frameAccumulator += dt
        val frameDuration = 1f / FRAME_RATE
        while (frameAccumulator >= frameDuration) {
            frameAccumulator -= frameDuration
            frame = (frame + 1) % FRAMES_PER_DIRECTION
        }
    }

    fun sourceRect(): Rect {
        val left = direction.column * FRAME_WIDTH
        val top = (archetype.rowGroup * FRAMES_PER_DIRECTION + frame) * FRAME_HEIGHT
        return Rect(left, top, left + FRAME_WIDTH, top + FRAME_HEIGHT)
    }
}

class GameArtAssets private constructor(
    val forest: Bitmap,
    val village: Bitmap,
    val spriteAtlas: Bitmap
) {
    private val spritePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isFilterBitmap = false
        isDither = false
    }
    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isFilterBitmap = false
        isDither = false
    }

    fun drawBackground(canvas: Canvas, bitmap: Bitmap, width: Float, height: Float) {
        val scale = maxOf(width / bitmap.width, height / bitmap.height)
        val drawWidth = bitmap.width * scale
        val drawHeight = bitmap.height * scale
        val destination = RectF(
            (width - drawWidth) / 2f,
            (height - drawHeight) / 2f,
            (width + drawWidth) / 2f,
            (height + drawHeight) / 2f
        )
        canvas.drawBitmap(bitmap, null, destination, backgroundPaint)
    }

    fun drawSprite(
        canvas: Canvas,
        sprite: IsometricSprite,
        centerX: Float,
        feetY: Float,
        tileWidth: Float
    ) = drawSprite(
        canvas,
        sprite.archetype,
        sprite.direction.column,
        sprite.frame,
        centerX,
        feetY,
        tileWidth
    )

    fun drawSprite(
        canvas: Canvas,
        archetype: SpriteArchetype,
        directionColumn: Int,
        frame: Int,
        centerX: Float,
        feetY: Float,
        tileWidth: Float
    ) {
        val width = tileWidth * 1.18f
        val height = tileWidth * 1.48f
        val destination = RectF(
            centerX - width / 2f,
            feetY - height,
            centerX + width / 2f,
            feetY
        )
        val column = directionColumn.coerceIn(0, 7)
        val frameIndex = frame.coerceIn(0, IsometricSprite.FRAMES_PER_DIRECTION - 1)
        val top = (archetype.rowGroup * IsometricSprite.FRAMES_PER_DIRECTION + frameIndex) *
            IsometricSprite.FRAME_HEIGHT
        val source = Rect(
            column * IsometricSprite.FRAME_WIDTH,
            top,
            (column + 1) * IsometricSprite.FRAME_WIDTH,
            top + IsometricSprite.FRAME_HEIGHT
        )
        canvas.drawBitmap(spriteAtlas, source, destination, spritePaint)
    }

    companion object {
        fun load(context: Context): GameArtAssets? = runCatching {
            fun bitmap(assetName: String): Bitmap {
                val encoded = context.assets.open(assetName).bufferedReader().use { it.readText() }
                val bytes = Base64.decode(encoded, Base64.DEFAULT)
                val options = BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                    inScaled = false
                }
                return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                    ?: error("Unable to decode art asset: " + assetName)
            }
            GameArtAssets(
                forest = bitmap("forest_scene_png.b64"),
                village = bitmap("village_scene_png.b64"),
                spriteAtlas = bitmap("sprite_atlas_png.b64")
            )
        }.getOrNull()
    }
}
