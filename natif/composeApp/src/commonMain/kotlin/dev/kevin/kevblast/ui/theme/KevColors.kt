package dev.kevin.kevblast.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Palette du jeu web (style.css) : sarcelle profond, sable chaud, corail pétard, or.
 */
object KevColors {
    val Bg = Color(0xFF0C2427)
    val Frame = Color(0xFF123A3D)
    val Sand = Color(0xFFF3D7A0)
    val Coral = Color(0xFFFF5A3C)
    val CoralDeep = Color(0xFF9C2A15)
    val CoralShadow = Color(0xFFB5361F)
    val CoralDark = Color(0xFF7A1D0E)
    val Brick = Color(0xFFB8341F)
    val Gold = Color(0xFFFFC63A)
    val GoldDeep = Color(0xFFC4840A)
    val Ink = Color(0xFFFFF6E6)
    val Mute = Color(0xFF9CC8C2)
    val OnGold = Color(0xFF3A1A00)
    val PanelTop = Color(0xFF174C4F)
    val PanelBottom = Color(0xFF0F3336)
    val PanelBorder = Color(0xFF2F7F78)
    val Teal = Color(0xFF2F7F78)
    val TealDeep = Color(0xFF164744)
    val Card = Color(0xB80B0716)
    val StageRing = Color(0xDD120A1C)
    val Night = Color(0xFF0A0F1F)
    val Scrim = Color(0xA80C2427)
    val Seg = Color(0x40000000)
    val White = Color.White
    val Black = Color.Black
    val Transparent = Color.Transparent
}

/** Couleur ARGB du domaine (Long) en couleur Compose. */
fun argb(v: Long): Color = Color(v.toInt())
