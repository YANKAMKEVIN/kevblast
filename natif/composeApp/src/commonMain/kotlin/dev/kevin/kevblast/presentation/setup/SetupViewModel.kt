package dev.kevin.kevblast.presentation.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevblast.domain.model.MatchSettings
import dev.kevin.kevblast.domain.usecase.ObserveProfileUseCase
import dev.kevin.kevblast.domain.usecase.UpdateSettingsUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Préparation d'une partie, comme le menu du jeu web : chaque choix est gardé aussitôt
 * (et rendu cohérent : le joueur 2 ne prend pas le héros du joueur 1, le nombre de bots reste possible).
 */
class SetupViewModel(
    observeProfile: ObserveProfileUseCase,
    private val updateSettings: UpdateSettingsUseCase,
) : ViewModel() {
    val settings: StateFlow<MatchSettings> =
        observeProfile()
            .map { it.settings.normalized() }
            .stateIn(viewModelScope, SharingStarted.Eagerly, observeProfile().value.settings.normalized())

    fun setHumans(n: Int) = change { it.copy(humans = n.coerceIn(1, 2)) }

    fun setBots(n: Int) = change { if (n in it.botRange) it.copy(bots = n) else it }

    fun setDiff(level: Int) = change { it.copy(diff = level.coerceIn(0, 2)) }

    fun setGoal(goal: Int) = change { if (goal in MatchSettings.GOALS) it.copy(goal = goal) else it }

    /** Héros du joueur `player` (0 ou 1) ; le joueur 2 ne peut pas prendre celui du joueur 1. */
    fun setHero(
        player: Int,
        hero: Int,
    ) = change {
        when {
            hero !in 0 until MatchSettings.HEROES -> it
            player == 0 -> it.copy(h1 = hero)
            hero != it.h1 -> it.copy(h2 = hero)
            else -> it
        }
    }

    private fun change(transform: (MatchSettings) -> MatchSettings) {
        updateSettings { transform(it.normalized()).normalized() }
    }
}
