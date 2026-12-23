package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.RecurringBillEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.MoneySection
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.state.MainUiState
import com.example.ui.state.SavingsGoalUiModel
import com.example.ui.theme.IncomeGreen
import com.example.util.Formatters

@Composable
fun MoneyScreen(
    uiState: MainUiState,
    selectedSection: MoneySection,
    onSelectSection: (MoneySection) -> Unit,
    onAddTransactionClick: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onOpenBudgetDialog: () -> Unit,
    onAddBillClick: () -> Unit,
    onEditBill: (RecurringBillEntity) -> Unit,
    onDeleteBill: (RecurringBillEntity) -> Unit,
    onMarkBillPaid: (RecurringBillEntity) -> Unit,
    onAddSavingsGoalClick: () -> Unit,
    onEditSavingsGoal: (SavingsGoalEntity) -> Unit,
    onDeleteSavingsGoal: (SavingsGoalEntity) -> Unit,
    onAddDepositClick: (SavingsGoalEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var txFilterType by remember { mutableStateOf<TransactionType?>(null) }
    var deleteTxTarget by remember { mutableStateOf<TransactionEntity?>(null) }
    var deleteBillTarget by remember { mutableStateOf<RecurringBillEntity?>(null) }
    var deleteGoalTarget by remember { mutableStateOf<SavingsGoalEntity?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("money_screen")
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            MoneySection.entries.forEachIndexed { index, section ->
                SegmentedButton(
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = MoneySection.entries.size
                    ),
                    selected = selectedSection == section,
                    onClick = { onSelectSection(section) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("money_segment_${section.name.lowercase()}")
                ) {
                    Text(section.label, maxLines = 1)
                }
            }
        }

        when (selectedSection) {
            MoneySection.SUMMARY -> MoneySummaryList(
                uiState = uiState,
                filterType = txFilterType,
                onFilterTypeChange = { txFilterType = it },
                onOpenBudgetDialog = onOpenBudgetDialog,
                onAddTransactionClick = onAddTransactionClick,
                onEditTransaction = onEditTransaction,
                onDeleteTransaction = { deleteTxTarget = it }
            )
            MoneySection.BILLS -> RecurringBillsList(
                uiState = uiState,
                onAddBillClick = onAddBillClick,
                onEditBill = onEditBill,
                onDeleteBill = { deleteBillTarget = it },
                onMarkBillPaid = onMarkBillPaid
            )
            MoneySection.SAVINGS -> SavingsGoalsList(
                goals = uiState.savingsGoals,
                onAddGoalClick = onAddSavingsGoalClick,
                onEditGoal = onEditSavingsGoal,
                onDeleteGoal = { deleteGoalTarget = it },
                onAddDepositClick = onAddDepositClick
            )
        }
    }

    deleteTxTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus Transaksi?",
            message = "Transaksi ${Formatters.formatRupiah(target.amountRupiah)} akan dihapus permanen.",
            onConfirm = {
                onDeleteTransaction(target)
                deleteTxTarget = null
            },
            onDismiss = { deleteTxTarget = null }
        )
    }

    deleteBillTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus Tagihan Rutin?",
            message = "Tagihan ${target.name} dan pengingatnya akan dihapus.",
            onConfirm = {
                onDeleteBill(target)
                deleteBillTarget = null
            },
            onDismiss = { deleteBillTarget = null }
        )
    }

    deleteGoalTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus Target Tabungan?",
            message = "Target ${target.name} beserta riwayat setorannya akan dihapus.",
            onConfirm = {
                onDeleteSavingsGoal(target)
                deleteGoalTarget = null
            },
            onDismiss = { deleteGoalTarget = null }
        )
    }
}

