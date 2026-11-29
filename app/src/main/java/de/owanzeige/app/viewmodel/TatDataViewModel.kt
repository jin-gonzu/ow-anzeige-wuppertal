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
import de.owanzeige.app.data.repository.TatDataRepository
import de.owanzeige.app.util.OcrParser
import de.owanzeige.app.util.PhotoMetadata
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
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
    val photoFileName: String = "",  // Foto liegt im app-privaten Cache
    val status: String = "",         // z. B. "Foto wird analysiert …" / Fehlermeldung
    val updatedAt: Long? = null
)

/**
 * ViewModel für die Foto-Auswertung auf dem Kategorie-Detail-Screen.
 * categoryId kommt über die SavedStateHandle aus der Navigation.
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

    init {
        viewModelScope.launch {
            repository.observe(categoryId).collect { tat ->
                _uiState.value = TatUiState(
                    adresse = tat?.adresse ?: "",
                    tatzeit = tat?.tatzeit ?: "",
                    fahrzeugArt = tat?.fahrzeugArt ?: "",
                    hersteller = tat?.hersteller ?: "",
                    farbe = tat?.farbe ?: "",
                    kennzeichen = tat?.kennzeichen ?: "",
                    tatbestand = tat?.tatbestand ?: "",
                    ocrText = tat?.ocrText ?: "",
                    photoFileName = tat?.photoFileName ?: "",
                    updatedAt = tat?.updatedAt?.takeIf { it > 0L }
                )
            }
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
        _uiState.value = transform(_uiState.value)
        save()
    }

    /**
     * Wird nach erfolgreichem Foto-Schießen aufgerufen: Foto liegt als Uri vor.
     * Das Foto wird lokal per ML Kit OCR analysiert (on-device, verlässt das Gerät
     * nicht), der Text heuristisch geparst und in die editierbaren Felder übernommen.
     */
    fun onPhotoTaken(photoUri: Uri) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(status = "Foto wird analysiert …")
            try {
                val context = getApplication<Application>()
                val image = InputImage.fromFilePath(context, photoUri)
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                val text = suspendCancellableCoroutine<String> { cont ->
                    recognizer.process(image)
                        .addOnSuccessListener { cont.resume(it.text) }
                        .addOnFailureListener { cont.resume("") }
                }
                val parsed = OcrParser.parse(text)
                // Auf dem Foto ist max. das Fahrzeug zu sehen – Adresse und Zeitpunkt
                // kommen aus den EXIF-Metadaten (GPS, DateTimeOriginal) und füllen die
                // Felder, die die OCR nicht liefern konnte.
                val photoFile = File(photoUri.path ?: "")
                val meta = PhotoMetadata.read(context, photoFile)
                // Tatzeit (Feststellung) wird mit der Foto-Aufnahmezeit
                // (EXIF DateTimeOriginal) vorbefüllt – der Nutzer kann sie danach ändern.
                val merged = parsed.copy(
                    adresse = parsed.adresse.ifBlank { meta.adresse },
                    tatzeit = meta.dateTime.ifBlank { parsed.tatzeit }
                )
                val fileName = photoFile.name
                _uiState.value = _uiState.value.copy(
                    adresse = merged.adresse,
                    tatzeit = merged.tatzeit,
                    fahrzeugArt = merged.fahrzeugArt,
                    hersteller = merged.hersteller,
                    farbe = merged.farbe,
                    kennzeichen = merged.kennzeichen,
                    tatbestand = merged.tatbestand,
                    ocrText = text,
                    photoFileName = fileName,
                    status = if (text.isBlank()) "Kein Text auf dem Foto erkannt." else ""
                )
                save()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(status = "Foto konnte nicht analysiert werden: ${e.message}")
            }
        }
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
            _uiState.value = s.copy(updatedAt = System.currentTimeMillis())
        }
    }
}
