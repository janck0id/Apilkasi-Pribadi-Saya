package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.alarm.AlarmPlaybackService
import com.example.data.alarm.IndonesianCity
import com.example.data.alarm.PrayerScheduleItem
import com.example.data.alarm.PrayerTimeCalculator
import com.example.data.model.PrayerAlertMode
import com.example.data.model.PrayerName
import com.example.data.preferences.PrayerPrefs
import com.example.data.reminder.ReminderScheduler
import com.example.ui.components.SectionHeader

@Composable
fun AdzanSection(
    prayerPrefs: PrayerPrefs,
    prayerSchedules: List<PrayerScheduleItem>,
    nextPrayer: PrayerScheduleItem?,
    onSelectCity: (IndonesianCity) -> Unit,
    onLocationFromGps: (String, Double, Double) -> Unit,
    onSetPrayerMode: (PrayerName, PrayerAlertMode) -> Unit,
    onAdjustPrayerMinutes: (PrayerName, Int) -> Unit,
    onSetPrayerAudio: (String, String) -> Unit,
    onClearPrayerAudio: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var showCityPicker by remember { mutableStateOf(false) }
    var editingAdjustPrayer by remember { mutableStateOf<PrayerName?>(null) }

    var locationStatusMsg by remember { mutableStateOf<String?>(null) }
    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val loc = PrayerTimeCalculator.getBestLastKnownLocation(context)
            if (loc != null) {
                val cityName = PrayerTimeCalculator.findNearestCityName(loc.latitude, loc.longitude)
                onLocationFromGps(cityName, loc.latitude, loc.longitude)
                locationStatusMsg = null
            } else {
                locationStatusMsg = "Sinyal lokasi belum tersedia. Pilih kota secara manual."
            }
        } else {
            locationStatusMsg = "Izin lokasi ditolak. Anda tetap bisa memilih kota secara manual."
        }
    }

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
            val name = queryDisplayName(context, uri) ?: "Audio adzan pilihan"
            onSetPrayerAudio(uri.toString(), name)
        }
    }

    val notifGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    val exactAlarmAllowed = ReminderScheduler.canScheduleExactAlarms(context)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("adzan_section"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Next Prayer Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF157A4B), Color(0xFF0C4D30)))
                    )
                    .padding(20.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = prayerPrefs.locationName,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "Kemenag 20° / 18°",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = nextPrayer?.let { "Shalat berikutnya: ${it.prayer.label}" } ?: "Jadwal Shalat Offline",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Text(
                        text = nextPrayer?.formattedTime ?: "--:--",
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    nextPrayer?.let {
                        Text(
                            text = PrayerTimeCalculator.formatCountdown(it.timeMillis),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFA0F4C4)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showCityPicker = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF0D5534)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("adzan_pick_city")
                        ) {
                            Icon(Icons.Rounded.Mosque, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ganti Kota", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    val loc = PrayerTimeCalculator.getBestLastKnownLocation(context)
                                    if (loc != null) {
                                        val name = PrayerTimeCalculator.findNearestCityName(loc.latitude, loc.longitude)
                                        onLocationFromGps(name, loc.latitude, loc.longitude)
                                        locationStatusMsg = null
                                    } else {
                                        locationStatusMsg = "Sinyal GPS belum ditemukan. Pilih kota manual atau nyalakan lokasi."
                                    }
                                } else {
                                    locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                }
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("adzan_use_gps")
                        ) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pakai GPS", maxLines = 1)
                        }
                    }

                    locationStatusMsg?.let { msg ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFFE082)
                        )
                    }
                }
            }
        }

        // 5 Daily Prayers
        item {
            SectionHeader(title = "Pengaturan 5 Waktu Shalat")
        }

        items(prayerSchedules, key = { it.prayer.name }) { item ->
            PrayerRowCard(
                item = item,
                onModeSelected = { mode -> onSetPrayerMode(item.prayer, mode) },
                onEditAdjustment = { editingAdjustPrayer = item.prayer }
            )
        }

        // Adzan Audio Picker & Preview
        item {
            SectionHeader(title = "Suara Adzan")
            Spacer(modifier = Modifier.height(6.dp))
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
                    Text(
                        text = "File audio: ${prayerPrefs.adhanAudioTitle}",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Gunakan file audio adzan pribadi dari HP atau sumber berlisensi bebas. Jika belum dipilih, nada perangkat dipakai sebagai cadangan.",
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
                            Text("Pilih Audio", maxLines = 1)
                        }
                        if (prayerPrefs.adhanAudioUri.isNotBlank()) {
                            TextButton(
                                onClick = onClearPrayerAudio,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Reset")
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = {
                                AlarmPlaybackService.previewAudio(
                                    context,
                                    prayerPrefs.adhanAudioUri.ifBlank { null },
                                    "Pratinjau Adzan"
                                )
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Uji Suara")
                        }
                        OutlinedButton(
                            onClick = { AlarmPlaybackService.stop(context) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Berhenti")
                        }
                    }
                }
            }
        }

        // Permissions & Battery Optimization Tip
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.BatteryChargingFull,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Agar Alarm & Adzan Tepat Waktu",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Text(
                        text = "• Notifikasi: ${if (notifGranted) "Aktif" else "Belum diizinkan (aktifkan di Pengaturan)"}\n" +
                            "• Alarm presisi: ${if (exactAlarmAllowed) "Aktif" else "Belum diizinkan"}\n" +
                            "• Penghemat baterai: buka Info Aplikasi → Baterai → pilih \"Tidak dibatasi\" agar alarm & adzan tidak ditahan saat layar mati.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            runCatching { context.startActivity(intent) }.onFailure {
                                onShowMessage("Buka Pengaturan HP → Aplikasi → Asisten Dika → Baterai.")
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Buka Info Aplikasi")
                    }
                }
            }
        }
    }

    if (showCityPicker) {
        CityPickerDialog(
            selectedCityName = prayerPrefs.locationName,
            onPick = { city ->
                onSelectCity(city)
                showCityPicker = false
            },
            onDismiss = { showCityPicker = false }
        )
    }

    editingAdjustPrayer?.let { prayer ->
        MinuteAdjustmentDialog(
            prayer = prayer,
            currentAdjustment = prayerPrefs.adjustmentFor(prayer),
            onSave = { minutes ->
                onAdjustPrayerMinutes(prayer, minutes)
                editingAdjustPrayer = null
            },
            onDismiss = { editingAdjustPrayer = null }
        )
    }
}

