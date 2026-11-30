package dev.kevin.kevblast.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kevin.kevblast.domain.engine.Dir
import dev.kevin.kevblast.resources.Res
import dev.kevin.kevblast.resources.boom
import dev.kevin.kevblast.resources.cd_boom
import dev.kevin.kevblast.resources.cd_joystick
import dev.kevin.kevblast.ui.components.LocalUiFeedback
import dev.kevin.kevblast.ui.theme.Dimens
import dev.kevin.kevblast.ui.theme.KevColors
import dev.kevin.kevblast.ui.theme.KevTheme
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min

/**
 * Direction du joystick (input.js `setPad`) : rien près du centre, sinon l'axe dominant.
 * `dx`/`dy` sont mesurés depuis le centre, `size` est le diamètre du joystick.
 */
fun stickDir(
    dx: Float,
    dy: Float,
    size: Float,
): Dir? {
    val m = hypot(dx, dy)
    if (m < size * DEAD_ZONE) return null
    return if (abs(dx) > abs(dy)) {
        if (dx > 0) Dir.RIGHT else Dir.LEFT
    } else {
        if (dy > 0) Dir.DOWN else Dir.UP
    }
}

/** Joystick tactile : le bouton doré suit le doigt (dans la limite du socle), la direction suit l'axe dominant. */
@Composable
fun Joystick(
    player: Int,
    onDir: (Dir?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    val label = stringResource(Res.string.cd_joystick, player + 1)
    Box(
        modifier
            .size(Dimens.pad)
            .semantics { contentDescription = label }
            .testTag("joystick-$player")
            .pointerInput(player) {
                val side = size.width.toFloat()

                fun follow(c: PointerInputChange) {
                    val v = c.position - Offset(side / 2, side / 2)
                    val m = hypot(v.x, v.y)
                    val k = min(1f, m / (side * REACH))
                    knob = if (m > 0f) v / m * k * (side * TRAVEL) else Offset.Zero
                    onDir(stickDir(v.x, v.y, side))
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    follow(down)
                    while (true) {
                        val ev = awaitPointerEvent()
                        val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!c.pressed) break
                        c.consume()
                        follow(c)
                    }
                    knob = Offset.Zero
                    onDir(null)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(Dimens.pad)) {
            val r = size.width / 2
            drawCircle(KevColors.White.copy(alpha = PAD_ALPHA), r)
            drawCircle(KevColors.Teal, r - RING.toPx() / 2, style = Stroke(RING.toPx()))
            drawCircle(KevColors.White.copy(alpha = INNER_ALPHA), r * INNER)
            val kr = Dimens.knob.toPx() / 2
            val c = center + knob
            drawCircle(KevColors.GoldDeep, kr, c + Offset(0f, KNOB_EDGE.toPx()))
            drawCircle(KevColors.Gold, kr, c)
        }
    }
}

/** Bouton BOUM : appuyer charge la Surcharge, relâcher pose le pétard. */
@Composable
fun BoomButton(
    player: Int,
    onPress: () -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pressed by remember { mutableStateOf(false) }
    val feedback = LocalUiFeedback.current
    val label = stringResource(Res.string.cd_boom, player + 1)
    Box(
        modifier
            .size(Dimens.boom)
            .semantics {
                contentDescription = label
                role = Role.Button
                onClick {
                    onPress()
                    onRelease()
                    true
                }
            }.testTag("boum-$player")
            .pointerInput(player) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    pressed = true
                    feedback()
                    onPress()
                    waitForUpOrCancellation()?.consume()
                    pressed = false
                    onRelease()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val depth = if (pressed) PRESSED_EDGE else EDGE
        Canvas(Modifier.size(Dimens.boom)) {
            val r = size.width / 2 - EDGE.toPx()
            drawCircle(KevColors.CoralDeep, r, center + Offset(0f, EDGE.toPx()))
            drawCircle(KevColors.Coral, r, center + Offset(0f, EDGE.toPx() - depth.toPx()))
        }
        Text(
            stringResource(Res.string.boom),
            style = KevTheme.type.buttonSmall.copy(fontSize = KevTheme.type.button.fontSize),
            modifier = Modifier.graphicsLayer { translationY = (EDGE - depth).toPx() },
        )
    }
}

/**
 * Clavier et manette (input.js) : ZQSD/WASD + Espace pour le joueur 1, flèches + Entrée pour le joueur 2,
 * croix directionnelle + A d'une manette pour le joueur 1, Échap ou P pour la pause.
 * La dernière direction enfoncée l'emporte, comme sur le web.
 */
class KeyControls(
    private val onDir: (player: Int, dir: Dir?) -> Unit,
    private val onBomb: (player: Int, down: Boolean) -> Unit,
    private val onPause: () -> Unit,
) {
    private val stacks = List(2) { ArrayList<Dir>() }

    fun handle(e: KeyEvent): Boolean {
        val down = e.type == KeyEventType.KeyDown
        if (!down && e.type != KeyEventType.KeyUp) return false
        if (e.key == Key.Escape || e.key == Key.P) {
            if (down) onPause()
            return true
        }
        val (player, action) = MAP[e.key] ?: return false
        if (action == null) {
            onBomb(player, down)
            return true
        }
        val stack = stacks[player]
        stack.remove(action)
        if (down) stack.add(action)
        onDir(player, stack.lastOrNull())
        return true
    }

    private companion object {
        /** Touche -> (joueur, direction) ; une direction nulle désigne la touche bombe. */
        val MAP: Map<Key, Pair<Int, Dir?>> =
            mapOf(
                Key.W to (0 to Dir.UP),
                Key.Z to (0 to Dir.UP),
                Key.S to (0 to Dir.DOWN),
                Key.A to (0 to Dir.LEFT),
                Key.Q to (0 to Dir.LEFT),
                Key.D to (0 to Dir.RIGHT),
                Key.Spacebar to (0 to null),
                Key.DirectionUp to (1 to Dir.UP),
                Key.DirectionDown to (1 to Dir.DOWN),
                Key.DirectionLeft to (1 to Dir.LEFT),
                Key.DirectionRight to (1 to Dir.RIGHT),
                Key.Enter to (1 to null),
                Key.NumPadEnter to (1 to null),
                Key.ButtonA to (0 to null),
                Key.ButtonB to (0 to null),
            )
    }
}

private const val DEAD_ZONE = 0.1f
private const val REACH = 0.36f
private const val TRAVEL = 0.29f
private const val PAD_ALPHA = 0.08f
private const val INNER_ALPHA = 0.06f
private const val INNER = 0.37f
private val RING = 3.dp
private val KNOB_EDGE = 4.dp
private val EDGE = 6.dp
private val PRESSED_EDGE = 2.dp
