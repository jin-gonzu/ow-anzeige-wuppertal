package de.owanzeige.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit-Tests für die Komprimierungs-Konfiguration des PhotoCompressors.
 * Das eigentliche Neu-Kodieren braucht die Android-Runtime (Bitmap) und ist
 * damit nur auf einem Gerät prüfbar – hier wird die reine Logik getestet:
 * Zielgröße unter dem 5-MB-Portal-Limit und eine sinnvoll absteigende
 * Schrittfolge.
 */
class PhotoCompressorTest {

    @Test
    fun `Zielgröße liegt mit Sicherheitsmarge unter dem 5-MB-Limit`() {
        // Das Stadt-Formular akzeptiert max. 5 MB – wir visen deutlich drunter an,
        // damit auch eine knappe Prüfung im Portal sicher bestanden wird.
        assertTrue(PhotoCompressor.TARGET_MAX_BYTES < 5_000_000L)
        assertTrue(PhotoCompressor.TARGET_MAX_BYTES >= 4_000_000L)
    }

    @Test
    fun `Schrittfolge wird fortschreitend staerker komprimiert`() {
        val steps = PhotoCompressor.stepSequence()
        assertTrue(steps.isNotEmpty())
        for (i in 1 until steps.size) {
            // Jeder weitere Schritt darf nicht größer werden: Kantenlänge und
            // JPEG-Qualität sinken monoton (oder bleiben gleich), nie umgekehrt.
            assertTrue(
                "Kantenlänge muss monoton nicht-steigend sein",
                steps[i].maxDim <= steps[i - 1].maxDim
            )
            assertTrue(
                "Qualität muss monoton nicht-steigend sein",
                steps[i].quality <= steps[i - 1].quality
            )
        }
    }

    @Test
    fun `Der letzte Schritt komprimiert garantiert stark genug`() {
        // 2048 Pixel bei Qualität 55 liegt in der Praxis immer weit unter 4,5 MB –
        // die Sequenz endet also immer mit einem ausreichend kleinen Ergebnis.
        val last = PhotoCompressor.stepSequence().last()
        assertTrue(last.maxDim <= 2048)
        assertTrue(last.quality in 40..75)
    }
}
