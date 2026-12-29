package com.example.game

import com.example.audio.SoundEngine
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.ElectricMagenta
import com.example.ui.theme.PulseCyan
import com.example.ui.theme.PulseMint
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.VioletBright
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin fixed-coordinate simulation engine for Пульс.
 * Virtual arena width is fixed at 1000 units; height scales with device aspect ratio.
 */
class GameEngine(private val soundEngine: SoundEngine) {

    var worldWidth: Float = 1000f
        private set
    var worldHeight: Float = 1900f
        private set

    var phase: GamePhase = GamePhase.MENU
        private set

    val player = PlayerState()
    val bullets = mutableListOf<Bullet>()
    val enemies = mutableListOf<Enemy>()
    val enemyProjectiles = mutableListOf<EnemyProjectile>()
    val crystals = mutableListOf<Crystal>()
    val particles = mutableListOf<Particle>()
    val shockwaves = mutableListOf<Shockwave>()
    val lightningBolts = mutableListOf<LightningBolt>()
    val floatingTexts = mutableListOf<FloatingText>()
    val afterimages = mutableListOf<Afterimage>()
    val stars = mutableListOf<Star>()

    var score: Int = 0
        private set
    var wave: Int = 1
        private set
    var combo: Int = 1
        private set
    var comboTimer: Float = 0f
        private set
    var maxCombo: Int = 1
        private set
    var enemiesDefeated: Int = 0
        private set
    var elapsedTime: Float = 0f
        private set
    var visualTime: Float = 0f
        private set

    var shakeIntensity: Float = 0f
        private set
    var screenFlashAlpha: Float = 0f
        private set
    var bossWarningTimer: Float = 0f
        private set
    var isNewRecord: Boolean = false

    var currentChoices: List<UpgradeChoice> = emptyList()
        private set

    private var nextEnemyId = 1
    private var spawnTimer = 0.6f
    private var waveTimer = 0f
    private var bossSpawnedForWave = 0
    private var menuTime = 0f
    private var afterimageTimer = 0f
    private var hitstopTimer = 0f

    // Input drag vector
    var dragActive: Boolean = false
        private set
    private var targetMoveX = 0f
    private var targetMoveY = 0f
    private var pendingDash = false

    var onGameOver: ((score: Int, wave: Int) -> Unit)? = null
    var onProgressUpdate: ((score: Int, wave: Int) -> Unit)? = null

    init {
        initStars()
        resetMenuDemo()
    }

    fun updateWorldSize(widthPx: Float, heightPx: Float) {
        if (widthPx <= 1f || heightPx <= 1f) return
        val aspect = (heightPx / widthPx).coerceIn(1.2f, 2.6f)
        worldWidth = 1000f
        worldHeight = worldWidth * aspect
        player.x = player.x.coerceIn(player.radius + 16f, worldWidth - player.radius - 16f)
        player.y = player.y.coerceIn(player.radius + 140f, worldHeight - player.radius - 80f)
        if (stars.isEmpty() || stars.any { it.y > worldHeight + 40f }) {
            initStars()
        }
    }

    private fun initStars() {
        stars.clear()
        val colors = listOf(PulseCyan, PulseMint, SolarAmber, androidx.compose.ui.graphics.Color(0xFFE0ECFF))
        repeat(95) { i ->
            val layer = i % 3
            val speed = when (layer) {
                0 -> 28f
                1 -> 62f
                else -> 110f
            }
            val radius = when (layer) {
                0 -> 1.8f
                1 -> 2.8f
                else -> 4.0f
            }
            val alpha = when (layer) {
                0 -> 0.25f + Random.nextFloat() * 0.25f
                1 -> 0.45f + Random.nextFloat() * 0.25f
                else -> 0.65f + Random.nextFloat() * 0.3f
            }
            stars.add(
                Star(
                    x = Random.nextFloat() * worldWidth,
                    y = Random.nextFloat() * worldHeight,
                    speed = speed,
                    radius = radius,
                    alpha = alpha,
                    tint = colors[Random.nextInt(colors.size)]
                )
            )
        }
    }

    fun resetMenuDemo() {
        phase = GamePhase.MENU
        clearEntities()
        player.x = worldWidth / 2f
        player.y = worldHeight * 0.52f
        player.vx = 0f
        player.vy = 0f
        player.angle = -PI.toFloat() / 2f
        player.hp = 5
        player.maxHp = 5
        player.upgrades.clear()
        player.upgrades[UpgradeType.ORBITAL_SHIELD] = 2
        spawnTimer = 0.8f
        menuTime = 0f
    }

    fun startNewRun() {
        soundEngine.playButtonClick()
        clearEntities()
        phase = GamePhase.PLAYING
        score = 0
        wave = 1
        combo = 1
        comboTimer = 0f
        maxCombo = 1
        enemiesDefeated = 0
        elapsedTime = 0f
        waveTimer = 0f
        spawnTimer = 0.4f
        bossSpawnedForWave = 0
        bossWarningTimer = 0f
        shakeIntensity = 0f
        screenFlashAlpha = 0f
        isNewRecord = false
        currentChoices = emptyList()

        player.x = worldWidth / 2f
        player.y = worldHeight * 0.62f
        player.vx = 0f
        player.vy = 0f
        player.angle = -PI.toFloat() / 2f
        player.bankTilt = 0f
        player.hp = 5
        player.maxHp = 5
        player.invulnTimer = 1.2f
        player.hitFlash = 0f
        player.dashTimer = 0f
        player.dashCooldown = 0f
        player.dashMaxCooldown = 2.5f
        player.fireTimer = 0.1f
        player.novaTimer = 0f
        player.xp = 0
        player.xpToNext = 70
        player.level = 1
        player.upgrades.clear()

        shockwaves.add(Shockwave(player.x, player.y, 10f, 260f, 0.55f, 0.55f, PulseCyan, 8f))
    }

    fun pauseIfPlaying() {
        if (phase == GamePhase.PLAYING) {
            phase = GamePhase.PAUSED
            dragActive = false
        }
    }

