package de.owanzeige.app.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import de.owanzeige.app.data.local.TatDataEntity
import de.owanzeige.app.data.local.TatPhotoEntity
import de.owanzeige.app.data.repository.TatDataRepository
import de.owanzeige.app.util.OcrParser
import de.owanzeige.app.util.PhotoCompressor
import de.owanzeige.app.util.PhotoMeta
import de.owanzeige.app.util.PhotoMetadata
import de.owanzeige.app.util.VehicleColorEstimator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

/**
 * Zustand der Tat-/Fahrzeugdaten (aus dem Foto per OCR erkannt, vom Nutzer
 * editierbar). Alle Felder sind einfache Strings, Änderungen werden sofort
 * lokal gespeichert.
 */
data class TatUiState(
    val adresse: String = "",
    val tatzeit: String = "",   // Tatzeit (Feststellung)
    val fahrzeugArt: String = "",
    val hersteller: String = "",
    val farbe: String = "",
    val kennzeichen: String = "",
    val tatbestand: String = "",
    val ocrText: String = "",        // kompletter erkannter Text (Nachvollziehbarkeit)
    val photoFileName: String = "",  // Hauptfoto im app-privaten Dauerspeicher
    val status: String = "",         // z. B. "Foto wird analysiert …" / Fehlermeldung
    val updatedAt: Long? = null
)

/**
 * ViewModel für die Foto-Auswertung auf dem Kategorie-Detail-Screen.
 * categoryId kommt über die SavedStateHandle aus der Navigation.
 *
 * Ein Vorgang kann MEHRERE Fotos haben (Mehrfachauswahl aus der Galerie):
 * Das erste Foto ist das „Hauptfoto" – auf seiner Basis laufen OCR,
 * EXIF-Auswertung (GPS/Aufnahmezeit) und Farbschätzung. Alle weiteren Fotos
 * sind reine Anhänge (komprimiert, aber ohne erneute OCR-Analyse).
 *
 * Alle Fotos werden beim Übernehmen so komprimiert, dass sie später über das
 * Stadt-Formular hochgeladen werden können (Limit dort: 5 MB pro Bild).
 * Fotos liegen im app-privaten Dauerspeicher (filesDir/tat_photos), damit sie
 * nicht vom System gelöscht werden.
 */
class TatDataViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val repository = TatDataRepository.get(application)
    private val categoryId: String = checkNotNull(savedStateHandle["categoryId"])

    private val _uiState = MutableStateFlow(TatUiState())
    val uiState: StateFlow<TatUiState> = _uiState.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TatUiState()
    )

    /** Alle Fotos des Vorgangs, erstes (Haupt-)Foto zuerst. */
    private val _photos = MutableStateFlow<List<TatPhotoEntity>>(emptyList())
    val photos: StateFlow<List<TatPhotoEntity>> = _photos.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    init {
        viewModelScope.launch {
            repository.observe(categoryId).collect { tat ->
                // Rebuild aus der DB – der Statustext existiert nicht in der
                // DB und wird deshalb bewusst aus dem aktuellen Zustand
                // erhalten (Details: uiStateFromDb). update {} statt direktem
                // Schreiben: Der Import schreibt parallel vom IO-Dispatcher,
                // update {} (atomares CAS) verhindert Lost Updates.
                _uiState.update { current -> uiStateFromDb(tat, current.status) }
            }
        }
        viewModelScope.launch {
            repository.observePhotos(categoryId).collect { _photos.value = it }
        }
    }

    fun onAdresseChange(v: String) = update { it.copy(adresse = v) }
    fun onTatzeitChange(v: String) = update { it.copy(tatzeit = v) }
    fun onFahrzeugArtChange(v: String) = update { it.copy(fahrzeugArt = v) }
    fun onHerstellerChange(v: String) = update { it.copy(hersteller = v) }
    fun onFarbeChange(v: String) = update { it.copy(farbe = v) }
    fun onKennzeichenChange(v: String) = update { it.copy(kennzeichen = v) }
    fun onTatbestandChange(v: String) = update { it.copy(tatbestand = v) }

    private fun update(transform: (TatUiState) -> TatUiState) {
        _uiState.update(transform)
        save()
    }

    /**
     * Wird nach erfolgreichem Foto-Schießen aufgerufen: Foto liegt als Uri vor
     * (Datei im app-privaten Dauerspeicher, siehe PhotoCaptureCard). Das Foto
     * wird komprimiert (< 5 MB) und wie ein Galeriefoto importiert.
     *
     * @param photoUri FileProvider-Uri der aufgenommenen Datei
     */
    fun onPhotoTaken(photoUri: Uri) {
        viewModelScope.launch { importPhotos(listOf(photoUri), fromCamera = true) }
    }

    /**
     * Wird nach der Mehrfachauswahl aus der Galerie aufgerufen. Jedes Bild wird
     * bytesgenau in den app-privaten Dauerspeicher kopiert (inkl. EXIF wie GPS
     * und Aufnahmezeit – das Original in der Galerie bleibt unverändert), dann
     * komprimiert (< 5 MB) und als Foto des Vorgangs gespeichert.
     *
     * @param sourceUris Content-URIs der in der Galerie ausgewählten Bilder
     */
    fun onPhotosPicked(sourceUris: List<Uri>) {
        viewModelScope.launch { importPhotos(sourceUris, fromCamera = false) }
    }

    /**
     * Löscht ein Foto des Vorgangs: Datenbank-Zeile und Datei werden entfernt.
     * War es das Hauptfoto, übernimmt das nächstbeste verbleibende Foto diese
     * Rolle (ohne erneute OCR-Analyse – die erkannten Felder bleiben stehen).
     *
     * @param photo das zu löschende Foto
     */
    fun deletePhoto(photo: TatPhotoEntity) {
        viewModelScope.launch {
            repository.deletePhoto(photo.id)
            photoFileFor(photo.fileName)?.delete()
            if (_uiState.value.photoFileName == photo.fileName) {
                val nextMain = repository.photosOnce(categoryId).firstOrNull()?.fileName ?: ""
                _uiState.update { it.copy(photoFileName = nextMain) }
                save()
            }
        }
    }

    /**
     * Gemeinsamer Import für Kamera- und Galeriefotos:
     *  1. Datei in den app-privaten Dauerspeicher bringen (Kamera: liegt schon
     *     dort; Galerie: Kopie anlegen).
     *  2. EXIF-Metadaten lesen, BEVOR komprimiert wird – beim Neu-Kodieren
     *     gehen sie verloren.
     *  3. Foto auf < 5 MB komprimieren (Stadt-Formular-Limit).
     *  4. Foto in der Datenbank registrieren.
     *  5. Nur wenn noch kein Hauptfoto existiert: OCR + EXIF + Farbschätzung
     *     auswerten und in die editierbaren Felder übernehmen.
     */
    private suspend fun importPhotos(uris: List<Uri>, fromCamera: Boolean) {
        if (uris.isEmpty()) return
        _uiState.update { it.copy(status = STATUS_IMPORTING) }
        val context = getApplication<Application>()

        // Kompletter Import (Kopieren, EXIF, Komprimierung, DB) auf dem IO-
        // Dispatcher: Dekodieren und Schreiben großer Kamera-Fotos auf dem
        // Main-Thread würde die UI sichtbar ruckeln lassen. StateFlow-Updates
        // sind threadsicher, der Wechsel ist also unproblematisch.
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "tat_photos").apply { mkdirs() }
            var imported = 0
            var error: String = ""
            var compressionFailed = false

            for ((index, uri) in uris.withIndex()) {
                // Aufräumen im Fehlerfall: Datei und Registrierung müssen
                // synchron bleiben – eine nur teilweise kopierte Galerie-Datei
                // oder ein nicht registriertes Kamera-Foto wird wieder
                // gelöscht, damit keine verwaisten Dateien im Dauerspeicher
                // liegen bleiben.
                var file: File? = null
                var registered = false
                try {
                    val f = if (fromCamera) {
                        // Kamera-Foto: liegt bereits im Dauerspeicher (FileProvider).
                        File(uri.path ?: throw IllegalStateException("Ungültige Foto-Uri"))
                    } else {
                        // Galerie-Bild: Kopie im app-privaten Dauerspeicher anlegen,
                        // damit es unabhängig von der Galerie dauerhaft verfügbar ist.
                        // Die Endung richtet sich nach dem tatsächlichen Bildtyp
                        // (JPEG, PNG, HEIC, …), nicht pauschal nach „jpg".
                        val mime = context.contentResolver.getType(uri)
                        val target = File(
                            dir,
                            "tat_galerie_${System.currentTimeMillis()}_$index." +
                                    imageExtensionForMime(mime)
                        )
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            target.outputStream().use { output -> input.copyTo(output) }
                        } ?: throw IllegalStateException("Bild konnte nicht geöffnet werden")
                        target
                    }
                    file = f

                    // EXIF zuerst lesen (GPS/Aufnahmezeit) – nur für den Hauptfoto-Kandidaten
                    // nötig, da nur dessen Metadaten in die Felder übernommen werden.
                    val isMainCandidate = _uiState.value.photoFileName.isBlank()
                    val meta = if (isMainCandidate) PhotoMetadata.read(context, f) else null

                    // Komprimieren, damit der Upload im Stadt-Formular (max. 5 MB) klappt.
                    // Schlägt das fehl (z. B. nicht dekodierbares Bild), wird das Foto
                    // trotzdem gespeichert, aber der Nutzer muss gewarnt werden –
                    // sonst scheitert der Upload später stumm.
                    if (!PhotoCompressor.ensureUnderLimit(f)) {
                        compressionFailed = true
                    }

                    repository.addPhoto(categoryId, f.name)
                    registered = true
                    imported++

                    if (isMainCandidate) {
                        analyzeAsMainPhoto(f, text = null, meta = meta)
                    }
                } catch (e: Exception) {
                    // Nur aufräumen, solange die Datei noch NICHT registriert
                    // ist – nach addPhoto gehört sie dem Vorgang und bleibt.
                    if (!registered) {
                        file?.delete()
                    }
                    error = e.message ?: "unbekannter Fehler"
                }
            }

            // Import-Ergebnis in den Status übernehmen. Die Regeln (Fehler vor
            // Warnung, Analyse-Meldung bleibt stehen) steckt in der reinen,
            // getesteten Funktion endOfImportStatus. update {} hält Lesen und
            // Schreiben atomar – kein Check-then-Act gegenüber dem Main-Thread.
            _uiState.update { current ->
                val endStatus = endOfImportStatus(imported, error, compressionFailed, current.status)
                if (endStatus != current.status) current.copy(status = endStatus) else current
            }
        }
    }

    /**
     * Wertet das Hauptfoto aus und übernimmt die Ergebnisse in die editierbaren
     * Felder: OCR-Text heuristisch parsen (Kennzeichen, Hersteller, …), Farbe
     * aus den Pixeln schätzen (falls die OCR sie nicht als Text findet) und
     * Adresse/Tatzeit aus den EXIF-Metadaten übernehmen.
     *
     * @param file die (bereits komprimierte) Foto-Datei im Dauerspeicher
     * @param text bereits erkannter OCR-Text oder null (dann wird hier erkannt)
     * @param meta  vorher gelesene EXIF-Metadaten oder null
     */
    private suspend fun analyzeAsMainPhoto(file: File, text: String?, meta: PhotoMeta?) {
        _uiState.update { it.copy(status = "Foto wird analysiert …") }
        try {
            val context = getApplication<Application>()
            // OCR lokal per ML Kit (on-device – das Foto verlässt das Gerät nicht).
            val ocrText = text ?: run {
                val image = InputImage.fromFilePath(context, Uri.fromFile(file))
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                try {
                    suspendCancellableCoroutine { cont ->
                        recognizer.process(image)
                            .addOnSuccessListener { cont.resume(it.text) }
                            .addOnFailureListener { cont.resume("") }
                        // ViewModel weg (Screen verlassen)? Dann den nativen
                        // Recognizer sofort freigeben, statt ihn zu leaken.
                        cont.invokeOnCancellation { recognizer.close() }
                    }
                } finally {
                    // close() ist idempotent – auch nach einem Abbruch sicher.
                    recognizer.close()
                }
            }
            val parsed = OcrParser.parse(ocrText)

            // Farbe: Die OCR findet sie praktisch nie als Text auf dem Foto –
            // deshalb wird sie zusätzlich aus den Pixeln geschätzt (best-effort,
            // der Nutzer prüft und korrigiert wie bei allen Feldern). Nur nötig,
            // wenn die OCR sie nicht erkannt hat.
            val colorEstimate = if (parsed.farbe.isBlank()) {
                VehicleColorEstimator.estimateFromFile(file) ?: ""
            } else {
                ""
            }

            // Ergebnisse in die Felder mischen – ohne bereits eingegebene
            // Nutzereingaben mit leeren Erkennungen zu überschreiben
            // (Regeln in der reinen, getesteten Funktion mergeAnalysisIntoState).
            // Adresse und Zeitpunkt kommen bevorzugt aus den EXIF-Metadaten.
            // update {} hält das Einmischen atomar: Eine parallel laufende
            // Nutzereingabe (Main-Thread) kann dabei nicht verloren gehen.
            _uiState.update { current ->
                val merged = mergeAnalysisIntoState(
                    state = current,
                    parsed = parsed,
                    ocrText = ocrText,
                    meta = meta,
                    colorEstimate = colorEstimate
                )
                merged.copy(
                    photoFileName = file.name,
                    status = if (ocrText.isBlank()) "Kein Text auf dem Foto erkannt." else ""
                )
            }
            save()
        } catch (e: Exception) {
            _uiState.update {
                it.copy(status = "Foto konnte nicht analysiert werden: ${e.message}")
            }
        }
    }

    /**
     * Löst die Datei eines gespeicherten Fotos anhand des Dateinamens auf.
     * Zuerst wird der Dauerspeicher (filesDir) geprüft, danach aus Kompatibilität
     * mit älteren Einträgen der Cache-Ordner.
     *
     * @param fileName in der Datenbank gespeicherter Dateiname (leer = kein Foto)
     * @return die Foto-Datei oder null, wenn sie nicht (mehr) existiert
     */
    fun photoFileFor(fileName: String): File? {
        if (fileName.isBlank()) return null
        val context = getApplication<Application>()
        val persistent = File(File(context.filesDir, "tat_photos"), fileName)
        if (persistent.exists()) return persistent
        // Fallback: Fotos, die vor diesem Fix noch im Cache lagen.
        val cached = File(File(context.cacheDir, "tat_photos"), fileName)
        if (cached.exists()) return cached
        return null
    }

    /** Schreibt den aktuellen Stand in die lokale Room-Datenbank. */
    private fun save() {
        viewModelScope.launch {
            val s = _uiState.value
            repository.save(
                TatDataEntity(
                    categoryId = categoryId,
                    adresse = s.adresse,
                    tatzeit = s.tatzeit,
                    fahrzeugArt = s.fahrzeugArt,
                    hersteller = s.hersteller,
                    farbe = s.farbe,
                    kennzeichen = s.kennzeichen,
                    tatbestand = s.tatbestand,
                    ocrText = s.ocrText,
                    photoFileName = s.photoFileName
                )
            )
            // Nur updatedAt zurückmelden – NICHT den ganzen (mittlerweile
            // veralteten) Snapshot s: Der Nutzer kann während der DB-Operation
            // weitergetippt haben; einZurückschreiben von s würde seine
            // Eingaben still löschen. update {} mischt nur das Zeitfeld ein.
            _uiState.update { it.copy(updatedAt = System.currentTimeMillis()) }
        }
    }
}
