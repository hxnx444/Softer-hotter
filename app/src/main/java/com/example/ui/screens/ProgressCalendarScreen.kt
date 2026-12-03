package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.ChallengeStatsCalculator
import com.example.ui.components.*
import com.example.ui.theme.SoftSpacing
import com.example.ui.theme.journalColors
import com.example.ui.viewmodel.SoftHotterAppData
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun ProgressCalendarScreen(
    data: SoftHotterAppData
) {
    val today = remember { LocalDate.now() }
    var visibleMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDate by remember { mutableStateOf(today) }

    val summary = remember(selectedDate, data) {
        ChallengeStatsCalculator.summarizeDate(
            selectedDate, data.habits, data.habitLogs, data.workoutLogs,
            data.salahLogs, data.selfCareItems, data.selfCareLogs,
            data.studyLogs, data.journalEntries, data.mimiCheckIns
        )
    }

    val monthLabel = visibleMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
    val firstOfMonth = visibleMonth.atDay(1)
    val leadingBlanks = (firstOfMonth.dayOfWeek.value - 1).coerceIn(0, 6)
    val daysInMonth = visibleMonth.lengthOfMonth()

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
                    title = "Progress Calendar",
                    subtitle = "Real daily records—tap any day to inspect full details",
                    scriptAccent = "timeline"
                )
            }

            item {
                JournalCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { visibleMonth = visibleMonth.minusMonths(1) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month")
                        }
                        Text(monthLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        IconButton(
                            onClick = { visibleMonth = visibleMonth.plusMonths(1) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
                        }
                    }
                Spacer(Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { d ->
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))

                val cells = List(leadingBlanks) { null } + (1..daysInMonth).map { visibleMonth.atDay(it) }
                cells.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (i in 0 until 7) {
                            val cellDate = week.getOrNull(i)
                            if (cellDate == null) {
                                Spacer(modifier = Modifier.weight(1f).height(44.dp))
                            } else {
                                val cellSummary = remember(cellDate, data) {
                                    ChallengeStatsCalculator.summarizeDate(
                                        cellDate, data.habits, data.habitLogs, data.workoutLogs,
                                        data.salahLogs, data.selfCareItems, data.selfCareLogs,
                                        data.studyLogs, data.journalEntries, data.mimiCheckIns
                                    )
                                }
                                val isSelected = cellDate == selectedDate
                                val hasActivity = cellSummary.dailyCompletionPercent > 0 ||
                                    cellSummary.journalCount > 0 ||
                                    cellSummary.workoutLogs.isNotEmpty() ||
                                    cellSummary.studyHours > 0.0

                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        hasActivity -> MaterialTheme.journalColors.blushCard
                                        else -> MaterialTheme.colorScheme.surface
                                    },
                                    border = if (cellDate == today && !isSelected) {
                                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
                                    } else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable { selectedDate = cellDate }
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = cellDate.dayOfMonth.toString(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground
                                        )
                                        if (hasActivity) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            BlushCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy")),
                        style = MaterialTheme.typography.titleMedium
                    )
                    SoftBadgePill(label = "${summary.dailyCompletionPercent}% active", tone = SoftBadgeTone.SAGE)
                }
                Spacer(Modifier.height(10.dp))

                Text("• Habits: ${summary.completedHabits.size} completed, ${summary.incompleteHabits.size} open", style = MaterialTheme.typography.bodySmall)
                if (summary.completedHabits.isNotEmpty()) {
                    Text("   Done: ${summary.completedHabits.joinToString { it.title }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("• Salah: ${summary.salahLog?.completedCount() ?: 0}/5 prayers logged", style = MaterialTheme.typography.bodySmall)
                Text("• Workouts: ${if (summary.workoutLogs.isEmpty()) "None logged" else summary.workoutLogs.joinToString { it.routineTitle }}", style = MaterialTheme.typography.bodySmall)
                Text("• Self-Care: ${summary.completedSelfCareCount}/${summary.totalSelfCareTasks} steps done", style = MaterialTheme.typography.bodySmall)
                Text("• Study Hours: ${String.format("%.1f", summary.studyHours)}h ${if (summary.studyTopics.isNotEmpty()) "(${summary.studyTopics.joinToString()})" else ""}", style = MaterialTheme.typography.bodySmall)
                Text("• Journal Entries: ${summary.journalCount}", style = MaterialTheme.typography.bodySmall)
                if (!summary.mood.isNullOrBlank()) {
                    Text("• Mood / Energy: ${summary.mood}${summary.energy?.let { " • $it" } ?: ""}", style = MaterialTheme.typography.bodySmall)
                }
                if (!summary.notes.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text("Notes: ${summary.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
    }
}
