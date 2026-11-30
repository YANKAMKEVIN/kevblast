package dev.kevin.kevblast.ui.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevblast.domain.model.Hero
import dev.kevin.kevblast.domain.model.MatchSettings
import dev.kevin.kevblast.presentation.navigation.AppNavigator
import dev.kevin.kevblast.presentation.navigation.Route
import dev.kevin.kevblast.presentation.setup.SetupViewModel
import dev.kevin.kevblast.resources.Res
import dev.kevin.kevblast.resources.hero_intro
import dev.kevin.kevblast.resources.hero_power
import dev.kevin.kevblast.resources.level_easy
import dev.kevin.kevblast.resources.level_hard
import dev.kevin.kevblast.resources.level_mid
import dev.kevin.kevblast.resources.rules_charge
import dev.kevin.kevblast.resources.rules_charge_title
import dev.kevin.kevblast.resources.setup_bots
import dev.kevin.kevblast.resources.setup_duo_hint
import dev.kevin.kevblast.resources.setup_go
import dev.kevin.kevblast.resources.setup_goal
import dev.kevin.kevblast.resources.setup_hero_p1
import dev.kevin.kevblast.resources.setup_hero_p2
import dev.kevin.kevblast.resources.setup_level
import dev.kevin.kevblast.resources.setup_one_player
import dev.kevin.kevblast.resources.setup_players
import dev.kevin.kevblast.resources.setup_title
import dev.kevin.kevblast.resources.setup_two_players
import dev.kevin.kevblast.ui.components.GoButton
import dev.kevin.kevblast.ui.components.HeroPicker
import dev.kevin.kevblast.ui.components.MenuScaffold
import dev.kevin.kevblast.ui.components.Panel
import dev.kevin.kevblast.ui.components.Segmented
import dev.kevin.kevblast.ui.text.Labels
import dev.kevin.kevblast.ui.theme.Dimens
import dev.kevin.kevblast.ui.theme.KevColors
import dev.kevin.kevblast.ui.theme.KevTheme
import dev.kevin.kevblast.ui.theme.Spacing
import dev.kevin.kevblast.ui.theme.argb
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/** Préparation d'une partie (le menu du jeu web) : joueurs, héros, bots, niveau, manches. */
@Composable
fun SetupScreen(
    vm: SetupViewModel = koinViewModel(),
    navigator: AppNavigator = koinInject(),
) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val names = Hero.entries.map { stringResource(Labels.name(it)) }
    MenuScaffold(stringResource(Res.string.setup_title), { navigator.back() }, "ecran-preparation") {
        Panel(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.m), horizontalAlignment = Alignment.CenterHorizontally) {
                Label(stringResource(Res.string.setup_players))
                Segmented(
                    listOf(stringResource(Res.string.setup_one_player) to 1, stringResource(Res.string.setup_two_players) to 2),
                    s.humans,
                    vm::setHumans,
                    tagPrefix = "joueurs",
                )
                Label(stringResource(Res.string.setup_hero_p1))
                HeroPicker(s.h1, -1, { vm.setHero(0, it) }, names, tagPrefix = "heros-j1")
                HeroCard(Hero.of(s.h1), names)
                if (s.humans > 1) {
                    Label(stringResource(Res.string.setup_hero_p2))
                    HeroPicker(s.h2, s.h1, { vm.setHero(1, it) }, names, tagPrefix = "heros-j2")
                    HeroCard(Hero.of(s.h2), names)
                    Text(stringResource(Res.string.setup_duo_hint), style = KevTheme.type.small, textAlign = TextAlign.Center)
                }
                Label(stringResource(Res.string.setup_bots))
                val range = s.botRange
                Segmented((0..3).map { "$it" to it }, s.bots, vm::setBots, tagPrefix = "bots", enabled = { it in range })
                Label(stringResource(Res.string.setup_level))
                Segmented(
                    listOf(
                        stringResource(Res.string.level_easy) to 0,
                        stringResource(Res.string.level_mid) to 1,
                        stringResource(Res.string.level_hard) to 2,
                    ),
                    s.diff,
                    vm::setDiff,
                    tagPrefix = "niveau",
                )
                Label(stringResource(Res.string.setup_goal))
                Segmented(MatchSettings.GOALS.map { "$it" to it }, s.goal, vm::setGoal, tagPrefix = "manches")
                GoButton(
                    stringResource(Res.string.setup_go),
                    { navigator.replace(Route.Game) },
                    Modifier.padding(top = Spacing.s).testTag("lancer"),
                )
                ChargeTip()
            }
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = KevTheme.type.bodyBold, modifier = Modifier.semantics { heading() })
}

/** Présentation du héros choisi : qui il est, son caractère, son pouvoir. */
@Composable
private fun HeroCard(
    h: Hero,
    names: List<String>,
) {
    val intro = stringResource(Res.string.hero_intro, names[h.ordinal], stringResource(Labels.kind(h)))
    val power = stringResource(Res.string.hero_power, stringResource(Labels.power(h)), stringResource(Labels.powerDesc(h)))
    val tag = stringResource(Labels.tag(h))
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = argb(h.col))) { append(intro) }
            append(" ")
            append(tag)
            append("\n")
            withStyle(SpanStyle(color = KevColors.Ink)) { append(power) }
        },
        style = KevTheme.type.small,
        textAlign = TextAlign.Center,
    )
}

/** Encart « La Surcharge » (`.sig`). */
@Composable
private fun ChargeTip() {
    val shape = RoundedCornerShape(Dimens.segRadius)
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = KevColors.Gold)) { append(stringResource(Res.string.rules_charge_title)) }
            append(" : ")
            append(stringResource(Res.string.rules_charge))
        },
        style = KevTheme.type.body.copy(fontSize = KevTheme.type.small.fontSize),
        modifier =
            Modifier
                .fillMaxWidth()
                .background(KevColors.Coral.copy(alpha = TIP_BG), shape)
                .border(Dimens.thin, KevColors.Coral.copy(alpha = TIP_BORDER), shape)
                .padding(Spacing.m),
    )
}

private const val TIP_BG = 0.13f
private const val TIP_BORDER = 0.53f
