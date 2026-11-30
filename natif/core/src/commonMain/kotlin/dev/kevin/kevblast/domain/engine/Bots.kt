package dev.kevin.kevblast.domain.engine

import dev.kevin.kevblast.domain.model.BotLevel
import dev.kevin.kevblast.domain.model.Config
import dev.kevin.kevblast.domain.model.Config.COLS
import dev.kevin.kevblast.domain.model.Config.ROWS
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sign

// Les bots (src/ai.js) : carte du danger (quand chaque case va brûler), recherche de chemin,
// choix de la cible. La carte du danger est en Float32, comme le Float32Array du jeu web :
// les arrondis sont identiques, donc les décisions aussi.

/** Pétard supposé, pour mesurer le danger d'un pétard que le bot envisage de poser. */
internal class Hypothetical(
    val x: Int,
    val y: Int,
    val t: Double,
    val range: Int,
    val pierce: Int,
)

private class DangerSource(
    val x: Int,
    val y: Int,
    var t: Double,
    val range: Int,
    val pierce: Int,
)

internal fun Game.botLevel(): BotLevel = BotLevel.ALL[if (mode == Mode.DEMO) 1 else settings.diff]

/** Instant où chaque case brûle (Infinity : jamais), réactions en chaîne comprises. */
internal fun Game.computeDanger(extra: Hypothetical? = null): FloatArray {
    val d = FloatArray(COLS * ROWS) { Float.POSITIVE_INFINITY }
    val list = ArrayList<DangerSource>(bombList.size + 1)
    for (b in bombList) list.add(DangerSource(b.x, b.y, b.t, b.range, b.pierce))
    if (extra != null) list.add(DangerSource(extra.x, extra.y, extra.t, extra.range, extra.pierce))
    val blasts = list.map { Rules.blastCells(it.x, it.y, it.range, it.pierce, grid) }
    propagateChains(list, blasts)
    list.forEachIndexed { i, b ->
        for (c in blasts[i]) {
            val k = Rules.key(c.x, c.y)
            d[k] = minOf(d[k].toDouble(), b.t).toFloat()
        }
    }
    for (f in flameList) if (f.t > 0) d[Rules.key(f.x, f.y)] = 0f
    for (f in fallList) d[Rules.key(f.x, f.y)] = 0f
    if (sdQueue.isNotEmpty()) {
        var n = 0
        for (c in sdQueue) {
            if (n++ >= FINALE_LOOKAHEAD) break
            val k = Rules.key(c.x, c.y)
            d[k] = minOf(d[k].toDouble(), FINALE_DANGER).toFloat()
        }
    }
    return d
}

/** Réactions en chaîne : un pétard pris dans un souffle explose au plus tard avec lui. */
private fun propagateChains(
    list: List<DangerSource>,
    blasts: List<List<Rules.BlastCell>>,
) {
    var changed = true
    var it = 0
    while (changed && it < CHAIN_PASSES) {
        changed = false
        list.forEachIndexed { ai, a ->
            for (c in blasts[ai]) {
                for (b in list) {
                    if (b !== a && b.x == c.x && b.y == c.y && b.t > a.t) {
                        b.t = a.t
                        changed = true
                    }
                }
            }
        }
        it++
    }
}

internal class PathResult(
    val path: MutableList<Pos>,
    val score: Double,
)

/**
 * Parcours en largeur depuis la case du bot. `goal` note chaque case atteinte (la meilleure gagne) ;
 * `safeOnly` n'emprunte que des cases qui ne brûleront pas, sinon des cases franchissables à temps.
 */
