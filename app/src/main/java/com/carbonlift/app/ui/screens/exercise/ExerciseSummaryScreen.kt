package com.carbonlift.app.ui.screens.exercise

import androidx.annotation.StringRes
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.carbonlift.app.R
import com.carbonlift.app.data.model.Exercise
import com.carbonlift.app.data.model.ExerciseType
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.data.model.SetType
import com.carbonlift.app.data.model.UnitFormatter
import com.carbonlift.app.data.model.UserPreferences
import com.carbonlift.app.data.model.WorkoutWithExercises
import com.carbonlift.app.data.model.localizedName
import com.carbonlift.app.ui.components.CarbonLiftModalSheet
import com.carbonlift.app.ui.components.DateFormatters
import com.carbonlift.app.ui.components.EquipmentChipBadge
import com.carbonlift.app.ui.components.LineChartPoint
import com.carbonlift.app.ui.components.MuscleBodyPair
import com.carbonlift.app.ui.components.SheetMenuCard
import com.carbonlift.app.ui.components.WeightPerSideRow
import com.carbonlift.app.ui.components.SheetMenuItem
import com.carbonlift.app.ui.components.SmoothLineChart
import com.carbonlift.app.ui.components.rememberGifImageLoader
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors

private enum class SummaryRange(@StringRes val labelRes: Int, val days: Long?) {
    THREE_MONTHS(R.string.last_3_months, 90),
    SIX_MONTHS(R.string.last_6_months, 180),
    ONE_YEAR(R.string.last_year, 365),
    ALL_TIME(R.string.all_time, null)
}

internal enum class SummaryMetric(@StringRes val labelRes: Int) {
    HEAVIEST_WEIGHT(R.string.heaviest_weight),
    ONE_REP_MAX(R.string.one_rep_max),
    BEST_SET_VOLUME(R.string.best_set_volume),
    TOTAL_VOLUME(R.string.total_volume),
    MAX_REPS(R.string.max_reps),
    TOTAL_REPS(R.string.total_reps),
    LOWEST_ASSISTANCE(R.string.lowest_assistance),
    LONGEST_DURATION(R.string.longest_duration),
    TOTAL_DURATION(R.string.total_duration),
    LONGEST_DISTANCE(R.string.longest_distance),
    BEST_PACE(R.string.best_pace_min_dist),
    BEST_WORK(R.string.best_set_work)
}

internal data class ChartSessionEntry(
    val workoutId: Long,
    val point: LineChartPoint
)

internal fun buildChartSessionEntries(
    sessions: List<Pair<WorkoutWithExercises, List<com.carbonlift.app.data.model.WorkoutSet>>>,
    exercise: Exercise,
    metric: SummaryMetric,
    preferences: UserPreferences
): List<ChartSessionEntry> = sessions.mapNotNull { (workout, sets) ->
    val v = computeSessionMetricValue(exercise, metric, sets, preferences, workout.bodyWeightKg)
    v?.let {
        ChartSessionEntry(
            workoutId = workout.id,
            point = LineChartPoint(DateFormatters.formatShortDate(workout.startedAtMillis), it)
        )
    }
}

internal fun resolveActiveChartEntry(
    entries: List<ChartSessionEntry>,
    selectedIndex: Int?
): ChartSessionEntry? = selectedIndex?.let { entries.getOrNull(it) } ?: entries.lastOrNull()

/**
 * Exercise Page — Summary tab ONLY (Page 36, omitting History, How to, Leaderboard).
 * Graph metrics & Personal Records dynamically adapt to all 8 ExerciseTypes.
 */
