package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.domain.ChallengeStatsCalculator
import com.example.firebase.signOutUser
import com.example.ui.components.*
import com.example.ui.theme.SoftSpacing
import com.example.ui.viewmodel.SoftHotterAppData
import com.example.ui.viewmodel.SoftHotterViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun SettingsScreen(
    data: SoftHotterAppData,
    viewModel: SoftHotterViewModel,
    onSignedOut: () -> Unit,
    accountEmailOverride: String? = null,
    onOpenPrayerSettings: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val accountEmail = remember(accountEmailOverride) {
        accountEmailOverride ?: runCatching { Firebase.auth.currentUser?.email }.getOrNull()
    }

    val profile = data.profile
    var displayName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var bio by remember(profile.bio) { mutableStateOf(profile.bio) }
    var challengeName by remember(profile.challengeName) { mutableStateOf(profile.challengeName) }
    var startDate by remember(profile.challengeStartDate) { mutableStateOf(profile.challengeStartDate) }
    var endDate by remember(profile.challengeEndDate) { mutableStateOf(profile.challengeEndDate) }
    var studyHours by remember(profile.studyHoursPerDay) { mutableStateOf(profile.studyHoursPerDay.toString()) }
    var studyDays by remember(profile.studyDaysPerWeek) { mutableStateOf(profile.studyDaysPerWeek.toString()) }
    var attemptedSave by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }

    val parsedStart = runCatching { LocalDate.parse(startDate.trim()) }.getOrNull()
    val parsedEnd = runCatching { LocalDate.parse(endDate.trim()) }.getOrNull()
    val parsedHours = studyHours.toDoubleOrNull()
    val parsedDays = studyDays.toIntOrNull()

    val startError = if (attemptedSave && parsedStart == null) "Use YYYY-MM-DD" else null
    val endError = when {
        attemptedSave && parsedEnd == null -> "Use YYYY-MM-DD"
        attemptedSave && parsedStart != null && parsedEnd != null && parsedEnd.isBefore(parsedStart) -> "Must be on/after start"
        else -> null
    }
    val hoursError = if (attemptedSave && (parsedHours == null || parsedHours <= 0.0 || parsedHours > 24.0)) "0.1–24" else null
    val daysError = if (attemptedSave && (parsedDays == null || parsedDays !in 1..7)) "1–7" else null
    val nameError = if (attemptedSave && displayName.isBlank()) "Display name is required" else null

    val today = remember { LocalDate.now() }
    val challengeSummary = remember(data, today) {
        ChallengeStatsCalculator.calculateChallengeProgress(
            profile, today, data.habitLogs, data.workoutLogs,
            data.salahLogs, data.selfCareLogs, data.studyLogs, data.journalEntries
        )
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                viewModel.exportBackupJson().onSuccess { json ->
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }.onSuccess {
                        viewModel.showToast("Full JSON backup exported")
                    }.onFailure { err ->
                        viewModel.showToast(err.localizedMessage ?: "Failed writing backup file")
                    }
                }.onFailure { err ->
                    viewModel.showToast(err.localizedMessage ?: "Backup export failed")
                }
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                }.getOrElse { "" }
                if (raw.isBlank()) {
                    viewModel.showToast("Selected file is empty")
                } else {
                    viewModel.restoreBackupJson(raw).onSuccess { count ->
                        viewModel.showToast("Restored $count records from backup")
                    }.onFailure { err ->
                        viewModel.showToast(err.localizedMessage ?: "Restore failed")
                    }
                }
            }
        }
    }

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
                    title = "Profile & Settings",
                    subtitle = "Personalize Soft & Hotter anytime",
                    scriptAccent = "your space"
                )
            }

            // Personal Profile Hero Card
            item {
                BlushCard(modifier = Modifier.testTag("profile_hero_card")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = profile.displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "H",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.displayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            if (!accountEmail.isNullOrBlank()) {
                                Text(
                                    text = accountEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (profile.bio.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = profile.bio,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SoftBadgePill(
                                    label = "Day ${challengeSummary.currentDay}/${challengeSummary.totalDays}",
                                    tone = SoftBadgeTone.SAGE
                                )
                                SoftBadgePill(
                                    label = "${challengeSummary.activeRecordedDays} active days",
                                    tone = SoftBadgeTone.LAVENDER
                                )
                            }
                        }
                    }
                }
            }

            // Profile & Challenge Editor
            item {
                JournalCard {
                    Text("Edit Profile & Challenge Window", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    SoftTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = "Your Name",
                        errorText = nameError
                    )
                    Spacer(Modifier.height(8.dp))
                    SoftTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = "Personal Intention / Bio",
                        singleLine = false
                    )
                    Spacer(Modifier.height(8.dp))
                    SoftTextField(
                        value = challengeName,
                        onValueChange = { challengeName = it },
                        label = "Challenge Title"
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SoftTextField(
                            value = startDate,
                            onValueChange = { startDate = it },
                            label = "Start (YYYY-MM-DD)",
                            errorText = startError,
                            modifier = Modifier.weight(1f)
                        )
                        SoftTextField(
                            value = endDate,
                            onValueChange = { endDate = it },
                            label = "End (YYYY-MM-DD)",
                            errorText = endError,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SoftTextField(
                            value = studyHours,
                            onValueChange = { studyHours = it },
                            label = "Study hrs/day",
                            errorText = hoursError,
                            modifier = Modifier.weight(1f)
                        )
                        SoftTextField(
                            value = studyDays,
                            onValueChange = { studyDays = it.filter(Char::isDigit) },
                            label = "Study days/wk",
                            errorText = daysError,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    SoftPrimaryButton(
                        text = "Save Profile & Challenge",
                        onClick = {
                            attemptedSave = true
                            val validDates = parsedStart != null && parsedEnd != null && !parsedEnd.isBefore(parsedStart)
                            val validStudy = parsedHours != null && parsedHours > 0.0 && parsedHours <= 24.0 &&
                                parsedDays != null && parsedDays in 1..7
                            if (displayName.isNotBlank() && validDates && validStudy) {
                                viewModel.updateProfileAndReschedule(
                                    context,
                                    profile.copy(
                                        displayName = displayName.trim(),
                                        bio = bio.trim(),
                                        challengeName = challengeName.trim().ifBlank { profile.challengeName },
                                        challengeStartDate = startDate.trim(),
                                        challengeEndDate = endDate.trim(),
                                        studyHoursPerDay = parsedHours!!,
                                        studyDaysPerWeek = parsedDays!!
                                    )
                                )
                                attemptedSave = false
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_settings_button")
                    )
                }
            }

            // Theme, Time Format & Mimi Tone & Prayer shortcut
            item {
                JournalCard {
                    Text("Appearance & Preferences", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text("Theme Mode", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("LIGHT" to "Soft Light", "DARK" to "Warm Plum Dark", "SYSTEM" to "System").forEach { (id, label) ->
                            BlushChip(
                                label = label,
                                selected = profile.themeMode == id,
                                onClick = { viewModel.updateProfileAndReschedule(context, profile.copy(themeMode = id)) }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Use 24-Hour Clock", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = profile.use24HourTime,
                            onCheckedChange = {
                                viewModel.updateProfileAndReschedule(context, profile.copy(use24HourTime = it))
                            }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Mimi's Tone", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("GENTLE" to "Soft & Gentle", "FOCUSED" to "Calm & Structured", "WARM" to "Cheerful").forEach { (id, label) ->
                            BlushChip(
                                label = label,
                                selected = profile.mimiTone == id,
                                onClick = { viewModel.updateProfileAndReschedule(context, profile.copy(mimiTone = id)) }
                            )
                        }
                    }
                    if (onOpenPrayerSettings != null) {
                        Spacer(Modifier.height(14.dp))
                        SoftOutlinedButton(
                            text = "Prayer Times & Adhan Settings (${profile.locationName})",
                            icon = Icons.Rounded.NightsStay,
                            onClick = onOpenPrayerSettings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_prayer_shortcut")
                        )
                    }
                }
            }

            // Data Export & Restore
            item {
                JournalCard {
                    Text("Data Ownership & Backup", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Export all habits, journals, prayer logs, weekly plans, AI Studio, and AURA records to a portable JSON file.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { exportLauncher.launch("soft_hotter_backup_${LocalDate.now()}.json") },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("export_json_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export JSON")
                        }
                        OutlinedButton(
                            onClick = { restoreLauncher.launch(arrayOf("application/json")) },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("restore_json_button")
                        ) {
                            Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Restore")
                        }
                    }
                }
            }

            // Account
            item {
                JournalCard {
                    Text("Account & Privacy", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Your journal and records are synced securely under your private Google account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showSignOutConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sign Out")
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showSignOutConfirm) {
        SoftConfirmDialog(
            title = "Sign Out?",
            message = "Your journal entries and progress stay safely stored in your Google account. You can sign back in anytime.",
            confirmLabel = "Sign Out",
            onConfirm = {
                showSignOutConfirm = false
                signOutUser(credentialManager, scope) {
                    onSignedOut()
                }
            },
            onDismiss = { showSignOutConfirm = false }
        )
    }
}
