package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // INCOME or EXPENSE
    val amountRupiah: Long,
    val category: String, // TransactionCategory name
    val note: String,
    val dateEpochDay: Long,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "schedule_events")
data class ScheduleEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val timeMinutes: Int, // 0..1439
    val dateEpochDay: Long,
    val repeatMode: String, // ONCE or DAILY
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val deadlineEpochDay: Long?, // nullable optional deadline
    val priority: String, // HIGH, MEDIUM, LOW
    val isDone: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "recurring_bills")
data class RecurringBillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val amountRupiah: Long,
    val dueDayOfMonth: Int, // 1..31
    val reminderEnabled: Boolean = true,
    val lastPaidYearMonth: String? = null // e.g., "2026-12"
)

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetAmountRupiah: Long,
    val deadlineEpochDay: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "savings_deposits",
    foreignKeys = [
        ForeignKey(
            entity = SavingsGoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("goalId")]
)
data class SavingsDepositEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goalId: Long,
    val amountRupiah: Long,
    val dateEpochDay: Long,
    val note: String = ""
)

@Entity(tableName = "daily_logs")
data class DailyLogEntity(
    @PrimaryKey val dateEpochDay: Long,
    val waterGlasses: Int = 0,
    val sleepHours: Float = 0f,
    val exerciseMinutes: Int = 0
)

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val hour: Int, // 0..23
    val minute: Int, // 0..59
    val repeatDaysMask: Int = 0, // bit 0 = Senin .. bit 6 = Minggu; 0 = sekali
    val enabled: Boolean = true,
    val soundUri: String? = null,
    val soundTitle: String = "Nada alarm bawaan",
    val snoozeMinutes: Int = 10,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // USER, ASSISTANT, ERROR
    val text: String,
    val actionsJson: String = "[]",
    val createdAtMillis: Long = System.currentTimeMillis()
)


