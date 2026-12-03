package com.example

import com.example.domain.ChallengeStatsCalculator
import com.example.domain.MimiContextBuilder
import com.example.domain.PrayerCalcMethod
import com.example.domain.PrayerName
import com.example.domain.PrayerTimeCalculator
import com.example.domain.SeedDefaults
import com.example.model.*
import com.example.ui.viewmodel.SoftHotterAppData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

class DomainLogicTest {

    @Test
    fun `alexandria prayer times follow chronological solar order and respect offsets`() {
        val date = LocalDate.of(2026, 12, 2)
        val base = PrayerTimeCalculator.calculate(
            date = date,
            latitude = 31.2001,
            longitude = 29.9187,
            timezoneOffsetHours = 2.0,
            method = PrayerCalcMethod.EGYPT
        )

        assertTrue(base.fajr.isBefore(base.sunrise))
        assertTrue(base.sunrise.isBefore(base.dhuhr))
        assertTrue(base.dhuhr.isBefore(base.asr))
        assertTrue(base.asr.isBefore(base.maghrib))
        assertTrue(base.maghrib.isBefore(base.isha))

        val adjusted = PrayerTimeCalculator.calculate(
            date = date,
            latitude = 31.2001,
            longitude = 29.9187,
            timezoneOffsetHours = 2.0,
            method = PrayerCalcMethod.EGYPT,
            fajrOffsetMin = 5,
            maghribOffsetMin = -3
        )
        assertEquals(base.fajr.plusMinutes(5), adjusted.fajr)
        assertEquals(base.maghrib.minusMinutes(3), adjusted.maghrib)
    }

    @Test
    fun `next prayer rolls over to tomorrow fajr after isha and formats time cleanly`() {
        val date = LocalDate.of(2026, 12, 2)
        val todayTimes = PrayerTimeCalculator.calculate(date, 31.2001, 29.9187, 2.0)
        val tomorrowTimes = PrayerTimeCalculator.calculate(date.plusDays(1), 31.2001, 29.9187, 2.0)

        val lateNight = ZonedDateTime.of(date, LocalTime.of(23, 30), ZoneId.of("Africa/Cairo"))
        val next = PrayerTimeCalculator.nextPrayer(lateNight, todayTimes, tomorrowTimes)
        assertEquals(PrayerName.FAJR, next.prayer)
        assertTrue(next.isTomorrow)
        assertTrue(next.remainingMinutes > 0)

        assertEquals("1:05 PM", PrayerTimeCalculator.formatPrayerTime(LocalTime.of(13, 5), use24Hour = false))
        assertEquals("13:05", PrayerTimeCalculator.formatPrayerTime(LocalTime.of(13, 5), use24Hour = true))
        assertEquals("12:00 AM", PrayerTimeCalculator.formatPrayerTime(LocalTime.MIDNIGHT, use24Hour = false))
    }

    @Test
    fun `challenge progress and streaks calculate accurately without punitive resets`() {
        val start = LocalDate.of(2026, 12, 2)
        val today = start.plusDays(9) // Day 10
        val profile = UserProfile(
            challengeStartDate = start.toString(),
            challengeEndDate = start.plusDays(74).toString()
        )
        val habitLogs = listOf(
            HabitLog(id = "1", date = today.toString(), habitId = "h1", completed = true),
            HabitLog(id = "2", date = today.minusDays(1).toString(), habitId = "h1", completed = true),
            HabitLog(id = "3", date = today.minusDays(2).toString(), habitId = "h1", completed = true),
            HabitLog(id = "4", date = today.minusDays(5).toString(), habitId = "h1", completed = true) // gap before streak
        )
        val studyLogs = listOf(
            StudyLog(id = "s1", date = today.minusDays(4).toString(), topicTitle = "Math", hours = 1.0)
        )

        val progress = ChallengeStatsCalculator.calculateChallengeProgress(
            profile = profile,
            today = today,
            habitLogs = habitLogs,
            workoutLogs = emptyList(),
            salahLogs = emptyList(),
            selfCareLogs = emptyList(),
            studyLogs = studyLogs,
            journalEntries = emptyList()
        )
        assertEquals(75, progress.totalDays)
        assertEquals(10, progress.currentDay)
        assertEquals(65, progress.daysRemaining)
        assertEquals(5, progress.activeRecordedDays)
        assertFalse(progress.isCompletedWindow)

        val streak = ChallengeStatsCalculator.calculateHabitStreak("h1", habitLogs, today)
        assertEquals(3, streak)
    }

