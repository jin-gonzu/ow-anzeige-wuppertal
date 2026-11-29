package de.owanzeige.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Disclaimer-Karte zum Datenschutz – im Portal-Screen die ERSTE Seite des
 * Karten-Pagers, damit sie beim Ausfüllen des Formulars immer griffbereit ist.
 */
@Composable
fun DisclaimerCard(
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(
                    text = "Hinweis & Datenschutz",
                    style = MaterialTheme.typography.titleSmall
                )
            }
            Text(
                text = "Alle Angaben (Checkliste, Notizen, Zeugendaten) werden ausschließlich " +
                        "lokal auf diesem Gerät in einer Datenbank gespeichert. Die App übermittelt " +
                        "keine Daten an Dritte und füllt das Formular nicht automatisch aus – Sie " +
                        "tragen die Angaben selbst im offiziellen Formular ein und senden es selbst ab. " +
                        "Hinweis der Stadt: Legen Sie keine Bookmarks auf direkte Formular-Links an. " +
                        "Funktioniert der Direkteinstieg nicht, tippen Sie oben auf das Info-Symbol " +
                        "(Dienstleistungsseite) oder auf „Im Browser öffnen“.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
