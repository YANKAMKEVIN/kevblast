package dev.kevin.kevblast.conformance

import dev.kevin.kevblast.domain.engine.Dir
import dev.kevin.kevblast.domain.engine.Game
import dev.kevin.kevblast.domain.engine.GameEvent
import dev.kevin.kevblast.domain.engine.Rules
import dev.kevin.kevblast.domain.engine.pressBomb
import dev.kevin.kevblast.domain.engine.releaseBomb
import dev.kevin.kevblast.domain.model.MatchSettings
import dev.kevin.kit.random.Mulberry32
import dev.kevin.kit.save.fnv1a
import kotlinx.serialization.json.JsonElement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.fail

/**
 * Conformité au jeu web : arènes, souffles, Surcharge, tirage des bonus, et surtout des parties
 * complètes rejouées image par image (bots seuls, démo du menu, humains pilotés par script).
 * Toutes les 10 images, l'empreinte de l'état doit être celle du jeu web.
 */
class EngineConformanceTest {
    @Test
    fun `les arenes generees et la spirale de la Finale sont celles du jeu web`() {
        for (c in Fixtures.load("arenes").arr) {
            val rng = Mulberry32(c["graine"].i.toLong())
            val g = Rules.genMap(c["kind"].i, rng::next)
            assertEquals(c["grid"].arr.map { it.s }, g.map { it.joinToString("") }, "plan ${c["kind"].i}, graine ${c["graine"].i}")
            val spiral = Rules.spiral(g).map { listOf(it.x, it.y) }
            assertEquals(c["spiral"].arr.map { it.ints() }, spiral)
        }
    }

    @Test
    fun `les souffles, la Surcharge et le tirage des bonus suivent le jeu web`() {
        val f = Fixtures.load("souffles")
        for (c in f["blasts"].arr) {
            val cells = Rules.blastCells(c["x"].i, c["y"].i, c["range"].i, c["pierce"].i, c["grid"].grid())
            val got = cells.map { listOf(it.x, it.y, it.o.ordinal, if (it.end) 1 else 0, if (it.soft) 1 else 0) }
            assertEquals(c["cells"].arr.map { it.ints() }, got)
        }
        for (c in f["charge"].arr) assertEquals(c.arr[1].i, Rules.chargeLevel(c.arr[0].d))
        for (c in f["pows"].arr) assertEquals(c.arr[1].s, Rules.drawPow(maxOf(0.0, c.arr[0].d)).name.lowercase())
    }

    @Test
    fun `chaque partie simulee est identique image par image`() {
        val failures = ArrayList<String>()
        for (m in Fixtures.load("parties").arr) {
            val err = replay(m)
            if (err != null) failures += err
        }
        if (failures.isNotEmpty()) fail(failures.joinToString("\n\n"))
    }

    // Rejoue une partie et compare chaque image : un retour par type d'écart, lisible dans le rapport.
    @Suppress("CyclomaticComplexMethod", "ReturnCount")
    private fun replay(m: JsonElement): String? {
        val name = m["name"].s
        val st = m["settings"]
        val settings = MatchSettings(st["humans"].i, st["bots"].i, st["diff"].i, st["goal"].i, st["h1"].i, st["h2"].i)
        val game = Game(m["graine"].i.toLong())
        game.startMatch(m["demo"].b, settings)
        val inputs = m["inputs"].arr.map { it.ints() }
        val checkpoints = m["checkpoints"].arr.map { it.s }
        val full = m["full"].arr.map { it.s }
        val events = ArrayList<List<Any>>()
        var overFrames = -1
        var ii = 0
        var cp = 0
        if (fnv1a(digest(game)) != checkpoints[cp++]) return "$name : état initial différent\n${digest(game)}"
        val frames = m["frames"].i
        var frame = 1
        while (frame <= frames) {
            while (ii < inputs.size && inputs[ii][0] == frame) {
                val (_, h, code) = inputs[ii++]
                val p = game.players.firstOrNull { it.human == h } ?: continue
                when (code) {
                    in 0..4 -> p.input = DIRS[code]
                    5 -> game.pressBomb(p)
                    else -> game.releaseBomb(p)
                }
            }
            game.step(DT)
            for (e in game.drainEvents()) {
                when (e) {
                    is GameEvent.RoundOver -> events += listOf("manche", frame, e.winner ?: -1)
                    is GameEvent.Champion -> {
                        events += listOf("champion", frame, e.player)
                        overFrames = 0
                    }
                    else -> Unit
                }
            }
            if (frame % 10 == 0) {
                val h = fnv1a(digest(game))
                if (h != checkpoints[cp]) return mismatch(name, frame, full, game)
                cp++
            }
            if (frame % 3000 == 0 && full[frame / 3000 - 1] != digest(game)) return mismatch(name, frame, full, game)
            if (overFrames >= 0 && ++overFrames >= AFTER) break
            frame++
        }
        val expected = m["events"].arr.map { e -> listOf(e.arr[0].s, e.arr[1].i, e.arr[2].i) }
        if (expected != events) return "$name : événements différents\nattendu $expected\nobtenu  $events"
        if (m["final"].s != digest(game)) return "$name : état final différent"
        return null
    }

    private fun mismatch(
        name: String,
        frame: Int,
        full: List<String>,
        game: Game,
    ): String {
        val ref = full.getOrNull(frame / 3000 - 1)?.takeIf { frame % 3000 == 0 }
        return "$name : écart à l'image $frame\nobtenu : ${digest(game)}" + (ref?.let { "\nattendu : $it" } ?: "")
    }

    private companion object {
        const val DT = 1.0 / 60
        const val AFTER = 150
        val DIRS = listOf(null, Dir.UP, Dir.DOWN, Dir.LEFT, Dir.RIGHT)
    }
}
