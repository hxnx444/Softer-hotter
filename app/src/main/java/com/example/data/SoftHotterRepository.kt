package com.example.data

import com.example.domain.SeedDefaults
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.*
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

class SoftHotterRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun subCol(uid: String, name: String) = userDoc(uid).collection(name)

    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun <T : Any> observeSubCollection(uid: String, collectionName: String, clazz: Class<T>): Flow<List<T>> = flow {
        val path = "users/$uid/$collectionName"
        emitAll(
            subCol(uid, collectionName).snapshots()
                .map { snap -> snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun initializeUserIfNeeded(uid: String, displayName: String?): Result<Unit> {
        val path = "users/$uid"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val snap = userDoc(uid).get().await()
            val existingProfile = snap.toObject(UserProfile::class.java)
            if (snap.exists() && existingProfile?.initialized == true) {
                return Result.success(Unit)
            }

            val cleanName = displayName?.takeIf { it.isNotBlank() }?.take(80) ?: "Hannah"
            val batch = db.batch()
            if (!snap.exists()) {
                val profileMap = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "bio" to "Soft, consistent, growing every day.",
                    "challengeName" to "75-Day Soft & Hotter Challenge",
                    "challengeStartDate" to "2026-12-02",
                    "challengeEndDate" to "2027-02-14",
                    "challengeDurationDays" to 75,
                    "currentChapterId" to "chapter_foundation_era",
                    "locationName" to "Alexandria, Egypt",
                    "latitude" to 31.2001,
                    "longitude" to 29.9187,
                    "timezoneOffsetHours" to 2.0,
                    "calcMethod" to "EGYPT",
                    "asrMethod" to "SHAFI",
                    "fajrOffsetMin" to 0,
                    "dhuhrOffsetMin" to 0,
                    "asrOffsetMin" to 0,
                    "maghribOffsetMin" to 0,
                    "ishaOffsetMin" to 0,
                    "adhanSound" to "adhan_makkah",
                    "customAdhanUri" to "",
                    "notifyFajr" to true,
                    "notifyDhuhr" to true,
                    "notifyAsr" to true,
                    "notifyMaghrib" to true,
                    "notifyIsha" to true,
                    "notifyMorningAzkar" to true,
                    "notifyEveningAzkar" to true,
                    "themeMode" to "LIGHT",
                    "use24HourTime" to false,
                    "studyHoursPerDay" to 1.0,
                    "studyDaysPerWeek" to 6,
                    "mimiTone" to "GENTLE",
                    "initialized" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(userDoc(uid), profileMap)
            } else {
                batch.update(userDoc(uid), mapOf("initialized" to true, "updatedAt" to FieldValue.serverTimestamp()))
            }

            SeedDefaults.initialWorkouts().forEach { (id, r) ->
                batch.set(subCol(uid, "workoutRoutines").document(id), mapOf(
                    "code" to r.code,
                    "title" to r.title,
                    "focus" to r.focus,
                    "durationMinutes" to r.durationMinutes,
                    "notes" to r.notes,
                    "exercisesJson" to r.exercisesJson,
                    "sortOrder" to r.sortOrder,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
            }

            SeedDefaults.initialWorkoutSchedule().forEach { (id, day) ->
                batch.set(subCol(uid, "workoutSchedule").document(id), mapOf(
                    "dayOfWeek" to day.dayOfWeek,
                    "routineId" to day.routineId,
                    "label" to day.label,
                    "restDay" to day.restDay,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
            }

            val (chapId, chap) = SeedDefaults.initialChapter()
            batch.set(subCol(uid, "chapters").document(chapId), mapOf(
                "title" to chap.title,
                "chapterType" to chap.chapterType,
                "startDate" to chap.startDate,
                "endDate" to chap.endDate,
                "status" to chap.status,
                "summary" to chap.summary,
                "reflectionJson" to chap.reflectionJson,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ))

            SeedDefaults.initialStudyTopics().forEach { (id, t) ->
                batch.set(subCol(uid, "studyTopics").document(id), mapOf(
                    "stageNumber" to t.stageNumber,
                    "stageTitle" to t.stageTitle,
                    "title" to t.title,
                    "subtopics" to t.subtopics,
                    "courseOrResource" to t.courseOrResource,
                    "phase" to t.phase,
                    "hoursLogged" to t.hoursLogged,
                    "deadline" to t.deadline,
                    "notes" to t.notes,
                    "completed" to t.completed,
                    "sortOrder" to t.sortOrder,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
            }

            SeedDefaults.initialCareerMilestones().forEach { (id, m) ->
                batch.set(subCol(uid, "careerMilestones").document(id), mapOf(
                    "timeframe" to m.timeframe,
                    "title" to m.title,
                    "details" to m.details,
                    "completed" to m.completed,
                    "sortOrder" to m.sortOrder,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
            }

            SeedDefaults.initialAuraRoadmap().forEach { (id, a) ->
                batch.set(subCol(uid, "auraRoadmap").document(id), mapOf(
                    "timeframe" to a.timeframe,
                    "title" to a.title,
                    "details" to a.details,
                    "completed" to a.completed,
                    "sortOrder" to a.sortOrder,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(uid: String, updates: Map<String, Any?>): Result<Unit> {
        val path = "users/$uid"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val clean = updates.filterValues { it != null }.toMutableMap()
            clean["updatedAt"] = FieldValue.serverTimestamp()
            userDoc(uid).update(clean).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createDoc(
        uid: String,
        collectionName: String,
        fields: Map<String, Any?>,
        customDocId: String? = null
    ): Result<String> {
        val ref = if (customDocId != null) {
            subCol(uid, collectionName).document(customDocId)
        } else {
            subCol(uid, collectionName).document()
        }
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val payload = fields.filterValues { it != null }.toMutableMap()
            payload["createdAt"] = FieldValue.serverTimestamp()
            payload["updatedAt"] = FieldValue.serverTimestamp()
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateDoc(
        uid: String,
        collectionName: String,
        docId: String,
        updates: Map<String, Any?>
    ): Result<Unit> {
        val ref = subCol(uid, collectionName).document(docId)
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            require(docId.isNotBlank())
            val payload = updates.filterValues { it != null }.toMutableMap()
            payload["updatedAt"] = FieldValue.serverTimestamp()
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun upsertById(
        uid: String,
        collectionName: String,
        docId: String,
        fullFields: Map<String, Any?>,
        partialUpdates: Map<String, Any?>
    ): Result<Unit> {
        val ref = subCol(uid, collectionName).document(docId)
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val existing = ref.get().await()
            if (existing.exists()) {
                val payload = partialUpdates.filterValues { it != null }.toMutableMap()
                payload["updatedAt"] = FieldValue.serverTimestamp()
                ref.update(payload).await()
            } else {
                val payload = fullFields.filterValues { it != null }.toMutableMap()
                payload["createdAt"] = FieldValue.serverTimestamp()
                payload["updatedAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteDoc(uid: String, collectionName: String, docId: String): Result<Unit> {
        val ref = subCol(uid, collectionName).document(docId)
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            require(docId.isNotBlank())
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun moveQuickCaptureToDestination(
        uid: String,
        capture: QuickCapture,
        destination: String
    ): Result<String> {
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val today = LocalDate.now()
            val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val dayIdx = (today.dayOfWeek.value - 1).coerceIn(0, 6)

            val createdResult = when (destination) {
                "Weekly Planner" -> createDoc(
                    uid, "plannerTasks", mapOf(
                        "weekStartDate" to monday.toString(),
                        "dayIndex" to dayIdx,
                        "title" to capture.content.take(240),
                        "completed" to false,
                        "priority" to false,
                        "source" to "quick_capture_${capture.id}",
                        "sortOrder" to 0
                    )
                )
                "Personal Journal" -> createDoc(
                    uid, "journalEntries", mapOf(
                        "date" to today.toString(),
                        "entryType" to "BRAIN_DUMP",
                        "title" to "From Quick Capture",
                        "content" to capture.content,
                        "mood" to "Calm"
                    )
                )
                "AI Studio" -> createDoc(
                    uid, "studyTopics", mapOf(
                        "stageNumber" to 4,
                        "stageTitle" to "Stage 4: NLP & LLM Engineering",
                        "title" to capture.content.take(160),
                        "subtopics" to "Captured from Quick Capture",
                        "phase" to "LEARN",
                        "hoursLogged" to 0.0,
                        "completed" to false,
                        "sortOrder" to 99
                    )
                )
                "AURA Business Lab" -> createDoc(
                    uid, "auraItems", mapOf(
                        "section" to "BUSINESS_IDEA",
                        "validationStage" to "IDEA",
                        "title" to capture.content.take(180),
                        "details" to "Captured via Quick Capture",
                        "targetMarket" to "Egyptian & International",
                        "requiresApproval" to true,
                        "approvedByHuman" to false
                    )
                )
                "Personal Library" -> createDoc(
                    uid, "libraryItems", mapOf(
                        "kind" to "RESOURCE",
                        "status" to "WANT_TO_READ",
                        "title" to capture.content.take(200),
                        "resourceType" to "Article",
                        "progressPercent" to 0
                    )
                )
                else -> {
                    // General Notes -> keep in weekNotes
                    val weekId = monday.toString()
                    val existingNote = subCol(uid, "weekNotes").document(weekId).get().await()
                    val prev = existingNote.getString("content").orEmpty()
                    val combined = if (prev.isBlank()) "• ${capture.content}" else "$prev\n• ${capture.content}"
                    upsertById(
                        uid, "weekNotes", weekId,
                        fullFields = mapOf("weekStartDate" to weekId, "content" to combined.take(5000)),
                        partialUpdates = mapOf("content" to combined.take(5000))
                    ).map { weekId }
                }
            }

            val linkedId = createdResult.getOrThrow()
            updateDoc(
                uid, "quickCaptures", capture.id,
                mapOf(
                    "status" to "MOVED",
                    "suggestedDestination" to destination,
                    "linkedRecordId" to linkedId
                )
            )
            Result.success(linkedId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/quickCaptures/${capture.id}")
            Result.failure(e)
        }
    }

    suspend fun syncWeeklyResetToPlanner(
        uid: String,
        reset: WeeklyReset,
        existingWeekTasks: List<PlannerTask>
    ): Result<Int> {
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val candidates = listOf(
                0 to reset.priorityOne,
                1 to reset.priorityTwo,
                2 to reset.priorityThree,
                3 to reset.studyGoals,
                4 to reset.workoutPlans,
                5 to reset.selfCarePriorities
            ).filter { it.second.isNotBlank() }

            val existingTitles = existingWeekTasks
                .filter { it.weekStartDate == reset.weekStartDate }
                .map { it.title.trim().lowercase() }
                .toSet()

            var added = 0
            candidates.forEach { (dayIdx, title) ->
                val clean = title.trim().take(240)
                if (clean.lowercase() !in existingTitles) {
                    createDoc(
                        uid, "plannerTasks", mapOf(
                            "weekStartDate" to reset.weekStartDate,
                            "dayIndex" to dayIdx,
                            "title" to clean,
                            "completed" to false,
                            "priority" to (dayIdx <= 2),
                            "source" to "weekly_reset_${reset.weekStartDate}",
                            "sortOrder" to dayIdx
                        )
                    ).getOrThrow()
                    added++
                }
            }

            updateDoc(
                uid, "weeklyResets", reset.id,
                mapOf("syncedToPlanner" to true)
            )
            Result.success(added)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/weeklyResets/${reset.id}")
            Result.failure(e)
        }
    }

    suspend fun exportAllUserDataAsJson(uid: String): Result<String> {
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val json = BackupJsonHelper.exportFromFirestore(db, uid)
            Result.success(json)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun restoreUserDataFromJson(uid: String, rawJson: String): Result<Int> {
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val restoredCount = BackupJsonHelper.restoreToFirestore(db, uid, rawJson)
            Result.success(restoredCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }
}
