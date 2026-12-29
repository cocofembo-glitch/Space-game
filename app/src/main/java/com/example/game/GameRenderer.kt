package com.example.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import kotlin.math.hypot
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
    val t = engine.visualTime

    val shakeX = if (engine.shakeIntensity > 0.2f) (Random.nextFloat() - 0.5f) * 2f * engine.shakeIntensity * s else 0f
    val shakeY = if (engine.shakeIntensity > 0.2f) (Random.nextFloat() - 0.5f) * 2f * engine.shakeIntensity * s else 0f

    translate(left = shakeX, top = shakeY) {
        // 1. Deep cosmic nebula washes & distant ringed planet (pure lightweight procedural art)
        drawCosmicBackdrop(t, skin, scaleX, scaleY, s)

        // 2. Subtle tactical grid lines
        drawArenaGrid(engine.worldWidth, engine.worldHeight, scaleX, scaleY, engine.player.x, engine.player.y, skin)

        // 3. Multi-layer parallax starfield with cross-flare glints
        for ((idx, star) in engine.stars.withIndex()) {
            val sx = star.x * scaleX
            val sy = star.y * scaleY
            val r = star.radius * s
            if (engine.player.dashTimer > 0f) {
                drawLine(
                    color = star.tint.copy(alpha = star.alpha * 0.85f),
                    start = Offset(sx, sy),
                    end = Offset(sx, sy - 34f * s),
                    strokeWidth = r * 0.95f,
                    cap = StrokeCap.Round
                )
            } else {
                val twinkle = 0.72f + 0.28f * sin(t * 2.8f + idx * 1.7f)
                val a = (star.alpha * twinkle).coerceIn(0.1f, 1f)
                drawCircle(color = star.tint.copy(alpha = a), radius = r, center = Offset(sx, sy))
                if (star.radius >= 3.5f) {
                    // Subtle 4-point starburst glint
                    val flare = r * 3.1f
                    drawLine(
                        color = FrostWhite.copy(alpha = a * 0.55f),
                        start = Offset(sx - flare, sy),
                        end = Offset(sx + flare, sy),
                        strokeWidth = 1.2f * s,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = FrostWhite.copy(alpha = a * 0.55f),
                        start = Offset(sx, sy - flare),
                        end = Offset(sx, sy + flare),
                        strokeWidth = 1.2f * s,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // 4. Expanding shockwaves
        for (sw in engine.shockwaves) {
            val progress = (sw.life / sw.maxLife).coerceIn(0f, 1f)
            val rad = (sw.radius * s).coerceAtLeast(1f)
            drawCircle(
                color = sw.color.copy(alpha = progress * 0.30f),
                radius = rad,
                center = Offset(sw.x * scaleX, sw.y * scaleY),
                style = Stroke(width = sw.strokeWidth * s * 2.3f * progress)
            )
            drawCircle(
                color = sw.color.copy(alpha = progress * 0.9f),
                radius = rad,
                center = Offset(sw.x * scaleX, sw.y * scaleY),
                style = Stroke(width = sw.strokeWidth * s * (0.4f + progress * 0.8f))
            )
        }

        // 5. Glowing XP Crystals
        for ((idx, c) in engine.crystals.withIndex()) {
            val cx = c.x * scaleX
            val cy = c.y * scaleY
            val pulse = 0.90f + 0.14f * sin(t * 7f + idx)
            val r = (if (c.isBig) 14.5f else 10.5f) * s * pulse
            drawCircle(
                color = SolarAmber.copy(alpha = 0.25f),
                radius = r * 2.1f,
                center = Offset(cx, cy)
            )
            val diamond = Path().apply {
                moveTo(cx, cy - r * 1.25f)
                lineTo(cx + r * 0.88f, cy)
                lineTo(cx, cy + r * 1.25f)
                lineTo(cx - r * 0.88f, cy)
                close()
            }
            drawPath(diamond, color = SolarAmber)
            drawPath(diamond, color = FrostWhite.copy(alpha = 0.92f), style = Stroke(width = 1.6f * s))
        }

        // 6. Tactical Lock-On Reticle on nearest enemy during active play
        if (engine.phase == GamePhase.PLAYING) {
            var nearest: Enemy? = null
            var bestDist = Float.MAX_VALUE
            for (e in engine.enemies) {
                val d = hypot(e.x - engine.player.x, e.y - engine.player.y)
                if (d < bestDist && e.x in -20f..(engine.worldWidth + 20f) && e.y in -20f..(engine.worldHeight + 20f)) {
                    bestDist = d
                    nearest = e
                }
            }
            nearest?.let { target ->
                drawLockOnReticle(
                    cx = target.x * scaleX,
                    cy = target.y * scaleY,
                    radius = (target.radius + 14f) * s,
                    angleDeg = t * 95f,
                    color = skin.primary
                )
            }
        }

        // 7. Enemy plasma projectiles
        for (p in engine.enemyProjectiles) {
            val px = p.x * scaleX
            val py = p.y * scaleY
            val r = p.radius * s
            drawCircle(color = p.color.copy(alpha = 0.30f), radius = r * 2.4f, center = Offset(px, py))
            drawCircle(color = p.color, radius = r * 1.05f, center = Offset(px, py))
            drawCircle(color = FrostWhite, radius = r * 0.48f, center = Offset(px, py))
        }

        // 8. Multi-layered glowing player laser bolts
        for (b in engine.bullets) {
            val bx = b.x * scaleX
            val by = b.y * scaleY
            val tailX = (b.x - b.vx * 0.026f) * scaleX
            val tailY = (b.y - b.vy * 0.026f) * scaleY
            val r = b.radius * s
            // Outer bloom
            drawLine(
                color = skin.primary.copy(alpha = 0.30f),
                start = Offset(tailX, tailY),
                end = Offset(bx, by),
                strokeWidth = r * 3.1f,
                cap = StrokeCap.Round
            )
            // Mid laser body
            drawLine(
                color = skin.primary,
                start = Offset((b.x - b.vx * 0.020f) * scaleX, (b.y - b.vy * 0.020f) * scaleY),
                end = Offset(bx, by),
                strokeWidth = r * 1.65f,
                cap = StrokeCap.Round
            )
            // White-hot core tip
            drawLine(
                color = FrostWhite,
                start = Offset((b.x - b.vx * 0.010f) * scaleX, (b.y - b.vy * 0.010f) * scaleY),
                end = Offset(bx, by),
                strokeWidth = r * 0.85f,
                cap = StrokeCap.Round
            )
        }

        // 9. Chain lightning bolts
        for (bolt in engine.lightningBolts) {
            val alpha = (bolt.life / bolt.maxLife).coerceIn(0f, 1f)
            if (bolt.points.size >= 2) {
                val path = Path().apply {
                    moveTo(bolt.points[0].first * scaleX, bolt.points[0].second * scaleY)
                    for (i in 1 until bolt.points.size) {
                        lineTo(bolt.points[i].first * scaleX, bolt.points[i].second * scaleY)
                    }
                }
                drawPath(path, color = bolt.color.copy(alpha = alpha * 0.65f), style = Stroke(width = 10f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(path, color = FrostWhite.copy(alpha = alpha), style = Stroke(width = 3.2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }

        // 10. Enemies
        for (e in engine.enemies) {
            drawEnemy(e, engine.enemyColor(e.kind), t, scaleX, scaleY, s)
        }

        // 11. Dash afterimages
        for (a in engine.afterimages) {
            val alpha = (a.life / a.maxLife).coerceIn(0f, 1f) * 0.52f
            drawShipShape(
                cx = a.x * scaleX,
                cy = a.y * scaleY,
                radius = engine.player.radius * s,
                angleRad = a.angle,
                primary = PulseMint.copy(alpha = alpha),
                glow = FrostWhite.copy(alpha = alpha * 0.6f),
                secondary = skin.primary.copy(alpha = alpha * 0.45f),
                withEngine = false
            )
        }

        // 12. Orbital shield spheres with energy connecting ring
        val orbitalCount = engine.player.levelOf(UpgradeType.ORBITAL_SHIELD)
        if (orbitalCount > 0) {
            val pcx = engine.player.x * scaleX
            val pcy = engine.player.y * scaleY
            val orbitR = 86f * s
            drawCircle(
                color = SolarAmber.copy(alpha = 0.22f),
                radius = orbitR,
                center = Offset(pcx, pcy),
                style = Stroke(width = 2.0f * s)
            )
            for (i in 0 until orbitalCount) {
                val a = engine.player.orbitAngle + (i.toFloat() / orbitalCount) * 2f * PI.toFloat()
                val ox = pcx + cos(a) * orbitR
                val oy = pcy + sin(a) * orbitR
                drawCircle(color = SolarAmber.copy(alpha = 0.34f), radius = 24f * s, center = Offset(ox, oy))
                drawCircle(color = SolarAmber, radius = 11f * s, center = Offset(ox, oy))
                drawCircle(color = FrostWhite, radius = 5.5f * s, center = Offset(ox, oy))
            }
        }

        // 13. Player starship with aura & invulnerability shield shimmer
        val blinkHidden = engine.player.invulnTimer > 0f && engine.player.dashTimer <= 0f &&
            ((engine.player.invulnTimer * 16f).toInt() % 2 == 0) && engine.phase == GamePhase.PLAYING
        if (!blinkHidden) {
            val px = engine.player.x * scaleX
            val py = engine.player.y * scaleY
            val pr = engine.player.radius * s
            val auraRadius = (pr * 3.1f).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (engine.player.dashTimer > 0f) PulseMint else skin.primary).copy(alpha = 0.38f),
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
                radius = pr * 1.12f,
                angleRad = engine.player.angle,
                primary = if (engine.player.hitFlash > 0f) CoralCrimson else if (engine.player.dashTimer > 0f) PulseMint else skin.primary,
                glow = skin.glow,
                secondary = skin.secondary,
                withEngine = true
            )

            if (engine.player.invulnTimer > 0f) {
                drawCircle(
                    color = PulseMint.copy(alpha = 0.55f),
                    radius = pr * 1.75f,
                    center = Offset(px, py),
                    style = Stroke(width = 2.6f * s)
                )
            }
        }

        // 14. Sparks & debris particles
        for (p in engine.particles) {
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            drawCircle(
                color = p.color.copy(alpha = alpha),
                radius = (p.size * s * (0.4f + alpha * 0.6f)).coerceAtLeast(0.8f),
                center = Offset(p.x * scaleX, p.y * scaleY)
            )
        }

        // 15. Floating combat score popups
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

    // Subtle dark edge vignette for cinema contrast
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, Color(0x6602040D)),
            center = Offset(size.width / 2f, size.height / 2f),
            radius = maxOf(size.width, size.height) * 0.78f
        )
    )

    // Full-screen damage / boss-kill flash
    if (engine.screenFlashAlpha > 0.01f) {
        val flashColor = if (engine.player.hitFlash > 0f) CoralCrimson else FrostWhite
        drawRect(color = flashColor.copy(alpha = engine.screenFlashAlpha * 0.42f))
    }
}

private fun DrawScope.drawCosmicBackdrop(
    t: Float,
    skin: ShipSkin,
    scaleX: Float,
    scaleY: Float,
    s: Float
) {
    // Drifting ambient nebula clouds
    val n1x = size.width * (0.18f + 0.05f * sin(t * 0.18f))
    val n1y = size.height * (0.24f + 0.03f * cos(t * 0.14f))
    val n1r = (460f * s).coerceAtLeast(1f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(skin.primary.copy(alpha = 0.13f), Color.Transparent),
            center = Offset(n1x, n1y),
            radius = n1r
        ),
        radius = n1r,
        center = Offset(n1x, n1y)
    )

    val n2x = size.width * (0.82f + 0.04f * cos(t * 0.16f))
    val n2y = size.height * (0.72f + 0.03f * sin(t * 0.12f))
    val n2r = (500f * s).coerceAtLeast(1f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(ElectricMagenta.copy(alpha = 0.11f), Color.Transparent),
            center = Offset(n2x, n2y),
            radius = n2r
        ),
        radius = n2r,
        center = Offset(n2x, n2y)
    )

    // Faint distant ringed planet silhouette in the upper-right sky
    val px = size.width * 0.84f
    val py = (size.height * 0.16f) + ((t * 6f) % (size.height * 0.06f)) * 0.25f
    val pr = (130f * s).coerceAtLeast(1f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF19264E), Color(0xFF0A0F24)),
            center = Offset(px - pr * 0.3f, py - pr * 0.3f),
            radius = pr * 1.4f
        ),
        radius = pr,
        center = Offset(px, py)
    )
    drawCircle(
        color = PulseCyan.copy(alpha = 0.20f),
        radius = pr,
        center = Offset(px, py),
        style = Stroke(width = 2.4f * s)
    )
    rotate(degrees = -18f, pivot = Offset(px, py)) {
        drawOval(
            color = skin.primary.copy(alpha = 0.18f),
            topLeft = Offset(px - pr * 1.75f, py - pr * 0.32f),
            size = Size(pr * 3.5f, pr * 0.64f),
            style = Stroke(width = 6f * s)
        )
        drawOval(
            color = SolarAmber.copy(alpha = 0.10f),
            topLeft = Offset(px - pr * 2.0f, py - pr * 0.38f),
            size = Size(pr * 4.0f, pr * 0.76f),
            style = Stroke(width = 2.5f * s)
        )
    }
}

