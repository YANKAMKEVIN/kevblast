package dev.kevin.kevblast.ui.arena

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotateRad
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import dev.kevin.kevblast.domain.engine.BannerLabel
import dev.kevin.kevblast.domain.engine.Bomb
import dev.kevin.kevblast.domain.engine.Cell
import dev.kevin.kevblast.domain.engine.Flame
import dev.kevin.kevblast.domain.engine.Game
import dev.kevin.kevblast.domain.engine.Mode
import dev.kevin.kevblast.domain.engine.Orient
import dev.kevin.kevblast.domain.engine.PartKind
import dev.kevin.kevblast.domain.engine.Pow
import dev.kevin.kevblast.domain.engine.PowType
import dev.kevin.kevblast.domain.model.Arena
import dev.kevin.kevblast.domain.model.Config
import dev.kevin.kevblast.domain.model.Config.COLS
import dev.kevin.kevblast.domain.model.Config.ROWS
import dev.kevin.kevblast.ui.theme.argb
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Dessin de l'arène (render.js) : lit la partie, ne la modifie jamais. Tout est dessiné en unités de jeu
 * (une case = 48), mis à l'échelle de l'écran. Ordre de profondeur du jeu web : sol, flammes, puis rangée
 * par rangée (blocs, guirlandes, caisses qui sautent, bonus, pétards, héros), blocs de la Finale, lumières,
 * particules, ambiance, textes.
 */
class ArenaPainter {
    val sprites = SpriteCache()
    val halos = Halos()
    val ambience = AmbienceLayer()
    private val heroes = HeroPainter(this)
    val path = Path()
    private val lights = ArrayList<Light>(LIGHTS)
    private val deco = Random.Default

    private var floor: ImageBitmap? = null
    private var floorKey: Any? = null

    /** Piliers dont l'ombre est déjà peinte dans le sol (ceux posés par la Finale n'y sont pas). */
    private val baked = BooleanArray(COLS * ROWS)
    private var lastNow = 0.0

    /** Qualité adaptative : si les images ralentissent durablement, la passe de halos est retirée. */
    var lowFx = false
        private set
    private var avg = 1.0 / FPS
    private var slowT = 0.0

    private fun governor(dt: Double) {
        if (dt <= 0 || dt > GOVERNOR_MAX_DT) return
        avg += (dt - avg) * GOVERNOR_SMOOTH
        if (!lowFx && avg > 1.0 / LOW_FPS) {
            slowT += dt
            if (slowT > LOW_AFTER) lowFx = true
        } else {
            slowT = 0.0
        }
    }

    /** Dessine `game` sur toute la surface (au format 15 x 13). */
    fun draw(
        scope: DrawScope,
        game: Game,
        now: Double,
        art: ArenaArt,
        common: CommonArt,
        text: TextPainter,
    ): Unit =
        with(scope) {
            val th = Arena.entries[game.arena]
            val raw = now - lastNow
            lastNow = now
            governor(raw)
            ambience.update(th, raw.coerceIn(0.0, MAX_DT).toFloat())
            val k = size.width / ARENA_W
            sprites.setScale(k)
            val fl = floorFor(game, art, k)
            clipRect {
                inArena(k) {
                    val sh = game.shake.toFloat()
                    translate((deco.nextFloat() - 0.5f) * sh, (deco.nextFloat() - 0.5f) * sh) {
                        zoom(game) {
                            drawImageRect(fl)
                            scene(game, th, now, art, common, text)
                            drawLighting(
                                halos,
                                if (lowFx &&
                                    !th.night
                                ) {
                                    0f
                                } else {
                                    th.dark
                                },
                                argb(th.shade),
                                lightsOf(game, th, now),
                                glowFor(th),
                            )
                            particles(game)
                            ambience.draw(this, th, now, halos)
                            floatTexts(game, text)
                        }
                    }
                    overlayTexts(game, text)
                }
            }
        }

    private fun glowFor(th: Arena) =
        when {
            lowFx -> 0f
            th.night -> 1f
            else -> NIGHTLESS_GLOW
        }

    private inline fun DrawScope.zoom(
        game: Game,
        block: DrawScope.() -> Unit,
    ) {
        if (game.slow > 0) {
            val z = 1 + SLOW_ZOOM * min(1.0, game.slow * SLOW_ZOOM_RATE).toFloat()
            scale(z, z, Offset(game.focusX.toFloat() * T, game.focusY.toFloat() * T), block)
        } else {
            block()
        }
    }

