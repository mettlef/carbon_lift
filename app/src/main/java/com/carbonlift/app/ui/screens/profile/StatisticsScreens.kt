package com.carbonlift.app.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Hexagon
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonlift.app.R
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.data.model.RadarCategory
import com.carbonlift.app.data.model.UnitFormatter
import com.carbonlift.app.data.model.UserPreferences
import com.carbonlift.app.data.model.WorkoutWithExercises
import com.carbonlift.app.ui.components.MuscleBodyPair
import com.carbonlift.app.ui.components.MuscleRadarChart
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private fun formatRadarValue(value: Float): String =
    if (abs(value - value.roundToInt()) < 0.05f) value.roundToInt().toString()
    else UnitFormatter.formatNumber(value.toDouble())

/**
 * Statistics Hub (Page 21):
 * - Last 7 days body graph + day pills
 * - Advanced statistics: Set count per muscle group, Muscle distribution (Chart), Muscle distribution (Body)
 * (Omits Main exercises, Leaderboard Exercises, Monthly Report, and PRO gate).
 */
@Composable
fun StatisticsScreen(
    workouts: List<WorkoutWithExercises>,
    onBack: () -> Unit,
    onOpenSetCountPerMuscle: () -> Unit,
    onOpenMuscleRadar: () -> Unit,
    onOpenBodyDistribution: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val last7Days = remember(today) { (6 downTo 0).map { today.minusDays(it.toLong()) } }

    val workoutDates = remember(workouts) {
        workouts.map { Instant.ofEpochMilli(it.startedAtMillis).atZone(zone).toLocalDate() }.toSet()
    }

    val last7BodyMap = remember(workouts, today) {
        val cutoff = today.minusDays(6)
        val filtered = workouts.filter {
            val d = Instant.ofEpochMilli(it.startedAtMillis).atZone(zone).toLocalDate()
            !d.isBefore(cutoff) && !d.isAfter(today)
        }
        computeMuscleIntensities(filtered)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.navigate_back), tint = colors.textPrimary)
            }
            Text(stringResource(R.string.statistics), color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.last_7_days_body_graph), color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        last7Days.forEach { d ->
                            val workedOut = d in workoutDates
                            val isToday = d == today
                            Column(
                                modifier = Modifier
                                    .width(42.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.surfaceElevated)
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                                    color = colors.textSecondary,
                                    fontSize = 11.sp
                                )
                                Spacer(Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(if (workedOut) colors.primaryBlue else Color.Transparent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = d.dayOfMonth.toString(),
                                        color = if (workedOut) Color.White else colors.textSecondary,
                                        fontSize = 13.sp,
                                        fontWeight = if (workedOut) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                                if (isToday) {
                                    Spacer(Modifier.height(3.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(colors.primaryBlue)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(22.dp))
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        MuscleBodyPair(muscleIntensities = last7BodyMap, height = 165.dp)
                    }
                }
            }

            item {
                Text(stringResource(R.string.advanced_statistics), color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }

            item {
                StatNavRow(
                    icon = Icons.AutoMirrored.Outlined.ShowChart,
                    title = stringResource(R.string.set_count_per_muscle_group),
                    subtitle = stringResource(R.string.set_count_description),
                    onClick = onOpenSetCountPerMuscle
                )
            }
            item {
                StatNavRow(
                    icon = Icons.Outlined.Hexagon,
                    title = stringResource(R.string.muscle_distribution_chart),
                    subtitle = stringResource(R.string.muscle_comparison_hint),
                    onClick = onOpenMuscleRadar
                )
            }
            item {
                StatNavRow(
                    icon = Icons.Outlined.AccessibilityNew,
                    title = stringResource(R.string.muscle_distribution_body),
                    subtitle = stringResource(R.string.weekly_heat_map_of_muscles_worked),
                    onClick = onOpenBodyDistribution
                )
            }
        }
    }
}

@Composable
private fun StatNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    Column(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = colors.textSecondary, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, color = colors.textSecondary, fontSize = 13.sp)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.textSecondary)
        }
        Spacer(Modifier.height(6.dp))
        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
    }
}

/**
 * Set count per muscle group (unlocked Pro feature)
 */
