package de.owanzeige.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Blättert zwischen mehreren Karten per „Zurück“/„Weiter“-Button mit
 * Seitenanzeige („Seite x von n“). Es wird immer nur EINE Karte angezeigt.
 *
 * Einsatz z. B. im Portal-Screen: 1. Seite Zeugendaten, 2. Seite Notizen.
 * Weitere Karten lassen sich einfach ergänzen: pageCount erhöhen und im
 * content-Block eine weitere Seite rendern.
 */
@Composable
fun CardPager(
    pageCount: Int,
    modifier: Modifier = Modifier,
    content: @Composable (page: Int) -> Unit
) {
    var page by remember { mutableStateOf(0) }
    // Bleibt im gültigen Bereich, auch wenn sich pageCount nachträglich ändert.
    val current = page.coerceIn(0, (pageCount - 1).coerceAtLeast(0))

    Column(modifier = modifier.fillMaxWidth()) {
        // Die aktuelle Karte.
        content(current)

        // Navigation nur nötig, wenn es mehr als eine Seite gibt.
        if (pageCount > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { page = (current - 1).coerceAtLeast(0) },
                    enabled = current > 0
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    Text("Zurück", modifier = Modifier.padding(start = 6.dp))
                }
                Text(
                    text = "Seite ${current + 1} von $pageCount",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { page = (current + 1).coerceAtMost(pageCount - 1) },
                    enabled = current < pageCount - 1
                ) {
                    Text("Weiter")
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }
        }
    }
}
