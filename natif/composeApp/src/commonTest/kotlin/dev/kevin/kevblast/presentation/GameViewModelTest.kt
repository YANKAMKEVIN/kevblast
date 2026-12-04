package dev.kevin.kevblast.presentation

import dev.kevin.kevblast.domain.engine.Dir
import dev.kevin.kevblast.domain.engine.Mode
import dev.kevin.kevblast.domain.model.MatchSettings
import dev.kevin.kevblast.presentation.feedback.Sounds
import dev.kevin.kevblast.presentation.game.BackAction
import dev.kevin.kevblast.presentation.game.GameOverlay
import dev.kevin.kevblast.presentation.game.GameViewModel
import dev.kevin.kevblast.presentation.game.clockText
import dev.kevin.kevblast.presentation.scene.SceneDriver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameViewModelTest {
    private val step = SceneDriver.STEP

    private fun GameViewModel.frames(n: Int) = repeat(n) { onFrame(step) }

    private fun GameViewModel.untilPlay() {
        var n = 0
        while (game.mode != Mode.PLAY && n++ < MAX_FRAMES) onFrame(step)
    }

    @Test
    fun `la partie suit les reglages enregistres et commence par le compte a rebours`() =
        withMain {
            val w = TestWorld(MatchSettings(humans = 2, bots = 1, diff = 2, goal = 5, h1 = 3, h2 = 1))
            val vm = w.game()
            assertEquals(Mode.COUNTDOWN, vm.game.mode)
            val s = vm.state.value
            assertEquals(3, s.players.size)
            assertEquals(listOf(0, 1, -1), s.players.map { it.human })
            assertEquals(5, s.goal)
            assertEquals(2, s.humans)
            assertTrue(s.canPause)
            assertEquals(120, s.seconds)
        }

    @Test
    fun `le compte a rebours bipe - puis la manche commence avec la musique`() =
        withMain {
            val w = TestWorld()
            val vm = w.game()
            vm.untilPlay()
            assertEquals(Mode.PLAY, vm.game.mode)
            assertTrue(Sounds.BEEP in w.sounds.played)
            assertTrue(Sounds.BEEP_GO in w.sounds.played)
            assertEquals(Sounds.MUSIC, w.sounds.looping)
        }

    @Test
    fun `le joystick deplace le heros - la direction tenue survit aux images`() =
        withMain {
            val vm = TestWorld().game()
            vm.untilPlay()
            val p = vm.game.players[0]
            val x0 = p.x
            vm.setDir(0, Dir.RIGHT)
            vm.frames(20)
            assertTrue(p.x > x0)
            assertEquals(Dir.RIGHT, p.input)
            vm.setDir(0, null)
            vm.frames(1)
            assertNull(p.input)
        }

    @Test
    fun `un appui bref sur BOUM pose un petard - meme entre deux images`() =
        withMain {
            val w = TestWorld()
            val vm = w.game()
            vm.untilPlay()
            vm.pressBomb(0)
            vm.releaseBomb(0)
            vm.frames(1)
            assertEquals(1, vm.game.bombs.count { it.owner.human == 0 })
            assertTrue(Sounds.place(0) in w.sounds.played)
        }

    @Test
    fun `garder BOUM charge la Surcharge - relacher pose le petard charge`() =
        withMain {
            val vm = TestWorld().game()
            vm.untilPlay()
            val p = vm.game.players[0]
            vm.pressBomb(0)
            vm.frames(1)
            assertTrue(p.charge >= 0)
            vm.frames(120)
            vm.releaseBomb(0)
            vm.frames(1)
            // Les bots posent aussi leurs pétards pendant la charge : on ne compte que ceux du joueur.
            val mine = vm.game.bombs.filter { it.owner === p }
            assertEquals(1, mine.size)
            assertEquals(2, mine[0].lvl)
        }

    @Test
    fun `la pause fige la partie - relache les commandes et coupe la musique`() =
        withMain {
            val w = TestWorld()
            val vm = w.game()
            vm.untilPlay()
            vm.setDir(0, Dir.DOWN)
            vm.pressBomb(0)
            vm.frames(2)
            assertEquals(BackAction.PAUSE, vm.backAction())
            vm.togglePause()
            assertTrue(vm.state.value.paused)
            assertNull(vm.game.players[0].input)
            assertTrue(vm.game.players[0].charge < 0)
            assertNull(w.sounds.looping)
            val t = vm.game.time
            vm.frames(30)
            assertEquals(t, vm.game.time)
            assertEquals(BackAction.RESUME, vm.backAction())
            vm.togglePause()
            assertFalse(vm.state.value.paused)
            assertEquals(Sounds.MUSIC, w.sounds.looping)
        }

    @Test
    fun `passer en arriere-plan met la partie en pause`() =
        withMain {
            val vm = TestWorld().game()
            vm.frames(5)
            vm.onBackground()
            assertTrue(vm.game.paused)
            vm.onBackground()
            assertTrue(vm.game.paused)
        }

    @Test
    fun `la musique se coupe et se rallume depuis la partie`() =
        withMain {
            val w = TestWorld()
            val vm = w.game()
            vm.untilPlay()
            vm.toggleMusic()
            assertFalse(vm.state.value.music)
            assertFalse(w.repo.profile.value.music)
            vm.frames(1)
            assertNull(w.sounds.looping)
            vm.toggleMusic()
            vm.frames(1)
            assertEquals(Sounds.MUSIC, w.sounds.looping)
        }

    @Test
    fun `une partie jouee jusqu'au bout tient le palmares - puis la revanche repart a zero`() =
        withMain {
            val w = TestWorld(MatchSettings(humans = 1, bots = 3, diff = 2, goal = 2))
            val vm = w.game()
            var rounds = 0
            var n = 0
            while (vm.state.value.overlay !is GameOverlay.Champion && n++ < MAX_MATCH_FRAMES) {
                val before = vm.state.value.overlay
                vm.onFrame(step)
                val now = vm.state.value.overlay
                if (now is GameOverlay.RoundEnd && before !is GameOverlay.RoundEnd) {
                    rounds++
                    assertEquals(BackAction.NONE, vm.backAction())
                }
            }
            val champ = assertIs<GameOverlay.Champion>(vm.state.value.overlay)
            val stats = w.repo.profile.value.stats
            assertEquals(1, stats.matches)
            assertEquals(rounds + 1, stats.rounds)
            val hero =
                vm.game.players
                    .first { it.id == champ.player }
                    .hero
            assertEquals(1, stats.titles[hero.ordinal])
            assertEquals(Mode.OVER, vm.game.mode)
            assertEquals(BackAction.MENU, vm.backAction())
            assertFalse(vm.state.value.canPause)
            assertTrue(Sounds.WIN in w.sounds.played)
            vm.rematch()
            assertEquals(GameOverlay.None, vm.state.value.overlay)
            assertEquals(Mode.COUNTDOWN, vm.game.mode)
            assertTrue(
                vm.state.value.players
                    .all { it.wins == 0 },
            )
        }

    @Test
    fun `une graine fixe rejoue la meme partie`() =
        withMain {
            val a = TestWorld().game()
            val b = TestWorld().game()
            a.frames(600)
            b.frames(600)
            assertEquals(a.game.players.map { it.x to it.y }, b.game.players.map { it.x to it.y })
            assertNotEquals(0L, a.frame.value)
        }

    @Test
    fun `en accelere - chaque image avance de plusieurs pas`() =
        withMain {
            val vm = TestWorld().game(AppConfig(turbo = 4, seed = TestWorld.SEED))
            assertTrue(vm.selfDriven)
            val t = vm.game.cd
            vm.onFrame(1.0)
            assertEquals(t - 4 * step, vm.game.cd, 1e-9)
        }

    @Test
    fun `horloge de la manche`() {
        assertEquals("2:00", clockText(120))
        assertEquals("1:05", clockText(65))
        assertEquals("0:09", clockText(9))
    }

    private companion object {
        const val MAX_FRAMES = 1_000
        const val MAX_MATCH_FRAMES = 400_000
    }
}
