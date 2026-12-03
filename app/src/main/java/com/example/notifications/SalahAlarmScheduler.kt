package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.PrayerCalcMethod
import com.example.domain.PrayerName
import com.example.domain.PrayerTimeCalculator
import com.example.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

private val Context.salahPrefsDataStore by preferencesDataStore(name = "salah_alarm_prefs")

object SalahAlarmScheduler {
    private val KEY_LOCATION_NAME = stringPreferencesKey("location_name")
    private val KEY_LAT = doublePreferencesKey("lat")
    private val KEY_LON = doublePreferencesKey("lon")
    private val KEY_TZ = doublePreferencesKey("tz")
    private val KEY_METHOD = stringPreferencesKey("method")
    private val KEY_ASR = stringPreferencesKey("asr")
    private val KEY_FAJR_OFFSET = intPreferencesKey("offset_fajr")
    private val KEY_DHUHR_OFFSET = intPreferencesKey("offset_dhuhr")
    private val KEY_ASR_OFFSET = intPreferencesKey("offset_asr")
    private val KEY_MAGHRIB_OFFSET = intPreferencesKey("offset_maghrib")
    private val KEY_ISHA_OFFSET = intPreferencesKey("offset_isha")
    private val KEY_SOUND = stringPreferencesKey("sound")
    private val KEY_CUSTOM_URI = stringPreferencesKey("custom_uri")
    private val KEY_FAJR = booleanPreferencesKey("notify_fajr")
    private val KEY_DHUHR = booleanPreferencesKey("notify_dhuhr")
    private val KEY_ASR_N = booleanPreferencesKey("notify_asr")
    private val KEY_MAGHRIB = booleanPreferencesKey("notify_maghrib")
    private val KEY_ISHA = booleanPreferencesKey("notify_isha")
    private val KEY_MORNING_AZKAR = booleanPreferencesKey("notify_morning_azkar")
    private val KEY_EVENING_AZKAR = booleanPreferencesKey("notify_evening_azkar")

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    suspend fun saveAndSchedule(context: Context, profile: UserProfile) = withContext(Dispatchers.IO) {
        context.salahPrefsDataStore.edit { prefs ->
            prefs[KEY_LOCATION_NAME] = profile.locationName
            prefs[KEY_LAT] = profile.latitude
            prefs[KEY_LON] = profile.longitude
            prefs[KEY_TZ] = profile.timezoneOffsetHours
            prefs[KEY_METHOD] = profile.calcMethod
            prefs[KEY_ASR] = profile.asrMethod
            prefs[KEY_FAJR_OFFSET] = profile.fajrOffsetMin
            prefs[KEY_DHUHR_OFFSET] = profile.dhuhrOffsetMin
            prefs[KEY_ASR_OFFSET] = profile.asrOffsetMin
            prefs[KEY_MAGHRIB_OFFSET] = profile.maghribOffsetMin
            prefs[KEY_ISHA_OFFSET] = profile.ishaOffsetMin
            prefs[KEY_SOUND] = profile.adhanSound
            prefs[KEY_CUSTOM_URI] = profile.customAdhanUri
            prefs[KEY_FAJR] = profile.notifyFajr
            prefs[KEY_DHUHR] = profile.notifyDhuhr
            prefs[KEY_ASR_N] = profile.notifyAsr
            prefs[KEY_MAGHRIB] = profile.notifyMaghrib
            prefs[KEY_ISHA] = profile.notifyIsha
            prefs[KEY_MORNING_AZKAR] = profile.notifyMorningAzkar
            prefs[KEY_EVENING_AZKAR] = profile.notifyEveningAzkar
        }
        scheduleForProfile(context, profile)
    }

    suspend fun rescheduleFromDataStore(context: Context) = withContext(Dispatchers.IO) {
        val prefs = context.salahPrefsDataStore.data.first()
        val profile = UserProfile(
            locationName = prefs[KEY_LOCATION_NAME] ?: "Alexandria, Egypt",
            latitude = prefs[KEY_LAT] ?: 31.2001,
            longitude = prefs[KEY_LON] ?: 29.9187,
            timezoneOffsetHours = prefs[KEY_TZ] ?: 2.0,
            calcMethod = prefs[KEY_METHOD] ?: "EGYPT",
            asrMethod = prefs[KEY_ASR] ?: "SHAFI",
            fajrOffsetMin = prefs[KEY_FAJR_OFFSET] ?: 0,
            dhuhrOffsetMin = prefs[KEY_DHUHR_OFFSET] ?: 0,
            asrOffsetMin = prefs[KEY_ASR_OFFSET] ?: 0,
            maghribOffsetMin = prefs[KEY_MAGHRIB_OFFSET] ?: 0,
            ishaOffsetMin = prefs[KEY_ISHA_OFFSET] ?: 0,
            adhanSound = prefs[KEY_SOUND] ?: "adhan_makkah",
            customAdhanUri = prefs[KEY_CUSTOM_URI] ?: "",
            notifyFajr = prefs[KEY_FAJR] ?: true,
            notifyDhuhr = prefs[KEY_DHUHR] ?: true,
            notifyAsr = prefs[KEY_ASR_N] ?: true,
            notifyMaghrib = prefs[KEY_MAGHRIB] ?: true,
            notifyIsha = prefs[KEY_ISHA] ?: true,
            notifyMorningAzkar = prefs[KEY_MORNING_AZKAR] ?: true,
            notifyEveningAzkar = prefs[KEY_EVENING_AZKAR] ?: true
        )
        scheduleForProfile(context, profile)
    }

