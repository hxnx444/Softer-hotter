package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DancingScriptFamily
import com.example.ui.theme.PixelTagStyle
import com.example.ui.theme.SoftSpacing
import com.example.ui.theme.journalColors
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

enum class SoftBadgeTone {
    BLUSH,
    SAGE,
    PEACH,
    LAVENDER
}

@Composable
fun JournalCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.journalColors.cottonCandyBorder,
    dottedBorder: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = SoftSpacing.lg,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = MaterialTheme.shapes.medium
    val shadowColor = MaterialTheme.journalColors.pixelShadow

    Box(modifier = modifier.fillMaxWidth()) {
        // Subtle retro Y2K offset drop shadow
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 2.dp, y = 2.5.dp)
                .clip(shape)
                .background(shadowColor.copy(alpha = 0.42f))
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (dottedBorder) {
                        Modifier.pixelDottedBorder(
                            color = borderColor,
                            cornerRadius = 16.dp,
                            strokeWidth = 1.5.dp
                        )
                    } else Modifier
                )
                .then(
                    if (onClick != null) {
                        Modifier
                            .clip(shape)
                            .clickable(onClick = onClick)
                    } else Modifier
                ),
            shape = shape,
            color = containerColor,
            border = if (dottedBorder) null else BorderStroke(1.5.dp, borderColor),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    }
}

@Composable
fun BlushCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = SoftSpacing.lg,
    content: @Composable ColumnScope.() -> Unit
) {
    JournalCard(
        modifier = modifier,
        containerColor = MaterialTheme.journalColors.strawberryContainer,
        borderColor = MaterialTheme.journalColors.cottonCandyBorder,
        onClick = onClick,
        contentPadding = contentPadding,
        content = content
    )
}

@Composable
fun SoftSectionHeader(
    title: String,
    subtitle: String? = null,
    scriptAccent: String? = null,
    pixelTag: String? = null,
    action: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = SoftSpacing.xs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (!scriptAccent.isNullOrBlank() || !pixelTag.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PixelFlowerIcon(
                        size = 12.dp,
                        petalColor = MaterialTheme.journalColors.pixelWhite,
                        outlineColor = MaterialTheme.colorScheme.onBackground
                    )
                    if (!scriptAccent.isNullOrBlank()) {
                        Text(
                            text = scriptAccent,
                            fontFamily = DancingScriptFamily,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    if (!pixelTag.isNullOrBlank()) {
                        PixelTagBadge(text = pixelTag)
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                PixelStarIcon(size = 11.dp)
            }
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (action != null) {
            Spacer(Modifier.width(SoftSpacing.sm))
            action()
        }
    }
}

@Composable
fun SoftSegmentedTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "segmented_tab"
) {
    val outerShape = RoundedCornerShape(16.dp)
    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 1.5.dp, y = 2.dp)
                .clip(outerShape)
                .background(MaterialTheme.journalColors.pixelShadow.copy(alpha = 0.45f))
        )
        Surface(
            shape = outerShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, MaterialTheme.journalColors.cottonCandyBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { idx, label ->
                    val isSelected = idx == selectedIndex
                    val bg by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.journalColors.pixelWhite.copy(alpha = 0.85f),
                        label = "seg_tab_bg_$idx"
                    )
                    val fg by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        label = "seg_tab_fg_$idx"
                    )
                    val tabShape = RoundedCornerShape(12.dp)
                    Surface(
                        shape = tabShape,
                        color = bg,
                        border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.journalColors.cottonCandyBorder.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(tabShape)
                            .clickable { onSelectTab(idx) }
                            .testTag("${testTagPrefix}_$idx")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (isSelected) {
                                PixelHeartIcon(
                                    size = 9.dp,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    highlight = MaterialTheme.journalColors.strawberryContainer
                                )
                            }
                            Text(
                                text = label,
                                color = fg,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BlushChip(
    label: String,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    leadingIcon: ImageVector? = null,
    containerColor: Color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.journalColors.pixelWhite,
    contentColor: Color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
) {
    val bg by animateColorAsState(targetValue = containerColor, label = "chip_bg")
    val fg by animateColorAsState(targetValue = contentColor, label = "chip_fg")
    val chipShape = RoundedCornerShape(12.dp)

    Surface(
        shape = chipShape,
        color = bg,
        border = BorderStroke(
            1.2.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.journalColors.cottonCandyBorder
        ),
        modifier = if (onClick != null) {
            Modifier
                .defaultMinSize(minHeight = 40.dp)
                .clip(chipShape)
                .clickable(onClick = onClick)
        } else Modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(14.dp)
                )
            } else if (selected) {
                PixelStarIcon(size = 9.dp, tint = fg, core = fg)
            }
            Text(
                text = label,
                color = fg,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SoftBadgePill(
    label: String,
    tone: SoftBadgeTone = SoftBadgeTone.BLUSH,
    modifier: Modifier = Modifier
) {
    val journal = MaterialTheme.journalColors
    val (bg, fg) = when (tone) {
        SoftBadgeTone.BLUSH -> journal.pixelWhite to journal.onStrawberryContainer
        SoftBadgeTone.SAGE -> journal.sageContainer to journal.onSageContainer
        SoftBadgeTone.PEACH -> journal.peachContainer to journal.onPeachContainer
        SoftBadgeTone.LAVENDER -> journal.lavenderContainer to journal.onLavenderContainer
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(1.dp, MaterialTheme.journalColors.cottonCandyBorder),
        modifier = modifier
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun SoftProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 12.dp
) {
    PixelProgressBar(
        progress = progress,
        modifier = modifier,
        height = height.coerceAtLeast(12.dp)
    )
}

@Composable
fun DelicateBowDecoration(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    PixelBowIcon(
        modifier = modifier,
        ribbonColor = MaterialTheme.colorScheme.secondary,
        knotColor = color
    )
}

@Composable
fun SoftCheckCircle(
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    PixelHabitCheckbox(
        checked = checked,
        onToggle = onToggle,
        modifier = modifier
    )
}

@Composable
fun SoftEmptyState(
    icon: ImageVector = Icons.Rounded.Favorite,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    pixelKind: PixelEmptyKind? = null
) {
    val resolvedKind = pixelKind ?: when (icon) {
        Icons.Rounded.Book -> PixelEmptyKind.DIARY
        Icons.Rounded.FitnessCenter -> PixelEmptyKind.WELLNESS
        Icons.Rounded.Spa -> PixelEmptyKind.FLOWER
        Icons.Rounded.Psychology -> PixelEmptyKind.COMPUTER
        else -> PixelEmptyKind.DIARY
    }

    PixelDiaryWindowCard(
        title = "EMPTY_NOTE.TXT",
        headerColor = MaterialTheme.journalColors.strawberryContainer,
        contentPadding = SoftSpacing.xl
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PixelEmptyStateIllustration(kind = resolvedKind)
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(14.dp))
                SoftPrimaryButton(
                    text = actionLabel,
                    icon = Icons.Rounded.AutoAwesome,
                    onClick = onAction
                )
            }
        }
    }
}

@Composable
fun SoftTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    errorText: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    Column(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = placeholder?.let { { Text(it) } },
            isError = !errorText.isNullOrBlank(),
            singleLine = singleLine,
            minLines = minLines,
            keyboardOptions = keyboardOptions,
            shape = MaterialTheme.shapes.small,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.journalColors.cottonCandyBorder,
                focusedContainerColor = MaterialTheme.journalColors.pixelWhite,
                unfocusedContainerColor = MaterialTheme.journalColors.pixelWhite,
                focusedLabelColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.fillMaxWidth()
        )
        if (!errorText.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = errorText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
fun SoftPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(stiffness = 600f),
        label = "primary_btn_scale"
    )
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .scale(scale)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text)
    }
}

