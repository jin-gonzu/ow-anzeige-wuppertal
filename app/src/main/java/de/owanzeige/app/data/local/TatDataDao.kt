package de.owanzeige.app.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * DAO für die Tat-/Fahrzeugdaten (ein Datensatz pro Kategorie).
 */
@Dao
interface TatDataDao {

    /** Tat-Daten zu einer Kategorie (null, wenn noch kein Foto erfasst wurde). */
    @Query("SELECT * FROM tat_data WHERE categoryId = :categoryId")
    fun observe(categoryId: String): Flow<TatDataEntity?>

    /** Speichert die Tat-Daten; bei vorhandener categoryId wird aktualisiert. */
    @Upsert
    suspend fun upsert(tatData: TatDataEntity)
}
