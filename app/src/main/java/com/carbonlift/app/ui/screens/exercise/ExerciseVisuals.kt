package com.carbonlift.app.ui.screens.exercise

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.carbonlift.app.R
import com.carbonlift.app.data.model.Exercise
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.data.model.localizedName
import com.carbonlift.app.ui.components.CarbonLiftModalSheet
import com.carbonlift.app.ui.components.MuscleBodyPair
import com.carbonlift.app.ui.components.exerciseMuscleTint
import com.carbonlift.app.ui.components.rememberGifImageLoader
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors

@Composable
internal fun ExerciseVisuals(exercise: Exercise, highlights: Map<MuscleGroup, Float>) {
    val colors = LocalCarbonLiftColors.current
    var expanded by rememberSaveable(exercise.id) { mutableStateOf(false) }
    var mediaFailed by remember(exercise.imageUri) { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val panel = Modifier.weight(1f).height(190.dp).clip(shape)
        if (!exercise.imageUri.isNullOrBlank() && !mediaFailed) {
            AsyncImage(
                model = exercise.imageUri,
                imageLoader = rememberGifImageLoader(),
                contentDescription = exercise.localizedName,
                contentScale = ContentScale.Fit,
                onError = { mediaFailed = true },
                modifier = panel.background(Color.White)
            )
        }
        BoxWithConstraints(
            modifier = panel.background(colors.surface)
                .clickable(role = Role.Button) { expanded = true },
            contentAlignment = Alignment.Center
        ) {
            MuscleBodyPair(highlights, height = minOf(maxWidth, 160.dp))
            Icon(
                Icons.Default.Fullscreen,
                contentDescription = stringResource(R.string.expand_muscle_diagram),
                tint = colors.textSecondary,
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(20.dp)
            )
        }
    }

    if (expanded) {
        CarbonLiftModalSheet(
            onDismiss = { expanded = false },
            title = stringResource(R.string.muscles_worked)
        ) {
            MuscleExplorer(exercise, highlights)
        }
    }
}

@Composable
private fun MuscleExplorer(exercise: Exercise, highlights: Map<MuscleGroup, Float>) {
    var selected by rememberSaveable(exercise.id) { mutableStateOf<MuscleGroup?>(null) }
    val visible = if (selected == null) highlights else highlights.filterKeys { it == selected }
    val controls: @Composable () -> Unit = {
        MuscleFilters(exercise, highlights, selected) { selected = it }
    }

    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        if (maxWidth >= 480.dp && maxHeight < 540.dp) {
            val diagramHeight = minOf(maxHeight, maxWidth * 0.45f)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                MuscleBodyPair(visible, height = diagramHeight)
                controls()
            }
        } else {
            val diagramHeight = minOf(maxWidth, maxHeight * 0.6f, 340.dp)
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                MuscleBodyPair(visible, height = diagramHeight)
                Spacer(Modifier.height(16.dp))
                controls()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MuscleFilters(
    exercise: Exercise,
    highlights: Map<MuscleGroup, Float>,
    selected: MuscleGroup?,
    onSelect: (MuscleGroup?) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    val muscles = highlights.keys.filter { it != MuscleGroup.OTHER }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (muscles.size < 2) {
            MuscleLegend(exercise, highlights)
            return@Column
        }

        // Keep the key and controls in place when switching between muscles.
        val primary = exercise.primaryMuscle
        fun tint(muscle: MuscleGroup) = exerciseMuscleTint(colors.primaryBlue, muscle, highlights.getValue(muscle))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally)) {
            if (primary in muscles) {
                LegendRow(tint(primary), stringResource(R.string.muscle_primary))
            }
            LegendRow(tint(muscles.first { it != primary }), stringResource(R.string.muscle_secondary))
        }
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            for (muscle in listOf(null) + muscles) {
                val active = selected == muscle
                val label = stringResource(muscle?.displayNameRes ?: R.string.all_muscles)
                val description = when (muscle) {
                    null -> label
                    primary -> stringResource(R.string.primary_muscle_value, label)
                    else -> stringResource(R.string.secondary_muscle_value, label)
                }
                FilterChip(
                    selected = active,
                    onClick = { onSelect(if (active) null else muscle) },
                    label = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (muscle != null) {
                                Spacer(Modifier.size(9.dp).background(tint(muscle), CircleShape))
                            }
                            Text(label, Modifier.clearAndSetSemantics { contentDescription = description })
                        }
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.primaryBlueMuted,
                        selectedLabelColor = colors.textPrimary,
                        containerColor = colors.surfaceElevated,
                        labelColor = colors.textPrimary
                    ),
                    border = if (active) BorderStroke(1.dp, colors.primaryBlue) else null
                )
            }
        }
    }
}

@Composable
internal fun MuscleLegend(exercise: Exercise, highlights: Map<MuscleGroup, Float>) {
    val context = LocalContext.current
    val blue = LocalCarbonLiftColors.current.primaryBlue
    val primary = exercise.primaryMuscle
    val secondary = highlights.keys.filter { it != primary }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LegendRow(
            exerciseMuscleTint(blue, primary, highlights.getValue(primary)),
            stringResource(R.string.primary_muscle_value, stringResource(primary.displayNameRes))
        )
        if (secondary.isNotEmpty()) {
            val first = secondary.first()
            val names = secondary.joinToString(", ") { context.getString(it.displayNameRes) }
            LegendRow(
                exerciseMuscleTint(blue, first, highlights.getValue(first)),
                stringResource(R.string.secondary_muscle_value, names)
            )
        }
    }
}

@Composable
private fun LegendRow(tint: Color, label: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Spacer(Modifier.padding(top = 6.dp).size(9.dp).background(tint, CircleShape))
        Text(label, color = LocalCarbonLiftColors.current.textSecondary, fontSize = 14.sp, lineHeight = 20.sp)
    }
}
