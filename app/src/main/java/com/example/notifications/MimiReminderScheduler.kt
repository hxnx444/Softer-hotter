package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.MimiPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

private val Context.mimiAlarmDataStore by preferencesDataStore(name = "mimi_alarm_prefs")

object MimiReminderScheduler {
    private val KEY_DAILY_ENABLED = booleanPreferencesKey("daily_features_enabled")
    private val KEY_GENTLE_ENABLED = booleanPreferencesKey("gentle_reminders_enabled")
    private val KEY_MORNING_HOUR = intPreferencesKey("morning_hour")
    private val KEY_MORNING_MIN = intPreferencesKey("morning_minute")
    private val KEY_EVENING_HOUR = intPreferencesKey("evening_hour")
    private val KEY_EVENING_MIN = intPreferencesKey("evening_minute")

    private const val REQ_MORNING = 4100
    private const val REQ_EVENING = 4101

    suspend fun saveAndSchedule(context: Context, prefs: MimiPreferences) = withContext(Dispatchers.IO) {
        context.mimiAlarmDataStore.edit { store ->
            store[KEY_DAILY_ENABLED] = prefs.dailyFeaturesEnabled
            store[KEY_GENTLE_ENABLED] = prefs.gentleRemindersEnabled
            store[KEY_MORNING_HOUR] = prefs.morningReminderHour.coerceIn(0, 23)
            store[KEY_MORNING_MIN] = prefs.morningReminderMinute.coerceIn(0, 59)
            store[KEY_EVENING_HOUR] = prefs.eveningReminderHour.coerceIn(0, 23)
            store[KEY_EVENING_MIN] = prefs.eveningReminderMinute.coerceIn(0, 59)
        }
        scheduleForPreferences(context, prefs)
    }

    suspend fun rescheduleFromDataStore(context: Context) = withContext(Dispatchers.IO) {
        val store = context.mimiAlarmDataStore.data.first()
        val prefs = MimiPreferences(
            dailyFeaturesEnabled = store[KEY_DAILY_ENABLED] ?: true,
            gentleRemindersEnabled = store[KEY_GENTLE_ENABLED] ?: false,
            morningReminderHour = store[KEY_MORNING_HOUR] ?: 8,
            morningReminderMinute = store[KEY_MORNING_MIN] ?: 30,
            eveningReminderHour = store[KEY_EVENING_HOUR] ?: 21,
            eveningReminderMinute = store[KEY_EVENING_MIN] ?: 0
        )
        scheduleForPreferences(context, prefs)
    }

    fun scheduleForPreferences(context: Context, prefs: MimiPreferences) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val active = prefs.dailyFeaturesEnabled && prefs.gentleRemindersEnabled

        scheduleSingleReminder(
            context = context,
            alarmManager = alarmManager,
            enabled = active,
            requestCode = REQ_MORNING,
            hour = prefs.morningReminderHour.coerceIn(0, 23),
            minute = prefs.morningReminderMinute.coerceIn(0, 59),
            title = "Good morning from Mimi",
            body = "Ready to set your gentle intention or peek at today's plan?"
        )

        scheduleSingleReminder(
            context = context,
            alarmManager = alarmManager,
            enabled = active,
            requestCode = REQ_EVENING,
            hour = prefs.eveningReminderHour.coerceIn(0, 23),
            minute = prefs.eveningReminderMinute.coerceIn(0, 59),
            title = "Evening wind-down with Mimi",
            body = "Take one calm minute to reflect on what felt good today."
        )
    }

    private fun scheduleSingleReminder(
        context: Context,
        alarmManager: AlarmManager,
        enabled: Boolean,
        requestCode: Int,
        hour: Int,
        minute: Int,
        title: String,
        body: String
    ) {
        val intent = Intent(context, MimiReminderReceiver::class.java).apply {
            putExtra(MimiReminderReceiver.EXTRA_TITLE, title)
            putExtra(MimiReminderReceiver.EXTRA_BODY, body)
            putExtra(MimiReminderReceiver.EXTRA_NOTIF_ID, requestCode)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (!enabled) {
            alarmManager.cancel(pending)
            return
        }

        val now = LocalDateTime.now()
        val today = LocalDate.now()
        val targetToday = LocalDateTime.of(today, LocalTime.of(hour, minute))
        val target = if (targetToday.isAfter(now)) targetToday else targetToday.plusDays(1)
        val triggerMillis = target.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        try {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
            }
        } catch (sec: SecurityException) {
            Log.w("MimiReminderScheduler", "Exact alarm permission denied; using inexact alarm", sec)
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
        }
    }
}
