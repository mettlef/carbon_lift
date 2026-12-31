package com.carbonlift.app.ui

import com.carbonlift.app.data.model.ActiveExerciseUiState
import com.carbonlift.app.data.model.Exercise
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.data.model.RadarCategory
import com.carbonlift.app.data.model.SetType
import com.carbonlift.app.data.model.WorkoutWithExercises
import com.carbonlift.app.data.model.localizedName
import java.text.Collator
import java.text.NumberFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.sqrt

private fun SetType.credit(completed: Boolean): Float = when {
    !completed -> 0f
    this == SetType.WARMUP -> 0.5f
    else -> 1f
}

private inline fun Exercise.forEachMuscleCredit(credit: Float, add: (MuscleGroup, Float) -> Unit) {
    add(primaryMuscle, credit)
    for (secondary in secondaryMuscles.distinct()) {
        if (secondary != primaryMuscle) add(secondary, credit * 0.25f)
    }
}

// Planned muscles stay visible at zero in the live workout.
internal fun workoutMuscleCounts(exercises: List<ActiveExerciseUiState>): Map<MuscleGroup, Float> =
    buildMap {
        for (item in exercises) {
            val credit = item.sets.fold(0f) { sum, set -> sum + set.setType.credit(set.isCompleted) }
            item.exercise.forEachMuscleCredit(credit) { muscle, amount ->
                put(muscle, getOrDefault(muscle, 0f) + amount)
            }
        }
    }

private inline fun forEachSavedCredit(
    workouts: List<WorkoutWithExercises>,
    add: (Exercise, MuscleGroup, Float) -> Unit
) {
    for (workout in workouts) {
        for (item in workout.exercises) {
            val credit = item.sets.fold(0f) { sum, set -> sum + set.setType.credit(set.isCompleted) }
            if (credit > 0f) item.exercise.forEachMuscleCredit(credit) { muscle, amount ->
                add(item.exercise, muscle, amount)
            }
        }
    }
}

internal fun savedMuscleCounts(workouts: List<WorkoutWithExercises>): Map<MuscleGroup, Float> =
    buildMap {
        forEachSavedCredit(workouts) { _, muscle, amount ->
            put(muscle, getOrDefault(muscle, 0f) + amount)
        }
    }

// Use the local dates shown in Statistics, including when a day spans 23 or 25 hours.
internal fun List<WorkoutWithExercises>.workoutsInPeriod(
    from: LocalDate,
    through: LocalDate,
    zone: ZoneId
): List<WorkoutWithExercises> {
    val start = from.atStartOfDay(zone).toInstant().toEpochMilli()
    val end = through.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    return filter { it.startedAtMillis in start until end }
}

internal data class ExerciseContribution(
    val exercise: Exercise,
    val primarySets: Float = 0f,
    val secondarySets: Float = 0f
) {
    val weightedSets: Float get() = primarySets + secondarySets
}

internal fun muscleBreakdown(
    workouts: List<WorkoutWithExercises>,
    muscle: MuscleGroup
): List<ExerciseContribution> {
    // Repeated blocks and sessions count together. Custom exercises can share a name.
    val totals = mutableMapOf<Long, ExerciseContribution>()
    forEachSavedCredit(workouts) { exercise, target, amount ->
        if (target != muscle) return@forEachSavedCredit
        val current = totals[exercise.id] ?: ExerciseContribution(exercise)
        totals[exercise.id] = if (exercise.primaryMuscle == muscle) {
            current.copy(primarySets = current.primarySets + amount)
        } else {
            current.copy(secondarySets = current.secondarySets + amount)
        }
    }
    return totals.values.sortedWith(
        compareByDescending<ExerciseContribution> { it.weightedSets }
            .thenBy(Collator.getInstance()) { it.exercise.localizedName }
            .thenBy { it.exercise.id }
    )
}

internal fun Map<MuscleGroup, Float>.musclesByWeightedSets(
    displayName: (MuscleGroup) -> String
): List<MuscleGroup> = MuscleGroup.entries.sortedWith(
    compareByDescending<MuscleGroup> { getOrDefault(it, 0f) }.thenBy(Collator.getInstance(), displayName)
)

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
