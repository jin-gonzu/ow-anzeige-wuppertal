package de.owanzeige.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.owanzeige.app.update.UpdateManager
import kotlinx.coroutines.launch

/**
 * Screen „Einstellungen“: zeigt App-Informationen (Version, versionCode,
 * Paketname) und erlaubt eine manuelle Update-Prüfung gegen die GitHub
 * Releases. Der aktuelle Update-State wird als Text dargestellt; die Dialoge
 * erscheinen darüber (in der MainActivity verankert).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    updateManager: UpdateManager
) {
    val scope = rememberCoroutineScope()
    val updateState by updateManager.state.collectAsStateWithLifecycle()
    val appVersion = updateManager.currentAppVersion()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Einstellungen") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Zurück"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Info-Card: Version und Paketname der installierten App.
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "App-Informationen",
                        style = MaterialTheme.typography.titleMedium
                    )
                    InfoRow(label = "Version", value = appVersion.versionName)
                    InfoRow(label = "VersionCode", value = appVersion.versionCode.toString())
                    InfoRow(label = "Paketname", value = appVersion.packageName)
                }
            }

            // Update-Card: aktueller Update-State + manuelle Prüfung.
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Updates",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = updateStateText(updateState),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { scope.launch { updateManager.checkForUpdate() } },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Nach Updates suchen")
                    }
                    Text(
                        text = "Die App prüft beim Start automatisch, ob ein neues Release " +
                                "auf GitHub verfügbar ist, und lädt es nach Ihrer Zustimmung " +
                                "herunter (SHA256-geprüft). Updates erfordern dieselbe Signatur " +
                                "wie der installierte Build.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** Eine beschriftete Zeile in der Info-Card. */
@Composable
private fun InfoRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(text = value, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Update-State als menschenlesbarer Text für die Update-Card. */
private fun updateStateText(state: UpdateManager.UiState): String = when (state) {
    is UpdateManager.UiState.Idle -> "Es wird gerade nicht gesucht. Ihre App ist aktuell, sobald keine neuere Version gemeldet wird."
    is UpdateManager.UiState.Checking -> "Suche nach Updates läuft …"
    is UpdateManager.UiState.Available -> "Update verfügbar: Version ${state.info.versionName} (${state.info.tag})."
    is UpdateManager.UiState.Downloading -> {
        val percent = if (state.progress >= 0f) " ${(state.progress * 100).toInt()} %" else ""
        "Update ${state.info.versionName} wird geladen …$percent"
    }
    is UpdateManager.UiState.ReadyToInstall -> "Update ${state.info.versionName} ist heruntergeladen und geprüft – bereit zur Installation."
    is UpdateManager.UiState.Error -> "Fehler: ${state.message}"
}
