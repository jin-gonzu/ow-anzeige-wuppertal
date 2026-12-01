package de.owanzeige.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import de.owanzeige.app.ui.components.UpdateDialogs
import de.owanzeige.app.ui.navigation.AppNavGraph
import de.owanzeige.app.ui.theme.OWAnzeigeTheme
import de.owanzeige.app.update.UpdateManager

/**
 * Einstiegspunkt der App. ComponentActivity + setContent heißt:
 * die gesamte Oberfläche wird mit Jetpack Compose gebaut (kein XML-Layout).
 *
 * Der [UpdateManager] prüft beim Start, ob auf GitHub ein neueres Release
 * existiert, und zeigt gegebenenfalls den Update-Dialog an (Download über
 * DownloadManager, SHA256-Prüfung, Installation über FileProvider).
 */
class MainActivity : ComponentActivity() {

    // lazy: wird erst beim ersten Zugriff erzeugt; der lifecycleScope gehört
    // zur Activity und stirbt mit ihr – der UpdateManager stoppt damit sauber.
    private val updateManager by lazy { UpdateManager(applicationContext, lifecycleScope) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // App-Theme (Material 3) um die gesamte App legen.
            OWAnzeigeTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    // Update-State als StateFlow collecten (lebenszyklus-aware).
                    val updateState by updateManager.state.collectAsStateWithLifecycle()

                    // Beim Start einmal prüfen, ob ein neueres Release existiert.
                    LaunchedEffect(Unit) { updateManager.checkForUpdate() }

                    // NavGraph enthält alle Screens und die Navigation dazwischen.
                    // Der UpdateManager wird an den Settings-Screen durchgereicht.
                    AppNavGraph(updateManager = updateManager)

                    // Dialog-Kette für den Self-Update (Available / Downloading /
                    // ReadyToInstall / Error – Fehler sichtbar mit Retry).
                    UpdateDialogs(
                        state = updateState,
                        onDownload = { info -> updateManager.startDownload(info) },
                        onInstall = { file -> updateManager.install(file) },
                        onRetry = { updateManager.checkForUpdate() },
                        onDismiss = { updateManager.dismiss() }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Rückkehr aus den Einstellungen ("Aus dieser Quelle installieren"):
        // gemerkte Installation anstoßen, sobald die Erlaubnis vorliegt.
        updateManager.tryInstallPending()
    }

    override fun onDestroy() {
        // BroadcastReceiver des UpdateManagers aufräumen.
        updateManager.release()
        super.onDestroy()
    }
}
