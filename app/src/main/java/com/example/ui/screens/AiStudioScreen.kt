package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CareerMilestone
import com.example.model.PortfolioProject
import com.example.model.StudyTopic
import com.example.ui.components.*
import com.example.ui.navigation.Routes
import com.example.ui.theme.SoftSpacing
import com.example.ui.theme.journalColors
import com.example.ui.viewmodel.SoftHotterAppData
import com.example.ui.viewmodel.SoftHotterViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

@Composable
fun AiStudioScreen(
    data: SoftHotterAppData,
    viewModel: SoftHotterViewModel,
    onNavigate: (String) -> Unit,
    initialTab: Int = 0
) {
    var selectedTab by remember {
        mutableIntStateOf(initialTab.coerceIn(0, 2))
    }

    var editingTopic by remember { mutableStateOf<StudyTopic?>(null) }
    var showAddTopic by remember { mutableStateOf(false) }
    var showLogSession by remember { mutableStateOf(false) }

    var editingProject by remember { mutableStateOf<PortfolioProject?>(null) }
    var showAddProject by remember { mutableStateOf(false) }

    var editingMilestone by remember { mutableStateOf<CareerMilestone?>(null) }

    var pendingDeleteTopic by remember { mutableStateOf<StudyTopic?>(null) }
    var pendingDeleteProject by remember { mutableStateOf<PortfolioProject?>(null) }

    val totalHours = data.studyLogs.sumOf { it.hours }

    val todayHours = data.studyLogs
        .filter { it.date == LocalDate.now().toString() }
        .sumOf { it.hours }

    val completedTopics = data.studyTopics.count { it.completed }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .diaryPixelBackground()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SoftSpacing.lg, vertical = 8.dp)
        ) {
            SoftSegmentedTabs(
                tabs = listOf("Roadmap", "Projects", "Career & Logs"),
                selectedIndex = selectedTab,
                onSelectTab = { selectedTab = it },
                testTagPrefix = "ai_studio_tab"
            )
        }

        when (selectedTab) {

            // -------------------------------------------------
            // ROADMAP
            // -------------------------------------------------

            0 -> {
                val topics = data.studyTopics.sortedWith(
                    compareBy<StudyTopic> { it.stageNumber }
                        .thenBy { it.sortOrder }
                )

                val grouped = topics.groupBy {
                    it.stageNumber to it.stageTitle
                }

                val totalTopics = topics.size

                val roadmapProgress = if (totalTopics > 0) {
                    completedTopics.toFloat() / totalTopics
                } else {
                    0f
                }

                val nextTopic = topics.firstOrNull { !it.completed }

                val today = LocalDate.now()

                val weekStart = today.with(
                    TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)
                )

                val weekEnd = weekStart.plusDays(6)

                val weeklyHours = data.studyLogs
                    .filter { log ->
                        runCatching {
                            val date = LocalDate.parse(log.date)
                            !date.isBefore(weekStart) &&
                                !date.isAfter(weekEnd)
                        }.getOrDefault(false)
                    }
                    .sumOf { it.hours }

                val weeklyTarget = (
                    data.profile.studyHoursPerDay *
                        data.profile.studyDaysPerWeek
                    ).toDouble()

                val weeklyProgress = if (weeklyTarget > 0) {
                    (weeklyHours / weeklyTarget).toFloat()
                        .coerceIn(0f, 1f)
                } else {
                    0f
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(SoftSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {

                    // HEADER

                    item {
                        SoftSectionHeader(
                            title = "AI Engineering",
                            subtitle = "Learn -> Build -> Understand -> Improve",
                            scriptAccent = "your learning journey",
                            pixelTag = "CAREER QUEST",
                            action = {
                                FilledTonalButton(
                                    onClick = { showLogSession = true }
                                ) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = null
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Log Study")
                                }
                            }
                        )

                        Spacer(Modifier.height(4.dp))

                        Text(
                            "${data.profile.studyHoursPerDay}h/day • " +
                                "${data.profile.studyDaysPerWeek} days/week",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // OVERALL PROGRESS

                    item {
                        PixelDiaryWindowCard(
                            title = "YOUR ROADMAP PROGRESS",
                            icon = {
                                PixelNotebookIcon(size = 18.dp)
                            },
                            headerColor = com.example.ui.theme.PixelLavender.copy(
                                alpha = 0.72f
                            ),
                            containerColor = MaterialTheme.colorScheme.surface,
                            headerEndBadge = {
                                PixelCounterLabel(
                                    text = "${(roadmapProgress * 100).toInt()}%"
                                )
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceAround
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    PixelMicroLabel("TOPICS DONE")
                                    Spacer(Modifier.height(4.dp))
                                    PixelCounterLabel(
                                        "$completedTopics/$totalTopics"
                                    )
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    PixelMicroLabel("TODAY")
                                    Spacer(Modifier.height(4.dp))
                                    PixelCounterLabel(
                                        String.format("%.1fh", todayHours)
                                    )
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    PixelMicroLabel("TOTAL HOURS")
                                    Spacer(Modifier.height(4.dp))
                                    PixelCounterLabel(
                                        String.format("%.1fh", totalHours)
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            PixelProgressBar(
                                progress = roadmapProgress,
                                height = 13.dp,
                                segments = 12
                            )
                        }
                    }

                    // WEEKLY STUDY PROGRESS

                    item {
                        PixelDiaryWindowCard(
                            title = "THIS WEEK",
                            icon = {
                                PixelNotebookIcon(size = 18.dp)
                            },
                            headerColor = MaterialTheme.journalColors.strawberryContainer,
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        "${String.format("%.1f", weeklyHours)} hours",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold
                                    )

                                    Text(
                                        "of ${String.format("%.1f", weeklyTarget)} planned hours",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Text(
                                    "${(weeklyProgress * 100).toInt()}%",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Spacer(Modifier.height(10.dp))

                            PixelProgressBar(
                                progress = weeklyProgress,
                                height = 12.dp,
                                segments = 10
                            )

                            Spacer(Modifier.height(8.dp))

                            Text(
                                "Week of ${weekStart.dayOfMonth}/${weekStart.monthValue}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // NEXT LEARNING TOPIC

                    item {
                        if (nextTopic != null) {
                            PixelDiaryWindowCard(
                                title = "YOUR NEXT STEP",
                                icon = {
                                    PixelNotebookIcon(size = 18.dp)
                                },
                                headerColor = com.example.ui.theme.PixelLavender.copy(
                                    alpha = 0.72f
                                ),
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                Text(
                                    nextTopic.stageTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                Spacer(Modifier.height(5.dp))

                                Text(
                                    nextTopic.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )

                                if (nextTopic.subtopics.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))

                                    Text(
                                        nextTopic.subtopics,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Spacer(Modifier.height(10.dp))

                                BlushChip(
                                    label = nextTopic.phase,
                                    selected = true,
                                    onClick = {
                                        editingTopic = nextTopic
                                    }
                                )

                                Spacer(Modifier.height(8.dp))

                                SoftOutlinedButton(
                                    text = "Open Topic",
                                    onClick = {
                                        editingTopic = nextTopic
                                    },
                                    icon = Icons.Rounded.ArrowForward,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        } else {
                            JournalCard {
                                Text(
                                    "You've completed your roadmap! ♡",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )

                                Spacer(Modifier.height(4.dp))

                                Text(
                                    "You can add new topics whenever you're ready.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    // ADD TOPIC

                    item {
                        SoftOutlinedButton(
                            text = "Add Custom Study Topic",
                            onClick = { showAddTopic = true },
                            icon = Icons.Rounded.Add,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // LEARNING STAGES HEADER

                    item {
                        SoftSectionHeader(
                            title = "Your Learning Path",
                            subtitle = "Build your skills one stage at a time",
                            scriptAccent = "from foundations to AI engineering"
                        )
                    }

                    // LEARNING STAGES

                    grouped.toSortedMap(
                        compareBy { it.first }
                    ).forEach { (stagePair, stageTopics) ->

                        val stageCompleted = stageTopics.count {
                            it.completed
                        }

                        val stageProgress = if (stageTopics.isNotEmpty()) {
                            stageCompleted.toFloat() / stageTopics.size
                        } else {
                            0f
                        }

                        item(key = "stage_${stagePair.first}") {
                            PixelDiaryWindowCard(
                                title = "STAGE ${stagePair.first}",
                                icon = {
                                    PixelNotebookIcon(size = 15.dp)
                                },
                                headerColor = com.example.ui.theme.PixelLavender.copy(
                                    alpha = 0.72f
                                ),
                                containerColor = MaterialTheme.colorScheme.surface,
                                headerEndBadge = {
                                    PixelCounterLabel(
                                        "${(stageProgress * 100).toInt()}%"
                                    )
                                }
                            ) {
                                Text(
                                    stagePair.second,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )

                                Spacer(Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "$stageCompleted/${stageTopics.size} completed",
                                        style = MaterialTheme.typography.bodySmall
                                    )

                                    Text(
                                        "${(stageProgress * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Spacer(Modifier.height(8.dp))

                                PixelProgressBar(
                                    progress = stageProgress,
                                    height = 10.dp,
                                    segments = 10
                                )

                                Spacer(Modifier.height(10.dp))

                                stageTopics.forEach { topic ->

                                    HorizontalDivider(
                                        color = MaterialTheme.journalColors.hairlineBorder.copy(
                                            alpha = 0.5f
                                        )
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                editingTopic = topic
                                            }
                                            .padding(vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        SoftCheckCircle(
                                            checked = topic.completed,
                                            onToggle = {
                                                viewModel.saveStudyTopic(
                                                    topic.id,
                                                    topic.copy(
                                                        completed = !topic.completed
                                                    )
                                                )
                                            }
                                        )

                                        Spacer(Modifier.width(10.dp))

                                        Column(
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                topic.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )

                                            if (topic.subtopics.isNotBlank()) {
                                                Spacer(Modifier.height(3.dp))

                                                Text(
                                                    topic.subtopics,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }

                                            Spacer(Modifier.height(6.dp))

                                            Row(
                                                modifier = Modifier.horizontalScroll(
                                                    rememberScrollState()
                                                ),
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                listOf(
                                                    "LEARN",
                                                    "BUILD",
                                                    "UNDERSTAND",
                                                    "IMPROVE"
                                                ).forEach { phase ->

                                                    BlushChip(
                                                        label = phase,
                                                        selected = topic.phase == phase,
                                                        onClick = {
                                                            viewModel.saveStudyTopic(
                                                                topic.id,
                                                                topic.copy(phase = phase)
                                                            )
                                                        }
                                                    )
                                                }
                                            }
                                        }

                                        IconButton(
                                            onClick = {
                                                editingTopic = topic
                                            }
                                        ) {
                                            Icon(
                                                Icons.Rounded.Edit,
                                                contentDescription = "Edit topic"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // AURA BUSINESS LAB

                    item {
                        BlushCard(
                            onClick = {
                                onNavigate(Routes.AURA_LAB)
                            },
                            modifier = Modifier.testTag("ai_studio_aura_bridge")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )

                                Spacer(Modifier.width(12.dp))

                                Column(
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        "AURA Business Lab",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )

                                    Text(
                                        "Apply your AI skills to real business experiments.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }

                                Icon(
                                    Icons.Rounded.ChevronRight,
                                    contentDescription = "Open AURA Lab",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // -------------------------------------------------
            // PORTFOLIO PROJECTS
            // -------------------------------------------------

            1 -> {
                val stages = listOf(
                    "IDEA",
                    "RESEARCH",
                    "PLANNING",
                    "DEVELOPMENT",
                    "TESTING",
                    "DEPLOYMENT",
                    "COMPLETED"
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(SoftSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SoftSectionHeader(
                            title = "Portfolio Projects",
                            subtitle = "7-stage workflow from Idea to Completed",
                            action = {
                                Button(
                                    onClick = { showAddProject = true }
                                ) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )

                                    Spacer(Modifier.width(4.dp))
                                    Text("Project")
                                }
                            }
                        )
                    }

                    if (data.portfolioProjects.isEmpty()) {
                        item {
                            SoftEmptyState(
                                icon = Icons.Rounded.Code,
                                title = "No AI portfolio projects yet",
                                message = "Document your ML, LLM, or AI Agent builds with GitHub links, skills, and 7-stage progress.",
                                actionLabel = "Add Project",
                                onAction = { showAddProject = true }
                            )
                        }
                    } else {
                        items(
                            data.portfolioProjects,
                            key = { it.id }
                        ) { proj ->

                            JournalCard(
                                onClick = { editingProject = proj }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        proj.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.weight(1f)
                                    )

                                    SoftBadgePill(
                                        label = proj.stage,
                                        tone = if (proj.stage == "COMPLETED") {
                                            SoftBadgeTone.SAGE
                                        } else {
                                            SoftBadgeTone.LAVENDER
                                        }
                                    )
                                }

                                if (proj.description.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        proj.description,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }

                                if (proj.technologies.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        "Tech: ${proj.technologies}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Spacer(Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.horizontalScroll(
                                        rememberScrollState()
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    stages.forEach { stage ->
                                        BlushChip(
                                            label = stage,
                                            selected = proj.stage == stage,
                                            onClick = {
                                                viewModel.savePortfolioProject(
                                                    proj.id,
                                                    proj.copy(stage = stage)
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // -------------------------------------------------
            // CAREER & STUDY LOGS
            // -------------------------------------------------

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(SoftSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SoftSectionHeader(
                            title = "Career Timeline",
                            subtitle = "2026–2028+ • Your long-term milestones"
                        )
                    }

                    items(
                        data.careerMilestones,
                        key = { it.id }
                    ) { milestone ->

                        JournalCard(
                            onClick = {
                                editingMilestone = milestone
                            }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SoftCheckCircle(
                                    checked = milestone.completed,
                                    onToggle = {
                                        viewModel.saveCareerMilestone(
                                            milestone.id,
                                            milestone.copy(
                                                completed = !milestone.completed
                                            )
                                        )
                                    }
                                )

                                Spacer(Modifier.width(8.dp))

                                Column(
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        milestone.timeframe,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )

                                    Text(
                                        milestone.title,
                                        style = MaterialTheme.typography.titleMedium
                                    )

                                    if (milestone.details.isNotBlank()) {
                                        Text(
                                            milestone.details,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SoftSectionHeader(
                            title = "Study Logs",
                            subtitle = "Total: ${String.format("%.1f", totalHours)} hours",
                            action = {
                                TextButton(
                                    onClick = { showLogSession = true }
                                ) {
                                    Text("+ Log")
                                }
                            }
                        )
                    }

                    if (data.studyLogs.isEmpty()) {
                        item {
                            SoftEmptyState(
                                icon = Icons.Rounded.Schedule,
                                title = "No study sessions logged yet",
                                message = "Log your first focused AI study session whenever you complete one.",
                                actionLabel = "Log Session",
                                onAction = { showLogSession = true }
                            )
                        }
                    } else {
                        items(
                            data.studyLogs,
                            key = { it.id }
                        ) { log ->

                            JournalCard {
                                Text(
                                    "${log.date} • ${log.hours}h — ${log.topicTitle}",
                                    style = MaterialTheme.typography.titleSmall
                                )

                                if (log.notes.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))

                                    Text(
                                        log.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // -------------------------------------------------
    // LOG STUDY SESSION DIALOG
    // -------------------------------------------------

    if (showLogSession) {
        var topicTitle by remember {
            mutableStateOf(
                data.studyTopics.firstOrNull { !it.completed }?.title
                    ?: "Python"
            )
        }

        var hoursStr by remember {
            mutableStateOf(data.profile.studyHoursPerDay.toString())
        }

        var notes by remember { mutableStateOf("") }
        var attempted by remember { mutableStateOf(false) }

        val parsedHours = hoursStr.toDoubleOrNull()

        AlertDialog(
            onDismissRequest = {
                showLogSession = false
            },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    "Log Study Session",
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SoftTextField(
                        value = topicTitle,
                        onValueChange = { topicTitle = it },
                        label = "Topic studied",
                        errorText = if (
                            attempted && topicTitle.isBlank()
                        ) "Topic is required" else null
                    )

                    SoftTextField(
                        value = hoursStr,
                        onValueChange = { hoursStr = it },
                        label = "Hours",
                        errorText = if (
                            attempted &&
                            (
                                parsedHours == null ||
                                    parsedHours <= 0.0 ||
                                    parsedHours > 24.0
                                )
                        ) "Enter hours between 0.1 and 24" else null
                    )

                    SoftTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = "Key takeaway / progress",
                        singleLine = false
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        attempted = true

                        if (
                            topicTitle.isNotBlank() &&
                            parsedHours != null &&
                            parsedHours > 0.0 &&
                            parsedHours <= 24.0
                        ) {
                            viewModel.logStudySession(
                                LocalDate.now(),
                                topicTitle,
                                parsedHours,
                                notes
                            )

                            showLogSession = false
                        }
                    }
                ) {
                    Text("Log")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLogSession = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // -------------------------------------------------
    // ADD / EDIT STUDY TOPIC
    // -------------------------------------------------

    if (showAddTopic || editingTopic != null) {
        val topic = editingTopic

        var stageNum by remember(topic) {
            mutableStateOf((topic?.stageNumber ?: 1).toString())
        }

        var stageTitle by remember(topic) {
            mutableStateOf(topic?.stageTitle ?: "Stage 1: Foundations")
        }

        var title by remember(topic) {
            mutableStateOf(topic?.title ?: "")
        }

        var attempted by remember(topic) {
            mutableStateOf(false)
        }

        var subtopics by remember(topic) {
            mutableStateOf(topic?.subtopics ?: "")
        }

        var resource by remember(topic) {
            mutableStateOf(topic?.courseOrResource ?: "")
        }

        var deadline by remember(topic) {
            mutableStateOf(topic?.deadline ?: "")
        }

        var notes by remember(topic) {
            mutableStateOf(topic?.notes ?: "")
        }

        AlertDialog(
            onDismissRequest = {
                showAddTopic = false
                editingTopic = null
            },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    if (topic == null) "Add Study Topic" else "Edit Study Topic",
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SoftTextField(
                        value = stageNum,
                        onValueChange = {
                            stageNum = it.filter(Char::isDigit)
                        },
                        label = "Stage Number (1-6)"
                    )

                    SoftTextField(
                        value = stageTitle,
                        onValueChange = { stageTitle = it },
                        label = "Stage Name"
                    )

                    SoftTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = "Topic Title",
                        errorText = if (
                            attempted && title.isBlank()
                        ) "Topic title is required" else null
                    )

                    SoftTextField(
                        value = subtopics,
                        onValueChange = { subtopics = it },
                        label = "Subtopics",
                        singleLine = false
                    )

                    SoftTextField(
                        value = resource,
                        onValueChange = { resource = it },
                        label = "Course / Resource"
                    )

                    SoftTextField(
                        value = deadline,
                        onValueChange = { deadline = it },
                        label = "Deadline"
                    )

                    SoftTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = "Notes",
                        singleLine = false
                    )
                }
            },
            confirmButton = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (topic != null) {
                        TextButton(
                            onClick = {
                                pendingDeleteTopic = topic
                            },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Text("Delete")
                        }
                    }

                    Button(
                        onClick = {
                            attempted = true

                            if (title.isNotBlank()) {
                                viewModel.saveStudyTopic(
                                    topic?.id,
                                    StudyTopic(
                                        stageNumber = stageNum.toIntOrNull()
                                            ?.coerceIn(1, 6) ?: 1,
                                        stageTitle = stageTitle.ifBlank {
                                            "Stage 1: Foundations"
                                        },
                                        title = title,
                                        subtopics = subtopics,
                                        courseOrResource = resource,
                                        phase = topic?.phase ?: "LEARN",
                                        hoursLogged = topic?.hoursLogged ?: 0.0,
                                        deadline = deadline,
                                        notes = notes,
                                        completed = topic?.completed ?: false,
                                        sortOrder = topic?.sortOrder
                                            ?: data.studyTopics.size
                                    )
                                )

                                showAddTopic = false
                                editingTopic = null
                            }
                        }
                    ) {
                        Text("Save")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAddTopic = false
                        editingTopic = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // -------------------------------------------------
    // ADD / EDIT PORTFOLIO PROJECT
    // -------------------------------------------------

    if (showAddProject || editingProject != null) {
        val project = editingProject

        var name by remember(project) {
            mutableStateOf(project?.name ?: "")
        }

        var attempted by remember(project) {
            mutableStateOf(false)
        }

        var desc by remember(project) {
            mutableStateOf(project?.description ?: "")
        }

        var tech by remember(project) {
            mutableStateOf(project?.technologies ?: "")
        }

        var skills by remember(project) {
            mutableStateOf(project?.skills ?: "")
        }

        var github by remember(project) {
            mutableStateOf(project?.githubLink ?: "")
        }

        var demo by remember(project) {
            mutableStateOf(project?.demoLink ?: "")
        }

        var notes by remember(project) {
            mutableStateOf(project?.notes ?: "")
        }

        AlertDialog(
            onDismissRequest = {
                showAddProject = false
                editingProject = null
            },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    if (project == null) "New Portfolio Project" else "Edit Project",
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SoftTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = "Project Name",
                        errorText = if (
                            attempted && name.isBlank()
                        ) "Project name is required" else null
                    )

                    SoftTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = "Description",
                        singleLine = false
                    )

                    SoftTextField(
                        value = tech,
                        onValueChange = { tech = it },
                        label = "Technologies (Python, PyTorch, LLM...)"
                    )

                    SoftTextField(
                        value = skills,
                        onValueChange = { skills = it },
                        label = "Skills Practiced"
                    )

                    SoftTextField(
                        value = github,
                        onValueChange = { github = it },
                        label = "GitHub Link"
                    )

                    SoftTextField(
                        value = demo,
                        onValueChange = { demo = it },
                        label = "Demo / Docs Link"
                    )

                    SoftTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = "Milestones & Notes",
                        singleLine = false
                    )
                }
            },
            confirmButton = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (project != null) {
                        TextButton(
                            onClick = {
                                pendingDeleteProject = project
                            },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Text("Delete")
                        }
                    }

                    Button(
                        onClick = {
                            attempted = true

                            if (name.isNotBlank()) {
                                viewModel.savePortfolioProject(
                                    project?.id,
                                    PortfolioProject(
                                        name = name,
                                        description = desc,
                                        technologies = tech,
                                        skills = skills,
                                        stage = project?.stage ?: "IDEA",
                                        githubLink = github,
                                        demoLink = demo,
                                        notes = notes
                                    )
                                )

                                showAddProject = false
                                editingProject = null
                            }
                        }
                    ) {
                        Text("Save")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAddProject = false
                        editingProject = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // -------------------------------------------------
    // EDIT CAREER MILESTONE
    // -------------------------------------------------

    if (editingMilestone != null) {
        val milestone = editingMilestone!!

        var timeframe by remember(milestone) {
            mutableStateOf(milestone.timeframe)
        }

        var title by remember(milestone) {
            mutableStateOf(milestone.title)
        }

        var details by remember(milestone) {
            mutableStateOf(milestone.details)
        }

        AlertDialog(
            onDismissRequest = {
                editingMilestone = null
            },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    "Edit Career Milestone",
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SoftTextField(
                        value = timeframe,
                        onValueChange = { timeframe = it },
                        label = "Timeframe"
                    )

                    SoftTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = "Title"
                    )

                    SoftTextField(
                        value = details,
                        onValueChange = { details = it },
                        label = "Details",
                        singleLine = false
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveCareerMilestone(
                            milestone.id,
                            milestone.copy(
                                timeframe = timeframe,
                                title = title,
                                details = details
                            )
                        )

                        editingMilestone = null
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingMilestone = null }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // -------------------------------------------------
    // DELETE STUDY TOPIC CONFIRMATION
    // -------------------------------------------------

    if (pendingDeleteTopic != null) {
        val topic = pendingDeleteTopic!!

        SoftConfirmDialog(
            title = "Delete Study Topic?",
            message = "Remove \"${topic.title}\" from your roadmap?",
            onConfirm = {
                viewModel.deleteStudyTopic(topic.id)
                pendingDeleteTopic = null
                editingTopic = null
            },
            onDismiss = {
                pendingDeleteTopic = null
            }
        )
    }

    // -------------------------------------------------
    // DELETE PROJECT CONFIRMATION
    // -------------------------------------------------

    if (pendingDeleteProject != null) {
        val project = pendingDeleteProject!!

        SoftConfirmDialog(
            title = "Delete Portfolio Project?",
            message = "Remove \"${project.name}\" from AI Studio?",
            onConfirm = {
                viewModel.deletePortfolioProject(project.id)
                pendingDeleteProject = null
                editingProject = null
            },
            onDismiss = {
                pendingDeleteProject = null
            }
        )
    }
}
