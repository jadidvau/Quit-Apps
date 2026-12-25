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

        val isHighRisk = type == TYPE_HIGH_RISK_1 || type == TYPE_HIGH_RISK_2

        val title = when {
            isHighRisk && isBn -> "একটু থামুন — শ্বাস নিন"
            isHighRisk -> "Heads up — craving window ahead"
            type == TYPE_MORNING && isBn -> "শুভ সকাল — একটি সতেজ দিন"
            type == TYPE_MORNING -> "Good morning — clear air ahead"
            isBn -> "সন্ধ্যার চেক-ইন"
            else -> "Evening check-in"
        }

        val body = when {
            isHighRisk && isBn -> "আগামী ১০ মিনিট একটু সতর্ক থাকুন। ট্যাপ করে ৪-৭-৮ শ্বাস-প্রশ্বাস শুরু করুন।"
            isHighRisk -> "Your usual craving window is in 10 minutes. Tap to open Craving Rescue & breathe through it."
            type == TYPE_MORNING -> if (isBn) tip.textBn else tip.textEn
            isBn -> "আজকের দিনটি কেমন গেল? শান্তভাবে QuitSmoke-এ আপনার অগ্রগতি দেখুন।"
            else -> "How did today feel? Open QuitSmoke to check your savings and streak."
        }

        ensureChannel(applicationContext)

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (isHighRisk) {
                putExtra(EXTRA_OPEN_CRAVING_RESCUE, true)
            }
        }
        val reqCode = when (type) {
            TYPE_MORNING -> 101
            TYPE_EVENING -> 102
            TYPE_HIGH_RISK_1 -> 103
            else -> 104
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(if (isHighRisk) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(reqCode + 900, notification)
        }
        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "quitsmoke_reminders"
        const val EXTRA_OPEN_CRAVING_RESCUE = "extra_open_craving_rescue"

        private const val KEY_TYPE = "reminder_type"
        private const val TYPE_MORNING = "morning"
        private const val TYPE_EVENING = "evening"
        private const val TYPE_HIGH_RISK_1 = "high_risk_1"
        private const val TYPE_HIGH_RISK_2 = "high_risk_2"

        private const val WORK_MORNING = "quitsmoke_morning_reminder"
        private const val WORK_EVENING = "quitsmoke_evening_reminder"
        private const val WORK_HIGH_RISK_1 = "quitsmoke_high_risk_1"
        private const val WORK_HIGH_RISK_2 = "quitsmoke_high_risk_2"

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
            scheduleDaily(context, WORK_MORNING, TYPE_MORNING, enabled, 8, 30)
        }

        fun scheduleEveningReminder(context: Context, enabled: Boolean) {
            scheduleDaily(context, WORK_EVENING, TYPE_EVENING, enabled, 20, 30)
        }

        /**
         * Schedules a calm heads-up reminder exactly 10 minutes BEFORE the user's chosen high-risk time.
         */
        fun scheduleHighRiskReminder(
            context: Context,
            slot: Int,
            enabled: Boolean,
            targetHour: Int,
            targetMinute: Int
        ) {
            val workName = if (slot == 1) WORK_HIGH_RISK_1 else WORK_HIGH_RISK_2
            val type = if (slot == 1) TYPE_HIGH_RISK_1 else TYPE_HIGH_RISK_2
            val totalMinutes = ((targetHour * 60 + targetMinute) - 10 + 1440) % 1440
            val notifyHour = totalMinutes / 60
            val notifyMinute = totalMinutes % 60
            scheduleDaily(context, workName, type, enabled, notifyHour, notifyMinute)
        }

        private fun scheduleDaily(
            context: Context,
            workName: String,
            type: String,
            enabled: Boolean,
            hour: Int,
            minute: Int
        ) {
            val wm = WorkManager.getInstance(context)
            if (!enabled) {
                wm.cancelUniqueWork(workName)
                return
            }
            val request = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(initialDelayToHour(hour, minute), TimeUnit.MILLISECONDS)
                .setInputData(workDataOf(KEY_TYPE to type))
                .build()
            wm.enqueueUniquePeriodicWork(workName, ExistingPeriodicWorkPolicy.UPDATE, request)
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