@Composable
fun SetCountPerMuscleScreen(
    workouts: List<WorkoutWithExercises>,
    onBack: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    val ranges = listOf(stringResource(R.string.last_7_days) to 7L, stringResource(R.string.last_30_days) to 30L, stringResource(R.string.last_3_months) to 90L, stringResource(R.string.last_year) to 365L, stringResource(R.string.all_time) to 36500L)
    var selectedRange by remember { mutableStateOf(ranges[1]) }
    var showDropdown by remember { mutableStateOf(false) }

    val cutoffMillis = System.currentTimeMillis() - selectedRange.second * 86_400_000L
    val filtered = remember(workouts, cutoffMillis) {
        workouts.filter { it.startedAtMillis >= cutoffMillis }
    }
    val counts = remember(filtered) { computeSetCountPerMuscle(filtered) }
    val totalSets = counts.values.sum()
    val maxSets = (counts.values.maxOrNull() ?: 1).coerceAtLeast(1)
    var selectedMuscle by remember(selectedRange) { mutableStateOf<MuscleGroup?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.navigate_back), tint = colors.textPrimary)
            }
            Text(stringResource(R.string.set_count_per_muscle), color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        }
        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surfaceElevated)
                            .clickable { showDropdown = true }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(selectedRange.first, color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Icon(Icons.Default.ArrowDropDown, null, tint = colors.textPrimary)
                    }
                    DropdownMenu(
                        expanded = showDropdown,
                        onDismissRequest = { showDropdown = false },
                        containerColor = colors.sheetSurface
                    ) {
                        ranges.forEach { r ->
                            DropdownMenuItem(
                                text = { Text(r.first, color = colors.textPrimary) },
                                onClick = { selectedRange = r; showDropdown = false }
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.total_sets_logged), color = colors.textSecondary, fontSize = 14.sp)
                    Text(totalSets.toString(), color = colors.primaryBlue, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                HorizontalDivider(color = colors.divider)
            }

            items(MuscleGroup.entries.toList()) { muscle ->
                val count = counts[muscle] ?: 0
                val isSelected = selectedMuscle == muscle
                val sharePct = if (totalSets > 0) ((count * 100f) / totalSets).roundToInt() else 0
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) colors.surfaceElevated else Color.Transparent)
                        .clickable { selectedMuscle = if (isSelected) null else muscle }
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            stringResource(muscle.displayNameRes),
                            color = if (isSelected) colors.primaryBlue else colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        )
                        Text(
                            text = if (isSelected && totalSets > 0) {
                                pluralStringResource(R.plurals.set_percent, count, count, sharePct)
                            } else {
                                pluralStringResource(R.plurals.set_count, count, count)
                            },
                            color = if (count > 0 || isSelected) colors.primaryBlue else colors.textTertiary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(colors.surfaceElevated)
                    ) {
                        if (count > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((count / maxSets.toFloat()).coerceIn(0.03f, 1f))
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        if (selectedMuscle == null || isSelected) colors.primaryBlue
                                        else colors.primaryBlue.copy(alpha = 0.35f)
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Muscle distribution (Body) matching Page 22.
 */
@Composable
fun BodyDistributionScreen(
    workouts: List<WorkoutWithExercises>,
    preferences: UserPreferences,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalCarbonLiftColors.current
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    var weekOffset by remember { mutableIntStateOf(0) }

    val weekStart = remember(today, weekOffset, preferences.firstDayOfWeek) {
        today.with(TemporalAdjusters.previousOrSame(preferences.firstDayOfWeek)).plusWeeks(weekOffset.toLong())
    }
    val weekEnd = weekStart.plusDays(6)
    val days = remember(weekStart) { (0..6).map { weekStart.plusDays(it.toLong()) } }

    val weekWorkouts = remember(workouts, weekStart) {
        workouts.filter { w ->
            val d = Instant.ofEpochMilli(w.startedAtMillis).atZone(zone).toLocalDate()
            !d.isBefore(weekStart) && !d.isAfter(weekEnd)
        }
    }
    val workoutDates = remember(weekWorkouts) {
        weekWorkouts.map { Instant.ofEpochMilli(it.startedAtMillis).atZone(zone).toLocalDate() }.toSet()
    }
    val muscleCounts = remember(weekWorkouts) { computeSetCountPerMuscle(weekWorkouts) }
    val bodyMap = remember(weekWorkouts) { computeMuscleIntensities(weekWorkouts) }
    val totalSets = muscleCounts.values.sum()

    val headerLabel = remember(weekStart, weekEnd) {
        val mFmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
        if (weekStart.month == weekEnd.month) {
            "${weekStart.dayOfMonth}-${weekEnd.dayOfMonth} ${weekEnd.format(mFmt)}"
        } else {
            val sFmt = DateTimeFormatter.ofPattern(if (Locale.getDefault().language == "de") "d. MMM" else "d MMM", Locale.getDefault())
            val eFmt = DateTimeFormatter.ofPattern(if (Locale.getDefault().language == "de") "d. MMM yyyy" else "d MMM yyyy", Locale.getDefault())
            "${weekStart.format(sFmt)} - ${weekEnd.format(eFmt)}"
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.navigate_back), tint = colors.textPrimary)
            }
            Text(stringResource(R.string.body_distribution), color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { weekOffset-- }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null, tint = colors.primaryBlue)
                    }
                    Text(headerLabel, color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    IconButton(onClick = { if (weekOffset < 0) weekOffset++ }) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            null,
                            tint = if (weekOffset < 0) colors.primaryBlue else colors.textTertiary
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    days.forEach { d ->
                        val worked = d in workoutDates
                        Column(
                            modifier = Modifier
                                .width(42.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.surfaceElevated)
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()), color = colors.textSecondary, fontSize = 11.sp)
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(if (worked) colors.primaryBlue else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    d.dayOfMonth.toString(),
                                    color = if (worked) Color.White else colors.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = if (worked) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    MuscleBodyPair(muscleIntensities = bodyMap, height = 165.dp)
                }
                Spacer(Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.muscle), color = colors.textSecondary, fontSize = 13.sp)
                    Text(stringResource(R.string.sets), color = colors.textSecondary, fontSize = 13.sp)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.total), color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(totalSets.toString(), color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
            }

            items(MuscleGroup.entries.sortedBy { context.getString(it.displayNameRes) }) { m ->
                val count = muscleCounts[m] ?: 0
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(m.displayNameRes), color = colors.textPrimary, fontSize = 15.sp)
                    Text(count.toString(), color = if (count > 0) colors.primaryBlue else colors.textPrimary, fontSize = 15.sp)
                }
                HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
            }
        }
    }
}

