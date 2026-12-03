package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

data class MimiPlanCategory(
    val category: String = "",
    val items: List<MimiPlanItem> = emptyList()
)

data class MimiPlanItem(
    val id: String = "",
    val text: String = "",
    val status: String = "PENDING" // PENDING, ACCEPTED, REJECTED
)

@Keep
@IgnoreExtraProperties
data class MimiCheckIn(
    @DocumentId val id: String = "",
    val date: String = "",
    val mood: String = "Calm",
    val energy: String = "Medium",
    val preferredDayType: String = "Balanced",
    val importantPlans: String = "",
    val deadlines: String = "",
    val notes: String = "",
    val planJson: String = "[]",
    val mimiMessage: String = "",
    val acceptedCount: Int = 0,
    val rejectedCount: Int = 0,
    val wentWell: String = "",
    val difficult: String = "",
    val accomplished: String = "",
    val improveTomorrow: String = "",
    val dailyIntention: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JournalEntry(
    @DocumentId val id: String = "",
    val date: String = "",
    val entryType: String = "DAILY", // DAILY, GRATITUDE, BRAIN_DUMP, MONTHLY_REFLECTION
    val title: String = "",
    val content: String = "",
    val mood: String = "Calm",
    val highlights: String = "",
    val photoUri: String = "",
    val gratitudeOne: String = "",
    val gratitudeTwo: String = "",
    val gratitudeThree: String = "",
    val bestMoments: String = "",
    val difficultMoments: String = "",
    val lessonsLearned: String = "",
    val achievements: String = "",
    val improvements: String = "",
    val nextMonthGoals: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WeeklyReset(
    @DocumentId val id: String = "",
    val weekStartDate: String = "",
    val wentWell: String = "",
    val accomplished: String = "",
    val habitsMaintained: String = "",
    val difficult: String = "",
    val improve: String = "",
    val priorityOne: String = "",
    val priorityTwo: String = "",
    val priorityThree: String = "",
    val deadlines: String = "",
    val appointments: String = "",
    val studyGoals: String = "",
    val workoutPlans: String = "",
    val selfCarePriorities: String = "",
    val personalGoals: String = "",
    val mimiSuggestion: String = "",
    val syncedToPlanner: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuickCapture(
    @DocumentId val id: String = "",
    val content: String = "",
    val captureType: String = "Note", // Task, Idea, Reminder, Note, Business Idea, Research Topic
    val suggestedDestination: String = "General Notes",
    val status: String = "INBOX", // INBOX, MOVED, ARCHIVED
    val linkedRecordId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VisionItem(
    @DocumentId val id: String = "",
    val category: String = "Personal Growth",
    val itemType: String = "GOAL", // GOAL, AFFIRMATION, IMAGE, NOTE
    val title: String = "",
    val body: String = "",
    val imageUri: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LibraryItem(
    @DocumentId val id: String = "",
    val kind: String = "BOOK", // BOOK, RESOURCE
    val status: String = "WANT_TO_READ", // WANT_TO_READ, CURRENTLY_READING, FINISHED, IN_PROGRESS, COMPLETED
    val title: String = "",
    val authorOrSource: String = "",
    val category: String = "Personal Growth",
    val resourceType: String = "Book", // Book, Course, Article, Tutorial, Paper, Video, Link
    val link: String = "",
    val progressPercent: Int = 0,
    val quotes: String = "",
    val notes: String = "",
    val review: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MoneyTransaction(
    @DocumentId val id: String = "",
    val kind: String = "EXPENSE", // INCOME, EXPENSE, SAVING
    val amount: Double = 0.0,
    val currency: String = "EGP",
    val category: String = "General",
    val note: String = "",
    val date: String = "",
    val monthKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavingsGoal(
    @DocumentId val id: String = "",
    val title: String = "",
    val targetAmount: Double = 0.0,
    val currentAmount: Double = 0.0,
    val monthlyBudgetLimit: Double = 0.0,
    val currency: String = "EGP",
    val deadline: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
