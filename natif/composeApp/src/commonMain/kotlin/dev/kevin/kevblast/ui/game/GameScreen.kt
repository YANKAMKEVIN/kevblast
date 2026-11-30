package dev.kevin.kevblast.ui.game

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevblast.domain.model.Arena
import dev.kevin.kevblast.presentation.game.BackAction
import dev.kevin.kevblast.presentation.game.GameOverlay
import dev.kevin.kevblast.presentation.game.GameUiState
import dev.kevin.kevblast.presentation.game.GameViewModel
import dev.kevin.kevblast.presentation.navigation.AppNavigator
import dev.kevin.kevblast.resources.Res
import dev.kevin.kevblast.resources.cd_music_off
import dev.kevin.kevblast.resources.cd_music_on
import dev.kevin.kevblast.resources.cd_pause
import dev.kevin.kevblast.ui.arena.ARENA_RATIO
import dev.kevin.kevblast.ui.arena.ArenaView
import dev.kevin.kevblast.ui.arena.FrameLoop
import dev.kevin.kevblast.ui.art.Art
import dev.kevin.kevblast.ui.components.Logo
import dev.kevin.kevblast.ui.components.MusicIcon
import dev.kevin.kevblast.ui.components.PauseIcon
import dev.kevin.kevblast.ui.components.PillButton
import dev.kevin.kevblast.ui.components.RING_OUT
import dev.kevin.kevblast.ui.components.Stage
import dev.kevin.kevblast.ui.theme.KevColors
import dev.kevin.kevblast.ui.theme.Spacing
import dev.kevin.kevblast.ui.theme.argb
import dev.kevin.kit.ui.ImmersiveMode
import dev.kevin.kit.ui.KeepScreenOn
import dev.kevin.kit.ui.PlatformBackHandler
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * Une partie : barre des joueurs, arène dans son cadre, joystick et bouton BOUM. Debout, les commandes
 * sont sous l'arène (celles du joueur 2 en haut, tournées vers lui) ; couché, de chaque côté.
 */
@Composable
fun GameScreen(
    vm: GameViewModel = koinViewModel(),
    navigator: AppNavigator = koinInject(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    FrameLoop(enabled = !vm.selfDriven, onFrame = vm::onFrame)
    KeepScreenOn()
    ImmersiveMode()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.onBackground() }
    val onBack = {
        when (vm.backAction()) {
            BackAction.PAUSE, BackAction.RESUME -> vm.togglePause()
            BackAction.MENU -> navigator.home()
            BackAction.NONE -> Unit
        }
    }
    PlatformBackHandler(enabled = true, onBack = onBack)
    val one = state.humans < 2
    val keys =
        remember(vm, one) {
            KeyControls(
                onDir = { p, d -> vm.setDir(if (one) 0 else p, d) },
                onBomb = { p, down -> if (down) vm.pressBomb(if (one) 0 else p) else vm.releaseBomb(if (one) 0 else p) },
                onPause = vm::togglePause,
            )
        }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Box(
        Modifier
            .fillMaxSize()
            .focusRequester(focus)
            .focusable()
            // L'écran de jeu garde le focus (clavier, manette) : sans ceci, le retour Android ne ferait
            // que lui retirer le focus au lieu de mettre en pause.
            .onPreviewKeyEvent { e ->
                if (e.key == Key.Back) {
                    if (e.type == KeyEventType.KeyUp) onBack()
                    true
                } else {
                    false
                }
            }.onKeyEvent(keys::handle)
            .testTag("ecran-partie"),
    ) {
        Backdrop(Arena.entries[state.arena])
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().padding(Spacing.s)) {
            if (maxWidth > maxHeight) Landscape(vm, state) else Portrait(vm, state)
        }
        Overlay(vm, state, navigator)
    }
}

/** Décor peint de l'arène derrière le plateau, assombri au centre (`body::before`). */
@Composable
private fun Backdrop(a: Arena) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(a.sky.map(::argb)))) {
        Image(painterResource(Art.backdrop(a)), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    listOf(
                        KevColors.Black.copy(alpha = BACKDROP_CENTER),
                        KevColors.Black.copy(alpha = BACKDROP_MID),
                        KevColors.Black.copy(alpha = BACKDROP_EDGE),
                    ),
                ),
            ),
        )
    }
}

