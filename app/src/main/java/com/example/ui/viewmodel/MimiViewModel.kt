package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MimiAiRepository
import com.example.data.MimiDailySuggestionCard
import com.example.data.SoftHotterRepository
import com.example.domain.MimiContextBuilder
import com.example.domain.SeedDefaults
import com.example.model.MimiActionType
import com.example.model.MimiChatJsonCodec
import com.example.model.MimiChatMessage
import com.example.model.MimiCheckIn
import com.example.model.MimiConversationThread
import com.example.model.MimiMode
import com.example.model.MimiPlanCategory
import com.example.model.MimiPreferences
import com.example.model.MimiProposedAction
import com.example.model.MimiMemorySuggestion
import com.example.model.QuickCapture
import com.example.model.WeeklyReset
import com.example.notifications.MimiReminderScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

sealed interface MimiPlanUiState {
    data object Idle : MimiPlanUiState
    data object Loading : MimiPlanUiState
    data class Ready(val message: String, val categories: List<MimiPlanCategory>) : MimiPlanUiState
    data class Error(val message: String) : MimiPlanUiState
}

class MimiViewModel(
    private val repo: SoftHotterRepository,
    private val aiRepo: MimiAiRepository,
    private val uid: String
) : ViewModel() {

    private val _planState = MutableStateFlow<MimiPlanUiState>(MimiPlanUiState.Idle)
    val planState: StateFlow<MimiPlanUiState> = _planState.asStateFlow()

    private val _selectedMode = MutableStateFlow(MimiMode.BESTIE)
    val selectedMode: StateFlow<MimiMode> = _selectedMode.asStateFlow()

    private val _activeThreadId = MutableStateFlow<String?>(null)
    val activeThreadId: StateFlow<String?> = _activeThreadId.asStateFlow()

    private val _optimisticMessagesByThread = MutableStateFlow<Map<String, List<MimiChatMessage>>>(emptyMap())
    val optimisticMessagesByThread: StateFlow<Map<String, List<MimiChatMessage>>> = _optimisticMessagesByThread.asStateFlow()

    private val _isChatStreaming = MutableStateFlow(false)
    val isChatStreaming: StateFlow<Boolean> = _isChatStreaming.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _lastFailedPrompt = MutableStateFlow<String?>(null)
    val lastFailedPrompt: StateFlow<String?> = _lastFailedPrompt.asStateFlow()

    private val _dailySuggestions = MutableStateFlow<List<MimiDailySuggestionCard>>(emptyList())
    val dailySuggestions: StateFlow<List<MimiDailySuggestionCard>> = _dailySuggestions.asStateFlow()

    private val _suggestionsLoading = MutableStateFlow(false)
    val suggestionsLoading: StateFlow<Boolean> = _suggestionsLoading.asStateFlow()

    private val _suggestionsError = MutableStateFlow<String?>(null)
    val suggestionsError: StateFlow<String?> = _suggestionsError.asStateFlow()

    private val _weeklySummaryText = MutableStateFlow<String?>(null)
    val weeklySummaryText: StateFlow<String?> = _weeklySummaryText.asStateFlow()

    private val _weeklySummaryLoading = MutableStateFlow(false)
    val weeklySummaryLoading: StateFlow<Boolean> = _weeklySummaryLoading.asStateFlow()

    private val _weeklySummaryError = MutableStateFlow<String?>(null)
    val weeklySummaryError: StateFlow<String?> = _weeklySummaryError.asStateFlow()

    private val _weeklySuggestionState = MutableStateFlow<String?>(null)
    val weeklySuggestionState: StateFlow<String?> = _weeklySuggestionState.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _journalPrompt = MutableStateFlow<String?>(null)
    val journalPrompt: StateFlow<String?> = _journalPrompt.asStateFlow()

    private var hasSyncedInitialMode = false

    fun syncInitialStateIfNeeded(appData: SoftHotterAppData) {
        if (!hasSyncedInitialMode) {
            hasSyncedInitialMode = true
            _selectedMode.value = MimiMode.fromId(appData.mimiPreferences.activeMode)
            if (_activeThreadId.value == null && appData.mimiThreads.isNotEmpty()) {
                val latest = appData.mimiThreads.maxByOrNull { it.lastMessageAtMs }
                if (latest != null) {
                    _activeThreadId.value = latest.id
                    _selectedMode.value = MimiMode.fromId(latest.mode)
                }
            }
        }
    }

    fun selectMode(mode: MimiMode, appData: SoftHotterAppData) {
        _selectedMode.value = mode
        viewModelScope.launch {
            savePreferencesMap(
                appData.mimiPreferences.copy(activeMode = mode.id)
            )
            val currentThreadId = _activeThreadId.value
            if (!currentThreadId.isNullOrBlank() && appData.mimiThreads.any { it.id == currentThreadId }) {
                repo.updateDoc(uid, "mimiThreads", currentThreadId, mapOf("mode" to mode.id))
            }
        }
    }

    fun selectThread(thread: MimiConversationThread) {
        _activeThreadId.value = thread.id
        _selectedMode.value = MimiMode.fromId(thread.mode)
        _chatError.value = null
        _lastFailedPrompt.value = null
    }

    fun startNewThread(mode: MimiMode = _selectedMode.value, appData: SoftHotterAppData? = null) {
        _activeThreadId.value = null
        _selectedMode.value = mode
        _chatError.value = null
        _lastFailedPrompt.value = null
        if (appData != null) {
            viewModelScope.launch {
                savePreferencesMap(appData.mimiPreferences.copy(activeMode = mode.id))
            }
        }
    }

    fun renameThread(threadId: String, newTitle: String, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        val clean = newTitle.trim().take(140)
        if (clean.isBlank()) return
        viewModelScope.launch {
            repo.updateDoc(uid, "mimiThreads", threadId, mapOf("title" to clean))
                .onSuccess { onResult(true, "Conversation renamed") }
                .onFailure { onResult(false, it.localizedMessage ?: "Could not rename conversation.") }
        }
    }

    fun deleteThread(threadId: String, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            repo.deleteDoc(uid, "mimiThreads", threadId)
                .onSuccess {
                    if (_activeThreadId.value == threadId) {
                        _activeThreadId.value = null
                    }
                    _optimisticMessagesByThread.value = _optimisticMessagesByThread.value - threadId
                    onResult(true, "Conversation deleted")
                }
                .onFailure { onResult(false, it.localizedMessage ?: "Could not delete conversation.") }
        }
    }

    fun resolveMessagesForActiveThread(appData: SoftHotterAppData): List<MimiChatMessage> {
        val id = _activeThreadId.value ?: return emptyList()
        val optimistic = _optimisticMessagesByThread.value[id]
        if (optimistic != null) return optimistic
        val thread = appData.mimiThreads.firstOrNull { it.id == id } ?: return emptyList()
        return MimiChatJsonCodec.decodeMessages(thread.messagesJson)
    }

    fun sendChatMessage(userText: String, appData: SoftHotterAppData) {
        val clean = userText.trim()
        if (clean.isBlank() || _isChatStreaming.value) return

        val existingThreadId = _activeThreadId.value
        val existingThread = existingThreadId?.let { id -> appData.mimiThreads.firstOrNull { it.id == id } }
        val targetThreadId = existingThreadId ?: "thread_${System.currentTimeMillis()}"
        _activeThreadId.value = targetThreadId

        val mode = _selectedMode.value
        val priorMessages = existingThread?.let { MimiChatJsonCodec.decodeMessages(it.messagesJson) }
            ?: _optimisticMessagesByThread.value[targetThreadId].orEmpty()

        val nowMs = System.currentTimeMillis()
        val userMsg = MimiChatMessage(
            id = "msg_u_$nowMs",
            isUser = true,
            text = clean,
            timestampMs = nowMs,
            mode = mode.id
        )
        val afterUser = (priorMessages + userMsg).takeLast(80)
        _optimisticMessagesByThread.value = _optimisticMessagesByThread.value + (targetThreadId to afterUser)
        _isChatStreaming.value = true
        _chatError.value = null
        _lastFailedPrompt.value = null

        val threadTitle = existingThread?.title?.takeIf { it.isNotBlank() && it != "New Chat" }
            ?: clean.replace('\n', ' ').take(48).ifBlank { "${mode.label} Chat" }

        viewModelScope.launch {
            try {
                persistThreadMessages(targetThreadId, threadTitle, mode, afterUser)

                val ctx = MimiContextBuilder.buildContextSummary(
                    data = appData,
                    prefs = appData.mimiPreferences,
                    today = LocalDate.now()
                )
                val result = aiRepo.sendCompanionTurn(
                    userMessage = clean,
                    historyMessages = priorMessages,
                    mode = mode,
                    appContext = ctx,
                    recentCheckIns = appData.mimiCheckIns,
                    userTone = appData.profile.mimiTone,
                    responseLength = appData.mimiPreferences.preferredResponseLength,
                    userName = appData.profile.displayName
                )

                result.onSuccess { turn ->
                    val replyMs = System.currentTimeMillis()
                    val mimiMsg = MimiChatMessage(
                        id = "msg_m_$replyMs",
                        isUser = false,
                        text = turn.reply,
                        timestampMs = replyMs,
                        mode = mode.id,
                        actions = turn.proposedActions,
                        memorySuggestions = turn.suggestedMemories
                    )
                    val finalMessages = (afterUser + mimiMsg).takeLast(80)
                    _optimisticMessagesByThread.value = _optimisticMessagesByThread.value + (targetThreadId to finalMessages)
                    persistThreadMessages(targetThreadId, threadTitle, mode, finalMessages)
                        .onSuccess {
                            _optimisticMessagesByThread.value = _optimisticMessagesByThread.value - targetThreadId
                        }
                }.onFailure { err ->
                    _chatError.value = err.localizedMessage ?: "Mimi could not reply right now."
                    _lastFailedPrompt.value = clean
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _chatError.value = e.localizedMessage ?: "Mimi ran into an unexpected issue."
                _lastFailedPrompt.value = clean
            } finally {
                _isChatStreaming.value = false
            }
        }
    }

    fun retryLastMessage(appData: SoftHotterAppData) {
        val failed = _lastFailedPrompt.value ?: return
        if (_isChatStreaming.value) return
        val threadId = _activeThreadId.value ?: return
        val mode = _selectedMode.value
        val currentMsgs = resolveMessagesForActiveThread(appData)
        // Avoid duplicating the user bubble if the user turn was already appended
        val priorWithoutDuplicate = if (currentMsgs.lastOrNull()?.isUser == true && currentMsgs.lastOrNull()?.text == failed) {
            currentMsgs.dropLast(1)
        } else currentMsgs
        val threadTitle = appData.mimiThreads.firstOrNull { it.id == threadId }?.title
            ?: failed.take(48).ifBlank { "${mode.label} Chat" }

        _isChatStreaming.value = true
        _chatError.value = null
        viewModelScope.launch {
            try {
                val ctx = MimiContextBuilder.buildContextSummary(appData, appData.mimiPreferences, LocalDate.now())
                val result = aiRepo.sendCompanionTurn(
                    userMessage = failed,
                    historyMessages = priorWithoutDuplicate,
                    mode = mode,
                    appContext = ctx,
                    recentCheckIns = appData.mimiCheckIns,
                    userTone = appData.profile.mimiTone,
                    responseLength = appData.mimiPreferences.preferredResponseLength,
                    userName = appData.profile.displayName
                )
                result.onSuccess { turn ->
                    val replyMs = System.currentTimeMillis()
                    val mimiMsg = MimiChatMessage(
                        id = "msg_m_$replyMs",
                        isUser = false,
                        text = turn.reply,
                        timestampMs = replyMs,
                        mode = mode.id,
                        actions = turn.proposedActions,
                        memorySuggestions = turn.suggestedMemories
                    )
                    val finalMessages = (currentMsgs + mimiMsg).takeLast(80)
                    _optimisticMessagesByThread.value = _optimisticMessagesByThread.value + (threadId to finalMessages)
                    _lastFailedPrompt.value = null
                    persistThreadMessages(threadId, threadTitle, mode, finalMessages)
                        .onSuccess {
                            _optimisticMessagesByThread.value = _optimisticMessagesByThread.value - threadId
                        }
                }.onFailure { err ->
                    _chatError.value = err.localizedMessage ?: "Retry failed. Please check your connection."
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isChatStreaming.value = false
            }
        }
    }

    private suspend fun persistThreadMessages(
        threadId: String,
        title: String,
        mode: MimiMode,
        messages: List<MimiChatMessage>
    ): Result<Unit> {
        var trimmed = messages.takeLast(80)
        var encoded = MimiChatJsonCodec.encodeMessages(trimmed)
        while (encoded.length > 190_000 && trimmed.size > 4) {
            trimmed = trimmed.drop(2)
            encoded = MimiChatJsonCodec.encodeMessages(trimmed)
        }
        val preview = trimmed.lastOrNull()?.text.orEmpty().replace('\n', ' ').take(220)
        val lastAt = trimmed.lastOrNull()?.timestampMs ?: System.currentTimeMillis()
        val safeTitle = title.trim().take(140).ifBlank { "${mode.label} Chat" }

        return repo.upsertById(
            uid = uid,
            collectionName = "mimiThreads",
            docId = threadId,
            fullFields = mapOf(
                "title" to safeTitle,
                "mode" to mode.id,
                "preview" to preview,
                "messagesJson" to encoded,
                "messageCount" to trimmed.size,
                "lastMessageAtMs" to lastAt
            ),
            partialUpdates = mapOf(
                "title" to safeTitle,
                "mode" to mode.id,
                "preview" to preview,
                "messagesJson" to encoded,
                "messageCount" to trimmed.size,
                "lastMessageAtMs" to lastAt
            )
        )
    }

    fun confirmProposedAction(
        messageId: String,
        action: MimiProposedAction,
        appData: SoftHotterAppData,
        onFeedback: (Boolean, String) -> Unit
    ) {
        val threadId = _activeThreadId.value ?: return
        viewModelScope.launch {
            val today = LocalDate.now()
            val todayStr = today.toString()
            val parsedType = MimiActionType.fromId(action.actionType)

            val executionResult: Result<String> = when (parsedType) {
                MimiActionType.ADD_PLANNER_TASK -> {
                    val targetDate = today.plusDays(action.dayOffsetFromToday.coerceIn(0, 6).toLong())
                    val monday = targetDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                    val dayIdx = (targetDate.dayOfWeek.value - 1).coerceIn(0, 6)
                    repo.createDoc(
                        uid, "plannerTasks", mapOf(
                            "weekStartDate" to monday.toString(),
                            "dayIndex" to dayIdx,
                            "title" to action.title.trim().take(240),
                            "completed" to false,
                            "priority" to action.priority,
                            "source" to "mimi_chat",
                            "sortOrder" to 0
                        )
                    ).map { "Saved to Weekly Planner" }
                }

                MimiActionType.COMPLETE_PLANNER_TASK -> {
                    val matched = appData.plannerTasks.firstOrNull { it.id == action.targetId }
                        ?: appData.plannerTasks.firstOrNull { !it.completed && it.title.equals(action.title.trim(), ignoreCase = true) }
                        ?: appData.plannerTasks.firstOrNull { !it.completed && it.title.contains(action.title.trim(), ignoreCase = true) }
                    if (matched == null) {
                        Result.failure(IllegalStateException("No matching open task found in your Weekly Planner."))
                    } else {
                        repo.updateDoc(uid, "plannerTasks", matched.id, mapOf("completed" to true))
                            .map { "Marked '${matched.title}' complete" }
                    }
                }

                MimiActionType.ADD_HABIT -> {
                    val category = action.categoryOrStage.trim().take(50).ifBlank { "Wellness" }
                    repo.createDoc(
                        uid, "habits", mapOf(
                            "title" to action.title.trim().take(120),
                            "description" to action.details.trim().take(400),
                            "category" to category,
                            "frequency" to "Daily",
                            "reminderTime" to "",
                            "sortOrder" to appData.habits.size,
                            "active" to true
                        )
                    ).map { "Habit '${action.title}' created" }
                }

                MimiActionType.TOGGLE_HABIT_TODAY -> {
                    val activeHabits = appData.habits.filter { it.active }
                    val matched = activeHabits.firstOrNull { it.id == action.targetId }
                        ?: activeHabits.firstOrNull { it.title.equals(action.title.trim(), ignoreCase = true) }
                        ?: activeHabits.firstOrNull { it.title.contains(action.title.trim(), ignoreCase = true) }
                    if (matched == null) {
                        Result.failure(IllegalStateException("Could not find active habit '${action.title}'."))
                    } else {
                        val docId = "${todayStr}_${matched.id}"
                        repo.upsertById(
                            uid, "habitLogs", docId,
                            fullFields = mapOf("date" to todayStr, "habitId" to matched.id, "completed" to true),
                            partialUpdates = mapOf("completed" to true)
                        ).map { "Checked off '${matched.title}' for today" }
                    }
                }

                MimiActionType.SUGGEST_WORKOUT_LOG -> {
                    val matched = appData.workoutRoutines.firstOrNull { it.id == action.targetId }
                        ?: appData.workoutRoutines.firstOrNull {
                            it.title.equals(action.title.trim(), ignoreCase = true) ||
                                it.title.contains(action.title.trim(), ignoreCase = true)
                        }
                    val routineTitle = (matched?.title ?: action.title.trim()).take(120)
                    val duration = (matched?.durationMinutes ?: action.durationOrHours.toInt()).coerceIn(5, 300)
                    repo.createDoc(
                        uid, "workoutLogs", mapOf(
                            "date" to todayStr,
                            "routineId" to (matched?.id ?: ""),
                            "routineTitle" to routineTitle,
                            "durationMinutes" to duration,
                            "energyLevel" to "Balanced",
                            "notes" to action.details.ifBlank { "Suggested by Mimi" }.take(1000),
                            "completed" to true
                        )
                    ).map { "Logged '$routineTitle' ($duration min)" }
                }

                MimiActionType.ADD_SELF_CARE_TASK -> {
                    val hint = "${action.categoryOrStage} ${action.title}".lowercase()
                    val subsection = when {
                        "hair" in hint -> "HAIR_CARE"
                        "body" in hint -> "BODY_CARE"
                        else -> "SKINCARE"
                    }
                    repo.createDoc(
                        uid, "selfCareItems", mapOf(
                            "subsection" to subsection,
                            "itemType" to "ROUTINE_TASK",
                            "period" to "Evening",
                            "title" to action.title.trim().take(140),
                            "instructions" to action.details.trim().take(800),
                            "frequency" to "Daily",
                            "notes" to "Added with Mimi",
                            "sortOrder" to appData.selfCareItems.size
                        )
                    ).map { "Added to Self-Care" }
                }

                MimiActionType.ADD_STUDY_TOPIC -> {
                    val stageTitle = action.categoryOrStage.trim().take(120).ifBlank { "AI Engineering Track" }
                    repo.createDoc(
                        uid, "studyTopics", mapOf(
                            "stageNumber" to 4,
                            "stageTitle" to stageTitle,
                            "title" to action.title.trim().take(160),
                            "subtopics" to action.details.trim().take(600),
                            "courseOrResource" to "",
                            "phase" to "LEARN",
                            "hoursLogged" to 0.0,
                            "deadline" to "",
                            "notes" to "Suggested with Mimi",
                            "completed" to false,
                            "sortOrder" to appData.studyTopics.size
                        )
                    ).map { "Added to AI Studio" }
                }

                MimiActionType.LOG_STUDY_SESSION -> {
                    val hours = action.durationOrHours.coerceIn(0.25, 12.0)
                    repo.createDoc(
                        uid, "studyLogs", mapOf(
                            "date" to todayStr,
                            "topicTitle" to action.title.trim().take(160),
                            "hours" to hours,
                            "notes" to action.details.ifBlank { "Logged via Mimi Study Buddy" }.take(1500)
                        )
                    ).map { "Logged ${String.format("%.1f", hours)}h study session" }
                }

                null -> Result.failure(IllegalArgumentException("Unsupported action type."))
            }

            executionResult.onSuccess { successNote ->
                updateActionInThread(threadId, appData, messageId, action.id, "APPLIED", successNote)
                onFeedback(true, successNote)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Could not save change."
                updateActionInThread(threadId, appData, messageId, action.id, "FAILED", msg)
                onFeedback(false, msg)
            }
        }
    }

    fun dismissProposedAction(messageId: String, actionId: String, appData: SoftHotterAppData) {
        val threadId = _activeThreadId.value ?: return
        viewModelScope.launch {
            updateActionInThread(threadId, appData, messageId, actionId, "DISMISSED", "Dismissed")
        }
    }

    private suspend fun updateActionInThread(
        threadId: String,
        appData: SoftHotterAppData,
        messageId: String,
        actionId: String,
        newStatus: String,
        statusNote: String
    ) {
        val thread = appData.mimiThreads.firstOrNull { it.id == threadId }
        val msgs = thread?.let { MimiChatJsonCodec.decodeMessages(it.messagesJson) }
            ?: _optimisticMessagesByThread.value[threadId].orEmpty()
        val updated = msgs.map { m ->
            if (m.id != messageId) m else m.copy(
                actions = m.actions.map { a ->
                    if (a.id == actionId) a.copy(status = newStatus, statusNote = statusNote) else a
                }
            )
        }
        val mode = MimiMode.fromId(thread?.mode ?: _selectedMode.value.id)
        persistThreadMessages(threadId, thread?.title ?: "${mode.label} Chat", mode, updated)
    }

    fun approveSuggestedMemory(
        messageId: String,
        suggestion: MimiMemorySuggestion,
        appData: SoftHotterAppData,
        onFeedback: (Boolean, String) -> Unit
    ) {
        val threadId = _activeThreadId.value ?: return
        viewModelScope.launch {
            val cleanContent = suggestion.content.trim().take(500)
            if (cleanContent.isBlank()) {
                onFeedback(false, "Memory content cannot be empty.")
                return@launch
            }
            val validCat = if (suggestion.category in listOf("PREFERENCE", "GOAL", "PROJECT", "STYLE", "PLAN")) {
                suggestion.category
            } else "PREFERENCE"

            repo.createDoc(
                uid, "mimiMemories", mapOf(
                    "category" to validCat,
                    "content" to cleanContent,
                    "source" to "MIMI_SUGGESTED",
                    "approved" to true
                )
            ).onSuccess {
                updateMemorySuggestionInThread(threadId, appData, messageId, suggestion.id, "SAVED")
                onFeedback(true, "Saved to Mimi's Memory")
            }.onFailure { err ->
                onFeedback(false, err.localizedMessage ?: "Could not save memory.")
            }
        }
    }

    fun dismissSuggestedMemory(messageId: String, suggestionId: String, appData: SoftHotterAppData) {
        val threadId = _activeThreadId.value ?: return
        viewModelScope.launch {
            updateMemorySuggestionInThread(threadId, appData, messageId, suggestionId, "DISMISSED")
        }
    }

    private suspend fun updateMemorySuggestionInThread(
        threadId: String,
        appData: SoftHotterAppData,
        messageId: String,
        suggestionId: String,
        newStatus: String
    ) {
        val thread = appData.mimiThreads.firstOrNull { it.id == threadId }
        val msgs = thread?.let { MimiChatJsonCodec.decodeMessages(it.messagesJson) }
            ?: _optimisticMessagesByThread.value[threadId].orEmpty()
        val updated = msgs.map { m ->
            if (m.id != messageId) m else m.copy(
                memorySuggestions = m.memorySuggestions.map { s ->
                    if (s.id == suggestionId) s.copy(status = newStatus) else s
                }
            )
        }
        val mode = MimiMode.fromId(thread?.mode ?: _selectedMode.value.id)
        persistThreadMessages(threadId, thread?.title ?: "${mode.label} Chat", mode, updated)
    }

    // --- Memory CRUD ---
    fun saveMemory(
        existingId: String?,
        category: String,
        content: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val clean = content.trim().take(500)
        if (clean.isBlank()) {
            onResult(false, "Please write something for Mimi to remember.")
            return
        }
        val validCat = if (category in listOf("PREFERENCE", "GOAL", "PROJECT", "STYLE", "PLAN")) category else "PREFERENCE"
        viewModelScope.launch {
            val res = if (existingId.isNullOrBlank()) {
                repo.createDoc(
                    uid, "mimiMemories", mapOf(
                        "category" to validCat,
                        "content" to clean,
                        "source" to "USER",
                        "approved" to true
                    )
                ).map { }
            } else {
                repo.updateDoc(
                    uid, "mimiMemories", existingId, mapOf(
                        "category" to validCat,
                        "content" to clean
                    )
                )
            }
            res.onSuccess { onResult(true, "Memory saved") }
                .onFailure { onResult(false, it.localizedMessage ?: "Failed to save memory.") }
        }
    }

    fun deleteMemory(memoryId: String, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            repo.deleteDoc(uid, "mimiMemories", memoryId)
                .onSuccess { onResult(true, "Memory forgotten") }
                .onFailure { onResult(false, it.localizedMessage ?: "Could not delete memory.") }
        }
    }

    // --- Privacy, Daily Features, & Gentle Reminders ---
    fun updatePreferences(
        context: Context,
        updated: MimiPreferences,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            savePreferencesMap(updated)
                .onSuccess {
                    MimiReminderScheduler.saveAndSchedule(context.applicationContext, updated)
                    onResult(true, "Preferences updated")
                }
                .onFailure {
                    onResult(false, it.localizedMessage ?: "Could not save preferences.")
                }
        }
    }

    private suspend fun savePreferencesMap(prefs: MimiPreferences): Result<Unit> {
        val fields = mapOf(
            "allowHabits" to prefs.allowHabits,
            "allowWorkouts" to prefs.allowWorkouts,
            "allowSelfCare" to prefs.allowSelfCare,
            "allowSalah" to prefs.allowSalah,
            "allowPlanner" to prefs.allowPlanner,
            "allowStudy" to prefs.allowStudy,
            "allowChallenge" to prefs.allowChallenge,
            "allowJournal" to prefs.allowJournal,
            "allowGoals" to prefs.allowGoals,
            "dailyFeaturesEnabled" to prefs.dailyFeaturesEnabled,
            "morningCheckInEnabled" to prefs.morningCheckInEnabled,
            "eveningReflectionEnabled" to prefs.eveningReflectionEnabled,
            "weeklySummaryEnabled" to prefs.weeklySummaryEnabled,
            "gentleRemindersEnabled" to prefs.gentleRemindersEnabled,
            "morningReminderHour" to prefs.morningReminderHour.coerceIn(0, 23),
            "morningReminderMinute" to prefs.morningReminderMinute.coerceIn(0, 59),
            "eveningReminderHour" to prefs.eveningReminderHour.coerceIn(0, 23),
            "eveningReminderMinute" to prefs.eveningReminderMinute.coerceIn(0, 59),
            "preferredResponseLength" to prefs.preferredResponseLength.take(20),
            "activeMode" to MimiMode.fromId(prefs.activeMode).id
        )
        return repo.upsertById(uid, "mimiSettings", "preferences", fields, fields)
    }

    // --- Daily Intention, Personalized Suggestions & Weekly Progress Summary ---
    fun saveDailyIntention(
        date: LocalDate,
        existing: MimiCheckIn?,
        intentionText: String,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val dateStr = date.toString()
        val clean = intentionText.trim().take(500)
        viewModelScope.launch {
            repo.upsertById(
                uid, "mimiCheckIns", dateStr,
                fullFields = mapOf(
                    "date" to dateStr,
                    "mood" to (existing?.mood ?: "Calm"),
                    "energy" to (existing?.energy ?: "Medium"),
                    "preferredDayType" to (existing?.preferredDayType ?: "Balanced"),
                    "dailyIntention" to clean
                ),
                partialUpdates = mapOf("dailyIntention" to clean)
            ).onSuccess {
                onResult(true, "Daily intention saved")
            }.onFailure {
                onResult(false, it.localizedMessage ?: "Could not save intention.")
            }
        }
    }

    fun refreshDailySuggestions(appData: SoftHotterAppData) {
        if (_suggestionsLoading.value) return
        viewModelScope.launch {
            _suggestionsLoading.value = true
            _suggestionsError.value = null
            val ctx = MimiContextBuilder.buildContextSummary(appData, appData.mimiPreferences, LocalDate.now())
            aiRepo.generatePersonalizedSuggestions(ctx, _selectedMode.value)
                .onSuccess { cards ->
                    _dailySuggestions.value = cards
                }
                .onFailure { err ->
                    _suggestionsError.value = err.localizedMessage ?: "Could not load suggestions."
                }
            _suggestionsLoading.value = false
        }
    }

    fun generateWeeklySummary(appData: SoftHotterAppData) {
        if (_weeklySummaryLoading.value) return
        viewModelScope.launch {
            _weeklySummaryLoading.value = true
            _weeklySummaryError.value = null
            val today = LocalDate.now()
            val stats = MimiContextBuilder.buildWeeklyStatsSummary(appData, today)
            val ctx = MimiContextBuilder.buildContextSummary(appData, appData.mimiPreferences, today)
            aiRepo.generateWeeklyProgressSummary(stats, ctx)
                .onSuccess { _weeklySummaryText.value = it }
                .onFailure { err ->
                    _weeklySummaryError.value = err.localizedMessage ?: "Could not summarize your week."
                }
            _weeklySummaryLoading.value = false
        }
    }

    // --- Existing Daily Plan / Reflection / Quick Capture / Weekly Reset / Journal Integrations ---
    fun generateMorningCheckInPlan(
        date: LocalDate,
        mood: String,
        energy: String,
        preferredDayType: String,
        importantPlans: String,
        deadlines: String,
        notes: String,
        appData: SoftHotterAppData,
        dailyIntention: String = ""
    ) {
        viewModelScope.launch {
            _planState.value = MimiPlanUiState.Loading
            val contextSummary = MimiContextBuilder.buildContextSummary(appData, appData.mimiPreferences, date)
            val adaptationSummary = appData.mimiCheckIns.take(7).joinToString("; ") {
                "${it.date}: energy=${it.energy}, accepted=${it.acceptedCount}, rejected=${it.rejectedCount}"
            }.ifBlank { "No prior check-ins yet" }

            val dateStr = date.toString()
            val existing = appData.mimiCheckIns.firstOrNull { it.date == dateStr }
            val resolvedIntention = dailyIntention.trim().ifBlank { existing?.dailyIntention.orEmpty() }

            aiRepo.generateDailyPlan(
                mood, energy, preferredDayType, importantPlans, deadlines, notes,
                contextSummary, adaptationSummary, resolvedIntention
            ).onSuccess { result ->
                _planState.value = MimiPlanUiState.Ready(result.mimiMessage, result.categories)
                val encodedPlan = SeedDefaults.encodeMimiPlan(result.categories)
                repo.upsertById(
                    uid, "mimiCheckIns", dateStr,
                    fullFields = mapOf(
                        "date" to dateStr,
                        "mood" to mood,
                        "energy" to energy,
                        "preferredDayType" to preferredDayType,
                        "importantPlans" to importantPlans.take(1500),
                        "deadlines" to deadlines.take(1000),
                        "notes" to notes.take(1500),
                        "planJson" to encodedPlan,
                        "mimiMessage" to result.mimiMessage.take(1500),
                        "acceptedCount" to (existing?.acceptedCount ?: 0),
                        "rejectedCount" to (existing?.rejectedCount ?: 0),
                        "wentWell" to (existing?.wentWell ?: ""),
                        "difficult" to (existing?.difficult ?: ""),
                        "accomplished" to (existing?.accomplished ?: ""),
                        "improveTomorrow" to (existing?.improveTomorrow ?: ""),
                        "dailyIntention" to resolvedIntention.take(500)
                    ),
                    partialUpdates = mapOf(
                        "mood" to mood,
                        "energy" to energy,
                        "preferredDayType" to preferredDayType,
                        "importantPlans" to importantPlans.take(1500),
                        "deadlines" to deadlines.take(1000),
                        "notes" to notes.take(1500),
                        "planJson" to encodedPlan,
                        "mimiMessage" to result.mimiMessage.take(1500),
                        "dailyIntention" to resolvedIntention.take(500)
                    )
                )
            }.onFailure { err ->
                _planState.value = MimiPlanUiState.Error(
                    err.localizedMessage ?: "Mimi could not generate a plan right now."
                )
            }
        }
    }

    fun updatePlanItemStatus(
        checkIn: MimiCheckIn,
        categoryIndex: Int,
        itemIndex: Int,
        newStatus: String,
        alsoAddToPlanner: Boolean = false
    ) {
        val cats = SeedDefaults.decodeMimiPlan(checkIn.planJson).toMutableList()
        if (categoryIndex !in cats.indices) return
        val cat = cats[categoryIndex]
        val items = cat.items.toMutableList()
        if (itemIndex !in items.indices) return
        val oldItem = items[itemIndex]
        items[itemIndex] = oldItem.copy(status = newStatus)
        cats[categoryIndex] = cat.copy(items = items)

        val acceptedDelta = if (newStatus == "ACCEPTED" && oldItem.status != "ACCEPTED") 1 else 0
        val rejectedDelta = if (newStatus == "REJECTED" && oldItem.status != "REJECTED") 1 else 0

        viewModelScope.launch {
            repo.updateDoc(
                uid, "mimiCheckIns", checkIn.date,
                mapOf(
                    "planJson" to SeedDefaults.encodeMimiPlan(cats),
                    "acceptedCount" to (checkIn.acceptedCount + acceptedDelta),
                    "rejectedCount" to (checkIn.rejectedCount + rejectedDelta)
                )
            )
            if (alsoAddToPlanner && newStatus == "ACCEPTED") {
                val today = LocalDate.now()
                val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val dayIdx = (today.dayOfWeek.value - 1).coerceIn(0, 6)
                repo.createDoc(
                    uid, "plannerTasks", mapOf(
                        "weekStartDate" to monday.toString(),
                        "dayIndex" to dayIdx,
                        "title" to oldItem.text.take(240),
                        "completed" to false,
                        "priority" to (cat.category == "Must Do"),
                        "source" to "mimi_${checkIn.date}",
                        "sortOrder" to 0
                    )
                )
            }
        }
    }

    fun saveEveningReflection(
        date: LocalDate,
        existing: MimiCheckIn?,
        wentWell: String,
        difficult: String,
        accomplished: String,
        improveTomorrow: String
    ) {
        val dateStr = date.toString()
        viewModelScope.launch {
            repo.upsertById(
                uid, "mimiCheckIns", dateStr,
                fullFields = mapOf(
                    "date" to dateStr,
                    "mood" to (existing?.mood ?: "Calm"),
                    "energy" to (existing?.energy ?: "Medium"),
                    "preferredDayType" to (existing?.preferredDayType ?: "Balanced"),
                    "wentWell" to wentWell.take(1500),
                    "difficult" to difficult.take(1500),
                    "accomplished" to accomplished.take(1500),
                    "improveTomorrow" to improveTomorrow.take(1500),
                    "dailyIntention" to (existing?.dailyIntention ?: "")
                ),
                partialUpdates = mapOf(
                    "wentWell" to wentWell.take(1500),
                    "difficult" to difficult.take(1500),
                    "accomplished" to accomplished.take(1500),
                    "improveTomorrow" to improveTomorrow.take(1500)
                )
            )
        }
    }

    fun suggestCaptureDestination(capture: QuickCapture, onError: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            aiRepo.suggestQuickCaptureDestination(capture.content, capture.captureType)
                .onSuccess { suggestion ->
                    repo.updateDoc(
                        uid, "quickCaptures", capture.id,
                        mapOf("suggestedDestination" to suggestion.destination)
                    )
                }
                .onFailure { err ->
                    onError(err.localizedMessage ?: "Mimi suggestion failed.")
                }
            _isBusy.value = false
        }
    }

    fun generateWeeklyResetAdvice(reset: WeeklyReset, appData: SoftHotterAppData, onError: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val lookingBack = "Went well: ${reset.wentWell}; Accomplished: ${reset.accomplished}; Habits: ${reset.habitsMaintained}; Difficult: ${reset.difficult}"
            val lookingAhead = "Priorities: ${reset.priorityOne}, ${reset.priorityTwo}, ${reset.priorityThree}; Study: ${reset.studyGoals}; Workout: ${reset.workoutPlans}; Self-Care: ${reset.selfCarePriorities}"
            val stats = MimiContextBuilder.buildContextSummary(appData, appData.mimiPreferences, LocalDate.now())
            aiRepo.generateWeeklyResetSuggestion(lookingBack, lookingAhead, stats)
                .onSuccess { text ->
                    _weeklySuggestionState.value = text
                    repo.upsertById(
                        uid, "weeklyResets", reset.weekStartDate,
                        fullFields = mapOf("weekStartDate" to reset.weekStartDate, "mimiSuggestion" to text.take(4000)),
                        partialUpdates = mapOf("mimiSuggestion" to text.take(4000))
                    )
                }
                .onFailure { err -> onError(err.localizedMessage ?: "Could not generate weekly advice.") }
            _isBusy.value = false
        }
    }

    fun requestJournalPrompt(mood: String, onError: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            aiRepo.generateJournalPrompt(mood)
                .onSuccess { _journalPrompt.value = it }
                .onFailure { onError(it.localizedMessage ?: "Could not fetch reflection prompt.") }
            _isBusy.value = false
        }
    }
}
