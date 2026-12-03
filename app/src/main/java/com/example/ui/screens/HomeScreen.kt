package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import com.example.ui.theme.PixelTagStyle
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

@OptIn(ExperimentalLayoutApi::class)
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
    var today by remember { mutableStateOf(LocalDate.now()) }
    var selectedDate by remember { mutableStateOf(today) }
    var hour by remember { mutableIntStateOf(ZonedDateTime.now().hour) }

    fun refreshCurrentDateTime() {
        val now = ZonedDateTime.now()
        val currentDay = now.toLocalDate()
        if (currentDay != today) {
            val wasViewingToday = selectedDate == today
            today = currentDay
            if (wasViewingToday) {
                selectedDate = currentDay
            }
        }
        hour = now.hour
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshCurrentDateTime()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            refreshCurrentDateTime()
        }
    }

    val todayStr = today.toString()
    val selectedDateStr = selectedDate.toString()
    val isViewingToday = selectedDate == today

    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
    val dateFormatted = remember(today) {
        today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d"))
    }
    val selectedDateShort = remember(selectedDate) {
        selectedDate.format(DateTimeFormatter.ofPattern("MMM d"))
    }
    val selectedDayName = remember(selectedDate) {
        selectedDate.format(DateTimeFormatter.ofPattern("EEEE"))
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

    // Selected-date consistency for habits, salah, priorities, self-care, and workout
    val selectedDateSalahCount = data.salahLogs.firstOrNull { it.date == selectedDateStr }?.completedCount() ?: 0
    val todaySalahCount = data.salahLogs.firstOrNull { it.date == todayStr }?.completedCount() ?: 0

    val activeHabits = data.habits.filter { it.active }
    val completedHabitIds = data.habitLogs
        .filter { it.date == selectedDateStr && it.completed }
        .map { it.habitId }
        .toSet()

    val quranGoal = data.quranProgress.dailyPagesGoal.coerceAtLeast(1)
    val quranPagesToday = data.quranProgress.effectivePagesToday(todayStr)
    val hasQuranForSelectedDate = isViewingToday || data.quranProgress.lastReadDate == selectedDateStr
    val quranPagesForSelectedDate = if (isViewingToday) {
        quranPagesToday
    } else if (data.quranProgress.lastReadDate == selectedDateStr) {
        data.quranProgress.pagesReadToday
    } else {
        0
    }

    val habitFraction = if (activeHabits.isEmpty()) 1f else completedHabitIds.size.toFloat() / activeHabits.size.toFloat()
    val salahFraction = selectedDateSalahCount / 5f
    val quranFractionForSelectedDate = (quranPagesForSelectedDate.toFloat() / quranGoal.toFloat()).coerceIn(0f, 1f)
    val dailyOverallFraction = if (hasQuranForSelectedDate) {
        ((habitFraction + salahFraction + quranFractionForSelectedDate) / 3f).coerceIn(0f, 1f)
    } else {
        ((habitFraction + salahFraction) / 2f).coerceIn(0f, 1f)
    }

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

    val selectedCheckIn = data.mimiCheckIns.firstOrNull { it.date == selectedDateStr }
    val todayCheckIn = data.mimiCheckIns.firstOrNull { it.date == todayStr }

    var showQuickCaptureSheet by remember { mutableStateOf(false) }
    var showAddPriorityDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .diaryPixelBackground(),
        contentPadding = PaddingValues(horizontal = SoftSpacing.lg, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Compact Bubblegum Pixel Diary Greeting Header
        item {
            JournalCard(
                containerColor = MaterialTheme.colorScheme.surface,
                contentPadding = 12.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PixelDiaryBookIcon(size = 16.dp)
                            Text(
                                text = "dear diary",
                                fontFamily = DancingScriptFamily,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            PixelCherryIcon(size = 13.dp)
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "$greeting, ${data.profile.displayName}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = dateFormatted,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                            PixelTagBadge(
                                text = "DAY ${challengeSummary.currentDay}/${challengeSummary.totalDays}",
                                showHeart = true,
                                modifier = Modifier.testTag("home_day_badge")
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.journalColors.pixelWhite,
                            border = BorderStroke(1.2.dp, MaterialTheme.journalColors.cottonCandyBorder)
                        ) {
                            IconButton(
                                onClick = { showQuickCaptureSheet = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("home_quick_capture_button")
                            ) {
                                Icon(
                                    Icons.Rounded.EditNote,
                                    contentDescription = "Quick Capture",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.journalColors.lavenderContainer,
                            border = BorderStroke(1.2.dp, MaterialTheme.journalColors.cottonCandyBorder)
                        ) {
                            IconButton(
                                onClick = { onNavigate(Routes.SETTINGS) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("home_settings_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Settings,
                                    contentDescription = "Profile & Settings",
                                    tint = MaterialTheme.journalColors.onLavenderContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Retro Weekly Diary Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        PixelFlowerIcon(
                            size = 12.dp,
                            petalColor = MaterialTheme.journalColors.pixelWhite,
                            outlineColor = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (isViewingToday) {
                                "THIS WEEK • TODAY"
                            } else {
                                "VIEWING ${selectedDate.format(DateTimeFormatter.ofPattern("EEE, MMM d")).uppercase()}"
                            },
                            style = PixelTagStyle,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!isViewingToday) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.journalColors.cottonCandyBorder)
                        ) {
                            Text(
                                text = "Jump to Today",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedDate = today }
                                    .padding(horizontal = 10.dp, vertical = 9.dp)
                            )
                        }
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

        // 3. Daily Progress Retro Card (strictly consistent with selectedDate)
        item {
            PixelDiaryWindowCard(
                title = if (isViewingToday) "DAILY_PROGRESS.LOG" else "${selectedDateShort.uppercase()}_PROGRESS.LOG",
                icon = { PixelComputerIcon(size = 15.dp) },
                headerColor = MaterialTheme.journalColors.strawberryContainer,
                containerColor = MaterialTheme.colorScheme.surface,
                headerEndBadge = {
                    PixelCounterLabel(text = "${(dailyOverallFraction * 100).toInt()}%")
                },
                onClick = { onNavigate(Routes.CHALLENGE) },
                contentPadding = 12.dp,
                modifier = Modifier.testTag("home_challenge_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isViewingToday) "Today's Rhythm" else "$selectedDayName's Rhythm",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (!hasQuranForSelectedDate) {
                            Text(
                                text = "Based on habits & salah logged for $selectedDateShort",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    PixelBowIcon()
                }
                Spacer(Modifier.height(8.dp))
                PixelProgressBar(progress = dailyOverallFraction, height = 14.dp, segments = 12)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PixelTagBadge(
                        text = "HABITS ${completedHabitIds.size}/${activeHabits.size}",
                        showHeart = true
                    )
                    PixelTagBadge(
                        text = "SALAH $selectedDateSalahCount/5",
                        containerColor = MaterialTheme.journalColors.lavenderContainer,
                        contentColor = MaterialTheme.journalColors.onLavenderContainer
                    )
                    if (hasQuranForSelectedDate) {
                        PixelTagBadge(
                            text = "QURAN ${quranPagesForSelectedDate}/${quranGoal}P",
                            containerColor = MaterialTheme.journalColors.babyBlueContainer,
                            contentColor = MaterialTheme.journalColors.onBabyBlueContainer
                        )
                    }
                }
            }
        }

        // 4. Today's Priorities (Max 3 tasks, complete + add + planner shortcut)
        item {
            SoftSectionHeader(
                title = if (isViewingToday) "Today's Priorities" else "$selectedDayName's Priorities",
                subtitle = "Gentle top 3 focus for ${if (isViewingToday) "today" else selectedDateShort}",
                pixelTag = "TOP 3",
                action = {
                    TextButton(
                        onClick = { onNavigate(Routes.PLANNER) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.textButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Planner")
                    }
                }
            )
            JournalCard(
                dottedBorder = true,
                contentPadding = 12.dp,
                modifier = Modifier.testTag("home_priorities_card")
            ) {
                if (topThreeTasks.isEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Pick 1–3 gentle priorities for ${if (isViewingToday) "today" else selectedDateShort} so your mind stays light.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        FilledTonalButton(
                            onClick = { showAddPriorityDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("home_add_priority_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Priority")
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        topThreeTasks.forEach { task ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onTogglePlannerTask(task) }
                                    .padding(vertical = 2.dp),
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
                                    Spacer(Modifier.width(6.dp))
                                    SoftBadgePill(label = "Priority", tone = SoftBadgeTone.PEACH)
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (dayTasks.size > 3) {
                                Text(
                                    text = "+${dayTasks.size - 3} more in Planner",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Spacer(Modifier.width(1.dp))
                            }
                            TextButton(
                                onClick = { showAddPriorityDialog = true },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("home_add_priority_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add priority")
                            }
                        }
                    }
                }
            }
        }

        // 5. Habits (Max 5 active habits, pixel checkboxes, completion count, All Habits shortcut)
        item {
            val dayLabel = if (isViewingToday) "Today's Habits" else "$selectedDayName's Habits"
            SoftSectionHeader(
                title = dayLabel,
                subtitle = "${completedHabitIds.size}/${activeHabits.size} completed",
                scriptAccent = "daily rituals",
                action = {
                    TextButton(
                        onClick = { onNavigate(Routes.HABITS) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.textButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("All Habits")
                    }
                }
            )
            JournalCard(contentPadding = 12.dp) {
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
                                    .defaultMinSize(minHeight = 48.dp)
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
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(6.dp))
                                SoftBadgePill(
                                    label = habit.category,
                                    tone = if (isDone) SoftBadgeTone.SAGE else SoftBadgeTone.BLUSH
                                )
                            }
                        }
                        if (activeHabits.size > 5) {
                            Text(
                                text = "Showing 5 of ${activeHabits.size} active habits • tap All Habits to view all",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // 6. Faith & Quran Card (Next Salah countdown + Quran summary; clearly indicates Today if viewing another day)
        item {
            PixelDiaryWindowCard(
                title = "FAITH_AND_QURAN.DAT",
                icon = { PixelCrescentIcon(size = 15.dp) },
                headerColor = MaterialTheme.journalColors.babyBlueContainer,
                containerColor = MaterialTheme.colorScheme.surface,
                headerEndBadge = {
                    SoftBadgePill(
                        label = if (isViewingToday) {
                            "$todaySalahCount/5 logged"
                        } else {
                            "$selectedDateShort: $selectedDateSalahCount/5"
                        },
                        tone = if (selectedDateSalahCount >= 5) SoftBadgeTone.SAGE else SoftBadgeTone.BLUSH
                    )
                },
                onClick = { onNavigate(Routes.SALAH) },
                contentPadding = 12.dp,
                modifier = Modifier.testTag("home_prayer_card")
            ) {
                Text(
                    text = if (isViewingToday) {
                        "NEXT SALAH • ${data.profile.locationName.uppercase()}"
                    } else {
                        "TODAY'S NEXT SALAH • ${data.profile.locationName.uppercase()}"
                    },
                    style = PixelTagStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                NextPrayerCountdownRow(
                    todayPrayers = todayPrayers,
                    tomorrowPrayers = tomorrowPrayers,
                    use24HourTime = data.profile.use24HourTime
                )
                DiaryDivider()
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.align(Alignment.CenterVertically)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isViewingToday) {
                                "Quran: ${data.quranProgress.currentSurah} • Ayah ${data.quranProgress.currentAyah}"
                            } else {
                                "Today's Quran: ${data.quranProgress.currentSurah} • Ayah ${data.quranProgress.currentAyah}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    PixelTagBadge(
                        text = if (isViewingToday) {
                            "${quranPagesToday}/${quranGoal} PAGES"
                        } else {
                            "TODAY ${quranPagesToday}/${quranGoal}P"
                        },
                        showHeart = quranPagesToday >= quranGoal
                    )
                }
            }
        }

        // 7. Wellness: Workout / Rest-Day Reminder & Self-Care (up to 3 steps)
        item {
            SoftSectionHeader(
                title = "Wellness",
                subtitle = "Gentle movement & self-care rituals",
                pixelTag = "CARE"
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                JournalCard(
                    onClick = { onNavigate(Routes.WORKOUT) },
                    contentPadding = 12.dp,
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
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.journalColors.peachContainer,
                                border = BorderStroke(1.2.dp, MaterialTheme.journalColors.cottonCandyBorder),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    PixelDumbbellIcon(size = 22.dp)
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (isViewingToday) "Today's Movement" else "$selectedDayName's Movement",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = selectedDayWorkoutSched?.label ?: "Rest & Gentle Movement",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        SoftBadgePill(
                            label = if (selectedDayWorkoutDone) "Logged ✓" else if (selectedDayWorkoutSched?.restDay == false) "Planned" else "Rest",
                            tone = if (selectedDayWorkoutDone) SoftBadgeTone.SAGE else SoftBadgeTone.PEACH
                        )
                    }
                }

                JournalCard(
                    dottedBorder = true,
                    contentPadding = 12.dp,
                    modifier = Modifier.testTag("home_selfcare_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            PixelSparkleBottleIcon(size = 18.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Self-Care (${completedSelfCareIds.size}/${selfCareTasks.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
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
                        selfCareTasks.take(3).forEach { step ->
                            val stepDone = step.id in completedSelfCareIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onToggleSelfCare(step.id, selectedDate, stepDone) }
                                    .padding(vertical = 2.dp),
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
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (step.period.isNotBlank()) {
                                    Spacer(Modifier.width(6.dp))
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

        // 8. Mimi Companion Card (charming mini-message window)
        item {
            val activeMode = MimiMode.fromId(data.mimiPreferences.activeMode)
            val displayCheckIn = if (isViewingToday) todayCheckIn else selectedCheckIn
            val defaultMimiMsg = when {
                displayCheckIn?.dailyIntention?.isNotBlank() == true ->
                    "Intention: \"${displayCheckIn.dailyIntention}\""
                displayCheckIn?.mimiMessage?.isNotBlank() == true -> displayCheckIn.mimiMessage
                !isViewingToday ->
                    "Looking back at $selectedDateShort: ${completedHabitIds.size}/${activeHabits.size} habits and $selectedDateSalahCount/5 prayers logged."
                hour < 12 -> "Morning check-in is ready whenever you are. Let's shape a gentle, realistic plan for today."
                hour < 17 -> "You've logged ${completedHabitIds.size} habits and $todaySalahCount/5 prayers so far. Keep moving gently."
                else -> "Winding down? Share a quiet evening reflection with me or jot a note in your journal."
            }
            PixelDiaryWindowCard(
                title = "MIMI_CHAT.EXE",
                headerColor = MaterialTheme.journalColors.strawberryContainer,
                containerColor = MaterialTheme.colorScheme.surface,
                headerEndBadge = {
                    PixelTagBadge(text = activeMode.label, showHeart = true)
                },
                onClick = { onNavigate(Routes.MIMI) },
                contentPadding = 12.dp,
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
                    Box(modifier = Modifier.size(54.dp)) {
                        AsyncImage(
                            model = avatarRequest,
                            contentDescription = "Mimi companion",
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Crop
                        )
                        PixelHeartIcon(
                            size = 11.dp,
                            modifier = Modifier.align(Alignment.BottomEnd)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Mimi",
                                fontFamily = DancingScriptFamily,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                            if (displayCheckIn != null) {
                                SoftBadgePill(
                                    label = "${displayCheckIn.mood} • ${displayCheckIn.energy}",
                                    tone = SoftBadgeTone.LAVENDER
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.journalColors.pixelWhite,
                            border = BorderStroke(1.dp, MaterialTheme.journalColors.cottonCandyBorder)
                        ) {
                            Text(
                                text = defaultMimiMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Open Mimi",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // 9. Secondary Shortcuts Below Main Content (Study Focus, Journal & Planner)
        item {
            val studyHoursForDate = data.studyLogs.filter { it.date == selectedDateStr }.sumOf { it.hours }
            val nextTopic = data.studyTopics.firstOrNull { !it.completed }?.title ?: "Roadmap complete"
            JournalCard(
                containerColor = MaterialTheme.journalColors.lavenderContainer,
                onClick = { onNavigate(Routes.AI_STUDIO) },
                contentPadding = 12.dp,
                modifier = Modifier.testTag("home_ai_studio_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        PixelNotebookIcon(size = 22.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Study Focus • ${String.format("%.1fh", studyHoursForDate)} ${if (isViewingToday) "logged today" else "on $selectedDateShort"}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.journalColors.onLavenderContainer
                            )
                            Text(
                                text = "Up next: $nextTopic",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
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

@OptIn(ExperimentalLayoutApi::class)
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
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "${nextPrayer.prayer.displayName} ${PrayerTimeCalculator.formatPrayerTime(nextPrayer.time, use24HourTime)}",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.align(Alignment.CenterVertically)
        )
        PixelCounterLabel(
            text = "in ${nextPrayer.formattedCountdown()}",
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.align(Alignment.CenterVertically)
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

@OptIn(ExperimentalLayoutApi::class)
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
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    types.forEach { t ->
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
