package de.owanzeige.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Eine Zeile in der lokalen Datenbank: der Bearbeitungsstand (Entwurf)
 * für genau eine Kategorie.
 *
 * Alle Daten bleiben auf dem Gerät – es gibt keine Server-Komponente.
 *
 * @param categoryId    Primärschlüssel: ID der Kategorie (z. B. "falschparken")
 * @param checkedItems  Indizes der abgehakten Checklistenpunkte, kommagetrennt
 *                      gespeichert (z. B. "0,2,3"), weil Room keine Set/List<T> direkt speichert
 * @param notes         freie Textnotizen des Nutzers
 * @param freeText      Freitext-Beschreibung des Vorfalls
 *                      TODO: später per LLM-API in eine strukturierte Vorfallbeschreibung umformulieren
 * @param updatedAt     Zeitpunkt der letzten Speicherung in Millisekunden seit 1970
 */
@Entity(tableName = "drafts")
data class DraftEntity(
    @PrimaryKey
    val categoryId: String,
    val checkedItems: String,
    val notes: String,
    val freeText: String,
    val updatedAt: Long
)

/** Wandelt die kommagetrennte Zeichenkette in eine Menge von Indizes um. */
fun DraftEntity.checkedIndices(): Set<Int> =
    checkedItems.split(",").asSequence().mapNotNull { it.trim().toIntOrNull() }.toSet()

/** Baut die kommagetrennte Zeichenkette aus einer Menge von Indizes. */
fun Set<Int>.toCsv(): String = asSequence().sorted().joinToString(",")
