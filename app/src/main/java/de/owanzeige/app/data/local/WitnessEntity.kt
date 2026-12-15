package de.owanzeige.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Eine Zeile in der lokalen Datenbank: die Zeugendaten des Nutzers.
 *
 * Es gibt genau EINEN Datensatz (Singleton-Zeile mit festem Primärschlüssel),
 * der für alle Anzeigen wiederverwendet wird. Alle Daten bleiben auf dem
 * Gerät – es gibt keine Server-Komponente.
 *
 * Die Felder entsprechen der Seite „Zeugendaten“ im offiziellen Online-Formular
 * der Stadt, wo der Nutzer sie in die einzelnen Formularfelder eintragen muss.
 *
 * @param id                Primärschlüssel, immer [SINGLETON_ID] (eine Zeile)
 * @param familienname      Familienname des Zeugen
 * @param vorname           Vorname des Zeugen
 * @param geburtsdatum      Geburtsdatum als Text im Format TT.MM.JJJJ
 * @param plz               Postleitzahl des Wohnorts
 * @param ort               Wohnort
 * @param strasseHausnummer Straße und Hausnummer (z. B. "Musterstraße 12")
 * @param updatedAt         Zeitpunkt der letzten Speicherung in Millisekunden seit 1970
 */
@Entity(tableName = "witness")
data class WitnessEntity(
    @PrimaryKey
    val id: String = SINGLETON_ID,
    val familienname: String = "",
    val vorname: String = "",
    val geburtsdatum: String = "",
    val plz: String = "",
    val ort: String = "",
    val strasseHausnummer: String = "",
    val updatedAt: Long = 0L
) {
    companion object {
        /** Fester Primärschlüssel der einzigen Zeugen-Zeile. */
        const val SINGLETON_ID = "zeugendaten"
    }
}

/**
 * Die Zeugendaten als Liste von (Anzeigename, Wert) – passend zu den einzelnen
 * Feldern auf der Seite „Zeugendaten“ im Formular. Wird z. B. für die
 * Feld-für-Feld-Kopierliste im Portal-Screen verwendet.
 */
fun WitnessEntity.toFieldPairs(): List<Pair<String, String>> = listOf(
    "Familienname" to familienname,
    "Vorname" to vorname,
    "Geburtsdatum" to geburtsdatum,
    "PLZ" to plz,
    "Ort" to ort,
    "Straße und Hausnummer" to strasseHausnummer
)

/** true, wenn mindestens eines der Zeugenfelder ausgefüllt ist. */
fun WitnessEntity.hasAnyData(): Boolean =
    familienname.isNotBlank() || vorname.isNotBlank() || geburtsdatum.isNotBlank() ||
            plz.isNotBlank() || ort.isNotBlank() || strasseHausnummer.isNotBlank()
