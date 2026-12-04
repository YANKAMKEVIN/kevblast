package dev.kevin.kevblast

import androidx.compose.ui.window.ComposeUIViewController
import dev.kevin.kevblast.di.appModules
import dev.kevin.kevblast.presentation.AppConfig
import dev.kevin.kit.ui.IosHaptics
import dev.kevin.kit.ui.IosSounds
import dev.kevin.kit.ui.IosStore
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.startKoin
import org.koin.mp.KoinPlatform
import platform.Foundation.NSBundle
import platform.Foundation.NSProcessInfo
import platform.UIKit.UIViewController

/**
 * Point d'entrée iOS, appelé par la coquille SwiftUI. Arguments de lancement des parcours automatisés :
 * `-turbo N` (N pas de simulation par image) et `-graine N` (partie reproductible).
 */
@Suppress("FunctionNaming")
fun MainViewController(): UIViewController {
    startGame()
    return ComposeUIViewController { App() }
}

private fun startGame() {
    if (KoinPlatform.getKoinOrNull() != null) return
    val args = NSProcessInfo.processInfo.arguments.map { it.toString() }

    fun arg(name: String) = args.indexOf(name).takeIf { it >= 0 }?.let { args.getOrNull(it + 1)?.toIntOrNull() }
    val version =
        NSBundle.mainBundle.infoDictionary
            ?.get("CFBundleShortVersionString")
            ?.toString()
            .orEmpty()
    val config = AppConfig(turbo = (arg("-turbo") ?: 1).coerceIn(1, MAX_TURBO), seed = arg("-graine"), version = version)
    val services = PlatformServices(IosStore(), IosHaptics(), IosSounds(), edgeSwipeBack = true)
    startKoin { modules(appModules(services, config)) }
}

private const val MAX_TURBO = 60
