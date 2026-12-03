package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Hannah",
    val bio: String = "Soft, consistent, growing every day.",
    val challengeName: String = "75-Day Soft & Hotter Challenge",
    val challengeStartDate: String = "2026-12-02",
    val challengeEndDate: String = "2027-02-14",
    val challengeDurationDays: Int = 75,
    val currentChapterId: String = "chapter_foundation_era",
    val locationName: String = "Alexandria, Egypt",
    val latitude: Double = 31.2001,
    val longitude: Double = 29.9187,
    val timezoneOffsetHours: Double = 2.0,
    val calcMethod: String = "EGYPT",
    val asrMethod: String = "SHAFI",
    val fajrOffsetMin: Int = 0,
    val dhuhrOffsetMin: Int = 0,
    val asrOffsetMin: Int = 0,
    val maghribOffsetMin: Int = 0,
    val ishaOffsetMin: Int = 0,
    val adhanSound: String = "adhan_makkah",
    val customAdhanUri: String = "",
    val notifyFajr: Boolean = true,
    val notifyDhuhr: Boolean = true,
    val notifyAsr: Boolean = true,
    val notifyMaghrib: Boolean = true,
    val notifyIsha: Boolean = true,
    val notifyMorningAzkar: Boolean = true,
    val notifyEveningAzkar: Boolean = true,
    val themeMode: String = "LIGHT",
    val use24HourTime: Boolean = false,
    val studyHoursPerDay: Double = 1.0,
    val studyDaysPerWeek: Int = 6,
    val mimiTone: String = "GENTLE",
    val initialized: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Habit(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "Health",
    val frequency: String = "Daily",
    val reminderTime: String = "",
    val sortOrder: Int = 0,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HabitLog(
    @DocumentId val id: String = "",
    val date: String = "",
    val habitId: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class WorkoutExercise(
    val id: String = "",
    val name: String = "",
    val sets: Int = 3,
    val reps: String = "12 reps",
    val notes: String = ""
)

@Keep
@IgnoreExtraProperties
data class WorkoutRoutine(
    @DocumentId val id: String = "",
    val code: String = "",
    val title: String = "",
    val focus: String = "",
    val durationMinutes: Int = 30,
    val notes: String = "",
    val exercisesJson: String = "[]",
    val sortOrder: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkoutScheduleDay(
    @DocumentId val id: String = "",
    val dayOfWeek: Int = 1, // 1=Mon..7=Sun
    val routineId: String = "",
    val label: String = "Rest Day",
    val restDay: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkoutLog(
    @DocumentId val id: String = "",
    val date: String = "",
    val routineId: String = "",
    val routineTitle: String = "",
    val durationMinutes: Int = 30,
    val energyLevel: String = "Medium",
    val notes: String = "",
    val completed: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SelfCareItem(
    @DocumentId val id: String = "",
    val subsection: String = "SKINCARE", // SKINCARE, HAIR_CARE, BODY_CARE
    val itemType: String = "ROUTINE_TASK", // ROUTINE_TASK, PRODUCT, OBSERVATION
    val period: String = "Morning", // Morning, Evening, Weekly, Wash Day, Shower, Product, Observation
    val title: String = "",
    val instructions: String = "",
    val frequency: String = "Daily",
    val notes: String = "",
    val sortOrder: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SelfCareLog(
    @DocumentId val id: String = "",
    val date: String = "",
    val itemId: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SalahLog(
    @DocumentId val id: String = "",
    val date: String = "",
    val fajr: Boolean = false,
    val dhuhr: Boolean = false,
    val asr: Boolean = false,
    val maghrib: Boolean = false,
    val isha: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun completedCount(): Int = listOf(fajr, dhuhr, asr, maghrib, isha).count { it }
}

@Keep
@IgnoreExtraProperties
data class AzkarLog(
    @DocumentId val id: String = "",
    val date: String = "",
    val category: String = "MORNING",
    val zikrId: String = "",
    val currentCount: Int = 0,
    val targetCount: Int = 1,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlannerTask(
    @DocumentId val id: String = "",
    val weekStartDate: String = "",
    val dayIndex: Int = 0, // 0=Mon..6=Sun
    val title: String = "",
    val completed: Boolean = false,
    val priority: Boolean = false,
    val source: String = "manual",
    val sortOrder: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WeekNote(
    @DocumentId val id: String = "",
    val weekStartDate: String = "",
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuranProgress(
    @DocumentId val id: String = "",
    val dailyPagesGoal: Int = 4,
    val pagesReadToday: Int = 0,
    val totalPagesRead: Int = 0,
    val currentSurah: String = "Al-Fatihah",
    val currentAyah: Int = 1,
    val currentJuz: Int = 1,
    val lastReadDate: String = "",
    val completedDaysCount: Int = 0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectivePagesToday(todayStr: String): Int =
        if (lastReadDate == todayStr) pagesReadToday else 0
}

