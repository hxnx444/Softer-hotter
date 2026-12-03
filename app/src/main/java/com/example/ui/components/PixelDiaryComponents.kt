package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.PixelCounterStyle
import com.example.ui.theme.PixelTagStyle
import com.example.ui.theme.journalColors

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
                    size = Size(cellW + 0.4f, cellH + 0.4f)
                )
            }
        }
    }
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
 * Tiny pixel tag label (Silkscreen) — strictly for short retro digital indicators like "DAY 05" or "5/5".
 */
@Composable
fun PixelTagBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.journalColors.strawberryContainer,
    contentColor: Color = MaterialTheme.colorScheme.primary,
    borderColor: Color = MaterialTheme.journalColors.cottonCandyBorder,
    showHeart: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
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

/**
 * Segmented Bubblegum Pixel progress bar with smooth spring animation.
 */
@Composable
fun PixelProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 12.dp,
    segments: Int = 12,
    trackColor: Color = MaterialTheme.journalColors.strawberryContainer,
    fillColor: Color = MaterialTheme.journalColors.bubblegumAccent,
    accentFillColor: Color = MaterialTheme.colorScheme.primary,
    borderColor: Color = MaterialTheme.journalColors.cottonCandyBorder
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(),
        label = "pixel_progress"
    )
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = trackColor,
        border = BorderStroke(1.dp, borderColor),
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
                    i < filledFloat -> fillColor.copy(alpha = 0.6f)
                    else -> Color.White.copy(alpha = 0.45f)
                }
                drawRoundRect(
                    color = segColor,
                    topLeft = Offset(left, 0f),
                    size = Size(segWidth, size.height),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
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
            val gap = 5.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawRect(color = color, topLeft = Offset(x, 0f), size = Size(dotW, 1.8.dp.toPx()))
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
            val gap = 5.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawRect(color = color, topLeft = Offset(x, 0f), size = Size(dotW, 1.8.dp.toPx()))
                x += dotW + gap
            }
        }
    }
}
