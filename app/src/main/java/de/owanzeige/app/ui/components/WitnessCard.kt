package de.owanzeige.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.foundation.layout.size
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import de.owanzeige.app.data.local.WitnessEntity
import de.owanzeige.app.data.local.hasAnyData
import de.owanzeige.app.data.local.toFieldPairs
import de.owanzeige.app.util.ClipboardHelper

/**
 * Karte mit den lokal gespeicherten Zeugendaten. Wird im Portal-Screen über
 * der WebView angezeigt, damit der Nutzer die Angaben sieht, während er die
 * Seite „Zeugendaten“ im offiziellen Formular ausfüllt.
 *
 * Da das Formular die Zeugendaten in EINZELNEN Feldern erwartet, hat jedes
 * Feld einen eigenen Kopier-Button: Wert antippen → kopieren → im passenden
 * Formularfeld einfügen.
 */
@Composable
fun WitnessCard(
    witness: WitnessEntity?,
    expanded: Boolean,
    onToggle: () -> Unit,
    onAutoFill: () -> Unit = {},   // halbautomatisches Befüllen des Formulars (best effort)
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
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
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        text = "Zeugendaten",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                IconButton(
                    onClick = onToggle,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = "Zeugendaten ein-/ausklappen",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (expanded) {
                val fields = witness?.toFieldPairs() ?: emptyList()
                if (witness == null || !witness.hasAnyData()) {
                    Text(
                        text = "Bisher keine Zeugendaten gespeichert. Tippen Sie oben auf das " +
                                "Person-Symbol, um Familienname, Vorname usw. einzutragen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    // Eine Zeile pro Formularfeld („Familienname: …“) – platzsparend und
                    // mit eigenem Kopier-Button, damit der Wert 1:1 in das einzelne Feld
                    // auf der „Zeugendaten“-Seite übernommen werden kann.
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
                                // Kompakter Kopier-Button (kleiner als die 48-dp-Standards)
                                // damit die Karte insgesamt flacher wird.
                                IconButton(
                                    onClick = {
                                        ClipboardHelper.copy(context, value, "Zeuge: $label")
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
                }

                if (witness != null && witness.hasAnyData()) {
                    // Halbautomatisch: versucht die Felder der aktuell geladenen
                    // Formularseite per Heuristik zu befüllen (best effort) – der
                    // Nutzer prüft danach selbst und sendet manuell ab.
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
                        text = "Tipp: Jedes Feld hat rechts ein eigenes Kopiersymbol – so landet " +
                                "der Wert direkt im passenden Einzelfeld der Seite „Zeugendaten“. " +
                                "Beim halbautomatischen Übernehmen bitte prüfen, ob alle Felder " +
                                "korrekt befüllt wurden.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
    }
}
