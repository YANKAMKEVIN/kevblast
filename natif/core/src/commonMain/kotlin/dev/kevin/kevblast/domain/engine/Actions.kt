package dev.kevin.kevblast.domain.engine

import dev.kevin.kevblast.domain.model.Caps
import dev.kevin.kevblast.domain.model.Config
import dev.kevin.kevblast.domain.model.lineIndex
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sign

// ---------- déplacement ----------

/** Vitesse effective : la Surcharge ralentit, la malédiction « escargot » aussi. */
fun Player.effectiveSpeed(): Double =
    speed * (if (charge >= 0) CHARGE_SLOWDOWN else 1.0) * (if (curse?.type == CurseType.SLOW) 0.5 else 1.0)

private fun Game.tryKick(
    p: Player,
    x: Int,
    y: Int,
    dx: Int,
    dy: Int,
    atLim: Boolean,
) {
    if (!p.kick || !atLim) return
    val b = bombAt(x, y) ?: return
    if (b.vx == 0 && b.vy == 0) {
        b.vx = dx
        b.vy = dy
        b.off = 0.0
        events.add(GameEvent.Kick)
    }
}

/**
 * Déplace un joueur d'une case dans la direction (dx, dy), avec le glissement qui aligne sur le
 * couloir et le contournement des coins (comme le jeu web).
 */
internal fun Game.move(
    p: Player,
    dx: Int,
    dy: Int,
    dt: Double,
    cap: Double = 99.0,
) {
    val d = minOf(p.effectiveSpeed() * dt, cap)
    if (d <= 0) return
    p.dir = Facing(dx, dy)
    p.walk += dt * 10
    if (dx != 0) {
        moveX(p, dx, d)
    } else if (dy != 0) {
        moveY(p, dy, d)
    }
}

/** Déplacement horizontal : glissement vers l'axe du couloir, contournement des coins, coup de pied. */
private fun Game.moveX(
    p: Player,
    dx: Int,
    dist: Double,
) {
    var d = dist
    val cx = floor(p.x).toInt()
    val cy = floor(p.y).toInt()
    val off = p.y - (cy + 0.5)
    if (abs(off) > ALIGN_EPS) {
        if (!blocked(cx + dx, cy)) {
            val s = minOf(abs(off), d)
            p.y -= sign(off) * s
            d -= s
            if (d <= 0) return
        } else {
            val ny = cy + sign(off).toInt()
            if (abs(off) > CORNER && !blocked(cx + dx, ny) && !blocked(cx, ny)) {
                p.y += sign(off) * d
                return
            }
        }
    }
    var nx = p.x + dx * d
    if (blocked(cx + dx, cy)) {
        val lim = cx + 0.5
        nx = if (dx > 0) minOf(nx, maxOf(lim, p.x)) else maxOf(nx, minOf(lim, p.x))
        tryKick(p, cx + dx, cy, dx, 0, abs(nx - lim) < KICK_LIM && abs(p.y - (cy + 0.5)) < KICK_ALIGN)
    }
    p.x = nx
}

/** Déplacement vertical, symétrique de [moveX]. */
private fun Game.moveY(
    p: Player,
    dy: Int,
    dist: Double,
) {
    var d = dist
    val cx = floor(p.x).toInt()
    val cy = floor(p.y).toInt()
    val off = p.x - (cx + 0.5)
    if (abs(off) > ALIGN_EPS) {
        if (!blocked(cx, cy + dy)) {
            val s = minOf(abs(off), d)
            p.x -= sign(off) * s
            d -= s
            if (d <= 0) return
        } else {
            val nx = cx + sign(off).toInt()
            if (abs(off) > CORNER && !blocked(nx, cy + dy) && !blocked(nx, cy)) {
                p.x += sign(off) * d
                return
            }
        }
    }
    var ny = p.y + dy * d
    if (blocked(cx, cy + dy)) {
        val lim = cy + 0.5
        ny = if (dy > 0) minOf(ny, maxOf(lim, p.y)) else maxOf(ny, minOf(lim, p.y))
        tryKick(p, cx, cy + dy, 0, dy, abs(ny - lim) < KICK_LIM && abs(p.x - (cx + 0.5)) < KICK_ALIGN)
    }
    p.y = ny
}

// ---------- pétards et souffles ----------

fun Game.canPlace(p: Player): Boolean {
    val x = p.cellX
    val y = p.cellY
    return p.alive && p.active < p.bombs && bombAt(x, y) == null && cell(x, y) == Cell.FLOOR
}

