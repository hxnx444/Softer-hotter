package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.MimiActionType
import com.example.model.MimiChatMessage
import com.example.model.MimiConversationThread
import com.example.model.MimiMemorySuggestion
import com.example.model.MimiMode
import com.example.model.MimiProposedAction
import com.example.ui.components.JournalCard
import com.example.ui.components.PixelHeartIcon
import com.example.ui.components.PixelTagBadge
import com.example.ui.components.SoftBadgePill
import com.example.ui.components.SoftBadgeTone
import com.example.ui.components.SoftConfirmDialog
import com.example.ui.components.SoftEmptyState
import com.example.ui.components.SoftTextField
import com.example.ui.theme.PixelMicroStyle
import com.example.ui.theme.PixelTagStyle
import com.example.ui.theme.SoftSpacing
import com.example.ui.theme.journalColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MimiTypingIndicator(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "mimi_typing")
    val dot1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(550, delayMillis = 0), RepeatMode.Reverse),
        label = "dot1"
    )
    val dot2 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(550, delayMillis = 160), RepeatMode.Reverse),
        label = "dot2"
    )
    val dot3 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(550, delayMillis = 320), RepeatMode.Reverse),
        label = "dot3"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("mimi_typing_indicator"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        val context = LocalContext.current
        val avatarRequest = remember(context) {
            ImageRequest.Builder(context)
                .data(R.drawable.img_mimi_avatar)
                .size(192)
                .build()
        }
        AsyncImage(
            model = avatarRequest,
            contentDescription = "Mimi typing",
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp)),
            contentScale = ContentScale.Crop
        )
        Spacer(Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, MaterialTheme.journalColors.cottonCandyBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(dot1, dot2, dot3).forEach { alphaVal ->
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .alpha(alphaVal)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "MIMI IS WRITING...",
                    style = PixelMicroStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun MimiMessageBubble(
    message: MimiChatMessage,
    onRequestConfirmAction: (MimiProposedAction) -> Unit,
    onDismissAction: (MimiProposedAction) -> Unit,
    onApproveMemory: (MimiMemorySuggestion) -> Unit,
    onDismissMemory: (MimiMemorySuggestion) -> Unit
) {
    val timeLabel = remember(message.timestampMs) {
        if (message.timestampMs <= 0L) "" else SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(message.timestampMs))
    }
    val modeLabel = remember(message.mode) { MimiMode.fromId(message.mode).label }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Bottom
        ) {
            if (!message.isUser) {
                val context = LocalContext.current
                val avatarRequest = remember(context) {
                    ImageRequest.Builder(context)
                        .data(R.drawable.img_mimi_avatar)
                        .size(192)
                        .build()
                }
                AsyncImage(
                    model = avatarRequest,
                    contentDescription = "Mimi avatar",
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.width(8.dp))
            }

            Surface(
                shape = if (message.isUser) {
                    RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp)
                } else {
                    RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp)
                },
                color = if (message.isUser) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surface
                },
                border = if (message.isUser) {
                    BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
                } else {
                    BorderStroke(1.5.dp, MaterialTheme.journalColors.cottonCandyBorder)
                },
                modifier = Modifier.widthIn(max = 310.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    if (!message.isUser) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PixelHeartIcon(size = 10.dp)
                            Text(
                                text = "MIMI • ${modeLabel.uppercase()}",
                                style = PixelTagStyle,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                    }

                    Text(
                        text = message.text.ifBlank { "..." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (message.isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground
                    )

                    if (timeLabel.isNotBlank()) {
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = timeLabel.uppercase(),
                            style = PixelMicroStyle,
                            color = if (message.isUser) {
                                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }

        if (!message.isUser && message.actions.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Column(
                modifier = Modifier.padding(start = 36.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                message.actions.forEach { action ->
                    MimiActionProposalCard(
                        action = action,
                        onConfirm = { onRequestConfirmAction(action) },
                        onDismiss = { onDismissAction(action) }
                    )
                }
            }
        }

        if (!message.isUser && message.memorySuggestions.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Column(
                modifier = Modifier.padding(start = 36.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                message.memorySuggestions.forEach { suggestion ->
                    MimiMemoryConsentChip(
                        suggestion = suggestion,
                        onSave = { onApproveMemory(suggestion) },
                        onSkip = { onDismissMemory(suggestion) }
                    )
                }
            }
        }
    }
}

@Composable
fun MimiActionProposalCard(
    action: MimiProposedAction,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val actionLabel = MimiActionType.fromId(action.actionType)?.label ?: "Suggested App Update"
    val tone = when (action.status) {
        "APPLIED" -> SoftBadgeTone.SAGE
        "FAILED" -> SoftBadgeTone.PEACH
        "DISMISSED" -> SoftBadgeTone.LAVENDER
        else -> SoftBadgeTone.BLUSH
    }

    JournalCard(
        containerColor = MaterialTheme.colorScheme.surface,
        borderColor = MaterialTheme.journalColors.cottonCandyBorder,
        contentPadding = 12.dp,
        modifier = Modifier.testTag("mimi_action_card_${action.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            SoftBadgePill(
                label = when (action.status) {
                    "APPLIED" -> "Saved ✓"
                    "FAILED" -> "Not Saved"
                    "DISMISSED" -> "Skipped"
                    else -> "Needs Approval"
                },
                tone = tone
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = action.title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (action.details.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = action.details,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (action.statusNote.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = action.statusNote,
                style = MaterialTheme.typography.labelMedium,
                color = if (action.status == "FAILED") MaterialTheme.colorScheme.error else MaterialTheme.journalColors.onSageContainer
            )
        }
        if (action.status == "PENDING" || action.status == "FAILED") {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onConfirm,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("mimi_action_confirm_${action.id}"),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (action.status == "FAILED") "Retry Save" else "Confirm & Save", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("mimi_action_dismiss_${action.id}"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("Dismiss", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
fun MimiMemoryConsentChip(
    suggestion: MimiMemorySuggestion,
    onSave: () -> Unit,
    onSkip: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.journalColors.lavenderContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.journalColors.cottonCandyBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mimi_memory_suggestion_${suggestion.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Psychology,
                        contentDescription = null,
                        tint = MaterialTheme.journalColors.onLavenderContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Remember this? (${suggestion.category.lowercase().replaceFirstChar { it.uppercase() }})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.journalColors.onLavenderContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (suggestion.status != "PENDING") {
                    SoftBadgePill(
                        label = if (suggestion.status == "SAVED") "Remembered ✓" else "Skipped",
                        tone = if (suggestion.status == "SAVED") SoftBadgeTone.SAGE else SoftBadgeTone.BLUSH
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = suggestion.content,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (suggestion.reason.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = suggestion.reason,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (suggestion.status == "PENDING") {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = onSave,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("mimi_memory_approve_${suggestion.id}"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text("Save Memory", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onSkip,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("mimi_memory_skip_${suggestion.id}")
                    ) {
                        Text("No thanks", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MimiThreadHistorySheet(
    threads: List<MimiConversationThread>,
    activeThreadId: String?,
    onSelectThread: (MimiConversationThread) -> Unit,
    onNewChat: () -> Unit,
    onRenameThread: (MimiConversationThread, String) -> Unit,
    onDeleteThread: (MimiConversationThread) -> Unit,
    onDismiss: () -> Unit
) {
    var renamingThread by remember { mutableStateOf<MimiConversationThread?>(null) }
    var deletingThread by remember { mutableStateOf<MimiConversationThread?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SoftSpacing.lg)
                .padding(bottom = SoftSpacing.xl)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Conversations with Mimi", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "${threads.size} saved chats",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = {
                        onNewChat()
                        onDismiss()
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("mimi_sheet_new_chat")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Chat")
                }
            }
            Spacer(Modifier.height(12.dp))

            if (threads.isEmpty()) {
                SoftEmptyState(
                    icon = Icons.Rounded.Forum,
                    title = "No past chats yet",
                    message = "Start a conversation with Mimi and your threads will appear here."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(threads, key = { it.id }) { thread ->
                        val isActive = thread.id == activeThreadId
                        val modeLabel = MimiMode.fromId(thread.mode).label
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (isActive) {
                                MaterialTheme.journalColors.blushCard
                            } else {
                                MaterialTheme.journalColors.pixelWhite
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.journalColors.cottonCandyBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable {
                                    onSelectThread(thread)
                                    onDismiss()
                                }
                                .testTag("mimi_thread_item_${thread.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        PixelTagBadge(text = modeLabel)
                                        Text(
                                            text = "${thread.messageCount} msgs",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = thread.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (thread.preview.isNotBlank()) {
                                        Text(
                                            text = thread.preview,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { renamingThread = thread },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Rename conversation", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(
                                    onClick = { deletingThread = thread },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete conversation", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (renamingThread != null) {
        val t = renamingThread!!
        var draft by remember(t.id) { mutableStateOf(t.title) }
        AlertDialog(
            onDismissRequest = { renamingThread = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.large,
            title = { Text("Rename Conversation", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    SoftTextField(value = draft, onValueChange = { draft = it }, label = "Conversation title")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onRenameThread(t, draft)
                            renamingThread = null
                        }
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(
                    onClick = { renamingThread = null },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text("Cancel") }
            }
        )
    }

    if (deletingThread != null) {
        val t = deletingThread!!
        SoftConfirmDialog(
            title = "Delete Conversation?",
            message = "Delete '${t.title}' permanently from your Mimi history?",
            confirmLabel = "Delete",
            onConfirm = {
                onDeleteThread(t)
                deletingThread = null
            },
            onDismiss = { deletingThread = null }
        )
    }
}
