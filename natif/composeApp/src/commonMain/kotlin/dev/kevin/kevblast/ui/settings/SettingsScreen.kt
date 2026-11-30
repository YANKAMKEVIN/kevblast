package dev.kevin.kevblast.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevblast.domain.model.Hero
import dev.kevin.kevblast.presentation.navigation.AppNavigator
import dev.kevin.kevblast.presentation.settings.SettingsViewModel
import dev.kevin.kevblast.resources.Res
import dev.kevin.kevblast.resources.hero_titles
import dev.kevin.kevblast.resources.matches_played
import dev.kevin.kevblast.resources.rounds_played
import dev.kevin.kevblast.resources.settings_cancel
import dev.kevin.kevblast.resources.settings_haptics
import dev.kevin.kevblast.resources.settings_music
import dev.kevin.kevblast.resources.settings_off
import dev.kevin.kevblast.resources.settings_on
import dev.kevin.kevblast.resources.settings_reset
import dev.kevin.kevblast.resources.settings_reset_confirm
import dev.kevin.kevblast.resources.settings_reset_yes
import dev.kevin.kevblast.resources.settings_stats
import dev.kevin.kevblast.resources.settings_title
import dev.kevin.kevblast.ui.components.GoButton
import dev.kevin.kevblast.ui.components.GoStyle
import dev.kevin.kevblast.ui.components.LocalUiFeedback
import dev.kevin.kevblast.ui.components.MenuScaffold
import dev.kevin.kevblast.ui.components.Panel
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

/** Réglages : musique, vibrations, palmarès et remise à zéro (avec confirmation). */
@Composable
fun SettingsScreen(
    vm: SettingsViewModel = koinViewModel(),
    navigator: AppNavigator = koinInject(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val p = state.profile
    MenuScaffold(stringResource(Res.string.settings_title), { navigator.back() }, "ecran-reglages") {
        Panel(Modifier.fillMaxWidth()) {
            Toggle(stringResource(Res.string.settings_music), p.music, vm::setMusic, "musique")
            Toggle(stringResource(Res.string.settings_haptics), p.haptics, vm::setHaptics, "vibrations")
        }
        Panel(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(stringResource(Res.string.settings_stats), style = KevTheme.type.heading.copy(color = KevColors.Gold))
                Text(pluralStringResource(Res.plurals.matches_played, p.stats.matches, p.stats.matches), style = KevTheme.type.body)
                Text(pluralStringResource(Res.plurals.rounds_played, p.stats.rounds, p.stats.rounds), style = KevTheme.type.body)
                Hero.entries.forEach { h ->
                    val n = p.stats.titles.getOrElse(h.ordinal) { 0 }
                    Text(
                        pluralStringResource(Res.plurals.hero_titles, n, stringResource(Labels.name(h)), n),
                        style = KevTheme.type.bodyBold.copy(color = argb(h.col)),
                    )
                }
            }
            GoButton(stringResource(Res.string.settings_reset), vm::askReset, Modifier.testTag("effacer"), style = GoStyle.TEAL)
        }
    }
    if (state.confirmReset) {
        AlertDialog(
            onDismissRequest = vm::cancelReset,
            text = { Text(stringResource(Res.string.settings_reset_confirm), style = KevTheme.type.body) },
            confirmButton = {
                TextButton(vm::confirmReset, Modifier.testTag("confirmer-effacer")) {
                    Text(stringResource(Res.string.settings_reset_yes), style = KevTheme.type.bodyBold.copy(color = KevColors.Coral))
                }
            },
            dismissButton = {
                TextButton(vm::cancelReset, Modifier.testTag("annuler-effacer")) {
                    Text(stringResource(Res.string.settings_cancel), style = KevTheme.type.bodyBold)
                }
            },
            containerColor = KevColors.PanelBottom,
        )
    }
}

/** Interrupteur lisible par les lecteurs d'écran (« activé » / « désactivé »). */
@Composable
private fun Toggle(
    label: String,
    on: Boolean,
    onChange: (Boolean) -> Unit,
    tag: String,
) {
    val feedback = LocalUiFeedback.current
    val state = stringResource(if (on) Res.string.settings_on else Res.string.settings_off)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.segHeight)
            .toggleable(on, role = Role.Switch) {
                feedback()
                onChange(it)
            }.semantics { stateDescription = state }
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = KevTheme.type.bodyBold)
        Switch(
            checked = on,
            onCheckedChange = null,
            colors =
                SwitchDefaults.colors(
                    checkedThumbColor = KevColors.OnGold,
                    checkedTrackColor = KevColors.Gold,
                    uncheckedThumbColor = KevColors.Mute,
                    uncheckedTrackColor = KevColors.Seg,
                ),
        )
    }
}
