package dev.kevin.kevblast.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kevin.kevblast.resources.Res
import dev.kevin.kevblast.resources.back
import dev.kevin.kevblast.ui.theme.Dimens
import dev.kevin.kevblast.ui.theme.KevColors
import dev.kevin.kevblast.ui.theme.KevTheme
import dev.kevin.kevblast.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Bouton retour : chevron dessiné (pas de glyphe qui manquerait à la police). */
@Composable
fun BackButton(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val feedback = LocalUiFeedback.current
    val label = stringResource(Res.string.back)
    Box(
        modifier
            .size(Dimens.iconButton)
            .background(KevColors.White.copy(alpha = BACK_ALPHA), RoundedCornerShape(Dimens.segRadius))
            .clickable(role = Role.Button) {
                feedback()
                onBack()
            }.semantics { contentDescription = label }
            .testTag("retour"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(CHEVRON)) {
            val w = size.width
            val stroke = STROKE.toPx()
            drawLine(KevColors.Ink, Offset(w * 0.65f, w * 0.15f), Offset(w * 0.3f, w * 0.5f), stroke, StrokeCap.Round)
            drawLine(KevColors.Ink, Offset(w * 0.3f, w * 0.5f), Offset(w * 0.65f, w * 0.85f), stroke, StrokeCap.Round)
        }
    }
}

/** Gabarit des écrans de menu : affiche du festival, en-tête avec retour, contenu centré et défilant. */
@Composable
fun MenuScaffold(
    title: String,
    onBack: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(ENTER_MS)) }
    MenuBackground(modifier.testTag(tag)) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(Spacing.l),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
        ) {
            Row(
                Modifier.widthIn(max = Dimens.panelMaxWidth).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                BackButton(onBack)
                Text(title, style = KevTheme.type.title.copy(color = KevColors.Gold), modifier = Modifier.semantics { heading() })
            }
            Column(
                modifier =
                    Modifier
                        .widthIn(max = Dimens.panelMaxWidth)
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = enter.value
                            translationY = (1 - enter.value) * ENTER_PX
                        },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
                content = content,
            )
        }
    }
}

private val CHEVRON = 18.dp
private val STROKE = 3.dp
private const val BACK_ALPHA = 0.12f
private const val ENTER_MS = 380
private const val ENTER_PX = 24f