internal fun Game.placeBomb(
    p: Player,
    lvl: Int,
): Boolean {
    if (!canPlace(p)) return false
    val range = (if (p.curse?.type == CurseType.TINY) 1 else p.range) + (if (lvl >= 1) 2 else 0)
    bombList.add(Bomb(p.cellX, p.cellY, Config.FUSE, p, lvl, range, if (lvl >= 2) 2 else 0))
    p.active++
    events.add(GameEvent.Place(lvl))
    return true
}

internal fun Game.explode(b: Bomb) {
    if (!bombList.remove(b)) return
    b.owner.active = maxOf(0, b.owner.active - 1)
    val cells = Rules.blastCells(b.x, b.y, b.range, b.pierce, grid)
    shake = minOf(MAX_SHAKE, shake + 5 + b.lvl * 3)
    events.add(GameEvent.Boom(b.lvl))
    for (c in cells) {
        val ex = flameList.firstOrNull { it.x == c.x && it.y == c.y }
        if (ex != null) {
            ex.t = Config.FLAME
            if (c.o == Orient.CENTER) {
                ex.o = Orient.CENTER
            } else if (ex.o != c.o && ex.o != Orient.CENTER) {
                ex.o = Orient.CENTER
            }
            ex.lvl = maxOf(ex.lvl, b.lvl)
        } else {
            flameList.add(Flame(c.x, c.y, c.o, Config.FLAME, b.lvl))
        }
        if (c.soft) {
            grid[c.y][c.x] = Cell.FLOOR
            breakList.add(Break(c.x, c.y, 0.0))
            repeat(10) { part(c.x + 0.5, c.y + 0.5, PartKind.CHIP) }
        }
        bombAt(c.x, c.y)?.let { if (it.t > CHAIN_FUSE) it.t = CHAIN_FUSE }
        val pw = powAt(c.x, c.y)
        if (pw != null && !c.soft) {
            powList.remove(pw)
            repeat(6) { part(c.x + 0.5, c.y + 0.5, PartKind.SPARK) }
        }
        repeat(if (c.o == Orient.CENTER) 14 else 4) {
            part(c.x + 0.5, c.y + 0.5, if (rnd() < 0.5) PartKind.SPARK else PartKind.CONFETTI)
        }
    }
}

// ---------- commandes des humains ----------

/** Direction voulue par un humain (inversée sous la malédiction « touches inversées »). */
internal fun Player.wantedDir(): Pair<Int, Int>? {
    val d = input ?: return null
    return if (curse?.type == CurseType.REVERSE) -d.dx to -d.dy else d.dx to d.dy
}

/** Touche bombe enfoncée : la Surcharge commence. */
fun Game.pressBomb(p: Player) {
    if (mode != Mode.PLAY || paused || !p.alive) return
    if (canPlace(p) && p.charge < 0) {
        p.charge = 0.0
        p.chargeLvl = 0
    }
}

/** Touche bombe relâchée : le pétard est posé, au niveau de Surcharge atteint. */
fun Game.releaseBomb(p: Player) {
    if (p.charge >= 0) {
        val l = Rules.chargeLevel(p.charge)
        p.charge = -1.0
        if (mode == Mode.PLAY) placeBomb(p, l)
    }
}

// ---------- malédictions, K.O., bonus ----------

internal fun Game.giveCurse(
    p: Player,
    type: CurseType?,
) {
    var t = type ?: CurseType.entries[floor(rnd() * CurseType.entries.size).toInt()]
    if (t == CurseType.REVERSE && !p.isHuman) t = CurseType.SLOW
    p.curse = Curse(t, CURSE_TIME)
    floatText(p.x, p.y - 0.6, FloatLabel.Cursed(t), CURSE_TEXT)
}

internal fun Game.kill(p: Player) {
    if (!p.alive || p.inv > 0) return
    if (p.shield) {
        p.shield = false
        p.inv = SHIELD_INV
        events.add(GameEvent.Shield)
        repeat(14) { part(p.x, p.y, PartKind.SPARK, SHIELD_SPARK) }
        return
    }
    floatText(p.x, p.y - 1.1, FloatLabel.KoLine(p.hero, lineIndex(round + p.id)), p.hero.lt)
    p.alive = false
    p.deadT = 0.0
    p.charge = -1.0
    p.curse = null
    events.add(GameEvent.Die(p.isHuman))
    if (mode == Mode.PLAY && playerList.count { it.alive } <= 1 && slow <= 0) {
        slow = KO_SLOW
        focusX = p.x
        focusY = p.y
        floatText(p.x, p.y - 0.8, FloatLabel.Ko, KO_TEXT)
    }
    shake += 6
    repeat(30) { part(p.x, p.y, PartKind.CONFETTI) }
    repeat(12) { part(p.x, p.y, PartKind.SPARK, p.hero.col) }
}

