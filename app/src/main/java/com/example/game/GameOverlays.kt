package com.example.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.GamePrefsState
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.PulseCyan
import com.example.ui.theme.PulseMint
import com.example.ui.theme.ShipSkin
import com.example.ui.theme.SlateMist
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.VoidIndigo
import com.example.ui.theme.VoidOutline
import com.example.ui.theme.VoidSurface
import com.example.ui.theme.VoidSurfaceElevated
import kotlin.math.PI

@Composable
fun MenuOverlay(
    prefs: GamePrefsState,
    onPlay: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleVibration: () -> Unit,
    onSelectSkin: (ShipSkin) -> Unit
) {
    var showGuide by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Stunning ringed exoplanet & cosmic nebula hero backdrop
        val previewPainter = if (LocalInspectionMode.current) {
            painterResource(R.drawable.img_space_bg)
        } else {
            null
        }
        AsyncImage(
            model = R.drawable.img_space_bg,
            contentDescription = stringResource(R.string.cd_nebula_background),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            alpha = 0.62f,
            modifier = Modifier.fillMaxSize()
        )

        // Vignette gradient to keep title and actions ultra crisp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            VoidIndigo.copy(alpha = 0.65f),
                            VoidIndigo.copy(alpha = 0.25f),
                            VoidIndigo.copy(alpha = 0.85f)
                        )
                    )
                )
        )

        // Top controls bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconToggle(
                iconRes = if (prefs.soundEnabled) R.drawable.ic_game_volume_up else R.drawable.ic_game_volume_off,
                active = prefs.soundEnabled,
                contentDescription = stringResource(
                    if (prefs.soundEnabled) R.string.cd_sound_on else R.string.cd_sound_off
                ),
                testTag = "toggle_sound_button",
                onClick = onToggleSound
            )
            Spacer(Modifier.width(8.dp))
            GlassIconToggle(
                iconRes = R.drawable.ic_game_vibration,
                active = prefs.vibrationEnabled,
                contentDescription = stringResource(
                    if (prefs.vibrationEnabled) R.string.cd_vibration_on else R.string.cd_vibration_off
                ),
                testTag = "toggle_vibration_button",
                onClick = onToggleVibration
            )
        }

        // Main centered column
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp)
                .widthIn(max = 460.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top hero title block
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 48.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = prefs.selectedSkin.primary.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, prefs.selectedSkin.primary.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = stringResource(R.string.subtitle_orbit),
                        style = MaterialTheme.typography.labelSmall,
                        color = prefs.selectedSkin.primary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "FIGHT IN",
                    style = MaterialTheme.typography.headlineMedium,
                    letterSpacing = 7.sp,
                    color = prefs.selectedSkin.primary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "SPACE",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 48.sp,
                        letterSpacing = 6.sp
                    ),
                    color = FrostWhite,
                    textAlign = TextAlign.Center
                )
            }

            // Bottom records + skin picker + PLAY CTA
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Record stats row
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = VoidSurface.copy(alpha = 0.80f),
                    border = BorderStroke(1.dp, VoidOutline.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp, horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        StatBadge(
                            label = stringResource(R.string.label_best_score),
                            value = prefs.bestScore.toString(),
                            accent = SolarAmber
                        )
                        StatBadge(
                            label = stringResource(R.string.label_best_wave),
                            value = prefs.bestWave.toString(),
                            accent = prefs.selectedSkin.primary
                        )
                        StatBadge(
                            label = stringResource(R.string.label_runs),
                            value = prefs.totalRuns.toString(),
                            accent = PulseMint
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Hull skin selector
                Text(
                    text = stringResource(R.string.label_hull_skin),
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMist
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ShipSkin.entries.forEach { skin ->
                        val selected = skin == prefs.selectedSkin
                        val label = when (skin) {
                            ShipSkin.AZURE -> stringResource(R.string.skin_azure)
                            ShipSkin.SOLAR -> stringResource(R.string.skin_solar)
                            ShipSkin.AMETHYST -> stringResource(R.string.skin_amethyst)
                        }
                        val scale by animateFloatAsState(
                            targetValue = if (selected) 1.04f else 1f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "skinScale"
                        )
                        Surface(
                            onClick = { onSelectSkin(skin) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) skin.primary.copy(alpha = 0.16f) else VoidSurface.copy(alpha = 0.72f),
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) skin.primary else VoidOutline.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(72.dp)
                                .testTag("skin_${skin.id}_button")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Canvas(
                                    modifier = Modifier.size((28f * scale).dp)
                                ) {
                                    drawShipShape(
                                        cx = size.width / 2f,
                                        cy = size.height / 2f,
                                        radius = size.minDimension * 0.36f,
                                        angleRad = -PI.toFloat() / 2f,
                                        primary = skin.primary,
                                        glow = skin.glow,
                                        secondary = skin.secondary,
                                        withEngine = selected
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) FrostWhite else SlateMist
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))

                // Glowing gradient primary PLAY button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(62.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    prefs.selectedSkin.primary,
                                    prefs.selectedSkin.secondary
                                )
                            )
                        )
                        .border(1.5.dp, FrostWhite.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                        .clickable(onClick = onPlay)
                        .testTag("play_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = VoidBlack,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.btn_play),
                            style = MaterialTheme.typography.labelLarge,
                            color = VoidBlack,
                            fontSize = 17.sp
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { showGuide = true },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, VoidOutline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SlateMist),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("how_to_play_button")
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_game_help),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.btn_how_to_play),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }

        // How to play modal
        if (showGuide) {
            HowToPlayModal(onDismiss = { showGuide = false })
        }
    }
}

