package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "cigarette_brands",
    indices = [Index(value = ["name"], unique = true)]
)
data class CigaretteBrandEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val tier: String, // "ULTRA_HIGH", "HIGH", "MEDIUM", "LOW", "CUSTOM"
    val pricePerStickBdt: Double,
    val packSize: Int = 20,
    val isCustom: Boolean = false
)

@Entity(tableName = "smoke_logs")
data class SmokeLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMs: Long,
    val dateKey: String, // yyyy-MM-dd local date
    val brandId: Long,
    val brandName: String,
    val quantity: Int,
    val pricePerStickBdt: Double,
    val totalCostBdt: Double,
    val note: String = "",
    val trigger: String = ""
)

@Entity(tableName = "tip_bookmarks")
data class TipBookmarkEntity(
    @PrimaryKey val tipIndex: Int,
    val bookmarkedAtMs: Long
)

@Entity(tableName = "craving_victories")
data class CravingVictoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMs: Long,
    val dateKey: String,
    val trigger: String = ""
)
