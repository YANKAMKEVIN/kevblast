package dev.kevin.kevblast.ui.game

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.kevin.kevblast.domain.engine.PowType
import dev.kevin.kevblast.presentation.game.HudPlayer
import dev.kevin.kevblast.presentation.game.clockText
import dev.kevin.kevblast.resources.Res
import dev.kevin.kevblast.resources.cd_bombs
import dev.kevin.kevblast.resources.cd_out
import dev.kevin.kevblast.resources.cd_range
import dev.kevin.kevblast.resources.cd_shield
import dev.kevin.kevblast.resources.cd_speed
import dev.kevin.kevblast.resources.cd_stars
import dev.kevin.kevblast.resources.clock_finale
import dev.kevin.kevblast.resources.hud_bot
import dev.kevin.kevblast.resources.hud_cursed
import dev.kevin.kevblast.resources.hud_kick
import dev.kevin.kevblast.resources.hud_player
import dev.kevin.kevblast.ui.art.Art
import dev.kevin.kevblast.ui.components.HeroPortrait
import dev.kevin.kevblast.ui.components.StarRow
import dev.kevin.kevblast.ui.text.Labels
import dev.kevin.kevblast.ui.theme.Dimens
import dev.kevin.kevblast.ui.theme.KevColors
import dev.kevin.kevblast.ui.theme.KevTheme
import dev.kevin.kevblast.ui.theme.Spacing
import dev.kevin.kevblast.ui.theme.argb
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Carte d'un joueur (`.card`) : portrait, nom, « J1 » ou « Bot », pétards, portée, vitesse, bonus,
 * étoiles. Éliminé : la carte pâlit et le dit aux lecteurs d'écran.
 */
@Composable
fun PlayerCard(
    p: HudPlayer,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val name = stringResource(Labels.name(p.hero))
    val who = if (p.human >= 0) stringResource(Res.string.hud_player, p.human + 1) else stringResource(Res.string.hud_bot)
    val stars = pluralStringResource(Res.plurals.cd_stars, p.wins, p.wins)
    val parts =
        buildList {
            add("$name, $who")
            if (!p.alive) add(stringResource(Res.string.cd_out))
            add(stringResource(Res.string.cd_bombs, p.bombs))
            add(stringResource(Res.string.cd_range, p.range))
            add(stringResource(Res.string.cd_speed, p.speed))
            if (p.shield) add(stringResource(Res.string.cd_shield))
            if (p.kick) add(stringResource(Res.string.hud_kick))
            if (p.cursed) add(stringResource(Res.string.hud_cursed))
            add(stars)
        }
    val description = parts.joinToString(", ")
    Row(
        modifier
            .alpha(if (p.alive) 1f else DEAD_ALPHA)
            .background(KevColors.Card, RoundedCornerShape(Dimens.cardRadius))
            .padding(horizontal = Spacing.s, vertical = Spacing.xs)
            .clearAndSetSemantics { contentDescription = description }
            .testTag("carte-${p.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        HeroPortrait(p.hero, if (compact) PORTRAIT_SMALL else Dimens.portraitHud)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(name, style = KevTheme.type.hudName.copy(color = argb(p.hero.col)), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(who, style = KevTheme.type.caption)
            }
            if (!compact) Stats(p)
        }
        StarRow(p.wins, 0, stars, size = STAR)
    }
}

/** Pétards, portée, vitesse, bouclier, pied, malédiction : petites icônes peintes et chiffres. */
@Composable
private fun Stats(p: HudPlayer) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(STAT_GAP)) {
        Stat(PowType.BOMB, p.bombs.toString())
        Stat(PowType.FIRE, p.range.toString())
        Stat(PowType.SPEED, p.speed.toString())
        if (p.shield) Stat(PowType.SHIELD, null)
        if (p.kick) Stat(PowType.KICK, null)
        if (p.cursed) Stat(PowType.CURSE, null)
    }
}

@Composable
private fun Stat(
    type: PowType,
    value: String?,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(Art.bonus(type)), null, Modifier.size(STAT_ICON))
        if (value != null) Text(value, style = KevTheme.type.caption.copy(color = KevColors.Ink))
    }
}

/** Horloge de la manche, au-dessus de l'arène ; « FINALE ! » en corail qui palpite. */
@Composable
fun Clock(
    seconds: Int,
    finale: Boolean,
    modifier: Modifier = Modifier,
) {
    val text = if (finale) stringResource(Res.string.clock_finale) else clockText(seconds)
    val pulse =
        if (finale) {
            val t = rememberInfiniteTransition(label = "finale")
            val s by t.animateFloat(1f, PULSE, infiniteRepeatable(tween(PULSE_MS), RepeatMode.Reverse), label = "pouls")
            s
        } else {
            1f
        }
    Text(
        text,
        style = KevTheme.type.heading,
        modifier =
            modifier
                .graphicsLayer {
                    scaleX = pulse
                    scaleY = pulse
                }.background(if (finale) KevColors.Coral else KevColors.Bg.copy(alpha = CLOCK_ALPHA), CircleShape)
                .border(Dimens.thin, KevColors.White.copy(alpha = CLOCK_RING), CircleShape)
                .padding(horizontal = Spacing.m, vertical = Spacing.xs)
                .testTag("horloge"),
    )
}

private const val DEAD_ALPHA = 0.38f
private const val CLOCK_ALPHA = 0.85f
private const val CLOCK_RING = 0.12f
private const val PULSE = 1.08f
private const val PULSE_MS = 600
private val PORTRAIT_SMALL = 26.dp
private val STAR = 14.dp
private val STAT_ICON = 16.dp
private val STAT_GAP = 6.dp
