package dev.kevin.kevblast.ui.arena

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotateRad
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import dev.kevin.kevblast.domain.model.Ambience
import dev.kevin.kevblast.domain.model.Arena
import dev.kevin.kevblast.domain.model.Config.COLS
import dev.kevin.kevblast.domain.model.Config.ROWS
import dev.kevin.kevblast.ui.theme.argb
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** Une particule d'ambiance (confetti, pétale, luciole, braise, lanterne céleste, flocon), en cases. */
private class Mote(
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var r: Float,
    var vr: Float = 0f,
    var s: Float = 1f,
    var col: Color,
    var life: Float = 0f,
    val ph: Float,
    var glow: Boolean = false,
)

/**
 * Ambiance animée des arènes (decor.js) : confettis, pétales et lucioles, braises, lanternes célestes, neige.
 * Purement visuelle : son hasard est à part et ne touche jamais celui de la partie.
 */
class AmbienceLayer(
    private val max: Int = MOTES_MAX,
) {
    private val rnd = Random.Default
    private var motes = ArrayList<Mote>()
    private var motesFor: Arena? = null

    val count: Int get() = motes.size

    private fun d() = rnd.nextFloat()

    private fun want(th: Arena) = (max * (if (th.ambience == Ambience.LANTERNES) LANTERN_SHARE else 1f)).toInt()

    @Suppress("CyclomaticComplexMethod")
    private fun spawn(
        th: Arena,
        anywhere: Boolean,
    ): Mote {
        val cols = th.garlandCols
        val m =
            Mote(
                x = d() * COLS,
                y = if (anywhere) d() * ROWS else -0.5f,
                r = d() * 6,
                col =
                    argb(
                        cols[(d() * cols.size).toInt().coerceAtMost(cols.size - 1)],
                    ),
                ph = d() * 6,
            )
        when (th.ambience) {
            Ambience.CONFETTI -> {
                m.vx = 0.15f + d() * 0.25f
                m.vy = 0.35f + d() * 0.35f
                m.vr = 2 + d() * 4
                m.s = 0.8f + d() * 0.6f
                m.col = Color(CONFETTI[(d() * CONFETTI.size).toInt().coerceAtMost(CONFETTI.size - 1)])
            }
            Ambience.PETALES ->
                if (d() < FIREFLY_SHARE) {
                    if (!anywhere) m.y = 1 + d() * (ROWS - 2)
                    m.vx = (d() - 0.5f) * 0.3f
                    m.vy = (d() - 0.5f) * 0.3f
                    m.s = 0.7f + d() * 0.5f
                    m.col = Color(FIREFLY)
                    m.glow = true
                } else {
                    m.vx = 0.45f + d() * 0.35f
                    m.vy = 0.25f + d() * 0.3f
                    m.vr = 1 + d() * 2
                    m.s = 0.8f + d() * 0.5f
                    m.col = Color(if (d() < 0.5f) PETAL_A else PETAL_B)
                }
            Ambience.BRAISES -> {
                if (!anywhere) m.y = ROWS + 0.3f
                m.vx = (d() - 0.5f) * 0.25f
                m.vy = -(0.5f + d() * 0.7f)
                m.s = 0.5f + d() * 0.7f
                m.col = Color(if (d() < 0.5f) EMBER_A else EMBER_B)
                m.glow = true
            }
            Ambience.LANTERNES -> {
                if (!anywhere) m.y = ROWS + 0.4f
                m.vx = (d() - 0.5f) * 0.12f
                m.vy = -(0.22f + d() * 0.2f)
                m.s = 0.7f + d() * 0.5f
                m.col = Color(SKY_LANTERN)
                m.glow = true
            }
            Ambience.NEIGE -> {
                m.vx = 0.2f + d() * 0.3f
                m.vy = 0.6f + d() * 0.6f
                m.s = 0.6f + d() * 0.8f
                m.col = Color.White
            }
        }
        return m
    }

    /** Fait vivre l'ambiance (à chaque image, pause comprise : c'est du décor). */
    fun update(
        th: Arena,
        dt: Float,
    ) {
        if (motesFor != th) {
            motesFor = th
            motes = ArrayList()
            repeat(want(th)) { motes.add(spawn(th, true)) }
        }
        val rising = th.ambience == Ambience.BRAISES || th.ambience == Ambience.LANTERNES
        for (m in motes) {
            m.life += dt
            m.r += m.vr * dt
            val wob = sin(m.life * 1.7f + m.ph)
            m.x += (m.vx + wob * (if (rising) 0.15f else 0.1f)) * dt
            m.y += (m.vy + if (m.glow && th.ambience == Ambience.PETALES) cos(m.life * 1.3f + m.ph) * 0.2f else 0f) * dt
        }
        motes.removeAll { it.y <= -1 || it.y >= ROWS + 1 || it.x <= -1 || it.x >= COLS + 1 || it.life >= MAX_LIFE }
        while (motes.size < want(th)) motes.add(spawn(th, false))
    }

    /** Dessine l'ambiance par-dessus la scène (les particules lumineuses en mode additif). */
    fun draw(
        scope: DrawScope,
        th: Arena,
        now: Double,
        halos: Halos,
    ) = with(scope) {
        for (m in motes) {
            val px = m.x * T
            val py = m.y * T
            when {
                m.glow && th.ambience == Ambience.LANTERNES -> lantern(halos, m, px, py, now)
                m.glow -> {
                    val tw =
                        if (th.ambience == Ambience.PETALES) {
                            0.5f + 0.5f * sin(now * 3 + m.ph * 3).toFloat()
                        } else {
                            1 - min(1f, m.life / EMBER_FADE)
                        }
                    drawCircle(m.col, 1.6f * m.s + 0.6f, Offset(px, py), alpha = (0.9f * tw).coerceIn(0f, 1f), blendMode = BlendMode.Plus)
                    drawCircle(m.col, 5 * m.s + 2, Offset(px, py), alpha = (0.25f * tw).coerceIn(0f, 1f), blendMode = BlendMode.Plus)
                }
                th.ambience == Ambience.NEIGE -> drawCircle(m.col, 1.4f + m.s * 1.3f, Offset(px, py), alpha = SNOW_ALPHA)
                else ->
                    translate(px, py) {
                        rotateRad(m.r, Offset.Zero) {
                            scale(1f, abs(cos(m.r * 1.3f)) * 0.8f + 0.2f, Offset.Zero) {
                                if (th.ambience == Ambience.PETALES) {
                                    drawOval(m.col, Offset(-3.6f * m.s, -2 * m.s), Size(7.2f * m.s, 4 * m.s), alpha = FLAKE_ALPHA)
                                } else {
                                    drawRect(m.col, Offset(-3 * m.s, -1.6f * m.s), Size(6 * m.s, 3.2f * m.s), alpha = FLAKE_ALPHA)
                                }
                            }
                        }
                    }
            }
        }
    }

    private fun DrawScope.lantern(
        halos: Halos,
        m: Mote,
        px: Float,
        py: Float,
        now: Double,
    ) {
        val fl = 0.8f + 0.2f * sin(now * 5 + m.ph).toFloat()
        val s = 6 * m.s
        image(halos[Color(LANTERN_HALO)], px - s * 3, py - s * 3, s * 6, s * 6, alpha = 0.55f * fl, blend = BlendMode.Plus)
        drawRoundRect(
            Color(LANTERN_BODY),
            Offset(px - s * 0.7f, py - s),
            Size(s * 1.4f, s * 1.8f),
            CornerRadius(s * 0.35f),
            alpha = LANTERN_ALPHA,
        )
        drawRect(Color(LANTERN_LIGHT), Offset(px - s * 0.3f, py - s * 0.2f), Size(s * 0.6f, s * 0.7f), alpha = (0.7f * fl).coerceIn(0f, 1f))
    }

    companion object {
        /** Moins de particules sur téléphone (comme le jeu web sur écran tactile). */
        const val MOTES_MAX = 22
        private const val LANTERN_SHARE = 0.35f
        private const val FIREFLY_SHARE = 0.35f
        private const val MAX_LIFE = 40f
        private const val EMBER_FADE = 6f
        private const val SNOW_ALPHA = 0.85f
        private const val FLAKE_ALPHA = 0.9f
        private const val LANTERN_ALPHA = 0.95f
        private val CONFETTI = longArrayOf(0xFFFF5A3C, 0xFFFFC02E, 0xFF14B8A6, 0xFF8B6CFF, 0xFFFFF1D6)
        private const val FIREFLY = 0xFFD8FF7A
        private const val PETAL_A = 0xFFFFD6C8
        private const val PETAL_B = 0xFFFFF3EA
        private const val EMBER_A = 0xFFFFB347
        private const val EMBER_B = 0xFFFFE27A
        private const val SKY_LANTERN = 0xFFFF8A3A
        private const val LANTERN_HALO = 0xFFFF7A2A
        private const val LANTERN_BODY = 0xFFFFB347
        private const val LANTERN_LIGHT = 0xFFFFF1B0
    }
}
