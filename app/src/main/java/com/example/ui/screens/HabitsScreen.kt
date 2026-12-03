package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.domain.ChallengeStatsCalculator
import com.example.model.Habit
import com.example.ui.components.*
import com.example.ui.theme.SoftSpacing
import com.example.ui.viewmodel.SoftHotterAppData
import com.example.ui.viewmodel.SoftHotterViewModel
import java.time.LocalDate

@Composable
fun HabitsScreen(
    data: SoftHotterAppData,
    viewModel: SoftHotterViewModel
) {
    val today = remember { LocalDate.now() }
    var selectedDate by remember { mutableStateOf(today) }
    val selectedDateStr = selectedDate.toString()

    val defaultCategories = listOf("Health", "Faith", "Study", "Personal Growth", "Lifestyle")
    val customCategories = data.habits.map { it.category }.distinct().filter { it !in defaultCategories }
    val allCategories = listOf("All") + defaultCategories + customCategories
    var selectedCategory by remember { mutableStateOf("All") }

    var editingHabit by remember { mutableStateOf<Habit?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var pendingDeleteHabit by remember { mutableStateOf<Habit?>(null) }

    val filteredHabits = data.habits.filter {
        it.active && (selectedCategory == "All" || it.category == selectedCategory)
    }
    val completedSet = data.habitLogs
        .filter { it.date == selectedDateStr && it.completed }
        .map { it.habitId }
        .toSet()

    val last7Dates = (0..6).map { today.minusDays(it.toLong()).toString() }.toSet()
    val last30Dates = (0..29).map { today.minusDays(it.toLong()).toString() }.toSet()
    val totalActive = data.habits.count { it.active }.coerceAtLeast(1)
    val weekCompletions = data.habitLogs.count { it.date in last7Dates && it.completed }
    val monthCompletions = data.habitLogs.count { it.date in last30Dates && it.completed }
    val weeklyRate = if (data.habits.isEmpty()) 0 else ((weekCompletions.toFloat() / (totalActive * 7f)) * 100f).toInt().coerceIn(0, 100)
    val monthlyRate = if (data.habits.isEmpty()) 0 else ((monthCompletions.toFloat() / (totalActive * 30f)) * 100f).toInt().coerceIn(0, 100)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("New Habit") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_habit_fab")
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .diaryPixelBackground()
                .padding(innerPadding),
            contentPadding = PaddingValues(SoftSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SoftSectionHeader(
                    title = "Habits",
                    subtitle = "Gentle daily consistency without perfection pressure",
                    scriptAccent = "daily rituals"
                )
            }

            // Progress summary + day selector
            item {
                PixelDiaryWindowCard(
                    title = "HABIT_METER.LOG",
                    icon = { PixelFlowerIcon(size = 13.dp) },
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            PixelMicroLabel(text = "Selected Day")
                            Spacer(Modifier.height(3.dp))
                            PixelCounterLabel(
                                text = "${completedSet.size}/${filteredHabits.size} DONE",
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            PixelMicroLabel(text = "7-Day Rate")
                            Spacer(Modifier.height(3.dp))
                            PixelCounterLabel(text = "$weeklyRate%")
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            PixelMicroLabel(text = "30-Day Rate")
                            Spacer(Modifier.height(3.dp))
                            PixelCounterLabel(text = "$monthlyRate%")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val dayProgress = if (filteredHabits.isEmpty()) 0f else completedSet.size.toFloat() / filteredHabits.size.toFloat()
                    SoftProgressBar(progress = dayProgress)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { selectedDate = selectedDate.minusDays(1) }) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous day")
                        }
                        Text(
                            text = if (selectedDate == today) "Today ($selectedDate)" else selectedDate.toString(),
                            style = MaterialTheme.typography.labelLarge
                        )
                        IconButton(
                            onClick = { if (selectedDate.isBefore(today)) selectedDate = selectedDate.plusDays(1) },
                            enabled = selectedDate.isBefore(today)
                        ) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next day")
                        }
                    }
                }
            }

            // Category filter row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    allCategories.forEach { cat ->
                        BlushChip(
                            label = cat,
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat }
                        )
                    }
                }
            }

            if (filteredHabits.isEmpty()) {
                item {
                    SoftEmptyState(
                        icon = Icons.Rounded.Spa,
                        title = "No habits in this category yet",
                        message = "Create your own custom habits across Health, Faith, Study, Personal Growth, Lifestyle, or any custom category.",
                        actionLabel = "Add First Habit",
                        onAction = { showAddDialog = true }
                    )
                }
            } else {
                items(filteredHabits, key = { it.id }) { habit ->
                    val isDone = habit.id in completedSet
                    val streak = remember(data.habitLogs, habit.id, today) {
                        ChallengeStatsCalculator.calculateHabitStreak(habit.id, data.habitLogs, today)
                    }
                    JournalCard(
                        modifier = Modifier.testTag("habit_card_${habit.id}"),
                        onClick = { viewModel.toggleHabitForDate(habit.id, selectedDate, isDone) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SoftCheckCircle(
                                checked = isDone,
                                onToggle = { viewModel.toggleHabitForDate(habit.id, selectedDate, isDone) }
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = habit.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                                    textDecoration = if (isDone) TextDecoration.LineThrough else null
                                )
                                if (habit.description.isNotBlank()) {
                                    Text(
                                        text = habit.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SoftBadgePill(label = habit.category, tone = SoftBadgeTone.BLUSH)
                                    SoftBadgePill(label = habit.frequency, tone = SoftBadgeTone.LAVENDER)
                                    if (streak > 0) {
                                        SoftBadgePill(label = "${streak}d streak", tone = SoftBadgeTone.SAGE)
                                    }
                                    if (habit.reminderTime.isNotBlank()) {
                                        SoftBadgePill(label = habit.reminderTime, tone = SoftBadgeTone.PEACH)
                                    }
                                }
                            }
                            IconButton(
                                onClick = { editingHabit = habit },
                                modifier = Modifier.testTag("edit_habit_${habit.id}")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit habit")
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showAddDialog || editingHabit != null) {
        HabitEditorDialog(
            habit = editingHabit,
            defaultCategories = defaultCategories + customCategories,
            onDismiss = {
                showAddDialog = false
                editingHabit = null
            },
            onSave = { title, desc, cat, freq, rem ->
                viewModel.saveHabit(
                    existingId = editingHabit?.id,
                    title = title,
                    description = desc,
                    category = cat,
                    frequency = freq,
                    reminderTime = rem,
                    sortOrder = editingHabit?.sortOrder ?: data.habits.size
                )
                showAddDialog = false
                editingHabit = null
            },
            onRequestDelete = editingHabit?.let { h ->
                { pendingDeleteHabit = h }
            }
        )
    }

    if (pendingDeleteHabit != null) {
        val target = pendingDeleteHabit!!
        SoftConfirmDialog(
            title = "Delete Habit?",
            message = "Are you sure you want to remove \"${target.title}\"? Your past completion dates stay safely recorded.",
            onConfirm = {
                viewModel.deleteHabit(target.id)
                pendingDeleteHabit = null
                editingHabit = null
            },
            onDismiss = { pendingDeleteHabit = null }
        )
    }
}

@Composable
private fun HabitEditorDialog(
    habit: Habit?,
    defaultCategories: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit,
    onRequestDelete: (() -> Unit)?
) {
    var title by remember { mutableStateOf(habit?.title ?: "") }
    var attempted by remember { mutableStateOf(false) }
    var desc by remember { mutableStateOf(habit?.description ?: "") }
    var category by remember { mutableStateOf(habit?.category ?: "Health") }
    var customCat by remember { mutableStateOf("") }
    var frequency by remember { mutableStateOf(habit?.frequency ?: "Daily") }
    var reminder by remember { mutableStateOf(habit?.reminderTime ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(if (habit == null) "New Habit" else "Edit Habit", style = MaterialTheme.typography.headlineMedium) },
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
                    label = "Habit name",
                    errorText = if (attempted && title.isBlank()) "Habit name is required" else null
                )
                SoftTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = "Description (optional)",
                    singleLine = false
                )
                Text("Category", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    defaultCategories.distinct().forEach { c ->
                        BlushChip(label = c, selected = category == c && customCat.isBlank(), onClick = {
                            category = c
                            customCat = ""
                        })
                    }
                }
                SoftTextField(
                    value = customCat,
                    onValueChange = { customCat = it },
                    label = "Or custom category"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SoftTextField(
                        value = frequency,
                        onValueChange = { frequency = it },
                        label = "Frequency",
                        modifier = Modifier.weight(1f)
                    )
                    SoftTextField(
                        value = reminder,
                        onValueChange = { reminder = it },
                        label = "Reminder (e.g. 08:30)",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (onRequestDelete != null) {
                    TextButton(
                        onClick = onRequestDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Delete")
                    }
                }
                Button(
                    onClick = {
                        attempted = true
                        if (title.isNotBlank()) {
                            val finalCat = customCat.trim().ifBlank { category }
                            onSave(title, desc, finalCat, frequency, reminder)
                        }
                    }
                ) {
                    Text("Save")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
