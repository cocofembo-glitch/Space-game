package com.example.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.ElectricMagenta
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.PulseCyan
import com.example.ui.theme.PulseMint
import com.example.ui.theme.ShipSkin
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.VoidOutline
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val floatingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    textAlign = Paint.Align.CENTER
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
}

fun DrawScope.renderGameWorld(
    engine: GameEngine,
    skin: ShipSkin
) {
    if (size.width <= 1f || size.height <= 1f) return
    val scaleX = size.width / engine.worldWidth.coerceAtLeast(1f)
    val scaleY = size.height / engine.worldHeight.coerceAtLeast(1f)
    val s = minOf(scaleX, scaleY).coerceAtLeast(0.01f)

    // Camera shake offset
    val shakeX = if (engine.shakeIntensity > 0.2f) (Random.nextFloat() - 0.5f) * 2f * engine.shakeIntensity * s else 0f
    val shakeY = if (engine.shakeIntensity > 0.2f) (Random.nextFloat() - 0.5f) * 2f * engine.shakeIntensity * s else 0f

    translate(left = shakeX, top = shakeY) {
        // Subtle arena grid lines for depth and spatial orientation
        drawArenaGrid(engine.worldWidth, engine.worldHeight, scaleX, scaleY, engine.player.x, engine.player.y)

        // Parallax starfield
        for (star in engine.stars) {
            val sx = star.x * scaleX
            val sy = star.y * scaleY
            val r = star.radius * s
            if (engine.player.dashTimer > 0f) {
                drawLine(
                    color = star.tint.copy(alpha = star.alpha * 0.7f),
                    start = Offset(sx, sy),
                    end = Offset(sx, sy - 26f * s),
                    strokeWidth = r * 0.9f,
                    cap = StrokeCap.Round
                )
            } else {
                drawCircle(
                    color = star.tint.copy(alpha = star.alpha),
                    radius = r,
                    center = Offset(sx, sy)
                )
            }
        }

        // Shockwaves
        for (sw in engine.shockwaves) {
            val progress = (sw.life / sw.maxLife).coerceIn(0f, 1f)
            drawCircle(
                color = sw.color.copy(alpha = progress * 0.85f),
                radius = sw.radius * s,
                center = Offset(sw.x * scaleX, sw.y * scaleY),
                style = Stroke(width = sw.strokeWidth * s * (0.4f + progress * 0.8f))
            )
        }

        // XP Crystals
        for (c in engine.crystals) {
            val cx = c.x * scaleX
            val cy = c.y * scaleY
            val r = (if (c.isBig) 14f else 10f) * s
            drawCircle(
                color = SolarAmber.copy(alpha = 0.22f),
                radius = r * 1.9f,
                center = Offset(cx, cy)
            )
            val diamond = Path().apply {
                moveTo(cx, cy - r * 1.2f)
                lineTo(cx + r * 0.85f, cy)
                lineTo(cx, cy + r * 1.2f)
                lineTo(cx - r * 0.85f, cy)
                close()
            }
            drawPath(diamond, color = SolarAmber)
            drawPath(diamond, color = FrostWhite.copy(alpha = 0.85f), style = Stroke(width = 1.6f * s))
        }

        // Enemy projectiles
        for (p in engine.enemyProjectiles) {
            val px = p.x * scaleX
            val py = p.y * scaleY
            val r = p.radius * s
            drawCircle(color = p.color.copy(alpha = 0.28f), radius = r * 2.1f, center = Offset(px, py))
            drawCircle(color = p.color, radius = r, center = Offset(px, py))
            drawCircle(color = FrostWhite, radius = r * 0.45f, center = Offset(px, py))
        }

        // Player bullets
        for (b in engine.bullets) {
            val bx = b.x * scaleX
            val by = b.y * scaleY
            val tailX = (b.x - b.vx * 0.022f) * scaleX
            val tailY = (b.y - b.vy * 0.022f) * scaleY
            val r = b.radius * s
            drawLine(
                color = skin.primary.copy(alpha = 0.45f),
                start = Offset(tailX, tailY),
                end = Offset(bx, by),
                strokeWidth = r * 2.1f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = skin.glow,
                start = Offset((b.x - b.vx * 0.011f) * scaleX, (b.y - b.vy * 0.011f) * scaleY),
                end = Offset(bx, by),
                strokeWidth = r * 0.95f,
                cap = StrokeCap.Round
            )
        }

        // Chain lightning bolts
        for (bolt in engine.lightningBolts) {
            val alpha = (bolt.life / bolt.maxLife).coerceIn(0f, 1f)
            if (bolt.points.size >= 2) {
                val path = Path().apply {
                    moveTo(bolt.points[0].first * scaleX, bolt.points[0].second * scaleY)
                    for (i in 1 until bolt.points.size) {
                        lineTo(bolt.points[i].first * scaleX, bolt.points[i].second * scaleY)
                    }
                }
                drawPath(path, color = bolt.color.copy(alpha = alpha * 0.7f), style = Stroke(width = 9f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(path, color = FrostWhite.copy(alpha = alpha), style = Stroke(width = 3.2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }

        // Enemies
        for (e in engine.enemies) {
            drawEnemy(e, engine.enemyColor(e.kind), scaleX, scaleY, s)
        }

        // Dash afterimages
        for (a in engine.afterimages) {
            val alpha = (a.life / a.maxLife).coerceIn(0f, 1f) * 0.48f
            drawShipShape(
                cx = a.x * scaleX,
                cy = a.y * scaleY,
                radius = engine.player.radius * s,
                angleRad = a.angle,
                primary = PulseMint.copy(alpha = alpha),
                glow = FrostWhite.copy(alpha = alpha * 0.6f),
                secondary = skin.primary.copy(alpha = alpha * 0.4f),
                withEngine = false
            )
        }

        // Orbital shield spheres
        val orbitalCount = engine.player.levelOf(UpgradeType.ORBITAL_SHIELD)
        if (orbitalCount > 0) {
            val pcx = engine.player.x * scaleX
            val pcy = engine.player.y * scaleY
            val orbitR = 86f * s
            drawCircle(
                color = SolarAmber.copy(alpha = 0.16f),
                radius = orbitR,
                center = Offset(pcx, pcy),
                style = Stroke(width = 1.6f * s)
            )
            for (i in 0 until orbitalCount) {
                val a = engine.player.orbitAngle + (i.toFloat() / orbitalCount) * 2f * PI.toFloat()
                val ox = pcx + cos(a) * orbitR
                val oy = pcy + sin(a) * orbitR
                drawCircle(color = SolarAmber.copy(alpha = 0.30f), radius = 22f * s, center = Offset(ox, oy))
                drawCircle(color = SolarAmber, radius = 11f * s, center = Offset(ox, oy))
                drawCircle(color = FrostWhite, radius = 5f * s, center = Offset(ox, oy))
            }
        }

        // Player starship
        val blinkHidden = engine.player.invulnTimer > 0f && engine.player.dashTimer <= 0f &&
            ((engine.player.invulnTimer * 16f).toInt() % 2 == 0) && engine.phase == GamePhase.PLAYING
        if (!blinkHidden) {
            val px = engine.player.x * scaleX
            val py = engine.player.y * scaleY
            val pr = engine.player.radius * s

            // Subtle ambient aura beneath player
            val auraRadius = (pr * 2.9f).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (engine.player.dashTimer > 0f) PulseMint else skin.primary).copy(alpha = 0.32f),
                        Color.Transparent
                    ),
                    center = Offset(px, py),
                    radius = auraRadius
                ),
                radius = auraRadius,
                center = Offset(px, py)
            )

            drawShipShape(
                cx = px,
                cy = py,
                radius = pr,
                angleRad = engine.player.angle,
                primary = if (engine.player.hitFlash > 0f) CoralCrimson else if (engine.player.dashTimer > 0f) PulseMint else skin.primary,
                glow = skin.glow,
                secondary = skin.secondary,
                withEngine = true
            )
        }

        // Particles
        for (p in engine.particles) {
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            drawCircle(
                color = p.color.copy(alpha = alpha),
                radius = p.size * s * (0.4f + alpha * 0.6f),
                center = Offset(p.x * scaleX, p.y * scaleY)
            )
        }

        // Floating text popups
        for (f in engine.floatingTexts) {
            val alpha = ((f.life / f.maxLife) * 1.4f).coerceIn(0f, 1f)
            floatingPaint.color = f.color.copy(alpha = alpha).toArgb()
            floatingPaint.textSize = (32f * f.scale * s).coerceAtLeast(18f)
            drawContext.canvas.nativeCanvas.drawText(
                f.text,
                f.x * scaleX,
                f.y * scaleY,
                floatingPaint
            )
        }
    }

    // Full-screen damage / boss-kill flash overlay
    if (engine.screenFlashAlpha > 0.01f) {
        val flashColor = if (engine.player.hitFlash > 0f) CoralCrimson else FrostWhite
        drawRect(color = flashColor.copy(alpha = engine.screenFlashAlpha * 0.4f))
    }
}

private fun DrawScope.drawArenaGrid(
    worldWidth: Float,
    worldHeight: Float,
    scaleX: Float,
    scaleY: Float,
    playerX: Float,
    playerY: Float
) {
    val step = 125f
    val lineColor = VoidOutline.copy(alpha = 0.22f)
    var x = 0f
    while (x <= worldWidth) {
        drawLine(
            color = lineColor,
            start = Offset(x * scaleX, 0f),
            end = Offset(x * scaleX, size.height),
            strokeWidth = 1.2f
        )
        x += step
    }
    var y = 0f
    while (y <= worldHeight) {
        drawLine(
            color = lineColor,
            start = Offset(0f, y * scaleY),
            end = Offset(size.width, y * scaleY),
            strokeWidth = 1.2f
        )
        y += step
    }
    // Soft luminous spotlight around player ship
    val px = playerX * scaleX
    val py = playerY * scaleY
    val spotRadius = (280f * minOf(scaleX, scaleY)).coerceAtLeast(1f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(PulseCyan.copy(alpha = 0.07f), Color.Transparent),
            center = Offset(px, py),
            radius = spotRadius
        ),
        radius = spotRadius,
        center = Offset(px, py)
    )
}