@Composable
fun ExerciseSummaryScreen(
    exercise: Exercise?,
    workouts: List<WorkoutWithExercises>,
    preferences: UserPreferences,
    onBack: () -> Unit,
    onOpenWorkoutDetail: (Long) -> Unit = {},
    onSetWeightPerSide: (Long, Boolean) -> Unit,
    onEditCustomExercise: (Long) -> Unit,
    onDeleteCustomExercise: (Long) -> Unit
) {
    val context = LocalContext.current
    val colors = LocalCarbonLiftColors.current
    val imageLoader = rememberGifImageLoader()

    if (exercise == null) {
        Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = colors.textPrimary)
            }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.exercise_not_found), color = colors.textSecondary)
            }
        }
        return
    }

    val metricsForType = remember(exercise) {
        val metrics = metricsForExerciseType(exercise.exerciseType)
        if (exercise.bodyWeightPercent > 0 && SummaryMetric.TOTAL_VOLUME !in metrics) {
            metrics + SummaryMetric.TOTAL_VOLUME
        } else metrics
    }
    var selectedMetric by remember(exercise.exerciseType) { mutableStateOf(metricsForType.first()) }
    var selectedRange by remember { mutableStateOf(SummaryRange.THREE_MONTHS) }
    var showRangeDropdown by remember { mutableStateOf(false) }
    var showCustomMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val nowMillis = System.currentTimeMillis()
    val cutoffMillis = selectedRange.days?.let { nowMillis - it * 86_400_000L } ?: 0L

    // All sessions containing this exercise (sorted oldest -> newest for chart)
    val allSessions = remember(workouts, exercise.id) {
        workouts
            .sortedWith(compareBy<WorkoutWithExercises> { it.startedAtMillis }.thenBy { it.id })
            .mapNotNull { w ->
                val matchingSets = w.exercises
                    .filter { it.exercise.id == exercise.id }
                    .flatMap { it.sets }
                    .filter { it.isCompleted && it.setType != SetType.WARMUP }
                if (matchingSets.isEmpty()) null else (w to matchingSets)
            }
    }

    val filteredSessions = remember(allSessions, cutoffMillis) {
        allSessions.filter { (w, _) -> w.startedAtMillis >= cutoffMillis }
    }

    val chartEntries = remember(filteredSessions, exercise, selectedMetric, preferences) {
        buildChartSessionEntries(filteredSessions, exercise, selectedMetric, preferences)
    }
    val chartPoints = remember(chartEntries) { chartEntries.map { it.point } }

    var selectedPointIndex by remember(chartEntries) { mutableStateOf<Int?>(null) }
    val activeEntry = resolveActiveChartEntry(chartEntries, selectedPointIndex)

    val bodyMap = remember(exercise) {
        buildMap<MuscleGroup, Float> {
            put(exercise.primaryMuscle, 1f)
            exercise.secondaryMuscles.forEach { put(it, 0.45f) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.navigate_back), tint = colors.textPrimary)
            }
            Text(
                text = exercise.localizedName,
                color = colors.textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            if (exercise.isCustom && !exercise.isDeleted) {
                IconButton(onClick = { showCustomMenu = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.options), tint = colors.textPrimary)
                }
            }
        }
        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // Exercise illustration / custom GIF or muscle diagram
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .background(if (!exercise.imageUri.isNullOrBlank()) Color.White else colors.surface),
                    contentAlignment = Alignment.Center
                ) {
                    if (!exercise.imageUri.isNullOrBlank()) {
                        AsyncImage(
                            model = exercise.imageUri,
                            imageLoader = imageLoader,
                            contentDescription = exercise.localizedName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        MuscleBodyPair(muscleIntensities = bodyMap, height = 160.dp)
                    }
                }
            }

            // Title & Muscle breakdown
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = exercise.localizedName,
                            color = colors.textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        EquipmentChipBadge(exercise.equipment)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.primary_muscle_value, stringResource(exercise.primaryMuscle.displayNameRes)),
                        color = colors.textSecondary,
                        fontSize = 14.sp
                    )
                    if (exercise.secondaryMuscles.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.secondary_muscle_value, exercise.secondaryMuscles.joinToString(", ") { context.getString(it.displayNameRes) }),
                            color = colors.textSecondary,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.type_value, stringResource(exercise.exerciseType.displayNameRes)),
                        color = colors.textTertiary,
                        fontSize = 12.sp
                    )
                    if (exercise.bodyWeightPercent > 0) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (exercise.exerciseType == ExerciseType.ASSISTED_BODYWEIGHT) {
                                stringResource(R.string.assisted_body_weight_hint, exercise.bodyWeightPercent)
                            } else {
                                stringResource(R.string.body_weight_volume_hint, exercise.bodyWeightPercent)
                            },
                            color = colors.textSecondary, fontSize = 13.sp, lineHeight = 18.sp
                        )
                    }
                }
                HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
            }

            item { WeightPerSideRow(exercise, onSetWeightPerSide) }

            // Chart Section
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (activeEntry != null) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formatMetricValue(selectedMetric, activeEntry.point.value, preferences),
                                    color = colors.textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = activeEntry.point.label,
                                    color = colors.primaryBlue,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .clickable(enabled = activeEntry.workoutId > 0L) {
                                            onOpenWorkoutDetail(activeEntry.workoutId)
                                        }
                                        .padding(vertical = 4.dp)
                                )
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.no_sessions_in_range),
                                color = colors.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Box {
                            Row(
                                modifier = Modifier
                                    .clickable { showRangeDropdown = true }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(selectedRange.labelRes), color = colors.primaryBlue, fontSize = 14.sp)
                                Icon(Icons.Default.ArrowDropDown, null, tint = colors.primaryBlue)
                            }
                            DropdownMenu(
                                expanded = showRangeDropdown,
                                onDismissRequest = { showRangeDropdown = false },
                                containerColor = colors.sheetSurface
                            ) {
                                SummaryRange.entries.forEach { r ->
                                    DropdownMenuItem(
                                        text = { Text(stringResource(r.labelRes), color = colors.textPrimary) },
                                        onClick = {
                                            selectedRange = r
                                            showRangeDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    SmoothLineChart(
                        points = chartPoints,
                        yAxisFormatter = { v -> formatMetricShortAxis(selectedMetric, v, preferences) },
                        selectedIndex = selectedPointIndex,
                        onSelectIndex = { selectedPointIndex = it }
                    )

                    Spacer(Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(metricsForType) { metric ->
                            val isSelected = selectedMetric == metric
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (isSelected) colors.primaryBlue else colors.surfaceElevated)
                                    .clickable { selectedMetric = metric }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = stringResource(metric.labelRes),
                                    color = if (isSelected) Color.White else colors.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
            }

            // Personal Records Section (Page 36)
            item {
                val prRows = remember(allSessions, exercise, preferences) {
                    computePersonalRecordRows(context, exercise, allSessions, preferences)
                }
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = colors.warmupAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.personal_records), color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(10.dp))
                    prRows.forEach { (label, value) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, color = colors.textPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
                            Text(value, color = colors.primaryBlue, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                    }
                }
            }

            // Set Records (Reps -> Personal Best) for rep-based exercises (Page 36)
            if (exercise.exerciseType.hasReps) {
                item {
                    val repRecords = remember(allSessions, exercise.exerciseType, preferences) {
                        computeRepPersonalBests(exercise.exerciseType, allSessions, preferences)
                    }
                    if (repRecords.isNotEmpty()) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Text(stringResource(R.string.set_records), color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                            ) {
                                Text(stringResource(R.string.reps), color = colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(80.dp))
                                Text(stringResource(R.string.personal_best), color = colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                            repRecords.forEach { (reps, bestText) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp)
                                ) {
                                    Text(reps.toString(), color = colors.textPrimary, fontSize = 14.sp, modifier = Modifier.width(80.dp))
                                    Text(bestText, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                }
                                HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomMenu) {
        CarbonLiftModalSheet(onDismiss = { showCustomMenu = false }) {
            SheetMenuCard {
                SheetMenuItem(
                    icon = Icons.Default.Edit,
                    label = stringResource(R.string.edit_exercise),
                    onClick = {
                        showCustomMenu = false
                        onEditCustomExercise(exercise.id)
                    }
                )
                HorizontalDivider(color = colors.divider)
                SheetMenuItem(
                    icon = Icons.Default.Delete,
                    label = stringResource(R.string.delete_exercise),
                    isDestructive = true,
                    onClick = {
                        showCustomMenu = false
                        showDeleteConfirm = true
                    }
                )
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = colors.sheetSurface,
            title = { Text(stringResource(R.string.delete_exercise_question), color = colors.textPrimary) },
            text = { Text(stringResource(R.string.confirm_delete, exercise.localizedName), color = colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteCustomExercise(exercise.id)
                }) {
                    Text(stringResource(R.string.action_delete), color = colors.destructiveRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.cancel), color = colors.textSecondary)
                }
            }
        )
    }
}

private fun metricsForExerciseType(type: ExerciseType): List<SummaryMetric> = when (type) {
    ExerciseType.WEIGHT_AND_REPS, ExerciseType.WEIGHTED_BODYWEIGHT -> listOf(
        SummaryMetric.HEAVIEST_WEIGHT,
        SummaryMetric.ONE_REP_MAX,
        SummaryMetric.BEST_SET_VOLUME,
        SummaryMetric.TOTAL_VOLUME
    )
    ExerciseType.BODYWEIGHT_REPS -> listOf(
        SummaryMetric.MAX_REPS,
        SummaryMetric.TOTAL_REPS
    )
    ExerciseType.ASSISTED_BODYWEIGHT -> listOf(
        SummaryMetric.LOWEST_ASSISTANCE,
        SummaryMetric.MAX_REPS,
        SummaryMetric.TOTAL_REPS
    )
    ExerciseType.DURATION -> listOf(
        SummaryMetric.LONGEST_DURATION,
        SummaryMetric.TOTAL_DURATION
    )
    ExerciseType.DURATION_AND_WEIGHT -> listOf(
        SummaryMetric.HEAVIEST_WEIGHT,
        SummaryMetric.LONGEST_DURATION,
        SummaryMetric.BEST_WORK
    )
    ExerciseType.DISTANCE_AND_DURATION -> listOf(
        SummaryMetric.LONGEST_DISTANCE,
        SummaryMetric.LONGEST_DURATION,
        SummaryMetric.BEST_PACE
    )
    ExerciseType.WEIGHT_AND_DISTANCE -> listOf(
        SummaryMetric.HEAVIEST_WEIGHT,
        SummaryMetric.LONGEST_DISTANCE,
        SummaryMetric.BEST_WORK
    )
}

private fun computeSessionMetricValue(
    exercise: Exercise,
    metric: SummaryMetric,
    sets: List<com.carbonlift.app.data.model.WorkoutSet>,
    prefs: UserPreferences,
    bodyWeightKg: Double?
): Float? {
    if (sets.isEmpty()) return null
    return when (metric) {
        SummaryMetric.HEAVIEST_WEIGHT -> sets.maxOfOrNull { it.weightKg ?: 0.0 }
            ?.let { UnitFormatter.kgToDisplay(it, prefs.weightUnit).toFloat() }
        SummaryMetric.ONE_REP_MAX -> sets.maxOfOrNull {
            UnitFormatter.calculateEpley1Rm(it.weightKg ?: 0.0, it.reps ?: 0)
        }?.let { UnitFormatter.kgToDisplay(it, prefs.weightUnit).toFloat() }
        SummaryMetric.BEST_SET_VOLUME -> sets.maxOfOrNull(exercise::loggedSetVolumeKg)
            ?.let { UnitFormatter.kgToDisplay(it, prefs.weightUnit).toFloat() }
        SummaryMetric.TOTAL_VOLUME -> sets.sumOf { exercise.setVolumeKg(it, bodyWeightKg) }
            .let { UnitFormatter.kgToDisplay(it, prefs.weightUnit).toFloat() }
        SummaryMetric.MAX_REPS -> sets.maxOfOrNull { it.reps ?: 0 }?.toFloat()
        SummaryMetric.TOTAL_REPS -> sets.sumOf { it.reps ?: 0 }.toFloat()
        SummaryMetric.LOWEST_ASSISTANCE -> sets.mapNotNull { it.weightKg }.minOrNull()
            ?.let { UnitFormatter.kgToDisplay(it, prefs.weightUnit).toFloat() }
        SummaryMetric.LONGEST_DURATION -> sets.maxOfOrNull { it.durationSeconds ?: 0 }?.toFloat()
        SummaryMetric.TOTAL_DURATION -> sets.sumOf { it.durationSeconds ?: 0 }.toFloat()
        SummaryMetric.LONGEST_DISTANCE -> sets.maxOfOrNull { it.distanceKm ?: 0.0 }
            ?.let { UnitFormatter.kmToDisplay(it, prefs.distanceUnit).toFloat() }
        SummaryMetric.BEST_PACE -> sets.mapNotNull { s ->
            val d = UnitFormatter.kmToDisplay(s.distanceKm ?: 0.0, prefs.distanceUnit)
            val t = (s.durationSeconds ?: 0) / 60.0
            if (d > 0 && t > 0) (t / d).toFloat() else null
        }.minOrNull()
        SummaryMetric.BEST_WORK -> when (exercise.exerciseType) {
            ExerciseType.DURATION_AND_WEIGHT -> sets.maxOfOrNull {
                UnitFormatter.kgToDisplay(it.weightKg ?: 0.0, prefs.weightUnit) * ((it.durationSeconds ?: 0) / 60.0)
            }?.toFloat()
            else -> sets.maxOfOrNull {
                UnitFormatter.kgToDisplay(it.weightKg ?: 0.0, prefs.weightUnit) *
                    UnitFormatter.kmToDisplay(it.distanceKm ?: 0.0, prefs.distanceUnit)
            }?.toFloat()
        }
    }
}

@Composable
private fun formatMetricValue(metric: SummaryMetric, value: Float, prefs: UserPreferences): String {
    return when (metric) {
        SummaryMetric.HEAVIEST_WEIGHT, SummaryMetric.ONE_REP_MAX,
        SummaryMetric.BEST_SET_VOLUME, SummaryMetric.TOTAL_VOLUME ->
            "${UnitFormatter.formatNumber(value.toDouble())} ${prefs.weightUnit.label}"
        SummaryMetric.LOWEST_ASSISTANCE ->
            "-${UnitFormatter.formatNumber(value.toDouble())} ${prefs.weightUnit.label}"
        SummaryMetric.MAX_REPS, SummaryMetric.TOTAL_REPS -> stringResource(R.string.rep_count, value.toInt())
        SummaryMetric.LONGEST_DURATION, SummaryMetric.TOTAL_DURATION -> UnitFormatter.formatDurationShort(value.toInt())
        SummaryMetric.LONGEST_DISTANCE -> "${UnitFormatter.formatNumber(value.toDouble())} ${prefs.distanceUnit.shortLabel}"
        SummaryMetric.BEST_PACE -> "${UnitFormatter.formatNumber(value.toDouble())} min/${prefs.distanceUnit.shortLabel}"
        SummaryMetric.BEST_WORK -> UnitFormatter.formatNumber(value.toDouble())
    }
}

private fun formatMetricShortAxis(metric: SummaryMetric, value: Float, prefs: UserPreferences): String {
    return when (metric) {
        SummaryMetric.LONGEST_DURATION, SummaryMetric.TOTAL_DURATION -> {
            val sec = value.toInt()
            if (sec < 60) "${sec}s" else "${sec / 60}m"
        }
        SummaryMetric.MAX_REPS, SummaryMetric.TOTAL_REPS -> value.toInt().toString()
        SummaryMetric.LONGEST_DISTANCE -> "${UnitFormatter.formatNumber(value.toDouble())}${prefs.distanceUnit.shortLabel}"
        SummaryMetric.BEST_PACE -> "${UnitFormatter.formatNumber(value.toDouble())} min/${prefs.distanceUnit.shortLabel}"
        SummaryMetric.BEST_WORK -> UnitFormatter.formatNumber(value.toDouble())
        SummaryMetric.LOWEST_ASSISTANCE -> "-${UnitFormatter.formatNumber(value.toDouble())} ${prefs.weightUnit.label}"
        else -> "${UnitFormatter.formatNumber(value.toDouble())} ${prefs.weightUnit.label}"
    }
}

private fun computePersonalRecordRows(
    context: android.content.Context,
    exercise: Exercise,
    sessions: List<Pair<WorkoutWithExercises, List<com.carbonlift.app.data.model.WorkoutSet>>>,
    prefs: UserPreferences
): List<Pair<String, String>> {
    val allSets = sessions.flatMap { it.second }
    if (allSets.isEmpty()) return listOf(context.getString(R.string.no_records_yet) to "-")
    return when (exercise.exerciseType) {
        ExerciseType.WEIGHT_AND_REPS, ExerciseType.WEIGHTED_BODYWEIGHT -> {
            val heaviest = allSets.maxOfOrNull { it.weightKg ?: 0.0 } ?: 0.0
            val best1Rm = allSets.maxOfOrNull { UnitFormatter.calculateEpley1Rm(it.weightKg ?: 0.0, it.reps ?: 0) } ?: 0.0
            val bestSet = allSets.maxByOrNull(exercise::loggedSetVolumeKg)
            val bestSessionVol = sessions.maxOfOrNull { (workout, s) ->
                s.sumOf { exercise.setVolumeKg(it, workout.bodyWeightKg) }
            } ?: 0.0
            listOf(
                context.getString(R.string.heaviest_weight) to UnitFormatter.formatWeight(heaviest, prefs.weightUnit),
                context.getString(R.string.best_1rm) to UnitFormatter.formatWeight(best1Rm, prefs.weightUnit),
                context.getString(R.string.best_set_volume) to (bestSet?.let {
                    val load = "${UnitFormatter.formatWeight(it.weightKg ?: 0.0, prefs.weightUnit)} × ${it.reps ?: 0}"
                    if (exercise.weightPerSide) "2 × $load" else load
                } ?: "-"),
                context.getString(R.string.best_session_volume) to UnitFormatter.formatVolume(bestSessionVol, prefs.weightUnit)
            )
        }
        ExerciseType.BODYWEIGHT_REPS -> {
            val maxReps = allSets.maxOfOrNull { it.reps ?: 0 } ?: 0
            val bestSessionReps = sessions.maxOfOrNull { (_, s) -> s.sumOf { it.reps ?: 0 } } ?: 0
            listOf(
                context.getString(R.string.max_reps_single_set) to context.getString(R.string.rep_count, maxReps),
                context.getString(R.string.best_session_reps) to context.getString(R.string.rep_count, bestSessionReps)
            )
        }
        ExerciseType.ASSISTED_BODYWEIGHT -> {
            val minAssist = allSets.mapNotNull { it.weightKg }.minOrNull() ?: 0.0
            val maxReps = allSets.maxOfOrNull { it.reps ?: 0 } ?: 0
            val bestSessionReps = sessions.maxOfOrNull { (_, s) -> s.sumOf { it.reps ?: 0 } } ?: 0
            listOf(
                context.getString(R.string.lowest_assistance) to "-${UnitFormatter.formatWeight(minAssist, prefs.weightUnit)}",
                context.getString(R.string.max_reps) to context.getString(R.string.rep_count, maxReps),
                context.getString(R.string.best_session_reps) to context.getString(R.string.rep_count, bestSessionReps)
            )
        }
        ExerciseType.DURATION -> {
            val longest = allSets.maxOfOrNull { it.durationSeconds ?: 0 } ?: 0
            val total = sessions.maxOfOrNull { (_, s) -> s.sumOf { it.durationSeconds ?: 0 } } ?: 0
            listOf(
                context.getString(R.string.longest_duration) to UnitFormatter.formatDurationShort(longest),
                context.getString(R.string.best_session_duration) to UnitFormatter.formatDurationShort(total)
            )
        }
        ExerciseType.DURATION_AND_WEIGHT -> {
            val heaviest = allSets.maxOfOrNull { it.weightKg ?: 0.0 } ?: 0.0
            val longest = allSets.maxOfOrNull { it.durationSeconds ?: 0 } ?: 0
            val bestSet = allSets.maxByOrNull {
                UnitFormatter.calculateDurationWeightWork(it.weightKg ?: 0.0, it.durationSeconds ?: 0)
            }
            listOf(
                context.getString(R.string.heaviest_weight) to UnitFormatter.formatWeight(heaviest, prefs.weightUnit),
                context.getString(R.string.longest_duration) to UnitFormatter.formatDurationShort(longest),
                context.getString(R.string.best_set_work) to (bestSet?.let {
                    "${UnitFormatter.formatWeight(it.weightKg ?: 0.0, prefs.weightUnit)} · ${UnitFormatter.formatDurationShort(it.durationSeconds ?: 0)}"
                } ?: "-")
            )
        }
        ExerciseType.DISTANCE_AND_DURATION -> {
            val longestDist = allSets.maxOfOrNull { it.distanceKm ?: 0.0 } ?: 0.0
            val longestDur = allSets.maxOfOrNull { it.durationSeconds ?: 0 } ?: 0
            val fastestSet = allSets.maxByOrNull {
                UnitFormatter.calculateSpeedKmh(it.distanceKm ?: 0.0, it.durationSeconds ?: 0)
            }
            listOf(
                context.getString(R.string.longest_distance) to "${UnitFormatter.formatNumber(UnitFormatter.kmToDisplay(longestDist, prefs.distanceUnit))} ${prefs.distanceUnit.shortLabel}",
                context.getString(R.string.longest_duration) to UnitFormatter.formatDurationShort(longestDur),
                context.getString(R.string.fastest_pace) to (fastestSet?.let {
                    UnitFormatter.formatPace(it.distanceKm ?: 0.0, it.durationSeconds ?: 0, prefs.distanceUnit)
                } ?: "-")
            )
        }
        ExerciseType.WEIGHT_AND_DISTANCE -> {
            val heaviest = allSets.maxOfOrNull { it.weightKg ?: 0.0 } ?: 0.0
            val longestDist = allSets.maxOfOrNull { it.distanceKm ?: 0.0 } ?: 0.0
            val bestSet = allSets.maxByOrNull {
                UnitFormatter.calculateCarryWork(it.weightKg ?: 0.0, it.distanceKm ?: 0.0)
            }
            listOf(
                context.getString(R.string.heaviest_weight) to UnitFormatter.formatWeight(heaviest, prefs.weightUnit),
                context.getString(R.string.longest_distance) to "${UnitFormatter.formatNumber(UnitFormatter.kmToDisplay(longestDist, prefs.distanceUnit))} ${prefs.distanceUnit.shortLabel}",
                context.getString(R.string.best_set_work) to (bestSet?.let {
                    "${UnitFormatter.formatWeight(it.weightKg ?: 0.0, prefs.weightUnit)} · ${UnitFormatter.formatNumber(UnitFormatter.kmToDisplay(it.distanceKm ?: 0.0, prefs.distanceUnit))} ${prefs.distanceUnit.shortLabel}"
                } ?: "-")
            )
        }
    }
}

private fun computeRepPersonalBests(
    type: ExerciseType,
    sessions: List<Pair<WorkoutWithExercises, List<com.carbonlift.app.data.model.WorkoutSet>>>,
    prefs: UserPreferences
): List<Pair<Int, String>> {
    val allSets = sessions.flatMap { it.second }.filter { (it.reps ?: 0) > 0 }
    return allSets
        .groupBy { it.reps!! }
        .entries
        .sortedBy { it.key }
        .mapNotNull { (reps, sets) ->
            when (type) {
                ExerciseType.WEIGHT_AND_REPS -> {
                    val best = sets.maxOfOrNull { it.weightKg ?: 0.0 } ?: 0.0
                    reps to UnitFormatter.formatWeight(best, prefs.weightUnit)
                }
                ExerciseType.WEIGHTED_BODYWEIGHT -> {
                    val best = sets.maxOfOrNull { it.weightKg ?: 0.0 } ?: 0.0
                    reps to "+${UnitFormatter.formatWeight(best, prefs.weightUnit)}"
                }
                ExerciseType.ASSISTED_BODYWEIGHT -> {
                    val best = sets.mapNotNull { it.weightKg }.minOrNull() ?: 0.0
                    reps to "-${UnitFormatter.formatWeight(best, prefs.weightUnit)}"
                }
                else -> null
            }
        }
}
