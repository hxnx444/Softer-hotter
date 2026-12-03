
package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.ChallengeStatsCalculator
import com.example.ui.components.*
import com.example.ui.navigation.Routes
import com.example.ui.theme.SoftSpacing
import com.example.ui.theme.journalColors
import com.example.ui.viewmodel.SoftHotterAppData
import com.example.ui.viewmodel.SoftHotterViewModel
import java.time.LocalDate

@Composable
fun GrowthScreen(
    data: SoftHotterAppData,
    viewModel: SoftHotterViewModel,
    onNavigate: (String) -> Unit
) {
    var selectedSection by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .diaryPixelBackground()
    ) {
        if (selectedSection == null) {
            GrowthHubContent(
                data = data,
                onSelectSection = { selectedSection = it }
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { selectedSection = null }) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowBack,
                        contentDescription = "Back to Growth"
                    )
                }

                Text(
                    text = when (selectedSection) {
                        "university" -> "University"
                        "ai" -> "AI Engineering"
                        "projects" -> "Projects & Career"
                        "reading" -> "Reading"
                        "personal" -> "Personal Growth"
                        else -> "Growth"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            when (selectedSection) {
                "university" -> UniversityScreen(data, viewModel)

                "ai" -> AiStudioScreen(
                    data = data,
                    viewModel = viewModel,
                    onNavigate = onNavigate,
                    initialTab = 0
                )

                "projects" -> AiStudioScreen(
                    data = data,
                    viewModel = viewModel,
                    onNavigate = onNavigate,
                    initialTab = 1
                )

                "reading" -> LibraryScreen(data, viewModel)

                "personal" -> GrowthGoalsTabContent(data, onNavigate)
            }
        }
    }
}

