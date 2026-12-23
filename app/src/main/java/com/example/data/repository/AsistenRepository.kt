package com.example.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.data.alarm.AlarmAndPrayerScheduler
import com.example.data.backup.BackupPayload
import com.example.data.backup.toBackup
import com.example.data.backup.toEntity
import com.example.data.local.AlarmEntity
import com.example.data.local.AppDatabase
import com.example.data.local.ChatMessageEntity
import com.example.data.local.DailyLogEntity
import com.example.data.local.RecurringBillEntity
import com.example.data.local.SavingsDepositEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.ScheduleEventEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.data.preferences.PrayerPrefs
import com.example.data.reminder.ReminderScheduler
import com.example.util.Formatters
import kotlinx.coroutines.flow.Flow

class AsistenRepository(
    private val context: Context,
    private val database: AppDatabase
) {
    val transactions: Flow<List<TransactionEntity>> = database.transactionDao().observeAll()
    val scheduleEvents: Flow<List<ScheduleEventEntity>> = database.scheduleDao().observeAll()
    val tasks: Flow<List<TaskEntity>> = database.taskDao().observeAll()
    val recurringBills: Flow<List<RecurringBillEntity>> = database.recurringBillDao().observeAll()
    val savingsGoals: Flow<List<SavingsGoalEntity>> = database.savingsDao().observeGoals()
    val savingsDeposits: Flow<List<SavingsDepositEntity>> = database.savingsDao().observeDeposits()
    val dailyLogs: Flow<List<DailyLogEntity>> = database.dailyLogDao().observeAll()
    val alarms: Flow<List<AlarmEntity>> = database.alarmDao().observeAll()
    val chatMessages: Flow<List<ChatMessageEntity>> = database.chatMessageDao().observeAll()

    // --- Transactions ---
    suspend fun saveTransaction(entity: TransactionEntity) {
        if (entity.id == 0L) {
            database.transactionDao().insert(entity)
        } else {
            database.transactionDao().update(entity)
        }
    }

    suspend fun deleteTransaction(entity: TransactionEntity) {
        database.transactionDao().delete(entity)
    }

    // --- Schedule Events ---
    suspend fun saveScheduleEvent(entity: ScheduleEventEntity) {
        val savedId = if (entity.id == 0L) {
            database.scheduleDao().insert(entity)
        } else {
            database.scheduleDao().update(entity)
            entity.id
        }
        ReminderScheduler.scheduleEvent(context, entity.copy(id = savedId))
    }

    suspend fun deleteScheduleEvent(entity: ScheduleEventEntity) {
        database.scheduleDao().delete(entity)
        ReminderScheduler.cancelEvent(context, entity.id)
    }

    // --- Alarms ---
    suspend fun saveAlarm(entity: AlarmEntity) {
        val savedId = if (entity.id == 0L) {
            database.alarmDao().insert(entity)
        } else {
            database.alarmDao().update(entity)
            entity.id
        }
        AlarmAndPrayerScheduler.scheduleAlarm(context, entity.copy(id = savedId))
    }

    suspend fun toggleAlarm(entity: AlarmEntity, enabled: Boolean) {
        val updated = entity.copy(enabled = enabled)
        database.alarmDao().update(updated)
        if (enabled) {
            AlarmAndPrayerScheduler.scheduleAlarm(context, updated)
        } else {
            AlarmAndPrayerScheduler.cancelAlarm(context, updated.id)
        }
    }

    suspend fun deleteAlarm(entity: AlarmEntity) {
        database.alarmDao().delete(entity)
        AlarmAndPrayerScheduler.cancelAlarm(context, entity.id)
    }

    fun reschedulePrayers(prayerPrefs: PrayerPrefs) {
        AlarmAndPrayerScheduler.scheduleAllPrayers(context, prayerPrefs)
    }

    // --- Tasks ---
    suspend fun saveTask(entity: TaskEntity) {
        val savedId = if (entity.id == 0L) {
            database.taskDao().insert(entity)
        } else {
            database.taskDao().update(entity)
            entity.id
        }
        ReminderScheduler.scheduleTask(context, entity.copy(id = savedId))
    }

    suspend fun toggleTaskDone(entity: TaskEntity) {
        val updated = entity.copy(isDone = !entity.isDone)
        database.taskDao().update(updated)
        if (updated.isDone) {
            ReminderScheduler.cancelTask(context, updated.id)
        } else {
            ReminderScheduler.scheduleTask(context, updated)
        }
    }

    suspend fun deleteTask(entity: TaskEntity) {
        database.taskDao().delete(entity)
        ReminderScheduler.cancelTask(context, entity.id)
    }

    // --- Recurring Bills ---
    suspend fun saveRecurringBill(entity: RecurringBillEntity) {
        val savedId = if (entity.id == 0L) {
            database.recurringBillDao().insert(entity)
        } else {
            database.recurringBillDao().update(entity)
            entity.id
        }
        ReminderScheduler.scheduleBill(context, entity.copy(id = savedId))
    }

    suspend fun deleteRecurringBill(entity: RecurringBillEntity) {
        database.recurringBillDao().delete(entity)
        ReminderScheduler.cancelBill(context, entity.id)
    }

    suspend fun markBillPaidThisMonth(bill: RecurringBillEntity) {
        val currentMonth = Formatters.currentYearMonth()
        val today = Formatters.todayEpochDay()
        val updatedBill = bill.copy(lastPaidYearMonth = currentMonth)

        database.withTransaction {
            database.recurringBillDao().update(updatedBill)
            database.transactionDao().insert(
                TransactionEntity(
                    type = TransactionType.EXPENSE.name,
                    amountRupiah = bill.amountRupiah,
                    category = TransactionCategory.TAGIHAN.name,
                    note = "Bayar tagihan: ${bill.name}",
                    dateEpochDay = today
                )
            )
        }
        ReminderScheduler.scheduleBill(context, updatedBill)
    }

    // --- Savings Goals & Deposits ---
    suspend fun saveSavingsGoal(goal: SavingsGoalEntity) {
        if (goal.id == 0L) {
            database.savingsDao().insertGoal(goal)
        } else {
            database.savingsDao().updateGoal(goal)
        }
    }

    suspend fun deleteSavingsGoal(goal: SavingsGoalEntity) {
        database.savingsDao().deleteGoal(goal)
    }

    suspend fun addSavingsDeposit(goalId: Long, amountRupiah: Long, note: String) {
        database.savingsDao().insertDeposit(
            SavingsDepositEntity(
                goalId = goalId,
                amountRupiah = amountRupiah,
                dateEpochDay = Formatters.todayEpochDay(),
                note = note.trim()
            )
        )
    }

    suspend fun deleteSavingsDeposit(deposit: SavingsDepositEntity) {
        database.savingsDao().deleteDeposit(deposit)
    }

    // --- Daily Log ---
    suspend fun updateDailyLog(
        dateEpochDay: Long = Formatters.todayEpochDay(),
        transform: (DailyLogEntity) -> DailyLogEntity
    ) {
        val existing = database.dailyLogDao().getByDayOnce(dateEpochDay)
            ?: DailyLogEntity(dateEpochDay = dateEpochDay)
        val updated = transform(existing)
        database.dailyLogDao().upsert(updated)
    }

    // --- Reminders & Backup ---
    suspend fun rescheduleAllReminders() {
        database.scheduleDao().getAllOnce().forEach { ReminderScheduler.scheduleEvent(context, it) }
        database.taskDao().getAllOnce().forEach { ReminderScheduler.scheduleTask(context, it) }
        database.recurringBillDao().getAllOnce().forEach { ReminderScheduler.scheduleBill(context, it) }
        database.alarmDao().getAllOnce().forEach { AlarmAndPrayerScheduler.scheduleAlarm(context, it) }
    }

    suspend fun buildBackupPayload(monthlyBudgetRupiah: Long): BackupPayload {
        return BackupPayload(
            version = 2,
            exportedAtMillis = System.currentTimeMillis(),
            monthlyBudgetRupiah = monthlyBudgetRupiah,
            transactions = database.transactionDao().getAllOnce().map { it.toBackup() },
            scheduleEvents = database.scheduleDao().getAllOnce().map { it.toBackup() },
            tasks = database.taskDao().getAllOnce().map { it.toBackup() },
            recurringBills = database.recurringBillDao().getAllOnce().map { it.toBackup() },
            savingsGoals = database.savingsDao().getAllGoalsOnce().map { it.toBackup() },
            savingsDeposits = database.savingsDao().getAllDepositsOnce().map { it.toBackup() },
            dailyLogs = database.dailyLogDao().getAllOnce().map { it.toBackup() },
            alarms = database.alarmDao().getAllOnce().map { it.toBackup() }
        )
    }

    suspend fun restoreFromPayload(payload: BackupPayload) {
        // Cancel existing alarms/reminders first
        database.scheduleDao().getAllOnce().forEach { ReminderScheduler.cancelEvent(context, it.id) }
        database.taskDao().getAllOnce().forEach { ReminderScheduler.cancelTask(context, it.id) }
        database.recurringBillDao().getAllOnce().forEach { ReminderScheduler.cancelBill(context, it.id) }
        database.alarmDao().getAllOnce().forEach { AlarmAndPrayerScheduler.cancelAlarm(context, it.id) }

        val validGoalIds = payload.savingsGoals.map { it.id }.toSet()
        val safeDeposits = payload.savingsDeposits.filter { it.goalId in validGoalIds }

        database.withTransaction {
            database.savingsDao().clearDeposits()
            database.savingsDao().clearGoals()
            database.transactionDao().clearAll()
            database.scheduleDao().clearAll()
            database.taskDao().clearAll()
            database.recurringBillDao().clearAll()
            database.dailyLogDao().clearAll()
            database.alarmDao().clearAll()

            database.transactionDao().insertAll(payload.transactions.map { it.toEntity() })
            database.scheduleDao().insertAll(payload.scheduleEvents.map { it.toEntity() })
            database.taskDao().insertAll(payload.tasks.map { it.toEntity() })
            database.recurringBillDao().insertAll(payload.recurringBills.map { it.toEntity() })
            database.savingsDao().insertGoals(payload.savingsGoals.map { it.toEntity() })
            database.savingsDao().insertDeposits(safeDeposits.map { it.toEntity() })
            database.dailyLogDao().insertAll(payload.dailyLogs.map { it.toEntity() })
            database.alarmDao().insertAll(payload.alarms.map { it.toEntity() })
        }

        rescheduleAllReminders()
    }

    // --- Chat History & AI Action Confirmation ---
    suspend fun insertChatMessage(role: String, text: String, actionsJson: String = "[]"): Long {
        return database.chatMessageDao().insert(
            ChatMessageEntity(role = role, text = text, actionsJson = actionsJson)
        )
    }

    suspend fun clearChatHistory() {
        database.chatMessageDao().clearAll()
    }

    suspend fun confirmAndSaveAiAction(
        messageId: Long,
        action: com.example.data.ai.StoredAiAction
    ): Boolean {
        val message = database.chatMessageDao().getById(messageId) ?: return false
        val list = com.example.data.ai.AiResponseParser.deserializeActions(message.actionsJson)
        val target = list.firstOrNull { it.id == action.id } ?: return false
        if (target.saved) return false

        when (target.actionType) {
            "TRANSACTION" -> {
                if (target.amountRupiah <= 0L) return false
                saveTransaction(
                    TransactionEntity(
                        type = target.transactionType,
                        amountRupiah = target.amountRupiah,
                        category = target.category,
                        note = target.title,
                        dateEpochDay = target.dateEpochDay ?: Formatters.todayEpochDay()
                    )
                )
            }
            "SCHEDULE" -> {
                val mins = target.timeMinutes ?: return false
                saveScheduleEvent(
                    ScheduleEventEntity(
                        name = target.title,
                        timeMinutes = mins.coerceIn(0, 1439),
                        dateEpochDay = target.dateEpochDay ?: Formatters.todayEpochDay(),
                        repeatMode = target.repeatMode
                    )
                )
            }
            "TASK" -> {
                saveTask(
                    TaskEntity(
                        title = target.title,
                        deadlineEpochDay = target.dateEpochDay,
                        priority = target.priority,
                        isDone = false
                    )
                )
            }
            else -> return false
        }

        val updatedList = list.map { if (it.id == target.id) it.copy(saved = true) else it }
        val updatedJson = com.example.data.ai.AiResponseParser.serializeActions(updatedList)
        database.chatMessageDao().update(message.copy(actionsJson = updatedJson))
        return true
    }
}
