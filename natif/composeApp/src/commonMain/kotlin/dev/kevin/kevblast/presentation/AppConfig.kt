package dev.kevin.kevblast.presentation

/** Réglages de lancement. Les parcours automatisés lancent le jeu en accéléré, avec une graine fixe. */
data class AppConfig(
    /** Pas de simulation (1/60 s) par image ; au-delà de 1, le jeu avance tout seul sans attendre l'écran. */
    val turbo: Int = 1,
    /** Graine des parties (null : tirée au hasard), pour rejouer la même partie. */
    val seed: Int? = null,
    val version: String = "",
) {
    /** Le jeu avance par lui-même (parcours automatisés) au lieu de suivre les images de l'écran. */
    val selfDriven: Boolean get() = turbo > 1
}
