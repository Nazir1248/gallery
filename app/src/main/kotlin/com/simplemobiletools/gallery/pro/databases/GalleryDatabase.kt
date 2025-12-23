package com.simplemobiletools.gallery.pro.databases

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.simplemobiletools.gallery.pro.interfaces.*
import com.simplemobiletools.gallery.pro.models.*

@Database(entities = [Medium::class], version = 10)
abstract class GalleryDatabase : RoomDatabase() {

    abstract fun MediumDao(): MediumDao

    companion object {
        private var db: GalleryDatabase? = null

        fun getInstance(context: Context): GalleryDatabase {
            if (db == null) {
                synchronized(GalleryDatabase::class) {
                    if (db == null) {
                        db = Room.databaseBuilder(context.applicationContext, GalleryDatabase::class.java, "gallery.db")
                            .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                            .build()
                    }

                    // Enable WAL mode
//                    db!!.query("PRAGMA journal_mode=WAL;",null)
//                    // Set an auto-checkpoint to run every 1000 pages written
//                    db!!.query("PRAGMA wal_autocheckpoint = 1000;",null)
//                    // Set a size limit for the WAL file (e.g., 1 MB)
//                    db!!.query("PRAGMA journal_size_limit = 1048576;",null)  // 1 MB
//                    // Access the underlying SQLite database and execute PRAGMA
//                    db!!.query("PRAGMA wal_checkpoint(TRUNCATE);", null)
                }
            }
            return db!!
        }

        fun destroyInstance() {
//            if (db?.isOpen == true) {
//                db?.close()
//            }
            db = null
        }
    }
}