@Composable
private fun PrayerRowCard(
    item: PrayerScheduleItem,
    onModeSelected: (PrayerAlertMode) -> Unit,
    onEditAdjustment: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (item.isNext) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = item.prayer.label,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        if (item.isNext) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "Berikutnya",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (item.adjustmentMinutes != 0) {
                        val sign = if (item.adjustmentMinutes > 0) "+" else ""
                        Text(
                            text = "Koreksi: $sign${item.adjustmentMinutes} menit",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.formattedTime,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    TextButton(
                        onClick = onEditAdjustment,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Koreksi menit ${item.prayer.label}", modifier = Modifier.size(18.dp))
                    }
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                PrayerAlertMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = PrayerAlertMode.entries.size
                        ),
                        selected = item.mode == mode,
                        onClick = { onModeSelected(mode) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(mode.label, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun CityPickerDialog(
    selectedCityName: String,
    onPick: (IndonesianCity) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pilih Kota") },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
            ) {
                items(PrayerTimeCalculator.indonesianCities) { city ->
                    val isSelected = city.name.equals(selectedCityName, ignoreCase = true)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { onPick(city) }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = city.name,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        if (isSelected) {
                            Text("Aktif", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Tutup")
            }
        }
    )
}

@Composable
private fun MinuteAdjustmentDialog(
    prayer: PrayerName,
    currentAdjustment: Int,
    onSave: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var minutes by remember { mutableStateOf(currentAdjustment) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Koreksi Menit ${prayer.label}") },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Sesuaikan jadwal hasil hitungan Kemenag (-30 s/d +30 menit).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = { minutes = (minutes - 1).coerceIn(-30, 30) }
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Kurangi 1 menit")
                    }
                    val sign = if (minutes > 0) "+" else ""
                    Text(
                        text = "$sign$minutes mnt",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    FilledTonalIconButton(
                        onClick = { minutes = (minutes + 1).coerceIn(-30, 30) }
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Tambah 1 menit")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(minutes) }, modifier = Modifier.heightIn(min = 48.dp)) {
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
