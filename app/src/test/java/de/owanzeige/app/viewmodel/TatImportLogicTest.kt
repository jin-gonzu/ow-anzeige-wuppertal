package de.owanzeige.app.viewmodel

import de.owanzeige.app.data.local.TatDataEntity
import de.owanzeige.app.util.ParsedTatData
import de.owanzeige.app.util.PhotoMeta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM-Unit-Tests für die reine Import-/Merge-Logik (TatImportLogic.kt).
 *
 * Abgedeckt sind die im QA-Review festgestellten Majors:
 *  - Der Statustext „Foto(s) werden übernommen …" wird nach erfolgreichem
 *    Import ohne Analyse wieder entfernt (bisher blieb er stehen).
 *  - Ein fehlgeschlagene 5-MB-Komprimierung wird dem Nutzer gemeldet,
 *    statt stillschweigend ein zu großes Foto zu speichern.
 *  - Die Analyse überschreibt niemals bereits eingegebene Nutzereingaben
 *    mit leeren Erkennungswerten.
 *  - Der DB-Rebuild erhält den Statustext (Room-Emissionen nach save()
 *    dürfen ihn nicht löschen).
 */
class TatImportLogicTest {

    // ---------- endOfImportStatus ----------

    @Test
    fun `Import-Meldung wird nach erfolgreichem Import ohne Analyse entfernt`() {
        // Kern-Regression des QA-Reviews: Dieser Status blieb vorher dauerhaft stehen.
        val result = endOfImportStatus(
            imported = 2, error = "", compressionFailed = false, currentStatus = STATUS_IMPORTING
        )
        assertEquals("", result)
    }

    @Test
    fun `Analyse-Meldung bleibt nach erfolgreichem Import erhalten`() {
        val result = endOfImportStatus(
            imported = 1, error = "", compressionFailed = false,
            currentStatus = "Kein Text auf dem Foto erkannt."
        )
        assertEquals("Kein Text auf dem Foto erkannt.", result)
    }

    @Test
    fun `Fehlgeschlagene Komprimierung wird gemeldet`() {
        // Bisher wurde ein >5-MB-Foto still gespeichert und scheiterte erst
        // später beim Upload im Stadt-Formular.
        val result = endOfImportStatus(
            imported = 1, error = "", compressionFailed = true, currentStatus = STATUS_IMPORTING
        )
        assertTrue(result.contains("5 MB"))
    }

    @Test
    fun `Gescheiterter Import meldet den letzten Fehler`() {
        val result = endOfImportStatus(
            imported = 0, error = "Bild konnte nicht geöffnet werden", currentStatus = STATUS_IMPORTING,
            compressionFailed = false
        )
        assertEquals("Kein Bild konnte übernommen werden: Bild konnte nicht geöffnet werden", result)
    }

    @Test
    fun `Gescheiterter Import ohne Fehlermeldung nennt einen unbekannten Fehler`() {
        val result = endOfImportStatus(
            imported = 0, error = "", compressionFailed = false, currentStatus = STATUS_IMPORTING
        )
        assertEquals("Kein Bild konnte übernommen werden: unbekannter Fehler", result)
    }

    @Test
    fun `Teilfehler werden als Teilerfolg gemeldet`() {
        val result = endOfImportStatus(
            imported = 1, error = "Dekodieren fehlgeschlagen", compressionFailed = false,
            currentStatus = STATUS_IMPORTING
        )
        assertEquals("Fotos übernommen (mind. 1 Fehler: Dekodieren fehlgeschlagen)", result)
    }

    @Test
    fun `Fehler hat Vorrang vor Komprimierungs-Warnung`() {
        // Beide Meldungen beginnen mit „Fotos übernommen" – deshalb muss die
        // Assertion exakt sein, sonst prüft sie die Priorität nicht wirklich.
        val result = endOfImportStatus(
            imported = 1, error = "Speicher voll", compressionFailed = true,
            currentStatus = STATUS_IMPORTING
        )
        assertEquals("Fotos übernommen (mind. 1 Fehler: Speicher voll)", result)
    }

    // ---------- uiStateFromDb ----------

