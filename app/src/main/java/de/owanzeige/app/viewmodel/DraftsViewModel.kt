package de.owanzeige.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.owanzeige.app.data.model.DraftUiModel
import de.owanzeige.app.data.repository.DraftRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/**
 * ViewModel für die Entwürfe/Verlauf-Ansicht:
 * zeigt alle lokal gespeicherten Bearbeitungsstände, neueste zuerst.
 */
class DraftsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = DraftRepository.get(application)

    /** Alle Entwürfe als StateFlow für den Screen. */
    val drafts: StateFlow<List<DraftUiModel>> =
        repository.observeAll()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )
}