@Composable
private fun GlassIconToggle(
    iconRes: Int,
    active: Boolean,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (active) PulseCyan.copy(alpha = 0.16f) else VoidSurface.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, if (active) PulseCyan.copy(alpha = 0.55f) else VoidOutline)
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.testTag(testTag)
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = contentDescription,
                tint = if (active) PulseCyan else SlateMist,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun StatBadge(label: String, value: String, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = accent
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SlateMist
        )
    }
}

@Composable
private fun HowToPlayModal(onDismiss: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack.copy(alpha = 0.78f))
            .clickable(onClick = onDismiss)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = VoidSurface,
            border = BorderStroke(1.dp, VoidOutline),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .clickable(enabled = false) {}
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.how_to_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = FrostWhite
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_guide_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.label_close),
                            tint = SlateMist
                        )
                    }
                }
                GuideItem(
                    iconRes = R.drawable.ic_game_touch,
                    accent = PulseCyan,
                    title = stringResource(R.string.how_to_move_title),
                    desc = stringResource(R.string.how_to_move_desc)
                )
                GuideItem(
                    iconRes = R.drawable.ic_game_bolt,
                    accent = PulseMint,
                    title = stringResource(R.string.how_to_dash_title),
                    desc = stringResource(R.string.how_to_dash_desc)
                )
                GuideItem(
                    iconRes = R.drawable.ic_game_sparkle,
                    accent = SolarAmber,
                    title = stringResource(R.string.how_to_upgrade_title),
                    desc = stringResource(R.string.how_to_upgrade_desc)
                )
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PulseCyan, contentColor = VoidBlack),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(stringResource(R.string.label_close), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun GuideItem(
    iconRes: Int,
    accent: Color,
    title: String,
    desc: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.14f))
                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(iconRes), contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        }
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = FrostWhite)
            Spacer(Modifier.height(2.dp))
            Text(desc, style = MaterialTheme.typography.bodyMedium, color = SlateMist)
        }
    }
}

