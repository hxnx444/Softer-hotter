package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.domain.ChallengeStatsCalculator
import com.example.ui.components.*
import com.example.ui.theme.SoftSpacing
import com.example.ui.theme.journalColors
import com.example.ui.viewmodel.SoftHotterAppData
import java.time.LocalDate

@Composable
fun AchievementsScreen(data: SoftHotterAppData) {
    val today = remember { LocalDate.now() }
    val summary = remember(data, today) {
        ChallengeStatsCalculator.calculateChallengeProgress(
            data.profile, today, data.habitLogs, data.workoutLogs,
            data.salahLogs, data.selfCareLogs, data.studyLogs, data.journalEntries
        )
    }
    val candidates = remember(data, summary) {
        ChallengeStatsCalculator.evaluateAchievements(
            summary, data.habitLogs, data.workoutLogs, data.salahLogs,
            data.libraryItems, data.portfolioProjects, data.auraItems, data.journalEntries
        )
    }
    val unlockedCount = candidates.count { it.unlocked }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SoftSectionHeader(
                    title = "Gentle Milestones",
                    subtitle = "$unlockedCount of ${candidates.size} unlocked • Encouraging, never punitive",
                    scriptAccent = "celebrating effort"
                )
            }

            items(candidates, key = { it.badgeKey }) { badge ->
                val saved = data.achievements.firstOrNull { it.badgeKey == badge.badgeKey }
                JournalCard(
                    containerColor = if (badge.unlocked) {
                        MaterialTheme.journalColors.blushCard.copy(alpha = 0.72f)
                    } else MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (badge.unlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = if (badge.unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(badge.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                SoftBadgePill(
                                    label = badge.category,
                                    tone = if (badge.unlocked) SoftBadgeTone.SAGE else SoftBadgeTone.BLUSH
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(badge.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (badge.unlocked && saved?.unlockedDate?.isNotBlank() == true) {
                                Spacer(Modifier.height(4.dp))
                                Text("Unlocked ${saved.unlockedDate}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