fun DrawScope.drawShipShape(
    cx: Float,
    cy: Float,
    radius: Float,
    angleRad: Float,
    primary: Color,
    glow: Color,
    secondary: Color,
    withEngine: Boolean
) {
    val deg = Math.toDegrees(angleRad.toDouble()).toFloat() + 90f
    rotate(degrees = deg, pivot = Offset(cx, cy)) {
        if (withEngine) {
            val flare = Path().apply {
                moveTo(cx - radius * 0.34f, cy + radius * 0.56f)
                lineTo(cx, cy + radius * 1.48f)
                lineTo(cx + radius * 0.34f, cy + radius * 0.56f)
                close()
            }
            drawPath(flare, color = secondary.copy(alpha = 0.72f))
            val innerFlare = Path().apply {
                moveTo(cx - radius * 0.18f, cy + radius * 0.62f)
                lineTo(cx, cy + radius * 1.16f)
                lineTo(cx + radius * 0.18f, cy + radius * 0.62f)
                close()
            }
            drawPath(innerFlare, color = FrostWhite.copy(alpha = 0.9f))
        }

        // Outer sleek chevron wings
        val body = Path().apply {
            moveTo(cx, cy - radius * 1.28f)
            lineTo(cx + radius * 1.05f, cy + radius * 0.82f)
            lineTo(cx + radius * 0.38f, cy + radius * 0.50f)
            lineTo(cx, cy + radius * 0.78f)
            lineTo(cx - radius * 0.38f, cy + radius * 0.50f)
            lineTo(cx - radius * 1.05f, cy + radius * 0.82f)
            close()
        }
        drawPath(body, color = primary.copy(alpha = 0.92f))
        drawPath(body, color = glow, style = Stroke(width = (radius * 0.12f).coerceAtLeast(1.6f), join = StrokeJoin.Round))

        // Luminous cockpit core
        val core = Path().apply {
            moveTo(cx, cy - radius * 0.66f)
            lineTo(cx + radius * 0.28f, cy + radius * 0.18f)
            lineTo(cx, cy + radius * 0.42f)
            lineTo(cx - radius * 0.28f, cy + radius * 0.18f)
            close()
        }
        drawPath(core, color = FrostWhite)
    }
}

