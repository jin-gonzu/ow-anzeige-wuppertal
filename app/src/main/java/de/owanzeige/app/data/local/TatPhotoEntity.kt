package de.owanzeige.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Ein Foto eines Vorgangs (Kategorie). Ein Vorgang kann mehrere Fotos haben –
 * z. B. mehrere Blickwinkel auf das Fahrzeug. Alle Dateien liegen im
 * app-privaten Dauerspeicher unter filesDir/tat_photos.
 *
 * Das erste Foto (niedrigste [sortOrder]) ist zugleich das „Hauptfoto":
 * Auf seiner Basis laufen OCR, EXIF-Auswertung und Farbschätzung; sein
 * Dateiname wird zusätzlich in tat_data.photoFileName geführt.
 *
 * @param id        automatisch vergebener Primärschlüssel
 * @param categoryId ID der Kategorie, zu der das Foto gehört
 * @param fileName   Dateiname im app-privaten Dauerspeicher (filesDir/tat_photos)
 * @param sortOrder Reihenfolge innerhalb des Vorgangs (0 = erstes/Hauptfoto)
 * @param createdAt Zeitpunkt des Anlegens in Millisekunden seit 1970
 */
@Entity(tableName = "tat_photo")
data class TatPhotoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val categoryId: String,
    val fileName: String,
    val sortOrder: Int,
    val createdAt: Long = 0L
)
