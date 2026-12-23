package com.example.ui.state

import com.example.data.ai.ChatMessageUiModel
import com.example.data.alarm.PrayerScheduleItem
import com.example.data.local.AlarmEntity
import com.example.data.local.DailyLogEntity
import com.example.data.local.RecurringBillEntity
import com.example.data.local.SavingsDepositEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.ScheduleEventEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.TransactionCategory
import com.example.data.preferences.UserPrefsState
import com.example.util.Formatters

data class SavingsGoalUiModel(
    val goal: SavingsGoalEntity,
    val savedAmount: Long,
    val deposits: List<SavingsDepositEntity>,
    val progressFraction: Float,
    val remainingAmount: Long,
    val estimatedMonthlyDeposit: Long?
)

data class CategoryRecap(
    val category: TransactionCategory,
    val amount: Long,
    val share: Float
)

data class MainUiState(
    val todayEpochDay: Long = Formatters.todayEpochDay(),
    val currentYearMonth: String = Formatters.currentYearMonth(),
    val prefs: UserPrefsState = UserPrefsState(),
    val isPrefsLoaded: Boolean = false,
    val isUnlocked: Boolean = true,

    val transactions: List<TransactionEntity> = emptyList(),
    val scheduleEvents: List<ScheduleEventEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val recurringBills: List<RecurringBillEntity> = emptyList(),
    val savingsGoals: List<SavingsGoalUiModel> = emptyList(),
    val alarms: List<AlarmEntity> = emptyList(),
    val prayerSchedules: List<PrayerScheduleItem> = emptyList(),
    val nextPrayer: PrayerScheduleItem? = null,
    val chatMessages: List<ChatMessageUiModel> = emptyList(),
    val isAiLoading: Boolean = false,
    val todayLog: DailyLogEntity = DailyLogEntity(dateEpochDay = Formatters.todayEpochDay()),

    // Derived Dashboard & Money metrics
    val totalBalanceRupiah: Long = 0L,
    val monthlyIncomeRupiah: Long = 0L,
    val monthlyExpenseRupiah: Long = 0L,
    val todayExpenseRupiah: Long = 0L,
    val remainingBudgetRupiah: Long = 0L,
    val safeDailyAllowanceRupiah: Long = 0L,
    val remainingDaysInMonth: Int = 1,
    val isOverBudget: Boolean = false,
    val categoryRecaps: List<CategoryRecap> = emptyList(),
    val todayEvents: List<ScheduleEventEntity> = emptyList(),
    val upcomingTasks: List<TaskEntity> = emptyList(),
    val unpaidBillsCount: Int = 0
)
