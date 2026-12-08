package de.owanzeige.app.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File

/**
 * Schätzt die Fahrzeugfarbe aus den Pixeln eines Tat-Fotos.
 *
 * Hintergrund: Die Farbe steht auf einem Fahrzeugfoto praktisch nie als Text
 * darauf – die OCR kann sie daher nicht erkennen. Deshalb wird hier die Farbe
 * aus den Pixeln des Bildes geschätzt (rein lokal auf dem Gerät, das Foto
 * verlässt das Gerät nicht).
 *
 * Vorgehen:
 *  1. Foto speicherschonend klein dekodieren (max. [DECODE_MAX_DIM] Pixel Kante).
 *  2. Ein Pixelraster über das Bild legen und jedes Raster-Pixel einer
 *     Farbklasse zuordnen (HSV-Heuristik, siehe [classifyPixel]). Pixel aus
 *     der Bildmitte zählen stärker, weil dort typischerweise das Fahrzeug
 *     steht und am Rand Straßen/Häuser/Sky das Ergebnis verfälschen.
 *  3. Die häufigste Klasse gewinnt, sofern sie einen Mindestanteil erreicht.
 *
 * Das Ergebnis ist best-effort: Es wird als Vorschlag ins Feld „Farbe"
 * übernommen und muss wie alle OCR-Felder vom Nutzer geprüft werden.
 */
object VehicleColorEstimator {

    /** Maximale Kantenlänge beim Dekodieren – für die Farbschätzung reichen kleine Bilder. */
    private const val DECODE_MAX_DIM = 128

    /** Rasterabstand: jeder n-te Pixel wird ausgewertet. */
    private const val SAMPLE_STEP = 4

    /** Anteil der Bildmitte (0.5 = innere Hälfte), die stärker gewichtet wird. */
    private const val CENTER_FRACTION = 0.5

    /** Zusatzgewicht für Pixel innerhalb der Bildmitte. */
    private const val CENTER_WEIGHT = 3

    /** Mindestanteil der gewichteten Samples, damit eine Farbe überhaupt gemeldet wird. */
    private const val MIN_SHARE = 0.2

    /**
     * Schätzt die dominante Farbe aus einer Bilddatei.
     *
     * @param file Foto-Datei im app-privaten Dauerspeicher
     * @return deutscher Farbname (z. B. „rot") oder null, wenn keine sinnvolle
     *         Mehrheit erkannt wurde oder die Datei nicht lesbar ist
     */
    fun estimateFromFile(file: File): String? {
        val bitmap = decodeSmall(file) ?: return null
        val result = estimateFromBitmap(bitmap)
        bitmap.recycle()
        return result
    }

    /**
     * Schätzt die dominante Farbe aus einem (kleinen) Bitmap.
     * Paketintern öffentlich, damit die Sampling-Logik testbar bleibt.
     *
     * @param bitmap bereits dekodiertes Bild (muss nicht skaliert sein)
     * @return deutscher Farbname oder null
     */
    internal fun estimateFromBitmap(bitmap: Bitmap): String? {
        val width = bitmap.width
        val height = bitmap.height
        val centerX = width / 2.0
        val centerY = height / 2.0
        val halfW = width * CENTER_FRACTION / 2.0
        val halfH = height * CENTER_FRACTION / 2.0

        val counts = HashMap<String, Int>()
        var total = 0
        var y = SAMPLE_STEP / 2
        while (y < height) {
            var x = SAMPLE_STEP / 2
            while (x < width) {
                val name = classifyPixel(bitmap.getPixel(x, y))
                if (name != null) {
                    // Bildmitte stärker gewichten: Dort steht meist das Fahrzeug,
                    // am Rand stören Umgebung (Straße, Häuser, Himmel).
                    val inCenter = Math.abs(x - centerX) <= halfW && Math.abs(y - centerY) <= halfH
                    val weight = if (inCenter) CENTER_WEIGHT else 1
                    counts.merge(name, weight, Int::plus)
                    total += weight
                }
                x += SAMPLE_STEP
            }
            y += SAMPLE_STEP
        }
        if (total == 0) return null
        val (name, count) = counts.maxByOrNull { it.value } ?: return null
        return if (count.toDouble() / total >= MIN_SHARE) name else null
    }

