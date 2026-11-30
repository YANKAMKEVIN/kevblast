package dev.kevin.kevblast.conformance

import dev.kevin.kevblast.data.save.ProfileFormat
import dev.kevin.kevblast.domain.model.Profile
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.save.VersionedSave
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** La sauvegarde native accepte et refuse exactement ce que refuse le jeu web, avec le même contenu. */
class SaveConformanceTest {
    private val fixture = Fixtures.load("sauvegarde")
    private val save = VersionedSave(MemoryStore(), ProfileFormat, ProfileFormat.KEY)

    @Test
    fun `cle, version et reglages par defaut identiques au jeu web, octet pour octet`() {
        assertEquals(fixture["key"].s, ProfileFormat.KEY)
        assertEquals(fixture["version"].i, ProfileFormat.version)
        assertEquals(fixture["defaults"].s, ProfileFormat.encode(Profile()))
    }

    @Test
    fun `chaque sauvegarde est acceptee ou refusee comme sur le web`() {
        for (c in fixture["cases"].arr) {
            val text = c["text"].s
            val got = save.decode(VersionedSave.envelope(text))
            if (c["ok"].b) {
                assertNotNull(got, "refusée à tort : $text")
                val web = save.decode(VersionedSave.envelope(c["value"].s))
                assertEquals(web, got)
                if (!text.contains("extra")) assertEquals(text, ProfileFormat.encode(got))
            } else {
                assertNull(got, "acceptée à tort : $text")
            }
        }
    }
}
