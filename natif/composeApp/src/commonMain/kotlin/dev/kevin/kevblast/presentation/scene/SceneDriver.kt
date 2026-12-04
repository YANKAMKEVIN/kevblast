package dev.kevin.kevblast.presentation.scene

import dev.kevin.kevblast.domain.engine.Game
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Une arène à dessiner : la partie, l'horloge des animations et un compteur d'images pour redessiner. */
interface Scene {
    val game: Game

    /** Horloge des animations décoratives (secondes), indépendante de la pause. */
    val now: Double

    /** Change à chaque image simulée : l'arène se redessine. */
    val frame: StateFlow<Long>
}

/**
 * Fait avancer une partie comme la boucle du jeu web (main.js) : un pas par image de l'écran (borné à
 * 50 ms), ou `turbo` pas de 1/60 s par image pour les parcours automatisés.
 */
class SceneDriver(
    private val turbo: Int,
) {
    var now: Double = 0.0
        private set

    private val _frame = MutableStateFlow(0L)
    val frame: StateFlow<Long> = _frame.asStateFlow()

    /** Pas de simulation de cette image : `turbo` pas fixes, sinon le temps réel écoulé (borné). */
    fun steps(dt: Double): List<Double> =
        if (turbo > 1) List(turbo) { STEP } else listOf(dt.coerceIn(0.0, MAX_DT))

    /** Une image : `simulate` reçoit chaque pas, puis l'arène est redessinée. */
    fun advance(
        dt: Double,
        simulate: (Double) -> Unit,
    ) {
        for (d in steps(dt)) simulate(d)
        tick(if (turbo > 1) STEP else dt.coerceIn(0.0, MAX_DT))
    }

    fun tick(dt: Double) {
        now += dt
        _frame.value++
    }

    /** Boucle autonome (parcours automatisés) : une image toutes les 16 ms, sans attendre l'écran. */
    fun runAlone(
        scope: CoroutineScope,
        onFrame: (Double) -> Unit,
    ) {
        scope.launch {
            while (isActive) {
                delay(FRAME_MS)
                onFrame(STEP)
            }
        }
    }

    companion object {
        const val STEP = 1.0 / 60
        const val MAX_DT = 0.05
        const val FRAME_MS = 16L
    }
}
