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
import com.example.model.VisionItem
import com.example.ui.components.*
import com.example.ui.theme.SoftSpacing
import com.example.ui.theme.journalColors
import com.example.ui.viewmodel.SoftHotterAppData
import com.example.ui.viewmodel.SoftHotterViewModel

@Composable
fun VisionBoardScreen(
    data: SoftHotterAppData,
    viewModel: SoftHotterViewModel
) {
    val categories = listOf(
        "All",
        "Health & Body",
        "Faith & Spiritual Growth",
        "AI & Career",
        "AURA & Financial Independence",
        "Beauty & Self-Care",
        "Lifestyle & Environment",
        "Personal Growth",
        "Future Milestones"
    )
    var selectedCategory by remember { mutableStateOf("All") }
    var editingItem by remember { mutableStateOf<VisionItem?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var pendingDeleteVision by remember { mutableStateOf<VisionItem?>(null) }

    val filtered = data.visionItems.filter {
        selectedCategory == "All" || it.category == selectedCategory
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreate = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Add Vision") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_vision_fab")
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
                    title = "Vision Board",
                    subtitle = "Goals, affirmations, inspiration photos & personal notes",
                    scriptAccent = "dream & become",
                    pixelTag = "VISION"
                )
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        BlushChip(label = cat, selected = selectedCategory == cat, onClick = { selectedCategory = cat })
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    SoftEmptyState(
                        icon = Icons.Rounded.Collections,
                        title = "Create your Vision Board",
                        message = "Pin long-term goals, affirmations, and photo inspiration across all 8 life areas.",
                        actionLabel = "Add First Item",
                        onAction = { showCreate = true }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    JournalCard(
                        containerColor = if (item.itemType == "AFFIRMATION") {
                            MaterialTheme.journalColors.blushCard.copy(alpha = 0.72f)
                        } else MaterialTheme.colorScheme.surface,
                        onClick = { editingItem = item }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SoftBadgePill(label = item.category, tone = SoftBadgeTone.BLUSH)
                                SoftBadgePill(label = item.itemType, tone = SoftBadgeTone.LAVENDER)
                            }
                            IconButton(onClick = { editingItem = item }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit vision item")
                            }
                        }
                        if (item.imageUri.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            AsyncImage(
                                model = item.imageUri,
                                contentDescription = item.title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(MaterialTheme.shapes.small),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                        if (item.body.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(item.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showCreate || editingItem != null) {
        VisionEditorDialog(
            existing = editingItem,
            categories = categories.drop(1),
            onDismiss = { showCreate = false; editingItem = null },
            onSave = { item ->
                viewModel.saveVisionItem(editingItem?.id, item)
                showCreate = false
                editingItem = null
            },
            onRequestDelete = editingItem?.let { target ->
                { pendingDeleteVision = target }
            }
        )
    }

    if (pendingDeleteVision != null) {
        val target = pendingDeleteVision!!
        SoftConfirmDialog(
            title = "Delete Vision Item?",
            message = "Remove \"${target.title}\" from your Vision Board?",
            onConfirm = {
                viewModel.deleteVisionItem(target.id)
                pendingDeleteVision = null
                editingItem = null
            },
            onDismiss = { pendingDeleteVision = null }
        )
    }
}

@Composable
private fun VisionEditorDialog(
    existing: VisionItem?,
    categories: List<String>,
    onDismiss: () -> Unit,
    onSave: (VisionItem) -> Unit,
    onRequestDelete: (() -> Unit)?
) {
    val context = LocalContext.current
    var category by remember(existing) { mutableStateOf(existing?.category ?: categories.first()) }
    var itemType by remember(existing) { mutableStateOf(existing?.itemType ?: "GOAL") }
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var attempted by remember(existing) { mutableStateOf(false) }
    var body by remember(existing) { mutableStateOf(existing?.body ?: "") }
    var imageUri by remember(existing) { mutableStateOf(existing?.imageUri ?: "") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            imageUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(if (existing == null) "Add to Vision Board" else "Edit Vision Item", style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("GOAL", "AFFIRMATION", "IMAGE", "NOTE").forEach { t ->
                        BlushChip(label = t, selected = itemType == t, onClick = { itemType = t })
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { c ->
                        BlushChip(label = c, selected = category == c, onClick = { category = c })
                    }
                }
                SoftTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Title / Affirmation",
                    errorText = if (attempted && title.isBlank()) "Title is required" else null
                )
                SoftTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = "Details or why it matters",
                    singleLine = false,
                    minLines = 2
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (imageUri.isBlank()) "Pick Image" else "Change Image")
                    }
                    if (imageUri.isNotBlank()) {
                        TextButton(onClick = { imageUri = "" }) { Text("Remove") }
                    }
                }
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
                            onSave(VisionItem(category = category, itemType = itemType, title = title, body = body, imageUri = imageUri))
                        }
                    }
                ) { Text("Save") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
