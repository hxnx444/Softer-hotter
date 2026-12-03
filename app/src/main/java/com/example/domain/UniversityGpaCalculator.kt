package com.example.domain

import com.example.model.UniversityProfile
import com.example.model.UniversitySemester
import com.example.model.UniversitySubject
import kotlin.math.ceil
import kotlin.math.max

data class UniversityGpaSummary(
    val baselineCgpa: Double,
    val baselineCredits: Int,
    val semesterGpa: Double?,
    val semesterCredits: Int,
    val semesterQualityPoints: Double,
    val projectedCgpa: Double,
    val totalCredits: Int,
    val additionalQualityPoints: Double,
    val targetCgpa: Double,
    val targetReached: Boolean,
    val creditsNeededForTarget: Int?,
    val remainingCredits: Int
)

object UniversityGpaCalculator {

    /**
     * Calculates the GPA for one semester and the projected cumulative GPA.
     *
     * Important:
     * - The profile baseline represents the user's existing academic record.
     * - Subjects passed into this calculation must represent credits earned
     *   AFTER that baseline, to avoid counting historical grades twice.
     * - In-progress and withdrawn subjects are excluded.
     * - A gradePoints value below zero means no grade has been entered.
     */

    fun calculate(
        profile: UniversityProfile,
        semesters: List<UniversitySemester>,
        subjects: List<UniversitySubject>,
        semesterId: String? = null
    ): UniversityGpaSummary {

        val baselineCgpa = profile.baselineCgpa.coerceIn(0.0, 4.0)
        val baselineCredits = profile.baselineCreditHours.coerceAtLeast(0)
        val targetCgpa = profile.targetCgpa.coerceIn(0.0, 4.0)

        val validSubjects = subjects.filter { subject ->
            subject.status == "COMPLETED" &&
                subject.gradePoints in 0.0..4.0 &&
                subject.creditHours > 0 &&
                subject.semesterId.isNotBlank()
        }

        val selectedSubjects = if (semesterId.isNullOrBlank()) {
            emptyList()
        } else {
            validSubjects.filter { it.semesterId == semesterId }
        }

        val semesterCredits = selectedSubjects.sumOf {
            it.creditHours
        }

        val semesterQualityPoints = selectedSubjects.sumOf {
            it.gradePoints * it.creditHours
        }

        val semesterGpa = if (semesterCredits > 0) {
            semesterQualityPoints / semesterCredits
        } else {
            null
        }

        val additionalCredits = validSubjects.sumOf {
            it.creditHours
        }

        val additionalQualityPoints = validSubjects.sumOf {
            it.gradePoints * it.creditHours
        }

        val totalCredits = baselineCredits + additionalCredits

        val totalQualityPoints =
            (baselineCgpa * baselineCredits) + additionalQualityPoints

        val projectedCgpa = if (totalCredits > 0) {
            (totalQualityPoints / totalCredits).coerceIn(0.0, 4.0)
        } else {
            baselineCgpa
        }

        val remainingCredits = max(
            0,
            profile.plannedSemesterCreditHours.coerceAtLeast(0)
        )

        val targetReached = projectedCgpa >= targetCgpa

        val creditsNeededForTarget = calculateCreditsNeeded(
            currentQualityPoints = totalQualityPoints,
            currentCredits = totalCredits,
            targetCgpa = targetCgpa
        )

        return UniversityGpaSummary(
            baselineCgpa = baselineCgpa,
            baselineCredits = baselineCredits,
            semesterGpa = semesterGpa,
            semesterCredits = semesterCredits,
            semesterQualityPoints = semesterQualityPoints,
            projectedCgpa = projectedCgpa,
            totalCredits = totalCredits,
            additionalQualityPoints = additionalQualityPoints,
            targetCgpa = targetCgpa,
            targetReached = targetReached,
            creditsNeededForTarget = creditsNeededForTarget,
            remainingCredits = remainingCredits
        )
    }

    /**
     * Calculates the minimum number of additional credits needed to reach
     * the target CGPA, assuming a 4.0 GPA in all future credits.
     *
     * Returns null if the target is mathematically impossible.
     * Returns 0 if the target has already been reached.
     */

    private fun calculateCreditsNeeded(
        currentQualityPoints: Double,
        currentCredits: Int,
        targetCgpa: Double
    ): Int? {

        if (currentCredits == 0) {
            return if (targetCgpa <= 4.0) 0 else null
        }

        val currentCgpa = currentQualityPoints / currentCredits

        if (currentCgpa >= targetCgpa) return 0

        if (targetCgpa > 4.0) return null

        if (targetCgpa == 4.0 && currentCgpa < 4.0) {
            return null
        }

        val requiredCredits =
            (targetCgpa * currentCredits - currentQualityPoints) /
                (4.0 - targetCgpa)

        return ceil(requiredCredits).toInt().coerceAtLeast(0)
    }

    /**
     * Returns semester GPA for a specific semester.
     */

    fun calculateSemesterGpa(
        subjects: List<UniversitySubject>,
        semesterId: String
    ): Double? {

        val completed = subjects.filter {
            it.semesterId == semesterId &&
                it.status == "COMPLETED" &&
                it.gradePoints in 0.0..4.0 &&
                it.creditHours > 0
        }

        val credits = completed.sumOf { it.creditHours }

        if (credits == 0) return null

        val qualityPoints = completed.sumOf {
            it.gradePoints * it.creditHours
        }

        return qualityPoints / credits
    }

    /**
     * Converts a GPA value to a percentage of the 4.0 scale.
     * This is a scale comparison, not an official university percentage.
     */

    fun gpaAsScalePercentage(gpa: Double): Int {
        return ((gpa.coerceIn(0.0, 4.0) / 4.0) * 100)
            .toInt()
    }

    /**
     * Returns the GPA needed across the next planned credits to reach
     * the target CGPA.
     *
     * Returns null if the target cannot be reached within those credits.
     */

    fun requiredGpaForNextCredits(
        currentCgpa: Double,
        currentCredits: Int,
        targetCgpa: Double,
        plannedCredits: Int
    ): Double? {

        if (plannedCredits <= 0) return null

        val current = currentCgpa.coerceIn(0.0, 4.0)
        val target = targetCgpa.coerceIn(0.0, 4.0)
        val credits = currentCredits.coerceAtLeast(0)

        if (current >= target) return 0.0

        if (target > 4.0) return null

        val requiredQualityPoints =
            (target * (credits + plannedCredits)) -
                (current * credits)

        val requiredGpa = requiredQualityPoints / plannedCredits

        return if (requiredGpa in 0.0..4.0) {
            requiredGpa
        } else {
            null
        }
    }
}