    private fun DrawScope.drawImageRect(img: ImageBitmap) {
        image(img, 0f, 0f, ARENA_W, ARENA_H)
    }

    /** Sol de la manche : peint une fois (par manche, arène et taille d'écran). */
    private fun DrawScope.floorFor(
        game: Game,
        art: ArenaArt,
        k: Float,
    ): ImageBitmap {
        val key = Triple(game.grid, art, k)
        floor?.let { if (key == floorKey) return it }
        val img =
            offscreen((ARENA_W * k).toInt(), (ARENA_H * k).toInt()) {
                inArena(k) { paintFloor(art, halos, game.grid) }
            }
        for (y in 0 until ROWS) for (x in 0 until COLS) baked[y * COLS + x] = game.grid[y][x] == Cell.HARD
        floor = img
        floorKey = key
        return img
    }

    private fun DrawScope.scene(
        game: Game,
        th: Arena,
        now: Double,
        art: ArenaArt,
        common: CommonArt,
        text: TextPainter,
    ) {
        for (f in game.flames) flame(f, now)
        for (y in 0 until ROWS) {
            for (x in 0 until COLS) {
                when (game.grid[y][x]) {
                    Cell.HARD -> hard(art, x, y, withShadow = !baked[y * COLS + x])
                    Cell.SOFT -> standing(sprites, halos, art.crate, x, y, Standing.CAISSE)
                }
            }
            drawGarlands(th, y, now, path)
            for (b in game.breaks) if (b.y == y) breaking(art, b.x, b.y, b.t.toFloat())
            for (p in game.pows) if (p.y == y) pow(p, now, common)
            for (b in game.bombs) if (b.y == y) bomb(b)
            for (p in game.players) if (floor(p.y).toInt() == y) heroes.draw(this, p, now, common, text)
        }
        for (f in game.falls) {
            val kf = min(1f, f.t.toFloat() / FALL_TIME)
            drawOval(
                Color.Black.copy(alpha = SHADOW_5),
                Offset((f.x + 0.5f) * T - T * 0.45f * kf, (f.y + 0.8f) * T - T * 0.15f * kf),
                Size(T * 0.9f * kf, T * 0.3f * kf),
            )
            if (!f.done) translate(0f, -(1 - kf) * T * FALL_HEIGHT) { hard(art, f.x, f.y, withShadow = true) }
        }
    }

    /** Bloc indestructible : borne de la clôture (celles du bas seulement, les autres sont dans le sol) ou pilier. */
    private fun DrawScope.hard(
        art: ArenaArt,
        x: Int,
        y: Int,
        withShadow: Boolean,
    ) {
        if (isRim(x, y)) {
            if (isPost(x, y) && y == ROWS - 1) standing(sprites, halos, art.post, x, y, Standing.BORNE)
        } else {
            standing(sprites, halos, art.pillar, x, y, Standing.PILIER, withShadow)
        }
    }

    private fun DrawScope.breaking(
        art: ArenaArt,
        x: Int,
        y: Int,
        t: Float,
    ) {
        val kb = t / BREAK_TIME
        val pivot = Offset((x + 0.5f) * T, (y + 1) * T)
        val alpha = (1 - kb).coerceIn(0f, 1f)
        if (alpha <= 0f) return
        scale(1 + kb * 0.4f, 1 - kb * 0.6f, pivot) {
            val r = art.crate.height.toFloat() / art.crate.width
            var w = Standing.CAISSE.w * T
            val h = min(Standing.CAISSE.max * T, w * r)
            w = h / r
            val px = (x + 0.5f) * T
            val foot = (y + 1) * T + T * 0.04f
            dropShadow(halos, px, foot - T * 0.06f, w * 0.95f)
            image(art.crate, px - w / 2, foot - h, w, h, alpha = alpha)
        }
    }

