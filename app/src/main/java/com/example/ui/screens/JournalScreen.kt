package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.JournalEntry
import com.example.ui.components.*
import com.example.ui.theme.SoftSpacing
import com.example.ui.theme.journalColors
import com.example.ui.viewmodel.MimiViewModel
import com.example.ui.viewmodel.SoftHotterAppData
import com.example.ui.viewmodel.SoftHotterViewModel
import java.time.LocalDate

@Composable
fun JournalScreen(
    data: SoftHotterAppData,
    viewModel: SoftHotterViewModel,
    mimiViewModel: MimiViewModel
) {
    val types = listOf(
        "ALL" to "All",
        "DAILY" to "Daily",
        "GRATITUDE" to "Gratitude",
        "BRAIN_DUMP" to "Brain Dump",
        "MONTHLY_REFLECTION" to "Monthly"
    )
    var selectedFilter by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var editingEntry by remember { mutableStateOf<JournalEntry?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var pendingDeleteEntry by remember { mutableStateOf<JournalEntry?>(null) }

    val filtered = data.journalEntries.filter { entry ->
        val matchesType = selectedFilter == "ALL" || entry.entryType == selectedFilter
        val matchesSearch = searchQuery.isBlank() ||
            entry.title.contains(searchQuery, ignoreCase = true) ||
            entry.content.contains(searchQuery, ignoreCase = true) ||
            entry.highlights.contains(searchQuery, ignoreCase = true) ||
            entry.gratitudeOne.contains(searchQuery, ignoreCase = true)
        matchesType && matchesSearch
    }

    val promptSuggestion by mimiViewModel.journalPrompt.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .diaryPixelBackground(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(SoftSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SoftSectionHeader(
                    title = "Personal Journal",
                    subtitle = "Private reflections, gratitude, brain dumps & monthly reviews",
                    scriptAccent = "private pages",
                    action = {
                        SoftPrimaryButton(
                            text = "New Entry",
                            icon = Icons.Rounded.Edit,
                            onClick = { showCreate = true },
                            modifier = Modifier.testTag("add_journal_fab")
                        )
                    }
                )
            }

            if (!promptSuggestion.isNullOrBlank()) {
                item {
                    JournalCard(
                        dottedBorder = true,
                        containerColor = MaterialTheme.journalColors.strawberryContainer
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PixelHeartIcon(size = 11.dp)
                            Text(
                                text = "Mimi's Reflection Prompt",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(promptSuggestion!!, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        placeholder = { Text("Search your journal...") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        onClick = {
                            mimiViewModel.requestJournalPrompt("reflective") { err ->
                                viewModel.showToast(err)
                            }
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("journal_prompt_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Prompt")
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    types.forEach { (key, label) ->
                        BlushChip(
                            label = label,
                            selected = selectedFilter == key,
                            onClick = { selectedFilter = key }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    SoftEmptyState(
                        icon = Icons.Rounded.Book,
                        title = "Your pages are waiting",
                        message = "Write a daily reflection, 3 gratitude lines, a free-form brain dump, or a monthly review.",
                        actionLabel = "Write First Entry",
                        onAction = { showCreate = true }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { entry ->
                    JournalCard(onClick = { editingEntry = entry }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SoftBadgePill(label = entry.entryType.replace('_', ' '), tone = SoftBadgeTone.BLUSH)
                            Text(
                                text = "${entry.date} • ${entry.mood}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        if (entry.title.isNotBlank()) {
                            Text(entry.title, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                        }
                        if (entry.photoUri.isNotBlank()) {
                            AsyncImage(
                                model = entry.photoUri,
                                contentDescription = "Journal memory photo",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(MaterialTheme.shapes.small),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        if (entry.content.isNotBlank()) {
                            Text(entry.content, style = MaterialTheme.typography.bodyMedium, maxLines = 4)
                        }
                        if (entry.gratitudeOne.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Grateful for: ${listOf(entry.gratitudeOne, entry.gratitudeTwo, entry.gratitudeThree).filter { it.isNotBlank() }.joinToString(" • ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (entry.highlights.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Highlight: ${entry.highlights}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showCreate || editingEntry != null) {
        JournalEditorDialog(
            existing = editingEntry,
            onDismiss = { showCreate = false; editingEntry = null },
            onSave = { entry ->
                viewModel.saveJournalEntry(editingEntry?.id, entry)
                showCreate = false
                editingEntry = null
            },
            onRequestDelete = editingEntry?.let { target ->
                { pendingDeleteEntry = target }
            }
        )
    }

    if (pendingDeleteEntry != null) {
        val target = pendingDeleteEntry!!
        SoftConfirmDialog(
            title = "Delete Journal Entry?",
            message = "Permanently remove \"${target.title.ifBlank { target.date }}\" from your journal?",
            onConfirm = {
                viewModel.deleteJournalEntry(target.id)
                pendingDeleteEntry = null
                editingEntry = null
            },
            onDismiss = { pendingDeleteEntry = null }
        )
    }
}

@Composable
private fun JournalEditorDialog(
    existing: JournalEntry?,
    onDismiss: () -> Unit,
    onSave: (JournalEntry) -> Unit,
    onRequestDelete: (() -> Unit)?
) {
    val context = LocalContext.current
    var entryType by remember(existing) { mutableStateOf(existing?.entryType ?: "DAILY") }
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var mood by remember(existing) { mutableStateOf(existing?.mood ?: "Calm") }
    var content by remember(existing) { mutableStateOf(existing?.content ?: "") }
    var highlights by remember(existing) { mutableStateOf(existing?.highlights ?: "") }
    var photoUri by remember(existing) { mutableStateOf(existing?.photoUri ?: "") }
    var g1 by remember(existing) { mutableStateOf(existing?.gratitudeOne ?: "") }
    var g2 by remember(existing) { mutableStateOf(existing?.gratitudeTwo ?: "") }
    var g3 by remember(existing) { mutableStateOf(existing?.gratitudeThree ?: "") }
    var bestMoments by remember(existing) { mutableStateOf(existing?.bestMoments ?: "") }
    var difficultMoments by remember(existing) { mutableStateOf(existing?.difficultMoments ?: "") }
    var lessonsLearned by remember(existing) { mutableStateOf(existing?.lessonsLearned ?: "") }
    var achievements by remember(existing) { mutableStateOf(existing?.achievements ?: "") }
    var improvements by remember(existing) { mutableStateOf(existing?.improvements ?: "") }
    var nextGoals by remember(existing) { mutableStateOf(existing?.nextMonthGoals ?: "") }
    var attempted by remember(existing) { mutableStateOf(false) }

    val hasAnyContent = listOf(title, content, highlights, g1, bestMoments, lessonsLearned).any { it.isNotBlank() }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            photoUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                if (existing == null) "New Journal Entry" else "Edit Entry",
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("DAILY" to "Daily", "GRATITUDE" to "Gratitude", "BRAIN_DUMP" to "Brain Dump", "MONTHLY_REFLECTION" to "Monthly").forEach { (id, label) ->
                        BlushChip(label = label, selected = entryType == id, onClick = { entryType = id })
                    }
                }
                SoftTextField(value = title, onValueChange = { title = it }, label = "Title (optional)")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Calm", "Grateful", "Happy", "Tired", "Reflective", "Hopeful").forEach { m ->
                        BlushChip(label = m, selected = mood == m, onClick = { mood = m })
                    }
                }
                if (entryType == "GRATITUDE") {
                    SoftTextField(value = g1, onValueChange = { g1 = it }, label = "1. Grateful for...")
                    SoftTextField(value = g2, onValueChange = { g2 = it }, label = "2. Grateful for...")
                    SoftTextField(value = g3, onValueChange = { g3 = it }, label = "3. Grateful for...")
                }
                if (entryType == "MONTHLY_REFLECTION") {
                    SoftTextField(value = bestMoments, onValueChange = { bestMoments = it }, label = "Best moments", singleLine = false)
                    SoftTextField(value = difficultMoments, onValueChange = { difficultMoments = it }, label = "Difficult moments", singleLine = false)
                    SoftTextField(value = lessonsLearned, onValueChange = { lessonsLearned = it }, label = "Lessons learned", singleLine = false)
                    SoftTextField(value = achievements, onValueChange = { achievements = it }, label = "Achievements", singleLine = false)
                    SoftTextField(value = improvements, onValueChange = { improvements = it }, label = "Areas for improvement", singleLine = false)
                    SoftTextField(value = nextGoals, onValueChange = { nextGoals = it }, label = "Goals for next month", singleLine = false)
                }
                SoftTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = if (entryType == "BRAIN_DUMP") "Let your thoughts flow freely..." else "Journal thoughts",
                    singleLine = false,
                    minLines = 4,
                    errorText = if (attempted && !hasAnyContent) "Write a thought, title, or gratitude line first" else null
                )
                SoftTextField(value = highlights, onValueChange = { highlights = it }, label = "Highlight of the day")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (photoUri.isBlank()) "Attach Photo" else "Change Photo")
                    }
                    if (photoUri.isNotBlank()) {
                        TextButton(
                            onClick = { photoUri = "" },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) { Text("Remove") }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (onRequestDelete != null) {
                    TextButton(
                        onClick = onRequestDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Delete")
                    }
                }
                Button(
                    onClick = {
                        attempted = true
                        if (hasAnyContent) {
                            onSave(
                                JournalEntry(
                                    date = existing?.date ?: LocalDate.now().toString(),
                                    entryType = entryType,
                                    title = title.trim(),
                                    content = content.trim(),
                                    mood = mood,
                                    highlights = highlights.trim(),
                                    photoUri = photoUri,
                                    gratitudeOne = g1.trim(),
                                    gratitudeTwo = g2.trim(),
                                    gratitudeThree = g3.trim(),
                                    bestMoments = bestMoments.trim(),
                                    difficultMoments = difficultMoments.trim(),
                                    lessonsLearned = lessonsLearned.trim(),
                                    achievements = achievements.trim(),
                                    improvements = improvements.trim(),
                                    nextMonthGoals = nextGoals.trim()
                                )
                            )
                        }
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Save")
                }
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
