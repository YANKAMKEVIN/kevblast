package dev.kevin.kevblast.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.kevin.kevblast.domain.model.Hero
import dev.kevin.kevblast.ui.theme.Dimens
import dev.kevin.kevblast.ui.theme.KevColors
import dev.kevin.kevblast.ui.theme.KevTheme
import dev.kevin.kevblast.ui.theme.Spacing
import dev.kevin.kevblast.ui.theme.argb

/** Choix exclusif du jeu web (`.seg`) : le choix retenu est doré. */
@Composable
fun <T> Segmented(
    options: List<Pair<String, T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    tagPrefix: String = "choix",
    enabled: (T) -> Boolean = { true },
) {
    val feedback = LocalUiFeedback.current
    val shape = RoundedCornerShape(Dimens.segRadius)
    Row(
        modifier = modifier.background(KevColors.Seg, shape).padding(SEG_PAD).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(SEG_PAD),
    ) {
        options.forEachIndexed { i, (label, value) ->
            val on = value == selected
            val ok = enabled(value)
            Box(
                modifier =
                    Modifier
                        .heightIn(min = Dimens.segHeight)
                        .widthIn(min = Dimens.segHeight)
                        .alpha(if (ok) 1f else DISABLED_ALPHA)
                        .background(if (on) KevColors.Gold else KevColors.Transparent, RoundedCornerShape(SEG_INNER))
                        .selectable(selected = on, enabled = ok, role = Role.RadioButton) {
                            if (!on) {
                                feedback()
                                onSelect(value)
                            }
                        }.padding(horizontal = Spacing.m)
                        .testTag("$tagPrefix-$i"),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = KevTheme.type.bodyBold.copy(color = if (on) KevColors.OnGold else KevColors.Ink))
            }
        }
    }
}

/** Choix du héros (`.heroes`) : portrait et nom, le héros déjà pris par l'autre joueur est grisé. */
@Composable
fun HeroPicker(
    selected: Int,
    taken: Int,
    onSelect: (Int) -> Unit,
    names: List<String>,
    modifier: Modifier = Modifier,
    tagPrefix: String = "heros",
) {
    val feedback = LocalUiFeedback.current
    Row(modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Hero.entries.forEachIndexed { i, h ->
            val on = i == selected
            val ok = i != taken
            val shape = RoundedCornerShape(Dimens.segRadius)
            Column(
                modifier =
                    Modifier
                        .alpha(if (ok) 1f else TAKEN_ALPHA)
                        .background(if (on) KevColors.White.copy(alpha = PICK_ON) else KevColors.Seg, shape)
                        .then(if (on) Modifier.border(Dimens.border, KevColors.Gold, shape) else Modifier)
                        .selectable(selected = on, enabled = ok, role = Role.RadioButton) {
                            if (!on) {
                                feedback()
                                onSelect(i)
                            }
                        }.padding(horizontal = Spacing.xs, vertical = Spacing.xs)
                        .widthIn(min = PICK_W)
                        .testTag("$tagPrefix-$i"),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                HeroPortrait(h, Dimens.portraitPick)
                Text(names[i], style = KevTheme.type.hudName.copy(color = argb(h.col)), textAlign = TextAlign.Center)
            }
        }
    }
}

private val SEG_PAD = 3.dp
private val SEG_INNER = 9.dp
private val PICK_W = 62.dp
private const val DISABLED_ALPHA = 0.3f
private const val TAKEN_ALPHA = 0.25f
private const val PICK_ON = 0.15f
