package com.example.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.PulseCyan
import com.example.ui.theme.PulseMint
import com.example.ui.theme.SlateMist
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.VoidIndigo
import com.example.ui.theme.VoidOutline
import com.example.ui.theme.VoidSurface

@Composable
fun PulseGameScreen(viewModel: GameViewModel) {
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val hud by viewModel.hudState.collectAsStateWithLifecycle()
    val frameTick by viewModel.frameTick.collectAsStateWithLifecycle()

    // Auto-pause when the app leaves the foreground
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                viewModel.pauseIfPlaying()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Continuous 60fps+ simulation loop synced with display frames
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                val dt = if (lastNanos == 0L) 0.016f else (nanos - lastNanos) / 1_000_000_000f
                lastNanos = nanos
                viewModel.onFrame(dt)
            }
        }
    }

    // Back button pauses or returns to menu gracefully
    BackHandler(enabled = hud.phase != GamePhase.MENU) {
        when (hud.phase) {
            GamePhase.PLAYING -> viewModel.togglePause()
            GamePhase.PAUSED -> viewModel.togglePause()
            GamePhase.GAME_OVER -> viewModel.returnToMenu()
            else -> Unit
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidIndigo)
    ) {
        // Full-bleed live game arena Canvas + smooth one-thumb drag & double-tap dash
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("game_arena_canvas")
                .onSizeChanged { size ->
                    viewModel.engine.updateWorldSize(size.width.toFloat(), size.height.toFloat())
                }
                .pointerInput(hud.phase) {
                    if (hud.phase != GamePhase.PLAYING) return@pointerInput
                    var lastTapMs = 0L
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val now = System.currentTimeMillis()
                        if (now - lastTapMs in 40L..260L) {
                            viewModel.triggerDash()
                            lastTapMs = 0L
                        } else {
                            lastTapMs = now
                        }
                        var active = true
                        while (active) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) {
                                viewModel.engine.endDrag()
                                active = false
                            } else {
                                val delta = change.positionChange()
                                if (delta != Offset.Zero) {
                                    val sx = viewModel.engine.worldWidth / size.width.coerceAtLeast(1)
                                    val sy = viewModel.engine.worldHeight / size.height.coerceAtLeast(1)
                                    // Slight amplification (1.22x) makes one-thumb reach effortless
                                    viewModel.engine.setDragDelta(delta.x * sx * 1.22f, delta.y * sy * 1.22f)
                                    change.consume()
                                }
                            }
                        }
                    }
                }
        ) {
            // Read frameTick so Canvas invalidates every simulation frame
            if (frameTick >= 0L) {
                renderGameWorld(engine = viewModel.engine, skin = prefs.selectedSkin)
            }
        }

        // Active Gameplay HUD
        if (hud.phase == GamePhase.PLAYING || hud.phase == GamePhase.PAUSED || hud.phase == GamePhase.LEVEL_UP) {
            ActiveGameHud(
                hud = hud,
                accentColor = prefs.selectedSkin.primary,
                onPause = viewModel::togglePause,
                onDash = viewModel::triggerDash
            )
        }

        // Boss Warning banner
        AnimatedVisibility(
            visible = hud.bossWarningActive && hud.phase == GamePhase.PLAYING,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 140.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CoralCrimson.copy(alpha = 0.22f),
                border = BorderStroke(1.5.dp, CoralCrimson)
            ) {
                Text(
                    text = stringResource(R.string.label_boss_warning),
                    style = MaterialTheme.typography.headlineMedium,
                    color = CoralCrimson,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }

        // Phase Overlays
        when (hud.phase) {
            GamePhase.MENU -> MenuOverlay(
                prefs = prefs,
                onPlay = viewModel::startNewRun,
                onToggleSound = viewModel::toggleSound,
                onToggleVibration = viewModel::toggleVibration,
                onSelectSkin = viewModel::selectSkin
            )
            GamePhase.LEVEL_UP -> LevelUpOverlay(
                level = hud.level,
                choices = hud.upgradeChoices,
                onSelect = viewModel::selectUpgrade
            )
            GamePhase.PAUSED -> PauseOverlay(
                hud = hud,
                soundEnabled = prefs.soundEnabled,
                vibrationEnabled = prefs.vibrationEnabled,
                onResume = viewModel::togglePause,
                onRestart = viewModel::startNewRun,
                onMenu = viewModel::returnToMenu,
                onToggleSound = viewModel::toggleSound,
                onToggleVibration = viewModel::toggleVibration
            )
            GamePhase.GAME_OVER -> GameOverOverlay(
                hud = hud,
                bestScore = prefs.bestScore,
                onRetry = viewModel::startNewRun,
                onMenu = viewModel::returnToMenu
            )
            GamePhase.PLAYING -> Unit
        }
    }
}

