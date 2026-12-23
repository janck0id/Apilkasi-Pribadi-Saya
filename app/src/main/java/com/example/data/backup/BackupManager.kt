package com.example.data.backup

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.preferences.UserPreferences
import com.example.data.repository.AsistenRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.concurrent.TimeUnit

class BackupManager(
    private val context: Context,
    private val repository: AsistenRepository,
    private val preferences: UserPreferences
) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(BackupPayload::class.java).indent("  ")

    suspend fun writeBackupToTreeUri(treeUriString: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (treeUriString.isBlank()) {
                throw IllegalStateException("Folder cadangan belum dipilih.")
            }
            val treeUri = Uri.parse(treeUriString)
            val folder = DocumentFile.fromTreeUri(context, treeUri)
                ?: throw IOException("Folder cadangan tidak dapat diakses.")
            if (!folder.canWrite()) {
                throw IOException("Tidak ada izin tulis ke folder cadangan.")
            }

            val prefs = preferences.getSnapshot()
            val payload = repository.buildBackupPayload(prefs.monthlyBudgetRupiah)
            val json = adapter.toJson(payload)

            val fileName = "asisten_dika_backup.json"
            val existing = folder.findFile(fileName)
            val targetFile = existing ?: folder.createFile("application/json", fileName)
                ?: throw IOException("Gagal membuat file cadangan di folder pilihan.")

            context.contentResolver.openOutputStream(targetFile.uri, "wt")?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: throw IOException("Gagal membuka aliran tulis file cadangan.")

            preferences.setLastBackupMillis(System.currentTimeMillis())
            targetFile.name ?: fileName
        }
    }

    suspend fun parseBackupFromUri(fileUri: Uri): Result<BackupPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val content = context.contentResolver.openInputStream(fileUri)?.use { stream ->
                stream.bufferedReader(Charsets.UTF_8).readText()
            } ?: throw IOException("Tidak dapat membaca file cadangan.")

            if (content.isBlank()) {
                throw IllegalArgumentException("File cadangan kosong.")
            }
            val payload = adapter.fromJson(content)
                ?: throw IllegalArgumentException("Format file cadangan tidak valid.")

            validatePayload(payload)
            payload
        }
    }

    suspend fun restorePayload(payload: BackupPayload): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            validatePayload(payload)
            repository.restoreFromPayload(payload)
            preferences.setMonthlyBudget(payload.monthlyBudgetRupiah.coerceAtLeast(0L))
        }
    }

    private fun validatePayload(payload: BackupPayload) {
        if (payload.version !in 1..5) {
            throw IllegalArgumentException("Versi cadangan (${payload.version}) tidak didukung.")
        }
        if (payload.transactions.any { it.amountRupiah < 0L }) {
            throw IllegalArgumentException("Ditemukan nominal transaksi negatif dalam cadangan.")
        }
        if (payload.recurringBills.any { it.amountRupiah < 0L || it.dueDayOfMonth !in 1..31 }) {
            throw IllegalArgumentException("Data tagihan rutin dalam cadangan tidak valid.")
        }
        if (payload.savingsGoals.any { it.targetAmountRupiah < 0L }) {
            throw IllegalArgumentException("Target tabungan dalam cadangan tidak valid.")
        }
        if (payload.savingsDeposits.any { it.amountRupiah < 0L }) {
            throw IllegalArgumentException("Setoran tabungan dalam cadangan tidak valid.")
        }
        if (payload.alarms.any { it.hour !in 0..23 || it.minute !in 0..59 }) {
            throw IllegalArgumentException("Data jam alarm dalam cadangan tidak valid.")
        }
    }

    fun scheduleWeeklyBackup() {
        val request = PeriodicWorkRequestBuilder<WeeklyBackupWorker>(7, TimeUnit.DAYS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WEEKLY_BACKUP_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancelWeeklyBackup() {
        WorkManager.getInstance(context).cancelUniqueWork(WEEKLY_BACKUP_WORK_NAME)
    }

    fun resolveFolderDisplayName(treeUri: Uri): String {
        return DocumentFile.fromTreeUri(context, treeUri)?.name ?: "Folder pilihan"
    }

    companion object {
        const val WEEKLY_BACKUP_WORK_NAME = "asisten_dika_weekly_backup"
    }
}