internal inline fun Game.bfs(
    p: Player,
    danger: FloatArray,
    safeOnly: Boolean,
    goal: (x: Int, y: Int, d: Int) -> Double,
): PathResult? {
    val sx = p.cellX
    val sy = p.cellY
    val prev = IntArray(COLS * ROWS) { -1 }
    val dist = IntArray(COLS * ROWS) { -1 }
    val q = IntArray(COLS * ROWS)
    var qn = 0
    val start = Rules.key(sx, sy)
    q[qn++] = start
    dist[start] = 0
    var best = -1
    var bestS = Double.NEGATIVE_INFINITY
    val speed = p.effectiveSpeed()
    var qi = 0
    while (qi < qn) {
        val k = q[qi++]
        val x = k % COLS
        val y = k / COLS
        val d = dist[k]
        val s = goal(x, y, d)
        if (s > bestS) {
            bestS = s
            best = k
        }
        for (dir in 0 until 4) {
            val nx = x + STEP_X[dir]
            val ny = y + STEP_Y[dir]
            if (blocked(nx, ny)) continue
            val nk = Rules.key(nx, ny)
            if (dist[nk] >= 0 || !canCross(danger[nk].toDouble(), (d + 1) / speed + ARRIVAL_MARGIN, safeOnly)) continue
            dist[nk] = d + 1
            prev[nk] = k
            q[qn++] = nk
        }
    }
    if (best < 0 || bestS == Double.NEGATIVE_INFINITY) return null
    val path = ArrayList<Pos>()
    var k = best
    while (k != start && k >= 0) {
        path.add(0, Pos(k % COLS, k / COLS))
        k = prev[k]
    }
    return PathResult(path, bestS)
}

private val STEP_X = intArrayOf(1, -1, 0, 0)
private val STEP_Y = intArrayOf(0, 0, 1, -1)

/** Case franchissable : jamais en feu, ou (hors `safeOnly`) traversée avant ou après ses flammes. */
@PublishedApi
internal fun canCross(
    danger: Double,
    arrival: Double,
    safeOnly: Boolean,
): Boolean =
    danger == Double.POSITIVE_INFINITY ||
        (!safeOnly && (arrival < danger - EARLY_MARGIN || arrival > danger + Config.FLAME + LATE_MARGIN))

/** Intérêt d'un pétard posé en (x, y) : 2 par caisse, 7 par adversaire dans le souffle. */
internal fun Game.blastValue(
    x: Int,
    y: Int,
    range: Int,
    pierce: Int,
    me: Player,
): Int {
    var v = enemiesOn(x, y, me) * ENEMY_VALUE
    Rules.forEachBlastArm(x, y, range, pierce, grid) { cx, cy, _, _, cv ->
        if (cv == Cell.SOFT) v += CRATE_VALUE
        v += enemiesOn(cx, cy, me) * ENEMY_VALUE
    }
    return v
}

private fun Game.enemiesOn(
    x: Int,
    y: Int,
    me: Player,
): Int {
    var n = 0
    for (e in playerList) if (e !== me && e.alive && e.cellX == x && e.cellY == y) n++
    return n
}

/** Le bot choisit quoi faire : fuir, poser (éventuellement en Surcharge), ou aller vers un but. */
internal fun Game.think(p: Player) {
    val df = botLevel()
    val ai = p.ai
    val x = p.cellX
    val y = p.cellY
    val danger = computeDanger()
    ai.path = mutableListOf()
    ai.flee = false
    if (danger[Rules.key(x, y)] != Float.POSITIVE_INFINITY) {
        ai.flee = true
        val r = bfs(p, danger, false) { cx, cy, d -> if (danger[Rules.key(cx, cy)] == Float.POSITIVE_INFINITY) 100.0 - d else -d * 2.0 }
        if (r != null) ai.path = r.path
        return
    }
    if (canPlace(p) && tryToBomb(p, df, x, y)) return
    val enemies = playerList.filter { it !== p && it.alive }
    val r =
        bfs(p, danger, true) { cx, cy, d ->
            var s = -d * 0.6
            val pw = powAt(cx, cy)
            if (pw != null && pw.type != PowType.CURSE) s = maxOf(s, 14.0 - d)
            val bv = blastValue(cx, cy, p.range, 0, p)
            if (bv > 0) s = maxOf(s, bv * 1.2 - d * 0.8)
            if (enemies.isNotEmpty()) {
                var md = 99
                for (e in enemies) md = minOf(md, abs(e.cellX - cx) + abs(e.cellY - cy))
                s = maxOf(s, (6 - md) * df.hunt - d * 0.3)
            }
            s + rnd() * 0.5
        }
    if (r != null && r.path.isNotEmpty()) ai.path = r.path.take(PATH_STEPS).toMutableList()
}

