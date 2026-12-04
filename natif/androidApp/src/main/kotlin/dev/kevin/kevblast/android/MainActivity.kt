package dev.kevin.kevblast.android

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import dev.kevin.kevblast.AndroidApp
import dev.kevin.kevblast.di.appModules
import dev.kevin.kevblast.presentation.AppConfig
import dev.kevin.kit.ui.AndroidHaptics
import dev.kevin.kit.ui.AndroidSounds
import dev.kevin.kit.ui.AndroidStore
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

/** Coquille Android : écran de démarrage du système, bord à bord, puis le jeu partagé. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        startGame(applicationContext, configFrom(intent))
        setContent { AndroidApp() }
    }

    companion object {
        /** Pas de simulation par image pour les parcours automatisés (le jeu avance seul, en accéléré). */
        const val EXTRA_TURBO = "turbo"

        /** Graine des parties pour les parcours automatisés (partie reproductible). */
        const val EXTRA_SEED = "graine"

        /** Nom du stockage (préférences partagées) de la sauvegarde. */
        const val STORE = "kevblast"

        private const val MAX_TURBO = 60

        fun configFrom(intent: Intent?): AppConfig =
            AppConfig(
                turbo = (intent?.getIntExtra(EXTRA_TURBO, 1) ?: 1).coerceIn(1, MAX_TURBO),
                seed = intent?.takeIf { it.hasExtra(EXTRA_SEED) }?.getIntExtra(EXTRA_SEED, 0),
                version = BuildConfig.VERSION_NAME,
            )

        /** Démarre Koin une seule fois par processus (l'activité peut être recréée). */
        fun startGame(
            context: Context,
            config: AppConfig,
        ) {
            if (GlobalContext.getOrNull() != null) return
            val services =
                PlatformServices(AndroidStore(context, STORE), AndroidHaptics(context), AndroidSounds(context), edgeSwipeBack = false)
            startKoin { modules(appModules(services, config)) }
        }
    }
}
