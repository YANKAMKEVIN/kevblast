package dev.kevin.kevblast.android

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Parcours complet sur un vrai Android : titre, règles, réglages, préparation, partie (joystick, BOUM,
 * pause par le retour système), jusqu'au champion, puis retour au titre avec le palmarès. Le jeu tourne en
 * accéléré avec une graine fixe. Captures d'écran à chaque étape (récupérées par la CI).
 */
@RunWith(AndroidJUnit4::class)
class GameJourneyTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Before
    fun launch() {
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

    private fun ComposeTestRule.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeTestRule.waitTag(
        tag: String,
        timeout: Long = TIMEOUT,
    ) = waitUntil(timeout) { exists(tag) }

    private fun ComposeTestRule.tap(tag: String) {
        waitTag(tag)
        runCatching { onNodeWithTag(tag).performScrollTo() }
        onNodeWithTag(tag).performClick()
    }

    private fun capture(name: String) {
        rule.waitForIdle()
        val shot: Bitmap = instrumentation.uiAutomation.takeScreenshot() ?: return
        val dir = File(context.getExternalFilesDir(null), "captures").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
    }

    @Test
    fun duTitreAuChampion() {
        rule.waitTag("ecran-titre")
        capture("01-titre")
        rule.tap("regles")
        rule.waitTag("ecran-regles")
        capture("02-regles")
        rule.tap("retour")
        rule.tap("reglages")
        rule.waitTag("ecran-reglages")
        capture("03-reglages")
        rule.tap("retour")

        rule.tap("jouer")
        rule.waitTag("ecran-preparation")
        rule.tap("bots-1")
        rule.tap("niveau-0")
        rule.tap("manches-0")
        capture("04-preparation")
        rule.tap("lancer")
        rule.waitTag("ecran-partie")
        capture("05-compte-a-rebours")

        // Retour système : la pause s'ouvre, « Reprendre » la referme.
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitTag("panneau-pause")
        capture("06-pause")
        rule.tap("reprendre")
        rule.waitUntil(TIMEOUT) { !rule.exists("panneau-pause") }

        // Le joueur bouge un peu et pose un pétard, puis laisse faire le bot.
        rule.onNodeWithTag("joystick-0").performTouchInput { swipeRight() }
        rule.tap("boum-0")
        capture("07-partie")
        rule.waitTag("champion", MATCH_TIMEOUT)
        capture("08-champion")
        rule.tap("menu-principal")
        rule.waitTag("palmares")
        capture("09-palmares")
    }

    private companion object {
        const val TURBO = 12
        const val SEED = 12
        const val TIMEOUT = 30_000L
        const val MATCH_TIMEOUT = 300_000L
        const val PNG_QUALITY = 100
    }
}
