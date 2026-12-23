package com.example

import android.app.Application
import com.example.data.ai.GeminiApiClient
import com.example.data.alarm.AlarmAndPrayerScheduler
import com.example.data.backup.BackupManager
import com.example.data.local.AppDatabase
import com.example.data.preferences.UserPreferences
import com.example.data.reminder.ReminderScheduler
import com.example.data.repository.AsistenRepository

class AsistenDikaApp : Application() {
    lateinit var database: AppDatabase
        private set

    lateinit var preferences: UserPreferences
        private set

    lateinit var repository: AsistenRepository
        private set

    lateinit var backupManager: BackupManager
        private set

    lateinit var geminiApiClient: GeminiApiClient
        private set

    override fun onCreate() {
        super.onCreate()
        ReminderScheduler.createNotificationChannels(this)
        AlarmAndPrayerScheduler.createAlarmChannels(this)
        database = AppDatabase.getInstance(this)
        preferences = UserPreferences(this)
        repository = AsistenRepository(this, database)
        backupManager = BackupManager(this, repository, preferences)
        geminiApiClient = GeminiApiClient(this)
    }
}