    @Test
    fun `DB-Rebuild erhaelt den Statustext`() {
        // Kern-Regression des QA-Reviews: Eine Meldung, die direkt vor einem
        // save() gesetzt wurde (z. B. „Kein Text auf dem Foto erkannt."),
        // wurde durch die Room-Emission fast sofort wieder gelöscht.
        val tat = TatDataEntity(
            categoryId = "halteverbot",
            adresse = "Musterweg 3",
            farbe = "blau",
            photoFileName = "tat_1.jpg",
            updatedAt = 1000L
        )
        val rebuilt = uiStateFromDb(tat, currentStatus = "Kein Text auf dem Foto erkannt.")
        assertEquals("Kein Text auf dem Foto erkannt.", rebuilt.status)
        assertEquals("Musterweg 3", rebuilt.adresse)
        assertEquals("blau", rebuilt.farbe)
        assertEquals("tat_1.jpg", rebuilt.photoFileName)
        assertEquals(1000L, rebuilt.updatedAt!!)
    }

    @Test
    fun `DB-Rebuild ohne Zeile liefert leere Felder und erhaelt den Status`() {
        val rebuilt = uiStateFromDb(null, currentStatus = "Fotos übernommen (mind. 1 Fehler: x)")
        assertEquals("", rebuilt.adresse)
        assertEquals("", rebuilt.photoFileName)
        assertEquals("Fotos übernommen (mind. 1 Fehler: x)", rebuilt.status)
        assertNull(rebuilt.updatedAt)
    }

    @Test
    fun `updatedAt 0 wird als null dargestellt`() {
        // Frisch migrierte/leere Zeilen haben updatedAt = 0 – die UI zeigt
        // „nie gespeichert" statt „1970".
        val rebuilt = uiStateFromDb(TatDataEntity(categoryId = "x"), currentStatus = "")
        assertNull(rebuilt.updatedAt)
    }

    // ---------- imageExtensionForMime ----------

    @Test
    fun `Bekannte Bildtypen erhalten ihre korrekte Endung`() {
        // Kern-Regression des QA-Reviews: HEIC-Kopien hießen vorher pauschal
        // „.jpg" – irreführend und fehleranfällig bei typbasierten Schritten.
        assertEquals("heic", imageExtensionForMime("image/heic"))
        assertEquals("heic", imageExtensionForMime("image/heif"))
        assertEquals("jpg", imageExtensionForMime("image/jpeg"))
        assertEquals("png", imageExtensionForMime("image/png"))
        assertEquals("webp", imageExtensionForMime("image/webp"))
        assertEquals("gif", imageExtensionForMime("image/gif"))
        assertEquals("bmp", imageExtensionForMime("image/bmp"))
    }

    @Test
    fun `MIME-Typen mit Parametern und Grossschreibung werden normalisiert`() {
        assertEquals("jpg", imageExtensionForMime("IMAGE/JPEG"))
        assertEquals("jpg", imageExtensionForMime("image/jpeg; charset=utf-8"))
        assertEquals("png", imageExtensionForMime(" image/png "))
    }

    @Test
    fun `Unbekannter oder fehlender MIME-Typ faellt auf jpg zurueck`() {
        assertEquals("jpg", imageExtensionForMime(null))
        assertEquals("jpg", imageExtensionForMime(""))
        assertEquals("jpg", imageExtensionForMime("application/pdf"))
    }

    // ---------- mergeAnalysisIntoState ----------

    @Test
    fun `Leere Erkennungen loeschen keine Nutzereingaben`() {
        // Kern-Regression des QA-Reviews: Hatte der Nutzer Felder manuell
        // gefüllt, wurden sie durch leere OCR-Werte gelöscht.
        val state = TatUiState(
            adresse = "Beispielstraße 1",
            tatzeit = "01.01.2026 12:00",
            fahrzeugArt = "PKW",
            hersteller = "VW",
            farbe = "rot",
            kennzeichen = "W-AB 1234",
            tatbestand = "Halteverbot"
        )
        val merged = mergeAnalysisIntoState(
            state = state,
            parsed = ParsedTatData(),          // OCR erkennt nichts
            ocrText = "",
            meta = null,
            colorEstimate = ""
        )
        assertEquals("Beispielstraße 1", merged.adresse)
        assertEquals("01.01.2026 12:00", merged.tatzeit)
        assertEquals("PKW", merged.fahrzeugArt)
        assertEquals("VW", merged.hersteller)
        assertEquals("rot", merged.farbe)
        assertEquals("W-AB 1234", merged.kennzeichen)
        assertEquals("Halteverbot", merged.tatbestand)
    }

