package dev.kevin.kevblast.domain.engine

import dev.kevin.kevblast.domain.model.Config.COLS
import dev.kevin.kevblast.domain.model.Config.ROWS
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/** Couleurs des particules (identiques au jeu web). */
internal object PartColors {
    val CHIP = longArrayOf(0xFFFF7A59, 0xFFFFE0B8, 0xFFC9452B)
    val CONFETTI = longArrayOf(0xFFFFC63A, 0xFFFF5A3C, 0xFF14B8A6, 0xFF8B6CFF, 0xFFFFFFFF)
    val SPARK = longArrayOf(0xFFFFF3B0, 0xFFFFC63A, 0xFFFF8A3D)
    val ROCKETS = longArrayOf(0xFFFFC63A, 0xFFFF5A3C, 0xFF14B8A6, 0xFF8B6CFF, 0xFFFF4FC3, 0xFF9FF6FF)
    const val WHITE = 0xFFFFFFFF
    const val ROCKET_TRAIL = 0xFFFFE27A
}

private const val TAU = 6.283

/** Éclats, confettis ou étincelles autour de (x, y). Sans couleur imposée, elle est tirée au hasard. */
internal fun Game.part(
    x: Double,
    y: Double,
    kind: PartKind,
    col: Long? = null,
) {
    val a = rnd() * TAU
    val s =
        when (kind) {
            PartKind.CHIP -> 2 + rnd() * 3
            PartKind.CONFETTI -> 1 + rnd() * 4
            else -> 2 + rnd() * 5
        }
    val vx = cos(a) * s
    val vy = sin(a) * s - (if (kind == PartKind.CONFETTI) 2 else 0)
    val max = if (kind == PartKind.SPARK) 0.35 + rnd() * 0.3 else 0.7 + rnd() * 0.6
    val c =
        col ?: run {
            val cols =
                when (kind) {
                    PartKind.CHIP -> PartColors.CHIP
                    PartKind.CONFETTI -> PartColors.CONFETTI
                    else -> PartColors.SPARK
                }
            cols[floor(rnd() * cols.size).toInt()]
        }
    partList.add(Particle(x, y, vx, vy, 0.0, max, c, kind, rnd() * 6))
}

/** Bandeau, secousse, particules (fusées et gerbes comprises), textes flottants, feu d'artifice final. */
internal fun Game.updateEffects(dt: Double) {
    banner?.let {
        it.t -= dt
        if (it.t <= 0) banner = null
    }
    shake = maxOf(0.0, shake - dt * 30)
    var i = 0
    while (i < partList.size) {
        moveParticle(partList[i], dt)
        i++
    }
    i = 0
    while (i < partList.size) {
        val q = partList[i]
        if (q.kind == PartKind.ROCKET && q.life >= q.max) burst(q)
        i++
    }
    partList.removeAll { !(it.life < it.max && it.y < ROWS + 1) }
    for (t in textList) t.t += dt
    textList.removeAll { it.t >= TEXT_LIFE }
    if (mode == Mode.OVER) fireworks(dt)
}

private fun Game.moveParticle(
    q: Particle,
    dt: Double,
) {
    q.life += dt
    q.x += q.vx * dt
    q.y += q.vy * dt
    q.r += dt * 8
    when (q.kind) {
        PartKind.ROCKET -> {
            q.vy += 7 * dt
            if (rnd() < 0.6) {
                partList.add(Particle(q.x, q.y, rnd() - 0.5, 1.0, 0.0, 0.35, PartColors.ROCKET_TRAIL, PartKind.SPARK, 0.0))
            }
        }
        PartKind.BURST -> {
            q.vx *= 0.96
            q.vy = q.vy * 0.96 + 2.5 * dt
        }
        else -> {
            q.vx *= 0.92
            q.vy = q.vy * 0.92 + (if (q.kind == PartKind.SPARK) 0.0 else 6 * dt)
        }
    }
}

/** Une fusée arrivée en haut éclate en gerbe. */
private fun Game.burst(q: Particle) {
    if (mode == Mode.OVER) events.add(GameEvent.Pop)
    repeat(BURST_SPARKS) {
        val a = rnd() * TAU
        val v = 3 + rnd() * 5
        val max = 0.9 + rnd() * 0.6
        val col = if (rnd() < 0.2) PartColors.WHITE else q.col
        partList.add(Particle(q.x, q.y, cos(a) * v, sin(a) * v, 0.0, max, col, PartKind.BURST, 0.0))
    }
}

/** Feu d'artifice de l'écran du champion. */
private fun Game.fireworks(dt: Double) {
    fwT -= dt
    if (fwT > 0) return
    fwT = 0.3 + rnd() * 0.35
    val x = 1.5 + rnd() * (COLS - 3)
    val vx = (rnd() - 0.5) * 1.5
    val vy = -(10 + rnd() * 3)
    val max = 0.8 + rnd() * 0.35
    val col = PartColors.ROCKETS[floor(rnd() * PartColors.ROCKETS.size).toInt()]
    partList.add(Particle(x, ROWS + 0.3, vx, vy, 0.0, max, col, PartKind.ROCKET, 0.0))
}

/** Texte flottant (jamais pendant la démo du menu). */
internal fun Game.floatText(
    x: Double,
    y: Double,
    label: FloatLabel,
    col: Long,
) {
    if (mode != Mode.DEMO) textList.add(FloatText(x, y, label, col, 0.0))
}

internal const val TEXT_LIFE = 1.3
private const val BURST_SPARKS = 46
