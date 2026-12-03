package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.PixelCounterStyle
import com.example.ui.theme.PixelMicroStyle
import com.example.ui.theme.PixelTagStyle
import com.example.ui.theme.PixelWindowTitleStyle
import com.example.ui.theme.journalColors
import kotlin.math.roundToInt

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPixelPattern(
    rows: List<String>,
    palette: Map<Char, Color>
) {
    val rowCount = rows.size
    val colCount = rows.maxOfOrNull { it.length } ?: 1
    val cellW = size.width / colCount
    val cellH = size.height / rowCount
    rows.forEachIndexed { r, row ->
        row.forEachIndexed { c, ch ->
            val color = palette[ch]
            if (color != null) {
                drawRect(
                    color = color,
                    topLeft = Offset(c * cellW, r * cellH),
                    size = Size(cellW + 0.45f, cellH + 0.45f)
                )
            }
        }
    }
}

/**
 * Subtle retro pixel dot-grid background for Soft & Hotter's pink digital diary canvas.
 */
fun Modifier.diaryPixelBackground(): Modifier = composed {
    val bgColor = MaterialTheme.colorScheme.background
    val dotColor = MaterialTheme.journalColors.pixelDotGrid
    this.background(bgColor).drawBehind {
        val step = 22.dp.toPx()
        val dot = 2.dp.toPx()
        var y = 10.dp.toPx()
        var row = 0
        while (y < size.height) {
            var x = if (row % 2 == 0) 10.dp.toPx() else 21.dp.toPx()
            while (x < size.width) {
                drawRect(
                    color = dotColor.copy(alpha = 0.40f),
                    topLeft = Offset(x, y),
                    size = Size(dot, dot)
                )
                x += step
            }
            y += step
            row++
        }
    }
}

/**
 * Crisp retro dotted border overlay for diary notes, checklists, and featured cards.
 */
fun Modifier.pixelDottedBorder(
    color: Color,
    cornerRadius: Dp = 16.dp,
    strokeWidth: Dp = 1.5.dp
): Modifier = this.drawBehind {
    val strokePx = strokeWidth.toPx()
    val radiusPx = cornerRadius.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(strokePx / 2f, strokePx / 2f),
        size = Size(size.width - strokePx, size.height - strokePx),
        cornerRadius = CornerRadius(radiusPx, radiusPx),
        style = Stroke(
            width = strokePx,
            pathEffect = PathEffect.dashPathEffect(
                floatArrayOf(5.dp.toPx(), 4.dp.toPx()),
                0f
            )
        )
    )
}

@Composable
fun PixelHeartIcon(
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
    tint: Color = MaterialTheme.colorScheme.secondary,
    highlight: Color = MaterialTheme.colorScheme.primary
) {
    val rows = listOf(
        ".PP..PP.",
        "PHHPPHHP",
        "PHHHHHHP",
        "PHHHHHHP",
        ".PHHHHP.",
        "..PHHP..",
        "...PP..."
    )
    Canvas(modifier = modifier.size(size)) {
        drawPixelPattern(
            rows = rows,
            palette = mapOf('P' to tint, 'H' to highlight)
        )
    }
}

@Composable
fun PixelStarIcon(
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
    tint: Color = MaterialTheme.colorScheme.secondary,
    core: Color = MaterialTheme.colorScheme.primary
) {
    val rows = listOf(
        "...C...",
        "...S...",
        ".CSSSC.",
        "CSCCCSC",
        ".CSSSC.",
        "..S.S..",
        ".C...C."
    )
    Canvas(modifier = modifier.size(size)) {
        drawPixelPattern(
            rows = rows,
            palette = mapOf('S' to tint, 'C' to core)
        )
    }
}

@Composable
fun PixelCherryIcon(
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    cherryColor: Color = MaterialTheme.colorScheme.primary,
    stemColor: Color = MaterialTheme.journalColors.onSageContainer,
    shineColor: Color = Color.White.copy(alpha = 0.85f)
) {
    val rows = listOf(
        "....GG..",
        "...G..G.",
        "..G....G",
        ".RR..RR.",
        "RWRRRWRR",
        "RRRRRRRR",
        ".RR..RR."
    )
    Canvas(modifier = modifier.size(size)) {
        drawPixelPattern(
            rows = rows,
            palette = mapOf('G' to stemColor, 'R' to cherryColor, 'W' to shineColor)
        )
    }
}

