package com.example.domain

import com.example.model.MimiPreferences
import com.example.ui.viewmodel.SoftHotterAppData
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

object MimiContextBuilder {

    fun buildContextSummary(
        data: SoftHotterAppData,
        prefs: MimiPreferences,
        today: LocalDate,
        now: ZonedDateTime = ZonedDateTime.now()
    ): String {
        val dateStr = today.toString()
        val sections = mutableListOf<String>()
        val pausedCategories = mutableListOf<String>()

        sections += "User: ${data.profile.displayName} | Date: $dateStr (${today.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }})"

        // Today's Check-In & Intention
        val todayCheckIn = data.mimiCheckIns.firstOrNull { it.date == dateStr }
        if (todayCheckIn != null) {
            sections += buildString {
                append("Today's Check-In: Mood=${todayCheckIn.mood}, Energy=${todayCheckIn.energy}, DayType=${todayCheckIn.preferredDayType}")
                if (todayCheckIn.dailyIntention.isNotBlank()) {
                    append(", Daily Intention=\"${todayCheckIn.dailyIntention}\"")
                }
            }
        }

        // Challenge Progress
        if (prefs.allowChallenge) {
            val challenge = ChallengeStatsCalculator.calculateChallengeProgress(
                data.profile, today, data.habitLogs, data.workoutLogs,
                data.salahLogs, data.selfCareLogs, data.studyLogs, data.journalEntries
            )
            val chapter = data.chapters.firstOrNull { it.id == data.profile.currentChapterId }
                ?: data.chapters.firstOrNull { it.status == "ACTIVE" }
            sections += "Challenge: ${challenge.challengeName} — Day ${challenge.currentDay}/${challenge.totalDays}, ${challenge.activeRecordedDays} active days (${challenge.elapsedProgressPercent}% consistency), Chapter=\"${chapter?.title ?: "Foundation Era"}\""
        } else {
            pausedCategories += "Challenge"
        }

        // Habits & Streaks
        if (prefs.allowHabits) {
            val activeHabits = data.habits.filter { it.active }
            val doneIds = data.habitLogs.filter { it.date == dateStr && it.completed }.map { it.habitId }.toSet()
            val habitLines = activeHabits.take(10).joinToString("; ") { h ->
                val done = if (h.id in doneIds) "DONE" else "pending"
                val streak = ChallengeStatsCalculator.calculateHabitStreak(h.id, data.habitLogs, today)
                "${h.title} [id=${h.id}, $done, streak=${streak}d]"
            }
            sections += "Habits (${doneIds.size}/${activeHabits.size} completed today): ${habitLines.ifBlank { "No active habits yet" }}"
        } else {
            pausedCategories += "Habits"
        }

        // Workouts
        if (prefs.allowWorkouts) {
            val todaySched = data.workoutSchedule.firstOrNull { it.dayOfWeek == today.dayOfWeek.value }
            val workoutLoggedToday = data.workoutLogs.any { it.date == dateStr && it.completed }
            val routinesList = data.workoutRoutines.take(6).joinToString("; ") {
                "${it.title} (id=${it.id}, ${it.durationMinutes}m, focus=${it.focus})"
            }
            val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val weekWorkouts = data.workoutLogs.count { log ->
                log.completed && runCatching { !LocalDate.parse(log.date).isBefore(weekStart) }.getOrDefault(false)
            }
            sections += "Workouts: Today schedule=\"${todaySched?.label ?: "Rest"}\" (loggedToday=$workoutLoggedToday), Completed this week=$weekWorkouts. Saved routines: ${routinesList.ifBlank { "None" }}"
        } else {
            pausedCategories += "Workouts"
        }

        // Self-Care
        if (prefs.allowSelfCare) {
            val routineTasks = data.selfCareItems.filter { it.itemType == "ROUTINE_TASK" }
            val doneSelfCareIds = data.selfCareLogs.filter { it.date == dateStr && it.completed }.map { it.itemId }.toSet()
            val pendingNames = routineTasks.filter { it.id !in doneSelfCareIds }.take(6).joinToString(", ") { "${it.title} (${it.period})" }
            sections += "Self-Care (${doneSelfCareIds.size}/${routineTasks.size} done today): Pending=${pendingNames.ifBlank { "All caught up or none added" }}"
        } else {
            pausedCategories += "Self-Care"
        }

        // Salah & Prayer Schedule
        if (prefs.allowSalah) {
            val salahLog = data.salahLogs.firstOrNull { it.date == dateStr }
            val method = PrayerCalcMethod.fromId(data.profile.calcMethod)
            val hanafi = data.profile.asrMethod == "HANAFI"
            val todayTimes = PrayerTimeCalculator.calculate(
                today, data.profile.latitude, data.profile.longitude, data.profile.timezoneOffsetHours,
                method, hanafi, data.profile.fajrOffsetMin, data.profile.dhuhrOffsetMin,
                data.profile.asrOffsetMin, data.profile.maghribOffsetMin, data.profile.ishaOffsetMin
            )
            val tomorrowTimes = PrayerTimeCalculator.calculate(
                today.plusDays(1), data.profile.latitude, data.profile.longitude, data.profile.timezoneOffsetHours,
                method, hanafi, data.profile.fajrOffsetMin, data.profile.dhuhrOffsetMin,
                data.profile.asrOffsetMin, data.profile.maghribOffsetMin, data.profile.ishaOffsetMin
            )
            val nextPrayer = PrayerTimeCalculator.nextPrayer(now, todayTimes, tomorrowTimes)
            val nextStr = "${nextPrayer.prayer.displayName} at ${PrayerTimeCalculator.formatPrayerTime(nextPrayer.time, data.profile.use24HourTime)} (in ${nextPrayer.formattedCountdown()})"
            val quranToday = data.quranProgress.effectivePagesToday(dateStr)
            sections += "Salah (${data.profile.locationName}): ${salahLog?.completedCount() ?: 0}/5 logged today; Next prayer: $nextStr"
            sections += "Quran: $quranToday/${data.quranProgress.dailyPagesGoal} pages today (Surah ${data.quranProgress.currentSurah} Ayah ${data.quranProgress.currentAyah}, Juz ${data.quranProgress.currentJuz}, total ${data.quranProgress.totalPagesRead} pages)"
        } else {
            pausedCategories += "Salah"
        }

        // Planner Tasks & Deadlines
        if (prefs.allowPlanner) {
            val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toString()
            val todayIdx = (today.dayOfWeek.value - 1).coerceIn(0, 6)
            val weekTasks = data.plannerTasks.filter { it.weekStartDate == weekStart }
            val todayOpen = weekTasks.filter { it.dayIndex == todayIdx && !it.completed }
            val weekOpen = weekTasks.filter { !it.completed && it.dayIndex != todayIdx }.take(6)
            val todayStr = todayOpen.take(8).joinToString("; ") {
                val star = if (it.priority) " [PRIORITY]" else ""
                "${it.title} (id=${it.id}$star)"
            }
            val otherStr = weekOpen.joinToString("; ") { "${it.title} (dayIdx=${it.dayIndex}, id=${it.id})" }
            sections += "Planner Tasks (Week of $weekStart): Today open=[${todayStr.ifBlank { "None" }}]; Rest of week open=[${otherStr.ifBlank { "None" }}]"
        } else {
            pausedCategories += "Planner"
        }

        // Study & AI Studio
        if (prefs.allowStudy) {
            val todayHours = data.studyLogs.filter { it.date == dateStr }.sumOf { it.hours }
            val incompleteTopics = data.studyTopics.filter { !it.completed }.take(5).joinToString("; ") {
                "${it.title} (${it.stageTitle}, phase=${it.phase}, ${it.hoursLogged}h)"
            }
            val activeProjects = data.portfolioProjects.filter { it.stage != "COMPLETED" }.take(3).joinToString("; ") {
                "${it.name} (${it.stage})"
            }
            sections += "AI Studio Study: Target=${data.profile.studyHoursPerDay}h/day (${data.profile.studyDaysPerWeek}d/wk), Logged today=${String.format("%.1f", todayHours)}h. Active topics: ${incompleteTopics.ifBlank { "All topics done" }}. Portfolio: ${activeProjects.ifBlank { "None active" }}"
        } else {
            pausedCategories += "AI Studio"
        }

        // Goals & Achievements
        if (prefs.allowGoals) {
            val visionGoals = data.visionItems.take(5).joinToString("; ") { "${it.title} (${it.category})" }
            val unlocked = data.achievements.take(5).joinToString(", ") { it.title }
            sections += "Goals & Achievements: Vision goals=[${visionGoals.ifBlank { "None" }}]; Unlocked badges=[${unlocked.ifBlank { "Just getting started" }}]"
        } else {
            pausedCategories += "Goals & Vision"
        }

        // Private Journal (Opt-in)
        if (prefs.allowJournal) {
            val recentJournals = data.journalEntries.take(3).joinToString("; ") {
                "${it.date} (${it.mood}): ${it.title.ifBlank { it.content.take(60) }}"
            }
            sections += "Recent Journal Reflections: ${recentJournals.ifBlank { "No entries yet" }}"
        } else {
            pausedCategories += "Private Journal (kept private by user)"
        }

        // Approved User Memories
        val approvedMemories = data.mimiMemories.filter { it.approved && it.content.isNotBlank() }
        if (approvedMemories.isNotEmpty()) {
            val memLines = approvedMemories.take(20).joinToString("; ") { "[${it.category}] ${it.content}" }
            sections += "User-Approved Long-Term Memories: $memLines"
        }

        if (pausedCategories.isNotEmpty()) {
            sections += "Context Access Paused by User (DO NOT ask or invent data for these): ${pausedCategories.joinToString(", ")}"
        }

        return sections.joinToString("\n")
    }

