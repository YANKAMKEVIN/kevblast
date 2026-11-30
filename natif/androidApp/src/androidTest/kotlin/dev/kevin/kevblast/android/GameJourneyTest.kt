package dev.kevin.kevblast.android

import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Configurator
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Parcours complet sur un vrai Android, au doigt : titre, règles, réglages, préparation, partie (joystick,
 * BOUM, pause par le retour système), jusqu'au champion, puis retour au titre avec le palmarès. Le jeu
 * tourne en accéléré avec une graine fixe. Captures d'écran à chaque étape (récupérées par la CI).
 *
 * UI Automator plutôt que la règle de test Compose : l'arène se redessine en continu, l'interface n'est
 * jamais « au repos » au sens de Compose ; on attend donc les éléments eux-mêmes (étiquettes de test
 * exposées comme identifiants de ressource).
 */
@RunWith(AndroidJUnit4::class)
class GameJourneyTest {
    private lateinit var scenario: ActivityScenario<MainActivity>
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val device = UiDevice.getInstance(instrumentation)

    @Before
    fun launch() {
        Configurator.getInstance().waitForIdleTimeout = IDLE_MS
        context
            .getSharedPreferences(MainActivity.STORE, 0)
            .edit()
            .clear()
            .commit()
        val intent =
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_TURBO, TURBO)
                .putExtra(MainActivity.EXTRA_SEED, SEED)
        scenario = ActivityScenario.launch(intent)
    }

    @After
    fun close() = scenario.close()

    private fun exists(tag: String) = device.hasObject(By.res(tag))

    private fun waitTag(
        tag: String,
        timeout: Long = TIMEOUT,
    ): UiObject2 {
        val found = device.wait(Until.findObject(By.res(tag)), timeout)
        if (found == null) capture("echec-$tag")
        assertNotNull("« $tag » n'apparaît pas", found)
        return found
    }

    /** Touche l'élément, en faisant défiler le menu s'il est plus bas. */
    private fun tap(tag: String) {
        val target =
            device.wait(Until.findObject(By.res(tag)), SHORT)
                ?: device.findObject(By.scrollable(true))?.scrollUntil(Direction.DOWN, Until.findObject(By.res(tag)))
                ?: waitTag(tag)
        target.click()
    }

    private fun capture(name: String) {
        val dir = File(context.getExternalFilesDir(null), "captures").apply { mkdirs() }
        device.takeScreenshot(File(dir, "$name.png"))
    }

    @Test
    fun duTitreAuChampion() {
        waitTag("ecran-titre")
        capture("01-titre")
        tap("regles")
        waitTag("ecran-regles")
        capture("02-regles")
        tap("retour")
        tap("reglages")
        waitTag("ecran-reglages")
        capture("03-reglages")
        tap("retour")

        tap("jouer")
        waitTag("ecran-preparation")
        tap("bots-1")
        tap("niveau-0")
        tap("manches-0")
        capture("04-preparation")
        tap("lancer")
        waitTag("ecran-partie")
        capture("05-compte-a-rebours")

        // Retour système : la pause s'ouvre, « Reprendre » la referme.
        device.pressBack()
        waitTag("panneau-pause")
        capture("06-pause")
        tap("reprendre")
        assertTrue("la pause ne se ferme pas", device.wait(Until.gone(By.res("panneau-pause")), TIMEOUT))

        // Le joueur bouge un peu et pose un pétard, puis laisse faire le bot.
        val stick = waitTag("joystick-0").visibleCenter
        device.swipe(stick.x, stick.y, stick.x + STICK_PX, stick.y, SWIPE_STEPS)
        tap("boum-0")
        capture("07-partie")
        waitTag("champion", MATCH_TIMEOUT)
        capture("08-champion")
        tap("menu-principal")
        waitTag("palmares")
        capture("09-palmares")
        assertTrue(exists("ecran-titre"))
    }

    private companion object {
        const val TURBO = 12
        const val SEED = 12
        const val TIMEOUT = 30_000L
        const val SHORT = 3_000L
        const val IDLE_MS = 100L
        const val MATCH_TIMEOUT = 300_000L
        const val STICK_PX = 120
        const val SWIPE_STEPS = 40
    }
}