    /** Flamme d'explosion : trois couches qui vacillent, langues de feu, cœur blanc au centre. */
    private fun DrawScope.flame(
        f: Flame,
        now: Double,
    ) {
        val px = f.x * T
        val py = f.y * T
        val a = (f.t / Config.FLAME).toFloat().coerceIn(0f, 1f)
        val fl = 1 + 0.09f * sin(now * 38 + f.x * 3.1 + f.y * 5.3).toFloat()
        val w = T * (0.42f + 0.3f * a) * (1 + f.lvl * 0.08f) * fl
        val cols = if (f.lvl > 1) PINK_FLAME else FLAME_COLS
        val alpha = min(1f, a * 1.6f)
        for (i in 0 until 3) {
            val ww = w * (1 - i * 0.3f)
            val col = Color(cols[i])
            val blend = if (i > 0) BlendMode.Plus else BlendMode.SrcOver
            when (f.o) {
                Orient.CENTER -> {
                    drawCircle(col, ww * 0.66f, Offset(px + T / 2, py + T / 2), alpha = alpha, blendMode = blend)
                    drawRect(col, Offset(px, py + T / 2 - ww / 2), Size(T, ww), alpha = alpha, blendMode = blend)
                    drawRect(col, Offset(px + T / 2 - ww / 2, py), Size(ww, T), alpha = alpha, blendMode = blend)
                }
                Orient.HORIZONTAL ->
                    drawRoundRect(
                        col,
                        Offset(px - 1, py + T / 2 - ww / 2),
                        Size(T + 2, ww),
                        CornerRadius(ww / 2),
                        alpha = alpha,
                        blendMode = blend,
                    )
                Orient.VERTICAL ->
                    drawRoundRect(
                        col,
                        Offset(px + T / 2 - ww / 2, py - 1),
                        Size(ww, T + 2),
                        CornerRadius(ww / 2),
                        alpha = alpha,
                        blendMode = blend,
                    )
            }
        }
        // langues de feu qui montent (la chaleur monte vers le haut de l'écran)
        val tongue = Color(cols[1])
        for (kk in 0 until 2) {
            val ph = now * 9 + f.x * 1.7 + f.y * 2.3 + kk * 2.1
            val lx = px + T * (0.3f + 0.4f * kk) + sin(ph).toFloat() * 3
            val lh = T * (0.25f + 0.2f * abs(sin(ph * 0.7)).toFloat()) * a
            path.reset()
            path.moveTo(lx - 5, py + T / 2)
            path.quadraticTo(lx + sin(ph * 1.3).toFloat() * 6, py + T / 2 - lh * 1.2f, lx + 1, py + T / 2 - lh * 1.6f)
            path.quadraticTo(lx + 4, py + T / 2 - lh * 0.6f, lx + 5, py + T / 2)
            path.close()
            drawPath(path, tongue, alpha = (0.6f * a).coerceIn(0f, 1f), blendMode = BlendMode.Plus)
        }
        if (f.o == Orient.CENTER && a > CORE_FROM) {
            drawCircle(
                Color.White,
                T * 0.75f * a,
                Offset(px + T / 2, py + T / 2),
                alpha = ((a - CORE_FROM) * 2.5f).coerceIn(0f, 1f),
                blendMode = BlendMode.Plus,
            )
        }
    }

    private fun DrawScope.pow(
        p: Pow,
        now: Double,
        common: CommonArt,
    ) {
        val px = (p.x + 0.5f) * T
        val py = (p.y + 0.5f) * T + sin(now * 4 + p.x).toFloat() * 3
        val s = min(1f, p.t.toFloat() * 4)
        if (s <= 0f) return
        translate(px, py) {
            scale(s, s, Offset.Zero) {
                drawOval(Color.Black.copy(alpha = SHADOW_3), Offset(-T * 0.25f, T * 0.33f - T * 0.08f), Size(T * 0.5f, T * 0.16f))
                val rot = if (p.type == PowType.CURSE) sin(now * 5).toFloat() * CURSE_WOBBLE else 0f
                rotateRad(rot, Offset.Zero) {
                    image(sprites.get(common.bonus(p.type), T * 0.96f, T * 0.96f), -T * 0.48f, -T * 0.5f, T * 0.96f, T * 0.96f)
                }
            }
        }
    }

