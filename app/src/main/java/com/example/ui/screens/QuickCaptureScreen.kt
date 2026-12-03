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
import androidx.compose.ui.unit.dp
import com.example.model.QuickCapture
import com.example.ui.components.*
import com.example.ui.theme.SoftSpacing
import com.example.ui.theme.journalColors
import com.example.ui.viewmodel.MimiViewModel
import com.example.ui.viewmodel.SoftHotterAppData
import com.example.ui.viewmodel.SoftHotterViewModel

@Composable
fun QuickCaptureScreen(
    data: SoftHotterAppData,
    viewModel: SoftHotterViewModel,
    mimiViewModel: MimiViewModel
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var movingCapture by remember { mutableStateOf<QuickCapture?>(null) }
    var pendingDeleteCapture by remember { mutableStateOf<QuickCapture?>(null) }
    val isBusy by mimiViewModel.isBusy.collectAsState()

    val destinations = listOf(
        "Weekly Planner",
        "Personal Journal",
        "AI Studio",
        "AURA Business Lab",
        "Personal Library",
        "General Notes"
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Rounded.Bolt, contentDescription = null) },
                text = { Text("Quick Capture") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("quick_capture_fab")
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
                    title = "Quick Capture Inbox",
                    subtitle = "Save thoughts instantly—Mimi suggests, you approve moves",
                    scriptAccent = "inbox",
                    pixelTag = "CAPTURE"
                )
            }

            val inboxItems = data.quickCaptures.filter { it.status == "INBOX" }
            val movedItems = data.quickCaptures.filter { it.status != "INBOX" }

            if (inboxItems.isEmpty()) {
                item {
                    SoftEmptyState(
                        icon = Icons.Rounded.Bolt,
                        title = "Inbox is calm and clear",
                        message = "Capture any sudden task, idea, reminder, or business thought without breaking your flow.",
                        actionLabel = "Capture Thought",
                        onAction = { showAddDialog = true }
                    )
                }
            } else {
                items(inboxItems, key = { it.id }) { cap ->
                    JournalCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SoftBadgePill(label = cap.captureType, tone = SoftBadgeTone.BLUSH)
                            IconButton(onClick = { pendingDeleteCapture = cap }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete capture")
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(cap.content, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.journalColors.blushCard.copy(alpha = 0.65f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Suggested: ${cap.suggestedDestination}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                TextButton(
                                    onClick = {
                                        mimiViewModel.suggestCaptureDestination(cap) { err ->
                                            viewModel.showToast(err)
                                        }
                                    },
                                    enabled = !isBusy
                                ) {
                                    Text("Ask Mimi")
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.moveQuickCapture(cap, cap.suggestedDestination) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Move to ${cap.suggestedDestination}")
                            }
                            OutlinedButton(onClick = { movingCapture = cap }) {
                                Text("Choose")
                            }
                        }
                    }
                }
            }

            if (movedItems.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(8.dp))
                    Text("RECENTLY ORGANIZED", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                items(movedItems.take(10), key = { it.id }) { cap ->
                    JournalCard(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cap.content, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                Text("Moved -> ${cap.suggestedDestination}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { pendingDeleteCapture = cap }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove archive item")
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showAddDialog) {
        QuickCaptureDialog(
            onDismiss = { showAddDialog = false },
            onSave = { content, type ->
                viewModel.addQuickCapture(content, type)
                showAddDialog = false
            }
        )
    }

    if (movingCapture != null) {
        val target = movingCapture!!
        AlertDialog(
            onDismissRequest = { movingCapture = null },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Move Capture To...", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    destinations.forEach { dest ->
                        OutlinedButton(
                            onClick = {
                                viewModel.moveQuickCapture(target, dest)
                                movingCapture = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(dest)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { movingCapture = null }) { Text("Cancel") }
            }
        )
    }

    if (pendingDeleteCapture != null) {
        val target = pendingDeleteCapture!!
        SoftConfirmDialog(
            title = "Delete Capture?",
            message = "Remove this Quick Capture note permanently?",
            onConfirm = {
                viewModel.deleteQuickCapture(target.id)
                pendingDeleteCapture = null
            },
            onDismiss = { pendingDeleteCapture = null }
        )
    }
}
