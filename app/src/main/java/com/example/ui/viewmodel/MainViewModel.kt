package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.local.AppLanguage
import com.example.data.local.CigaretteBrandEntity
import com.example.data.local.DailyTip
import com.example.data.local.DailyTipsData
import com.example.data.local.SmokeLogEntity
import com.example.data.local.ThemeMode
import com.example.data.local.UserPrefsState
import com.example.data.remote.GitHubUpdateChecker
import com.example.data.remote.UpdateCheckOutcome
import com.example.data.remote.UpdateCheckResult
import com.example.data.repository.QuitSmokeRepository
import com.example.notifications.ReminderWorker
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DailyChartPoint(
    val dateKey: String,
    val label: String,
    val savedBdt: Double,
    val lostBdt: Double,
    val sticksSmoked: Int
)

sealed class UpdateUiState {
    data object Idle : UpdateUiState()
    data object Checking : UpdateUiState()
    data class UpToDate(val version: String) : UpdateUiState()
    data object NoReleaseYet : UpdateUiState()
    data class Available(
        val result: UpdateCheckResult,
        val showDialog: Boolean = true,
        val isDownloading: Boolean = false,
        val downloadProgress: Float = 0f,
        val downloadedApk: File? = null,
        val downloadError: String? = null
    ) : UpdateUiState()
    data class Error(val message: String) : UpdateUiState()
}

data class QuitSmokeUiState(
    val prefs: UserPrefsState = UserPrefsState(),
    val brands: List<CigaretteBrandEntity> = emptyList(),
    val selectedBrand: CigaretteBrandEntity? = null,
    val allLogs: List<SmokeLogEntity> = emptyList(),
    val todayLogs: List<SmokeLogEntity> = emptyList(),
    val bookmarkedTipIndices: Set<Int> = emptySet(),
    val todayTip: DailyTip = DailyTipsData.tipForDayOffset(0),
    val yesterdayTip: DailyTip = DailyTipsData.tipForDayOffset(-1),
    val nowMs: Long = System.currentTimeMillis(),
    val streakSeconds: Long = 0L,
    val bestStreakSeconds: Long = 0L,
    val dailyBaselineCostBdt: Double = 210.0,
    val totalMoneySavedBdt: Double = 0.0,
    val totalSticksAvoided: Int = 0,
    val todaySticksSmoked: Int = 0,
    val todayMoneyLostBdt: Double = 0.0,
    val todayGrossSavedBdt: Double = 0.0,
    val todayNetSavedBdt: Double = 0.0,
    val weekSavedBdt: Double = 0.0,
    val monthSavedBdt: Double = 0.0,
    val cravingVictoriesCount: Int = 0,
    val last7DaysChart: List<DailyChartPoint> = emptyList(),
    val last30DaysChart: List<DailyChartPoint> = emptyList(),
    val slipAnimTrigger: Int = 0,
    val celebrationAnimTrigger: Int = 0,
    val updateState: UpdateUiState = UpdateUiState.Idle,
    val toastMessage: String? = null
)

private data class LiveInputs(
    val prefs: UserPrefsState,
    val brands: List<CigaretteBrandEntity>,
    val logs: List<SmokeLogEntity>,
    val bookmarks: List<Int>,
    val victories: Int
)

private data class TransientUi(
    val nowMs: Long,
    val slipAnimTrigger: Int,
    val celebrationAnimTrigger: Int,
    val updateState: UpdateUiState,
    val toastMessage: String?
)

