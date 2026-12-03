package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.UniversityGpaCalculator
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.journalColors
import com.example.ui.viewmodel.SoftHotterAppData
import com.example.ui.viewmodel.SoftHotterViewModel
import java.util.UUID

private enum class UniversityTab(val label: String) {
    OVERVIEW("Overview"),
    SEMESTERS("Semesters"),
    SUBJECTS("Subjects"),
    ASSESSMENTS("Assessments")
}

@Composable
fun UniversityScreen(
    data: SoftHotterAppData,
    viewModel: SoftHotterViewModel
) {
    var selectedTab by remember { mutableStateOf(UniversityTab.OVERVIEW) }

    val profile = data.universityProfile

    val selectedSemester = data.universitySemesters.firstOrNull {
        it.status == "CURRENT"
    }

    val summary = remember(
        profile,
        data.universitySemesters,
        data.universitySubjects,
        selectedSemester
    ) {
        UniversityGpaCalculator.calculate(
            profile = profile,
            semesters = data.universitySemesters,
            subjects = data.universitySubjects,
            semesterId = selectedSemester?.id
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .diaryPixelBackground()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SoftSectionHeader(
                    title = "My University",
                    subtitle = "Your academic life, organised in one place.",
                    scriptAccent = "one semester at a time",
                    pixelTag = "ACADEMIC HQ"
                )
            }

            item {
                UniversityTabSelector(
                    selected = selectedTab,
                    onSelect = { selectedTab = it }
                )
            }

            when (selectedTab) {
                UniversityTab.OVERVIEW -> {
                    item {
                        UniversityCgpaCard(
                            cgpa = summary.projectedCgpa,
                            target = summary.targetCgpa,
                            credits = summary.totalCredits,
                            targetReached = summary.targetReached
                        )
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            UniversityStatCard(
                                title = "BASELINE",
                                value = String.format("%.2f", profile.baselineCgpa),
                                subtitle = "${profile.baselineCreditHours} credits",
                                modifier = Modifier.weight(1f)
                            )

                            UniversityStatCard(
                                title = "SEMESTER GPA",
                                value = summary.semesterGpa?.let {
                                    String.format("%.2f", it)
                                } ?: "--",
                                subtitle = "${summary.semesterCredits} completed credits",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        UniversityStatCard(
                            title = "YOUR TARGET",
                            value = String.format("%.2f", profile.targetCgpa),
                            subtitle = "Out of 4.00",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        PixelDiaryWindowCard(
                            title = "ACADEMIC PROFILE",
                            icon = { PixelNotebookIcon(size = 18.dp) },
                            headerColor = MaterialTheme.journalColors.lavenderContainer,
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            UniversityInfoRow("University", profile.university)
                            UniversityInfoRow("Faculty", profile.faculty)
                            UniversityInfoRow("Major", profile.major)
                            UniversityInfoRow("Minor", profile.minor)
                            UniversityInfoRow(
                                "Specialisation goal",
                                profile.specializationGoal
                            )
                            UniversityInfoRow(
                                "Expected graduation",
                                profile.expectedGraduationYear.toString()
                            )
                        }
                    }

                    item {
                        PixelDiaryWindowCard(
                            title = "NEXT SEMESTER",
                            icon = { PixelNotebookIcon(size = 18.dp) },
                            headerColor = MaterialTheme.journalColors.strawberryContainer,
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                "${profile.plannedSemesterCreditHours} planned credit hours",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(Modifier.height(6.dp))

                            Text(
                                "Your current CGPA baseline is kept separate from newly completed subjects.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    item {
                        UniversityQuickActions(
                            onSemesters = { selectedTab = UniversityTab.SEMESTERS },
                            onSubjects = { selectedTab = UniversityTab.SUBJECTS },
                            onAssessments = { selectedTab = UniversityTab.ASSESSMENTS }
                        )
                    }
                }

                UniversityTab.SEMESTERS -> {
                    item {
                        UniversitySectionHeading(
                            title = "My Semesters",
                            subtitle = "Keep every academic chapter organised."
                        )
                    }

                    item {
                        var showDialog by remember { mutableStateOf(false) }

                        Button(
                            onClick = { showDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Add, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Add semester")
                        }

                        if (showDialog) {
                            AddSemesterDialog(
                                onDismiss = { showDialog = false },
                                onSave = {
                                    viewModel.saveUniversitySemester(it)
                                    showDialog = false
                                }
                            )
                        }
                    }

                    if (data.universitySemesters.isEmpty()) {
                        item {
                            UniversityEmptyCard(
                                title = "No semesters yet",
                                subtitle = "Add your current semester to get started."
                            )
                        }
                    }

                    items(
                        data.universitySemesters,
                        key = { it.id }
                    ) { semester ->
                        UniversitySemesterCard(
                            semester = semester,
                            subjectCount = data.universitySubjects.count {
                                it.semesterId == semester.id
                            },
                            onDelete = {
                                viewModel.deleteUniversitySemester(semester.id)
                            }
                        )
                    }
                }

                UniversityTab.SUBJECTS -> {
                    item {
                        UniversitySectionHeading(
                            title = "My Subjects",
                            subtitle = "Courses, credit hours and grades."
                        )
                    }

                    item {
                        var showDialog by remember { mutableStateOf(false) }

                        Button(
                            onClick = { showDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = data.universitySemesters.isNotEmpty()
                        ) {
                            Icon(Icons.Rounded.Add, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Add subject")
                        }

                        if (showDialog) {
                            AddSubjectDialog(
                                semesters = data.universitySemesters,
                                onDismiss = { showDialog = false },
                                onSave = {
                                    viewModel.saveUniversitySubject(it)
                                    showDialog = false
                                }
                            )
                        }
                    }

                    if (data.universitySubjects.isEmpty()) {
                        item {
                            UniversityEmptyCard(
                                title = "No subjects yet",
                                subtitle = "Add a semester first, then add its subjects."
                            )
                        }
                    }

                    items(
                        data.universitySubjects,
                        key = { it.id }
                    ) { subject ->
                        UniversitySubjectCard(
                            subject = subject,
                            onDelete = {
                                viewModel.deleteUniversitySubject(subject.id)
                            }
                        )
                    }
                }

                UniversityTab.ASSESSMENTS -> {
                    item {
                        UniversitySectionHeading(
                            title = "Assignments & Exams",
                            subtitle = "Keep track of deadlines and results."
                        )
                    }

                    item {
                        var showDialog by remember { mutableStateOf(false) }

                        Button(
                            onClick = { showDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = data.universitySubjects.isNotEmpty()
                        ) {
                            Icon(Icons.Rounded.Add, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Add assessment")
                        }

                        if (showDialog) {
                            AddAssessmentDialog(
                                subjects = data.universitySubjects,
                                onDismiss = { showDialog = false },
                                onSave = {
                                    viewModel.saveUniversityAssessment(it)
                                    showDialog = false
                                }
                            )
                        }
                    }

                    if (data.universityAssessments.isEmpty()) {
                        item {
                            UniversityEmptyCard(
                                title = "Nothing scheduled",
                                subtitle = "Your assignments, quizzes and exams will appear here."
                            )
                        }
                    }

                    items(
                        data.universityAssessments,
                        key = { it.id }
                    ) { assessment ->
                        UniversityAssessmentCard(
                            assessment = assessment,
                            onDelete = {
                                viewModel.deleteUniversityAssessment(assessment.id)
                            }
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(12.dp))
                Text(
                    "Little by little, the grades add up. ♡",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun UniversityTabSelector(
    selected: UniversityTab,
    onSelect: (UniversityTab) -> Unit
) {
    ScrollableTabRow(
        selectedTabIndex = UniversityTab.entries.indexOf(selected),
        edgePadding = 0.dp
    ) {
        UniversityTab.entries.forEach { tab ->
            Tab(
                selected = selected == tab,
                onClick = { onSelect(tab) },
                text = { Text(tab.label) }
            )
        }
    }
}

@Composable
private fun UniversityCgpaCard(
    cgpa: Double,
    target: Double,
    credits: Int,
    targetReached: Boolean
) {
    PixelDiaryWindowCard(
        title = "CUMULATIVE GPA",
        icon = { PixelNotebookIcon(size = 18.dp) },
        headerColor = MaterialTheme.journalColors.lavenderContainer,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Text(
            String.format("%.2f", cgpa),
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            "Out of 4.00",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(14.dp))

        PixelProgressBar(
            progress = (cgpa / 4.0).toFloat().coerceIn(0f, 1f)
        )

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Target: ${String.format("%.2f", target)}")
            Text("$credits credits")
        }

        if (targetReached) {
            Text(
                "Target reached! ♡",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun UniversityStatCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    JournalCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            PixelTagBadge(text = title)
            Text(
                value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun UniversityInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(value, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun UniversityQuickActions(
    onSemesters: () -> Unit,
    onSubjects: () -> Unit,
    onAssessments: () -> Unit
) {
    PixelDiaryWindowCard(
        title = "QUICK ACCESS",
        icon = { PixelNotebookIcon(size = 18.dp) },
        headerColor = MaterialTheme.journalColors.strawberryContainer,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        OutlinedButton(onClick = onSemesters, modifier = Modifier.fillMaxWidth()) {
            Text("My semesters")
        }
        OutlinedButton(onClick = onSubjects, modifier = Modifier.fillMaxWidth()) {
            Text("My subjects")
        }
        OutlinedButton(onClick = onAssessments, modifier = Modifier.fillMaxWidth()) {
            Text("Assignments & exams")
        }
    }
}

@Composable
private fun UniversitySectionHeading(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun UniversityEmptyCard(title: String, subtitle: String) {
    JournalCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Rounded.Spa, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
            Spacer(Modifier.height(8.dp))
            Text(title, fontWeight = FontWeight.Bold)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun UniversitySemesterCard(
    semester: UniversitySemester,
    subjectCount: Int,
    onDelete: () -> Unit
) {
    JournalCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(semester.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(semester.academicYear, style = MaterialTheme.typography.bodySmall)
                Text("$subjectCount subjects • ${semester.status}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, "Delete semester")
            }
        }
    }
}

@Composable
private fun UniversitySubjectCard(
    subject: UniversitySubject,
    onDelete: () -> Unit
) {
    JournalCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(subject.name, fontWeight = FontWeight.Bold)
                Text(
                    "${subject.courseCode.ifBlank { "No course code" }} • ${subject.creditHours} credits",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    if (subject.status == "COMPLETED" && subject.gradePoints >= 0)
                        "Grade: ${subject.gradeLetter} (${subject.gradePoints})"
                    else subject.status.replace("_", " "),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, "Delete subject")
            }
        }
    }
}

@Composable
private fun UniversityAssessmentCard(
    assessment: UniversityAssessment,
    onDelete: () -> Unit
) {
    JournalCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(assessment.title, fontWeight = FontWeight.Bold)
                Text(
                    "${assessment.type} • ${assessment.dueDate.ifBlank { "No date" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (assessment.earnedPoints >= 0) {
                    Text("${assessment.earnedPoints} / ${assessment.totalPoints} points")
                } else {
                    Text(if (assessment.completed) "Completed" else "Not completed")
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, "Delete assessment")
            }
        }
    }
}

@Composable
private fun AddSemesterDialog(
    onDismiss: () -> Unit,
    onSave: (UniversitySemester) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("CURRENT") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New semester") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Semester name") }, singleLine = true)
                OutlinedTextField(year, { year = it }, label = { Text("Academic year") }, singleLine = true)
                Text("Status")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("CURRENT", "UPCOMING", "COMPLETED").forEach {
                        FilterChip(
                            selected = status == it,
                            onClick = { status = it },
                            label = { Text(it.lowercase().replaceFirstChar(Char::uppercase)) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        UniversitySemester(
                            id = UUID.randomUUID().toString(),
                            name = name.trim(),
                            academicYear = year.trim(),
                            status = status
                        )
                    )
                },
                enabled = name.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddSubjectDialog(
    semesters: List<UniversitySemester>,
    onDismiss: () -> Unit,
    onSave: (UniversitySubject) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var credits by remember { mutableStateOf("3") }
    var semesterId by remember { mutableStateOf(semesters.firstOrNull()?.id.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New subject") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Subject name") }, singleLine = true)
                OutlinedTextField(code, { code = it }, label = { Text("Course code") }, singleLine = true)
                OutlinedTextField(credits, { credits = it.filter(Char::isDigit).take(2) }, label = { Text("Credit hours") }, singleLine = true)
                Text("Semester")
                semesters.forEach { semester ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = semesterId == semester.id,
                            onClick = { semesterId = semester.id }
                        )
                        Text(semester.name)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        UniversitySubject(
                            id = UUID.randomUUID().toString(),
                            semesterId = semesterId,
                            name = name.trim(),
                            courseCode = code.trim(),
                            creditHours = credits.toIntOrNull()?.coerceIn(1, 30) ?: 3
                        )
                    )
                },
                enabled = name.isNotBlank() && semesterId.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddAssessmentDialog(
    subjects: List<UniversitySubject>,
    onDismiss: () -> Unit,
    onSave: (UniversityAssessment) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf("") }
    var subjectId by remember { mutableStateOf(subjects.firstOrNull()?.id.orEmpty()) }
    var type by remember { mutableStateOf("ASSIGNMENT") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New assessment") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true)
                OutlinedTextField(dueDate, { dueDate = it }, label = { Text("Due date (YYYY-MM-DD)") }, singleLine = true)
                Text("Type")
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("ASSIGNMENT", "QUIZ", "MIDTERM", "FINAL").forEach {
                        FilterChip(
                            selected = type == it,
                            onClick = { type = it },
                            label = { Text(it.lowercase().replaceFirstChar(Char::uppercase)) }
                        )
                    }
                }
                Text("Subject")
                subjects.forEach { subject ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = subjectId == subject.id,
                            onClick = { subjectId = subject.id }
                        )
                        Text(subject.name)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        UniversityAssessment(
                            id = UUID.randomUUID().toString(),
                            subjectId = subjectId,
                            title = title.trim(),
                            type = type,
                            dueDate = dueDate.trim()
                        )
                    )
                },
                enabled = title.isNotBlank() && subjectId.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
