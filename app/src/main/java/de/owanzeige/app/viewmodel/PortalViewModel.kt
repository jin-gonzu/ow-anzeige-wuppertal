package de.owanzeige.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import de.owanzeige.app.data.CategoryCatalog
import de.owanzeige.app.data.local.DraftEntity
import de.owanzeige.app.data.local.TatDataEntity
import de.owanzeige.app.data.local.WitnessEntity
import de.owanzeige.app.data.model.Category
import de.owanzeige.app.data.repository.DraftRepository
import de.owanzeige.app.data.repository.TatDataRepository
import de.owanzeige.app.data.repository.WitnessRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

/**
 * ViewModel für den Portal-Screen: liefert die Kategorie, den lokal
 * gespeicherten Entwurf (Notizen) und die Zeugendaten, damit sie neben der
 * WebView angezeigt und feldweise kopiert werden können (Seite „Zeugendaten“
 * im Formular). Die categoryId kommt aus der Navigation
 * (Route "portal/{categoryId}").
 */
class PortalViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val repository = DraftRepository.get(application)
    private val witnessRepository = WitnessRepository.get(application)
    private val tatDataRepository = TatDataRepository.get(application)

    private val categoryId: String = savedStateHandle["categoryId"] ?: ""

    /** Die Kategorie, zu der die Anzeige gehören soll (null, falls unbekannt). */
    val category: Category? =
        categoryId.takeIf { it.isNotBlank() }
            ?.let { id -> CategoryCatalog.byId(id) }

    /** Der gespeicherte Entwurf (null, wenn noch nichts erfasst wurde). */
    val draft: StateFlow<DraftEntity?> =
        (if (categoryId.isNotBlank()) repository.observeDraft(categoryId) else flowOf(null))
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = null
            )

    /** Die gespeicherten Zeugendaten (null, wenn noch nichts erfasst wurde). */
    val witness: StateFlow<WitnessEntity?> =
        witnessRepository.observeWitness()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = null
            )

    /** Die Tat-/Fahrzeugdaten aus dem Foto-OCR zu dieser Kategorie (null, wenn keins). */
    val tatData: StateFlow<TatDataEntity?> =
        (if (categoryId.isNotBlank()) tatDataRepository.observe(categoryId) else flowOf(null))
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = null
            )
}