    private fun DrawScope.bomb(b: Bomb) {
        val px = (b.x + b.vx * b.off.toFloat() + 0.5f) * T
        val py = (b.y + b.vy * b.off.toFloat() + 0.5f) * T
        val u = (1 - b.t / Config.FUSE).toFloat()
        val pul = 1 + sin(b.age * (8 + u * 22)).toFloat() * 0.06f * (0.5f + u)
        val r = T * 0.33f * pul * (1 + b.lvl * 0.08f)
        drawOval(Color.Black.copy(alpha = SHADOW_4), Offset(px - r * 0.9f, py + T * 0.3f - r * 0.32f), Size(r * 1.8f, r * 0.64f))
        if (b.lvl > 0) {
            val g = Color(if (b.lvl > 1) BOMB_GLOW_PINK else BOMB_GLOW_GOLD)
            drawCircle(
                Brush.radialGradient(
                    0f to g,
                    INNER_GLOW to g,
                    1f to g.copy(alpha = 0f),
                    center = Offset(px, py),
                    radius = r * 1.9f,
                ),
                r * 1.9f,
                Offset(px, py),
                blendMode = BlendMode.Plus,
            )
        }
        val pink = b.lvl > 1
        drawCircle(
            Brush.radialGradient(
                listOf(Color(if (pink) BOMB_PINK_LIGHT else BOMB_LIGHT), Color(if (pink) BOMB_PINK_DARK else BOMB_DARK)),
                center = Offset(px - r * 0.35f, py - r * 0.4f),
                radius = r * 1.45f,
            ),
            r,
            Offset(px, py),
        )
        val ring = if (b.lvl > 0) Color(GOLD) else argb(b.owner.hero.col)
        drawOval(ring, Offset(px - r, py - r * 0.32f), Size(r * 2, r * 0.64f), style = Stroke(4f))
        if (u > FLASH_FROM && floor(b.age * FLASH_RATE).toInt() % 2 == 1) {
            drawCircle(Color.White.copy(alpha = FLASH_ALPHA), r, Offset(px, py))
        }
        path.reset()
        path.moveTo(px + r * 0.3f, py - r * 0.85f)
        path.quadraticTo(px + r * 0.6f, py - r * 1.3f, px + T * 0.16f, py - T * 0.36f)
        drawPath(path, Color(FUSE_COL), style = Stroke(3f))
        drawCircle(Color.White, 2.5f + deco.nextFloat() * 1.5f, Offset(px + T * 0.16f, py - T * 0.36f))
    }

    /** Lumières du moment : décor, héros, pétards, flammes, bonus. */
    private fun lightsOf(
        game: Game,
        th: Arena,
        now: Double,
    ): List<Light> {
        lights.clear()
        decorLights(th, game.grid, now, lights)
        val n = th.night
        for (p in game.players) {
            if (p.alive) {
                lights.add(
                    Light(
                        p.x.toFloat(),
                        p.y.toFloat() - 0.2f,
                        (if (n) 2.3f else 1.7f) + sin(now * 9 + p.id).toFloat() * 0.06f,
                        if (n) 1f else 0.7f,
                    ),
                )
            }
        }
        for (b in game.bombs) {
            val u = (1 - b.t / Config.FUSE).toFloat()
            val col = Color(if (b.lvl > 1) PINK else BOMB_LIGHT_COL)
            lights.add(
                Light(
                    b.x + b.vx * b.off.toFloat() + 0.5f,
                    b.y + b.vy * b.off.toFloat() + 0.5f,
                    1.3f + u * 0.6f,
                    0.9f,
                    col,
                    0.25f + u * 0.35f,
                ),
            )
        }
        for (f in game.flames) {
            val a = (f.t / Config.FLAME).toFloat().coerceIn(0f, 1f)
            val c = f.o == Orient.CENTER
            val col = Color(if (f.lvl > 1) PINK else FLAME_LIGHT)
            lights.add(Light(f.x + 0.5f, f.y + 0.5f, 1.6f + (if (c) 0.8f else 0f), 1f, col, 0.55f * a + (if (c) 0.4f * a else 0f)))
        }
        for (p in game.pows) lights.add(Light(p.x + 0.5f, p.y + 0.5f, 0.9f, 0.7f, Color(POW_LIGHT), 0.2f))
        return lights
    }

    private fun DrawScope.particles(game: Game) {
        for (q in game.parts) {
            val a = (1 - q.life / q.max).toFloat().coerceIn(0f, 1f)
            val col = argb(q.col)
            val x = q.x.toFloat() * T
            val y = q.y.toFloat() * T
            when (q.kind) {
                PartKind.SPARK, PartKind.BURST, PartKind.ROCKET ->
                    drawCircle(
                        col,
                        if (q.kind ==
                            PartKind.ROCKET
                        ) {
                            ROCKET_R
                        } else {
                            2 + a * 2.5f
                        },
                        Offset(x, y),
                        alpha = a,
                        blendMode = BlendMode.Plus,
                    )
                PartKind.CHIP, PartKind.CONFETTI ->
                    translate(x, y) {
                        rotateRad(q.r.toFloat(), Offset.Zero) {
                            drawRect(
                                col,
                                Offset(-3f, -2f),
                                Size(
                                    6f,
                                    if (q.kind ==
                                        PartKind.CHIP
                                    ) {
                                        4f
                                    } else {
                                        3f
                                    },
                                ),
                                alpha = a,
                                blendMode = BlendMode.Plus,
                            )
                        }
                    }
            }
        }
    }

