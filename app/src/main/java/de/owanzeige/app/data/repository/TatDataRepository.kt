package de.owanzeige.app.data.repository

import android.content.Context
import de.owanzeige.app.data.local.AppDatabase
import de.owanzeige.app.data.local.TatDataDao
import de.owanzeige.app.data.local.TatDataEntity
import de.owanzeige.app.data.local.TatPhotoDao
import de.owanzeige.app.data.local.TatPhotoEntity
import kotlinx.coroutines.flow.Flow

/**
 * Repository für die Tat-/Fahrzeugdaten – die EINZIGE Stelle, die für die
 * Tabellen "tat_data" und "tat_photo" mit der Datenbank spricht.
 * Alles bleibt lokal auf dem Gerät.
 */
class TatDataRepository private constructor(context: Context) {

    private val dao: TatDataDao = AppDatabase.get(context).tatDataDao()
    private val photoDao: TatPhotoDao = AppDatabase.get(context).tatPhotoDao()

    /** Tat-Daten zu einer Kategorie (null, wenn noch nichts erfasst wurde). */
    fun observe(categoryId: String): Flow<TatDataEntity?> = dao.observe(categoryId)

    /** Speichert die Tat-Daten lokal auf dem Gerät. */
    suspend fun save(tatData: TatDataEntity) {
        dao.upsert(tatData.copy(updatedAt = System.currentTimeMillis()))
    }

    /** Alle Fotos eines Vorgangs, erstes (Haupt-)Foto zuerst. */
    fun observePhotos(categoryId: String): Flow<List<TatPhotoEntity>> =
        photoDao.observeForCategory(categoryId)

    /** Wie [observePhotos], aber als Einmal-Abfrage ohne Live-Updates. */
    suspend fun photosOnce(categoryId: String): List<TatPhotoEntity> =
        photoDao.listForCategory(categoryId)

    /**
     * Fügt ein Foto am Ende der Foto-Liste eines Vorgangs hinzu.
     * Die Sortierung wird automatisch hinter dem bisher letzten Foto vergeben.
     *
     * @return id der neu angelegten Foto-Zeile
     */
    suspend fun addPhoto(categoryId: String, fileName: String): Long {
        val nextSort = photoDao.maxSortOrder(categoryId) + 1
        return photoDao.upsert(
            TatPhotoEntity(
                categoryId = categoryId,
                fileName = fileName,
                sortOrder = nextSort,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    /**
     * Löscht ein Foto aus der Datenbank.
     *
     * @param id id des Fotos
     * @return die gelöschte Foto-Zeile oder null, wenn es nicht existierte
     */
    suspend fun deletePhoto(id: Long): TatPhotoEntity? {
        val photo = photoDao.byId(id) ?: return null
        photoDao.deleteById(id)
        return photo
    }

    companion object {
        @Volatile
        private var instance: TatDataRepository? = null

        fun get(context: Context): TatDataRepository =
            instance ?: synchronized(this) {
                instance ?: TatDataRepository(context.applicationContext).also { instance = it }
            }
    }
}
