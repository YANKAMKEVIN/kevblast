package dev.kevin.kevblast.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.kevin.kevblast.presentation.game.GameOverlay
import dev.kevin.kevblast.presentation.game.HudPlayer
import dev.kevin.kevblast.resources.Res
import dev.kevin.kevblast.resources.cd_stars
import dev.kevin.kevblast.resources.champion_again
import dev.kevin.kevblast.resources.champion_bot
import dev.kevin.kevblast.resources.champion_human
import dev.kevin.kevblast.resources.champion_label
import dev.kevin.kevblast.resources.champion_menu
import dev.kevin.kevblast.resources.pause_quit
import dev.kevin.kevblast.resources.pause_resume
import dev.kevin.kevblast.resources.pause_title
import dev.kevin.kevblast.resources.quote
import dev.kevin.kevblast.resources.round_draw
import dev.kevin.kevblast.resources.round_next
import dev.kevin.kevblast.resources.round_won
import dev.kevin.kevblast.ui.art.Art
import dev.kevin.kevblast.ui.components.GoButton
import dev.kevin.kevblast.ui.components.GoStyle
import dev.kevin.kevblast.ui.components.Panel
import dev.kevin.kevblast.ui.components.PanelTitle
import dev.kevin.kevblast.ui.components.StageScrim
import dev.kevin.kevblast.ui.components.StarRow
import dev.kevin.kevblast.ui.text.Labels
import dev.kevin.kevblast.ui.theme.KevColors
import dev.kevin.kevblast.ui.theme.KevTheme
import dev.kevin.kevblast.ui.theme.Spacing
import dev.kevin.kevblast.ui.theme.argb
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Voile sombre plein écran avec un panneau qui arrive en ressort ; il bloque les touches dessous. */
@Composable
fun OverlayScrim(
    tag: String,
    content: @Composable () -> Unit,
) {
    val pop = remember { Animatable(POP_FROM) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
    Box(
        Modifier
            .fillMaxSize()
            .background(StageScrim)
            .clickable(remember { MutableInteractionSource() }, indication = null) {}
            .safeDrawingPadding()
            .padding(Spacing.l)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.verticalScroll(rememberScrollState()).graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
                alpha = ((pop.value - POP_FROM) / (1 - POP_FROM)).coerceIn(0f, 1f)
            },
        ) { content() }
    }
}

/** Score : chaque héros et ses étoiles (pleines gagnées, en creux restantes). */
@Composable
fun Score(
    players: List<HudPlayer>,
    goal: Int,
) {
    Column(
        Modifier.padding(vertical = Spacing.s),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        players.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
                row.forEach { p ->
                    val stars = pluralStringResource(Res.plurals.cd_stars, p.wins, p.wins)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Text(stringResource(Labels.name(p.hero)), style = KevTheme.type.heading.copy(color = argb(p.hero.col)))
                        StarRow(p.wins, goal, stars, size = SCORE_STAR)
                    }
                }
            }
        }
    }
}

/** Fin de manche : le gagnant et sa réplique, le score, puis la manche suivante. */
@Composable
fun RoundEndPanel(
    o: GameOverlay.RoundEnd,
    players: List<HudPlayer>,
    goal: Int,
) {
    val w = o.winner?.let { id -> players.firstOrNull { it.id == id } }
    OverlayScrim("fin-manche") {
        Panel {
            if (w != null) {
                PanelTitle(stringResource(Res.string.round_won, stringResource(Labels.name(w.hero))), color = argb(w.hero.col))
                Quote(stringResource(Labels.win(w.hero, o.line)))
            } else {
                PanelTitle(stringResource(Res.string.round_draw))
            }
            Score(players, goal)
            Text(stringResource(Res.string.round_next), style = KevTheme.type.small)
        }
    }
}

/** Champion du festival : pose de victoire, réplique, score, Revanche ou Menu. */
@Composable
fun ChampionPanel(
    o: GameOverlay.Champion,
    players: List<HudPlayer>,
    goal: Int,
    onAgain: () -> Unit,
    onMenu: () -> Unit,
) {
    val c = players.firstOrNull { it.id == o.player } ?: return
    val name = stringResource(Labels.name(c.hero))
    OverlayScrim("champion") {
        Panel {
            Text(stringResource(Res.string.champion_label), style = KevTheme.type.small)
            Image(painterResource(Art.victory(c.hero)), name, Modifier.size(VICTORY))
            Text(
                name,
                style =
                    KevTheme.type.logo.copy(
                        fontSize = CHAMPION_SIZE,
                        lineHeight = CHAMPION_SIZE,
                        color = argb(c.hero.col),
                        shadow = Shadow(argb(c.hero.dk), Offset(0f, CHAMPION_DROP)),
                    ),
            )
            Quote(stringResource(Labels.win(c.hero, o.line)))
            Text(
                if (c.human >= 0) stringResource(Res.string.champion_human, c.human + 1) else stringResource(Res.string.champion_bot),
                style = KevTheme.type.small,
                textAlign = TextAlign.Center,
            )
            Score(players, goal)
            GoButton(stringResource(Res.string.champion_again), onAgain, Modifier.padding(top = Spacing.s).testTag("revanche"))
            GoButton(
                stringResource(Res.string.champion_menu),
                onMenu,
                Modifier.padding(top = Spacing.xs).testTag("menu-principal"),
                style = GoStyle.TEAL,
            )
        }
    }
}

/** Pause : score, Reprendre, Quitter la partie. */
@Composable
fun PausePanel(
    players: List<HudPlayer>,
    goal: Int,
    onResume: () -> Unit,
    onQuit: () -> Unit,
) {
    OverlayScrim("panneau-pause") {
        Panel {
            PanelTitle(stringResource(Res.string.pause_title))
            Score(players, goal)
            GoButton(stringResource(Res.string.pause_resume), onResume, Modifier.padding(top = Spacing.s).testTag("reprendre"))
            GoButton(
                stringResource(Res.string.pause_quit),
                onQuit,
                Modifier.padding(top = Spacing.xs).testTag("quitter"),
                style = GoStyle.TEAL,
            )
        }
    }
}

@Composable
private fun Quote(line: String) {
    Text(
        stringResource(Res.string.quote, line),
        style = KevTheme.type.shout.copy(color = KevColors.Ink),
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(vertical = Spacing.xs),
    )
}

private const val POP_FROM = 0.85f
private const val CHAMPION_DROP = 5f
private val SCORE_STAR = 18.dp
private val VICTORY = 160.dp
private val CHAMPION_SIZE = 52.sp