    /**
     * Ordnet einen einzelnen Pixel einer Farbklasse zu. Rein rechnerisch
     * (eigene HSV-Umrechnung, kein android.graphics nötig) und deshalb
     * direkt im JVM-Unit-Test prüfbar.
     *
     * @param rgb Pixel als ARGB-Wert (Alphakanal wird ignoriert)
     * @return deutscher Farbname oder null (Pixel zu dunkel/hell für eine Aussage)
     */
    fun classifyPixel(rgb: Int): String? {
        val r = (rgb shr 16) and 0xFF
        val g = (rgb shr 8) and 0xFF
        val b = rgb and 0xFF
        return classifyRgb(r, g, b)
    }

    /**
     * HSV-Heuristik: wandelt RGB in Farbton (H), Sättigung (S) und Helligkeit
     * (V) um und leitet daraus den deutschen Farbnamen ab.
     *
     * Die Grenzwerte sind bewusst grob gewählt: Es genügt, die richtige Gruppe
     * zu treffen (z. B. „rot" statt „silberrot") – der Nutzer korrigiert Feinheiten.
     *
     * @param r Rot-Anteil 0..255
     * @param g Grün-Anteil 0..255
     * @param b Blau-Anteil 0..255
     * @return deutscher Farbname oder null (nicht klassifizierbar)
     */
    fun classifyRgb(r: Int, g: Int, b: Int): String? {
        val rf = r / 255.0
        val gf = g / 255.0
        val bf = b / 255.0
        val max = maxOf(rf, gf, bf)
        val min = minOf(rf, gf, bf)
        val v = max
        val s = if (max == 0.0) 0.0 else (max - min) / max
        val h = rgbToHue(rf, gf, bf, max, min)

        // Fast schwarz: kein Farbstich erkennbar.
        if (v < 0.14) return "schwarz"

        // Entsatte Töne: Helligkeit entscheidet zwischen weiß/silber/grau.
        if (s < 0.14) {
            return when {
                v > 0.88 -> "weiß"
                v > 0.6 -> "silber"
                else -> "grau"
            }
        }

        // Farbton-Bereiche in Grad auf dem HSV-Kreis (0 = rot).
        return when {
            h < 15 || h >= 345 -> if (v < 0.35) "bordeaux" else "rot"
            h < 40 -> if (v < 0.5) "braun" else "orange"
            h < 70 -> when {
                v > 0.75 && s < 0.45 -> "beige"
                v > 0.8 && s < 0.6 -> "gold"
                else -> "gelb"
            }
            h < 170 -> "grün"
            h < 260 -> "blau"
            h < 300 -> "violett"
            else -> "lila"
        }
    }

    /**
     * Farbton (Hue) in Grad 0..360 aus normierten RGB-Werten.
     * Eigene Umrechnung statt android.graphics.Color.RGBToHSV, damit die Logik
     * auch in JVM-Unit-Tests (ohne Android-Runtime) läuft.
     */
    private fun rgbToHue(r: Double, g: Double, b: Double, max: Double, min: Double): Double {
        val delta = max - min
        if (delta == 0.0) return 0.0
        val h = when (max) {
            r -> 60.0 * (((g - b) / delta) % 6.0)
            g -> 60.0 * (((b - r) / delta) + 2.0)
            else -> 60.0 * (((r - g) / delta) + 4.0)
        }
        return if (h < 0) h + 360.0 else h
    }

    /** Dekodiert die Datei klein skaliert (inSampleSize) – reicht für die Farbschätzung. */
    private fun decodeSmall(file: File): Bitmap? {
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        while (bounds.outWidth / sample > DECODE_MAX_DIM || bounds.outHeight / sample > DECODE_MAX_DIM) {
            sample *= 2
        }
        return BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample }
        )
    }
}
