
package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SoftHotterRepository
import com.example.domain.ChallengeStatsCalculator
import com.example.domain.SeedDefaults
import com.example.model.*
import com.example.notifications.SalahAlarmScheduler
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

sealed interface DataUiState {
    data object Loading : DataUiState
    data class Ready(val data: SoftHotterAppData) : DataUiState
    data class Error(val message: String) : DataUiState
}

data class SoftHotterAppData(
    val profile: UserProfile = UserProfile(),
    val universityProfile: UniversityProfile = UniversityProfile(),
    val universitySemesters: List<UniversitySemester> = emptyList(),
    val universitySubjects: List<UniversitySubject> = emptyList(),
    val universityAssessments: List<UniversityAssessment> = emptyList(),
    val habits: List<Habit> = emptyList(),
    val habitLogs: List<HabitLog> = emptyList(),
    val workoutRoutines: List<WorkoutRoutine> = emptyList(),
    val workoutSchedule: List<WorkoutScheduleDay> = emptyList(),
    val workoutLogs: List<WorkoutLog> = emptyList(),
    val selfCareItems: List<SelfCareItem> = emptyList(),
    val selfCareLogs: List<SelfCareLog> = emptyList(),
    val salahLogs: List<SalahLog> = emptyList(),
    val azkarLogs: List<AzkarLog> = emptyList(),
    val plannerTasks: List<PlannerTask> = emptyList(),
    val weekNotes: List<WeekNote> = emptyList(),
    val mimiCheckIns: List<MimiCheckIn> = emptyList(),
    val journalEntries: List<JournalEntry> = emptyList(),
    val weeklyResets: List<WeeklyReset> = emptyList(),
    val quickCaptures: List<QuickCapture> = emptyList(),
    val visionItems: List<VisionItem> = emptyList(),
    val libraryItems: List<LibraryItem> = emptyList(),
    val moneyTransactions: List<MoneyTransaction> = emptyList(),
    val savingsGoals: List<SavingsGoal> = emptyList(),
    val studyTopics: List<StudyTopic> = emptyList(),
    val studyLogs: List<StudyLog> = emptyList(),
    val portfolioProjects: List<PortfolioProject> = emptyList(),
    val careerMilestones: List<CareerMilestone> = emptyList(),
    val auraItems: List<AuraItem> = emptyList(),
    val auraRoadmap: List<AuraRoadmapItem> = emptyList(),
    val auraFinances: List<AuraFinance> = emptyList(),
    val chapters: List<Chapter> = emptyList(),
    val achievements: List<Achievement> = emptyList(),
    val mimiPreferences: MimiPreferences = MimiPreferences(),
    val mimiMemories: List<MimiMemory> = emptyList(),
    val mimiThreads: List<MimiConversationThread> = emptyList(),
    val quranProgress: QuranProgress = QuranProgress()
)

