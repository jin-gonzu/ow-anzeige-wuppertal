package de.owanzeige.app.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import java.io.File

/**
 * Komprimiert Tat-Fotos so, dass sie später über das Stadt-Formular hochgeladen
 * werden können: Das Formular akzeptiert nur Bilder unter 5 MB, moderne
 * Smartphone-Kameras erzeugen aber ohne Weiteres 6–12 MB pro Foto.
 *
 * Vorgehen (nur wenn die Datei größer als das Limit ist):
 *  1. Bild dekodieren, dabei auf [Step.maxDim] Pixel maximale Kantenlänge
 *     verkleinern (inSampleSize – speicherschonend).
 *  2. Die EXIF-Orientierung auf das Bitmap anwenden, damit die komprimierte
 *     Datei auch ohne EXIF-Metadaten richtig herum angezeigt wird.
 *  3. Als JPEG mit [Step.quality] in eine temporäre Datei schreiben.
 *  4. Ist die temporäre Datei klein genug, ersetzt sie das Original.
 *     Sonst: nächstkleinerer Schritt aus [stepSequence] (kleiner/hoher
 *     Qualitätsverlust), bis das Limit erreicht ist.
 *
 * Wichtig für die Aufrufreihenfolge: Beim Neu-Kodieren gehen die EXIF-Metadaten
 * (GPS, Aufnahmezeit) verloren. Wer sie braucht (PhotoMetadata), muss sie vorher
 * aus der Originaldatei lesen.
 */
object PhotoCompressor {

    /**
     * Maximale Zielgröße in Bytes. Bewusst unter 5.000.000 (5 MB) mit
     * Sicherheitsmarge, damit auch eine knappe Größenprüfung im Portal
     * sicher bestanden wird.
     */
    const val TARGET_MAX_BYTES: Long = 4_500_000L

    /** Ein Komprimierungsschritt: maximale Kantenlänge in Pixeln + JPEG-Qualität. */
    data class Step(val maxDim: Int, val quality: Int)

    /**
     * Die Komprimierungsschritte in ausprobiertender Reihenfolge: von fast
     * verlustfrei (groß + hohe Qualität) bis stark komprimiert. Ein
     * 2048-Pixel-JPEG mit Qualität 55 liegt praktisch immer weit unter 4,5 MB,
     * die Sequenz endet also immer mit einem ausreichend kleinen Ergebnis.
     */
    fun stepSequence(): List<Step> = listOf(
        Step(4096, 85),
        Step(4096, 70),
        Step(3072, 70),
        Step(2560, 60),
        Step(2048, 55)
    )

    /**
     * Stuft eine Datei schrittweise ab, bis sie [maxBytes] nicht mehr
     * überschreitet. Dateien unter dem Limit werden unverändert gelassen.
     * Tritt ein Fehler auf, bleibt das Original erhalten.
     *
     * @param file     Foto-Datei (wird bei Erfolg inplace ersetzt)
     * @param maxBytes Zielgröße in Bytes (Standard: ~4,5 MB)
     * @return true, wenn die Datei neu geschrieben wurde; false, wenn keine
     *         Komprimierung nötig war oder ein Fehler auftrat
     */
    fun ensureUnderLimit(file: File, maxBytes: Long = TARGET_MAX_BYTES): Boolean {
        if (!file.exists() || file.length() <= maxBytes) return false
        var lastTemp: File? = null
        try {
            for (step in stepSequence()) {
                val temp = File(file.parentFile, "${file.name}.tmp")
                val bitmap = decodeScaledBitmap(file, step.maxDim) ?: continue
                val rotated = applyExifOrientation(file, bitmap)
                // use: Bitmap.compress schließt den Stream NICHT selbst – ohne
                // use würde bei jedem Komprimierungsschritt ein File-Descriptor
                // bis zur nächsten Garbage Collection offen bleiben.
                temp.outputStream().use { out ->
                    rotated.compress(Bitmap.CompressFormat.JPEG, step.quality, out)
                }
                if (rotated !== bitmap) bitmap.recycle()
                rotated.recycle()
                if (temp.length() in 1..maxBytes) {
                    // Erfolg: temporäre Datei übernimmt den Platz des Originals.
                    lastTemp = null // nicht aufräumen
                    if (!temp.renameTo(file)) {
                        // Umbenennen schlug fehl (z. B. Sperrung) → Inhalt kopieren.
                        file.outputStream().use { out -> temp.inputStream().use { it.copyTo(out) } }
                        temp.delete()
                    }
                    return true
                }
                lastTemp?.delete()
                lastTemp = temp
            }
        } catch (e: Exception) {
            // Fehler (dekodieren/schreiben) → Original bleibt unangetastet.
        } finally {
            lastTemp?.delete()
        }
        return false
    }

    /**
     * Dekodiert eine Bilddatei so, dass die längste Seite max. [maxDim] Pixel
     * hat (inSampleSize-Verkleinerung – verhindert Out-of-Memory bei
     * Kamera-Fotos mit mehreren tausend Pixeln Kantenlänge).
     */
    fun decodeScaledBitmap(file: File, maxDim: Int): Bitmap? {
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
            sample *= 2
        }
        return BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample }
        )
    }

    /**
     * Dreht das Bitmap entsprechend der EXIF-Orientierung der Originaldatei.
     * Grund: Nach dem Neu-Kodieren fehlen die EXIF-Tags, und eine eventuelle
     * Kamera-Rotation müsste sonst die Vorschau verkehrt herum zeigen.
     *
     * @param file    Originaldatei, aus der die EXIF-Orientierung gelesen wird
     * @param bitmap  dekodiertes Bitmap
     * @return korrekt orientiertes Bitmap (ggf. ein neues Objekt)
     */
    private fun applyExifOrientation(file: File, bitmap: Bitmap): Bitmap {
        val orientation = try {
            ExifInterface(file).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } catch (e: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
