package dev.kevin.kevblast.ui.title

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevblast.domain.model.Hero
import dev.kevin.kevblast.domain.model.Stats
import dev.kevin.kevblast.presentation.navigation.AppNavigator
import dev.kevin.kevblast.presentation.navigation.Route
import dev.kevin.kevblast.presentation.title.TitleViewModel
import dev.kevin.kevblast.resources.Res
import dev.kevin.kevblast.resources.matches_played
import dev.kevin.kevblast.resources.tagline
import dev.kevin.kevblast.resources.title_hero_titles
import dev.kevin.kevblast.resources.title_play
import dev.kevin.kevblast.resources.title_rules
import dev.kevin.kevblast.resources.title_settings
import dev.kevin.kevblast.resources.title_titles
import dev.kevin.kevblast.resources.version
import dev.kevin.kevblast.ui.arena.ARENA_RATIO
import dev.kevin.kevblast.ui.arena.ArenaView
import dev.kevin.kevblast.ui.arena.FrameLoop
import dev.kevin.kevblast.ui.components.GoButton
import dev.kevin.kevblast.ui.components.GoStyle
import dev.kevin.kevblast.ui.components.Logo
import dev.kevin.kevblast.ui.components.MenuBackground
import dev.kevin.kevblast.ui.components.RING_OUT
import dev.kevin.kevblast.ui.components.Stage
import dev.kevin.kevblast.ui.text.Labels
import dev.kevin.kevblast.ui.theme.Dimens
import dev.kevin.kevblast.ui.theme.KevColors
import dev.kevin.kevblast.ui.theme.KevTheme
import dev.kevin.kevblast.ui.theme.Spacing
import dev.kevin.kevblast.ui.theme.argb
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * Écran titre : le logo, la démo des bots qui joue dans son cadre de foire, les boutons, le palmarès.
 * Tout tient dans l'écran (l'arène se réduit pour laisser la place aux boutons).
 */
@Composable
fun TitleScreen(
    vm: TitleViewModel = koinViewModel(),
    navigator: AppNavigator = koinInject(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    FrameLoop(enabled = !vm.selfDriven, onFrame = vm::onFrame)
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(ENTER_MS)) }
    MenuBackground(Modifier.testTag("ecran-titre")) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = Spacing.l, vertical = Spacing.m)
                .graphicsLayer { alpha = enter.value },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Logo(size = LOGO)
            Text(
                stringResource(Res.string.tagline),
                style = KevTheme.type.small,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = Dimens.menuMaxWidth),
            )
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val w = min(maxWidth, maxHeight * ARENA_RATIO) - RING_OUT * 2
                if (w > MIN_STAGE) {
                    Stage(Modifier.widthIn(max = w + RING_OUT * 2)) { ArenaView(vm, Modifier.fillMaxSize()) }
                }
            }
            Column(
                Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                GoButton(stringResource(Res.string.title_play), { navigator.open(Route.Setup) }, Modifier.fillMaxWidth().testTag("jouer"))
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    GoButton(
                        stringResource(Res.string.title_rules),
                        { navigator.open(Route.Rules) },
                        Modifier.weight(1f).testTag("regles"),
                        style = GoStyle.TEAL,
                    )
                    GoButton(
                        stringResource(Res.string.title_settings),
                        { navigator.open(Route.Settings) },
                        Modifier.weight(1f).testTag("reglages"),
                        style = GoStyle.TEAL,
                    )
                }
            }
            Palmares(state.stats)
            Text(
                stringResource(Res.string.version, state.version),
                style = KevTheme.type.caption.copy(color = KevColors.Mute.copy(alpha = VERSION_ALPHA)),
            )
        }
    }
}

/** Palmarès sauvegardé (vide tant qu'aucune partie n'est finie). */
@Composable
private fun Palmares(stats: Stats) {
    if (stats.matches == 0) return
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.testTag("palmares")) {
        Text(pluralStringResource(Res.plurals.matches_played, stats.matches, stats.matches), style = KevTheme.type.small)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(Res.string.title_titles), style = KevTheme.type.small)
            Hero.entries.forEach { h ->
                Text(
                    stringResource(Res.string.title_hero_titles, stringResource(Labels.name(h)), stats.titles.getOrElse(h.ordinal) { 0 }),
                    style = KevTheme.type.bodyBold.copy(color = argb(h.col), fontSize = PALM_SIZE),
                )
            }
        }
    }
}

private const val ENTER_MS = 500
private const val VERSION_ALPHA = 0.7f
private val LOGO = 56.sp
private val PALM_SIZE = 13.sp
private val MIN_STAGE = 120.dp
