package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        CigaretteBrandEntity::class,
        SmokeLogEntity::class,
        TipBookmarkEntity::class,
        CravingVictoryEntity::class
    ],
    version = 1,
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

        fun getInstance(context: Context): QuitSmokeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): QuitSmokeDatabase {
            lateinit var db: QuitSmokeDatabase
            db = Room.databaseBuilder(
                context,
                QuitSmokeDatabase::class.java,
                "quitsmoke_local.db"
            )
                .addCallback(object : Callback() {
                    override fun onCreate(sqliteDb: SupportSQLiteDatabase) {
                        super.onCreate(sqliteDb)
                        CoroutineScope(Dispatchers.IO).launch {
                            db.brandDao().insertAll(BrandSeedData.defaultBrands)
                        }
                    }
                })
                .build()
            return db
        }
    }
}
