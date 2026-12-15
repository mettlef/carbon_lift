package com.carbonlift.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonlift.app.R
import com.carbonlift.app.data.model.RadarCategory
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class BarChartEntry(
    val label: String,
    val value: Float
)

data class LineChartPoint(
    val label: String,
    val value: Float
)

@Composable
fun WeeklyBarChart(
    entries: List<BarChartEntry>,
    yAxisFormatter: (Float) -> String,
    modifier: Modifier = Modifier,
    selectedIndex: Int? = null,
    onSelectIndex: ((Int?) -> Unit)? = null
) {
    val colors = LocalCarbonLiftColors.current
    val maxVal = (entries.maxOfOrNull { it.value } ?: 0f).coerceAtLeast(1f)
    val currentSelected by rememberUpdatedState(selectedIndex)
    val currentEntriesSize by rememberUpdatedState(entries.size)
    val currentOnSelect by rememberUpdatedState(onSelectIndex)

    fun indexForBarX(x: Float, width: Float): Int? {
        val count = currentEntriesSize
        if (count <= 0 || width <= 0f) return null
        val slotWidth = width / count
        return (x / slotWidth).toInt().coerceIn(0, count - 1)
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            // Y-axis labels
            Column(
                modifier = Modifier
                    .height(125.dp)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(yAxisFormatter(maxVal), color = colors.textTertiary, fontSize = 10.sp)
                Text(yAxisFormatter(maxVal * 0.5f), color = colors.textTertiary, fontSize = 10.sp)
                Text(yAxisFormatter(0f), color = colors.textTertiary, fontSize = 10.sp)
            }

            // Bars + Gridlines
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(125.dp)
                    .pointerInput(entries.size) {
                        if (currentOnSelect == null || entries.isEmpty()) return@pointerInput
                        detectTapGestures { offset ->
                            val tapped = indexForBarX(offset.x, size.width.toFloat()) ?: return@detectTapGestures
                            val next = if (currentSelected == tapped) null else tapped
                            currentOnSelect?.invoke(next)
                        }
                    }
                    .pointerInput(entries.size) {
                        if (currentOnSelect == null || entries.isEmpty()) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                indexForBarX(offset.x, size.width.toFloat())?.let {
                                    currentOnSelect?.invoke(it)
                                }
                            },
                            onHorizontalDrag = { change, _ ->
                                indexForBarX(change.position.x, size.width.toFloat())?.let {
                                    currentOnSelect?.invoke(it)
                                }
                            }
                        )
                    }
            ) {
                val steps = 3
                for (i in 0..steps) {
                    val y = size.height * (i / steps.toFloat())
                    drawLine(
                        color = colors.divider,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                }
                if (entries.isNotEmpty()) {
                    val slotWidth = size.width / entries.size
                    val barWidth = (slotWidth * 0.56f).coerceIn(2.dp.toPx().coerceAtMost(slotWidth), 28.dp.toPx())
                    val activeIdx = selectedIndex?.takeIf { it in entries.indices }

                    if (activeIdx != null) {
                        val slotLeft = activeIdx * slotWidth
                        drawRect(
                            color = colors.primaryBlue.copy(alpha = 0.12f),
                            topLeft = Offset(slotLeft, 0f),
                            size = Size(slotWidth, size.height)
                        )
                    }

                    entries.forEachIndexed { idx, entry ->
                        val ratio = (entry.value / maxVal).coerceIn(0f, 1f)
                        val barH = size.height * ratio
                        if (barH > 0f) {
                            val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                            val barColor = when {
                                activeIdx == null -> colors.primaryBlue
                                activeIdx == idx -> colors.primaryBlue
                                else -> colors.primaryBlue.copy(alpha = 0.35f)
                            }
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset(left, size.height - barH),
                                size = Size(barWidth, barH),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                        }
                    }
                }
            }
        }

        // X-axis sparse labels
        if (entries.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 42.dp, top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val indices = if (entries.size <= 4) {
                    entries.indices.toList()
                } else {
                    listOf(0, entries.size / 3, (entries.size * 2) / 3, entries.lastIndex).distinct()
                }
                indices.forEach { i ->
                    Text(entries[i].label, color = colors.textTertiary, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
fun SmoothLineChart(
    points: List<LineChartPoint>,
    yAxisFormatter: (Float) -> String,
    modifier: Modifier = Modifier,
    selectedIndex: Int? = null,
    onSelectIndex: ((Int?) -> Unit)? = null
) {
    val colors = LocalCarbonLiftColors.current
    if (points.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(150.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(stringResource(R.string.no_data_yet), color = colors.textTertiary, fontSize = 14.sp)
        }
        return
    }

    val minRaw = points.minOf { it.value }
    val maxRaw = points.maxOf { it.value }
    val span = (maxRaw - minRaw).let { if (it < 0.001f) (maxRaw * 0.2f).coerceAtLeast(1f) else it }
    val minY = (minRaw - span * 0.1f).coerceAtLeast(0f)
    val maxY = maxRaw + span * 0.1f
    val yRange = (maxY - minY).coerceAtLeast(0.01f)

    val currentSelected by rememberUpdatedState(selectedIndex)
    val currentPointsSize by rememberUpdatedState(points.size)
    val currentOnSelect by rememberUpdatedState(onSelectIndex)

    fun nearestPointIndex(x: Float, width: Float): Int? {
        val count = currentPointsSize
        if (count <= 0 || width <= 0f) return null
        if (count == 1) return 0
        var bestIdx = 0
        var bestDist = Float.MAX_VALUE
        for (idx in 0 until count) {
            val ptX = width * (idx / (count - 1).toFloat())
            val d = abs(ptX - x)
            if (d < bestDist) {
                bestDist = d
                bestIdx = idx
            }
        }
        return bestIdx
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .height(125.dp)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(yAxisFormatter(maxY), color = colors.textTertiary, fontSize = 10.sp)
                Text(yAxisFormatter((maxY + minY) / 2f), color = colors.textTertiary, fontSize = 10.sp)
                Text(yAxisFormatter(minY), color = colors.textTertiary, fontSize = 10.sp)
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(125.dp)
                    .pointerInput(points.size) {
                        if (currentOnSelect == null || points.isEmpty()) return@pointerInput
                        detectTapGestures { offset ->
                            val tapped = nearestPointIndex(offset.x, size.width.toFloat()) ?: return@detectTapGestures
                            val next = if (currentSelected == tapped) null else tapped
                            currentOnSelect?.invoke(next)
                        }
                    }
                    .pointerInput(points.size) {
                        if (currentOnSelect == null || points.isEmpty()) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                nearestPointIndex(offset.x, size.width.toFloat())?.let {
                                    currentOnSelect?.invoke(it)
                                }
                            },
                            onHorizontalDrag = { change, _ ->
                                nearestPointIndex(change.position.x, size.width.toFloat())?.let {
                                    currentOnSelect?.invoke(it)
                                }
                            }
                        )
                    }
            ) {
                for (i in 0..2) {
                    val y = size.height * (i / 2f)
                    drawLine(colors.divider, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                }

                val coords = points.mapIndexed { idx, pt ->
                    val x = if (points.size == 1) size.width / 2f
                    else size.width * (idx / (points.size - 1).toFloat())
                    val y = size.height - ((pt.value - minY) / yRange) * size.height
                    Offset(x, y)
                }

                val activeIdx = selectedIndex?.takeIf { it in coords.indices }
                if (activeIdx != null) {
                    val activeX = coords[activeIdx].x
                    drawLine(
                        color = colors.primaryBlue.copy(alpha = 0.65f),
                        start = Offset(activeX, 0f),
                        end = Offset(activeX, size.height),
                        strokeWidth = 1.2.dp.toPx()
                    )
                }

                if (coords.size >= 2) {
                    val path = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 1 until coords.size) {
                            lineTo(coords[i].x, coords[i].y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = colors.primaryBlue,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                coords.forEachIndexed { idx, pt ->
                    if (idx == activeIdx) {
                        drawCircle(colors.primaryBlue.copy(alpha = 0.28f), radius = 8.dp.toPx(), center = pt)
                        drawCircle(colors.primaryBlue, radius = 5.dp.toPx(), center = pt)
                    } else {
                        drawCircle(colors.primaryBlue, radius = 4.dp.toPx(), center = pt)
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 40.dp, top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(points.first().label, color = colors.textTertiary, fontSize = 10.sp)
            if (points.size > 2) {
                Text(points[points.size / 2].label, color = colors.textTertiary, fontSize = 10.sp)
            }
            if (points.size > 1) {
                Text(points.last().label, color = colors.textTertiary, fontSize = 10.sp)
            }
        }
    }
}

/**
 * 6-axis hexagonal muscle distribution radar chart matching Page 23.
 */
@Composable
fun MuscleRadarChart(
    currentValues: Map<RadarCategory, Float>,
    previousValues: Map<RadarCategory, Float>,
    modifier: Modifier = Modifier,
    selectedCategory: RadarCategory? = null,
    onSelectCategory: ((RadarCategory?) -> Unit)? = null
) {
    val colors = LocalCarbonLiftColors.current
    val axes = listOf(
        RadarCategory.CHEST,
        RadarCategory.CORE,
        RadarCategory.SHOULDERS,
        RadarCategory.ARMS,
        RadarCategory.LEGS,
        RadarCategory.BACK
    )
    val maxAxisVal = maxOf(
        currentValues.values.maxOrNull() ?: 0f,
        previousValues.values.maxOrNull() ?: 0f,
        1f
    )
    val currentSelected by rememberUpdatedState(selectedCategory)
    val currentOnSelect by rememberUpdatedState(onSelectCategory)

    fun toggleCategory(cat: RadarCategory) {
        val next = if (currentSelected == cat) null else cat
        currentOnSelect?.invoke(next)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(250.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(onSelectCategory != null) {
                    if (currentOnSelect == null) return@pointerInput
                    detectTapGestures { tap ->
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val dx = tap.x - center.x
                        val dy = tap.y - center.y
                        val dist = hypot(dx, dy)
                        if (dist < 16.dp.toPx()) {
                            currentOnSelect?.invoke(null)
                            return@detectTapGestures
                        }
                        val deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble()))
                        // Axes sit at -60, 0, 60, 120, 180, 240 (-120) degrees
                        var bestIdx = 0
                        var bestDiff = Double.MAX_VALUE
                        for (i in 0 until 6) {
                            val target = -60.0 + i * 60.0
                            val diff = abs((deg - target + 540.0) % 360.0 - 180.0)
                            if (diff < bestDiff) {
                                bestDiff = diff
                                bestIdx = i
                            }
                        }
                        toggleCategory(axes[bestIdx])
                    }
                }
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = (minOf(size.width, size.height) * 0.34f)
            val rings = 5

            fun vertexAt(axisIdx: Int, scale: Float): Offset {
                val angleRad = Math.toRadians(-60.0 + axisIdx * 60.0)
                return Offset(
                    x = center.x + (radius * scale * cos(angleRad)).toFloat(),
                    y = center.y + (radius * scale * sin(angleRad)).toFloat()
                )
            }

            // Concentric hex grid
            for (r in 1..rings) {
                val scale = r / rings.toFloat()
                val path = Path().apply {
                    val first = vertexAt(0, scale)
                    moveTo(first.x, first.y)
                    for (i in 1 until 6) {
                        val p = vertexAt(i, scale)
                        lineTo(p.x, p.y)
                    }
                    close()
                }
                drawPath(path, colors.divider, style = Stroke(width = 1.dp.toPx()))
            }

            // Spokes
            for (i in 0 until 6) {
                val isAxisSelected = selectedCategory == axes[i]
                drawLine(
                    color = if (isAxisSelected) colors.primaryBlue else colors.divider,
                    start = center,
                    end = vertexAt(i, 1f),
                    strokeWidth = if (isAxisSelected) 2.dp.toPx() else 1.dp.toPx()
                )
            }

            fun drawPolygon(map: Map<RadarCategory, Float>, strokeColor: Color, fillColor: Color) {
                val path = Path().apply {
                    axes.forEachIndexed { idx, cat ->
                        val ratio = ((map[cat] ?: 0f) / maxAxisVal).coerceIn(0.05f, 1f)
                        val pt = vertexAt(idx, ratio)
                        if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                    }
                    close()
                }
                drawPath(path, fillColor)
                drawPath(path, strokeColor, style = Stroke(width = 2.dp.toPx()))
            }

            drawPolygon(previousValues, Color(0xFF71757E), Color(0x3371757E))
            drawPolygon(currentValues, colors.primaryBlue, colors.primaryBlue.copy(alpha = 0.35f))

            // Selected axis vertex highlights
            val selectedIdx = selectedCategory?.let { axes.indexOf(it) }?.takeIf { it >= 0 }
            if (selectedIdx != null) {
                val cat = axes[selectedIdx]
                val prevRatio = ((previousValues[cat] ?: 0f) / maxAxisVal).coerceIn(0.05f, 1f)
                val curRatio = ((currentValues[cat] ?: 0f) / maxAxisVal).coerceIn(0.05f, 1f)
                val prevPt = vertexAt(selectedIdx, prevRatio)
                val curPt = vertexAt(selectedIdx, curRatio)
                drawCircle(Color(0xFF71757E), radius = 4.5.dp.toPx(), center = prevPt)
                drawCircle(colors.primaryBlue.copy(alpha = 0.28f), radius = 8.dp.toPx(), center = curPt)
                drawCircle(colors.primaryBlue, radius = 5.dp.toPx(), center = curPt)
            }
        }

        // Axis labels positioned around hexagon
        @Composable
        fun AxisLabel(category: RadarCategory, modifier: Modifier) {
            val isSelected = selectedCategory == category
            Text(
                text = stringResource(category.displayNameRes),
                color = if (isSelected) colors.primaryBlue else colors.textSecondary,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                modifier = modifier.then(
                    if (onSelectCategory != null) Modifier.clickable { toggleCategory(category) } else Modifier
                )
            )
        }

        Box(modifier = Modifier.fillMaxSize()) {
            AxisLabel(RadarCategory.BACK, Modifier.align(Alignment.TopStart).padding(start = 66.dp, top = 8.dp))
            AxisLabel(RadarCategory.CHEST, Modifier.align(Alignment.TopEnd).padding(end = 62.dp, top = 8.dp))
            AxisLabel(RadarCategory.CORE, Modifier.align(Alignment.CenterEnd).padding(end = 18.dp))
            AxisLabel(RadarCategory.LEGS, Modifier.align(Alignment.CenterStart).padding(start = 18.dp))
            AxisLabel(RadarCategory.ARMS, Modifier.align(Alignment.BottomStart).padding(start = 66.dp, bottom = 8.dp))
            AxisLabel(RadarCategory.SHOULDERS, Modifier.align(Alignment.BottomEnd).padding(end = 44.dp, bottom = 8.dp))
        }
    }
}
