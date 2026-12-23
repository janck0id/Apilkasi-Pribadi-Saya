package com.example.data.backup

import com.example.data.local.AlarmEntity
import com.example.data.local.DailyLogEntity
import com.example.data.local.RecurringBillEntity
import com.example.data.local.SavingsDepositEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.ScheduleEventEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TransactionEntity
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class BackupPayload(
    val version: Int = 2,
    val appName: String = "Asisten Dika",
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val monthlyBudgetRupiah: Long = 0L,
    val transactions: List<BackupTransaction> = emptyList(),
    val scheduleEvents: List<BackupEvent> = emptyList(),
    val tasks: List<BackupTask> = emptyList(),
    val recurringBills: List<BackupBill> = emptyList(),
    val savingsGoals: List<BackupSavingsGoal> = emptyList(),
    val savingsDeposits: List<BackupSavingsDeposit> = emptyList(),
    val dailyLogs: List<BackupDailyLog> = emptyList(),
    val alarms: List<BackupAlarm> = emptyList()
) {
    fun totalRecordCount(): Int =
        transactions.size + scheduleEvents.size + tasks.size +
            recurringBills.size + savingsGoals.size + savingsDeposits.size +
            dailyLogs.size + alarms.size
}

@JsonClass(generateAdapter = true)
data class BackupTransaction(
    val id: Long,
    val type: String,
    val amountRupiah: Long,
    val category: String,
    val note: String,
    val dateEpochDay: Long,
    val createdAtMillis: Long
)

@JsonClass(generateAdapter = true)
data class BackupEvent(
    val id: Long,
    val name: String,
    val timeMinutes: Int,
    val dateEpochDay: Long,
    val repeatMode: String,
    val createdAtMillis: Long
)

@JsonClass(generateAdapter = true)
data class BackupTask(
    val id: Long,
    val title: String,
    val deadlineEpochDay: Long?,
    val priority: String,
    val isDone: Boolean,
    val createdAtMillis: Long
)

@JsonClass(generateAdapter = true)
data class BackupBill(
    val id: Long,
    val name: String,
    val amountRupiah: Long,
    val dueDayOfMonth: Int,
    val reminderEnabled: Boolean,
    val lastPaidYearMonth: String?
)

@JsonClass(generateAdapter = true)
data class BackupSavingsGoal(
    val id: Long,
    val name: String,
    val targetAmountRupiah: Long,
    val deadlineEpochDay: Long?,
    val createdAtMillis: Long
)

@JsonClass(generateAdapter = true)
data class BackupSavingsDeposit(
    val id: Long,
    val goalId: Long,
    val amountRupiah: Long,
    val dateEpochDay: Long,
    val note: String
)

@JsonClass(generateAdapter = true)
data class BackupDailyLog(
    val dateEpochDay: Long,
    val waterGlasses: Int,
    val sleepHours: Float,
    val exerciseMinutes: Int
)

@JsonClass(generateAdapter = true)
data class BackupAlarm(
    val id: Long,
    val label: String,
    val hour: Int,
    val minute: Int,
    val repeatDaysMask: Int,
    val enabled: Boolean,
    val snoozeMinutes: Int,
    val createdAtMillis: Long
)

fun TransactionEntity.toBackup() = BackupTransaction(id, type, amountRupiah, category, note, dateEpochDay, createdAtMillis)
fun BackupTransaction.toEntity() = TransactionEntity(id, type, amountRupiah, category, note, dateEpochDay, createdAtMillis)

fun ScheduleEventEntity.toBackup() = BackupEvent(id, name, timeMinutes, dateEpochDay, repeatMode, createdAtMillis)
fun BackupEvent.toEntity() = ScheduleEventEntity(id, name, timeMinutes, dateEpochDay, repeatMode, createdAtMillis)

fun TaskEntity.toBackup() = BackupTask(id, title, deadlineEpochDay, priority, isDone, createdAtMillis)
fun BackupTask.toEntity() = TaskEntity(id, title, deadlineEpochDay, priority, isDone, createdAtMillis)

fun RecurringBillEntity.toBackup() = BackupBill(id, name, amountRupiah, dueDayOfMonth, reminderEnabled, lastPaidYearMonth)
fun BackupBill.toEntity() = RecurringBillEntity(id, name, amountRupiah, dueDayOfMonth, reminderEnabled, lastPaidYearMonth)

fun SavingsGoalEntity.toBackup() = BackupSavingsGoal(id, name, targetAmountRupiah, deadlineEpochDay, createdAtMillis)
fun BackupSavingsGoal.toEntity() = SavingsGoalEntity(id, name, targetAmountRupiah, deadlineEpochDay, createdAtMillis)

fun SavingsDepositEntity.toBackup() = BackupSavingsDeposit(id, goalId, amountRupiah, dateEpochDay, note)
fun BackupSavingsDeposit.toEntity() = SavingsDepositEntity(id, goalId, amountRupiah, dateEpochDay, note)

fun DailyLogEntity.toBackup() = BackupDailyLog(dateEpochDay, waterGlasses, sleepHours, exerciseMinutes)
fun BackupDailyLog.toEntity() = DailyLogEntity(dateEpochDay, waterGlasses, sleepHours, exerciseMinutes)

fun AlarmEntity.toBackup() = BackupAlarm(id, label, hour, minute, repeatDaysMask, enabled, snoozeMinutes, createdAtMillis)
fun BackupAlarm.toEntity() = AlarmEntity(
    id = id,
    label = label,
    hour = hour.coerceIn(0, 23),
    minute = minute.coerceIn(0, 59),
    repeatDaysMask = repeatDaysMask,
    enabled = enabled,
    soundUri = null, // Device-local SAF URIs aren't portable across devices
    soundTitle = "Nada alarm bawaan",
    snoozeMinutes = snoozeMinutes.coerceIn(1, 60),
    createdAtMillis = createdAtMillis
)
