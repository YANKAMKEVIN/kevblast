package dev.kevin.kevblast.ui.text

import dev.kevin.kevblast.domain.engine.CurseType
import dev.kevin.kevblast.domain.engine.PowType
import dev.kevin.kevblast.domain.model.Arena
import dev.kevin.kevblast.domain.model.Hero
import dev.kevin.kevblast.resources.Res
import dev.kevin.kevblast.resources.arena_jardin
import dev.kevin.kevblast.resources.arena_lac
import dev.kevin.kevblast.resources.arena_lanternes
import dev.kevin.kevblast.resources.arena_marche
import dev.kevin.kevblast.resources.arena_quai
import dev.kevin.kevblast.resources.curse_dropper
import dev.kevin.kevblast.resources.curse_reverse
import dev.kevin.kevblast.resources.curse_slow
import dev.kevin.kevblast.resources.curse_tiny
import dev.kevin.kevblast.resources.hero_kev
import dev.kevin.kevblast.resources.hero_mox
import dev.kevin.kevblast.resources.hero_nova
import dev.kevin.kevblast.resources.hero_pip
import dev.kevin.kevblast.resources.kind_kev
import dev.kevin.kevblast.resources.kind_mox
import dev.kevin.kevblast.resources.kind_nova
import dev.kevin.kevblast.resources.kind_pip
import dev.kevin.kevblast.resources.ko_kev_0
import dev.kevin.kevblast.resources.ko_kev_1
import dev.kevin.kevblast.resources.ko_kev_2
import dev.kevin.kevblast.resources.ko_mox_0
import dev.kevin.kevblast.resources.ko_mox_1
import dev.kevin.kevblast.resources.ko_mox_2
import dev.kevin.kevblast.resources.ko_nova_0
import dev.kevin.kevblast.resources.ko_nova_1
import dev.kevin.kevblast.resources.ko_nova_2
import dev.kevin.kevblast.resources.ko_pip_0
import dev.kevin.kevblast.resources.ko_pip_1
import dev.kevin.kevblast.resources.ko_pip_2
import dev.kevin.kevblast.resources.pow_bomb
import dev.kevin.kevblast.resources.pow_fire
import dev.kevin.kevblast.resources.pow_kick
import dev.kevin.kevblast.resources.pow_max
import dev.kevin.kevblast.resources.pow_shield
import dev.kevin.kevblast.resources.pow_speed
import dev.kevin.kevblast.resources.power_kev
import dev.kevin.kevblast.resources.power_mox
import dev.kevin.kevblast.resources.power_nova
import dev.kevin.kevblast.resources.power_pip
import dev.kevin.kevblast.resources.powerdesc_kev
import dev.kevin.kevblast.resources.powerdesc_mox
import dev.kevin.kevblast.resources.powerdesc_nova
import dev.kevin.kevblast.resources.powerdesc_pip
import dev.kevin.kevblast.resources.tag_kev
import dev.kevin.kevblast.resources.tag_mox
import dev.kevin.kevblast.resources.tag_nova
import dev.kevin.kevblast.resources.tag_pip
import dev.kevin.kevblast.resources.win_kev_0
import dev.kevin.kevblast.resources.win_kev_1
import dev.kevin.kevblast.resources.win_kev_2
import dev.kevin.kevblast.resources.win_mox_0
import dev.kevin.kevblast.resources.win_mox_1
import dev.kevin.kevblast.resources.win_mox_2
import dev.kevin.kevblast.resources.win_nova_0
import dev.kevin.kevblast.resources.win_nova_1
import dev.kevin.kevblast.resources.win_nova_2
import dev.kevin.kevblast.resources.win_pip_0
import dev.kevin.kevblast.resources.win_pip_1
import dev.kevin.kevblast.resources.win_pip_2
import org.jetbrains.compose.resources.StringResource

/** Textes du jeu (ressources françaises), rangés par sujet. */
object Labels {
    fun name(h: Hero): StringResource =
        when (h) {
            Hero.KEV -> Res.string.hero_kev
            Hero.NOVA -> Res.string.hero_nova
            Hero.PIP -> Res.string.hero_pip
            Hero.MOX -> Res.string.hero_mox
        }

