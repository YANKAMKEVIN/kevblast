package dev.kevin.kevblast.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kevin.kevblast.ui.theme.KevColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Icônes dessinées (les polices du jeu n'ont ni étoile, ni note de musique : rien ne dépend
 * d'une police de secours du système).
 */

/** Étoile à cinq branches, pleine ou en creux. */
fun DrawScope.star(
    center: Offset,
    r: Float,
    color: Color,
    filled: Boolean,
) {
    val p = Path()
    for (i in 0 until STAR_POINTS * 2) {
        val a = i * PI / STAR_POINTS - PI / 2
        val rr = if (i % 2 == 0) r else r * STAR_INNER
        val x = center.x + cos(a).toFloat() * rr
        val y = center.y + sin(a).toFloat() * rr
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    if (filled) drawPath(p, color) else drawPath(p, color, style = Stroke(r * STAR_STROKE))
}

/** Étoiles gagnées (pleines) et restantes (en creux), avec un texte pour les lecteurs d'écran. */
@Composable
fun StarRow(
    wins: Int,
    goal: Int,
    description: String,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    color: Color = KevColors.Gold,
) {
    val total = maxOf(goal, wins)
    Row(
        modifier.clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(STAR_GAP),
    ) {
        repeat(total) { i ->
            Canvas(Modifier.size(size)) {
                star(Offset(this.size.width / 2, this.size.height / 2 + this.size.height * 0.04f), this.size.width / 2, color, i < wins)
            }
        }
    }
}

/** Note de musique (barrée quand la musique est coupée). */
@Composable
fun MusicIcon(
    on: Boolean,
    modifier: Modifier = Modifier,
    color: Color = KevColors.Ink,
) {
    Canvas(modifier.size(ICON)) {
        val w = size.width
        val s = w * 0.1f
        drawOval(color, Offset(w * 0.18f, w * 0.62f), Size(w * 0.32f, w * 0.24f))
        drawLine(color, Offset(w * 0.47f, w * 0.72f), Offset(w * 0.47f, w * 0.14f), s)
        drawLine(color, Offset(w * 0.47f, w * 0.16f), Offset(w * 0.78f, w * 0.3f), s, StrokeCap.Round)
        if (!on) drawLine(KevColors.Coral, Offset(w * 0.1f, w * 0.9f), Offset(w * 0.9f, w * 0.1f), s * 1.2f, StrokeCap.Round)
    }
}

/** Pause : deux barres. */
@Composable
fun PauseIcon(
    modifier: Modifier = Modifier,
    color: Color = KevColors.Ink,
) {
    Canvas(modifier.size(ICON)) {
        val w = size.width
        drawRoundRect(color, Offset(w * 0.22f, w * 0.15f), Size(w * 0.18f, w * 0.7f), CornerRadius(w * 0.05f))
        drawRoundRect(color, Offset(w * 0.6f, w * 0.15f), Size(w * 0.18f, w * 0.7f), CornerRadius(w * 0.05f))
    }
}

private const val STAR_POINTS = 5
private const val STAR_INNER = 0.45f
private const val STAR_STROKE = 0.18f
private val STAR_GAP = 1.dp
private val ICON = 20.dp
