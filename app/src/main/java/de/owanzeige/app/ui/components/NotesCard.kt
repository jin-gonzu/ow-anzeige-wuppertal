package de.owanzeige.app.ui.components

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import de.owanzeige.app.data.local.DraftEntity
import de.owanzeige.app.data.local.checkedIndices
import de.owanzeige.app.data.model.Category
import de.owanzeige.app.util.ClipboardHelper
import de.owanzeige.app.util.DateFormatter
import de.owanzeige.app.util.NotesFormatter

/**
 * Karte mit den lokal gespeicherten Notizen zum aktuellen Entwurf.
 * Wird im Portal-Screen über der WebView angezeigt, damit der Nutzer die
 * Angaben sieht, während er das offizielle Formular ausfüllt.
 *
 * - „Alles kopieren“ legt Kategorie, abgehakte Punkte, Notizen und Freitext
 *   in die Zwischenablage → im Formular „Einfügen“.
 * - „Teilen“ öffnet den System-Teilen-Dialog (z. B. Messenger, E-Mail).
 */
@Composable
fun NotesCard(
    category: Category,
    draft: DraftEntity?,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Kopfzeile: Titel + Datum + Einklapp-Button.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Ihre Notizen zu „${category.titel}“",
                        style = MaterialTheme.typography.titleSmall
                    )
                    if (draft != null) {
                        Text(
                            text = "Stand: ${DateFormatter.format(draft.updatedAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onToggle) {
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = "Notizen ein-/ausklappen"
                    )
                }
            }

            if (expanded) {
                val checked = draft?.checkedIndices() ?: emptySet()
                if (checked.isEmpty() && draft?.notes.isNullOrBlank() && draft?.freeText.isNullOrBlank()) {
                    Text(
                        text = "Bisher keine Angaben gespeichert. Öffnen Sie die Kategorie über den " +
                                "StartScreen, um Checkliste und Notizen zu pflegen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    if (checked.isNotEmpty()) {
                        Text("Erledigte Angaben:", style = MaterialTheme.typography.bodyMedium)
                        checked.sorted().forEach { index ->
                            category.checklistPunkte.getOrNull(index)?.let {
                                Text("✓ $it", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    if (draft != null) {
                        if (draft.notes.isNotBlank()) {
                            Text("Notizen:", style = MaterialTheme.typography.bodyMedium)
                            Text(draft.notes, style = MaterialTheme.typography.bodySmall)
                        }
                        if (draft.freeText.isNotBlank()) {
                            Text("Beschreibung:", style = MaterialTheme.typography.bodyMedium)
                            Text(draft.freeText, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                // Aktionen: kopieren / teilen.
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    OutlinedButton(onClick = {
                        ClipboardHelper.copy(
                            context,
                            NotesFormatter.buildNotesText(category, draft),
                            "OW-Anzeige Notizen"
                        )
                    }) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null)
                        Text("Alles kopieren", modifier = Modifier.padding(start = 6.dp))
                    }
                    OutlinedButton(onClick = {
                        val text = NotesFormatter.buildNotesText(category, draft)
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(Intent.createChooser(send, "Notizen teilen"))
                    }) {
                        Icon(Icons.Filled.Share, contentDescription = null)
                        Text("Teilen", modifier = Modifier.padding(start = 6.dp))
                    }
                }
                // Variante ohne Umlaute (ß → ss, ä → ae …) – falls das Formular
                // der Stadt Sonderzeichen in einzelnen Feldern ablehnt.
                OutlinedButton(
                    onClick = {
                        ClipboardHelper.copy(
                            context,
                            NotesFormatter.buildNotesText(category, draft, asciiSafe = true),
                            "OW-Anzeige Notizen (ohne Umlaute)"
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Icon(Icons.Filled.TextFields, contentDescription = null)
                    Text(
                        "Ohne Umlaute kopieren (ß → ss, ä → ae …)",
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
                Text(
                    text = "Tipp: Nimmt ein Feld im Formular kein ß/Umlaut an, die zweite Variante kopieren und einfügen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}
