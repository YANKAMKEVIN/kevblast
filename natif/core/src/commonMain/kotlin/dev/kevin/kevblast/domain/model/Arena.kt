package dev.kevin.kevblast.domain.model

/** Guirlandes de la clôture. */
enum class GarlandKind { FANIONS, LAMPIONS, AMPOULES }

/** Ambiance animée d'une arène (purement décorative). */
enum class Ambience { CONFETTI, PETALES, BRAISES, LANTERNES, NEIGE }

/**
 * Les arènes du « Grand Festival » : chaque arène est un lieu de la fête à une heure de la nuit.
 * - `id` : suffixe des visuels peints (sol, pilier, caisse, borne, fond) ;
 * - `dark` (0 à 1) et `shade` : obscurité ambiante et sa teinte, percée par les lumières ;
 * - `glow` : couleur des lanternes ; `lamps` : les piliers portent une lanterne allumée ;
 * - `night` : nuit noire, la visibilité devient un enjeu de jeu.
 */
@Suppress("LongParameterList") // Table de données recopiée de src/config.js, un champ par réglage.
enum class Arena(
    val id: String,
    val floor: List<Long>,
    val dark: Float,
    val shade: Long,
    val glow: Long,
    val lamps: Boolean,
    val garland: GarlandKind,
    val garlandCols: List<Long>,
    val ambience: Ambience,
    val sky: List<Long>,
    val night: Boolean = false,
) {
    MARCHE(
        "marche",
        listOf(0xFFF3D7A0, 0xFFECCA8A, 0xFFD9AE6A),
        0.2f,
        0xFF3A1238,
        0xFFFFB347,
        true,
        GarlandKind.FANIONS,
        listOf(0xFFFF5A3C, 0xFFFFF1D6, 0xFFFFC02E, 0xFF14B8A6),
        Ambience.CONFETTI,
        listOf(0xFFFF9A5A, 0xFF6A2A6E),
    ),
    JARDIN(
        "jardin",
        listOf(0xFFCFE3B0, 0xFFC2D99C, 0xFF9FBF78),
        0.4f,
        0xFF0B1640,
        0xFFFFD27A,
        true,
        GarlandKind.LAMPIONS,
        listOf(0xFFFFD27A, 0xFFFFB0A0, 0xFFFFF1D6),
        Ambience.PETALES,
        listOf(0xFF3A5AA8, 0xFF0B1640),
    ),
    QUAI(
        "quai",
        listOf(0xFFF0C9B4, 0xFFE7B79E, 0xFFCF9577),
        0.52f,
        0xFF03122A,
        0xFFFFC46A,
        false,
        GarlandKind.AMPOULES,
        listOf(0xFFFFE27A, 0xFF9FF6FF, 0xFFFF8A5A),
        Ambience.BRAISES,
        listOf(0xFF123A6A, 0xFF03122A),
    ),
    LANTERNES(
        "lanternes",
        listOf(0xFF3A4F78, 0xFF32466C, 0x66223050),
        0.74f,
        0xFF060A1E,
        0xFFFF7A3A,
        true,
        GarlandKind.LAMPIONS,
        listOf(0xFFFF3B2F, 0xFFFFB020, 0xFFFF3B2F),
        Ambience.LANTERNES,
        listOf(0xFF2A1450, 0xFF060A1E),
        night = true,
    ),
    LAC(
        "lac",
        listOf(0xFFE8F6FF, 0xFFD6EDFB, 0xFFA8CFE6),
        0.42f,
        0xFF0A1446,
        0xFFFFD98A,
        true,
        GarlandKind.AMPOULES,
        listOf(0xFFFFD98A, 0xFF9FF6FF, 0xFFC9B8FF),
        Ambience.NEIGE,
        listOf(0xFF1A6A7A, 0xFF0A1446),
    ),
}
