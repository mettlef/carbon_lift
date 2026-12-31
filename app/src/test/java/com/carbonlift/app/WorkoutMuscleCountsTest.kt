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
import com.carbonlift.app.ui.muscleBreakdown
import com.carbonlift.app.ui.muscleIntensities
import com.carbonlift.app.ui.muscleSetPeak
import com.carbonlift.app.ui.musclesByWeightedSets
import com.carbonlift.app.ui.savedMuscleCounts
import com.carbonlift.app.ui.workoutMuscleCounts
import com.carbonlift.app.ui.workoutsInPeriod
import java.time.LocalDate
import java.time.ZoneId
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

    private fun saved(vararg blocks: WorkoutExerciseItem) = WorkoutWithExercises(
        name = "Upper", startedAtMillis = 0, endedAtMillis = 60_000, durationSeconds = 60,
        exercises = blocks.toList()
    )

    private fun block(exercise: Exercise, sets: Int) = WorkoutExerciseItem(
        exercise = exercise, sortOrder = 0, sets = List(sets) { WorkoutSet(sortOrder = it) }
    )

    @Test
    fun breakdownCombinesRepeatedBlocksAndRanksByWeightedSetsAcrossRoles() {
        val rows = block(row.exercise.copy(id = 1), 2)
        val curls = block(row.exercise.copy(
            id = 2, name = "Curl", primaryMuscle = MuscleGroup.BICEPS, secondaryMuscles = emptyList()
        ), 1)
        val warmup = WorkoutSet(sortOrder = 0, setType = SetType.WARMUP)
        val history = listOf(
            saved(rows, curls, rows.copy(sortOrder = 2)),
            saved(rows.copy(sets = listOf(warmup, WorkoutSet(sortOrder = 1, isCompleted = false))))
        )
        val biceps = muscleBreakdown(history, MuscleGroup.BICEPS)
        assertEquals(listOf(1L, 2L), biceps.map { it.exercise.id })
        assertEquals(listOf(1.125f, 1f), biceps.map { it.weightedSets })
        assertEquals(listOf(0f, 1f), biceps.map { it.primarySets })
        assertEquals(listOf(1.125f, 0f), biceps.map { it.secondarySets })
        assertEquals(4.5f, muscleBreakdown(history, MuscleGroup.UPPER_BACK).single().primarySets)
        val counts = savedMuscleCounts(history)
        for (muscle in MuscleGroup.entries) {
            val entries = muscleBreakdown(history, muscle)
            assertEquals(counts[muscle] ?: 0f, entries.map { it.weightedSets }.sum())
        }
    }

    @Test
    fun breakdownKeepsDifferentExerciseIdsAndBreaksTiesByNameThenId() {
        val exercise = row.exercise.copy(isCustom = true)
        val workout = saved(
            block(exercise.copy(id = 3), 1),
            block(exercise.copy(id = 1), 1),
            block(exercise.copy(id = 2, name = "Cable row"), 1)
        )
        val entries = muscleBreakdown(listOf(workout), MuscleGroup.BICEPS)
        assertEquals(listOf(2L, 1L, 3L), entries.map { it.exercise.id })
    }

    @Test
    fun duplicateMusclesAndUnfinishedSetsDoNotInflateBreakdowns() {
        val rows = block(row.exercise.copy(
            id = 1,
            secondaryMuscles = listOf(MuscleGroup.BICEPS, MuscleGroup.BICEPS, MuscleGroup.UPPER_BACK)
        ), 1)
        val unfinished = rows.copy(
            exercise = row.exercise.copy(id = 2),
            sets = listOf(WorkoutSet(sortOrder = 0, isCompleted = false))
        )
        val history = listOf(saved(rows, unfinished))
        assertEquals(1f, muscleBreakdown(history, MuscleGroup.UPPER_BACK).single().weightedSets)
        assertEquals(0.25f, muscleBreakdown(history, MuscleGroup.BICEPS).single().weightedSets)
        assertTrue(muscleBreakdown(history, MuscleGroup.LATS).isEmpty())
        assertTrue(muscleBreakdown(emptyList(), MuscleGroup.BICEPS).isEmpty())
    }

    @Test
    fun statisticsUseInclusiveLocalDatesAcrossDaylightSavingChanges() {
        val zone = ZoneId.of("Europe/Vienna")
        for (day in listOf(LocalDate.of(2026, 3, 29), LocalDate.of(2026, 10, 25))) {
            val start = day.minusDays(6).atStartOfDay(zone).toInstant().toEpochMilli()
            val end = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val workouts = listOf(start - 1, start, end - 1, end).map { saved().copy(startedAtMillis = it) }
            val selected = workouts.workoutsInPeriod(day.minusDays(6), day, zone)
            assertEquals(listOf(start, end - 1), selected.map { it.startedAtMillis })
        }
    }

    @Test
    fun statisticsRankFractionalSetsThenDisplayNameAndKeepUntrainedMuscles() {
        val counts = mapOf(
            MuscleGroup.BICEPS to 1f,
            MuscleGroup.LATS to 1f,
            MuscleGroup.UPPER_BACK to 1.125f
        )
        val ranked = counts.musclesByWeightedSets { if (it == MuscleGroup.LATS) "A" else it.name }
        assertEquals(listOf(MuscleGroup.UPPER_BACK, MuscleGroup.LATS, MuscleGroup.BICEPS), ranked.take(3))
        assertEquals(MuscleGroup.entries.filterNot { it in counts }.sortedBy { it.name }, ranked.drop(3))
    }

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