class SoftHotterViewModel(
    private val repo: SoftHotterRepository,
    private val uid: String,
    private val initialDisplayName: String?
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repo.initializeUserIfNeeded(uid, initialDisplayName).onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Failed to initialize profile."
            }
        }
    }

    private fun <T : Any> stream(col: String, clazz: Class<T>): Flow<List<T>> =
        repo.observeSubCollection(uid, col, clazz)

    private val coreFlow = combine(
        repo.observeProfile(uid),
        stream("habits", Habit::class.java),
        stream("habitLogs", HabitLog::class.java),
        stream("workoutRoutines", WorkoutRoutine::class.java),
        stream("workoutSchedule", WorkoutScheduleDay::class.java)
    ) { profile, habits, habitLogs, routines, schedule ->
        CoreSlice(profile ?: UserProfile(userId = uid), habits, habitLogs, routines, schedule)
    }

    private val wellnessFlow = combine(
        stream("workoutLogs", WorkoutLog::class.java),
        stream("selfCareItems", SelfCareItem::class.java),
        stream("selfCareLogs", SelfCareLog::class.java),
        stream("salahLogs", SalahLog::class.java),
        stream("azkarLogs", AzkarLog::class.java)
    ) { wLogs, scItems, scLogs, salahLogs, azkarLogs ->
        WellnessSlice(wLogs, scItems, scLogs, salahLogs, azkarLogs)
    }

    private val plannerAndLifeFlow = combine(
        stream("plannerTasks", PlannerTask::class.java),
        stream("weekNotes", WeekNote::class.java),
        stream("mimiCheckIns", MimiCheckIn::class.java),
        stream("journalEntries", JournalEntry::class.java),
        stream("weeklyResets", WeeklyReset::class.java)
    ) { tasks, notes, checkIns, journals, resets ->
        PlannerLifeSlice(tasks, notes, checkIns, journals, resets)
    }

    private val extrasFlow = combine(
        stream("quickCaptures", QuickCapture::class.java),
        stream("visionItems", VisionItem::class.java),
        stream("libraryItems", LibraryItem::class.java),
        stream("moneyTransactions", MoneyTransaction::class.java),
        stream("savingsGoals", SavingsGoal::class.java)
    ) { captures, vision, library, txs, goals ->
        ExtrasSlice(captures, vision, library, txs, goals)
    }

    private val careerFlow = combine(
        stream("studyTopics", StudyTopic::class.java),
        stream("studyLogs", StudyLog::class.java),
        stream("portfolioProjects", PortfolioProject::class.java),
        stream("careerMilestones", CareerMilestone::class.java),
        stream("auraItems", AuraItem::class.java)
    ) { topics, logs, projects, career, auraItems ->
        CareerSlice(topics, logs, projects, career, auraItems)
    }

    private val universityFlow = combine(
        stream("universityProfile", UniversityProfile::class.java),
        stream("universitySemesters", UniversitySemester::class.java),
        stream("universitySubjects", UniversitySubject::class.java),
        stream("universityAssessments", UniversityAssessment::class.java)
    ) { profiles, semesters, subjects, assessments ->
        UniversitySlice(
            profile = profiles.firstOrNull() ?: UniversityProfile(),
            semesters = semesters,
            subjects = subjects,
            assessments = assessments
        )
    }

    private val archiveFlow = combine(
        stream("auraRoadmap", AuraRoadmapItem::class.java),
        stream("auraFinances", AuraFinance::class.java),
        stream("chapters", Chapter::class.java),
        stream("achievements", Achievement::class.java)
    ) { auraRoadmap, auraFinances, chapters, achievements ->
        ArchiveSlice(auraRoadmap, auraFinances, chapters, achievements)
    }

    private val mimiDataFlow = combine(
        stream("mimiSettings", MimiPreferences::class.java),
        stream("mimiMemories", MimiMemory::class.java),
        stream("mimiThreads", MimiConversationThread::class.java)
    ) { settings, memories, threads ->
        MimiDataSlice(
            preferences = settings.firstOrNull { it.id == "preferences" }
                ?: settings.firstOrNull()
                ?: MimiPreferences(),
            memories = memories.sortedByDescending { it.createdAt?.seconds ?: 0L },
            threads = threads.sortedByDescending { it.lastMessageAtMs }
        )
    }

    private val quranFlow = stream("quranProgress", QuranProgress::class.java)
        .map { list ->
            list.firstOrNull { it.id == "tracker" }
                ?: list.firstOrNull()
                ?: QuranProgress()
        }

    val uiState: StateFlow<DataUiState> = combine(
        coreFlow,
        wellnessFlow,
        plannerAndLifeFlow,
        extrasFlow,
        combine(careerFlow, archiveFlow, mimiDataFlow, quranFlow, universityFlow) { c, a, m, q, u ->
            QuadData(c, a, m, q, u)
        }
    ) { core, wellness, pl, ex, combined ->
        val career = combined.career
        val archive = combined.archive
        val mimiSlice = combined.mimi
        val quran = combined.quran
        val university = combined.university

        val data = SoftHotterAppData(
            profile = core.profile,

            universityProfile = university.profile,
            universitySemesters = university.semesters.sortedBy { it.sortOrder },
            universitySubjects = university.subjects.sortedBy { it.sortOrder },
            universityAssessments = university.assessments.sortedBy { it.dueDate },

            habits = core.habits.sortedBy { it.sortOrder },
            habitLogs = core.habitLogs,
            workoutRoutines = core.routines.sortedBy { it.sortOrder },
            workoutSchedule = core.schedule.sortedBy { it.dayOfWeek },
            workoutLogs = wellness.workoutLogs.sortedByDescending { it.date },
            selfCareItems = wellness.selfCareItems.sortedBy { it.sortOrder },
            selfCareLogs = wellness.selfCareLogs,
            salahLogs = wellness.salahLogs.sortedByDescending { it.date },
            azkarLogs = wellness.azkarLogs,
            plannerTasks = pl.tasks.sortedBy { it.sortOrder },
            weekNotes = pl.notes,
            mimiCheckIns = pl.checkIns.sortedByDescending { it.date },
            journalEntries = pl.journals.sortedByDescending { it.date },
            weeklyResets = pl.resets.sortedByDescending { it.weekStartDate },
            quickCaptures = ex.captures.sortedByDescending { it.createdAt?.seconds ?: 0L },
            visionItems = ex.vision,
            libraryItems = ex.library,
            moneyTransactions = ex.txs.sortedByDescending { it.date },
            savingsGoals = ex.goals,
            studyTopics = career.topics.sortedBy { it.sortOrder },
            studyLogs = career.logs.sortedByDescending { it.date },
            portfolioProjects = career.projects,
            careerMilestones = career.milestones.sortedBy { it.sortOrder },
            auraItems = career.auraItems,
            auraRoadmap = archive.auraRoadmap.sortedBy { it.sortOrder },
            auraFinances = archive.auraFinances.sortedByDescending { it.date },
            chapters = archive.chapters.sortedByDescending { it.startDate },
            achievements = archive.achievements,
            mimiPreferences = mimiSlice.preferences,
            mimiMemories = mimiSlice.memories,
            mimiThreads = mimiSlice.threads,
            quranProgress = quran
        )

        evaluateAndSyncAchievements(data)
        DataUiState.Ready(data) as DataUiState
    }.flowOn(Dispatchers.Default).catch { error ->
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

        if (fsErr == null && error is CancellationException) throw error

        val root = fsErr ?: error
        Log.w(TAG, "Error observing app data", root)
        emit(DataUiState.Error(root.message ?: "Unable to load your journal right now."))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = DataUiState.Loading
    )

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    private fun launchMutation(successMsg: String? = null, block: suspend () -> Result<*>) {
        viewModelScope.launch {
            block().onSuccess {
                if (successMsg != null) _toastMessage.value = successMsg
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Action could not be saved."
            }
        }
    }

    private var lastEvaluatedKey = ""

    private fun evaluateAndSyncAchievements(data: SoftHotterAppData) {
        val today = LocalDate.now()

        val summary = ChallengeStatsCalculator.calculateChallengeProgress(
            data.profile, today, data.habitLogs, data.workoutLogs,
            data.salahLogs, data.selfCareLogs, data.studyLogs, data.journalEntries
        )

        val candidates = ChallengeStatsCalculator.evaluateAchievements(
            summary, data.habitLogs, data.workoutLogs, data.salahLogs,
            data.libraryItems, data.portfolioProjects, data.auraItems, data.journalEntries
        )

        val existingKeys = data.achievements.map { it.badgeKey }.toSet()
        val newlyUnlocked = candidates.filter { it.unlocked && it.badgeKey !in existingKeys }
        val key = newlyUnlocked.joinToString(",") { it.badgeKey }

        if (newlyUnlocked.isNotEmpty() && key != lastEvaluatedKey) {
            lastEvaluatedKey = key

            viewModelScope.launch {
                newlyUnlocked.forEach { badge ->
                    repo.upsertById(
                        uid, "achievements", "badge_${badge.badgeKey}",
                        fullFields = mapOf(
                            "badgeKey" to badge.badgeKey,
                            "title" to badge.title,
                            "description" to badge.description,
                            "category" to badge.category,
                            "unlockedDate" to today.toString()
                        ),
                        partialUpdates = mapOf("title" to badge.title)
                    )
                }
            }
        }
    }

    // --- Profile & Settings ---
    fun updateProfileAndReschedule(
        context: Context,
        updated: UserProfile,
        msg: String? = "Settings saved"
    ) {
        launchMutation(msg) {
            val map = mapOf(
                "displayName" to updated.displayName.take(80).ifBlank { "Hannah" },
                "bio" to updated.bio.take(500),
                "challengeName" to updated.challengeName.take(100),
                "challengeStartDate" to updated.challengeStartDate.take(20),
                "challengeEndDate" to updated.challengeEndDate.take(20),
                "challengeDurationDays" to updated.challengeDurationDays.coerceIn(1, 3650),
                "currentChapterId" to updated.currentChapterId,
                "locationName" to updated.locationName.take(120),
                "latitude" to updated.latitude,
                "longitude" to updated.longitude,
                "timezoneOffsetHours" to updated.timezoneOffsetHours,
                "calcMethod" to updated.calcMethod,
                "asrMethod" to updated.asrMethod,
                "fajrOffsetMin" to updated.fajrOffsetMin.coerceIn(-60, 60),
                "dhuhrOffsetMin" to updated.dhuhrOffsetMin.coerceIn(-60, 60),
                "asrOffsetMin" to updated.asrOffsetMin.coerceIn(-60, 60),
                "maghribOffsetMin" to updated.maghribOffsetMin.coerceIn(-60, 60),
                "ishaOffsetMin" to updated.ishaOffsetMin.coerceIn(-60, 60),
                "adhanSound" to updated.adhanSound,
                "customAdhanUri" to updated.customAdhanUri.take(500),
                "notifyFajr" to updated.notifyFajr,
                "notifyDhuhr" to updated.notifyDhuhr,
                "notifyAsr" to updated.notifyAsr,
                "notifyMaghrib" to updated.notifyMaghrib,
                "notifyIsha" to updated.notifyIsha,
                "notifyMorningAzkar" to updated.notifyMorningAzkar,
                "notifyEveningAzkar" to updated.notifyEveningAzkar,
                "themeMode" to updated.themeMode,
                "use24HourTime" to updated.use24HourTime,
                "studyHoursPerDay" to updated.studyHoursPerDay,
                "studyDaysPerWeek" to updated.studyDaysPerWeek.coerceIn(1, 7),
                "mimiTone" to updated.mimiTone
            )

            val res = repo.updateProfile(uid, map)

            if (res.isSuccess) {
                SalahAlarmScheduler.saveAndSchedule(context.applicationContext, updated)
            }

            res
        }
    }
    // --- University ---
    fun saveUniversityProfile(updated: UniversityProfile) {
        val fields = mapOf(
            "university" to updated.university.trim().take(120),
            "faculty" to updated.faculty.trim().take(120),
            "major" to updated.major.trim().take(100),
            "minor" to updated.minor.trim().take(100),
            "specializationGoal" to updated.specializationGoal.trim().take(120),
            "expectedGraduationYear" to updated.expectedGraduationYear.coerceIn(2026, 2100),
            "baselineCgpa" to updated.baselineCgpa.coerceIn(0.0, 4.0),
            "baselineCreditHours" to updated.baselineCreditHours.coerceAtLeast(0),
            "targetCgpa" to updated.targetCgpa.coerceIn(0.0, 4.0),
            "plannedSemesterCreditHours" to updated.plannedSemesterCreditHours.coerceIn(0, 60),
            "notes" to updated.notes.trim().take(2000)
        )
        launchMutation("University profile saved") {
            repo.upsertById(
                uid, "universityProfile", "profile",
                fullFields = fields,
                partialUpdates = fields
            )
        }
    }

    fun saveUniversitySemester(existingId: String?, semester: UniversitySemester) {
        val name = semester.name.trim().take(120)
        if (name.isBlank()) return

        val fields = mapOf(
            "name" to name,
            "academicYear" to semester.academicYear.trim().take(30),
            "startDate" to semester.startDate.take(20),
            "endDate" to semester.endDate.take(20),
            "status" to semester.status.takeIf {
                it in setOf("CURRENT", "COMPLETED", "UPCOMING")
            } ?: "UPCOMING",
            "notes" to semester.notes.trim().take(1000),
            "sortOrder" to semester.sortOrder
        )

        launchMutation("Semester saved") {
            if (existingId.isNullOrBlank()) {
                repo.createDoc(uid, "universitySemesters", fields)
            } else {
                repo.updateDoc(uid, "universitySemesters", existingId, fields)
            }
        }
    }

    fun deleteUniversitySemester(id: String) =
        launchMutation("Semester deleted") {
            repo.deleteDoc(uid, "universitySemesters", id)
        }

    fun saveUniversitySubject(existingId: String?, subject: UniversitySubject) {
        val name = subject.name.trim().take(160)
        if (name.isBlank() || subject.semesterId.isBlank()) return

        val fields = mapOf(
            "semesterId" to subject.semesterId,
            "name" to name,
            "courseCode" to subject.courseCode.trim().take(40),
            "creditHours" to subject.creditHours.coerceIn(1, 30),
            "gradeLetter" to subject.gradeLetter.trim().take(5),
            "gradePoints" to subject.gradePoints.takeIf {
                it in 0.0..4.0
            } ?: -1.0,
            "status" to subject.status.takeIf {
                it in setOf("IN_PROGRESS", "COMPLETED", "WITHDRAWN")
            } ?: "IN_PROGRESS",
            "notes" to subject.notes.trim().take(1000),
            "sortOrder" to subject.sortOrder
        )

        launchMutation("Subject saved") {
            if (existingId.isNullOrBlank()) {
                repo.createDoc(uid, "universitySubjects", fields)
            } else {
                repo.updateDoc(uid, "universitySubjects", existingId, fields)
            }
        }
    }

    fun deleteUniversitySubject(id: String) =
        launchMutation("Subject deleted") {
            repo.deleteDoc(uid, "universitySubjects", id)
        }

    fun saveUniversityAssessment(existingId: String?, assessment: UniversityAssessment) {
        val title = assessment.title.trim().take(160)
        if (title.isBlank() || assessment.subjectId.isBlank()) return

        val fields = mapOf(
            "subjectId" to assessment.subjectId,
            "title" to title,
            "type" to assessment.type.takeIf {
                it in setOf("ASSIGNMENT", "QUIZ", "MIDTERM", "FINAL", "PROJECT", "OTHER")
            } ?: "OTHER",
            "dueDate" to assessment.dueDate.take(20),
            "totalPoints" to assessment.totalPoints.coerceAtLeast(0.0),
            "earnedPoints" to assessment.earnedPoints.takeIf {
                it >= 0.0
            } ?: -1.0,
            "completed" to assessment.completed,
            "notes" to assessment.notes.trim().take(1000)
        )

        launchMutation("Assessment saved") {
            if (existingId.isNullOrBlank()) {
                repo.createDoc(uid, "universityAssessments", fields)
            } else {
                repo.updateDoc(uid, "universityAssessments", existingId, fields)
            }
        }
    }

    fun deleteUniversityAssessment(id: String) =
        launchMutation("Assessment deleted") {
            repo.deleteDoc(uid, "universityAssessments", id)
        }
    // --- Habits ---
    fun saveHabit(
        existingId: String?,
        title: String,
        description: String,
        category: String,
        frequency: String,
        reminderTime: String,
        sortOrder: Int
    ) {
        val cleanTitle = title.trim().take(120)
        if (cleanTitle.isBlank()) return

        val map = mapOf(
            "title" to cleanTitle,
            "description" to description.trim().take(400),
            "category" to category.trim().take(50).ifBlank { "Lifestyle" },
            "frequency" to frequency.trim().take(40).ifBlank { "Daily" },
            "reminderTime" to reminderTime.trim().take(20),
            "sortOrder" to sortOrder,
            "active" to true
        )

        launchMutation("Habit saved") {
            if (existingId.isNullOrBlank()) repo.createDoc(uid, "habits", map)
            else repo.updateDoc(uid, "habits", existingId, map)
        }
    }

    fun deleteHabit(habitId: String) =
        launchMutation("Habit removed") { repo.deleteDoc(uid, "habits", habitId) }

    fun toggleHabitForDate(habitId: String, date: LocalDate, currentlyCompleted: Boolean) {
        val dateStr = date.toString()
        val docId = "${dateStr}_${habitId}"

        launchMutation {
            repo.upsertById(
                uid, "habitLogs", docId,
                fullFields = mapOf(
                    "date" to dateStr,
                    "habitId" to habitId,
                    "completed" to !currentlyCompleted
                ),
                partialUpdates = mapOf("completed" to !currentlyCompleted)
            )
        }
    }

    // --- Workouts ---
    fun saveWorkoutRoutine(
        existingId: String?,
        code: String,
        title: String,
        focus: String,
        durationMinutes: Int,
        notes: String,
        exercises: List<WorkoutExercise>,
        sortOrder: Int
    ) {
        val cleanTitle = title.trim().take(120)
        if (cleanTitle.isBlank()) return

        val map = mapOf(
            "code" to code.trim().take(20),
            "title" to cleanTitle,
            "focus" to focus.trim().take(150),
            "durationMinutes" to durationMinutes.coerceIn(1, 300),
            "notes" to notes.trim().take(1000),
            "exercisesJson" to SeedDefaults.encodeExercises(exercises),
            "sortOrder" to sortOrder
        )

        launchMutation("Workout updated") {
            if (existingId.isNullOrBlank()) repo.createDoc(uid, "workoutRoutines", map)
            else repo.updateDoc(uid, "workoutRoutines", existingId, map)
        }
    }

    fun deleteWorkoutRoutine(id: String) =
        launchMutation("Routine deleted") { repo.deleteDoc(uid, "workoutRoutines", id) }

    fun updateWorkoutScheduleDay(dayOfWeek: Int, routineId: String, label: String, restDay: Boolean) {
        val docId = "day_$dayOfWeek"

        launchMutation("Schedule updated") {
            repo.upsertById(
                uid, "workoutSchedule", docId,
                fullFields = mapOf(
                    "dayOfWeek" to dayOfWeek,
                    "routineId" to routineId,
                    "label" to label.take(100),
                    "restDay" to restDay
                ),
                partialUpdates = mapOf(
                    "routineId" to routineId,
                    "label" to label.take(100),
                    "restDay" to restDay
                )
            )
        }
    }

    fun logWorkoutSession(
        date: LocalDate,
        routineId: String,
        routineTitle: String,
        durationMinutes: Int,
        energyLevel: String,
        notes: String
    ) {
        launchMutation("Workout logged! Great consistency.") {
            repo.createDoc(
                uid, "workoutLogs", mapOf(
                    "date" to date.toString(),
                    "routineId" to routineId,
                    "routineTitle" to routineTitle.take(120),
                    "durationMinutes" to durationMinutes.coerceIn(0, 300),
                    "energyLevel" to energyLevel.take(30),
                    "notes" to notes.take(1000),
                    "completed" to true
                )
            )
        }
    }

    fun deleteWorkoutLog(id: String) =
        launchMutation { repo.deleteDoc(uid, "workoutLogs", id) }

    // --- Self-Care ---
    fun saveSelfCareItem(
        existingId: String?,
        subsection: String,
        itemType: String,
        period: String,
        title: String,
        instructions: String,
        frequency: String,
        notes: String,
        sortOrder: Int
    ) {
        val cleanTitle = title.trim().take(140)
        if (cleanTitle.isBlank()) return

        val map = mapOf(
            "subsection" to subsection,
            "itemType" to itemType,
            "period" to period.take(40),
            "title" to cleanTitle,
            "instructions" to instructions.take(800),
            "frequency" to frequency.take(60),
            "notes" to notes.take(1000),
            "sortOrder" to sortOrder
        )

        launchMutation("Saved to Self-Care") {
            if (existingId.isNullOrBlank()) repo.createDoc(uid, "selfCareItems", map)
            else repo.updateDoc(uid, "selfCareItems", existingId, map)
        }
    }

    fun deleteSelfCareItem(id: String) =
        launchMutation("Removed") { repo.deleteDoc(uid, "selfCareItems", id) }

    fun toggleSelfCareForDate(itemId: String, date: LocalDate, currentlyCompleted: Boolean) {
        val dateStr = date.toString()
        val docId = "${dateStr}_${itemId}"

        launchMutation {
            repo.upsertById(
                uid, "selfCareLogs", docId,
                fullFields = mapOf(
                    "date" to dateStr,
                    "itemId" to itemId,
                    "completed" to !currentlyCompleted
                ),
                partialUpdates = mapOf("completed" to !currentlyCompleted)
            )
        }
    }

    // --- Salah & Azkar ---
    fun toggleSalah(date: LocalDate, currentLog: SalahLog?, prayerKey: String) {
        val dateStr = date.toString()
        val base = currentLog ?: SalahLog(date = dateStr)

        val updated = when (prayerKey) {
            "fajr" -> base.copy(fajr = !base.fajr)
            "dhuhr" -> base.copy(dhuhr = !base.dhuhr)
            "asr" -> base.copy(asr = !base.asr)
            "maghrib" -> base.copy(maghrib = !base.maghrib)
            "isha" -> base.copy(isha = !base.isha)
            else -> base
        }

        launchMutation {
            repo.upsertById(
                uid, "salahLogs", dateStr,
                fullFields = mapOf(
                    "date" to dateStr,
                    "fajr" to updated.fajr,
                    "dhuhr" to updated.dhuhr,
                    "asr" to updated.asr,
                    "maghrib" to updated.maghrib,
                    "isha" to updated.isha
                ),
                partialUpdates = mapOf(
                    "fajr" to updated.fajr,
                    "dhuhr" to updated.dhuhr,
                    "asr" to updated.asr,
                    "maghrib" to updated.maghrib,
                    "isha" to updated.isha
                )
            )
        }
    }

    fun incrementZikr(
        date: LocalDate,
        category: String,
        zikrId: String,
        currentCount: Int,
        targetCount: Int
    ) {
        val dateStr = date.toString()
        val next = (currentCount + 1).coerceAtMost(targetCount)
        val done = next >= targetCount
        val docId = "${dateStr}_${zikrId}"

        launchMutation {
            repo.upsertById(
                uid, "azkarLogs", docId,
                fullFields = mapOf(
                    "date" to dateStr,
                    "category" to category,
                    "zikrId" to zikrId,
                    "currentCount" to next,
                    "targetCount" to targetCount,
                    "completed" to done
                ),
                partialUpdates = mapOf(
                    "currentCount" to next,
                    "completed" to done
                )
            )
        }
    }

    fun resetZikr(date: LocalDate, category: String, zikrId: String, targetCount: Int) {
        val dateStr = date.toString()
        val docId = "${dateStr}_${zikrId}"

        launchMutation {
            repo.upsertById(
                uid, "azkarLogs", docId,
                fullFields = mapOf(
                    "date" to dateStr,
                    "category" to category,
                    "zikrId" to zikrId,
                    "currentCount" to 0,
                    "targetCount" to targetCount,
                    "completed" to false
                ),
                partialUpdates = mapOf(
                    "currentCount" to 0,
                    "completed" to false
                )
            )
        }
    }

    fun logQuranPages(current: QuranProgress, deltaPages: Int, date: LocalDate = LocalDate.now()) {
        val todayStr = date.toString()
        val prevToday = current.effectivePagesToday(todayStr)
        val goal = current.dailyPagesGoal.coerceIn(1, 100)
        val nextToday = (prevToday + deltaPages).coerceIn(0, 604)
        val actualDelta = nextToday - prevToday
        val nextTotal = (current.totalPagesRead + actualDelta).coerceIn(0, 100000)
        val wasGoalReached = prevToday >= goal
        val isGoalReached = nextToday >= goal

        val nextDays = (
            current.completedDaysCount + when {
                !wasGoalReached && isGoalReached -> 1
                wasGoalReached && !isGoalReached -> -1
                else -> 0
            }
        ).coerceIn(0, 10000)

        saveQuranProgress(
            current.copy(
                dailyPagesGoal = goal,
                pagesReadToday = nextToday,
                totalPagesRead = nextTotal,
                lastReadDate = todayStr,
                completedDaysCount = nextDays
            )
        )
    }

    fun saveQuranProgress(updated: QuranProgress) {
        val payload = mapOf(
            "dailyPagesGoal" to updated.dailyPagesGoal.coerceIn(1, 100),
            "pagesReadToday" to updated.pagesReadToday.coerceIn(0, 604),
            "totalPagesRead" to updated.totalPagesRead.coerceIn(0, 100000),
            "currentSurah" to updated.currentSurah.trim().ifBlank { "Al-Fatihah" }.take(80),
            "currentAyah" to updated.currentAyah.coerceIn(1, 300),
            "currentJuz" to updated.currentJuz.coerceIn(1, 30),
            "lastReadDate" to updated.lastReadDate.take(20),
            "completedDaysCount" to updated.completedDaysCount.coerceIn(0, 10000),
            "notes" to updated.notes.trim().take(1000)
        )

        launchMutation("Quran progress saved") {
            repo.upsertById(uid, "quranProgress", "tracker", payload, payload)
        }
    }

    // --- Weekly Planner ---
    fun addPlannerTask(
        weekStartDate: String,
        dayIndex: Int,
        title: String,
        priority: Boolean = false,
        source: String = "manual"
    ) {
        val clean = title.trim().take(240)
        if (clean.isBlank()) return

        launchMutation {
            repo.createDoc(
                uid, "plannerTasks", mapOf(
                    "weekStartDate" to weekStartDate,
                    "dayIndex" to dayIndex.coerceIn(0, 6),
                    "title" to clean,
                    "completed" to false,
                    "priority" to priority,
                    "source" to source.take(40),
                    "sortOrder" to 0
                )
            )
        }
    }

    fun updatePlannerTask(taskId: String, title: String, completed: Boolean, priority: Boolean) {
        val clean = title.trim().take(240)
        if (clean.isBlank()) return

        launchMutation {
            repo.updateDoc(
                uid, "plannerTasks", taskId, mapOf(
                    "title" to clean,
                    "completed" to completed,
                    "priority" to priority
                )
            )
        }
    }

    fun deletePlannerTask(taskId: String) =
        launchMutation { repo.deleteDoc(uid, "plannerTasks", taskId) }

    fun saveWeekNote(weekStartDate: String, content: String) {
        launchMutation {
            repo.upsertById(
                uid, "weekNotes", weekStartDate,
                fullFields = mapOf(
                    "weekStartDate" to weekStartDate,
                    "content" to content.take(5000)
                ),
                partialUpdates = mapOf("content" to content.take(5000))
            )
        }
    }

    // --- Journal ---
    fun saveJournalEntry(existingId: String?, entry: JournalEntry) {
        val map = mapOf(
            "date" to entry.date.ifBlank { LocalDate.now().toString() },
            "entryType" to entry.entryType,
            "title" to entry.title.take(160),
            "content" to entry.content.take(15000),
            "mood" to entry.mood.take(40),
            "highlights" to entry.highlights.take(1500),
            "photoUri" to entry.photoUri.take(600),
            "gratitudeOne" to entry.gratitudeOne.take(400),
            "gratitudeTwo" to entry.gratitudeTwo.take(400),
            "gratitudeThree" to entry.gratitudeThree.take(400),
            "bestMoments" to entry.bestMoments.take(1500),
            "difficultMoments" to entry.difficultMoments.take(1500),
            "lessonsLearned" to entry.lessonsLearned.take(1500),
            "achievements" to entry.achievements.take(1500),
            "improvements" to entry.improvements.take(1500),
            "nextMonthGoals" to entry.nextMonthGoals.take(1500)
        )

        launchMutation("Journal entry saved") {
            if (existingId.isNullOrBlank()) repo.createDoc(uid, "journalEntries", map)
            else repo.updateDoc(uid, "journalEntries", existingId, map)
        }
    }

    fun deleteJournalEntry(id: String) =
        launchMutation("Entry deleted") { repo.deleteDoc(uid, "journalEntries", id) }

    // --- Weekly Reset ---
    fun saveWeeklyReset(reset: WeeklyReset) {
        val map = mapOf(
            "weekStartDate" to reset.weekStartDate,
            "wentWell" to reset.wentWell.take(1500),
            "accomplished" to reset.accomplished.take(1500),
            "habitsMaintained" to reset.habitsMaintained.take(1500),
            "difficult" to reset.difficult.take(1500),
            "improve" to reset.improve.take(1500),
            "priorityOne" to reset.priorityOne.take(240),
            "priorityTwo" to reset.priorityTwo.take(240),
            "priorityThree" to reset.priorityThree.take(240),
            "deadlines" to reset.deadlines.take(1000),
            "appointments" to reset.appointments.take(1000),
            "studyGoals" to reset.studyGoals.take(1000),
            "workoutPlans" to reset.workoutPlans.take(1000),
            "selfCarePriorities" to reset.selfCarePriorities.take(1000),
            "personalGoals" to reset.personalGoals.take(1000),
            "mimiSuggestion" to reset.mimiSuggestion.take(4000),
            "syncedToPlanner" to reset.syncedToPlanner
        )

        launchMutation("Weekly Reset saved") {
            repo.upsertById(uid, "weeklyResets", reset.weekStartDate, map, map)
        }
    }

    fun syncWeeklyResetToPlanner(reset: WeeklyReset, existingTasks: List<PlannerTask>) {
        launchMutation {
            repo.syncWeeklyResetToPlanner(uid, reset, existingTasks).map { added ->
                _toastMessage.value = if (added > 0) {
                    "Added $added priority items to Weekly Planner"
                } else {
                    "All priorities already in Weekly Planner"
                }
                added
            }
        }
    }

    // --- Quick Capture ---
    fun addQuickCapture(
        content: String,
        captureType: String,
        suggestedDestination: String = "General Notes"
    ) {
        val clean = content.trim().take(2000)
        if (clean.isBlank()) return

        launchMutation("Saved to Quick Capture") {
            repo.createDoc(
                uid, "quickCaptures", mapOf(
                    "content" to clean,
                    "captureType" to captureType.take(40),
                    "suggestedDestination" to suggestedDestination.take(60),
                    "status" to "INBOX",
                    "linkedRecordId" to ""
                )
            )
        }
    }

    fun updateQuickCaptureSuggestion(id: String, destination: String) {
        launchMutation {
            repo.updateDoc(
                uid, "quickCaptures", id,
                mapOf("suggestedDestination" to destination.take(60))
            )
        }
    }

    fun moveQuickCapture(capture: QuickCapture, destination: String) {
        launchMutation("Moved to $destination") {
            repo.moveQuickCaptureToDestination(uid, capture, destination)
        }
    }

    fun deleteQuickCapture(id: String) =
        launchMutation { repo.deleteDoc(uid, "quickCaptures", id) }

    // --- Vision Board ---
    fun saveVisionItem(existingId: String?, item: VisionItem) {
        val cleanTitle = item.title.trim().take(180)
        if (cleanTitle.isBlank()) return

        val map = mapOf(
            "category" to item.category.take(60),
            "itemType" to item.itemType,
            "title" to cleanTitle,
            "body" to item.body.take(1000),
            "imageUri" to item.imageUri.take(600)
        )

        launchMutation("Saved to Vision Board") {
            if (existingId.isNullOrBlank()) repo.createDoc(uid, "visionItems", map)
            else repo.updateDoc(uid, "visionItems", existingId, map)
        }
    }

    fun deleteVisionItem(id: String) =
        launchMutation { repo.deleteDoc(uid, "visionItems", id) }

    // --- Personal Library ---
    fun saveLibraryItem(existingId: String?, item: LibraryItem) {
        val cleanTitle = item.title.trim().take(200)
        if (cleanTitle.isBlank()) return

        val map = mapOf(
            "kind" to item.kind,
            "status" to item.status,
            "title" to cleanTitle,
            "authorOrSource" to item.authorOrSource.take(160),
            "category" to item.category.take(60),
            "resourceType" to item.resourceType.take(40),
            "link" to item.link.take(600),
            "progressPercent" to item.progressPercent.coerceIn(0, 100),
            "quotes" to item.quotes.take(3000),
            "notes" to item.notes.take(4000),
            "review" to item.review.take(2000)
        )

        launchMutation("Library updated") {
            if (existingId.isNullOrBlank()) repo.createDoc(uid, "libraryItems", map)
            else repo.updateDoc(uid, "libraryItems", existingId, map)
        }
    }

    fun deleteLibraryItem(id: String) =
        launchMutation { repo.deleteDoc(uid, "libraryItems", id) }

    // --- Money Tracker (Personal Only) ---
    fun addMoneyTransaction(
        kind: String,
        amount: Double,
        category: String,
        note: String,
        date: String
    ) {
        if (amount < 0) return
        val monthKey = date.take(7)

        launchMutation("Transaction saved") {
            repo.createDoc(
                uid, "moneyTransactions", mapOf(
                    "kind" to kind,
                    "amount" to amount,
                    "currency" to "EGP",
                    "category" to category.take(60).ifBlank { "General" },
                    "note" to note.take(400),
                    "date" to date,
                    "monthKey" to monthKey
                )
            )
        }
    }

    fun deleteMoneyTransaction(id: String) =
        launchMutation { repo.deleteDoc(uid, "moneyTransactions", id) }

    fun saveSavingsGoal(
        existingId: String?,
        title: String,
        target: Double,
        current: Double,
        monthlyBudget: Double,
        deadline: String
    ) {
        val cleanTitle = title.trim().take(120)
        if (cleanTitle.isBlank()) return

        val map = mapOf(
            "title" to cleanTitle,
            "targetAmount" to target.coerceAtLeast(0.0),
            "currentAmount" to current.coerceAtLeast(0.0),
            "monthlyBudgetLimit" to monthlyBudget.coerceAtLeast(0.0),
            "currency" to "EGP",
            "deadline" to deadline.take(30)
        )

        launchMutation("Savings goal saved") {
            if (existingId.isNullOrBlank()) repo.createDoc(uid, "savingsGoals", map)
            else repo.updateDoc(uid, "savingsGoals", existingId, map)
        }
    }

    fun deleteSavingsGoal(id: String) =
        launchMutation { repo.deleteDoc(uid, "savingsGoals", id) }

    // --- AI Studio ---
    fun saveStudyTopic(existingId: String?, topic: StudyTopic) {
        val cleanTitle = topic.title.trim().take(160)
        if (cleanTitle.isBlank()) return

        val map = mapOf(
            "stageNumber" to topic.stageNumber.coerceIn(1, 20),
            "stageTitle" to topic.stageTitle.take(120),
            "title" to cleanTitle,
            "subtopics" to topic.subtopics.take(600),
            "courseOrResource" to topic.courseOrResource.take(300),
            "phase" to topic.phase,
            "hoursLogged" to topic.hoursLogged.coerceAtLeast(0.0),
            "deadline" to topic.deadline.take(30),
            "notes" to topic.notes.take(3000),
            "completed" to topic.completed,
            "sortOrder" to topic.sortOrder
        )

        launchMutation("Study topic saved") {
            if (existingId.isNullOrBlank()) repo.createDoc(uid, "studyTopics", map)
            else repo.updateDoc(uid, "studyTopics", existingId, map)
        }
    }

    fun deleteStudyTopic(id: String) =
        launchMutation { repo.deleteDoc(uid, "studyTopics", id) }

    fun logStudySession(date: LocalDate, topicTitle: String, hours: Double, notes: String) {
        if (topicTitle.isBlank() || hours <= 0.0) return

        launchMutation("Study session logged") {
            repo.createDoc(
                uid, "studyLogs", mapOf(
                    "date" to date.toString(),
                    "topicTitle" to topicTitle.take(160),
                    "hours" to hours.coerceIn(0.1, 24.0),
                    "notes" to notes.take(1500)
                )
            )
        }
    }

    fun savePortfolioProject(existingId: String?, project: PortfolioProject) {
        val cleanName = project.name.trim().take(140)
        if (cleanName.isBlank()) return

        val map = mapOf(
            "name" to cleanName,
            "description" to project.description.take(1500),
            "technologies" to project.technologies.take(400),
            "skills" to project.skills.take(400),
            "stage" to project.stage,
            "tasks" to project.tasks.take(2000),
            "milestones" to project.milestones.take(2000),
            "githubLink" to project.githubLink.take(400),
            "docLink" to project.docLink.take(400),
            "demoLink" to project.demoLink.take(400),
            "notes" to project.notes.take(3000)
        )

        launchMutation("Project saved") {
            if (existingId.isNullOrBlank()) repo.createDoc(uid, "portfolioProjects", map)
            else repo.updateDoc(uid, "portfolioProjects", existingId, map)
        }
    }

    fun deletePortfolioProject(id: String) =
        launchMutation { repo.deleteDoc(uid, "portfolioProjects", id) }

    fun saveCareerMilestone(existingId: String?, m: CareerMilestone) {
        val map = mapOf(
            "timeframe" to m.timeframe.take(80),
            "title" to m.title.take(160),
            "details" to m.details.take(1500),
            "completed" to m.completed,
            "sortOrder" to m.sortOrder
        )

        launchMutation("Milestone saved") {
            if (existingId.isNullOrBlank()) repo.createDoc(uid, "careerMilestones", map)
            else repo.updateDoc(uid, "careerMilestones", existingId, map)
        }
    }

    // --- AURA Business Lab ---
    fun saveAuraItem(existingId: String?, item: AuraItem) {
        val cleanTitle = item.title.trim().take(180)
        if (cleanTitle.isBlank()) return

        val map = mapOf(
            "section" to item.section,
            "validationStage" to item.validationStage,
            "title" to cleanTitle,
            "details" to item.details.take(3000),
            "targetMarket" to item.targetMarket.take(120),
            "requiresApproval" to item.requiresApproval,
            "approvedByHuman" to item.approvedByHuman
        )

        launchMutation("Saved to AURA Lab") {
            if (existingId.isNullOrBlank()) repo.createDoc(uid, "auraItems", map)
            else repo.updateDoc(uid, "auraItems", existingId, map)
        }
    }

    fun deleteAuraItem(id: String) =
        launchMutation { repo.deleteDoc(uid, "auraItems", id) }

    fun saveAuraRoadmapItem(existingId: String?, item: AuraRoadmapItem) {
        val map = mapOf(
            "timeframe" to item.timeframe.take(80),
            "title" to item.title.take(160),
            "details" to item.details.take(1500),
            "completed" to item.completed,
            "sortOrder" to item.sortOrder
        )

        launchMutation("AURA roadmap updated") {
            if (existingId.isNullOrBlank()) repo.createDoc(uid, "auraRoadmap", map)
            else repo.updateDoc(uid, "auraRoadmap", existingId, map)
        }
    }

    fun addAuraFinance(kind: String, amount: Double, description: String, date: String) {
        if (amount < 0 || description.isBlank()) return

        launchMutation("AURA finance logged") {
            repo.createDoc(
                uid, "auraFinances", mapOf(
                    "kind" to kind,
                    "amount" to amount,
                    "currency" to "EGP",
                    "description" to description.take(240),
                    "date" to date
                )
            )
        }
    }

    fun deleteAuraFinance(id: String) =
        launchMutation { repo.deleteDoc(uid, "auraFinances", id) }

    // --- Beyond 75 & Chapters ---
    fun completeCurrentChapterAndStartNext(
        currentChapter: Chapter?,
        reflectionAnswers: Map<String, String>,
        nextChapterTitle: String,
        nextChapterType: String,
        newChallengeDurationDays: Int?
    ) {
        val today = LocalDate.now()
        val reflectionJson = org.json.JSONObject(reflectionAnswers).toString()

        launchMutation("Welcome to your new chapter!") {
            runCatching {
                if (currentChapter != null && currentChapter.id.isNotBlank()) {
                    repo.updateDoc(
                        uid, "chapters", currentChapter.id, mapOf(
                            "status" to "COMPLETED",
                            "endDate" to today.toString(),
                            "reflectionJson" to reflectionJson.take(10000)
                        )
                    ).getOrThrow()
                }

                val newId = "chapter_${UUID.randomUUID().toString().take(8)}"
                val nextEnd = if (newChallengeDurationDays != null) {
                    today.plusDays((newChallengeDurationDays - 1).toLong()).toString()
                } else ""

                repo.createDoc(
                    uid, "chapters", mapOf(
                        "title" to nextChapterTitle.take(140).ifBlank { "New Chapter" },
                        "chapterType" to nextChapterType,
                        "startDate" to today.toString(),
                        "endDate" to nextEnd,
                        "status" to "ACTIVE",
                        "summary" to "Continued with all historical records preserved.",
                        "reflectionJson" to "{}"
                    ),
                    customDocId = newId
                ).getOrThrow()

                val profileUpdates = mutableMapOf<String, Any?>("currentChapterId" to newId)

                if (newChallengeDurationDays != null) {
                    profileUpdates["challengeName"] = nextChapterTitle.take(100)
                    profileUpdates["challengeStartDate"] = today.toString()
                    profileUpdates["challengeEndDate"] = nextEnd
                    profileUpdates["challengeDurationDays"] = newChallengeDurationDays
                }

                repo.updateProfile(uid, profileUpdates).getOrThrow()
            }
        }
    }

    // --- Backup & Restore ---
    suspend fun exportBackupJson(): Result<String> =
        repo.exportAllUserDataAsJson(uid)

    suspend fun restoreBackupJson(json: String): Result<Int> =
        repo.restoreUserDataFromJson(uid, json)

    private data class CoreSlice(
        val profile: UserProfile,
        val habits: List<Habit>,
        val habitLogs: List<HabitLog>,
        val routines: List<WorkoutRoutine>,
        val schedule: List<WorkoutScheduleDay>
    )

    private data class WellnessSlice(
        val workoutLogs: List<WorkoutLog>,
        val selfCareItems: List<SelfCareItem>,
        val selfCareLogs: List<SelfCareLog>,
        val salahLogs: List<SalahLog>,
        val azkarLogs: List<AzkarLog>
    )

    private data class PlannerLifeSlice(
        val tasks: List<PlannerTask>,
        val notes: List<WeekNote>,
        val checkIns: List<MimiCheckIn>,
        val journals: List<JournalEntry>,
        val resets: List<WeeklyReset>
    )

    private data class ExtrasSlice(
        val captures: List<QuickCapture>,
        val vision: List<VisionItem>,
        val library: List<LibraryItem>,
        val txs: List<MoneyTransaction>,
        val goals: List<SavingsGoal>
    )

    private data class CareerSlice(
        val topics: List<StudyTopic>,
        val logs: List<StudyLog>,
        val projects: List<PortfolioProject>,
        val milestones: List<CareerMilestone>,
        val auraItems: List<AuraItem>
    )

    private data class UniversitySlice(
        val profile: UniversityProfile,
        val semesters: List<UniversitySemester>,
        val subjects: List<UniversitySubject>,
        val assessments: List<UniversityAssessment>
    )

    private data class ArchiveSlice(
        val auraRoadmap: List<AuraRoadmapItem>,
        val auraFinances: List<AuraFinance>,
        val chapters: List<Chapter>,
        val achievements: List<Achievement>
    )

    private data class MimiDataSlice(
        val preferences: MimiPreferences,
        val memories: List<MimiMemory>,
        val threads: List<MimiConversationThread>
    )

    private data class QuadData(
        val career: CareerSlice,
        val archive: ArchiveSlice,
        val mimi: MimiDataSlice,
        val quran: QuranProgress,
        val university: UniversitySlice
    )

    companion object {
        private const val TAG = "SoftHotterVM"
    }
}

