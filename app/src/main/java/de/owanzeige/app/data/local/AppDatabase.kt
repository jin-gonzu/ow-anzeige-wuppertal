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
 * version = 7: Neue Tabelle "tat_photo" – ein Vorgang kann mehrere Fotos haben
 * (Mehrfachauswahl aus der Galerie). Bestehende Einzel-Fotos aus
 * tat_data.photoFileName werden als erstes Foto übernommen.
 * Bei Änderungen am Datenbankschema später die Version erhöhen
 * und eine Migration ergänzen.
 */
// exportSchema = false: Wir verzichten auf den JSON-Schema-Export (nötig für
// Migrationstests) – spart eine KSP-Warnung und ist für diese App nicht nötig.
@Database(
    entities = [DraftEntity::class, WitnessEntity::class, TatDataEntity::class, TatPhotoEntity::class],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun draftDao(): DraftDao

    abstract fun witnessDao(): WitnessDao

    abstract fun tatDataDao(): TatDataDao

    abstract fun tatPhotoDao(): TatPhotoDao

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

        /**
         * Migration 2 → 3: legt die Tabelle für die Tat-/Fahrzeugdaten an.
         * Bestehende Daten (drafts, witness) bleiben erhalten.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `tat_data` (" +
                            "`categoryId` TEXT NOT NULL, " +
                            "`adresse` TEXT NOT NULL, " +
                            "`zeitpunkt` TEXT NOT NULL, " +
                            "`fehler1` TEXT NOT NULL, " +
                            "`fehler2` TEXT NOT NULL, " +
                            "`fahrzeugArt` TEXT NOT NULL, " +
                            "`hersteller` TEXT NOT NULL, " +
                            "`farbe` TEXT NOT NULL, " +
                            "`kennzeichen` TEXT NOT NULL, " +
                            "`tatbestand` TEXT NOT NULL, " +
                            "`ocrText` TEXT NOT NULL, " +
                            "`photoFileName` TEXT NOT NULL, " +
                            "`updatedAt` INTEGER NOT NULL, " +
                            "PRIMARY KEY(`categoryId`))"
                )
            }
        }

        /**
         * Migration 3 → 4: Spalten fehler1/fehler2 in "tat_data" werden zu
         * tatzeit/dauer umbenannt (Tabelle neu anlegen + Daten übernehmen, weil
         * SQLite auf älteren Android-Versionen kein RENAME COLUMN kann).
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `tat_data_new` (" +
                            "`categoryId` TEXT NOT NULL, " +
                            "`adresse` TEXT NOT NULL, " +
                            "`zeitpunkt` TEXT NOT NULL, " +
                            "`tatzeit` TEXT NOT NULL, " +
                            "`dauer` TEXT NOT NULL, " +
                            "`fahrzeugArt` TEXT NOT NULL, " +
                            "`hersteller` TEXT NOT NULL, " +
                            "`farbe` TEXT NOT NULL, " +
                            "`kennzeichen` TEXT NOT NULL, " +
                            "`tatbestand` TEXT NOT NULL, " +
                            "`ocrText` TEXT NOT NULL, " +
                            "`photoFileName` TEXT NOT NULL, " +
                            "`updatedAt` INTEGER NOT NULL, " +
                            "PRIMARY KEY(`categoryId`))"
                )
                db.execSQL(
                    "INSERT INTO `tat_data_new` SELECT categoryId, adresse, zeitpunkt, " +
                            "fehler1, fehler2, fahrzeugArt, hersteller, farbe, kennzeichen, " +
                            "tatbestand, ocrText, photoFileName, updatedAt FROM `tat_data`"
                )
                db.execSQL("DROP TABLE `tat_data`")
                db.execSQL("ALTER TABLE `tat_data_new` RENAME TO `tat_data`")
            }
        }

        /**
         * Migration 4 → 5: Spalte "zeitpunkt" in "tat_data" entfällt
         * (Tabelle neu anlegen + Daten übernehmen, ohne die Spalte).
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `tat_data_new` (" +
                            "`categoryId` TEXT NOT NULL, " +
                            "`adresse` TEXT NOT NULL, " +
                            "`tatzeit` TEXT NOT NULL, " +
                            "`dauer` TEXT NOT NULL, " +
                            "`fahrzeugArt` TEXT NOT NULL, " +
                            "`hersteller` TEXT NOT NULL, " +
                            "`farbe` TEXT NOT NULL, " +
                            "`kennzeichen` TEXT NOT NULL, " +
                            "`tatbestand` TEXT NOT NULL, " +
                            "`ocrText` TEXT NOT NULL, " +
                            "`photoFileName` TEXT NOT NULL, " +
                            "`updatedAt` INTEGER NOT NULL, " +
                            "PRIMARY KEY(`categoryId`))"
                )
                db.execSQL(
                    "INSERT INTO `tat_data_new` SELECT categoryId, adresse, " +
                            "tatzeit, dauer, fahrzeugArt, hersteller, farbe, kennzeichen, " +
                            "tatbestand, ocrText, photoFileName, updatedAt FROM `tat_data`"
                )
                db.execSQL("DROP TABLE `tat_data`")
                db.execSQL("ALTER TABLE `tat_data_new` RENAME TO `tat_data`")
            }
        }

        /**
         * Migration 5 → 6: Spalte "dauer" in "tat_data" entfällt
         * (Tabelle neu anlegen + Daten übernehmen, ohne die Spalte).
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `tat_data_new` (" +
                            "`categoryId` TEXT NOT NULL, " +
                            "`adresse` TEXT NOT NULL, " +
                            "`tatzeit` TEXT NOT NULL, " +
                            "`fahrzeugArt` TEXT NOT NULL, " +
                            "`hersteller` TEXT NOT NULL, " +
                            "`farbe` TEXT NOT NULL, " +
                            "`kennzeichen` TEXT NOT NULL, " +
                            "`tatbestand` TEXT NOT NULL, " +
                            "`ocrText` TEXT NOT NULL, " +
                            "`photoFileName` TEXT NOT NULL, " +
                            "`updatedAt` INTEGER NOT NULL, " +
                            "PRIMARY KEY(`categoryId`))"
                )
                db.execSQL(
                    "INSERT INTO `tat_data_new` SELECT categoryId, adresse, " +
                            "tatzeit, fahrzeugArt, hersteller, farbe, kennzeichen, " +
                            "tatbestand, ocrText, photoFileName, updatedAt FROM `tat_data`"
                )
                db.execSQL("DROP TABLE `tat_data`")
                db.execSQL("ALTER TABLE `tat_data_new` RENAME TO `tat_data`")
            }
        }

        /**
         * Migration 6 → 7: legt die Tabelle für mehrere Fotos pro Vorgang an.
         * Bestehende Einzel-Fotos (tat_data.photoFileName) werden als jeweils
         * erstes Foto (Hauptfoto, sortOrder 0) in die neue Tabelle übernommen.
         * Alle übrigen Daten bleiben unverändert.
         */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `tat_photo` (" +
                            "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "`categoryId` TEXT NOT NULL, " +
                            "`fileName` TEXT NOT NULL, " +
                            "`sortOrder` INTEGER NOT NULL, " +
                            "`createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "INSERT INTO `tat_photo` (categoryId, fileName, sortOrder, createdAt) " +
                            "SELECT categoryId, photoFileName, 0, updatedAt FROM `tat_data` " +
                            "WHERE photoFileName != ''"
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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .build().also { instance = it }
            }
    }
}
