package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Deep cosmic obsidian palette
val VoidBlack = Color(0xFF060812)
val VoidIndigo = Color(0xFF090C18)
val VoidSurface = Color(0xFF101528)
val VoidSurfaceElevated = Color(0xFF171E38)
val VoidOutline = Color(0xFF283358)

// Electric luminous accents
val PulseCyan = Color(0xFF00E5FF)
val PulseCyanGlow = Color(0xFF7CF2FF)
val PulseMint = Color(0xFF2DF5C8)
val SolarAmber = Color(0xFFFFB800)
val SolarGoldLight = Color(0xFFFFE082)
val CoralCrimson = Color(0xFFFF3B6B)
val ElectricMagenta = Color(0xFFD946EF)
val VioletBright = Color(0xFFA78BFA)
val FrostWhite = Color(0xFFF0F6FF)
val SlateMist = Color(0xFF94A3C4)
val SlateMuted = Color(0xFF5B6B8E)

// Rarity colors for upgrade cards
val RarityCommon = Color(0xFF2DF5C8)
val RarityRare = Color(0xFF00E5FF)
val RarityEpic = Color(0xFFFFB800)

// Hull skin palettes
enum class ShipSkin(
    val id: String,
    val primary: Color,
    val glow: Color,
    val secondary: Color,
    val trail: Color
) {
    AZURE(
        id = "azure",
        primary = PulseCyan,
        glow = Color(0xFFE0FCFF),
        secondary = PulseMint,
        trail = Color(0xFF0088FF)
    ),
    SOLAR(
        id = "solar",
        primary = SolarAmber,
        glow = Color(0xFFFFF4CC),
        secondary = Color(0xFFFF6D00),
        trail = Color(0xFFFF3D00)
    ),
    AMETHYST(
        id = "amethyst",
        primary = ElectricMagenta,
        glow = Color(0xFFFCE7FF),
        secondary = VioletBright,
        trail = Color(0xFF7C3AED)
    );

    companion object {
        fun fromId(id: String): ShipSkin = entries.firstOrNull { it.id == id } ?: AZURE
    }
}
