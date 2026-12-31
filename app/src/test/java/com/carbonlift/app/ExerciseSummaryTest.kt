package com.carbonlift.app

import com.carbonlift.app.data.model.Equipment
import com.carbonlift.app.data.model.Exercise
import com.carbonlift.app.data.model.ExerciseType
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.data.model.UserPreferences
import com.carbonlift.app.data.model.WorkoutSet
import com.carbonlift.app.data.model.WorkoutWithExercises
import com.carbonlift.app.ui.components.exerciseMuscleHighlights
import com.carbonlift.app.ui.screens.exercise.SummaryMetric
import com.carbonlift.app.ui.screens.exercise.buildChartSessionEntries
import com.carbonlift.app.ui.screens.exercise.resolveActiveChartEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class ExerciseSummaryTest {

    private val fly = Exercise(
        name = "Cable Standing Fly", equipment = Equipment.CABLE_MACHINE,
        primaryMuscle = MuscleGroup.CHEST, exerciseType = ExerciseType.WEIGHT_AND_REPS
    )

    @Test
    fun muscleDiagramKeepsPrimaryDistinctAndSecondaryNamesInOrder() {
        val highlights = exerciseMuscleHighlights(
            MuscleGroup.LATS,
            listOf(MuscleGroup.UPPER_BACK, MuscleGroup.BICEPS, MuscleGroup.LATS, MuscleGroup.BICEPS)
        )
        assertEquals(listOf(MuscleGroup.LATS, MuscleGroup.UPPER_BACK, MuscleGroup.BICEPS), highlights.keys.toList())
        assertEquals(1f, highlights.getValue(MuscleGroup.LATS))
        assertEquals(0.45f, highlights.getValue(MuscleGroup.BICEPS))
        assertEquals(0.45f, highlights.getValue(MuscleGroup.UPPER_BACK))
    }

    @Test
    fun broadCategoriesDoNotHideSpecificMuscles() {
        for (primary in listOf(MuscleGroup.CARDIO, MuscleGroup.FULL_BODY)) {
            val highlights = exerciseMuscleHighlights(primary, listOf(MuscleGroup.QUADRICEPS))
            assertTrue(highlights.getValue(MuscleGroup.QUADRICEPS) > highlights.getValue(primary))
            assertEquals(mapOf(primary to 1f), exerciseMuscleHighlights(primary, emptyList()))
        }
    }

    @Test
    fun perSideChartsScaleVolumesOnly() {
        val workout = WorkoutWithExercises(name = "Upper", startedAtMillis = 0, endedAtMillis = 0, durationSeconds = 0)
        val sets = listOf(12, 12, 12, 10).mapIndexed { index, reps ->
            WorkoutSet(sortOrder = index, weightKg = 10.0, reps = reps)
        }
        fun point(metric: SummaryMetric, enabled: Boolean) = buildChartSessionEntries(
            listOf(workout to sets), fly.copy(weightPerSide = enabled), metric, UserPreferences()
        ).single().point.value

        assertEquals(460f, point(SummaryMetric.TOTAL_VOLUME, false), 0.001f)
        assertEquals(920f, point(SummaryMetric.TOTAL_VOLUME, true), 0.001f)
        assertEquals(240f, point(SummaryMetric.BEST_SET_VOLUME, true), 0.001f)
        assertEquals(10f, point(SummaryMetric.HEAVIEST_WEIGHT, true), 0.001f)
        assertEquals(point(SummaryMetric.ONE_REP_MAX, false), point(SummaryMetric.ONE_REP_MAX, true), 0.001f)
    }

    @Test
    fun buildAndResolveChartEntries_distinguishesMultipleWorkoutsOnSameDate() {
        val zone = ZoneId.systemDefault()
        val nov12 = LocalDateTime.of(2026, 11, 12, 9, 0).atZone(zone).toInstant().toEpochMilli()
        val dec4Morning = LocalDateTime.of(2026, 12, 4, 8, 0).atZone(zone).toInstant().toEpochMilli()
        val dec4Evening = LocalDateTime.of(2026, 12, 4, 19, 0).atZone(zone).toInstant().toEpochMilli()

        val sessions = listOf(
            WorkoutWithExercises(id = 101L, name = "Nov 12", startedAtMillis = nov12, endedAtMillis = nov12, durationSeconds = 60) to
                listOf(WorkoutSet(id = 1L, sortOrder = 0, reps = 1, isCompleted = true)),
            WorkoutWithExercises(id = 202L, name = "Dec 4 AM", startedAtMillis = dec4Morning, endedAtMillis = dec4Morning, durationSeconds = 60) to
                listOf(WorkoutSet(id = 2L, sortOrder = 0, reps = 2, isCompleted = true)),
            // Skipped session (no completed sets) to verify positional alignment doesn't drift
            WorkoutWithExercises(id = 999L, name = "Dec 4 Empty", startedAtMillis = dec4Morning + 1000L, endedAtMillis = dec4Morning + 1000L, durationSeconds = 60) to
                emptyList(),
            WorkoutWithExercises(id = 303L, name = "Dec 4 PM", startedAtMillis = dec4Evening, endedAtMillis = dec4Evening, durationSeconds = 60) to
                listOf(WorkoutSet(id = 4L, sortOrder = 0, reps = 3, isCompleted = true))
        )

        val entries = buildChartSessionEntries(
            sessions = sessions,
            exercise = fly.copy(exerciseType = ExerciseType.BODYWEIGHT_REPS),
            metric = SummaryMetric.MAX_REPS,
            preferences = UserPreferences()
        )

        assertEquals(3, entries.size)
        assertEquals(listOf(101L, 202L, 303L), entries.map { it.workoutId })
        assertEquals(entries[1].point.label, entries[2].point.label) // Same date label

        // Default (no point tapped) opens the latest workout
        assertEquals(303L, resolveActiveChartEntry(entries, null)?.workoutId)
        // Index 0 opens Nov 12 workout
        assertEquals(101L, resolveActiveChartEntry(entries, 0)?.workoutId)
        // Index 1 opens the FIRST Dec 4 workout specifically (not the second one on the same date)
        assertEquals(202L, resolveActiveChartEntry(entries, 1)?.workoutId)
        // Index 2 opens the SECOND Dec 4 workout specifically
        assertEquals(303L, resolveActiveChartEntry(entries, 2)?.workoutId)
        // Empty returns null
        assertNull(resolveActiveChartEntry(emptyList(), null))
    }
}
