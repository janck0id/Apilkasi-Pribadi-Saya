package com.example.data.reminder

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

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.createNotificationChannels(context)

        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "Pengingat Asisten Dika"
        val body = intent.getStringExtra(ReminderScheduler.EXTRA_BODY) ?: ""
        val channelId = intent.getStringExtra(ReminderScheduler.EXTRA_CHANNEL_ID)
            ?: ReminderScheduler.CHANNEL_SCHEDULE
        val notificationId = intent.getIntExtra(ReminderScheduler.EXTRA_NOTIFICATION_ID, 1)
        val kind = intent.getStringExtra(ReminderScheduler.EXTRA_KIND)
        val itemId = intent.getLongExtra(ReminderScheduler.EXTRA_ITEM_ID, -1L)

        val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

        if (canNotify) {
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(openAppPendingIntent)
                .build()

            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }

        // Reschedule daily events or recurring monthly bills after firing
        if (itemId > 0L && (kind == ReminderScheduler.KIND_EVENT || kind == ReminderScheduler.KIND_BILL_H0 || kind == ReminderScheduler.KIND_BILL_H3)) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val app = context.applicationContext as? AsistenDikaApp
                    if (app != null) {
                        when (kind) {
                            ReminderScheduler.KIND_EVENT -> {
                                val event = app.database.scheduleDao().getAllOnce().firstOrNull { it.id == itemId }
                                if (event != null) ReminderScheduler.scheduleEvent(context, event)
                            }
                            ReminderScheduler.KIND_BILL_H0, ReminderScheduler.KIND_BILL_H3 -> {
                                val bill = app.database.recurringBillDao().getAllOnce().firstOrNull { it.id == itemId }
                                if (bill != null) ReminderScheduler.scheduleBill(context, bill)
                            }
                        }
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
