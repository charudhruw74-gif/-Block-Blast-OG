package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Atmospheric cosmic midnight palette
val CosmicVoid = Color(0xFF0E1128)
val CosmicIndigo = Color(0xFF15193B)
val CosmicRoyal = Color(0xFF1F2557)
val CosmicGlowViolet = Color(0xFF452C7A)
val CosmicGlowCyan = Color(0xFF1B5B82)

// Board & panel surfaces
val BoardFrameOuter = Color(0xFF283061)
val BoardFrameInner = Color(0xFF151A3B)
val BoardCellEmpty = Color(0xFF1E244D)
val BoardCellEmptyBorder = Color(0xFF2B3468)
val BoardCellHighlight = Color(0xFF29326A)

val GlassSurface = Color(0xD91A2046)
val GlassSurfaceElevated = Color(0xEB232B5C)
val GlassBorder = Color(0x528098FF)
val TraySurface = Color(0xCC171C3E)
val TraySlotBg = Color(0x99111530)

// Primary UI accents
val AccentGold = Color(0xFFFFC845)
val AccentGoldLight = Color(0xFFFFE58F)
val AccentGoldDeep = Color(0xFFB87400)
val AccentCyan = Color(0xFF3CD1FF)
val AccentCyanDeep = Color(0xFF0077C2)
val AccentMint = Color(0xFF34E594)
val AccentMintDeep = Color(0xFF0B9B5B)
val AccentCoral = Color(0xFFFF596E)
val AccentCoralDeep = Color(0xFFB5203A)
val AccentViolet = Color(0xFF9F6BFF)
val AccentVioletDeep = Color(0xFF5D2BC4)

// Text colors
val TextPrimary = Color(0xFFF6F8FF)
val TextSecondary = Color(0xFFA7B3E0)
val TextMuted = Color(0xFF6D79AA)

/**
 * Rich 3D jewel-bevel palette for a single block hue.
 */
data class BlockPalette(
    val id: Int,
    val base: Color,
    val topLight: Color,
    val leftLight: Color,
    val rightShadow: Color,
    val bottomShadow: Color,
    val innerGlow: Color,
    val specular: Color,
    val particle: Color
)

object BlockPalettes {
    val Ruby = BlockPalette(
        id = 1,
        base = Color(0xFFFF4D66),
        topLight = Color(0xFFFF98A6),
        leftLight = Color(0xFFFF6E82),
        rightShadow = Color(0xFFD12844),
        bottomShadow = Color(0xFF9E162E),
        innerGlow = Color(0xFFFF7A8C),
        specular = Color(0xCCFFD9DF),
        particle = Color(0xFFFF758A)
    )

    val Amber = BlockPalette(
        id = 2,
        base = Color(0xFFFFB224),
        topLight = Color(0xFFFFE685),
        leftLight = Color(0xFFFFC959),
        rightShadow = Color(0xFFD98200),
        bottomShadow = Color(0xFFA35B00),
        innerGlow = Color(0xFFFFD066),
        specular = Color(0xCCFFF4C4),
        particle = Color(0xFFFFD54F)
    )

    val Emerald = BlockPalette(
        id = 3,
        base = Color(0xFF28D989),
        topLight = Color(0xFF8CFFCA),
        leftLight = Color(0xFF54EBA6),
        rightShadow = Color(0xFF0FA864),
        bottomShadow = Color(0xFF087846),
        innerGlow = Color(0xFF5FF0AD),
        specular = Color(0xCCD4FFE9),
        particle = Color(0xFF69F0AE)
    )

    val Sapphire = BlockPalette(
        id = 4,
        base = Color(0xFF2FB4FF),
        topLight = Color(0xFF9CE0FF),
        leftLight = Color(0xFF61CAFF),
        rightShadow = Color(0xFF0C80D1),
        bottomShadow = Color(0xFF05579C),
        innerGlow = Color(0xFF6CCFFF),
        specular = Color(0xCCD8F3FF),
        particle = Color(0xFF66D1FF)
    )

    val Amethyst = BlockPalette(
        id = 5,
        base = Color(0xFFB063FF),
        topLight = Color(0xFFE0BFFF),
        leftLight = Color(0xFFC891FF),
        rightShadow = Color(0xFF8131DB),
        bottomShadow = Color(0xFF5B1AA6),
        innerGlow = Color(0xFFCA94FF),
        specular = Color(0xCCF1E3FF),
        particle = Color(0xFFD19BFF)
    )

    val Tangerine = BlockPalette(
        id = 6,
        base = Color(0xFFFF7A30),
        topLight = Color(0xFFFFC199),
        leftLight = Color(0xFFFF9B63),
        rightShadow = Color(0xFFD44E0D),
        bottomShadow = Color(0xFF9C3200),
        innerGlow = Color(0xFFFFA06B),
        specular = Color(0xCCFFE3D1),
        particle = Color(0xFFFFA36C)
    )

    val all: List<BlockPalette> = listOf(Ruby, Amber, Emerald, Sapphire, Amethyst, Tangerine)

    fun byId(id: Int): BlockPalette = all.firstOrNull { it.id == id } ?: Sapphire
}
