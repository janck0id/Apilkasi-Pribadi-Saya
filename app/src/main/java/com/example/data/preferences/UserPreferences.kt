package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.PrayerAlertMode
import com.example.data.model.PrayerName
import com.example.data.model.ThemeMode
import com.example.data.security.ApiKeyCryptoManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "asisten_dika_prefs")

data class PrayerPrefs(
    val locationName: String = DEFAULT_CITY_NAME,
    val latitude: Double = DEFAULT_LATITUDE,
    val longitude: Double = DEFAULT_LONGITUDE,
    val adhanAudioUri: String = "",
    val adhanAudioTitle: String = "Suara default perangkat",
    val modes: Map<PrayerName, PrayerAlertMode> = PrayerName.entries.associateWith {
        PrayerAlertMode.NOTIFICATION
    },
    val adjustmentsMinutes: Map<PrayerName, Int> = PrayerName.entries.associateWith { 0 }
) {
    fun modeFor(prayer: PrayerName): PrayerAlertMode = modes[prayer] ?: PrayerAlertMode.NOTIFICATION
    fun adjustmentFor(prayer: PrayerName): Int = adjustmentsMinutes[prayer] ?: 0

    companion object {
        const val DEFAULT_CITY_NAME = "Jakarta"
        const val DEFAULT_LATITUDE = -6.2088
        const val DEFAULT_LONGITUDE = 106.8456
    }
}

data class UserPrefsState(
    val monthlyBudgetRupiah: Long = 0L,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val pinEnabled: Boolean = false,
    val biometricEnabled: Boolean = false,
    val pinHashEncrypted: String = "",
    val pinSaltBase64: String = "",
    val backupFolderUri: String = "",
    val backupFolderName: String = "",
    val lastBackupMillis: Long = 0L,
    val aiModelDefault: String = DEFAULT_AI_MODEL,
    val hasGeminiApiKey: Boolean = false,
    val aiIncludeContext: Boolean = true,
    val prayerPrefs: PrayerPrefs = PrayerPrefs()
) {
    companion object {
        const val DEFAULT_AI_MODEL = "gemini-2.5-flash"
    }
}

class UserPreferences(private val context: Context) {
    private object Keys {
        val MONTHLY_BUDGET = longPreferencesKey("monthly_budget_rupiah")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val PIN_HASH_ENCRYPTED = stringPreferencesKey("pin_hash_encrypted")
        val PIN_SALT_BASE64 = stringPreferencesKey("pin_salt_base64")
        val BACKUP_FOLDER_URI = stringPreferencesKey("backup_folder_uri")
        val BACKUP_FOLDER_NAME = stringPreferencesKey("backup_folder_name")
        val LAST_BACKUP_MILLIS = longPreferencesKey("last_backup_millis")
        val AI_MODEL_DEFAULT = stringPreferencesKey("ai_model_default")
        val GEMINI_API_KEY_ENCRYPTED = stringPreferencesKey("gemini_api_key_encrypted")
        val AI_INCLUDE_CONTEXT = booleanPreferencesKey("ai_include_context")

        // Prayer / Adzan settings
        val PRAYER_CITY = stringPreferencesKey("prayer_city")
        val PRAYER_LAT = doublePreferencesKey("prayer_lat")
        val PRAYER_LNG = doublePreferencesKey("prayer_lng")
        val PRAYER_AUDIO_URI = stringPreferencesKey("prayer_audio_uri")
        val PRAYER_AUDIO_TITLE = stringPreferencesKey("prayer_audio_title")

        fun prayerMode(prayer: PrayerName) = stringPreferencesKey("prayer_mode_${prayer.name.lowercase()}")
        fun prayerAdjust(prayer: PrayerName) = intPreferencesKey("prayer_adj_${prayer.name.lowercase()}")
    }

    val prefsFlow: Flow<UserPrefsState> = context.dataStore.data.map { prefs ->
        val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val themeMode = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.SYSTEM

        val modes = PrayerName.entries.associateWith { prayer ->
            PrayerAlertMode.fromStored(prefs[Keys.prayerMode(prayer)])
        }
        val adjustments = PrayerName.entries.associateWith { prayer ->
            (prefs[Keys.prayerAdjust(prayer)] ?: 0).coerceIn(-30, 30)
        }

        UserPrefsState(
            monthlyBudgetRupiah = prefs[Keys.MONTHLY_BUDGET] ?: 0L,
            themeMode = themeMode,
            pinEnabled = prefs[Keys.PIN_ENABLED] ?: false,
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            pinHashEncrypted = prefs[Keys.PIN_HASH_ENCRYPTED] ?: "",
            pinSaltBase64 = prefs[Keys.PIN_SALT_BASE64] ?: "",
            backupFolderUri = prefs[Keys.BACKUP_FOLDER_URI] ?: "",
            backupFolderName = prefs[Keys.BACKUP_FOLDER_NAME] ?: "",
            lastBackupMillis = prefs[Keys.LAST_BACKUP_MILLIS] ?: 0L,
            aiModelDefault = prefs[Keys.AI_MODEL_DEFAULT]
                ?.takeIf { it.isNotBlank() }
                ?: UserPrefsState.DEFAULT_AI_MODEL,
            hasGeminiApiKey = !prefs[Keys.GEMINI_API_KEY_ENCRYPTED].isNullOrBlank(),
            aiIncludeContext = prefs[Keys.AI_INCLUDE_CONTEXT] ?: true,
            prayerPrefs = PrayerPrefs(
                locationName = prefs[Keys.PRAYER_CITY]?.takeIf { it.isNotBlank() } ?: PrayerPrefs.DEFAULT_CITY_NAME,
                latitude = prefs[Keys.PRAYER_LAT] ?: PrayerPrefs.DEFAULT_LATITUDE,
                longitude = prefs[Keys.PRAYER_LNG] ?: PrayerPrefs.DEFAULT_LONGITUDE,
                adhanAudioUri = prefs[Keys.PRAYER_AUDIO_URI] ?: "",
                adhanAudioTitle = prefs[Keys.PRAYER_AUDIO_TITLE]?.takeIf { it.isNotBlank() } ?: "Suara default perangkat",
                modes = modes,
                adjustmentsMinutes = adjustments
            )
        )
    }

