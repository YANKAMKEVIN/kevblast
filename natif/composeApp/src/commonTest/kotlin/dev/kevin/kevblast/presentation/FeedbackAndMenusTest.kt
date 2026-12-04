package dev.kevin.kevblast.presentation

import dev.kevin.kevblast.domain.engine.Dir
import dev.kevin.kevblast.domain.engine.GameEvent
import dev.kevin.kevblast.domain.engine.Mode
import dev.kevin.kevblast.domain.model.MatchSettings
import dev.kevin.kevblast.domain.usecase.ResetProfileUseCase
import dev.kevin.kevblast.domain.usecase.UpdatePreferencesUseCase
import dev.kevin.kevblast.domain.usecase.UpdateSettingsUseCase
import dev.kevin.kevblast.presentation.feedback.Sounds
import dev.kevin.kevblast.presentation.navigation.AppNavigator
import dev.kevin.kevblast.presentation.navigation.Route
import dev.kevin.kevblast.presentation.settings.SettingsViewModel
import dev.kevin.kevblast.presentation.setup.SetupViewModel
import dev.kevin.kevblast.presentation.title.TitleViewModel
import dev.kevin.kevblast.ui.game.stickDir
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FeedbackTest {
    @Test
    fun `chaque evenement du moteur a son son - les vibrations suivent le reglage`() {
        val w = TestWorld()
        listOf(
            GameEvent.Place(1),
            GameEvent.Boom(2),
            GameEvent.Pick,
            GameEvent.Die(true),
            GameEvent.Die(false),
            GameEvent.Shield,
            GameEvent.Beep(false),
            GameEvent.Beep(true),
            GameEvent.Slam,
            GameEvent.Kick,
            GameEvent.CurseHit,
            GameEvent.Pop,
            GameEvent.Pop,
            GameEvent.ChargeUp(2),
            GameEvent.Win,
            GameEvent.RoundOver(null),
            GameEvent.Champion(0),
        ).forEach(w.feedback::event)
        assertEquals(
            listOf(
                "pose_1",
                "boum_2",
                "bonus",
                "ko",
                "ko",
                "bouclier",
                "bip",
                "bip_depart",
                "chute",
                "coup_de_pied",
                "malediction",
                "gerbe_0",
                "gerbe_1",
                "charge_2",
                "victoire",
            ),
            w.sounds.played,
        )
        assertTrue(w.sounds.played.all { it in Sounds.ALL })
        assertTrue("failure" in w.haptics.calls && "success" in w.haptics.calls)
        val before = w.haptics.calls.size
        w.repo.update { it.copy(haptics = false) }
        w.feedback.event(GameEvent.Boom(0))
        w.feedback.ui()
        assertEquals(before, w.haptics.calls.size)
    }

    @Test
    fun `la musique ne joue qu'en partie - et seulement si elle est allumee`() {
        val w = TestWorld()
        w.feedback.music(false)
        assertNull(w.sounds.looping)
        w.feedback.music(true)
        assertEquals(Sounds.MUSIC, w.sounds.looping)
        w.feedback.music(false)
        assertNull(w.sounds.looping)
        w.repo.update { it.copy(music = false) }
        w.feedback.music(true)
        assertNull(w.sounds.looping)
        w.feedback.suspend(true)
        assertTrue(w.sounds.suspended)
    }

    @Test
    fun `la banque de sons se charge - un fichier manquant n'empeche rien`() =
        runTest {
            val w = TestWorld()
            val c = AppController(w.feedback, w.sounds)
            c.loadSounds { path -> if ("bip" in path) error("absent") else byteArrayOf(1) }
            assertTrue(c.isLoaded)
            assertEquals(Sounds.ALL.size - 2, w.sounds.loaded.size)
            assertEquals("files/sons/musique.wav", AppController.soundPath(Sounds.MUSIC))
            c.onBackground(true)
            assertTrue(w.sounds.suspended)
            c.uiTap()
            assertEquals(listOf("tick"), w.haptics.calls)
        }
}

