package dev.kevin.kevblast.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import dev.kevin.kevblast.domain.model.Hero
import dev.kevin.kevblast.resources.Res
import dev.kevin.kevblast.resources.app_name
import dev.kevin.kevblast.resources.logo_blast
import dev.kevin.kevblast.resources.logo_kev
import dev.kevin.kevblast.resources.titre
import dev.kevin.kevblast.ui.art.Art
import dev.kevin.kevblast.ui.text.Labels
import dev.kevin.kevblast.ui.theme.Dimens
import dev.kevin.kevblast.ui.theme.KevColors
import dev.kevin.kevblast.ui.theme.KevTheme
import dev.kevin.kevblast.ui.theme.Spacing
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Panneau du jeu web (`.panel`) : dégradé sarcelle, liseré, coins arrondis. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(Dimens.panelRadius)
    Column(
        modifier =
            modifier
                .widthIn(max = Dimens.panelMaxWidth)
                .shadow(Spacing.l, shape)
                .background(Brush.verticalGradient(listOf(KevColors.PanelTop, KevColors.PanelBottom)), shape)
                .border(Dimens.border, KevColors.PanelBorder, shape)
                .padding(horizontal = Spacing.xl, vertical = Spacing.l),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

/** Logo « KEVBLAST » : or et corail, ombres franches. */
@Composable
fun Logo(
    modifier: Modifier = Modifier,
    size: TextUnit = KevTheme.type.logo.fontSize,
) {
    val base = KevTheme.type.logo.copy(fontSize = size, lineHeight = size)
    val drop = with(LocalDensity.current) { (size.value / LOGO_DROP_DIV).dp.toPx() }
    val name = stringResource(Res.string.app_name)
    Row(
        modifier.clearAndSetSemantics {
            contentDescription = name
            heading()
        },
    ) {
        Text(
            stringResource(Res.string.logo_kev),
            style = base.copy(color = KevColors.Gold, shadow = Shadow(KevColors.CoralShadow, Offset(0f, drop))),
        )
        Text(
            stringResource(Res.string.logo_blast),
            style = base.copy(color = KevColors.Coral, shadow = Shadow(KevColors.CoralDark, Offset(0f, drop))),
        )
    }
}

/** Fond des menus : l'affiche du festival, assombrie (comme `.ov.menu`). */
@Composable
fun MenuBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.fillMaxSize().background(KevColors.Bg)) {
        Image(painterResource(Res.drawable.titre), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(KevColors.Bg.copy(alpha = TOP_SCRIM), KevColors.Bg.copy(alpha = BOTTOM_SCRIM))),
            ),
        )
        content()
    }
}

/** Portrait peint d'un héros (menu, barre des joueurs). */
@Composable
fun HeroPortrait(
    hero: Hero,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Image(painterResource(Art.portrait(hero)), stringResource(Labels.name(hero)), modifier.size(size))
}

/** Titre d'un panneau (Lilita). */
@Composable
fun PanelTitle(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = KevColors.Ink,
) {
    Text(
        text,
        style = KevTheme.type.title.copy(color = color),
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth().semantics { heading() },
    )
}

private const val TOP_SCRIM = 0.69f
private const val BOTTOM_SCRIM = 0.88f
private const val LOGO_DROP_DIV = 12f
