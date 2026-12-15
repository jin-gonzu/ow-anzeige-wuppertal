package de.owanzeige.app.util

import de.owanzeige.app.data.local.DraftEntity
import de.owanzeige.app.data.local.checkedIndices
import de.owanzeige.app.data.model.Category

/**
 * Baut aus einem gespeicherten Entwurf einen gut lesbaren Text,
 * den der Nutzer kopieren und in das offizielle Formular einfügen kann.
 */
object NotesFormatter {

    // Ersetzungstabelle für die „ohne Umlaute“-Variante.
    private val umlautMap = mapOf(
        'ä' to "ae", 'ö' to "oe", 'ü' to "ue", 'ß' to "ss",
        'Ä' to "Ae", 'Ö' to "Oe", 'Ü' to "Ue"
    )

    /**
     * Wandelt Umlaute in ASCII-Schreibweise um (ß → ss, ä → ae …).
     * Nützlich, wenn ein Formularfeld der Stadt Sonderzeichen ablehnt.
     * Alles ist UTF-8, aber manche serverseitigen Validierungen akzeptieren
     * nur ASCII – dann ist diese Variante die funktionierende Kopie.
     */
    fun String.toAsciiSafe(): String = buildString(length) {
        for (ch in this@toAsciiSafe) {
            val replacement = umlautMap[ch]
            if (replacement != null) append(replacement) else append(ch)
        }
    }

    /**
     * @param asciiSafe wenn true, werden Umlaute/ß ersetzt (ß → ss usw.)
     */
    fun buildNotesText(
        category: Category,
        draft: DraftEntity?,
        asciiSafe: Boolean = false
    ): String {
        val sb = StringBuilder()
        sb.append("Kategorie: ${category.titel}\n")
        if (draft != null) {
            sb.append("Bearbeitet am: ${DateFormatter.format(draft.updatedAt)}\n")
        }

        val checked = draft?.checkedIndices() ?: emptySet()
        if (checked.isNotEmpty()) {
            sb.append("\nErledigte Angaben:\n")
            checked.sorted().forEach { index ->
                category.checklistPunkte.getOrNull(index)?.let { sb.append("- $it\n") }
            }
        }
        if (draft != null && draft.notes.isNotBlank()) {
            sb.append("\nNotizen:\n${draft.notes}\n")
        }
        if (draft != null && draft.freeText.isNotBlank()) {
            sb.append("\nBeschreibung:\n${draft.freeText}\n")
        }
        if (draft == null) {
            sb.append("\n(Hinweis: Es sind noch keine Angaben gespeichert.)\n")
        }
        val text = sb.toString().trim()
        return if (asciiSafe) text.toAsciiSafe() else text
    }
}