    @Test
    fun `evaluate achievements unlocks milestones from saved logs`() {
        val start = LocalDate.of(2026, 12, 2)
        val summary = ChallengeStatsCalculator.calculateChallengeProgress(
            profile = UserProfile(challengeStartDate = start.toString(), challengeEndDate = start.plusDays(74).toString()),
            today = start.plusDays(10),
            habitLogs = (0..6).map { HabitLog(id = "hl$it", date = start.plusDays(it.toLong()).toString(), habitId = "h1", completed = true) },
            workoutLogs = emptyList(),
            salahLogs = emptyList(),
            selfCareLogs = emptyList(),
            studyLogs = emptyList(),
            journalEntries = listOf(JournalEntry(id = "j1", date = start.toString(), title = "First"))
        )

        val achievements = ChallengeStatsCalculator.evaluateAchievements(
            challengeSummary = summary,
            habitLogs = (0..6).map { HabitLog(id = "hl$it", date = start.plusDays(it.toLong()).toString(), habitId = "h1", completed = true) },
            workoutLogs = emptyList(),
            salahLogs = emptyList(),
            libraryItems = emptyList(),
            portfolioProjects = listOf(PortfolioProject(id = "p1", name = "RAG", stage = "COMPLETED")),
            auraItems = emptyList(),
            journalEntries = listOf(JournalEntry(id = "j1", date = start.toString(), title = "First"))
        ).associateBy { it.badgeKey }

        assertTrue(achievements["first_journal"]!!.unlocked)
        assertTrue(achievements["seven_consistent_days"]!!.unlocked)
        assertTrue(achievements["ai_project_completed"]!!.unlocked)
        assertFalse(achievements["completed_75_challenge"]!!.unlocked)
    }

    @Test
    fun `mimi context builder enforces privacy toggles and includes approved memories`() {
        val today = LocalDate.of(2026, 12, 2)
        val data = SoftHotterAppData(
            profile = UserProfile(displayName = "Hannah", studyHoursPerDay = 1.5, studyDaysPerWeek = 6),
            habits = listOf(Habit(id = "h1", title = "Secret Habit Name", active = true)),
            studyTopics = listOf(StudyTopic(id = "st1", stageTitle = "Stage 4", title = "Transformers", completed = false)),
            journalEntries = listOf(JournalEntry(id = "j1", date = today.toString(), title = "Private Diary Secret", content = "Hidden diary text")),
            mimiCheckIns = listOf(MimiCheckIn(date = today.toString(), mood = "Calm", energy = "Medium", dailyIntention = "Stay grounded")),
            mimiMemories = listOf(
                MimiMemory(id = "m1", category = "PREFERENCE", content = "Studies best after Fajr", approved = true),
                MimiMemory(id = "m2", category = "GOAL", content = "Unapproved draft memory", approved = false)
            )
        )
        val prefs = MimiPreferences(
            allowHabits = false,
            allowJournal = false,
            allowStudy = true
        )

        val summary = MimiContextBuilder.buildContextSummary(
            data = data,
            prefs = prefs,
            today = today,
            now = ZonedDateTime.of(today, LocalTime.of(10, 0), ZoneId.of("Africa/Cairo"))
        )

        assertFalse(summary.contains("Secret Habit Name"))
        assertFalse(summary.contains("Private Diary Secret"))
        assertFalse(summary.contains("Unapproved draft memory"))
        assertTrue(summary.contains("Transformers"))
        assertTrue(summary.contains("Studies best after Fajr"))
        assertTrue(summary.contains("Stay grounded"))
        assertTrue(summary.contains("Context Access Paused by User"))
    }

    @Test
    fun `mimi context builder weekly stats summary counts real saved records`() {
        val today = LocalDate.of(2026, 12, 2)
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val data = SoftHotterAppData(
            habitLogs = listOf(
                HabitLog(id = "1", date = monday.toString(), habitId = "h1", completed = true),
                HabitLog(id = "2", date = today.toString(), habitId = "h1", completed = true)
            ),
            workoutLogs = listOf(WorkoutLog(id = "w1", date = today.toString(), routineTitle = "Upper Body", completed = true)),
            studyLogs = listOf(StudyLog(id = "s1", date = today.toString(), topicTitle = "PyTorch", hours = 2.0)),
            plannerTasks = listOf(
                PlannerTask(id = "p1", weekStartDate = monday.toString(), dayIndex = 0, title = "Task A", completed = true),
                PlannerTask(id = "p2", weekStartDate = monday.toString(), dayIndex = 1, title = "Task B", completed = false)
            )
        )

        val stats = MimiContextBuilder.buildWeeklyStatsSummary(data, today)
        assertTrue(stats.contains("2 check-offs"))
        assertTrue(stats.contains("1 sessions"))
        assertTrue(stats.contains("2.0 hours logged"))
        assertTrue(stats.contains("1 / 2 tasks completed"))
    }
}
