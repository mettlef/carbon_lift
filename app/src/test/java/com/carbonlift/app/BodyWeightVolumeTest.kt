package com.carbonlift.app

import com.carbonlift.app.data.local.SeedCatalog
import com.carbonlift.app.data.model.ActiveExerciseUiState
import com.carbonlift.app.data.model.ActiveSetUiState
import com.carbonlift.app.data.model.ActiveWorkoutSession
import com.carbonlift.app.data.model.BodyMeasurement
import com.carbonlift.app.data.model.Equipment
import com.carbonlift.app.data.model.Exercise
import com.carbonlift.app.data.model.ExerciseType
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.data.model.UserPreferences
import com.carbonlift.app.data.model.WorkoutSet
import com.carbonlift.app.data.model.bodyWeightAt
import com.carbonlift.app.data.model.bodyWeightPercentByName
import com.carbonlift.app.ui.screens.exercise.SummaryMetric
import com.carbonlift.app.ui.screens.exercise.buildChartSessionEntries
import com.carbonlift.app.ui.toSavedWorkout
import com.carbonlift.app.ui.volumeKg
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BodyWeightVolumeTest {
    private val regular = Exercise(
        name = "Back Extension (Hyperextension)", equipment = Equipment.NONE,
        primaryMuscle = MuscleGroup.LOWER_BACK, exerciseType = ExerciseType.BODYWEIGHT_REPS
    )
    private val weighted = regular.copy(
        name = "Back Extension (Weighted Hyperextension)", equipment = Equipment.PLATE,
        exerciseType = ExerciseType.WEIGHT_AND_REPS
    )
    private val prefs = UserPreferences()

    private val catalog = SeedCatalog.defaultExercises.associateBy { it.name }

    private fun builtIn(name: String): Exercise {
        val entry = catalog.getValue(name)
        return Exercise(
            name = entry.name, equipment = entry.equipment,
            primaryMuscle = entry.primaryMuscle, exerciseType = entry.exerciseType
        )
    }

    @Test
    fun catalogEstimatesOnlyMatchRealRepBasedExercises() {
        for ((name, percent) in bodyWeightPercentByName) {
            val exercise = builtIn(name)
            assertTrue(name, exercise.exerciseType.hasReps)
            assertTrue(name, percent in 1..100)
            assertEquals(name, 0, exercise.copy(isCustom = true).bodyWeightPercent)
        }
        for (entry in catalog.values.filter { it.exerciseType == ExerciseType.ASSISTED_BODYWEIGHT }) {
            val exercise = builtIn(entry.name)
            val set = WorkoutSet(sortOrder = 0, reps = 10, weightKg = 20.0)
            val expected = if (entry.name == "Cable Assisted Inverse Leg Curl") 680.0 else 800.0
            assertEquals(entry.name, expected, exercise.setVolumeKg(set, 100.0), 0.001)
            assertEquals(entry.name, expected, exercise.setVolumeKg(set.copy(weightKg = -20.0), 100.0), 0.001)
        }
    }

    @Test
    fun loadedAndUnloadedVariationsShareTheSameBodyWeightContribution() {
        val set = WorkoutSet(sortOrder = 0, reps = 10)
        val pairs = listOf(
            Triple("Chin Up", "Chin Up (Weighted)", 100),
            Triple("Pull Up", "Pull Up (Weighted)", 100),
            Triple("Chest Dip", "Chest Dip (Weighted)", 100),
            Triple("Bench Dip", "Weighted Bench Dip", 70),
            Triple("Squat (Bodyweight)", "Squat (Barbell)", 88),
            Triple("Walking Lunge", "Walking Lunge (Dumbbell)", 88),
            Triple("Sit Up", "Sit Up (Weighted)", 54),
            Triple("Crunch", "Crunch (Weighted)", 40),
            Triple("Hip Thrust", "Hip Thrust (Dumbbell)", 44),
            Triple("Hanging Leg Hip Raise", "Weighted Hanging Leg-Hip Raise", 33)
        )
        for ((body, loaded, percent) in pairs) {
            val bodyVolume = percent * 0.8 * 10
            assertEquals(body, bodyVolume, builtIn(body).setVolumeKg(set, 80.0), 0.001)
            assertEquals(loaded, bodyVolume + 100, builtIn(loaded).setVolumeKg(set.copy(weightKg = 10.0), 80.0), 0.001)
        }
    }

    @Test
    fun perSideOnlyDoublesExternalLoadAndSeatedMachinesStayUnchanged() {
        val set = WorkoutSet(sortOrder = 0, reps = 10, weightKg = 10.0)
        val split = builtIn("Bulgarian Split Squat (Dumbbell)").copy(weightPerSide = true)
        assertEquals(904.0, split.setVolumeKg(set, 80.0), 0.001)
        assertEquals(200.0, split.setVolumeKg(set, null), 0.001)
        for (name in listOf("Calf Press (Machine)", "Seated Dip Machine", "Crunch (Machine)",
            "Back Extension (Machine)", "Lat Pulldown (Machine)", "Leg Press Horizontal (Machine)")) {
            assertEquals(name, 100.0, builtIn(name).setVolumeKg(set, 80.0), 0.001)
        }
    }

    @Test
    fun usesLastValidWeightAtWorkoutStart() {
        val history = listOf(
            BodyMeasurement(recordedAtMillis = 300, bodyWeightKg = 76.0),
            BodyMeasurement(recordedAtMillis = 200, waistCm = 80.0),
            BodyMeasurement(recordedAtMillis = 250, bodyWeightKg = 0.0),
            BodyMeasurement(recordedAtMillis = 100, bodyWeightKg = 70.0)
        )
        assertNull(history.bodyWeightAt(99))
        assertEquals(70.0, history.bodyWeightAt(299)!!, 0.001)
        assertEquals(76.0, history.bodyWeightAt(300)!!, 0.001)
    }

    @Test
    fun volumeCountsBodyOnceAndLeavesMachineAndCustomExercisesAlone() {
        val set = WorkoutSet(sortOrder = 0, weightKg = 10.0, reps = 12)
        val machine = weighted.copy(name = "Back Extension (Machine)", equipment = Equipment.MACHINE)
        assertEquals(504.0, regular.setVolumeKg(set.copy(weightKg = null), 70.0), 0.001)
        assertEquals(624.0, weighted.setVolumeKg(set, 70.0), 0.001)
        assertEquals(744.0, weighted.copy(weightPerSide = true).setVolumeKg(set, 70.0), 0.001)
        assertEquals(120.0, machine.setVolumeKg(set, 70.0), 0.001)
        assertEquals(120.0, weighted.copy(isCustom = true).setVolumeKg(set, 70.0), 0.001)
        assertEquals(120.0, weighted.setVolumeKg(set, null), 0.001)
        assertEquals(0.0, regular.setVolumeKg(set.copy(weightKg = null), null), 0.001)
    }

    @Test
    fun pushUpsUseEstimatedLoadAndKeepAddedWeightSeparate() {
        val pushUp = regular.copy(name = "Push Up", primaryMuscle = MuscleGroup.CHEST)
        val weightedPushUp = pushUp.copy(name = "Push Up (Weighted)", exerciseType = ExerciseType.WEIGHTED_BODYWEIGHT)
        val set = WorkoutSet(sortOrder = 0, reps = 10)
        assertEquals(532.8, pushUp.setVolumeKg(set, 74.0), 0.001)
        assertEquals(632.8, weightedPushUp.setVolumeKg(set.copy(weightKg = 10.0), 74.0), 0.001)
        assertEquals(0.0, pushUp.copy(name = "Push-Up (Wall)").setVolumeKg(set, 74.0), 0.001)
    }

    @Test
    fun assistedPullUpsSubtractEitherSignOnceAndNeverProduceNegativeVolume() {
        val pullUp = Exercise(
            name = "Pull Up (Assisted)", equipment = Equipment.MACHINE,
            primaryMuscle = MuscleGroup.LATS, exerciseType = ExerciseType.ASSISTED_BODYWEIGHT
        )
        val set = WorkoutSet(sortOrder = 0, weightKg = 20.0, reps = 10)
        assertEquals(540.0, pullUp.setVolumeKg(set, 74.0), 0.001)
        assertEquals(540.0, pullUp.setVolumeKg(set.copy(weightKg = -20.0), 74.0), 0.001)
        assertEquals(740.0, pullUp.setVolumeKg(set.copy(weightKg = 0.0), 74.0), 0.001)
        assertEquals(0.0, pullUp.setVolumeKg(set.copy(weightKg = 80.0), 74.0), 0.001)
        assertEquals(0.0, pullUp.setVolumeKg(set, null), 0.001)
    }

    @Test
    fun editorHistoryAndChartAgreeWhileRawWeightsAndStrengthRecordsStayUnchanged() {
        val set = ActiveSetUiState(localId = "1", weightInput = "10", repsInput = "12", isCompleted = true)
        val block = ActiveExerciseUiState(
            localId = "a", exercise = weighted,
            sets = listOf(set, set.copy(localId = "2", isCompleted = false))
        )
        val session = ActiveWorkoutSession(title = "Test", bodyWeightKg = 70.0, exercises = listOf(block))
        val saved = session.toSavedWorkout(prefs, "Workout")
        val sets = saved.exercises.single().sets
        assertEquals(10.0, sets.single().weightKg!!, 0.001)
        assertEquals(624.0, session.volumeKg(prefs), 0.001)
        assertEquals(624.0, saved.totalVolumeKg, 0.001)

        val entries = listOf(saved to sets, saved.copy(bodyWeightKg = 75.0) to sets)
        fun chart(metric: SummaryMetric) = buildChartSessionEntries(entries, weighted, metric, prefs)
            .map { it.point.value }
        assertEquals(listOf(624f, 660f), chart(SummaryMetric.TOTAL_VOLUME))
        assertEquals(listOf(120f, 120f), chart(SummaryMetric.BEST_SET_VOLUME))
        assertEquals(listOf(10f, 10f), chart(SummaryMetric.HEAVIEST_WEIGHT))
    }
}
