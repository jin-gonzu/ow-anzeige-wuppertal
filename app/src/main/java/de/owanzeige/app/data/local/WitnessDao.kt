package de.owanzeige.app.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * DAO für die Zeugendaten. Es gibt nur eine Zeile (Singleton), deshalb
 * liefern die Abfragen direkt den einzelnen Datensatz bzw. null.
 */
@Dao
interface WitnessDao {

    /** Der gespeicherte Zeugen-Datensatz (null, wenn noch nichts erfasst wurde). */
    @Query("SELECT * FROM witness LIMIT 1")
    fun observe(): Flow<WitnessEntity?>

    /** Speichert die Zeugendaten; die Singleton-Zeile wird dabei aktualisiert. */
    @Upsert
    suspend fun upsert(witness: WitnessEntity)

    /** Löscht die Zeugendaten (z. B. wenn der Nutzer alles zurücksetzen möchte). */
    @Query("DELETE FROM witness")
    suspend fun deleteAll()
}
