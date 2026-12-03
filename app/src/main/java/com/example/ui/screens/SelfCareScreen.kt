package com.example.ui.screens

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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.model.SelfCareItem
import com.example.ui.components.*
import com.example.ui.theme.SoftSpacing
import com.example.ui.viewmodel.SoftHotterAppData
import com.example.ui.viewmodel.SoftHotterViewModel
import java.time.LocalDate

@Composable
fun SelfCareScreen(
    data: SoftHotterAppData,
    viewModel: SoftHotterViewModel,
    initialSubsectionIdx: Int = 0,
    lockedSubsections: List<Pair<String, String>>? = null
) {
    val subsections = lockedSubsections ?: listOf(
        "SKINCARE" to "Skincare",
        "HAIR_CARE" to "Hair Care",
        "BODY_CARE" to "Body & Personal Care"
    )
    var selectedSubIdx by remember(subsections) {
        mutableIntStateOf(initialSubsectionIdx.coerceIn(0, subsections.lastIndex))
    }
    val activeSubsection = subsections[selectedSubIdx].first

    val today = remember { LocalDate.now() }
    val todayStr = today.toString()
    val completedSet = data.selfCareLogs
        .filter { it.date == todayStr && it.completed }
        .map { it.itemId }
        .toSet()

    val subItems = data.selfCareItems.filter { it.subsection == activeSubsection }
    val routineTasks = subItems.filter { it.itemType == "ROUTINE_TASK" }
    val products = subItems.filter { it.itemType == "PRODUCT" }
    val observations = subItems.filter { it.itemType == "OBSERVATION" }

    var editingItem by remember { mutableStateOf<SelfCareItem?>(null) }
    var creatingType by remember { mutableStateOf<String?>(null) }
    var pendingDeleteItem by remember { mutableStateOf<SelfCareItem?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { creatingType = "ROUTINE_TASK" },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Add Step") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_self_care_fab")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .diaryPixelBackground()
                .padding(innerPadding)
        ) {
            if (subsections.size > 1) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SoftSpacing.lg, vertical = 8.dp)
                ) {
                    SoftSegmentedTabs(
                        tabs = subsections.map { it.second },
                        selectedIndex = selectedSubIdx,
                        onSelectTab = { selectedSubIdx = it },
                        testTagPrefix = "selfcare_tab"
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(SoftSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SoftSectionHeader(
                        title = subsections[selectedSubIdx].second,
                        subtitle = "Tailor every step, product, and reflection to your skin & hair",
                        scriptAccent = "soft rituals",
                        pixelTag = "SELF-CARE",
                        action = {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { creatingType = "PRODUCT" },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) { Text("+ Product") }
                                OutlinedButton(
                                    onClick = { creatingType = "OBSERVATION" },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) { Text("+ Note") }
                            }
                        }
                    )
                }

                item {
                    Text(
                        text = "ROUTINE CHECKLIST (${routineTasks.count { it.id in completedSet }}/${routineTasks.size} today)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (routineTasks.isEmpty()) {
                    item {
                        SoftEmptyState(
                            icon = Icons.Rounded.Spa,
                            title = "Your ${subsections[selectedSubIdx].second} routine is open",
                            message = "Add Morning, Evening, Weekly, Wash Day, or Shower steps that truly fit you.",
                            actionLabel = "Add Routine Step",
                            onAction = { creatingType = "ROUTINE_TASK" }
                        )
                    }
                } else {
                    items(routineTasks, key = { it.id }) { item ->
                        val isDone = item.id in completedSet
                        JournalCard(
                            onClick = { viewModel.toggleSelfCareForDate(item.id, today, isDone) },
                            modifier = Modifier.testTag("selfcare_task_${item.id}")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SoftCheckCircle(
                                    checked = isDone,
                                    onToggle = { viewModel.toggleSelfCareForDate(item.id, today, isDone) }
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                                        textDecoration = if (isDone) TextDecoration.LineThrough else null
                                    )
                                    if (item.instructions.isNotBlank()) {
                                        Text(item.instructions, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (item.period.isNotBlank()) SoftBadgePill(label = item.period, tone = SoftBadgeTone.BLUSH)
                                        if (item.frequency.isNotBlank()) SoftBadgePill(label = item.frequency, tone = SoftBadgeTone.LAVENDER)
                                    }
                                }
                                IconButton(
                                    onClick = { editingItem = item },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit self-care step")
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "PRODUCTS & USAGE NOTES",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (products.isEmpty()) {
                    item {
                        BlushCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "No products added in ${subsections[selectedSubIdx].second} yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = { creatingType = "PRODUCT" },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) { Text("Add") }
                            }
                        }
                    }
                } else {
                    items(products, key = { it.id }) { prod ->
                        JournalCard(dottedBorder = true, onClick = { editingItem = prod }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PixelSparkleBottleIcon(size = 22.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(prod.title, style = MaterialTheme.typography.titleSmall)
                                    if (prod.instructions.isNotBlank()) {
                                        Text("How to use: ${prod.instructions}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (prod.notes.isNotBlank()) {
                                        Text(prod.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (prod.frequency.isNotBlank()) SoftBadgePill(label = prod.frequency, tone = SoftBadgeTone.SAGE)
                                        if (prod.period.isNotBlank()) SoftBadgePill(label = prod.period, tone = SoftBadgeTone.BLUSH)
                                    }
                                }
                                IconButton(
                                    onClick = { editingItem = prod },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit product")
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "OBSERVATIONS & RESULTS",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (observations.isEmpty()) {
                    item {
                        BlushCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Track how your skin, hair, or body responds over time.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = { creatingType = "OBSERVATION" },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) { Text("Log") }
                            }
                        }
                    }
                } else {
                    items(observations, key = { it.id }) { obs ->
                        JournalCard(onClick = { editingItem = obs }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(obs.title, style = MaterialTheme.typography.titleSmall)
                                    if (obs.notes.isNotBlank()) {
                                        Text(obs.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(
                                    onClick = { editingItem = obs },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit observation")
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (creatingType != null || editingItem != null) {
        val target = editingItem
        val itemType = target?.itemType ?: creatingType ?: "ROUTINE_TASK"
        val defaultPeriods = when (activeSubsection) {
            "SKINCARE" -> listOf("Morning", "Evening", "Weekly")
            "HAIR_CARE" -> listOf("Wash Day", "Oil Treatment", "Weekly")
            else -> listOf("Shower", "Morning", "Evening", "Weekly")
        }
        SelfCareEditorDialog(
            existing = target,
            itemType = itemType,
            periodChoices = defaultPeriods,
            onDismiss = {
                creatingType = null
                editingItem = null
            },
            onSave = { period, title, instructions, frequency, notes ->
                viewModel.saveSelfCareItem(
                    existingId = target?.id,
                    subsection = target?.subsection ?: activeSubsection,
                    itemType = itemType,
                    period = period,
                    title = title,
                    instructions = instructions,
                    frequency = frequency,
                    notes = notes,
                    sortOrder = target?.sortOrder ?: subItems.size
                )
                creatingType = null
                editingItem = null
            },
            onRequestDelete = target?.let { t ->
                { pendingDeleteItem = t }
            }
        )
    }

    if (pendingDeleteItem != null) {
        val target = pendingDeleteItem!!
        SoftConfirmDialog(
            title = "Delete Item?",
            message = "Remove \"${target.title}\" from Self-Care?",
            onConfirm = {
                viewModel.deleteSelfCareItem(target.id)
                pendingDeleteItem = null
                editingItem = null
            },
            onDismiss = { pendingDeleteItem = null }
        )
    }
}

@Composable
private fun SelfCareEditorDialog(
    existing: SelfCareItem?,
    itemType: String,
    periodChoices: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit,
    onRequestDelete: (() -> Unit)?
) {
    var period by remember(existing) { mutableStateOf(existing?.period ?: periodChoices.first()) }
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var attempted by remember(existing) { mutableStateOf(false) }
    var instructions by remember(existing) { mutableStateOf(existing?.instructions ?: "") }
    var frequency by remember(existing) { mutableStateOf(existing?.frequency ?: "Daily") }
    var notes by remember(existing) { mutableStateOf(existing?.notes ?: "") }

    val heading = when (itemType) {
        "PRODUCT" -> if (existing == null) "Add Product" else "Edit Product"
        "OBSERVATION" -> if (existing == null) "Add Observation" else "Edit Observation"
        else -> if (existing == null) "Add Routine Step" else "Edit Routine Step"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(heading, style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (itemType != "OBSERVATION") {
                    Text("Time / Category", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        periodChoices.forEach { p ->
                            BlushChip(label = p, selected = period == p, onClick = { period = p })
                        }
                    }
                }
                SoftTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = when (itemType) {
                        "PRODUCT" -> "Product name"
                        "OBSERVATION" -> "Observation title / date"
                        else -> "Step name"
                    },
                    errorText = if (attempted && title.isBlank()) "Title is required" else null
                )
                if (itemType != "OBSERVATION") {
                    SoftTextField(
                        value = instructions,
                        onValueChange = { instructions = it },
                        label = if (itemType == "PRODUCT") "Usage instructions" else "Steps / details",
                        singleLine = false
                    )
                    SoftTextField(
                        value = frequency,
                        onValueChange = { frequency = it },
                        label = "Frequency (e.g. Daily, 2x/week)"
                    )
                }
                SoftTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Notes / skin or hair reaction",
                    singleLine = false,
                    minLines = 2
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (onRequestDelete != null) {
                    TextButton(
                        onClick = onRequestDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) { Text("Delete") }
                }
                Button(
                    onClick = {
                        attempted = true
                        if (title.isNotBlank()) {
                            onSave(period, title, instructions, frequency, notes)
                        }
                    }
                ) { Text("Save") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
