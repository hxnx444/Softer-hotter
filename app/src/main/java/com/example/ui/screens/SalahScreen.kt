package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.*
import com.example.notifications.ADHAN_AUDIO_OPTIONS
import com.example.notifications.AdhanAudioPlayer
import com.example.notifications.SalahAlarmScheduler
import com.example.ui.components.*
import com.example.ui.theme.SoftSpacing
import com.example.ui.theme.journalColors
import com.example.ui.viewmodel.SoftHotterAppData
import com.example.ui.viewmodel.SoftHotterViewModel
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZonedDateTime

@Composable
fun SalahScreen(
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
                tabs = listOf("Prayers", "Azkar", "Adhan & City"),
                selectedIndex = selectedTab,
                onSelectTab = { selectedTab = it },
                testTagPrefix = "salah_tab"
            )
        }

        when (selectedTab) {
            0 -> SalahPrayersTabContent(data, viewModel)
            1 -> SalahAzkarTabContent(data, viewModel)
            else -> SalahSettingsTabContent(data, viewModel)
        }
    }
}

@Composable
fun SalahPrayersTabContent(
    data: SoftHotterAppData,
    viewModel: SoftHotterViewModel
) {
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    val todayStr = today.toString()

    var nowZoned by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowZoned = ZonedDateTime.now()
            delay(1000L)
        }
    }

    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasNotifPermission = granted
        if (granted) {
            viewModel.updateProfileAndReschedule(context, data.profile, "Adhan notifications enabled")
        }
    }

    val method = PrayerCalcMethod.fromId(data.profile.calcMethod)
    val hanafi = data.profile.asrMethod == "HANAFI"
    val todayTimes = remember(today, data.profile) {
        PrayerTimeCalculator.calculate(
            today, data.profile.latitude, data.profile.longitude, data.profile.timezoneOffsetHours,
            method, hanafi, data.profile.fajrOffsetMin, data.profile.dhuhrOffsetMin,
            data.profile.asrOffsetMin, data.profile.maghribOffsetMin, data.profile.ishaOffsetMin
        )
    }
    val tomorrowTimes = remember(today, data.profile) {
        PrayerTimeCalculator.calculate(
            today.plusDays(1), data.profile.latitude, data.profile.longitude, data.profile.timezoneOffsetHours,
            method, hanafi, data.profile.fajrOffsetMin, data.profile.dhuhrOffsetMin,
            data.profile.asrOffsetMin, data.profile.maghribOffsetMin, data.profile.ishaOffsetMin
        )
    }
    val nextPrayer = PrayerTimeCalculator.nextPrayer(nowZoned, todayTimes, tomorrowTimes)
    val todayLog = data.salahLogs.firstOrNull { it.date == todayStr }

    val last7Dates = (0..6).map { today.minusDays(it.toLong()).toString() }.toSet()
    val last30Dates = (0..29).map { today.minusDays(it.toLong()).toString() }.toSet()
    val weekCompleted = data.salahLogs.filter { it.date in last7Dates }.sumOf { it.completedCount() }
    val monthCompleted = data.salahLogs.filter { it.date in last30Dates }.sumOf { it.completedCount() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(SoftSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PixelDiaryWindowCard(
                title = "SALAH_CLOCK.DAT",
                icon = { PixelCrescentIcon(size = 15.dp) },
                headerColor = MaterialTheme.journalColors.babyBlueContainer,
                containerColor = MaterialTheme.colorScheme.surface,
                headerEndBadge = {
                    PixelTagBadge(text = "${todayLog?.completedCount() ?: 0}/5 SALAH", showHeart = true)
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(data.profile.locationName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text("Next: ${nextPrayer.prayer.displayName} (${nextPrayer.prayer.arabicName})", style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = PrayerTimeCalculator.formatPrayerTime(nextPrayer.time, data.profile.use24HourTime),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            PixelCounterLabel(
                                text = "in ${nextPrayer.formattedCountdown()}",
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Sunrise: ${PrayerTimeCalculator.formatPrayerTime(todayTimes.sunrise, data.profile.use24HourTime)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DelicateBowDecoration()
                }
            }
        }

        if (!hasNotifPermission || !SalahAlarmScheduler.canScheduleExactAlarms(context)) {
            item {
                JournalCard(containerColor = MaterialTheme.journalColors.peachContainer) {
                    Text("Adhan Notification Permissions", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.journalColors.onPeachContainer)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Enable notification & exact alarm permissions so Adhan alerts trigger reliably at prayer times.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.journalColors.onPeachContainer
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Button(
                                onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Allow Notifications")
                            }
                        }
                        if (!SalahAlarmScheduler.canScheduleExactAlarms(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            OutlinedButton(
                                onClick = {
                                    context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                                },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Allow Exact Alarms")
                            }
                        }
                    }
                }
            }
        }

        items(PrayerName.entries) { prayer ->
            val time = todayTimes.timeFor(prayer)
            val checked = when (prayer) {
                PrayerName.FAJR -> todayLog?.fajr == true
                PrayerName.DHUHR -> todayLog?.dhuhr == true
                PrayerName.ASR -> todayLog?.asr == true
                PrayerName.MAGHRIB -> todayLog?.maghrib == true
                PrayerName.ISHA -> todayLog?.isha == true
            }
            val notifyOn = when (prayer) {
                PrayerName.FAJR -> data.profile.notifyFajr
                PrayerName.DHUHR -> data.profile.notifyDhuhr
                PrayerName.ASR -> data.profile.notifyAsr
                PrayerName.MAGHRIB -> data.profile.notifyMaghrib
                PrayerName.ISHA -> data.profile.notifyIsha
            }
            JournalCard(
                onClick = { viewModel.toggleSalah(today, todayLog, prayer.name.lowercase()) },
                modifier = Modifier.testTag("salah_row_${prayer.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SoftCheckCircle(
                        checked = checked,
                        onToggle = { viewModel.toggleSalah(today, todayLog, prayer.name.lowercase()) }
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(prayer.displayName, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.width(8.dp))
                            Text(prayer.arabicName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(
                            text = PrayerTimeCalculator.formatPrayerTime(time, data.profile.use24HourTime),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            val p = data.profile
                            val updated = when (prayer) {
                                PrayerName.FAJR -> p.copy(notifyFajr = !p.notifyFajr)
                                PrayerName.DHUHR -> p.copy(notifyDhuhr = !p.notifyDhuhr)
                                PrayerName.ASR -> p.copy(notifyAsr = !p.notifyAsr)
                                PrayerName.MAGHRIB -> p.copy(notifyMaghrib = !p.notifyMaghrib)
                                PrayerName.ISHA -> p.copy(notifyIsha = !p.notifyIsha)
                            }
                            viewModel.updateProfileAndReschedule(context, updated, "${prayer.displayName} alert updated")
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = if (notifyOn) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                            contentDescription = "Toggle ${prayer.displayName} Adhan alert",
                            tint = if (notifyOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            JournalCard {
                Text("Salah Consistency", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Today", style = MaterialTheme.typography.labelMedium)
                        Text("${todayLog?.completedCount() ?: 0}/5", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("7 Days", style = MaterialTheme.typography.labelMedium)
                        Text("$weekCompleted/35", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("30 Days", style = MaterialTheme.typography.labelMedium)
                        Text("$monthCompleted/150", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
fun SalahAzkarTabContent(
    data: SoftHotterAppData,
    viewModel: SoftHotterViewModel
) {
    val today = remember { LocalDate.now() }
    val todayStr = today.toString()
    var pendingResetZikr by remember { mutableStateOf<ZikrItem?>(null) }
    var selectedAzkarCat by remember { mutableStateOf(AzkarCategory.MORNING) }
    val azkarItems = remember(selectedAzkarCat) {
        AzkarCatalog.items.filter { it.category == selectedAzkarCat }
    }
    val azkarToday = data.azkarLogs.filter { it.date == todayStr }.associateBy { it.zikrId }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(SoftSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AzkarCategory.entries.forEach { cat ->
                    BlushChip(
                        label = cat.label,
                        selected = selectedAzkarCat == cat,
                        onClick = { selectedAzkarCat = cat }
                    )
                }
            }
        }

        items(azkarItems, key = { it.id }) { zikr ->
            val log = azkarToday[zikr.id]
            val current = log?.currentCount ?: 0
            val done = current >= zikr.targetCount
            JournalCard(
                containerColor = if (done) MaterialTheme.journalColors.sageContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surface,
                onClick = {
                    if (!done) viewModel.incrementZikr(today, zikr.category.id, zikr.id, current, zikr.targetCount)
                }
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = zikr.arabicText,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = zikr.englishTranslation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = zikr.reference,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = {
                            viewModel.incrementZikr(today, zikr.category.id, zikr.id, current, zikr.targetCount)
                        },
                        enabled = !done,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(if (done) "Completed ($current/${zikr.targetCount})" else "Count: $current / ${zikr.targetCount}")
                    }
                    if (current > 0) {
                        IconButton(
                            onClick = { pendingResetZikr = zikr },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reset counter")
                        }
                    }
                }
            }
        }
    }

    if (pendingResetZikr != null) {
        val target = pendingResetZikr!!
        SoftConfirmDialog(
            title = "Reset Counter?",
            message = "Reset today's count for this zikr back to 0?",
            confirmLabel = "Reset",
            onConfirm = {
                viewModel.resetZikr(today, target.category.id, target.id, target.targetCount)
                pendingResetZikr = null
            },
            onDismiss = { pendingResetZikr = null }
        )
    }
}

@Composable
fun SalahSettingsTabContent(
    data: SoftHotterAppData,
    viewModel: SoftHotterViewModel
) {
    val context = LocalContext.current
    val audioPlayer = remember(context) { AdhanAudioPlayer(context) }
    var playingSoundId by remember { mutableStateOf<String?>(null) }
    DisposableEffect(Unit) {
        onDispose { audioPlayer.stop() }
    }

    val customAudioLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            viewModel.updateProfileAndReschedule(
                context,
                data.profile.copy(adhanSound = "custom", customAdhanUri = uri.toString()),
                "Custom Adhan audio selected"
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(SoftSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SoftSectionHeader(title = "City & Calculation Method", subtitle = "Default: Alexandria, Egypt (Egyptian Survey)")
            JournalCard {
                Text("Quick City Presets", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CURATED_PRAYER_CITIES.forEach { preset ->
                        BlushChip(
                            label = preset.name,
                            selected = data.profile.locationName == preset.name,
                            onClick = {
                                viewModel.updateProfileAndReschedule(
                                    context,
                                    data.profile.copy(
                                        locationName = preset.name,
                                        latitude = preset.latitude,
                                        longitude = preset.longitude,
                                        timezoneOffsetHours = preset.timezoneOffsetHours,
                                        calcMethod = preset.defaultMethod.id
                                    ),
                                    "Location updated to ${preset.name}"
                                )
                            }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Calculation Method", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    PrayerCalcMethod.entries.forEach { m ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable {
                                    viewModel.updateProfileAndReschedule(
                                        context,
                                        data.profile.copy(calcMethod = m.id),
                                        "Method set to ${m.label}"
                                    )
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = data.profile.calcMethod == m.id,
                                onClick = {
                                    viewModel.updateProfileAndReschedule(
                                        context,
                                        data.profile.copy(calcMethod = m.id),
                                        "Method set to ${m.label}"
                                    )
                                }
                            )
                            Text(m.label, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Asr Madhab", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BlushChip(
                        label = "Shafi / Standard",
                        selected = data.profile.asrMethod == "SHAFI",
                        onClick = { viewModel.updateProfileAndReschedule(context, data.profile.copy(asrMethod = "SHAFI")) }
                    )
                    BlushChip(
                        label = "Hanafi",
                        selected = data.profile.asrMethod == "HANAFI",
                        onClick = { viewModel.updateProfileAndReschedule(context, data.profile.copy(asrMethod = "HANAFI")) }
                    )
                }
            }
        }

        item {
            SoftSectionHeader(title = "Fine-Tune Prayer Minute Offsets", subtitle = "Match your local mosque (-60 to +60 min)")
            JournalCard {
                val offsets = listOf(
                    Triple("Fajr", data.profile.fajrOffsetMin) { v: Int -> data.profile.copy(fajrOffsetMin = v) },
                    Triple("Dhuhr", data.profile.dhuhrOffsetMin) { v: Int -> data.profile.copy(dhuhrOffsetMin = v) },
                    Triple("Asr", data.profile.asrOffsetMin) { v: Int -> data.profile.copy(asrOffsetMin = v) },
                    Triple("Maghrib", data.profile.maghribOffsetMin) { v: Int -> data.profile.copy(maghribOffsetMin = v) },
                    Triple("Isha", data.profile.ishaOffsetMin) { v: Int -> data.profile.copy(ishaOffsetMin = v) }
                )
                offsets.forEach { (label, currentVal, updater) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    viewModel.updateProfileAndReschedule(context, updater((currentVal - 1).coerceIn(-60, 60)), "$label offset updated")
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.RemoveCircleOutline, contentDescription = "Decrease $label offset")
                            }
                            Text(
                                text = if (currentVal >= 0) "+${currentVal}m" else "${currentVal}m",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(
                                onClick = {
                                    viewModel.updateProfileAndReschedule(context, updater((currentVal + 1).coerceIn(-60, 60)), "$label offset updated")
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.AddCircleOutline, contentDescription = "Increase $label offset")
                            }
                        }
                    }
                }
            }
        }

        item {
            SoftSectionHeader(title = "Adhan Sound & Azkar Alerts", subtitle = "Preview built-in tones or pick your own audio file")
            JournalCard {
                ADHAN_AUDIO_OPTIONS.forEach { opt ->
                    val selected = data.profile.adhanSound == opt.id
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = {
                                viewModel.updateProfileAndReschedule(context, data.profile.copy(adhanSound = opt.id), "Adhan set to ${opt.label}")
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(opt.label, style = MaterialTheme.typography.titleSmall)
                            Text(opt.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(
                            onClick = {
                                if (playingSoundId == opt.id) {
                                    audioPlayer.stop()
                                    playingSoundId = null
                                } else {
                                    playingSoundId = opt.id
                                    audioPlayer.playPreview(opt.id, "") { playingSoundId = null }
                                }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = if (playingSoundId == opt.id) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = "Preview ${opt.label}"
                            )
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Custom Audio File", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (data.profile.customAdhanUri.isNotBlank()) "Custom audio selected" else "Choose an MP3/WAV Adhan recording",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row {
                        if (data.profile.customAdhanUri.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    if (playingSoundId == "custom") {
                                        audioPlayer.stop()
                                        playingSoundId = null
                                    } else {
                                        playingSoundId = "custom"
                                        audioPlayer.playPreview("custom", data.profile.customAdhanUri) { playingSoundId = null }
                                    }
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(if (playingSoundId == "custom") Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = "Preview custom Adhan")
                            }
                        }
                        OutlinedButton(
                            onClick = { customAudioLauncher.launch(arrayOf("audio/*")) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Pick Audio")
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Morning Azkar Reminder", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = data.profile.notifyMorningAzkar,
                        onCheckedChange = {
                            viewModel.updateProfileAndReschedule(context, data.profile.copy(notifyMorningAzkar = it))
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Evening Azkar Reminder", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = data.profile.notifyEveningAzkar,
                        onCheckedChange = {
                            viewModel.updateProfileAndReschedule(context, data.profile.copy(notifyEveningAzkar = it))
                        }
                    )
                }
            }
        }
    }
}
