package com.example.data.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.AsistenDikaApp
import com.example.data.alarm.AlarmAndPrayerScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != "android.intent.action.QUICKBOOT_POWERON"
        ) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ReminderScheduler.createNotificationChannels(context)
                AlarmAndPrayerScheduler.createAlarmChannels(context)
                val app = context.applicationContext as? AsistenDikaApp
                if (app != null) {
                    app.repository.rescheduleAllReminders()
                    val prefs = app.preferences.getSnapshot()
                    AlarmAndPrayerScheduler.scheduleAllPrayers(context, prefs.prayerPrefs)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
