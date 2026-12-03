package com.example.domain

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.*

enum class PrayerName(val displayName: String, val arabicName: String) {
    FAJR("Fajr", "الفجر"),
    DHUHR("Dhuhr", "الظهر"),
    ASR("Asr", "العصر"),
    MAGHRIB("Maghrib", "المغرب"),
    ISHA("Isha", "العشاء")
}

enum class PrayerCalcMethod(
    val id: String,
    val label: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaFixedMinutesAfterMaghrib: Int? = null
) {
    EGYPT("EGYPT", "Egyptian General Authority of Survey", 19.5, 17.5),
    MWL("MWL", "Muslim World League", 18.0, 17.0),
    UMM_AL_QURA("UMM_AL_QURA", "Umm Al-Qura University, Makkah", 18.5, 0.0, 90),
    ISNA("ISNA", "Islamic Society of North America", 15.0, 15.0),
    KARACHI("KARACHI", "University of Islamic Sciences, Karachi", 18.0, 18.0);

    companion object {
        fun fromId(id: String): PrayerCalcMethod = entries.firstOrNull { it.id == id } ?: EGYPT
    }
}

data class PrayerCityPreset(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val timezoneOffsetHours: Double,
    val defaultMethod: PrayerCalcMethod = PrayerCalcMethod.EGYPT
)

val CURATED_PRAYER_CITIES = listOf(
    PrayerCityPreset("Alexandria, Egypt", 31.2001, 29.9187, 2.0, PrayerCalcMethod.EGYPT),
    PrayerCityPreset("Cairo, Egypt", 30.0444, 31.2357, 2.0, PrayerCalcMethod.EGYPT),
    PrayerCityPreset("Giza, Egypt", 30.0131, 31.2089, 2.0, PrayerCalcMethod.EGYPT),
    PrayerCityPreset("Mansoura, Egypt", 31.0409, 31.3785, 2.0, PrayerCalcMethod.EGYPT),
    PrayerCityPreset("Makkah, Saudi Arabia", 21.3891, 39.8579, 3.0, PrayerCalcMethod.UMM_AL_QURA),
    PrayerCityPreset("Madinah, Saudi Arabia", 24.5247, 39.5692, 3.0, PrayerCalcMethod.UMM_AL_QURA),
    PrayerCityPreset("Dubai, UAE", 25.2048, 55.2708, 4.0, PrayerCalcMethod.UMM_AL_QURA),
    PrayerCityPreset("Istanbul, Turkey", 41.0082, 28.9784, 3.0, PrayerCalcMethod.MWL),
    PrayerCityPreset("London, UK", 51.5074, -0.1278, 0.0, PrayerCalcMethod.MWL),
    PrayerCityPreset("New York, USA", 40.7128, -74.0060, -5.0, PrayerCalcMethod.ISNA)
)

data class DailyPrayerTimes(
    val date: LocalDate,
    val fajr: LocalTime,
    val sunrise: LocalTime,
    val dhuhr: LocalTime,
    val asr: LocalTime,
    val maghrib: LocalTime,
    val isha: LocalTime
) {
    fun timeFor(prayer: PrayerName): LocalTime = when (prayer) {
        PrayerName.FAJR -> fajr
        PrayerName.DHUHR -> dhuhr
        PrayerName.ASR -> asr
        PrayerName.MAGHRIB -> maghrib
        PrayerName.ISHA -> isha
    }
}

data class NextPrayerInfo(
    val prayer: PrayerName,
    val time: LocalTime,
    val isTomorrow: Boolean,
    val remainingMinutes: Long,
    val remainingSecondsPart: Long
) {
    fun formattedCountdown(): String {
        val h = remainingMinutes / 60
        val m = remainingMinutes % 60
        return if (h > 0) "${h}h ${m}m" else "${m}m ${remainingSecondsPart}s"
    }
}

object PrayerTimeCalculator {

