package dev.kevin.kevblast.presentation.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevblast.domain.engine.Dir
import dev.kevin.kevblast.domain.engine.Game
import dev.kevin.kevblast.domain.engine.GameEvent
import dev.kevin.kevblast.domain.engine.Mode
import dev.kevin.kevblast.domain.engine.Player
import dev.kevin.kevblast.domain.engine.pressBomb
import dev.kevin.kevblast.domain.engine.releaseBomb
import dev.kevin.kevblast.domain.model.lineIndex
import dev.kevin.kevblast.domain.usecase.ObserveProfileUseCase
import dev.kevin.kevblast.domain.usecase.RecordResultUseCase
import dev.kevin.kevblast.domain.usecase.UpdatePreferencesUseCase
import dev.kevin.kevblast.presentation.AppConfig
import dev.kevin.kevblast.presentation.feedback.GameFeedback
import dev.kevin.kevblast.presentation.scene.Scene
import dev.kevin.kevblast.presentation.scene.SceneDriver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.floor
import kotlin.random.Random

/** Dépendances de l'écran de partie. */
class GameDeps(
    val config: AppConfig,
    val observeProfile: ObserveProfileUseCase,
    val recordResult: RecordResultUseCase,
    val preferences: UpdatePreferencesUseCase,
    val feedback: GameFeedback,
)

/**
 * Une partie : la boucle de jeu, les commandes tactiles des joueurs, la pause, les sons, le palmarès.
 * Les commandes sont lues à chaque image avant la simulation, comme pollInputs du jeu web : un appui
 * maintenu sur le bouton BOUM charge la Surcharge, le relâcher pose le pétard.
 */
class GameViewModel(
    private val deps: GameDeps,
) : ViewModel(),
    Scene {
    private val driver = SceneDriver(deps.config.turbo)

    override val game: Game = Game((deps.config.seed ?: Random.nextInt()).toLong())
    override val now: Double get() = driver.now
    override val frame: StateFlow<Long> = driver.frame

    private val held = arrayOfNulls<Dir>(HUMANS)
    private val bomb = BooleanArray(HUMANS)
    private val prevBomb = BooleanArray(HUMANS)

    /** Appui et relâché arrivés entre deux images : le pétard est quand même posé. */
    private val tapped = BooleanArray(HUMANS)

    private val _state = MutableStateFlow(GameUiState())
    val state: StateFlow<GameUiState> = _state.asStateFlow()

    val selfDriven: Boolean = deps.config.selfDriven

    init {
        start()
        if (selfDriven) driver.runAlone(viewModelScope, ::onFrame)
    }

    private fun start() {
        game.startMatch(
            demo = false,
            matchSettings =
                deps
                    .observeProfile()
                    .value.settings
                    .normalized(),
        )
        held.fill(null)
        bomb.fill(false)
        prevBomb.fill(false)
        tapped.fill(false)
        refresh(GameOverlay.None)
    }

    // ---------- commandes ----------

    /** Joystick du joueur `human` (0 ou 1) : direction tenue, ou null au repos. */
    fun setDir(
        human: Int,
        dir: Dir?,
    ) {
        if (human in held.indices) held[human] = dir
    }

    fun pressBomb(human: Int) {
        if (human !in bomb.indices) return
        bomb[human] = true
    }

    fun releaseBomb(human: Int) {
        if (human !in bomb.indices) return
        if (bomb[human] && !prevBomb[human]) tapped[human] = true
        bomb[human] = false
    }

    private fun applyInputs() {
        for (p in game.players) {
            if (!p.isHuman || p.human !in held.indices) continue
            p.input = held[p.human]
            readBomb(p)
        }
    }

    private fun readBomb(p: Player) {
        val h = p.human
        val down = bomb[h] || tapped[h]
        if (down && !prevBomb[h]) game.pressBomb(p)
        if (tapped[h] && !bomb[h]) {
            game.releaseBomb(p)
            prevBomb[h] = false
        } else {
            if (!down && prevBomb[h]) game.releaseBomb(p)
            prevBomb[h] = down
        }
        tapped[h] = false
    }

    // ---------- boucle ----------

    /** Une image de l'écran : commandes, simulation, sons, palmarès, panneaux. */
    fun onFrame(dt: Double) {
        applyInputs()
        driver.advance(dt) { game.step(it) }
        var overlay = _state.value.overlay
        for (e in game.drainEvents()) {
            deps.feedback.event(e)
            overlay = onEvent(e) ?: overlay
        }
        if (game.mode == Mode.COUNTDOWN || game.mode == Mode.PLAY) overlay = GameOverlay.None
        refresh(overlay)
    }

    private fun onEvent(e: GameEvent): GameOverlay? =
        when (e) {
            is GameEvent.RoundOver -> {
                deps.recordResult.round()
                val w = e.winner?.let { id -> game.players.first { it.id == id } }
                GameOverlay.RoundEnd(e.winner, lineIndex(game.round + (w?.wins ?: 0)))
            }
            is GameEvent.Champion -> {
                val c = game.players.first { it.id == e.player }
                deps.recordResult.champion(c.hero)
                GameOverlay.Champion(c.id, lineIndex(game.round))
            }
            else -> null
        }

    private fun refresh(overlay: GameOverlay) {
        val profile = deps.observeProfile().value
        val inMatch = game.mode != Mode.MENU && game.mode != Mode.DEMO
        deps.feedback.music(inMatch && !game.paused)
        _state.value =
            GameUiState(
                players = game.players.map(HudPlayer::of),
                humans = game.settings.humans,
                goal = game.settings.goal,
                seconds = if (game.time > 0) floor(game.time).toInt() else 0,
                finale = game.isFinale,
                paused = game.paused,
                canPause = canPause(),
                overlay = overlay,
                music = profile.music,
                arena = game.arena,
            )
    }

    private fun canPause() = game.mode == Mode.PLAY || game.mode == Mode.COUNTDOWN

    // ---------- pause, retour, fin ----------

    /** Pause (ou reprise) : seulement pendant le compte à rebours ou la manche, comme sur le web. */
    fun togglePause() {
        if (!canPause()) return
        game.paused = !game.paused
        if (game.paused) releaseAll()
        refresh(_state.value.overlay)
    }

    /** L'appli passe en arrière-plan : la partie se met en pause. */
    fun onBackground() {
        if (canPause() && !game.paused) togglePause()
    }

    private fun releaseAll() {
        held.fill(null)
        bomb.fill(false)
        tapped.fill(false)
        for (p in game.players) {
            if (p.isHuman) {
                p.input = null
                if (p.charge >= 0) p.charge = -1.0
            }
        }
        prevBomb.fill(false)
    }

    /** Ce que fait le retour du système dans l'état présent. */
    fun backAction(): BackAction =
        when {
            canPause() -> if (game.paused) BackAction.RESUME else BackAction.PAUSE
            game.mode == Mode.OVER -> BackAction.MENU
            else -> BackAction.NONE
        }

    /** Revanche : nouvelle partie avec les mêmes réglages. */
    fun rematch() = start()

    fun toggleMusic() {
        deps.preferences.setMusic(!deps.observeProfile().value.music)
        refresh(_state.value.overlay)
    }

    override fun onCleared() {
        deps.feedback.music(false)
    }

    private companion object {
        const val HUMANS = 2
    }
}

/** Temps affiché par l'horloge de la manche (« 1:05 »). */
fun clockText(seconds: Int): String = "${seconds / MINUTE}:${(seconds % MINUTE).toString().padStart(2, '0')}"

private const val MINUTE = 60
