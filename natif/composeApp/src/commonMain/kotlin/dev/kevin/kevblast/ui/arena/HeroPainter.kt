package dev.kevin.kevblast.ui.arena

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import dev.kevin.kevblast.domain.engine.Facing
import dev.kevin.kevblast.domain.engine.Player
import dev.kevin.kevblast.domain.model.Charge
import dev.kevin.kevblast.domain.model.Hero
import dev.kevin.kevblast.ui.art.HeroView
import dev.kevin.kevblast.ui.theme.argb
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin

/** Vue d'un héros selon sa direction : face, dos ou profil (miroir si vers la gauche). */
fun heroView(d: Facing): Pair<HeroView, Float> =
    if (abs(d.x) > abs(d.y)) {
        HeroView.PROFIL to (if (d.x < 0) -1f else 1f)
    } else {
        (if (d.y < 0) HeroView.DOS else HeroView.FACE) to 1f
    }

/**
 * Héros peints « Pétards Vivants » (render.js drawHero) : sprite de la vue courante, animé par le code.
 * Marche : petits bonds, dandinement, écrasement au contact du sol. Repos : respiration. Surcharge : le
 * pétard tremble et gonfle. Mox flotte, Nova laisse des traits de vitesse. K.O. : il tourne, grossit et s'efface.
 */
