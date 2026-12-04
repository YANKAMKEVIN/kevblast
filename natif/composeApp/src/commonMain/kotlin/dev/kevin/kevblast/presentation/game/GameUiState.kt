package dev.kevin.kevblast.presentation.game

import dev.kevin.kevblast.domain.engine.Player
import dev.kevin.kevblast.domain.model.Caps
import dev.kevin.kevblast.domain.model.Hero
import kotlin.math.roundToInt

/** Carte d'un joueur dans la barre du haut (comme la barre des joueurs du jeu web). */
data class HudPlayer(
    val id: Int,
    val hero: Hero,
    /** Numéro du joueur humain (0 ou 1), -1 pour un bot. */
    val human: Int,
    val alive: Boolean,
    val bombs: Int,
    val range: Int,
    /** Niveau de vitesse gagné (0 au départ, comme « » » du web). */
    val speed: Int,
    val shield: Boolean,
    val kick: Boolean,
    val cursed: Boolean,
    val wins: Int,
) {
    companion object {
        fun of(p: Player) =
            HudPlayer(
                id = p.id,
                hero = p.hero,
                human = p.human,
                alive = p.alive,
                bombs = p.bombs,
                range = p.range,
                speed = ((p.speed - Caps.BASE_SPEED) / Caps.SPEED_STEP).roundToInt(),
                shield = p.shield,
                kick = p.kick,
                cursed = p.curse != null,
                wins = p.wins,
            )
    }
}

/** Panneau affiché par-dessus l'arène. */
sealed interface GameOverlay {
    data object None : GameOverlay

    /** Fin de manche : le gagnant (ou égalité) et sa réplique, avant la manche suivante. */
    data class RoundEnd(
        val winner: Int?,
        val line: Int,
    ) : GameOverlay

    /** Champion du festival : sa réplique, puis Revanche ou Menu. */
    data class Champion(
        val player: Int,
        val line: Int,
    ) : GameOverlay
}

/** Ce que montre l'écran de partie (hors arène, dessinée à chaque image). */
data class GameUiState(
    val players: List<HudPlayer> = emptyList(),
    val humans: Int = 1,
    val goal: Int = 3,
    /** Secondes restantes avant la Finale (0 : Finale). */
    val seconds: Int = 0,
    val finale: Boolean = false,
    val paused: Boolean = false,
    /** La pause est possible (compte à rebours ou manche en cours). */
    val canPause: Boolean = false,
    val overlay: GameOverlay = GameOverlay.None,
    val music: Boolean = true,
    val arena: Int = 0,
)

/** Ce que fait le retour du système (bouton ou geste), comme natif.js du jeu web. */
enum class BackAction { PAUSE, RESUME, MENU, NONE }
