package de.owanzeige.app.data.repository

import android.content.Context
import de.owanzeige.app.data.local.AppDatabase
import de.owanzeige.app.data.local.WitnessDao
import de.owanzeige.app.data.local.WitnessEntity
import kotlinx.coroutines.flow.Flow

/**
 * Repository für die Zeugendaten – die EINZIGE Stelle, die für die
 * Zeugen-Tabelle mit der Datenbank spricht (analog zum DraftRepository).
 * Alle Daten bleiben lokal auf dem Gerät.
 */
class WitnessRepository private constructor(context: Context) {

    private val dao: WitnessDao = AppDatabase.get(context).witnessDao()

    /** Der gespeicherte Zeugen-Datensatz (null, wenn noch nichts erfasst wurde). */
    fun observeWitness(): Flow<WitnessEntity?> =
        dao.observe()

    /** Speichert die Zeugendaten lokal auf dem Gerät (Singleton-Zeile). */
    suspend fun save(witness: WitnessEntity) {
        dao.upsert(witness.copy(updatedAt = System.currentTimeMillis()))
    }

    companion object {
        @Volatile
        private var instance: WitnessRepository? = null

        fun get(context: Context): WitnessRepository =
            instance ?: synchronized(this) {
                instance ?: WitnessRepository(context.applicationContext).also { instance = it }
            }
    }
}
