package com.example.data.repository

import com.example.data.local.AppLanguage
import com.example.data.local.BackupManager
import com.example.data.local.BackupPayload
import com.example.data.local.BrandDao
import com.example.data.local.BrandSeedData
import com.example.data.local.CigaretteBrandEntity
import com.example.data.local.CravingVictoryDao
import com.example.data.local.CravingVictoryEntity
import com.example.data.local.SmokeLogDao
import com.example.data.local.SmokeLogEntity
import com.example.data.local.ThemeMode
import com.example.data.local.TipBookmarkDao
import com.example.data.local.TipBookmarkEntity
import com.example.data.local.UserPreferences
import com.example.data.local.UserPrefsState
import com.example.data.remote.GitHubUpdateChecker
import com.example.data.remote.UpdateCheckResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class QuitSmokeRepository(
    private val brandDao: BrandDao,
    private val smokeLogDao: SmokeLogDao,
    private val tipBookmarkDao: TipBookmarkDao,
    private val cravingVictoryDao: CravingVictoryDao,
    private val userPreferences: UserPreferences,
    private val updateChecker: GitHubUpdateChecker
) {
    val prefsFlow: Flow<UserPrefsState> = userPreferences.prefsFlow
    val brandsFlow: Flow<List<CigaretteBrandEntity>> = brandDao.observeAllBrands()
    val allLogsFlow: Flow<List<SmokeLogEntity>> = smokeLogDao.observeAllLogs()
    val bookmarkedTipIndicesFlow: Flow<List<Int>> = tipBookmarkDao.observeBookmarkedIndices()
    val cravingVictoriesCountFlow: Flow<Int> = cravingVictoryDao.observeVictoryCount()

    suspend fun ensureSeededAndInitialized() {
        if (brandDao.getCount() == 0) {
            brandDao.insertAll(BrandSeedData.defaultBrands)
        }
        userPreferences.ensureInitialized()
        // Point selected brand to first real DB row if invalid
        val prefs = userPreferences.prefsFlow.first()
        val existing = brandDao.getBrandById(prefs.selectedBrandId)
        if (existing == null) {
            brandDao.getAllBrandsOnce().firstOrNull()?.let { firstBrand ->
                userPreferences.setSelectedBrandId(firstBrand.id)
            }
        }
    }

    suspend fun logCigarette(brand: CigaretteBrandEntity, quantity: Int, note: String = "") {
        val now = System.currentTimeMillis()
        val dateKey = formatDateKey(now)
        val qty = quantity.coerceIn(1, 40)
        smokeLogDao.insertLog(
            SmokeLogEntity(
                timestampMs = now,
                dateKey = dateKey,
                brandId = brand.id,
                brandName = brand.name,
                quantity = qty,
                pricePerStickBdt = brand.pricePerStickBdt,
                totalCostBdt = brand.pricePerStickBdt * qty,
                note = note.trim()
            )
        )
    }

    suspend fun deleteSmokeLog(logId: Long) = smokeLogDao.deleteLogById(logId)

    suspend fun gentleResetStreak(currentStreakSeconds: Long) {
        userPreferences.gentleResetStreak(System.currentTimeMillis(), currentStreakSeconds)
    }

    suspend fun updateBestStreak(seconds: Long) = userPreferences.updateBestStreak(seconds)

    suspend fun setQuitStartMs(timestampMs: Long) = userPreferences.setQuitStartMs(timestampMs)

    suspend fun addBrand(name: String, tier: String, pricePerStick: Double, packSize: Int): Long {
        return brandDao.insertBrand(
            CigaretteBrandEntity(
                name = name.trim(),
                tier = tier,
                pricePerStickBdt = pricePerStick.coerceAtLeast(1.0),
                packSize = packSize.coerceIn(1, 50),
                isCustom = true
            )
        )
    }

    suspend fun updateBrand(brand: CigaretteBrandEntity) = brandDao.updateBrand(brand)

    suspend fun deleteBrand(brand: CigaretteBrandEntity) {
        if (brand.isCustom) {
            brandDao.deleteBrand(brand)
        }
    }

    suspend fun selectDefaultBrand(brandId: Long) = userPreferences.setSelectedBrandId(brandId)

    suspend fun setDailyBaselineSticks(sticks: Int) = userPreferences.setDailyBaselineSticks(sticks)

    suspend fun setThemeMode(mode: ThemeMode) = userPreferences.setThemeMode(mode)

    suspend fun setLanguage(language: AppLanguage) = userPreferences.setLanguage(language)

    suspend fun setSavingsGoal(title: String, amountBdt: Double) =
        userPreferences.setSavingsGoal(title, amountBdt)

    suspend fun setMorningReminder(enabled: Boolean) = userPreferences.setMorningReminder(enabled)

    suspend fun setEveningReminder(enabled: Boolean) = userPreferences.setEveningReminder(enabled)

    suspend fun setHapticFeedback(enabled: Boolean) = userPreferences.setHapticFeedback(enabled)

    suspend fun toggleTipBookmark(tipIndex: Int, currentlyBookmarked: Boolean) {
        if (currentlyBookmarked) {
            tipBookmarkDao.deleteBookmark(tipIndex)
        } else {
            tipBookmarkDao.insertBookmark(TipBookmarkEntity(tipIndex, System.currentTimeMillis()))
        }
    }

    suspend fun recordCravingVictory() {
        val now = System.currentTimeMillis()
        cravingVictoryDao.insertVictory(
            CravingVictoryEntity(timestampMs = now, dateKey = formatDateKey(now))
        )
    }

    suspend fun exportBackupJson(): String {
        val payload = BackupPayload(
            prefs = userPreferences.prefsFlow.first(),
            brands = brandDao.getAllBrandsOnce(),
            logs = smokeLogDao.getAllLogsOnce(),
            bookmarks = tipBookmarkDao.getAllBookmarksOnce(),
            victories = cravingVictoryDao.getAllVictoriesOnce()
        )
        return BackupManager.serialize(payload)
    }

    suspend fun importBackupJson(json: String): Result<Unit> = runCatching {
        val payload = BackupManager.deserialize(json)
        if (payload.brands.isNotEmpty()) {
            brandDao.clearAll()
            brandDao.insertAll(payload.brands)
        }
        smokeLogDao.clearAll()
        if (payload.logs.isNotEmpty()) smokeLogDao.insertAll(payload.logs)

        tipBookmarkDao.clearAll()
        if (payload.bookmarks.isNotEmpty()) tipBookmarkDao.insertAll(payload.bookmarks)

        cravingVictoryDao.clearAll()
        if (payload.victories.isNotEmpty()) cravingVictoryDao.insertAll(payload.victories)

        userPreferences.restoreFromBackup(payload.prefs)
    }

    suspend fun checkForUpdates(currentVersionName: String): com.example.data.remote.UpdateCheckOutcome =
        updateChecker.checkLatestRelease(currentVersionName)

    suspend fun downloadUpdateApk(
        context: android.content.Context,
        url: String,
        versionName: String,
        onProgress: (Float) -> Unit
    ): Result<java.io.File> = updateChecker.downloadApk(context, url, versionName, onProgress)

    companion object {
        fun formatDateKey(timestampMs: Long): String {
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(timestampMs))
        }
    }
}
