package com.carbonlift.app

import com.carbonlift.app.data.model.ActiveExerciseUiState
import com.carbonlift.app.data.model.ActiveSetUiState
import com.carbonlift.app.data.model.Equipment
import com.carbonlift.app.data.model.Exercise
import com.carbonlift.app.data.model.ExerciseType
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.ui.screens.workout.workoutMuscleCounts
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
            mapOf(MuscleGroup.UPPER_BACK to 1f, MuscleGroup.BICEPS to 2.5f, MuscleGroup.LATS to 0.5f),
            workoutMuscleCounts(listOf(rows, curls))
        )
    }
}
