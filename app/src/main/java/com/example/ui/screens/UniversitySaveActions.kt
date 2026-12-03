package com.example.ui.screens

import com.example.model.UniversityAssessment
import com.example.model.UniversitySemester
import com.example.model.UniversitySubject
import com.example.ui.viewmodel.SoftHotterViewModel

/** Bridges the University screen's create-only actions to the ViewModel's create/update API. */
internal fun SoftHotterViewModel.saveUniversitySemester(semester: UniversitySemester) {
    saveUniversitySemester(existingId = null, semester = semester)
}

internal fun SoftHotterViewModel.saveUniversitySubject(subject: UniversitySubject) {
    saveUniversitySubject(existingId = null, subject = subject)
}

internal fun SoftHotterViewModel.saveUniversityAssessment(assessment: UniversityAssessment) {
    saveUniversityAssessment(existingId = null, assessment = assessment)
}
