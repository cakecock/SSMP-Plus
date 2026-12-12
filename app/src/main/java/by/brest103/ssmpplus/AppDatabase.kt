package by.brest103.ssmpplus

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Room database for SSMP Plus.
 * Migrates from the old SQLiteOpenHelper schema.
 */
@Database(
    entities = [
        CardEntity::class,
        PatientSummaryEntity::class,
        CardHistoryEntity::class
    ],
    version = 4,  // Incremented from old SQLite version 3
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun cardDao(): CardDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "ssmp_plus.db"
                )
                    .addMigrations(MIGRATION_3_4)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }

        // Migration from old SQLite version 3 to Room version 4
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // The old schema is compatible with our entities
                // Just ensure the table exists with correct structure
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS cards_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        fio TEXT NOT NULL,
                        birth_date TEXT NOT NULL DEFAULT '',
                        timestamp INTEGER NOT NULL,
                        score INTEGER NOT NULL DEFAULT 80,
                        json_data TEXT NOT NULL,
                        is_builtin INTEGER NOT NULL DEFAULT 0
                    )
                """.trimIndent())

                // Copy data from old table
                database.execSQL("""
                    INSERT INTO cards_new (id, fio, birth_date, timestamp, score, json_data, is_builtin)
                    SELECT id, fio, birth_date, timestamp, score, json_data, is_builtin
                    FROM cards
                """.trimIndent())

                database.execSQL("DROP TABLE cards")
                database.execSQL("ALTER TABLE cards_new RENAME TO cards")
            }
        }
    }
}