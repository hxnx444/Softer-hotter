package com.example.ui.screens

import androidx.compose.foundation.background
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
import com.example.ui.viewmodel.SoftHotterAppData
import com.example.ui.viewmodel.SoftHotterViewModel
import java.time.LocalDate

@Composable
fun AiStudioScreen(
    data: SoftHotterAppData,
    viewModel: SoftHotterViewModel,
    onNavigate: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingTopic by remember { mutableStateOf<StudyTopic?>(null) }
    var showAddTopic by remember { mutableStateOf(false) }
    var showLogSession by remember { mutableStateOf(false) }
    var editingProject by remember { mutableStateOf<PortfolioProject?>(null) }
    var showAddProject by remember { mutableStateOf(false) }
    var editingMilestone by remember { mutableStateOf<CareerMilestone?>(null) }
    var pendingDeleteTopic by remember { mutableStateOf<StudyTopic?>(null) }
    var pendingDeleteProject by remember { mutableStateOf<PortfolioProject?>(null) }

    val totalHours = data.studyLogs.sumOf { it.hours }
    val todayHours = data.studyLogs.filter { it.date == LocalDate.now().toString() }.sumOf { it.hours }
    val completedTopics = data.studyTopics.count { it.completed }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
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
            0 -> {
                val grouped = data.studyTopics.groupBy { it.stageNumber to it.stageTitle }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(SoftSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SoftSectionHeader(
                            title = "AI Studio",
                            subtitle = "Learn -> Build -> Understand -> Improve • ${data.profile.studyHoursPerDay}h/day, ${data.profile.studyDaysPerWeek}d/wk",
                            scriptAccent = "ai engineering",
                            action = {
                                FilledTonalButton(onClick = { showLogSession = true }) {
                                    Text("+ Log Study")
                                }
                            }
                        )
                    }

                    item {
                        BlushCard(
                            onClick = { onNavigate(Routes.AURA_LAB) },
                            modifier = Modifier.testTag("ai_studio_aura_bridge")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("AURA Business Lab", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                    Text("Entrepreneurship, validation & AI workflows (separate from personal money)", style = MaterialTheme.typography.bodySmall)
                                }
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Open AURA Lab", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    item {
                        JournalCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceAround
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Topics Done", style = MaterialTheme.typography.labelSmall)
                                    Text("$completedTopics/${data.studyTopics.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Today", style = MaterialTheme.typography.labelSmall)
                                    Text(String.format("%.1fh", todayHours), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Total Logged", style = MaterialTheme.typography.labelSmall)
                                    Text(String.format("%.1fh", totalHours), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            SoftOutlinedButton(
                                text = "Add Custom Study Topic",
                                onClick = { showAddTopic = true },
                                icon = Icons.Rounded.Add,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    grouped.toSortedMap(compareBy { it.first }).forEach { (stagePair, topics) ->
                        item(key = "stage_${stagePair.first}") {
                            Text(
                                text = stagePair.second.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(topics, key = { it.id }) { topic ->
                            JournalCard(onClick = { editingTopic = topic }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    SoftCheckCircle(
                                        checked = topic.completed,
                                        onToggle = {
                                            viewModel.saveStudyTopic(topic.id, topic.copy(completed = !topic.completed))
                                        }
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(topic.title, style = MaterialTheme.typography.titleSmall)
                                        if (topic.subtopics.isNotBlank()) {
                                            Text(topic.subtopics, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf("LEARN", "BUILD", "UNDERSTAND", "IMPROVE").forEach { phase ->
                                                BlushChip(
                                                    label = phase,
                                                    selected = topic.phase == phase,
                                                    onClick = {
                                                        viewModel.saveStudyTopic(topic.id, topic.copy(phase = phase))
                                                    }
                                                )
                                            }
                                        }
                                    }
                                    IconButton(onClick = { editingTopic = topic }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit topic")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                val stages = listOf("IDEA", "RESEARCH", "PLANNING", "DEVELOPMENT", "TESTING", "DEPLOYMENT", "COMPLETED")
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
                                Button(onClick = { showAddProject = true }) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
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
                        items(data.portfolioProjects, key = { it.id }) { proj ->
                            JournalCard(onClick = { editingProject = proj }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(proj.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    SoftBadgePill(
                                        label = proj.stage,
                                        tone = if (proj.stage == "COMPLETED") SoftBadgeTone.SAGE else SoftBadgeTone.LAVENDER
                                    )
                                }
                                if (proj.description.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(proj.description, style = MaterialTheme.typography.bodySmall)
                                }
                                if (proj.technologies.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text("Tech: ${proj.technologies}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    stages.forEach { st ->
                                        BlushChip(
                                            label = st,
                                            selected = proj.stage == st,
                                            onClick = { viewModel.savePortfolioProject(proj.id, proj.copy(stage = st)) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(SoftSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SoftSectionHeader(title = "Career Timeline (2026–2028+)", subtitle = "Tap any milestone to edit or check off")
                    }
                    items(data.careerMilestones, key = { it.id }) { m ->
                        JournalCard(onClick = { editingMilestone = m }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SoftCheckCircle(
                                    checked = m.completed,
                                    onToggle = { viewModel.saveCareerMilestone(m.id, m.copy(completed = !m.completed)) }
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(m.timeframe, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(m.title, style = MaterialTheme.typography.titleMedium)
                                    if (m.details.isNotBlank()) {
                                        Text(m.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        SoftSectionHeader(
                            title = "Study Logs",
                            subtitle = "Total: ${String.format("%.1f", totalHours)} hours",
                            action = { TextButton(onClick = { showLogSession = true }) { Text("+ Log") } }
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
                        items(data.studyLogs, key = { it.id }) { log ->
                            JournalCard {
                                Text("${log.date} • ${log.hours}h — ${log.topicTitle}", style = MaterialTheme.typography.titleSmall)
                                if (log.notes.isNotBlank()) {
                                    Text(log.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLogSession) {
        var topicTitle by remember { mutableStateOf(data.studyTopics.firstOrNull { !it.completed }?.title ?: "Python") }
        var hoursStr by remember { mutableStateOf(data.profile.studyHoursPerDay.toString()) }
        var notes by remember { mutableStateOf("") }
        var attempted by remember { mutableStateOf(false) }
        val parsedHours = hoursStr.toDoubleOrNull()

        AlertDialog(
            onDismissRequest = { showLogSession = false },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Log Study Session", style = MaterialTheme.typography.headlineMedium) },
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
                        errorText = if (attempted && topicTitle.isBlank()) "Topic is required" else null
                    )
                    SoftTextField(
                        value = hoursStr,
                        onValueChange = { hoursStr = it },
                        label = "Hours",
                        errorText = if (attempted && (parsedHours == null || parsedHours <= 0.0 || parsedHours > 24.0)) "Enter hours between 0.1 and 24" else null
                    )
                    SoftTextField(value = notes, onValueChange = { notes = it }, label = "Key takeaway / progress", singleLine = false)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        attempted = true
                        if (topicTitle.isNotBlank() && parsedHours != null && parsedHours > 0.0 && parsedHours <= 24.0) {
                            viewModel.logStudySession(LocalDate.now(), topicTitle, parsedHours, notes)
                            showLogSession = false
                        }
                    }
                ) { Text("Log") }
            },
            dismissButton = { TextButton(onClick = { showLogSession = false }) { Text("Cancel") } }
        )
    }

    if (showAddTopic || editingTopic != null) {
        val t = editingTopic
        var stageNum by remember(t) { mutableStateOf((t?.stageNumber ?: 1).toString()) }
        var stageTitle by remember(t) { mutableStateOf(t?.stageTitle ?: "Stage 1: Foundations") }
        var title by remember(t) { mutableStateOf(t?.title ?: "") }
        var attempted by remember(t) { mutableStateOf(false) }
        var subtopics by remember(t) { mutableStateOf(t?.subtopics ?: "") }
        var resource by remember(t) { mutableStateOf(t?.courseOrResource ?: "") }
        var deadline by remember(t) { mutableStateOf(t?.deadline ?: "") }
        var notes by remember(t) { mutableStateOf(t?.notes ?: "") }

        AlertDialog(
            onDismissRequest = { showAddTopic = false; editingTopic = null },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(if (t == null) "Add Study Topic" else "Edit Study Topic", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SoftTextField(value = stageNum, onValueChange = { stageNum = it.filter(Char::isDigit) }, label = "Stage Number (1-6)")
                    SoftTextField(value = stageTitle, onValueChange = { stageTitle = it }, label = "Stage Name")
                    SoftTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = "Topic Title",
                        errorText = if (attempted && title.isBlank()) "Topic title is required" else null
                    )
                    SoftTextField(value = subtopics, onValueChange = { subtopics = it }, label = "Subtopics", singleLine = false)
                    SoftTextField(value = resource, onValueChange = { resource = it }, label = "Course / Resource")
                    SoftTextField(value = deadline, onValueChange = { deadline = it }, label = "Deadline")
                    SoftTextField(value = notes, onValueChange = { notes = it }, label = "Notes", singleLine = false)
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (t != null) {
                        TextButton(
                            onClick = { pendingDeleteTopic = t },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) { Text("Delete") }
                    }
                    Button(
                        onClick = {
                            attempted = true
                            if (title.isNotBlank()) {
                                viewModel.saveStudyTopic(
                                    t?.id,
                                    StudyTopic(
                                        stageNumber = stageNum.toIntOrNull() ?: 1,
                                        stageTitle = stageTitle.ifBlank { "Stage 1: Foundations" },
                                        title = title,
                                        subtopics = subtopics,
                                        courseOrResource = resource,
                                        phase = t?.phase ?: "LEARN",
                                        hoursLogged = t?.hoursLogged ?: 0.0,
                                        deadline = deadline,
                                        notes = notes,
                                        completed = t?.completed ?: false,
                                        sortOrder = t?.sortOrder ?: data.studyTopics.size
                                    )
                                )
                                showAddTopic = false
                                editingTopic = null
                            }
                        }
                    ) { Text("Save") }
                }
            },
            dismissButton = { TextButton(onClick = { showAddTopic = false; editingTopic = null }) { Text("Cancel") } }
        )
    }

    if (showAddProject || editingProject != null) {
        val p = editingProject
        var name by remember(p) { mutableStateOf(p?.name ?: "") }
        var attempted by remember(p) { mutableStateOf(false) }
        var desc by remember(p) { mutableStateOf(p?.description ?: "") }
        var tech by remember(p) { mutableStateOf(p?.technologies ?: "") }
        var skills by remember(p) { mutableStateOf(p?.skills ?: "") }
        var github by remember(p) { mutableStateOf(p?.githubLink ?: "") }
        var demo by remember(p) { mutableStateOf(p?.demoLink ?: "") }
        var notes by remember(p) { mutableStateOf(p?.notes ?: "") }

        AlertDialog(
            onDismissRequest = { showAddProject = false; editingProject = null },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(if (p == null) "New Portfolio Project" else "Edit Project", style = MaterialTheme.typography.headlineMedium) },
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
                        errorText = if (attempted && name.isBlank()) "Project name is required" else null
                    )
                    SoftTextField(value = desc, onValueChange = { desc = it }, label = "Description", singleLine = false)
                    SoftTextField(value = tech, onValueChange = { tech = it }, label = "Technologies (Python, PyTorch, LLM...)")
                    SoftTextField(value = skills, onValueChange = { skills = it }, label = "Skills Practiced")
                    SoftTextField(value = github, onValueChange = { github = it }, label = "GitHub Link")
                    SoftTextField(value = demo, onValueChange = { demo = it }, label = "Demo / Docs Link")
                    SoftTextField(value = notes, onValueChange = { notes = it }, label = "Milestones & Notes", singleLine = false)
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (p != null) {
                        TextButton(
                            onClick = { pendingDeleteProject = p },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) { Text("Delete") }
                    }
                    Button(
                        onClick = {
                            attempted = true
                            if (name.isNotBlank()) {
                                viewModel.savePortfolioProject(
                                    p?.id,
                                    PortfolioProject(
                                        name = name, description = desc, technologies = tech, skills = skills,
                                        stage = p?.stage ?: "IDEA", githubLink = github, demoLink = demo, notes = notes
                                    )
                                )
                                showAddProject = false
                                editingProject = null
                            }
                        }
                    ) { Text("Save") }
                }
            },
            dismissButton = { TextButton(onClick = { showAddProject = false; editingProject = null }) { Text("Cancel") } }
        )
    }

    if (editingMilestone != null) {
        val m = editingMilestone!!
        var timeframe by remember(m) { mutableStateOf(m.timeframe) }
        var title by remember(m) { mutableStateOf(m.title) }
        var details by remember(m) { mutableStateOf(m.details) }
        AlertDialog(
            onDismissRequest = { editingMilestone = null },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Edit Career Milestone", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SoftTextField(value = timeframe, onValueChange = { timeframe = it }, label = "Timeframe")
                    SoftTextField(value = title, onValueChange = { title = it }, label = "Title")
                    SoftTextField(value = details, onValueChange = { details = it }, label = "Details", singleLine = false)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveCareerMilestone(m.id, m.copy(timeframe = timeframe, title = title, details = details))
                    editingMilestone = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingMilestone = null }) { Text("Cancel") } }
        )
    }

    if (pendingDeleteTopic != null) {
        val t = pendingDeleteTopic!!
        SoftConfirmDialog(
            title = "Delete Study Topic?",
            message = "Remove \"${t.title}\" from your roadmap?",
            onConfirm = {
                viewModel.deleteStudyTopic(t.id)
                pendingDeleteTopic = null
                editingTopic = null
            },
            onDismiss = { pendingDeleteTopic = null }
        )
    }

    if (pendingDeleteProject != null) {
        val p = pendingDeleteProject!!
        SoftConfirmDialog(
            title = "Delete Portfolio Project?",
            message = "Remove \"${p.name}\" from AI Studio?",
            onConfirm = {
                viewModel.deletePortfolioProject(p.id)
                pendingDeleteProject = null
                editingProject = null
            },
            onDismiss = { pendingDeleteProject = null }
        )
    }
}
