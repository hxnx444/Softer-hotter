package com.example.domain

import com.example.model.*
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class ChallengeProgressSummary(
    val challengeName: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val totalDays: Int,
    val currentDay: Int,
    val daysRemaining: Int,
    val elapsedProgressPercent: Int,
    val activeRecordedDays: Int,
    val isCompletedWindow: Boolean
)

data class DayActivitySummary(
    val date: LocalDate,
    val completedHabits: List<Habit>,
    val incompleteHabits: List<Habit>,
    val workoutLogs: List<WorkoutLog>,
    val salahLog: SalahLog?,
    val completedSelfCareCount: Int,
    val totalSelfCareTasks: Int,
    val studyHours: Double,
    val studyTopics: List<String>,
    val journalCount: Int,
    val mood: String?,
    val energy: String?,
    val notes: String?,
    val dailyCompletionPercent: Int
)

object ChallengeStatsCalculator {

    fun calculateChallengeProgress(
        profile: UserProfile,
        today: LocalDate,
        habitLogs: List<HabitLog>,
        workoutLogs: List<WorkoutLog>,
        salahLogs: List<SalahLog>,
        selfCareLogs: List<SelfCareLog>,
        studyLogs: List<StudyLog>,
        journalEntries: List<JournalEntry>
    ): ChallengeProgressSummary {
        val start = runCatching { LocalDate.parse(profile.challengeStartDate) }.getOrElse { LocalDate.of(2026, 12, 2) }
        val end = runCatching { LocalDate.parse(profile.challengeEndDate) }.getOrElse { start.plusDays(74) }
        val totalDays = (ChronoUnit.DAYS.between(start, end).toInt() + 1).coerceAtLeast(1)

        val currentDay = when {
            today.isBefore(start) -> 0
            today.isAfter(end) -> totalDays
            else -> ChronoUnit.DAYS.between(start, today).toInt() + 1
        }
        val daysRemaining = when {
            today.isBefore(start) -> totalDays
            today.isAfter(end) -> 0
            else -> ChronoUnit.DAYS.between(today, end).toInt()
        }

        val activeDates = buildSet {
            habitLogs.filter { it.completed }.forEach { add(it.date) }
            workoutLogs.filter { it.completed }.forEach { add(it.date) }
            salahLogs.filter { it.completedCount() > 0 }.forEach { add(it.date) }
            selfCareLogs.filter { it.completed }.forEach { add(it.date) }
            studyLogs.filter { it.hours > 0.0 }.forEach { add(it.date) }
            journalEntries.forEach { add(it.date) }
        }.count { dateStr ->
            val d = runCatching { LocalDate.parse(dateStr) }.getOrNull()
            d != null && !d.isBefore(start) && !d.isAfter(end)
        }

        // Real recorded consistency progress across challenge duration (non-punitive)
        val pct = ((activeDates.toFloat() / totalDays.toFloat()) * 100f).toInt().coerceIn(0, 100)

        return ChallengeProgressSummary(
            challengeName = profile.challengeName.ifBlank { "75-Day Soft & Hotter Challenge" },
            startDate = start,
            endDate = end,
            totalDays = totalDays,
            currentDay = currentDay,
            daysRemaining = daysRemaining,
            elapsedProgressPercent = pct,
            activeRecordedDays = activeDates,
            isCompletedWindow = !today.isBefore(end)
        )
    }