    fun togglePause() {
        if (phase == GamePhase.PLAYING) {
            soundEngine.playButtonClick()
            phase = GamePhase.PAUSED
            dragActive = false
        } else if (phase == GamePhase.PAUSED) {
            soundEngine.playButtonClick()
            phase = GamePhase.PLAYING
        }
    }

    fun returnToMenu() {
        soundEngine.playButtonClick()
        resetMenuDemo()
    }

    fun applyUpgrade(type: UpgradeType) {
        if (phase != GamePhase.LEVEL_UP) return
        soundEngine.playUpgradePick()
        val next = player.levelOf(type) + 1
        player.upgrades[type] = next
        when (type) {
            UpgradeType.HULL_REPAIR -> {
                player.maxHp = (player.maxHp + 1).coerceAtMost(9)
                player.hp = player.maxHp
            }
            UpgradeType.QUANTUM_DASH -> {
                player.dashMaxCooldown = (2.5f - next * 0.35f).coerceAtLeast(0.95f)
                player.dashCooldown = 0f
            }
            UpgradeType.ORBITAL_SHIELD -> {
                shockwaves.add(Shockwave(player.x, player.y, 20f, 180f, 0.4f, 0.4f, SolarAmber, 6f))
            }
            else -> Unit
        }
        player.invulnTimer = max(player.invulnTimer, 0.9f)
        shockwaves.add(Shockwave(player.x, player.y, 12f, 240f, 0.45f, 0.45f, type.accent, 7f))
        floatingTexts.add(FloatingText(player.x, player.y - 44f, type.title, type.accent, 1.0f, 1.0f, 1.15f))
        currentChoices = emptyList()
        phase = GamePhase.PLAYING
    }

    fun setDragDelta(dxWorld: Float, dyWorld: Float) {
        if (phase != GamePhase.PLAYING) return
        dragActive = true
        targetMoveX = (player.x + dxWorld).coerceIn(player.radius + 16f, worldWidth - player.radius - 16f)
        targetMoveY = (player.y + dyWorld).coerceIn(player.radius + 130f, worldHeight - player.radius - 60f)
    }

    fun endDrag() {
        dragActive = false
    }

    fun triggerDash() {
        if (phase != GamePhase.PLAYING) return
        pendingDash = true
    }

    private fun clearEntities() {
        bullets.clear()
        enemies.clear()
        enemyProjectiles.clear()
        crystals.clear()
        particles.clear()
        shockwaves.clear()
        lightningBolts.clear()
        floatingTexts.clear()
        afterimages.clear()
        dragActive = false
        pendingDash = false
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.045f)

        // Stars always drift smoothly
        visualTime += dt
        updateStars(dt, speedMultiplier = if (phase == GamePhase.MENU) 0.55f else 1f)

        if (phase == GamePhase.PAUSED || phase == GamePhase.LEVEL_UP || phase == GamePhase.GAME_OVER) {
            updateParticles(dt * 0.4f)
            updateShockwaves(dt * 0.5f)
            shakeIntensity = (shakeIntensity - dt * 40f).coerceAtLeast(0f)
            screenFlashAlpha = (screenFlashAlpha - dt * 2.5f).coerceAtLeast(0f)
            return
        }

        if (hitstopTimer > 0f) {
            hitstopTimer = (hitstopTimer - dt).coerceAtLeast(0f)
            shakeIntensity = (shakeIntensity - dt * 25f).coerceAtLeast(0f)
            return
        }

        if (phase == GamePhase.MENU) {
            stepMenuDemo(dt)
            return
        }

        elapsedTime += dt
        waveTimer += dt
        shakeIntensity = (shakeIntensity - dt * 36f).coerceAtLeast(0f)
        screenFlashAlpha = (screenFlashAlpha - dt * 3.0f).coerceAtLeast(0f)
        if (bossWarningTimer > 0f) bossWarningTimer = (bossWarningTimer - dt).coerceAtLeast(0f)

        if (comboTimer > 0f) {
            comboTimer -= dt
            if (comboTimer <= 0f) {
                combo = 1
                comboTimer = 0f
            }
        }

        // Wave progression every 22s (unless boss is alive)
        val hasBoss = enemies.any { it.kind == EnemyKind.BOSS }
        if (!hasBoss && waveTimer >= 22f) {
            waveTimer = 0f
            wave++
            onProgressUpdate?.invoke(score, wave)
            floatingTexts.add(
                FloatingText(worldWidth / 2f, worldHeight * 0.25f, "ВОЛНА $wave", PulseCyan, 1.35f, 1.35f, 1.55f)
            )
            shockwaves.add(Shockwave(player.x, player.y, 16f, 460f, 0.6f, 0.6f, PulseMint, 5f))
            if (wave % 3 == 0 && bossSpawnedForWave < wave) {
                bossWarningTimer = 2.6f
                soundEngine.playBossWarning()
            }
        }

        if (wave % 3 == 0 && bossSpawnedForWave < wave && waveTimer >= 1.8f) {
            spawnBoss()
            bossSpawnedForWave = wave
        }

