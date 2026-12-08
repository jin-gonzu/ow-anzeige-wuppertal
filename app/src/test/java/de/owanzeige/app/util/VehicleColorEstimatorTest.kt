package de.owanzeige.app.util

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit-Tests für die HSV-Farbheuristik des VehicleColorEstimators.
 * Die getestete Logik (RGB → deutscher Farbname) ist bewusst rein rechnerisch
 * gehalten, damit sie ohne Android-Runtime (Bitmaps) auf der JVM prüfbar ist.
 */
class VehicleColorEstimatorTest {

    @Test
    fun `klassische Fahrzeugfarben werden korrekt erkannt`() {
        assertEquals("rot", VehicleColorEstimator.classifyRgb(200, 30, 30))
        assertEquals("blau", VehicleColorEstimator.classifyRgb(30, 60, 200))
        assertEquals("grün", VehicleColorEstimator.classifyRgb(30, 180, 60))
        assertEquals("gelb", VehicleColorEstimator.classifyRgb(250, 220, 60))
        assertEquals("orange", VehicleColorEstimator.classifyRgb(240, 130, 30))
    }

    @Test
    fun `entsattete und extreme Helligkeiten werden korrekt erkannt`() {
        assertEquals("schwarz", VehicleColorEstimator.classifyRgb(10, 10, 10))
        assertEquals("weiß", VehicleColorEstimator.classifyRgb(250, 250, 250))
        assertEquals("grau", VehicleColorEstimator.classifyRgb(128, 128, 128))
        assertEquals("silber", VehicleColorEstimator.classifyRgb(200, 200, 205))
    }

    @Test
    fun `Sonderfaelle werden der richtigen Farbgruppe zugeordnet`() {
        // Dunkles Rot → bordeaux, helles gedecktes Rot → rot.
        assertEquals("bordeaux", VehicleColorEstimator.classifyRgb(80, 10, 20))
        assertEquals("rot", VehicleColorEstimator.classifyRgb(128, 20, 30))
        // Dunkles Orange-Braun → braun.
        assertEquals("braun", VehicleColorEstimator.classifyRgb(110, 70, 40))
        // Helles entsättigtes Gelb → beige.
        assertEquals("beige", VehicleColorEstimator.classifyRgb(235, 225, 200))
        // Blau-violett → violett.
        assertEquals("violett", VehicleColorEstimator.classifyRgb(130, 40, 180))
    }

    @Test
    fun `classifyPixel ignoriert den Alphakanal`() {
        // Gleicher RGB-Wert mit unterschiedlichem Alpha muss gleich klassifizieren.
        val withAlpha = (0xFF shl 24) or (200 shl 16) or (30 shl 8) or 30
        val noAlpha = (200 shl 16) or (30 shl 8) or 30
        assertEquals(
            VehicleColorEstimator.classifyPixel(noAlpha),
            VehicleColorEstimator.classifyPixel(withAlpha)
        )
        assertEquals("rot", VehicleColorEstimator.classifyPixel(withAlpha))
    }
}
