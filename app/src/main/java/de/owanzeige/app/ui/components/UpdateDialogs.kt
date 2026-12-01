package de.owanzeige.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.owanzeige.app.update.UpdateManager
import java.io.File

/**
 * Dialog-Kette für den Self-Update: zeigt je nach [UpdateManager.UiState] den
 * passenden Dialog an. Alle Zustände außer Idle erzeugen einen sichtbaren
 * Dialog – auch Fehler (mit "Erneut versuchen"), nichts wird stillschweigend
 * verworfen.
 *
 * @param state aktueller Update-State aus dem UpdateManager-StateFlow
 * @param onDownload startet den Download (bei "Herunterladen")
 * @param onInstall startet die Installation (bei "Installieren")
 * @param onRetry erneute Update-Prüfung (bei "Erneut versuchen")
 * @param onDismiss schließt den Dialog (bei "Später" / "Schließen")
 */
@Composable
fun UpdateDialogs(
    state: UpdateManager.UiState,
    onDownload: (UpdateManager.ReleaseInfo) -> Unit,
    onInstall: (File) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    when (val s = state) {
        is UpdateManager.UiState.Idle -> Unit

        is UpdateManager.UiState.Checking -> {
            AlertDialog(
                onDismissRequest = { /* während der Prüfung nicht abdrosseln */ },
                title = { Text("Suche nach Updates …") },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Es wird geprüft, ob ein neues Release auf GitHub verfügbar ist.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                },
                confirmButton = {}
            )
        }

        is UpdateManager.UiState.Available -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Update verfügbar") },
                text = {
                    Text(
                        text = "Version ${s.info.versionName} (${s.info.tag}) ist als neues Release " +
                                "auf GitHub verfügbar. Jetzt herunterladen?"
                    )
                },
                confirmButton = {
                    TextButton(onClick = { onDownload(s.info) }) {
                        Text("Herunterladen")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text("Später")
                    }
                }
            )
        }

        is UpdateManager.UiState.Downloading -> {
            val percent = if (s.progress >= 0f) (s.progress * 100).toInt() else null
            AlertDialog(
                onDismissRequest = { /* Download läuft – Dialog nicht schließen */ },
                title = { Text("Update wird geladen") },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Version ${s.info.versionName} wird heruntergeladen …" +
                                    (percent?.let { " $it %" } ?: ""),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (s.progress >= 0f) {
                            LinearProgressIndicator(
                                progress = { s.progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                },
                confirmButton = {}
            )
        }

        is UpdateManager.UiState.ReadyToInstall -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Update bereit") },
                text = {
                    Text(
                        text = "Version ${s.info.versionName} wurde heruntergeladen und die " +
                                "Integrität (SHA256) geprüft. Jetzt installieren? " +
                                "Die App wird dabei kurz geschlossen."
                    )
                },
                confirmButton = {
                    TextButton(onClick = { onInstall(s.file) }) {
                        Text("Installieren")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text("Später")
                    }
                }
            )
        }

        is UpdateManager.UiState.Error -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Update-Fehler") },
                text = { Text(text = s.message) },
                confirmButton = {
                    TextButton(onClick = onRetry) {
                        Text("Erneut versuchen")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text("Schließen")
                    }
                }
            )
        }
    }
}
