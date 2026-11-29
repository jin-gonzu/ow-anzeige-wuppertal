package de.owanzeige.app.ui.components

import android.Manifest
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.android.gms.location.LocationServices
import de.owanzeige.app.util.LocationHelper
import kotlinx.coroutines.launch

/** Die möglichen Zustände der Standortermittlung. */
private sealed interface LocationState {
    data object Idle : LocationState                       // noch nichts gemacht
    data object Loading : LocationState                    // Standort wird ermittelt
    data object Denied : LocationState                     // Nutzer hat abgelehnt
    data object Error : LocationState                      // technischer Fehler
    data class Success(val address: String, val lat: Double, val lon: Double) : LocationState
}

/**
 * Karte zur Standorterfassung im Kategorie-Detail-Screen.
 *
 * Ablauf:
 *  1. Nutzer tippt auf "Aktuellen Standort übernehmen".
 *  2. Falls die Berechtigung ACCESS_FINE_LOCATION fehlt, wird sie über
 *     rememberLauncherForActivityResult angefragt (Runtime-Permission).
 *  3. Bei Zustimmung holt der FusedLocationProviderClient die Koordinaten,
 *     der Geocoder macht daraus eine Adresse.
 *  4. Adresse + Koordinaten werden angezeigt, damit der Nutzer sie in das
 *     offizielle Formular übertragen kann. Es werden KEINE Daten versendet.
 */
@Composable
fun LocationCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    // Der FusedLocationProviderClient ist die empfohlene Quelle für Standorte
    // (Google Play Services, stromsparend und genau).
    val fusedClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    val scope = rememberCoroutineScope()

    var state: LocationState by remember { mutableStateOf(LocationState.Idle) }

    // Permission-Launcher: fragt ACCESS_FINE_LOCATION zur Laufzeit an und
    // liefert das Ergebnis (granted = true/false) im Callback.
    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            state = LocationState.Loading
            scope.launch { fetchLocation(context, fusedClient) { state = it } }
        } else {
            // Nutzer hat abgelehnt → freundliche Erklärung anzeigen.
            state = LocationState.Denied
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Standort erfassen",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Übernimmt Ihren aktuellen Standort und rechnet ihn in eine Adresse um. " +
                        "Die Adresse können Sie dann in das offizielle Formular übertragen. " +
                        "Es werden keine Daten an die Stadt oder Dritte gesendet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            when (val s = state) {
                LocationState.Idle -> Unit
                LocationState.Loading -> Text(
                    "Standort wird ermittelt …",
                    style = MaterialTheme.typography.bodyMedium
                )
                LocationState.Denied -> Text(
                    "Ohne Standort-Berechtigung kann die App den Ort nicht automatisch ermitteln. " +
                            "Sie können die Adresse auch von Hand in das Formular eintragen. " +
                            "Die Berechtigung können Sie jederzeit in den Android-Einstellungen erteilen.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
                LocationState.Error -> Text(
                    "Standort konnte nicht ermittelt werden (z. B. kein GPS-Empfang oder keine Play Services). " +
                            "Bitte tragen Sie die Adresse von Hand in das Formular ein.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
                is LocationState.Success -> {
                    Text(
                        text = "Erfasster Standort:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = s.address,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "Koordinaten: ${s.lat}, ${s.lon}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = {
                    if (LocationHelper.hasLocationPermission(context)) {
                        state = LocationState.Loading
                        scope.launch { fetchLocation(context, fusedClient) { state = it } }
                    } else {
                        // Berechtigung fehlt → über den Launcher anfragen.
                        permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    }
                }
            ) {
                Icon(Icons.Filled.LocationOn, contentDescription = null)
                Text(
                    text = "Aktuellen Standort übernehmen",
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }
}

/** Holt Koordinaten + Adresse und meldet das Ergebnis über [onResult]. */
@Suppress("MissingPermission") // Berechtigung wird vor dem Aufruf geprüft (hasLocationPermission)
private suspend fun fetchLocation(
    context: android.content.Context,
    fusedClient: com.google.android.gms.location.FusedLocationProviderClient,
    onResult: (LocationState) -> Unit
) {
    try {
        val location = LocationHelper.fetchCurrentLocation(fusedClient)
        if (location == null) {
            onResult(LocationState.Error)
            return
        }
        val address = LocationHelper.reverseGeocode(context, location)
            onResult(
                LocationState.Success(
                    address = address ?: "Koordinaten: ${location.latitude}, ${location.longitude}",
                    lat = location.latitude,
                    lon = location.longitude
                )
            )
    } catch (e: Exception) {
        onResult(LocationState.Error)
    }
}