/**
 * Muscle distribution (Chart) matching Page 23.
 */
@Composable
fun MuscleRadarScreen(
    workouts: List<WorkoutWithExercises>,
    preferences: UserPreferences,
    onBack: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    val ranges = listOf(stringResource(R.string.last_7_days) to 7L, stringResource(R.string.last_30_days) to 30L, stringResource(R.string.last_3_months) to 90L, stringResource(R.string.last_year) to 365L)
    var selectedRange by remember { mutableStateOf(ranges[1]) }
    var showDropdown by remember { mutableStateOf(false) }

    val now = System.currentTimeMillis()
    val spanMs = selectedRange.second * 86_400_000L
    val currentWorkouts = remember(workouts, now, spanMs) {
        workouts.filter { it.startedAtMillis >= now - spanMs }
    }
    val previousWorkouts = remember(workouts, now, spanMs) {
        workouts.filter { it.startedAtMillis >= now - 2 * spanMs && it.startedAtMillis < now - spanMs }
    }

    val currentRadar = remember(currentWorkouts) { computeRadarMap(currentWorkouts) }
    val previousRadar = remember(previousWorkouts) { computeRadarMap(previousWorkouts) }
    var selectedRadarCategory by remember(selectedRange) { mutableStateOf<RadarCategory?>(null) }

    val curCount = currentWorkouts.size
    val prevCount = previousWorkouts.size
    val curDur = currentWorkouts.sumOf { it.durationSeconds }
    val prevDur = previousWorkouts.sumOf { it.durationSeconds }
    val curVol = currentWorkouts.sumOf { it.totalVolumeKg }
    val prevVol = previousWorkouts.sumOf { it.totalVolumeKg }
    val curSets = currentWorkouts.sumOf { it.totalCompletedSets }
    val prevSets = previousWorkouts.sumOf { it.totalCompletedSets }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.navigate_back), tint = colors.textPrimary)
            }
            Text(stringResource(R.string.muscle_distribution), color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surfaceElevated)
                            .clickable { showDropdown = true }
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(selectedRange.first, color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Icon(Icons.Default.ArrowDropDown, null, tint = colors.textPrimary)
                    }
                    DropdownMenu(
                        expanded = showDropdown,
                        onDismissRequest = { showDropdown = false },
                        containerColor = colors.sheetSurface
                    ) {
                        ranges.forEach { r ->
                            DropdownMenuItem(
                                text = { Text(r.first, color = colors.textPrimary) },
                                onClick = { selectedRange = r; showDropdown = false }
                            )
                        }
                    }
                }
            }

            item {
                MuscleRadarChart(
                    currentValues = currentRadar,
                    previousValues = previousRadar,
                    selectedCategory = selectedRadarCategory,
                    onSelectCategory = { selectedRadarCategory = it }
                )
                selectedRadarCategory?.let { cat ->
                    val curVal = currentRadar[cat] ?: 0f
                    val prevVal = previousRadar[cat] ?: 0f
                    val diff = curVal - prevVal
                    val sign = if (diff >= 0f) "+" else ""
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surfaceElevated)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(cat.displayNameRes),
                            color = colors.primaryBlue,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.compare_sets, formatRadarValue(curVal), formatRadarValue(prevVal), sign, formatRadarValue(diff)),
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(colors.primaryBlue))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.current), color = colors.textSecondary, fontSize = 13.sp)
                    Spacer(Modifier.width(18.dp))
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF71757E)))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.previous), color = colors.textSecondary, fontSize = 13.sp)
                }
            }

            // 2x2 Summary Cards (Page 23)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RadarSummaryCard(
                            label = stringResource(R.string.workouts),
                            value = curCount.toString(),
                            delta = curCount - prevCount,
                            deltaFormatted = abs(curCount - prevCount).toString(),
                            modifier = Modifier.weight(1f)
                        )
                        RadarSummaryCard(
                            label = stringResource(R.string.duration),
                            value = UnitFormatter.formatDurationCompact(curDur),
                            delta = curDur - prevDur,
                            deltaFormatted = UnitFormatter.formatDurationCompact(abs(curDur - prevDur)),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val volDiff = UnitFormatter.kgToDisplay(curVol - prevVol, preferences.weightUnit)
                        RadarSummaryCard(
                            label = stringResource(R.string.volume),
                            value = UnitFormatter.formatVolume(curVol, preferences.weightUnit),
                            delta = volDiff.roundToInt(),
                            deltaFormatted = "${abs(volDiff.roundToInt())} ${preferences.weightUnit.label}",
                            modifier = Modifier.weight(1f)
                        )
                        RadarSummaryCard(
                            label = stringResource(R.string.sets),
                            value = curSets.toString(),
                            delta = curSets - prevSets,
                            deltaFormatted = abs(curSets - prevSets).toString(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RadarSummaryCard(
    label: String,
    value: String,
    delta: Int,
    deltaFormatted: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalCarbonLiftColors.current
    val deltaColor = if (delta >= 0) colors.successGreen else colors.destructiveRed
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface)
            .padding(14.dp)
    ) {
        Text(label, color = colors.textSecondary, fontSize = 13.sp)
        Spacer(Modifier.height(4.dp))
        Text(value, color = colors.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (delta >= 0) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                contentDescription = null,
                tint = deltaColor,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(deltaFormatted, color = deltaColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}

private fun computeSetCountPerMuscle(workouts: List<WorkoutWithExercises>): Map<MuscleGroup, Int> {
    val map = mutableMapOf<MuscleGroup, Int>()
    for (w in workouts) {
        for (ex in w.exercises) {
            val done = ex.sets.count { it.isCompleted }
            if (done > 0) {
                map[ex.exercise.primaryMuscle] = (map[ex.exercise.primaryMuscle] ?: 0) + done
            }
        }
    }
    return map
}

private fun computeMuscleIntensities(workouts: List<WorkoutWithExercises>): Map<MuscleGroup, Float> {
    val weights = mutableMapOf<MuscleGroup, Float>()
    for (w in workouts) {
        for (ex in w.exercises) {
            val done = ex.sets.count { it.isCompleted }.toFloat()
            if (done > 0f) {
                weights[ex.exercise.primaryMuscle] = (weights[ex.exercise.primaryMuscle] ?: 0f) + done
                for (sec in ex.exercise.secondaryMuscles) {
                    weights[sec] = (weights[sec] ?: 0f) + done * 0.4f
                }
            }
        }
    }
    val max = weights.values.maxOrNull() ?: return emptyMap()
    if (max <= 0f) return emptyMap()
    return weights.mapValues { (_, v) -> (v / max).coerceIn(0f, 1f) }
}

private fun computeRadarMap(workouts: List<WorkoutWithExercises>): Map<RadarCategory, Float> {
    val map = mutableMapOf<RadarCategory, Float>()
    for (w in workouts) {
        for (ex in w.exercises) {
            val done = ex.sets.count { it.isCompleted }.toFloat()
            if (done > 0f) {
                ex.exercise.primaryMuscle.radarCategory?.let { cat ->
                    map[cat] = (map[cat] ?: 0f) + done
                }
                ex.exercise.secondaryMuscles.forEach { sec ->
                    sec.radarCategory?.let { cat ->
                        map[cat] = (map[cat] ?: 0f) + done * 0.5f
                    }
                }
            }
        }
    }
    return map
}
