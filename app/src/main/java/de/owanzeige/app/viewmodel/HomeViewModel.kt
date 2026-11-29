package de.owanzeige.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.owanzeige.app.data.CategoryCatalog
import de.owanzeige.app.data.model.Category
import de.owanzeige.app.data.model.DraftUiModel
import de.owanzeige.app.data.repository.DraftRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * ViewModel für den StartScreen.
 * AndroidViewModel bekommt die Application mit – darüber kommen wir an den
 * Context für das Repository (Datenbank). Das ViewModel überlebt
 * Konfigurationsänderungen (z. B. Drehen des Geräts).
 */
class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = DraftRepository.get(application)

    /** Alle Kategorien – kommen aus dem statischen Katalog. */
    val categories: List<Category> = CategoryCatalog.categories

    /**
     * Die 3 zuletzt bearbeiteten Entwürfe für die Vorschau auf dem StartScreen.
     * stateIn wandelt den Flow in einen StateFlow um, den Compose mit
     * collectAsState() beobachten kann.
     */
    val recentDrafts: StateFlow<List<DraftUiModel>> =
        repository.observeAll()
            .map { it.take(3) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )
}
