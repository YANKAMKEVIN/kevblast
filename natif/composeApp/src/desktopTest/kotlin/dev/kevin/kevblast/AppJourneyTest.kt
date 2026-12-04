package dev.kevin.kevblast

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.kevin.kevblast.di.appModules
import dev.kevin.kevblast.domain.model.MatchSettings
import dev.kevin.kevblast.domain.repository.ProfileRepository
import dev.kevin.kevblast.presentation.AppConfig
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.NoHaptics
import dev.kevin.kit.ui.NoSounds
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.time.Duration.Companion.minutes

/**
 * Parcours de l'interface complète (bureau) : règles, réglages, préparation d'une partie, pause,
 * partie jouée jusqu'au champion (en accéléré, graine fixe), palmarès, retour au titre.
 */
@OptIn(ExperimentalTestApi::class)
class AppJourneyTest {
    @BeforeTest
    fun start() {
        stopKoin()
        startKoin {
            modules(
                appModules(
                    PlatformServices(MemoryStore(), NoHaptics, NoSounds, edgeSwipeBack = false),
                    AppConfig(turbo = TURBO, seed = SEED, version = "test"),
                ),
            )
        }
    }

    @AfterTest
    fun stop() = stopKoin()

    private fun repo() = GlobalContext.get().get<ProfileRepository>()

    private fun ComposeUiTest.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.waitTag(
        tag: String,
        timeout: Long = TIMEOUT,
    ) = waitUntil(timeoutMillis = timeout) { exists(tag) }

    private fun ComposeUiTest.tap(tag: String) {
        waitTag(tag)
        // Les menus défilent ; l'écran titre et la partie, non.
        runCatching { onNodeWithTag(tag).performScrollTo() }
        onNodeWithTag(tag).performClick()
    }

    @Test
    fun `du titre au champion, puis retour au titre avec le palmares`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { TestHost { App() } }
            waitTag("ecran-titre")
            assertFalse(exists("palmares"))

            tap("regles")
            waitTag("ecran-regles")
            tap("retour")
            waitTag("ecran-titre")

            tap("reglages")
            waitTag("ecran-reglages")
            tap("vibrations")
            waitUntil(timeoutMillis = TIMEOUT) { !repo().profile.value.haptics }
            tap("retour")
            waitTag("ecran-titre")

            tap("jouer")
            waitTag("ecran-preparation")
            tap("bots-1")
            tap("niveau-2")
            tap("manches-0")
            waitUntil(timeoutMillis = TIMEOUT) { repo().profile.value.settings == MatchSettings(humans = 1, bots = 1, diff = 2, goal = 2) }
            tap("lancer")
            waitTag("ecran-partie")

            // Pause pendant la partie, puis reprise.
            tap("pause")
            waitTag("panneau-pause")
            tap("reprendre")
            waitUntil(timeoutMillis = TIMEOUT) { !exists("panneau-pause") }

            // Le joueur ne touche à rien : le bot finit par gagner la partie.
            tap("boum-0")
            waitTag("champion", MATCH_TIMEOUT)
            assertEquals(
                1,
                repo()
                    .profile.value.stats.matches,
            )

            tap("menu-principal")
            waitTag("ecran-titre")
            waitTag("palmares")
        }

    private companion object {
        const val TURBO = 12
        const val SEED = 12
        const val TIMEOUT = 20_000L
        const val MATCH_TIMEOUT = 240_000L
        val TEST_TIMEOUT = 6.minutes
    }
}

/** Cycle de vie « au premier plan » : la fenêtre de bureau le fournit, pas l'hôte de test. */
private class ResumedOwner : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this)
    override val lifecycle: Lifecycle get() = registry

    init {
        registry.currentState = Lifecycle.State.RESUMED
    }
}

@Composable
private fun TestHost(content: @Composable () -> Unit) {
    val owner = remember { ResumedOwner() }
    CompositionLocalProvider(LocalLifecycleOwner provides owner, content = content)
}
