package com.carbonlift.app.ui

import com.carbonlift.app.data.model.ActiveExerciseUiState
import com.carbonlift.app.data.model.Exercise
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.data.model.RadarCategory
import com.carbonlift.app.data.model.SetType
import com.carbonlift.app.data.model.WorkoutWithExercises
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.sqrt

private fun SetType.credit(completed: Boolean): Float = when {
    !completed -> 0f
    this == SetType.WARMUP -> 0.5f
    else -> 1f
}

private fun MutableMap<MuscleGroup, Float>.addExercise(exercise: Exercise, credit: Float) {
    val primary = exercise.primaryMuscle
    put(primary, getOrDefault(primary, 0f) + credit)
    for (secondary in exercise.secondaryMuscles.distinct()) {
        if (secondary != primary) put(secondary, getOrDefault(secondary, 0f) + credit * 0.25f)
    }
}

// Planned muscles stay visible at zero in the live workout.
internal fun workoutMuscleCounts(exercises: List<ActiveExerciseUiState>): Map<MuscleGroup, Float> =
    buildMap {
        for (item in exercises) {
            val credit = item.sets.fold(0f) { sum, set -> sum + set.setType.credit(set.isCompleted) }
            addExercise(item.exercise, credit)
        }
    }

internal fun savedMuscleCounts(workouts: List<WorkoutWithExercises>): Map<MuscleGroup, Float> =
    buildMap {
        for (workout in workouts) {
            for (item in workout.exercises) {
                val credit = item.sets.fold(0f) { sum, set -> sum + set.setType.credit(set.isCompleted) }
                if (credit > 0f) addExercise(item.exercise, credit)
            }
        }
    }

// Keep a lone warm-up below full intensity and avoid division by zero for planned sets.
internal fun Map<MuscleGroup, Float>.muscleSetPeak(): Float =
    (values.maxOrNull() ?: 0f).coerceAtLeast(1f)

// Only the colors use a square-root scale. Bar lengths and percentages stay linear.
internal fun Map<MuscleGroup, Float>.muscleIntensities(): Map<MuscleGroup, Float> {
    val peak = muscleSetPeak()
    return mapValues { (_, count) -> sqrt(count / peak) }
}

internal fun computeRadarMap(workouts: List<WorkoutWithExercises>): Map<RadarCategory, Float> =
    buildMap {
        for ((muscle, count) in savedMuscleCounts(workouts)) {
            val category = muscle.radarCategory ?: continue
            put(category, getOrDefault(category, 0f) + count)
        }
    }

// A secondary muscle in a warm-up earns one eighth of a set.
internal fun formatMuscleSets(value: Float, locale: Locale = Locale.getDefault()): String =
    NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 3 }.format(value)
