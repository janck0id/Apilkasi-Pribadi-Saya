package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.alarm.AlarmAndPrayerScheduler
import com.example.data.alarm.AlarmPlaybackService
import com.example.data.local.AlarmEntity
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PickerChipButton
import com.example.ui.components.rememberTimePickerLauncher
import java.util.Locale

@Composable
fun AlarmListSection(
    alarms: List<AlarmEntity>,
    onAddAlarmClick: () -> Unit,
    onEditAlarm: (AlarmEntity) -> Unit,
    onToggleAlarm: (AlarmEntity, Boolean) -> Unit,
    onDeleteAlarm: (AlarmEntity) -> Unit
) {
    var deleteTarget by remember { mutableStateOf<AlarmEntity?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("alarm_section"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (alarms.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Alarm,
                    title = "Belum ada alarm",
                    description = "Atur alarm dengan pilihan hari pengulangan, nada dari HP, tombol tunda, dan tetap berbunyi walau layar terkunci.",
                    actionLabel = "Buat alarm",
                    onActionClick = onAddAlarmClick
                )
            }
        } else {
            items(alarms, key = { "alarm_${it.id}" }) { alarm ->
                AlarmCard(
                    alarm = alarm,
                    onToggle = { enabled -> onToggleAlarm(alarm, enabled) },
                    onEdit = { onEditAlarm(alarm) },
                    onDelete = { deleteTarget = alarm }
                )
            }
        }
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus Alarm?",
            message = "Alarm ${formatHourMinute(target.hour, target.minute)} (${target.label.ifBlank { "Alarm" }}) akan dihapus.",
            onConfirm = {
                onDeleteAlarm(target)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun AlarmCard(
    alarm: AlarmEntity,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (alarm.enabled) MaterialTheme.colorScheme.surface
            else MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formatHourMinute(alarm.hour, alarm.minute),
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = if (alarm.enabled) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = alarm.label.ifBlank { "Alarm" },
                        style = MaterialTheme.typography.titleSmall,
                        color = if (alarm.enabled) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = alarm.enabled,
                    onCheckedChange = onToggle,
                    modifier = Modifier.testTag("alarm_toggle_${alarm.id}")
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AlarmAndPrayerScheduler.formatRepeatMask(alarm.repeatDaysMask),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = alarm.soundTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• Tunda ${alarm.snoozeMinutes} mnt",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Ubah alarm",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Hapus alarm",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AlarmFormDialog(
    initial: AlarmEntity?,
    onSave: (AlarmEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var label by remember { mutableStateOf(initial?.label ?: "") }
    var timeMinutes by remember { mutableIntStateOf(initial?.let { it.hour * 60 + it.minute } ?: (5 * 60)) }
    var repeatMask by remember { mutableIntStateOf(initial?.repeatDaysMask ?: 0) }
    var soundUri by remember { mutableStateOf(initial?.soundUri) }
    var soundTitle by remember { mutableStateOf(initial?.soundTitle ?: "Nada alarm bawaan") }
    var snoozeMinutes by remember { mutableIntStateOf(initial?.snoozeMinutes ?: 10) }

    val openTimePicker = rememberTimePickerLauncher { timeMinutes = it }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            soundUri = uri.toString()
            soundTitle = queryDisplayName(context, uri) ?: "Audio pilihan"
        }
    }

    AlertDialog(
        onDismissRequest = {
            AlarmPlaybackService.stop(context)
            onDismiss()
        },
        title = { Text(if (initial == null) "Alarm Baru" else "Ubah Alarm") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PickerChipButton(
                    label = "Jam alarm",
                    value = formatHourMinute(timeMinutes / 60, timeMinutes % 60),
                    icon = Icons.Rounded.Schedule,
                    onClick = { openTimePicker(timeMinutes) },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Label alarm") },
                    placeholder = { Text("Contoh: Bangun pagi, Minum obat") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("alarm_label_input")
                )

                Text("Hari pengulangan", style = MaterialTheme.typography.labelLarge)
                val dayLabels = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    dayLabels.forEachIndexed { index, dayLabel ->
                        val isSelected = (repeatMask and (1 shl index)) != 0
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                repeatMask = if (isSelected) repeatMask and (1 shl index).inv()
                                else repeatMask or (1 shl index)
                            },
                            label = { Text(dayLabel.take(2), maxLines = 1) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        )
                    }
                }
                Text(
                    text = AlarmAndPrayerScheduler.formatRepeatMask(repeatMask),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text("Durasi tunda (Snooze)", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15).forEach { mins ->
                        FilterChip(
                            selected = snoozeMinutes == mins,
                            onClick = { snoozeMinutes = mins },
                            label = { Text("$mins mnt") },
                            leadingIcon = if (snoozeMinutes == mins) {
                                { Icon(Icons.Rounded.Snooze, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Text("Nada alarm", style = MaterialTheme.typography.labelLarge)
                Text(
                    text = soundTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { audioPicker.launch(arrayOf("audio/*")) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pilih audio", maxLines = 1)
                    }
                    if (soundUri != null) {
                        TextButton(
                            onClick = {
                                soundUri = null
                                soundTitle = "Nada alarm bawaan"
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Bawaan")
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            AlarmPlaybackService.previewAudio(context, soundUri, label.ifBlank { "Uji nada alarm" })
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Uji nada")
                    }
                    TextButton(
                        onClick = { AlarmPlaybackService.stop(context) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Stop")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    AlarmPlaybackService.stop(context)
                    onSave(
                        AlarmEntity(
                            id = initial?.id ?: 0L,
                            label = label.trim(),
                            hour = (timeMinutes / 60).coerceIn(0, 23),
                            minute = (timeMinutes % 60).coerceIn(0, 59),
                            repeatDaysMask = repeatMask,
                            enabled = initial?.enabled ?: true,
                            soundUri = soundUri,
                            soundTitle = soundTitle,
                            snoozeMinutes = snoozeMinutes,
                            createdAtMillis = initial?.createdAtMillis ?: System.currentTimeMillis()
                        )
                    )
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("alarm_save_button")
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    AlarmPlaybackService.stop(context)
                    onDismiss()
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Batal")
            }
        }
    )
}

internal fun formatHourMinute(hour: Int, minute: Int): String {
    return String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
}

internal fun queryDisplayName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else null
        }
    }.getOrNull()
}
