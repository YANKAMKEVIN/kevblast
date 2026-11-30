package dev.kevin.kevblast.ui.arena

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import dev.kevin.kevblast.domain.engine.Cell
import dev.kevin.kevblast.domain.model.Arena
import dev.kevin.kevblast.domain.model.Config.COLS
import dev.kevin.kevblast.domain.model.Config.ROWS
import dev.kevin.kevblast.domain.model.GarlandKind
import dev.kevin.kevblast.ui.theme.argb
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

/** Taille d'une case en unités de jeu (comme le canvas du jeu web). */
const val T = 48f

/** Largeur et hauteur de l'arène en unités de jeu. */
const val ARENA_W = COLS * T
const val ARENA_H = ROWS * T

/** Case de la clôture (bord du plateau). */
fun isRim(
    x: Int,
    y: Int,
) = x == 0 || y == 0 || x == COLS - 1 || y == ROWS - 1

/** Sur la clôture, une case sur deux porte une borne ; les autres portent la guirlande. */
fun isPost(
    x: Int,
    y: Int,
) = isRim(x, y) && (x + y) % 2 == 0

/** Taille d'affichage (en cases) des objets peints, posés au bas de leur case (decor.js SIZES). */
enum class Standing(
    val w: Float = 0f,
    val max: Float = 2f,
    val h: Float = 0f,
) {
    PILIER(w = 1f, max = 1.75f),
    CAISSE(w = 0.96f, max = 1.2f),
    BORNE(h = 1.5f),
}

/** Hauteur (en cases, depuis le bas de la case) des lanternes des piliers et des bornes. */
const val LAMP_PILLAR = 1.25f
const val LAMP_POST = 1.15f

/** Ombre au sol, sous un objet de largeur w, pieds en (px, py). */
fun DrawScope.dropShadow(
    halos: Halos,
    px: Float,
    py: Float,
    w: Float,
) {
    image(halos.shadow, px - w * 0.62f + w * 0.08f, py - w * 0.24f, w * 1.24f, w * 0.48f)
}

/**
 * Objet peint posé au bas de sa case (trois quarts : il déborde vers le haut).
 * Renvoie le haut de l'objet (unités de jeu).
 */
fun DrawScope.standing(
    sprites: SpriteCache?,
    halos: Halos,
    im: ImageBitmap,
    x: Int,
    y: Int,
    size: Standing,
    withShadow: Boolean = true,
): Float {
    val r = im.height.toFloat() / im.width
    var w: Float
    val h: Float
    if (size.w > 0f) {
        w = size.w * T
        h = min(size.max * T, w * r)
        w = h / r
    } else {
        h = size.h * T
        w = h / r
    }
    val px = (x + 0.5f) * T
    val foot = (y + 1) * T + T * 0.04f
    if (withShadow) dropShadow(halos, px, foot - T * 0.06f, w * 0.95f)
    val src = sprites?.get(im, w, h) ?: im
    image(src, px - w / 2, foot - h, w, h)
    return foot - h
}

/**
 * Sol de l'arène, peint une fois par manche (decor.js buildFloor) : le sol peint couvre l'aire de jeu,
 * le même sol agrandi et assombri prolonge la place sous la clôture ; les bornes du haut et des côtés et
 * l'ombre des piliers y sont peintes une fois pour toutes (rien ne passe jamais devant).
 */
fun DrawScope.paintFloor(
    art: ArenaArt,
    halos: Halos,
    grid: Array<IntArray>,
) {
    val w = ARENA_W
    val h = ARENA_H
    val dim = ColorFilter.colorMatrix(ColorMatrix().apply { setToScale(DIM, DIM, DIM * SATURATE, 1f) })
    image(art.floor, -T * 0.6f, -T * 0.6f, w + T * 1.2f, h + T * 1.2f, filter = dim)
    // ombre douce sous le sol de jeu
    for (i in 1..SHADOW_STEPS) {
        val d = i * 2f
        drawRoundRect(
            Color.Black.copy(alpha = SHADOW_STEP_ALPHA),
            topLeft = Offset(T - d, T - d + 2f),
            size = Size(w - 2 * T + 2 * d, h - 2 * T + 2 * d),
            cornerRadius =
                androidx.compose.ui.geometry
                    .CornerRadius(d),
        )
    }
    image(art.floor, T, T, w - 2 * T, h - 2 * T)
    // la clôture repose sur une bande plus sombre
    val band = T * BAND
    val dark = Color.Black.copy(alpha = BAND_ALPHA)
    drawRect(Brush.verticalGradient(listOf(dark, Color.Transparent), 0f, band), Offset.Zero, Size(w, band))
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, dark), h - band, h), Offset(0f, h - band), Size(w, band))
    drawRect(Brush.horizontalGradient(listOf(dark, Color.Transparent), 0f, band), Offset.Zero, Size(band, h))
    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, dark), w - band, w), Offset(w - band, 0f), Size(band, h))
    drawRect(
        Color.White.copy(alpha = RIM_LINE_ALPHA),
        topLeft = Offset(T + 1, T + 1),
        size = Size(w - 2 * T - 2, h - 2 * T - 2),
        style = Stroke(2f),
    )
    for (y in 0 until ROWS) {
        for (x in 0 until COLS) {
            if (isRim(x, y)) {
                if (isPost(x, y) && y < ROWS - 1) standing(null, halos, art.post, x, y, Standing.BORNE)
            } else if (grid[y][x] == Cell.HARD) {
                dropShadow(halos, (x + 0.5f) * T, (y + 1) * T - T * 0.02f, T * 0.95f)
            }
        }
    }
}

