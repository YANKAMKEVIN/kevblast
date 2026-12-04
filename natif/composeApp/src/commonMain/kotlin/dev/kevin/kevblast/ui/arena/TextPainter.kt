package dev.kevin.kevblast.ui.arena

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp

/**
 * Textes dessinés dans l'arène, en Lilita One cerclée de sarcelle comme sur le web : répliques et bonus
 * qui s'envolent, jauge de Surcharge, compte à rebours et bandeaux. Tailles en unités de jeu.
 */
class TextPainter(
    private val measurer: TextMeasurer,
    private val font: FontFamily,
    val texts: ArenaTexts,
) {
    private fun layout(
        text: String,
        size: Float,
    ): TextLayoutResult =
        measurer.measure(
            text,
            TextStyle(fontFamily = font, fontSize = size.sp),
            softWrap = false,
            density = UNIT_DENSITY,
        )

    /** Texte qui s'envole au-dessus d'un héros, gardé dans l'arène. */
    fun floating(
        scope: DrawScope,
        text: String,
        x: Float,
        y: Float,
        col: Color,
        alpha: Float,
    ) = with(scope) {
        val l = layout(text, FLOAT_SIZE)
        val hw = l.size.width / 2f + FLOAT_MARGIN
        val xx = if (hw * 2 >= ARENA_W) ARENA_W / 2 else x.coerceIn(hw, ARENA_W - hw)
        val topLeft = Offset(xx - l.size.width / 2f, y - l.firstBaseline)
        drawText(l, Color(OUTLINE), topLeft, alpha = alpha, drawStyle = Stroke(FLOAT_STROKE, join = StrokeJoin.Round))
        drawText(l, col, topLeft, alpha = alpha)
    }

    /** Étiquette de la jauge de Surcharge (« +2 », « MAX! »). */
    fun charge(
        scope: DrawScope,
        text: String,
        x: Float,
        y: Float,
        col: Color,
    ) = with(scope) {
        val l = layout(text, CHARGE_SIZE)
        drawText(l, col, Offset(x - l.size.width / 2f, y - l.firstBaseline))
    }

    /** Grand texte au centre de l'arène (bigText) : cerné, ombre brique, puis la couleur. */
    @Suppress("LongParameterList")
    fun big(
        scope: DrawScope,
        text: String,
        s: Float,
        col: Color,
        dy: Float,
        alpha: Float,
    ) = with(scope) {
        if (text.isEmpty() || alpha <= 0f) return@with
        val l = layout(text, BIG_SIZE)
        translate(ARENA_W / 2, ARENA_H / 2 + dy * T) {
            scale(s, s, Offset.Zero) {
                val topLeft = Offset(-l.size.width / 2f, -l.size.height / 2f)
                drawText(l, Color(OUTLINE), topLeft, alpha = alpha, drawStyle = Stroke(BIG_STROKE, join = StrokeJoin.Round))
                drawText(l, Color(BRICK), topLeft + Offset(0f, BIG_DROP), alpha = alpha)
                drawText(l, col, topLeft, alpha = alpha)
            }
        }
    }

    private companion object {
        val UNIT_DENSITY = Density(1f, 1f)
        const val OUTLINE = 0xFF0C2427
        const val BRICK = 0xFFB8341F
        const val FLOAT_SIZE = 17f
        const val FLOAT_STROKE = 5f
        const val FLOAT_MARGIN = 6f
        const val CHARGE_SIZE = 18f
        const val BIG_SIZE = 96f
        const val BIG_STROKE = 14f
        const val BIG_DROP = 6f
    }
}
