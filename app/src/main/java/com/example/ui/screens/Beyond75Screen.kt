package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.ChallengeStatsCalculator
import com.example.ui.components.*
import com.example.ui.theme.SoftSpacing
import com.example.ui.viewmodel.SoftHotterAppData
import com.example.ui.viewmodel.SoftHotterViewModel
import java.time.LocalDate

@Composable
fun Beyond75Screen(
    data: SoftHotterAppData,
    viewModel: SoftHotterViewModel
) {
    val today = remember { LocalDate.now() }
    val summary = remember(data, today) {
        ChallengeStatsCalculator.calculateChallengeProgress(
            data.profile, today, data.habitLogs, data.workoutLogs,
            data.salahLogs, data.selfCareLogs, data.studyLogs, data.journalEntries
        )
    }
    val currentChapter = data.chapters.firstOrNull { it.id == data.profile.currentChapterId }
        ?: data.chapters.firstOrNull { it.status == "ACTIVE" }

    var qChanged by remember { mutableStateOf("") }
    var qStayed by remember { mutableStateOf("") }
    var qDifficult by remember { mutableStateOf("") }
    var qPermanent by remember { mutableStateOf("") }
    var qNext by remember { mutableStateOf("") }

    var selectedMode by remember { mutableStateOf("SOFT_MAINTENANCE") }
    var nextTitle by remember { mutableStateOf("Soft Maintenance Era") }
    var customDaysStr by remember { mutableStateOf("30") }
    var attempted by remember { mutableStateOf(false) }
    var showConfirmChapter by remember { mutableStateOf(false) }

    val totalWorkouts = data.workoutLogs.count { it.completed }
    val totalPrayers = data.salahLogs.sumOf { it.completedCount() }
    val totalStudyHours = data.studyLogs.sumOf { it.hours }
    val customDays = customDaysStr.toIntOrNull()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(SoftSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SoftSectionHeader(
                    title = "Beyond 75 & Chapters",
                    subtitle = "Real consistency celebration—all historical data stays preserved forever",
                    scriptAccent = "next chapter"
                )
            }

            item {
                BlushCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(currentChapter?.title ?: "Soft & Hotter: The Foundation Era", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Text("Day ${summary.currentDay} of ${summary.totalDays} • ${summary.activeRecordedDays} active days", style = MaterialTheme.typography.bodySmall)
                        }
                        DelicateBowDecoration()
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Workouts", style = MaterialTheme.typography.labelSmall)
                            Text("$totalWorkouts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Prayers", style = MaterialTheme.typography.labelSmall)
                            Text("$totalPrayers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Study", style = MaterialTheme.typography.labelSmall)
                            Text(String.format("%.1fh", totalStudyHours), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Journals", style = MaterialTheme.typography.labelSmall)
                            Text("${data.journalEntries.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                JournalCard {
                    Text("Final Chapter Reflection", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    SoftTextField(value = qChanged, onValueChange = { qChanged = it }, label = "What changed most?", singleLine = false)
                    Spacer(Modifier.height(6.dp))
                    SoftTextField(value = qStayed, onValueChange = { qStayed = it }, label = "What habits stayed?", singleLine = false)
                    Spacer(Modifier.height(6.dp))
                    SoftTextField(value = qDifficult, onValueChange = { qDifficult = it }, label = "What was difficult?", singleLine = false)
                    Spacer(Modifier.height(6.dp))
                    SoftTextField(value = qPermanent, onValueChange = { qPermanent = it }, label = "What should become permanent lifestyle?", singleLine = false)
                    Spacer(Modifier.height(6.dp))
                    SoftTextField(value = qNext, onValueChange = { qNext = it }, label = "What do I want next?", singleLine = false)

                    Spacer(Modifier.height(14.dp))
                    Text("Choose Your Next Chapter", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "SOFT_MAINTENANCE" to "Soft Maintenance",
                            "LEVEL_UP_75" to "Level-Up 75",
                            "NEW_ERA" to "Start a New Era",
                            "CUSTOM" to "Custom Challenge"
                        ).forEach { (id, label) ->
                            BlushChip(
                                label = label,
                                selected = selectedMode == id,
                                onClick = {
                                    selectedMode = id
                                    nextTitle = when (id) {
                                        "SOFT_MAINTENANCE" -> "Soft Maintenance Era"
                                        "LEVEL_UP_75" -> "Level-Up 75 Chapter"
                                        "NEW_ERA" -> "Soft & Hotter: New Era"
                                        else -> "Custom Growth Chapter"
                                    }
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    SoftTextField(
                        value = nextTitle,
                        onValueChange = { nextTitle = it },
                        label = "Next Chapter Title",
                        errorText = if (attempted && nextTitle.isBlank()) "Chapter title is required" else null
                    )
                    if (selectedMode == "LEVEL_UP_75" || selectedMode == "CUSTOM") {
                        Spacer(Modifier.height(6.dp))
                        if (selectedMode == "CUSTOM") {
                            SoftTextField(
                                value = customDaysStr,
                                onValueChange = { customDaysStr = it.filter(Char::isDigit) },
                                label = "Challenge Duration (days)",
                                errorText = if (attempted && (customDays == null || customDays < 1)) "Enter days >= 1" else null
                            )
                        } else {
                            Text("Starts a fresh 75-day challenge window from today.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    SoftPrimaryButton(
                        text = "Archive Current & Start Next Chapter",
                        onClick = {
                            attempted = true
                            val validDays = selectedMode != "CUSTOM" || (customDays != null && customDays >= 1)
                            if (nextTitle.isNotBlank() && validDays) {
                                showConfirmChapter = true
                            }
                        },
                        icon = Icons.Rounded.AutoAwesome,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_next_chapter_button")
                    )
                }
            }

            item {
                SoftSectionHeader(title = "My Chapters Archive", subtitle = "Your ongoing Soft & Hotter timeline")
            }
            items(data.chapters, key = { it.id }) { chapter ->
                JournalCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(chapter.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        SoftBadgePill(
                            label = chapter.status,
                            tone = if (chapter.status == "ACTIVE") SoftBadgeTone.SAGE else SoftBadgeTone.BLUSH
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("${chapter.startDate} -> ${chapter.endDate.ifBlank { "Ongoing" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    if (chapter.summary.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(chapter.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showConfirmChapter) {
        SoftConfirmDialog(
            title = "Start \"${nextTitle.trim()}\"?",
            message = "Your current chapter and all historical habits, workouts, prayers, and journals stay safely archived.",
            confirmLabel = "Begin Chapter",
            isDestructive = false,
            onConfirm = {
                val duration = when (selectedMode) {
                    "LEVEL_UP_75" -> 75
                    "CUSTOM" -> (customDays ?: 30).coerceIn(1, 3650)
                    else -> null
                }
                viewModel.completeCurrentChapterAndStartNext(
                    currentChapter = currentChapter,
                    reflectionAnswers = mapOf(
                        "whatChangedMost" to qChanged,
                        "whatHabitsStayed" to qStayed,
                        "whatWasDifficult" to qDifficult,
                        "permanentLifestyle" to qPermanent,
                        "whatNext" to qNext
                    ),
                    nextChapterTitle = nextTitle,
                    nextChapterType = selectedMode,
                    newChallengeDurationDays = duration
                )
                showConfirmChapter = false
            },
            onDismiss = { showConfirmChapter = false }
        )
    }
}
