package dev.kevin.kevblast.domain

import dev.kevin.kevblast.domain.engine.Cell
import dev.kevin.kevblast.domain.engine.CurseType
import dev.kevin.kevblast.domain.engine.Dir
import dev.kevin.kevblast.domain.engine.Game
import dev.kevin.kevblast.domain.engine.GameEvent
import dev.kevin.kevblast.domain.engine.Mode
import dev.kevin.kevblast.domain.engine.canPlace
import dev.kevin.kevblast.domain.engine.effectiveSpeed
import dev.kevin.kevblast.domain.engine.pressBomb
import dev.kevin.kevblast.domain.engine.releaseBomb
import dev.kevin.kevblast.domain.model.Config
import dev.kevin.kevblast.domain.model.Hero
import dev.kevin.kevblast.domain.model.MatchSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val DT = 1.0 / 60

/** Partie réelle prête à jouer (compte à rebours passé). */
private fun started(
    settings: MatchSettings = MatchSettings(humans = 1, bots = 1, h1 = 0),
    seed: Long = 3,
): Game {
    val g = Game(seed)
    g.startMatch(false, settings)
    while (g.mode == Mode.COUNTDOWN) g.step(DT)
    g.drainEvents()
    return g
}

/** Arène vide (bordure seulement), joueurs placés aux cases données, sans bouclier. */
private fun Game.emptyArena(vararg cells: Pair<Int, Int>) {
    for (y in 0 until Config.ROWS) {
        for (x in 0 until Config.COLS) {
            grid[y][x] = if (x == 0 || y == 0 || x == Config.COLS - 1 || y == Config.ROWS - 1) Cell.HARD else Cell.FLOOR
        }
    }
    players.forEachIndexed { i, p ->
        val (x, y) = cells.getOrElse(i) { 13 to 11 }
        p.x = x + 0.5
        p.y = y + 0.5
        p.shield = false
    }
}

private fun Game.run(seconds: Double) = repeat((seconds / DT).toInt()) { step(DT) }

class GameTest {
    @Test
    fun `chaque heros a son pouvoir de depart`() {
        val g = Game(1)
        g.startMatch(false, MatchSettings(humans = 2, bots = 2, h1 = 1, h2 = 3))
        val byHero = g.players.associateBy { it.hero }
        assertEquals(listOf(Hero.NOVA, Hero.MOX, Hero.KEV, Hero.PIP), g.players.map { it.hero })
        assertEquals(3, byHero.getValue(Hero.KEV).range)
        assertEquals(3.95, byHero.getValue(Hero.NOVA).speed)
        assertEquals(2, byHero.getValue(Hero.PIP).bombs)
        assertTrue(byHero.getValue(Hero.MOX).shield)
        assertEquals(listOf(0, 1, -1, -1), g.players.map { it.human })
    }

    @Test
    fun `le compte a rebours bipe puis lance la manche`() {
        val g = Game(2)
        g.startMatch(false, MatchSettings())
        assertEquals(Mode.COUNTDOWN, g.mode)
        g.run(3.3)
        assertEquals(Mode.PLAY, g.mode)
        val beeps = g.drainEvents().filterIsInstance<GameEvent.Beep>()
        assertEquals(listOf(false, false, false, true), beeps.map { it.go })
    }

    @Test
    fun `poser - exploser - eliminer`() {
        val g = started()
        g.emptyArena(3 to 3, 5 to 3)
        val me = g.players[0]
        g.players[1].ai.t = 100.0
        g.pressBomb(me)
        g.releaseBomb(me)
        assertEquals(1, g.bombs.size)
        assertFalse(g.canPlace(me))
        g.run(Config.FUSE + 0.1)
        assertFalse(me.alive)
        assertFalse(g.players[1].alive)
        val events = g.drainEvents()
        assertTrue(events.any { it is GameEvent.Boom })
        assertTrue(events.any { it is GameEvent.Die && it.human })
    }

    @Test
    fun `la Surcharge allonge le souffle et ralentit le poseur`() {
        val g = started()
        g.emptyArena(3 to 3, 11 to 9)
        val me = g.players[0]
        g.pressBomb(me)
        val normal = me.effectiveSpeed()
        g.run(1.2)
        assertEquals(2, me.chargeLvl)
        assertTrue(normal < me.speed)
        g.releaseBomb(me)
        val b = g.bombs.single()
        assertEquals(2, b.lvl)
        assertEquals(me.range + 2, b.range)
        assertEquals(2, b.pierce)
        assertTrue(g.drainEvents().filterIsInstance<GameEvent.ChargeUp>().map { it.lvl } == listOf(1, 2))
    }