    suspend fun getSnapshot(): UserPrefsState = prefsFlow.first()

    suspend fun setMonthlyBudget(amount: Long) {
        context.dataStore.edit { it[Keys.MONTHLY_BUDGET] = amount.coerceAtLeast(0L) }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun savePinCredentials(encryptedHash: String, saltBase64: String) {
        context.dataStore.edit {
            it[Keys.PIN_ENABLED] = true
            it[Keys.PIN_HASH_ENCRYPTED] = encryptedHash
            it[Keys.PIN_SALT_BASE64] = saltBase64
        }
    }

    suspend fun disablePin() {
        context.dataStore.edit {
            it[Keys.PIN_ENABLED] = false
            it[Keys.BIOMETRIC_ENABLED] = false
            it[Keys.PIN_HASH_ENCRYPTED] = ""
            it[Keys.PIN_SALT_BASE64] = ""
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setBackupFolder(uri: String, displayName: String) {
        context.dataStore.edit {
            it[Keys.BACKUP_FOLDER_URI] = uri
            it[Keys.BACKUP_FOLDER_NAME] = displayName
        }
    }

    suspend fun clearBackupFolder() {
        context.dataStore.edit {
            it[Keys.BACKUP_FOLDER_URI] = ""
            it[Keys.BACKUP_FOLDER_NAME] = ""
        }
    }

    suspend fun setLastBackupMillis(millis: Long) {
        context.dataStore.edit { it[Keys.LAST_BACKUP_MILLIS] = millis }
    }

    suspend fun setAiModelDefault(model: String) {
        val cleaned = model.trim().ifEmpty { UserPrefsState.DEFAULT_AI_MODEL }
        context.dataStore.edit { it[Keys.AI_MODEL_DEFAULT] = cleaned }
    }

    suspend fun saveGeminiApiKey(rawKey: String) {
        val encrypted = ApiKeyCryptoManager.encrypt(rawKey)
        context.dataStore.edit { it[Keys.GEMINI_API_KEY_ENCRYPTED] = encrypted }
    }

    suspend fun clearGeminiApiKey() {
        context.dataStore.edit { it[Keys.GEMINI_API_KEY_ENCRYPTED] = "" }
    }

    suspend fun getDecryptedGeminiApiKey(): String {
        val encrypted = context.dataStore.data.first()[Keys.GEMINI_API_KEY_ENCRYPTED].orEmpty()
        return ApiKeyCryptoManager.decrypt(encrypted)
    }

    suspend fun setAiIncludeContext(include: Boolean) {
        context.dataStore.edit { it[Keys.AI_INCLUDE_CONTEXT] = include }
    }

    // Prayer / Adzan setters
    suspend fun setPrayerLocation(name: String, latitude: Double, longitude: Double) {
        context.dataStore.edit {
            it[Keys.PRAYER_CITY] = name.trim().ifEmpty { PrayerPrefs.DEFAULT_CITY_NAME }
            it[Keys.PRAYER_LAT] = latitude
            it[Keys.PRAYER_LNG] = longitude
        }
    }

    suspend fun setPrayerAudio(uri: String, title: String) {
        context.dataStore.edit {
            it[Keys.PRAYER_AUDIO_URI] = uri
            it[Keys.PRAYER_AUDIO_TITLE] = title.ifBlank { "Suara default perangkat" }
        }
    }

    suspend fun clearPrayerAudio() {
        context.dataStore.edit {
            it[Keys.PRAYER_AUDIO_URI] = ""
            it[Keys.PRAYER_AUDIO_TITLE] = "Suara default perangkat"
        }
    }

    suspend fun setPrayerMode(prayer: PrayerName, mode: PrayerAlertMode) {
        context.dataStore.edit { it[Keys.prayerMode(prayer)] = mode.name }
    }

    suspend fun setPrayerAdjustment(prayer: PrayerName, minutes: Int) {
        context.dataStore.edit { it[Keys.prayerAdjust(prayer)] = minutes.coerceIn(-30, 30) }
    }
}
