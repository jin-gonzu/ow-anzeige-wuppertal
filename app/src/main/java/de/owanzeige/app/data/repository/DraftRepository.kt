package de.owanzeige.app.data.repository

import android.content.Context
import de.owanzeige.app.data.CategoryCatalog
import de.owanzeige.app.data.local.AppDatabase
import de.owanzeige.app.data.local.DraftDao
import de.owanzeige.app.data.local.DraftEntity
import de.owanzeige.app.data.local.checkedIndices
import de.owanzeige.app.data.local.toCsv
import de.owanzeige.app.data.model.DraftUiModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Das Repository ist die EINZIGE Stelle, die mit der Datenbank spricht.
 * ViewModels und UI kennen die Datenbank nicht direkt – das ist die
 * saubere Trennung der MVVM-Architektur (UI → ViewModel → Repository → Datenbank).
 */
class DraftRepository private constructor(context: Context) {

    private val dao: DraftDao = AppDatabase.get(context).draftDao()

    /** Alle Entwürfe als UI-Modelle, neueste zuerst (für die Verlaufsansicht). */
    fun observeAll(): Flow<List<DraftUiModel>> =
        dao.observeAll().map { entities ->
            entities.map { entity ->
                val category = CategoryCatalog.byId(entity.categoryId)
                DraftUiModel(
                    categoryId = entity.categoryId,
                    titel = category.titel,
                    checkedCount = entity.checkedIndices().size,
                    totalCount = category.checklistPunkte.size,
                    notes = entity.notes,
                    updatedAt = entity.updatedAt
                )
            }
        }

    /** Roh-Entwurf (Entity) zu einer Kategorie – für den Detail-Screen. */
    fun observeDraft(categoryId: String): Flow<DraftEntity?> =
        dao.observeByCategory(categoryId)

    /**
     * Speichert den Bearbeitungsstand einer Kategorie lokal auf dem Gerät.
     * Wird bei jedem Abhaken / jeder Texteingabe aufgerufen.
     */
    suspend fun save(
        categoryId: String,
        checked: Set<Int>,
        notes: String,
        freeText: String
    ) {
        dao.upsert(
            DraftEntity(
                categoryId = categoryId,
                checkedItems = checked.toCsv(),
                notes = notes,
                freeText = freeText,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    companion object {
        @Volatile
        private var instance: DraftRepository? = null

        fun get(context: Context): DraftRepository =
            instance ?: synchronized(this) {
                instance ?: DraftRepository(context.applicationContext).also { instance = it }
            }
    }
}
