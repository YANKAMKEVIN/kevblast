package dev.kevin.kevblast.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevblast.domain.model.Profile
import dev.kevin.kevblast.domain.usecase.ObserveProfileUseCase
import dev.kevin.kevblast.domain.usecase.ResetProfileUseCase
import dev.kevin.kevblast.domain.usecase.UpdatePreferencesUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Réglages : musique, vibrations, palmarès, et la confirmation avant de tout effacer. */
data class SettingsUiState(
    val profile: Profile = Profile(),
    val confirmReset: Boolean = false,
)

class SettingsViewModel(
    observeProfile: ObserveProfileUseCase,
    private val preferences: UpdatePreferencesUseCase,
    private val resetProfile: ResetProfileUseCase,
) : ViewModel() {
    private val confirm = MutableStateFlow(false)

    val state: StateFlow<SettingsUiState> =
        combine(observeProfile(), confirm) { p, c -> SettingsUiState(p, c) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsUiState(observeProfile().value))

    fun setMusic(on: Boolean) = preferences.setMusic(on)

    fun setHaptics(on: Boolean) = preferences.setHaptics(on)

    fun askReset() {
        confirm.value = true
    }

    fun cancelReset() {
        confirm.value = false
    }

    fun confirmReset() {
        resetProfile()
        confirm.value = false
    }
}
