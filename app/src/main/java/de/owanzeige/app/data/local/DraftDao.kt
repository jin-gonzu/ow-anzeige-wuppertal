package de.owanzeige.app.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * DAO = Data Access Object: die Schnittstelle zwischen Kotlin-Code und SQL.
 * Room generiert die Implementierung automatisch (deshalb "abstract"-artig als Interface).
 *
 * Flow bedeutet: Sobald sich in der Datenbank etwas ändert, bekommen alle
 * Beobachter automatisch die neuen Daten – perfekt für reaktive Compose-UIs.
 */
@Dao
interface DraftDao {

    /** Alle Entwürfe, neueste zuerst – als Flow für die Verlaufsansicht. */
    @Query("SELECT * FROM drafts ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<DraftEntity>>

    /** Ein einzelner Entwurf zu einer Kategorie (null, wenn noch keiner existiert). */
    @Query("SELECT * FROM drafts WHERE categoryId = :categoryId")
    fun observeByCategory(categoryId: String): Flow<DraftEntity?>

    /** Speichert einen Entwurf; bei vorhandener categoryId wird die Zeile aktualisiert. */
    @Upsert
    suspend fun upsert(draft: DraftEntity)

    /** Löscht den Entwurf einer Kategorie (z. B. wenn der Nutzer aufräumen möchte). */
    @Query("DELETE FROM drafts WHERE categoryId = :categoryId")
    suspend fun delete(categoryId: String)
}
