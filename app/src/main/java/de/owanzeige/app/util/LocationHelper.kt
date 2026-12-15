package de.owanzeige.app.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Build
import androidx.annotation.RequiresPermission
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Hilfsklasse für den Standort:
 *  1. holt die aktuellen Koordinaten über den FusedLocationProviderClient
 *     (Google Play Services – genauer und stromsparender als reines GPS),
 *  2. wandelt die Koordinaten per Geocoder in eine lesbare Adresse um,
 *     die der Nutzer dann in das offizielle Formular übertragen kann.
 *
 * Alternative ohne Play Services wäre der System-[android.location.LocationManager] –
 * hier bewusst FusedLocationProviderClient als primäre Quelle gewählt.
 */
object LocationHelper {

    /** Prüft, ob die Standort-Berechtigung erteilt wurde. */
    fun hasLocationPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    /**
     * Holt den aktuellen Standort. Liefert null, wenn kein Standort verfügbar ist
     * (z. B. im Emulator ohne Play-Services oder ohne GPS-Empfang).
     *
     * @RequiresPermission: Darf nur mit ACCESS_FINE_LOCATION aufgerufen werden –
     * das stellen wir in der UI über das Permission-Handling sicher.
     */
    @RequiresPermission(Manifest.permission.ACCESS_FINE_LOCATION)
    suspend fun fetchCurrentLocation(client: FusedLocationProviderClient): Location? =
        withContext(Dispatchers.Main) {
            // getCurrentLocation liefert die bestmögliche aktuelle Position.
            // suspendCancellableCoroutine wandelt den asynchronen Callback in eine
            // suspend-Funktion um, die in einer Coroutine awaitable ist.
            suspendCancellableCoroutine { cont ->
                client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                    .addOnSuccessListener { location ->
                        if (location != null) {
                            cont.resume(location)
                        } else {
                            // Kein frischer Standort da → letzter bekannter Standort als Fallback.
                            client.lastLocation
                                .addOnSuccessListener { cont.resume(it) }
                                .addOnFailureListener { cont.resume(null) }
                        }
                    }
                    .addOnFailureListener { cont.resume(null) }
            }
        }

    /**
     * Wandelt Koordinaten per Geocoder in eine Adresse um
     * (z. B. "Bundesallee 100, 42103 Wuppertal").
     *
     * Ab Android 13 (API 33) ist die synchrone Geocoder-Methode veraltet;
     * dort nutzen wir die Callback-Variante, darunter die alte (blockierende)
     * Methode auf einem Hintergrund-Thread.
     */
    suspend fun reverseGeocode(context: Context, location: Location): String? =
        withContext(Dispatchers.IO) {
            try {
                withTimeoutOrNull(5000L) {
                    val geocoder = Geocoder(context, Locale.GERMANY)
                    val address: Address? =
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            suspendCancellableCoroutine { cont ->
                                geocoder.getFromLocation(
                                    location.latitude, location.longitude, 1
                                ) { addresses ->
                                    cont.resume(addresses.firstOrNull())
                                }
                            }
                        } else {
                            @Suppress("DEPRECATION")
                            geocoder.getFromLocation(
                                location.latitude, location.longitude, 1
                            )?.firstOrNull()
                        }
                    address?.toAddressLine()
                }
            } catch (e: Exception) {
                // Geocoder braucht u. U. Netzwerk – bei Fehler null zurückgeben.
                null
            }
        }

    /** Baut aus einem Address-Objekt eine einzeilige Adresse. */
    private fun Address.toAddressLine(): String {
        // getAddressLine(0) enthält meist "Straße Hausnummer, PLZ Ort, Land".
        val line = getAddressLine(0)
        if (!line.isNullOrBlank()) return line
        // Fallback, falls einzelne Felder gesetzt sind:
        return listOfNotNull(thoroughfare, subThoroughfare, postalCode, locality)
            .joinToString(" ")
    }
}
