package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppLanguage
import com.example.data.local.DailyTipsData
import com.example.data.local.UserPreferences
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.concurrent.TimeUnit

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val type = inputData.getString(KEY_TYPE) ?: TYPE_MORNING
        if (!hasNotificationPermission(applicationContext)) return Result.success()

        val prefs = UserPreferences(applicationContext).prefsFlow.first()
        val isBn = prefs.language == AppLanguage.BN
        val tip = DailyTipsData.tipForDayOffset(0)

        val title = when {
            type == TYPE_MORNING && isBn -> "শুভ সকাল — একটি সতেজ দিন"
            type == TYPE_MORNING -> "Good morning — clear air ahead"
            isBn -> "সন্ধ্যার চেক-ইন"
            else -> "Evening check-in"
        }

        val body = when {
            type == TYPE_MORNING -> if (isBn) tip.textBn else tip.textEn
            isBn -> "আজকের দিনটি কেমন গেল? শান্তভাবে QuitSmoke-এ আপনার অগ্রগতি দেখুন।"
            else -> "How did today feel? Open QuitSmoke to check your savings and streak."
        }

        ensureChannel(applicationContext)

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            if (type == TYPE_MORNING) 101 else 102,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(
                if (type == TYPE_MORNING) 1001 else 1002,
                notification
            )
        }
        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "quitsmoke_reminders"
        private const val KEY_TYPE = "reminder_type"
        private const val TYPE_MORNING = "morning"
        private const val TYPE_EVENING = "evening"
        private const val WORK_MORNING = "quitsmoke_morning_reminder"
        private const val WORK_EVENING = "quitsmoke_evening_reminder"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(NotificationManager::class.java)
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notif_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.notif_channel_desc)
                }
                manager?.createNotificationChannel(channel)
            }
        }

        fun hasNotificationPermission(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }

        fun scheduleMorningReminder(context: Context, enabled: Boolean) {
            val wm = WorkManager.getInstance(context)
            if (!enabled) {
                wm.cancelUniqueWork(WORK_MORNING)
                return
            }
            val request = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(initialDelayToHour(8, 30), TimeUnit.MILLISECONDS)
                .setInputData(workDataOf(KEY_TYPE to TYPE_MORNING))
                .build()
            wm.enqueueUniquePeriodicWork(WORK_MORNING, ExistingPeriodicWorkPolicy.UPDATE, request)
        }

        fun scheduleEveningReminder(context: Context, enabled: Boolean) {
            val wm = WorkManager.getInstance(context)
            if (!enabled) {
                wm.cancelUniqueWork(WORK_EVENING)
                return
            }
            val request = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(initialDelayToHour(20, 30), TimeUnit.MILLISECONDS)
                .setInputData(workDataOf(KEY_TYPE to TYPE_EVENING))
                .build()
            wm.enqueueUniquePeriodicWork(WORK_EVENING, ExistingPeriodicWorkPolicy.UPDATE, request)
        }

        private fun initialDelayToHour(hour: Int, minute: Int): Long {
            val now = Calendar.getInstance()
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (before(now)) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            return (target.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
        }
    }
}
