package com.carbonlift.app.ui.screens.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonlift.app.R
import com.carbonlift.app.data.model.ActiveExerciseUiState
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.data.model.UnitFormatter
import com.carbonlift.app.ui.components.CarbonLiftModalSheet
import com.carbonlift.app.ui.components.MuscleBodyPair
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors

/** Include planned muscles at zero. Secondary muscles get half credit, as in the radar chart. */
internal fun workoutMuscleCounts(exercises: List<ActiveExerciseUiState>): Map<MuscleGroup, Float> =
    buildMap {
        for (item in exercises) {
            val completed = item.sets.count { it.isCompleted }.toFloat()
            val primary = item.exercise.primaryMuscle
            put(primary, getOrDefault(primary, 0f) + completed)
            for (secondary in item.exercise.secondaryMuscles.distinct()) {
                if (secondary != primary) put(secondary, getOrDefault(secondary, 0f) + completed * 0.5f)
            }
        }
    }

@Composable
internal fun WorkoutMuscleButton(exercises: List<ActiveExerciseUiState>) {
    val title = stringResource(R.string.muscle_distribution)
    val counts = remember(exercises) { workoutMuscleCounts(exercises) }
    val intensities = remember(counts) {
        val max = (counts.values.maxOrNull() ?: 0f).coerceAtLeast(1f)
        counts.mapValues { it.value / max }
    }
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button) { expanded = true }
            .semantics { contentDescription = title }
            .heightIn(min = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        MuscleBodyPair(intensities, height = 44.dp)
    }

    if (expanded) {
        val colors = LocalCarbonLiftColors.current
        CarbonLiftModalSheet(onDismiss = { expanded = false }, title = title) {
            HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                MuscleBodyPair(intensities, modifier = Modifier.padding(vertical = 14.dp), height = 204.dp)
                if (counts.isEmpty()) {
                    Text(
                        stringResource(R.string.no_exercises_yet),
                        color = colors.textSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    MuscleSetTable(counts, intensities)
                }
            }
        }
    }
}

@Composable
private fun MuscleSetTable(counts: Map<MuscleGroup, Float>, intensities: Map<MuscleGroup, Float>) {
    val colors = LocalCarbonLiftColors.current
    Row(
        modifier = Modifier.fillMaxWidth().background(colors.surfaceElevated)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(stringResource(R.string.muscle), fontSize = 14.sp, color = colors.textSecondary)
        Text(stringResource(R.string.completed_sets), fontSize = 14.sp, color = colors.textSecondary)
    }
    val entries = counts.entries.sortedWith(
        compareByDescending<Map.Entry<MuscleGroup, Float>> { it.value }.thenBy { it.key }
    )
    for ((muscle, count) in entries) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                .semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                stringResource(muscle.displayNameRes),
                modifier = Modifier.weight(1f),
                fontSize = 15.sp
            )
            Box(modifier = Modifier.weight(1.3f)) {
                Box(
                    modifier = Modifier.fillMaxWidth(intensities.getValue(muscle))
                        .height(12.dp).background(colors.primaryBlue, RoundedCornerShape(3.dp))
                )
            }
            Text(
                UnitFormatter.formatNumber(count.toDouble()),
                fontSize = 15.sp,
                textAlign = TextAlign.End,
                modifier = Modifier.widthIn(min = 36.dp)
            )
        }
    }
}
