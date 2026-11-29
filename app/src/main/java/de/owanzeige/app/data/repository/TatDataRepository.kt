package de.owanzeige.app.data.repository

import android.content.Context
import de.owanzeige.app.data.local.AppDatabase
import de.owanzeige.app.data.local.TatDataDao
import de.owanzeige.app.data.local.TatDataEntity
import kotlinx.coroutines.flow.Flow

/**
 * Repository für die Tat-/Fahrzeugdaten – die EINZIGE Stelle, die für die
 * Tabelle "tat_data" mit der Datenbank spricht. Alles bleibt lokal auf dem Gerät.
 */
class TatDataRepository private constructor(context: Context) {

    private val dao: TatDataDao = AppDatabase.get(context).tatDataDao()

    /** Tat-Daten zu einer Kategorie (null, wenn noch nichts erfasst wurde). */
    fun observe(categoryId: String): Flow<TatDataEntity?> =
        dao.observe(categoryId)

    /** Speichert die Tat-Daten lokal auf dem Gerät. */
    suspend fun save(tatData: TatDataEntity) {
        dao.upsert(tatData.copy(updatedAt = System.currentTimeMillis()))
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
