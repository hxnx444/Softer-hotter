package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.domain.ChallengeStatsCalculator
import com.example.domain.DailyPrayerTimes
import com.example.domain.PrayerCalcMethod
import com.example.domain.PrayerTimeCalculator
import com.example.model.MimiMode
import com.example.model.PlannerTask
import com.example.ui.components.*
import com.example.ui.navigation.Routes
import com.example.ui.theme.DancingScriptFamily
import com.example.ui.theme.SoftSpacing
import com.example.ui.theme.journalColors
import com.example.ui.viewmodel.SoftHotterAppData
import com.example.ui.viewmodel.SoftHotterViewModel
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

@Composable
fun HomeScreen(
    data: SoftHotterAppData,
    viewModel: SoftHotterViewModel,
    onNavigate: (String) -> Unit
) {
    HomeScreenContent(
        data = data,
        onToggleHabit = { habitId, date, isDone ->
            viewModel.toggleHabitForDate(habitId, date, isDone)
        },
        onToggleSelfCare = { itemId, date, isDone ->
            viewModel.toggleSelfCareForDate(itemId, date, isDone)
        },
        onTogglePlannerTask = { task ->
            viewModel.updatePlannerTask(task.id, task.title, !task.completed, task.priority)
        },
        onAddPriorityTask = { weekMonday, dayIdx, title, isPriority ->
            viewModel.addPlannerTask(weekMonday, dayIdx, title, isPriority, source = "home_top3")
        },
        onAddQuickCapture = { content, type ->
            viewModel.addQuickCapture(content, type)
        },
        onNavigate = onNavigate
    )
}

