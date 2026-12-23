package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.alarm.IndonesianCity
import com.example.data.alarm.PrayerScheduleItem
import com.example.data.local.AlarmEntity
import com.example.data.local.ScheduleEventEntity
import com.example.data.model.PrayerAlertMode
import com.example.data.model.PrayerName
import com.example.data.model.RepeatMode
import com.example.data.model.ScheduleSection
import com.example.data.preferences.PrayerPrefs
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PickerChipButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.rememberDatePickerLauncher
import com.example.ui.components.rememberTimePickerLauncher
import com.example.util.Formatters

@Composable
fun ScheduleScreen(
    todayEpochDay: Long,
    selectedSection: ScheduleSection,
    onSelectSection: (ScheduleSection) -> Unit,
    events: List<ScheduleEventEntity>,
    alarms: List<AlarmEntity>,
    prayerPrefs: PrayerPrefs,
    prayerSchedules: List<PrayerScheduleItem>,
    nextPrayer: PrayerScheduleItem?,
    onAddEventClick: () -> Unit,
    onEditEvent: (ScheduleEventEntity) -> Unit,
    onDeleteEvent: (ScheduleEventEntity) -> Unit,
    onAddAlarmClick: () -> Unit,
    onEditAlarm: (AlarmEntity) -> Unit,
    onToggleAlarm: (AlarmEntity, Boolean) -> Unit,
    onDeleteAlarm: (AlarmEntity) -> Unit,
    onSelectCity: (IndonesianCity) -> Unit,
    onLocationFromGps: (String, Double, Double) -> Unit,
    onSetPrayerMode: (PrayerName, PrayerAlertMode) -> Unit,
    onAdjustPrayerMinutes: (PrayerName, Int) -> Unit,
    onSetPrayerAudio: (String, String) -> Unit,
    onClearPrayerAudio: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var deleteTarget by remember { mutableStateOf<ScheduleEventEntity?>(null) }

    val dailyEvents = remember(events) {
        events.filter { it.repeatMode == RepeatMode.DAILY.name }.sortedBy { it.timeMinutes }
    }
    val todayOnceEvents = remember(events, todayEpochDay) {
        events.filter { it.repeatMode == RepeatMode.ONCE.name && it.dateEpochDay == todayEpochDay }
            .sortedBy { it.timeMinutes }
    }
    val upcomingOnceEvents = remember(events, todayEpochDay) {
        events.filter { it.repeatMode == RepeatMode.ONCE.name && it.dateEpochDay > todayEpochDay }
            .sortedWith(compareBy({ it.dateEpochDay }, { it.timeMinutes }))
    }
    val pastOnceEvents = remember(events, todayEpochDay) {
        events.filter { it.repeatMode == RepeatMode.ONCE.name && it.dateEpochDay < todayEpochDay }
            .sortedWith(compareByDescending<ScheduleEventEntity> { it.dateEpochDay }.thenBy { it.timeMinutes })
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("schedule_screen")
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            ScheduleSection.entries.forEachIndexed { index, section ->
                SegmentedButton(
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = ScheduleSection.entries.size
                    ),
                    selected = selectedSection == section,
                    onClick = { onSelectSection(section) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("schedule_segment_${section.name.lowercase()}")
                ) {
                    Text(section.label, maxLines = 1)
                }
            }
        }

        when (selectedSection) {
            ScheduleSection.EVENTS -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (events.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.CalendarMonth,
                                title = "Belum ada jadwal kegiatan",
                                description = "Buat kegiatan sekali atau setiap hari. Notifikasi otomatis berbunyi saat kegiatan dimulai dan tetap aktif setelah HP dinyalakan ulang.",
                                actionLabel = "Tambah kegiatan",
                                onActionClick = onAddEventClick
                            )
                        }
                    } else {
                        if (dailyEvents.isNotEmpty()) {
                            item { SectionHeader(title = "Rutin Setiap Hari") }
                            items(dailyEvents, key = { "ev_daily_${it.id}" }) { event ->
                                EventCard(
                                    event = event,
                                    onEdit = { onEditEvent(event) },
                                    onDelete = { deleteTarget = event }
                                )
                            }
                        }
                        if (todayOnceEvents.isNotEmpty()) {
                            item { SectionHeader(title = "Hari Ini") }
                            items(todayOnceEvents, key = { "ev_today_${it.id}" }) { event ->
                                EventCard(
                                    event = event,
                                    onEdit = { onEditEvent(event) },
                                    onDelete = { deleteTarget = event }
                                )
                            }
                        }
                        if (upcomingOnceEvents.isNotEmpty()) {
                            item { SectionHeader(title = "Mendatang") }
                            items(upcomingOnceEvents, key = { "ev_up_${it.id}" }) { event ->
                                EventCard(
                                    event = event,
                                    onEdit = { onEditEvent(event) },
                                    onDelete = { deleteTarget = event }
                                )
                            }
                        }
                        if (pastOnceEvents.isNotEmpty()) {
                            item { SectionHeader(title = "Selesai / Lewat") }
                            items(pastOnceEvents, key = { "ev_past_${it.id}" }) { event ->
                                EventCard(
                                    event = event,
                                    onEdit = { onEditEvent(event) },
                                    onDelete = { deleteTarget = event }
                                )
                            }
                        }
                    }
                }
            }
            ScheduleSection.ALARMS -> {
                AlarmListSection(
                    alarms = alarms,
                    onAddAlarmClick = onAddAlarmClick,
                    onEditAlarm = onEditAlarm,
                    onToggleAlarm = onToggleAlarm,
                    onDeleteAlarm = onDeleteAlarm
                )
            }
            ScheduleSection.ADZAN -> {
                AdzanSection(
                    prayerPrefs = prayerPrefs,
                    prayerSchedules = prayerSchedules,
                    nextPrayer = nextPrayer,
                    onSelectCity = onSelectCity,
                    onLocationFromGps = onLocationFromGps,
                    onSetPrayerMode = onSetPrayerMode,
                    onAdjustPrayerMinutes = onAdjustPrayerMinutes,
                    onSetPrayerAudio = onSetPrayerAudio,
                    onClearPrayerAudio = onClearPrayerAudio,
                    onShowMessage = onShowMessage
                )
            }
        }
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus Kegiatan?",
            message = "Kegiatan \"${target.name}\" dan pengingatnya akan dihapus.",
            onConfirm = {
                onDeleteEvent(target)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun EventCard(
    event: ScheduleEventEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isDaily = event.repeatMode == RepeatMode.DAILY.name
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = Formatters.formatTime(event.timeMinutes),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isDaily) Icons.Rounded.Repeat else Icons.Rounded.CalendarToday,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (isDaily) "Setiap hari" else Formatters.formatDateShort(event.dateEpochDay),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Ubah kegiatan",
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Hapus kegiatan",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
fun ScheduleFormDialog(
    initial: ScheduleEventEntity?,
    onSave: (ScheduleEventEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var timeMinutes by remember { mutableIntStateOf(initial?.timeMinutes ?: (9 * 60)) }
    var dateEpochDay by remember { mutableLongStateOf(initial?.dateEpochDay ?: Formatters.todayEpochDay()) }
    var repeatMode by remember {
        mutableStateOf(
            initial?.let { RepeatMode.entries.firstOrNull { r -> r.name == it.repeatMode } }
                ?: RepeatMode.ONCE
        )
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    val openTimePicker = rememberTimePickerLauncher { timeMinutes = it }
    val openDatePicker = rememberDatePickerLauncher { dateEpochDay = it }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Kegiatan" else "Ubah Kegiatan") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorText = null },
                    label = { Text("Nama kegiatan") },
                    placeholder = { Text("Contoh: Olahraga pagi, Rapat tim") },
                    singleLine = true,
                    isError = errorText != null,
                    supportingText = errorText?.let { msg -> { Text(msg) } },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("event_name_input")
                )

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    RepeatMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = RepeatMode.entries.size
                            ),
                            selected = repeatMode == mode,
                            onClick = { repeatMode = mode },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(mode.label)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PickerChipButton(
                        label = "Jam",
                        value = Formatters.formatTime(timeMinutes),
                        icon = Icons.Rounded.Schedule,
                        onClick = { openTimePicker(timeMinutes) },
                        modifier = Modifier.weight(1f)
                    )
                    if (repeatMode == RepeatMode.ONCE) {
                        PickerChipButton(
                            label = "Tanggal",
                            value = Formatters.formatDateShort(dateEpochDay),
                            icon = Icons.Rounded.CalendarToday,
                            onClick = { openDatePicker(dateEpochDay) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty()) {
                        errorText = "Nama kegiatan wajib diisi."
                        return@Button
                    }
                    onSave(
                        ScheduleEventEntity(
                            id = initial?.id ?: 0L,
                            name = name.trim(),
                            timeMinutes = timeMinutes,
                            dateEpochDay = dateEpochDay,
                            repeatMode = repeatMode.name,
                            createdAtMillis = initial?.createdAtMillis ?: System.currentTimeMillis()
                        )
                    )
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("event_save_button")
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
