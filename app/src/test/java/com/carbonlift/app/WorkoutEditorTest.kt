package com.carbonlift.app

import com.carbonlift.app.data.model.ActiveExerciseUiState
import com.carbonlift.app.data.model.ActiveSetUiState
import com.carbonlift.app.data.model.ActiveWorkoutSession
import com.carbonlift.app.data.model.DistanceUnit
import com.carbonlift.app.data.model.Equipment
import com.carbonlift.app.data.model.Exercise
import com.carbonlift.app.data.model.ExerciseType
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.data.model.UserPreferences
import com.carbonlift.app.data.model.WeightUnit
import com.carbonlift.app.data.model.WorkoutSet
import com.carbonlift.app.data.model.WorkoutWithExercises
import com.carbonlift.app.ui.toSavedWorkout
import com.carbonlift.app.ui.volumeKg
import com.carbonlift.app.ui.withPrefilledInputs
import org.junit.Assert.assertEquals
import org.junit.Test

class WorkoutEditorTest {
    private val original = WorkoutWithExercises(
        id = 42, name = "Upper", routineId = 7,
        startedAtMillis = 100_000, endedAtMillis = 145_123, durationSeconds = 45,
        mediaUris = listOf("photo")
    )
    private val draft = ActiveWorkoutSession(
        editingWorkoutId = original.id, routineId = original.routineId,
        title = "Revised", description = "Edited",
        startedAtMillis = original.startedAtMillis, elapsedSeconds = original.durationSeconds,
        mediaUris = original.mediaUris
    )

    @Test
    fun perSideLegExerciseDoublesOnlyItsVolumeAndPreservesLoggedSets() {
        val prefs = UserPreferences()
        val exercise = Exercise(
            id = 1, name = "Single leg press", equipment = Equipment.MACHINE,
            primaryMuscle = MuscleGroup.QUADRICEPS, exerciseType = ExerciseType.WEIGHT_AND_REPS,
            weightPerSide = true
        )
        val set = ActiveSetUiState(localId = "1", weightInput = "10", repsInput = "12", isCompleted = true)
        val single = ActiveExerciseUiState(
            localId = "one", exercise = exercise,
            sets = listOf(set, set.copy(localId = "2", isCompleted = false))
        )
        val both = single.copy(localId = "both", exercise = exercise.copy(id = 2, name = "Leg press", weightPerSide = false))
        val session = draft.copy(exercises = listOf(single, both))
        val saved = session.toSavedWorkout(prefs, "Workout", original)

        assertEquals(360.0, session.volumeKg(prefs), 0.001)
        assertEquals(360.0, saved.totalVolumeKg, 0.001)
        assertEquals(24, saved.totalReps)
        assertEquals(2, saved.totalCompletedSets)
        assertEquals(10.0, saved.exercises.first().sets.first().weightKg!!, 0.001)
        val reverted = saved.copy(exercises = saved.exercises.map {
            it.copy(exercise = it.exercise.copy(weightPerSide = false))
        })
        assertEquals(240.0, reverted.totalVolumeKg, 0.001)
    }

    @Test
    fun metadataEditsKeepTheExistingRecordAndExactTimes() {
        val saved = draft.toSavedWorkout(UserPreferences(), "Workout", original)
        assertEquals(original.copy(name = "Revised", description = "Edited"), saved)
    }

    @Test
    fun explicitTimeChangesUpdateTheEndWithoutCreatingANewWorkout() {
        val saved = draft.copy(startedAtMillis = 200_000, elapsedSeconds = 120)
            .toSavedWorkout(UserPreferences(), "Workout", original)
        assertEquals(original.id, saved.id)
        assertEquals(320_000L, saved.endedAtMillis)
    }

    @Test
    fun newWorkoutsStillGetANewIdAndMinimumDuration() {
        val saved = ActiveWorkoutSession(title = "", elapsedSeconds = 10, startedAtMillis = 100_000)
            .toSavedWorkout(UserPreferences(), "Workout")
        assertEquals(0L, saved.id)
        assertEquals("Workout", saved.name)
        assertEquals(60, saved.durationSeconds)
        assertEquals(160_000L, saved.endedAtMillis)
    }

    @Test
    fun editingOneSetPreservesOtherMeasurementsAcrossDisplayUnitConversions() {
        val prefs = UserPreferences(weightUnit = WeightUnit.LBS, distanceUnit = DistanceUnit.MILES)
        val set = WorkoutSet(sortOrder = 0, weightKg = 12.5, distanceKm = 0.12345)
        val inputs = ActiveSetUiState(localId = "1", isCompleted = true, originalSet = set)
            .withPrefilledInputs(set.weightKg, null, null, set.distanceKm, prefs)
        val exercise = ActiveExerciseUiState(
            localId = "carry",
            exercise = Exercise(
                name = "Carry", equipment = Equipment.DUMBBELL,
                primaryMuscle = MuscleGroup.LATS, exerciseType = ExerciseType.WEIGHT_AND_DISTANCE
            ),
            sets = listOf(inputs, inputs.copy(localId = "2", weightInput = "45"))
        )
        val saved = draft.copy(exercises = listOf(exercise)).toSavedWorkout(prefs, "Workout", original)
        val sets = saved.exercises.single().sets
        assertEquals(set, sets.first())
        assertEquals(set.distanceKm, sets.last().distanceKm)
        assertEquals(45.0 / 2.20462262, sets.last().weightKg!!, 0.00001)
    }
}
