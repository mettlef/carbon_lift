package com.carbonlift.app.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonlift.app.R
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.data.model.WorkoutWithExercises
import com.carbonlift.app.data.model.localizedName
import com.carbonlift.app.ui.ExerciseContribution
import com.carbonlift.app.ui.components.CarbonLiftModalSheet
import com.carbonlift.app.ui.components.ExerciseAvatar
import com.carbonlift.app.ui.components.MuscleAvatarBadge
import com.carbonlift.app.ui.components.muscleTint
import com.carbonlift.app.ui.formatMuscleSets
import com.carbonlift.app.ui.muscleBreakdown
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors

@Composable
internal fun MuscleBreakdownSheet(
    muscle: MuscleGroup,
    workouts: List<WorkoutWithExercises>,
    period: String,
    onOpenExercise: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    val entries = remember(muscle, workouts) { muscleBreakdown(workouts, muscle) }
    CarbonLiftModalSheet(onDismiss = onDismiss) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MuscleAvatarBadge(muscle, Modifier.size(48.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(muscle.displayNameRes), color = colors.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(period, color = colors.textSecondary, fontSize = 14.sp)
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, stringResource(R.string.close), tint = colors.textSecondary)
            }
        }
        HorizontalDivider(color = colors.divider)
        LazyColumn(Modifier.fillMaxWidth()) {
            if (entries.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.no_weighted_sets_in_period),
                        modifier = Modifier.padding(20.dp),
                        fontSize = 15.sp,
                        color = colors.textSecondary
                    )
                }
            } else {
                item {
                    MuscleContributionTotals(entries)
                    Row(
                        Modifier.fillMaxWidth().background(colors.surfaceElevated)
                            .padding(start = 16.dp, end = 42.dp, top = 8.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(stringResource(R.string.exercises), color = colors.textSecondary, fontSize = 13.sp)
                        Text(stringResource(R.string.weighted_sets), color = colors.textSecondary, fontSize = 13.sp)
                    }
                }
                items(entries, key = { it.exercise.id }) { entry ->
                    ContributionRow(entry, onOpenExercise)
                    HorizontalDivider(color = colors.divider, thickness = 0.5.dp, modifier = Modifier.padding(start = 68.dp))
                }
                item {
                    Text(
                        stringResource(R.string.muscle_set_weights),
                        modifier = Modifier.padding(16.dp),
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun MuscleContributionTotals(entries: List<ExerciseContribution>) {
    val colors = LocalCarbonLiftColors.current
    val primary = entries.fold(0f) { sum, entry -> sum + entry.primarySets }
    val secondary = entries.fold(0f) { sum, entry -> sum + entry.secondarySets }
    val secondaryColor = muscleTint(colors.primaryBlue, 0.45f)
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.total_weighted_sets), modifier = Modifier.weight(1f),
                color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium
            )
            Text(formatMuscleSets(primary + secondary), color = colors.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(5.dp))) {
            if (primary > 0) Spacer(Modifier.weight(primary).height(9.dp).background(colors.primaryBlue))
            if (secondary > 0) Spacer(Modifier.weight(secondary).height(9.dp).background(secondaryColor))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RoleLabel(colors.primaryBlue, stringResource(R.string.muscle_primary), Modifier.weight(1f), primary)
            RoleLabel(secondaryColor, stringResource(R.string.muscle_secondary), Modifier.weight(1f), secondary)
        }
    }
}

@Composable
private fun RoleLabel(tint: Color, label: String, modifier: Modifier = Modifier, sets: Float? = null) {
    val colors = LocalCarbonLiftColors.current
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(tint, CircleShape))
        Text(label, color = colors.textSecondary, fontSize = 13.sp, modifier = Modifier.weight(1f, fill = false))
        if (sets != null) {
            Text(formatMuscleSets(sets), color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ContributionRow(entry: ExerciseContribution, onOpenExercise: (Long) -> Unit) {
    val colors = LocalCarbonLiftColors.current
    val mixed = entry.primarySets > 0 && entry.secondarySets > 0
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpenExercise(entry.exercise.id) }
            .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ExerciseAvatar(entry.exercise, size = 42.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(entry.exercise.localizedName, color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            if (entry.primarySets > 0) {
                RoleLabel(colors.primaryBlue, stringResource(R.string.muscle_primary), sets = entry.primarySets.takeIf { mixed })
            }
            if (entry.secondarySets > 0) {
                RoleLabel(
                    muscleTint(colors.primaryBlue, 0.45f),
                    stringResource(R.string.muscle_secondary),
                    sets = entry.secondarySets.takeIf { mixed }
                )
            }
        }
        Text(formatMuscleSets(entry.weightedSets), color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
    }
}
