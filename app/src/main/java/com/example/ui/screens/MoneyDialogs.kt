package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.RecurringBillEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.ui.components.PickerChipButton
import com.example.ui.components.RupiahTextField
import com.example.ui.components.rememberDatePickerLauncher
import com.example.util.Formatters

@Composable
fun TransactionFormDialog(
    initial: TransactionEntity?,
    defaultType: TransactionType = TransactionType.EXPENSE,
    onSave: (TransactionEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedType by remember {
        mutableStateOf(
            initial?.let {
                TransactionType.entries.firstOrNull { t -> t.name == it.type }
            } ?: defaultType
        )
    }
    var amountText by remember {
        mutableStateOf(initial?.let { Formatters.formatRupiahInput(it.amountRupiah.toString()) } ?: "")
    }
    var selectedCategory by remember {
        mutableStateOf(
            initial?.let { TransactionCategory.fromStored(it.category) } ?: TransactionCategory.MAKAN
        )
    }
    var noteText by remember { mutableStateOf(initial?.note ?: "") }
    var dateEpochDay by remember { mutableLongStateOf(initial?.dateEpochDay ?: Formatters.todayEpochDay()) }
    var amountError by remember { mutableStateOf<String?>(null) }

    val openDatePicker = rememberDatePickerLauncher { dateEpochDay = it }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "Catat Transaksi" else "Ubah Transaksi",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TransactionType.entries.forEachIndexed { index, type ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = TransactionType.entries.size
                            ),
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(type.label)
                        }
                    }
                }

                RupiahTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        amountError = null
                    },
                    label = "Nominal",
                    isError = amountError != null,
                    supportingText = amountError,
                    modifier = Modifier.testTag("tx_amount_input")
                )

                Text("Kategori", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TransactionCategory.entries.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Keterangan (opsional)") },
                    placeholder = { Text("Contoh: Makan siang warteg") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_note_input")
                )

                PickerChipButton(
                    label = "Tanggal",
                    value = Formatters.formatDateShort(dateEpochDay),
                    icon = Icons.Rounded.CalendarToday,
                    onClick = { openDatePicker(dateEpochDay) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = Formatters.parseRupiahDigits(amountText)
                    if (amount == null || amount <= 0L) {
                        amountError = "Masukkan nominal lebih dari Rp0"
                        return@Button
                    }
                    onSave(
                        TransactionEntity(
                            id = initial?.id ?: 0L,
                            type = selectedType.name,
                            amountRupiah = amount,
                            category = selectedCategory.name,
                            note = noteText.trim(),
                            dateEpochDay = dateEpochDay,
                            createdAtMillis = initial?.createdAtMillis ?: System.currentTimeMillis()
                        )
                    )
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("tx_save_button")
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Batal")
            }
        }
    )
}

@Composable
fun MonthlyBudgetDialog(
    currentBudget: Long,
    onSave: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var budgetText by remember {
        mutableStateOf(if (currentBudget > 0L) Formatters.formatRupiahInput(currentBudget.toString()) else "")
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Anggaran Bulanan", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Digunakan untuk menghitung jatah aman pengeluaran per hari di tab Hari ini.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                RupiahTextField(
                    value = budgetText,
                    onValueChange = { budgetText = it },
                    label = "Target anggaran / bulan",
                    modifier = Modifier.testTag("budget_amount_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = Formatters.parseRupiahDigits(budgetText) ?: 0L
                    onSave(value)
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("budget_save_button")
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Batal")
            }
        }
    )
}