@Composable
private fun ActiveGameHud(
    hud: GameHudSnapshot,
    accentColor: Color,
    onPause: () -> Unit,
    onDash: () -> Unit
) {
    val xpFraction by animateFloatAsState(
        targetValue = (hud.xp.toFloat() / hud.xpToNext.coerceAtLeast(1)).coerceIn(0f, 1f),
        label = "xpBar"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Top bar: HP, Wave/Score, Pause
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Hull HP hearts
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(hud.maxHp.coerceAtMost(7)) { index ->
                        val alive = index < hud.hp
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = if (alive) CoralCrimson else VoidOutline.copy(alpha = 0.65f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (hud.maxHp > 7) {
                        Text(
                            text = "${hud.hp}/${hud.maxHp}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CoralCrimson
                        )
                    }
                }

                // Center score + wave pill
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = hud.score.toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = FrostWhite
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${stringResource(R.string.label_wave)} ${hud.wave}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor
                        )
                        if (hud.combo > 1) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = SolarAmber.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = "×${hud.combo}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SolarAmber,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }

                // Pause button (48dp touch target)
                Surface(
                    shape = CircleShape,
                    color = VoidSurface.copy(alpha = 0.68f),
                    border = BorderStroke(1.dp, VoidOutline.copy(alpha = 0.7f))
                ) {
                    IconButton(
                        onClick = onPause,
                        modifier = Modifier.testTag("pause_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = stringResource(R.string.cd_pause),
                            tint = FrostWhite,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // XP Progress rail
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${stringResource(R.string.label_level)} ${hud.level}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SolarAmber
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(VoidSurface.copy(alpha = 0.85f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(xpFraction)
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(SolarAmber)
                    )
                }
            }

            // Boss HP bar
            val bossHp = hud.bossHpFraction
            if (bossHp != null) {
                Spacer(Modifier.height(10.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.label_boss_name),
                        style = MaterialTheme.typography.labelSmall,
                        color = CoralCrimson
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.86f)
                            .height(9.dp)
                            .clip(RoundedCornerShape(50))
                            .background(VoidBlack.copy(alpha = 0.75f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(bossHp)
                                .height(9.dp)
                                .clip(RoundedCornerShape(50))
                                .background(CoralCrimson)
                        )
                    }
                }
            }
        }

        // Bottom-right Dash circular button with radial cooldown ring
        val ready = hud.dashReadyFraction >= 0.999f
        Surface(
            onClick = onDash,
            enabled = ready,
            shape = CircleShape,
            color = if (ready) PulseMint.copy(alpha = 0.22f) else VoidSurface.copy(alpha = 0.65f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 22.dp, bottom = 26.dp)
                .size(76.dp)
                .testTag("dash_button")
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 4.dp.toPx()
                    drawCircle(
                        color = VoidOutline.copy(alpha = 0.55f),
                        style = Stroke(width = stroke)
                    )
                    drawArc(
                        color = if (ready) PulseMint else SlateMist,
                        startAngle = -90f,
                        sweepAngle = 360f * hud.dashReadyFraction,
                        useCenter = false,
                        topLeft = Offset(stroke / 2f, stroke / 2f),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.FlashOn,
                        contentDescription = stringResource(R.string.cd_dash),
                        tint = if (ready) PulseMint else SlateMist,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = stringResource(R.string.btn_dash),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (ready) FrostWhite else SlateMist
                    )
                }
            }
        }
    }
}
