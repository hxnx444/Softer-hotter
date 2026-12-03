package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.ui.unit.dp
import com.example.domain.SeedDefaults
import com.example.model.WorkoutExercise
import com.example.model.WorkoutLog
import com.example.model.WorkoutRoutine
import com.example.ui.components.*
import com.example.ui.theme.SoftSpacing
import com.example.ui.theme.journalColors
import com.example.ui.viewmodel.SoftHotterAppData
import com.example.ui.viewmodel.SoftHotterViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID

@Composable
fun WorkoutScreen(
    data: SoftHotterAppData,
    viewModel: SoftHotterViewModel
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val routines = data.workoutRoutines
    val workoutA = routines.firstOrNull { it.code == "A" } ?: routines.firstOrNull()
    val workoutBAndMore = routines.filter { it.id != workoutA?.id }

    var editingRoutine by remember { mutableStateOf<WorkoutRoutine?>(null) }
    var showCreateRoutine by remember { mutableStateOf(false) }
    var loggingRoutine by remember { mutableStateOf<WorkoutRoutine?>(null) }
    var pendingDeleteRoutine by remember { mutableStateOf<WorkoutRoutine?>(null) }
    var pendingDeleteLog by remember { mutableStateOf<WorkoutLog?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .diaryPixelBackground()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SoftSpacing.lg, vertical = 8.dp)
        ) {
            SoftSegmentedTabs(
                tabs = listOf("Workout A", "Workout B+", "Schedule"),
                selectedIndex = selectedTab,
                onSelectTab = { selectedTab = it },
                testTagPrefix = "workout_tab"
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(SoftSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    item {
                        SoftSectionHeader(
                            title = workoutA?.title ?: "Workout A: Glutes + Core + Calves",
                            subtitle = "Adjust intensity gently anytime—never auto-increased",
                            scriptAccent = "gentle strength"
                        )
                    }
                    if (workoutA != null) {
                        item {
                            RoutineDetailCard(
                                routine = workoutA,
                                viewModel = viewModel,
                                onEditMeta = { editingRoutine = workoutA },
                                onLogSession = { loggingRoutine = workoutA }
                            )
                        }
                    }
                }
                1 -> {
                    item {
                        SoftSectionHeader(
                            title = "Arms + Core & Custom Routines",
                            subtitle = "Add exercises, edit sets/reps, or build new routines",
                            action = {
                                FilledTonalButton(onClick = { showCreateRoutine = true }) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Routine")
                                }
                            }
                        )
                    }
                    items(workoutBAndMore, key = { it.id }) { routine ->
                        RoutineDetailCard(
                            routine = routine,
                            viewModel = viewModel,
                            onEditMeta = { editingRoutine = routine },
                            onLogSession = { loggingRoutine = routine }
                        )
                    }
                }
                else -> {
                    item {
                        val today = LocalDate.now()
                        val weekLogs = data.workoutLogs.count {
                            val d = runCatching { LocalDate.parse(it.date) }.getOrNull()
                            d != null && !d.isBefore(today.minusDays(6))
                        }
                        val monthLogs = data.workoutLogs.count {
                            val d = runCatching { LocalDate.parse(it.date) }.getOrNull()
                            d != null && !d.isBefore(today.minusDays(29))
                        }
                        SoftSectionHeader(
                            title = "Schedule & Progress",
                            subtitle = "Initial: Mon (A), Thu (A), Sat (B) • Fully editable",
                            pixelTag = "WORKOUT LOG"
                        )
                        PixelDiaryWindowCard(
                            title = "MOVEMENT_STATS.LOG",
                            icon = { PixelDumbbellIcon(size = 18.dp) },
                            headerColor = MaterialTheme.journalColors.peachContainer,
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceAround
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    PixelMicroLabel(text = "Total Logged")
                                    Spacer(Modifier.height(4.dp))
                                    PixelCounterLabel(text = "${data.workoutLogs.size}")
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    PixelMicroLabel(text = "Last 7 Days")
                                    Spacer(Modifier.height(4.dp))
                                    PixelCounterLabel(text = "$weekLogs")
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    PixelMicroLabel(text = "Last 30 Days")
                                    Spacer(Modifier.height(4.dp))
                                    PixelCounterLabel(text = "$monthLogs")
                                }
                            }
                        }
                    }

                    items((1..7).toList()) { dow ->
                        val sched = data.workoutSchedule.firstOrNull { it.dayOfWeek == dow }
                        val dayName = DayOfWeek.of(dow).getDisplayName(TextStyle.FULL, Locale.getDefault())
                        var showPicker by remember { mutableStateOf(false) }

                        JournalCard(onClick = { showPicker = true }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(dayName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = sched?.label ?: "Rest Day",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (sched?.restDay == false) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = { showPicker = true }) { Text("Change") }
                            }
                        }

                        if (showPicker) {
                            AlertDialog(
                                onDismissRequest = { showPicker = false },
                                shape = MaterialTheme.shapes.large,
                                containerColor = MaterialTheme.colorScheme.surface,
                                title = { Text("$dayName Workout", style = MaterialTheme.typography.headlineMedium) },
                                text = {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 460.dp)
                                            .verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        routines.forEach { r ->
                                            OutlinedButton(
                                                onClick = {
                                                    viewModel.updateWorkoutScheduleDay(dow, r.id, r.title, false)
                                                    showPicker = false
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            ) { Text(r.title) }
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                viewModel.updateWorkoutScheduleDay(dow, "", "Gentle Movement / Walk", true)
                                                showPicker = false
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) { Text("Gentle Movement / Walk") }
                                        OutlinedButton(
                                            onClick = {
                                                viewModel.updateWorkoutScheduleDay(dow, "", "Rest & Recovery", true)
                                                showPicker = false
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) { Text("Rest & Recovery") }
                                    }
                                },
                                confirmButton = {
                                    TextButton(onClick = { showPicker = false }) { Text("Close") }
                                }
                            )
                        }
                    }

                    item {
                        SoftSectionHeader(title = "Workout History", subtitle = "Recorded sessions & recovery notes")
                    }
                    if (data.workoutLogs.isEmpty()) {
                        item {
                            SoftEmptyState(
                                icon = Icons.Rounded.FitnessCenter,
                                title = "No workouts logged yet",
                                message = "Tap 'Log Session' inside Workout A or B whenever you finish a session."
                            )
                        }
                    } else {
                        items(data.workoutLogs, key = { it.id }) { log ->
                            JournalCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(log.routineTitle, style = MaterialTheme.typography.titleSmall)
                                        Text("${log.date} • ${log.durationMinutes} min • Energy: ${log.energyLevel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (log.notes.isNotBlank()) {
                                            Text(log.notes, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    IconButton(onClick = { pendingDeleteLog = log }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete log")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateRoutine || editingRoutine != null) {
        val target = editingRoutine
        var title by remember(target) { mutableStateOf(target?.title ?: "") }
        var attempted by remember(target) { mutableStateOf(false) }
        var focus by remember(target) { mutableStateOf(target?.focus ?: "") }
        var durationStr by remember(target) { mutableStateOf((target?.durationMinutes ?: 25).toString()) }
        var notes by remember(target) { mutableStateOf(target?.notes ?: "") }
        val durationVal = durationStr.toIntOrNull()

        AlertDialog(
            onDismissRequest = {
                showCreateRoutine = false
                editingRoutine = null
            },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(if (target == null) "New Workout Routine" else "Edit Workout", style = MaterialTheme.typography.headlineMedium) },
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
                        label = "Routine Title",
                        errorText = if (attempted && title.isBlank()) "Routine title is required" else null
                    )
                    SoftTextField(value = focus, onValueChange = { focus = it }, label = "Focus")
                    SoftTextField(
                        value = durationStr,
                        onValueChange = { durationStr = it.filter(Char::isDigit) },
                        label = "Duration (minutes)",
                        errorText = if (attempted && (durationVal == null || durationVal <= 0)) "Enter minutes > 0" else null
                    )
                    SoftTextField(value = notes, onValueChange = { notes = it }, label = "Notes", singleLine = false)
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (target != null && routines.size > 1) {
                        TextButton(
                            onClick = { pendingDeleteRoutine = target },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) { Text("Delete") }
                    }
                    Button(
                        onClick = {
                            attempted = true
                            if (title.isNotBlank() && durationVal != null && durationVal > 0) {
                                val existingEx = if (target != null) SeedDefaults.decodeExercises(target.exercisesJson) else emptyList()
                                viewModel.saveWorkoutRoutine(
                                    existingId = target?.id,
                                    code = target?.code ?: "C",
                                    title = title,
                                    focus = focus,
                                    durationMinutes = durationVal,
                                    notes = notes,
                                    exercises = existingEx,
                                    sortOrder = target?.sortOrder ?: routines.size
                                )
                                showCreateRoutine = false
                                editingRoutine = null
                            }
                        }
                    ) { Text("Save") }
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateRoutine = false; editingRoutine = null }) { Text("Cancel") }
            }
        )
    }

    if (pendingDeleteRoutine != null) {
        val target = pendingDeleteRoutine!!
        SoftConfirmDialog(
            title = "Delete Routine?",
            message = "Delete \"${target.title}\"? Your logged workout history will stay intact.",
            onConfirm = {
                viewModel.deleteWorkoutRoutine(target.id)
                pendingDeleteRoutine = null
                editingRoutine = null
            },
            onDismiss = { pendingDeleteRoutine = null }
        )
    }

    if (pendingDeleteLog != null) {
        val log = pendingDeleteLog!!
        SoftConfirmDialog(
            title = "Delete Workout Log?",
            message = "Remove the ${log.date} session for \"${log.routineTitle}\"?",
            onConfirm = {
                viewModel.deleteWorkoutLog(log.id)
                pendingDeleteLog = null
            },
            onDismiss = { pendingDeleteLog = null }
        )
    }

    if (loggingRoutine != null) {
        val r = loggingRoutine!!
        var energy by remember { mutableStateOf("Medium") }
        var durationStr by remember { mutableStateOf(r.durationMinutes.toString()) }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { loggingRoutine = null },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Log ${r.title}", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("How was your energy today?", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Low", "Medium", "High").forEach { e ->
                            BlushChip(label = e, selected = energy == e, onClick = { energy = e })
                        }
                    }
                    SoftTextField(
                        value = durationStr,
                        onValueChange = { durationStr = it.filter(Char::isDigit) },
                        label = "Actual duration (min)"
                    )
                    SoftTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = "Personal notes / recovery feel",
                        singleLine = false
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.logWorkoutSession(
                        LocalDate.now(), r.id, r.title,
                        durationStr.toIntOrNull() ?: r.durationMinutes, energy, notes
                    )
                    loggingRoutine = null
                }) { Text("Complete Workout") }
            },
            dismissButton = {
                TextButton(onClick = { loggingRoutine = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun RoutineDetailCard(
    routine: WorkoutRoutine,
    viewModel: SoftHotterViewModel,
    onEditMeta: () -> Unit,
    onLogSession: () -> Unit
) {
    val exercises = remember(routine.exercisesJson) { SeedDefaults.decodeExercises(routine.exercisesJson) }
    var editingExercise by remember { mutableStateOf<WorkoutExercise?>(null) }
    var showAddExercise by remember { mutableStateOf(false) }
    var pendingRemoveExercise by remember { mutableStateOf<WorkoutExercise?>(null) }

    fun persistExercises(updated: List<WorkoutExercise>) {
        viewModel.saveWorkoutRoutine(
            existingId = routine.id,
            code = routine.code,
            title = routine.title,
            focus = routine.focus,
            durationMinutes = routine.durationMinutes,
            notes = routine.notes,
            exercises = updated,
            sortOrder = routine.sortOrder
        )
    }

    JournalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(routine.title, style = MaterialTheme.typography.titleLarge)
                if (routine.focus.isNotBlank()) {
                    Text(routine.focus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(6.dp))
                SoftBadgePill(label = "${routine.durationMinutes} min", tone = SoftBadgeTone.PEACH)
            }
            IconButton(onClick = onEditMeta) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit routine details")
            }
        }
        if (routine.notes.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(routine.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(12.dp))

        exercises.forEachIndexed { idx, ex ->
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.journalColors.blushCard.copy(alpha = 0.5f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${idx + 1}. ${ex.name}", style = MaterialTheme.typography.titleSmall)
                        Text("${ex.sets} sets • ${ex.reps}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        if (ex.notes.isNotBlank()) {
                            Text(ex.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (idx > 0) {
                        IconButton(onClick = {
                            val list = exercises.toMutableList()
                            val temp = list[idx - 1]
                            list[idx - 1] = list[idx]
                            list[idx] = temp
                            persistExercises(list)
                        }) {
                            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move up")
                        }
                    }
                    if (idx < exercises.lastIndex) {
                        IconButton(onClick = {
                            val list = exercises.toMutableList()
                            val temp = list[idx + 1]
                            list[idx + 1] = list[idx]
                            list[idx] = temp
                            persistExercises(list)
                        }) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move down")
                        }
                    }
                    IconButton(onClick = { editingExercise = ex }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit exercise")
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SoftOutlinedButton(
                text = "Add Exercise",
                onClick = { showAddExercise = true },
                icon = Icons.Rounded.Add,
                modifier = Modifier.weight(1f)
            )
            SoftPrimaryButton(
                text = "Log Session",
                onClick = onLogSession,
                icon = Icons.Rounded.Check,
                modifier = Modifier
                    .weight(1f)
                    .testTag("log_workout_${routine.code}")
            )
        }
    }

    if (showAddExercise || editingExercise != null) {
        val target = editingExercise
        var name by remember(target) { mutableStateOf(target?.name ?: "") }
        var attempted by remember(target) { mutableStateOf(false) }
        var setsStr by remember(target) { mutableStateOf((target?.sets ?: 3).toString()) }
        var reps by remember(target) { mutableStateOf(target?.reps ?: "12 reps") }
        var notes by remember(target) { mutableStateOf(target?.notes ?: "") }

        AlertDialog(
            onDismissRequest = { showAddExercise = false; editingExercise = null },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(if (target == null) "Add Exercise" else "Edit / Replace Exercise", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SoftTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = "Exercise name",
                        errorText = if (attempted && name.isBlank()) "Exercise name is required" else null
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SoftTextField(value = setsStr, onValueChange = { setsStr = it.filter(Char::isDigit) }, label = "Sets", modifier = Modifier.weight(1f))
                        SoftTextField(value = reps, onValueChange = { reps = it }, label = "Reps", modifier = Modifier.weight(1f))
                    }
                    SoftTextField(value = notes, onValueChange = { notes = it }, label = "Form or recovery note", singleLine = false)
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (target != null) {
                        TextButton(
                            onClick = { pendingRemoveExercise = target },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) { Text("Remove") }
                    }
                    Button(
                        onClick = {
                            attempted = true
                            if (name.isNotBlank()) {
                                val newEx = WorkoutExercise(
                                    id = target?.id ?: "ex_${UUID.randomUUID().toString().take(6)}",
                                    name = name.trim(),
                                    sets = (setsStr.toIntOrNull() ?: 3).coerceAtLeast(1),
                                    reps = reps.trim().ifBlank { "12 reps" },
                                    notes = notes.trim()
                                )
                                val updated = if (target == null) exercises + newEx else exercises.map { if (it.id == target.id) newEx else it }
                                persistExercises(updated)
                                showAddExercise = false
                                editingExercise = null
                            }
                        }
                    ) { Text("Save") }
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddExercise = false; editingExercise = null }) { Text("Cancel") }
            }
        )
    }

    if (pendingRemoveExercise != null) {
        val target = pendingRemoveExercise!!
        SoftConfirmDialog(
            title = "Remove Exercise?",
            message = "Remove \"${target.name}\" from ${routine.title}?",
            confirmLabel = "Remove",
            onConfirm = {
                persistExercises(exercises.filterNot { it.id == target.id })
                pendingRemoveExercise = null
                editingExercise = null
            },
            onDismiss = { pendingRemoveExercise = null }
        )
    }
}