class MainViewModel(
    application: Application,
    private val repository: QuitSmokeRepository
) : AndroidViewModel(application) {

    private val nowMsFlow = MutableStateFlow(System.currentTimeMillis())
    private val slipAnimTriggerFlow = MutableStateFlow(0)
    private val celebrationAnimTriggerFlow = MutableStateFlow(0)
    private val updateStateFlow = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    private val toastMessageFlow = MutableStateFlow<String?>(null)

    private val liveInputsFlow = combine(
        repository.prefsFlow,
        repository.brandsFlow,
        repository.allLogsFlow,
        repository.bookmarkedTipIndicesFlow,
        repository.cravingVictoriesCountFlow
    ) { prefs, brands, logs, bookmarks, victories ->
        LiveInputs(prefs, brands, logs, bookmarks, victories)
    }

    private val transientFlow = combine(
        nowMsFlow,
        slipAnimTriggerFlow,
        celebrationAnimTriggerFlow,
        updateStateFlow,
        toastMessageFlow
    ) { now, slipTrig, celebTrig, update, toast ->
        TransientUi(now, slipTrig, celebTrig, update, toast)
    }

    val uiState: StateFlow<QuitSmokeUiState> = combine(liveInputsFlow, transientFlow) { data, transient ->
        computeUiState(data, transient)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = QuitSmokeUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeededAndInitialized()
        }
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                nowMsFlow.value = System.currentTimeMillis()
            }
        }
    }

    private fun computeUiState(data: LiveInputs, tr: TransientUi): QuitSmokeUiState {
        val prefs = data.prefs
        val nowMs = tr.nowMs
        val selectedBrand = data.brands.firstOrNull { it.id == prefs.selectedBrandId }
            ?: data.brands.firstOrNull()
        val pricePerStick = selectedBrand?.pricePerStickBdt ?: 21.0
        val dailyBaselineCost = pricePerStick * prefs.dailyBaselineSticks

        val streakSeconds = ((nowMs - prefs.streakStartMs).coerceAtLeast(0L)) / 1000L
        val bestStreak = maxOf(prefs.bestStreakSeconds, streakSeconds)

        val quitElapsedMs = (nowMs - prefs.quitStartMs).coerceAtLeast(0L)
        val quitElapsedDays = quitElapsedMs / 86_400_000.0
        val grossLifetimeSaved = quitElapsedDays * dailyBaselineCost
        val totalLifetimeLost = data.logs.sumOf { it.totalCostBdt }
        val totalLifetimeLoggedSticks = data.logs.sumOf { it.quantity }

        val netLifetimeSaved = (grossLifetimeSaved - totalLifetimeLost).coerceAtLeast(0.0)
        val grossAvoidedSticks = quitElapsedDays * prefs.dailyBaselineSticks
        val totalAvoided = (grossAvoidedSticks - totalLifetimeLoggedSticks).toInt().coerceAtLeast(0)

        val todayKey = QuitSmokeRepository.formatDateKey(nowMs)
        val todayLogs = data.logs.filter { it.dateKey == todayKey }
        val todaySticksSmoked = todayLogs.sumOf { it.quantity }
        val todayMoneyLost = todayLogs.sumOf { it.totalCostBdt }

        val startOfTodayMs = startOfDayMs(nowMs)
        val quitDayFraction = ((nowMs - maxOf(startOfTodayMs, prefs.quitStartMs)).coerceAtLeast(0L)) / 86_400_000.0
        val todayGrossSaved = quitDayFraction * dailyBaselineCost
        val todayNetSaved = todayGrossSaved - todayMoneyLost

        val logsByDay = data.logs.groupBy { it.dateKey }
        val chart7 = buildChartDays(nowMs, 7, prefs.quitStartMs, dailyBaselineCost, logsByDay)
        val chart30 = buildChartDays(nowMs, 30, prefs.quitStartMs, dailyBaselineCost, logsByDay)

        val weekSaved = chart7.sumOf { (it.savedBdt - it.lostBdt).coerceAtLeast(0.0) }
        val monthSaved = chart30.sumOf { (it.savedBdt - it.lostBdt).coerceAtLeast(0.0) }

        return QuitSmokeUiState(
            prefs = prefs,
            brands = data.brands,
            selectedBrand = selectedBrand,
            allLogs = data.logs,
            todayLogs = todayLogs,
            bookmarkedTipIndices = data.bookmarks.toSet(),
            todayTip = DailyTipsData.tipForDayOffset(0),
            yesterdayTip = DailyTipsData.tipForDayOffset(-1),
            nowMs = nowMs,
            streakSeconds = streakSeconds,
            bestStreakSeconds = bestStreak,
            dailyBaselineCostBdt = dailyBaselineCost,
            totalMoneySavedBdt = netLifetimeSaved,
            totalSticksAvoided = totalAvoided,
            todaySticksSmoked = todaySticksSmoked,
            todayMoneyLostBdt = todayMoneyLost,
            todayGrossSavedBdt = todayGrossSaved,
            todayNetSavedBdt = todayNetSaved,
            weekSavedBdt = weekSaved,
            monthSavedBdt = monthSaved,
            cravingVictoriesCount = data.victories,
            last7DaysChart = chart7,
            last30DaysChart = chart30,
            slipAnimTrigger = tr.slipAnimTrigger,
            celebrationAnimTrigger = tr.celebrationAnimTrigger,
            updateState = tr.updateState,
            toastMessage = tr.toastMessage
        )
    }

    private fun buildChartDays(
        nowMs: Long,
        daysCount: Int,
        quitStartMs: Long,
        dailyBaselineCost: Double,
        logsByDay: Map<String, List<SmokeLogEntity>>
    ): List<DailyChartPoint> {
        val labelFormat = SimpleDateFormat(if (daysCount <= 7) "EEE" else "d", Locale.getDefault())
        val todayStart = startOfDayMs(nowMs)
        val result = mutableListOf<DailyChartPoint>()
        val cal = Calendar.getInstance()

        for (offset in (daysCount - 1) downTo 0) {
            cal.timeInMillis = todayStart
            cal.add(Calendar.DAY_OF_YEAR, -offset)
            val dayStart = cal.timeInMillis
            val dayEnd = dayStart + 86_400_000L
            val dateKey = QuitSmokeRepository.formatDateKey(dayStart)
            val dayLogs = logsByDay[dateKey].orEmpty()
            val lost = dayLogs.sumOf { it.totalCostBdt }
            val sticks = dayLogs.sumOf { it.quantity }

            val activeEnd = minOf(dayEnd, nowMs)
            val activeStart = maxOf(dayStart, quitStartMs)
            val fraction = if (activeEnd > activeStart) {
                ((activeEnd - activeStart) / 86_400_000.0).coerceIn(0.0, 1.0)
            } else {
                0.0
            }
            val saved = fraction * dailyBaselineCost

            result.add(
                DailyChartPoint(
                    dateKey = dateKey,
                    label = labelFormat.format(Date(dayStart)),
                    savedBdt = saved,
                    lostBdt = lost,
                    sticksSmoked = sticks
                )
            )
        }
        return result
    }

    private fun startOfDayMs(timestampMs: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = timestampMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun logCigarette(brand: CigaretteBrandEntity, quantity: Int, note: String) {
        viewModelScope.launch {
            repository.logCigarette(brand, quantity, note)
            slipAnimTriggerFlow.value += 1
            nowMsFlow.value = System.currentTimeMillis()
        }
    }

    fun deleteSmokeLog(logId: Long) {
        viewModelScope.launch {
            repository.deleteSmokeLog(logId)
            nowMsFlow.value = System.currentTimeMillis()
        }
    }

    fun gentleResetStreak() {
        viewModelScope.launch {
            repository.gentleResetStreak(uiState.value.streakSeconds)
            nowMsFlow.value = System.currentTimeMillis()
        }
    }

    fun recordCravingVictory() {
        viewModelScope.launch {
            repository.recordCravingVictory()
            celebrationAnimTriggerFlow.value += 1
        }
    }

    fun toggleTipBookmark(tipIndex: Int) {
        viewModelScope.launch {
            val isBookmarked = uiState.value.bookmarkedTipIndices.contains(tipIndex)
            repository.toggleTipBookmark(tipIndex, isBookmarked)
        }
    }

    fun setSavingsGoal(title: String, amountBdt: Double) {
        viewModelScope.launch { repository.setSavingsGoal(title, amountBdt) }
    }

    fun setDailyBaselineSticks(sticks: Int) {
        viewModelScope.launch { repository.setDailyBaselineSticks(sticks) }
    }

    fun setQuitStartMs(timestampMs: Long) {
        viewModelScope.launch {
            repository.setQuitStartMs(timestampMs)
            nowMsFlow.value = System.currentTimeMillis()
        }
    }

    fun selectDefaultBrand(brandId: Long) {
        viewModelScope.launch { repository.selectDefaultBrand(brandId) }
    }

    fun addCustomBrand(name: String, tier: String, pricePerStick: Double, packSize: Int) {
        viewModelScope.launch {
            val id = repository.addBrand(name, tier, pricePerStick, packSize)
            if (id > 0) repository.selectDefaultBrand(id)
        }
    }

    fun updateBrand(brand: CigaretteBrandEntity) {
        viewModelScope.launch { repository.updateBrand(brand) }
    }

    fun deleteBrand(brand: CigaretteBrandEntity) {
        viewModelScope.launch { repository.deleteBrand(brand) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { repository.setLanguage(language) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setHapticFeedback(enabled) }
    }

    fun setMorningReminder(enabled: Boolean) {
        viewModelScope.launch {
            repository.setMorningReminder(enabled)
            ReminderWorker.scheduleMorningReminder(getApplication(), enabled)
        }
    }

    fun setEveningReminder(enabled: Boolean) {
        viewModelScope.launch {
            repository.setEveningReminder(enabled)
            ReminderWorker.scheduleEveningReminder(getApplication(), enabled)
        }
    }

    suspend fun exportBackupJson(): String = repository.exportBackupJson()

    fun importBackupJson(json: String, successMsg: String, errorMsg: String) {
        viewModelScope.launch {
            val result = repository.importBackupJson(json)
            toastMessageFlow.value = if (result.isSuccess) successMsg else errorMsg
            nowMsFlow.value = System.currentTimeMillis()
        }
    }

    fun checkForUpdates() {
        viewModelScope.launch {
            updateStateFlow.value = UpdateUiState.Checking
            when (val outcome = repository.checkForUpdates(BuildConfig.VERSION_NAME)) {
                is UpdateCheckOutcome.UpdateAvailable -> {
                    updateStateFlow.value = UpdateUiState.Available(outcome.result, showDialog = true)
                }
                is UpdateCheckOutcome.UpToDate -> {
                    updateStateFlow.value = UpdateUiState.UpToDate(outcome.version)
                }
                UpdateCheckOutcome.NoReleaseYet -> {
                    updateStateFlow.value = UpdateUiState.NoReleaseYet
                }
                UpdateCheckOutcome.NetworkError -> {
                    updateStateFlow.value = UpdateUiState.Error("Unable to reach GitHub right now")
                }
            }
        }
    }

    fun reopenUpdateDialog() {
        val current = updateStateFlow.value
        if (current is UpdateUiState.Available) {
            updateStateFlow.value = current.copy(showDialog = true, downloadError = null)
        }
    }

    fun dismissUpdateDialog() {
        val current = updateStateFlow.value
        if (current is UpdateUiState.Available && !current.isDownloading) {
            updateStateFlow.value = current.copy(showDialog = false)
        }
    }

    fun downloadAndInstallUpdate() {
        val current = updateStateFlow.value as? UpdateUiState.Available ?: return
        val apkUrl = current.result.apkDownloadUrl ?: return
        if (current.isDownloading) return

        viewModelScope.launch {
            updateStateFlow.value = current.copy(
                isDownloading = true,
                downloadProgress = 0f,
                downloadError = null,
                showDialog = true
            )
            val result = repository.downloadUpdateApk(
                context = getApplication(),
                url = apkUrl,
                versionName = current.result.latestVersion,
                onProgress = { progress ->
                    val latest = updateStateFlow.value as? UpdateUiState.Available ?: return@downloadUpdateApk
                    updateStateFlow.value = latest.copy(downloadProgress = progress)
                }
            )
            result.onSuccess { file ->
                val latest = updateStateFlow.value as? UpdateUiState.Available ?: current
                updateStateFlow.value = latest.copy(
                    isDownloading = false,
                    downloadProgress = 1f,
                    downloadedApk = file
                )
                val launched = GitHubUpdateChecker.launchApkInstaller(getApplication(), file)
                if (!launched) {
                    toastMessageFlow.value = "Allow installing unknown apps, then tap Install Update."
                }
            }.onFailure {
                val latest = updateStateFlow.value as? UpdateUiState.Available ?: current
                updateStateFlow.value = latest.copy(
                    isDownloading = false,
                    downloadError = "Download failed. Please try again."
                )
            }
        }
    }

    fun installDownloadedApk() {
        val current = updateStateFlow.value as? UpdateUiState.Available ?: return
        val file = current.downloadedApk ?: return
        if (file.exists()) {
            val launched = GitHubUpdateChecker.launchApkInstaller(getApplication(), file)
            if (!launched) {
                toastMessageFlow.value = "Allow installing unknown apps, then tap Install Update."
            }
        } else {
            downloadAndInstallUpdate()
        }
    }

    fun showToast(message: String) {
        toastMessageFlow.value = message
    }

    fun clearToast() {
        toastMessageFlow.value = null
    }

    class Factory(
        private val application: Application,
        private val repository: QuitSmokeRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(application, repository) as T
        }
    }
}
