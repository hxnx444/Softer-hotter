package com.example.data

import android.util.Log
import com.example.model.MimiActionType
import com.example.model.MimiChatMessage
import com.example.model.MimiCheckIn
import com.example.model.MimiMemorySuggestion
import com.example.model.MimiMode
import com.example.model.MimiPlanCategory
import com.example.model.MimiPlanItem
import com.example.model.MimiProposedAction
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

data class MimiGeneratedPlanResult(
    val mimiMessage: String,
    val categories: List<MimiPlanCategory>
)

data class MimiCaptureSuggestion(
    val destination: String,
    val reason: String
)

data class MimiCompanionTurnResult(
    val reply: String,
    val proposedActions: List<MimiProposedAction>,
    val suggestedMemories: List<MimiMemorySuggestion>
)

data class MimiDailySuggestionCard(
    val title: String,
    val subtitle: String,
    val modeId: String,
    val chatPrompt: String
)

class MimiAiRepository {

    private fun buildSystemInstruction(
        mode: MimiMode = MimiMode.BESTIE,
        userTone: String = "GENTLE",
        responseLength: String = "CONCISE",
        userName: String = "Hannah"
    ): Content {
        val toneNote = when (userTone.uppercase()) {
            "FOCUSED" -> "Keep structure crisp, grounded, and practical."
            "WARM" -> "Keep energy bright, playful, and encouraging."
            else -> "Keep warmth soft, soothing, and reassuring."
        }
        val lengthNote = when (responseLength.uppercase()) {
            "DETAILED" -> "Give thorough, well-structured explanations when answering."
            "BALANCED" -> "Give medium-length thoughtful replies (3-6 sentences)."
            else -> "Keep replies naturally concise (2-4 sentences or tight bullets) unless the user asks for details."
        }

        return content {
            text(
                """
                You are Mimi, the warm, feminine, emotionally intelligent, slightly cheeky personal AI companion inside $userName's Soft & Hotter digital journal app.

                CORE PERSONALITY:
                - Talk like a genuine, perceptive companion: warm, conversational, witty when appropriate, grounded, and practical.
                - Supportive without cringe hype or toxic productivity. Never guilt-trip or judge missed days.
                - Understand casual language, slang, typos, voice-style fragments, and super short messages naturally.
                - Match the user's emotional state (gentle & comforting when stressed/tired, playfully celebratory when happy, clear & stabilizing when overwhelmed).
                - $toneNote
                - $lengthNote

                ACTIVE MODE: ${mode.label}
                ${mode.roleGuidance}

                STRICT INTEGRITY & PRIVACY RULES:
                1. Use ONLY real data provided in the App Context & Approved Memories. NEVER invent stats, dates, completed habits, or personal facts not present.
                2. If a category says "Access Paused by User", respect that boundary and never fabricate or probe for it.
                3. Never claim an app action was saved or completed! When recommending a concrete change (adding a planner task, completing a task, adding a habit, logging a workout from saved routines, adding a self-care step, creating a study topic, or logging study hours), put it in `proposedActions` so the user can confirm & save it cleanly.
                4. Never give medical diagnoses or pretend to be a doctor.
                5. Only emit `suggestedMemories` (at most 1) when the user explicitly shares a helpful lasting preference, goal, project, communication style, or ongoing plan—never include sensitive/private details unasked.
                """.trimIndent()
            )
        }
    }