    fun scheduleForProfile(context: Context, profile: UserProfile) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val today = LocalDate.now()
        val tomorrow = today.plusDays(1)
        val method = PrayerCalcMethod.fromId(profile.calcMethod)
        val hanafi = profile.asrMethod == "HANAFI"

        val todayTimes = PrayerTimeCalculator.calculate(
            today, profile.latitude, profile.longitude, profile.timezoneOffsetHours, method, hanafi,
            profile.fajrOffsetMin, profile.dhuhrOffsetMin, profile.asrOffsetMin, profile.maghribOffsetMin, profile.ishaOffsetMin
        )
        val tomorrowTimes = PrayerTimeCalculator.calculate(
            tomorrow, profile.latitude, profile.longitude, profile.timezoneOffsetHours, method, hanafi,
            profile.fajrOffsetMin, profile.dhuhrOffsetMin, profile.asrOffsetMin, profile.maghribOffsetMin, profile.ishaOffsetMin
        )

        val now = LocalDateTime.now()
        val prayerToggles = mapOf(
            PrayerName.FAJR to profile.notifyFajr,
            PrayerName.DHUHR to profile.notifyDhuhr,
            PrayerName.ASR to profile.notifyAsr,
            PrayerName.MAGHRIB to profile.notifyMaghrib,
            PrayerName.ISHA to profile.notifyIsha
        )

        PrayerName.entries.forEachIndexed { idx, prayer ->
            val enabled = prayerToggles[prayer] ?: false
            val requestCode = 3000 + idx
            val intent = Intent(context, SalahAlarmReceiver::class.java).apply {
                putExtra(SalahAlarmReceiver.EXTRA_KIND, SalahAlarmReceiver.KIND_PRAYER)
                putExtra(SalahAlarmReceiver.EXTRA_TITLE, prayer.displayName)
                putExtra(SalahAlarmReceiver.EXTRA_BODY, "It is time for ${prayer.displayName} (${profile.locationName}).")
                putExtra(SalahAlarmReceiver.EXTRA_SOUND_ID, profile.adhanSound)
                putExtra(SalahAlarmReceiver.EXTRA_CUSTOM_URI, profile.customAdhanUri)
                putExtra(SalahAlarmReceiver.EXTRA_NOTIF_ID, requestCode)
            }
            val pending = PendingIntent.getBroadcast(
                context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            if (!enabled) {
                alarmManager.cancel(pending)
                return@forEachIndexed
            }

            val todayTarget = LocalDateTime.of(today, todayTimes.timeFor(prayer))
            val targetDateTime = if (todayTarget.isAfter(now)) todayTarget else LocalDateTime.of(tomorrow, tomorrowTimes.timeFor(prayer))
            val triggerMillis = targetDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

            scheduleAlarmCompat(context, alarmManager, triggerMillis, pending)
        }

        // Morning & Evening Azkar reminders
        scheduleAzkarAlarm(
            context, alarmManager,
            enabled = profile.notifyMorningAzkar,
            requestCode = 3100,
            targetTime = todayTimes.fajr.plusMinutes(25),
            tomorrowTime = tomorrowTimes.fajr.plusMinutes(25),
            title = "Morning Azkar",
            body = "Take a calm moment for your Morning Azkar."
        )
        scheduleAzkarAlarm(
            context, alarmManager,
            enabled = profile.notifyEveningAzkar,
            requestCode = 3101,
            targetTime = todayTimes.asr.plusMinutes(25),
            tomorrowTime = tomorrowTimes.asr.plusMinutes(25),
            title = "Evening Azkar",
            body = "Gentle reminder for your Evening Azkar."
        )
    }

    private fun scheduleAzkarAlarm(
        context: Context,
        alarmManager: AlarmManager,
        enabled: Boolean,
        requestCode: Int,
        targetTime: LocalTime,
        tomorrowTime: LocalTime,
        title: String,
        body: String
    ) {
        val intent = Intent(context, SalahAlarmReceiver::class.java).apply {
            putExtra(SalahAlarmReceiver.EXTRA_KIND, SalahAlarmReceiver.KIND_AZKAR)
            putExtra(SalahAlarmReceiver.EXTRA_TITLE, title)
            putExtra(SalahAlarmReceiver.EXTRA_BODY, body)
            putExtra(SalahAlarmReceiver.EXTRA_NOTIF_ID, requestCode)
        }
        val pending = PendingIntent.getBroadcast(
            context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (!enabled) {
            alarmManager.cancel(pending)
            return
        }
        val now = LocalDateTime.now()
        val today = LocalDate.now()
        val todayDt = LocalDateTime.of(today, targetTime)
        val dt = if (todayDt.isAfter(now)) todayDt else LocalDateTime.of(today.plusDays(1), tomorrowTime)
        scheduleAlarmCompat(context, alarmManager, dt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), pending)
    }

    private fun scheduleAlarmCompat(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pending: PendingIntent
    ) {
        try {
            if (canScheduleExactAlarms(context)) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        } catch (e: SecurityException) {
            Log.w("SalahAlarmScheduler", "Exact alarm permission not granted; falling back to inexact alarm", e)
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        }
    }
}
