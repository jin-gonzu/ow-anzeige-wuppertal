package de.owanzeige.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.owanzeige.app.data.model.Category

/**
 * Eine Kachel im Kategorie-Grid auf dem StartScreen:
 * Icon + Titel + kurze Erklärung. Tippen öffnet den Detail-Screen.
 *
 * Nur aktive Kategorien (category.aktiv) sind anklickbar; inaktive werden
 * abgegrenzt dargestellt (grau, Badge „In Vorbereitung“) und reagieren nicht auf Taps.
 */
@Composable
fun CategoryCard(
    category: Category,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val aktiv = category.aktiv
    Card(
        onClick = onClick,
        enabled = aktiv,   // inaktive Kacheln sind deaktiviert (kein Klick)
        // Feste Hoehe: Alle Kacheln im Grid sind gleich gross, unabhaengig vom Textumfang.
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (aktiv) 2.dp else 0.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (aktiv) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = category.icon.toImageVector(),
                contentDescription = category.titel, // Screenreader liest den Titel vor
                tint = if (aktiv) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(32.dp)
            )
            // Kein Badge in der Kachel – die Abgrenzung „In Vorbereitung“ steht als
            // Ueberschrift im Grid (siehe HomeScreen).
            Text(
                text = category.titel,
                style = MaterialTheme.typography.titleSmall,
                color = if (aktiv) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Text(
                text = category.beschreibung,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