class HeroPainter(
    private val arena: ArenaPainter,
) {
    fun draw(
        scope: DrawScope,
        p: Player,
        now: Double,
        common: CommonArt,
        text: TextPainter,
    ) = with(scope) {
        var sc = 1f
        var rot = 0f
        var alpha = 1f
        var lift = 0f
        if (!p.alive) {
            val t = p.deadT.toFloat()
            if (t > DEATH) return
            sc = 1 + t * 0.8f
            rot = t * DEATH_SPIN
            alpha = 1 - t / DEATH
            lift = t * DEATH_LIFT
        }
        if (p.inv > 0 && floor(now * BLINK).toInt() % 2 == 1) alpha = BLINK_ALPHA
        val moving = p.alive && p.moving
        val (view, flip) = heroView(p.dir)
        val cy = sprite(p, common, view, flip, sc, rot, lift, moving, alpha, now)
        aura(p, p.x.toFloat() * T, cy, alpha, now)
        charge(p, p.x.toFloat() * T, p.y.toFloat() * T, text)
    }

    @Suppress("LongParameterList", "LongMethod")
    private fun DrawScope.sprite(
        p: Player,
        common: CommonArt,
        view: HeroView,
        flip: Float,
        sc: Float,
        rot: Float,
        lift: Float,
        moving: Boolean,
        alpha: Float,
        now: Double,
    ): Float {
        val im = common.sprite(p.hero, view)
        val px = p.x.toFloat() * T
        val feet = p.y.toFloat() * T + T * FEET
        var h = T * HEIGHT
        var w = h * im.width / im.height
        if (w > T * MAX_W) {
            h *= T * MAX_W / w
            w = T * MAX_W
        }
        val walk = p.walk
        val s = abs(sin(walk)).toFloat()
        val ph = now * BREATH + p.id * 1.7
        var sx = 1f
        var sy = 1f
        var tilt = 0f
        var hop = 0f
        var shake = 0f
        if (moving) {
            hop = s * T * 0.08f
            tilt = sin(walk).toFloat() * 0.085f
            sy = 1 - 0.07f * (1 - s)
            sx = 1 + 0.06f * (1 - s)
        } else {
            sy = 1 + 0.025f * sin(ph).toFloat()
            sx = 1 - 0.02f * sin(ph).toFloat()
        }
        if (p.charge >= 0 && p.alive) {
            val k = min(p.charge, CHARGE_MAX).toFloat()
            shake = sin(now * CHARGE_SHAKE).toFloat() * k * 1.6f
            sx *= 1 + 0.06f * k
            sy *= 1 + 0.06f * k
        }
        val hover = if (p.hero == Hero.MOX) T * 0.06f + sin(now * 2 + p.id).toFloat() * T * 0.035f else 0f
        val k = 1 - hover / T
        drawOval(
            Color.Black.copy(alpha = SHADOW),
            Offset(px - T * 0.3f * k, feet - T * 0.02f - T * 0.1f * k),
            Size(T * 0.6f * k, T * 0.2f * k),
            alpha = alpha,
        )
        if (p.alive) {
            drawOval(
                argb(p.hero.col),
                Offset(px - T * 0.34f, feet - T * 0.02f - T * 0.12f),
                Size(T * 0.68f, T * 0.24f),
                alpha = alpha * RING_ALPHA,
                style = Stroke(2.5f),
            )
        }
        if (p.hero == Hero.NOVA && moving) speedLines(p, px, feet, alpha, now)
        val img = arena.sprites.get(im, w, h)
        withTransform({
            translate(px + shake, feet - hop - hover - lift)
            rotate(degrees(tilt + rot), Offset.Zero)
            scale(sx * sc * flip, sy * sc, Offset.Zero)
        }) {
            image(img, -w / 2, -h, w, h, alpha = alpha)
        }
        return feet - h * 0.55f - hop - hover - lift
    }

    private fun DrawScope.speedLines(
        p: Player,
        px: Float,
        feet: Float,
        alpha: Float,
        now: Double,
    ) {
        val d = p.dir
        val col = argb(p.hero.lt)
        for (i in 0 until 3) {
            val a = 0.55f - i * 0.15f
            val l = T * (0.22f + 0.06f * sin(now * 20 + i * 2).toFloat())
            val ox = -d.x * T * (0.32f + i * 0.1f)
            val oy = -d.y * T * (0.3f + i * 0.1f) - T * (0.25f + i * 0.12f)
            val side = if (d.y != 0) (i - 1) * T * 0.12f else 0f
            drawLine(
                col,
                Offset(px + ox + side, feet + oy),
                Offset(px + ox - d.x * l + side, feet + oy - d.y * l),
                strokeWidth = 3 - i * 0.6f,
                cap = StrokeCap.Round,
                alpha = (alpha * a).coerceIn(0f, 1f),
            )
        }
    }

    /** Malédiction (spirales) et bouclier (bulle), centrés sur le héros. */
    private fun DrawScope.aura(
        p: Player,
        px: Float,
        cy: Float,
        alpha: Float,
        now: Double,
    ) {
        if (p.curse != null) {
            for (i in 0 until 3) {
                val a = now * 5 + i * 2.1
                drawCircle(
                    Color(CURSE),
                    3f,
                    Offset(px + cos(a).toFloat() * T * 0.3f, cy - T * 0.45f + sin(a).toFloat() * T * 0.08f),
                    alpha = alpha * CURSE_ALPHA,
                    style = Stroke(2.5f),
                )
            }
        }
        if (p.shield) {
            val r = T * 0.5f + sin(now * 6).toFloat() * 2
            drawCircle(Color(SHIELD_FILL), r, Offset(px, cy), alpha = alpha)
            drawCircle(Color(SHIELD), r, Offset(px, cy), alpha = alpha, style = Stroke(3f))
        }
    }

    /** Jauge de Surcharge autour du héros (+2 à moitié, MAX! à fond). */
    private fun DrawScope.charge(
        p: Player,
        px: Float,
        py: Float,
        text: TextPainter,
    ) {
        if (p.charge < 0 || !p.alive) return
        val c = p.charge
        val l =
            when {
                c >= Charge.FULL -> 2
                c >= Charge.HALF -> 1
                else -> 0
            }
        val pr =
            when (l) {
                2 -> 1.0
                1 -> (c - Charge.HALF) / (Charge.FULL - Charge.HALF)
                else -> c / Charge.HALF
            }.toFloat().coerceIn(0f, 1f)
        val col = Color(CHARGE_COLS[l])
        val r = T * 0.5f
        drawCircle(Color.Black.copy(alpha = RING_BG), r, Offset(px, py), style = Stroke(6f))
        drawArc(col, -90f, 360f * pr, false, Offset(px - r, py - r), Size(r * 2, r * 2), style = Stroke(4f))
        if (l > 0) text.charge(this, if (l == 2) text.texts.chargeFull else text.texts.chargeHalf, px, py - T * 0.98f, col)
    }

    private companion object {
        const val DEATH = 0.7f
        const val DEATH_SPIN = 12f
        const val DEATH_LIFT = 30f
        const val BLINK = 14
        const val BLINK_ALPHA = 0.35f
        const val FEET = 0.36f
        const val HEIGHT = 1.4f
        const val MAX_W = 1.2f
        const val BREATH = 2.6
        const val CHARGE_MAX = 1.2
        const val CHARGE_SHAKE = 70
        const val SHADOW = 0.333f
        const val RING_BG = 0.4f
        const val RING_ALPHA = 0.85f
        const val CURSE = 0xFFB46BFF
        const val CURSE_ALPHA = 0.8f
        const val SHIELD = 0xAA9FF6FF
        const val SHIELD_FILL = 0x229FF6FF
        val CHARGE_COLS = longArrayOf(0xFFFFF6E6, 0xFFFFC63A, 0xFFFF4FC3)
    }
}

/** Radians en degrés. */
fun degrees(rad: Float): Float = rad * (180f / PI.toFloat())