@Composable
fun PixelBowIcon(
    modifier: Modifier = Modifier,
    width: Dp = 26.dp,
    height: Dp = 14.dp,
    ribbonColor: Color = MaterialTheme.colorScheme.secondary,
    knotColor: Color = MaterialTheme.colorScheme.primary
) {
    val rows = listOf(
        ".RR...RR.",
        "RKKR.RKKR",
        "RRRRKRRRR",
        ".RR.K.RR.",
        "..R...R.."
    )
    Canvas(modifier = modifier.size(width = width, height = height)) {
        drawPixelPattern(
            rows = rows,
            palette = mapOf('R' to ribbonColor, 'K' to knotColor)
        )
    }
}

@Composable
fun PixelFlowerIcon(
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    petalColor: Color = MaterialTheme.colorScheme.secondary,
    outlineColor: Color = MaterialTheme.colorScheme.primary,
    centerColor: Color = MaterialTheme.colorScheme.surface
) {
    val rows = listOf(
        "..OOO..",
        ".OPPPO.",
        "OPCCCPO",
        "OPCWCPO",
        "OPCCCPO",
        ".OPPPO.",
        "..OOO.."
    )
    Canvas(modifier = modifier.size(size)) {
        drawPixelPattern(
            rows = rows,
            palette = mapOf(
                'O' to outlineColor,
                'P' to petalColor,
                'C' to centerColor,
                'W' to outlineColor
            )
        )
    }
}

@Composable
fun PixelComputerIcon(
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
    shellColor: Color = MaterialTheme.journalColors.strawberryContainer,
    outlineColor: Color = MaterialTheme.colorScheme.primary,
    screenColor: Color = MaterialTheme.journalColors.babyBlueContainer,
    heartColor: Color = MaterialTheme.colorScheme.primary
) {
    val rows = listOf(
        ".OOOOOOOO.",
        "OSSSSSSSSO",
        "OSBBHHBBSO",
        "OSBHHHHBSO",
        "OSBBHHBBSO",
        "OSSSSSSSSO",
        ".OOOOOOOO.",
        "...OOOO...",
        ".OOOOOOOO."
    )
    Canvas(modifier = modifier.size(size)) {
        drawPixelPattern(
            rows = rows,
            palette = mapOf(
                'O' to outlineColor,
                'S' to shellColor,
                'B' to screenColor,
                'H' to heartColor
            )
        )
    }
}

@Composable
fun PixelDiaryBookIcon(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    coverColor: Color = MaterialTheme.colorScheme.secondary,
    outlineColor: Color = MaterialTheme.colorScheme.primary,
    pageColor: Color = MaterialTheme.colorScheme.surface,
    heartColor: Color = MaterialTheme.colorScheme.primary
) {
    val rows = listOf(
        ".OOOOOOO.",
        "OPCCCCCC.",
        "OPCHCHCCO",
        "OPCHHHCCO",
        "OPCCHCCCO",
        "OPCCCCCCO",
        "OPCCCCCC.",
        ".OOOOOOO."
    )
    Canvas(modifier = modifier.size(size)) {
        drawPixelPattern(
            rows = rows,
            palette = mapOf(
                'O' to outlineColor,
                'C' to coverColor,
                'P' to pageColor,
                'H' to heartColor
            )
        )
    }
}

@Composable
fun PixelCrescentIcon(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    moonColor: Color = MaterialTheme.colorScheme.primary,
    starColor: Color = MaterialTheme.colorScheme.secondary
) {
    val rows = listOf(
        "...MMM...",
        ".MMMM..S.",
        "MMMM..SSS",
        "MMMM...S.",
        "MMMM.....",
        ".MMMM....",
        "...MMM..."
    )
    Canvas(modifier = modifier.size(size)) {
        drawPixelPattern(
            rows = rows,
            palette = mapOf('M' to moonColor, 'S' to starColor)
        )
    }
}