@Composable
fun HomeScreenContent(
    data: SoftHotterAppData,
    onToggleHabit: (String, LocalDate, Boolean) -> Unit,
    onToggleSelfCare: (String, LocalDate, Boolean) -> Unit,
    onTogglePlannerTask: (PlannerTask) -> Unit,
    onAddPriorityTask: (String, Int, String, Boolean) -> Unit,
    onAddQuickCapture: (String, String) -> Unit,
    onNavigate: (String) -> Unit
) {
    val today = remember { LocalDate.now() }
    val todayStr = today.toString()
    var selectedDate by remember { mutableStateOf(today) }
    val selectedDateStr = selectedDate.toString()

    var hour by remember { mutableIntStateOf(ZonedDateTime.now().hour) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            hour = ZonedDateTime.now().hour
        }
    }

    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
    val dateFormatted = remember(today) {
        today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d"))
    }
    val weekStart = remember(today) { today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }
    val weekDates = remember(weekStart) { (0L..6L).map { weekStart.plusDays(it) } }
    val activeDates = remember(data) {
        buildSet {
            data.habitLogs.filter { it.completed }.forEach { add(it.date) }
            data.workoutLogs.filter { it.completed }.forEach { add(it.date) }
            data.salahLogs.filter { it.completedCount() > 0 }.forEach { add(it.date) }
            data.selfCareLogs.filter { it.completed }.forEach { add(it.date) }
            data.journalEntries.forEach { add(it.date) }
        }
    }

    val challengeSummary = remember(data, today) {
        ChallengeStatsCalculator.calculateChallengeProgress(
            data.profile, today, data.habitLogs, data.workoutLogs,
            data.salahLogs, data.selfCareLogs, data.studyLogs, data.journalEntries
        )
    }

    val method = PrayerCalcMethod.fromId(data.profile.calcMethod)
    val hanafi = data.profile.asrMethod == "HANAFI"
    val todayPrayers = remember(today, data.profile) {
        PrayerTimeCalculator.calculate(
            today, data.profile.latitude, data.profile.longitude, data.profile.timezoneOffsetHours,
            method, hanafi, data.profile.fajrOffsetMin, data.profile.dhuhrOffsetMin,
            data.profile.asrOffsetMin, data.profile.maghribOffsetMin, data.profile.ishaOffsetMin
        )
    }
    val tomorrowPrayers = remember(today, data.profile) {
        PrayerTimeCalculator.calculate(
            today.plusDays(1), data.profile.latitude, data.profile.longitude, data.profile.timezoneOffsetHours,
            method, hanafi, data.profile.fajrOffsetMin, data.profile.dhuhrOffsetMin,
            data.profile.asrOffsetMin, data.profile.maghribOffsetMin, data.profile.ishaOffsetMin
        )
    }
    val todaySalahCount = data.salahLogs.firstOrNull { it.date == todayStr }?.completedCount() ?: 0

    val activeHabits = data.habits.filter { it.active }
    val completedHabitIds = data.habitLogs
        .filter { it.date == selectedDateStr && it.completed }
        .map { it.habitId }
        .toSet()

    val quranGoal = data.quranProgress.dailyPagesGoal.coerceAtLeast(1)
    val quranPagesToday = data.quranProgress.effectivePagesToday(todayStr)

    val habitFraction = if (activeHabits.isEmpty()) 1f else completedHabitIds.size.toFloat() / activeHabits.size.toFloat()
    val salahFraction = todaySalahCount / 5f
    val quranFraction = (quranPagesToday.toFloat() / quranGoal.toFloat()).coerceIn(0f, 1f)
    val dailyOverallFraction = ((habitFraction + salahFraction + quranFraction) / 3f).coerceIn(0f, 1f)

    val selectedDayWorkoutSched = data.workoutSchedule.firstOrNull { it.dayOfWeek == selectedDate.dayOfWeek.value }
    val selectedDayWorkoutDone = data.workoutLogs.any { it.date == selectedDateStr && it.completed }

    val selfCareTasks = data.selfCareItems.filter { it.itemType == "ROUTINE_TASK" }
    val completedSelfCareIds = data.selfCareLogs
        .filter { it.date == selectedDateStr && it.completed }
        .map { it.itemId }
        .toSet()

    val selectedWeekMonday = selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toString()
    val selectedDayIdx = selectedDate.dayOfWeek.value - 1
    val dayTasks = data.plannerTasks.filter { it.weekStartDate == selectedWeekMonday && it.dayIndex == selectedDayIdx }
    val topThreeTasks = dayTasks.sortedByDescending { it.priority }.take(3)

    val todayCheckIn = data.mimiCheckIns.firstOrNull { it.date == todayStr }
    val currentChapter = data.chapters.firstOrNull { it.id == data.profile.currentChapterId }
        ?: data.chapters.firstOrNull { it.status == "ACTIVE" }

    var showQuickCaptureSheet by remember { mutableStateOf(false) }
    var showAddPriorityDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = SoftSpacing.lg, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Bubblegum Pixel Diary Greeting Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PixelCherryIcon(size = 15.dp)
                        Text(
                            text = "dear diary",
                            fontFamily = DancingScriptFamily,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "$greeting, ${data.profile.displayName}",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = dateFormatted,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        PixelTagBadge(
                            text = "DAY ${challengeSummary.currentDay}/${challengeSummary.totalDays}",
                            showHeart = true,
                            modifier = Modifier.testTag("home_day_badge")
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalIconButton(
                        onClick = { showQuickCaptureSheet = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_quick_capture_button")
                    ) {
                        Icon(Icons.Rounded.EditNote, contentDescription = "Quick Capture")
                    }
                    FilledTonalIconButton(
                        onClick = { onNavigate(Routes.SETTINGS) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_settings_button")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Profile & Settings")
                    }
                }
            }
        }

        // 2. Weekly Date Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selectedDate == today) "THIS WEEK • TODAY" else "VIEWING ${selectedDate.format(DateTimeFormatter.ofPattern("EEE, MMM d")).uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (selectedDate != today) {
                        Text(
                            text = "Jump to Today",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 36.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { selectedDate = today }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
                WeeklyDateStrip(
                    weekDates = weekDates,
                    selectedDate = selectedDate,
                    today = today,
                    activeDates = activeDates,
                    onSelectDate = { selectedDate = it }
                )
            }
        }

        // 3. Daily Pixel Progress & Challenge Overview
        item {
            BlushCard(
                onClick = { onNavigate(Routes.CHALLENGE) },
                modifier = Modifier.testTag("home_challenge_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentChapter?.title ?: "Soft & Hotter: The Foundation Era",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Daily Diary Rhythm",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    PixelBowIcon()
                }
                Spacer(Modifier.height(10.dp))
                PixelProgressBar(progress = dailyOverallFraction, height = 13.dp, segments = 12)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PixelTagBadge(
                        text = "HABITS ${completedHabitIds.size}/${activeHabits.size}"
                    )
                    PixelTagBadge(
                        text = "SALAH $todaySalahCount/5",
                        containerColor = MaterialTheme.journalColors.lavenderContainer,
                        contentColor = MaterialTheme.journalColors.onLavenderContainer
                    )
                    PixelTagBadge(
                        text = "QURAN ${quranPagesToday}/${quranGoal}P",
                        containerColor = MaterialTheme.journalColors.babyBlueContainer,
                        contentColor = MaterialTheme.journalColors.onBabyBlueContainer
                    )
                }
            }
        }

        // 4. Top Three Priorities Card
        item {
            SoftSectionHeader(
                title = "Top Three Priorities",
                subtitle = if (selectedDate == today) "Calm focus for today" else "${selectedDate.format(DateTimeFormatter.ofPattern("EEEE"))} focus",
                action = {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        TextButton(
                            onClick = { showAddPriorityDialog = true },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("home_add_priority_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("Add")
                        }
                        TextButton(
                            onClick = { onNavigate(Routes.PLANNER) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Planner")
                        }
                    }
                }
            )
            JournalCard(modifier = Modifier.testTag("home_priorities_card")) {
                if (topThreeTasks.isEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Pick 1–3 gentle priorities for today so your mind stays light.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = { showAddPriorityDialog = true },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("+ Priority")
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        topThreeTasks.forEach { task ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onTogglePlannerTask(task) },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SoftCheckCircle(
                                    checked = task.completed,
                                    onToggle = { onTogglePlannerTask(task) }
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                                    textDecoration = if (task.completed) TextDecoration.LineThrough else null,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (task.priority) {
                                    SoftBadgePill(label = "Priority", tone = SoftBadgeTone.PEACH)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Today's Habits Toggle Card
        item {
            val dayLabel = if (selectedDate == today) "Today's Habits" else "${selectedDate.format(DateTimeFormatter.ofPattern("EEEE"))}'s Habits"
            SoftSectionHeader(
                title = dayLabel,
                subtitle = "${completedHabitIds.size}/${activeHabits.size} completed",
                action = {
                    TextButton(
                        onClick = { onNavigate(Routes.HABITS) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("All Habits")
                    }
                }
            )
            JournalCard {
                if (activeHabits.isEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Create your personal daily rituals in Habits.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { onNavigate(Routes.HABITS) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) { Text("Add") }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        activeHabits.take(5).forEach { habit ->
                            val isDone = habit.id in completedHabitIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onToggleHabit(habit.id, selectedDate, isDone) }
                                    .padding(vertical = 2.dp)
                                    .testTag("home_habit_toggle_${habit.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SoftCheckCircle(
                                    checked = isDone,
                                    onToggle = { onToggleHabit(habit.id, selectedDate, isDone) }
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = habit.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                                    textDecoration = if (isDone) TextDecoration.LineThrough else null,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                SoftBadgePill(
                                    label = habit.category,
                                    tone = if (isDone) SoftBadgeTone.SAGE else SoftBadgeTone.BLUSH
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Next Salah + Daily Quran Card
        item {
            JournalCard(
                onClick = { onNavigate(Routes.SALAH) },
                modifier = Modifier.testTag("home_prayer_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "NEXT SALAH • ${data.profile.locationName.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(2.dp))
                        NextPrayerCountdownRow(
                            todayPrayers = todayPrayers,
                            tomorrowPrayers = tomorrowPrayers,
                            use24HourTime = data.profile.use24HourTime
                        )
                    }
                    SoftBadgePill(
                        label = "$todaySalahCount/5 logged",
                        tone = if (todaySalahCount >= 5) SoftBadgeTone.SAGE else SoftBadgeTone.BLUSH
                    )
                }
                DiaryDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Quran: ${data.quranProgress.currentSurah} • Ayah ${data.quranProgress.currentAyah}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    PixelTagBadge(text = "${quranPagesToday}/${quranGoal} PAGES")
                }
            }
        }

        // 7. Movement & Self-Care Cards
        item {
            SoftSectionHeader(title = "Movement & Self-Care", subtitle = "Gentle rituals for body & mind")
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                JournalCard(
                    onClick = { onNavigate(Routes.WORKOUT) },
                    modifier = Modifier.testTag("home_workout_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.journalColors.peachContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.FitnessCenter,
                                        contentDescription = null,
                                        tint = MaterialTheme.journalColors.onPeachContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (selectedDate == today) "Today's Movement" else "Scheduled Movement",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = selectedDayWorkoutSched?.label ?: "Rest & Gentle Movement",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                        SoftBadgePill(
                            label = if (selectedDayWorkoutDone) "Logged ✓" else if (selectedDayWorkoutSched?.restDay == false) "Planned" else "Rest",
                            tone = if (selectedDayWorkoutDone) SoftBadgeTone.SAGE else SoftBadgeTone.PEACH
                        )
                    }
                }

                JournalCard(modifier = Modifier.testTag("home_selfcare_card")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Spa,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Self-Care Reminders (${completedSelfCareIds.size}/${selfCareTasks.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        TextButton(
                            onClick = { onNavigate(Routes.SELF_CARE) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Open")
                        }
                    }
                    if (selfCareTasks.isEmpty()) {
                        Text(
                            text = "Add skincare, hair care, or body steps in Wellness when you're ready.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Spacer(Modifier.height(4.dp))
                        selfCareTasks.take(3).forEach { step ->
                            val stepDone = step.id in completedSelfCareIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onToggleSelfCare(step.id, selectedDate, stepDone) },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SoftCheckCircle(
                                    checked = stepDone,
                                    onToggle = { onToggleSelfCare(step.id, selectedDate, stepDone) }
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = step.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (stepDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                                    textDecoration = if (stepDone) TextDecoration.LineThrough else null,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (step.period.isNotBlank()) {
                                    Text(
                                        text = step.period,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 8. Mimi's Daily Note Card
        item {
            val activeMode = MimiMode.fromId(data.mimiPreferences.activeMode)
            val defaultMimiMsg = when {
                todayCheckIn?.dailyIntention?.isNotBlank() == true ->
                    "Intention: \"${todayCheckIn.dailyIntention}\""
                todayCheckIn?.mimiMessage?.isNotBlank() == true -> todayCheckIn.mimiMessage
                hour < 12 -> "Morning check-in is ready whenever you are. Let's shape a gentle, realistic plan for today."
                hour < 17 -> "You've logged ${completedHabitIds.size} habits and $todaySalahCount/5 prayers so far. Keep moving gently."
                else -> "Winding down? Share a quiet evening reflection with me or jot a note in your journal."
            }
            JournalCard(
                containerColor = MaterialTheme.journalColors.blushCard.copy(alpha = 0.65f),
                borderColor = MaterialTheme.journalColors.cottonCandyBorder,
                onClick = { onNavigate(Routes.MIMI) },
                modifier = Modifier.testTag("home_mimi_card")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val context = LocalContext.current
                    val avatarRequest = remember(context) {
                        ImageRequest.Builder(context)
                            .data(R.drawable.img_mimi_avatar)
                            .size(192)
                            .build()
                    }
                    AsyncImage(
                        model = avatarRequest,
                        contentDescription = "Mimi companion",
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Mimi",
                                fontFamily = DancingScriptFamily,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            PixelTagBadge(text = activeMode.label, showHeart = true)
                            if (todayCheckIn != null) {
                                SoftBadgePill(
                                    label = "${todayCheckIn.mood} • ${todayCheckIn.energy}",
                                    tone = SoftBadgeTone.LAVENDER
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = defaultMimiMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Open Mimi",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // 9. Diary Shortcuts (Journal, Weekly Planner, AI Studio, Calendar)
        item {
            val studyHoursToday = data.studyLogs.filter { it.date == todayStr }.sumOf { it.hours }
            val nextTopic = data.studyTopics.firstOrNull { !it.completed }?.title ?: "Roadmap complete"
            JournalCard(
                containerColor = MaterialTheme.journalColors.lavenderContainer.copy(alpha = 0.55f),
                onClick = { onNavigate(Routes.AI_STUDIO) },
                modifier = Modifier.testTag("home_ai_studio_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Rounded.Psychology,
                            contentDescription = null,
                            tint = MaterialTheme.journalColors.onLavenderContainer
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Study Focus • ${String.format("%.1fh", studyHoursToday)} logged today",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.journalColors.onLavenderContainer
                            )
                            Text(
                                text = "Up next: $nextTopic",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = "Open Study Studio",
                        tint = MaterialTheme.journalColors.onLavenderContainer
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SoftOutlinedButton(
                    text = "Journal",
                    onClick = { onNavigate(Routes.JOURNAL) },
                    icon = Icons.Rounded.Book,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_journal_shortcut")
                )
                SoftOutlinedButton(
                    text = "Planner",
                    onClick = { onNavigate(Routes.PLANNER) },
                    icon = Icons.Rounded.CalendarViewWeek,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_planner_shortcut")
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showQuickCaptureSheet) {
        QuickCaptureDialog(
            onDismiss = { showQuickCaptureSheet = false },
            onSave = { content, type ->
                onAddQuickCapture(content, type)
                showQuickCaptureSheet = false
            }
        )
    }

    if (showAddPriorityDialog) {
        HomeAddPriorityDialog(
            onDismiss = { showAddPriorityDialog = false },
            onSave = { title, isPriority ->
                onAddPriorityTask(selectedWeekMonday, selectedDayIdx, title, isPriority)
                showAddPriorityDialog = false
            }
        )
    }
}

@Composable
private fun NextPrayerCountdownRow(
    todayPrayers: DailyPrayerTimes,
    tomorrowPrayers: DailyPrayerTimes,
    use24HourTime: Boolean
) {
    var nowZoned by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowZoned = ZonedDateTime.now()
        }
    }
    val nextPrayer = PrayerTimeCalculator.nextPrayer(nowZoned, todayPrayers, tomorrowPrayers)
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            text = "${nextPrayer.prayer.displayName} ${PrayerTimeCalculator.formatPrayerTime(nextPrayer.time, use24HourTime)}",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "in ${nextPrayer.formattedCountdown()}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
fun HomeAddPriorityDialog(
    onDismiss: () -> Unit,
    onSave: (String, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var isPriority by remember { mutableStateOf(true) }
    var attempted by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Add Today's Priority", style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SoftTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Priority task",
                    placeholder = "e.g., Finish linear algebra module",
                    errorText = if (attempted && title.isBlank()) "Please write a task title" else null
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { isPriority = !isPriority }
                ) {
                    Checkbox(checked = isPriority, onCheckedChange = { isPriority = it })
                    Text("Pin to Top Three on Home", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    attempted = true
                    if (title.isNotBlank()) onSave(title.trim(), isPriority)
                },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("home_priority_save")
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun QuickCaptureDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var content by remember { mutableStateOf("") }
    var attempted by remember { mutableStateOf(false) }
    var selectedType by remember { mutableStateOf("Task") }
    val types = listOf("Task", "Idea", "Reminder", "Note", "Business Idea", "Research Topic")

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Quick Capture", style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SoftTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = "Write a thought, task, or idea...",
                    singleLine = false,
                    minLines = 3,
                    errorText = if (attempted && content.isBlank()) "Please write something first" else null
                )
                Text("Type", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    types.take(3).forEach { t ->
                        BlushChip(label = t, selected = selectedType == t, onClick = { selectedType = t })
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    types.drop(3).forEach { t ->
                        BlushChip(label = t, selected = selectedType == t, onClick = { selectedType = t })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    attempted = true
                    if (content.isNotBlank()) onSave(content, selectedType)
                },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Cancel") }
        }
    )
}
