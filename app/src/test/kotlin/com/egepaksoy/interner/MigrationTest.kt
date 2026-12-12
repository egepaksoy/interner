package com.egepaksoy.interner

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.egepaksoy.interner.data.AppDatabase
import com.egepaksoy.interner.data.ShiftDay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

/** Eski sürümlerin veritabanları, kayıtlar kaybolmadan yeni sürümde açılabilmeli. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class MigrationTest {
    // Uygulama da açılışta kendi veritabanını açtığı için test ayrı bir dosya kullanır.
    private val NAME = "migration-test.db"
    private val context: Context = ApplicationProvider.getApplicationContext()

    /** Verilen sürümün şemasıyla bir veritabanı dosyası oluşturur. */
    private fun oldDatabase(version: Int, rows: SQLiteDatabase.() -> Unit) {
        val file: File = context.getDatabasePath(NAME).apply { parentFile?.mkdirs(); delete() }
        val shift = if (version >= 2) ", `shift` TEXT NOT NULL DEFAULT ''" else ""
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL("CREATE TABLE IF NOT EXISTS `entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `date` INTEGER NOT NULL, `title` TEXT NOT NULL, `work` TEXT NOT NULL, `learned` TEXT NOT NULL, `area` TEXT NOT NULL, `aircraft` TEXT NOT NULL, `registration` TEXT NOT NULL, `ata` TEXT NOT NULL, `reference` TEXT NOT NULL, `hours` REAL NOT NULL, `supervisor` TEXT NOT NULL$shift, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE IF NOT EXISTS `notes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `content` TEXT NOT NULL, `pinned` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE IF NOT EXISTS `internship` (`id` INTEGER NOT NULL, `company` TEXT NOT NULL, `department` TEXT NOT NULL, `startDate` INTEGER, `endDate` INTEGER, `targetDays` INTEGER NOT NULL, PRIMARY KEY(`id`))")
            db.rows()
            db.version = version
        }
    }

    @Test
    fun version1DatabaseKeepsEntries() {
        oldDatabase(1) {
            execSQL("INSERT INTO entries VALUES (1, 20000, 'Eski kayıt', 'iş', '', 'Hat Bakım', 'A320', 'TC-ABC', '', '', 7.5, 'Usta', 1, 1)")
        }
        val db = AppDatabase.build(context, NAME)
        try {
            val entry = runBlocking { db.dao().allEntries() }.single()
            assertEquals("Eski kayıt", entry.title)
            assertEquals("A320", entry.aircraft)
            assertEquals(7.5, entry.hours, 0.0)
            assertEquals(emptyList<ShiftDay>(), runBlocking { db.dao().allShifts() })
            runBlocking { db.dao().upsert(ShiftDay(20001, "Gece")) }
            assertEquals(listOf(ShiftDay(20001, "Gece")), runBlocking { db.dao().allShifts() })
        } finally {
            db.close()
        }
    }

    @Test
    fun version2ShiftsMoveToTheShiftCalendar() {
        oldDatabase(2) {
            execSQL("INSERT INTO entries (id, date, title, work, learned, area, aircraft, registration, ata, reference, hours, supervisor, shift, createdAt, updatedAt) VALUES (1, 20000, 'Gece işi', '', '', '', '', '', '', '', 0, '', 'Gece', 1, 1)")
            execSQL("INSERT INTO entries (id, date, title, work, learned, area, aircraft, registration, ata, reference, hours, supervisor, shift, createdAt, updatedAt) VALUES (2, 20001, 'Vardiyasız', '', '', '', '', '', '', '', 0, '', '', 1, 1)")
        }
        val db = AppDatabase.build(context, NAME)
        try {
            assertEquals(listOf(ShiftDay(20000, "Gece")), runBlocking { db.dao().allShifts() })
            val entries = runBlocking { db.dao().allEntries() }
            assertEquals(2, entries.size)
            assertEquals(listOf("", ""), entries.map { it.shift })
        } finally {
            db.close()
        }
    }
}
