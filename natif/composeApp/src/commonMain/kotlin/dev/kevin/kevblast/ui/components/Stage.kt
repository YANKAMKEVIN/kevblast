package dev.kevin.kevblast.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import dev.kevin.kevblast.ui.arena.ARENA_RATIO
import dev.kevin.kevblast.ui.theme.Dimens
import dev.kevin.kevblast.ui.theme.KevColors

/**
 * Cadre de stand de foire autour de l'arène (`.stage`) : anneau sombre, filet doré, lueur chaude.
 */
@Composable
fun Stage(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(Dimens.stageRadius)
    Box(
        modifier
            .padding(RING_OUT)
            .aspectRatio(ARENA_RATIO)
            .drawBehind {
                val r = Dimens.stageRadius.toPx()
                val ring = Dimens.stageRing.toPx()
                val gold = RING_OUT.toPx() - ring
                for (i in GLOW_STEPS downTo 1) {
                    val g = RING_OUT.toPx() + i * GLOW_STEP.toPx()
                    drawRoundRect(
                        KevColors.Gold.copy(alpha = GLOW_ALPHA / i),
                        Offset(-g, -g),
                        Size(size.width + 2 * g, size.height + 2 * g),
                        CornerRadius(r + g),
                    )
                }
                drawRoundRect(
                    KevColors.Gold.copy(alpha = GOLD_ALPHA),
                    Offset(-ring - gold / 2, -ring - gold / 2),
                    Size(size.width + 2 * ring + gold, size.height + 2 * ring + gold),
                    CornerRadius(r + ring + gold / 2),
                    style = Stroke(gold),
                )
                drawRoundRect(
                    KevColors.StageRing,
                    Offset(-ring / 2, -ring / 2),
                    Size(size.width + ring, size.height + ring),
                    CornerRadius(r + ring / 2),
                    style = Stroke(ring),
                )
            }.clip(shape),
        content = content,
    )
}

/** Bordure totale autour de l'arène (anneau + filet). */
val RING_OUT = 8.dp
private val GLOW_STEP = 6.dp
private const val GLOW_STEPS = 4
private const val GLOW_ALPHA = 0.08f
private const val GOLD_ALPHA = 0.33f

/** Voile sombre au-dessus de l'arène (panneaux, pause). */
val StageScrim = Color(0xA80C2427)
