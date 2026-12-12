package com.egepaksoy.interner

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.egepaksoy.interner.data.AppDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Vardiya alanı eklenmeden önceki (sürüm 1) veritabanı, kayıtlar kaybolmadan açılabilmeli. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class MigrationTest {
    @Test
    fun version1DatabaseKeepsEntriesAndGetsEmptyShift() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val file = context.getDatabasePath("interner.db").apply { parentFile?.mkdirs(); delete() }
        // Sürüm 1 şeması (Room'un o sürümde ürettiği tablolar) ve bir kayıt.
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL("CREATE TABLE IF NOT EXISTS `entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `date` INTEGER NOT NULL, `title` TEXT NOT NULL, `work` TEXT NOT NULL, `learned` TEXT NOT NULL, `area` TEXT NOT NULL, `aircraft` TEXT NOT NULL, `registration` TEXT NOT NULL, `ata` TEXT NOT NULL, `reference` TEXT NOT NULL, `hours` REAL NOT NULL, `supervisor` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE IF NOT EXISTS `notes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `content` TEXT NOT NULL, `pinned` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE IF NOT EXISTS `internship` (`id` INTEGER NOT NULL, `company` TEXT NOT NULL, `department` TEXT NOT NULL, `startDate` INTEGER, `endDate` INTEGER, `targetDays` INTEGER NOT NULL, PRIMARY KEY(`id`))")
            db.execSQL("INSERT INTO entries VALUES (1, 20000, 'Eski kayıt', 'iş', '', 'Hat Bakım', 'A320', 'TC-ABC', '', '', 7.5, 'Usta', 1, 1)")
            db.version = 1
        }

        val db = AppDatabase.build(context)
        try {
            val entry = runBlocking { db.dao().allEntries() }.single()
            assertEquals("Eski kayıt", entry.title)
            assertEquals("A320", entry.aircraft)
            assertEquals(7.5, entry.hours, 0.0)
            assertEquals("", entry.shift)
            runBlocking { db.dao().upsert(entry.copy(shift = "Gece")) }
            assertEquals("Gece", runBlocking { db.dao().allEntries() }.single().shift)
        } finally {
            db.close()
        }
    }
}