private fun DrawScope.drawArenaGrid(
    worldWidth: Float,
    worldHeight: Float,
    scaleX: Float,
    scaleY: Float,
    playerX: Float,
    playerY: Float,
    skin: ShipSkin
) {
    val step = 125f
    val lineColor = VoidOutline.copy(alpha = 0.18f)
    var x = 0f
    while (x <= worldWidth) {
        drawLine(
            color = lineColor,
            start = Offset(x * scaleX, 0f),
            end = Offset(x * scaleX, size.height),
            strokeWidth = 1.1f
        )
        x += step
    }
    var y = 0f
    while (y <= worldHeight) {
        drawLine(
            color = lineColor,
            start = Offset(0f, y * scaleY),
            end = Offset(size.width, y * scaleY),
            strokeWidth = 1.1f
        )
        y += step
    }
    val px = playerX * scaleX
    val py = playerY * scaleY
    val spotRadius = (300f * minOf(scaleX, scaleY)).coerceAtLeast(1f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(skin.primary.copy(alpha = 0.10f), Color.Transparent),
            center = Offset(px, py),
            radius = spotRadius
        ),
        radius = spotRadius,
        center = Offset(px, py)
    )
}

private fun DrawScope.drawLockOnReticle(
    cx: Float,
    cy: Float,
    radius: Float,
    angleDeg: Float,
    color: Color
) {
    val r = radius.coerceAtLeast(16f)
    rotate(degrees = angleDeg, pivot = Offset(cx, cy)) {
        val stroke = 2.2f
        val seg = 48f
        for (i in 0 until 4) {
            drawArc(
                color = color.copy(alpha = 0.55f),
                startAngle = i * 90f - seg / 2f,
                sweepAngle = seg,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
    }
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
            // Twin outer plasma jets
            for (side in listOf(-0.42f, 0.42f)) {
                val tx = cx + radius * side
                val outer = Path().apply {
                    moveTo(tx - radius * 0.18f, cy + radius * 0.60f)
                    lineTo(tx, cy + radius * 1.48f)
                    lineTo(tx + radius * 0.18f, cy + radius * 0.60f)
                    close()
                }
                drawPath(outer, color = secondary.copy(alpha = 0.80f))
                val core = Path().apply {
                    moveTo(tx - radius * 0.09f, cy + radius * 0.64f)
                    lineTo(tx, cy + radius * 1.12f)
                    lineTo(tx + radius * 0.09f, cy + radius * 0.64f)
                    close()
                }
                drawPath(core, color = FrostWhite.copy(alpha = 0.92f))
            }
        }

        // Wingtip cannon pods
        for (side in listOf(-1f, 1f)) {
            drawLine(
                color = secondary,
                start = Offset(cx + radius * side * 0.96f, cy + radius * 0.20f),
                end = Offset(cx + radius * side * 0.96f, cy + radius * 0.88f),
                strokeWidth = (radius * 0.17f).coerceAtLeast(2.2f),
                cap = StrokeCap.Round
            )
        }

        // Sleek swept outer wings
        val body = Path().apply {
            moveTo(cx, cy - radius * 1.38f)
            lineTo(cx + radius * 0.34f, cy - radius * 0.35f)
            lineTo(cx + radius * 1.15f, cy + radius * 0.66f)
            lineTo(cx + radius * 0.86f, cy + radius * 0.88f)
            lineTo(cx + radius * 0.42f, cy + radius * 0.56f)
            lineTo(cx, cy + radius * 0.84f)
            lineTo(cx - radius * 0.42f, cy + radius * 0.56f)
            lineTo(cx - radius * 0.86f, cy + radius * 0.88f)
            lineTo(cx - radius * 1.15f, cy + radius * 0.66f)
            lineTo(cx - radius * 0.34f, cy - radius * 0.35f)
            close()
        }
        drawPath(body, color = Color(0xFF1A2542))
        drawPath(body, color = primary.copy(alpha = 0.88f))
        drawPath(body, color = glow, style = Stroke(width = (radius * 0.11f).coerceAtLeast(1.6f), join = StrokeJoin.Round))

        // Metallic armor stripes on wings
        for (side in listOf(-1f, 1f)) {
            drawLine(
                color = secondary.copy(alpha = 0.9f),
                start = Offset(cx + radius * side * 0.35f, cy + radius * 0.05f),
                end = Offset(cx + radius * side * 0.85f, cy + radius * 0.62f),
                strokeWidth = (radius * 0.12f).coerceAtLeast(1.5f),
                cap = StrokeCap.Round
            )
        }

        // Luminous cockpit canopy
        val core = Path().apply {
            moveTo(cx, cy - radius * 0.78f)
            lineTo(cx + radius * 0.27f, cy + radius * 0.08f)
            lineTo(cx, cy + radius * 0.40f)
            lineTo(cx - radius * 0.27f, cy + radius * 0.08f)
            close()
        }
        drawPath(core, color = FrostWhite)
    }
}