    fun buildWeeklyStatsSummary(data: SoftHotterAppData, today: LocalDate): String {
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val datesInWeek = (0L..6L).map { weekStart.plusDays(it).toString() }.toSet()

        val habitChecks = data.habitLogs.count { it.date in datesInWeek && it.completed }
        val workoutCount = data.workoutLogs.count { it.date in datesInWeek && it.completed }
        val salahPrayers = data.salahLogs.filter { it.date in datesInWeek }.sumOf { it.completedCount() }
        val studyHours = data.studyLogs.filter { it.date in datesInWeek }.sumOf { it.hours }
        val plannerDone = data.plannerTasks.count { it.weekStartDate == weekStart.toString() && it.completed }
        val plannerTotal = data.plannerTasks.count { it.weekStartDate == weekStart.toString() }
        val selfCareChecks = data.selfCareLogs.count { it.date in datesInWeek && it.completed }
        val checkInDays = data.mimiCheckIns.count { it.date in datesInWeek }

        return """
            Week starting $weekStart (through $today):
            - Habits completed: $habitChecks check-offs
            - Workouts completed: $workoutCount sessions
            - Salah logged: $salahPrayers prayers across recorded days
            - AI Studio study: ${String.format("%.1f", studyHours)} hours logged
            - Weekly Planner: $plannerDone / $plannerTotal tasks completed
            - Self-care steps checked: $selfCareChecks
            - Mimi daily check-ins: $checkInDays days
        """.trimIndent()
    }
}
