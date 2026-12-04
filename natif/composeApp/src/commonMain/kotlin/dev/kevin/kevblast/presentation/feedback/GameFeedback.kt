package dev.kevin.kevblast.presentation.feedback

import dev.kevin.kevblast.domain.engine.GameEvent
import dev.kevin.kevblast.domain.model.Profile
import dev.kevin.kit.ui.Haptics
import dev.kevin.kit.ui.SoundPlayer

/** Noms des sons de la banque (rendue depuis le synthé du jeu web, voir natif/outils/sons.mjs). */
object Sounds {
    const val LEVELS = 3
    const val POP_VARIANTS = 3
    const val MUSIC = "musique"
    const val PICK = "bonus"
    const val DIE = "ko"
    const val SHIELD = "bouclier"
    const val BEEP = "bip"
    const val BEEP_GO = "bip_depart"
    const val SLAM = "chute"
    const val KICK = "coup_de_pied"
    const val CURSE = "malediction"
    const val WIN = "victoire"

    fun place(level: Int) = "pose_${level.coerceIn(0, LEVELS - 1)}"

    fun boom(level: Int) = "boum_${level.coerceIn(0, LEVELS - 1)}"

    fun pop(variant: Int) = "gerbe_${variant.mod(POP_VARIANTS)}"

    fun charge(level: Int) = "charge_${level.coerceIn(1, 2)}"

    val ALL: List<String> =
        (0 until LEVELS).flatMap { listOf(place(it), boom(it)) } +
            (0 until POP_VARIANTS).map(::pop) +
            listOf(charge(1), charge(2)) +
            listOf(MUSIC, PICK, DIE, SHIELD, BEEP, BEEP_GO, SLAM, KICK, CURSE, WIN)
}

/** Sons et vibrations du jeu, selon les réglages du joueur (la démo du menu reste muette, comme sur le web). */
class GameFeedback(
    private val sounds: SoundPlayer,
    private val haptics: Haptics,
    private val profile: () -> Profile,
) {
    private var pops = 0
    private var musicOn = false

    private val hapticsOn: Boolean get() = profile().haptics

    /** Joue ce que le moteur annonce. */
    fun event(e: GameEvent) {
        when (e) {
            is GameEvent.Place -> play(Sounds.place(e.lvl)) { tick() }
            is GameEvent.Boom -> play(Sounds.boom(e.lvl)) { thud(BOOM_STRENGTH + e.lvl * BOOM_STEP) }
            GameEvent.Pick -> play(Sounds.PICK) { click() }
            is GameEvent.Die -> play(Sounds.DIE) { if (e.human) failure() else thud(BOOM_STRENGTH) }
            GameEvent.Shield -> play(Sounds.SHIELD) { click() }
            is GameEvent.Beep -> play(if (e.go) Sounds.BEEP_GO else Sounds.BEEP) { if (e.go) click() }
            GameEvent.Slam -> play(Sounds.SLAM) { thud(SLAM_STRENGTH) }
            GameEvent.Kick -> play(Sounds.KICK) { tick() }
            GameEvent.CurseHit -> play(Sounds.CURSE) { click() }
            GameEvent.Pop -> play(Sounds.pop(pops++)) {}
            is GameEvent.ChargeUp -> play(Sounds.charge(e.lvl)) { tick() }
            GameEvent.Win -> play(Sounds.WIN) { success() }
            is GameEvent.RoundOver, is GameEvent.Champion -> Unit
        }
    }

    private inline fun play(
        name: String,
        vibrate: Haptics.() -> Unit,
    ) {
        sounds.play(name, VOLUME)
        if (hapticsOn) haptics.vibrate()
    }

    /** Bouton d'interface : effleurement haptique (le jeu web n'a pas de son de bouton). */
    fun ui() {
        if (hapticsOn) haptics.tick()
    }

    /** Musique : seulement en partie (hors pause) et si le joueur l'a laissée allumée. */
    fun music(inMatch: Boolean) {
        val on = inMatch && profile().music
        if (on == musicOn) return
        musicOn = on
        if (on) sounds.loop(Sounds.MUSIC, VOLUME) else sounds.stopLoop()
    }

    fun suspend(background: Boolean) = sounds.suspendAll(background)

    private companion object {
        const val VOLUME = 1f
        const val BOOM_STRENGTH = 0.55f
        const val BOOM_STEP = 0.2f
        const val SLAM_STRENGTH = 0.4f
    }
}
