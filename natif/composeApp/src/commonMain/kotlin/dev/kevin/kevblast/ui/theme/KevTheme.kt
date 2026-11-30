package dev.kevin.kevblast.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.dp

/** Thème du jeu : palette du festival, typographie embarquée, Material 3 pour les composants système. */
@Composable
fun KevBlastTheme(content: @Composable () -> Unit) {
    val scheme =
        darkColorScheme(
            primary = KevColors.Gold,
            onPrimary = KevColors.OnGold,
            secondary = KevColors.Coral,
            onSecondary = KevColors.White,
            tertiary = KevColors.Teal,
            background = KevColors.Bg,
            onBackground = KevColors.Ink,
            surface = KevColors.PanelBottom,
            onSurface = KevColors.Ink,
            surfaceVariant = KevColors.PanelTop,
            onSurfaceVariant = KevColors.Mute,
            outline = KevColors.PanelBorder,
        )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalKevTypography provides kevTypography(), content = content)
    }
}

/** Accès court aux styles du jeu : `KevTheme.type.title`. */
object KevTheme {
    val type: KevTypography
        @Composable @ReadOnlyComposable
        get() = LocalKevTypography.current
}

/** Espacements (tokens) : jamais de valeur en dur dans les écrans. */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

/** Tailles des éléments récurrents. */
object Dimens {
    val goHeight = 60.dp
    val altHeight = 50.dp
    val segHeight = 44.dp
    val iconButton = 44.dp
    val border = 3.dp
    val thin = 1.dp
    val pressDepth = 6.dp
    val panelRadius = 22.dp
    val cardRadius = 14.dp
    val segRadius = 12.dp
    val panelMaxWidth = 560.dp
    val menuMaxWidth = 380.dp
    val portraitHud = 34.dp
    val portraitPick = 46.dp
    val champion = 170.dp
    val pad = 132.dp
    val knob = 54.dp
    val boom = 104.dp
    val stageRadius = 18.dp
    val stageRing = 5.dp
    val edgeSwipe = 24.dp
}
