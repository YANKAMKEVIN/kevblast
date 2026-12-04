package dev.kevin.kevblast.ui.rules

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kevin.kevblast.domain.engine.PowType
import dev.kevin.kevblast.domain.model.Hero
import dev.kevin.kevblast.resources.Res
import dev.kevin.kevblast.resources.hero_intro
import dev.kevin.kevblast.resources.hero_power
import dev.kevin.kevblast.resources.rules_bonus_bomb
import dev.kevin.kevblast.resources.rules_bonus_curse
import dev.kevin.kevblast.resources.rules_bonus_fire
import dev.kevin.kevblast.resources.rules_bonus_kick
import dev.kevin.kevblast.resources.rules_bonus_max
import dev.kevin.kevblast.resources.rules_bonus_shield
import dev.kevin.kevblast.resources.rules_bonus_speed
import dev.kevin.kevblast.resources.rules_bonus_title
import dev.kevin.kevblast.resources.rules_charge
import dev.kevin.kevblast.resources.rules_charge_title
import dev.kevin.kevblast.resources.rules_controls
import dev.kevin.kevblast.resources.rules_controls_title
import dev.kevin.kevblast.resources.rules_finale
import dev.kevin.kevblast.resources.rules_finale_title
import dev.kevin.kevblast.resources.rules_goal
import dev.kevin.kevblast.resources.rules_goal_title
import dev.kevin.kevblast.resources.rules_heroes_title
import dev.kevin.kevblast.resources.rules_title
import dev.kevin.kevblast.ui.art.Art
import dev.kevin.kevblast.ui.components.HeroPortrait
import dev.kevin.kevblast.ui.components.MenuScaffold
import dev.kevin.kevblast.ui.components.Panel
import dev.kevin.kevblast.ui.text.Labels
import dev.kevin.kevblast.ui.theme.KevColors
import dev.kevin.kevblast.ui.theme.KevTheme
import dev.kevin.kevblast.ui.theme.Spacing
import dev.kevin.kevblast.ui.theme.argb
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Comment jouer : le but, les commandes, la Surcharge, les bonus, la Finale et les héros. */
@Composable
fun RulesScreen(onBack: () -> Unit) {
    MenuScaffold(stringResource(Res.string.rules_title), onBack, "ecran-regles") {
        Section(Res.string.rules_goal_title) { Body(stringResource(Res.string.rules_goal)) }
        Section(Res.string.rules_controls_title) { Body(stringResource(Res.string.rules_controls)) }
        Section(Res.string.rules_charge_title) { Body(stringResource(Res.string.rules_charge)) }
        Section(Res.string.rules_bonus_title) {
            BONUSES.forEach { (type, text) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    Image(painterResource(Art.bonus(type)), null, Modifier.size(ICON))
                    Body(stringResource(text), Modifier.weight(1f))
                }
            }
        }
        Section(Res.string.rules_finale_title) { Body(stringResource(Res.string.rules_finale)) }
        Section(Res.string.rules_heroes_title) {
            Hero.entries.forEach { h ->
                val name = stringResource(Labels.name(h))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    HeroPortrait(h, PORTRAIT)
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(Res.string.hero_intro, name, stringResource(Labels.kind(h))),
                            style = KevTheme.type.heading.copy(color = argb(h.col)),
                        )
                        Body(stringResource(Labels.tag(h)))
                        Text(
                            stringResource(Res.string.hero_power, stringResource(Labels.power(h)), stringResource(Labels.powerDesc(h))),
                            style = KevTheme.type.small.copy(color = KevColors.Gold),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Section(
    title: StringResource,
    content: @Composable () -> Unit,
) {
    Panel(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Text(
                stringResource(title),
                style = KevTheme.type.heading.copy(color = KevColors.Gold),
                modifier = Modifier.semantics { heading() },
            )
            content()
        }
    }
}

@Composable
private fun Body(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(text, style = KevTheme.type.body, modifier = modifier)
}

private val BONUSES =
    listOf(
        PowType.BOMB to Res.string.rules_bonus_bomb,
        PowType.FIRE to Res.string.rules_bonus_fire,
        PowType.SPEED to Res.string.rules_bonus_speed,
        PowType.SHIELD to Res.string.rules_bonus_shield,
        PowType.KICK to Res.string.rules_bonus_kick,
        PowType.MAX to Res.string.rules_bonus_max,
        PowType.CURSE to Res.string.rules_bonus_curse,
    )
private val ICON = 40.dp
private val PORTRAIT = 64.dp
