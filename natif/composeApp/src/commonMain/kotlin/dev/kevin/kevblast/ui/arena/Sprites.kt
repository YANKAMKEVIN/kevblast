package dev.kevin.kevblast.ui.arena

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.max
import kotlin.math.roundToInt

/** Dessine une image dans le rectangle (x, y, w, h), à des coordonnées non entières (mouvements fluides). */
fun DrawScope.image(
    img: ImageBitmap,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    alpha: Float = 1f,
    blend: BlendMode = BlendMode.SrcOver,
    filter: ColorFilter? = null,
) {
    if (w <= 0f || h <= 0f || alpha <= 0f) return
    withTransform({
        translate(x, y)
        scale(w / img.width, h / img.height, Offset.Zero)
    }) {
        drawImage(img, Offset.Zero, alpha = alpha.coerceAtMost(1f), colorFilter = filter, blendMode = blend)
    }
}

/** Dessine hors écran dans une nouvelle image de `w` x `h` pixels. */
fun offscreen(
    w: Int,
    h: Int,
    draw: DrawScope.() -> Unit,
): ImageBitmap {
    val bmp = ImageBitmap(max(1, w), max(1, h))
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(bmp), Size(bmp.width.toFloat(), bmp.height.toFloat()), draw)
    return bmp
}

/**
 * Les images réduites une fois pour toutes à leur taille d'affichage (decor.js `scaled`) : réduire un grand
 * visuel à chaque image coûte cher sur téléphone, dessiner une copie à la bonne taille ne coûte presque rien.
 * La réduction se fait par moitiés successives, plus nette qu'une seule grosse réduction.
 */
class SpriteCache {
    private val cache = HashMap<ImageBitmap, HashMap<Long, ImageBitmap>>()
    private var scale = 0f

    /** Vide le cache quand l'échelle de l'arène change (rotation de l'écran, fenêtre redimensionnée). */
    fun setScale(k: Float) {
        if (k != scale) {
            scale = k
            cache.clear()
        }
    }

    /** L'image `img` à `w` x `h` unités de jeu (soit `w * scale` pixels). */
    fun get(
        img: ImageBitmap,
        w: Float,
        h: Float,
    ): ImageBitmap {
        val pw = max(1, (w * scale).roundToInt())
        val ph = max(1, (h * scale).roundToInt())
        val key = pw.toLong() shl SHIFT or ph.toLong()
        val sizes = cache.getOrPut(img) { HashMap() }
        sizes[key]?.let { return it }
        if (sizes.size > MAX_SIZES) return img
        return shrink(img, pw, ph).also { sizes[key] = it }
    }

    private fun shrink(
        img: ImageBitmap,
        pw: Int,
        ph: Int,
    ): ImageBitmap {
        var src = img
        while (src.width / 2 > pw * HALVING_MARGIN) {
            val from = src
            src = offscreen(from.width / 2, from.height / 2) { fit(from) }
        }
        val from = src
        return offscreen(pw, ph) { fit(from) }
    }

    private fun DrawScope.fit(from: ImageBitmap) {
        drawImage(
            from,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(from.width, from.height),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
            filterQuality = FilterQuality.High,
        )
    }

    private companion object {
        const val SHIFT = 32
        const val MAX_SIZES = 6
        const val HALVING_MARGIN = 1.2f
    }
}

/** Dégradé radial (couleur pleine au centre, 2/3 à 45 %, transparente au bord), comme lumiere.js `radial`. */
fun radialSprite(col: Color): ImageBitmap =
    offscreen(SPRITE, SPRITE) {
        drawRect(
            Brush.radialGradient(
                0f to col,
                HALO_MID to col.copy(alpha = col.alpha * HALO_MID_ALPHA),
                1f to col.copy(alpha = 0f),
                center = Offset(SPRITE / 2f, SPRITE / 2f),
                radius = SPRITE / 2f,
            ),
        )
    }

/** Halos colorés, mis en cache par couleur. */
class Halos {
    private val map = HashMap<Color, ImageBitmap>()

    operator fun get(col: Color): ImageBitmap = map.getOrPut(col) { radialSprite(col) }

    /** Le « trou » de lumière qui perce l'obscurité. */
    val hole: ImageBitmap by lazy { radialSprite(Color.Black) }

    /** Ombre douce au sol (dégradé précalculé, decor.js `shadow`). */
    val shadow: ImageBitmap by lazy { radialSprite(Color(SHADOW_COLOR).copy(alpha = SHADOW_ALPHA)) }
}

private const val SPRITE = 64
private const val HALO_MID = 0.45f
private const val HALO_MID_ALPHA = 0.667f
private const val SHADOW_COLOR = 0xFF0A061E
private const val SHADOW_ALPHA = 0.55f
