package dev.kevin.kevblast.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.kevin.kevblast.resources.Res
import dev.kevin.kevblast.resources.lilita_one
import dev.kevin.kevblast.resources.nunito_bold
import dev.kevin.kevblast.resources.nunito_extrabold
import dev.kevin.kevblast.resources.nunito_regular
import org.jetbrains.compose.resources.Font

/** Typographie du jeu web : Lilita One (titres, boutons, arène) et Nunito (texte), embarquées. */
@Immutable
data class KevTypography(
    val lilita: FontFamily,
    val logo: TextStyle,
    val title: TextStyle,
    val heading: TextStyle,
    val shout: TextStyle,
    val button: TextStyle,
    val buttonSmall: TextStyle,
    val body: TextStyle,
    val bodyBold: TextStyle,
    val small: TextStyle,
    val caption: TextStyle,
    val hudName: TextStyle,
)

@Composable
fun kevTypography(): KevTypography {
    val lilita = FontFamily(Font(Res.font.lilita_one, FontWeight.Normal))
    val sans =
        FontFamily(
            Font(Res.font.nunito_regular, FontWeight.Normal),
            Font(Res.font.nunito_bold, FontWeight.Bold),
            Font(Res.font.nunito_extrabold, FontWeight.ExtraBold),
        )
    val deep = Shadow(KevColors.Black.copy(alpha = 0.6f), blurRadius = 14f)
    return KevTypography(
        lilita = lilita,
        logo = TextStyle(fontFamily = lilita, fontSize = 64.sp, lineHeight = 60.sp, letterSpacing = 0.01.em, shadow = deep),
        title = TextStyle(fontFamily = lilita, fontSize = 34.sp, lineHeight = 36.sp, color = KevColors.Ink),
        heading = TextStyle(fontFamily = lilita, fontSize = 22.sp, lineHeight = 26.sp, color = KevColors.Ink),
        shout = TextStyle(fontFamily = lilita, fontSize = 17.sp, lineHeight = 22.sp, letterSpacing = 0.02.em, color = KevColors.Ink),
        button = TextStyle(fontFamily = lilita, fontSize = 28.sp, lineHeight = 30.sp, color = KevColors.White),
        buttonSmall = TextStyle(fontFamily = lilita, fontSize = 20.sp, lineHeight = 22.sp, color = KevColors.White),
        body = TextStyle(fontFamily = sans, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 21.sp, color = KevColors.Ink),
        bodyBold =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                color = KevColors.Ink,
            ),
        small =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = KevColors.Mute,
            ),
        caption = TextStyle(fontFamily = sans, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = KevColors.Mute),
        hudName = TextStyle(fontFamily = lilita, fontSize = 17.sp, lineHeight = 18.sp),
    )
}

val LocalKevTypography = staticCompositionLocalOf<KevTypography> { error("KevTheme absent") }
