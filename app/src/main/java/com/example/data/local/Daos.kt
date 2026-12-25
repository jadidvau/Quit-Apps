package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BrandDao {
    @Query("SELECT * FROM cigarette_brands ORDER BY pricePerStickBdt DESC, name ASC")
    fun observeAllBrands(): Flow<List<CigaretteBrandEntity>>

    @Query("SELECT * FROM cigarette_brands ORDER BY pricePerStickBdt DESC, name ASC")
    suspend fun getAllBrandsOnce(): List<CigaretteBrandEntity>

    @Query("SELECT * FROM cigarette_brands WHERE id = :id LIMIT 1")
    suspend fun getBrandById(id: Long): CigaretteBrandEntity?

    @Query("SELECT * FROM cigarette_brands WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun getBrandByNormalizedName(name: String): CigaretteBrandEntity?

    @Query("SELECT COUNT(*) FROM cigarette_brands")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBrand(brand: CigaretteBrandEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(brands: List<CigaretteBrandEntity>)

    @Update
    suspend fun updateBrand(brand: CigaretteBrandEntity)

    @Delete
    suspend fun deleteBrand(brand: CigaretteBrandEntity)

    @Query("DELETE FROM cigarette_brands WHERE id = :id")
    suspend fun deleteBrandById(id: Long)

    @Query("DELETE FROM cigarette_brands")
    suspend fun clearAll()
}

@Dao
interface SmokeLogDao {
    @Query("SELECT * FROM smoke_logs ORDER BY timestampMs DESC")
    fun observeAllLogs(): Flow<List<SmokeLogEntity>>

    @Query("SELECT * FROM smoke_logs ORDER BY timestampMs DESC")
    suspend fun getAllLogsOnce(): List<SmokeLogEntity>

    @Query("SELECT * FROM smoke_logs WHERE dateKey = :dateKey ORDER BY timestampMs DESC")
    fun observeLogsForDate(dateKey: String): Flow<List<SmokeLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: SmokeLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<SmokeLogEntity>)

    @Query("DELETE FROM smoke_logs WHERE id = :id")
    suspend fun deleteLogById(id: Long)

    @Query("DELETE FROM smoke_logs")
    suspend fun clearAll()
}

@Dao
interface TipBookmarkDao {
    @Query("SELECT tipIndex FROM tip_bookmarks ORDER BY bookmarkedAtMs DESC")
    fun observeBookmarkedIndices(): Flow<List<Int>>

    @Query("SELECT * FROM tip_bookmarks ORDER BY bookmarkedAtMs DESC")
    suspend fun getAllBookmarksOnce(): List<TipBookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: TipBookmarkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(bookmarks: List<TipBookmarkEntity>)

    @Query("DELETE FROM tip_bookmarks WHERE tipIndex = :tipIndex")
    suspend fun deleteBookmark(tipIndex: Int)

    @Query("DELETE FROM tip_bookmarks")
    suspend fun clearAll()
}

@Dao
interface CravingVictoryDao {
    @Query("SELECT COUNT(*) FROM craving_victories")
    fun observeVictoryCount(): Flow<Int>

    @Query("SELECT * FROM craving_victories ORDER BY timestampMs DESC")
    fun observeAllVictories(): Flow<List<CravingVictoryEntity>>

    @Query("SELECT * FROM craving_victories ORDER BY timestampMs DESC")
    suspend fun getAllVictoriesOnce(): List<CravingVictoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVictory(victory: CravingVictoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(victories: List<CravingVictoryEntity>)

    @Query("DELETE FROM craving_victories")
    suspend fun clearAll()
}
