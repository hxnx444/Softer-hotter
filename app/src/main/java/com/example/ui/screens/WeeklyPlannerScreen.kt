package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PlannerTask
import com.example.ui.components.*
import com.example.ui.theme.DancingScriptFamily
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.viewmodel.SoftHotterAppData
import com.example.ui.viewmodel.SoftHotterViewModel
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

@Composable
fun WeeklyPlannerScreen(
    data: SoftHotterAppData,
    viewModel: SoftHotterViewModel
) {
    val currentMonday = remember {
        LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
    var weekOffset by remember { mutableIntStateOf(0) }
    val activeMonday = currentMonday.plusWeeks(weekOffset.toLong())
    val activeWeekKey = activeMonday.toString()

    val weekTasks = data.plannerTasks.filter { it.weekStartDate == activeWeekKey }
    val savedNote = data.weekNotes.firstOrNull { it.weekStartDate == activeWeekKey }?.content ?: ""
    var noteDraft by remember(activeWeekKey) { mutableStateOf(savedNote) }
    var hydratedForWeek by remember(activeWeekKey) { mutableStateOf(savedNote.isNotEmpty()) }

    LaunchedEffect(activeWeekKey, savedNote) {
        if (!hydratedForWeek && savedNote.isNotEmpty()) {
            noteDraft = savedNote
            hydratedForWeek = true
        }
    }

    // Auto-save weekly notes cleanly with a short debounce so nothing gets lost on navigation
    LaunchedEffect(activeWeekKey, noteDraft) {
        if (noteDraft != savedNote) {
            delay(750L)
            viewModel.saveWeekNote(activeWeekKey, noteDraft)
        }
    }

    var addingDayIdx by remember { mutableStateOf<Int?>(null) }
    var editingTask by remember { mutableStateOf<PlannerTask?>(null) }
    var pendingDeleteTask by remember { mutableStateOf<PlannerTask?>(null) }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("MMM d") }
    val weekRangeLabel = "${activeMonday.format(dateFormatter)} – ${activeMonday.plusDays(6).format(dateFormatter)}"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "W E E K L Y   P L A N N E R",
            fontFamily = PlayfairDisplayFamily,
            fontSize = 20.sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = 2.5.sp,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            IconButton(
                onClick = { weekOffset-- },
                modifier = Modifier.testTag("planner_prev_week")
            ) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous week")
            }
            Text(
                text = if (weekOffset == 0) "This Week • $weekRangeLabel" else weekRangeLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            IconButton(
                onClick = { weekOffset++ },
                modifier = Modifier.testTag("planner_next_week")
            ) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next week")
            }
        }
        Spacer(Modifier.height(10.dp))

        val borderColor = MaterialTheme.colorScheme.outlineVariant
        val dayLabels = listOf(
            "M O N D A Y",
            "T U E S D A Y",
            "W E D N E S D A Y",
            "T H U R S D A Y",
            "F R I D A Y",
            "S A T U R D A Y",
            "S U N D A Y"
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 820.dp)
                .border(1.dp, borderColor),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column {
                val pairs = listOf(0 to 1, 2 to 3, 4 to 5)
                pairs.forEach { (leftIdx, rightIdx) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        PlannerDayCell(
                            dayTitle = dayLabels[leftIdx],
                            dateLabel = activeMonday.plusDays(leftIdx.toLong()).format(dateFormatter),
                            tasks = weekTasks.filter { it.dayIndex == leftIdx },
                            onAdd = { addingDayIdx = leftIdx },
                            onToggle = { t -> viewModel.updatePlannerTask(t.id, t.title, !t.completed, t.priority) },
                            onEdit = { t -> editingTask = t },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(borderColor)
                        )
                        PlannerDayCell(
                            dayTitle = dayLabels[rightIdx],
                            dateLabel = activeMonday.plusDays(rightIdx.toLong()).format(dateFormatter),
                            tasks = weekTasks.filter { it.dayIndex == rightIdx },
                            onAdd = { addingDayIdx = rightIdx },
                            onToggle = { t -> viewModel.updatePlannerTask(t.id, t.title, !t.completed, t.priority) },
                            onEdit = { t -> editingTask = t },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = borderColor)
                }

                // Row 4: Sunday | notes
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    PlannerDayCell(
                        dayTitle = dayLabels[6],
                        dateLabel = activeMonday.plusDays(6).format(dateFormatter),
                        tasks = weekTasks.filter { it.dayIndex == 6 },
                        onAdd = { addingDayIdx = 6 },
                        onToggle = { t -> viewModel.updatePlannerTask(t.id, t.title, !t.completed, t.priority) },
                        onEdit = { t -> editingTask = t },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(borderColor)
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 165.dp)
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "notes",
                                fontFamily = DancingScriptFamily,
                                fontSize = 24.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = if (noteDraft != savedNote) "Saving..." else "Saved",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        OutlinedTextField(
                            value = noteDraft,
                            onValueChange = { noteDraft = it },
                            placeholder = {
                                Text(
                                    "Weekly reminders, intentions, or soft notes...",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            textStyle = MaterialTheme.typography.bodySmall,
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                focusedBorderColor = MaterialTheme.colorScheme.primary
                            ),
                            minLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("planner_notes_input")
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (addingDayIdx != null || editingTask != null) {
        val target = editingTask
        var title by remember(target, addingDayIdx) { mutableStateOf(target?.title ?: "") }
        var attempted by remember(target, addingDayIdx) { mutableStateOf(false) }
        var isPriority by remember(target, addingDayIdx) { mutableStateOf(target?.priority ?: false) }

        AlertDialog(
            onDismissRequest = { addingDayIdx = null; editingTask = null },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(if (target == null) "Add Task" else "Edit Task", style = MaterialTheme.typography.headlineMedium) },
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
                        label = "Task title",
                        errorText = if (attempted && title.isBlank()) "Task title is required" else null
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { isPriority = !isPriority }
                    ) {
                        Checkbox(checked = isPriority, onCheckedChange = { isPriority = it })
                        Text("Mark as priority (shows on Home)")
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (target != null) {
                        TextButton(
                            onClick = { pendingDeleteTask = target },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) { Text("Delete") }
                    }
                    Button(
                        onClick = {
                            attempted = true
                            if (title.isNotBlank()) {
                                if (target == null && addingDayIdx != null) {
                                    viewModel.addPlannerTask(activeWeekKey, addingDayIdx!!, title, isPriority)
                                } else if (target != null) {
                                    viewModel.updatePlannerTask(target.id, title, target.completed, isPriority)
                                }
                                addingDayIdx = null
                                editingTask = null
                            }
                        }
                    ) { Text("Save") }
                }
            },
            dismissButton = {
                TextButton(onClick = { addingDayIdx = null; editingTask = null }) { Text("Cancel") }
            }
        )
    }

    if (pendingDeleteTask != null) {
        val t = pendingDeleteTask!!
        SoftConfirmDialog(
            title = "Delete Task?",
            message = "Remove \"${t.title}\" from your planner?",
            onConfirm = {
                viewModel.deletePlannerTask(t.id)
                pendingDeleteTask = null
                editingTask = null
            },
            onDismiss = { pendingDeleteTask = null }
        )
    }
}

@Composable
private fun PlannerDayCell(
    dayTitle: String,
    dateLabel: String,
    tasks: List<PlannerTask>,
    onAdd: () -> Unit,
    onToggle: (PlannerTask) -> Unit,
    onEdit: (PlannerTask) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 165.dp)
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = dayTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onAdd,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add task to $dayTitle",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        if (tasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 76.dp)
                    .clickable(onClick = onAdd),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = "+ Tap to add task",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                tasks.forEach { task ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEdit(task) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SoftCheckCircle(
                            checked = task.completed,
                            onToggle = { onToggle(task) }
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = (if (task.priority) "★ " else "") + task.title,
                            style = MaterialTheme.typography.bodySmall.copy(
                                textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