@Composable
fun PixelDumbbellIcon(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    barColor: Color = MaterialTheme.colorScheme.primary,
    weightColor: Color = MaterialTheme.colorScheme.secondary
) {
    val rows = listOf(
        ".........",
        ".W.....W.",
        "WWBBBBWW.",
        "WWBBBBWW.",
        ".W.....W.",
        "........."
    )
    Canvas(modifier = modifier.size(size)) {
        drawPixelPattern(
            rows = rows,
            palette = mapOf('B' to barColor, 'W' to weightColor)
        )
    }
}

@Composable
fun PixelSparkleBottleIcon(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    outlineColor: Color = MaterialTheme.colorScheme.primary,
    bottleColor: Color = MaterialTheme.journalColors.strawberryContainer,
    sparkleColor: Color = MaterialTheme.colorScheme.secondary
) {
    val rows = listOf(
        "...OOO...",
        "...O.O...",
        "..OOOOO..",
        ".OBBBBBO.",
        ".OBBSBBO.",
        ".OBBBBBO.",
        ".OBBBBBO.",
        "..OOOOO.."
    )
    Canvas(modifier = modifier.size(size)) {
        drawPixelPattern(
            rows = rows,
            palette = mapOf('O' to outlineColor, 'B' to bottleColor, 'S' to sparkleColor)
        )
    }
}

@Composable
fun PixelNotebookIcon(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    coverColor: Color = MaterialTheme.journalColors.lavenderContainer,
    outlineColor: Color = MaterialTheme.colorScheme.primary,
    lineColor: Color = MaterialTheme.colorScheme.secondary
) {
    val rows = listOf(
        ".OOOOOOO.",
        "OCCCCCCC.",
        "OCLLLLCO.",
        "OCCCCCCO.",
        "OCLLLLCO.",
        "OCCCCCCO.",
        ".OOOOOOO."
    )
    Canvas(modifier = modifier.size(size)) {
        drawPixelPattern(
            rows = rows,
            palette = mapOf('O' to outlineColor, 'C' to coverColor, 'L' to lineColor)
        )
    }
}

enum class PixelNavKind {
    HOME,
    FAITH,
    WELLNESS,
    GROWTH,
    MIMI
}

@Composable
fun PixelNavIcon(
    kind: PixelNavKind,
    selected: Boolean,
    modifier: Modifier = Modifier,
    tint: Color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
    accent: Color = MaterialTheme.journalColors.bubblegumAccent
) {
    val rows = when (kind) {
        PixelNavKind.HOME -> listOf(
            "....X....",
            "...XXX...",
            "..XXXXX..",
            ".XXXXXXX.",
            "..XXAXX..",
            "..XXAXX..",
            "..XXXXX.."
        )
        PixelNavKind.FAITH -> listOf(
            "...XXX...",
            "..XX.....",
            ".XX...A..",
            ".XX..AAA.",
            ".XX...A..",
            "..XX.....",
            "...XXX..."
        )
        PixelNavKind.WELLNESS -> listOf(
            ".XX...XX.",
            "XXXX.XXXX",
            "XXAAXAXXX",
            "XXXXXXXXX",
            ".XXXXXXX.",
            "..XXXXX..",
            "...XXX..."
        )
        PixelNavKind.GROWTH -> listOf(
            "....A....",
            "..XXXXX..",
            ".XXAAAXX.",
            ".XXXXXXX.",
            ".XX...XX.",
            "..XXXXX..",
            "..XXXXX.."
        )
        PixelNavKind.MIMI -> listOf(
            ".X.....X.",
            ".XX...XX.",
            ".XXXXXXX.",
            "XXAXXXAXX",
            "XXXXXXXXX",
            ".XXXAXXX.",
            "..XXXXX.."
        )
    }
    Canvas(modifier = modifier.size(22.dp)) {
        drawPixelPattern(
            rows = rows,
            palette = mapOf(
                'X' to tint,
                'A' to if (selected) accent else tint.copy(alpha = 0.72f)
            )
        )
    }
}

/**
 * Signature Y2K Retro Digital Diary Window Card with a cute pixel title bar, window controls,
 * crisp cotton-candy border, cream/blush interior, and subtle pixel-offset drop shadow.
 */
