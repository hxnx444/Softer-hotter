package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class StudyTopic(
    @DocumentId val id: String = "",
    val stageNumber: Int = 1,
    val stageTitle: String = "Foundations",
    val title: String = "",
    val subtopics: String = "",
    val courseOrResource: String = "",
    val phase: String = "LEARN", // LEARN, BUILD, UNDERSTAND, IMPROVE
    val hoursLogged: Double = 0.0,
    val deadline: String = "",
    val notes: String = "",
    val completed: Boolean = false,
    val sortOrder: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyLog(
    @DocumentId val id: String = "",
    val date: String = "",
    val topicTitle: String = "",
    val hours: Double = 1.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PortfolioProject(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val technologies: String = "",
    val skills: String = "",
    val stage: String = "IDEA", // IDEA, RESEARCH, PLANNING, DEVELOPMENT, TESTING, DEPLOYMENT, COMPLETED
    val tasks: String = "",
    val milestones: String = "",
    val githubLink: String = "",
    val docLink: String = "",
    val demoLink: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CareerMilestone(
    @DocumentId val id: String = "",
    val timeframe: String = "",
    val title: String = "",
    val details: String = "",
    val completed: Boolean = false,
    val sortOrder: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuraItem(
    @DocumentId val id: String = "",
    val section: String = "BUSINESS_IDEA", // BUSINESS_IDEA, MARKET_RESEARCH, CUSTOMER_PROBLEM, PRODUCT, MARKETING_EXPERIMENT, AUTOMATION_WORKFLOW, CUSTOMER_FEEDBACK, MILESTONE
    val validationStage: String = "IDEA", // IDEA, ASSUMPTION, EXPERIMENT, VALIDATED
    val title: String = "",
    val details: String = "",
    val targetMarket: String = "Egyptian & International",
    val requiresApproval: Boolean = true,
    val approvedByHuman: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuraRoadmapItem(
    @DocumentId val id: String = "",
    val timeframe: String = "",
    val title: String = "",
    val details: String = "",
    val completed: Boolean = false,
    val sortOrder: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuraFinance(
    @DocumentId val id: String = "",
    val kind: String = "REVENUE", // REVENUE, EXPENSE
    val amount: Double = 0.0,
    val currency: String = "EGP",
    val description: String = "",
    val date: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Chapter(
    @DocumentId val id: String = "",
    val title: String = "Soft & Hotter: The Foundation Era",
    val chapterType: String = "FOUNDATION", // FOUNDATION, SOFT_MAINTENANCE, LEVEL_UP_75, NEW_ERA, CUSTOM
    val startDate: String = "2026-12-02",
    val endDate: String = "2027-02-14",
    val status: String = "ACTIVE", // ACTIVE, COMPLETED
    val summary: String = "",
    val reflectionJson: String = "{}",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Achievement(
    @DocumentId val id: String = "",
    val badgeKey: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val unlockedDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
@Keep
@IgnoreExtraProperties
data class UniversityProfile(
    @DocumentId val id: String = "",
    val university: String = "Alexandria University",
    val faculty: String = "Faculty of Science",
    val major: String = "Computer Science",
    val minor: String = "Statistics",
    val specializationGoal: String = "Computer Science Special",
    val expectedGraduationYear: Int = 2028,

    // Last reported academic baseline
    val baselineCgpa: Double = 3.14,
    val baselineCreditHours: Int = 68,
    val targetCgpa: Double = 3.33,

    val plannedSemesterCreditHours: Int = 19,
    val notes: String = "",

    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UniversitySemester(
    @DocumentId val id: String = "",
    val name: String = "",
    val academicYear: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val status: String = "CURRENT", // CURRENT, COMPLETED, UPCOMING
    val notes: String = "",
    val sortOrder: Int = 0,

    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UniversitySubject(
    @DocumentId val id: String = "",
    val semesterId: String = "",
    val name: String = "",
    val courseCode: String = "",
    val creditHours: Int = 3,
    val gradeLetter: String = "",
    val gradePoints: Double = -1.0,
    val status: String = "IN_PROGRESS", // IN_PROGRESS, COMPLETED, WITHDRAWN
    val notes: String = "",
    val sortOrder: Int = 0,

    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UniversityAssessment(
    @DocumentId val id: String = "",
    val subjectId: String = "",
    val title: String = "",
    val type: String = "ASSIGNMENT", // ASSIGNMENT, QUIZ, MIDTERM, FINAL, PROJECT, OTHER
    val dueDate: String = "",
    val totalPoints: Double = 0.0,
    val earnedPoints: Double = -1.0,
    val completed: Boolean = false,
    val notes: String = "",

    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
