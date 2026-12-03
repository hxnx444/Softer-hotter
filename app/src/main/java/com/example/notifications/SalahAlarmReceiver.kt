package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SalahAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kind = intent.getStringExtra(EXTRA_KIND) ?: KIND_PRAYER
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Salah Time"
        val body = intent.getStringExtra(EXTRA_BODY) ?: "It is time to pray."
        val soundId = intent.getStringExtra(EXTRA_SOUND_ID) ?: "adhan_makkah"
        val customUri = intent.getStringExtra(EXTRA_CUSTOM_URI) ?: ""
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, 2001)

        if (kind == KIND_PRAYER) {
            postAdhanNotificationAndPlay(context, title, body, soundId, customUri, notifId)
            // Schedule tomorrow's prayers cleanly in background
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    SalahAlarmScheduler.rescheduleFromDataStore(context)
                } finally {
                    pendingResult.finish()
                }
            }
        } else {
            postAzkarNotification(context, title, body, notifId)
        }
    }

    private fun postAdhanNotificationAndPlay(
        context: Context,
        prayerName: String,
        body: String,
        soundId: String,
        customUri: String,
        notifId: Int
    ) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "adhan_alert_$soundId"
        val soundUri = AdhanUriResolver.resolveSoundUri(context, soundId, customUri)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val existing = manager.getNotificationChannel(channelId)
            if (existing == null) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val channel = NotificationChannel(
                    channelId,
                    context.getString(R.string.notification_channel_adhan_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notification_channel_adhan_desc)
                    setSound(soundUri, attrs)
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingOpen = PendingIntent.getActivity(
            context, notifId, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Start foreground Adhan playback service for full audio call
        try {
            val serviceIntent = Intent(context, AdhanPlaybackService::class.java).apply {
                putExtra(AdhanPlaybackService.EXTRA_PRAYER_NAME, prayerName)
                putExtra(AdhanPlaybackService.EXTRA_SOUND_ID, soundId)
                putExtra(AdhanPlaybackService.EXTRA_CUSTOM_URI, customUri)
            }
            ContextCompat.startForegroundService(context, serviceIntent)
        } catch (e: Exception) {
            Log.w("SalahAlarmReceiver", "Foreground service restricted; relying on notification channel sound", e)
            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher_round)
                .setContentTitle("Adhan: $prayerName")
                .setContentText(body)
                .setSound(soundUri)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setContentIntent(pendingOpen)
                .setAutoCancel(true)
                .build()
            try {
                manager.notify(notifId, notification)
            } catch (sec: SecurityException) {
                Log.w("SalahAlarmReceiver", "POST_NOTIFICATIONS permission not granted", sec)
            }
        }
    }

    private fun postAzkarNotification(
        context: Context,
        title: String,
        body: String,
        notifId: Int
    ) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "azkar_reminders"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                context.getString(R.string.notification_channel_azkar_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_azkar_desc)
            }
            manager.createNotificationChannel(channel)
        }

        val openIntent = Intent(context, MainActivity::class.java)
        val pendingOpen = PendingIntent.getActivity(
            context, notifId, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingOpen)
            .setAutoCancel(true)
            .build()
        try {
            manager.notify(notifId, notification)
        } catch (sec: SecurityException) {
            Log.w("SalahAlarmReceiver", "POST_NOTIFICATIONS permission not granted for Azkar", sec)
        }
    }

    companion object {
        const val EXTRA_KIND = "kind"
        const val KIND_PRAYER = "prayer"
        const val KIND_AZKAR = "azkar"
        const val EXTRA_TITLE = "title"
        const val EXTRA_BODY = "body"
        const val EXTRA_SOUND_ID = "sound_id"
        const val EXTRA_CUSTOM_URI = "custom_uri"
        const val EXTRA_NOTIF_ID = "notif_id"
    }
}

class BootRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    SalahAlarmScheduler.rescheduleFromDataStore(context)
                    MimiReminderScheduler.rescheduleFromDataStore(context)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
