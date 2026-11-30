package dev.kevin.kevblast.presentation.title

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevblast.domain.engine.Game
import dev.kevin.kevblast.domain.model.Stats
import dev.kevin.kevblast.domain.usecase.ObserveProfileUseCase
import dev.kevin.kevblast.presentation.AppConfig
import dev.kevin.kevblast.presentation.scene.Scene
import dev.kevin.kevblast.presentation.scene.SceneDriver
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.random.Random

/** Ce que montre l'écran titre : le palmarès et la version. */
data class TitleUiState(
    val stats: Stats = Stats(),
    val version: String = "",
)

/**
 * Écran titre : quatre bots Malins jouent la démo dans l'arène derrière le menu (sans son, comme sur le web).
 */
class TitleViewModel(
    observeProfile: ObserveProfileUseCase,
    config: AppConfig,
) : ViewModel(),
    Scene {
    private val driver = SceneDriver(turbo = 1)

    override val game: Game = Game((config.seed ?: Random.nextInt()).toLong()).apply { startMatch(demo = true) }
    override val now: Double get() = driver.now
    override val frame: StateFlow<Long> = driver.frame

    val state: StateFlow<TitleUiState> =
        observeProfile()
            .map { TitleUiState(it.stats, config.version) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, TitleUiState(observeProfile().value.stats, config.version))

    /** Vrai : la démo avance d'elle-même (parcours automatisés) ; sinon l'écran appelle [onFrame]. */
    val selfDriven: Boolean = config.selfDriven

    init {
        if (selfDriven) driver.runAlone(viewModelScope, ::onFrame)
    }

    /** Une image de l'écran : la démo avance, ses sons sont ignorés. */
    fun onFrame(dt: Double) {
        driver.advance(dt) { game.step(it) }
        game.drainEvents()
    }
}
