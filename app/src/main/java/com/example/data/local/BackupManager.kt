package com.example.data.local

import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val prefs: UserPrefsState,
    val brands: List<CigaretteBrandEntity>,
    val logs: List<SmokeLogEntity>,
    val bookmarks: List<TipBookmarkEntity>,
    val victories: List<CravingVictoryEntity>
)

object BackupManager {
    private const val BACKUP_VERSION = 2

    fun serialize(payload: BackupPayload): String {
        val root = JSONObject()
        root.put("app", "QuitSmoke")
        root.put("version", BACKUP_VERSION)
        root.put("exportedAtMs", System.currentTimeMillis())

        val prefsObj = JSONObject().apply {
            put("quitStartMs", payload.prefs.quitStartMs)
            put("streakStartMs", payload.prefs.streakStartMs)
            put("bestStreakSeconds", payload.prefs.bestStreakSeconds)
            put("dailyBaselineSticks", payload.prefs.dailyBaselineSticks)
            put("selectedBrandId", payload.prefs.selectedBrandId)
            put("themeMode", payload.prefs.themeMode.name)
            put("themePalette", payload.prefs.themePalette.name)
            put("language", payload.prefs.language.code)
            put("savingsGoalTitle", payload.prefs.savingsGoalTitle)
            put("savingsGoalAmountBdt", payload.prefs.savingsGoalAmountBdt)
            put("morningReminderEnabled", payload.prefs.morningReminderEnabled)
            put("eveningReminderEnabled", payload.prefs.eveningReminderEnabled)
            put("hapticFeedbackEnabled", payload.prefs.hapticFeedbackEnabled)
            put("quitPlanMode", payload.prefs.quitPlanMode.name)
            put("gradualDailyCap", payload.prefs.gradualDailyCap)
            put("gradualWeeklyStepDown", payload.prefs.gradualWeeklyStepDown)
            put("highRisk1Enabled", payload.prefs.highRisk1Enabled)
            put("highRisk1Hour", payload.prefs.highRisk1Hour)
            put("highRisk1Minute", payload.prefs.highRisk1Minute)
            put("highRisk2Enabled", payload.prefs.highRisk2Enabled)
            put("highRisk2Hour", payload.prefs.highRisk2Hour)
            put("highRisk2Minute", payload.prefs.highRisk2Minute)
        }
        root.put("prefs", prefsObj)

        val brandsArr = JSONArray()
        payload.brands.forEach { b ->
            brandsArr.put(JSONObject().apply {
                put("id", b.id)
                put("name", b.name)
                put("tier", b.tier)
                put("pricePerStickBdt", b.pricePerStickBdt)
                put("packSize", b.packSize)
                put("isCustom", b.isCustom)
            })
        }
        root.put("brands", brandsArr)

        val logsArr = JSONArray()
        payload.logs.forEach { l ->
            logsArr.put(JSONObject().apply {
                put("id", l.id)
                put("timestampMs", l.timestampMs)
                put("dateKey", l.dateKey)
                put("brandId", l.brandId)
                put("brandName", l.brandName)
                put("quantity", l.quantity)
                put("pricePerStickBdt", l.pricePerStickBdt)
                put("totalCostBdt", l.totalCostBdt)
                put("note", l.note)
                put("trigger", l.trigger)
            })
        }
        root.put("logs", logsArr)

        val bookmarksArr = JSONArray()
        payload.bookmarks.forEach { bm ->
            bookmarksArr.put(JSONObject().apply {
                put("tipIndex", bm.tipIndex)
                put("bookmarkedAtMs", bm.bookmarkedAtMs)
            })
        }
        root.put("bookmarks", bookmarksArr)

        val victoriesArr = JSONArray()
        payload.victories.forEach { v ->
            victoriesArr.put(JSONObject().apply {
                put("id", v.id)
                put("timestampMs", v.timestampMs)
                put("dateKey", v.dateKey)
                put("trigger", v.trigger)
            })
        }
        root.put("victories", victoriesArr)

        return root.toString(2)
    }

