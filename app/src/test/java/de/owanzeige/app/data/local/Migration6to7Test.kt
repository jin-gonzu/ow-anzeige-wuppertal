package de.owanzeige.app.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/**
 * Migrationstest für die Room-Datenbank, konkret 6 -> 7 (Tabelle „tat_photo").
 *
 * Vorgehen: Eine Datenbank im Stand von Version 6 wird von Hand erzeugt
 * (Schema wie vor der Migration, inkl. typischer Daten), dann mit Room
 * geöffnet. Room führt MIGRATION_6_7 aus und validiert danach das komplette
 * Schema gegen die aktuellen Entities – jede Abweichung zwischen
 * Migrations-SQL und Entity-Definition (z. B. fehlendes AUTOINCREMENT)
 * lässt diesen Test scheitern.
 *
 * Robolectric emuliert dafür die Android-Runtime (inkl. SQLite) auf der JVM,
 * damit der Test ohne Emulator/Gerät läuft.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Migration6to7Test {

    private lateinit var context: Context
    private lateinit var dbFile: File
    private var db: AppDatabase? = null

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        dbFile = context.getDatabasePath("ow_anzeige_db")
        dbFile.parentFile?.mkdirs()
        dbFile.delete()   // sauberer Zustand für jeden Test
    }

    @After
    fun tearDown() {
        db?.close()
        db = null
    }

    /**
     * Legt eine Datenbank im Stand von Version 6 an – Schema und Inhalte so,
     * wie sie ein Nutzer nach den Migrationen 1 -> 6 hätte: drei Tabellen
     * (drafts, witness, tat_data), davon eine Zeile mit Einzel-Foto und
     * eine ohne Foto.
     */
    private fun createVersion6Database() {
        val db = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        // drafts (Schema seit Version 1, unverändert)
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `drafts` (" +
                    "`categoryId` TEXT NOT NULL, " +
                    "`checkedItems` TEXT NOT NULL, " +
                    "`notes` TEXT NOT NULL, " +
                    "`freeText` TEXT NOT NULL, " +
                    "`updatedAt` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`categoryId`))"
        )
        // witness (Schema wie in MIGRATION_1_2)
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
        // tat_data im Stand von Version 6 (Schema wie in MIGRATION_5_6)
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `tat_data` (" +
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
        // Vorgang MIT Einzel-Foto (wird Hauptfoto der neuen Tabelle) …
        db.execSQL(
            "INSERT INTO `tat_data` (categoryId, adresse, tatzeit, fahrzeugArt, " +
                    "hersteller, farbe, kennzeichen, tatbestand, ocrText, " +
                    "photoFileName, updatedAt) VALUES " +
                    "('halteverbot', 'Weg 1', '01.01.2026 10:00', 'PKW', 'VW', " +
                    "'rot', 'W-AB 1234', 'text', 'ocr', 'tat_alt.jpg', 123)"
        )
        // … und einer OHNE Foto (darf keine Foto-Zeile erzeugen).
        db.execSQL(
            "INSERT INTO `tat_data` (categoryId, adresse, tatzeit, fahrzeugArt, " +
                    "hersteller, farbe, kennzeichen, tatbestand, ocrText, " +
                    "photoFileName, updatedAt) VALUES " +
                    "('parken', '', '', '', '', '', '', '', '', '', 456)"
        )
        db.version = 6
        db.close()
    }

    /** Öffnet die v6-Datenbank mit Room – dabei läuft MIGRATION_6_7. */
    private fun openWithRoom(): AppDatabase {
        val room = Room.databaseBuilder(context, AppDatabase::class.java, "ow_anzeige_db")
            .addMigrations(
                AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3,
                AppDatabase.MIGRATION_3_4, AppDatabase.MIGRATION_4_5,
                AppDatabase.MIGRATION_5_6, AppDatabase.MIGRATION_6_7
            )
            .build()
        db = room
        return room
    }

    @Test
    fun `Migration 6 auf 7 uebernimmt Einzel-Fotos als Hauptfoto`() = runBlocking {
        createVersion6Database()
        val room = openWithRoom()

        // Öffnen war bereits erfolgreich – Room hat dabei das Migrierte
        // Schema gegen die Entities validiert (inkl. AUTOINCREMENT-PK).
        val photos = room.tatPhotoDao().listForCategory("halteverbot")
        assertEquals(1, photos.size)
        assertEquals("tat_alt.jpg", photos[0].fileName)
        assertEquals(0, photos[0].sortOrder)
        assertEquals(123L, photos[0].createdAt)

        // Vorgang ohne Foto bleibt leer.
        assertTrue(room.tatPhotoDao().listForCategory("parken").isEmpty())
    }

    @Test
    fun `Nach der Migration fuegen sich neue Fotos korrekt an`() = runBlocking {
        createVersion6Database()
        val room = openWithRoom()

        // Das migrierte Hauptfoto hat sortOrder 0 – das nächste muss 1 sein.
        val newId = room.tatPhotoDao().upsert(
            TatPhotoEntity(categoryId = "halteverbot", fileName = "tat_neu.jpg", sortOrder = 1)
        )
        assertTrue(newId > 0)

        val photos = room.tatPhotoDao().listForCategory("halteverbot")
        assertEquals(2, photos.size)
        assertEquals(listOf(0, 1), photos.map { it.sortOrder })
        assertEquals("tat_alt.jpg", photos.first().fileName)
        assertEquals("tat_neu.jpg", photos.last().fileName)
    }
}
