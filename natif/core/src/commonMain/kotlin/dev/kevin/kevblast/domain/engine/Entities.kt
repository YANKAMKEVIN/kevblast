package dev.kevin.kevblast.domain.engine

import dev.kevin.kevblast.domain.model.Hero

/** Phase de la partie. */
enum class Mode { MENU, DEMO, COUNTDOWN, PLAY, ROUND_END, OVER }

/** Contenu d'une case : sol, bloc indestructible, caisse. */
object Cell {
    const val FLOOR = 0
    const val HARD = 1
    const val SOFT = 2
}

/** Direction de déplacement. */
enum class Dir(
    val dx: Int,
    val dy: Int,
) {
    UP(0, -1),
    DOWN(0, 1),
    LEFT(-1, 0),
    RIGHT(1, 0),
}

/** Orientation d'une flamme : centre, horizontale, verticale. */
enum class Orient { CENTER, HORIZONTAL, VERTICAL }

/** Les bonus (dans l'ordre de leur seuil de tirage). */
enum class PowType { BOMB, FIRE, SPEED, SHIELD, KICK, CURSE, MAX }

/** Les malédictions (dans l'ordre de tirage du jeu web). */
enum class CurseType { REVERSE, SLOW, DROPPER, TINY }

/** Nature d'une particule. */
enum class PartKind { CHIP, CONFETTI, SPARK, ROCKET, BURST }

/** Vecteur entier (direction du regard d'un héros). */
data class Facing(
    val x: Int,
    val y: Int,
)

/** Case de la grille. */
data class Pos(
    val x: Int,
    val y: Int,
)

/** Cerveau d'un bot : chemin en cours, minuterie de réflexion, Surcharge, fuite. */
class Brain {
    var path: MutableList<Pos> = mutableListOf()
    var t = 0.0
    var stuck = 0.0
    var chargeT = 0.0
    var flee = false
    var esc: List<Pos>? = null
}

/** Malédiction active et son temps restant. */
class Curse(
    val type: CurseType,
    var t: Double,
)

/** Un joueur (humain si `human` >= 0, sinon bot). Positions en cases (centre d'une case : n + 0.5). */
class Player(
    val id: Int,
    val hero: Hero,
    val human: Int,
) {
    var x = 0.0
    var y = 0.0
    var alive = true
    var speed = 3.4
    var bombs = 1
    var range = 2
    var shield = false
    var inv = 0.0
    var charge = -1.0
    var chargeLvl = 0
    var dir = Facing(0, 1)
    var walk = 0.0
    var active = 0
    var wins = 0
    var deadT = 0.0
    var ai = Brain()
    var kick = false
    var curse: Curse? = null
    var curseCd = 0.0
    var moving = false

    /** Direction demandée par les commandes (joystick, clavier, manette) ; null : immobile. */
    var input: Dir? = null

    val isHuman: Boolean get() = human >= 0
    val cellX: Int get() = kotlin.math.floor(x).toInt()
    val cellY: Int get() = kotlin.math.floor(y).toInt()
}

/** Pétard posé. `vx`/`vy` : glissade après un coup de pied ; `off` : avancée dans la case (0 à 1). */
class Bomb(
    var x: Int,
    var y: Int,
    var t: Double,
    val owner: Player,
    val lvl: Int,
    val range: Int,
    val pierce: Int,
) {
    var age = 0.0
    var vx = 0
    var vy = 0
    var off = 0.0
}

class Flame(
    val x: Int,
    val y: Int,
    var o: Orient,
    var t: Double,
    var lvl: Int,
)

class Pow(
    val x: Int,
    val y: Int,
    val type: PowType,
    var t: Double,
)

/** Caisse qui saute (animation, puis tirage d'un bonus). */
class Break(
    val x: Int,
    val y: Int,
    var t: Double,
)

/** Bloc de la Finale qui tombe. */
class Fall(
    val x: Int,
    val y: Int,
    var t: Double,
) {
    var done = false
}

/** Particule (éclats, confettis, étincelles, fusées et gerbes du feu d'artifice final). Couleur ARGB. */
class Particle(
    var x: Double,
    var y: Double,
    var vx: Double,
    var vy: Double,
    var life: Double,
    val max: Double,
    val col: Long,
    val kind: PartKind,
    var r: Double,
)

/** Texte flottant au-dessus de l'arène ; le libellé est choisi par l'interface. */
sealed interface FloatLabel {
    data class KoLine(
        val hero: Hero,
        val line: Int,
    ) : FloatLabel

    data object Ko : FloatLabel

    data class Cursed(
        val type: CurseType,
    ) : FloatLabel

    data object Freed : FloatLabel

    data object Passed : FloatLabel

    data class Power(
        val type: PowType,
    ) : FloatLabel
}

class FloatText(
    val x: Double,
    val y: Double,
    val label: FloatLabel,
    val col: Long,
    var t: Double,
)

/** Grand texte au centre de l'arène. */
sealed interface BannerLabel {
    data class ArenaName(
        val arena: Int,
    ) : BannerLabel

    data object Boom : BannerLabel

    data object Eliminated : BannerLabel
}

class Banner(
    val label: BannerLabel,
    var t: Double,
)

/** Ce que le moteur annonce à l'interface (sons, vibrations, écrans) ; jamais lu par les règles. */
sealed interface GameEvent {
    data class Place(
        val lvl: Int,
    ) : GameEvent

    data class Boom(
        val lvl: Int,
    ) : GameEvent

    data object Pick : GameEvent

    data class Die(
        val human: Boolean,
    ) : GameEvent

    data object Shield : GameEvent

    data class Beep(
        val go: Boolean,
    ) : GameEvent

    data object Slam : GameEvent

    data object Kick : GameEvent

    data object CurseHit : GameEvent

    data object Pop : GameEvent

    data class ChargeUp(
        val lvl: Int,
    ) : GameEvent

    data object Win : GameEvent

    data class RoundOver(
        val winner: Int?,
    ) : GameEvent

    data class Champion(
        val player: Int,
    ) : GameEvent
}