internal fun Game.updatePlayer(
    p: Player,
    dt: Double,
) {
    if (!p.alive) {
        p.deadT += dt
        return
    }
    p.inv = maxOf(0.0, p.inv - dt)
    updateCurse(p, dt)
    if (p.isHuman) {
        p.moving = false
        if (mode == Mode.PLAY) {
            p.wantedDir()?.let { (dx, dy) ->
                move(p, dx, dy, dt)
                p.moving = true
            }
            if (p.charge >= 0) {
                p.charge += dt
                val l = Rules.chargeLevel(p.charge)
                if (l > p.chargeLvl) {
                    p.chargeLvl = l
                    events.add(GameEvent.ChargeUp(l))
                }
            }
        }
    } else {
        botUpdate(p, dt)
        p.moving = p.ai.path.isNotEmpty()
    }
    val cx = p.cellX
    val cy = p.cellY
    if (flameAt(cx, cy) != null) kill(p)
    val pw = powAt(cx, cy)
    if (pw != null && p.alive) pickUp(p, pw)
}

private fun Game.updateCurse(
    p: Player,
    dt: Double,
) {
    val curse = p.curse
    if (curse != null) {
        curse.t -= dt
        if (curse.t <= 0) {
            p.curse = null
            floatText(p.x, p.y - 0.6, FloatLabel.Freed, FREED_TEXT)
        } else if (curse.type == CurseType.DROPPER && p.charge < 0 && inPlay() && canPlace(p)) {
            placeBomb(p, 0)
        }
    }
    p.curseCd = maxOf(0.0, p.curseCd - dt)
    val still = p.curse ?: return
    if (p.curseCd > 0) return
    for (q in playerList) {
        if (q !== p && q.alive && q.curse == null && hypot(q.x - p.x, q.y - p.y) < PASS_DISTANCE) {
            p.curse = null
            giveCurse(q, still.type)
            q.curseCd = PASS_COOLDOWN
            p.curseCd = PASS_COOLDOWN
            floatText(p.x, p.y - 0.6, FloatLabel.Passed, FREED_TEXT)
            break
        }
    }
}

private fun Game.pickUp(
    p: Player,
    pw: Pow,
) {
    powList.remove(pw)
    when (pw.type) {
        PowType.BOMB -> p.bombs = minOf(Caps.BOMBS, p.bombs + 1)
        PowType.FIRE -> p.range = minOf(Caps.RANGE, p.range + 1)
        PowType.SPEED -> p.speed = minOf(Caps.SPEED, p.speed + Caps.SPEED_STEP)
        PowType.SHIELD -> p.shield = true
        PowType.KICK -> p.kick = true
        PowType.MAX -> p.range = Caps.RANGE
        PowType.CURSE -> Unit
    }
    if (pw.type == PowType.CURSE) {
        giveCurse(p, null)
        events.add(GameEvent.CurseHit)
    } else {
        floatText(p.x, p.y - 0.6, FloatLabel.Power(pw.type), POWER_TEXT)
    }
    events.add(GameEvent.Pick)
    repeat(10) { part(p.x, p.y, PartKind.SPARK, POWER_TEXT) }
}

private const val CHARGE_SLOWDOWN = 0.45
private const val ALIGN_EPS = 0.01
private const val CORNER = 0.12
private const val KICK_LIM = 0.03
private const val KICK_ALIGN = 0.05
private const val MAX_SHAKE = 14.0
private const val CHAIN_FUSE = 0.08
private const val CURSE_TIME = 10.0
private const val SHIELD_INV = 1.4
private const val KO_SLOW = 1.5
private const val PASS_DISTANCE = 0.75
private const val PASS_COOLDOWN = 1.2
private const val CURSE_TEXT = 0xFFD9A8FF
private const val FREED_TEXT = 0xFF9FF6FF
private const val KO_TEXT = 0xFFFFC63A
private const val POWER_TEXT = 0xFFFFF3B0
private const val SHIELD_SPARK = 0xFF99FFFF

private fun Game.inPlay() = mode == Mode.PLAY || mode == Mode.DEMO