    fun deserialize(jsonString: String): BackupPayload {
        val root = JSONObject(jsonString)
        val p = root.getJSONObject("prefs")
        val prefs = UserPrefsState(
            quitStartMs = p.getLong("quitStartMs"),
            streakStartMs = p.getLong("streakStartMs"),
            bestStreakSeconds = p.optLong("bestStreakSeconds", 0L),
            dailyBaselineSticks = p.optInt("dailyBaselineSticks", 10).coerceIn(1, 100),
            selectedBrandId = p.optLong("selectedBrandId", 1L),
            themeMode = runCatching { ThemeMode.valueOf(p.optString("themeMode", "LIGHT")) }
                .getOrDefault(ThemeMode.LIGHT),
            themePalette = runCatching {
                ThemePalette.valueOf(p.optString("themePalette", ThemePalette.WARM_LINEN.name))
            }.getOrDefault(ThemePalette.WARM_LINEN),
            language = if (p.optString("language") == AppLanguage.BN.code) AppLanguage.BN else AppLanguage.EN,
            savingsGoalTitle = p.optString("savingsGoalTitle", "New Headphones"),
            savingsGoalAmountBdt = p.optDouble("savingsGoalAmountBdt", 5000.0).coerceAtLeast(100.0),
            morningReminderEnabled = p.optBoolean("morningReminderEnabled", false),
            eveningReminderEnabled = p.optBoolean("eveningReminderEnabled", false),
            hapticFeedbackEnabled = p.optBoolean("hapticFeedbackEnabled", true),
            initialized = true,
            quitPlanMode = runCatching {
                QuitPlanMode.valueOf(p.optString("quitPlanMode", QuitPlanMode.COLD_TURKEY.name))
            }.getOrDefault(QuitPlanMode.COLD_TURKEY),
            gradualDailyCap = p.optInt("gradualDailyCap", 6).coerceIn(0, 60),
            gradualWeeklyStepDown = p.optInt("gradualWeeklyStepDown", 1).coerceIn(0, 10),
            highRisk1Enabled = p.optBoolean("highRisk1Enabled", false),
            highRisk1Hour = p.optInt("highRisk1Hour", 8).coerceIn(0, 23),
            highRisk1Minute = p.optInt("highRisk1Minute", 0).coerceIn(0, 59),
            highRisk2Enabled = p.optBoolean("highRisk2Enabled", false),
            highRisk2Hour = p.optInt("highRisk2Hour", 22).coerceIn(0, 23),
            highRisk2Minute = p.optInt("highRisk2Minute", 0).coerceIn(0, 59)
        )

        val brands = mutableListOf<CigaretteBrandEntity>()
        val brandsArr = root.optJSONArray("brands") ?: JSONArray()
        for (i in 0 until brandsArr.length()) {
            val o = brandsArr.getJSONObject(i)
            brands.add(
                CigaretteBrandEntity(
                    id = o.optLong("id", 0L),
                    name = o.getString("name"),
                    tier = o.optString("tier", "CUSTOM"),
                    pricePerStickBdt = o.getDouble("pricePerStickBdt").coerceAtLeast(1.0),
                    packSize = o.optInt("packSize", 20).coerceAtLeast(1),
                    isCustom = o.optBoolean("isCustom", false)
                )
            )
        }

        val logs = mutableListOf<SmokeLogEntity>()
        val logsArr = root.optJSONArray("logs") ?: JSONArray()
        for (i in 0 until logsArr.length()) {
            val o = logsArr.getJSONObject(i)
            logs.add(
                SmokeLogEntity(
                    id = o.optLong("id", 0L),
                    timestampMs = o.getLong("timestampMs"),
                    dateKey = o.getString("dateKey"),
                    brandId = o.optLong("brandId", 0L),
                    brandName = o.getString("brandName"),
                    quantity = o.getInt("quantity").coerceAtLeast(1),
                    pricePerStickBdt = o.getDouble("pricePerStickBdt"),
                    totalCostBdt = o.getDouble("totalCostBdt"),
                    note = o.optString("note", ""),
                    trigger = o.optString("trigger", "")
                )
            )
        }

        val bookmarks = mutableListOf<TipBookmarkEntity>()
        val bookmarksArr = root.optJSONArray("bookmarks") ?: JSONArray()
        for (i in 0 until bookmarksArr.length()) {
            val o = bookmarksArr.getJSONObject(i)
            bookmarks.add(
                TipBookmarkEntity(
                    tipIndex = o.getInt("tipIndex"),
                    bookmarkedAtMs = o.optLong("bookmarkedAtMs", System.currentTimeMillis())
                )
            )
        }

        val victories = mutableListOf<CravingVictoryEntity>()
        val victoriesArr = root.optJSONArray("victories") ?: JSONArray()
        for (i in 0 until victoriesArr.length()) {
            val o = victoriesArr.getJSONObject(i)
            victories.add(
                CravingVictoryEntity(
                    id = o.optLong("id", 0L),
                    timestampMs = o.getLong("timestampMs"),
                    dateKey = o.getString("dateKey"),
                    trigger = o.optString("trigger", "")
                )
            )
        }

        return BackupPayload(prefs, brands, logs, bookmarks, victories)
    }
}