    private fun DrawScope.floatTexts(
        game: Game,
        text: TextPainter,
    ) {
        for (t in game.texts) {
            val a = (1 - t.t / TEXT_LIFE).toFloat()
            val alpha = min(1f, a * 2).coerceIn(0f, 1f)
            if (alpha <= 0f) continue
            val label = text.texts.label(t.label)
            val yy = (t.y - t.t * TEXT_RISE).toFloat() * T
            text.floating(this, label, t.x.toFloat() * T, yy, argb(t.col), alpha)
        }
    }

    /** Compte à rebours et bandeaux (nom de l'arène, BOUM !, Éliminé), hors secousse. */
    private fun DrawScope.overlayTexts(
        game: Game,
        text: TextPainter,
    ) {
        if (game.mode == Mode.COUNTDOWN) {
            val n = ceil(game.cd).toInt()
            val fr = (game.cd - floor(game.cd)).toFloat()
            if (n > 0) text.big(this, n.toString(), 1.4f - fr * 0.4f, Color.White, 0f, 1f)
        }
        val b = game.banner ?: return
        if (game.mode == Mode.DEMO) return
        val label = text.texts.banner(b.label)
        val a = (b.t * 2).toFloat().coerceIn(0f, 1f)
        val s = if (b.label == BannerLabel.Boom) BOOM_SCALE else BANNER_SCALE
        text.big(this, label, s, Color(GOLD), if (game.mode == Mode.COUNTDOWN) -2.2f else 0f, a)
    }

    internal companion object {
        const val FPS = 60
        const val LOW_FPS = 38
        const val LOW_AFTER = 3.0
        const val GOVERNOR_MAX_DT = 0.2
        const val GOVERNOR_SMOOTH = 0.05
        const val MAX_DT = 0.05
        const val LIGHTS = 96
        const val NIGHTLESS_GLOW = 0.8f
        const val SLOW_ZOOM = 0.22f
        const val SLOW_ZOOM_RATE = 1.5
        const val FALL_TIME = 0.35f
        const val FALL_HEIGHT = 5f
        const val BREAK_TIME = 0.6f
        const val SHADOW_3 = 0.2f
        const val SHADOW_4 = 0.267f
        const val SHADOW_5 = 0.333f
        const val CURSE_WOBBLE = 0.15f
        const val CORE_FROM = 0.6f
        const val INNER_GLOW = 0.263f
        const val FLASH_FROM = 0.65f
        const val FLASH_RATE = 16
        const val FLASH_ALPHA = 0.333f
        const val ROCKET_R = 3.5f
        const val TEXT_LIFE = 1.3
        const val TEXT_RISE = 0.8
        const val BOOM_SCALE = 1.3f
        const val BANNER_SCALE = 0.55f
        const val GOLD = 0xFFFFC63A
        const val PINK = 0xFFFF4FC3
        const val FLAME_LIGHT = 0xFFFFA030
        const val BOMB_LIGHT_COL = 0xFFFFB03A
        const val POW_LIGHT = 0xFFFFE9A0
        const val BOMB_GLOW_PINK = 0xAAFF6AD5
        const val BOMB_GLOW_GOLD = 0x99FFC63A
        const val BOMB_LIGHT = 0xFF5A5FD6
        const val BOMB_DARK = 0xFF1D1F5C
        const val BOMB_PINK_LIGHT = 0xFFA26BFF
        const val BOMB_PINK_DARK = 0xFF3A106E
        const val FUSE_COL = 0xFFE8D2A0
        val FLAME_COLS = longArrayOf(0xFFFF4A2A, 0xFFFFC63A, 0xFFFFFBE0)
        val PINK_FLAME = longArrayOf(0xFFFF2FA8, 0xFFFFB0F0, 0xFFFFFFFF)
    }
}
