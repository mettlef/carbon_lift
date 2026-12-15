package com.carbonlift.app

import com.carbonlift.app.data.model.ActiveExerciseUiState
import com.carbonlift.app.data.model.ActiveSetUiState
import com.carbonlift.app.data.model.Equipment
import com.carbonlift.app.data.model.Exercise
import com.carbonlift.app.data.model.ExerciseType
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.data.model.RadarCategory
import com.carbonlift.app.data.model.SetType
import com.carbonlift.app.data.model.WorkoutExerciseItem
import com.carbonlift.app.data.model.WorkoutSet
import com.carbonlift.app.data.model.WorkoutWithExercises
import com.carbonlift.app.ui.computeRadarMap
import com.carbonlift.app.ui.formatMuscleSets
import com.carbonlift.app.ui.muscleIntensities
import com.carbonlift.app.ui.muscleSetPeak
import com.carbonlift.app.ui.savedMuscleCounts
import com.carbonlift.app.ui.workoutMuscleCounts
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutMuscleCountsTest {
    private val row = ActiveExerciseUiState(
        localId = "row",
        exercise = Exercise(
            name = "Row",
            equipment = Equipment.MACHINE,
            primaryMuscle = MuscleGroup.UPPER_BACK,
            secondaryMuscles = listOf(MuscleGroup.BICEPS, MuscleGroup.LATS),
            exerciseType = ExerciseType.WEIGHT_AND_REPS
        ),
        sets = listOf(ActiveSetUiState("1"))
    )

    @Test
    fun plannedMusclesAppearBeforeCompletingAnySets() {
        assertTrue(workoutMuscleCounts(emptyList()).isEmpty())
        assertEquals(
            mapOf(MuscleGroup.UPPER_BACK to 0f, MuscleGroup.BICEPS to 0f, MuscleGroup.LATS to 0f),
            workoutMuscleCounts(listOf(row))
        )
    }

    @Test
    fun combinesPrimaryAndSecondaryContributionsAcrossCompletedSetsOnly() {
        val done = ActiveSetUiState("2", isCompleted = true)
        val rows = row.copy(sets = row.sets + done)
        val curls = row.copy(
            localId = "curl",
            exercise = row.exercise.copy(primaryMuscle = MuscleGroup.BICEPS, secondaryMuscles = emptyList()),
            sets = listOf(done, done.copy(localId = "3"))
        )
        assertEquals(
            mapOf(MuscleGroup.UPPER_BACK to 1f, MuscleGroup.BICEPS to 2.25f, MuscleGroup.LATS to 0.25f),
            workoutMuscleCounts(listOf(rows, curls))
        )
    }

    @Test
    fun completedWarmupEarnsHalfCreditBeforeSecondaryWeighting() {
        val warmup = ActiveSetUiState("warm", setType = SetType.WARMUP, isCompleted = true)
        val active = row.copy(sets = listOf(warmup, warmup.copy(localId = "pending", isCompleted = false)))
        val counts = workoutMuscleCounts(listOf(active))
        assertEquals(
            mapOf(MuscleGroup.UPPER_BACK to 0.5f, MuscleGroup.BICEPS to 0.125f, MuscleGroup.LATS to 0.125f),
            counts
        )
        assertEquals(0.707107f, counts.muscleIntensities().getValue(MuscleGroup.UPPER_BACK), 0.00001f)
        assertEquals(0.353553f, counts.muscleIntensities().getValue(MuscleGroup.LATS), 0.00001f)
        assertEquals("0,125", formatMuscleSets(counts.getValue(MuscleGroup.LATS), Locale.GERMAN))
    }

    @Test
    fun onlyColorIntensityUsesSquareRootScaling() {
        val counts = mapOf(MuscleGroup.HAMSTRINGS to 6.75f, MuscleGroup.QUADRICEPS to 3f, MuscleGroup.CHEST to 0f)
        val intensities = counts.muscleIntensities()
        assertEquals(1f, intensities.getValue(MuscleGroup.HAMSTRINGS))
        assertEquals(2f / 3f, intensities.getValue(MuscleGroup.QUADRICEPS), 0.00001f)
        assertEquals(0f, intensities.getValue(MuscleGroup.CHEST))
        assertEquals(4f / 9f, counts.getValue(MuscleGroup.QUADRICEPS) / counts.muscleSetPeak(), 0.00001f)
        assertEquals(3f, counts.getValue(MuscleGroup.QUADRICEPS))
    }

    @Test
    fun savedAndActiveWorkoutsUseIdenticalWeightsRegardlessOfLoadAndReps() {
        val sets = listOf(
            WorkoutSet(sortOrder = 0, setType = SetType.WARMUP, weightKg = 10.0, reps = 20),
            WorkoutSet(sortOrder = 1, weightKg = 70.0, reps = 8),
            WorkoutSet(sortOrder = 2, isCompleted = false)
        )
        val saved = WorkoutWithExercises(
            name = "Upper", startedAtMillis = 0, endedAtMillis = 60000, durationSeconds = 60,
            exercises = listOf(WorkoutExerciseItem(exercise = row.exercise, sortOrder = 0, sets = sets))
        )
        val active = row.copy(sets = sets.map {
            ActiveSetUiState(it.sortOrder.toString(), setType = it.setType, isCompleted = it.isCompleted)
        })
        val counts = savedMuscleCounts(listOf(saved))
        assertEquals(workoutMuscleCounts(listOf(active)), counts)
        assertEquals(mapOf(RadarCategory.BACK to 1.875f, RadarCategory.ARMS to 0.375f), computeRadarMap(listOf(saved)))
        assertEquals(2, saved.totalCompletedSets)
    }
}