private fun DrawScope.drawEnemy(
    e: Enemy,
    baseColor: Color,
    scaleX: Float,
    scaleY: Float,
    s: Float
) {
    val cx = e.x * scaleX
    val cy = e.y * scaleY
    val r = e.radius * s
    val color = if (e.hitFlash > 0f) FrostWhite else baseColor

    // Soft glow halo
    drawCircle(
        color = baseColor.copy(alpha = if (e.kind == EnemyKind.BOSS) 0.24f else 0.18f),
        radius = r * (if (e.kind == EnemyKind.BOSS) 1.55f else 1.65f),
        center = Offset(cx, cy)
    )

    val deg = Math.toDegrees(e.angle.toDouble()).toFloat()
    rotate(degrees = deg, pivot = Offset(cx, cy)) {
        when (e.kind) {
            EnemyKind.DRONE, EnemyKind.MINI_SHARD -> {
                val path = Path().apply {
                    moveTo(cx + r * 1.25f, cy)
                    lineTo(cx - r * 0.35f, cy + r * 0.92f)
                    lineTo(cx - r * 0.85f, cy)
                    lineTo(cx - r * 0.35f, cy - r * 0.92f)
                    close()
                }
                drawPath(path, color = color.copy(alpha = 0.25f))
                drawPath(path, color = color, style = Stroke(width = 4.2f * s, join = StrokeJoin.Round))
                drawCircle(color = FrostWhite, radius = r * 0.24f, center = Offset(cx, cy))
            }
            EnemyKind.BRUISER -> {
                val path = polygonPath(cx, cy, r, 6)
                drawPath(path, color = color.copy(alpha = 0.28f))
                drawPath(path, color = color, style = Stroke(width = 5.5f * s, join = StrokeJoin.Round))
                drawPath(polygonPath(cx, cy, r * 0.52f, 6), color = color.copy(alpha = 0.85f))
            }
            EnemyKind.SPITTER -> {
                val path = polygonPath(cx, cy, r * 1.15f, 3)
                drawPath(path, color = color.copy(alpha = 0.26f))
                drawPath(path, color = color, style = Stroke(width = 4.6f * s, join = StrokeJoin.Round))
                val coreColor = if (e.telegraphTimer > 0f) FrostWhite else ElectricMagenta
                drawCircle(color = coreColor, radius = r * (if (e.telegraphTimer > 0f) 0.42f else 0.28f), center = Offset(cx, cy))
            }
            EnemyKind.SPLITTER -> {
                val path = polygonPath(cx, cy, r, 5)
                drawPath(path, color = color.copy(alpha = 0.26f))
                drawPath(path, color = color, style = Stroke(width = 4.6f * s, join = StrokeJoin.Round))
                drawLine(color = color, start = Offset(cx - r * 0.45f, cy), end = Offset(cx + r * 0.45f, cy), strokeWidth = 2.6f * s)
                drawLine(color = color, start = Offset(cx, cy - r * 0.45f), end = Offset(cx, cy + r * 0.45f), strokeWidth = 2.6f * s)
            }
            EnemyKind.BOSS -> {
                val outer = polygonPath(cx, cy, r, 8)
                drawPath(outer, color = color.copy(alpha = 0.22f))
                drawPath(outer, color = color, style = Stroke(width = 7f * s, join = StrokeJoin.Round))
                val mid = polygonPath(cx, cy, r * 0.65f, 4)
                drawPath(mid, color = SolarAmber.copy(alpha = 0.35f))
                drawPath(mid, color = SolarAmber, style = Stroke(width = 4.5f * s, join = StrokeJoin.Round))
                drawCircle(color = if (e.hitFlash > 0f) FrostWhite else CoralCrimson, radius = r * 0.28f, center = Offset(cx, cy))
                drawCircle(color = FrostWhite, radius = r * 0.14f, center = Offset(cx, cy))

                // 4 orbiting shield nodes
                for (i in 0 until 4) {
                    val a = (i / 4f) * 2f * PI.toFloat()
                    val nx = cx + cos(a) * r * 1.18f
                    val ny = cy + sin(a) * r * 1.18f
                    drawCircle(color = SolarAmber, radius = 9f * s, center = Offset(nx, ny))
                }
            }
        }
    }

    // Subtle HP arc for damaged Bruisers
    if (e.kind == EnemyKind.BRUISER && e.hp < e.maxHp) {
        val frac = (e.hp / e.maxHp).coerceIn(0f, 1f)
        drawArc(
            color = FrostWhite.copy(alpha = 0.8f),
            startAngle = -90f,
            sweepAngle = 360f * frac,
            useCenter = false,
            topLeft = Offset(cx - r * 1.2f, cy - r * 1.2f),
            size = androidx.compose.ui.geometry.Size(r * 2.4f, r * 2.4f),
            style = Stroke(width = 3f * s, cap = StrokeCap.Round)
        )
    }
}

private fun polygonPath(cx: Float, cy: Float, radius: Float, sides: Int): Path {
    return Path().apply {
        for (i in 0 until sides) {
            val a = (i.toFloat() / sides) * 2f * PI.toFloat()
            val x = cx + cos(a) * radius
            val y = cy + sin(a) * radius
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}
