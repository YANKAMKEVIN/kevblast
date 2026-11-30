package dev.kevin.kevblast.domain.model

/**
 * Réglages d'une partie : humains (1 ou 2), bots (0 à 3), niveau des bots (0 Tranquille, 1 Malin,
 * 2 Infernal), manches à gagner (2, 3 ou 5), héros des joueurs 1 et 2.
 */
data class MatchSettings(
    val humans: Int = 1,
    val bots: Int = 3,
    val diff: Int = 1,
    val goal: Int = 3,
    val h1: Int = 0,
    val h2: Int = 1,
) {
    val total: Int get() = humans + bots

    /** Bots possibles pour ce nombre d'humains (au moins 2 joueurs, au plus 4). */
    val botRange: IntRange get() = (if (humans == 1) 1 else 0)..(4 - humans)

    /**
     * Réglages cohérents, comme le menu du jeu web : le joueur 2 ne prend pas le héros du joueur 1,
     * le nombre de bots reste dans les bornes.
     */
    fun normalized(): MatchSettings {
        val r = botRange
        val second = if (h2 == h1) (h1 + 1) % HEROES else h2
        return copy(bots = bots.coerceIn(r.first, r.last), h2 = second)
    }

    companion object {
        const val HEROES = 4
        val GOALS = listOf(2, 3, 5)

        /** Réglages de la démo qui tourne derrière le menu : 4 bots Malins, sans fin. */
        val DEMO = MatchSettings(humans = 0, bots = 4, diff = 1, goal = 99, h1 = 0, h2 = 1)
    }
}

/** Palmarès : parties finies, manches jouées, titres remportés par chaque héros. */
data class Stats(
    val matches: Int = 0,
    val rounds: Int = 0,
    val titles: List<Int> = listOf(0, 0, 0, 0),
)

/** Ce que le jeu garde d'une session à l'autre (même contenu que la sauvegarde web). */
data class Profile(
    val settings: MatchSettings = MatchSettings(),
    val music: Boolean = true,
    val stats: Stats = Stats(),
    /** Vibrations (propre à l'appli native). */
    val haptics: Boolean = true,
)
