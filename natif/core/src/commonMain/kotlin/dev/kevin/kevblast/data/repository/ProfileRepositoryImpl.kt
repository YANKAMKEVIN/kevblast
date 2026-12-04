package dev.kevin.kevblast.data.repository

import dev.kevin.kevblast.data.save.ProfileFormat
import dev.kevin.kevblast.domain.model.Profile
import dev.kevin.kevblast.domain.repository.ProfileRepository
import dev.kevin.kit.save.KeyValueStore
import dev.kevin.kit.save.SaveSource
import dev.kevin.kit.save.VersionedSave
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Sauvegarde versionnée (kit:core) : somme de contrôle, copie de secours, migrations.
 * Comme sur le web, une sauvegarde illisible n'est jamais écrasée en silence : elle est mise de côté
 * sous `kevblast.sauvegarde.abimee`. Les vibrations (propres à l'appli native) ont leur propre clé.
 */
class ProfileRepositoryImpl(
    private val store: KeyValueStore,
) : ProfileRepository {
    private val save = VersionedSave(store, ProfileFormat, ProfileFormat.KEY)
    private val state = MutableStateFlow(load())

    override val profile: StateFlow<Profile> = state.asStateFlow()

    private fun load(): Profile {
        val loaded = save.load()
        if (loaded.source != SaveSource.MAIN) {
            runCatching { store.read(ProfileFormat.KEY) }.getOrNull()?.let { damaged ->
                store.write(DAMAGED_KEY, damaged)
            }
        }
        val haptics = runCatching { store.read(HAPTICS_KEY) }.getOrNull() != "0"
        return loaded.data.copy(haptics = haptics)
    }

    override fun update(change: (Profile) -> Profile): Boolean {
        val before = state.value
        val next = change(before).let { it.copy(settings = it.settings.normalized()) }
        state.value = next
        var ok = true
        if (next.haptics != before.haptics) ok = store.write(HAPTICS_KEY, if (next.haptics) "1" else "0")
        if (next.copy(haptics = before.haptics) != before) ok = save.write(next) && ok
        return ok
    }

    override fun reset() {
        save.erase()
        store.remove(HAPTICS_KEY)
        state.value = Profile()
    }

    companion object {
        const val DAMAGED_KEY = "kevblast.sauvegarde.abimee"
        const val HAPTICS_KEY = "kevblast.vibrations"
    }
}