    fun calculateHabitStreak(habitId: String, habitLogs: List<HabitLog>, today: LocalDate): Int {
        val completedDates = habitLogs
            .filter { it.habitId == habitId && it.completed }
            .mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
            .toSet()

        if (completedDates.isEmpty()) return 0
        var cursor = if (completedDates.contains(today)) today else today.minusDays(1)
        var streak = 0
        while (completedDates.contains(cursor)) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun summarizeDate(
        date: LocalDate,
        habits: List<Habit>,
        habitLogs: List<HabitLog>,
        workoutLogs: List<WorkoutLog>,
        salahLogs: List<SalahLog>,
        selfCareItems: List<SelfCareItem>,
        selfCareLogs: List<SelfCareLog>,
        studyLogs: List<StudyLog>,
        journalEntries: List<JournalEntry>,
        checkIns: List<MimiCheckIn>
    ): DayActivitySummary {
        val dateStr = date.toString()
        val activeHabits = habits.filter { it.active }
        val completedHabitIds = habitLogs.filter { it.date == dateStr && it.completed }.map { it.habitId }.toSet()
        val completedHabits = activeHabits.filter { it.id in completedHabitIds }
        val incompleteHabits = activeHabits.filter { it.id !in completedHabitIds }

        val dayWorkouts = workoutLogs.filter { it.date == dateStr && it.completed }
        val daySalah = salahLogs.firstOrNull { it.date == dateStr }

        val routineItems = selfCareItems.filter { it.itemType == "ROUTINE_TASK" }
        val completedSelfCareIds = selfCareLogs.filter { it.date == dateStr && it.completed }.map { it.itemId }.toSet()
        val completedSelfCare = routineItems.count { it.id in completedSelfCareIds }

        val dayStudy = studyLogs.filter { it.date == dateStr }
        val studyHours = dayStudy.sumOf { it.hours }
        val dayJournals = journalEntries.filter { it.date == dateStr }
        val checkIn = checkIns.firstOrNull { it.date == dateStr }

        val pillars = mutableListOf<Float>()
        if (activeHabits.isNotEmpty()) {
            pillars.add(completedHabits.size.toFloat() / activeHabits.size.toFloat())
        }
        if (daySalah != null) {
            pillars.add(daySalah.completedCount().toFloat() / 5f)
        } else {
            pillars.add(0f)
        }
        if (routineItems.isNotEmpty()) {
            pillars.add(completedSelfCare.toFloat() / routineItems.size.toFloat())
        }
        if (dayWorkouts.isNotEmpty()) pillars.add(1f)
        if (studyHours > 0.0) pillars.add(1f)
        if (dayJournals.isNotEmpty()) pillars.add(1f)

        val avgPct = if (pillars.isEmpty()) 0 else ((pillars.sum() / pillars.size) * 100f).toInt().coerceIn(0, 100)

        return DayActivitySummary(
            date = date,
            completedHabits = completedHabits,
            incompleteHabits = incompleteHabits,
            workoutLogs = dayWorkouts,
            salahLog = daySalah,
            completedSelfCareCount = completedSelfCare,
            totalSelfCareTasks = routineItems.size,
            studyHours = studyHours,
            studyTopics = dayStudy.map { it.topicTitle }.distinct(),
            journalCount = dayJournals.size,
            mood = checkIn?.mood ?: dayJournals.firstOrNull()?.mood,
            energy = checkIn?.energy,
            notes = checkIn?.notes?.takeIf { it.isNotBlank() } ?: dayJournals.firstOrNull()?.highlights?.takeIf { it.isNotBlank() },
            dailyCompletionPercent = avgPct
        )
    }

    data class AchievementCandidate(
        val badgeKey: String,
        val title: String,
        val description: String,
        val category: String,
        val unlocked: Boolean
    )

    fun evaluateAchievements(
        challengeSummary: ChallengeProgressSummary,
        habitLogs: List<HabitLog>,
        workoutLogs: List<WorkoutLog>,
        salahLogs: List<SalahLog>,
        libraryItems: List<LibraryItem>,
        portfolioProjects: List<PortfolioProject>,
        auraItems: List<AuraItem>,
        journalEntries: List<JournalEntry>
    ): List<AchievementCandidate> {
        val activeHabitDays = habitLogs.filter { it.completed }.map { it.date }.distinct().size
        val completedWorkouts = workoutLogs.count { it.completed }
        val prayerDays = salahLogs.count { it.completedCount() >= 5 }
        val finishedBooks = libraryItems.count { it.kind == "BOOK" && it.status == "FINISHED" }
        val completedProjects = portfolioProjects.count { it.stage == "COMPLETED" }
        val validatedAura = auraItems.count { it.section == "PRODUCT" && it.validationStage == "VALIDATED" }
        val journalCount = journalEntries.size

        return listOf(
            AchievementCandidate(
                badgeKey = "first_journal",
                title = "Soft Beginnings",
                description = "Wrote your first personal journal entry.",
                category = "Journaling",
                unlocked = journalCount >= 1
            ),
            AchievementCandidate(
                badgeKey = "seven_consistent_days",
                title = "First Seven Consistent Days",
                description = "Logged habits across 7 distinct days without perfection pressure.",
                category = "Consistency",
                unlocked = activeHabitDays >= 7 || challengeSummary.activeRecordedDays >= 7
            ),
            AchievementCandidate(
                badgeKey = "prayer_routine",
                title = "Anchored in Salah",
                description = "Completed all 5 daily prayers on at least 7 recorded days.",
                category = "Faith",
                unlocked = prayerDays >= 7
            ),
            AchievementCandidate(
                badgeKey = "workout_month",
                title = "Gentle Strength Month",
                description = "Completed 12 workout sessions with steady recovery.",
                category = "Workout",
                unlocked = completedWorkouts >= 12
            ),
            AchievementCandidate(
                badgeKey = "finished_book",
                title = "Finished a Book",
                description = "Completed a book in your Personal Library.",
                category = "Library",
                unlocked = finishedBooks >= 1
            ),
            AchievementCandidate(
                badgeKey = "ai_project_completed",
                title = "AI Builder Milestone",
                description = "Brought an AI Studio portfolio project to Completed stage.",
                category = "AI Studio",
                unlocked = completedProjects >= 1
            ),
            AchievementCandidate(
                badgeKey = "aura_product_published",
                title = "AURA Validated Product",
                description = "Validated a digital product in AURA Business Lab.",
                category = "AURA",
                unlocked = validatedAura >= 1
            ),
            AchievementCandidate(
                badgeKey = "completed_75_challenge",
                title = "Foundation Era Graduate",
                description = "Reached the end of your 75-day challenge window.",
                category = "Challenge",
                unlocked = challengeSummary.isCompletedWindow && challengeSummary.activeRecordedDays > 0
            )
        )
    }
}
