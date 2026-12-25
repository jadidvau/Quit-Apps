package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.QuitSmokeApp
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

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
        val nf = NumberFormat.getIntegerInstance(Locale.US)
        val savedText = "৳${nf.format(snap.totalSavedBdt.roundToLong())}"
        val streakText = if (snap.isBn) {
            "${snap.streakDays}দি ${snap.streakHours}ঘ"
        } else {
            "${snap.streakDays}d ${snap.streakHours}h"
        }
        val launchIntent = openAppPendingIntent(context, 2001)

        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_quitsmoke_small).apply {
                setTextViewText(R.id.widget_small_title, "QuitSmoke")
                setTextViewText(R.id.widget_small_streak, streakText)
                setTextViewText(R.id.widget_small_saved, savedText)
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
        val nf = NumberFormat.getIntegerInstance(Locale.US)
        val savedText = "৳${nf.format(snap.totalSavedBdt.roundToLong())}"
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
                setTextViewText(
                    R.id.widget_wide_label_streak,
                    if (snap.isBn) "ধূমপানমুক্ত" else "SMOKE-FREE"
                )
                setTextViewText(
                    R.id.widget_wide_label_saved,
                    if (snap.isBn) "মোট সঞ্চয়" else "TOTAL SAVED"
                )
                setTextViewText(R.id.widget_wide_streak, streakText)
                setTextViewText(R.id.widget_wide_saved, savedText)
                setTextViewText(R.id.widget_wide_avoided, avoidedText)
                setOnClickPendingIntent(R.id.widget_root_wide, launchIntent)
            }
            manager.updateAppWidget(id, views)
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
