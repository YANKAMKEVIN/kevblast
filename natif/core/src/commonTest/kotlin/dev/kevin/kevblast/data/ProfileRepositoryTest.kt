package dev.kevin.kevblast.data

import dev.kevin.kevblast.data.repository.ProfileRepositoryImpl
import dev.kevin.kevblast.data.save.ProfileFormat
import dev.kevin.kevblast.domain.model.Hero
import dev.kevin.kevblast.domain.model.Profile
import dev.kevin.kevblast.domain.usecase.ObserveProfileUseCase
import dev.kevin.kevblast.domain.usecase.RecordResultUseCase
import dev.kevin.kevblast.domain.usecase.ResetProfileUseCase
import dev.kevin.kevblast.domain.usecase.UpdatePreferencesUseCase
import dev.kevin.kevblast.domain.usecase.UpdateSettingsUseCase
import dev.kevin.kit.save.KeyValueStore
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.save.VersionedSave
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProfileRepositoryTest {
    @Test
    fun `premier lancement - reglages par defaut - rien d'ecrit`() {
        val store = MemoryStore()
        val repo = ProfileRepositoryImpl(store)
        assertEquals(Profile(), repo.profile.value)
        assertEquals(null, store.read(ProfileFormat.KEY))
    }

    @Test
    fun `les reglages et le palmares survivent a un redemarrage`() {
        val store = MemoryStore()
        val repo = ProfileRepositoryImpl(store)
        UpdateSettingsUseCase(repo)() { it.copy(humans = 2, bots = 2, diff = 2, goal = 5, h1 = 3, h2 = 1) }
        UpdatePreferencesUseCase(repo).setMusic(false)
        UpdatePreferencesUseCase(repo).setHaptics(false)
        RecordResultUseCase(repo).round()
        RecordResultUseCase(repo).champion(Hero.MOX)
        val again = ObserveProfileUseCase(ProfileRepositoryImpl(store))().value
        assertEquals(2, again.settings.humans)
        assertEquals(5, again.settings.goal)
        assertEquals(3, again.settings.h1)
        assertFalse(again.music)
        assertFalse(again.haptics)
        assertEquals(1, again.stats.matches)
        assertEquals(2, again.stats.rounds)
        assertEquals(listOf(0, 0, 0, 1), again.stats.titles)
    }

    @Test
    fun `les reglages sont normalises comme le menu web`() {
        val repo = ProfileRepositoryImpl(MemoryStore())
        UpdateSettingsUseCase(repo)() { it.copy(humans = 2, bots = 3, h1 = 2, h2 = 2) }
        val s = repo.profile.value.settings
        assertEquals(2, s.bots)
        assertEquals(3, s.h2)
        UpdateSettingsUseCase(repo)() { it.copy(humans = 1, bots = 0) }
        assertEquals(1, repo.profile.value.settings.bots)
    }

    @Test
    fun `une sauvegarde abimee est mise de cote - la copie de secours prend le relais`() {
        val store = MemoryStore()
        val repo = ProfileRepositoryImpl(store)
        RecordResultUseCase(repo).round()
        RecordResultUseCase(repo).round()
        store.write(ProfileFormat.KEY, "{abîmée")
        val again = ProfileRepositoryImpl(store).profile.value
        assertEquals(1, again.stats.rounds)
        assertEquals("{abîmée", store.read(ProfileRepositoryImpl.DAMAGED_KEY))
    }

    @Test
    fun `une sauvegarde d'une version future n'est pas lue`() {
        val store = MemoryStore()
        store.write(ProfileFormat.KEY, VersionedSave.envelope(ProfileFormat.encode(Profile()).replace("\"version\":1", "\"version\":2")))
        assertEquals(Profile(), ProfileRepositoryImpl(store).profile.value)
    }

    @Test
    fun `effacer remet tout a zero`() {
        val store = MemoryStore()
        val repo = ProfileRepositoryImpl(store)
        RecordResultUseCase(repo).champion(Hero.KEV)
        UpdatePreferencesUseCase(repo).setHaptics(false)
        ResetProfileUseCase(repo)()
        assertEquals(Profile(), repo.profile.value)
        assertEquals(Profile(), ProfileRepositoryImpl(store).profile.value)
    }

    @Test
    fun `un stockage qui refuse d'ecrire ne fait pas planter le jeu`() {
        val refusing =
            object : KeyValueStore {
                override fun read(key: String): String? = null

                override fun write(
                    key: String,
                    value: String,
                ) = false

                override fun remove(key: String) = Unit
            }
        val repo = ProfileRepositoryImpl(refusing)
        assertFalse(UpdatePreferencesUseCase(repo).setMusic(false))
        assertFalse(repo.profile.value.music)
        assertTrue(UpdatePreferencesUseCase(repo).setMusic(false))
    }
}
