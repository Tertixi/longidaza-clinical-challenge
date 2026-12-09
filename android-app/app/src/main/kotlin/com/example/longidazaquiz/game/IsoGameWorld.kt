package com.example.longidazaquiz.game

import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.math.sin
import kotlin.math.cos
import kotlin.random.Random

enum class EntityKind { PLAYER, MOB, NPC, KNOWLEDGE_LOOT, MEDICAL_LOOT }
data class PositionComponent(var x: Float, var y: Float)
data class MovementComponent(var targetX: Float? = null, var targetY: Float? = null, val speed: Float = 2.8f)
data class HealthComponent(var current: Float, val maximum: Float)
data class CombatComponent(var cooldown: Float = 0f, val attackDamage: Float = 18f)
data class LootComponent(val amount: Int)
data class RenderComponent(val kind: EntityKind, val visualSeed: Int)

data class GameEntity(
    val id: Int,
    val position: PositionComponent,
    val render: RenderComponent,
    var movement: MovementComponent? = null,
    var health: HealthComponent? = null,
    var combat: CombatComponent? = null,
    var loot: LootComponent? = null,
    val sprite: IsometricSprite? = null,
    var dying: Boolean = false,
    var lootDropped: Boolean = false,
    var active: Boolean = true
)

data class WorldEntitySnapshot(
    val id: Int,
    val kind: EntityKind,
    val x: Float,
    val y: Float,
    val healthRatio: Float,
    val visualSeed: Int,
    val lootAmount: Int,
    val spriteArchetype: SpriteArchetype?,
    val spriteDirection: Int,
    val spriteFrame: Int
)

data class WorldParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val life: Float,
    val maxLife: Float,
    val color: Int,
    val size: Float,
    val text: String? = null
)

data class WorldSnapshot(
    val playerX: Float,
    val playerY: Float,
    val playerSpriteDirection: Int,
    val playerSpriteFrame: Int,
    val playerHp: Float,
    val playerMaxHp: Float,
    val experience: Int,
    val level: Int,
    val knowledgeShards: Int,
    val mobsDefeated: Int,
    val targetX: Float?,
    val targetY: Float?,
    val entities: List<WorldEntitySnapshot>,
    val exploredCells: Set<Int>,
    val particles: List<WorldParticle>,
    val message: String,
    val questComplete: Boolean,
    val worldTime: Float
)