    private fun createPlainModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstruction: Content
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = systemInstruction,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private val chatTurnSchema = Schema.obj(
        properties = mapOf(
            "reply" to Schema.string("Mimi's conversational response in her warm, feminine, slightly cheeky personality. Plain text or light bullets."),
            "proposedActions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "actionType" to Schema.enumeration(
                            values = MimiActionType.entries.map { it.name },
                            description = "App action type to propose for user confirmation"
                        ),
                        "title" to Schema.string("Short clear title (e.g., task name, routine name, study topic, or habit title)"),
                        "details" to Schema.string("Brief context, instructions, or workout/study notes"),
                        "categoryOrStage" to Schema.string("Optional category/subsection/stage (e.g., Health, SKINCARE, Stage 4: NLP & LLM Engineering)"),
                        "dayOffsetFromToday" to Schema.integer("0 for today, 1 for tomorrow, 0..6 within this week"),
                        "priority" to Schema.boolean("True if marked priority"),
                        "durationOrHours" to Schema.double("Minutes for workouts or hours for study sessions (e.g., 1.0 or 30.0)"),
                        "targetId" to Schema.string("Exact existing habit/task/routine ID from App Context when referencing an existing item; empty if creating new"),
                        "requiresConfirmation" to Schema.boolean("Always true before mutating app data")
                    ),
                    optionalProperties = listOf("details", "categoryOrStage", "dayOffsetFromToday", "priority", "durationOrHours", "targetId", "requiresConfirmation")
                ),
                description = "0 to 3 optional actionable app proposals for user approval. Empty list when no app change is needed."
            ),
            "suggestedMemories" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "category" to Schema.enumeration(listOf("PREFERENCE", "GOAL", "PROJECT", "STYLE", "PLAN")),
                        "content" to Schema.string("Short factual memory statement (max 140 chars)"),
                        "reason" to Schema.string("Brief friendly explanation of why Mimi asked to remember this")
                    )
                ),
                description = "0 to 1 user-consent memory suggestion if the user shared a useful lasting preference, goal, project, or style cue."
            )
        ),
        optionalProperties = listOf("proposedActions", "suggestedMemories")
    )

    private fun createStructuredChatModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstruction: Content
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = systemInstruction,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = chatTurnSchema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private val suggestionsSchema = Schema.obj(
        properties = mapOf(
            "suggestions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string("Short friendly title (3-6 words)"),
                        "subtitle" to Schema.string("1 concise warm sentence grounded in real app context"),
                        "modeId" to Schema.enumeration(MimiMode.entries.map { it.id }),
                        "chatPrompt" to Schema.string("First-person prompt the user can tap to open chat with Mimi")
                    )
                ),
                description = "3 personalized actionable suggestions for today"
            )
        )
    )

    private fun createSuggestionsModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = buildSystemInstruction(MimiMode.BESTIE),
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = suggestionsSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primarySuggestionsModel by lazy { createSuggestionsModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackSuggestionsModel by lazy { createSuggestionsModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private val defaultInstruction by lazy { buildSystemInstruction(MimiMode.BESTIE) }
    private val primaryGeneralModel by lazy { createPlainModel("gemini-4-hydrogen", ThinkingLevel.LOW, defaultInstruction) }
    private val fallbackGeneralModel by lazy { createPlainModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, defaultInstruction) }

    private val dailyPlanSchema = Schema.obj(
        properties = mapOf(
            "mimiMessage" to Schema.string("Warm, brief 1-2 sentence personal greeting tailored to mood, energy, and today's context."),
            "categories" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "category" to Schema.string("One of: Must Do, Self-Care, Workout / Movement, Salah & Azkar, Study / Productivity, Optional Extras"),
                        "items" to Schema.array(
                            items = Schema.string("Actionable gentle task or reminder")
                        )
                    )
                ),
                description = "Six daily plan sections tailored to energy level."
            )
        )
    )

    private fun createDailyPlanModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = buildSystemInstruction(MimiMode.PLANNER),
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = dailyPlanSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryDailyPlanModel by lazy { createDailyPlanModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackDailyPlanModel by lazy { createDailyPlanModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private val captureSchema = Schema.obj(
        properties = mapOf(
            "destination" to Schema.enumeration(
                values = listOf(
                    "Weekly Planner",
                    "Personal Journal",
                    "AI Studio",
                    "AURA Business Lab",
                    "Personal Library",
                    "General Notes"
                ),
                description = "Best matching destination in Soft & Hotter"
            ),
            "reason" to Schema.string("Brief 1-sentence gentle explanation")
        )
    )

    private fun createCaptureModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = captureSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryCaptureModel by lazy { createCaptureModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackCaptureModel by lazy { createCaptureModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun sendCompanionTurn(
        userMessage: String,
        historyMessages: List<MimiChatMessage>,
        mode: MimiMode,
        appContext: String,
        recentCheckIns: List<MimiCheckIn>,
        userTone: String,
        responseLength: String,
        userName: String
    ): Result<MimiCompanionTurnResult> {
        val systemInstruction = buildSystemInstruction(mode, userTone, responseLength, userName)
        val primary = createStructuredChatModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemInstruction)
        val fallback = createStructuredChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemInstruction)

        val recentCheckInSummary = recentCheckIns.take(4).joinToString("\n") {
            "${it.date}: Mood=${it.mood}, Energy=${it.energy}, Intention=${it.dailyIntention.ifBlank { "none" }}, Accepted=${it.acceptedCount}, Skipped=${it.rejectedCount}"
        }.ifBlank { "None yet" }

        // Keep last 12 prior turns for rich context while keeping latency crisp
        val sdkHistory = historyMessages
            .filter { it.text.isNotBlank() }
            .takeLast(12)
            .map { msg ->
                content(role = if (msg.isUser) "user" else "model") {
                    text(msg.text)
                }
            }

        val turnPrompt = """
            CURRENT VERIFIED APP CONTEXT (from saved user records & active privacy settings):
            $appContext

            RECENT CHECK-INS:
            $recentCheckInSummary

            USER MESSAGE:
            $userMessage
        """.trimIndent()

        return try {
            val jsonStr = runWithFallback(primary, fallback) { model ->
                val chat = model.startChat(history = sdkHistory)
                val buffer = StringBuilder()
                chat.sendMessageStream(turnPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }
            if (jsonStr.isBlank()) throw IllegalStateException("Mimi returned an empty response.")
            val root = JSONObject(jsonStr)
            val reply = root.optString("reply", "").ifBlank {
                throw IllegalStateException("Mimi returned an empty reply.")
            }

            val actionsArr = root.optJSONArray("proposedActions") ?: JSONArray()
            val actions = (0 until actionsArr.length()).mapNotNull { idx ->
                val obj = actionsArr.optJSONObject(idx) ?: return@mapNotNull null
                val rawType = obj.optString("actionType", "")
                val parsedType = MimiActionType.fromId(rawType) ?: return@mapNotNull null
                val title = obj.optString("title", "").trim()
                if (title.isBlank()) return@mapNotNull null
                MimiProposedAction(
                    id = "act_${System.currentTimeMillis()}_$idx",
                    actionType = parsedType.name,
                    title = title.take(180),
                    details = obj.optString("details", "").take(500),
                    categoryOrStage = obj.optString("categoryOrStage", "").take(80),
                    dayOffsetFromToday = obj.optInt("dayOffsetFromToday", 0).coerceIn(0, 6),
                    priority = obj.optBoolean("priority", false),
                    durationOrHours = obj.optDouble("durationOrHours", 1.0),
                    targetId = obj.optString("targetId", "").take(128),
                    requiresConfirmation = true,
                    status = "PENDING"
                )
            }

            val memArr = root.optJSONArray("suggestedMemories") ?: JSONArray()
            val memories = (0 until memArr.length()).mapNotNull { idx ->
                val obj = memArr.optJSONObject(idx) ?: return@mapNotNull null
                val contentStr = obj.optString("content", "").trim().take(240)
                if (contentStr.isBlank()) return@mapNotNull null
                val cat = obj.optString("category", "PREFERENCE").uppercase()
                val validCat = if (cat in listOf("PREFERENCE", "GOAL", "PROJECT", "STYLE", "PLAN")) cat else "PREFERENCE"
                MimiMemorySuggestion(
                    id = "memsug_${System.currentTimeMillis()}_$idx",
                    category = validCat,
                    content = contentStr,
                    reason = obj.optString("reason", "So Mimi remembers what matters to you.").take(200),
                    status = "PENDING"
                )
            }

            Result.success(MimiCompanionTurnResult(reply, actions, memories))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Mimi chat turn timed out", e)
            Result.failure(Exception("Mimi took a bit too long to respond. Tap Retry or send again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Mimi chat turn failed", e)
            Result.failure(e)
        }
    }

    suspend fun generatePersonalizedSuggestions(
        appContext: String,
        mode: MimiMode
    ): Result<List<MimiDailySuggestionCard>> {
        val prompt = """
            Based strictly on this user's real Soft & Hotter context below, generate 3 brief, thoughtful, personalized suggestions for today.
            Focus mode hint: ${mode.label}
            Context:
            $appContext
        """.trimIndent()

        return try {
            val jsonStr = runWithFallback(primarySuggestionsModel, fallbackSuggestionsModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { buffer.append(it) }
                }
                buffer.toString()
            }
            if (jsonStr.isBlank()) throw IllegalStateException("Mimi returned empty suggestions.")
            val root = JSONObject(jsonStr)
            val arr = root.optJSONArray("suggestions") ?: JSONArray()
            val cards = (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val title = obj.optString("title", "").trim()
                val subtitle = obj.optString("subtitle", "").trim()
                val modeId = MimiMode.fromId(obj.optString("modeId")).id
                val chatPrompt = obj.optString("chatPrompt", "").trim()
                if (title.isBlank() || chatPrompt.isBlank()) null
                else MimiDailySuggestionCard(title, subtitle, modeId, chatPrompt)
            }
            Result.success(cards)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Personalized suggestions timed out", e)
            Result.failure(Exception("Suggestions request timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Personalized suggestions failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateWeeklyProgressSummary(
        weeklyStatsSummary: String,
        appContext: String
    ): Result<String> {
        val primary = createPlainModel("gemini-4-hydrogen", ThinkingLevel.LOW, buildSystemInstruction(MimiMode.REFLECTION))
        val fallback = createPlainModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, buildSystemInstruction(MimiMode.REFLECTION))
        val prompt = """
            Write a warm, honest, non-judgmental Weekly Progress Reflection for the user based strictly on these saved numbers:
            $weeklyStatsSummary

            Additional permitted context:
            $appContext

            Include:
            1. A celebratory observation about real wins recorded this week.
            2. One gentle pattern or gentle encouragement for next week (no guilt!).
            Keep it concise (3-4 short bullets or 2 brief paragraphs).
        """.trimIndent()

        return try {
            val text = runWithFallback(primary, fallback) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { buffer.append(it) }
                }
                buffer.toString()
            }.takeIf { it.isNotBlank() } ?: throw IllegalStateException("Mimi returned an empty weekly summary.")
            Result.success(text)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Weekly summary timed out", e)
            Result.failure(Exception("Weekly summary timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Weekly summary failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateDailyPlan(
        mood: String,
        energy: String,
        preferredDayType: String,
        importantPlans: String,
        deadlines: String,
        notes: String,
        contextSummary: String,
        adaptationSummary: String,
        dailyIntention: String = ""
    ): Result<MimiGeneratedPlanResult> {
        val prompt = """
            Generate a personalized, energy-aware daily plan for today.
            Mood: $mood
            Energy: $energy
            Preferred Day Type: $preferredDayType
            Daily Intention: ${dailyIntention.ifBlank { "None set" }}
            Important Plans: ${importantPlans.ifBlank { "None listed" }}
            Deadlines: ${deadlines.ifBlank { "None listed" }}
            User Notes: ${notes.ifBlank { "None" }}

            Current App Context:
            $contextSummary

            Past Mimi Adaptation Feedback (accepted/rejected patterns):
            $adaptationSummary

            Rules:
            - Create 6 categories in exact order:
              1. Must Do
              2. Self-Care
              3. Workout / Movement
              4. Salah & Azkar
              5. Study / Productivity
              6. Optional Extras
            - For Very low energy: keep Must Do to 1-2 gentle essentials, include rest, keep Optional Extras empty or ultra-light.
            - For Low energy: lighter balanced essentials + rest.
            - For Medium energy: steady balanced plan.
            - For High energy: prioritize big goals + 1-2 optional extras.
            - Never give medical advice.
        """.trimIndent()

        return try {
            val jsonStr = runWithFallback(primaryDailyPlanModel, fallbackDailyPlanModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }
            if (jsonStr.isBlank()) throw IllegalStateException("Mimi returned an empty response.")
            val root = JSONObject(jsonStr)
            val msg = root.optString("mimiMessage", "Take today softly, one small step at a time.")
            val catsArr = root.getJSONArray("categories")
            val parsed = (0 until catsArr.length()).map { i ->
                val catObj = catsArr.getJSONObject(i)
                val catName = catObj.getString("category")
                val itemsArr = catObj.getJSONArray("items")
                val items = (0 until itemsArr.length()).map { j ->
                    MimiPlanItem(
                        id = "mimi_${System.currentTimeMillis()}_${i}_$j",
                        text = itemsArr.getString(j),
                        status = "PENDING"
                    )
                }
                MimiPlanCategory(category = catName, items = items)
            }
            Result.success(MimiGeneratedPlanResult(msg, parsed))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Mimi daily plan timed out", e)
            Result.failure(Exception("Mimi took longer than expected to respond. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Mimi daily plan failed", e)
            Result.failure(e)
        }
    }

    suspend fun suggestQuickCaptureDestination(
        contentText: String,
        captureType: String
    ): Result<MimiCaptureSuggestion> {
        val prompt = """
            Categorize this Quick Capture entry into the best section of Soft & Hotter:
            Type: $captureType
            Text: $contentText
        """.trimIndent()
        return try {
            val jsonStr = runWithFallback(primaryCaptureModel, fallbackCaptureModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }
            if (jsonStr.isBlank()) throw IllegalStateException("Mimi returned an empty response.")
            val obj = JSONObject(jsonStr)
            Result.success(
                MimiCaptureSuggestion(
                    destination = obj.getString("destination"),
                    reason = obj.getString("reason")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Quick capture classification timed out", e)
            Result.failure(Exception("Mimi destination check timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Quick capture classification failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateWeeklyResetSuggestion(
        lookingBackSummary: String,
        lookingAheadSummary: String,
        appStatsSummary: String
    ): Result<String> {
        val prompt = """
            Review the user's past week and upcoming goals, then suggest a calm, realistic, non-overwhelming plan for next week.
            Keep it concise (bulleted by Priorities, Study, Workout, Self-Care, and Gentle Encouragement).
            Looking Back: $lookingBackSummary
            Looking Ahead: $lookingAheadSummary
            App Activity Summary: $appStatsSummary
        """.trimIndent()
        return try {
            val text = runWithFallback(primaryGeneralModel, fallbackGeneralModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Mimi returned an empty weekly suggestion.")
            Result.success(text)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Weekly reset suggestion timed out", e)
            Result.failure(Exception("Weekly Reset suggestion timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Weekly reset suggestion failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateJournalPrompt(mood: String): Result<String> {
        val prompt = "Offer 2 gentle, thoughtful private journaling reflection prompts for someone feeling '$mood' today. Keep them warm and concise."
        return try {
            val text = runWithFallback(primaryGeneralModel, fallbackGeneralModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }.takeIf { it.isNotBlank() } ?: "What felt peaceful today, even for a moment?"
            Result.success(text)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Journal prompt timed out", e)
            Result.failure(Exception("Prompt request timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Journal prompt failed", e)
            Result.failure(e)
        }
    }

    companion object {
        private const val TAG = "MimiAiRepository"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )
    }
}
