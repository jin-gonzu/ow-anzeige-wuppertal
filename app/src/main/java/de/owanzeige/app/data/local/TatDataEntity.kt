package de.owanzeige.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Eine Zeile in der lokalen Datenbank: die aus einem Tat-Foto per OCR
 * (on-device, siehe PhotoCaptureCard) extrahierten und vom Nutzer geprüften
 * Angaben für die „Tat“-Seite des Formulars – passend zu einer Kategorie.
 *
 * Alle Daten bleiben auf dem Gerät (Room + app-privater Foto-Datei).
 *
 * @param categoryId        Primärschlüssel: ID der Kategorie (ein Datensatz pro Kategorie)
 * @param adresse           Adresse der Tat (Straße und Hausnummer, aus Foto-GPS)
 * @param tatzeit           Tatzeit (Feststellung) – wird mit der Foto-Aufnahmezeit vorbefüllt
 * @param fahrzeugArt       z. B. PKW, LKW, Motorrad
 * @param hersteller        Fahrzeughersteller
 * @param farbe             Fahrzeugfarbe
 * @param kennzeichen       amtliches Kennzeichen (kfz-Kennzeichen)
 * @param tatbestand        Tatbestand
 * @param ocrText           kompletter erkannter Text des Fotos (zur Nachvollziehbarkeit)
 * @param photoFileName     Dateiname des gespeicherten Fotos im app-privaten Cache
 * @param updatedAt         Zeitpunkt der letzten Speicherung in Millisekunden seit 1970
 */
@Entity(tableName = "tat_data")
data class TatDataEntity(
    @PrimaryKey
    val categoryId: String,
    val adresse: String = "",
    val tatzeit: String = "",
    val fahrzeugArt: String = "",
    val hersteller: String = "",
    val farbe: String = "",
    val kennzeichen: String = "",
    val tatbestand: String = "",
    val ocrText: String = "",
    val photoFileName: String = "",
    val updatedAt: Long = 0L
)

/**
 * Die Tat-Daten als Liste von (Anzeigename, Wert) – passend zu den Einzelfeldern
 * auf der „Tat“-Seite im Formular (für die Kopierliste im Portal-Screen).
 */
fun TatDataEntity.toFieldPairs(): List<Pair<String, String>> = listOf(
    "Adresse der Tat (Straße/Hausnr.)" to adresse,
    "Tatzeit (Feststellung)" to tatzeit,
    "Fahrzeugart" to fahrzeugArt,
    "Hersteller" to hersteller,
    "Farbe" to farbe,
    "Kennzeichen" to kennzeichen,
    "Tatbestand" to tatbestand
)

/** true, wenn mindestens eines der Tat-Felder ausgefüllt ist. */
fun TatDataEntity.hasAnyData(): Boolean =
    adresse.isNotBlank() || tatzeit.isNotBlank() || fahrzeugArt.isNotBlank() ||
            hersteller.isNotBlank() || farbe.isNotBlank() || kennzeichen.isNotBlank() || tatbestand.isNotBlank()
