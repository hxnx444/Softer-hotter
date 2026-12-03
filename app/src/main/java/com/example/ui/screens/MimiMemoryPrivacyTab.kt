package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.model.MimiMemory
import com.example.model.MimiPreferences
import com.example.ui.components.*
import com.example.ui.theme.SoftSpacing
import com.example.ui.theme.journalColors
import com.example.ui.viewmodel.MimiViewModel
import com.example.ui.viewmodel.SoftHotterAppData
import com.example.ui.viewmodel.SoftHotterViewModel

@Composable
fun MimiMemoryPrivacyTab(
    data: SoftHotterAppData,
    mimiViewModel: MimiViewModel,
    softHotterViewModel: SoftHotterViewModel
) {
    val context = LocalContext.current
    val prefs = data.mimiPreferences

    var showMemoryDialog by remember { mutableStateOf(false) }
    var editingMemory by remember { mutableStateOf<MimiMemory?>(null) }
    var deletingMemory by remember { mutableStateOf<MimiMemory?>(null) }
    var selectedCategoryFilter by remember { mutableStateOf("ALL") }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            mimiViewModel.updatePreferences(context, prefs.copy(gentleRemindersEnabled = true)) { _, msg ->
                softHotterViewModel.showToast(msg)
            }
        } else {
            softHotterViewModel.showToast("Notifications permission denied — reminders remain off.")
        }
    }

    val filteredMemories = remember(data.mimiMemories, selectedCategoryFilter) {
        data.mimiMemories
            .filter { it.approved }
            .filter { selectedCategoryFilter == "ALL" || it.category == selectedCategoryFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(SoftSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Long-Term Memory Manager
        item {
            SoftSectionHeader(
                title = "Mimi's Long-Term Memory",
                subtitle = "You control everything Mimi remembers about you",
                scriptAccent = "personal notes",
                action = {
                    FilledTonalButton(
                        onClick = {
                            editingMemory = null
                            showMemoryDialog = true
                        },
                        modifier = Modifier.testTag("mimi_add_memory_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("ALL", "PREFERENCE", "GOAL", "PROJECT", "STYLE", "PLAN").forEach { cat ->
                    BlushChip(
                        label = if (cat == "ALL") "All" else cat.lowercase().replaceFirstChar { it.uppercase() },
                        selected = selectedCategoryFilter == cat,
                        onClick = { selectedCategoryFilter = cat }
                    )
                }
            }
        }

        if (filteredMemories.isEmpty()) {
            item {
                SoftEmptyState(
                    icon = Icons.Rounded.Psychology,
                    title = "No saved memories here yet",
                    message = "Add preferences, study goals, or personal boundaries — or approve notes when Mimi asks during chat.",
                    actionLabel = "Add a Memory",
                    onAction = {
                        editingMemory = null
                        showMemoryDialog = true
                    }
                )
            }
        } else {
            items(filteredMemories, key = { it.id }) { mem ->
                JournalCard(
                    contentPadding = 12.dp,
                    modifier = Modifier.testTag("mimi_memory_card_${mem.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            SoftBadgePill(
                                label = mem.category.lowercase().replaceFirstChar { it.uppercase() },
                                tone = SoftBadgeTone.LAVENDER
                            )
                            if (mem.source == "MIMI_SUGGESTED") {
                                SoftBadgePill(label = "Approved", tone = SoftBadgeTone.SAGE)
                            }
                        }
                        Row {
                            IconButton(
                                onClick = {
                                    editingMemory = mem
                                    showMemoryDialog = true
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit memory", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(
                                onClick = { deletingMemory = mem },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete memory", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(mem.content, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        // 2. Privacy & App Context Controls
        item {
            SoftSectionHeader(
                title = "App Data & Privacy",
                subtitle = "Choose which journal spaces Mimi can read"
            )
            JournalCard(modifier = Modifier.testTag("mimi_privacy_card")) {
                val toggles = listOf(
                    Triple("Habits & Streaks", prefs.allowHabits) { v: Boolean -> prefs.copy(allowHabits = v) },
                    Triple("Workout Plans & Logs", prefs.allowWorkouts) { v: Boolean -> prefs.copy(allowWorkouts = v) },
                    Triple("Skincare & Self-Care", prefs.allowSelfCare) { v: Boolean -> prefs.copy(allowSelfCare = v) },
                    Triple("Salah & Prayer Schedule", prefs.allowSalah) { v: Boolean -> prefs.copy(allowSalah = v) },
                    Triple("Weekly Planner Tasks", prefs.allowPlanner) { v: Boolean -> prefs.copy(allowPlanner = v) },
                    Triple("AI Studio & Study Goals", prefs.allowStudy) { v: Boolean -> prefs.copy(allowStudy = v) },
                    Triple("75-Day Challenge Progress", prefs.allowChallenge) { v: Boolean -> prefs.copy(allowChallenge = v) },
                    Triple("Vision Goals & Badges", prefs.allowGoals) { v: Boolean -> prefs.copy(allowGoals = v) },
                    Triple("Private Journal Entries (Opt-in)", prefs.allowJournal) { v: Boolean -> prefs.copy(allowJournal = v) }
                )

                toggles.forEachIndexed { idx, (label, checked, mapper) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = checked,
                            onCheckedChange = { next ->
                                mimiViewModel.updatePreferences(context, mapper(next)) { ok, msg ->
                                    if (!ok) softHotterViewModel.showToast(msg)
                                }
                            },
                            modifier = Modifier.testTag("mimi_privacy_switch_$idx")
                        )
                    }
                    if (idx < toggles.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.journalColors.hairlineBorder)
                    }
                }
            }
        }

        // 3. Companion Style, Daily Features & Gentle Reminders
        item {
            SoftSectionHeader(
                title = "Companion & Gentle Reminders",
                subtitle = "Adjust Mimi's rhythm to match your life"
            )
            JournalCard(modifier = Modifier.testTag("mimi_daily_settings_card")) {
                Text("Default Reply Length", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("CONCISE" to "Concise", "BALANCED" to "Balanced", "DETAILED" to "Detailed").forEach { (id, label) ->
                        BlushChip(
                            label = label,
                            selected = prefs.preferredResponseLength == id,
                            onClick = {
                                mimiViewModel.updatePreferences(context, prefs.copy(preferredResponseLength = id)) { _, msg ->
                                    softHotterViewModel.showToast(msg)
                                }
                            }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.journalColors.hairlineBorder)

                SettingToggleRow(
                    label = "Daily Check-Ins & Picks",
                    subtitle = "Show morning check-in, picks & weekly summaries",
                    checked = prefs.dailyFeaturesEnabled,
                    onCheckedChange = { v -> mimiViewModel.updatePreferences(context, prefs.copy(dailyFeaturesEnabled = v)) }
                )
                if (prefs.dailyFeaturesEnabled) {
                    SettingToggleRow(
                        label = "Morning Check-In Card",
                        checked = prefs.morningCheckInEnabled,
                        onCheckedChange = { v -> mimiViewModel.updatePreferences(context, prefs.copy(morningCheckInEnabled = v)) }
                    )
                    SettingToggleRow(
                        label = "Evening Reflection Card",
                        checked = prefs.eveningReflectionEnabled,
                        onCheckedChange = { v -> mimiViewModel.updatePreferences(context, prefs.copy(eveningReflectionEnabled = v)) }
                    )
                    SettingToggleRow(
                        label = "Weekly Progress Review",
                        checked = prefs.weeklySummaryEnabled,
                        onCheckedChange = { v -> mimiViewModel.updatePreferences(context, prefs.copy(weeklySummaryEnabled = v)) }
                    )
                }

                HorizontalDivider(color = MaterialTheme.journalColors.hairlineBorder)
                SettingToggleRow(
                    label = "Gentle Reminders",
                    subtitle = "Optional soft morning & evening check-in notifications",
                    checked = prefs.gentleRemindersEnabled,
                    testTag = "mimi_gentle_reminders_switch",
                    onCheckedChange = { enable ->
                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!granted) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                return@SettingToggleRow
                            }
                        }
                        mimiViewModel.updatePreferences(context, prefs.copy(gentleRemindersEnabled = enable)) { _, msg ->
                            softHotterViewModel.showToast(msg)
                        }
                    }
                )

                if (prefs.gentleRemindersEnabled) {
                    Spacer(Modifier.height(8.dp))
                    ReminderTimeStepperRow(
                        label = "Morning Intention",
                        hour = prefs.morningReminderHour,
                        minute = prefs.morningReminderMinute,
                        onAdjust = { h, m ->
                            mimiViewModel.updatePreferences(
                                context,
                                prefs.copy(morningReminderHour = h, morningReminderMinute = m)
                            )
                        }
                    )
                    Spacer(Modifier.height(6.dp))
                    ReminderTimeStepperRow(
                        label = "Evening Wind-Down",
                        hour = prefs.eveningReminderHour,
                        minute = prefs.eveningReminderMinute,
                        onAdjust = { h, m ->
                            mimiViewModel.updatePreferences(
                                context,
                                prefs.copy(eveningReminderHour = h, eveningReminderMinute = m)
                            )
                        }
                    )
                }
            }
        }
    }

    if (showMemoryDialog) {
        MimiMemoryEditorDialog(
            initial = editingMemory,
            onDismiss = { showMemoryDialog = false },
            onSave = { category, content ->
                mimiViewModel.saveMemory(editingMemory?.id, category, content) { ok, msg ->
                    softHotterViewModel.showToast(msg)
                    if (ok) showMemoryDialog = false
                }
            }
        )
    }

    if (deletingMemory != null) {
        val mem = deletingMemory!!
        SoftConfirmDialog(
            title = "Forget This Memory?",
            message = "Remove \"${mem.content.take(80)}\" from Mimi's long-term memory?",
            confirmLabel = "Delete",
            onConfirm = {
                mimiViewModel.deleteMemory(mem.id) { _, msg ->
                    softHotterViewModel.showToast(msg)
                }
                deletingMemory = null
            },
            onDismiss = { deletingMemory = null }
        )
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    subtitle: String? = null,
    checked: Boolean,
    testTag: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
private fun ReminderTimeStepperRow(
    label: String,
    hour: Int,
    minute: Int,
    onAdjust: (Int, Int) -> Unit
) {
    val amPm = if (hour < 12) "AM" else "PM"
    val h12 = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    val formatted = String.format("%d:%02d %s", h12, minute, amPm)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(formatted, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(
                onClick = {
                    val total = ((hour * 60 + minute - 30) + 1440) % 1440
                    onAdjust(total / 60, total % 60)
                },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "30 minutes earlier")
            }
            FilledTonalIconButton(
                onClick = {
                    val total = (hour * 60 + minute + 30) % 1440
                    onAdjust(total / 60, total % 60)
                },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "30 minutes later")
            }
        }
    }
}

@Composable
private fun MimiMemoryEditorDialog(
    initial: MimiMemory?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var category by remember(initial?.id) { mutableStateOf(initial?.category ?: "PREFERENCE") }
    var content by remember(initial?.id) { mutableStateOf(initial?.content ?: "") }
    var attempted by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        title = {
            Text(
                text = if (initial == null) "Add Mimi Memory" else "Edit Memory",
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Category", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("PREFERENCE", "GOAL", "PROJECT", "STYLE", "PLAN").forEach { cat ->
                        BlushChip(
                            label = cat.lowercase().replaceFirstChar { it.uppercase() },
                            selected = category == cat,
                            onClick = { category = cat }
                        )
                    }
                }
                SoftTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = "What should Mimi remember?",
                    placeholder = "e.g., I study best after Fajr or I prefer gentle reminders",
                    singleLine = false,
                    minLines = 3,
                    errorText = if (attempted && content.isBlank()) "Please write a short note" else null
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    attempted = true
                    if (content.isNotBlank()) onSave(category, content)
                },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("mimi_memory_dialog_save")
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

