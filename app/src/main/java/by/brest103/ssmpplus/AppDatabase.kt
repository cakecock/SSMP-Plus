package by.brest103.ssmpplus

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Room database for SSMP Plus.
 * Migrates from the old SQLiteOpenHelper schema (version 3).
 */
@Database(
    entities = [CardEntity::class],
    version = 4,
    exportSchema = false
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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                INSTANCE = instance
                instance
            }
        }

        // Old SQLiteOpenHelper version 1 -> 2: added the is_builtin column.
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                try {
                    database.execSQL("ALTER TABLE cards ADD COLUMN is_builtin INTEGER DEFAULT 0")
                } catch (_: Exception) {
                    // Column already exists - nothing to do.
                }
            }
        }

        // Old SQLiteOpenHelper version 2 -> 3: schema unchanged.
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // No schema changes in this version.
            }
        }

        // Migration from old SQLite version 3 to Room version 4
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // The old schema is compatible with our entities; rebuild it with
                // explicit NOT NULL constraints and safe defaults.
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS cards_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        fio TEXT NOT NULL,
                        birth_date TEXT NOT NULL,
                        timestamp INTEGER NOT NULL,
                        score INTEGER NOT NULL,
                        json_data TEXT NOT NULL,
                        is_builtin INTEGER NOT NULL
                    )
                """.trimIndent())

                database.execSQL("""
                    INSERT INTO cards_new (id, fio, birth_date, timestamp, score, json_data, is_builtin)
                    SELECT id, fio, COALESCE(birth_date, ''), timestamp,
                           COALESCE(score, 80), json_data, COALESCE(is_builtin, 0)
                    FROM cards
                """.trimIndent())

                database.execSQL("DROP TABLE cards")
                database.execSQL("ALTER TABLE cards_new RENAME TO cards")
            }
        }
    }
}
