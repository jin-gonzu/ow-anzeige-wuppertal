package de.owanzeige.app.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * DAO für die Fotos eines Vorgangs (Tabelle "tat_photo").
 * Ein Vorgang kann mehrere Fotos haben – sortiert nach [TatPhotoEntity.sortOrder].
 */
@Dao
interface TatPhotoDao {

    /** Alle Fotos eines Vorgangs, erstes (Haupt-)Foto zuerst. */
    @Query("SELECT * FROM tat_photo WHERE categoryId = :categoryId ORDER BY sortOrder, id")
    fun observeForCategory(categoryId: String): Flow<List<TatPhotoEntity>>

    /** Wie [observeForCategory], aber als Einmal-Abfrage (ohne Live-Updates). */
    @Query("SELECT * FROM tat_photo WHERE categoryId = :categoryId ORDER BY sortOrder, id")
    suspend fun listForCategory(categoryId: String): List<TatPhotoEntity>

    /** Speichert ein Foto; bei vorhandener id wird aktualisiert. Liefert die id zurück. */
    @Upsert
    suspend fun upsert(photo: TatPhotoEntity): Long

    /** Löscht ein Foto anhand seiner id. */
    @Query("DELETE FROM tat_photo WHERE id = :id")
    suspend fun deleteById(id: Long)

    /** Eine Foto-Zeile anhand der id (null, wenn nicht vorhanden). */
    @Query("SELECT * FROM tat_photo WHERE id = :id")
    suspend fun byId(id: Long): TatPhotoEntity?

    /**
     * Höchste vorhandene sortOrder eines Vorgangs (-1, wenn noch kein Foto
     * existiert) – Basis für die Sortierung des nächsten Fotos am Ende.
     */
    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM tat_photo WHERE categoryId = :categoryId")
    suspend fun maxSortOrder(categoryId: String): Int
}