        updatePlayer(dt)
        updateSpawning(dt)
        updateBullets(dt)
        updateEnemies(dt)
        updateEnemyProjectiles(dt)
        updateCrystals(dt)
        updateOrbitals(dt)
        updatePulseNova(dt)
        updateParticles(dt)
        updateShockwaves(dt)
        updateLightning(dt)
        updateAfterimages(dt)
        updateFloatingTexts(dt)
    }

    private fun stepMenuDemo(dt: Float) {
        menuTime += dt
        val cx = worldWidth / 2f
        val cy = worldHeight * 0.50f
        val newX = cx + cos(menuTime * 0.65f) * 200f
        val newY = cy + sin(menuTime * 1.15f) * 140f
        player.vx = (newX - player.x) / dt
        player.vy = (newY - player.y) / dt
        player.x = newX
        player.y = newY
        player.angle = atan2(player.vy, player.vx)
        player.orbitAngle += dt * 2.4f

        spawnTimer -= dt
        if (spawnTimer <= 0f && enemies.size < 6) {
            spawnTimer = 1.35f
            val angle = Random.nextFloat() * 2f * PI.toFloat()
            val sx = cx + cos(angle) * 560f
            val sy = cy + sin(angle) * 560f
            enemies.add(
                Enemy(
                    id = nextEnemyId++,
                    kind = if (Random.nextFloat() < 0.25f) EnemyKind.SPLITTER else EnemyKind.DRONE,
                    x = sx,
                    y = sy,
                    vx = 0f,
                    vy = 0f,
                    radius = 22f,
                    hp = 18f,
                    maxHp = 18f,
                    speed = 115f,
                    scoreValue = 0,
                    xpValue = 0
                )
            )
        }

        // Gentle auto-fire in menu
        player.fireTimer -= dt
        val nearest = findNearestEnemy(player.x, player.y)
        if (nearest != null && player.fireTimer <= 0f) {
            player.fireTimer = 0.34f
            val a = atan2(nearest.y - player.y, nearest.x - player.x)
            bullets.add(
                Bullet(
                    x = player.x + cos(a) * 28f,
                    y = player.y + sin(a) * 28f,
                    vx = cos(a) * 900f,
                    vy = sin(a) * 900f,
                    damage = 14f,
                    radius = 7f,
                    pierceLeft = 0,
                    life = 1.4f
                )
            )
        }

        // Update bullets & enemies silently
        val bIter = bullets.iterator()
        while (bIter.hasNext()) {
            val b = bIter.next()
            b.x += b.vx * dt
            b.y += b.vy * dt
            b.life -= dt
            if (b.life <= 0f) {
                bIter.remove()
                continue
            }
            val eIter = enemies.iterator()
            var removed = false
            while (eIter.hasNext()) {
                val e = eIter.next()
                if (hypot(b.x - e.x, b.y - e.y) < b.radius + e.radius) {
                    e.hp -= b.damage
                    e.hitFlash = 0.12f
                    spawnBurst(b.x, b.y, PulseCyan, 5, 190f)
                    if (e.hp <= 0f) {
                        spawnBurst(e.x, e.y, enemyColor(e.kind), 14, 290f)
                        shockwaves.add(Shockwave(e.x, e.y, 10f, 80f, 0.35f, 0.35f, enemyColor(e.kind), 3f))
                        eIter.remove()
                    }
                    bIter.remove()
                    removed = true
                    break
                }
            }
            if (removed) continue
        }

        for (e in enemies) {
            val a = atan2(player.y - e.y, player.x - e.x)
            e.x += cos(a) * e.speed * dt
            e.y += sin(a) * e.speed * dt
            e.angle += dt * 2.2f
            if (e.hitFlash > 0f) e.hitFlash -= dt
        }
        enemies.removeAll { hypot(it.x - player.x, it.y - player.y) < 38f }

        updateParticles(dt)
        updateShockwaves(dt)
    }

    private fun updateStars(dt: Float, speedMultiplier: Float) {
        val boost = if (player.dashTimer > 0f) 2.6f else 1f
        for (star in stars) {
            star.y += star.speed * speedMultiplier * boost * dt
            if (star.y > worldHeight + 16f) {
                star.y = -12f
                star.x = Random.nextFloat() * worldWidth
            }
        }
    }

    private fun updatePlayer(dt: Float) {
        if (player.invulnTimer > 0f) player.invulnTimer = (player.invulnTimer - dt).coerceAtLeast(0f)
        if (player.hitFlash > 0f) player.hitFlash = (player.hitFlash - dt).coerceAtLeast(0f)
        if (player.dashCooldown > 0f) player.dashCooldown = (player.dashCooldown - dt).coerceAtLeast(0f)
        player.orbitAngle += dt * (2.6f + player.levelOf(UpgradeType.ORBITAL_SHIELD) * 0.35f)

        // Execute dash
        if (pendingDash) {
            pendingDash = false
            if (player.dashCooldown <= 0f) {
                val speed = hypot(player.vx, player.vy)
                if (speed > 40f) {
                    player.dashDirX = player.vx / speed
                    player.dashDirY = player.vy / speed
                } else {
                    player.dashDirX = cos(player.angle)
                    player.dashDirY = sin(player.angle)
                }
                player.dashTimer = 0.24f
                player.dashCooldown = player.dashMaxCooldown
                player.invulnTimer = max(player.invulnTimer, 0.38f)
                soundEngine.playDash()
                shakeIntensity = max(shakeIntensity, 9f)
                val dashLv = player.levelOf(UpgradeType.QUANTUM_DASH)
                val blastRadius = 150f + dashLv * 38f
                shockwaves.add(Shockwave(player.x, player.y, 18f, blastRadius, 0.38f, 0.38f, PulseMint, 7f))
                // Damage nearby enemies on dash launch
                enemies.forEach { e ->
                    if (hypot(e.x - player.x, e.y - player.y) < blastRadius + e.radius) {
                        damageEnemy(e, 26f + dashLv * 14f, pushFromX = player.x, pushFromY = player.y, pushForce = 240f)
                    }
                }
                spawnBurst(player.x, player.y, PulseMint, 16, 360f)
            }
        }

        if (player.dashTimer > 0f) {
            player.dashTimer -= dt
            val dashSpeed = 1280f
            player.vx = player.dashDirX * dashSpeed
            player.vy = player.dashDirY * dashSpeed
            player.x = (player.x + player.vx * dt).coerceIn(player.radius + 16f, worldWidth - player.radius - 16f)
            player.y = (player.y + player.vy * dt).coerceIn(player.radius + 130f, worldHeight - player.radius - 60f)
            player.angle = atan2(player.dashDirY, player.dashDirX)

            afterimageTimer -= dt
            if (afterimageTimer <= 0f) {
                afterimageTimer = 0.032f
                afterimages.add(Afterimage(player.x, player.y, player.angle, 0.26f, 0.26f))
            }
            // Pull crystals during dash
            crystals.forEach { c ->
                val dx = player.x - c.x
                val dy = player.y - c.y
                val d = hypot(dx, dy).coerceAtLeast(1f)
                if (d < 360f) {
                    c.vx += (dx / d) * 1400f * dt
                    c.vy += (dy / d) * 1400f * dt
                }
            }
        } else {
            if (dragActive) {
                val dx = targetMoveX - player.x
                val dy = targetMoveY - player.y
                player.vx = dx * 16f
                player.vy = dy * 16f
                val maxSpeed = 760f
                val spd = hypot(player.vx, player.vy)
                if (spd > maxSpeed) {
                    player.vx = (player.vx / spd) * maxSpeed
                    player.vy = (player.vy / spd) * maxSpeed
                }
            } else {
                player.vx *= (1f - 9f * dt).coerceAtLeast(0f)
                player.vy *= (1f - 9f * dt).coerceAtLeast(0f)
            }
            player.x = (player.x + player.vx * dt).coerceIn(player.radius + 16f, worldWidth - player.radius - 16f)
            player.y = (player.y + player.vy * dt).coerceIn(player.radius + 130f, worldHeight - player.radius - 60f)

            val nearest = findNearestEnemy(player.x, player.y)
            val targetAngle = if (nearest != null) {
                atan2(nearest.y - player.y, nearest.x - player.x)
            } else if (hypot(player.vx, player.vy) > 35f) {
                atan2(player.vy, player.vx)
            } else {
                player.angle
            }
            player.angle = lerpAngle(player.angle, targetAngle, (12f * dt).coerceAtMost(1f))
        }

        val desiredBank = (player.vx / 700f).coerceIn(-1f, 1f)
        player.bankTilt += (desiredBank - player.bankTilt) * (10f * dt).coerceAtMost(1f)

        // Subtle engine exhaust spark
        if (hypot(player.vx, player.vy) > 70f && Random.nextFloat() < 0.65f) {
            val backAngle = player.angle + PI.toFloat() + (Random.nextFloat() - 0.5f) * 0.45f
            particles.add(
                Particle(
                    x = player.x + cos(backAngle) * 18f,
                    y = player.y + sin(backAngle) * 18f,
                    vx = cos(backAngle) * (110f + Random.nextFloat() * 90f),
                    vy = sin(backAngle) * (110f + Random.nextFloat() * 90f),
                    size = 3.5f + Random.nextFloat() * 3f,
                    life = 0.22f,
                    maxLife = 0.22f,
                    color = if (player.dashTimer > 0f) PulseMint else PulseCyan
                )
            )
        }

        // Auto-fire at nearest enemy
        player.fireTimer -= dt
        val rateLv = player.levelOf(UpgradeType.FIRE_RATE)
        val cooldown = (0.31f * Math.pow(0.81, rateLv.toDouble()).toFloat()).coerceAtLeast(0.085f)
        val nearestEnemy = findNearestEnemy(player.x, player.y)
        if (nearestEnemy != null && player.fireTimer <= 0f) {
            player.fireTimer = cooldown
            fireWeapons(nearestEnemy)
        }
    }

    private fun fireWeapons(target: Enemy) {
        val baseAngle = atan2(target.y - player.y, target.x - player.x)
        val multiLv = player.levelOf(UpgradeType.MULTI_SHOT)
        val count = 1 + multiLv
        val spreadRad = 0.13f
        val pierce = player.levelOf(UpgradeType.PIERCING)
        val damage = 20f + player.level * 1.8f
        if (bullets.size >= 90) return

        for (i in 0 until count) {
            val offset = (i - (count - 1) / 2f) * spreadRad
            val a = baseAngle + offset
            bullets.add(
                Bullet(
                    x = player.x + cos(a) * 26f,
                    y = player.y + sin(a) * 26f,
                    vx = cos(a) * 1140f,
                    vy = sin(a) * 1140f,
                    damage = damage,
                    radius = 7.5f + (pierce * 1.2f),
                    pierceLeft = pierce,
                    life = 1.65f
                )
            )
        }
        soundEngine.playShoot()
    }

    private fun updateSpawning(dt: Float) {
        spawnTimer -= dt
        val hasBoss = enemies.any { it.kind == EnemyKind.BOSS }
        val maxEnemies = if (hasBoss) 14 else (10 + wave * 3).coerceAtMost(36)
        if (spawnTimer > 0f || enemies.size >= maxEnemies) return

        val baseInterval = (1.12f - wave * 0.08f).coerceAtLeast(0.30f)
        spawnTimer = if (hasBoss) baseInterval * 1.65f else baseInterval

        val burst = if (wave >= 4 && Random.nextFloat() < 0.35f) 2 else 1
        repeat(burst) {
            spawnRegularEnemy()
        }
    }

    private fun spawnRegularEnemy() {
        val (sx, sy) = randomEdgeSpawn()
        val roll = Random.nextFloat()
        val kind = when {
            wave >= 3 && roll < 0.18f -> EnemyKind.SPLITTER
            wave >= 2 && roll < 0.38f -> EnemyKind.SPITTER
            wave >= 2 && roll < 0.56f -> EnemyKind.BRUISER
            else -> EnemyKind.DRONE
        }
        val hpScale = 1f + (wave - 1) * 0.22f
        val enemy = when (kind) {
            EnemyKind.DRONE -> Enemy(
                id = nextEnemyId++, kind = kind, x = sx, y = sy, vx = 0f, vy = 0f,
                radius = 21f, hp = 26f * hpScale, maxHp = 26f * hpScale,
                speed = (165f + wave * 12f).coerceAtMost(330f),
                scoreValue = 35, xpValue = 16
            )
            EnemyKind.BRUISER -> Enemy(
                id = nextEnemyId++, kind = kind, x = sx, y = sy, vx = 0f, vy = 0f,
                radius = 33f, hp = 78f * hpScale, maxHp = 78f * hpScale,
                speed = (108f + wave * 7f).coerceAtMost(210f),
                scoreValue = 85, xpValue = 32
            )
            EnemyKind.SPITTER -> Enemy(
                id = nextEnemyId++, kind = kind, x = sx, y = sy, vx = 0f, vy = 0f,
                radius = 24f, hp = 42f * hpScale, maxHp = 42f * hpScale,
                speed = (135f + wave * 8f).coerceAtMost(240f),
                shootTimer = 1.6f + Random.nextFloat() * 0.8f,
                scoreValue = 65, xpValue = 26
            )
            EnemyKind.SPLITTER -> Enemy(
                id = nextEnemyId++, kind = kind, x = sx, y = sy, vx = 0f, vy = 0f,
                radius = 27f, hp = 50f * hpScale, maxHp = 50f * hpScale,
                speed = (145f + wave * 8f).coerceAtMost(255f),
                scoreValue = 55, xpValue = 24
            )
            else -> return
        }
        enemies.add(enemy)
    }

    private fun spawnBoss() {
        val hpScale = 1f + (wave / 3 - 1) * 0.65f
        val maxHp = 680f * hpScale
        enemies.add(
            Enemy(
                id = nextEnemyId++,
                kind = EnemyKind.BOSS,
                x = worldWidth / 2f,
                y = -110f,
                vx = 0f,
                vy = 0f,
                radius = 74f,
                hp = maxHp,
                maxHp = maxHp,
                speed = 92f,
                shootTimer = 2.2f,
                scoreValue = 600,
                xpValue = 160
            )
        )
        floatingTexts.add(
            FloatingText(worldWidth / 2f, worldHeight * 0.28f, "СТРАЖ!", CoralCrimson, 1.5f, 1.5f, 1.65f)
        )
    }

    private fun randomEdgeSpawn(): Pair<Float, Float> {
        val margin = 55f
        return when (Random.nextInt(4)) {
            0 -> Pair(Random.nextFloat() * worldWidth, -margin)
            1 -> Pair(worldWidth + margin, Random.nextFloat() * worldHeight * 0.8f)
            2 -> Pair(-margin, Random.nextFloat() * worldHeight * 0.8f)
            else -> Pair(Random.nextFloat() * worldWidth, worldHeight + margin)
        }
    }

    private fun updateBullets(dt: Float) {
        val iter = bullets.iterator()
        while (iter.hasNext()) {
            val b = iter.next()
            b.x += b.vx * dt
            b.y += b.vy * dt
            b.life -= dt
            if (b.life <= 0f || b.x < -80f || b.x > worldWidth + 80f || b.y < -80f || b.y > worldHeight + 80f) {
                iter.remove()
                continue
            }

            var consumed = false
            val snapshot = enemies.toList()
            for (e in snapshot) {
                if (e.id in b.hitIds) continue
                if (hypot(b.x - e.x, b.y - e.y) < b.radius + e.radius) {
                    b.hitIds.add(e.id)
                    damageEnemy(e, b.damage, pushFromX = b.x - b.vx * 0.01f, pushFromY = b.y - b.vy * 0.01f, pushForce = 70f)
                    spawnBurst(b.x, b.y, PulseCyan, 4, 180f)
                    val chainLv = player.levelOf(UpgradeType.CHAIN_LIGHTNING)
                    if (chainLv > 0) {
                        triggerChainLightning(e, chainLv, b.damage * 0.58f)
                    }
                    if (b.pierceLeft <= 0) {
                        consumed = true
                        break
                    } else {
                        b.pierceLeft--
                    }
                }
            }
            if (consumed) iter.remove()
        }
    }

    private fun triggerChainLightning(source: Enemy, level: Int, dmg: Float) {
        val targets = enemies
            .filter { it.id != source.id && it.hp > 0f }
            .map { it to hypot(it.x - source.x, it.y - source.y) }
            .filter { it.second <= 250f + level * 45f }
            .sortedBy { it.second }
            .take(level)

        for ((target, _) in targets) {
            val pts = buildJaggedLine(source.x, source.y, target.x, target.y, 5)
            lightningBolts.add(LightningBolt(pts, 0.16f, 0.16f, VioletBright))
            damageEnemy(target, dmg, source.x, source.y, 35f)
        }
    }

    private fun buildJaggedLine(x1: Float, y1: Float, x2: Float, y2: Float, segments: Int): List<Pair<Float, Float>> {
        val result = mutableListOf(x1 to y1)
        val dx = x2 - x1
        val dy = y2 - y1
        val len = hypot(dx, dy).coerceAtLeast(1f)
        val nx = -dy / len
        val ny = dx / len
        for (i in 1 until segments) {
            val t = i.toFloat() / segments
            val jitter = (Random.nextFloat() - 0.5f) * 34f
            result.add((x1 + dx * t + nx * jitter) to (y1 + dy * t + ny * jitter))
        }
        result.add(x2 to y2)
        return result
    }

    private fun damageEnemy(e: Enemy, dmg: Float, pushFromX: Float, pushFromY: Float, pushForce: Float) {
        if (e.hp <= 0f) return
        e.hp -= dmg
        e.hitFlash = 0.13f
        val d = hypot(e.x - pushFromX, e.y - pushFromY).coerceAtLeast(1f)
        val resist = if (e.kind == EnemyKind.BOSS) 0.08f else if (e.kind == EnemyKind.BRUISER) 0.35f else 1f
        e.vx += ((e.x - pushFromX) / d) * pushForce * resist
        e.vy += ((e.y - pushFromY) / d) * pushForce * resist

        if (e.hp <= 0f) {
            onEnemyKilled(e)
        } else {
            soundEngine.playEnemyHit()
        }
    }

    private fun onEnemyKilled(e: Enemy) {
        if (!enemies.remove(e)) return
        enemiesDefeated++
        val gained = e.scoreValue * combo
        score += gained
        comboTimer = 3.2f
        if (e.kind == EnemyKind.BOSS) {
            combo = (combo + 2).coerceAtMost(8)
        } else if (enemiesDefeated % 4 == 0) {
            combo = (combo + 1).coerceAtMost(8)
        }
        if (combo > maxCombo) maxCombo = combo

        val color = enemyColor(e.kind)
        val isBoss = e.kind == EnemyKind.BOSS
        soundEngine.playEnemyPop(isBoss)
        spawnBurst(e.x, e.y, color, if (isBoss) 52 else 14, if (isBoss) 560f else 310f)
        shockwaves.add(
            Shockwave(
                e.x, e.y, 12f, if (isBoss) 380f else e.radius * 3.1f,
                if (isBoss) 0.65f else 0.34f,
                if (isBoss) 0.65f else 0.34f,
                color,
                if (isBoss) 10f else 4f
            )
        )
        shakeIntensity = max(shakeIntensity, if (isBoss) 28f else 5.5f)
        if (isBoss) {
            hitstopTimer = 0.09f
            screenFlashAlpha = 0.45f
            addFloatingText(e.x, e.y, "+$gained", SolarAmber, 1.3f, 1.5f)
            // Crystal fountain
            repeat(12) {
                val a = (it / 12f) * 2f * PI.toFloat()
                if (crystals.size < 95) {
                    crystals.add(
                        Crystal(
                            x = e.x, y = e.y,
                            vx = cos(a) * (160f + Random.nextFloat() * 140f),
                            vy = sin(a) * (160f + Random.nextFloat() * 140f),
                            xp = (e.xpValue / 10).coerceAtLeast(14),
                            score = 40,
                            isBig = true
                        )
                    )
                }
            }
        } else {
            if (combo >= 3 || e.kind == EnemyKind.BRUISER) {
                addFloatingText(e.x, e.y - 12f, "+$gained", if (combo >= 5) SolarAmber else color, 0.7f, 0.95f)
            }
            if (crystals.size < 95) {
                crystals.add(
                    Crystal(
                        x = e.x, y = e.y,
                        vx = (Random.nextFloat() - 0.5f) * 140f,
                        vy = (Random.nextFloat() - 0.5f) * 140f,
                        xp = e.xpValue,
                        score = 15,
                        isBig = e.kind == EnemyKind.BRUISER
                    )
                )
            } else {
                // Fold XP directly so late-game waves never drop progress or overflow memory
                player.xp += e.xpValue
                score += 15 * combo
            }
            if (e.kind == EnemyKind.SPLITTER) {
                repeat(2) { idx ->
                    val a = Random.nextFloat() * 2f * PI.toFloat()
                    enemies.add(
                        Enemy(
                            id = nextEnemyId++,
                            kind = EnemyKind.MINI_SHARD,
                            x = e.x + cos(a) * 18f,
                            y = e.y + sin(a) * 18f,
                            vx = cos(a) * 220f,
                            vy = sin(a) * 220f,
                            radius = 15f,
                            hp = 14f + wave * 2.5f,
                            maxHp = 14f + wave * 2.5f,
                            speed = 235f + wave * 9f,
                            scoreValue = 20,
                            xpValue = 10,
                            phaseTimer = idx * 1.6f
                        )
                    )
                }
            }
        }
    }

    private fun updateEnemies(dt: Float) {
        val iter = enemies.toList()
        for (e in iter) {
            if (e.hp <= 0f) continue
            e.phaseTimer += dt
            if (e.hitFlash > 0f) e.hitFlash -= dt

            val dx = player.x - e.x
            val dy = player.y - e.y
            val dist = hypot(dx, dy).coerceAtLeast(1f)
            val dirX = dx / dist
            val dirY = dy / dist

            when (e.kind) {
                EnemyKind.DRONE, EnemyKind.MINI_SHARD -> {
                    val wobble = sin(e.phaseTimer * 4.2f) * 0.45f
                    val tx = dirX * cos(wobble) - dirY * sin(wobble)
                    val ty = dirX * sin(wobble) + dirY * cos(wobble)
                    e.vx += (tx * e.speed - e.vx) * (4f * dt).coerceAtMost(1f)
                    e.vy += (ty * e.speed - e.vy) * (4f * dt).coerceAtMost(1f)
                    e.angle = atan2(e.vy, e.vx)
                }
                EnemyKind.BRUISER, EnemyKind.SPLITTER -> {
                    e.vx += (dirX * e.speed - e.vx) * (3f * dt).coerceAtMost(1f)
                    e.vy += (dirY * e.speed - e.vy) * (3f * dt).coerceAtMost(1f)
                    e.angle += dt * (if (e.kind == EnemyKind.SPLITTER) 2.6f else 1.2f)
                }
                EnemyKind.SPITTER -> {
                    val desiredDist = 360f
                    val moveScale = if (dist > desiredDist + 40f) 1f else if (dist < desiredDist - 60f) -0.7f else 0.15f
                    val perpX = -dirY
                    val perpY = dirX
                    e.vx += ((dirX * moveScale + perpX * 0.75f) * e.speed - e.vx) * (3f * dt).coerceAtMost(1f)
                    e.vy += ((dirY * moveScale + perpY * 0.75f) * e.speed - e.vy) * (3f * dt).coerceAtMost(1f)
                    e.angle = atan2(dirY, dirX)
                    e.shootTimer -= dt
                    if (e.shootTimer in 0f..0.45f) e.telegraphTimer = e.shootTimer
                    if (e.shootTimer <= 0f) {
                        e.shootTimer = 2.6f
                        e.telegraphTimer = 0f
                        enemyProjectiles.add(
                            EnemyProjectile(
                                x = e.x + dirX * 26f,
                                y = e.y + dirY * 26f,
                                vx = dirX * 370f,
                                vy = dirY * 370f,
                                radius = 10f,
                                life = 4.2f,
                                color = ElectricMagenta
                            )
                        )
                    }
                }
                EnemyKind.BOSS -> {
                    val targetY = max(250f, min(worldHeight * 0.30f, player.y - 260f))
                    val targetX = worldWidth / 2f + sin(e.phaseTimer * 0.75f) * 260f
                    val bx = targetX - e.x
                    val by = targetY - e.y
                    val bd = hypot(bx, by).coerceAtLeast(1f)
                    val moveSpd = min(e.speed, bd * 2.2f)
                    e.vx += ((bx / bd) * moveSpd - e.vx) * (2.5f * dt).coerceAtMost(1f)
                    e.vy += ((by / bd) * moveSpd - e.vy) * (2.5f * dt).coerceAtMost(1f)
                    e.angle += dt * 1.15f
                    e.shootTimer -= dt
                    if (e.shootTimer <= 0f) {
                        e.shootTimer = 2.1f
                        val count = 8 + (wave / 3) * 2
                        val offset = e.phaseTimer * 0.9f
                        for (i in 0 until count) {
                            if (enemyProjectiles.size >= 70) break
                            val a = offset + (i.toFloat() / count) * 2f * PI.toFloat()
                            enemyProjectiles.add(
                                EnemyProjectile(
                                    x = e.x + cos(a) * (e.radius * 0.9f),
                                    y = e.y + sin(a) * (e.radius * 0.9f),
                                    vx = cos(a) * 305f,
                                    vy = sin(a) * 305f,
                                    radius = 12f,
                                    life = 4.5f,
                                    color = CoralCrimson
                                )
                            )
                        }
                        if (shockwaves.size < 24) {
                            shockwaves.add(Shockwave(e.x, e.y, e.radius * 0.8f, e.radius * 2.1f, 0.36f, 0.36f, CoralCrimson, 5f))
                        }
                    }
                }
            }

            e.x += e.vx * dt
            e.y += e.vy * dt

            // Collision with player
            if (hypot(player.x - e.x, player.y - e.y) < player.radius + e.radius - 6f) {
                if (player.dashTimer > 0f) {
                    damageEnemy(e, 45f, player.x, player.y, 260f)
                } else {
                    damagePlayer()
                    val pushX = (e.x - player.x) / dist
                    val pushY = (e.y - player.y) / dist
                    if (e.kind != EnemyKind.BOSS) {
                        e.vx += pushX * 360f
                        e.vy += pushY * 360f
                    }
                }
            }
        }
    }

    private fun updateEnemyProjectiles(dt: Float) {
        val snapshot = enemyProjectiles.toList()
        var playerWasHit = false
        for (p in snapshot) {
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.life -= dt
            if (p.life <= 0f || p.x < -40f || p.x > worldWidth + 40f || p.y < -40f || p.y > worldHeight + 40f) {
                enemyProjectiles.remove(p)
                continue
            }
            if (hypot(p.x - player.x, p.y - player.y) < p.radius + player.radius - 5f) {
                enemyProjectiles.remove(p)
                if (player.dashTimer <= 0f) {
                    playerWasHit = true
                    break
                } else {
                    spawnBurst(p.x, p.y, PulseMint, 6, 180f)
                }
            }
        }
        // Call damagePlayer outside the loop so clearing nearby projectiles never throws ConcurrentModificationException
        if (playerWasHit) {
            damagePlayer()
        }
    }

    private fun updateOrbitals(dt: Float) {
        val count = player.levelOf(UpgradeType.ORBITAL_SHIELD)
        if (count <= 0) return
        val orbitRadius = 86f
        for (i in 0 until count) {
            val a = player.orbitAngle + (i.toFloat() / count) * 2f * PI.toFloat()
            val ox = player.x + cos(a) * orbitRadius
            val oy = player.y + sin(a) * orbitRadius
            // Destroy enemy projectiles
            enemyProjectiles.removeAll { p ->
                val hit = hypot(p.x - ox, p.y - oy) < p.radius + 16f
                if (hit) spawnBurst(p.x, p.y, SolarAmber, 5, 160f)
                hit
            }
            // Damage enemies
            enemies.toList().forEach { e ->
                if (hypot(e.x - ox, e.y - oy) < e.radius + 15f) {
                    damageEnemy(e, 75f * dt, player.x, player.y, 120f)
                }
            }
        }
    }

    private fun updatePulseNova(dt: Float) {
        val lv = player.levelOf(UpgradeType.PULSE_NOVA)
        if (lv <= 0) return
        player.novaTimer -= dt
        if (player.novaTimer <= 0f) {
            player.novaTimer = (4.6f - lv * 0.55f).coerceAtLeast(2.1f)
            val radius = 190f + lv * 50f
            soundEngine.playPulseWave()
            shockwaves.add(Shockwave(player.x, player.y, 20f, radius, 0.5f, 0.5f, ElectricMagenta, 8f))
            enemies.toList().forEach { e ->
                if (hypot(e.x - player.x, e.y - player.y) < radius + e.radius) {
                    damageEnemy(e, 28f + lv * 16f, player.x, player.y, 340f)
                }
            }
        }
    }

    private fun updateCrystals(dt: Float) {
        val magnetRadius = 155f * (1f + player.levelOf(UpgradeType.GRAV_MAGNET) * 0.45f)
        val iter = crystals.iterator()
        while (iter.hasNext()) {
            val c = iter.next()
            c.life -= dt
            if (c.life <= 0f) {
                iter.remove()
                continue
            }
            val dx = player.x - c.x
            val dy = player.y - c.y
            val dist = hypot(dx, dy).coerceAtLeast(1f)
            if (dist < magnetRadius) {
                val pull = 1250f + (magnetRadius - dist) * 5.2f
                c.vx += (dx / dist) * pull * dt
                c.vy += (dy / dist) * pull * dt
            } else {
                c.vx *= (1f - 3.6f * dt).coerceAtLeast(0f)
                c.vy *= (1f - 3.6f * dt).coerceAtLeast(0f)
            }
            c.x += c.vx * dt
            c.y += c.vy * dt

            if (dist < player.radius + 20f) {
                score += c.score * combo
                comboTimer = max(comboTimer, 2.5f)
                player.xp += c.xp
                soundEngine.playPickup(combo)
                spawnBurst(c.x, c.y, SolarAmber, 4, 150f)
                iter.remove()

                if (player.xp >= player.xpToNext) {
                    triggerLevelUp()
                    break
                }
            }
        }
    }

    private fun addFloatingText(
        x: Float,
        y: Float,
        text: String,
        color: androidx.compose.ui.graphics.Color,
        duration: Float,
        scale: Float
    ) {
        if (floatingTexts.size >= 22) floatingTexts.removeAt(0)
        floatingTexts.add(FloatingText(x, y, text, color, duration, duration, scale))
    }

    private fun triggerLevelUp() {
        player.xp -= player.xpToNext
        player.level++
        player.xpToNext = (player.xpToNext * 1.32f + 22).toInt()
        soundEngine.playLevelUp()

        val available = UpgradeType.entries.filter { player.levelOf(it) < it.maxLevel }
        val pool = if (available.size >= 3) available else UpgradeType.entries
        currentChoices = pool.shuffled().take(3).map {
            UpgradeChoice(type = it, nextLevel = player.levelOf(it) + 1)
        }
        phase = GamePhase.LEVEL_UP
        dragActive = false
    }

    private fun damagePlayer() {
        if (player.invulnTimer > 0f || phase != GamePhase.PLAYING) return
        player.hp--
        player.invulnTimer = 1.45f
        player.hitFlash = 0.28f
        combo = 1
        comboTimer = 0f
        shakeIntensity = 22f
        screenFlashAlpha = 0.55f
        hitstopTimer = 0.07f
        soundEngine.playPlayerHit()
        shockwaves.add(Shockwave(player.x, player.y, 18f, 220f, 0.42f, 0.42f, CoralCrimson, 9f))
        spawnBurst(player.x, player.y, CoralCrimson, 22, 390f)

        // Clear nearby projectiles for fair recovery
        enemyProjectiles.removeAll { hypot(it.x - player.x, it.y - player.y) < 260f }

        if (player.hp <= 0) {
            phase = GamePhase.GAME_OVER
            dragActive = false
            spawnBurst(player.x, player.y, PulseCyan, 45, 520f)
            onGameOver?.invoke(score, wave)
        } else {
            onProgressUpdate?.invoke(score, wave)
        }
    }

    private fun findNearestEnemy(x: Float, y: Float): Enemy? {
        var best: Enemy? = null
        var bestDist = Float.MAX_VALUE
        for (e in enemies) {
            if (e.x < -80f || e.x > worldWidth + 80f || e.y < -80f || e.y > worldHeight + 80f) continue
            val d = hypot(e.x - x, e.y - y)
            if (d < bestDist) {
                bestDist = d
                best = e
            }
        }
        return best
    }

    private fun spawnBurst(x: Float, y: Float, color: androidx.compose.ui.graphics.Color, count: Int, maxSpeed: Float) {
        if (particles.size > 260) return
        repeat(count) {
            val a = Random.nextFloat() * 2f * PI.toFloat()
            val spd = (0.3f + Random.nextFloat() * 0.7f) * maxSpeed
            val life = 0.24f + Random.nextFloat() * 0.36f
            particles.add(
                Particle(
                    x = x, y = y,
                    vx = cos(a) * spd, vy = sin(a) * spd,
                    size = 3.5f + Random.nextFloat() * 6f,
                    life = life, maxLife = life,
                    color = color
                )
            )
        }
    }

    private fun updateParticles(dt: Float) {
        val iter = particles.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vx *= (1f - 3.2f * dt).coerceAtLeast(0f)
            p.vy *= (1f - 3.2f * dt).coerceAtLeast(0f)
            p.life -= dt
            if (p.life <= 0f) iter.remove()
        }
    }

    private fun updateShockwaves(dt: Float) {
        val iter = shockwaves.iterator()
        while (iter.hasNext()) {
            val s = iter.next()
            s.life -= dt
            if (s.life <= 0f) {
                iter.remove()
                continue
            }
            val progress = 1f - (s.life / s.maxLife)
            s.radius = s.maxRadius * (1f - (1f - progress) * (1f - progress))
        }
    }

    private fun updateLightning(dt: Float) {
        val iter = lightningBolts.iterator()
        while (iter.hasNext()) {
            val l = iter.next()
            l.life -= dt
            if (l.life <= 0f) iter.remove()
        }
    }

    private fun updateAfterimages(dt: Float) {
        val iter = afterimages.iterator()
        while (iter.hasNext()) {
            val a = iter.next()
            a.life -= dt
            if (a.life <= 0f) iter.remove()
        }
    }

    private fun updateFloatingTexts(dt: Float) {
        val iter = floatingTexts.iterator()
        while (iter.hasNext()) {
            val f = iter.next()
            f.y -= 68f * dt
            f.life -= dt
            if (f.life <= 0f) iter.remove()
        }
    }

    fun enemyColor(kind: EnemyKind): androidx.compose.ui.graphics.Color = when (kind) {
        EnemyKind.DRONE -> CoralCrimson
        EnemyKind.BRUISER -> androidx.compose.ui.graphics.Color(0xFFFF6D00)
        EnemyKind.SPITTER -> ElectricMagenta
        EnemyKind.SPLITTER -> SolarAmber
        EnemyKind.MINI_SHARD -> androidx.compose.ui.graphics.Color(0xFFFFD54F)
        EnemyKind.BOSS -> CoralCrimson
    }

    fun snapshot(): GameHudSnapshot {
        val boss = enemies.firstOrNull { it.kind == EnemyKind.BOSS }
        val dashFrac = if (player.dashMaxCooldown <= 0f) 1f else {
            (1f - player.dashCooldown / player.dashMaxCooldown).coerceIn(0f, 1f)
        }
        return GameHudSnapshot(
            phase = phase,
            score = score,
            wave = wave,
            hp = player.hp,
            maxHp = player.maxHp,
            level = player.level,
            xp = player.xp,
            xpToNext = player.xpToNext,
            combo = combo,
            comboFraction = (comboTimer / 3.2f).coerceIn(0f, 1f),
            dashReadyFraction = dashFrac,
            bossHpFraction = boss?.let { (it.hp / it.maxHp).coerceIn(0f, 1f) },
            bossWarningActive = bossWarningTimer > 0f,
            upgradeChoices = currentChoices,
            enemiesDefeated = enemiesDefeated,
            maxCombo = maxCombo,
            timeSurvivedSec = elapsedTime.toInt(),
            isNewRecord = isNewRecord
        )
    }

    private fun lerpAngle(current: Float, target: Float, factor: Float): Float {
        var diff = (target - current + PI.toFloat()) % (2f * PI.toFloat()) - PI.toFloat()
        if (diff < -PI.toFloat()) diff += 2f * PI.toFloat()
        return current + diff * factor
    }
}