private fun DrawScope.drawEnemy(
    e: Enemy,
    baseColor: Color,
    t: Float,
    scaleX: Float,
    scaleY: Float,
    s: Float
) {
    val cx = e.x * scaleX
    val cy = e.y * scaleY
    val r = e.radius * s
    val color = if (e.hitFlash > 0f) FrostWhite else baseColor

    // Dual ambient neon glow halo
    drawCircle(
        color = baseColor.copy(alpha = if (e.kind == EnemyKind.BOSS) 0.28f else 0.20f),
        radius = r * (if (e.kind == EnemyKind.BOSS) 1.72f else 1.78f),
        center = Offset(cx, cy)
    )

    val deg = Math.toDegrees(e.angle.toDouble()).toFloat()
    rotate(degrees = deg, pivot = Offset(cx, cy)) {
        when (e.kind) {
            EnemyKind.DRONE, EnemyKind.MINI_SHARD -> {
                val path = Path().apply {
                    moveTo(cx + r * 1.30f, cy)
                    lineTo(cx - r * 0.28f, cy + r * 0.96f)
                    lineTo(cx - r * 0.78f, cy + r * 0.32f)
                    lineTo(cx - r * 0.52f, cy)
                    lineTo(cx - r * 0.78f, cy - r * 0.32f)
                    lineTo(cx - r * 0.28f, cy - r * 0.96f)
                    close()
                }
                drawPath(path, color = color.copy(alpha = 0.32f))
                drawPath(path, color = color, style = Stroke(width = 4.2f * s, join = StrokeJoin.Round))
                drawCircle(color = FrostWhite, radius = r * 0.24f, center = Offset(cx + r * 0.1f, cy))
            }
            EnemyKind.BRUISER -> {
                val outer = polygonPath(cx, cy, r, 6)
                drawPath(outer, color = color.copy(alpha = 0.30f))
                drawPath(outer, color = color, style = Stroke(width = 5.5f * s, join = StrokeJoin.Round))
                rotate(degrees = -t * 60f, pivot = Offset(cx, cy)) {
                    val inner = polygonPath(cx, cy, r * 0.58f, 6)
                    drawPath(inner, color = color.copy(alpha = 0.85f))
                    drawPath(inner, color = FrostWhite.copy(alpha = 0.75f), style = Stroke(width = 2.0f * s))
                }
            }
            EnemyKind.SPITTER -> {
                val path = Path().apply {
                    moveTo(cx + r * 1.25f, cy)
                    lineTo(cx - r * 0.78f, cy + r * 1.05f)
                    lineTo(cx - r * 0.45f, cy)
                    lineTo(cx - r * 0.78f, cy - r * 1.05f)
                    close()
                }
                drawPath(path, color = color.copy(alpha = 0.30f))
                drawPath(path, color = color, style = Stroke(width = 4.6f * s, join = StrokeJoin.Round))
                val coreColor = if (e.telegraphTimer > 0f) FrostWhite else ElectricMagenta
                drawCircle(color = coreColor, radius = r * (if (e.telegraphTimer > 0f) 0.48f else 0.30f), center = Offset(cx + r * 0.22f, cy))
            }
            EnemyKind.SPLITTER -> {
                val path = polygonPath(cx, cy, r, 5)
                drawPath(path, color = color.copy(alpha = 0.30f))
                drawPath(path, color = color, style = Stroke(width = 4.6f * s, join = StrokeJoin.Round))
                drawLine(color = FrostWhite.copy(alpha = 0.75f), start = Offset(cx - r * 0.5f, cy), end = Offset(cx + r * 0.5f, cy), strokeWidth = 2.6f * s)
                drawLine(color = FrostWhite.copy(alpha = 0.75f), start = Offset(cx, cy - r * 0.5f), end = Offset(cx, cy + r * 0.5f), strokeWidth = 2.6f * s)
                drawCircle(color = SolarAmber, radius = r * 0.25f, center = Offset(cx, cy))
            }
            EnemyKind.BOSS -> {
                val outer = polygonPath(cx, cy, r, 8)
                drawPath(outer, color = color.copy(alpha = 0.26f))
                drawPath(outer, color = color, style = Stroke(width = 7.5f * s, join = StrokeJoin.Round))
                rotate(degrees = -t * 75f, pivot = Offset(cx, cy)) {
                    val mid = polygonPath(cx, cy, r * 0.68f, 4)
                    drawPath(mid, color = SolarAmber.copy(alpha = 0.38f))
                    drawPath(mid, color = SolarAmber, style = Stroke(width = 4.8f * s, join = StrokeJoin.Round))
                }
                val pulse = 0.90f + 0.14f * sin(t * 9f)
                drawCircle(color = if (e.hitFlash > 0f) FrostWhite else CoralCrimson, radius = r * 0.32f * pulse, center = Offset(cx, cy))
                drawCircle(color = FrostWhite, radius = r * 0.16f * pulse, center = Offset(cx, cy))

                // 4 orbiting guard nodes connected by glowing energy arcs
                for (i in 0 until 4) {
                    val a = (i / 4f) * 2f * PI.toFloat()
                    val nx = cx + cos(a) * r * 1.24f
                    val ny = cy + sin(a) * r * 1.24f
                    drawLine(
                        color = SolarAmber.copy(alpha = 0.45f),
                        start = Offset(cx + cos(a) * r * 0.9f, cy + sin(a) * r * 0.9f),
                        end = Offset(nx, ny),
                        strokeWidth = 3f * s
                    )
                    drawCircle(color = SolarAmber.copy(alpha = 0.35f), radius = 16f * s, center = Offset(nx, ny))
                    drawCircle(color = SolarAmber, radius = 9.5f * s, center = Offset(nx, ny))
                    drawCircle(color = FrostWhite, radius = 4.5f * s, center = Offset(nx, ny))
                }
            }
        }
    }

    if (e.kind == EnemyKind.BRUISER && e.hp < e.maxHp) {
        val frac = (e.hp / e.maxHp).coerceIn(0f, 1f)
        drawArc(
            color = FrostWhite.copy(alpha = 0.85f),
            startAngle = -90f,
            sweepAngle = 360f * frac,
            useCenter = false,
            topLeft = Offset(cx - r * 1.22f, cy - r * 1.22f),
            size = Size(r * 2.44f, r * 2.44f),
            style = Stroke(width = 3.2f * s, cap = StrokeCap.Round)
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