@Composable
private fun MoneySummaryList(
    uiState: MainUiState,
    filterType: TransactionType?,
    onFilterTypeChange: (TransactionType?) -> Unit,
    onOpenBudgetDialog: () -> Unit,
    onAddTransactionClick: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit
) {
    val filteredTx = remember(uiState.transactions, filterType) {
        if (filterType == null) uiState.transactions
        else uiState.transactions.filter { it.type == filterType.name }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Balance & Monthly totals card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Saldo Saat Ini",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatRupiah(uiState.totalBalanceRupiah),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MonthlyTotalPill(
                            label = "Masuk bulan ini",
                            amount = uiState.monthlyIncomeRupiah,
                            isIncome = true,
                            modifier = Modifier.weight(1f)
                        )
                        MonthlyTotalPill(
                            label = "Keluar bulan ini",
                            amount = uiState.monthlyExpenseRupiah,
                            isIncome = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Anggaran ${Formatters.formatMonthLabel(uiState.currentYearMonth)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (uiState.prefs.monthlyBudgetRupiah > 0L) {
                                    Formatters.formatRupiah(uiState.prefs.monthlyBudgetRupiah)
                                } else {
                                    "Belum diatur"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        TextButton(
                            onClick = onOpenBudgetDialog,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(if (uiState.prefs.monthlyBudgetRupiah > 0L) "Ubah" else "Atur")
                        }
                    }
                }
            }
        }

        // Category Recap
        if (uiState.categoryRecaps.isNotEmpty()) {
            item {
                SectionHeader(title = "Rekap Pengeluaran per Kategori")
                Spacer(modifier = Modifier.height(6.dp))
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        uiState.categoryRecaps.forEach { recap ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = recap.category.label,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = "${Formatters.formatRupiah(recap.amount)} (${(recap.share * 100).toInt()}%)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { recap.share },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                            }
                        }
                    }
                }
            }
        }

        // History Header + Filter Chips
        item {
            SectionHeader(title = "Riwayat Transaksi")
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                FilterChip(
                    selected = filterType == null,
                    onClick = { onFilterTypeChange(null) },
                    label = { Text("Semua") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = filterType == TransactionType.EXPENSE,
                    onClick = { onFilterTypeChange(TransactionType.EXPENSE) },
                    label = { Text("Keluar") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = filterType == TransactionType.INCOME,
                    onClick = { onFilterTypeChange(TransactionType.INCOME) },
                    label = { Text("Masuk") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        if (filteredTx.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = "Belum ada transaksi",
                    description = "Catat pemasukan atau pengeluaran pertama Anda dalam Rupiah.",
                    actionLabel = "Catat transaksi",
                    onActionClick = onAddTransactionClick
                )
            }
        } else {
            items(filteredTx, key = { "tx_${it.id}" }) { tx ->
                TransactionRowCard(
                    tx = tx,
                    onEdit = { onEditTransaction(tx) },
                    onDelete = { onDeleteTransaction(tx) }
                )
            }
        }
    }
}

@Composable
private fun MonthlyTotalPill(
    label: String,
    amount: Long,
    isIncome: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = if (isIncome) IncomeGreen else MaterialTheme.colorScheme.error
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.09f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isIncome) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = Formatters.formatRupiah(amount),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TransactionRowCard(
    tx: TransactionEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isIncome = tx.type == TransactionType.INCOME.name
    val category = TransactionCategory.fromStored(tx.category)
    val accent = if (isIncome) IncomeGreen else MaterialTheme.colorScheme.error

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isIncome) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.note.ifBlank { category.label },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${category.label} • ${Formatters.formatDateShort(tx.dateEpochDay)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = Formatters.formatRupiah(if (isIncome) tx.amountRupiah else -tx.amountRupiah, showPlus = isIncome),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Ubah transaksi",
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Hapus transaksi",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun RecurringBillsList(
    uiState: MainUiState,
    onAddBillClick: () -> Unit,
    onEditBill: (RecurringBillEntity) -> Unit,
    onDeleteBill: (RecurringBillEntity) -> Unit,
    onMarkBillPaid: (RecurringBillEntity) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (uiState.recurringBills.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "Belum ada tagihan rutin",
                    description = "Catat listrik, internet, atau cicilan bulanan agar pengingat H-3 dan hari H aktif.",
                    actionLabel = "Tambah tagihan",
                    onActionClick = onAddBillClick
                )
            }
        } else {
            items(uiState.recurringBills, key = { "bill_${it.id}" }) { bill ->
                val isPaid = bill.lastPaidYearMonth == uiState.currentYearMonth
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bill.name,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Jatuh tempo setiap tanggal ${bill.dueDayOfMonth}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = Formatters.formatRupiah(bill.amountRupiah),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (bill.reminderEnabled) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Pengingat H-3 & Hari H",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                Text(
                                    text = "Pengingat nonaktif",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(onClick = { onEditBill(bill) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Ubah tagihan",
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(onClick = { onDeleteBill(bill) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Hapus tagihan",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }

                        if (isPaid) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Sudah dibayar bulan ini",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        } else {
                            Button(
                                onClick = { onMarkBillPaid(bill) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("bill_paid_${bill.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Sudah dibayar")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavingsGoalsList(
    goals: List<SavingsGoalUiModel>,
    onAddGoalClick: () -> Unit,
    onEditGoal: (SavingsGoalEntity) -> Unit,
    onDeleteGoal: (SavingsGoalEntity) -> Unit,
    onAddDepositClick: (SavingsGoalEntity) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (goals.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Savings,
                    title = "Belum ada target tabungan",
                    description = "Buat target seperti dana darurat atau barang impian, lengkap dengan estimasi setoran bulanan.",
                    actionLabel = "Buat target",
                    onActionClick = onAddGoalClick
                )
            }
        } else {
            items(goals, key = { "goal_${it.goal.id}" }) { model ->
                val isCompleted = model.remainingAmount == 0L && model.goal.targetAmountRupiah > 0L
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = model.goal.name,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = model.goal.deadlineEpochDay?.let {
                                        "Tenggat: ${Formatters.formatDateShort(it)}"
                                    } ?: "Tanpa tenggat",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(onClick = { onEditGoal(model.goal) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Ubah target",
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(onClick = { onDeleteGoal(model.goal) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Hapus target",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = Formatters.formatRupiah(model.savedAmount),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "dari ${Formatters.formatRupiah(model.goal.targetAmountRupiah)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        LinearProgressIndicator(
                            progress = { model.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when {
                                    isCompleted -> "Target tercapai!"
                                    model.estimatedMonthlyDeposit != null ->
                                        "Perkiraan: ${Formatters.formatRupiah(model.estimatedMonthlyDeposit)}/bln"
                                    else -> "Kurang ${Formatters.formatRupiah(model.remainingAmount)}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isCompleted) IncomeGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (isCompleted) FontWeight.SemiBold else FontWeight.Normal
                            )
                            Text(
                                text = "${(model.progressFraction * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        FilledTonalButton(
                            onClick = { onAddDepositClick(model.goal) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("goal_deposit_${model.goal.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tambah Setoran")
                        }
                    }
                }
            }
        }
    }
}
