package com.example.data.repository

import android.content.Context
import com.example.data.local.AppLanguage
import com.example.data.local.BackupManager
import com.example.data.local.BackupPayload
import com.example.data.local.BrandDao
import com.example.data.local.BrandSeedData
import com.example.data.local.CigaretteBrandEntity
import com.example.data.local.CravingVictoryDao
import com.example.data.local.CravingVictoryEntity
import com.example.data.local.QuitPlanMode
import com.example.data.local.SmokeLogDao
import com.example.data.local.SmokeLogEntity
import com.example.data.local.ThemeMode
import com.example.data.local.ThemePalette
import com.example.data.local.TipBookmarkDao
import com.example.data.local.TipBookmarkEntity
import com.example.data.local.UserPreferences
import com.example.data.local.UserPrefsState
import com.example.data.remote.GitHubUpdateChecker
import com.example.data.remote.UpdateCheckOutcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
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
    private val seedMutex = Mutex()

    val prefsFlow: Flow<UserPrefsState> = userPreferences.prefsFlow
    val brandsFlow: Flow<List<CigaretteBrandEntity>> = brandDao.observeAllBrands()
    val allLogsFlow: Flow<List<SmokeLogEntity>> = smokeLogDao.observeAllLogs()
    val allVictoriesFlow: Flow<List<CravingVictoryEntity>> = cravingVictoryDao.observeAllVictories()
    val bookmarkedTipIndicesFlow: Flow<List<Int>> = tipBookmarkDao.observeBookmarkedIndices()
    val cravingVictoriesCountFlow: Flow<Int> = cravingVictoryDao.observeVictoryCount()

    suspend fun ensureSeededAndInitialized() = seedMutex.withLock {
        userPreferences.ensureInitialized()

        val prefs = userPreferences.prefsFlow.first()
        var currentSelectedId = prefs.selectedBrandId
        val existingBrands = brandDao.getAllBrandsOnce()

        if (existingBrands.isEmpty()) {
            brandDao.insertAll(BrandSeedData.defaultBrands)
            userPreferences.markBrandsV2Synced()
        } else {
            val keptByNormName = mutableMapOf<String, CigaretteBrandEntity>()
            val sorted = existingBrands.sortedBy { it.id }
            for (brand in sorted) {
                val key = BrandSeedData.normalizeName(brand.name)
                val kept = keptByNormName[key]
                if (kept == null) {
                    val trimmedName = brand.name.trim()
                    if (trimmedName != brand.name) {
                        val cleaned = brand.copy(name = trimmedName)
                        brandDao.updateBrand(cleaned)
                        keptByNormName[key] = cleaned
                    } else {
                        keptByNormName[key] = brand
                    }
                } else {
                    if (currentSelectedId == brand.id) {
                        currentSelectedId = kept.id
                        userPreferences.setSelectedBrandId(kept.id)
                    }
                    brandDao.deleteBrandById(brand.id)
                }
            }

            if (!userPreferences.isBrandsV2Synced()) {
                for (defaultBrand in BrandSeedData.defaultBrands) {
                    val key = BrandSeedData.normalizeName(defaultBrand.name)
                    val existing = keptByNormName[key]
                    if (existing == null) {
                        val insertedId = brandDao.insertBrand(defaultBrand)
                        if (insertedId > 0L) {
                            keptByNormName[key] = defaultBrand.copy(id = insertedId)
                        }
                    } else if (!existing.isCustom) {
                        if (existing.pricePerStickBdt != defaultBrand.pricePerStickBdt ||
                            existing.tier != defaultBrand.tier ||
                            existing.packSize != defaultBrand.packSize
                        ) {
                            brandDao.updateBrand(
                                existing.copy(
                                    tier = defaultBrand.tier,
                                    pricePerStickBdt = defaultBrand.pricePerStickBdt,
                                    packSize = defaultBrand.packSize
                                )
                            )
                        }
                    }
                }
                userPreferences.markBrandsV2Synced()
            }
        }

        if (brandDao.getBrandById(currentSelectedId) == null) {
            brandDao.getAllBrandsOnce().firstOrNull()?.let { firstBrand ->
                userPreferences.setSelectedBrandId(firstBrand.id)
            }
        }
    }

    suspend fun logCigarette(
        brand: CigaretteBrandEntity,
        quantity: Int,
        note: String = "",
        trigger: String = ""
    ) {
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
                note = note.trim(),
                trigger = trigger.trim()
            )
        )
    }

    suspend fun deleteSmokeLog(logId: Long) = smokeLogDao.deleteLogById(logId)

    suspend fun gentleResetStreak(currentStreakSeconds: Long) {
        userPreferences.gentleResetStreak(System.currentTimeMillis(), currentStreakSeconds)
    }

    suspend fun setQuitStartMs(timestampMs: Long) = userPreferences.setQuitStartMs(timestampMs)

    suspend fun addBrand(name: String, tier: String, pricePerStick: Double, packSize: Int): Long {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return -1L
        val existing = brandDao.getBrandByNormalizedName(cleanName)
        if (existing != null) {
            val updated = existing.copy(
                pricePerStickBdt = pricePerStick.coerceAtLeast(1.0),
                packSize = packSize.coerceIn(1, 50)
            )
            brandDao.updateBrand(updated)
            return existing.id
        }
        return brandDao.insertBrand(
            CigaretteBrandEntity(
                name = cleanName,
                tier = tier,
                pricePerStickBdt = pricePerStick.coerceAtLeast(1.0),
                packSize = packSize.coerceIn(1, 50),
                isCustom = true
            )
        )
    }

    suspend fun updateBrand(brand: CigaretteBrandEntity) =
        brandDao.updateBrand(brand.copy(name = brand.name.trim()))

    suspend fun deleteBrand(brand: CigaretteBrandEntity) {
        if (brand.isCustom) {
            brandDao.deleteBrand(brand)
        }
    }

    suspend fun selectDefaultBrand(brandId: Long) = userPreferences.setSelectedBrandId(brandId)

    suspend fun setDailyBaselineSticks(sticks: Int) = userPreferences.setDailyBaselineSticks(sticks)

    suspend fun setThemeMode(mode: ThemeMode) = userPreferences.setThemeMode(mode)

    suspend fun setThemePalette(palette: ThemePalette) = userPreferences.setThemePalette(palette)

    suspend fun setLanguage(language: AppLanguage) = userPreferences.setLanguage(language)

    suspend fun setSavingsGoal(title: String, amountBdt: Double) =
        userPreferences.setSavingsGoal(title, amountBdt)

    suspend fun setMorningReminder(enabled: Boolean) = userPreferences.setMorningReminder(enabled)

    suspend fun setEveningReminder(enabled: Boolean) = userPreferences.setEveningReminder(enabled)

    suspend fun setHapticFeedback(enabled: Boolean) = userPreferences.setHapticFeedback(enabled)

    suspend fun setQuitPlanMode(mode: QuitPlanMode) = userPreferences.setQuitPlanMode(mode)

    suspend fun setGradualDailyCap(cap: Int) = userPreferences.setGradualDailyCap(cap)

    suspend fun setGradualWeeklyStepDown(step: Int) = userPreferences.setGradualWeeklyStepDown(step)

    suspend fun setHighRiskReminder(slot: Int, enabled: Boolean, hour: Int, minute: Int) =
        userPreferences.setHighRiskReminder(slot, enabled, hour, minute)

    suspend fun toggleTipBookmark(tipIndex: Int, currentlyBookmarked: Boolean) {
        if (currentlyBookmarked) {
            tipBookmarkDao.deleteBookmark(tipIndex)
        } else {
            tipBookmarkDao.insertBookmark(TipBookmarkEntity(tipIndex, System.currentTimeMillis()))
        }
    }

    suspend fun recordCravingVictory(trigger: String = "") {
        val now = System.currentTimeMillis()
        cravingVictoryDao.insertVictory(
            CravingVictoryEntity(
                timestampMs = now,
                dateKey = formatDateKey(now),
                trigger = trigger.trim()
            )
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
            val deduped = payload.brands
                .sortedBy { it.id }
                .distinctBy { BrandSeedData.normalizeName(it.name) }
                .map { it.copy(name = it.name.trim()) }
            brandDao.clearAll()
            brandDao.insertAll(deduped)
        }
        smokeLogDao.clearAll()
        if (payload.logs.isNotEmpty()) smokeLogDao.insertAll(payload.logs)

        tipBookmarkDao.clearAll()
        if (payload.bookmarks.isNotEmpty()) tipBookmarkDao.insertAll(payload.bookmarks)

        cravingVictoryDao.clearAll()
        if (payload.victories.isNotEmpty()) cravingVictoryDao.insertAll(payload.victories)

        userPreferences.restoreFromBackup(payload.prefs)
        userPreferences.markBrandsV2Synced()
    }

    suspend fun checkForUpdates(context: Context, currentVersionName: String): UpdateCheckOutcome =
        updateChecker.checkLatestRelease(context, currentVersionName)

    suspend fun downloadUpdateApk(
        context: Context,
        url: String,
        versionName: String,
        onProgress: (Float) -> Unit
    ): Result<File> = updateChecker.downloadApk(context, url, versionName, onProgress)

    suspend fun computeWidgetSnapshot(): WidgetSnapshot {
        val prefs = userPreferences.prefsFlow.first()
        val brands = brandDao.getAllBrandsOnce()
        val logs = smokeLogDao.getAllLogsOnce()
        val selectedBrand = brands.firstOrNull { it.id == prefs.selectedBrandId } ?: brands.firstOrNull()
        val dailyCost = (selectedBrand?.pricePerStickBdt ?: 23.0) * prefs.dailyBaselineSticks

        val nowMs = System.currentTimeMillis()
        val streakSec = ((nowMs - prefs.streakStartMs).coerceAtLeast(0L)) / 1000L
        val elapsedDays = (nowMs - prefs.quitStartMs).coerceAtLeast(0L) / 86_400_000.0
        val totalLost = logs.sumOf { it.totalCostBdt }
        val totalSaved = (elapsedDays * dailyCost - totalLost).coerceAtLeast(0.0)
        val avoided = (elapsedDays * prefs.dailyBaselineSticks - logs.sumOf { it.quantity }).toInt().coerceAtLeast(0)

        return WidgetSnapshot(
            streakDays = streakSec / 86400L,
            streakHours = (streakSec % 86400L) / 3600L,
            totalSavedBdt = totalSaved,
            sticksAvoided = avoided,
            isBn = prefs.language == AppLanguage.BN,
            themeMode = prefs.themeMode,
            themePalette = prefs.themePalette
        )
    }

    companion object {
        fun formatDateKey(timestampMs: Long): String {
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(timestampMs))
        }
    }
}

data class WidgetSnapshot(
    val streakDays: Long,
    val streakHours: Long,
    val totalSavedBdt: Double,
    val sticksAvoided: Int,
    val isBn: Boolean,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val themePalette: ThemePalette = ThemePalette.WARM_LINEN
)