class NavigationTest {
    @Test
    fun `titre - preparation - partie puis retour au titre`() {
        val nav = AppNavigator()
        assertEquals(Route.Title, nav.current)
        assertFalse(nav.canGoBack)
        nav.open(Route.Setup)
        nav.replace(Route.Game)
        assertEquals(listOf(Route.Title, Route.Game), nav.entries.value.map { it.route })
        nav.home()
        assertEquals(Route.Title, nav.current)
        nav.open(Route.Rules)
        assertTrue(nav.back())
        assertTrue(nav.lastWasPop)
        assertFalse(nav.back())
    }

    @Test
    fun `le joystick suit l'axe dominant - rien pres du centre`() {
        assertNull(stickDir(5f, 5f, 140f))
        assertEquals(Dir.RIGHT, stickDir(40f, 10f, 140f))
        assertEquals(Dir.LEFT, stickDir(-40f, 39f, 140f))
        assertEquals(Dir.UP, stickDir(10f, -40f, 140f))
        assertEquals(Dir.DOWN, stickDir(-10f, 60f, 140f))
    }
}

class MenuViewModelsTest {
    @Test
    fun `la demo du titre joue toute seule - sans son`() =
        withMain {
            val w = TestWorld()
            val vm = TitleViewModel(w.observe, AppConfig(seed = 3, version = "9.9"))
            assertEquals(Mode.DEMO, vm.game.mode)
            repeat(600) { vm.onFrame(1.0 / 60) }
            assertTrue(vm.now > 9.9)
            assertTrue(w.sounds.played.isEmpty())
            assertEquals("9.9", vm.state.value.version)
            assertFalse(vm.selfDriven)
        }

    @Test
    fun `la preparation garde des choix coherents - comme le menu web`() =
        withMain {
            val w = TestWorld()
            val vm = SetupViewModel(w.observe, UpdateSettingsUseCase(w.repo))
            vm.setHumans(2)
            assertEquals(2, vm.settings.value.humans)
            assertEquals(2, vm.settings.value.bots)
            vm.setBots(0)
            assertEquals(0, vm.settings.value.bots)
            vm.setHumans(1)
            assertEquals(1, vm.settings.value.bots)
            vm.setBots(4)
            assertEquals(1, vm.settings.value.bots)
            vm.setHero(0, 2)
            vm.setHero(1, 2)
            assertEquals(2, vm.settings.value.h1)
            assertEquals(1, vm.settings.value.h2)
            vm.setHero(1, 3)
            assertEquals(3, vm.settings.value.h2)
            vm.setHero(0, 9)
            assertEquals(2, vm.settings.value.h1)
            vm.setDiff(2)
            vm.setGoal(5)
            vm.setGoal(4)
            assertEquals(MatchSettings(humans = 1, bots = 1, diff = 2, goal = 5, h1 = 2, h2 = 3), vm.settings.value)
            assertEquals(vm.settings.value, w.repo.profile.value.settings)
        }

    @Test
    fun `reglages - musique - vibrations - effacement confirme`() =
        withMain {
            val w = TestWorld()
            w.repo.update { it.copy(stats = it.stats.copy(matches = 4)) }
            val vm = SettingsViewModel(w.observe, UpdatePreferencesUseCase(w.repo), ResetProfileUseCase(w.repo))
            vm.setMusic(false)
            vm.setHaptics(false)
            assertFalse(vm.state.value.profile.music)
            assertFalse(vm.state.value.profile.haptics)
            vm.askReset()
            assertTrue(vm.state.value.confirmReset)
            vm.cancelReset()
            assertFalse(vm.state.value.confirmReset)
            assertEquals(4, w.repo.profile.value.stats.matches)
            vm.askReset()
            vm.confirmReset()
            assertFalse(vm.state.value.confirmReset)
            assertEquals(0, w.repo.profile.value.stats.matches)
        }
}
