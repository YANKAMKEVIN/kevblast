package dev.kevin.kevblast.domain.repository

import dev.kevin.kevblast.domain.model.Profile
import kotlinx.coroutines.flow.StateFlow

/** Réglages, musique, vibrations et palmarès du joueur, gardés d'une session à l'autre. */
interface ProfileRepository {
    val profile: StateFlow<Profile>

    /** Modifie et enregistre aussitôt ; faux si le système a refusé l'écriture. */
    fun update(change: (Profile) -> Profile): Boolean

    /** Efface tout (réglages et palmarès). */
    fun reset()
}
