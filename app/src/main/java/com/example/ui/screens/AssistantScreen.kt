package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ai.ChatMessageUiModel
import com.example.data.ai.StoredAiAction
import com.example.data.model.RepeatMode
import com.example.data.model.TaskPriority
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.ui.state.MainUiState
import com.example.util.Formatters

private data class QuickPrompt(
    val label: String,
    val prompt: String,
    val icon: ImageVector,
    val testTag: String
)

private val QUICK_PROMPTS = listOf(
    QuickPrompt(
        label = "Susun jadwalku",
        prompt = "Susun jadwal hari ini yang realistis dari tugas dan jadwalku.",
        icon = Icons.Rounded.Schedule,
        testTag = "ai_quick_schedule"
    ),
    QuickPrompt(
        label = "Saran irit",
        prompt = "Beri saran keuangan praktis agar pengeluaran bulan ini tetap irit dan aman.",
        icon = Icons.Rounded.Savings,
        testTag = "ai_quick_save_money"
    ),
    QuickPrompt(
        label = "Ide makan sehat dan murah",
        prompt = "Beri ide makan harian Indonesia yang sehat, seimbang, dan murah.",
        icon = Icons.Rounded.Restaurant,
        testTag = "ai_quick_healthy_food"
    )
)

@Composable
fun AssistantScreen(
    uiState: MainUiState,
    onSendMessage: (String) -> Unit,
    onConfirmSaveAction: (Long, StoredAiAction) -> Unit,
    onToggleIncludeContext: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    val itemCount = uiState.chatMessages.size + if (uiState.isAiLoading) 1 else 0
    LaunchedEffect(itemCount) {
        if (itemCount > 0) {
            listState.animateScrollToItem(itemCount - 1)
        }
    }

    val sendCurrent: () -> Unit = {
        val text = inputText.trim()
        if (text.isNotEmpty() && !uiState.isAiLoading) {
            onSendMessage(text)
            inputText = ""
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .testTag("assistant_screen")
    ) {
        // Privacy context toggle strip
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Sertakan ringkasan data",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (uiState.prefs.aiIncludeContext) {
                            "Anggaran, jadwal, tugas & catatan hari ini dikirim saat chat"
                        } else {
                            "Mode privat: hanya pesan Anda yang dikirim"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = uiState.prefs.aiIncludeContext,
                    onCheckedChange = onToggleIncludeContext,
                    modifier = Modifier.testTag("ai_context_switch")
                )
            }
        }

        // Missing API key callout banner
        if (!uiState.prefs.hasGeminiApiKey) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "API key Gemini belum diisi",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "Tambahkan key pribadi Anda di Pengaturan agar bisa chat dengan Asisten.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("ai_banner_open_settings")
                    ) {
                        Text("Atur")
                    }
                }
            }
        }

        // Messages or empty state
        if (uiState.chatMessages.isEmpty() && !uiState.isAiLoading) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Text(
                        text = "Halo! Ada yang bisa dibantu?",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Coba ketik “makan siang 20 ribu”, minta disusunkan jadwal hari ini, atau pilih saran cepat di bawah. Semua usulan wajib Anda konfirmasi sebelum disimpan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        QUICK_PROMPTS.forEach { quick ->
                            OutlinedButton(
                                onClick = { onSendMessage(quick.prompt) },
                                enabled = !uiState.isAiLoading,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("${quick.testTag}_empty")
                            ) {
                                Icon(
                                    imageVector = quick.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(quick.label)
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("ai_chat_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = uiState.chatMessages,
                    key = { it.id }
                ) { message ->
                    ChatMessageItem(
                        message = message,
                        onConfirmSaveAction = { action ->
                            onConfirmSaveAction(message.id, action)
                        },
                        onOpenSettings = onOpenSettings
                    )
                }

                if (uiState.isAiLoading) {
                    item(key = "loading_indicator") {
                        AiLoadingBubble()
                    }
                }
            }
        }

        // Bottom composer area with quick chips
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                if (uiState.chatMessages.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QUICK_PROMPTS.forEach { quick ->
                            AssistChip(
                                onClick = { onSendMessage(quick.prompt) },
                                enabled = !uiState.isAiLoading,
                                leadingIcon = {
                                    Icon(
                                        imageVector = quick.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                label = { Text(quick.label) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag(quick.testTag)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("Tulis pesan, misal: makan siang 20 ribu") },
                        maxLines = 4,
                        shape = RoundedCornerShape(24.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { sendCurrent() }),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_message_input")
                    )
                    FilledIconButton(
                        onClick = sendCurrent,
                        enabled = inputText.isNotBlank() && !uiState.isAiLoading,
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("ai_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Kirim pesan"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatMessageItem(
    message: ChatMessageUiModel,
    onConfirmSaveAction: (StoredAiAction) -> Unit,
    onOpenSettings: () -> Unit
) {
    when (message.role) {
        "USER" -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp),
                    modifier = Modifier.widthIn(max = 310.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = Formatters.formatTimestamp(message.createdAtMillis),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f),
                            modifier = Modifier.align(Alignment.End)
                        )
                    }
                }
            }
        }

        "ERROR" -> {
            val suggestSettings = message.text.contains("Pengaturan", ignoreCase = true) ||
                message.text.contains("API key", ignoreCase = true) ||
                message.text.contains("Model", ignoreCase = true)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    shape = RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
                    modifier = Modifier.widthIn(max = 320.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = message.text,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        if (suggestSettings) {
                            OutlinedButton(
                                onClick = onOpenSettings,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .heightIn(min = 48.dp)
                                    .testTag("ai_error_open_settings")
                            ) {
                                Text(
                                    text = "Buka Pengaturan",
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        else -> {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.widthIn(max = 320.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(bottom = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Asisten Dika",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = Formatters.formatTimestamp(message.createdAtMillis),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                message.actions.forEach { action ->
                    AiActionSuggestionCard(
                        action = action,
                        onSave = { onConfirmSaveAction(action) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AiActionSuggestionCard(
    action: StoredAiAction,
    onSave: () -> Unit
) {
    val (typeLabel, icon) = when (action.actionType) {
        "TRANSACTION" -> "Usulan Transaksi" to Icons.Rounded.AccountBalanceWallet
        "SCHEDULE" -> "Usulan Jadwal" to Icons.Rounded.CalendarMonth
        "TASK" -> "Usulan Tugas" to Icons.Rounded.TaskAlt
        else -> "Usulan Catatan" to Icons.Rounded.AutoAwesome
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        border = BorderStroke(
            1.dp,
            if (action.saved) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        ),
        modifier = Modifier
            .widthIn(max = 320.dp)
            .fillMaxWidth()
            .testTag("ai_action_card_${action.actionType.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = typeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = action.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )

            val detailLine = when (action.actionType) {
                "TRANSACTION" -> {
                    val txType = if (action.transactionType == TransactionType.INCOME.name) {
                        TransactionType.INCOME.label
                    } else {
                        TransactionType.EXPENSE.label
                    }
                    val catLabel = TransactionCategory.fromStored(action.category).label
                    val dateLabel = action.dateEpochDay?.let { Formatters.formatDateShort(it) } ?: "Hari ini"
                    "$txType • ${Formatters.formatRupiah(action.amountRupiah)} • $catLabel • $dateLabel"
                }
                "SCHEDULE" -> {
                    val timeLabel = action.timeMinutes?.let { Formatters.formatTime(it) } ?: "08:00"
                    val dateLabel = action.dateEpochDay?.let { Formatters.formatDateShort(it) } ?: "Hari ini"
                    val repeatLabel = if (action.repeatMode == RepeatMode.DAILY.name) {
                        RepeatMode.DAILY.label
                    } else {
                        RepeatMode.ONCE.label
                    }
                    "$dateLabel • $timeLabel • $repeatLabel"
                }
                "TASK" -> {
                    val prioLabel = TaskPriority.entries.firstOrNull { it.name == action.priority }?.label ?: "Sedang"
                    val dueLabel = action.dateEpochDay?.let { "Tenggat ${Formatters.formatDateShort(it)}" } ?: "Tanpa tenggat"
                    "Prioritas $prioLabel • $dueLabel"
                }
                else -> ""
            }
            if (detailLine.isNotEmpty()) {
                Text(
                    text = detailLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (action.saved) {
                FilledTonalButton(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier
                        .align(Alignment.End)
                        .heightIn(min = 48.dp)
                        .testTag("ai_action_saved_${action.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tersimpan")
                }
            } else {
                Button(
                    onClick = onSave,
                    modifier = Modifier
                        .align(Alignment.End)
                        .heightIn(min = 48.dp)
                        .testTag("ai_action_save_${action.id}")
                ) {
                    Text("Simpan")
                }
            }
        }
    }
}

@Composable
private fun AiLoadingBubble() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Menyiapkan jawaban...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
