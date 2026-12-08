package de.owanzeige.app.viewmodel

import de.owanzeige.app.data.local.TatDataEntity
import de.owanzeige.app.util.ParsedTatData
import de.owanzeige.app.util.PhotoMeta

/**
 * Reine (Android-freie) Logik rund um den Foto-Import – bewusst ohne
 * Android-Abhängigkeiten gehalten, damit sie in JVM-Unit-Tests ohne
 * Emulator geprüft werden kann (Statusübergänge und Merge-Regeln).
 */

/** Statustext, solange Fotos gerade übernommen werden. */
internal const val STATUS_IMPORTING = "Foto(s) werden übernommen …"

/**
 * Dateiendung für eine Galerie-Kopie anhand des MIME-Typs der Quelle.
 *
 * Hintergrund: Der Photo Picker liefert neben JPEG auch PNG, Webp oder HEIC.
 * Eine Kopie, die immer „.jpg" heißt, obwohl sie HEIC enthält, ist irreführend
 * und kann später bei Verarbeitungsschritten (Dekodieren, Upload) scheitern,
 * die sich an der Endung orientieren. Die Endung wird deshalb aus dem
 * ContentResolver-MIME-Typ abgeleitet.
 *
 * Unbekannter/fehlender Typ: „jpg" als pragmatischer Standard – der Photo
 * Picker (ImageOnly) liefert praktisch immer einen Bild-Typ, und JPEG ist der
 * üblichste Fall.
 *
 * @param mime MIME-Typ aus ContentResolver.getType (z. B. „image/heic")
 *             oder null, wenn die Quelle keinen Typ angibt
 * @return Dateiendung ohne Punkt (z. B. „heic")
 */
internal fun imageExtensionForMime(mime: String?): String =
    when (mime?.substringBefore(';')?.trim()?.lowercase()) {
        "image/jpeg", "image/jpg" -> "jpg"
        "image/png" -> "png"
        "image/webp" -> "webp"
        "image/heic", "image/heif" -> "heic"
        "image/gif" -> "gif"
        "image/bmp" -> "bmp"
        else -> "jpg"
    }

/**
 * Berechnet den Statustext am Ende eines Foto-Imports.
 *
 * Priorität (höchste zuerst):
 *  1. Kein Bild übernommen → Fehlermeldung mit letztem Fehler.
 *  2. Mind. 1 Fehler bei übernommenen Bildern → Teil-Erfolg melden.
 *  3. Mind. 1 Foto konnte nicht unter das 5-MB-Limit komprimiert werden →
 *     Warnung (der Upload im Stadt-Formular könnte später scheitern).
 *  4. Nur die reine Import-Meldung steht noch → sie wird wieder entfernt.
 *  5. Sonst: aktueller Status bleibt unverändert – insbesondere werden
 *     Analyse-Meldungen (z. B. „Kein Text auf dem Foto erkannt.") nicht
 *     vom Import-Ende überschrieben.
 *
 * @param imported         Anzahl erfolgreich registrierter Fotos
 * @param error            letzte Fehlermeldung des Imports ("" = kein Fehler)
 * @param compressionFailed true, wenn mind. 1 Foto nicht unter das
 *                          5-MB-Limit komprimiert werden konnte
 * @param currentStatus    aktuell angezeigter Statustext
 * @return neuer Statustext (kann identisch mit [currentStatus] sein)
 */
internal fun endOfImportStatus(
    imported: Int,
    error: String,
    compressionFailed: Boolean,
    currentStatus: String
): String = when {
    imported == 0 ->
        "Kein Bild konnte übernommen werden: ${error.ifBlank { "unbekannter Fehler" }}"
    error.isNotBlank() ->
        "Fotos übernommen (mind. 1 Fehler: $error)"
    compressionFailed ->
        "Fotos übernommen – mind. 1 Foto konnte nicht unter 5 MB komprimiert " +
                "werden (Upload im Stadt-Formular evtl. nicht möglich)"
    currentStatus == STATUS_IMPORTING -> ""   // Import-Meldung wieder entfernen
    else -> currentStatus                     // Analyse-Meldung nicht antasten
}