    @Test
    fun `le bouclier encaisse un souffle`() {
        val g = started()
        g.emptyArena(3 to 3, 11 to 9)
        val me = g.players[0]
        me.shield = true
        g.pressBomb(me)
        g.releaseBomb(me)
        g.run(Config.FUSE + 0.1)
        assertTrue(me.alive)
        assertFalse(me.shield)
        assertTrue(g.drainEvents().contains(GameEvent.Shield))
    }

    @Test
    fun `les humains bougent selon le joystick - inverse sous malediction`() {
        val g = started()
        g.emptyArena(5 to 5, 11 to 9)
        val me = g.players[0]
        me.input = Dir.RIGHT
        g.run(0.3)
        assertTrue(me.x > 5.5)
        val x = me.x
        me.curse =
            dev.kevin.kevblast.domain.engine
                .Curse(CurseType.REVERSE, 5.0)
        g.run(0.3)
        assertTrue(me.x < x)
        assertTrue(me.moving)
    }

    @Test
    fun `la pause fige la partie`() {
        val g = started()
        val t = g.time
        g.paused = true
        g.run(1.0)
        assertEquals(t, g.time)
        g.paused = false
        g.run(1.0)
        assertTrue(g.time < t)
    }

    @Test
    fun `humains elimines - acceleration - puis manche suivante apres le delai`() {
        val g = started(MatchSettings(humans = 1, bots = 3, goal = 5), seed = 4)
        g.players[0].shield = false
        g.players[0].alive = false
        g.step(DT)
        assertTrue(g.fastForward)
        var guard = 0
        while (g.mode == Mode.PLAY && guard++ < 60 * 400) g.step(DT)
        assertEquals(Mode.ROUND_END, g.mode)
        assertTrue(g.betweenRounds)
        assertNotNull(g.drainEvents().filterIsInstance<GameEvent.RoundOver>().singleOrNull())
        g.run(Config.BETWEEN_ROUNDS + 0.1)
        assertEquals(Mode.COUNTDOWN, g.mode)
        assertEquals(2, g.round)
    }

    @Test
    fun `une partie de bots va jusqu'au champion et au feu d'artifice`() {
        val g = Game(7)
        g.startMatch(false, MatchSettings(humans = 0, bots = 4, goal = 2))
        var guard = 0
        while (g.mode != Mode.OVER && guard++ < 60 * 60 * 20) g.step(DT)
        assertEquals(Mode.OVER, g.mode)
        val champ = assertNotNull(g.champion)
        assertEquals(2, champ.wins)
        val events = g.drainEvents()
        assertTrue(events.contains(GameEvent.Win))
        assertEquals(champ.id, events.filterIsInstance<GameEvent.Champion>().single().player)
        g.run(2.0)
        assertTrue(g.parts.any { it.kind == dev.kevin.kevblast.domain.engine.PartKind.BURST })
        assertTrue(g.drainEvents().contains(GameEvent.Pop))
    }

    @Test
    fun `la Finale referme l'arene`() {
        val g = started(MatchSettings(humans = 1, bots = 1), seed = 9)
        g.emptyArena(1 to 1, 13 to 11)
        g.players.forEach { it.inv = 1e9 }
        g.run(Config.ROUND + 2.0)
        assertTrue(g.isFinale)
        assertTrue(g.grid[1][3] == Cell.HARD)
        assertTrue(g.drainEvents().contains(GameEvent.Slam))
    }

    @Test
    fun `le coup de pied fait glisser le petard`() {
        val g = started()
        g.emptyArena(3 to 3, 11 to 9)
        val me = g.players[0]
        me.kick = true
        g.pressBomb(me)
        g.releaseBomb(me)
        me.x = 2.5
        me.input = Dir.RIGHT
        g.run(0.4)
        assertTrue(g.drainEvents().contains(GameEvent.Kick))
        me.input = null
        g.run(0.5)
        assertTrue(g.bombs.single().x > 4)
    }

    @Test
    fun `une malediction se refile au contact`() {
        val g = started()
        g.emptyArena(3 to 3, 4 to 3)
        val me = g.players[0]
        val other = g.players[1]
        me.curse =
            dev.kevin.kevblast.domain.engine
                .Curse(CurseType.SLOW, 5.0)
        me.x = 3.9
        other.x = 4.4
        other.ai.t = 10.0
        g.step(DT)
        assertNull(me.curse)
        assertEquals(CurseType.SLOW, other.curse?.type)
    }

    @Test
    fun `la demo du menu tourne sans fin et sans texte`() {
        val g = Game(5)
        g.startMatch(true)
        g.run(90.0)
        assertEquals(Mode.DEMO, g.mode)
        assertTrue(g.texts.isEmpty())
        assertTrue(g.round >= 1)
    }
}
