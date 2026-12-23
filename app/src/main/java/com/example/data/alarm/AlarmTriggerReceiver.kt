package com.example.data.alarm

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.AsistenDikaApp
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmTriggerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        AlarmAndPrayerScheduler.createAlarmChannels(context)
        val kind = intent.getStringExtra(AlarmAndPrayerScheduler.EXTRA_ALARM_KIND)
            ?: AlarmAndPrayerScheduler.ALARM_KIND_CUSTOM
        val alarmId = intent.getLongExtra(AlarmAndPrayerScheduler.EXTRA_ALARM_ID, -1L)
        val label = intent.getStringExtra(AlarmAndPrayerScheduler.EXTRA_LABEL) ?: "Alarm"
        val soundUri = intent.getStringExtra(AlarmAndPrayerScheduler.EXTRA_SOUND_URI)
        val snoozeMinutes = intent.getIntExtra(AlarmAndPrayerScheduler.EXTRA_SNOOZE_MINUTES, 10)
        val prayerName = intent.getStringExtra(AlarmAndPrayerScheduler.EXTRA_PRAYER_NAME)

        if (kind == AlarmAndPrayerScheduler.ALARM_KIND_PRAYER_NOTIFY) {
            showSimplePrayerNotification(context, label, prayerName ?: "Shalat")
        } else {
            val serviceIntent = Intent(context, AlarmPlaybackService::class.java).apply {
                action = AlarmPlaybackService.ACTION_START
                putExtra(AlarmAndPrayerScheduler.EXTRA_ALARM_KIND, kind)
                putExtra(AlarmAndPrayerScheduler.EXTRA_ALARM_ID, alarmId)
                putExtra(AlarmAndPrayerScheduler.EXTRA_LABEL, label)
                putExtra(AlarmAndPrayerScheduler.EXTRA_SOUND_URI, soundUri ?: "")
                putExtra(AlarmAndPrayerScheduler.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
        }

        // Reschedule repeating alarms, disable one-time alarms, or schedule next day's prayer
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? AsistenDikaApp ?: return@launch
                when (kind) {
                    AlarmAndPrayerScheduler.ALARM_KIND_CUSTOM -> {
                        if (alarmId > 0L) {
                            val alarm = app.database.alarmDao().getById(alarmId)
                            if (alarm != null) {
                                if (alarm.repeatDaysMask == 0) {
                                    app.database.alarmDao().update(alarm.copy(enabled = false))
                                } else if (alarm.enabled) {
                                    AlarmAndPrayerScheduler.scheduleAlarm(context, alarm)
                                }
                            }
                        }
                    }
                    AlarmAndPrayerScheduler.ALARM_KIND_ADZAN,
                    AlarmAndPrayerScheduler.ALARM_KIND_PRAYER_NOTIFY -> {
                        val prefs = app.preferences.getSnapshot()
                        AlarmAndPrayerScheduler.scheduleAllPrayers(context, prefs.prayerPrefs)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showSimplePrayerNotification(context: Context, title: String, prayerKey: String) {
        val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        if (!canNotify) return

        val openApp = PendingIntent.getActivity(
            context,
            850_000 + prayerKey.hashCode(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, AlarmAndPrayerScheduler.CHANNEL_PRAYER_NOTIFY)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText("Waktunya menunaikan shalat.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .build()

        NotificationManagerCompat.from(context).notify(850_000 + prayerKey.hashCode(), notification)
    }
}
