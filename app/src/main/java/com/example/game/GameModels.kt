package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.ElectricMagenta
import com.example.ui.theme.PulseCyan
import com.example.ui.theme.PulseMint
import com.example.ui.theme.RarityCommon
import com.example.ui.theme.RarityEpic
import com.example.ui.theme.RarityRare
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.VioletBright

enum class GamePhase {
    MENU,
    PLAYING,
    LEVEL_UP,
    PAUSED,
    GAME_OVER
}

enum class EnemyKind {
    DRONE,      // Weaving diamond chaser
    BRUISER,    // Heavy hexagonal tank
    SPITTER,    // Orbiting triangle shooter
    SPLITTER,   // Pentagon that splits into two shards
    MINI_SHARD, // Fast shard from splitter
    BOSS        // Sector Guardian every 3rd wave
}

enum class UpgradeType(
    val title: String,
    val description: String,
    val maxLevel: Int,
    val accent: Color,
    val rarityLabel: String
) {
    MULTI_SHOT(
        title = "Веерный залп",
        description = "+1 дополнительный снаряд за выстрел",
        maxLevel = 5,
        accent = RarityRare,
        rarityLabel = "ОРУЖИЕ"
    ),
    FIRE_RATE(
        title = "Ускоритель",
        description = "+22% к скорости стрельбы пушек",
        maxLevel = 5,
        accent = RarityCommon,
        rarityLabel = "ТЕМП"
    ),
    ORBITAL_SHIELD(
        title = "Орбиты",
        description = "+1 вращающаяся энергосфера вокруг корабля",
        maxLevel = 4,
        accent = RarityEpic,
        rarityLabel = "ЩИТ"
    ),
    CHAIN_LIGHTNING(
        title = "Дуга молнии",
        description = "Разряд поражает соседних врагов",
        maxLevel = 4,
        accent = VioletBright,
        rarityLabel = "ЭНЕРГИЯ"
    ),
    QUANTUM_DASH(
        title = "Квантовый рывок",
        description = "Быстрее откат рывка и мощнее волна",
        maxLevel = 4,
        accent = PulseMint,
        rarityLabel = "МАНЁВР"
    ),
    GRAV_MAGNET(
        title = "Гравимагнит",
        description = "+45% к радиусу притяжения кристаллов",
        maxLevel = 4,
        accent = SolarAmber,
        rarityLabel = "СБОР"
    ),
    PIERCING(
        title = "Пробитие",
        description = "Снаряды проходят сквозь +1 цель",
        maxLevel = 4,
        accent = CoralCrimson,
        rarityLabel = "УРОН"
    ),
    PULSE_NOVA(
        title = "Пульс-волна",
        description = "Периодическое кольцо энергии отбрасывает врагов",
        maxLevel = 4,
        accent = ElectricMagenta,
        rarityLabel = "АУРА"
    ),
    HULL_REPAIR(
        title = "Ремкомплект",
        description = "+1 макс. корпус и полное восстановление",
        maxLevel = 99,
        accent = RarityCommon,
        rarityLabel = "КОРПУС"
    )
}

data class UpgradeChoice(
    val type: UpgradeType,
    val nextLevel: Int
)

class PlayerState {
    var x: Float = 500f
    var y: Float = 1000f
    var vx: Float = 0f
    var vy: Float = 0f
    var angle: Float = -Math.PI.toFloat() / 2f
    var bankTilt: Float = 0f
    var radius: Float = 24f
    var hp: Int = 5
    var maxHp: Int = 5
    var invulnTimer: Float = 0f
    var hitFlash: Float = 0f

    // Dash state
    var dashTimer: Float = 0f
    var dashCooldown: Float = 0f
    var dashMaxCooldown: Float = 2.6f
    var dashDirX: Float = 0f
    var dashDirY: Float = -1f

    // Weapon & progression
    var fireTimer: Float = 0f
    var novaTimer: Float = 0f
    var orbitAngle: Float = 0f
    var xp: Int = 0
    var xpToNext: Int = 80
    var level: Int = 1
    var upgrades: MutableMap<UpgradeType, Int> = mutableMapOf()

    fun levelOf(type: UpgradeType): Int = upgrades[type] ?: 0
}

class Bullet(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var damage: Float,
    var radius: Float,
    var pierceLeft: Int,
    var life: Float,
    val hitIds: MutableSet<Int> = mutableSetOf()
)

class Enemy(
    val id: Int,
    val kind: EnemyKind,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var hp: Float,
    val maxHp: Float,
    var speed: Float,
    var angle: Float = 0f,
    var phaseTimer: Float = 0f,
    var shootTimer: Float = 1.8f,
    var hitFlash: Float = 0f,
    val scoreValue: Int,
    val xpValue: Int,
    var telegraphTimer: Float = 0f
)

class EnemyProjectile(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var life: Float,
    val color: Color
)

class Crystal(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val xp: Int,
    val score: Int,
    var life: Float = 16f,
    var isBig: Boolean = false
)

class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var size: Float,
    var life: Float,
    val maxLife: Float,
    val color: Color
)

class Shockwave(
    var x: Float,
    var y: Float,
    var radius: Float,
    val maxRadius: Float,
    var life: Float,
    val maxLife: Float,
    val color: Color,
    val strokeWidth: Float = 6f
)

class LightningBolt(
    val points: List<Pair<Float, Float>>,
    var life: Float,
    val maxLife: Float,
    val color: Color = VioletBright
)

class FloatingText(
    var x: Float,
    var y: Float,
    val text: String,
    val color: Color,
    var life: Float,
    val maxLife: Float,
    val scale: Float = 1f
)

class Afterimage(
    val x: Float,
    val y: Float,
    val angle: Float,
    var life: Float,
    val maxLife: Float
)

class Star(
    var x: Float,
    var y: Float,
    val speed: Float,
    val radius: Float,
    val alpha: Float,
    val tint: Color
)

data class GameHudSnapshot(
    val phase: GamePhase = GamePhase.MENU,
    val score: Int = 0,
    val wave: Int = 1,
    val hp: Int = 5,
    val maxHp: Int = 5,
    val level: Int = 1,
    val xp: Int = 0,
    val xpToNext: Int = 80,
    val combo: Int = 1,
    val comboFraction: Float = 0f,
    val dashReadyFraction: Float = 1f,
    val bossHpFraction: Float? = null,
    val bossWarningActive: Boolean = false,
    val upgradeChoices: List<UpgradeChoice> = emptyList(),
    val enemiesDefeated: Int = 0,
    val maxCombo: Int = 1,
    val timeSurvivedSec: Int = 0,
    val isNewRecord: Boolean = false
)