@Composable
fun SoftOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(stiffness = 600f),
        label = "outlined_btn_scale"
    )
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        border = BorderStroke(1.5.dp, MaterialTheme.journalColors.cottonCandyBorder),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .scale(scale)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text)
    }
}

@Composable
fun SoftConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "Delete",
    isDestructive: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PixelHeartIcon(size = 14.dp)
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(12.dp),
                colors = if (isDestructive) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
                modifier = Modifier.testTag("confirm_dialog_accept")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("confirm_dialog_cancel")
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun WeeklyDateStrip(
    weekDates: List<LocalDate>,
    selectedDate: LocalDate,
    today: LocalDate,
    activeDates: Set<String>,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    PixelDiaryWindowCard(
        title = "WEEKLY_SPREAD.LOG",
        headerColor = MaterialTheme.journalColors.strawberryContainer,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier,
        contentPadding = SoftSpacing.md
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            weekDates.forEach { date ->
                val isSelected = date == selectedDate
                val isToday = date == today
                val hasActivity = date.toString() in activeDates
                val dayLetter = date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())
                val cellShape = RoundedCornerShape(10.dp)

                Surface(
                    shape = cellShape,
                    color = when {
                        isSelected -> MaterialTheme.colorScheme.primary
                        isToday -> MaterialTheme.colorScheme.secondaryContainer
                        else -> MaterialTheme.journalColors.pixelWhite
                    },
                    border = when {
                        isSelected -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        isToday -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        else -> BorderStroke(1.dp, MaterialTheme.journalColors.cottonCandyBorder.copy(alpha = 0.65f))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 2.dp)
                        .minimumInteractiveComponentSize()
                        .clip(cellShape)
                        .clickable { onSelectDate(date) }
                        .testTag("week_strip_day_${date}")
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = dayLetter,
                            style = PixelTagStyle,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = date.dayOfMonth.toString(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(4.dp))
                        if (hasActivity) {
                            PixelHeartIcon(
                                size = 8.dp,
                                tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                highlight = if (isSelected) MaterialTheme.journalColors.strawberryContainer else MaterialTheme.colorScheme.secondary
                            )
                        } else {
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    }
}