@Composable
fun PixelDiaryWindowCard(
    title: String,
    modifier: Modifier = Modifier,
    headerColor: Color = MaterialTheme.journalColors.pixelWindowBar,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.journalColors.cottonCandyBorder,
    icon: (@Composable () -> Unit)? = null,
    headerEndBadge: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val shadowColor = MaterialTheme.journalColors.pixelShadow
    val effectiveHeaderColor = if (headerColor == containerColor) {
        MaterialTheme.journalColors.pixelWindowBar
    } else {
        headerColor
    }

    Box(modifier = modifier.fillMaxWidth()) {
        // Subtle crisp retro pixel drop-shadow layer
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 2.dp, y = 3.dp)
                .clip(shape)
                .background(shadowColor.copy(alpha = 0.55f))
        )

        Surface(
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.5.dp, borderColor),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (onClick != null) {
                        Modifier
                            .clip(shape)
                            .clickable(onClick = onClick)
                    } else Modifier
                )
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Retro Window Title Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(effectiveHeaderColor)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (icon != null) {
                            icon()
                        } else {
                            PixelHeartIcon(size = 11.dp)
                        }
                        Text(
                            text = title.uppercase(),
                            style = PixelWindowTitleStyle,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (headerEndBadge != null) {
                            headerEndBadge()
                        } else {
                            RetroWindowControls()
                        }
                    }
                }
                HorizontalDivider(thickness = 1.2.dp, color = borderColor)
                Column(
                    modifier = Modifier.padding(contentPadding),
                    content = content
                )
            }
        }
    }
}

@Composable
fun RetroWindowControls(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(2.dp)
        )
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(MaterialTheme.journalColors.lavenderContainer)
        )
        PixelHeartIcon(size = 10.dp)
    }
}

enum class PixelEmptyKind {
    DIARY,
    COMPUTER,
    FLOWER,
    CRESCENT,
    NOTEBOOK,
    WELLNESS
}

@Composable
fun PixelEmptyStateIllustration(
    kind: PixelEmptyKind,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.journalColors.pixelWhite,
        border = BorderStroke(1.5.dp, MaterialTheme.journalColors.cottonCandyBorder),
        modifier = modifier.size(72.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            PixelStarIcon(
                size = 10.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
            )
            PixelHeartIcon(
                size = 10.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
            )
            when (kind) {
                PixelEmptyKind.DIARY -> PixelDiaryBookIcon(size = 34.dp)
                PixelEmptyKind.COMPUTER -> PixelComputerIcon(size = 36.dp)
                PixelEmptyKind.FLOWER -> PixelFlowerIcon(size = 32.dp)
                PixelEmptyKind.CRESCENT -> PixelCrescentIcon(size = 32.dp)
                PixelEmptyKind.NOTEBOOK -> PixelNotebookIcon(size = 34.dp)
                PixelEmptyKind.WELLNESS -> PixelSparkleBottleIcon(size = 34.dp)
            }
        }
    }
}

/**
 * Tiny pixel tag label (Silkscreen) — strictly for short retro digital indicators like "DAY 05" or "5/5".
 */
