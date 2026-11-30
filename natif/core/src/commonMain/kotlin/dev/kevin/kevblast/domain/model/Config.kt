package dev.kevin.kevblast.domain.model

/** Constantes du jeu (identiques à src/config.js). */
object Config {
    const val COLS = 15
    const val ROWS = 13

    /** Durée de la mèche d'un pétard (s). */
    const val FUSE = 2.5

    /** Durée d'une flamme (s). */
    const val FLAME = 0.55

    /** Durée d'une manche avant la Finale (s). */
    const val ROUND = 120.0

    /** Nombre d'arènes du Grand Festival. */
    const val ARENAS = 5

    /** Probabilité qu'une caisse détruite laisse un bonus. */
    const val POW_CHANCE = 0.34

    /** Délai entre deux manches, avant la suivante (s, temps réel). */
    const val BETWEEN_ROUNDS = 2.3

    /** Cases de départ des 4 joueurs. */
    val SPAWN: List<Pair<Int, Int>> = listOf(1 to 1, 13 to 11, 13 to 1, 1 to 11)
}

/** Plafonds des améliorations. */
object Caps {
    const val BOMBS = 8
    const val RANGE = 9
    const val SPEED = 6.0
    const val SPEED_STEP = 0.45
    const val BASE_SPEED = 3.4
    const val TURBO_SPEED = 3.95
}

/** Surcharge : secondes de charge pour chaque niveau. */
object Charge {
    const val HALF = 0.5
    const val FULL = 1.1
}

/** Niveau des bots : agressivité, temps de réaction, goût pour la Surcharge, chasse. */
data class BotLevel(
    val aggr: Double,
    val delay: Double,
    val charge: Double,
    val hunt: Double,
) {
    companion object {
        val ALL: List<BotLevel> =
            listOf(
                BotLevel(aggr = 0.3, delay = 0.28, charge = 0.0, hunt = 0.2),
                BotLevel(aggr = 0.65, delay = 0.1, charge = 0.25, hunt = 0.6),
                BotLevel(aggr = 0.95, delay = 0.0, charge = 0.55, hunt = 1.0),
            )
    }
}
