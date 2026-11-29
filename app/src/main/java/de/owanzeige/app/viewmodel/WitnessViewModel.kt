package de.owanzeige.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.owanzeige.app.data.local.WitnessEntity
import de.owanzeige.app.data.repository.WitnessRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Zustand des Zeugendaten-Screens (immutable Datenklasse – die UI liest nur,
 * Änderungen laufen über die Funktionen des ViewModels). Jedes Feld entspricht
 * einem Einzelfeld auf der Seite „Zeugendaten“ im offiziellen Formular.
 */
data class WitnessUiState(
    val familienname: String = "",
    val vorname: String = "",
    val geburtsdatum: String = "",        // Format: TT.MM.JJJJ
    val plz: String = "",
    val ort: String = "",
    val strasseHausnummer: String = "",
    val updatedAt: Long? = null           // wann zuletzt lokal gespeichert (null = noch nie)
)

/**
 * ViewModel für den Zeugendaten-Screen: lädt die lokal gespeicherten Zeugendaten
 * und speichert jede Änderung sofort wieder in die Room-Datenbank (lokal auf
 * dem Gerät) – so sind die Angaben beim Ausfüllen des Online-Formulars griffbereit.
 */
class WitnessViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WitnessRepository.get(application)

    private val _uiState = MutableStateFlow(WitnessUiState())

    /** Kombinierter UI-Zustand für den Screen. */
    val uiState: StateFlow<WitnessUiState> =
        _uiState.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = WitnessUiState()
        )

    init {
        // Sobald der Screen offen ist, gespeicherte Zeugendaten aus der Datenbank laden.
        viewModelScope.launch {
            repository.observeWitness().collect { witness ->
                _uiState.value = WitnessUiState(
                    familienname = witness?.familienname ?: "",
                    vorname = witness?.vorname ?: "",
                    geburtsdatum = witness?.geburtsdatum ?: "",
                    plz = witness?.plz ?: "",
                    ort = witness?.ort ?: "",
                    strasseHausnummer = witness?.strasseHausnummer ?: "",
                    updatedAt = witness?.updatedAt?.takeIf { it > 0L }
                )
            }
        }
    }

    fun onFamiliennameChange(text: String) = update { it.copy(familienname = text) }

    fun onVornameChange(text: String) = update { it.copy(vorname = text) }

    fun onGeburtsdatumChange(text: String) = update { it.copy(geburtsdatum = text) }

    fun onPlzChange(text: String) = update { it.copy(plz = text) }

    fun onOrtChange(text: String) = update { it.copy(ort = text) }

    fun onStrasseHausnummerChange(text: String) = update { it.copy(strasseHausnummer = text) }

    /** Aktualisiert ein Feld und speichert den Stand lokal. */
    private fun update(transform: (WitnessUiState) -> WitnessUiState) {
        _uiState.value = transform(_uiState.value)
        save()
    }

    /** Schreibt den aktuellen Stand in die lokale Room-Datenbank. */
    private fun save() {
        viewModelScope.launch {
            val s = _uiState.value
            repository.save(
                WitnessEntity(
                    familienname = s.familienname,
                    vorname = s.vorname,
                    geburtsdatum = s.geburtsdatum,
                    plz = s.plz,
                    ort = s.ort,
                    strasseHausnummer = s.strasseHausnummer
                )
            )
            _uiState.value = s.copy(updatedAt = System.currentTimeMillis())
        }
    }
}
