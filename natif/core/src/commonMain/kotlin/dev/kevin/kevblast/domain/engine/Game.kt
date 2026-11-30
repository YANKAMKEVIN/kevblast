package dev.kevin.kevblast.domain.engine

import dev.kevin.kevblast.domain.model.Caps
import dev.kevin.kevblast.domain.model.Config
import dev.kevin.kevblast.domain.model.Config.COLS
import dev.kevin.kevblast.domain.model.Config.ROWS
import dev.kevin.kevblast.domain.model.Hero
import dev.kevin.kevblast.domain.model.MatchSettings
import dev.kevin.kit.random.Mulberry32
import kotlin.math.floor

/**
 * Une partie de KEVBLAST, en temps réel : arène, joueurs, pétards, flammes, bonus, malédictions,
 * Finale, manches. Portage fidèle de src/rules.js et src/ai.js : avec la même graine et les mêmes
 * entrées, la partie est identique image par image à celle du jeu web (voir les tests de conformité).
 *
 * Le moteur ne connaît ni l'écran ni le son : l'interface lit son état et vide [drainEvents].
 */
class Game(
    seed: Long,
) {
    private val rng = Mulberry32(seed)

    internal fun rnd(): Double = rng.next()

    var mode: Mode = Mode.MENU
        internal set

    /** Pause demandée par le joueur (l'image suivante ne fait plus avancer la partie). */
    var paused: Boolean = false

    var grid: Array<IntArray> = Array(ROWS) { IntArray(COLS) }
        internal set

    internal val playerList = ArrayList<Player>()
    internal val bombList = ArrayList<Bomb>()
    internal val flameList = ArrayList<Flame>()
    internal val powList = ArrayList<Pow>()
    internal var partList = ArrayList<Particle>()
    internal var breakList = ArrayList<Break>()
    internal var fallList = ArrayList<Fall>()
    internal var textList = ArrayList<FloatText>()
    internal val sdQueue = ArrayDeque<Pos>()
    internal val events = ArrayList<GameEvent>()

    val players: List<Player> get() = playerList
    val bombs: List<Bomb> get() = bombList
    val flames: List<Flame> get() = flameList
    val pows: List<Pow> get() = powList
    val parts: List<Particle> get() = partList
    val breaks: List<Break> get() = breakList
    val falls: List<Fall> get() = fallList
    val texts: List<FloatText> get() = textList

    /** Temps restant avant la Finale (s). */
    var time: Double = Config.ROUND
        internal set

    /** Compte à rebours avant le départ (s). */
    var cd: Double = 0.0
        internal set
    internal var lastBeep = 4
    internal var endT = 0.0

    /** Secousse de l'écran (pixels de jeu). */
    var shake: Double = 0.0
        internal set

    /** Humains tous éliminés : les bots finissent la manche en accéléré. */
    var fastForward: Boolean = false
        internal set
    internal var fwT = 0.0

    /** Ralenti du dernier K.O. (s) et son point de mire (cases). */
    var slow: Double = 0.0
        internal set
    var focusX: Double = 0.0
        internal set
    var focusY: Double = 0.0
        internal set

    var arena: Int = 0
        internal set
    internal var sdT = 0.0
    internal var sdBuilt = false
    var round: Int = 0
        internal set
    var banner: Banner? = null
        internal set

    /** Réglages de la partie en cours. */
    var settings: MatchSettings = MatchSettings()
        internal set

    /** Une manche vient de finir : la suivante démarre après [Config.BETWEEN_ROUNDS] secondes. */
    var betweenRounds: Boolean = false
        internal set
    internal var betweenT = 0.0

    /** Le champion, une fois la partie gagnée. */
    var champion: Player? = null
        internal set

    val isFinale: Boolean get() = time <= 0

    /** Vide la file des événements (sons, vibrations, écrans) depuis le dernier appel. */
    fun drainEvents(): List<GameEvent> {
        if (events.isEmpty()) return emptyList()
        val out = events.toList()
        events.clear()
        return out
    }

    // ---------- requêtes sur la grille ----------

    fun cell(
        x: Int,
        y: Int,
    ): Int = if (x < 0 || y < 0 || x >= COLS || y >= ROWS) Cell.HARD else grid[y][x]

    fun bombAt(
        x: Int,
        y: Int,
    ): Bomb? = bombList.firstOrNull { it.x == x && it.y == y }

    fun powAt(
        x: Int,
        y: Int,
    ): Pow? = powList.firstOrNull { it.x == x && it.y == y }

    fun flameAt(
        x: Int,
        y: Int,
    ): Flame? = flameList.firstOrNull { it.x == x && it.y == y && it.t > 0 }

    fun blocked(
        x: Int,
        y: Int,
    ): Boolean = cell(x, y) != Cell.FLOOR || bombAt(x, y) != null

    // ---------- partie et manches ----------

    /** Lance une partie (démo : 4 bots qui jouent derrière le menu). */
    fun startMatch(
        demo: Boolean,
        matchSettings: MatchSettings = settings,
    ) {
        mode = if (demo) Mode.DEMO else Mode.COUNTDOWN
        val st = if (demo) MatchSettings.DEMO else matchSettings
        settings = st
        champion = null
        playerList.clear()
        val n = st.humans + st.bots
        val order = if (demo) mutableListOf(0, 1, 2, 3) else mutableListOf(st.h1).apply { if (st.humans > 1) add(st.h2) }
        for (h in 0 until 4) if (h !in order) order.add(h)
        for (i in 0 until n) playerList.add(Player(i, Hero.of(order[i]), if (i < st.humans) i else -1))
        round = 0
        arena = floor(rnd() * Config.ARENAS).toInt()
        startRound()
    }

    fun startRound() {
        round++
        arena = (arena + 1) % Config.ARENAS
        textList = ArrayList()
        slow = 0.0
        grid = Rules.genMap(arena, ::rnd)
        bombList.clear()
        flameList.clear()
        powList.clear()
        partList = ArrayList()
        breakList = ArrayList()
        fallList = ArrayList()
        time = Config.ROUND
        fastForward = false
        sdQueue.clear()
        sdT = 0.0
        endT = 0.0
        betweenRounds = false
        playerList.forEachIndexed { i, p -> resetForRound(p, i) }
        banner = Banner(BannerLabel.ArenaName(arena), ARENA_BANNER)
        if (mode != Mode.DEMO) {
            mode = Mode.COUNTDOWN
            cd = COUNTDOWN
            lastBeep = 4
        }
    }

    private fun resetForRound(
        p: Player,
        i: Int,
    ) {
        val (sx, sy) = Config.SPAWN[i]
        p.x = sx + 0.5
        p.y = sy + 0.5
        p.alive = true
        p.speed = if (p.hero == Hero.NOVA) Caps.TURBO_SPEED else Caps.BASE_SPEED
        p.bombs = if (p.hero == Hero.PIP) 2 else 1
        p.range = if (p.hero == Hero.KEV) 3 else 2
        p.shield = p.hero == Hero.MOX
        p.inv = 0.0
        p.charge = -1.0
        p.active = 0
        p.deadT = 0.0
        p.input = null
        p.dir = Facing(0, 1)
        p.kick = false
        p.curse = null
        p.curseCd = 0.0
        p.moving = false
        p.ai = Brain()
    }

    /** Fin de manche : le gagnant marque une étoile ; la partie s'arrête à l'objectif. */
    internal fun endRound(w: Player?) {
        if (mode == Mode.DEMO) {
            startRound()
            return
        }
        mode = Mode.ROUND_END
        if (w != null) w.wins++
        val champ = playerList.firstOrNull { it.wins >= settings.goal }
        if (champ != null) {
            mode = Mode.OVER
            events.add(GameEvent.Win)
            crown(champ)
            return
        }
        events.add(GameEvent.RoundOver(w?.id))
        betweenRounds = true
        betweenT = 0.0
    }

    /** Écran du champion : pluie de confettis, puis feu d'artifice (voir [updateEffects]). */
    private fun crown(c: Player) {
        champion = c
        events.add(GameEvent.Champion(c.id))
        mode = Mode.OVER
        repeat(CHAMPION_CONFETTI) { part(COLS / 2.0, ROWS / 2.0, PartKind.CONFETTI) }
    }

    // ---------- boucle ----------

    /**
     * Une image du jeu (main.js) : ralenti après un K.O., accéléré ×3 quand les humains sont tous
     * éliminés, puis la manche suivante après le délai de l'écran de fin de manche.
     */
    fun step(dt: Double) {
        var d = dt
        if (slow > 0) {
            slow -= d
            d *= SLOW_MOTION
        }
        if (paused) return
        update(d)
        if (mode == Mode.PLAY && settings.humans > 0 && playerList.none { it.isHuman && it.alive }) {
            if (!fastForward) {
                fastForward = true
                banner = Banner(BannerLabel.Eliminated, ELIMINATED_BANNER)
            }
            update(d)
            update(d)
        }
        if (betweenRounds) {
            betweenT += dt
            if (betweenT >= Config.BETWEEN_ROUNDS) {
                betweenRounds = false
                if (mode == Mode.ROUND_END) startRound()
            }
        }
    }

    /** Fait avancer la partie de `dt` secondes (rules.js update). */
    fun update(dt: Double) {
        updateEffects(dt)
        updateBreaks(dt)
        if (mode == Mode.COUNTDOWN) {
            updateCountdown(dt)
            return
        }
        if (mode != Mode.PLAY && mode != Mode.DEMO && mode != Mode.ROUND_END) return
        time -= dt
        updateFinale(dt)
        updateBombs(dt)
        for (f in flameList) f.t -= dt
        flameList.removeAll { it.t <= 0 }
        for (pw in powList) {
            pw.t += dt
            if (flameAt(pw.x, pw.y) != null && pw.t > POW_FLAME_GRACE) {
                powList.remove(pw)
                break
            }
        }
        for (p in playerList) updatePlayer(p, dt)
        val alive = playerList.filter { it.alive }
        if ((mode == Mode.PLAY || mode == Mode.DEMO) && alive.size <= 1) {
            endT += dt
            if (endT > END_DELAY) endRound(alive.firstOrNull())
        }
    }

    private fun updateCountdown(dt: Double) {
        cd -= dt
        val n = kotlin.math.ceil(cd).toInt()
        if (n < lastBeep && n > 0) {
            lastBeep = n
            events.add(GameEvent.Beep(false))
        }
        if (cd <= 0) {
            mode = Mode.PLAY
            events.add(GameEvent.Beep(true))
            banner = Banner(BannerLabel.Boom, BOOM_BANNER)
        }
    }

    /** Caisses qui sautent : à la fin de l'animation, tirage d'un bonus. */
    private fun updateBreaks(dt: Double) {
        for (b in breakList) b.t += dt
        val keep = ArrayList<Break>(breakList.size)
        for (b in breakList) {
            if (b.t < BREAK_TIME) {
                keep.add(b)
                continue
            }
            if (rnd() < Config.POW_CHANCE) {
                val type = Rules.drawPow(rnd())
                if (grid[b.y][b.x] == Cell.FLOOR && bombAt(b.x, b.y) == null) powList.add(Pow(b.x, b.y, type, 0.0))
            }
        }
        breakList = keep
    }

    /** La Finale : après le temps réglementaire, des blocs tombent en spirale. */
    private fun updateFinale(dt: Double) {
        if (time <= 0) {
            sdT -= dt
            if (sdQueue.isEmpty() && !sdBuilt) {
                sdBuilt = true
                sdQueue.addAll(Rules.spiral(grid))
            }
            if (sdT <= 0 && sdQueue.isNotEmpty()) {
                sdT = FALL_INTERVAL
                val c = sdQueue.removeFirst()
                fallList.add(Fall(c.x, c.y, 0.0))
            }
        } else {
            sdBuilt = false
        }
        for (f in fallList) {
            f.t += dt
            if (f.t >= FALL_LAND && !f.done) land(f)
        }
        fallList.removeAll { it.t >= FALL_DONE }
    }

    private fun land(f: Fall) {
        f.done = true
        grid[f.y][f.x] = Cell.HARD
        events.add(GameEvent.Slam)
        shake += 2
        bombAt(f.x, f.y)?.let { b ->
            bombList.remove(b)
            b.owner.active = maxOf(0, b.owner.active - 1)
        }
        powAt(f.x, f.y)?.let { powList.remove(it) }
        for (p in playerList) {
            if (p.alive && p.cellX == f.x && p.cellY == f.y) {
                p.inv = 0.0
                p.shield = false
                kill(p)
            }
        }
        repeat(8) { part(f.x + 0.5, f.y + 0.9, PartKind.CHIP, FINALE_CHIP) }
    }

    private fun updateBombs(dt: Double) {
        for (b in bombList) {
            if (b.vx != 0 || b.vy != 0) slide(b, dt)
            b.t -= dt
            b.age += dt
            if (rnd() < 0.5) {
                partList.add(
                    Particle(
                        b.x + b.vx * b.off + 0.5 + 0.16,
                        b.y + b.vy * b.off + 0.5 - 0.36,
                        (rnd() - 0.5) * 2,
                        -1 - rnd() * 2,
                        0.0,
                        0.25,
                        FUSE_SPARK,
                        PartKind.SPARK,
                        0.0,
                    ),
                )
            }
        }
        for (b in bombList.toList()) if (b.t <= 0) explode(b)
    }

    /** Pétard qui glisse après un coup de pied, jusqu'au premier obstacle. */
    private fun slide(
        b: Bomb,
        dt: Double,
    ) {
        if (b.off == 0.0) {
            val nx = b.x + b.vx
            val ny = b.y + b.vy
            val stop =
                cell(nx, ny) != Cell.FLOOR || bombAt(nx, ny) != null || powAt(nx, ny) != null ||
                    playerList.any { it.alive && it.cellX == nx && it.cellY == ny }
            if (stop) {
                b.vx = 0
                b.vy = 0
            }
        }
        if (b.vx != 0 || b.vy != 0) {
            b.off += KICK_SPEED * dt
            if (b.off >= 1) {
                b.x += b.vx
                b.y += b.vy
                b.off = 0.0
                if (flameAt(b.x, b.y) != null) b.t = minOf(b.t, KICKED_INTO_FLAME)
            }
        }
    }

    companion object {
        const val SLOW_MOTION = 0.3
        const val END_DELAY = 1.3
        const val COUNTDOWN = 3.2
        const val ARENA_BANNER = 2.2
        const val BOOM_BANNER = 0.8
        const val ELIMINATED_BANNER = 1.6
        const val BREAK_TIME = 0.6
        const val FALL_INTERVAL = 0.2
        const val FALL_LAND = 0.35
        const val FALL_DONE = 0.6
        const val KICK_SPEED = 9.0
        const val KICKED_INTO_FLAME = 0.05
        const val POW_FLAME_GRACE = 0.1
        const val CHAMPION_CONFETTI = 80
        const val FINALE_CHIP = 0xFF2F8A80
        const val FUSE_SPARK = 0xFFFFE27A
    }
}

/** Accès en lecture aux compteurs internes du moteur (tests de conformité, diagnostic). */
class GameInternals(
    private val g: Game,
) {
    val lastBeep: Int get() = g.lastBeep
    val endT: Double get() = g.endT
    val fwT: Double get() = g.fwT
    val sdQueueSize: Int get() = g.sdQueue.size
    val sdT: Double get() = g.sdT
    val sdBuilt: Boolean get() = g.sdBuilt
}
