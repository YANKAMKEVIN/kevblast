package dev.kevin.kevblast.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kevin.kevblast.ui.theme.Dimens
import dev.kevin.kevblast.ui.theme.KevColors
import dev.kevin.kevblast.ui.theme.KevTheme
import dev.kevin.kevblast.ui.theme.Spacing

/** Vibration d'un bouton d'interface (fournie par l'appli, muette dans les aperçus). */
val LocalUiFeedback = staticCompositionLocalOf<() -> Unit> { {} }

/** Les deux boutons du jeu web : `.go` (corail, Lilita 28) et `.go.alt` (sarcelle, plus petit). */
enum class GoStyle { CORAL, TEAL }

/**
 * Gros bouton en relief du jeu web : une tranche sombre dessous, qui s'enfonce sous le doigt.
 */
@Composable
fun GoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: GoStyle = GoStyle.CORAL,
    enabled: Boolean = true,
) {
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val (face, edge) = if (style == GoStyle.CORAL) KevColors.Coral to KevColors.CoralDeep else KevColors.Teal to KevColors.TealDeep
    val depth = if (pressed) PRESSED_DEPTH else Dimens.pressDepth
    val shape = RoundedCornerShape(RADIUS)
    Box(
        modifier =
            modifier
                .alpha(if (enabled) 1f else DISABLED_ALPHA)
                .padding(bottom = Dimens.pressDepth)
                .drawBehind {
                    val r = CornerRadius(RADIUS.toPx())
                    drawRoundRect(Color.Black.copy(alpha = SHADOW_ALPHA), Offset(0f, Dimens.pressDepth.toPx() * 2), size, r)
                    drawRoundRect(edge, Offset(0f, Dimens.pressDepth.toPx()), size, r)
                }.offset(y = Dimens.pressDepth - depth)
                .background(face, shape)
                .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                    feedback()
                    onClick()
                }.defaultMinSize(minHeight = if (style == GoStyle.CORAL) Dimens.goHeight else Dimens.altHeight)
                .padding(horizontal = if (style == GoStyle.CORAL) Spacing.xxl else Spacing.xl, vertical = Spacing.m),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = if (style == GoStyle.CORAL) KevTheme.type.button else KevTheme.type.buttonSmall,
            textAlign = TextAlign.Center,
        )
    }
}

/** Petit bouton de la barre du haut (`.ib` : musique, pause), avec son icône. */
@Composable
fun PillButton(
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = Dimens.iconButton,
    content: @Composable () -> Unit,
) {
    val feedback = LocalUiFeedback.current
    Box(
        modifier =
            modifier
                .defaultMinSize(minWidth = size, minHeight = size)
                .background(KevColors.White.copy(alpha = PILL_ALPHA), RoundedCornerShape(Dimens.segRadius))
                .clickable(role = Role.Button) {
                    feedback()
                    onClick()
                }.semantics { contentDescription = description }
                .padding(horizontal = Spacing.m),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

private val RADIUS = 16.dp
private val PRESSED_DEPTH = 2.dp
private const val DISABLED_ALPHA = 0.4f
private const val SHADOW_ALPHA = 0.45f
private const val PILL_ALPHA = 0.08f
