package de.owanzeige.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import de.owanzeige.app.data.CategoryCatalog
import de.owanzeige.app.data.model.Category
import de.owanzeige.app.data.local.checkedIndices
import de.owanzeige.app.data.repository.DraftRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Zustand des Kategorie-Detail-Screens (immutable Datenklasse –
 * die UI liest nur, Änderungen laufen über die Funktionen des ViewModels).
 */
data class CategoryUiState(
    val checked: Set<Int> = emptySet(),  // Indizes der abgehakten Checklistenpunkte
    val notes: String = "",              // Textnotizen
    val freeText: String = "",           // Freitext-Beschreibung (TODO LLM, siehe unten)
    val updatedAt: Long? = null          // wann zuletzt lokal gespeichert (null = noch nie)
)

/**
 * ViewModel für den Kategorie-Detail-Screen (Checkliste + Notizen + Standort).
 *
 * Die categoryId kommt über die SavedStateHandle aus der Navigation
 * (Route "detail/{categoryId}") – so überlebt sie auch Prozess-Neustarts.
 */
class CategoryViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val repository = DraftRepository.get(application)

    /** Die Kategorie selbst (statisch aus dem Katalog). */
    val category: Category =
        CategoryCatalog.byId(checkNotNull(savedStateHandle["categoryId"]) {
            "Kategorie-ID fehlt in der Navigation"
        })

    private val _checked = MutableStateFlow(setOf<Int>())
    private val _notes = MutableStateFlow("")
    private val _freeText = MutableStateFlow("")
    private val _updatedAt = MutableStateFlow<Long?>(null)

    /** Kombinierter UI-Zustand für den Screen. */
    val uiState: StateFlow<CategoryUiState> = combine(
        _checked, _notes, _freeText, _updatedAt
    ) { checked, notes, freeText, updatedAt ->
        CategoryUiState(checked, notes, freeText, updatedAt)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CategoryUiState()
    )

    init {
        // Sobald der Screen offen ist, gespeicherten Entwurf aus der Datenbank laden.
        viewModelScope.launch {
            repository.observeDraft(category.id).collect { draft ->
                _checked.value = draft?.checkedIndices() ?: emptySet()
                _notes.value = draft?.notes ?: ""
                _freeText.value = draft?.freeText ?: ""
                _updatedAt.value = draft?.updatedAt
            }
        }
    }

    /** Hakt einen Checklistenpunkt ab bzw. wieder ab und speichert lokal. */
    fun toggleItem(index: Int) {
        _checked.value = if (index in _checked.value) {
            _checked.value - index
        } else {
            _checked.value + index
        }
        save()
    }

    /** Aktualisiert die Textnotizen und speichert lokal. */
    fun onNotesChange(text: String) {
        _notes.value = text
        save()
    }

    /**
     * Aktualisiert die Freitext-Beschreibung und speichert lokal.
     * TODO (Nice-to-have): Diesen Freitext später per LLM-API in eine
     * strukturierte Vorfallbeschreibung umformulieren lassen. Dafür brauchen
     * wir dann einen Netzwerk-Call – aktuell bleibt alles lokal auf dem Gerät.
     */
    fun onFreeTextChange(text: String) {
        _freeText.value = text
        save()
    }

    /** Schreibt den aktuellen Stand in die lokale Room-Datenbank. */
    private fun save() {
        viewModelScope.launch {
            repository.save(category.id, _checked.value, _notes.value, _freeText.value)
            _updatedAt.value = System.currentTimeMillis()
        }
    }
}
