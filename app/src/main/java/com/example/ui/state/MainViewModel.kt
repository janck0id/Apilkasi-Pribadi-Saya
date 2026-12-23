package com.example.ui.state

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiResponseParser
import com.example.data.ai.ChatMessageUiModel
import com.example.data.ai.GeminiApiClient
import com.example.data.ai.GeminiResult
import com.example.data.ai.StoredAiAction
import com.example.data.alarm.IndonesianCity
import com.example.data.alarm.PrayerTimeCalculator
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupPayload
import com.example.data.local.AlarmEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.DailyLogEntity
import com.example.data.local.RecurringBillEntity
import com.example.data.local.SavingsDepositEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.ScheduleEventEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.PrayerAlertMode
import com.example.data.model.PrayerName
import com.example.data.model.RepeatMode
import com.example.data.model.TaskPriority
import com.example.data.model.ThemeMode
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPrefsState
import com.example.data.repository.AsistenRepository
import com.example.data.security.PinSecurityManager
import com.example.util.Formatters
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.ceil

class MainViewModel(
    private val repository: AsistenRepository,
    private val preferences: UserPreferences,
    private val backupManager: BackupManager,
    private val geminiApiClient: GeminiApiClient
) : ViewModel() {

    private val _isUnlocked = MutableStateFlow(false)
    private val _hasInitializedLockState = MutableStateFlow(false)
    private val _isAiLoading = MutableStateFlow(false)
    private val _pendingRestorePayload = MutableStateFlow<BackupPayload?>(null)
    val pendingRestorePayload: StateFlow<BackupPayload?> = _pendingRestorePayload.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    private val roomFlows = combine(
        repository.transactions,
        repository.scheduleEvents,
        repository.tasks,
        repository.recurringBills,
        repository.dailyLogs
    ) { transactions, events, tasks, bills, logs ->
        RoomBundle(transactions, events, tasks, bills, logs)
    }

    private val extrasFlow = combine(
        repository.savingsGoals,
        repository.savingsDeposits,
        repository.alarms,
        repository.chatMessages
    ) { goals, deposits, alarms, chats ->
        ExtrasBundle(goals, deposits, alarms, chats)
    }

    private val uiFlagsFlow = combine(
        _isUnlocked,
        _isAiLoading
    ) { unlocked, aiLoading ->
        unlocked to aiLoading
    }

    val uiState: StateFlow<MainUiState> = combine(
        preferences.prefsFlow,
        roomFlows,
        extrasFlow,
        uiFlagsFlow
    ) { prefs, bundle, extras, (unlocked, aiLoading) ->
        if (!_hasInitializedLockState.value) {
            _hasInitializedLockState.value = true
            _isUnlocked.value = !prefs.pinEnabled
        }
        buildUiState(
            prefs = prefs,
            bundle = bundle,
            extras = extras,
            unlocked = if (!prefs.pinEnabled) true else unlocked,
            aiLoading = aiLoading
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    private fun buildUiState(
        prefs: UserPrefsState,
        bundle: RoomBundle,
        extras: ExtrasBundle,
        unlocked: Boolean,
        aiLoading: Boolean
    ): MainUiState {
        val today = Formatters.todayEpochDay()
        val yearMonth = Formatters.currentYearMonth()
        val remainingDays = Formatters.remainingDaysInMonthInclusive(today)

        var totalIncome = 0L
        var totalExpense = 0L
        var monthIncome = 0L
        var monthExpense = 0L
        var todayExpense = 0L
        val categoryTotals = mutableMapOf<TransactionCategory, Long>()

        bundle.transactions.forEach { tx ->
            val isIncome = tx.type == TransactionType.INCOME.name
            if (isIncome) totalIncome += tx.amountRupiah else totalExpense += tx.amountRupiah

            if (Formatters.epochDayToYearMonth(tx.dateEpochDay) == yearMonth) {
                if (isIncome) {
                    monthIncome += tx.amountRupiah
                } else {
                    monthExpense += tx.amountRupiah
                    val cat = TransactionCategory.fromStored(tx.category)
                    categoryTotals[cat] = (categoryTotals[cat] ?: 0L) + tx.amountRupiah
                }
            }
            if (!isIncome && tx.dateEpochDay == today) {
                todayExpense += tx.amountRupiah
            }
        }

        val balance = totalIncome - totalExpense
        val budget = prefs.monthlyBudgetRupiah
        val remainingBudget = budget - monthExpense
        val isOverBudget = budget > 0L && remainingBudget < 0L
        val safeDaily = if (budget > 0L && remainingBudget > 0L) {
            remainingBudget / remainingDays
        } else {
            0L
        }

        val recaps = categoryTotals.entries
            .sortedByDescending { it.value }
            .map { (cat, amt) ->
                CategoryRecap(
                    category = cat,
                    amount = amt,
                    share = if (monthExpense > 0L) (amt.toFloat() / monthExpense.toFloat()).coerceIn(0f, 1f) else 0f
                )
            }

        val todayEvents = bundle.events
            .filter { it.repeatMode == RepeatMode.DAILY.name || it.dateEpochDay == today }
            .sortedBy { it.timeMinutes }

        val upcomingTasks = bundle.tasks
            .filter { !it.isDone }
            .sortedWith(
                compareBy<TaskEntity>(
                    { if (it.deadlineEpochDay == null) 1 else 0 },
                    { it.deadlineEpochDay ?: Long.MAX_VALUE },
                    { TaskPriority.entries.firstOrNull { p -> p.name == it.priority }?.sortOrder ?: 9 }
                )
            )
            .take(5)

        val depositsByGoal = extras.deposits.groupBy { it.goalId }
        val goalModels = extras.goals.map { goal ->
            val goalDeposits = depositsByGoal[goal.id].orEmpty().sortedByDescending { it.dateEpochDay }
            val saved = goalDeposits.sumOf { it.amountRupiah }
            val remaining = (goal.targetAmountRupiah - saved).coerceAtLeast(0L)
            val progress = if (goal.targetAmountRupiah > 0L) {
                (saved.toFloat() / goal.targetAmountRupiah.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            val estMonthly = if (remaining > 0L && goal.deadlineEpochDay != null) {
                val months = Formatters.monthsBetweenInclusive(today, goal.deadlineEpochDay)
                ceil(remaining.toDouble() / months.toDouble()).toLong()
            } else {
                null
            }
            SavingsGoalUiModel(
                goal = goal,
                savedAmount = saved,
                deposits = goalDeposits,
                progressFraction = progress,
                remainingAmount = remaining,
                estimatedMonthlyDeposit = estMonthly
            )
        }

        val todayLog = bundle.logs.firstOrNull { it.dateEpochDay == today }
            ?: DailyLogEntity(dateEpochDay = today)

        val unpaidBills = bundle.bills.count { it.lastPaidYearMonth != yearMonth }

        val prayerSchedules = runCatching {
            PrayerTimeCalculator.calculateScheduleForDate(prefs.prayerPrefs)
        }.getOrDefault(emptyList())
        val nextPrayer = runCatching {
            PrayerTimeCalculator.getNextUpcomingPrayer(prefs.prayerPrefs)
        }.getOrNull()

        val chatModels = extras.chats.map { entity ->
            ChatMessageUiModel(
                id = entity.id,
                role = entity.role,
                text = entity.text,
                actions = AiResponseParser.deserializeActions(entity.actionsJson),
                createdAtMillis = entity.createdAtMillis
            )
        }

        return MainUiState(
            todayEpochDay = today,
            currentYearMonth = yearMonth,
            prefs = prefs,
            isPrefsLoaded = true,
            isUnlocked = unlocked,
            transactions = bundle.transactions,
            scheduleEvents = bundle.events,
            tasks = bundle.tasks,
            recurringBills = bundle.bills,
            savingsGoals = goalModels,
            alarms = extras.alarms,
            prayerSchedules = prayerSchedules,
            nextPrayer = nextPrayer,
            chatMessages = chatModels,
            isAiLoading = aiLoading,
            todayLog = todayLog,
            totalBalanceRupiah = balance,
            monthlyIncomeRupiah = monthIncome,
            monthlyExpenseRupiah = monthExpense,
            todayExpenseRupiah = todayExpense,
            remainingBudgetRupiah = remainingBudget,
            safeDailyAllowanceRupiah = safeDaily,
            remainingDaysInMonth = remainingDays,
            isOverBudget = isOverBudget,
            categoryRecaps = recaps,
            todayEvents = todayEvents,
            upcomingTasks = upcomingTasks,
            unpaidBillsCount = unpaidBills
        )
    }

    // --- Lock & Security ---
    fun lockIfEnabled() {
        if (uiState.value.prefs.pinEnabled) _isUnlocked.value = false
    }

    fun unlockWithBiometric() {
        _isUnlocked.value = true
    }

    fun tryUnlockWithPin(pin: String): Boolean {
        val prefs = uiState.value.prefs
        val ok = PinSecurityManager.verifyPin(pin, prefs.pinHashEncrypted, prefs.pinSaltBase64)
        if (ok) _isUnlocked.value = true
        return ok
    }

    fun verifyCurrentPin(pin: String): Boolean {
        val prefs = uiState.value.prefs
        return PinSecurityManager.verifyPin(pin, prefs.pinHashEncrypted, prefs.pinSaltBase64)
    }

    fun setPin(newPin: String) {
        viewModelScope.launch {
            val credential = PinSecurityManager.createCredential(newPin)
            preferences.savePinCredentials(credential.encryptedHashBase64, credential.saltBase64)
            _isUnlocked.value = true
            emitMessage("PIN kunci aplikasi disimpan.")
        }
    }

    fun disablePin() {
        viewModelScope.launch {
            preferences.disablePin()
            _isUnlocked.value = true
            emitMessage("Kunci aplikasi dimatikan.")
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setBiometricEnabled(enabled)
            emitMessage(if (enabled) "Sidik jari diaktifkan." else "Sidik jari dimatikan.")
        }
    }

    // --- Preferences & AI Settings ---
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setMonthlyBudget(amountRupiah: Long) {
        viewModelScope.launch {
            preferences.setMonthlyBudget(amountRupiah)
            emitMessage("Anggaran bulanan diperbarui.")
        }
    }

    fun setAiModelDefault(model: String) {
        viewModelScope.launch {
            preferences.setAiModelDefault(model)
            emitMessage("Model AI default disimpan.")
        }
    }

    fun saveGeminiApiKey(rawKey: String) {
        viewModelScope.launch {
            if (rawKey.trim().isEmpty()) {
                emitMessage("API key tidak boleh kosong.")
                return@launch
            }
            preferences.saveGeminiApiKey(rawKey)
            emitMessage("API key Gemini disimpan terenkripsi di HP.")
        }
    }

    fun clearGeminiApiKey() {
        viewModelScope.launch {
            preferences.clearGeminiApiKey()
            emitMessage("API key Gemini dihapus.")
        }
    }

    fun setAiIncludeContext(include: Boolean) {
        viewModelScope.launch { preferences.setAiIncludeContext(include) }
    }

    // --- Gemini AI Chat ---
    fun sendChatMessage(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _isAiLoading.value) return

        viewModelScope.launch {
            val state = uiState.value
            val priorHistory = state.chatMessages
                .filter { it.role == "USER" || it.role == "ASSISTANT" }
                .takeLast(6)
                .map { it.role to it.text }

            repository.insertChatMessage(role = "USER", text = prompt)
            _isAiLoading.value = true

            try {
                val apiKey = preferences.getDecryptedGeminiApiKey()
                val contextSummary = if (state.prefs.aiIncludeContext) buildMinimalContext(state) else null
                val result = geminiApiClient.sendMessage(
                    apiKey = apiKey,
                    modelName = state.prefs.aiModelDefault,
                    userMessage = prompt,
                    contextSummary = contextSummary,
                    recentHistory = priorHistory
                )

                when (result) {
                    is GeminiResult.Success -> {
                        val actionsJson = AiResponseParser.serializeActions(result.parsed.actions)
                        repository.insertChatMessage(
                            role = "ASSISTANT",
                            text = result.parsed.reply,
                            actionsJson = actionsJson
                        )
                    }
                    is GeminiResult.Error -> {
                        repository.insertChatMessage(
                            role = "ERROR",
                            text = result.userMessage
                        )
                    }
                }
            } finally {
                _isAiLoading.value = false
            }
        }
    }

    fun confirmSaveAiAction(messageId: Long, action: StoredAiAction) {
        viewModelScope.launch {
            val saved = repository.confirmAndSaveAiAction(messageId, action)
            if (saved) {
                val label = when (action.actionType) {
                    "TRANSACTION" -> "Transaksi disimpan."
                    "SCHEDULE" -> "Kegiatan disimpan & pengingat diatur."
                    "TASK" -> "Tugas disimpan."
                    else -> "Catatan disimpan."
                }
                emitMessage(label)
            }
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repository.clearChatHistory()
            emitMessage("Riwayat chat dihapus.")
        }
    }

    private fun buildMinimalContext(state: MainUiState): String {
        val isoDate = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            .format(Formatters.epochDayToCalendar(state.todayEpochDay).time)
        return buildString {
            appendLine("Tanggal: $isoDate")
            appendLine("Anggaran bulan ini: ${Formatters.formatRupiah(state.prefs.monthlyBudgetRupiah)}")
            appendLine("Total masuk bulan ini: ${Formatters.formatRupiah(state.monthlyIncomeRupiah)}")
            appendLine("Total keluar bulan ini: ${Formatters.formatRupiah(state.monthlyExpenseRupiah)}")
            appendLine("Jatah aman per hari: ${Formatters.formatRupiah(state.safeDailyAllowanceRupiah)} (${state.remainingDaysInMonth} hari tersisa)")
            if (state.categoryRecaps.isNotEmpty()) {
                appendLine(
                    "Rekap pengeluaran per kategori: " + state.categoryRecaps.joinToString(", ") {
                        "${it.category.label} ${Formatters.formatRupiah(it.amount)}"
                    }
                )
            }
            if (state.todayEvents.isNotEmpty()) {
                appendLine(
                    "Jadwal hari ini: " + state.todayEvents.joinToString("; ") {
                        "${Formatters.formatTime(it.timeMinutes)} ${it.name}"
                    }
                )
            }
            val openTasks = state.tasks.filter { !it.isDone }.take(12)
            if (openTasks.isNotEmpty()) {
                appendLine(
                    "Tugas belum selesai: " + openTasks.joinToString("; ") { t ->
                        val due = t.deadlineEpochDay?.let { " (tenggat ${Formatters.formatDateShort(it)})" } ?: ""
                        "${t.title} [${t.priority}]$due"
                    }
                )
            }
            appendLine(
                "Catatan harian: air ${state.todayLog.waterGlasses} gelas, " +
                    "tidur ${Formatters.formatHours(state.todayLog.sleepHours)}, " +
                    "olahraga ${state.todayLog.exerciseMinutes} menit."
            )
        }
    }

    // --- Transactions ---
    fun saveTransaction(entity: TransactionEntity) {
        viewModelScope.launch {
            repository.saveTransaction(entity)
            emitMessage(if (entity.id == 0L) "Transaksi ditambahkan." else "Transaksi diperbarui.")
        }
    }

    fun deleteTransaction(entity: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(entity)
            emitMessage("Transaksi dihapus.")
        }
    }

    // --- Schedule Events ---
    fun saveScheduleEvent(entity: ScheduleEventEntity) {
        viewModelScope.launch {
            repository.saveScheduleEvent(entity)
            emitMessage(if (entity.id == 0L) "Kegiatan ditambahkan." else "Kegiatan diperbarui.")
        }
    }

    fun deleteScheduleEvent(entity: ScheduleEventEntity) {
        viewModelScope.launch {
            repository.deleteScheduleEvent(entity)
            emitMessage("Kegiatan dihapus.")
        }
    }

    // --- Alarms ---
    fun saveAlarm(entity: AlarmEntity) {
        viewModelScope.launch {
            repository.saveAlarm(entity)
            emitMessage(if (entity.id == 0L) "Alarm disimpan." else "Alarm diperbarui.")
        }
    }

    fun toggleAlarm(entity: AlarmEntity, enabled: Boolean) {
        viewModelScope.launch { repository.toggleAlarm(entity, enabled) }
    }

    fun deleteAlarm(entity: AlarmEntity) {
        viewModelScope.launch {
            repository.deleteAlarm(entity)
            emitMessage("Alarm dihapus.")
        }
    }

    // --- Prayer / Adzan ---
    fun selectPrayerCity(city: IndonesianCity) {
        viewModelScope.launch {
            preferences.setPrayerLocation(city.name, city.latitude, city.longitude)
            repository.reschedulePrayers(preferences.getSnapshot().prayerPrefs)
            emitMessage("Lokasi shalat diatur ke ${city.name}.")
        }
    }

    fun setPrayerLocationFromCoordinates(name: String, lat: Double, lng: Double) {
        viewModelScope.launch {
            preferences.setPrayerLocation(name, lat, lng)
            repository.reschedulePrayers(preferences.getSnapshot().prayerPrefs)
            emitMessage("Lokasi GPS disimpan: $name.")
        }
    }

    fun setPrayerMode(prayer: PrayerName, mode: PrayerAlertMode) {
        viewModelScope.launch {
            preferences.setPrayerMode(prayer, mode)
            repository.reschedulePrayers(preferences.getSnapshot().prayerPrefs)
        }
    }

    fun adjustPrayerMinutes(prayer: PrayerName, minutes: Int) {
        viewModelScope.launch {
            preferences.setPrayerAdjustment(prayer, minutes.coerceIn(-30, 30))
            repository.reschedulePrayers(preferences.getSnapshot().prayerPrefs)
        }
    }

    fun setPrayerAudio(uri: String, title: String) {
        viewModelScope.launch {
            preferences.setPrayerAudio(uri, title)
            repository.reschedulePrayers(preferences.getSnapshot().prayerPrefs)
            emitMessage("Audio adzan dipilih: $title")
        }
    }

    fun clearPrayerAudio() {
        viewModelScope.launch {
            preferences.clearPrayerAudio()
            repository.reschedulePrayers(preferences.getSnapshot().prayerPrefs)
            emitMessage("Audio adzan dikembalikan ke nada perangkat.")
        }
    }

    // --- Tasks ---
    fun saveTask(entity: TaskEntity) {
        viewModelScope.launch {
            repository.saveTask(entity)
            emitMessage(if (entity.id == 0L) "Tugas ditambahkan." else "Tugas diperbarui.")
        }
    }

    fun toggleTaskDone(entity: TaskEntity) {
        viewModelScope.launch { repository.toggleTaskDone(entity) }
    }

    fun deleteTask(entity: TaskEntity) {
        viewModelScope.launch {
            repository.deleteTask(entity)
            emitMessage("Tugas dihapus.")
        }
    }

    // --- Recurring Bills ---
    fun saveRecurringBill(entity: RecurringBillEntity) {
        viewModelScope.launch {
            repository.saveRecurringBill(entity)
            emitMessage(if (entity.id == 0L) "Tagihan rutin disimpan." else "Tagihan rutin diperbarui.")
        }
    }

    fun deleteRecurringBill(entity: RecurringBillEntity) {
        viewModelScope.launch {
            repository.deleteRecurringBill(entity)
            emitMessage("Tagihan rutin dihapus.")
        }
    }

    fun markBillPaid(bill: RecurringBillEntity) {
        viewModelScope.launch {
            repository.markBillPaidThisMonth(bill)
            emitMessage("${bill.name} dicatat sebagai pengeluaran.")
        }
    }

    // --- Savings Goals & Deposits ---
    fun saveSavingsGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch {
            repository.saveSavingsGoal(goal)
            emitMessage(if (goal.id == 0L) "Target tabungan dibuat." else "Target tabungan diperbarui.")
        }
    }

    fun deleteSavingsGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch {
            repository.deleteSavingsGoal(goal)
            emitMessage("Target tabungan dihapus.")
        }
    }

    fun addSavingsDeposit(goalId: Long, amountRupiah: Long, note: String) {
        viewModelScope.launch {
            repository.addSavingsDeposit(goalId, amountRupiah, note)
            emitMessage("Setoran tabungan dicatat.")
        }
    }

    fun deleteSavingsDeposit(deposit: SavingsDepositEntity) {
        viewModelScope.launch {
            repository.deleteSavingsDeposit(deposit)
            emitMessage("Setoran dihapus.")
        }
    }

    // --- Daily Log ---
    fun adjustWater(delta: Int) {
        viewModelScope.launch {
            repository.updateDailyLog { it.copy(waterGlasses = (it.waterGlasses + delta).coerceIn(0, 30)) }
        }
    }

    fun adjustSleep(deltaHours: Float) {
        viewModelScope.launch {
            repository.updateDailyLog {
                val next = ((it.sleepHours + deltaHours) * 2).toInt() / 2f
                it.copy(sleepHours = next.coerceIn(0f, 24f))
            }
        }
    }

    fun adjustExercise(deltaMinutes: Int) {
        viewModelScope.launch {
            repository.updateDailyLog { it.copy(exerciseMinutes = (it.exerciseMinutes + deltaMinutes).coerceIn(0, 600)) }
        }
    }

    // --- Backup & Restore ---
    fun onBackupFolderSelected(treeUri: Uri) {
        viewModelScope.launch {
            val name = backupManager.resolveFolderDisplayName(treeUri)
            preferences.setBackupFolder(treeUri.toString(), name)
            backupManager.scheduleWeeklyBackup()
            emitMessage("Folder cadangan mingguan dipilih: $name")
        }
    }

    fun clearBackupFolder() {
        viewModelScope.launch {
            preferences.clearBackupFolder()
            backupManager.cancelWeeklyBackup()
            emitMessage("Cadangan otomatis mingguan dimatikan.")
        }
    }

    fun runBackupNow() {
        viewModelScope.launch {
            val folderUri = uiState.value.prefs.backupFolderUri
            if (folderUri.isBlank()) {
                emitMessage("Pilih folder cadangan terlebih dahulu.")
                return@launch
            }
            val result = backupManager.writeBackupToTreeUri(folderUri)
            result.onSuccess { fileName ->
                emitMessage("Cadangan berhasil disimpan ($fileName).")
            }.onFailure { err ->
                emitMessage("Gagal mencadangkan: ${err.message ?: "akses folder bermasalah"}")
            }
        }
    }

    fun prepareRestoreFromFile(fileUri: Uri) {
        viewModelScope.launch {
            val result = backupManager.parseBackupFromUri(fileUri)
            result.onSuccess { payload ->
                _pendingRestorePayload.value = payload
            }.onFailure { err ->
                emitMessage("File cadangan gagal dibaca: ${err.message ?: "format tidak valid"}")
            }
        }
    }

    fun dismissRestoreDialog() {
        _pendingRestorePayload.value = null
    }

    fun confirmRestore() {
        val payload = _pendingRestorePayload.value ?: return
        _pendingRestorePayload.value = null
        viewModelScope.launch {
            val result = backupManager.restorePayload(payload)
            result.onSuccess {
                emitMessage("Data berhasil dipulihkan (${payload.totalRecordCount()} catatan).")
            }.onFailure { err ->
                emitMessage("Gagal memulihkan: ${err.message ?: "terjadi kesalahan"}")
            }
        }
    }

    private fun emitMessage(text: String) {
        _messages.tryEmit(text)
    }

    private data class RoomBundle(
        val transactions: List<TransactionEntity>,
        val events: List<ScheduleEventEntity>,
        val tasks: List<TaskEntity>,
        val bills: List<RecurringBillEntity>,
        val logs: List<DailyLogEntity>
    )

    private data class ExtrasBundle(
        val goals: List<SavingsGoalEntity>,
        val deposits: List<SavingsDepositEntity>,
        val alarms: List<AlarmEntity>,
        val chats: List<ChatMessageEntity>
    )

    class Factory(
        private val repository: AsistenRepository,
        private val preferences: UserPreferences,
        private val backupManager: BackupManager,
        private val geminiApiClient: GeminiApiClient
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository, preferences, backupManager, geminiApiClient) as T
        }
    }
}
