package dev.kevin.kevblast.domain.model

/**
 * Les héros « Pétards Vivants » : des pièces d'artifice en carton peint, bras et jambes en caoutchouc.
 * Couleurs en ARGB (le domaine ne dépend pas de Compose) : `col` principale, `dk` sombre, `lt` claire.
 * Les textes (nom, présentation, pouvoir, répliques) sont dans les ressources de l'interface.
 */
enum class Hero(
    val id: String,
    val col: Long,
    val dk: Long,
    val lt: Long,
) {
    KEV("kev", 0xFFFF5A3C, 0xFFB8301A, 0xFFFFA58F),
    NOVA("nova", 0xFF14B8A6, 0xFF0A7469, 0xFF8FF0E3),
    PIP("pip", 0xFFFFC02E, 0xFFC4840A, 0xFFFFE596),
    MOX("mox", 0xFF8B6CFF, 0xFF5638C9, 0xFFCDBFFF),
    ;

    companion object {
        /** Nombre de répliques par héros (victoire de manche, K.O.). */
        const val LINES = 3

        fun of(index: Int): Hero = entries[index]
    }
}

/**
 * Réplique d'un héros, choisie par un compteur (jamais par le hasard de la partie,
 * pour qu'une graine rejoue toujours la même partie).
 */
fun lineIndex(n: Int): Int = ((n % Hero.LINES) + Hero.LINES) % Hero.LINES
