package com.example.data.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.MaritimeCopy
import com.example.data.repository.PreferencesStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

object BriefingNotificationScheduler {
    const val CHANNEL_ID = "veille_briefing_reminders"
    const val ACTION_BRIEFING_REMINDER = "com.aistudio.veillemaritime.ACTION_BRIEFING_REMINDER"
    const val EXTRA_SLOT_TIME = "slot_time"
    const val EXTRA_FROM_NOTIFICATION = "open_from_notification"

    val DEFAULT_CHECK_TIMES: List<String> = listOf("07:00", "12:00", "18:00", "23:00")

    private const val PREFS_NAME = "briefing_alarm_tracker"
    private const val KEY_SCHEDULED_SLOTS = "scheduled_slots"
    private val casablancaTz: TimeZone = TimeZone.getTimeZone(MaritimeCopy.TIMEZONE_ID)
    private val timeRegex = Regex("""^(\d{1,2}):(\d{2})$""")

    fun parseHourMinute(raw: String): Pair<Int, Int>? {
        val m = timeRegex.matchEntire(raw.trim()) ?: return null
        val h = m.groupValues[1].toIntOrNull() ?: return null
        val min = m.groupValues[2].toIntOrNull() ?: return null
        if (h !in 0..23 || min !in 0..59) return null
        return h to min
    }

    fun formatSlot(hour: Int, minute: Int): String =
        String.format(Locale.ROOT, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))

    fun normalizeTimes(raw: Collection<String>): List<String> {
        val valid = raw.mapNotNull { parseHourMinute(it) }
            .distinct()
            .sortedWith(compareBy<Pair<Int, Int>> { it.first }.thenBy { it.second })
            .map { (h, m) -> formatSlot(h, m) }
        return valid.ifEmpty { DEFAULT_CHECK_TIMES }
    }

    /**
     * Computes the exact next epoch millis in Africa/Casablanca for a given "HH:mm" slot.
     * Always strictly in the future (> nowMs + 1000ms) so alarms never fire immediately in a loop.
     */
    fun computeNextTriggerMs(slotTime: String, nowMs: Long = System.currentTimeMillis()): Long {
        val (hour, minute) = parseHourMinute(slotTime) ?: return nowMs + 3600_000L
        val cal = Calendar.getInstance(casablancaTz).apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= nowMs + 1_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return cal.timeInMillis
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Rappels de collecte maritime",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alertes aux créneaux planifiés (Africa/Casablanca) pour collecter les actualités et télécharger le bulletin PDF."
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun requestCodeForSlot(slotTime: String): Int {
        val (h, m) = parseHourMinute(slotTime) ?: return slotTime.hashCode() and 0x7FFF
        return 4100 + h * 60 + m
    }

    fun scheduleAll(context: Context, times: List<String>, enabled: Boolean) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val oldSlots = prefs.getStringSet(KEY_SCHEDULED_SLOTS, emptySet()).orEmpty()

        // Cancel all previously scheduled slots first
        oldSlots.forEach { slot -> cancelSingle(context, alarmManager, slot) }

        if (!enabled) {
            prefs.edit().putStringSet(KEY_SCHEDULED_SLOTS, emptySet()).apply()
            return
        }

        val normalized = normalizeTimes(times)
        val nowMs = System.currentTimeMillis()
        normalized.forEach { slot ->
            val triggerAt = computeNextTriggerMs(slot, nowMs)
            val pi = buildPendingIntent(context, slot)
            // Uses setAndAllowWhileIdle so no restricted SCHEDULE_EXACT_ALARM permission is required
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
        prefs.edit().putStringSet(KEY_SCHEDULED_SLOTS, normalized.toSet()).apply()
    }

    fun scheduleSingle(context: Context, slotTime: String) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val triggerAt = computeNextTriggerMs(slotTime, System.currentTimeMillis())
        val pi = buildPendingIntent(context, slotTime)
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
    }

    private fun cancelSingle(context: Context, alarmManager: AlarmManager, slotTime: String) {
        val intent = Intent(context, BriefingReminderReceiver::class.java).apply {
            action = ACTION_BRIEFING_REMINDER
            putExtra(EXTRA_SLOT_TIME, slotTime)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCodeForSlot(slotTime),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    private fun buildPendingIntent(context: Context, slotTime: String): PendingIntent {
        val intent = Intent(context, BriefingReminderReceiver::class.java).apply {
            action = ACTION_BRIEFING_REMINDER
            putExtra(EXTRA_SLOT_TIME, slotTime)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeForSlot(slotTime),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showResultNotification(context: Context, title: String, body: String) {
        ensureChannel(context)
        if (!canPostNotifications(context)) return
        val open = PendingIntent.getActivity(
            context,
            20000,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(20000, notification)
        } catch (_: SecurityException) {
        }
    }

    fun showBriefingNotification(context: Context, slotTime: String, isArabic: Boolean = false) {
        ensureChannel(context)
        if (!canPostNotifications(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_FROM_NOTIFICATION, true)
            putExtra(EXTRA_SLOT_TIME, slotTime)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            requestCodeForSlot(slotTime) + 10000,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isArabic) {
            "موعد $slotTime — حان وقت اليقظة البحرية"
        } else {
            "Créneau $slotTime — Veille Maritime"
        }
        val body = if (isArabic) {
            "حان وقت بدء جمع الأخبار البحرية وتنزيل نشرة PDF الخاصة بك."
        } else {
            "Il est temps de lancer la collecte des actualités et de télécharger le bulletin PDF."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(requestCodeForSlot(slotTime), notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }
}

class BriefingReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != BriefingNotificationScheduler.ACTION_BRIEFING_REMINDER) return
        val slotTime = intent.getStringExtra(BriefingNotificationScheduler.EXTRA_SLOT_TIME) ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = PreferencesStore(context.applicationContext).preferencesFlow.first()
                if (prefs.notificationsEnabled) {
                    BriefingNotificationScheduler.showBriefingNotification(
                        context = context.applicationContext,
                        slotTime = slotTime,
                        isArabic = prefs.isArabic
                    )
                    if (prefs.autoCollect) {
                        com.example.data.collect.BriefingWorker.enqueue(context.applicationContext)
                    }
                    if (slotTime in prefs.checkTimes) {
                        BriefingNotificationScheduler.scheduleSingle(context.applicationContext, slotTime)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class BriefingBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED
        ) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = PreferencesStore(context.applicationContext).preferencesFlow.first()
                BriefingNotificationScheduler.scheduleAll(
                    context = context.applicationContext,
                    times = prefs.checkTimes,
                    enabled = prefs.notificationsEnabled
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
