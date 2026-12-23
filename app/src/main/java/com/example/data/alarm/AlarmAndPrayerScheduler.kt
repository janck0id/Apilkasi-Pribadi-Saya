package com.example.data.alarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.data.local.AlarmEntity
import com.example.data.model.PrayerAlertMode
import com.example.data.model.PrayerName
import com.example.data.preferences.PrayerPrefs
import com.example.data.reminder.ReminderScheduler
import java.util.Calendar

object AlarmAndPrayerScheduler {
    const val CHANNEL_ALARM_RINGING = "channel_alarm_ringing"
    const val CHANNEL_ADZAN_RINGING = "channel_adzan_ringing"
    const val CHANNEL_PRAYER_NOTIFY = "channel_prayer_notify"

    const val EXTRA_ALARM_KIND = "extra_alarm_kind"
    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_LABEL = "extra_label"
    const val EXTRA_SOUND_URI = "extra_sound_uri"
    const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
    const val EXTRA_PRAYER_NAME = "extra_prayer_name"

    const val ALARM_KIND_CUSTOM = "custom_alarm"
    const val ALARM_KIND_SNOOZE = "snooze_alarm"
    const val ALARM_KIND_ADZAN = "adzan_alarm"
    const val ALARM_KIND_PRAYER_NOTIFY = "prayer_notify"

    fun createAlarmChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channels = listOf(
            NotificationChannel(
                CHANNEL_ALARM_RINGING,
                "Alarm Aktif",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Layar penuh dan kontrol Tunda/Matikan saat alarm berbunyi"
                setSound(null, null)
                enableVibration(false)
            },
            NotificationChannel(
                CHANNEL_ADZAN_RINGING,
                "Suara Adzan",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Pemutaran adzan dengan tombol Berhenti"
                setSound(null, null)
                enableVibration(false)
            },
            NotificationChannel(
                CHANNEL_PRAYER_NOTIFY,
                "Notifikasi Waktu Shalat",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Pengingat biasa saat waktu shalat tiba"
            }
        )
        nm.createNotificationChannels(channels)
    }

    fun scheduleAlarm(context: Context, alarm: AlarmEntity) {
        cancelAlarm(context, alarm.id)
        if (!alarm.enabled) return

        val triggerAt = computeNextAlarmTriggerMillis(alarm) ?: return
        val requestCode = alarmRequestCode(alarm.id)
        val intent = Intent(context, AlarmTriggerReceiver::class.java).apply {
            putExtra(EXTRA_ALARM_KIND, ALARM_KIND_CUSTOM)
            putExtra(EXTRA_ALARM_ID, alarm.id)
            putExtra(EXTRA_LABEL, alarm.label.ifBlank { "Alarm" })
            putExtra(EXTRA_SOUND_URI, alarm.soundUri ?: "")
            putExtra(EXTRA_SNOOZE_MINUTES, alarm.snoozeMinutes)
        }
        scheduleExactOrClock(context, requestCode, triggerAt, intent)
    }

    fun cancelAlarm(context: Context, alarmId: Long) {
        cancelByRequestCode(context, alarmRequestCode(alarmId))
    }

    fun scheduleSnooze(
        context: Context,
        alarmId: Long,
        label: String,
        soundUri: String?,
        snoozeMinutes: Int
    ) {
        val safeMinutes = snoozeMinutes.coerceIn(1, 60)
        val triggerAt = System.currentTimeMillis() + safeMinutes * 60_000L
        val requestCode = snoozeRequestCode(alarmId)
        val intent = Intent(context, AlarmTriggerReceiver::class.java).apply {
            putExtra(EXTRA_ALARM_KIND, ALARM_KIND_SNOOZE)
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_LABEL, "$label (Tunda)")
            putExtra(EXTRA_SOUND_URI, soundUri ?: "")
            putExtra(EXTRA_SNOOZE_MINUTES, safeMinutes)
        }
        scheduleExactOrClock(context, requestCode, triggerAt, intent)
    }

    fun scheduleAllPrayers(context: Context, prefs: PrayerPrefs) {
        PrayerName.entries.forEach { prayer ->
            cancelPrayer(context, prayer)
            val mode = prefs.modeFor(prayer)
            if (mode == PrayerAlertMode.OFF) return@forEach

            val triggerAt = PrayerTimeCalculator.findNextTimeForPrayer(prefs, prayer)
            val kind = if (mode == PrayerAlertMode.ADHAN) ALARM_KIND_ADZAN else ALARM_KIND_PRAYER_NOTIFY
            val intent = Intent(context, AlarmTriggerReceiver::class.java).apply {
                putExtra(EXTRA_ALARM_KIND, kind)
                putExtra(EXTRA_PRAYER_NAME, prayer.name)
                putExtra(EXTRA_LABEL, "Waktu ${prayer.label}")
                putExtra(EXTRA_SOUND_URI, prefs.adhanAudioUri)
            }
            scheduleExactOrClock(context, prayerRequestCode(prayer), triggerAt, intent)
        }
    }

    fun cancelPrayer(context: Context, prayer: PrayerName) {
        cancelByRequestCode(context, prayerRequestCode(prayer))
    }

    fun computeNextAlarmTriggerMillis(
        alarm: AlarmEntity,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        val base = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, alarm.hour.coerceIn(0, 23))
            set(Calendar.MINUTE, alarm.minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (alarm.repeatDaysMask == 0) {
            if (base.timeInMillis <= nowMillis + 1_000L) {
                base.add(Calendar.DAY_OF_YEAR, 1)
            }
            return base.timeInMillis
        }

        // bit 0 = Senin .. bit 6 = Minggu
        for (dayOffset in 0..7) {
            val candidate = (base.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, dayOffset)
            }
            if (candidate.timeInMillis <= nowMillis + 1_000L) continue
            val bitIndex = calendarDayToBitIndex(candidate.get(Calendar.DAY_OF_WEEK))
            if ((alarm.repeatDaysMask and (1 shl bitIndex)) != 0) {
                return candidate.timeInMillis
            }
        }
        return null
    }

    fun formatRepeatMask(mask: Int): String {
        if (mask == 0) return "Sekali"
        if (mask == 0b1111111) return "Setiap hari"
        if (mask == 0b0011111) return "Hari kerja (Sen–Jum)"
        if (mask == 0b1100000) return "Akhir pekan"
        val labels = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
        return labels.filterIndexed { index, _ -> (mask and (1 shl index)) != 0 }.joinToString(", ")
    }

    private fun calendarDayToBitIndex(calendarDayOfWeek: Int): Int {
        return when (calendarDayOfWeek) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
    }

    private fun scheduleExactOrClock(
        context: Context,
        requestCode: Int,
        triggerAtMillis: Long,
        intent: Intent
    ) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (ReminderScheduler.canScheduleExactAlarms(context)) {
                am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent), pendingIntent)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    private fun cancelByRequestCode(context: Context, requestCode: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmTriggerReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pendingIntent)
    }

    private fun alarmRequestCode(id: Long): Int = 600_000 + (id.toInt() and 0x0FFFF)
    private fun snoozeRequestCode(id: Long): Int = 700_000 + (id.toInt() and 0x0FFFF)
    private fun prayerRequestCode(prayer: PrayerName): Int = 800_000 + prayer.ordinal
}
