package dev.kevin.kevblast.data.save

import dev.kevin.kevblast.domain.model.MatchSettings
import dev.kevin.kevblast.domain.model.Profile
import dev.kevin.kevblast.domain.model.Stats
import dev.kevin.kit.save.Lenient
import dev.kevin.kit.save.SaveFormat
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

/**
 * Format de la sauvegarde : le même contenu que le jeu web (src/save.js, `kevblast.sauvegarde`),
 * dans l'enveloppe à somme de contrôle de kit:core. Les règles de validité sont celles du web :
 * un seul champ hors des bornes et toute la sauvegarde est refusée (le jeu repart de la copie de
 * secours, sinon des réglages par défaut). Toute évolution du format incrémente [version] et ajoute
 * une étape à [migrations].
 */
object ProfileFormat : SaveFormat<Profile> {
    const val KEY = "kevblast.sauvegarde"
    private const val MAX_COUNT = 1_000_000_000L

    override val version: Int = 1

    override val migrations: Map<Int, (JsonObject) -> JsonObject> = emptyMap()

    override fun default(): Profile = Profile()

    /** Valide comme `isValid()` du jeu web ; lève [IllegalArgumentException] sinon. */
    override fun sanitize(raw: JsonObject): Profile {
        require(Lenient.integer(raw["version"]) == version.toLong()) { "version" }
        val s = raw["settings"] as? JsonObject ?: throw IllegalArgumentException("réglages")
        val humans = intIn(s["humans"], 1, 2)
        val bots = intIn(s["bots"], 0, 3)
        val diff = intIn(s["diff"], 0, 2)
        val goal = Lenient.integer(s["goal"])?.toInt()?.takeIf { it in MatchSettings.GOALS } ?: throw IllegalArgumentException("goal")
        val h1 = intIn(s["h1"], 0, 3)
        val h2 = intIn(s["h2"], 0, 3)
        require(humans + bots in 2..4) { "joueurs" }
        val music = raw["music"] as? JsonPrimitive
        require(music != null && !music.isString && (music.content == "true" || music.content == "false")) { "musique" }
        val st = raw["stats"] as? JsonObject ?: throw IllegalArgumentException("palmarès")
        val matches = count(st["matches"])
        val rounds = count(st["rounds"])
        val titles = st["titles"] as? JsonArray ?: throw IllegalArgumentException("titres")
        require(titles.size == 4) { "titres" }
        return Profile(
            settings = MatchSettings(humans, bots, diff, goal, h1, h2),
            music = music.content == "true",
            stats = Stats(matches, rounds, titles.map(::count)),
        )
    }

    /** JSON identique à `JSON.stringify` du jeu web (mêmes clés, même ordre). */
    override fun encode(data: Profile): String =
        buildJsonObject {
            put("version", version)
            putJsonObject("settings") {
                put("humans", data.settings.humans)
                put("bots", data.settings.bots)
                put("diff", data.settings.diff)
                put("goal", data.settings.goal)
                put("h1", data.settings.h1)
                put("h2", data.settings.h2)
            }
            put("music", data.music)
            putJsonObject("stats") {
                put("matches", data.stats.matches)
                put("rounds", data.stats.rounds)
                put("titles", buildJsonArray { data.stats.titles.forEach { add(it) } })
            }
        }.toString()

    private fun intIn(
        e: JsonElement?,
        lo: Int,
        hi: Int,
    ): Int = Lenient.integer(e)?.takeIf { it in lo..hi }?.toInt() ?: throw IllegalArgumentException("entier hors bornes")

    private fun count(e: JsonElement?): Int =
        Lenient.integer(e)?.takeIf { it in 0..MAX_COUNT }?.toInt() ?: throw IllegalArgumentException("compteur")
}
