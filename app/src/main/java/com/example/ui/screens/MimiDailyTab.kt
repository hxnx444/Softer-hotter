package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MimiDailySuggestionCard
import com.example.domain.MimiContextBuilder
import com.example.domain.SeedDefaults
import com.example.model.MimiMode
import com.example.ui.components.*
import com.example.ui.theme.SoftSpacing
import com.example.ui.theme.journalColors
import com.example.ui.viewmodel.MimiPlanUiState
import com.example.ui.viewmodel.MimiViewModel
import com.example.ui.viewmodel.SoftHotterAppData
import com.example.ui.viewmodel.SoftHotterViewModel
import java.time.LocalDate

@Composable
fun MimiDailyTab(
    data: SoftHotterAppData,
    mimiViewModel: MimiViewModel,
    softHotterViewModel: SoftHotterViewModel,
    onLaunchChatPrompt: (MimiMode, String) -> Unit
) {
    val today = remember { LocalDate.now() }
    val todayStr = today.toString()
    val todayCheckIn = data.mimiCheckIns.firstOrNull { it.date == todayStr }
    val prefs = data.mimiPreferences

    val planState by mimiViewModel.planState.collectAsState()
    val dailySuggestions by mimiViewModel.dailySuggestions.collectAsState()
    val suggestionsLoading by mimiViewModel.suggestionsLoading.collectAsState()
    val suggestionsError by mimiViewModel.suggestionsError.collectAsState()
    val weeklySummaryText by mimiViewModel.weeklySummaryText.collectAsState()
    val weeklySummaryLoading by mimiViewModel.weeklySummaryLoading.collectAsState()
    val weeklySummaryError by mimiViewModel.weeklySummaryError.collectAsState()

    var intentionDraft by remember(todayStr) { mutableStateOf(todayCheckIn?.dailyIntention ?: "") }
    var hydratedIntention by remember(todayStr) { mutableStateOf(todayCheckIn != null) }
    LaunchedEffect(todayCheckIn?.dailyIntention) {
        if (!hydratedIntention && todayCheckIn != null) {
            intentionDraft = todayCheckIn.dailyIntention
            hydratedIntention = true
        }
    }

    var mood by remember(todayStr) { mutableStateOf(todayCheckIn?.mood ?: "Calm") }
    var energy by remember(todayStr) { mutableStateOf(todayCheckIn?.energy ?: "Medium") }
    var dayType by remember(todayStr) { mutableStateOf(todayCheckIn?.preferredDayType ?: "Balanced") }
    var plans by remember(todayStr) { mutableStateOf(todayCheckIn?.importantPlans ?: "") }
    var deadlines by remember(todayStr) { mutableStateOf(todayCheckIn?.deadlines ?: "") }
    var notes by remember(todayStr) { mutableStateOf(todayCheckIn?.notes ?: "") }
    var hydratedMorning by remember(todayStr) { mutableStateOf(todayCheckIn != null) }

    LaunchedEffect(todayCheckIn?.date) {
        if (!hydratedMorning && todayCheckIn != null) {
            mood = todayCheckIn.mood
            energy = todayCheckIn.energy
            dayType = todayCheckIn.preferredDayType
            plans = todayCheckIn.importantPlans
            deadlines = todayCheckIn.deadlines
            notes = todayCheckIn.notes
            hydratedMorning = true
        }
    }

    var wentWell by remember(todayStr) { mutableStateOf(todayCheckIn?.wentWell ?: "") }
    var difficult by remember(todayStr) { mutableStateOf(todayCheckIn?.difficult ?: "") }
    var accomplished by remember(todayStr) { mutableStateOf(todayCheckIn?.accomplished ?: "") }
    var improveTomorrow by remember(todayStr) { mutableStateOf(todayCheckIn?.improveTomorrow ?: "") }
    var hydratedEvening by remember(todayStr) { mutableStateOf(todayCheckIn != null) }

    LaunchedEffect(todayCheckIn?.wentWell, todayCheckIn?.accomplished) {
        if (!hydratedEvening && todayCheckIn != null) {
            wentWell = todayCheckIn.wentWell
            difficult = todayCheckIn.difficult
            accomplished = todayCheckIn.accomplished
            improveTomorrow = todayCheckIn.improveTomorrow
            hydratedEvening = true
        }
    }

    val decodedPlan = remember(todayCheckIn?.planJson) {
        todayCheckIn?.planJson?.let { SeedDefaults.decodeMimiPlan(it) }.orEmpty()
    }
    val weeklyStatsPreview = remember(data, todayStr) {
        MimiContextBuilder.buildWeeklyStatsSummary(data, today)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(SoftSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Daily Intention Card
        item {
            BlushCard(modifier = Modifier.testTag("mimi_daily_intention_card")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Today's Intention",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    DelicateBowDecoration()
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Set one soft anchor for how you want today to feel.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                SoftTextField(
                    value = intentionDraft,
                    onValueChange = { intentionDraft = it },
                    label = "My intention for today...",
                    placeholder = "e.g., Move steadily without rushing myself",
                    modifier = Modifier.testTag("mimi_intention_input")
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = {
                            mimiViewModel.saveDailyIntention(today, todayCheckIn, intentionDraft) { _, msg ->
                                softHotterViewModel.showToast(msg)
                            }
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 44.dp)
                            .testTag("mimi_save_intention_button")
                    ) {
                        Icon(Icons.Rounded.FavoriteBorder, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Intention")
                    }
                    if (intentionDraft.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                onLaunchChatPrompt(
                                    MimiMode.BESTIE,
                                    "My intention today is: \"$intentionDraft\". Help me protect this energy!"
                                )
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                        ) {
                            Text("Discuss with Mimi")
                        }
                    }
                }
            }
        }

        // 2. Personalized Daily Suggestions
        if (prefs.dailyFeaturesEnabled) {
            item {
                JournalCard(modifier = Modifier.testTag("mimi_suggestions_card")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Mimi's Picks for Today", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Grounded in your real progress & privacy settings",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { mimiViewModel.refreshDailySuggestions(data) },
                            enabled = !suggestionsLoading,
                            modifier = Modifier.testTag("mimi_refresh_suggestions_button")
                        ) {
                            if (suggestionsLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (dailySuggestions.isEmpty()) "Suggest" else "Refresh")
                            }
                        }
                    }
                    if (!suggestionsError.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = suggestionsError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    if (dailySuggestions.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            dailySuggestions.forEach { card: MimiDailySuggestionCard ->
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.journalColors.blushCard.copy(alpha = 0.55f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable {
                                            onLaunchChatPrompt(MimiMode.fromId(card.modeId), card.chatPrompt)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            SoftBadgePill(label = MimiMode.fromId(card.modeId).label, tone = SoftBadgeTone.LAVENDER)
                                            Spacer(Modifier.height(4.dp))
                                            Text(card.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                            Text(card.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Open in chat", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Morning Check-In & Energy-Aware Plan
        if (prefs.dailyFeaturesEnabled && prefs.morningCheckInEnabled) {
            item {
                JournalCard {
                    Text("Morning Check-In & Daily Plan", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text("Mood", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Calm", "Happy", "Tired", "Stressed", "Overwhelmed", "Motivated", "Neutral").forEach { m ->
                            BlushChip(label = m, selected = mood == m, onClick = { mood = m })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Energy Level", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Very low", "Low", "Medium", "High").forEach { e ->
                            BlushChip(label = e, selected = energy == e, onClick = { energy = e })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Preferred Day Type", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Productive", "Balanced", "Light", "Rest Day").forEach { t ->
                            BlushChip(label = t, selected = dayType == t, onClick = { dayType = t })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    SoftTextField(value = plans, onValueChange = { plans = it }, label = "Important plans or appointments", singleLine = false)
                    Spacer(Modifier.height(8.dp))
                    SoftTextField(value = deadlines, onValueChange = { deadlines = it }, label = "Deadlines (optional)")
                    Spacer(Modifier.height(8.dp))
                    SoftTextField(value = notes, onValueChange = { notes = it }, label = "Notes for Mimi", singleLine = false)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            mimiViewModel.generateMorningCheckInPlan(
                                today, mood, energy, dayType, plans, deadlines, notes, data, intentionDraft
                            )
                        },
                        enabled = planState !is MimiPlanUiState.Loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("mimi_generate_plan_button")
                    ) {
                        if (planState is MimiPlanUiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Mimi is crafting your plan...")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Generate Energy-Aware Daily Plan")
                        }
                    }
                }
            }

            if (planState is MimiPlanUiState.Error) {
                item {
                    JournalCard(containerColor = MaterialTheme.colorScheme.errorContainer) {
                        Text(
                            text = (planState as MimiPlanUiState.Error).message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            if (!todayCheckIn?.mimiMessage.isNullOrBlank()) {
                item {
                    BlushCard {
                        Text("Mimi's Note", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(4.dp))
                        Text(todayCheckIn!!.mimiMessage, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (decodedPlan.isNotEmpty() && todayCheckIn != null) {
                decodedPlan.forEachIndexed { catIdx, cat ->
                    if (cat.items.isNotEmpty()) {
                        item(key = "cat_${cat.category}_$catIdx") {
                            JournalCard {
                                Text(cat.category, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(8.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    cat.items.forEachIndexed { itemIdx, item ->
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = MaterialTheme.journalColors.blushCard.copy(alpha = 0.5f)
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(item.text, style = MaterialTheme.typography.bodyMedium)
                                                Spacer(Modifier.height(6.dp))
                                                Row(
                                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    FilledTonalButton(
                                                        onClick = { mimiViewModel.updatePlanItemStatus(todayCheckIn, catIdx, itemIdx, "ACCEPTED", false) },
                                                        enabled = item.status != "ACCEPTED",
                                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                                    ) {
                                                        Text(if (item.status == "ACCEPTED") "Accepted" else "Accept")
                                                    }
                                                    OutlinedButton(
                                                        onClick = {
                                                            mimiViewModel.updatePlanItemStatus(todayCheckIn, catIdx, itemIdx, "ACCEPTED", true)
                                                            softHotterViewModel.showToast("Added to Weekly Planner")
                                                        },
                                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                                    ) {
                                                        Text("+ Planner")
                                                    }
                                                    TextButton(
                                                        onClick = { mimiViewModel.updatePlanItemStatus(todayCheckIn, catIdx, itemIdx, "REJECTED", false) },
                                                        enabled = item.status != "REJECTED",
                                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                                    ) {
                                                        Text(if (item.status == "REJECTED") "Skipped" else "Skip")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Evening Reflection
        if (prefs.dailyFeaturesEnabled && prefs.eveningReflectionEnabled) {
            item {
                SoftSectionHeader(
                    title = "Evening Reflection",
                    subtitle = "Close the day gently with Mimi",
                    scriptAccent = "soft evening"
                )
                JournalCard {
                    SoftTextField(value = wentWell, onValueChange = { wentWell = it }, label = "What went well today?", singleLine = false, minLines = 2)
                    Spacer(Modifier.height(8.dp))
                    SoftTextField(value = difficult, onValueChange = { difficult = it }, label = "What felt difficult?", singleLine = false, minLines = 2)
                    Spacer(Modifier.height(8.dp))
                    SoftTextField(value = accomplished, onValueChange = { accomplished = it }, label = "What did you accomplish?", singleLine = false, minLines = 2)
                    Spacer(Modifier.height(8.dp))
                    SoftTextField(value = improveTomorrow, onValueChange = { improveTomorrow = it }, label = "What do you want to carry into tomorrow?", singleLine = false, minLines = 2)
                    Spacer(Modifier.height(12.dp))
                    SoftPrimaryButton(
                        text = "Save Evening Reflection",
                        onClick = {
                            mimiViewModel.saveEveningReflection(today, todayCheckIn, wentWell, difficult, accomplished, improveTomorrow)
                            softHotterViewModel.showToast("Evening reflection saved")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 5. Weekly Progress Summary
        if (prefs.dailyFeaturesEnabled && prefs.weeklySummaryEnabled) {
            item {
                JournalCard(
                    containerColor = MaterialTheme.journalColors.lavenderContainer.copy(alpha = 0.45f),
                    modifier = Modifier.testTag("mimi_weekly_summary_card")
                ) {
                    Text("Weekly Progress Review", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = weeklyStatsPreview,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    FilledTonalButton(
                        onClick = { mimiViewModel.generateWeeklySummary(data) },
                        enabled = !weeklySummaryLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 46.dp)
                            .testTag("mimi_weekly_summary_button")
                    ) {
                        if (weeklySummaryLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Summarizing your week...")
                        } else {
                            Icon(Icons.Rounded.Insights, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Ask Mimi for Weekly Summary")
                        }
                    }
                    if (!weeklySummaryError.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(weeklySummaryError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    if (!weeklySummaryText.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                text = weeklySummaryText!!,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
