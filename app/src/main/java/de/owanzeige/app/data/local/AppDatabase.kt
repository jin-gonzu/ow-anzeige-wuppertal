package de.owanzeige.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Die Room-Datenbank der App. Room liegt als Abstraktionsschicht über SQLite –
 * wir schreiben kein SQL von Hand, sondern arbeiten mit Entities und DAOs.
 *
 * version = 2: Neu dazugekommen ist die Tabelle "witness" (Zeugendaten).
 * Bei Änderungen am Datenbankschema später die Version erhöhen
 * und eine Migration ergänzen.
 */
// exportSchema = false: Wir verzichten auf den JSON-Schema-Export (nötig für
// Migrationstests) – spart eine KSP-Warnung und ist für diese App nicht nötig.
@Database(entities = [DraftEntity::class, WitnessEntity::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    abstract fun draftDao(): DraftDao

    abstract fun witnessDao(): WitnessDao

    companion object {
        /**
         * Migration 1 → 2: legt die Tabelle für die Zeugendaten an.
         * Bestehende Entwürfe (Tabelle "drafts") bleiben erhalten.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `witness` (" +
                            "`id` TEXT NOT NULL, " +
                            "`familienname` TEXT NOT NULL, " +
                            "`vorname` TEXT NOT NULL, " +
                            "`geburtsdatum` TEXT NOT NULL, " +
                            "`plz` TEXT NOT NULL, " +
                            "`ort` TEXT NOT NULL, " +
                            "`strasseHausnummer` TEXT NOT NULL, " +
                            "`updatedAt` INTEGER NOT NULL, " +
                            "PRIMARY KEY(`id`))"
                )
            }
        }

        // @Volatile: alle Threads sehen sofort die aktuellste Instanz.
        @Volatile
        private var instance: AppDatabase? = null

        /**
         * Liefert die einzige Datenbank-Instanz der App (Singleton-Muster).
         * synchronized stellt sicher, dass nie zwei Threads gleichzeitig
         * eine Datenbank öffnen.
         */
        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "ow_anzeige_db"   // Dateiname der SQLite-Datenbank auf dem Gerät
                )
                    // Migrationen: bei neuer Version werden die bestehenden Daten
                    // nicht gelöscht, sondern per Migration überführt.
                    .addMigrations(MIGRATION_1_2)
                    .build().also { instance = it }
            }
    }
}
