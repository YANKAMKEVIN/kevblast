package dev.kevin.kevblast.ui.art

import dev.kevin.kevblast.domain.engine.PowType
import dev.kevin.kevblast.domain.model.Arena
import dev.kevin.kevblast.domain.model.Hero
import dev.kevin.kevblast.resources.Res
import dev.kevin.kevblast.resources.bonus_bomb
import dev.kevin.kevblast.resources.bonus_curse
import dev.kevin.kevblast.resources.bonus_fire
import dev.kevin.kevblast.resources.bonus_kick
import dev.kevin.kevblast.resources.bonus_max
import dev.kevin.kevblast.resources.bonus_shield
import dev.kevin.kevblast.resources.bonus_speed
import dev.kevin.kevblast.resources.borne_jardin
import dev.kevin.kevblast.resources.borne_lac
import dev.kevin.kevblast.resources.borne_lanternes
import dev.kevin.kevblast.resources.borne_marche
import dev.kevin.kevblast.resources.borne_quai
import dev.kevin.kevblast.resources.caisse_jardin
import dev.kevin.kevblast.resources.caisse_lac
import dev.kevin.kevblast.resources.caisse_lanternes
import dev.kevin.kevblast.resources.caisse_marche
import dev.kevin.kevblast.resources.caisse_quai
import dev.kevin.kevblast.resources.fond_jardin
import dev.kevin.kevblast.resources.fond_lac
import dev.kevin.kevblast.resources.fond_lanternes
import dev.kevin.kevblast.resources.fond_marche
import dev.kevin.kevblast.resources.fond_quai
import dev.kevin.kevblast.resources.heros_kev
import dev.kevin.kevblast.resources.heros_kev_dos
import dev.kevin.kevblast.resources.heros_kev_face
import dev.kevin.kevblast.resources.heros_kev_profil
import dev.kevin.kevblast.resources.heros_mox
import dev.kevin.kevblast.resources.heros_mox_dos
import dev.kevin.kevblast.resources.heros_mox_face
import dev.kevin.kevblast.resources.heros_mox_profil
import dev.kevin.kevblast.resources.heros_nova
import dev.kevin.kevblast.resources.heros_nova_dos
import dev.kevin.kevblast.resources.heros_nova_face
import dev.kevin.kevblast.resources.heros_nova_profil
import dev.kevin.kevblast.resources.heros_pip
import dev.kevin.kevblast.resources.heros_pip_dos
import dev.kevin.kevblast.resources.heros_pip_face
import dev.kevin.kevblast.resources.heros_pip_profil
import dev.kevin.kevblast.resources.pilier_jardin
import dev.kevin.kevblast.resources.pilier_lac
import dev.kevin.kevblast.resources.pilier_lanternes
import dev.kevin.kevblast.resources.pilier_marche
import dev.kevin.kevblast.resources.pilier_quai
import dev.kevin.kevblast.resources.sol_jardin
import dev.kevin.kevblast.resources.sol_lac
import dev.kevin.kevblast.resources.sol_lanternes
import dev.kevin.kevblast.resources.sol_marche
import dev.kevin.kevblast.resources.sol_quai
import dev.kevin.kevblast.resources.victoire_kev
import dev.kevin.kevblast.resources.victoire_mox
import dev.kevin.kevblast.resources.victoire_nova
import dev.kevin.kevblast.resources.victoire_pip
import org.jetbrains.compose.resources.DrawableResource

/** Les trois vues d'un héros dans l'arène (le profil gauche est le profil droit en miroir). */
enum class HeroView { FACE, DOS, PROFIL }

/** Visuels peints du jeu web (dossier art/), réduits pour le téléphone. */
object Art {
    fun portrait(h: Hero): DrawableResource =
        when (h) {
            Hero.KEV -> Res.drawable.heros_kev
            Hero.NOVA -> Res.drawable.heros_nova
            Hero.PIP -> Res.drawable.heros_pip
            Hero.MOX -> Res.drawable.heros_mox
        }