/** Point d'accroche de la guirlande en haut d'une borne. */
private fun hook(
    x: Int,
    y: Int,
) = Offset((x + 0.5f) * T, (y + 1) * T - Standing.BORNE.h * T * 0.8f)

/**
 * Guirlandes de la rangée y de la clôture (fanions, lampions ou ampoules), qui se balancent.
 * Dessinées juste après les bornes de leur rangée, pour rester dans le bon ordre de profondeur.
 */
fun DrawScope.drawGarlands(
    a: Arena,
    y: Int,
    now: Double,
    path: Path,
) {
    if (y == 0 || y == ROWS - 1) {
        var x = 0
        while (x + 2 < COLS) {
            garland(a, hook(x, y), hook(x + 2, y), now, x + y * 3, path)
            x += 2
        }
    } else if (y % 2 == 0) {
        for (x in intArrayOf(0, COLS - 1)) garland(a, hook(x, y - 2), hook(x, y), now, x + y * 3, path)
    }
}

@Suppress("LongParameterList")
private fun DrawScope.garland(
    th: Arena,
    a: Offset,
    b: Offset,
    now: Double,
    seed: Int,
    path: Path,
) {
    val vertical = abs(b.x - a.x) < 1
    val sway = sin(now * 1.3 + seed * 0.7).toFloat() * 3
    val sag = if (vertical) 0f else T * 0.32f + sway
    val side = if (vertical) (if (a.x < ARENA_W / 2) -1 else 1) * (T * 0.22f + sway) else 0f
    val mx = (a.x + b.x) / 2 + side
    val my = (a.y + b.y) / 2 + sag
    path.reset()
    path.moveTo(a.x, a.y)
    path.quadraticTo(mx, my, b.x, b.y)
    drawPath(path, Color(CORD), alpha = CORD_ALPHA, style = Stroke(1.5f))
    val n = if (th.garland == GarlandKind.FANIONS) FLAGS else BULBS
    for (i in 1 until n) {
        val t = i.toFloat() / n
        val px = (1 - t) * (1 - t) * a.x + 2 * (1 - t) * t * mx + t * t * b.x
        val py = (1 - t) * (1 - t) * a.y + 2 * (1 - t) * t * my + t * t * b.y
        val col = argb(th.garlandCols[(i + seed) % th.garlandCols.size])
        when (th.garland) {
            GarlandKind.FANIONS -> flag(px, py, col, sin(now * 3 + i + seed).toFloat() * 2, path)
            GarlandKind.LAMPIONS -> lampion(px, py, col, 0.85f + 0.15f * sin(now * 7 + i * 3 + seed).toFloat())
            GarlandKind.AMPOULES -> bulb(px, py, col, 0.6f + 0.4f * sin(now * 2.2 + i * 1.9 + seed).toFloat())
        }
    }
}

private fun DrawScope.flag(
    px: Float,
    py: Float,
    col: Color,
    flap: Float,
    path: Path,
) {
    val w = T * 0.13f
    path.reset()
    path.moveTo(px - w, py)
    path.lineTo(px + w, py)
    path.lineTo(px + flap, py + T * 0.24f)
    path.close()
    drawPath(path, col)
    path.reset()
    path.moveTo(px, py)
    path.lineTo(px + w, py)
    path.lineTo(px + flap, py + T * 0.24f)
    path.close()
    drawPath(path, Color.Black.copy(alpha = SHADE_ALPHA))
}

