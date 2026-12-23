package com.example.data.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.RecurringBillEntity
import com.example.data.local.ScheduleEventEntity
import com.example.data.local.TaskEntity
import com.example.data.model.RepeatMode
import com.example.util.Formatters
import java.util.Calendar

object ReminderScheduler {
    const val CHANNEL_SCHEDULE = "channel_schedule_reminders"
    const val CHANNEL_TASK = "channel_task_reminders"
    const val CHANNEL_BILL = "channel_bill_reminders"

    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_CHANNEL_ID = "extra_channel_id"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_KIND = "extra_kind"
    const val EXTRA_ITEM_ID = "extra_item_id"

    const val KIND_EVENT = "event"
    const val KIND_TASK = "task"
    const val KIND_BILL_H3 = "bill_h3"
    const val KIND_BILL_H0 = "bill_h0"

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channels = listOf(
            NotificationChannel(
                CHANNEL_SCHEDULE,
                "Pengingat Jadwal",
                NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "Notifikasi saat kegiatan terjadwal dimulai" },
            NotificationChannel(
                CHANNEL_TASK,
                "Pengingat Tugas",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "Notifikasi pukul 08.00 pada hari tenggat tugas" },
            NotificationChannel(
                CHANNEL_BILL,
                "Pengingat Tagihan Rutin",
                NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "Pengingat H-3 dan hari H jatuh tempo tagihan bulanan" }
        )
        nm.createNotificationChannels(channels)
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleEvent(context: Context, event: ScheduleEventEntity) {
        cancelEvent(context, event.id)
        val triggerAt = nextEventTriggerMillis(event) ?: return
        val requestCode = requestCodeFor(KIND_EVENT, event.id)
        val intent = buildIntent(
            context = context,
            title = event.name,
            body = "Waktunya kegiatan pukul ${Formatters.formatTime(event.timeMinutes)}.",
            channelId = CHANNEL_SCHEDULE,
            notificationId = requestCode,
            kind = KIND_EVENT,
            itemId = event.id
        )
        scheduleAlarm(context, requestCode, triggerAt, intent)
    }

    fun cancelEvent(context: Context, eventId: Long) {
        cancelAlarm(context, requestCodeFor(KIND_EVENT, eventId))
    }

    fun scheduleTask(context: Context, task: TaskEntity) {
        cancelTask(context, task.id)
        if (task.isDone || task.deadlineEpochDay == null) return
        val triggerAt = Formatters.epochDayToMillis(task.deadlineEpochDay, hour = 8, minute = 0)
        if (triggerAt <= System.currentTimeMillis()) return
        val requestCode = requestCodeFor(KIND_TASK, task.id)
        val intent = buildIntent(
            context = context,
            title = "Tenggat Tugas: ${task.title}",
            body = "Jangan lupa selesaikan tugas hari ini.",
            channelId = CHANNEL_TASK,
            notificationId = requestCode,
            kind = KIND_TASK,
            itemId = task.id
        )
        scheduleAlarm(context, requestCode, triggerAt, intent)
    }

    fun cancelTask(context: Context, taskId: Long) {
        cancelAlarm(context, requestCodeFor(KIND_TASK, taskId))
    }

    fun scheduleBill(context: Context, bill: RecurringBillEntity) {
        cancelBill(context, bill.id)
        if (!bill.reminderEnabled) return

        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        val currentYearMonth = Formatters.currentYearMonth()
        val alreadyPaidThisMonth = bill.lastPaidYearMonth == currentYearMonth

        // Evaluate current month (if unpaid) and next month fallback
        val offsets = if (alreadyPaidThisMonth) listOf(1) else listOf(0, 1)

        var h3Millis: Long? = null
        var h0Millis: Long? = null

        for (monthOffset in offsets) {
            val targetCal = (cal.clone() as Calendar).apply {
                add(Calendar.MONTH, monthOffset)
            }
            val dueEpochDay = Formatters.dueEpochDayForMonth(
                year = targetCal.get(Calendar.YEAR),
                monthZeroBased = targetCal.get(Calendar.MONTH),
                dayOfMonth = bill.dueDayOfMonth
            )
            val candidateH3 = Formatters.epochDayToMillis(dueEpochDay - 3, hour = 8, minute = 0)
            val candidateH0 = Formatters.epochDayToMillis(dueEpochDay, hour = 8, minute = 0)

            if (h3Millis == null && candidateH3 > now) {
                h3Millis = candidateH3
            }
            if (h0Millis == null && candidateH0 > now) {
                h0Millis = candidateH0
            }
            if (h3Millis != null && h0Millis != null) break
        }

        h3Millis?.let {
            val rc = requestCodeFor(KIND_BILL_H3, bill.id)
            val intent = buildIntent(
                context = context,
                title = "Pengingat Tagihan (H-3): ${bill.name}",
                body = "Jatuh tempo 3 hari lagi sebesar ${Formatters.formatRupiah(bill.amountRupiah)}.",
                channelId = CHANNEL_BILL,
                notificationId = rc,
                kind = KIND_BILL_H3,
                itemId = bill.id
            )
            scheduleAlarm(context, rc, it, intent)
        }

        h0Millis?.let {
            val rc = requestCodeFor(KIND_BILL_H0, bill.id)
            val intent = buildIntent(
                context = context,
                title = "Tagihan Jatuh Tempo: ${bill.name}",
                body = "Hari ini jadwal bayar ${Formatters.formatRupiah(bill.amountRupiah)}.",
                channelId = CHANNEL_BILL,
                notificationId = rc,
                kind = KIND_BILL_H0,
                itemId = bill.id
            )
            scheduleAlarm(context, rc, it, intent)
        }
    }

    fun cancelBill(context: Context, billId: Long) {
        cancelAlarm(context, requestCodeFor(KIND_BILL_H3, billId))
        cancelAlarm(context, requestCodeFor(KIND_BILL_H0, billId))
    }

    private fun nextEventTriggerMillis(event: ScheduleEventEntity): Long? {
        val hour = (event.timeMinutes / 60).coerceIn(0, 23)
        val minute = (event.timeMinutes % 60).coerceIn(0, 59)
        val now = System.currentTimeMillis()
        return if (event.repeatMode == RepeatMode.DAILY.name) {
            val today = Formatters.todayEpochDay()
            val candidateToday = Formatters.epochDayToMillis(today, hour, minute)
            if (candidateToday > now) candidateToday else Formatters.epochDayToMillis(today + 1, hour, minute)
        } else {
            val trigger = Formatters.epochDayToMillis(event.dateEpochDay, hour, minute)
            if (trigger > now) trigger else null
        }
    }

    private fun buildIntent(
        context: Context,
        title: String,
        body: String,
        channelId: String,
        notificationId: Int,
        kind: String,
        itemId: Long
    ): Intent {
        return Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_CHANNEL_ID, channelId)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            putExtra(EXTRA_KIND, kind)
            putExtra(EXTRA_ITEM_ID, itemId)
        }
    }

    private fun scheduleAlarm(context: Context, requestCode: Int, triggerAtMillis: Long, intent: Intent) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (canScheduleExactAlarms(context)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    private fun cancelAlarm(context: Context, requestCode: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pendingIntent)
    }

    private fun requestCodeFor(kind: String, id: Long): Int {
        val base = when (kind) {
            KIND_EVENT -> 100_000
            KIND_TASK -> 200_000
            KIND_BILL_H3 -> 300_000
            KIND_BILL_H0 -> 400_000
            else -> 500_000
        }
        return base + (id.toInt() and 0x0FFFF)
    }
}