@Composable
fun LevelUpOverlay(
    level: Int,
    choices: List<UpgradeChoice>,
    onSelect: (UpgradeType) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack.copy(alpha = 0.78f))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn() + scaleIn(initialScale = 0.92f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SolarAmber.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "${stringResource(R.string.label_level)} $level",
                        style = MaterialTheme.typography.labelMedium,
                        color = SolarAmber,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.label_choose_module),
                    style = MaterialTheme.typography.displayMedium,
                    color = FrostWhite,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.label_choose_module_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMist,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    choices.forEach { choice ->
                        UpgradeCard(
                            choice = choice,
                            onClick = { onSelect(choice.type) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpgradeCard(
    choice: UpgradeChoice,
    onClick: () -> Unit
) {
    val type = choice.type
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = VoidSurfaceElevated,
        border = BorderStroke(1.5.dp, type.accent.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("upgrade_${type.name.lowercase()}_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(type.accent.copy(alpha = 0.16f))
                    .border(1.dp, type.accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (type == UpgradeType.HULL_REPAIR) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = type.accent,
                        modifier = Modifier.size(28.dp)
                    )
                } else {
                    Icon(
                        painter = painterResource(upgradeIconRes(type)),
                        contentDescription = null,
                        tint = type.accent,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = type.rarityLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = type.accent
                    )
                    Text(
                        text = "УР. ${choice.nextLevel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMist
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = type.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = FrostWhite
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = type.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMist
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = type.accent,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

private fun upgradeIconRes(type: UpgradeType): Int = when (type) {
    UpgradeType.MULTI_SHOT -> R.drawable.ic_game_target
    UpgradeType.FIRE_RATE -> R.drawable.ic_game_speed
    UpgradeType.ORBITAL_SHIELD -> R.drawable.ic_game_shield
    UpgradeType.CHAIN_LIGHTNING -> R.drawable.ic_game_bolt
    UpgradeType.QUANTUM_DASH -> R.drawable.ic_game_bolt
    UpgradeType.GRAV_MAGNET -> R.drawable.ic_game_magnet
    UpgradeType.PIERCING -> R.drawable.ic_game_sparkle
    UpgradeType.PULSE_NOVA -> R.drawable.ic_game_pulse
    UpgradeType.HULL_REPAIR -> R.drawable.ic_game_shield
}

@Composable
fun PauseOverlay(
    hud: GameHudSnapshot,
    soundEnabled: Boolean,
    vibrationEnabled: Boolean,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onMenu: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleVibration: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack.copy(alpha = 0.72f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = VoidSurface,
            border = BorderStroke(1.dp, VoidOutline),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.label_paused),
                    style = MaterialTheme.typography.displayMedium,
                    color = FrostWhite
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatBadge(stringResource(R.string.label_score), hud.score.toString(), SolarAmber)
                    StatBadge(stringResource(R.string.label_wave), hud.wave.toString(), PulseCyan)
                    StatBadge(stringResource(R.string.label_level), hud.level.toString(), PulseMint)
                }
                Spacer(Modifier.height(18.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassIconToggle(
                        iconRes = if (soundEnabled) R.drawable.ic_game_volume_up else R.drawable.ic_game_volume_off,
                        active = soundEnabled,
                        contentDescription = stringResource(if (soundEnabled) R.string.cd_sound_on else R.string.cd_sound_off),
                        testTag = "pause_sound_toggle",
                        onClick = onToggleSound
                    )
                    GlassIconToggle(
                        iconRes = R.drawable.ic_game_vibration,
                        active = vibrationEnabled,
                        contentDescription = stringResource(if (vibrationEnabled) R.string.cd_vibration_on else R.string.cd_vibration_off),
                        testTag = "pause_vibration_toggle",
                        onClick = onToggleVibration
                    )
                }
                Spacer(Modifier.height(22.dp))
                Button(
                    onClick = onResume,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PulseCyan, contentColor = VoidBlack),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("resume_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_resume), style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onRestart,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, VoidOutline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FrostWhite),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_restart_button")
                ) {
                    Text(stringResource(R.string.btn_restart), style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onMenu,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color.Transparent),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SlateMist),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_menu_button")
                ) {
                    Text(stringResource(R.string.btn_menu), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
fun GameOverOverlay(
    hud: GameHudSnapshot,
    bestScore: Int,
    onRetry: () -> Unit,
    onMenu: () -> Unit
) {
    val minutes = hud.timeSurvivedSec / 60
    val seconds = hud.timeSurvivedSec % 60
    val timeText = String.format(java.util.Locale.US, "%d:%02d", minutes, seconds)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack.copy(alpha = 0.80f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = VoidSurface,
            border = BorderStroke(1.5.dp, if (hud.isNewRecord) SolarAmber else CoralCrimson.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (hud.isNewRecord) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = SolarAmber.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, SolarAmber)
                    ) {
                        Text(
                            text = stringResource(R.string.label_new_record),
                            style = MaterialTheme.typography.labelMedium,
                            color = SolarAmber,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }

                Text(
                    text = stringResource(R.string.label_game_over),
                    style = MaterialTheme.typography.headlineMedium,
                    color = FrostWhite,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = hud.score.toString(),
                    style = MaterialTheme.typography.displayLarge,
                    color = if (hud.isNewRecord) SolarAmber else PulseCyan
                )
                Text(
                    text = "${stringResource(R.string.label_best_score)}: ${maxOf(bestScore, hud.score)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = SlateMist
                )

                Spacer(Modifier.height(20.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = VoidSurfaceElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SummaryRow(stringResource(R.string.label_wave), hud.wave.toString(), PulseCyan)
                        SummaryRow(stringResource(R.string.label_enemies_defeated), hud.enemiesDefeated.toString(), CoralCrimson)
                        SummaryRow(stringResource(R.string.label_max_combo), "×${hud.maxCombo}", SolarAmber)
                        SummaryRow(stringResource(R.string.label_time_survived), timeText, PulseMint)
                    }
                }

                Spacer(Modifier.height(22.dp))
                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PulseCyan, contentColor = VoidBlack),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("retry_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.btn_retry), style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onMenu,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, VoidOutline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SlateMist),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("gameover_menu_button")
                ) {
                    Text(stringResource(R.string.btn_menu), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, accent: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = SlateMist)
        Text(value, style = MaterialTheme.typography.titleLarge, color = accent)
    }
}
