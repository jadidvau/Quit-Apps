package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CigaretteBrandEntity::class,
        SmokeLogEntity::class,
        TipBookmarkEntity::class,
        CravingVictoryEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class QuitSmokeDatabase : RoomDatabase() {
    abstract fun brandDao(): BrandDao
    abstract fun smokeLogDao(): SmokeLogDao
    abstract fun tipBookmarkDao(): TipBookmarkDao
    abstract fun cravingVictoryDao(): CravingVictoryDao

    companion object {
        @Volatile
        private var INSTANCE: QuitSmokeDatabase? = null

        /**
         * Preserves all smoke logs, tip bookmarks, craving victories, and custom user brands.
         * Deduplicates cigarette_brands by case-insensitive trimmed name, updates default
         * non-custom prices to current values, and adds a unique index on name.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE cigarette_brands SET name = TRIM(name)")
                db.execSQL(
                    """
                    DELETE FROM cigarette_brands
                    WHERE id NOT IN (
                        SELECT MIN(id)
                        FROM cigarette_brands
                        GROUP BY LOWER(TRIM(name))
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "UPDATE cigarette_brands SET pricePerStickBdt = 23.0, tier = 'ULTRA_HIGH', packSize = 20 " +
                        "WHERE isCustom = 0 AND (LOWER(name) LIKE 'benson%' OR LOWER(name) LIKE 'marlboro%')"
                )
                db.execSQL(
                    "UPDATE cigarette_brands SET pricePerStickBdt = 15.0, tier = 'HIGH', packSize = 20 " +
                        "WHERE isCustom = 0 AND LOWER(name) LIKE 'gold leaf%'"
                )
                db.execSQL(
                    "UPDATE cigarette_brands SET pricePerStickBdt = 12.0, tier = 'MEDIUM', packSize = 20 " +
                        "WHERE isCustom = 0 AND LOWER(name) = 'star'"
                )
                db.execSQL(
                    "UPDATE cigarette_brands SET pricePerStickBdt = 10.0, tier = 'MEDIUM', packSize = 20 " +
                        "WHERE isCustom = 0 AND LOWER(name) = 'lucky strike'"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_cigarette_brands_name ON cigarette_brands (name)"
                )
            }
        }

        /**
         * Non-destructive migration adding Trigger/Mood columns to smoke_logs and craving_victories.
         * Existing rows receive empty string default; zero user data is ever deleted.
         */
        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE smoke_logs ADD COLUMN trigger TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE craving_victories ADD COLUMN trigger TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): QuitSmokeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): QuitSmokeDatabase {
            return Room.databaseBuilder(
                context,
                QuitSmokeDatabase::class.java,
                "quitsmoke_local.db"
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
        }
    }
}
