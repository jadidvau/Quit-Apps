package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.QuitSmokeApp
import com.example.R
import com.example.data.local.ThemeMode
import com.example.data.local.ThemePalette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import java.util.Locale

class QuitSmokeWidgetSmallProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                WidgetUpdater.updateSmallWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class QuitSmokeWidgetWideProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                WidgetUpdater.updateWideWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

private data class WidgetPaletteStyle(
    val bgRes: Int,
    val inkColor: Int,
    val mutedColor: Int,
    val accentColor: Int
)

object WidgetUpdater {
    fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val smallIds = manager.getAppWidgetIds(
            ComponentName(appContext, QuitSmokeWidgetSmallProvider::class.java)
        )
        val wideIds = manager.getAppWidgetIds(
            ComponentName(appContext, QuitSmokeWidgetWideProvider::class.java)
        )
        if (smallIds.isEmpty() && wideIds.isEmpty()) return

        CoroutineScope(Dispatchers.IO).launch {
            if (smallIds.isNotEmpty()) updateSmallWidgets(appContext, manager, smallIds)
            if (wideIds.isNotEmpty()) updateWideWidgets(appContext, manager, wideIds)
        }
    }

    suspend fun updateSmallWidgets(
        context: Context,
        manager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val app = context.applicationContext as? QuitSmokeApp ?: return
        val snap = runCatching { app.container.repository.computeWidgetSnapshot() }.getOrNull() ?: return
        val style = resolveStyle(context, snap.themeMode, snap.themePalette)
        val savedText = formatWidgetBdt(snap.totalSavedBdt)
        val streakText = if (snap.isBn) {
            "${snap.streakDays}দি ${snap.streakHours}ঘ"
        } else {
            "${snap.streakDays}d ${snap.streakHours}h"
        }
        val launchIntent = openAppPendingIntent(context, 2001)

        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_quitsmoke_small).apply {
                setInt(R.id.widget_root_small, "setBackgroundResource", style.bgRes)
                setTextViewText(R.id.widget_small_title, "QuitSmoke")
                setTextColor(R.id.widget_small_title, style.mutedColor)
                setTextViewText(R.id.widget_small_streak, streakText)
                setTextColor(R.id.widget_small_streak, style.inkColor)
                setTextViewText(R.id.widget_small_saved, savedText)
                setTextColor(R.id.widget_small_saved, style.accentColor)
                setOnClickPendingIntent(R.id.widget_root_small, launchIntent)
            }
            manager.updateAppWidget(id, views)
        }
    }

    suspend fun updateWideWidgets(
        context: Context,
        manager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val app = context.applicationContext as? QuitSmokeApp ?: return
        val snap = runCatching { app.container.repository.computeWidgetSnapshot() }.getOrNull() ?: return
        val style = resolveStyle(context, snap.themeMode, snap.themePalette)
        val savedText = formatWidgetBdt(snap.totalSavedBdt)
        val streakText = if (snap.isBn) {
            "${snap.streakDays} দিন ${snap.streakHours} ঘ"
        } else {
            "${snap.streakDays}d ${snap.streakHours}h"
        }
        val avoidedText = if (snap.isBn) {
            "${snap.sticksAvoided} শলাকা এড়িয়েছেন"
        } else {
            "${snap.sticksAvoided} sticks avoided"
        }
        val launchIntent = openAppPendingIntent(context, 2002)

        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_quitsmoke_wide).apply {
                setInt(R.id.widget_root_wide, "setBackgroundResource", style.bgRes)
                setTextViewText(
                    R.id.widget_wide_label_streak,
                    if (snap.isBn) "ধূমপানমুক্ত" else "SMOKE-FREE"
                )
                setTextColor(R.id.widget_wide_label_streak, style.mutedColor)
                setTextViewText(
                    R.id.widget_wide_label_saved,
                    if (snap.isBn) "মোট সঞ্চয়" else "TOTAL SAVED"
                )
                setTextColor(R.id.widget_wide_label_saved, style.mutedColor)
                setTextViewText(R.id.widget_wide_streak, streakText)
                setTextColor(R.id.widget_wide_streak, style.inkColor)
                setTextViewText(R.id.widget_wide_saved, savedText)
                setTextColor(R.id.widget_wide_saved, style.accentColor)
                setTextViewText(R.id.widget_wide_avoided, avoidedText)
                setTextColor(R.id.widget_wide_avoided, style.mutedColor)
                setOnClickPendingIntent(R.id.widget_root_wide, launchIntent)
            }
            manager.updateAppWidget(id, views)
        }
    }

    private fun formatWidgetBdt(amount: Double): String {
        val df = DecimalFormat("#,##0.00")
        return "৳${df.format(amount.coerceAtLeast(0.0))}"
    }

    private fun resolveStyle(
        context: Context,
        themeMode: ThemeMode,
        palette: ThemePalette
    ): WidgetPaletteStyle {
        val isDark = when (themeMode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
            ThemeMode.SYSTEM -> {
                val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                night == Configuration.UI_MODE_NIGHT_YES
            }
        }
        return when (palette) {
            ThemePalette.WARM_LINEN -> if (isDark) {
                WidgetPaletteStyle(
                    bgRes = R.drawable.widget_bg_linen_dark,
                    inkColor = Color.parseColor("#F2EFE9"),
                    mutedColor = Color.parseColor("#9E9990"),
                    accentColor = Color.parseColor("#4EBE96")
                )
            } else {
                WidgetPaletteStyle(
                    bgRes = R.drawable.widget_bg_linen_light,
                    inkColor = Color.parseColor("#1F1D1A"),
                    mutedColor = Color.parseColor("#6B6760"),
                    accentColor = Color.parseColor("#235347")
                )
            }
            ThemePalette.OBSIDIAN_MINT -> if (isDark) {
                WidgetPaletteStyle(
                    bgRes = R.drawable.widget_bg_obsidian_dark,
                    inkColor = Color.parseColor("#F3F5F7"),
                    mutedColor = Color.parseColor("#8D96A5"),
                    accentColor = Color.parseColor("#4EBE96")
                )
            } else {
                WidgetPaletteStyle(
                    bgRes = R.drawable.widget_bg_obsidian_light,
                    inkColor = Color.parseColor("#111317"),
                    mutedColor = Color.parseColor("#636B78"),
                    accentColor = Color.parseColor("#1F6F5C")
                )
            }
            ThemePalette.NORDIC_SLATE -> if (isDark) {
                WidgetPaletteStyle(
                    bgRes = R.drawable.widget_bg_nordic_dark,
                    inkColor = Color.parseColor("#EEF2F6"),
                    mutedColor = Color.parseColor("#8B99A8"),
                    accentColor = Color.parseColor("#48A8B3")
                )
            } else {
                WidgetPaletteStyle(
                    bgRes = R.drawable.widget_bg_nordic_light,
                    inkColor = Color.parseColor("#17212B"),
                    mutedColor = Color.parseColor("#5E6B78"),
                    accentColor = Color.parseColor("#1F6E78")
                )
            }
        }
    }

    private fun openAppPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
