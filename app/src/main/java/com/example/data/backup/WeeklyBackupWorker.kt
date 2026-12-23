package com.example.data.backup

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.AsistenDikaApp

class WeeklyBackupWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? AsistenDikaApp ?: return Result.failure()
        val folderUri = app.preferences.getSnapshot().backupFolderUri
        if (folderUri.isBlank()) return Result.success()

        val backupResult = app.backupManager.writeBackupToTreeUri(folderUri)
        return if (backupResult.isSuccess) {
            Result.success()
        } else {
            Result.retry()
        }
    }
}
