package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.QuranProgress
import com.example.ui.components.*
import com.example.ui.theme.SoftSpacing
import com.example.ui.viewmodel.SoftHotterAppData
import com.example.ui.viewmodel.SoftHotterViewModel
import java.time.LocalDate

@Composable
fun FaithScreen(
    data: SoftHotterAppData,
    viewModel: SoftHotterViewModel
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .diaryPixelBackground()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SoftSpacing.lg, vertical = 10.dp)
        ) {
            SoftSegmentedTabs(
                tabs = listOf("Prayers", "Quran", "Azkar", "Settings"),
                selectedIndex = selectedTab,
                onSelectTab = { selectedTab = it },
                testTagPrefix = "faith_tab"
            )
        }

        when (selectedTab) {
            0 -> SalahPrayersTabContent(data, viewModel)
            1 -> QuranTabContent(
                quranProgress = data.quranProgress,
                onLogPages = { delta -> viewModel.logQuranPages(data.quranProgress, delta) },
                onSaveProgress = { updated -> viewModel.saveQuranProgress(updated) }
            )
            2 -> SalahAzkarTabContent(data, viewModel)
            else -> SalahSettingsTabContent(data, viewModel)
        }
    }
}

@Composable
fun QuranTabContent(
    quranProgress: QuranProgress,
    onLogPages: (Int) -> Unit,
    onSaveProgress: (QuranProgress) -> Unit
) {
    val todayStr = remember { LocalDate.now().toString() }
    val pagesToday = quranProgress.effectivePagesToday(todayStr)
    val goal = quranProgress.dailyPagesGoal.coerceAtLeast(1)
    val progressRatio = (pagesToday.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
    var showEditor by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(SoftSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SoftSectionHeader(
                title = "Daily Quran",
                subtitle = "Gentle daily pages & your saved mushaf bookmark",
                scriptAccent = "heart anchor",
                pixelTag = "FAITH"
            )
        }

        item {
            PixelDiaryWindowCard(
                title = "QURAN_LOG.DAT",
                icon = { PixelCrescentIcon(size = 15.dp) },
                headerColor = com.example.ui.theme.PixelBabyBlue.copy(alpha = 0.72f),
                containerColor = MaterialTheme.colorScheme.surface,
                headerEndBadge = {
                    PixelTagBadge(
                        text = if (pagesToday >= goal) "GOAL MET" else "$pagesToday/$goal PAGES TODAY",
                        showHeart = true
                    )
                },
                modifier = Modifier.testTag("quran_hero_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$pagesToday of $goal pages today",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${quranProgress.totalPagesRead} total pages • ${quranProgress.completedDaysCount} goal days",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    PixelBowIcon()
                }
                Spacer(Modifier.height(12.dp))
                PixelProgressBar(progress = progressRatio, height = 15.dp, segments = 10)
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { onLogPages(1) },
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("quran_add_1_page")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("1p", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = { onLogPages(2) },
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("quran_add_2_pages")
                    ) {
                        Text("+2p", maxLines = 1)
                    }
                    Button(
                        onClick = { onLogPages(5) },
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("quran_add_5_pages")
                    ) {
                        Text("+5p", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onLogPages(-1) },
                        enabled = pagesToday > 0,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("quran_minus_1_page")
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Subtract 1 page", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        item {
            JournalCard(
                dottedBorder = true,
                modifier = Modifier.testTag("quran_bookmark_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text("Current Bookmark", style = MaterialTheme.typography.titleMedium)
                    }
                    IconButton(
                        onClick = { showEditor = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("quran_edit_bookmark_button")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Quran goal and bookmark")
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Surah ${quranProgress.currentSurah} • Ayah ${quranProgress.currentAyah}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SoftBadgePill(label = "Juz ${quranProgress.currentJuz}", tone = SoftBadgeTone.LAVENDER)
                    SoftBadgePill(label = "Daily Goal: $goal pages", tone = SoftBadgeTone.BLUSH)
                }
                if (quranProgress.notes.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = quranProgress.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(10.dp))
                SoftOutlinedButton(
                    text = "Update Surah, Ayah & Goal",
                    onClick = { showEditor = true },
                    icon = Icons.Rounded.Edit,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showEditor) {
        QuranEditorDialog(
            initial = quranProgress,
            onDismiss = { showEditor = false },
            onSave = { updated ->
                onSaveProgress(updated)
                showEditor = false
            }
        )
    }
}

@Composable
fun QuranEditorDialog(
    initial: QuranProgress,
    onDismiss: () -> Unit,
    onSave: (QuranProgress) -> Unit
) {
    var surah by remember(initial) { mutableStateOf(initial.currentSurah) }
    var ayahStr by remember(initial) { mutableStateOf(initial.currentAyah.toString()) }
    var juzStr by remember(initial) { mutableStateOf(initial.currentJuz.toString()) }
    var goalStr by remember(initial) { mutableStateOf(initial.dailyPagesGoal.toString()) }
    var notes by remember(initial) { mutableStateOf(initial.notes) }
    var attempted by remember { mutableStateOf(false) }

    val ayahVal = ayahStr.toIntOrNull()
    val juzVal = juzStr.toIntOrNull()
    val goalVal = goalStr.toIntOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Quran Bookmark & Goal", style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SoftTextField(
                    value = surah,
                    onValueChange = { surah = it },
                    label = "Current Surah",
                    errorText = if (attempted && surah.isBlank()) "Surah name is required" else null
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SoftTextField(
                        value = ayahStr,
                        onValueChange = { ayahStr = it.filter(Char::isDigit) },
                        label = "Ayah (1–300)",
                        errorText = if (attempted && (ayahVal == null || ayahVal !in 1..300)) "1–300" else null,
                        modifier = Modifier.weight(1f)
                    )
                    SoftTextField(
                        value = juzStr,
                        onValueChange = { juzStr = it.filter(Char::isDigit) },
                        label = "Juz (1–30)",
                        errorText = if (attempted && (juzVal == null || juzVal !in 1..30)) "1–30" else null,
                        modifier = Modifier.weight(1f)
                    )
                }
                SoftTextField(
                    value = goalStr,
                    onValueChange = { goalStr = it.filter(Char::isDigit) },
                    label = "Daily pages goal",
                    errorText = if (attempted && (goalVal == null || goalVal !in 1..100)) "1–100" else null
                )
                SoftTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Reflections or tafsir notes",
                    singleLine = false,
                    minLines = 2
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    attempted = true
                    if (surah.isNotBlank() && ayahVal in 1..300 && juzVal in 1..30 && goalVal in 1..100) {
                        onSave(
                            initial.copy(
                                currentSurah = surah.trim(),
                                currentAyah = ayahVal!!,
                                currentJuz = juzVal!!,
                                dailyPagesGoal = goalVal!!,
                                notes = notes.trim()
                            )
                        )
                    }
                },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("quran_editor_save")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}
