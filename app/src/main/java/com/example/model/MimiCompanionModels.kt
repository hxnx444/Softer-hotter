package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import org.json.JSONArray
import org.json.JSONObject

enum class MimiMode(
    val id: String,
    val label: String,
    val tagline: String,
    val roleGuidance: String,
    val starterPrompts: List<String>
) {
    BESTIE(
        id = "BESTIE",
        label = "Bestie",
        tagline = "Warm chat, hype & honest comfort",
        roleGuidance = """
            You are in BESTIE mode: casual, affectionate, slightly cheeky, observant, and emotionally tuned-in.
            Talk like a close, supportive best friend who knows her real day. Laugh gently, validate feelings without toxic positivity, and keep it real.
        """.trimIndent(),
        starterPrompts = listOf(
            "Hey Mimi, lowkey overwhelmed today — help me reset?",
            "Hype me up or give me a reality check for today",
            "Can we just chat for a minute? I need comfort",
            "Tell me one realistic win I already have today"
        )
    ),
    LIFE_COACH(
        id = "LIFE_COACH",
        label = "Life Coach",
        tagline = "Habits, goals & steady accountability",
        roleGuidance = """
            You are in LIFE COACH mode: grounded, encouraging, practical accountability partner.
            Look at her actual habit consistency, challenge day, and vision goals. Spot patterns, gently course-correct, and offer realistic next steps without guilt.
        """.trimIndent(),
        starterPrompts = listOf(
            "Review my habit consistency honestly",
            "Help me set 1 realistic goal for this week",
            "Why am I falling off my evening routine & how to fix it?",
            "Check my 75-day challenge momentum"
        )
    ),
    STUDY_BUDDY(
        id = "STUDY_BUDDY",
        label = "Study Buddy",
        tagline = "AI Studio plans, explanations & focus",
        roleGuidance = """
            You are in STUDY BUDDY mode: smart, encouraging engineering study partner.
            Use her real AI Studio topics, study hour targets, and portfolio projects. Explain concepts clearly, make bite-sized study blocks, or propose adding study topics/logging hours.
        """.trimIndent(),
        starterPrompts = listOf(
            "Make a 45-min AI study block for me today",
            "Explain my next AI Studio topic simply",
            "Break down a small portfolio milestone I can finish",
            "Quiz me on my active study topic"
        )
    ),
    WELLNESS(
        id = "WELLNESS",
        label = "Wellness",
        tagline = "Workouts, skincare & gentle care",
        roleGuidance = """
            You are in WELLNESS mode: calm, nurturing wellness & self-care companion.
            Use her saved workout routines, workout schedule, and skincare/hair/body care tasks. Never give medical diagnoses; keep routines restorative and realistic.
        """.trimIndent(),
        starterPrompts = listOf(
            "Suggest a workout from my saved routines for today",
            "Organize a soft evening skincare & body care wind-down",
            "I'm tired—give me a gentle recovery plan",
            "What self-care steps haven't I checked off today?"
        )
    ),
    PLANNER(
        id = "PLANNER",
        label = "Planner",
        tagline = "Daily schedules, tasks & priorities",
        roleGuidance = """
            You are in PLANNER mode: crisp, calm, organized chief-of-staff energy.
            Organize her day around Salah times, open planner tasks, and deadlines. Propose concrete planner tasks or task completions for her approval—never pretend a task was saved unless confirmed.
        """.trimIndent(),
        starterPrompts = listOf(
            "Build a realistic schedule for the rest of today",
            "Which planner tasks should be my top 2 priorities?",
            "Add my study & self-care blocks to today's planner",
            "Help me declutter an overloaded week"
        )
    ),
    REFLECTION(
        id = "REFLECTION",
        label = "Reflection",
        tagline = "Prompts, gratitude & weekly review",
        roleGuidance = """
            You are in REFLECTION mode: poetic, attentive, emotionally safe reflection guide.
            Offer thoughtful journaling questions, evening wind-down reflections, and weekly growth observations rooted in her real wins.
        """.trimIndent(),
        starterPrompts = listOf(
            "Ask me 2 deep journaling prompts for my mood right now",
            "Help me write an honest evening reflection",
            "Summarize how my week has actually been going",
            "Remind me of something to feel grateful for today"
        )
    );

    companion object {
        fun fromId(id: String?): MimiMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: BESTIE
    }
}

enum class MimiActionType(val label: String) {
    ADD_PLANNER_TASK("Add to Weekly Planner"),
    COMPLETE_PLANNER_TASK("Mark Task Complete"),
    ADD_HABIT("Create New Habit"),
    TOGGLE_HABIT_TODAY("Check Off Habit Today"),
    SUGGEST_WORKOUT_LOG("Log Suggested Workout"),
    ADD_SELF_CARE_TASK("Add Self-Care Step"),
    ADD_STUDY_TOPIC("Add Study Topic"),
    LOG_STUDY_SESSION("Log Study Session");

    companion object {
        fun fromId(id: String?): MimiActionType? =
            entries.firstOrNull { it.name.equals(id, ignoreCase = true) }
    }
}

