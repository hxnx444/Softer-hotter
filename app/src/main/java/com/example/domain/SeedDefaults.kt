package com.example.domain

import com.example.model.AuraRoadmapItem
import com.example.model.CareerMilestone
import com.example.model.Chapter
import com.example.model.MimiPlanCategory
import com.example.model.MimiPlanItem
import com.example.model.StudyTopic
import com.example.model.WorkoutExercise
import com.example.model.WorkoutRoutine
import com.example.model.WorkoutScheduleDay
import org.json.JSONArray
import org.json.JSONObject

object SeedDefaults {

    fun encodeExercises(list: List<WorkoutExercise>): String {
        val arr = JSONArray()
        list.forEach { ex ->
            arr.put(JSONObject().apply {
                put("id", ex.id)
                put("name", ex.name)
                put("sets", ex.sets)
                put("reps", ex.reps)
                put("notes", ex.notes)
            })
        }
        return arr.toString()
    }

    fun decodeExercises(json: String): List<WorkoutExercise> {
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                WorkoutExercise(
                    id = obj.optString("id", "ex_$i"),
                    name = obj.optString("name", ""),
                    sets = obj.optInt("sets", 3),
                    reps = obj.optString("reps", "12 reps"),
                    notes = obj.optString("notes", "")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeMimiPlan(categories: List<MimiPlanCategory>): String {
        val arr = JSONArray()
        categories.forEach { cat ->
            val itemsArr = JSONArray()
            cat.items.forEach { item ->
                itemsArr.put(JSONObject().apply {
                    put("id", item.id)
                    put("text", item.text)
                    put("status", item.status)
                })
            }
            arr.put(JSONObject().apply {
                put("category", cat.category)
                put("items", itemsArr)
            })
        }
        return arr.toString()
    }

    fun decodeMimiPlan(json: String): List<MimiPlanCategory> {
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val itemsArr = obj.optJSONArray("items") ?: JSONArray()
                val items = (0 until itemsArr.length()).map { j ->
                    val itObj = itemsArr.getJSONObject(j)
                    MimiPlanItem(
                        id = itObj.optString("id", "item_${i}_$j"),
                        text = itObj.optString("text", ""),
                        status = itObj.optString("status", "PENDING")
                    )
                }
                MimiPlanCategory(
                    category = obj.optString("category", ""),
                    items = items
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun initialWorkouts(): List<Pair<String, WorkoutRoutine>> {
        val workoutA = WorkoutRoutine(
            code = "A",
            title = "Workout A: Glutes + Core + Calves",
            focus = "Lower body stability, gentle glute activation, core & calves",
            durationMinutes = 30,
            notes = "Move at your own pace. Pause or lighten reps anytime based on recovery.",
            exercisesJson = encodeExercises(
                listOf(
                    WorkoutExercise("a1", "Glute bridges", 3, "12-15 reps", "Slow controlled squeeze at top"),
                    WorkoutExercise("a2", "Seated band abductions", 3, "15 reps", "Keep posture tall"),
                    WorkoutExercise("a3", "Heel slides", 3, "10 each side", "Engage deep core gently"),
                    WorkoutExercise("a4", "Dead bugs", 3, "8-10 each side", "Keep lower back soft against mat"),
                    WorkoutExercise("a5", "Seated calf raises", 3, "15-20 reps", "Full ankle range of motion")
                )
            ),
            sortOrder = 0
        )
        val workoutB = WorkoutRoutine(
            code = "B",
            title = "Workout B: Arms + Core",
            focus = "Upper body tone & seated-friendly core strength",
            durationMinutes = 25,
            notes = "Use comfortable light-to-moderate dumbbells; prioritize clean form.",
            exercisesJson = encodeExercises(
                listOf(
                    WorkoutExercise("b1", "Seated dumbbell curls", 3, "12 reps", "Controlled lower"),
                    WorkoutExercise("b2", "Seated shoulder raises", 3, "10-12 reps", "Relaxed neck and shoulders"),
                    WorkoutExercise("b3", "Triceps extensions", 3, "12 reps", "Keep elbows close"),
                    WorkoutExercise("b4", "Supported kickbacks", 3, "12 each side", "Support torso comfortably"),
                    WorkoutExercise("b5", "Gentle core exercises", 3, "30-45 sec", "Seated marches or gentle planks")
                )
            ),
            sortOrder = 1
        )
        return listOf("workout_a" to workoutA, "workout_b" to workoutB)
    }

    fun initialWorkoutSchedule(): List<Pair<String, WorkoutScheduleDay>> = listOf(
        "day_1" to WorkoutScheduleDay(dayOfWeek = 1, routineId = "workout_a", label = "Workout A: Glutes + Core + Calves", restDay = false),
        "day_2" to WorkoutScheduleDay(dayOfWeek = 2, routineId = "", label = "Rest or Gentle Walk", restDay = true),
        "day_3" to WorkoutScheduleDay(dayOfWeek = 3, routineId = "", label = "Rest or Stretching", restDay = true),
        "day_4" to WorkoutScheduleDay(dayOfWeek = 4, routineId = "workout_a", label = "Workout A: Glutes + Core + Calves", restDay = false),
        "day_5" to WorkoutScheduleDay(dayOfWeek = 5, routineId = "", label = "Rest Day", restDay = true),
        "day_6" to WorkoutScheduleDay(dayOfWeek = 6, routineId = "workout_b", label = "Workout B: Arms + Core", restDay = false),
        "day_7" to WorkoutScheduleDay(dayOfWeek = 7, routineId = "", label = "Rest & Recovery", restDay = true)
    )

    fun initialChapter(): Pair<String, Chapter> = "chapter_foundation_era" to Chapter(
        title = "Soft & Hotter: The Foundation Era",
        chapterType = "FOUNDATION",
        startDate = "2026-12-02",
        endDate = "2027-02-14",
        status = "ACTIVE",
        summary = "75-day gentle consistency chapter across faith, health, self-care, and AI engineering foundations."
    )

    fun initialStudyTopics(): List<Pair<String, StudyTopic>> = listOf(
        "topic_s1_python" to StudyTopic(stageNumber = 1, stageTitle = "Stage 1: Foundations", title = "Python", subtopics = "Syntax, data structures, OOP, clean scripting", phase = "LEARN", sortOrder = 1),
        "topic_s1_math" to StudyTopic(stageNumber = 1, stageTitle = "Stage 1: Foundations", title = "Mathematics for AI", subtopics = "Linear algebra, vectors, matrices, calculus intuition", phase = "LEARN", sortOrder = 2),
        "topic_s1_stats" to StudyTopic(stageNumber = 1, stageTitle = "Stage 1: Foundations", title = "Statistics", subtopics = "Probability, distributions, hypothesis testing", phase = "LEARN", sortOrder = 3),
        "topic_s1_prog" to StudyTopic(stageNumber = 1, stageTitle = "Stage 1: Foundations", title = "Programming fundamentals", subtopics = "Algorithms, debugging, clean modular design", phase = "BUILD", sortOrder = 4),

        "topic_s2_ml" to StudyTopic(stageNumber = 2, stageTitle = "Stage 2: Machine Learning", title = "Machine learning fundamentals", subtopics = "Supervised vs unsupervised, bias-variance", phase = "LEARN", sortOrder = 5),
        "topic_s2_alg" to StudyTopic(stageNumber = 2, stageTitle = "Stage 2: Machine Learning", title = "Algorithms & Training/Evaluation", subtopics = "Regression, trees, cross-validation, metrics", phase = "UNDERSTAND", sortOrder = 6),
        "topic_s2_proj" to StudyTopic(stageNumber = 2, stageTitle = "Stage 2: Machine Learning", title = "Practical ML projects", subtopics = "End-to-end tabular ML notebooks", phase = "BUILD", sortOrder = 7),

        "topic_s3_nn" to StudyTopic(stageNumber = 3, stageTitle = "Stage 3: Deep Learning", title = "Neural networks & DL fundamentals", subtopics = "Backpropagation, PyTorch, optimization", phase = "LEARN", sortOrder = 8),
        "topic_s3_apps" to StudyTopic(stageNumber = 3, stageTitle = "Stage 3: Deep Learning", title = "Deep learning applications", subtopics = "CNNs, sequence models, embeddings", phase = "BUILD", sortOrder = 9),

        "topic_s4_nlp" to StudyTopic(stageNumber = 4, stageTitle = "Stage 4: NLP & LLM Engineering", title = "NLP & Language models", subtopics = "Tokenization, transformers, attention", phase = "LEARN", sortOrder = 10),
        "topic_s4_llm" to StudyTopic(stageNumber = 4, stageTitle = "Stage 4: NLP & LLM Engineering", title = "LLM applications & Prompt engineering", subtopics = "RAG, structured outputs, model integration", phase = "BUILD", sortOrder = 11),

        "topic_s5_agents" to StudyTopic(stageNumber = 5, stageTitle = "Stage 5: AI Agents & Reliable Workflows", title = "AI agents, tool use & workflows", subtopics = "Planning loops, function calling, human-in-the-loop", phase = "BUILD", sortOrder = 12),
        "topic_s5_eval" to StudyTopic(stageNumber = 5, stageTitle = "Stage 5: AI Agents & Reliable Workflows", title = "Evaluation & Reliability", subtopics = "Guardrails, deterministic evals, observability", phase = "IMPROVE", sortOrder = 13),

        "topic_s6_eng" to StudyTopic(stageNumber = 6, stageTitle = "Stage 6: Engineering & Deployment", title = "SQL, Git/GitHub, APIs & Backend", subtopics = "FastAPI, REST, relational DBs, version control, deployment", phase = "BUILD", sortOrder = 14)
    )

    fun initialCareerMilestones(): List<Pair<String, CareerMilestone>> = listOf(
        "cm_1" to CareerMilestone(timeframe = "November 2026–March 2027", title = "Foundations", details = "Build daily 1h/6d consistency in Python, math, statistics, and programming fundamentals.", sortOrder = 1),
        "cm_2" to CareerMilestone(timeframe = "March–December 2027", title = "Technical Independence & Portfolio", details = "Focused ML/DL/NLP courses plus 2–3 serious engineering projects.", sortOrder = 2),
        "cm_3" to CareerMilestone(timeframe = "2028", title = "Graduation Prep, Portfolio & Applications", details = "Polish GitHub portfolio, CV, technical interviews, and applications.", sortOrder = 3),
        "cm_4" to CareerMilestone(timeframe = "After Graduation", title = "Career Growth & Financial Independence", details = "Grow as an AI engineer and scale sustainable digital income.", sortOrder = 4)
    )

    fun initialAuraRoadmap(): List<Pair<String, AuraRoadmapItem>> = listOf(
        "aura_r1" to AuraRoadmapItem(timeframe = "December 2026", title = "AURA v0.1 for personal use", details = "Organize personal ideas, audience notes, and digital product experiments.", sortOrder = 1),
        "aura_r2" to AuraRoadmapItem(timeframe = "January–February 2027", title = "Research and validate opportunities", details = "Test real customer problems in Egyptian & international markets with zero investment.", sortOrder = 2),
        "aura_r3" to AuraRoadmapItem(timeframe = "March–April 2027", title = "LLM product studio", details = "Use LLMs to accelerate creation and listing workflows with human approval.", sortOrder = 3),
        "aura_r4" to AuraRoadmapItem(timeframe = "May–June 2027", title = "Agent capabilities", details = "Repeatable research and content assistance workflows.", sortOrder = 4),
        "aura_r5" to AuraRoadmapItem(timeframe = "July–August 2027", title = "Deployment and engineering", details = "Build reliable backend & automation tools.", sortOrder = 5),
        "aura_r6" to AuraRoadmapItem(timeframe = "September–October 2027", title = "Business validation", details = "Review real customer feedback, revenue, and retention.", sortOrder = 6),
        "aura_r7" to AuraRoadmapItem(timeframe = "November–December 2027", title = "Advanced AI engineering & improvement", details = "Refine quality, evals, and operational automation.", sortOrder = 7),
        "aura_r8" to AuraRoadmapItem(timeframe = "2028", title = "Explore external SaaS opportunities", details = "Evaluate turning proven internal workflows into a SaaS product.", sortOrder = 8)
    )
}
