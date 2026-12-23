package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AlarmEntity
import com.example.data.local.RecurringBillEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.ScheduleEventEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.MainTab
import com.example.data.model.MoneySection
import com.example.data.model.ScheduleSection
import com.example.data.model.TransactionType
import com.example.ui.screens.AlarmFormDialog
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.BillFormDialog
import kotlinx.coroutines.launch
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DepositFormDialog
import com.example.ui.screens.LockScreen
import com.example.ui.screens.MoneyScreen
import com.example.ui.screens.MonthlyBudgetDialog
import com.example.ui.screens.SavingsGoalFormDialog
import com.example.ui.screens.ScheduleFormDialog
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TaskFormDialog
import com.example.ui.screens.TaskScreen
import com.example.ui.screens.TransactionFormDialog
import com.example.ui.state.MainViewModel
import com.example.ui.theme.AsistenDikaTheme
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsistenDikaRoot(
    viewModel: MainViewModel,
    biometricAvailable: Boolean,
    onRequestBiometricUnlock: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingRestore by viewModel.pendingRestorePayload.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(viewModel) {
        viewModel.messages.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    var currentTab by rememberSaveable { mutableStateOf(MainTab.TODAY) }
    var moneySection by rememberSaveable { mutableStateOf(MoneySection.SUMMARY) }
    var scheduleSection by rememberSaveable { mutableStateOf(ScheduleSection.EVENTS) }
    var showSettings by rememberSaveable { mutableStateOf(false) }

    // Modal Dialog States
    var showTxDialog by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }

    var showBudgetDialog by remember { mutableStateOf(false) }

    var showBillDialog by remember { mutableStateOf(false) }
    var editingBill by remember { mutableStateOf<RecurringBillEntity?>(null) }

    var showGoalDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }

    var depositGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }

    var showEventDialog by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<ScheduleEventEntity?>(null) }

    var showAlarmDialog by remember { mutableStateOf(false) }
    var editingAlarm by remember { mutableStateOf<AlarmEntity?>(null) }

    var showTaskDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }

    var showClearChatDialog by remember { mutableStateOf(false) }

    AsistenDikaTheme(themeMode = uiState.prefs.themeMode) {
        if (!uiState.isPrefsLoaded) {
            // Brief empty surface while DataStore emits initial state (prevents lock flash)
            Box(modifier = Modifier.fillMaxSize())
            return@AsistenDikaTheme
        }

        if (uiState.prefs.pinEnabled && !uiState.isUnlocked) {
            LockScreen(
                biometricAvailable = biometricAvailable,
                biometricEnabled = uiState.prefs.biometricEnabled,
                onVerifyPin = { viewModel.tryUnlockWithPin(it) },
                onBiometricClick = onRequestBiometricUnlock
            )
            return@AsistenDikaTheme
        }

        if (showSettings) {
            SettingsScreen(
                uiState = uiState,
                biometricAvailable = biometricAvailable,
                pendingRestore = pendingRestore,
                onBack = { showSettings = false },
                onSetThemeMode = viewModel::setThemeMode,
                onOpenBudgetDialog = { showBudgetDialog = true },
                onVerifyCurrentPin = viewModel::verifyCurrentPin,
                onSetPin = viewModel::setPin,
                onDisablePin = viewModel::disablePin,
                onSetBiometricEnabled = viewModel::setBiometricEnabled,
                onBackupFolderPicked = viewModel::onBackupFolderSelected,
                onClearBackupFolder = viewModel::clearBackupFolder,
                onRunBackupNow = viewModel::runBackupNow,
                onRestoreFilePicked = viewModel::prepareRestoreFromFile,
                onConfirmRestore = viewModel::confirmRestore,
                onDismissRestore = viewModel::dismissRestoreDialog,
                onSaveAiModel = viewModel::setAiModelDefault,
                onSaveGeminiApiKey = viewModel::saveGeminiApiKey,
                onClearGeminiApiKey = viewModel::clearGeminiApiKey,
                onSetAiIncludeContext = viewModel::setAiIncludeContext
            )
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                val activeTitle = when (currentTab) {
                    MainTab.TODAY -> "Asisten Dika"
                    MainTab.MONEY -> "Uang"
                    MainTab.SCHEDULE -> "Jadwal"
                    MainTab.TASK -> "Tugas"
                    MainTab.ASSISTANT -> "Asisten"
                }

                val fabAction: () -> Unit = when (currentTab) {
                    MainTab.TODAY -> {
                        {
                            editingTx = null
                            showTxDialog = true
                        }
                    }
                    MainTab.MONEY -> when (moneySection) {
                        MoneySection.SUMMARY -> {
                            {
                                editingTx = null
                                showTxDialog = true
                            }
                        }
                        MoneySection.BILLS -> {
                            {
                                editingBill = null
                                showBillDialog = true
                            }
                        }
                        MoneySection.SAVINGS -> {
                            {
                                editingGoal = null
                                showGoalDialog = true
                            }
                        }
                    }
                    MainTab.SCHEDULE -> when (scheduleSection) {
                        ScheduleSection.EVENTS -> {
                            {
                                editingEvent = null
                                showEventDialog = true
                            }
                        }
                        ScheduleSection.ALARMS -> {
                            {
                                editingAlarm = null
                                showAlarmDialog = true
                            }
                        }
                        ScheduleSection.ADZAN -> {
                            {
                                editingAlarm = null
                                showAlarmDialog = true
                            }
                        }
                    }
                    MainTab.TASK -> {
                        {
                            editingTask = null
                            showTaskDialog = true
                        }
                    }
                    MainTab.ASSISTANT -> { {} }
                }

                val fabDesc = when (currentTab) {
                    MainTab.TODAY -> "Catat transaksi baru"
                    MainTab.MONEY -> when (moneySection) {
                        MoneySection.SUMMARY -> "Catat transaksi baru"
                        MoneySection.BILLS -> "Tambah tagihan rutin"
                        MoneySection.SAVINGS -> "Buat target tabungan"
                    }
                    MainTab.SCHEDULE -> when (scheduleSection) {
                        ScheduleSection.EVENTS -> "Tambah kegiatan"
                        ScheduleSection.ALARMS, ScheduleSection.ADZAN -> "Tambah alarm"
                    }
                    MainTab.TASK -> "Tambah tugas"
                    MainTab.ASSISTANT -> ""
                }

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            title = {
                                Text(
                                    text = activeTitle,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            },
                            actions = {
                                if (currentTab == MainTab.ASSISTANT && uiState.chatMessages.isNotEmpty()) {
                                    IconButton(
                                        onClick = { showClearChatDialog = true },
                                        modifier = Modifier.testTag("top_clear_chat_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Hapus riwayat chat"
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { showSettings = true },
                                    modifier = Modifier.testTag("top_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = "Pengaturan"
                                    )
                                }
                            }
                        )
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = tabIcon(tab, selected),
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label, maxLines = 1) },
                                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    },
                    floatingActionButton = {
                        if (currentTab != MainTab.ASSISTANT && !(currentTab == MainTab.SCHEDULE && scheduleSection == ScheduleSection.ADZAN)) {
                            FloatingActionButton(
                                onClick = fabAction,
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("primary_fab")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = fabDesc
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = tabIcon(tab, selected),
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            val contentModifier = Modifier.widthIn(max = 760.dp)
                            when (currentTab) {
                                MainTab.TODAY -> DashboardScreen(
                                    uiState = uiState,
                                    onQuickAddExpense = {
                                        editingTx = null
                                        showTxDialog = true
                                    },
                                    onOpenBudgetDialog = { showBudgetDialog = true },
                                    onOpenScheduleTab = { currentTab = MainTab.SCHEDULE },
                                    onOpenTaskTab = { currentTab = MainTab.TASK },
                                    onOpenBillsSection = {
                                        moneySection = MoneySection.BILLS
                                        currentTab = MainTab.MONEY
                                    },
                                    onOpenSavingsSection = {
                                        moneySection = MoneySection.SAVINGS
                                        currentTab = MainTab.MONEY
                                    },
                                    onOpenAdzanSection = {
                                        scheduleSection = ScheduleSection.ADZAN
                                        currentTab = MainTab.SCHEDULE
                                    },
                                    onToggleTaskDone = viewModel::toggleTaskDone,
                                    onAdjustWater = viewModel::adjustWater,
                                    onAdjustSleep = viewModel::adjustSleep,
                                    onAdjustExercise = viewModel::adjustExercise,
                                    modifier = contentModifier
                                )
                                MainTab.MONEY -> MoneyScreen(
                                    uiState = uiState,
                                    selectedSection = moneySection,
                                    onSelectSection = { moneySection = it },
                                    onAddTransactionClick = {
                                        editingTx = null
                                        showTxDialog = true
                                    },
                                    onEditTransaction = {
                                        editingTx = it
                                        showTxDialog = true
                                    },
                                    onDeleteTransaction = viewModel::deleteTransaction,
                                    onOpenBudgetDialog = { showBudgetDialog = true },
                                    onAddBillClick = {
                                        editingBill = null
                                        showBillDialog = true
                                    },
                                    onEditBill = {
                                        editingBill = it
                                        showBillDialog = true
                                    },
                                    onDeleteBill = viewModel::deleteRecurringBill,
                                    onMarkBillPaid = viewModel::markBillPaid,
                                    onAddSavingsGoalClick = {
                                        editingGoal = null
                                        showGoalDialog = true
                                    },
                                    onEditSavingsGoal = {
                                        editingGoal = it
                                        showGoalDialog = true
                                    },
                                    onDeleteSavingsGoal = viewModel::deleteSavingsGoal,
                                    onAddDepositClick = { depositGoal = it },
                                    modifier = contentModifier
                                )
                                MainTab.SCHEDULE -> ScheduleScreen(
                                    todayEpochDay = uiState.todayEpochDay,
                                    selectedSection = scheduleSection,
                                    onSelectSection = { scheduleSection = it },
                                    events = uiState.scheduleEvents,
                                    alarms = uiState.alarms,
                                    prayerPrefs = uiState.prefs.prayerPrefs,
                                    prayerSchedules = uiState.prayerSchedules,
                                    nextPrayer = uiState.nextPrayer,
                                    onAddEventClick = {
                                        editingEvent = null
                                        showEventDialog = true
                                    },
                                    onEditEvent = {
                                        editingEvent = it
                                        showEventDialog = true
                                    },
                                    onDeleteEvent = viewModel::deleteScheduleEvent,
                                    onAddAlarmClick = {
                                        editingAlarm = null
                                        showAlarmDialog = true
                                    },
                                    onEditAlarm = {
                                        editingAlarm = it
                                        showAlarmDialog = true
                                    },
                                    onToggleAlarm = viewModel::toggleAlarm,
                                    onDeleteAlarm = viewModel::deleteAlarm,
                                    onSelectCity = viewModel::selectPrayerCity,
                                    onLocationFromGps = viewModel::setPrayerLocationFromCoordinates,
                                    onSetPrayerMode = viewModel::setPrayerMode,
                                    onAdjustPrayerMinutes = viewModel::adjustPrayerMinutes,
                                    onSetPrayerAudio = viewModel::setPrayerAudio,
                                    onClearPrayerAudio = viewModel::clearPrayerAudio,
                                    onShowMessage = { msg ->
                                        coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                    modifier = contentModifier
                                )
                                MainTab.TASK -> TaskScreen(
                                    tasks = uiState.tasks,
                                    onAddTaskClick = {
                                        editingTask = null
                                        showTaskDialog = true
                                    },
                                    onToggleDone = viewModel::toggleTaskDone,
                                    onEditTask = {
                                        editingTask = it
                                        showTaskDialog = true
                                    },
                                    onDeleteTask = viewModel::deleteTask,
                                    modifier = contentModifier
                                )
                                MainTab.ASSISTANT -> AssistantScreen(
                                    uiState = uiState,
                                    onSendMessage = viewModel::sendChatMessage,
                                    onConfirmSaveAction = viewModel::confirmSaveAiAction,
                                    onToggleIncludeContext = viewModel::setAiIncludeContext,
                                    onOpenSettings = { showSettings = true },
                                    modifier = contentModifier
                                )
                            }
                        }
                    }
                }
            }
        }

        // Global Dialogs (usable from any screen)
        if (showTxDialog) {
            TransactionFormDialog(
                initial = editingTx,
                defaultType = TransactionType.EXPENSE,
                onSave = { tx ->
                    viewModel.saveTransaction(tx)
                    showTxDialog = false
                    editingTx = null
                },
                onDismiss = {
                    showTxDialog = false
                    editingTx = null
                }
            )
        }

        if (showBudgetDialog) {
            MonthlyBudgetDialog(
                currentBudget = uiState.prefs.monthlyBudgetRupiah,
                onSave = { amount ->
                    viewModel.setMonthlyBudget(amount)
                    showBudgetDialog = false
                },
                onDismiss = { showBudgetDialog = false }
            )
        }

        if (showBillDialog) {
            BillFormDialog(
                initial = editingBill,
                onSave = { bill ->
                    viewModel.saveRecurringBill(bill)
                    showBillDialog = false
                    editingBill = null
                },
                onDismiss = {
                    showBillDialog = false
                    editingBill = null
                }
            )
        }

        if (showGoalDialog) {
            SavingsGoalFormDialog(
                initial = editingGoal,
                onSave = { goal ->
                    viewModel.saveSavingsGoal(goal)
                    showGoalDialog = false
                    editingGoal = null
                },
                onDismiss = {
                    showGoalDialog = false
                    editingGoal = null
                }
            )
        }

        depositGoal?.let { goal ->
            DepositFormDialog(
                goalName = goal.name,
                onSave = { amount, note ->
                    viewModel.addSavingsDeposit(goal.id, amount, note)
                    depositGoal = null
                },
                onDismiss = { depositGoal = null }
            )
        }

        if (showEventDialog) {
            ScheduleFormDialog(
                initial = editingEvent,
                onSave = { event ->
                    viewModel.saveScheduleEvent(event)
                    showEventDialog = false
                    editingEvent = null
                },
                onDismiss = {
                    showEventDialog = false
                    editingEvent = null
                }
            )
        }

        if (showAlarmDialog) {
            AlarmFormDialog(
                initial = editingAlarm,
                onSave = { alarm ->
                    viewModel.saveAlarm(alarm)
                    showAlarmDialog = false
                    editingAlarm = null
                },
                onDismiss = {
                    showAlarmDialog = false
                    editingAlarm = null
                }
            )
        }

        if (showTaskDialog) {
            TaskFormDialog(
                initial = editingTask,
                onSave = { task ->
                    viewModel.saveTask(task)
                    showTaskDialog = false
                    editingTask = null
                },
                onDismiss = {
                    showTaskDialog = false
                    editingTask = null
                }
            )
        }
        if (showClearChatDialog) {
            AlertDialog(
                onDismissRequest = { showClearChatDialog = false },
                title = { Text("Hapus riwayat chat?") },
                text = { Text("Semua percakapan di tab Asisten akan dihapus dari perangkat ini. Data transaksi, jadwal, dan tugas Anda tetap aman.") },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.clearChatHistory()
                            showClearChatDialog = false
                        },
                        modifier = Modifier.testTag("confirm_clear_chat_button")
                    ) {
                        Text("Hapus")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showClearChatDialog = false }) {
                        Text("Batal")
                    }
                }
            )
        }
    }
}

private fun tabIcon(tab: MainTab, selected: Boolean): ImageVector {
    return when (tab) {
        MainTab.TODAY -> if (selected) Icons.Rounded.Today else Icons.Outlined.Today
        MainTab.MONEY -> if (selected) Icons.Rounded.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet
        MainTab.SCHEDULE -> if (selected) Icons.Rounded.CalendarMonth else Icons.Outlined.CalendarMonth
        MainTab.TASK -> if (selected) Icons.Rounded.TaskAlt else Icons.Outlined.TaskAlt
        MainTab.ASSISTANT -> if (selected) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome
    }
}
