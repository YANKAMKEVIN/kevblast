package dev.kevin.kevblast.presentation

import dev.kevin.kevblast.data.repository.ProfileRepositoryImpl
import dev.kevin.kevblast.domain.model.MatchSettings
import dev.kevin.kevblast.domain.repository.ProfileRepository
import dev.kevin.kevblast.domain.usecase.ObserveProfileUseCase
import dev.kevin.kevblast.domain.usecase.RecordResultUseCase
import dev.kevin.kevblast.domain.usecase.UpdatePreferencesUseCase
import dev.kevin.kevblast.presentation.feedback.GameFeedback
import dev.kevin.kevblast.presentation.game.GameDeps
import dev.kevin.kevblast.presentation.game.GameViewModel
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.Haptics
import dev.kevin.kit.ui.SoundPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

class RecordingSounds : SoundPlayer {
    val played = mutableListOf<String>()
    val loaded = mutableMapOf<String, ByteArray>()
    var looping: String? = null
    var suspended = false

    override suspend fun load(sounds: Map<String, ByteArray>) {
        loaded += sounds
    }

    override fun play(
        name: String,
        volume: Float,
    ) {
        played += name
    }

    override fun loop(
        name: String,
        volume: Float,
    ) {
        looping = name
    }

    override fun stopLoop() {
        looping = null
    }

    override fun suspendAll(suspended: Boolean) {
        this.suspended = suspended
    }
}

class RecordingHaptics : Haptics {
    val calls = mutableListOf<String>()

    override fun tick() {
        calls += "tick"
    }

    override fun click() {
        calls += "click"
    }

    override fun thud(strength: Float) {
        calls += "thud"
    }

    override fun success() {
        calls += "success"
    }

    override fun failure() {
        calls += "failure"
    }
}

/** Un jeu complet en mémoire : sauvegarde, sons et vibrations enregistrés. */
class TestWorld(
    settings: MatchSettings = MatchSettings(),
) {
    val repo: ProfileRepository = ProfileRepositoryImpl(MemoryStore())
    val sounds = RecordingSounds()
    val haptics = RecordingHaptics()
    val observe = ObserveProfileUseCase(repo)
    val feedback = GameFeedback(sounds, haptics) { observe().value }

    init {
        repo.update { it.copy(settings = settings) }
    }

    fun deps(config: AppConfig = AppConfig(seed = SEED)) =
        GameDeps(config, observe, RecordResultUseCase(repo), UpdatePreferencesUseCase(repo), feedback)

    fun game(config: AppConfig = AppConfig(seed = SEED)) = GameViewModel(deps(config))

    companion object {
        const val SEED = 12
    }
}

/** Exécute un test avec un fil principal de test (les ViewModels lancent leurs tâches sur Dispatchers.Main). */
@OptIn(ExperimentalCoroutinesApi::class)
fun withMain(block: () -> Unit) {
    Dispatchers.setMain(UnconfinedTestDispatcher())
    try {
        block()
    } finally {
        Dispatchers.resetMain()
    }
}