    fun victory(h: Hero): DrawableResource =
        when (h) {
            Hero.KEV -> Res.drawable.victoire_kev
            Hero.NOVA -> Res.drawable.victoire_nova
            Hero.PIP -> Res.drawable.victoire_pip
            Hero.MOX -> Res.drawable.victoire_mox
        }

    fun sprite(
        h: Hero,
        v: HeroView,
    ): DrawableResource =
        when (h) {
            Hero.KEV -> pick(v, Res.drawable.heros_kev_face, Res.drawable.heros_kev_dos, Res.drawable.heros_kev_profil)
            Hero.NOVA -> pick(v, Res.drawable.heros_nova_face, Res.drawable.heros_nova_dos, Res.drawable.heros_nova_profil)
            Hero.PIP -> pick(v, Res.drawable.heros_pip_face, Res.drawable.heros_pip_dos, Res.drawable.heros_pip_profil)
            Hero.MOX -> pick(v, Res.drawable.heros_mox_face, Res.drawable.heros_mox_dos, Res.drawable.heros_mox_profil)
        }

    private fun pick(
        v: HeroView,
        face: DrawableResource,
        dos: DrawableResource,
        profil: DrawableResource,
    ) = when (v) {
        HeroView.FACE -> face
        HeroView.DOS -> dos
        HeroView.PROFIL -> profil
    }

    fun bonus(t: PowType): DrawableResource =
        when (t) {
            PowType.BOMB -> Res.drawable.bonus_bomb
            PowType.FIRE -> Res.drawable.bonus_fire
            PowType.SPEED -> Res.drawable.bonus_speed
            PowType.SHIELD -> Res.drawable.bonus_shield
            PowType.KICK -> Res.drawable.bonus_kick
            PowType.CURSE -> Res.drawable.bonus_curse
            PowType.MAX -> Res.drawable.bonus_max
        }

    fun floor(a: Arena): DrawableResource =
        when (a) {
            Arena.MARCHE -> Res.drawable.sol_marche
            Arena.JARDIN -> Res.drawable.sol_jardin
            Arena.QUAI -> Res.drawable.sol_quai
            Arena.LANTERNES -> Res.drawable.sol_lanternes
            Arena.LAC -> Res.drawable.sol_lac
        }

    fun pillar(a: Arena): DrawableResource =
        when (a) {
            Arena.MARCHE -> Res.drawable.pilier_marche
            Arena.JARDIN -> Res.drawable.pilier_jardin
            Arena.QUAI -> Res.drawable.pilier_quai
            Arena.LANTERNES -> Res.drawable.pilier_lanternes
            Arena.LAC -> Res.drawable.pilier_lac
        }

    fun crate(a: Arena): DrawableResource =
        when (a) {
            Arena.MARCHE -> Res.drawable.caisse_marche
            Arena.JARDIN -> Res.drawable.caisse_jardin
            Arena.QUAI -> Res.drawable.caisse_quai
            Arena.LANTERNES -> Res.drawable.caisse_lanternes
            Arena.LAC -> Res.drawable.caisse_lac
        }

    fun post(a: Arena): DrawableResource =
        when (a) {
            Arena.MARCHE -> Res.drawable.borne_marche
            Arena.JARDIN -> Res.drawable.borne_jardin
            Arena.QUAI -> Res.drawable.borne_quai
            Arena.LANTERNES -> Res.drawable.borne_lanternes
            Arena.LAC -> Res.drawable.borne_lac
        }

    fun backdrop(a: Arena): DrawableResource =
        when (a) {
            Arena.MARCHE -> Res.drawable.fond_marche
            Arena.JARDIN -> Res.drawable.fond_jardin
            Arena.QUAI -> Res.drawable.fond_quai
            Arena.LANTERNES -> Res.drawable.fond_lanternes
            Arena.LAC -> Res.drawable.fond_lac
        }
}