    fun calculate(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        timezoneOffsetHours: Double,
        method: PrayerCalcMethod = PrayerCalcMethod.EGYPT,
        hanafiAsr: Boolean = false,
        fajrOffsetMin: Int = 0,
        dhuhrOffsetMin: Int = 0,
        asrOffsetMin: Int = 0,
        maghribOffsetMin: Int = 0,
        ishaOffsetMin: Int = 0
    ): DailyPrayerTimes {
        val jd = julianDate(date.year, date.monthValue, date.dayOfMonth) - longitude / (15.0 * 24.0)
        val (decl, eqTime) = sunPosition(jd)

        val dhuhrHours = fixHour(12.0 + timezoneOffsetHours - longitude / 15.0 - eqTime)
        val sunriseDiff = hourAngle(latitude, decl, 0.833)
        val sunriseHours = dhuhrHours - sunriseDiff
        val sunsetHours = dhuhrHours + sunriseDiff

        val fajrHours = dhuhrHours - hourAngle(latitude, decl, method.fajrAngle)
        val asrFactor = if (hanafiAsr) 2.0 else 1.0
        val asrAngleDeg = Math.toDegrees(atan(1.0 / (asrFactor + tan(Math.toRadians(abs(latitude - decl))))))
        val asrHours = dhuhrHours + sunAngleTime(latitude, decl, -asrAngleDeg)

        val maghribHours = sunsetHours
        val ishaHours = if (method.ishaFixedMinutesAfterMaghrib != null) {
            maghribHours + method.ishaFixedMinutesAfterMaghrib / 60.0
        } else {
            dhuhrHours + hourAngle(latitude, decl, method.ishaAngle)
        }

        return DailyPrayerTimes(
            date = date,
            fajr = hoursToLocalTime(fajrHours, fajrOffsetMin),
            sunrise = hoursToLocalTime(sunriseHours, 0),
            dhuhr = hoursToLocalTime(dhuhrHours, dhuhrOffsetMin),
            asr = hoursToLocalTime(asrHours, asrOffsetMin),
            maghrib = hoursToLocalTime(maghribHours, maghribOffsetMin),
            isha = hoursToLocalTime(ishaHours, ishaOffsetMin)
        )
    }

    fun nextPrayer(
        now: ZonedDateTime,
        todayTimes: DailyPrayerTimes,
        tomorrowTimes: DailyPrayerTimes
    ): NextPrayerInfo {
        val currentTime = now.toLocalTime()
        for (prayer in PrayerName.entries) {
            val target = todayTimes.timeFor(prayer)
            if (target.isAfter(currentTime)) {
                val secs = ChronoUnit.SECONDS.between(currentTime, target).coerceAtLeast(0)
                return NextPrayerInfo(
                    prayer = prayer,
                    time = target,
                    isTomorrow = false,
                    remainingMinutes = secs / 60,
                    remainingSecondsPart = secs % 60
                )
            }
        }
        val tomorrowFajr = tomorrowTimes.fajr
        val secsUntilMidnight = ChronoUnit.SECONDS.between(currentTime, LocalTime.MAX) + 1
        val secsTomorrow = ChronoUnit.SECONDS.between(LocalTime.MIN, tomorrowFajr)
        val totalSecs = (secsUntilMidnight + secsTomorrow).coerceAtLeast(0)
        return NextPrayerInfo(
            prayer = PrayerName.FAJR,
            time = tomorrowFajr,
            isTomorrow = true,
            remainingMinutes = totalSecs / 60,
            remainingSecondsPart = totalSecs % 60
        )
    }

    fun formatPrayerTime(time: LocalTime, use24Hour: Boolean): String {
        return if (use24Hour) {
            String.format("%02d:%02d", time.hour, time.minute)
        } else {
            val hour12 = when {
                time.hour == 0 -> 12
                time.hour > 12 -> time.hour - 12
                else -> time.hour
            }
            val amPm = if (time.hour < 12) "AM" else "PM"
            String.format("%d:%02d %s", hour12, time.minute, amPm)
        }
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = Math.toDegrees(atan2(cosDeg(e) * sinDeg(l), cosDeg(l))) / 15.0
        val eqTime = q / 15.0 - fixHour(ra)
        val decl = Math.toDegrees(asin(sinDeg(e) * sinDeg(l)))
        return decl to eqTime
    }

    private fun hourAngle(lat: Double, decl: Double, angleBelowHorizon: Double): Double {
        return sunAngleTime(lat, decl, angleBelowHorizon)
    }

    private fun sunAngleTime(lat: Double, decl: Double, angle: Double): Double {
        val numerator = -sinDeg(angle) - sinDeg(lat) * sinDeg(decl)
        val denominator = cosDeg(lat) * cosDeg(decl)
        val cosH = (numerator / denominator).coerceIn(-1.0, 1.0)
        return Math.toDegrees(acos(cosH)) / 15.0
    }

    private fun hoursToLocalTime(hours: Double, offsetMinutes: Int): LocalTime {
        val totalMinutes = ((fixHour(hours) * 60.0).roundToInt() + offsetMinutes).mod(24 * 60)
        return LocalTime.of(totalMinutes / 60, totalMinutes % 60)
    }

    private fun fixAngle(a: Double): Double = (a % 360.0 + 360.0) % 360.0
    private fun fixHour(h: Double): Double = (h % 24.0 + 24.0) % 24.0
    private fun sinDeg(d: Double): Double = sin(Math.toRadians(d))
    private fun cosDeg(d: Double): Double = cos(Math.toRadians(d))
}