private fun DrawScope.lampion(
    px: Float,
    py: Float,
    col: Color,
    flick: Float,
) {
    val r = T * 0.1f
    drawOval(col, Offset(px - r, py + r - r * 1.2f), Size(r * 2, r * 2.4f), alpha = flick.coerceIn(0f, 1f))
    drawRect(Color(LAMPION_CAP), Offset(px - r * 0.5f, py - 1), Size(r, 2.5f))
    drawRect(Color(LAMPION_CAP), Offset(px - r * 0.5f, py + r * 2.1f), Size(r, 2f))
    drawOval(
        Color(LAMPION_GLOW),
        Offset(px - r * 0.3f - r * 0.3f, py + r * 0.7f - r * 0.5f),
        Size(r * 0.6f, r),
        alpha = (0.55f * flick).coerceIn(0f, 1f),
    )
}

private fun DrawScope.bulb(
    px: Float,
    py: Float,
    col: Color,
    on: Float,
) {
    drawCircle(col, 3.2f, Offset(px, py + 3), alpha = (0.5f + 0.5f * on).coerceIn(0f, 1f))
    drawCircle(Color.White, 1.2f, Offset(px - 1, py + 2), alpha = (0.6f * on).coerceIn(0f, 1f))
}

/** Une source de lumière, en cases. `a` : intensité (0 à 1). `col` : couleur du halo (null : pas de halo). */
class Light(
    val x: Float,
    val y: Float,
    val r: Float,
    val a: Float,
    val col: Color? = null,
    val g: Float = 1f,
)

/** Lumières fixes du décor : lanternes des bornes et des piliers (decor.js decorLights). */
fun decorLights(
    th: Arena,
    grid: Array<IntArray>,
    now: Double,
    out: MutableList<Light>,
) {
    val glow = argb(th.glow)

    fun fl(i: Int) = 0.9f + 0.1f * (sin(now * 6.3 + i * 2.7) * sin(now * 3.1 + i)).toFloat()
    for (y in 0 until ROWS) {
        for (x in 0 until COLS) {
            if (isPost(x, y) && (x + y) % 4 == 0) {
                out.add(Light(x + 0.5f, y + 1 - LAMP_POST, if (th.night) 1.4f else 1.6f, 0.8f * fl(x + y * 15), glow, 0.55f))
            } else if (th.lamps && isLampPillar(grid[y][x], x, y, th.night)) {
                out.add(Light(x + 0.5f, y + 1 - LAMP_PILLAR, if (th.night) 1.05f else 1.4f, 0.75f * fl(x * 7 + y), glow, 0.5f))
            }
        }
    }
}

/**
 * Éclairage (lumiere.js) : une nappe d'obscurité teintée percée par les sources de lumière,
 * puis un halo coloré additif autour de chacune.
 */
fun DrawScope.drawLighting(
    halos: Halos,
    dark: Float,
    shade: Color,
    lights: List<Light>,
    glow: Float,
) {
    if (dark > 0f) {
        drawContext.canvas.saveLayer(
            androidx.compose.ui.geometry
                .Rect(0f, 0f, ARENA_W, ARENA_H),
            androidx.compose.ui.graphics
                .Paint(),
        )
        drawRect(shade, alpha = dark, size = Size(ARENA_W, ARENA_H))
        for (l in lights) {
            val r = l.r * T
            image(halos.hole, l.x * T - r, l.y * T - r, r * 2, r * 2, alpha = min(1f, l.a), blend = BlendMode.DstOut)
        }
        drawContext.canvas.restore()
    }
    if (glow <= 0f) return
    for (l in lights) {
        val col = l.col ?: continue
        val r = l.r * T * HALO_SCALE
        image(halos[col], l.x * T - r, l.y * T - r, r * 2, r * 2, alpha = min(1f, l.a * glow * l.g), blend = BlendMode.Plus)
    }
}

/** Mise à l'échelle d'un dessin en unités de jeu vers les pixels de l'écran. */
inline fun DrawScope.inArena(
    k: Float,
    block: DrawScope.() -> Unit,
) = scale(k, k, Offset.Zero, block)

private const val DIM = 0.55f
private const val SATURATE = 1.05f
private const val SHADOW_STEPS = 5
private const val SHADOW_STEP_ALPHA = 0.08f
private const val BAND = 1.2f
private const val BAND_ALPHA = 0.6f
private const val RIM_LINE_ALPHA = 0.12f
private const val CORD = 0xFF1A0F1F
private const val CORD_ALPHA = 0.75f
private const val FLAGS = 6
private const val BULBS = 4
private const val SHADE_ALPHA = 0.2f
private const val LAMPION_CAP = 0xFF2A1408
private const val LAMPION_GLOW = 0xFFFFF6D0
private const val HALO_SCALE = 0.8f

/** Pilier intérieur qui porte une lanterne : tous la nuit, un sur quatre le jour. */
private fun isLampPillar(
    cell: Cell,
    x: Int,
    y: Int,
    night: Boolean,
) = cell == Cell.HARD && !isRim(x, y) && (night || (x + y) % 4 == 0)
