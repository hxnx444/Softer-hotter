package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.style.TextOverflow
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
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SoftSpacing.lg, vertical = 10.dp)
        ) {
            SoftSegmentedTabs(
                tabs = listOf("Study & Uni", "Goals", "Reading", "Journal & More"),
                selectedIndex = selectedTab,
                onSelectTab = { selectedTab = it },
                testTagPrefix = "growth_tab"
            )
        }

        when (selectedTab) {
            0 -> AiStudioScreen(data, viewModel, onNavigate)
            1 -> GrowthGoalsTabContent(data, onNavigate)
            2 -> LibraryScreen(data, viewModel)
            else -> MoreSpacesContent(onNavigate)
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
            data.profile, today, data.habitLogs, data.workoutLogs,
            data.salahLogs, data.selfCareLogs, data.studyLogs, data.journalEntries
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
                title = "Personal Growth & Dreams",
                subtitle = "Your 75-day era, vision board, study path & AURA ideas",
                scriptAccent = "bloom slowly"
            )
        }

        item {
            BlushCard(
                onClick = { onNavigate(Routes.CHALLENGE) },
                modifier = Modifier.testTag("growth_challenge_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        PixelTagBadge(
                            text = "DAY ${challengeSummary.currentDay}/${challengeSummary.totalDays}",
                            showHeart = true
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(challengeSummary.challengeName, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "${challengeSummary.activeRecordedDays} active days logged • ${challengeSummary.elapsedProgressPercent}% elapsed",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    PixelBowIcon()
                }
                Spacer(Modifier.height(10.dp))
                PixelProgressBar(progress = challengeSummary.elapsedProgressPercent / 100f)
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
                title = "AURA Business Lab",
                subtitle = "${data.auraItems.size} business hypotheses, experiments & roadmaps",
                badgeText = "AURA LAB",
                icon = Icons.Rounded.Storefront,
                testTag = "growth_aura_lab",
                onClick = { onNavigate(Routes.AURA_LAB) }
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
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                PixelTagBadge(text = badgeText)
                Spacer(Modifier.height(4.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun MoreSpacesContent(
    onNavigate: (String) -> Unit
) {
    val featuredDiarySpaces = listOf(
        Triple("Personal Journal", "Daily reflections, gratitude & brain dumps", Routes.JOURNAL to Icons.Rounded.Book),
        Triple("Weekly Planner", "Mon–Sun cute grid & weekly priorities", Routes.PLANNER to Icons.Rounded.CalendarViewWeek),
        Triple("Consistency Calendar", "Review every logged day across your month", Routes.PROGRESS_CALENDAR to Icons.Rounded.CalendarMonth)
    )

    val extraSpaces = listOf(
        Triple("Weekly Reset", Icons.Rounded.AutoFixHigh, Routes.WEEKLY_RESET),
        Triple("Quick Capture", Icons.Rounded.Bolt, Routes.QUICK_CAPTURE),
        Triple("Money Tracker", Icons.Rounded.Savings, Routes.MONEY),
        Triple("Personal Library", Icons.AutoMirrored.Rounded.MenuBook, Routes.LIBRARY),
        Triple("75-Day Challenge", Icons.Rounded.AutoAwesome, Routes.CHALLENGE),
        Triple("Profile & Backup", Icons.Rounded.Settings, Routes.SETTINGS)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(SoftSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SoftSectionHeader(
                title = "Journal & Diary Spaces",
                subtitle = "Your personal notebook pages, weekly spreads & life tools",
                scriptAccent = "pink diary"
            )
        }

        featuredDiarySpaces.forEach { (title, subtitle, routeIcon) ->
            val (route, icon) = routeIcon
            item(key = "featured_$route") {
                BlushCard(
                    onClick = { onNavigate(route) },
                    modifier = Modifier.testTag("more_space_$route")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        item {
            DiaryDivider()
            Text(
                text = "MORE SPACES",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                extraSpaces.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { (label, icon, route) ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.journalColors.cottonCandyBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 52.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onNavigate(route) }
                                    .testTag("more_space_$route")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