@Composable
fun PixelTagBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.journalColors.pixelWhite,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    borderColor: Color = MaterialTheme.journalColors.cottonCandyBorder,
    showHeart: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = containerColor,
        border = BorderStroke(1.2.dp, borderColor),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (showHeart) {
                PixelHeartIcon(size = 9.dp, tint = contentColor, highlight = MaterialTheme.journalColors.bubblegumAccent)
            }
            Text(
                text = text.uppercase(),
                style = PixelTagStyle,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PixelCounterLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    Text(
        text = text,
        style = PixelCounterStyle,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
fun PixelMicroLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Text(
        text = text.uppercase(),
        style = PixelMicroStyle,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/**
 * Animated pixel checkbox with spring scale and a quick heart burst when toggled to checked.
 */
@Composable
fun PixelHabitCheckbox(
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    var previousChecked by remember { mutableStateOf(checked) }
    val heartBurst = remember { Animatable(0f) }

    LaunchedEffect(checked) {
        if (!previousChecked && checked) {
            heartBurst.snapTo(0.05f)
            heartBurst.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
            )
            heartBurst.snapTo(0f)
        }
        previousChecked = checked
    }

    val boxScale by animateFloatAsState(
        targetValue = if (checked) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 450f),
        label = "pixel_checkbox_scale"
    )
    val bgColor = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.journalColors.pixelWhite
    val borderColor = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.journalColors.cottonCandyBorder

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Checkbox, onClick = onToggle)
            .semantics {
                contentDescription = if (checked) "Completed" else "Not completed"
            },
        contentAlignment = Alignment.Center
    ) {
        // Finite mini pixel-heart burst on newly checked items
        if (heartBurst.value > 0f) {
            val t = heartBurst.value
            val alpha = (1f - t).coerceIn(0f, 1f)
            PixelHeartIcon(
                size = 10.dp,
                modifier = Modifier
                    .offset { IntOffset((-10).dp.roundToPx(), (-14f * t).dp.roundToPx()) }
                    .alpha(alpha)
            )
            PixelStarIcon(
                size = 9.dp,
                modifier = Modifier
                    .offset { IntOffset(11.dp.roundToPx(), (-16f * t).dp.roundToPx()) }
                    .alpha(alpha)
            )
        }

        Surface(
            modifier = Modifier
                .size(26.dp)
                .scale(boxScale),
            shape = RoundedCornerShape(7.dp),
            color = bgColor,
            border = BorderStroke(1.8.dp, borderColor)
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (checked) {
                    val checkColor = MaterialTheme.colorScheme.onPrimary
                    Canvas(modifier = Modifier.size(14.dp)) {
                        val rows = listOf(
                            "......X",
                            ".....XX",
                            "X...XX.",
                            "XX.XX..",
                            ".XXX...",
                            "..X...."
                        )
                        drawPixelPattern(rows = rows, palette = mapOf('X' to checkColor))
                    }
                }
            }
        }
    }
}

/**
 * Segmented Bubblegum Pixel progress bar with crisp pixel cells, highlight sheen, and spring animation.
 */
@Composable
fun PixelProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 14.dp,
    segments: Int = 12,
    trackColor: Color = MaterialTheme.journalColors.pixelWhite,
    fillColor: Color = MaterialTheme.journalColors.bubblegumAccent,
    accentFillColor: Color = MaterialTheme.colorScheme.primary,
    borderColor: Color = MaterialTheme.journalColors.cottonCandyBorder
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 340f),
        label = "pixel_progress"
    )
    val emptySegColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = trackColor,
        border = BorderStroke(1.5.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 3.dp, vertical = 2.5.dp)
        ) {
            val gap = 3.dp.toPx()
            val totalGap = gap * (segments - 1)
            val segWidth = ((size.width - totalGap) / segments).coerceAtLeast(2f)
            val filledFloat = animated * segments

            for (i in 0 until segments) {
                val left = i * (segWidth + gap)
                val segColor = when {
                    i + 1 <= filledFloat -> if (i >= segments - 3) accentFillColor else fillColor
                    i < filledFloat -> fillColor.copy(alpha = 0.62f)
                    else -> emptySegColor
                }
                drawRoundRect(
                    color = segColor,
                    topLeft = Offset(left, 0f),
                    size = Size(segWidth, size.height),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
                if (i < filledFloat) {
                    drawRect(
                        color = Color.White.copy(alpha = 0.35f),
                        topLeft = Offset(left + 1f, 1f),
                        size = Size((segWidth - 2f).coerceAtLeast(1f), (size.height * 0.28f).coerceAtLeast(1f))
                    )
                }
            }
        }
    }
}

@Composable
fun DiaryDivider(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.journalColors.cottonCandyBorder
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(2.dp)
        ) {
            val dotW = 4.dp.toPx()
            val gap = 4.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawRect(color = color, topLeft = Offset(x, 0f), size = Size(dotW, 2.dp.toPx()))
                x += dotW + gap
            }
        }
        PixelHeartIcon(size = 10.dp)
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(2.dp)
        ) {
            val dotW = 4.dp.toPx()
            val gap = 4.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawRect(color = color, topLeft = Offset(x, 0f), size = Size(dotW, 2.dp.toPx()))
                x += dotW + gap
            }
        }
    }
}
