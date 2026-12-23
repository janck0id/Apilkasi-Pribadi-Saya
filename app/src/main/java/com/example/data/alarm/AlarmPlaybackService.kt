package com.example.data.alarm

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.example.R
import com.example.ui.alarm.AlarmRingActivity

class AlarmPlaybackService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private var activeKind: String = AlarmAndPrayerScheduler.ALARM_KIND_CUSTOM
    private var activeAlarmId: Long = -1L
    private var activeLabel: String = "Alarm"
    private var activeSoundUri: String? = null
    private var activeSnoozeMinutes: Int = 10

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopPlaybackAndSelf()
                return START_NOT_STICKY
            }
            ACTION_SNOOZE -> {
                val id = intent.getLongExtra(AlarmAndPrayerScheduler.EXTRA_ALARM_ID, activeAlarmId)
                val label = intent.getStringExtra(AlarmAndPrayerScheduler.EXTRA_LABEL) ?: activeLabel
                val soundUri = intent.getStringExtra(AlarmAndPrayerScheduler.EXTRA_SOUND_URI) ?: activeSoundUri
                val snoozeMin = intent.getIntExtra(AlarmAndPrayerScheduler.EXTRA_SNOOZE_MINUTES, activeSnoozeMinutes)
                AlarmAndPrayerScheduler.scheduleSnooze(this, id, label, soundUri, snoozeMin)
                stopPlaybackAndSelf()
                return START_NOT_STICKY
            }
            ACTION_PREVIEW -> {
                val soundUri = intent.getStringExtra(AlarmAndPrayerScheduler.EXTRA_SOUND_URI)
                val label = intent.getStringExtra(AlarmAndPrayerScheduler.EXTRA_LABEL) ?: "Pratinjau suara"
                activeKind = KIND_PREVIEW
                activeLabel = label
                activeSoundUri = soundUri
                startForegroundWithNotification(isAdzan = true, isPreview = true)
                startAudio(soundUri = soundUri, isLooping = false, isAlarmType = false)
                return START_NOT_STICKY
            }
            else -> {
                activeKind = intent?.getStringExtra(AlarmAndPrayerScheduler.EXTRA_ALARM_KIND)
                    ?: AlarmAndPrayerScheduler.ALARM_KIND_CUSTOM
                activeAlarmId = intent?.getLongExtra(AlarmAndPrayerScheduler.EXTRA_ALARM_ID, -1L) ?: -1L
                activeLabel = intent?.getStringExtra(AlarmAndPrayerScheduler.EXTRA_LABEL) ?: "Alarm"
                activeSoundUri = intent?.getStringExtra(AlarmAndPrayerScheduler.EXTRA_SOUND_URI)
                activeSnoozeMinutes = intent?.getIntExtra(AlarmAndPrayerScheduler.EXTRA_SNOOZE_MINUTES, 10) ?: 10

                val isAdzan = activeKind == AlarmAndPrayerScheduler.ALARM_KIND_ADZAN
                acquireWakeLock()
                startForegroundWithNotification(isAdzan = isAdzan, isPreview = false)
                startAudio(soundUri = activeSoundUri, isLooping = !isAdzan, isAlarmType = !isAdzan)
                if (!isAdzan) {
                    startVibration()
                }
                return START_NOT_STICKY
            }
        }
    }

    private fun startForegroundWithNotification(isAdzan: Boolean, isPreview: Boolean) {
        AlarmAndPrayerScheduler.createAlarmChannels(this)
        val channelId = if (isAdzan) {
            AlarmAndPrayerScheduler.CHANNEL_ADZAN_RINGING
        } else {
            AlarmAndPrayerScheduler.CHANNEL_ALARM_RINGING
        }

        val fullScreenIntent = Intent(this, AlarmRingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmAndPrayerScheduler.EXTRA_ALARM_KIND, activeKind)
            putExtra(AlarmAndPrayerScheduler.EXTRA_ALARM_ID, activeAlarmId)
            putExtra(AlarmAndPrayerScheduler.EXTRA_LABEL, activeLabel)
            putExtra(AlarmAndPrayerScheduler.EXTRA_SOUND_URI, activeSoundUri ?: "")
            putExtra(AlarmAndPrayerScheduler.EXTRA_SNOOZE_MINUTES, activeSnoozeMinutes)
        }
        val fullScreenPending = PendingIntent.getActivity(
            this,
            900_001,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, AlarmPlaybackService::class.java).apply { action = ACTION_STOP }
        val stopPending = PendingIntent.getService(
            this,
            900_002,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(activeLabel)
            .setContentText(
                when {
                    isPreview -> "Memutar pratinjau audio — ketuk Berhenti"
                    isAdzan -> "Waktu shalat telah tiba"
                    else -> "Alarm berbunyi"
                }
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPending)

        if (!isPreview) {
            builder.setFullScreenIntent(fullScreenPending, true)
        }

        if (isAdzan || isPreview) {
            builder.addAction(0, "Berhenti", stopPending)
        } else {
            val snoozeIntent = Intent(this, AlarmPlaybackService::class.java).apply {
                action = ACTION_SNOOZE
                putExtra(AlarmAndPrayerScheduler.EXTRA_ALARM_ID, activeAlarmId)
                putExtra(AlarmAndPrayerScheduler.EXTRA_LABEL, activeLabel)
                putExtra(AlarmAndPrayerScheduler.EXTRA_SOUND_URI, activeSoundUri ?: "")
                putExtra(AlarmAndPrayerScheduler.EXTRA_SNOOZE_MINUTES, activeSnoozeMinutes)
            }
            val snoozePending = PendingIntent.getService(
                this,
                900_003,
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "Tunda ($activeSnoozeMinutes mnt)", snoozePending)
            builder.addAction(0, "Matikan", stopPending)
        }

        val notification = builder.build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startAudio(soundUri: String?, isLooping: Boolean, isAlarmType: Boolean) {
        stopAudio()
        val attributes = AudioAttributes.Builder()
            .setUsage(if (isAlarmType) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val candidates = buildList {
            if (!soundUri.isNullOrBlank()) {
                add(Uri.parse(soundUri))
            }
            val defaultAlarm = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            val defaultNotif = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val defaultRingtone = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            if (isAlarmType) {
                defaultAlarm?.let(::add)
                defaultRingtone?.let(::add)
                defaultNotif?.let(::add)
            } else {
                defaultNotif?.let(::add)
                defaultAlarm?.let(::add)
            }
        }

        for (uri in candidates) {
            val started = runCatching {
                val player = MediaPlayer().apply {
                    setAudioAttributes(attributes)
                    setDataSource(this@AlarmPlaybackService, uri)
                    this.isLooping = isLooping
                    setOnCompletionListener {
                        if (!isLooping) stopPlaybackAndSelf()
                    }
                    setOnErrorListener { _, _, _ ->
                        stopPlaybackAndSelf()
                        true
                    }
                    prepare()
                    start()
                }
                mediaPlayer = player
                true
            }.getOrDefault(false)
            if (started) return
        }
    }

    private fun startVibration() {
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        val pattern = longArrayOf(0, 600, 600)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(pattern, 0)
        }
    }

    private fun acquireWakeLock() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "AsistenDika:AlarmWakeLock"
        ).apply {
            setReferenceCounted(false)
            acquire(10 * 60 * 1000L) // safety timeout 10 minutes
        }
    }

    private fun stopAudio() {
        runCatching {
            mediaPlayer?.stop()
        }
        runCatching {
            mediaPlayer?.release()
        }
        mediaPlayer = null
        runCatching {
            vibrator?.cancel()
        }
        vibrator = null
    }

    private fun stopPlaybackAndSelf() {
        stopAudio()
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopAudio()
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.action.ALARM_START"
        const val ACTION_STOP = "com.example.action.ALARM_STOP"
        const val ACTION_SNOOZE = "com.example.action.ALARM_SNOOZE"
        const val ACTION_PREVIEW = "com.example.action.AUDIO_PREVIEW"
        const val KIND_PREVIEW = "audio_preview"
        private const val NOTIFICATION_ID = 9001

        fun stop(context: Context) {
            val intent = Intent(context, AlarmPlaybackService::class.java).apply { action = ACTION_STOP }
            context.startService(intent)
        }

        fun previewAudio(context: Context, soundUri: String?, label: String) {
            val intent = Intent(context, AlarmPlaybackService::class.java).apply {
                action = ACTION_PREVIEW
                putExtra(AlarmAndPrayerScheduler.EXTRA_SOUND_URI, soundUri ?: "")
                putExtra(AlarmAndPrayerScheduler.EXTRA_LABEL, label)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
