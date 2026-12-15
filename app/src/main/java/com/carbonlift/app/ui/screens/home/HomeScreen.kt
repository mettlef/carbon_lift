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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.carbonlift.app.R
import com.carbonlift.app.data.model.UnitFormatter
import com.carbonlift.app.data.model.UserPreferences
import com.carbonlift.app.data.model.WorkoutWithExercises
import com.carbonlift.app.data.model.localizedName
import com.carbonlift.app.ui.components.CarbonLiftModalSheet
import com.carbonlift.app.ui.components.DateFormatters
import com.carbonlift.app.ui.components.ExerciseAvatar
import com.carbonlift.app.ui.components.SheetMenuCard
import com.carbonlift.app.ui.components.SheetMenuItem
import com.carbonlift.app.ui.savedMuscleCounts
import com.carbonlift.app.ui.screens.workout.WorkoutMuscleButton
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors

/**
 * Home Workout Feed matching Page 1 & Page 2:
 * - Clean "Home" header (no Discover/search/notifications)
 * - Full-bleed CarbonLift workout cards separated by subtle dark bands
 * - Workout title, relative date, Time | Volume | Records, first 3 exercises + "See N more exercises"
 * - 3-dot menu with ONLY Edit Workout and Delete Workout
 */
@Composable
fun HomeScreen(
    workouts: List<WorkoutWithExercises>,
    preferences: UserPreferences,
    onOpenWorkoutDetail: (Long) -> Unit,
    onEditWorkout: (WorkoutWithExercises) -> Unit,
    onDeleteWorkout: (Long) -> Unit,
    onGoToWorkoutTab: () -> Unit = {}
) {
    val colors = LocalCarbonLiftColors.current
    var menuWorkout by remember { mutableStateOf<WorkoutWithExercises?>(null) }
    var confirmDeleteWorkout by remember { mutableStateOf<WorkoutWithExercises?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Top App Bar (Page 1 exact height & typography)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.home),
                color = colors.textPrimary,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )
        }
        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)

        if (workouts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.FitnessCenter,
                        contentDescription = null,
                        tint = colors.textTertiary,
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.no_workouts_logged_yet),
                        color = colors.textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.empty_log_hint),
                        color = colors.textSecondary,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = onGoToWorkoutTab,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        Text(stringResource(R.string.start_a_workout), color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(workouts, key = { it.id }) { workout ->
                    WorkoutFeedCard(
                        workout = workout,
                        preferences = preferences,
                        onClick = { onOpenWorkoutDetail(workout.id) },
                        onMoreClick = { menuWorkout = workout }
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .background(colors.stripeAlternate)
                    )
                }
            }
        }
    }

    // 3-dot bottom sheet: ONLY Edit Workout & Delete Workout (Page 2 filtered)
    menuWorkout?.let { w ->
        CarbonLiftModalSheet(onDismiss = { menuWorkout = null }) {
            SheetMenuCard {
                SheetMenuItem(
                    icon = Icons.Default.Edit,
                    label = stringResource(R.string.edit_workout),
                    onClick = {
                        menuWorkout = null
                        onEditWorkout(w)
                    }
                )
                HorizontalDivider(color = colors.divider)
                SheetMenuItem(
                    icon = Icons.Default.Close,
                    label = stringResource(R.string.delete_workout),
                    isDestructive = true,
                    onClick = {
                        menuWorkout = null
                        confirmDeleteWorkout = w
                    }
                )
            }
        }
    }

    confirmDeleteWorkout?.let { w ->
        AlertDialog(
            onDismissRequest = { confirmDeleteWorkout = null },
            containerColor = colors.sheetSurface,
            title = { Text(stringResource(R.string.delete_workout_question), color = colors.textPrimary) },
            text = {
                Text(
                    stringResource(R.string.confirm_delete_workout, w.name),
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteWorkout(w.id)
                    confirmDeleteWorkout = null
                }) {
                    Text(stringResource(R.string.action_delete), color = colors.destructiveRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteWorkout = null }) {
                    Text(stringResource(R.string.cancel), color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun WorkoutFeedCard(
    workout: WorkoutWithExercises,
    preferences: UserPreferences,
    onClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        // Title + Relative Date + 3 dots
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = workout.name,
                    color = colors.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = DateFormatters.formatRelativeOrDate(workout.startedAtMillis),
                    color = colors.textSecondary,
                    fontSize = 12.sp
                )
            }
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MoreHoriz,
                    contentDescription = stringResource(R.string.workout_options),
                    tint = colors.textSecondary
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        val muscleCounts = remember(workout) { savedMuscleCounts(listOf(workout)) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatColumn(
                label = stringResource(R.string.time),
                value = UnitFormatter.formatDurationCompact(workout.durationSeconds)
            )
            StatColumn(
                label = stringResource(R.string.volume),
                value = UnitFormatter.formatVolume(workout.totalVolumeKg, preferences.weightUnit)
            )
            Column {
                Text(stringResource(R.string.records), color = colors.textSecondary, fontSize = 12.sp)
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (workout.totalRecords > 0) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = stringResource(R.string.records),
                            tint = colors.warmupAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = workout.totalRecords.toString(),
                        color = colors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
            WorkoutMuscleButton(muscleCounts)
        }

        if (workout.mediaUris.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(workout.mediaUris) { uri ->
                    AsyncImage(
                        model = uri,
                        contentDescription = stringResource(R.string.workout_media),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surfaceElevated)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
        Spacer(Modifier.height(10.dp))

        // First 3 exercises matching Page 1
        val preview = workout.exercises.take(3)
        preview.forEach { ex ->
            val completedCount = ex.sets.count { it.isCompleted }.let { if (it == 0) ex.sets.size else it }
            val setWord = if (completedCount == 1) stringResource(R.string.single_set) else stringResource(R.string.multiple_sets)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExerciseAvatar(exercise = ex.exercise, size = 46.dp)
                Spacer(Modifier.width(14.dp))
                Text(
                    text = "$completedCount $setWord ${ex.exercise.localizedName}",
                    color = colors.textPrimary,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        val remaining = workout.exercises.size - 3
        if (remaining > 0) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = pluralStringResource(R.plurals.more_exercises, remaining, remaining),
                color = colors.textSecondary,
                fontSize = 13.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
private fun StatColumn(label: String, value: String) {
    val colors = LocalCarbonLiftColors.current
    Column {
        Text(label, color = colors.textSecondary, fontSize = 12.sp)
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            color = colors.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Normal
        )
    }
}
