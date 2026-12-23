package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ScheduleEventEntity
import com.example.data.local.TaskEntity
import com.example.data.model.RepeatMode
import com.example.data.model.TaskPriority
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.state.MainUiState
import com.example.ui.theme.PriorityHighColor
import com.example.ui.theme.PriorityLowColor
import com.example.ui.theme.PriorityMediumColor
import com.example.util.Formatters

@Composable
fun DashboardScreen(
    uiState: MainUiState,
    onQuickAddExpense: () -> Unit,
    onOpenBudgetDialog: () -> Unit,
    onOpenScheduleTab: () -> Unit,
    onOpenTaskTab: () -> Unit,
    onOpenBillsSection: () -> Unit,
    onOpenSavingsSection: () -> Unit,
    onOpenAdzanSection: () -> Unit,
    onToggleTaskDone: (TaskEntity) -> Unit,
    onAdjustWater: (Int) -> Unit,
    onAdjustSleep: (Float) -> Unit,
    onAdjustExercise: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = Formatters.formatDateHeader(uiState.todayEpochDay),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Hero Safe Daily Allowance Card
        item {
            SafeAllowanceHeroCard(
                uiState = uiState,
                onQuickAddExpense = onQuickAddExpense,
                onOpenBudgetDialog = onOpenBudgetDialog
            )
        }

        // Quick Financial Shortcuts (Bills & Savings)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickSummaryTile(
                    icon = Icons.Rounded.ReceiptLong,
                    label = "Tagihan Rutin",
                    value = if (uiState.recurringBills.isEmpty()) {
                        "Belum ada"
                    } else if (uiState.unpaidBillsCount > 0) {
                        "${uiState.unpaidBillsCount} belum dibayar"
                    } else {
                        "Lunas semua"
                    },
                    onClick = onOpenBillsSection,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_bills_shortcut")
                )
                QuickSummaryTile(
                    icon = Icons.Rounded.Savings,
                    label = "Target Tabungan",
                    value = if (uiState.savingsGoals.isEmpty()) {
                        "Buat target"
                    } else {
                        "${uiState.savingsGoals.size} target aktif"
                    },
                    onClick = onOpenSavingsSection,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_savings_shortcut")
                )
            }
        }

        // Next Prayer Shortcut Card
        uiState.nextPrayer?.let { next ->
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenAdzanSection)
                        .testTag("dashboard_next_prayer_card"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Mosque,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Shalat berikutnya • ${uiState.prefs.prayerPrefs.locationName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${next.prayer.label} pukul ${next.formattedTime}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Buka jadwal adzan",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Daily Logs (Air, Tidur, Olahraga)
        item {
            SectionHeader(title = "Catatan Harian")
            Spacer(modifier = Modifier.height(8.dp))
            DailyLogCard(
                waterGlasses = uiState.todayLog.waterGlasses,
                sleepHours = uiState.todayLog.sleepHours,
                exerciseMinutes = uiState.todayLog.exerciseMinutes,
                onAdjustWater = onAdjustWater,
                onAdjustSleep = onAdjustSleep,
                onAdjustExercise = onAdjustExercise
            )
        }

        // Today's Schedule
        item {
            SectionHeader(
                title = "Jadwal Hari Ini",
                actionLabel = "Lihat semua",
                onActionClick = onOpenScheduleTab
            )
        }
        if (uiState.todayEvents.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "Belum ada kegiatan hari ini",
                    description = "Tambahkan kegiatan sekali atau rutin setiap hari agar tidak terlewat.",
                    actionLabel = "Atur jadwal",
                    onActionClick = onOpenScheduleTab
                )
            }
        } else {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        uiState.todayEvents.forEachIndexed { index, event ->
                            DashboardEventRow(event = event)
                            if (index < uiState.todayEvents.lastIndex) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5 Nearest Unfinished Tasks
        item {
            SectionHeader(
                title = "5 Tugas Terdekat",
                actionLabel = "Kelola tugas",
                onActionClick = onOpenTaskTab
            )
        }
        if (uiState.upcomingTasks.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.TaskAlt,
                    title = "Semua beres atau belum ada tugas",
                    description = "Catat tugas dengan tenggat opsional agar pengingat pukul 08.00 aktif.",
                    actionLabel = "Tambah tugas",
                    onActionClick = onOpenTaskTab
                )
            }
        } else {
            items(uiState.upcomingTasks, key = { "dash_task_${it.id}" }) { task ->
                DashboardTaskRow(
                    task = task,
                    onToggleDone = { onToggleTaskDone(task) }
                )
            }
        }
    }
}