@Composable
private fun GrowthHubContent(
    data: SoftHotterAppData,
    onSelectSection: (String) -> Unit
) {
    val totalStudyHours = data.studyLogs.sumOf { it.hours }
    val completedTopics = data.studyTopics.count { it.completed }
    val totalTopics = data.studyTopics.size

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SoftSectionHeader(
                title = "Your Growth Era",
                subtitle = "Build the future you're working towards.",
                scriptAccent = "little by little",
                pixelTag = "MY JOURNEY"
            )
        }

        item {
            PixelDiaryWindowCard(
                title = "YOUR NEXT CHAPTER",
                icon = { PixelNotebookIcon(size = 18.dp) },
                headerColor = MaterialTheme.journalColors.lavenderContainer,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Text(
                    text = "A little progress every day adds up.",
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "$completedTopics / $totalTopics AI roadmap topics completed",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "${String.format("%.1f", totalStudyHours)} study hours logged",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            GrowthHubCard(
                title = "University",
                subtitle = "Subjects, semester progress, assignments and exams",
                icon = Icons.Rounded.School,
                badge = "ACADEMICS",
                testTag = "growth_university",
                onClick = { onSelectSection("university") }
            )
        }

        item {
            GrowthHubCard(
                title = "AI Engineering",
                subtitle = "Your AI roadmap, learning stages and study sessions",
                icon = Icons.Rounded.Psychology,
                badge = "AI ROADMAP",
                testTag = "growth_ai_engineering",
                onClick = { onSelectSection("ai") }
            )
        }

        item {
            GrowthHubCard(
                title = "Projects & Career",
                subtitle = "Build projects, grow your portfolio and plan your career",
                icon = Icons.Rounded.Terminal,
                badge = "PORTFOLIO",
                testTag = "growth_projects_career",
                onClick = { onSelectSection("projects") }
            )
        }

        item {
            GrowthHubCard(
                title = "Reading",
                subtitle = "Your books, reading list and personal library",
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                badge = "LIBRARY",
                testTag = "growth_reading",
                onClick = { onSelectSection("reading") }
            )
        }

        item {
            GrowthHubCard(
                title = "Personal Growth",
                subtitle = "Goals, challenges, vision board and achievements",
                icon = Icons.Rounded.Favorite,
                badge = "BLOOM",
                testTag = "growth_personal",
                onClick = { onSelectSection("personal") }
            )
        }

        item {
            Spacer(Modifier.height(8.dp))

            Text(
                text = "You're allowed to grow at your own pace. ♡",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun GrowthHubCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badge: String,
    testTag: String,
    onClick: () -> Unit
) {
    JournalCard(
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.journalColors.strawberryContainer,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(25.dp)
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                PixelTagBadge(text = badge)

                Spacer(Modifier.height(4.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Open $title",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun UniversityComingSoonContent() {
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
            PixelDiaryWindowCard(
                title = "YOUR ACADEMIC SPACE",
                icon = { PixelNotebookIcon(size = 18.dp) },
                headerColor = MaterialTheme.journalColors.lavenderContainer,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Text(
                    text = "Your university dashboard is the next thing we're building.",
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "It will be separate from your AI Engineering roadmap, with its own subjects, semester tracking, assignments, exams and academic progress.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            UniversityFeatureCard(
                icon = Icons.Rounded.MenuBook,
                title = "My Subjects",
                subtitle = "Organise courses, topics and lecture progress"
            )
        }

        item {
            UniversityFeatureCard(
                icon = Icons.Rounded.Assignment,
                title = "Assignments & Exams",
                subtitle = "Keep deadlines, tasks and exam dates together"
            )
        }

        item {
            UniversityFeatureCard(
                icon = Icons.Rounded.TrendingUp,
                title = "Semester Progress",
                subtitle = "Track credits, grades and your academic goals"
            )
        }
    }
}

@Composable
private fun UniversityFeatureCard(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    JournalCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.journalColors.strawberryContainer,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            PixelTagBadge(text = "NEXT")
        }
    }
}

@Composable
fun GrowthGoalsTabContent(
    data: SoftHotterAppData,
    onNavigate: (String) -> Unit
) {
    val today = remember { LocalDate.now() }

    val challengeSummary = remember(data, today) {
        ChallengeStatsCalculator.calculateChallengeProgress(
            data.profile,
            today,
            data.habitLogs,
            data.workoutLogs,
            data.salahLogs,
            data.selfCareLogs,
            data.studyLogs,
            data.journalEntries
        )
    }

    val totalStudyHours = data.studyLogs.sumOf { it.hours }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(SoftSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SoftSectionHeader(
                title = "Personal Growth",
                subtitle = "Your goals, dreams and personal milestones",
                scriptAccent = "bloom slowly",
                pixelTag = "MYSELF"
            )
        }

        item {
            PixelDiaryWindowCard(
                title = "75_DAY_CHAPTER.LOG",
                icon = { PixelNotebookIcon(size = 15.dp) },
                headerColor = MaterialTheme.journalColors.lavenderContainer,
                containerColor = MaterialTheme.colorScheme.surface,
                headerEndBadge = {
                    PixelTagBadge(
                        text = "DAY ${challengeSummary.currentDay}/${challengeSummary.totalDays}",
                        showHeart = true
                    )
                },
                onClick = { onNavigate(Routes.CHALLENGE) },
                modifier = Modifier.testTag("growth_challenge_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            challengeSummary.challengeName,
                            style = MaterialTheme.typography.titleLarge
                        )

                        Text(
                            text = "${challengeSummary.activeRecordedDays} active days logged • ${challengeSummary.elapsedProgressPercent}% elapsed",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    PixelBowIcon()
                }

                Spacer(Modifier.height(10.dp))

                PixelProgressBar(
                    progress = challengeSummary.elapsedProgressPercent / 100f
                )
            }
        }

        item {
            GrowthDestinationCard(
                title = "Beyond 75 Reflection",
                subtitle = "Shape your next gentle season when a chapter finishes",
                badgeText = "CHAPTERS",
                icon = Icons.Rounded.Favorite,
                testTag = "growth_beyond_75",
                onClick = { onNavigate(Routes.BEYOND_75) }
            )
        }

        item {
            GrowthDestinationCard(
                title = "Vision Board",
                subtitle = "${data.visionItems.size} dreams, affirmations & visual anchors saved",
                badgeText = "DREAMS",
                icon = Icons.Rounded.Collections,
                testTag = "growth_vision_board",
                onClick = { onNavigate(Routes.VISION_BOARD) }
            )
        }

        item {
            GrowthDestinationCard(
                title = "Career & Milestones",
                subtitle = "${String.format("%.1fh", totalStudyHours)} AI study logged • ${data.achievements.size} milestones unlocked",
                badgeText = "MILESTONES",
                icon = Icons.Rounded.EmojiEvents,
                testTag = "growth_achievements",
                onClick = { onNavigate(Routes.ACHIEVEMENTS) }
            )
        }
    }
}

@Composable
private fun GrowthDestinationCard(
    title: String,
    subtitle: String,
    badgeText: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    JournalCard(
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.journalColors.strawberryContainer,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                PixelTagBadge(text = badgeText)

                Spacer(Modifier.height(4.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}
