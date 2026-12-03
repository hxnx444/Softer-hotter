package com.example

import com.example.domain.UniversityGpaCalculator
import com.example.model.UniversityProfile
import com.example.model.UniversitySemester
import com.example.model.UniversitySubject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UniversityGpaCalculatorTest {
    @Test
    fun `keeps reported baseline and adds only completed post-baseline credits`() {
        val profile = UniversityProfile(
            baselineCgpa = 3.14,
            baselineCreditHours = 68,
            targetCgpa = 3.33,
            plannedSemesterCreditHours = 19
        )
        val subjects = listOf(
            UniversitySubject(semesterId = "current", creditHours = 3, gradePoints = 4.0, status = "COMPLETED"),
            UniversitySubject(semesterId = "current", creditHours = 2, gradePoints = 2.0, status = "COMPLETED"),
            UniversitySubject(semesterId = "current", creditHours = 4, gradePoints = 4.0, status = "IN_PROGRESS"),
            UniversitySubject(semesterId = "past", creditHours = 3, gradePoints = 4.0, status = "WITHDRAWN")
        )

        val summary = UniversityGpaCalculator.calculate(
            profile = profile,
            semesters = listOf(UniversitySemester(id = "current", status = "CURRENT")),
            subjects = subjects,
            semesterId = "current"
        )

        assertEquals(3.14, summary.baselineCgpa, 0.0001)
        assertEquals(68, summary.baselineCredits)
        assertEquals(5, summary.semesterCredits)
        assertEquals(3.2, summary.semesterGpa!!, 0.0001)
        assertEquals(73, summary.totalCredits)
        assertEquals((3.14 * 68 + 4.0 * 3 + 2.0 * 2) / 73, summary.projectedCgpa, 0.0001)
        assertEquals(19, summary.remainingCredits)
        assertFalse(summary.targetReached)
    }

    @Test
    fun `returns baseline alone and no semester GPA when no new grades exist`() {
        val profile = UniversityProfile(
            baselineCgpa = 3.14,
            baselineCreditHours = 68,
            targetCgpa = 3.33
        )

        val summary = UniversityGpaCalculator.calculate(
            profile = profile,
            semesters = emptyList(),
            subjects = listOf(
                UniversitySubject(semesterId = "current", status = "IN_PROGRESS", gradePoints = -1.0)
            ),
            semesterId = "current"
        )

        assertEquals(3.14, summary.projectedCgpa, 0.0001)
        assertEquals(68, summary.totalCredits)
        assertEquals(0, summary.semesterCredits)
        assertNull(summary.semesterGpa)
        assertFalse(summary.targetReached)
    }

    @Test
    fun `next-credit estimate respects the 4 point scale and current target`() {
        assertEquals(
            4.0,
            UniversityGpaCalculator.requiredGpaForNextCredits(
                currentCgpa = 3.14,
                currentCredits = 68,
                targetCgpa = 3.33,
                plannedCredits = 19
            )!!,
            0.0001
        )
        assertTrue(
            UniversityGpaCalculator.requiredGpaForNextCredits(
                currentCgpa = 3.14,
                currentCredits = 68,
                targetCgpa = 3.33,
                plannedCredits = 1
            ) == null
        )
        assertEquals(
            0.0,
            UniversityGpaCalculator.requiredGpaForNextCredits(
                currentCgpa = 3.5,
                currentCredits = 68,
                targetCgpa = 3.33,
                plannedCredits = 19
            )!!,
            0.0
        )
    }
}
