package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.WeeklyReset
import com.example.ui.components.*
import com.example.ui.theme.SoftSpacing
import com.example.ui.viewmodel.MimiViewModel
import com.example.ui.viewmodel.SoftHotterAppData
import com.example.ui.viewmodel.SoftHotterViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

@Composable
fun WeeklyResetScreen(
    data: SoftHotterAppData,
    viewModel: SoftHotterViewModel,
    mimiViewModel: MimiViewModel
) {
    val activeMonday = remember {
        LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
    val weekKey = activeMonday.toString()
    val saved = data.weeklyResets.firstOrNull { it.weekStartDate == weekKey }
    val isBusy by mimiViewModel.isBusy.collectAsState()

    var wentWell by remember(weekKey) { mutableStateOf(saved?.wentWell ?: "") }
    var accomplished by remember(weekKey) { mutableStateOf(saved?.accomplished ?: "") }
    var habitsMaintained by remember(weekKey) { mutableStateOf(saved?.habitsMaintained ?: "") }
    var difficult by remember(weekKey) { mutableStateOf(saved?.difficult ?: "") }
    var improve by remember(weekKey) { mutableStateOf(saved?.improve ?: "") }

    var p1 by remember(weekKey) { mutableStateOf(saved?.priorityOne ?: "") }
    var p2 by remember(weekKey) { mutableStateOf(saved?.priorityTwo ?: "") }
    var p3 by remember(weekKey) { mutableStateOf(saved?.priorityThree ?: "") }
    var deadlines by remember(weekKey) { mutableStateOf(saved?.deadlines ?: "") }
    var appointments by remember(weekKey) { mutableStateOf(saved?.appointments ?: "") }
    var studyGoals by remember(weekKey) { mutableStateOf(saved?.studyGoals ?: "") }
    var workoutPlans by remember(weekKey) { mutableStateOf(saved?.workoutPlans ?: "") }
    var selfCarePriorities by remember(weekKey) { mutableStateOf(saved?.selfCarePriorities ?: "") }
    var personalGoals by remember(weekKey) { mutableStateOf(saved?.personalGoals ?: "") }
    var hydrated by remember(weekKey) { mutableStateOf(saved != null) }

    LaunchedEffect(weekKey, saved?.weekStartDate) {
        if (!hydrated && saved != null) {
            wentWell = saved.wentWell
            accomplished = saved.accomplished
            habitsMaintained = saved.habitsMaintained
            difficult = saved.difficult
            improve = saved.improve
            p1 = saved.priorityOne
            p2 = saved.priorityTwo
            p3 = saved.priorityThree
            deadlines = saved.deadlines
            appointments = saved.appointments
            studyGoals = saved.studyGoals
            workoutPlans = saved.workoutPlans
            selfCarePriorities = saved.selfCarePriorities
            personalGoals = saved.personalGoals
            hydrated = true
        }
    }

    fun currentModel() = WeeklyReset(
        id = weekKey,
        weekStartDate = weekKey,
        wentWell = wentWell,
        accomplished = accomplished,
        habitsMaintained = habitsMaintained,
        difficult = difficult,
        improve = improve,
        priorityOne = p1,
        priorityTwo = p2,
        priorityThree = p3,
        deadlines = deadlines,
        appointments = appointments,
        studyGoals = studyGoals,
        workoutPlans = workoutPlans,
        selfCarePriorities = selfCarePriorities,
        personalGoals = personalGoals,
        mimiSuggestion = saved?.mimiSuggestion ?: "",
        syncedToPlanner = saved?.syncedToPlanner ?: false
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(SoftSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SoftSectionHeader(
                    title = "Weekly Reset",
                    subtitle = "Week of $weekKey • Reflect, adjust, and sync to Planner",
                    scriptAccent = "sunday reset"
                )
            }

            item {
                JournalCard {
                    Text("1. Looking Back", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    SoftTextField(value = wentWell, onValueChange = { wentWell = it }, label = "What went well?", singleLine = false)
                    Spacer(Modifier.height(6.dp))
                    SoftTextField(value = accomplished, onValueChange = { accomplished = it }, label = "What was accomplished?", singleLine = false)
                    Spacer(Modifier.height(6.dp))
                    SoftTextField(value = habitsMaintained, onValueChange = { habitsMaintained = it }, label = "Which habits were maintained?", singleLine = false)
                    Spacer(Modifier.height(6.dp))
                    SoftTextField(value = difficult, onValueChange = { difficult = it }, label = "What felt difficult?", singleLine = false)
                    Spacer(Modifier.height(6.dp))
                    SoftTextField(value = improve, onValueChange = { improve = it }, label = "What to adjust gently?", singleLine = false)
                }
            }

            item {
                JournalCard {
                    Text("2. Looking Ahead", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    SoftTextField(value = p1, onValueChange = { p1 = it }, label = "Top Priority #1")
                    Spacer(Modifier.height(6.dp))
                    SoftTextField(value = p2, onValueChange = { p2 = it }, label = "Top Priority #2")
                    Spacer(Modifier.height(6.dp))
                    SoftTextField(value = p3, onValueChange = { p3 = it }, label = "Top Priority #3")
                    Spacer(Modifier.height(6.dp))
                    SoftTextField(value = deadlines, onValueChange = { deadlines = it }, label = "Deadlines", singleLine = false)
                    Spacer(Modifier.height(6.dp))
                    SoftTextField(value = appointments, onValueChange = { appointments = it }, label = "Appointments", singleLine = false)
                    Spacer(Modifier.height(6.dp))
                    SoftTextField(value = studyGoals, onValueChange = { studyGoals = it }, label = "AI Studio Study Goals", singleLine = false)
                    Spacer(Modifier.height(6.dp))
                    SoftTextField(value = workoutPlans, onValueChange = { workoutPlans = it }, label = "Workout Plans", singleLine = false)
                    Spacer(Modifier.height(6.dp))
                    SoftTextField(value = selfCarePriorities, onValueChange = { selfCarePriorities = it }, label = "Self-Care Priorities", singleLine = false)
                    Spacer(Modifier.height(6.dp))
                    SoftTextField(value = personalGoals, onValueChange = { personalGoals = it }, label = "Personal Goals", singleLine = false)
                }
            }

            item {
                BlushCard {
                    Text("3. Mimi Realistic Plan Review", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Mimi reviews your week and proposes a gentle plan—nothing syncs to your Weekly Planner unless you approve.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!saved?.mimiSuggestion.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(saved!!.mimiSuggestion, style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val model = currentModel()
                                viewModel.saveWeeklyReset(model)
                                mimiViewModel.generateWeeklyResetAdvice(model, data) { err -> viewModel.showToast(err) }
                            },
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            if (isBusy) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            else Text("Ask Mimi")
                        }
                        Button(
                            onClick = {
                                val model = currentModel()
                                viewModel.saveWeeklyReset(model)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("save_weekly_reset_button")
                        ) {
                            Text("Save Reset")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    FilledTonalButton(
                        onClick = {
                            val model = currentModel()
                            viewModel.saveWeeklyReset(model)
                            viewModel.syncWeeklyResetToPlanner(model, data.plannerTasks)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("sync_weekly_reset_button")
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Approve & Sync Priorities to Weekly Planner")
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