    fun kind(h: Hero): StringResource =
        when (h) {
            Hero.KEV -> Res.string.kind_kev
            Hero.NOVA -> Res.string.kind_nova
            Hero.PIP -> Res.string.kind_pip
            Hero.MOX -> Res.string.kind_mox
        }

    fun tag(h: Hero): StringResource =
        when (h) {
            Hero.KEV -> Res.string.tag_kev
            Hero.NOVA -> Res.string.tag_nova
            Hero.PIP -> Res.string.tag_pip
            Hero.MOX -> Res.string.tag_mox
        }

    fun power(h: Hero): StringResource =
        when (h) {
            Hero.KEV -> Res.string.power_kev
            Hero.NOVA -> Res.string.power_nova
            Hero.PIP -> Res.string.power_pip
            Hero.MOX -> Res.string.power_mox
        }

    fun powerDesc(h: Hero): StringResource =
        when (h) {
            Hero.KEV -> Res.string.powerdesc_kev
            Hero.NOVA -> Res.string.powerdesc_nova
            Hero.PIP -> Res.string.powerdesc_pip
            Hero.MOX -> Res.string.powerdesc_mox
        }

    /** Réplique de victoire (`i` de 0 à 2, voir lineIndex). */
    fun win(
        h: Hero,
        i: Int,
    ): StringResource =
        when (h) {
            Hero.KEV -> listOf(Res.string.win_kev_0, Res.string.win_kev_1, Res.string.win_kev_2)
            Hero.NOVA -> listOf(Res.string.win_nova_0, Res.string.win_nova_1, Res.string.win_nova_2)
            Hero.PIP -> listOf(Res.string.win_pip_0, Res.string.win_pip_1, Res.string.win_pip_2)
            Hero.MOX -> listOf(Res.string.win_mox_0, Res.string.win_mox_1, Res.string.win_mox_2)
        }[i.mod(Hero.LINES)]

    /** Réplique de K.O. (`i` de 0 à 2). */
    fun ko(
        h: Hero,
        i: Int,
    ): StringResource =
        when (h) {
            Hero.KEV -> listOf(Res.string.ko_kev_0, Res.string.ko_kev_1, Res.string.ko_kev_2)
            Hero.NOVA -> listOf(Res.string.ko_nova_0, Res.string.ko_nova_1, Res.string.ko_nova_2)
            Hero.PIP -> listOf(Res.string.ko_pip_0, Res.string.ko_pip_1, Res.string.ko_pip_2)
            Hero.MOX -> listOf(Res.string.ko_mox_0, Res.string.ko_mox_1, Res.string.ko_mox_2)
        }[i.mod(Hero.LINES)]

    fun arena(a: Arena): StringResource =
        when (a) {
            Arena.MARCHE -> Res.string.arena_marche
            Arena.JARDIN -> Res.string.arena_jardin
            Arena.QUAI -> Res.string.arena_quai
            Arena.LANTERNES -> Res.string.arena_lanternes
            Arena.LAC -> Res.string.arena_lac
        }

    fun curse(c: CurseType): StringResource =
        when (c) {
            CurseType.REVERSE -> Res.string.curse_reverse
            CurseType.SLOW -> Res.string.curse_slow
            CurseType.DROPPER -> Res.string.curse_dropper
            CurseType.TINY -> Res.string.curse_tiny
        }

    /** Texte flottant d'un bonus ramassé (la malédiction a son propre texte). */
    fun pow(t: PowType): StringResource =
        when (t) {
            PowType.BOMB -> Res.string.pow_bomb
            PowType.FIRE -> Res.string.pow_fire
            PowType.SPEED -> Res.string.pow_speed
            PowType.SHIELD -> Res.string.pow_shield
            PowType.KICK -> Res.string.pow_kick
            PowType.MAX, PowType.CURSE -> Res.string.pow_max
        }
}