/**
 * Rekonstruiert den UI-Zustand aus einer Datenbank-Zeile – und erhält dabei
 * den aktuellen Statustext.
 *
 * Hintergrund: [TatUiState.status] existiert NICHT in der Datenbank (er ist
 * rein in-memory, z. B. „Kein Text auf dem Foto erkannt."). Jedes Speichern
 * löst eine Room-Emission aus, die den Zustand neu aufbaut. Würde der Rebuild
 * den Status auf seinen Default („") zurücksetzen, würde jede Meldung, die
 * unmittelbar vor einem save() gesetzt wurde, fast sofort wieder gelöscht.
 * Deshalb wird der Status hier bewusst aus dem aktuellen Zustand übernommen.
 *
 * @param tat       Datenbank-Zeile oder null (noch nichts erfasst)
 * @param currentStatus aktuell angezeigter Statustext (bleibt erhalten)
 * @return neuer UI-Zustand mit den DB-Feldern und dem erhaltenen Status
 */
internal fun uiStateFromDb(tat: TatDataEntity?, currentStatus: String): TatUiState = TatUiState(
    adresse = tat?.adresse ?: "",
    tatzeit = tat?.tatzeit ?: "",
    fahrzeugArt = tat?.fahrzeugArt ?: "",
    hersteller = tat?.hersteller ?: "",
    farbe = tat?.farbe ?: "",
    kennzeichen = tat?.kennzeichen ?: "",
    tatbestand = tat?.tatbestand ?: "",
    ocrText = tat?.ocrText ?: "",
    photoFileName = tat?.photoFileName ?: "",
    status = currentStatus,
    updatedAt = tat?.updatedAt?.takeIf { it > 0L }
)

/**
 * Mischt die Ergebnisse der Hauptfoto-Analyse (OCR, EXIF, Farbschätzung) in
 * die bestehenden Felder – OHNE bereits eingegebene Nutzereingaben zu löschen:
 * Ein leeres (nicht erkanntes) Feld überschreibt nie den aktuellen Wert.
 *
 * Fallback-Kette pro Feld:
 *  - Erkennung (OCR) hat einen Wert → übernehmen.
 *  - Sonst EXIF/Heuristik-Fallback (Adresse/Tatzeit aus Metadaten, Farbe aus
 *    der Pixel-Schätzung) → übernehmen.
 *  - Sonst: bisheriger Wert aus [state] bleibt stehen.
 *
 * @param state         aktueller UI-Zustand (Feldinhalte des Nutzers)
 * @param parsed        heuristisch aus dem OCR-Text erkannte Felder
 * @param ocrText       kompletter erkannter Text (Nachvollziehbarkeit)
 * @param meta          EXIF-Metadaten des Hauptfotos oder null
 * @param colorEstimate aus den Bildpixeln geschätzte Farbe ("" = keine Schätzung)
 * @return neuer Feldzustand (ohne Status/photoFileName – setzt der Aufrufer)
 */
internal fun mergeAnalysisIntoState(
    state: TatUiState,
    parsed: ParsedTatData,
    ocrText: String,
    meta: PhotoMeta?,
    colorEstimate: String
): TatUiState = state.copy(
    adresse = parsed.adresse
        .ifBlank { meta?.adresse ?: "" }
        .ifBlank { state.adresse },
    // Tatzeit: EXIF-Aufnahmezeit schlägt die OCR-Erkennung (präziser).
    tatzeit = (meta?.dateTime?.ifBlank { parsed.tatzeit } ?: parsed.tatzeit)
        .ifBlank { state.tatzeit },
    fahrzeugArt = parsed.fahrzeugArt.ifBlank { state.fahrzeugArt },
    hersteller = parsed.hersteller.ifBlank { state.hersteller },
    farbe = parsed.farbe
        .ifBlank { colorEstimate }
        .ifBlank { state.farbe },
    kennzeichen = parsed.kennzeichen.ifBlank { state.kennzeichen },
    tatbestand = parsed.tatbestand.ifBlank { state.tatbestand },
    ocrText = ocrText
)
