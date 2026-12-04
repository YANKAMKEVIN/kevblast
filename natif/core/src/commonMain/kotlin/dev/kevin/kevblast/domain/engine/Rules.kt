package dev.kevin.kevblast.domain.engine

import dev.kevin.kevblast.domain.model.Charge
import dev.kevin.kevblast.domain.model.Config.COLS
import dev.kevin.kevblast.domain.model.Config.ROWS
import dev.kevin.kevblast.domain.model.Config.SPAWN

/** Règles pures (sans état) : génération des arènes, souffle des pétards, Surcharge, bonus, Finale. */
object Rules {
    /** Seuils cumulés du tirage d'un bonus. */
    private val POW_TABLE: List<Pair<Double, PowType>> =
        listOf(
            0.25 to PowType.BOMB,
            0.5 to PowType.FIRE,
            0.66 to PowType.SPEED,
            0.74 to PowType.SHIELD,
            0.84 to PowType.KICK,
            0.95 to PowType.CURSE,
            1.0 to PowType.MAX,
        )

    private val OPEN_PILLARS = setOf(Pos(4, 4), Pos(10, 4), Pos(4, 8), Pos(10, 8), Pos(6, 6), Pos(8, 6))

    fun key(
        x: Int,
        y: Int,
    ): Int = y * COLS + x

    /** Niveau de Surcharge pour un temps de charge (0 normal, 1 portée +2, 2 flamme perçante). */
    fun chargeLevel(t: Double): Int =
        when {
            t >= Charge.FULL -> 2
            t >= Charge.HALF -> 1
            else -> 0
        }

    /** Bonus tiré au hasard ; `r` dans [0, 1). */
    fun drawPow(r: Double): PowType = POW_TABLE.firstOrNull { r < it.first }?.second ?: PowType.MAX

    /**
     * Arène du plan `kind` (0 piliers réguliers, 1 centre ouvert, 2 damier) : bordure, piliers, puis
     * caisses tirées au hasard hors des coins de départ.
     */
    fun genMap(
        kind: Int,
        rnd: () -> Double,
    ): Array<IntArray> {
        val g = Array(ROWS) { y -> IntArray(COLS) { x -> pillar(kind, x, y) } }
        if (kind == 1) g[6][7] = Cell.HARD
        if (kind == 2) {
            g[6][7] = Cell.HARD
            g[3][7] = Cell.HARD
            g[9][7] = Cell.HARD
        }
        val safe = HashSet<Int>()
        for ((sx, sy) in SPAWN) {
            val dx = if (sx < 7) 1 else -1
            val dy = if (sy < 6) 1 else -1
            for ((a, b) in listOf(0 to 0, dx to 0, 0 to dy, dx * 2 to 0, 0 to dy * 2)) safe.add(key(sx + a, sy + b))
        }
        val dens = if (kind == 2) 0.78 else 0.7
        for (y in 1 until ROWS - 1) {
            for (x in 1 until COLS - 1) {
                if (g[y][x] == Cell.FLOOR && key(x, y) !in safe && rnd() < dens) g[y][x] = Cell.SOFT
            }
        }
        return g
    }

    private fun pillar(
        kind: Int,
        x: Int,
        y: Int,
    ): Int =
        when {
            x == 0 || y == 0 || x == COLS - 1 || y == ROWS - 1 -> Cell.HARD
            x % 2 == 0 && y % 2 == 0 ->
                when (kind) {
                    0 -> Cell.HARD
                    1 -> if (Pos(x, y) in OPEN_PILLARS) Cell.FLOOR else Cell.HARD
                    else -> if ((x / 2 + y / 2) % 2 == 0) Cell.HARD else Cell.FLOOR
                }
            else -> Cell.FLOOR
        }

    /** Une case touchée par un souffle. `end` : bout du jet ; `soft` : caisse. */
    data class BlastCell(
        val x: Int,
        val y: Int,
        val o: Orient,
        val end: Boolean = false,
        val soft: Boolean = false,
    )

    /** Cases touchées par un pétard : le centre, puis chaque bras jusqu'à un bloc (ou une caisse, sauf perçage). */
    fun blastCells(
        x: Int,
        y: Int,
        range: Int,
        pierce: Int,
        grid: Array<IntArray>,
    ): List<BlastCell> {
        val out = ArrayList<BlastCell>(1 + range * 4)
        out.add(BlastCell(x, y, Orient.CENTER))
        forEachBlastArm(x, y, range, pierce, grid) { cx, cy, dx, i, v ->
            out.add(BlastCell(cx, cy, if (dx != 0) Orient.HORIZONTAL else Orient.VERTICAL, i == range, v == Cell.SOFT))
        }
        return out
    }

    /** Parcourt les bras d'un souffle sans allouer (les bots l'appellent des milliers de fois par seconde). */
    inline fun forEachBlastArm(
        x: Int,
        y: Int,
        range: Int,
        pierce: Int,
        grid: Array<IntArray>,
        visit: (cx: Int, cy: Int, dx: Int, i: Int, v: Int) -> Unit,
    ) {
        for (d in 0 until 4) {
            val dx =
                if (d == 0) {
                    1
                } else if (d == 1) {
                    -1
                } else {
                    0
                }
            val dy =
                if (d == 2) {
                    1
                } else if (d == 3) {
                    -1
                } else {
                    0
                }
            var pc = pierce
            for (i in 1..range) {
                val cx = x + dx * i
                val cy = y + dy * i
                val v = if (cx < 0 || cy < 0 || cx >= COLS || cy >= ROWS) Cell.HARD else grid[cy][cx]
                if (v == Cell.HARD) break
                visit(cx, cy, dx, i, v)
                if (v == Cell.SOFT) {
                    if (pc > 0) {
                        pc--
                        continue
                    }
                    break
                }
            }
        }
    }

    /**
     * Ordre dans lequel la Finale referme l'arène : anneaux de l'extérieur vers le centre,
     * jusqu'à la dernière case, en sautant les blocs déjà là.
     */
    fun spiral(grid: Array<IntArray>): List<Pos> {
        val out = ArrayList<Pos>()
        var r = 1
        while (true) {
            val x0 = r
            val y0 = r
            val x1 = COLS - 1 - r
            val y1 = ROWS - 1 - r
            if (x0 > x1 || y0 > y1) break
            for (x in x0..x1) out.add(Pos(x, y0))
            for (y in y0 + 1..y1) out.add(Pos(x1, y))
            if (y1 > y0) for (x in x1 - 1 downTo x0) out.add(Pos(x, y1))
            if (x1 > x0) for (y in y1 - 1 downTo y0 + 1) out.add(Pos(x0, y))
            r++
        }
        return out.filter { grid[it.y][it.x] != Cell.HARD }
    }
}
