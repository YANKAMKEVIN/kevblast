package dev.kevin.kevblast.domain.usecase

import dev.kevin.kevblast.domain.model.Hero
import dev.kevin.kevblast.domain.model.MatchSettings
import dev.kevin.kevblast.domain.model.Profile
import dev.kevin.kevblast.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.StateFlow

/** Le profil du joueur (réglages, musique, vibrations, palmarès), observé en continu. */
class ObserveProfileUseCase(
    private val repo: ProfileRepository,
) {
    operator fun invoke(): StateFlow<Profile> = repo.profile
}

/** Modifie les réglages de la prochaine partie (ils sont normalisés comme dans le menu web). */
class UpdateSettingsUseCase(
    private val repo: ProfileRepository,
) {
    operator fun invoke(change: (MatchSettings) -> MatchSettings): Boolean = repo.update { it.copy(settings = change(it.settings)) }
}

/** Musique et vibrations. */
class UpdatePreferencesUseCase(
    private val repo: ProfileRepository,
) {
    fun setMusic(on: Boolean): Boolean = repo.update { it.copy(music = on) }

    fun setHaptics(on: Boolean): Boolean = repo.update { it.copy(haptics = on) }
}

/** Palmarès : une manche jouée, ou une partie gagnée par un héros (comme ui.js). */
class RecordResultUseCase(
    private val repo: ProfileRepository,
) {
    fun round(): Boolean = repo.update { it.copy(stats = it.stats.copy(rounds = it.stats.rounds + 1)) }

    fun champion(hero: Hero): Boolean =
        repo.update {
            val titles =
                it.stats.titles
                    .toMutableList()
                    .also { t -> t[hero.ordinal] = t[hero.ordinal] + 1 }
            it.copy(stats = it.stats.copy(rounds = it.stats.rounds + 1, matches = it.stats.matches + 1, titles = titles))
        }
}

/** Efface réglages et palmarès. */
class ResetProfileUseCase(
    private val repo: ProfileRepository,
) {
    operator fun invoke() = repo.reset()
}