/** Lightweight ECS simulation; no network, external engine or sprite downloads. */
class IsoGameWorld(
    startingShards: Int = 0,
    startingExperience: Int = 0,
    startingLevel: Int = 1,
    startingDefeated: Int = 0
) {
    companion object {
        const val MAP_SIZE = 18
        private const val PLAYER_ID = 1
        private const val PLAYER_SPEED = 3.25f
        private const val PLAYER_MAX_HP = 100f
        private const val MOB_MAX_HP = 55f
        private const val PLAYER_ATTACK_RANGE = 1.35f
        private const val MOB_ATTACK_RANGE = 1.0f
        private const val COLLECT_RANGE = 0.78f
    }

    private val entities = mutableListOf<GameEntity>()
    private val explored = BooleanArray(MAP_SIZE * MAP_SIZE)
    private val particles = mutableListOf<WorldParticle>()
    private var nextId = 10
    private var worldTime = 0f
    private var attackCooldown = 0f
    private var hitCooldown = 0f
    private var messageSeconds = 6f
    private var message = "Коснись земли, чтобы переместить медика."
    private var experience = startingExperience
    private var level = startingLevel.coerceAtLeast(1)
    private var shards = startingShards.coerceAtLeast(0)
    private var defeated = startingDefeated.coerceAtLeast(0)

    private val player = GameEntity(
        id = PLAYER_ID,
        position = PositionComponent(8f, 9f),
        render = RenderComponent(EntityKind.PLAYER, 7),
        movement = MovementComponent(speed = PLAYER_SPEED),
        health = HealthComponent(PLAYER_MAX_HP, PLAYER_MAX_HP),
        combat = CombatComponent(attackDamage = 20f),
        sprite = IsometricSprite(PLAYER_ID, SpriteArchetype.MALE_MEDIC)
    )

    init {
        entities += player
        spawnMob(5f, 6f, 11)
        spawnMob(12f, 5f, 23)
        spawnMob(13f, 12f, 31)
        spawnNpc(9f, 4f)
        spawnKnowledge(6f, 11f, 3)
        spawnKnowledge(10f, 13f, 5)
        spawnKnowledge(4f, 8f, 8)
        spawnKnowledge(14f, 9f, 2)
        spawnMedical(8f, 5f)
        revealAroundPlayer()
    }

    fun reset() {
        entities.clear()
        explored.fill(false)
        particles.clear()
        nextId = 10
        worldTime = 0f
        attackCooldown = 0f
        hitCooldown = 0f
        messageSeconds = 6f
        message = "Коснись земли, чтобы переместить медика."
        experience = 0
        level = 1
        shards = 0
        defeated = 0
        player.position.x = 8f
        player.position.y = 9f
        player.health?.current = PLAYER_MAX_HP
        player.movement?.apply {
            targetX = null
            targetY = null
        }
        player.sprite?.reset()
        entities += player
        spawnMob(5f, 6f, 11)
        spawnMob(12f, 5f, 23)
        spawnMob(13f, 12f, 31)
        spawnNpc(9f, 4f)
        spawnKnowledge(6f, 11f, 3)
        spawnKnowledge(10f, 13f, 5)
        spawnKnowledge(4f, 8f, 8)
        spawnKnowledge(14f, 9f, 2)
        spawnMedical(8f, 5f)
        revealAroundPlayer()
    }

    fun moveTo(x: Float, y: Float) {
        val safeX = x.coerceIn(1f, (MAP_SIZE - 2).toFloat())
        val safeY = y.coerceIn(1f, (MAP_SIZE - 2).toFloat())
        player.movement?.apply {
            targetX = safeX
            targetY = safeY
        }
        message = "Медик направляется к отмеченной точке."
        messageSeconds = 2.6f
    }

    fun update(deltaSeconds: Float): WorldSnapshot {
        val dt = deltaSeconds.coerceIn(0f, 0.05f)
        worldTime += dt
        attackCooldown = max(0f, attackCooldown - dt)
        hitCooldown = max(0f, hitCooldown - dt)
        messageSeconds = max(0f, messageSeconds - dt)
        updatePlayerMovement(dt)
        updateMobMovement(dt)
        updateCombat()
        collectNearby()
        updateParticles(dt)
        revealAroundPlayer()
        return snapshot()
    }

    fun snapshot(): WorldSnapshot {
        val p = player.position
        val hp = player.health ?: HealthComponent(PLAYER_MAX_HP, PLAYER_MAX_HP)
        return WorldSnapshot(
            playerX = p.x,
            playerY = p.y,
            playerSpriteDirection = player.sprite?.direction?.column ?: Direction8.SOUTH.column,
            playerSpriteFrame = player.sprite?.frame ?: 0,
            playerHp = hp.current,
            playerMaxHp = hp.maximum,
            experience = experience,
            level = level,
            knowledgeShards = shards,
            mobsDefeated = defeated,
            targetX = player.movement?.targetX,
            targetY = player.movement?.targetY,
            entities = entities.asSequence().filter { it.active && it.id != PLAYER_ID }.map { entity ->
                val entityHealth = entity.health
                WorldEntitySnapshot(
                    id = entity.id,
                    kind = entity.render.kind,
                    x = entity.position.x,
                    y = entity.position.y,
                    healthRatio = if (entityHealth == null || entityHealth.maximum <= 0f) 1f
                    else (entityHealth.current / entityHealth.maximum).coerceIn(0f, 1f),
                    visualSeed = entity.render.visualSeed,
                    lootAmount = entity.loot?.amount ?: 0,
                    spriteArchetype = entity.sprite?.archetype,
                    spriteDirection = entity.sprite?.direction?.column ?: Direction8.SOUTH.column,
                    spriteFrame = entity.sprite?.frame ?: 0
                )
            }.toList(),
            exploredCells = explored.indices.filterTo(mutableSetOf()) { explored[it] },
            particles = particles.toList(),
            message = if (messageSeconds > 0f) message else "Найди артефакты знаний и исследуй локацию.",
            questComplete = shards >= 5,
            worldTime = worldTime
        )
    }

    private fun updatePlayerMovement(dt: Float) {
        val movement = player.movement
        if (movement == null) {
            player.sprite?.update(dt, 0f, 0f)
            return
        }
        val targetX = movement.targetX
        val targetY = movement.targetY
        if (targetX == null || targetY == null) {
            player.sprite?.update(dt, 0f, 0f)
            return
        }
        val dx = targetX - player.position.x
        val dy = targetY - player.position.y
        val distance = sqrt(dx * dx + dy * dy)
        if (distance < 0.08f) {
            movement.targetX = null
            movement.targetY = null
            player.sprite?.update(dt, 0f, 0f)
            return
        }
        val velocityX = dx / distance * movement.speed
        val velocityY = dy / distance * movement.speed
        val step = min(distance, movement.speed * dt)
        player.position.x += dx / distance * step
        player.position.y += dy / distance * step
        player.sprite?.update(dt, velocityX, velocityY)
    }

    private fun updateMobMovement(dt: Float) {
        entities.filter { it.active && it.render.kind == EntityKind.MOB }.forEach { mob ->
            if (mob.dying) {
                mob.sprite?.update(dt, 0f, 0f)
                if (mob.sprite?.animationFinished == true) mob.active = false
                return@forEach
            }
            val dx = player.position.x - mob.position.x
            val dy = player.position.y - mob.position.y
            val distance = sqrt(dx * dx + dy * dy)
            if (distance in 1.15f..4.5f) {
                val velocityX = dx / distance * 0.7f
                val velocityY = dy / distance * 0.7f
                val step = min(distance - 1.0f, 0.7f * dt)
                mob.position.x += velocityX * dt.coerceAtMost(step / 0.7f)
                mob.position.y += velocityY * dt.coerceAtMost(step / 0.7f)
                mob.sprite?.update(dt, velocityX, velocityY)
            } else {
                mob.sprite?.update(dt, 0f, 0f)
            }
        }
        entities.filter { it.active && it.render.kind == EntityKind.NPC }.forEach {
            it.sprite?.update(dt, 0f, 0f)
        }
    }

    private fun updateCombat() {
        val nearest = entities.filter { it.active && !it.dying && it.render.kind == EntityKind.MOB }
            .minByOrNull { distance(it.position.x, it.position.y, player.position.x, player.position.y) }
        if (nearest != null) {
            val dist = distance(nearest.position.x, nearest.position.y, player.position.x, player.position.y)
            if (dist <= PLAYER_ATTACK_RANGE && attackCooldown <= 0f) {
                attackCooldown = 0.9f
                player.sprite?.triggerAttack()
                val hp = nearest.health ?: return
                hp.current -= player.combat?.attackDamage ?: 20f
                addTextParticle(nearest.position.x, nearest.position.y, "-20", 0xFFFFB45C.toInt())
                burst(nearest.position.x, nearest.position.y, 0xFFFFA24B.toInt(), 5)
                if (hp.current <= 0f && !nearest.dying) {
                    nearest.dying = true
                    nearest.sprite?.triggerDeath()
                    defeated++
                    experience += 25
                    if (experience >= level * 100) {
                        experience -= level * 100
                        level++
                        message = "Новый уровень: " + level + "!"
                    } else {
                        message = "Теневой слизень побеждён. Выпал артефакт!"
                    }
                    messageSeconds = 3.8f
                    if (!nearest.lootDropped) {
                        nearest.lootDropped = true
                        spawnKnowledge(nearest.position.x, nearest.position.y, 2)
                    }
                    burst(nearest.position.x, nearest.position.y, 0xFFB88CFF.toInt(), 16)
                }
            }

            if (nearest.active && dist <= MOB_ATTACK_RANGE && hitCooldown <= 0f) {
                hitCooldown = 1.25f
                nearest.sprite?.triggerAttack()
                val hp = player.health ?: return
                hp.current = max(0f, hp.current - 7f)
                addTextParticle(player.position.x, player.position.y, "-7 HP", 0xFFFF6B6B.toInt())
                burst(player.position.x, player.position.y, 0xFFFF6B6B.toInt(), 4)
                if (hp.current <= 0f) {
                    hp.current = PLAYER_MAX_HP
                    player.position.x = 8f
                    player.position.y = 9f
                    player.movement?.apply {
                        targetX = null
                        targetY = null
                    }
                    message = "Медик вернулся в лагерь. Здоровье восстановлено."
                    messageSeconds = 4f
                }
            }
        }
    }

    private fun collectNearby() {
        val nearby = entities.filter {
            it.active && (it.render.kind == EntityKind.KNOWLEDGE_LOOT ||
                it.render.kind == EntityKind.MEDICAL_LOOT) &&
                distance(it.position.x, it.position.y, player.position.x, player.position.y) <= COLLECT_RANGE
        }
        nearby.forEach { item ->
            item.active = false
            if (item.render.kind == EntityKind.KNOWLEDGE_LOOT) {
                val amount = item.loot?.amount ?: 1
                shards += amount
                experience += 10
                message = "Артефакт знаний собран! +" + amount
            } else {
                val hp = player.health
                if (hp != null) hp.current = min(hp.maximum, hp.current + 35f)
                message = "Набор медика собран. +35 HP"
            }
            messageSeconds = 2.5f
            burst(item.position.x, item.position.y, 0xFF55D99A.toInt(), 14)
        }
    }

    private fun updateParticles(dt: Float) {
        val updated = particles.mapNotNull { particle ->
            val life = particle.life - dt
            if (life <= 0f) null else particle.copy(
                x = particle.x + particle.vx * dt,
                y = particle.y + particle.vy * dt,
                vy = particle.vy + 0.45f * dt,
                life = life
            )
        }
        particles.clear()
        particles.addAll(updated)
    }

    private fun revealAroundPlayer() {
        val cx = player.position.x.toInt()
        val cy = player.position.y.toInt()
        for (y in (cy - 3).coerceAtLeast(0)..(cy + 3).coerceAtMost(MAP_SIZE - 1)) {
            for (x in (cx - 3).coerceAtLeast(0)..(cx + 3).coerceAtMost(MAP_SIZE - 1)) {
                if (distance(x.toFloat(), y.toFloat(), player.position.x, player.position.y) <= 3.7f) {
                    explored[y * MAP_SIZE + x] = true
                }
            }
        }
    }

    private fun spawnMob(x: Float, y: Float, seed: Int) {
        val id = nextId++
        entities += GameEntity(
            id = id,
            position = PositionComponent(x, y),
            render = RenderComponent(EntityKind.MOB, seed),
            health = HealthComponent(MOB_MAX_HP, MOB_MAX_HP),
            combat = CombatComponent(cooldown = 1f, attackDamage = 7f),
            sprite = IsometricSprite(id, SpriteArchetype.BEHOLDER)
        )
    }

    private fun spawnNpc(x: Float, y: Float) {
        val id = nextId++
        entities += GameEntity(
            id = id,
            position = PositionComponent(x, y),
            render = RenderComponent(EntityKind.NPC, id * 13),
            sprite = IsometricSprite(id, SpriteArchetype.FEMALE_RANGER)
        )
    }

    private fun spawnKnowledge(x: Float, y: Float, amount: Int) {
        entities += GameEntity(
            id = nextId++,
            position = PositionComponent(x, y),
            render = RenderComponent(EntityKind.KNOWLEDGE_LOOT, nextId * 7),
            loot = LootComponent(amount)
        )
    }

    private fun spawnMedical(x: Float, y: Float) {
        entities += GameEntity(
            id = nextId++,
            position = PositionComponent(x, y),
            render = RenderComponent(EntityKind.MEDICAL_LOOT, nextId * 11),
            loot = LootComponent(1)
        )
    }

    private fun burst(x: Float, y: Float, color: Int, count: Int) {
        repeat(count) {
            val angle = Random.nextFloat() * (Math.PI * 2.0).toFloat()
            val speed = 0.8f + Random.nextFloat() * 1.8f
            particles += WorldParticle(
                x, y,
                cos(angle) * speed,
                sin(angle) * speed - 1.2f,
                0.5f + Random.nextFloat() * 0.55f,
                1.05f,
                color,
                0.07f + Random.nextFloat() * 0.08f
            )
        }
    }

    private fun addTextParticle(x: Float, y: Float, text: String, color: Int) {
        particles += WorldParticle(x, y, 0f, -0.75f, 0.9f, 0.9f, color, 0.1f, text)
    }

    private fun distance(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        return sqrt(dx * dx + dy * dy)
    }
}
