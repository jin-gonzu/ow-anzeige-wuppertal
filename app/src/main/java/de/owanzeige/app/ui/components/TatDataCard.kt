package de.owanzeige.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import de.owanzeige.app.data.local.TatDataEntity
import de.owanzeige.app.data.local.hasAnyData
import de.owanzeige.app.data.local.toFieldPairs
import de.owanzeige.app.util.ClipboardHelper

/**
 * Karte mit den aus dem Tat-Foto erkannten Tat-/Fahrzeugdaten (lokal gespeichert).
 * Wird im Portal-Screen als eigene Seite des Karten-Pagers angezeigt, damit der
 * Nutzer die Angaben sieht, während er die „Tat“-Seite des Formulars ausfüllt.
 *
 * Jedes Feld hat einen eigenen Kopier-Button (Wert 1:1 ins Einzelfeld übernehmen);
 * „Ins Formular übernehmen“ befüllt best-effort per Heuristik (nie automatisch
 * abgeschickt – der Nutzer prüft und sendet selbst).
 */
@Composable
fun TatDataCard(
    tatData: TatDataEntity?,
    expanded: Boolean,
    onToggle: () -> Unit,
    onAutoFill: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            // Kopfzeile: Titel + Einklapp-Button.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.DirectionsCar,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        text = "Tat-/Fahrzeugdaten",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                IconButton(
                    onClick = onToggle,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = "Tatdaten ein-/ausklappen",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (expanded) {
                val fields = tatData?.toFieldPairs() ?: emptyList()
                if (tatData == null || !tatData.hasAnyData()) {
                    Text(
                        text = "Bisher keine Tatdaten erfasst. Machen Sie auf dem Kategorie-Screen " +
                                "ein Foto – die Daten werden per lokalem OCR vorbefüllt.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    // Eine Zeile pro Formularfeld („Label: Wert“) mit eigenem Kopier-Button.
                    fields.forEach { (label, value) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(
                                        style = SpanStyle(
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    ) {
                                        append("$label: ")
                                    }
                                    append(value.ifBlank { "–" })
                                },
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            if (value.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        ClipboardHelper.copy(context, value, label)
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = "$label kopieren",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onAutoFill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    ) {
                        Icon(Icons.Filled.AutoFixHigh, contentDescription = null)
                        Text(
                            "Ins Formular übernehmen (halbautomatisch)",
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                    Text(
                        text = "Tipp: Jedes Feld hat rechts ein eigenes Kopiersymbol. Beim " +
                                "halbautomatischen Übernehmen bitte prüfen, ob alle Felder korrekt " +
                                "befüllt wurden.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
    }
}
