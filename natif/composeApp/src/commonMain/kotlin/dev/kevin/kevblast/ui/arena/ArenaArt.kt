package dev.kevin.kevblast.ui.arena

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import dev.kevin.kevblast.domain.engine.PowType
import dev.kevin.kevblast.domain.model.Arena
import dev.kevin.kevblast.domain.model.Hero
import dev.kevin.kevblast.ui.art.Art
import dev.kevin.kevblast.ui.art.HeroView
import org.jetbrains.compose.resources.imageResource

/** Visuels peints d'une arène : sol, pilier, caisse, borne de la clôture. */
@Immutable
class ArenaArt(
    val arena: Arena,
    val floor: ImageBitmap,
    val pillar: ImageBitmap,
    val crate: ImageBitmap,
    val post: ImageBitmap,
)

/** Visuels communs à toutes les arènes : héros (trois vues) et bonus. */
@Immutable
class CommonArt(
    private val sprites: List<ImageBitmap>,
    private val bonuses: List<ImageBitmap>,
) {
    fun sprite(
        h: Hero,
        v: HeroView,
    ): ImageBitmap = sprites[h.ordinal * HeroView.entries.size + v.ordinal]

    fun bonus(t: PowType): ImageBitmap = bonuses[t.ordinal]
}

@Composable
fun rememberArenaArt(a: Arena): ArenaArt {
    val floor = imageResource(Art.floor(a))
    val pillar = imageResource(Art.pillar(a))
    val crate = imageResource(Art.crate(a))
    val post = imageResource(Art.post(a))
    return remember(a, floor, pillar, crate, post) { ArenaArt(a, floor, pillar, crate, post) }
}

@Composable
fun rememberCommonArt(): CommonArt {
    val sprites = ArrayList<ImageBitmap>(Hero.entries.size * HeroView.entries.size)
    for (h in Hero.entries) for (v in HeroView.entries) sprites.add(imageResource(Art.sprite(h, v)))
    val bonuses = PowType.entries.map { imageResource(Art.bonus(it)) }
    return remember(sprites, bonuses) { CommonArt(sprites, bonuses) }
}