    @Test
    fun `Erkannte Werte ueberschreiben die Felder`() {
        val state = TatUiState(fahrzeugArt = "PKW", hersteller = "VW", farbe = "rot")
        val parsed = ParsedTatData(
            fahrzeugArt = "LKW", hersteller = "MAN", farbe = "blau",
            kennzeichen = "W-CD 5678"
        )
        val merged = mergeAnalysisIntoState(
            state = state, parsed = parsed, ocrText = "text", meta = null, colorEstimate = ""
        )
        assertEquals("LKW", merged.fahrzeugArt)
        assertEquals("MAN", merged.hersteller)
        assertEquals("blau", merged.farbe)
        assertEquals("W-CD 5678", merged.kennzeichen)
        assertEquals("text", merged.ocrText)
    }

    @Test
    fun `Farbe faellt auf die Pixel-Schaetzung zurueck`() {
        val merged = mergeAnalysisIntoState(
            state = TatUiState(farbe = ""),
            parsed = ParsedTatData(),           // OCR erkennt keine Farbe
            ocrText = "",
            meta = null,
            colorEstimate = "silber"            // Schätzung aus Bildpixeln
        )
        assertEquals("silber", merged.farbe)
    }

    @Test
    fun `OCR-Farbe hat Vorrang vor der Pixel-Schaetzung`() {
        val merged = mergeAnalysisIntoState(
            state = TatUiState(farbe = ""),
            parsed = ParsedTatData(farbe = "rot"),
            ocrText = "",
            meta = null,
            colorEstimate = "silber"
        )
        assertEquals("rot", merged.farbe)
    }

    @Test
    fun `EXIF-Adresse und Aufnahmezeit fuellen leere Felder`() {
        val merged = mergeAnalysisIntoState(
            state = TatUiState(adresse = "", tatzeit = ""),
            parsed = ParsedTatData(),
            ocrText = "",
            meta = PhotoMeta(adresse = "Hauptstraße 5", dateTime = "02.02.2026 09:30"),
            colorEstimate = ""
        )
        assertEquals("Hauptstraße 5", merged.adresse)
        assertEquals("02.02.2026 09:30", merged.tatzeit)
    }

    @Test
    fun `EXIF-Aufnahmezeit schlaegt die OCR-Tatzeit`() {
        val merged = mergeAnalysisIntoState(
            state = TatUiState(tatzeit = ""),
            parsed = ParsedTatData(tatzeit = "03.03.2026 08:00"),
            ocrText = "",
            meta = PhotoMeta(dateTime = "02.02.2026 09:30"),
            colorEstimate = ""
        )
        assertEquals("02.02.2026 09:30", merged.tatzeit)
    }

    @Test
    fun `OCR-Tatzeit wird ohne EXIF uebernommen`() {
        val merged = mergeAnalysisIntoState(
            state = TatUiState(tatzeit = ""),
            parsed = ParsedTatData(tatzeit = "03.03.2026 08:00"),
            ocrText = "",
            meta = null,
            colorEstimate = ""
        )
        assertEquals("03.03.2026 08:00", merged.tatzeit)
    }

    @Test
    fun `Merge veraendert photoFileName und status nicht`() {
        // Beide Felder setzt bewusst erst der Aufrufer (analyzeAsMainPhoto),
        // nicht die reine Merge-Funktion.
        val state = TatUiState(photoFileName = "alt.jpg", status = "Foto wird analysiert …")
        val merged = mergeAnalysisIntoState(
            state = state, parsed = ParsedTatData(), ocrText = "", meta = null, colorEstimate = ""
        )
        assertEquals("alt.jpg", merged.photoFileName)
        assertEquals("Foto wird analysiert …", merged.status)
    }
}
