package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.backup.BackupPayload
import com.example.data.model.ThemeMode
import com.example.data.preferences.UserPrefsState
import com.example.data.reminder.ReminderScheduler
import com.example.ui.state.MainUiState
import com.example.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: MainUiState,
    biometricAvailable: Boolean,
    pendingRestore: BackupPayload?,
    onBack: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onOpenBudgetDialog: () -> Unit,
    onVerifyCurrentPin: (String) -> Boolean,
    onSetPin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onSetBiometricEnabled: (Boolean) -> Unit,
    onBackupFolderPicked: (Uri) -> Unit,
    onClearBackupFolder: () -> Unit,
    onRunBackupNow: () -> Unit,
    onRestoreFilePicked: (Uri) -> Unit,
    onConfirmRestore: () -> Unit,
    onDismissRestore: () -> Unit,
    onSaveAiModel: (String) -> Unit,
    onSaveGeminiApiKey: (String) -> Unit,
    onClearGeminiApiKey: () -> Unit,
    onSetAiIncludeContext: (Boolean) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var notifGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val exactAlarmAllowed = remember(uiState.todayEpochDay) {
        ReminderScheduler.canScheduleExactAlarms(context)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifGranted = granted
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            onBackupFolderPicked(uri)
        }
    }

    val fileRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onRestoreFilePicked(uri)
        }
    }

    var showSetupPinDialog by remember { mutableStateOf(false) }
    var showVerifyDisablePinDialog by remember { mutableStateOf(false) }
    var showVerifyChangePinDialog by remember { mutableStateOf(false) }
    var aiModelDraft by remember(uiState.prefs.aiModelDefault) {
        mutableStateOf(uiState.prefs.aiModelDefault)
    }
    var apiKeyDraft by remember { mutableStateOf("") }
    var showApiKey by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pengaturan") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag("settings_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Appearance
            item {
                SettingsSectionCard(
                    icon = Icons.Rounded.Palette,
                    title = "Tampilan"
                ) {
                    Text(
                        text = "Mode tema",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = ThemeMode.entries.size
                                ),
                                selected = uiState.prefs.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(mode.label, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Monthly Budget
            item {
                SettingsSectionCard(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = "Anggaran Bulanan"
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (uiState.prefs.monthlyBudgetRupiah > 0L) {
                                    Formatters.formatRupiah(uiState.prefs.monthlyBudgetRupiah)
                                } else {
                                    "Belum diatur"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Acuan hitung jatah aman harian",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = onOpenBudgetDialog,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(if (uiState.prefs.monthlyBudgetRupiah > 0L) "Ubah" else "Atur")
                        }
                    }
                }
            }

            // Permissions & Reminders
            item {
                SettingsSectionCard(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Pengingat & Izin"
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Izin notifikasi", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (notifGranted) "Aktif" else "Belum diizinkan",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (notifGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        }
                        if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Button(
                                onClick = {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Izinkan")
                            }
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        modifier = Modifier.padding(vertical = 10.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Alarm presisi", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (exactAlarmAllowed) "Diizinkan (tepat waktu)" else "Opsional — gunakan pengaturan sistem",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!exactAlarmAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                    runCatching { context.startActivity(intent) }
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Atur")
                            }
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        modifier = Modifier.padding(vertical = 10.dp)
                    )

                    val locationGranted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Izin lokasi (jadwal shalat)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (locationGranted) "Aktif" else "Opsional — bisa pilih kota manual",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                runCatching { context.startActivity(intent) }
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Info App")
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tip baterai: pada Info Aplikasi → Baterai, pilih \"Tidak dibatasi\" agar alarm & adzan tetap berbunyi tepat waktu walau layar terkunci.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // App Lock (PIN & Biometric)
            item {
                SettingsSectionCard(
                    icon = Icons.Rounded.Lock,
                    title = "Kunci Aplikasi"
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Kunci dengan PIN", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (uiState.prefs.pinEnabled) "PIN aktif saat aplikasi dibuka" else "Nonaktif",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.prefs.pinEnabled,
                            onCheckedChange = { wantEnable ->
                                if (wantEnable) {
                                    showSetupPinDialog = true
                                } else {
                                    showVerifyDisablePinDialog = true
                                }
                            },
                            modifier = Modifier.testTag("settings_pin_switch")
                        )
                    }

                    if (uiState.prefs.pinEnabled) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { showVerifyChangePinDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Ubah PIN")
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            modifier = Modifier.padding(vertical = 10.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Sidik jari / Biometrik", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (biometricAvailable) "Buka kunci lebih cepat" else "Sensor tidak tersedia di perangkat ini",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = uiState.prefs.biometricEnabled,
                                enabled = biometricAvailable,
                                onCheckedChange = onSetBiometricEnabled
                            )
                        }
                    }
                }
            }

            // Backup & Restore
            item {
                SettingsSectionCard(
                    icon = Icons.Rounded.Backup,
                    title = "Cadangan Data Otomatis"
                ) {
                    Text(
                        text = "Otomatis seminggu sekali ke folder pilihan Anda dalam format JSON. API key tidak pernah disertakan dalam cadangan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Folder: ${uiState.prefs.backupFolderName.ifBlank { "Belum dipilih" }}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Cadangan terakhir: ${Formatters.formatTimestamp(uiState.prefs.lastBackupMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { folderPickerLauncher.launch(null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_pick_backup_folder")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (uiState.prefs.backupFolderUri.isBlank()) "Pilih Folder Otomatis" else "Ganti Folder Otomatis")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onRunBackupNow,
                            enabled = uiState.prefs.backupFolderUri.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("settings_backup_now")
                        ) {
                            Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cadangkan")
                        }
                        FilledTonalButton(
                            onClick = { fileRestoreLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("settings_restore_file")
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pulihkan")
                        }
                    }
                    if (uiState.prefs.backupFolderUri.isNotBlank()) {
                        TextButton(
                            onClick = onClearBackupFolder,
                            modifier = Modifier
                                .align(Alignment.End)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Matikan cadangan mingguan")
                        }
                    }
                }
            }

            // AI Gemini Settings (Tahap 3)
            item {
                SettingsSectionCard(
                    icon = Icons.Rounded.SmartToy,
                    title = "Asisten AI Gemini"
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (uiState.prefs.hasGeminiApiKey) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = if (uiState.prefs.hasGeminiApiKey) {
                                "API key tersimpan terenkripsi di HP"
                            } else {
                                "API key Gemini belum diisi"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = if (uiState.prefs.hasGeminiApiKey) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "API key disimpan terenkripsi dengan Android Keystore hanya di perangkat ini dan tidak pernah dimasukkan ke file cadangan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = apiKeyDraft,
                        onValueChange = { apiKeyDraft = it },
                        label = {
                            Text(if (uiState.prefs.hasGeminiApiKey) "Ganti API key Gemini" else "API key Gemini")
                        },
                        placeholder = { Text("Tempel API key Anda") },
                        singleLine = true,
                        visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(
                                onClick = { showApiKey = !showApiKey },
                                modifier = Modifier.testTag("settings_toggle_api_key_visibility")
                            ) {
                                Icon(
                                    imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showApiKey) "Sembunyikan API key" else "Tampilkan API key"
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_gemini_key_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (uiState.prefs.hasGeminiApiKey) {
                            TextButton(
                                onClick = {
                                    apiKeyDraft = ""
                                    onClearGeminiApiKey()
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_clear_api_key")
                            ) {
                                Text("Hapus Key", color = MaterialTheme.colorScheme.error)
                            }
                        }
                        Button(
                            onClick = {
                                onSaveGeminiApiKey(apiKeyDraft)
                                apiKeyDraft = ""
                                showApiKey = false
                            },
                            enabled = apiKeyDraft.trim().isNotEmpty(),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("settings_save_api_key")
                        ) {
                            Text("Simpan Key")
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        modifier = Modifier.padding(vertical = 12.dp)
                    )

                    OutlinedTextField(
                        value = aiModelDraft,
                        onValueChange = { aiModelDraft = it },
                        label = { Text("Model Gemini default") },
                        placeholder = { Text(UserPrefsState.DEFAULT_AI_MODEL) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_ai_model_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onSaveAiModel(aiModelDraft) },
                        modifier = Modifier
                            .align(Alignment.End)
                            .heightIn(min = 48.dp)
                            .testTag("settings_save_ai_model")
                    ) {
                        Text("Simpan Model")
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        modifier = Modifier.padding(vertical = 12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Sertakan ringkasan data saat chat",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Hanya mengirim anggaran, total bulan ini, jadwal hari ini, tugas, dan catatan harian.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.prefs.aiIncludeContext,
                            onCheckedChange = onSetAiIncludeContext,
                            modifier = Modifier.testTag("settings_ai_context_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Catatan privasi: Data pada paket gratis dapat dipakai Google untuk meningkatkan produknya.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showSetupPinDialog) {
        SetupPinDialog(
            title = "Buat PIN Baru",
            onConfirm = { pin ->
                showSetupPinDialog = false
                onSetPin(pin)
            },
            onDismiss = { showSetupPinDialog = false }
        )
    }

    if (showVerifyDisablePinDialog) {
        VerifyPinDialog(
            title = "Matikan Kunci PIN",
            description = "Masukkan PIN saat ini untuk mematikan kunci aplikasi.",
            onVerify = onVerifyCurrentPin,
            onVerified = {
                showVerifyDisablePinDialog = false
                onDisablePin()
            },
            onDismiss = { showVerifyDisablePinDialog = false }
        )
    }

    if (showVerifyChangePinDialog) {
        VerifyPinDialog(
            title = "Verifikasi PIN Lama",
            description = "Masukkan PIN saat ini sebelum membuat PIN baru.",
            onVerify = onVerifyCurrentPin,
            onVerified = {
                showVerifyChangePinDialog = false
                showSetupPinDialog = true
            },
            onDismiss = { showVerifyChangePinDialog = false }
        )
    }

    pendingRestore?.let { payload ->
        AlertDialog(
            onDismissRequest = onDismissRestore,
            title = { Text("Pulihkan Data Cadangan?") },
            text = {
                Text(
                    "Data saat ini akan diganti dengan isi file cadangan:\n" +
                        "• ${payload.transactions.size} transaksi\n" +
                        "• ${payload.scheduleEvents.size} kegiatan\n" +
                        "• ${payload.tasks.size} tugas\n" +
                        "• ${payload.recurringBills.size} tagihan rutin\n" +
                        "• ${payload.savingsGoals.size} target tabungan\n" +
                        "• ${payload.dailyLogs.size} catatan harian"
                )
            },
            confirmButton = {
                Button(
                    onClick = onConfirmRestore,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Pulihkan")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissRestore,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

@Composable
private fun SetupPinDialog(
    title: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pin1 by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Gunakan 4 sampai 6 angka.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pin1,
                    onValueChange = { pin1 = it.filter { c -> c.isDigit() }.take(6); error = null },
                    label = { Text("PIN baru") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pin2,
                    onValueChange = { pin2 = it.filter { c -> c.isDigit() }.take(6); error = null },
                    label = { Text("Ulangi PIN baru") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        pin1.length !in 4..6 -> error = "PIN harus terdiri dari 4–6 angka."
                        pin1 != pin2 -> error = "Konfirmasi PIN tidak sama."
                        else -> onConfirm(pin1)
                    }
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Simpan PIN")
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
private fun VerifyPinDialog(
    title: String,
    description: String,
    onVerify: (String) -> Boolean,
    onVerified: () -> Unit,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(description, style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter { c -> c.isDigit() }.take(6); error = null },
                    label = { Text("PIN saat ini") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { msg -> { Text(msg) } },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (onVerify(pin)) onVerified()
                    else error = "PIN salah."
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Lanjut")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Batal")
            }
        }
    )
}