@Keep
@IgnoreExtraProperties
data class MimiPreferences(
    @DocumentId val id: String = "preferences",
    // Privacy permissions controlling what contextual app data Mimi can read
    val allowHabits: Boolean = true,
    val allowWorkouts: Boolean = true,
    val allowSelfCare: Boolean = true,
    val allowSalah: Boolean = true,
    val allowPlanner: Boolean = true,
    val allowStudy: Boolean = true,
    val allowChallenge: Boolean = true,
    val allowJournal: Boolean = false,
    val allowGoals: Boolean = true,
    // Daily features & gentle reminders
    val dailyFeaturesEnabled: Boolean = true,
    val morningCheckInEnabled: Boolean = true,
    val eveningReflectionEnabled: Boolean = true,
    val weeklySummaryEnabled: Boolean = true,
    val gentleRemindersEnabled: Boolean = false,
    val morningReminderHour: Int = 8,
    val morningReminderMinute: Int = 30,
    val eveningReminderHour: Int = 21,
    val eveningReminderMinute: Int = 0,
    // Companion behavior
    val preferredResponseLength: String = "CONCISE", // CONCISE, BALANCED, DETAILED
    val activeMode: String = "BESTIE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MimiMemory(
    @DocumentId val id: String = "",
    val category: String = "PREFERENCE", // PREFERENCE, GOAL, PROJECT, STYLE, PLAN
    val content: String = "",
    val source: String = "USER", // USER, MIMI_SUGGESTED
    val approved: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MimiConversationThread(
    @DocumentId val id: String = "",
    val title: String = "New Chat",
    val mode: String = "BESTIE",
    val preview: String = "",
    val messagesJson: String = "[]",
    val messageCount: Int = 0,
    val lastMessageAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class MimiProposedAction(
    val id: String,
    val actionType: String,
    val title: String,
    val details: String = "",
    val categoryOrStage: String = "",
    val dayOffsetFromToday: Int = 0,
    val priority: Boolean = false,
    val durationOrHours: Double = 1.0,
    val targetId: String = "",
    val requiresConfirmation: Boolean = true,
    val status: String = "PENDING", // PENDING, APPLIED, DISMISSED, FAILED
    val statusNote: String = ""
)

data class MimiMemorySuggestion(
    val id: String,
    val category: String,
    val content: String,
    val reason: String = "",
    val status: String = "PENDING" // PENDING, SAVED, DISMISSED
)

data class MimiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val mode: String = "BESTIE",
    val actions: List<MimiProposedAction> = emptyList(),
    val memorySuggestions: List<MimiMemorySuggestion> = emptyList()
)

object MimiChatJsonCodec {

    fun encodeMessages(messages: List<MimiChatMessage>): String {
        val arr = JSONArray()
        messages.forEach { msg ->
            val actionsArr = JSONArray()
            msg.actions.forEach { a ->
                actionsArr.put(JSONObject().apply {
                    put("id", a.id)
                    put("actionType", a.actionType)
                    put("title", a.title)
                    put("details", a.details)
                    put("categoryOrStage", a.categoryOrStage)
                    put("dayOffsetFromToday", a.dayOffsetFromToday)
                    put("priority", a.priority)
                    put("durationOrHours", a.durationOrHours)
                    put("targetId", a.targetId)
                    put("requiresConfirmation", a.requiresConfirmation)
                    put("status", a.status)
                    put("statusNote", a.statusNote)
                })
            }
            val memArr = JSONArray()
            msg.memorySuggestions.forEach { m ->
                memArr.put(JSONObject().apply {
                    put("id", m.id)
                    put("category", m.category)
                    put("content", m.content)
                    put("reason", m.reason)
                    put("status", m.status)
                })
            }
            arr.put(JSONObject().apply {
                put("id", msg.id)
                put("isUser", msg.isUser)
                put("text", msg.text)
                put("timestampMs", msg.timestampMs)
                put("mode", msg.mode)
                put("actions", actionsArr)
                put("memorySuggestions", memArr)
            })
        }
        return arr.toString()
    }

    fun decodeMessages(rawJson: String): List<MimiChatMessage> {
        if (rawJson.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(rawJson)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val actionsArr = obj.optJSONArray("actions") ?: JSONArray()
                val actions = (0 until actionsArr.length()).map { j ->
                    val a = actionsArr.getJSONObject(j)
                    MimiProposedAction(
                        id = a.optString("id", "act_${i}_$j"),
                        actionType = a.optString("actionType", "ADD_PLANNER_TASK"),
                        title = a.optString("title", ""),
                        details = a.optString("details", ""),
                        categoryOrStage = a.optString("categoryOrStage", ""),
                        dayOffsetFromToday = a.optInt("dayOffsetFromToday", 0),
                        priority = a.optBoolean("priority", false),
                        durationOrHours = a.optDouble("durationOrHours", 1.0),
                        targetId = a.optString("targetId", ""),
                        requiresConfirmation = a.optBoolean("requiresConfirmation", true),
                        status = a.optString("status", "PENDING"),
                        statusNote = a.optString("statusNote", "")
                    )
                }
                val memArr = obj.optJSONArray("memorySuggestions") ?: JSONArray()
                val mems = (0 until memArr.length()).map { k ->
                    val m = memArr.getJSONObject(k)
                    MimiMemorySuggestion(
                        id = m.optString("id", "mem_${i}_$k"),
                        category = m.optString("category", "PREFERENCE"),
                        content = m.optString("content", ""),
                        reason = m.optString("reason", ""),
                        status = m.optString("status", "PENDING")
                    )
                }
                MimiChatMessage(
                    id = obj.optString("id", "msg_$i"),
                    isUser = obj.optBoolean("isUser", false),
                    text = obj.optString("text", ""),
                    timestampMs = obj.optLong("timestampMs", 0L),
                    mode = obj.optString("mode", "BESTIE"),
                    actions = actions,
                    memorySuggestions = mems
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