@Composable
private fun Portrait(
    vm: GameViewModel,
    state: GameUiState,
) {
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (state.humans > 1) {
            ControlsRow(vm, 1, Modifier.graphicsLayer { rotationZ = 180f })
        }
        TopBar(vm, state)
        Hud(state, columns = 2)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            ArenaStage(vm, state, stageWidth(maxWidth, maxHeight))
        }
        ControlsRow(vm, 0)
    }
}

@Composable
private fun Landscape(
    vm: GameViewModel,
    state: GameUiState,
) {
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalAlignment = Alignment.CenterVertically) {
        if (state.humans > 1) SideControls(vm, 0) else SideStick(vm)
        Column(
            Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Hud(state, columns = 4, modifier = Modifier.weight(1f))
                Pills(vm, state)
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                ArenaStage(vm, state, stageWidth(maxWidth, maxHeight))
            }
        }
        if (state.humans > 1) SideControls(vm, 1) else SideBoom(vm)
    }
}

@Composable
private fun ArenaStage(
    vm: GameViewModel,
    state: GameUiState,
    width: Dp,
) {
    Stage(Modifier.widthIn(max = width)) {
        ArenaView(vm, Modifier.fillMaxSize())
        Clock(state.seconds, state.finale, Modifier.align(Alignment.TopCenter).padding(top = Spacing.s))
    }
}

@Composable
private fun TopBar(
    vm: GameViewModel,
    state: GameUiState,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Logo(size = TOP_LOGO)
        Spacer(Modifier.weight(1f))
        Pills(vm, state)
    }
}

@Composable
private fun Pills(
    vm: GameViewModel,
    state: GameUiState,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        PillButton(
            stringResource(if (state.music) Res.string.cd_music_on else Res.string.cd_music_off),
            vm::toggleMusic,
            Modifier.testTag("musique"),
        ) { MusicIcon(state.music) }
        if (state.canPause) {
            PillButton(stringResource(Res.string.cd_pause), vm::togglePause, Modifier.testTag("pause")) { PauseIcon() }
        }
    }
}

@Composable
private fun Hud(
    state: GameUiState,
    columns: Int,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        state.players.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                row.forEach { PlayerCard(it, compact = columns > 2, modifier = Modifier.weight(1f)) }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ControlsRow(
    vm: GameViewModel,
    player: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = Spacing.m),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Joystick(player, { vm.setDir(player, it) })
        BoomButton(player, { vm.pressBomb(player) }, { vm.releaseBomb(player) })
    }
}

/** Commandes d'un joueur sur le côté de l'écran (téléphone couché) : BOUM en haut, joystick en bas. */
@Composable
private fun SideControls(
    vm: GameViewModel,
    player: Int,
) {
    Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.CenterHorizontally) {
        BoomButton(player, { vm.pressBomb(player) }, { vm.releaseBomb(player) })
        Joystick(player, { vm.setDir(player, it) })
    }
}

@Composable
private fun SideStick(vm: GameViewModel) {
    Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.Bottom) {
        Joystick(0, { vm.setDir(0, it) })
    }
}

@Composable
private fun SideBoom(vm: GameViewModel) {
    Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.Bottom) {
        BoomButton(0, { vm.pressBomb(0) }, { vm.releaseBomb(0) })
    }
}

@Composable
private fun Overlay(
    vm: GameViewModel,
    state: GameUiState,
    navigator: AppNavigator,
) {
    when (val o = state.overlay) {
        is GameOverlay.RoundEnd -> RoundEndPanel(o, state.players, state.goal)
        is GameOverlay.Champion -> ChampionPanel(o, state.players, state.goal, vm::rematch) { navigator.home() }
        GameOverlay.None ->
            if (state.paused) PausePanel(state.players, state.goal, vm::togglePause) { navigator.home() }
    }
}

private val TOP_LOGO = 28.sp
private const val BACKDROP_CENTER = 0.67f
private const val BACKDROP_MID = 0.33f
private const val BACKDROP_EDGE = 0.5f

/** Largeur du cadre de l'arène qui tient dans `w` x `h`. */
private fun stageWidth(
    w: Dp,
    h: Dp,
): Dp = min(w, (h - RING_OUT * 2) * ARENA_RATIO + RING_OUT * 2)
