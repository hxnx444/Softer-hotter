package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.model.MimiMode
import com.example.model.MimiProposedAction
import com.example.ui.components.*
import com.example.ui.theme.DancingScriptFamily
import com.example.ui.theme.SoftSpacing
import com.example.ui.theme.journalColors
import com.example.ui.viewmodel.MimiViewModel
import com.example.ui.viewmodel.SoftHotterAppData
import com.example.ui.viewmodel.SoftHotterViewModel
import java.time.LocalTime

@Composable
fun MimiScreen(
    data: SoftHotterAppData,
    mimiViewModel: MimiViewModel,
    softHotterViewModel: SoftHotterViewModel
) {
    LaunchedEffect(data.mimiPreferences.activeMode, data.mimiThreads.size) {
        mimiViewModel.syncInitialStateIfNeeded(data)
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showHistorySheet by remember { mutableStateOf(false) }

    val selectedMode by mimiViewModel.selectedMode.collectAsState()
    val activeThreadId by mimiViewModel.activeThreadId.collectAsState()
    val optimisticMap by mimiViewModel.optimisticMessagesByThread.collectAsState()
    val isChatStreaming by mimiViewModel.isChatStreaming.collectAsState()
    val chatError by mimiViewModel.chatError.collectAsState()
    val lastFailedPrompt by mimiViewModel.lastFailedPrompt.collectAsState()

    val currentMessages = remember(activeThreadId, data.mimiThreads, optimisticMap) {
        mimiViewModel.resolveMessagesForActiveThread(data)
    }

    var chatInput by remember { mutableStateOf("") }
    var pendingConfirmAction by remember { mutableStateOf<Pair<String, MimiProposedAction>?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .diaryPixelBackground()
    ) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column {
                MimiCompanionHeader(
                    displayName = data.profile.displayName,
                    activeMode = selectedMode,
                    onOpenHistory = { showHistorySheet = true },
                    onStartNewChat = {
                        selectedTab = 0
                        mimiViewModel.startNewThread(selectedMode, data)
                    }
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SoftSpacing.lg, vertical = 8.dp)
                ) {
                    SoftSegmentedTabs(
                        tabs = listOf("Chat", "Daily & Plans", "Memory & Privacy"),
                        selectedIndex = selectedTab,
                        onSelectTab = { selectedTab = it },
                        testTagPrefix = "mimi_tab"
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                val listState = rememberLazyListState()
                LaunchedEffect(currentMessages.size, isChatStreaming) {
                    if (currentMessages.isNotEmpty()) {
                        listState.animateScrollToItem(currentMessages.lastIndex)
                    }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.5.dp, MaterialTheme.journalColors.cottonCandyBorder)
                    ) {
                        Column(modifier = Modifier.padding(vertical = 8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = SoftSpacing.lg),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MimiMode.entries.forEach { mode ->
                                    BlushChip(
                                        label = mode.label,
                                        selected = selectedMode == mode,
                                        onClick = { mimiViewModel.selectMode(mode, data) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${selectedMode.label}: ${selectedMode.tagline}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = SoftSpacing.lg),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(SoftSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (currentMessages.isEmpty()) {
                            item {
                                MimiChatEmptyGreetingCard(
                                    displayName = data.profile.displayName,
                                    mode = selectedMode,
                                    dailyIntention = data.mimiCheckIns.firstOrNull()?.dailyIntention.orEmpty(),
                                    onPromptClick = { prompt ->
                                        mimiViewModel.sendChatMessage(prompt, data)
                                    }
                                )
                            }
                        } else {
                            items(currentMessages, key = { it.id }) { msg ->
                                MimiMessageBubble(
                                    message = msg,
                                    onRequestConfirmAction = { action ->
                                        pendingConfirmAction = msg.id to action
                                    },
                                    onDismissAction = { action ->
                                        mimiViewModel.dismissProposedAction(msg.id, action.id, data)
                                    },
                                    onApproveMemory = { suggestion ->
                                        mimiViewModel.approveSuggestedMemory(msg.id, suggestion, data) { _, feedback ->
                                            softHotterViewModel.showToast(feedback)
                                        }
                                    },
                                    onDismissMemory = { suggestion ->
                                        mimiViewModel.dismissSuggestedMemory(msg.id, suggestion.id, data)
                                    }
                                )
                            }
                        }

                        if (isChatStreaming) {
                            item(key = "typing_indicator") {
                                MimiTypingIndicator()
                            }
                        }

                        if (!chatError.isNullOrBlank()) {
                            item(key = "chat_error") {
                                JournalCard(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentPadding = 12.dp
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = chatError!!,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (!lastFailedPrompt.isNullOrBlank()) {
                                            Spacer(Modifier.width(8.dp))
                                            TextButton(
                                                onClick = { mimiViewModel.retryLastMessage(data) },
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("mimi_retry_button")
                                            ) {
                                                Text("Retry", color = MaterialTheme.colorScheme.onErrorContainer, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (currentMessages.isNotEmpty() && !isChatStreaming) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = SoftSpacing.lg, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            selectedMode.starterPrompts.take(3).forEach { prompt ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.journalColors.strawberryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.journalColors.cottonCandyBorder),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 40.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable { mimiViewModel.sendChatMessage(prompt, data) }
                                ) {
                                    Text(
                                        text = prompt,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.journalColors.onStrawberryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.5.dp, MaterialTheme.journalColors.cottonCandyBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = chatInput,
                                onValueChange = { chatInput = it },
                                placeholder = { Text("Talk to Mimi (${selectedMode.label})...") },
                                singleLine = false,
                                maxLines = 4,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.journalColors.cottonCandyBorder,
                                    focusedContainerColor = MaterialTheme.journalColors.strawberryContainer.copy(alpha = 0.25f),
                                    unfocusedContainerColor = MaterialTheme.journalColors.strawberryContainer.copy(alpha = 0.18f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mimi_chat_input")
                            )
                            Spacer(Modifier.width(8.dp))
                            FilledIconButton(
                                onClick = {
                                    val prompt = chatInput
                                    chatInput = ""
                                    mimiViewModel.sendChatMessage(prompt, data)
                                },
                                enabled = chatInput.isNotBlank() && !isChatStreaming,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("mimi_send_chat_button")
                            ) {
                                if (isChatStreaming) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send to Mimi")
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                MimiDailyTab(
                    data = data,
                    mimiViewModel = mimiViewModel,
                    softHotterViewModel = softHotterViewModel,
                    onLaunchChatPrompt = { mode, prompt ->
                        selectedTab = 0
                        mimiViewModel.selectMode(mode, data)
                        mimiViewModel.sendChatMessage(prompt, data)
                    }
                )
            }

            else -> {
                MimiMemoryPrivacyTab(
                    data = data,
                    mimiViewModel = mimiViewModel,
                    softHotterViewModel = softHotterViewModel
                )
            }
        }
    }

    if (showHistorySheet) {
        MimiThreadHistorySheet(
            threads = data.mimiThreads,
            activeThreadId = activeThreadId,
            onSelectThread = { thread ->
                selectedTab = 0
                mimiViewModel.selectThread(thread)
            },
            onNewChat = {
                selectedTab = 0
                mimiViewModel.startNewThread(selectedMode, data)
            },
            onRenameThread = { thread, newTitle ->
                mimiViewModel.renameThread(thread.id, newTitle) { _, msg ->
                    softHotterViewModel.showToast(msg)
                }
            },
            onDeleteThread = { thread ->
                mimiViewModel.deleteThread(thread.id) { _, msg ->
                    softHotterViewModel.showToast(msg)
                }
            },
            onDismiss = { showHistorySheet = false }
        )
    }

    if (pendingConfirmAction != null) {
        val (msgId, action) = pendingConfirmAction!!
        val label = MimiActionType.fromId(action.actionType)?.label ?: "Save App Update"
        SoftConfirmDialog(
            title = "$label?",
            message = "Confirm saving \"${action.title}\" to your Soft & Hotter diary?",
            confirmLabel = "Confirm & Save",
            isDestructive = false,
            onConfirm = {
                pendingConfirmAction = null
                mimiViewModel.confirmProposedAction(msgId, action, data) { _, feedback ->
                    softHotterViewModel.showToast(feedback)
                }
            },
            onDismiss = { pendingConfirmAction = null }
        )
    }
}

@Composable
fun MimiCompanionHeader(
    displayName: String,
    activeMode: MimiMode,
    onOpenHistory: () -> Unit,
    onStartNewChat: () -> Unit
) {
    val hour = remember { LocalTime.now().hour }
    val greeting = when {
        hour < 12 -> "Good morning, $displayName"
        hour < 17 -> "Soft afternoon, $displayName"
        else -> "Gentle evening, $displayName"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SoftSpacing.lg, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val context = LocalContext.current
        val avatarRequest = remember(context) {
            ImageRequest.Builder(context)
                .data(R.drawable.img_mimi_avatar)
                .size(192)
                .build()
        }
        Box(modifier = Modifier.size(50.dp)) {
            AsyncImage(
                model = avatarRequest,
                contentDescription = "Mimi avatar",
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp)),
                contentScale = ContentScale.Crop
            )
            PixelHeartIcon(
                size = 11.dp,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Mimi",
                    fontFamily = DancingScriptFamily,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                PixelTagBadge(text = activeMode.label, showHeart = true)
            }
            Text(
                text = greeting,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.journalColors.strawberryContainer,
            border = BorderStroke(1.dp, MaterialTheme.journalColors.cottonCandyBorder)
        ) {
            IconButton(
                onClick = onOpenHistory,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("mimi_history_button")
            ) {
                Icon(Icons.Rounded.History, contentDescription = "Conversation history", tint = MaterialTheme.colorScheme.primary)
            }
        }
        Spacer(Modifier.width(6.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.journalColors.lavenderContainer,
            border = BorderStroke(1.dp, MaterialTheme.journalColors.cottonCandyBorder)
        ) {
            IconButton(
                onClick = onStartNewChat,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("mimi_new_chat_button")
            ) {
                Icon(Icons.Rounded.AddComment, contentDescription = "Start new conversation", tint = MaterialTheme.journalColors.onLavenderContainer)
            }
        }
    }
}

@Composable
private fun MimiChatEmptyGreetingCard(
    displayName: String,
    mode: MimiMode,
    dailyIntention: String,
    onPromptClick: (String) -> Unit
) {
    PixelDiaryWindowCard(
        title = "MIMI_CHAT.EXE",
        icon = { PixelComputerIcon(size = 15.dp) },
        headerColor = MaterialTheme.journalColors.strawberryContainer,
        containerColor = MaterialTheme.colorScheme.surface,
        contentPadding = SoftSpacing.lg
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val context = LocalContext.current
            val avatarRequest = remember(context) {
                ImageRequest.Builder(context)
                    .data(R.drawable.img_mimi_avatar)
                    .size(192)
                    .build()
            }
            AsyncImage(
                model = avatarRequest,
                contentDescription = "Mimi companion",
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.8.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Hey $displayName, I'm here",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${mode.label} mode • ${mode.tagline}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            PixelBowIcon()
        }
        if (dailyIntention.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.journalColors.strawberryContainer.copy(alpha = 0.55f),
                modifier = Modifier.pixelDottedBorder(
                    color = MaterialTheme.journalColors.cottonCandyBorder,
                    cornerRadius = 12.dp
                )
            ) {
                Text(
                    text = "Today's intention: \"$dailyIntention\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PixelStarIcon(size = 11.dp)
            PixelMicroLabel(text = "Try asking Mimi", color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            mode.starterPrompts.forEachIndexed { idx, prompt ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.journalColors.strawberryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.2.dp, MaterialTheme.journalColors.cottonCandyBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onPromptClick(prompt) }
                        .testTag("mimi_starter_prompt_$idx")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
