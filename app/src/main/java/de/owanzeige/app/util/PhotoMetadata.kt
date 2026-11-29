package de.owanzeige.app.util

import android.content.Context
import android.location.Geocoder
import android.os.Build
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Ausgelesene EXIF-Metadaten eines Tat-Fotos.
 *
 * Auf dem Foto ist max. das Fahrzeug zu sehen – Adresse und Zeitpunkt der Tat
 * stehen daher in den Metadaten: GPS-Koordinaten (→ Adresse der Tat) und
 * DateTimeOriginal (→ Aufnahmezeit = Tatzeitpunkt).
 */
data class PhotoMeta(
    val adresse: String = "",    // Straße + Hausnummer aus den GPS-Koordinaten
    val dateTime: String = ""    // Aufnahmezeit als "TT.MM.JJJJ HH:MM"
)

/**
 * Liest die EXIF-Metadaten einer lokalen Fotodatei aus (rein lokal; dasReverse-
 * Geocoding nutzt wie LocationHelper den System-Geocoder).
 */
object PhotoMetadata {

    suspend fun read(context: Context, photoFile: File): PhotoMeta =
        withContext(Dispatchers.IO) {
            try {
                val exif = ExifInterface(photoFile)

                // GPS-Koordinaten → Adresse der Tat (Straße + Hausnummer).
                val latLong = exif.latLong
                val adresse = if (latLong != null) {
                    geocodeStreet(context, latLong[0], latLong[1])
                } else {
                    ""
                }

                // DateTimeOriginal hat das Format "yyyy:MM:dd HH:mm:ss".
                val rawDateTime = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL) ?: ""
                val dateTime = try {
                    LocalDateTime.parse(rawDateTime, DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss"))
                        .format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"))
                } catch (e: Exception) {
                    ""
                }

                PhotoMeta(adresse = adresse, dateTime = dateTime)
            } catch (e: Exception) {
                PhotoMeta()
            }
        }

    /** Wandelt GPS-Koordinaten per Geocoder in "Straße Hausnummer" um. */
    private suspend fun geocodeStreet(context: Context, lat: Double, lng: Double): String =
        withContext(Dispatchers.IO) {
            try {
                val geocoder = Geocoder(context, Locale.GERMANY)
                val address = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(lat, lng, 1) { addresses ->
                            cont.resume(addresses.firstOrNull())
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()
                }
                if (address == null) return@withContext ""
                // thoroughfare = Straße, subThoroughfare = Hausnummer.
                listOfNotNull(address.thoroughfare, address.subThoroughfare)
                    .joinToString(" ")
                    .trim()
                    .ifBlank { address.getAddressLine(0) ?: "" }
            } catch (e: Exception) {
                // Geocoder braucht u. U. Netzwerk – bei Fehler leer zurückgeben.
                ""
            }
        }
}