@Composable
private fun SafeAllowanceHeroCard(
    uiState: MainUiState,
    onQuickAddExpense: () -> Unit,
    onOpenBudgetDialog: () -> Unit
) {
    val gradientColors = if (uiState.isOverBudget) {
        listOf(Color(0xFF9E2A2B), Color(0xFF6B1D1E))
    } else {
        listOf(Color(0xFF157A4B), Color(0xFF0D5534))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(gradientColors))
            .padding(20.dp)
            .animateContentSize()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = if (uiState.isOverBudget) "Melewati Anggaran" else "Jatah Aman Hari Ini",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Text(
                    text = "${uiState.remainingDaysInMonth} hari tersisa",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (uiState.prefs.monthlyBudgetRupiah <= 0L) {
                Text(
                    text = "Atur anggaran bulanan",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Masukkan target anggaran bulan ini agar jatah aman harian terhitung otomatis.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
            } else {
                Text(
                    text = if (uiState.isOverBudget) {
                        Formatters.formatRupiah(uiState.remainingBudgetRupiah)
                    } else {
                        Formatters.formatRupiah(uiState.safeDailyAllowanceRupiah)
                    },
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (uiState.isOverBudget) {
                        "Pengeluaran bulan ini melampaui anggaran."
                    } else {
                        "Sisa anggaran bulan ini: ${Formatters.formatRupiah(uiState.remainingBudgetRupiah)}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.88f)
                )
                Spacer(modifier = Modifier.height(12.dp))
                val progress = if (uiState.prefs.monthlyBudgetRupiah > 0L) {
                    (uiState.monthlyExpenseRupiah.toFloat() / uiState.prefs.monthlyBudgetRupiah.toFloat())
                        .coerceIn(0f, 1f)
                } else 0f
                LinearProgressIndicator(
                    progress = { progress },
                    color = Color(0xFFA0F4C4),
                    trackColor = Color.White.copy(alpha = 0.22f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Keluar hari ini",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    Text(
                        text = Formatters.formatRupiah(uiState.todayExpenseRupiah),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (uiState.prefs.monthlyBudgetRupiah <= 0L) {
                        Button(
                            onClick = onOpenBudgetDialog,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF0D5534)
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("set_budget_cta")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Anggaran")
                        }
                    } else {
                        Button(
                            onClick = onQuickAddExpense,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF0D5534)
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("quick_add_expense_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Catat")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickSummaryTile(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun DailyLogCard(
    waterGlasses: Int,
    sleepHours: Float,
    exerciseMinutes: Int,
    onAdjustWater: (Int) -> Unit,
    onAdjustSleep: (Float) -> Unit,
    onAdjustExercise: (Int) -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            DailyLogStepperRow(
                icon = Icons.Rounded.WaterDrop,
                iconTint = Color(0xFF0288D1),
                label = "Air minum",
                valueText = "$waterGlasses gelas",
                decreaseDesc = "Kurangi air minum",
                increaseDesc = "Tambah air minum",
                onDecrease = { onAdjustWater(-1) },
                onIncrease = { onAdjustWater(1) },
                decreaseEnabled = waterGlasses > 0,
                testTagPrefix = "log_water"
            )
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            DailyLogStepperRow(
                icon = Icons.Rounded.Bedtime,
                iconTint = Color(0xFF5E35B1),
                label = "Tidur",
                valueText = Formatters.formatHours(sleepHours),
                decreaseDesc = "Kurangi jam tidur",
                increaseDesc = "Tambah jam tidur",
                onDecrease = { onAdjustSleep(-0.5f) },
                onIncrease = { onAdjustSleep(0.5f) },
                decreaseEnabled = sleepHours > 0f,
                testTagPrefix = "log_sleep"
            )
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            DailyLogStepperRow(
                icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                iconTint = MaterialTheme.colorScheme.primary,
                label = "Olahraga",
                valueText = "$exerciseMinutes menit",
                decreaseDesc = "Kurangi menit olahraga",
                increaseDesc = "Tambah menit olahraga",
                onDecrease = { onAdjustExercise(-5) },
                onIncrease = { onAdjustExercise(5) },
                decreaseEnabled = exerciseMinutes > 0,
                testTagPrefix = "log_exercise"
            )
        }
    }
}

@Composable
private fun DailyLogStepperRow(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    valueText: String,
    decreaseDesc: String,
    increaseDesc: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    decreaseEnabled: Boolean,
    testTagPrefix: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = iconTint.copy(alpha = 0.14f),
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        FilledTonalIconButton(
            onClick = onDecrease,
            enabled = decreaseEnabled,
            modifier = Modifier.testTag("${testTagPrefix}_minus"),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        ) {
            Icon(
                imageVector = Icons.Rounded.Remove,
                contentDescription = decreaseDesc,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        FilledTonalIconButton(
            onClick = onIncrease,
            modifier = Modifier.testTag("${testTagPrefix}_plus"),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = increaseDesc,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun DashboardEventRow(event: ScheduleEventEntity) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer
        ) {
            Text(
                text = Formatters.formatTime(event.timeMinutes),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = event.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (event.repeatMode == RepeatMode.DAILY.name) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Repeat,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Setiap hari",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardTaskRow(
    task: TaskEntity,
    onToggleDone: () -> Unit
) {
    val priority = TaskPriority.entries.firstOrNull { it.name == task.priority } ?: TaskPriority.MEDIUM
    val priorityColor = when (priority) {
        TaskPriority.HIGH -> PriorityHighColor
        TaskPriority.MEDIUM -> PriorityMediumColor
        TaskPriority.LOW -> PriorityLowColor
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggleDone,
                modifier = Modifier.testTag("dash_task_toggle_${task.id}")
            ) {
                Icon(
                    imageVector = if (task.isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (task.isDone) "Tandai belum selesai" else "Tandai selesai",
                    tint = if (task.isDone) MaterialTheme.colorScheme.primary else priorityColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = priority.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = priorityColor,
                        fontWeight = FontWeight.SemiBold
                    )
                    task.deadlineEpochDay?.let { due ->
                        Text(
                            text = "• ${Formatters.formatDateShort(due)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
