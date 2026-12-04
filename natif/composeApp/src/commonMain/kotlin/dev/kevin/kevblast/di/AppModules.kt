package dev.kevin.kevblast.di

import dev.kevin.kevblast.data.repository.ProfileRepositoryImpl
import dev.kevin.kevblast.domain.repository.ProfileRepository
import dev.kevin.kevblast.domain.usecase.ObserveProfileUseCase
import dev.kevin.kevblast.domain.usecase.RecordResultUseCase
import dev.kevin.kevblast.domain.usecase.ResetProfileUseCase
import dev.kevin.kevblast.domain.usecase.UpdatePreferencesUseCase
import dev.kevin.kevblast.domain.usecase.UpdateSettingsUseCase
import dev.kevin.kevblast.presentation.AppConfig
import dev.kevin.kevblast.presentation.AppController
import dev.kevin.kevblast.presentation.feedback.GameFeedback
import dev.kevin.kevblast.presentation.game.GameDeps
import dev.kevin.kevblast.presentation.game.GameViewModel
import dev.kevin.kevblast.presentation.navigation.AppNavigator
import dev.kevin.kevblast.presentation.settings.SettingsViewModel
import dev.kevin.kevblast.presentation.setup.SetupViewModel
import dev.kevin.kevblast.presentation.title.TitleViewModel
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Services du système fournis par la plateforme (stockage, vibrations, sons) et réglages de lancement. */
fun platformModule(
    services: PlatformServices,
    config: AppConfig,
): Module =
    module {
        single { services }
        single { services.store }
        single { services.haptics }
        single { services.sounds }
        single { config }
    }

val dataModule: Module =
    module {
        single<ProfileRepository> { ProfileRepositoryImpl(get()) }
    }

val domainModule: Module =
    module {
        factory { ObserveProfileUseCase(get()) }
        factory { UpdateSettingsUseCase(get()) }
        factory { UpdatePreferencesUseCase(get()) }
        factory { RecordResultUseCase(get()) }
        factory { ResetProfileUseCase(get()) }
    }

val presentationModule: Module =
    module {
        single { AppNavigator() }
        single {
            val profile = get<ObserveProfileUseCase>()
            GameFeedback(get(), get()) { profile().value }
        }
        single { AppController(get(), get()) }
        factory { GameDeps(get(), get(), get(), get(), get()) }
        viewModel { TitleViewModel(get(), get()) }
        viewModel { SetupViewModel(get(), get()) }
        viewModel { SettingsViewModel(get(), get(), get()) }
        viewModel { GameViewModel(get()) }
    }

/** Tous les modules de l'appli. */
fun appModules(
    services: PlatformServices,
    config: AppConfig,
): List<Module> = listOf(platformModule(services, config), dataModule, domainModule, presentationModule)
