package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.LibraryItem
import com.example.ui.components.*
import com.example.ui.theme.SoftSpacing
import com.example.ui.viewmodel.SoftHotterAppData
import com.example.ui.viewmodel.SoftHotterViewModel

@Composable
fun LibraryScreen(
    data: SoftHotterAppData,
    viewModel: SoftHotterViewModel
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val activeKind = if (selectedTab == 0) "BOOK" else "RESOURCE"

    var editingItem by remember { mutableStateOf<LibraryItem?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var pendingDeleteItem by remember { mutableStateOf<LibraryItem?>(null) }

    val items = data.libraryItems.filter { it.kind == activeKind }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreate = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(if (activeKind == "BOOK") "Add Book" else "Add Resource") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_library_fab")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .diaryPixelBackground()
                .padding(innerPadding)
        ) {
            Box(modifier = Modifier.padding(horizontal = SoftSpacing.lg, vertical = 8.dp)) {
                SoftSegmentedTabs(
                    tabs = listOf("Books", "Learning Resources"),
                    selectedIndex = selectedTab,
                    onSelectTab = { selectedTab = it },
                    testTagPrefix = "library_tab"
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(SoftSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SoftSectionHeader(
                        title = if (activeKind == "BOOK") "Reading Shelf" else "Courses, Papers & Videos",
                        subtitle = "Track progress, favorite quotes, and notes",
                        scriptAccent = "personal library",
                        pixelTag = "LIBRARY"
                    )
                }

                if (items.isEmpty()) {
                    item {
                        SoftEmptyState(
                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                            title = if (activeKind == "BOOK") "No books saved yet" else "No learning resources yet",
                            message = "Save books, courses, articles, tutorials, or research papers with quotes and progress.",
                            actionLabel = if (activeKind == "BOOK") "Add First Book" else "Add First Resource",
                            onAction = { showCreate = true }
                        )
                    }
                } else {
                    items(items, key = { it.id }) { item ->
                        JournalCard(onClick = { editingItem = item }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleMedium)
                                    if (item.authorOrSource.isNotBlank()) {
                                        Text(item.authorOrSource, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(onClick = { editingItem = item }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit item")
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SoftBadgePill(
                                    label = item.status.replace('_', ' '),
                                    tone = if (item.status == "FINISHED" || item.status == "COMPLETED") SoftBadgeTone.SAGE else SoftBadgeTone.BLUSH
                                )
                                if (item.category.isNotBlank()) SoftBadgePill(label = item.category, tone = SoftBadgeTone.LAVENDER)
                                if (item.kind == "RESOURCE" && item.resourceType.isNotBlank()) SoftBadgePill(label = item.resourceType, tone = SoftBadgeTone.PEACH)
                            }
                            Spacer(Modifier.height(8.dp))
                            SoftProgressBar(progress = item.progressPercent / 100f)
                            Spacer(Modifier.height(4.dp))
                            Text("${item.progressPercent}% complete", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            if (item.quotes.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text("“${item.quotes}”", style = MaterialTheme.typography.bodySmall)
                            }
                            if (item.notes.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(item.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showCreate || editingItem != null) {
        LibraryEditorDialog(
            existing = editingItem,
            defaultKind = editingItem?.kind ?: activeKind,
            onDismiss = { showCreate = false; editingItem = null },
            onSave = { item ->
                viewModel.saveLibraryItem(editingItem?.id, item)
                showCreate = false
                editingItem = null
            },
            onRequestDelete = editingItem?.let { target ->
                { pendingDeleteItem = target }
            }
        )
    }

    if (pendingDeleteItem != null) {
        val target = pendingDeleteItem!!
        SoftConfirmDialog(
            title = "Remove from Library?",
            message = "Delete \"${target.title}\" and its saved notes?",
            onConfirm = {
                viewModel.deleteLibraryItem(target.id)
                pendingDeleteItem = null
                editingItem = null
            },
            onDismiss = { pendingDeleteItem = null }
        )
    }
}

@Composable
private fun LibraryEditorDialog(
    existing: LibraryItem?,
    defaultKind: String,
    onDismiss: () -> Unit,
    onSave: (LibraryItem) -> Unit,
    onRequestDelete: (() -> Unit)?
) {
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var attempted by remember(existing) { mutableStateOf(false) }
    var authorOrSource by remember(existing) { mutableStateOf(existing?.authorOrSource ?: "") }
    var category by remember(existing) { mutableStateOf(existing?.category ?: "Personal Growth") }
    var resourceType by remember(existing) { mutableStateOf(existing?.resourceType ?: if (defaultKind == "BOOK") "Book" else "Course") }
    val statusChoices = if (defaultKind == "BOOK") {
        listOf("WANT_TO_READ", "CURRENTLY_READING", "FINISHED")
    } else {
        listOf("WANT_TO_READ", "IN_PROGRESS", "COMPLETED")
    }
    var status by remember(existing) { mutableStateOf(existing?.status ?: statusChoices.first()) }
    var progress by remember(existing) { mutableIntStateOf(existing?.progressPercent ?: 0) }
    var link by remember(existing) { mutableStateOf(existing?.link ?: "") }
    var quotes by remember(existing) { mutableStateOf(existing?.quotes ?: "") }
    var notes by remember(existing) { mutableStateOf(existing?.notes ?: "") }
    var review by remember(existing) { mutableStateOf(existing?.review ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(if (existing == null) "Add to Library" else "Edit Item", style = MaterialTheme.typography.headlineMedium) },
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
                    label = "Title",
                    errorText = if (attempted && title.isBlank()) "Title is required" else null
                )
                SoftTextField(
                    value = authorOrSource,
                    onValueChange = { authorOrSource = it },
                    label = if (defaultKind == "BOOK") "Author" else "Platform / Creator"
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    statusChoices.forEach { st ->
                        BlushChip(label = st.replace('_', ' '), selected = status == st, onClick = { status = st })
                    }
                }
                if (defaultKind == "RESOURCE") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Course", "Article", "Tutorial", "Paper", "Video", "Link").forEach { rt ->
                            BlushChip(label = rt, selected = resourceType == rt, onClick = { resourceType = rt })
                        }
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Personal Growth", "Islam", "AI Engineering", "Business", "Fiction").forEach { c ->
                        BlushChip(label = c, selected = category == c, onClick = { category = c })
                    }
                }
                Text("Progress: $progress%", style = MaterialTheme.typography.labelMedium)
                Slider(value = progress.toFloat(), onValueChange = { progress = it.toInt() }, valueRange = 0f..100f)
                SoftTextField(value = link, onValueChange = { link = it }, label = "Link (optional)")
                SoftTextField(value = quotes, onValueChange = { quotes = it }, label = "Favorite Quotes", singleLine = false, minLines = 2)
                SoftTextField(value = notes, onValueChange = { notes = it }, label = "Takeaways / Notes", singleLine = false, minLines = 2)
                SoftTextField(value = review, onValueChange = { review = it }, label = "Review", singleLine = false)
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
                            onSave(
                                LibraryItem(
                                    kind = defaultKind,
                                    status = status,
                                    title = title,
                                    authorOrSource = authorOrSource,
                                    category = category,
                                    resourceType = resourceType,
                                    link = link,
                                    progressPercent = progress,
                                    quotes = quotes,
                                    notes = notes,
                                    review = review
                                )
                            )
                        }
                    }
                ) { Text("Save") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
