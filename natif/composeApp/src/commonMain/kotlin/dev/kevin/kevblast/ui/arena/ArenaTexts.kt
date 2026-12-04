package dev.kevin.kevblast.ui.arena

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import dev.kevin.kevblast.domain.engine.BannerLabel
import dev.kevin.kevblast.domain.engine.CurseType
import dev.kevin.kevblast.domain.engine.FloatLabel
import dev.kevin.kevblast.domain.engine.PowType
import dev.kevin.kevblast.domain.model.Arena
import dev.kevin.kevblast.domain.model.Hero
import dev.kevin.kevblast.resources.Res
import dev.kevin.kevblast.resources.banner_boom
import dev.kevin.kevblast.resources.banner_eliminated
import dev.kevin.kevblast.resources.charge_full
import dev.kevin.kevblast.resources.charge_half
import dev.kevin.kevblast.resources.text_freed
import dev.kevin.kevblast.resources.text_ko
import dev.kevin.kevblast.resources.text_passed
import dev.kevin.kevblast.ui.text.Labels
import org.jetbrains.compose.resources.stringResource

/** Textes de l'arène, résolus une fois (le dessin, hors composition, ne lit pas les ressources). */
@Immutable
@Suppress("LongParameterList") // Un champ par texte affiché dans l'arène.
class ArenaTexts(
    private val ko: List<String>,
    private val curses: List<String>,
    private val pows: List<String>,
    private val arenas: List<String>,
    private val freed: String,
    private val passed: String,
    private val koShout: String,
    val boom: String,
    private val eliminated: String,
    val chargeHalf: String,
    val chargeFull: String,
) {
    fun label(l: FloatLabel): String =
        when (l) {
            is FloatLabel.KoLine -> ko[l.hero.ordinal * Hero.LINES + l.line.mod(Hero.LINES)]
            FloatLabel.Ko -> koShout
            is FloatLabel.Cursed -> curses[l.type.ordinal]
            FloatLabel.Freed -> freed
            FloatLabel.Passed -> passed
            is FloatLabel.Power -> pows[l.type.ordinal]
        }

    fun banner(b: BannerLabel): String =
        when (b) {
            is BannerLabel.ArenaName -> arenas[b.arena.mod(arenas.size)]
            BannerLabel.Boom -> boom
            BannerLabel.Eliminated -> eliminated
        }
}

@Composable
fun rememberArenaTexts(): ArenaTexts {
    val ko = ArrayList<String>()
    for (h in Hero.entries) for (i in 0 until Hero.LINES) ko.add(stringResource(Labels.ko(h, i)))
    val curses = CurseType.entries.map { stringResource(Labels.curse(it)) }
    val pows = PowType.entries.map { stringResource(Labels.pow(it)) }
    val arenas = Arena.entries.map { stringResource(Labels.arena(it)) }
    val freed = stringResource(Res.string.text_freed)
    val passed = stringResource(Res.string.text_passed)
    val koShout = stringResource(Res.string.text_ko)
    val boom = stringResource(Res.string.banner_boom)
    val eliminated = stringResource(Res.string.banner_eliminated)
    val half = stringResource(Res.string.charge_half)
    val full = stringResource(Res.string.charge_full)
    return remember(ko, curses, pows, arenas, freed, passed, koShout, boom, eliminated, half, full) {
        ArenaTexts(ko, curses, pows, arenas, freed, passed, koShout, boom, eliminated, half, full)
    }
}
