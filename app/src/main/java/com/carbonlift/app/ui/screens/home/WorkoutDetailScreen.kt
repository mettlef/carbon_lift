package com.carbonlift.app.ui.screens.home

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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.carbonlift.app.R
import com.carbonlift.app.data.model.ExerciseType
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.data.model.SetType
import com.carbonlift.app.data.model.UnitFormatter
import com.carbonlift.app.data.model.UserPreferences
import com.carbonlift.app.data.model.WorkoutExerciseItem
import com.carbonlift.app.data.model.WorkoutWithExercises
import com.carbonlift.app.data.model.localizedName
import com.carbonlift.app.ui.components.CarbonLiftModalSheet
import com.carbonlift.app.ui.components.DateFormatters
import com.carbonlift.app.ui.components.ExerciseAvatar
import com.carbonlift.app.ui.components.SheetMenuCard
import com.carbonlift.app.ui.components.SheetMenuItem
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors
import kotlin.math.roundToInt

@Composable
fun WorkoutDetailScreen(
    workout: WorkoutWithExercises?,
    preferences: UserPreferences,
    onBack: () -> Unit,
    onEditWorkout: (WorkoutWithExercises) -> Unit,
    onDeleteWorkout: (Long) -> Unit,
    onOpenExercise: (Long) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showAllMuscles by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Top App Bar (Page 3)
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
                text = stringResource(R.string.workout_detail),
                color = colors.textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            if (workout != null) {
                IconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Default.MoreHoriz, contentDescription = stringResource(R.string.options), tint = colors.textPrimary)
                }
            }
        }
        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)

        if (workout == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.workout_not_found), color = colors.textSecondary)
            }
            return@Column
        }

        val muscleSplits = remember(workout) { computeMuscleSplit(workout) }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Text(
                        text = workout.name,
                        color = colors.textPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = DateFormatters.formatFullDateTime(workout.startedAtMillis),
                        color = colors.textSecondary,
                        fontSize = 13.sp
                    )
                    if (workout.description.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(workout.description, color = colors.textPrimary, fontSize = 14.sp)
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        DetailStat(stringResource(R.string.time), UnitFormatter.formatDurationCompact(workout.durationSeconds))
                        DetailStat(stringResource(R.string.volume), UnitFormatter.formatVolume(workout.totalVolumeKg, preferences.weightUnit))
                        DetailStat(stringResource(R.string.sets), workout.totalCompletedSets.toString())
                        Column {
                            Text(stringResource(R.string.records), color = colors.textSecondary, fontSize = 12.sp)
                            Spacer(Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (workout.totalRecords > 0) {
                                    Icon(
                                        imageVector = Icons.Default.EmojiEvents,
                                        contentDescription = null,
                                        tint = colors.warmupAmber,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                }
                                Text(
                                    text = workout.totalRecords.toString(),
                                    color = colors.textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    if (workout.mediaUris.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(workout.mediaUris) { uri ->
                                AsyncImage(
                                    model = uri,
                                    contentDescription = stringResource(R.string.workout_media),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(110.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surfaceElevated)
                                )
                            }
                        }
                    }
                }
                Box(modifier = Modifier.fillMaxWidth().height(8.dp).background(colors.stripeAlternate))
            }

            // Muscle Split Section (Page 3)
            if (muscleSplits.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Text(
                            text = stringResource(R.string.muscle_split),
                            color = colors.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(12.dp))
                        val visible = if (showAllMuscles) muscleSplits else muscleSplits.take(3)
                        visible.forEach { (muscle, pct) ->
                            Text(stringResource(muscle.displayNameRes), color = colors.textSecondary, fontSize = 13.sp)
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(colors.surfaceElevated)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(fraction = (pct / 100f).coerceIn(0.03f, 1f))
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(colors.primaryBlue)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "$pct%",
                                    color = colors.textSecondary,
                                    fontSize = 12.sp,
                                    modifier = Modifier.width(34.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                        if (muscleSplits.size > 3) {
                            Text(
                                text = if (showAllMuscles) stringResource(R.string.show_less) else stringResource(R.string.show_more_count, muscleSplits.size - 3),
                                color = colors.primaryBlue,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.clickable { showAllMuscles = !showAllMuscles }
                            )
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(8.dp).background(colors.stripeAlternate))
                }
            }

            // Workout Header + Edit Workout link
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.workout),
                        color = colors.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(R.string.edit_workout),
                        color = colors.primaryBlue,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.clickable { onEditWorkout(workout) }
                    )
                }
            }

            items(workout.exercises, key = { "${it.id}_${it.sortOrder}" }) { exItem ->
                WorkoutDetailExerciseBlock(
                    item = exItem,
                    preferences = preferences,
                    onOpenExercise = { onOpenExercise(exItem.exercise.id) }
                )
            }
        }
    }

    if (showMenu && workout != null) {
        CarbonLiftModalSheet(onDismiss = { showMenu = false }) {
            SheetMenuCard {
                SheetMenuItem(
                    icon = Icons.Default.Edit,
                    label = stringResource(R.string.edit_workout),
                    onClick = {
                        showMenu = false
                        onEditWorkout(workout)
                    }
                )
                HorizontalDivider(color = colors.divider)
                SheetMenuItem(
                    icon = Icons.Default.Close,
                    label = stringResource(R.string.delete_workout),
                    isDestructive = true,
                    onClick = {
                        showMenu = false
                        showDeleteConfirm = true
                    }
                )
            }
        }
    }

    if (showDeleteConfirm && workout != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = colors.sheetSurface,
            title = { Text(stringResource(R.string.delete_workout_question), color = colors.textPrimary) },
            text = { Text(stringResource(R.string.confirm_permanent_delete, workout.name), color = colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteWorkout(workout.id)
                    onBack()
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

@Composable
private fun WorkoutDetailExerciseBlock(
    item: WorkoutExerciseItem,
    preferences: UserPreferences,
    onOpenExercise: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenExercise)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExerciseAvatar(exercise = item.exercise, size = 38.dp)
            Spacer(Modifier.width(12.dp))
            Text(
                text = item.exercise.localizedName,
                color = colors.primaryBlue,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (item.routineNoteSnapshot.isNotBlank()) {
            Text(
                text = stringResource(R.string.routine_note_value, item.routineNoteSnapshot),
                color = colors.textSecondary,
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )
        }
        if (item.workoutNote.isNotBlank()) {
            Text(
                text = stringResource(R.string.note_value, item.workoutNote),
                color = colors.textSecondary,
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Text(stringResource(R.string.set_header), color = colors.textTertiary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(46.dp))
            Text(
                text = columnHeaderLabel(item.exercise.exerciseType),
                color = colors.textTertiary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        var normalIndex = 0
        item.sets.forEachIndexed { idx, set ->
            val setLabel = if (set.setType == SetType.WARMUP) {
                "W"
            } else {
                normalIndex++
                normalIndex.toString()
            }
            val bg = if (idx % 2 == 1) colors.stripeAlternate else colors.background
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bg)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = setLabel,
                    color = if (set.setType == SetType.WARMUP) colors.warmupAmber else colors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(46.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = UnitFormatter.formatSetSummary(
                            item.exercise.exerciseType,
                            set,
                            preferences.weightUnit,
                            preferences.distanceUnit
                        ),
                        color = colors.textPrimary,
                        fontSize = 15.sp
                    )
                    if (set.prBadges.isNotEmpty()) {
                        Spacer(Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            set.prBadges.forEach { badge ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.EmojiEvents,
                                        contentDescription = null,
                                        tint = colors.warmupAmber,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = stringResource(badge.labelRes),
                                        color = colors.warmupAmber,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
                if (set.rpe != null) {
                    Text(
                        text = "RPE ${UnitFormatter.formatNumber(set.rpe)}",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailStat(label: String, value: String) {
    val colors = LocalCarbonLiftColors.current
    Column {
        Text(label, color = colors.textSecondary, fontSize = 12.sp)
        Spacer(Modifier.height(2.dp))
        Text(value, color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun columnHeaderLabel(type: ExerciseType): String = when (type) {
    ExerciseType.WEIGHT_AND_REPS -> stringResource(R.string.weight_reps_header)
    ExerciseType.BODYWEIGHT_REPS -> stringResource(R.string.reps_header)
    ExerciseType.WEIGHTED_BODYWEIGHT -> stringResource(R.string.weighted_reps_header)
    ExerciseType.ASSISTED_BODYWEIGHT -> stringResource(R.string.assisted_reps_header)
    ExerciseType.DURATION -> stringResource(R.string.duration_header)
    ExerciseType.DURATION_AND_WEIGHT -> stringResource(R.string.weight_duration_header)
    ExerciseType.DISTANCE_AND_DURATION -> stringResource(R.string.distance_duration_header)
    ExerciseType.WEIGHT_AND_DISTANCE -> stringResource(R.string.weight_distance_header)
}

private fun computeMuscleSplit(workout: WorkoutWithExercises): List<Pair<MuscleGroup, Int>> {
    val weights = mutableMapOf<MuscleGroup, Double>()
    for (ex in workout.exercises) {
        val setCount = ex.sets.count { it.isCompleted }.coerceAtLeast(1)
        val primary = ex.exercise.primaryMuscle
        weights[primary] = (weights[primary] ?: 0.0) + setCount.toDouble()
        for (sec in ex.exercise.secondaryMuscles) {
            weights[sec] = (weights[sec] ?: 0.0) + setCount * 0.5
        }
    }
    val total = weights.values.sum()
    if (total <= 0.0) return emptyList()
    return weights.entries
        .sortedByDescending { it.value }
        .map { (m, v) -> m to ((v / total) * 100.0).roundToInt().coerceAtLeast(1) }
}
