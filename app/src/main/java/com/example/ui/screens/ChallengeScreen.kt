package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.ChallengeStatsCalculator
import com.example.ui.components.*
import com.example.ui.navigation.Routes
import com.example.ui.theme.SoftSpacing
import com.example.ui.theme.journalColors
import com.example.ui.viewmodel.SoftHotterAppData
import java.time.LocalDate

@Composable
fun ChallengeScreen(
    data: SoftHotterAppData,
    onNavigate: (String) -> Unit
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

    val activeDatesSet = remember(data) {
        buildSet {
            data.habitLogs.filter { it.completed }.forEach { add(it.date) }
            data.workoutLogs.filter { it.completed }.forEach { add(it.date) }
            data.salahLogs.filter { it.completedCount() > 0 }.forEach { add(it.date) }
            data.selfCareLogs.filter { it.completed }.forEach { add(it.date) }
            data.studyLogs.filter { it.hours > 0.0 }.forEach { add(it.date) }
            data.journalEntries.forEach { add(it.date) }
        }
    }

    val habitDaysCount = data.habitLogs.filter { it.completed }.map { it.date }.distinct().size
    val workoutSessions = data.workoutLogs.count { it.completed }
    val salahLoggedDays = data.salahLogs.count { it.completedCount() > 0 }
    val studyHoursTotal = data.studyLogs.sumOf { it.hours }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .diaryPixelBackground(),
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
                    title = summary.challengeName,
                    subtitle = "${summary.startDate} → ${summary.endDate}",
                    scriptAccent = "your chapter"
                )
            }

            // Hero Progress Card
            item {
                PixelDiaryWindowCard(
                    title = "CHALLENGE_LOG.DAT",
                    icon = { PixelDiaryBookIcon(size = 15.dp) },
                    headerColor = MaterialTheme.journalColors.strawberryContainer,
                    containerColor = MaterialTheme.colorScheme.surface,
                    headerEndBadge = {
                        PixelCounterLabel(text = "${summary.elapsedProgressPercent}%")
                    },
                    modifier = Modifier.testTag("challenge_hero_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentChapter?.title ?: "Soft & Hotter: The Foundation Era",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Day ${summary.currentDay} of ${summary.totalDays}",
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        DelicateBowDecoration()
                    }
                    Spacer(Modifier.height(12.dp))
                    SoftProgressBar(progress = summary.elapsedProgressPercent / 100f, height = 14.dp)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SoftBadgePill(
                            label = "${summary.activeRecordedDays} active days",
                            tone = SoftBadgeTone.SAGE
                        )
                        SoftBadgePill(
                            label = if (summary.isCompletedWindow) "Window complete" else "${summary.daysRemaining} days left",
                            tone = SoftBadgeTone.PEACH
                        )
                        SoftBadgePill(
                            label = "${summary.elapsedProgressPercent}% consistency",
                            tone = SoftBadgeTone.LAVENDER
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Gentle non-punitive tracking: quiet days never erase your progress or reset your journey.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Pillar Summary Grid
            item {
                SoftSectionHeader(title = "Real Journey Stats", subtitle = "Calculated directly from your saved logs")
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ChallengeStatTile("Habit Days", "$habitDaysCount days", Icons.Rounded.CheckCircleOutline, Modifier.weight(1f))
                        ChallengeStatTile("Workouts", "$workoutSessions logged", Icons.Rounded.FitnessCenter, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ChallengeStatTile("Salah Days", "$salahLoggedDays days", Icons.Rounded.NightsStay, Modifier.weight(1f))
                        ChallengeStatTile("Study", String.format("%.1f hrs", studyHoursTotal), Icons.Rounded.Psychology, Modifier.weight(1f))
                    }
                }
            }

            // Day-by-Day Challenge Matrix
            item {
                SoftSectionHeader(
                    title = "Day-by-Day Consistency Map",
                    subtitle = "Filled circles show recorded active days"
                )
                JournalCard {
                    val displayDays = summary.totalDays.coerceAtMost(90)
                    val rows = (1..displayDays).chunked(10)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { rowDays ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowDays.forEach { dayNum ->
                                    val date = summary.startDate.plusDays((dayNum - 1).toLong())
                                    val isActive = date.toString() in activeDatesSet
                                    val isToday = date == today
                                    val isFuture = date.isAfter(today)

                                    Surface(
                                        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                                        color = when {
                                            isActive -> MaterialTheme.colorScheme.primary
                                            isFuture -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                            else -> MaterialTheme.journalColors.blushCard
                                        },
                                        border = if (isToday) BorderStroke(2.dp, MaterialTheme.colorScheme.onBackground) else BorderStroke(0.75.dp, MaterialTheme.journalColors.cottonCandyBorder.copy(alpha = 0.55f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = dayNum.toString(),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                                repeat(10 - rowDays.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // Quick Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SoftOutlinedButton(
                        text = "Progress Calendar",
                        onClick = { onNavigate(Routes.PROGRESS_CALENDAR) },
                        icon = Icons.Rounded.CalendarMonth,
                        modifier = Modifier.weight(1f)
                    )
                    SoftPrimaryButton(
                        text = "Beyond 75",
                        onClick = { onNavigate(Routes.BEYOND_75) },
                        icon = Icons.Rounded.Favorite,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                SoftOutlinedButton(
                    text = "Edit Challenge Dates & Name in Settings",
                    onClick = { onNavigate(Routes.SETTINGS) },
                    icon = Icons.Rounded.Settings,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ChallengeStatTile(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    JournalCard(modifier = modifier, contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(6.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground)
    }
}
