package dev.kevin.kevblast.ui.arena

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import dev.kevin.kevblast.domain.model.Arena
import dev.kevin.kevblast.domain.model.Config
import dev.kevin.kevblast.presentation.scene.Scene
import dev.kevin.kevblast.resources.Res
import dev.kevin.kevblast.resources.cd_arena
import dev.kevin.kevblast.ui.text.Labels
import dev.kevin.kevblast.ui.theme.KevTheme
import org.jetbrains.compose.resources.stringResource

/** Format de l'arène (15 x 13 cases). */
const val ARENA_RATIO = Config.COLS.toFloat() / Config.ROWS

/** L'arène peinte, redessinée à chaque image simulée. */
@Composable
fun ArenaView(
    scene: Scene,
    modifier: Modifier = Modifier,
) {
    val game = scene.game
    val frame = scene.frame.collectAsState()
    val arena by remember(scene) {
        derivedStateOf {
            frame.value
            Arena.entries[game.arena]
        }
    }
    val painter = remember(scene) { ArenaPainter() }
    val art = rememberArenaArt(arena)
    val common = rememberCommonArt()
    val texts = rememberArenaTexts()
    val measurer = rememberTextMeasurer(cacheSize = TEXT_CACHE)
    val font = KevTheme.type.lilita
    val text = remember(measurer, font, texts) { TextPainter(measurer, font, texts) }
    val label = stringResource(Res.string.cd_arena, stringResource(Labels.arena(arena)))
    Canvas(modifier.aspectRatio(ARENA_RATIO).semantics { contentDescription = label }) {
        frame.value
        painter.draw(this, game, scene.now, art, common, text)
    }
}

/**
 * Boucle de jeu calée sur les images de l'écran : `onFrame` reçoit le temps écoulé (secondes).
 * Inutile quand le jeu avance seul (parcours automatisés).
 */
@Composable
fun FrameLoop(
    enabled: Boolean,
    onFrame: (Double) -> Unit,
) {
    if (!enabled) return
    val current by rememberUpdatedState(onFrame)
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { t ->
                current((t - last) / NANOS)
                last = t
            }
        }
    }
}

private const val TEXT_CACHE = 64
private const val NANOS = 1e9