@Composable
fun BillFormDialog(
    initial: RecurringBillEntity?,
    onSave: (RecurringBillEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var amountText by remember {
        mutableStateOf(initial?.let { Formatters.formatRupiahInput(it.amountRupiah.toString()) } ?: "")
    }
    var dueDayText by remember { mutableStateOf(initial?.dueDayOfMonth?.toString() ?: "10") }
    var reminderEnabled by remember { mutableStateOf(initial?.reminderEnabled ?: true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Tagihan Rutin" else "Ubah Tagihan Rutin") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorText = null },
                    label = { Text("Nama tagihan") },
                    placeholder = { Text("Contoh: Listrik, Internet, Kos") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                RupiahTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorText = null },
                    label = "Nominal bulanan"
                )
                OutlinedTextField(
                    value = dueDayText,
                    onValueChange = { dueDayText = it.filter { c -> c.isDigit() }.take(2); errorText = null },
                    label = { Text("Tanggal jatuh tempo (1-31)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pengingat H-3 & Hari H", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Notifikasi pukul 08.00",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                }
                errorText?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = Formatters.parseRupiahDigits(amountText)
                    val dueDay = dueDayText.toIntOrNull()
                    when {
                        name.trim().isEmpty() -> errorText = "Nama tagihan wajib diisi."
                        amount == null || amount <= 0L -> errorText = "Nominal harus lebih dari Rp0."
                        dueDay == null || dueDay !in 1..31 -> errorText = "Tanggal jatuh tempo harus antara 1 sampai 31."
                        else -> onSave(
                            RecurringBillEntity(
                                id = initial?.id ?: 0L,
                                name = name.trim(),
                                amountRupiah = amount,
                                dueDayOfMonth = dueDay,
                                reminderEnabled = reminderEnabled,
                                lastPaidYearMonth = initial?.lastPaidYearMonth
                            )
                        )
                    }
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Batal")
            }
        }
    )
}

@Composable
fun SavingsGoalFormDialog(
    initial: SavingsGoalEntity?,
    onSave: (SavingsGoalEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var targetText by remember {
        mutableStateOf(initial?.let { Formatters.formatRupiahInput(it.targetAmountRupiah.toString()) } ?: "")
    }
    var deadlineEpochDay by remember { mutableStateOf<Long?>(initial?.deadlineEpochDay) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val openDatePicker = rememberDatePickerLauncher { deadlineEpochDay = it }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Target Tabungan Baru" else "Ubah Target Tabungan") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorText = null },
                    label = { Text("Nama target") },
                    placeholder = { Text("Contoh: Dana darurat, Laptop") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                RupiahTextField(
                    value = targetText,
                    onValueChange = { targetText = it; errorText = null },
                    label = "Nominal target"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PickerChipButton(
                        label = "Tenggat (opsional)",
                        value = deadlineEpochDay?.let { Formatters.formatDateShort(it) } ?: "Tanpa tenggat",
                        icon = Icons.Rounded.CalendarToday,
                        onClick = { openDatePicker(deadlineEpochDay ?: (Formatters.todayEpochDay() + 90)) },
                        modifier = Modifier.weight(1f)
                    )
                    if (deadlineEpochDay != null) {
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(onClick = { deadlineEpochDay = null }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Hapus tenggat")
                        }
                    }
                }
                errorText?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = Formatters.parseRupiahDigits(targetText)
                    when {
                        name.trim().isEmpty() -> errorText = "Nama target wajib diisi."
                        target == null || target <= 0L -> errorText = "Nominal target harus lebih dari Rp0."
                        else -> onSave(
                            SavingsGoalEntity(
                                id = initial?.id ?: 0L,
                                name = name.trim(),
                                targetAmountRupiah = target,
                                deadlineEpochDay = deadlineEpochDay,
                                createdAtMillis = initial?.createdAtMillis ?: System.currentTimeMillis()
                            )
                        )
                    }
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Batal")
            }
        }
    )
}

@Composable
fun DepositFormDialog(
    goalName: String,
    onSave: (Long, String) -> Unit,
    onDismiss: () -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Setor ke $goalName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                RupiahTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorText = null },
                    label = "Nominal setoran",
                    isError = errorText != null,
                    supportingText = errorText
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Catatan (opsional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(2.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = Formatters.parseRupiahDigits(amountText)
                    if (amount == null || amount <= 0L) {
                        errorText = "Masukkan nominal lebih dari Rp0"
                        return@Button
                    }
                    onSave(amount, note)
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Simpan Setoran")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Batal")
            }
        }
    )
}