/** Poser un pétard (ou le charger) si un abri reste atteignable ; vrai si le bot s'y engage. */
private fun Game.tryToBomb(
    p: Player,
    df: BotLevel,
    x: Int,
    y: Int,
): Boolean {
    val ai = p.ai
    val v = blastValue(x, y, p.range, 0, p)
    var lvl = 0
    if (rnd() < df.charge) {
        val v1 = blastValue(x, y, p.range + 2, 0, p)
        if (v1 >= v + ENEMY_VALUE) lvl = 1
    }
    if (!((v > 0 || lvl != 0) && rnd() < df.aggr)) return false
    val d2 = computeDanger(Hypothetical(x, y, Config.FUSE + (if (lvl != 0) BOT_CHARGE else 0.0), p.range + (if (lvl != 0) 2 else 0), 0))
    val r = bfs(p, d2, false) { cx, cy, d -> if (d2[Rules.key(cx, cy)] == Float.POSITIVE_INFINITY) 100.0 - d else -999.0 }
    if (r == null || r.score <= 0 || r.path.isEmpty()) return false
    if (lvl != 0) {
        ai.chargeT = BOT_CHARGE
        p.charge = 0.0
        ai.esc = r.path
        return true
    }
    placeBomb(p, 0)
    ai.path = r.path
    ai.flee = true
    return true
}

internal fun Game.botUpdate(
    p: Player,
    dt: Double,
) {
    val ai = p.ai
    if (ai.chargeT > 0) {
        ai.chargeT -= dt
        p.charge += dt
        if (ai.chargeT <= 0) {
            p.charge = -1.0
            if (placeBomb(p, 1)) {
                ai.path = ai.esc?.toMutableList() ?: mutableListOf()
                ai.flee = true
            }
        }
        return
    }
    if (ai.path.isEmpty()) {
        ai.t -= dt
        if (ai.t <= 0) {
            think(p)
            ai.t = botLevel().delay + (if (ai.path.isNotEmpty()) 0.0 else IDLE_DELAY)
        }
        return
    }
    val n = ai.path[0]
    val tx = n.x + 0.5
    val ty = n.y + 0.5
    val dx = tx - p.x
    val dy = ty - p.y
    if (abs(dx) < ARRIVED && abs(dy) < ARRIVED) {
        p.x = tx
        p.y = ty
        ai.path.removeAt(0)
        arrived(p, n)
        return
    }
    if (blocked(n.x, n.y)) {
        ai.path = mutableListOf()
        return
    }
    val bx = p.x
    val by = p.y
    if (abs(dx) > abs(dy)) move(p, sign(dx).toInt(), 0, dt, abs(dx)) else move(p, 0, sign(dy).toInt(), dt, abs(dy))
    if (abs(p.x - bx) + abs(p.y - by) < STUCK_EPS) {
        ai.stuck += dt
        if (ai.stuck > STUCK_TIME) {
            ai.path = mutableListOf()
            ai.stuck = 0.0
        }
    } else {
        ai.stuck = 0.0
    }
}

/** Arrivé sur une case du chemin : on s'arrête si l'endroit est sûr (fuite) ou si la suite brûle. */
private fun Game.arrived(
    p: Player,
    n: Pos,
) {
    val ai = p.ai
    val danger = computeDanger()
    val here = danger[Rules.key(n.x, n.y)]
    if (ai.path.isEmpty()) return
    if (ai.flee) {
        if (here == Float.POSITIVE_INFINITY) ai.path = mutableListOf()
        return
    }
    val nn = ai.path[0]
    if (here != Float.POSITIVE_INFINITY || danger[Rules.key(nn.x, nn.y)] != Float.POSITIVE_INFINITY) ai.path = mutableListOf()
}

private const val CHAIN_PASSES = 6
private const val FINALE_LOOKAHEAD = 6
private const val FINALE_DANGER = 0.5
private const val ARRIVAL_MARGIN = 0.15
private const val EARLY_MARGIN = 0.35
private const val LATE_MARGIN = 0.1
private const val ENEMY_VALUE = 7
private const val CRATE_VALUE = 2
private const val PATH_STEPS = 6
private const val BOT_CHARGE = 0.6
private const val IDLE_DELAY = 0.12
private const val ARRIVED = 0.02
private const val STUCK_EPS = 1e-4
private const val STUCK_TIME = 0.4
