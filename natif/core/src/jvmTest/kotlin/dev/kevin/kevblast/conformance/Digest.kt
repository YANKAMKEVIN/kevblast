package dev.kevin.kevblast.conformance

import dev.kevin.kevblast.domain.engine.Game
import dev.kevin.kevblast.domain.engine.GameInternals
import kotlin.math.floor

/** Nombre quantifié au millionième, arrondi comme Math.round, écrit en entier (comme fixtures.mjs). */
private fun q(v: Double): String = floor(v * 1e6 + 0.5).toLong().toString()

private fun Boolean.bit() = if (this) 1 else 0

/** Empreinte canonique de l'état, identique caractère pour caractère à `digest()` de fixtures.mjs. */
fun digest(g: Game): String {
    val x = GameInternals(g)
    val o = ArrayList<Any>()

    fun add(vararg v: Any) = o.addAll(v)
    add(g.mode.ordinal, g.round, g.arena, q(g.time), q(g.cd), x.lastBeep, q(x.endT), q(g.shake), g.fastForward.bit(), q(g.slow), q(x.fwT))
    add(x.sdQueueSize, q(x.sdT), x.sdBuilt.bit(), g.banner?.let { q(it.t) } ?: "-")
    add(g.grid.joinToString("") { it.joinToString("") })
    for (p in g.players) {
        val c = p.curse
        add(
            p.id,
            q(p.x),
            q(p.y),
            p.alive.bit(),
            q(p.speed),
            p.bombs,
            p.range,
            p.shield.bit(),
            q(p.inv),
            q(p.charge),
            p.chargeLvl,
            p.active,
            p.wins,
            p.kick.bit(),
            c?.type?.ordinal ?: -1,
            c?.let { q(it.t) } ?: "-",
            q(p.curseCd),
            p.dir.x,
            p.dir.y,
            q(p.walk),
            q(p.deadT),
            p.ai.path.size,
            p.ai.path.joinToString(",") { "${it.x}:${it.y}" },
            q(p.ai.t),
            q(p.ai.chargeT),
            q(p.ai.stuck),
            p.ai.flee.bit(),
            p.moving.bit(),
        )
    }
    for (b in g.bombs) add("b", b.x, b.y, q(b.t), b.owner.id, b.lvl, b.range, b.pierce, b.vx, b.vy, q(b.off), q(b.age))
    for (f in g.flames) add("f", f.x, f.y, f.o.ordinal, q(f.t), f.lvl)
    for (w in g.pows) add("w", w.x, w.y, w.type.ordinal, q(w.t))
    for (b in g.breaks) add("k", b.x, b.y, q(b.t))
    for (f in g.falls) add("l", f.x, f.y, q(f.t), f.done.bit())
    add("p", g.parts.size, g.parts.joinToString(",") { "${it.kind.ordinal}:${q(it.life)}:${q(it.max)}" })
    add("t", g.texts.size, g.texts.joinToString(",") { q(it.t) })
    return o.joinToString("|")
}
