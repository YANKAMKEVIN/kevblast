package dev.kevin.kevblast.presentation.navigation

/** Les écrans du jeu. */
sealed interface Route {
    data object Title : Route

    /** Préparation d'une partie (joueurs, héros, bots, manches). */
    data object Setup : Route

    data object Rules : Route

    data object Settings : Route

    data object Game : Route
}

/** Une entrée de la pile : un écran et son identifiant unique (durée de vie de ses ViewModels). */
data class Entry(
    val id: Long,
    val route: Route,
)
