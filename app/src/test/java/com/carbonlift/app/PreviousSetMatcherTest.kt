package com.carbonlift.app

import com.carbonlift.app.data.model.ActiveExerciseUiState
import com.carbonlift.app.data.model.ActiveSetUiState
import com.carbonlift.app.data.model.Equipment
import com.carbonlift.app.data.model.Exercise
import com.carbonlift.app.data.model.ExerciseType
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.data.model.SetType
import com.carbonlift.app.data.model.UserPreferences
import com.carbonlift.app.data.model.WeightUnit
import com.carbonlift.app.data.model.WorkoutSet
import com.carbonlift.app.data.repository.previousExerciseLookup
import com.carbonlift.app.ui.appendSetToActiveExercise
import com.carbonlift.app.ui.applyTransformToActiveExercise
import com.carbonlift.app.ui.formatPreviousText
import com.carbonlift.app.ui.matchPreviousSetsByType
import com.carbonlift.app.ui.removeSetFromActiveExercise
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PreviousSetMatcherTest {

    private val prefsKg = UserPreferences(weightUnit = WeightUnit.KG)

    private val benchPress = Exercise(
        id = 1L,
        name = "Bench Press (Barbell)",
        equipment = Equipment.BARBELL,
        primaryMuscle = MuscleGroup.CHEST,
        exerciseType = ExerciseType.WEIGHT_AND_REPS
    )

    @Test
    fun matchPreviousSetsByType_regularOnlyDoesNotPullWarmupWeights() {
        val previous = listOf(
            WorkoutSet(sortOrder = 0, setType = SetType.WARMUP, weightKg = 20.0, reps = 6, isCompleted = true),
            WorkoutSet(sortOrder = 1, setType = SetType.NORMAL, weightKg = 40.0, reps = 6, isCompleted = true)
        )

        val matched = matchPreviousSetsByType(
            targetSetTypes = listOf(SetType.NORMAL, SetType.NORMAL),
            previousSets = previous
        )

        assertEquals(2, matched.size)
        assertEquals(SetType.NORMAL, matched[0]?.setType)
        assertEquals(40.0, matched[0]?.weightKg)
        assertEquals(6, matched[0]?.reps)
        assertNull(matched[1])
    }

    @Test
    fun matchPreviousSetsByType_matchesWarmupAndNormalIndependentlyAcrossOrders() {
        val previous = listOf(
            WorkoutSet(sortOrder = 0, setType = SetType.WARMUP, weightKg = 20.0, reps = 8, isCompleted = true),
            WorkoutSet(sortOrder = 1, setType = SetType.NORMAL, weightKg = 40.0, reps = 6, isCompleted = true),
            WorkoutSet(sortOrder = 2, setType = SetType.WARMUP, weightKg = 30.0, reps = 5, isCompleted = true),
            WorkoutSet(sortOrder = 3, setType = SetType.NORMAL, weightKg = 45.0, reps = 5, isCompleted = true)
        )

        // Two normal sets followed by two warmup sets -> each ordinal resolves within its own SetType
        val matched = matchPreviousSetsByType(
            targetSetTypes = listOf(SetType.NORMAL, SetType.NORMAL, SetType.WARMUP, SetType.WARMUP),
            previousSets = previous
        )

        assertEquals(listOf(40.0, 45.0, 20.0, 30.0), matched.map { it?.weightKg })
        assertEquals(listOf(6, 5, 8, 5), matched.map { it?.reps })
    }

    @Test
    fun switchingSetType_updatesPreviousColumnAndUneditedPreloadsWithoutClobberingCustomInputs() {
        val previous = listOf(
            WorkoutSet(sortOrder = 0, setType = SetType.WARMUP, weightKg = 20.0, reps = 6, isCompleted = true),
            WorkoutSet(sortOrder = 1, setType = SetType.NORMAL, weightKg = 40.0, reps = 6, isCompleted = true)
        )
        val initialEx = ActiveExerciseUiState(
            localId = "ex-1",
            exercise = benchPress,
            previousSets = previous,
            sets = listOf(
                ActiveSetUiState(
                    localId = "s-0",
                    setType = SetType.WARMUP,
                    previousText = formatPreviousText(benchPress.exerciseType, previous[0], prefsKg),
                    weightInput = "20",
                    repsInput = "6"
                ),
                ActiveSetUiState(
                    localId = "s-1",
                    setType = SetType.NORMAL,
                    previousText = formatPreviousText(benchPress.exerciseType, previous[1], prefsKg),
                    weightInput = "40",
                    repsInput = "6"
                )
            )
        )

        // User turns row 0 (Warmup) into a Normal set -> row 0 becomes Normal #0 (40x6), row 1 becomes Normal #1 (-)
        val afterSwitchToNormal = applyTransformToActiveExercise(initialEx, "s-0", prefsKg) {
            it.copy(setType = SetType.NORMAL)
        }
        assertEquals("40 kg x 6", afterSwitchToNormal.sets[0].previousText)
        assertEquals("40", afterSwitchToNormal.sets[0].weightInput)
        assertEquals("6", afterSwitchToNormal.sets[0].repsInput)
        assertEquals("-", afterSwitchToNormal.sets[1].previousText)
        assertEquals("", afterSwitchToNormal.sets[1].weightInput)

        // User edits row 0 weight to 55, then switches row 0 back to Warmup -> custom weight preserved while previousText updates
        val afterManualEdit = applyTransformToActiveExercise(afterSwitchToNormal, "s-0", prefsKg) {
            it.copy(weightInput = "55")
        }
        val afterSwitchBackToWarmup = applyTransformToActiveExercise(afterManualEdit, "s-0", prefsKg) {
            it.copy(setType = SetType.WARMUP)
        }
        assertEquals("20 kg x 6", afterSwitchBackToWarmup.sets[0].previousText)
        assertEquals("55", afterSwitchBackToWarmup.sets[0].weightInput)
        assertEquals("40 kg x 6", afterSwitchBackToWarmup.sets[1].previousText)
        assertEquals("40", afterSwitchBackToWarmup.sets[1].weightInput)
    }

    @Test
    fun switchingNormalToWarmupWithoutWarmupHistory_clearsWorkingWeightFromWarmupSet() {
        val previous = listOf(
            WorkoutSet(sortOrder = 0, setType = SetType.NORMAL, weightKg = 40.0, reps = 6, isCompleted = true)
        )
        val initialEx = ActiveExerciseUiState(
            localId = "ex-1",
            exercise = benchPress,
            previousSets = previous,
            sets = listOf(
                ActiveSetUiState(
                    localId = "s-0",
                    setType = SetType.NORMAL,
                    previousText = "40 kg x 6",
                    weightInput = "40",
                    repsInput = "6"
                )
            )
        )

        val updated = applyTransformToActiveExercise(initialEx, "s-0", prefsKg) {
            it.copy(setType = SetType.WARMUP)
        }

        assertEquals(SetType.WARMUP, updated.sets[0].setType)
        assertEquals("-", updated.sets[0].previousText)
        assertEquals("", updated.sets[0].weightInput)
        assertEquals("", updated.sets[0].repsInput)
    }

    @Test
    fun addAndRemoveSet_respectsSetTypeOrdinalMatching() {
        val previous = listOf(
            WorkoutSet(sortOrder = 0, setType = SetType.WARMUP, weightKg = 20.0, reps = 6, isCompleted = true),
            WorkoutSet(sortOrder = 1, setType = SetType.NORMAL, weightKg = 40.0, reps = 6, isCompleted = true),
            WorkoutSet(sortOrder = 2, setType = SetType.NORMAL, weightKg = 45.0, reps = 5, isCompleted = true)
        )
        val withWarmupOnly = ActiveExerciseUiState(
            localId = "ex-1",
            exercise = benchPress,
            previousSets = previous,
            sets = listOf(
                ActiveSetUiState(
                    localId = "w-0",
                    setType = SetType.WARMUP,
                    previousText = "20 kg x 6",
                    weightInput = "20",
                    repsInput = "6"
                )
            )
        )

        // Adding a Normal set after Warmup must load previous Normal #0 (40kg x 6), not Warmup (20kg x 6)
        val afterFirstAdd = appendSetToActiveExercise(withWarmupOnly, prefsKg)
        assertEquals(SetType.NORMAL, afterFirstAdd.sets[1].setType)
        assertEquals("40 kg x 6", afterFirstAdd.sets[1].previousText)
        assertEquals("40", afterFirstAdd.sets[1].weightInput)
        assertEquals("6", afterFirstAdd.sets[1].repsInput)

        // Adding a second Normal set loads previous Normal #1 (45kg x 5)
        val afterSecondAdd = appendSetToActiveExercise(afterFirstAdd, prefsKg)
        assertEquals("45 kg x 5", afterSecondAdd.sets[2].previousText)
        assertEquals("45", afterSecondAdd.sets[2].weightInput)
        assertEquals("5", afterSecondAdd.sets[2].repsInput)

        // Adding a third Normal set (no Normal #2 in previous) falls back to last Normal (45kg x 5) with '-'
        val afterThirdAdd = appendSetToActiveExercise(afterSecondAdd, prefsKg)
        assertEquals("-", afterThirdAdd.sets[3].previousText)
        assertEquals("45", afterThirdAdd.sets[3].weightInput)

        // Removing the first Normal set shifts the 45kg set into Normal #0 slot -> updates to 40kg x 6
        val firstNormalId = afterSecondAdd.sets[1].localId
        val afterRemove = removeSetFromActiveExercise(afterSecondAdd, firstNormalId, prefsKg)
        assertEquals(2, afterRemove.sets.size)
        assertEquals("20 kg x 6", afterRemove.sets[0].previousText)
        assertEquals("40 kg x 6", afterRemove.sets[1].previousText)
        assertEquals("40", afterRemove.sets[1].weightInput)
        assertEquals("6", afterRemove.sets[1].repsInput)
    }

    @Test
    fun appendSetAfterWarmupWithNoNormalHistory_doesNotCopyWarmupWeight() {
        val previous = listOf(
            WorkoutSet(sortOrder = 0, setType = SetType.WARMUP, weightKg = 20.0, reps = 6, isCompleted = true)
        )
        val withWarmupOnly = ActiveExerciseUiState(
            localId = "ex-1",
            exercise = benchPress,
            previousSets = previous,
            sets = listOf(
                ActiveSetUiState(
                    localId = "w-0",
                    setType = SetType.WARMUP,
                    previousText = "20 kg x 6",
                    weightInput = "20",
                    repsInput = "6"
                )
            )
        )

        val updated = appendSetToActiveExercise(withWarmupOnly, prefsKg)
        assertEquals(SetType.NORMAL, updated.sets[1].setType)
        assertEquals("-", updated.sets[1].previousText)
        assertEquals("", updated.sets[1].weightInput)
        assertEquals("", updated.sets[1].repsInput)
    }

    @Test
    fun addedThirdSetUsesNewestThirdSetWithoutIncreasingStartingRows() {
        fun session(vararg reps: Int) = reps.mapIndexed { i, n ->
            WorkoutSet(sortOrder = i, weightKg = 8.0, reps = n)
        }
        val latest = session(12, 12)
        val history = previousExerciseLookup(
            listOf(latest, session(12, 10), session(12, 11, 6), session(13, 14, 14)),
            workoutNote = ""
        )
        assertEquals(latest, history.latestSets)
        assertEquals(listOf(12, 12, 6), history.sets.map { it.reps })
        val exercise = ActiveExerciseUiState(
            localId = "curl",
            exercise = benchPress,
            previousSets = history.sets,
            sets = history.latestSets.map { ActiveSetUiState(it.sortOrder.toString()) }
        )
        val withThird = appendSetToActiveExercise(exercise, prefsKg)
        val third = withThird.sets.last()
        assertEquals("8 kg x 6", third.previousText)
        assertEquals("8", third.weightInput)
        assertEquals("6", third.repsInput)
        assertEquals("-", appendSetToActiveExercise(withThird, prefsKg).sets.last().previousText)
    }

    @Test
    fun olderWarmupsAndNormalSetsFillOnlyMissingPositionsOfTheirOwnType() {
        val first = WorkoutSet(sortOrder = 0, weightKg = 50.0)
        val warmup = WorkoutSet(sortOrder = 0, setType = SetType.WARMUP, weightKg = 20.0)
        val second = WorkoutSet(sortOrder = 2, weightKg = 45.0)
        val history = previousExerciseLookup(
            listOf(
                listOf(first),
                listOf(warmup, first.copy(sortOrder = 1, weightKg = 40.0), second),
                listOf(warmup.copy(weightKg = 10.0), warmup.copy(sortOrder = 1, weightKg = 25.0))
            ),
            workoutNote = "latest"
        )
        assertEquals(listOf(first), history.latestSets)
        val matched = matchPreviousSetsByType(
            listOf(SetType.WARMUP, SetType.WARMUP, SetType.NORMAL, SetType.NORMAL, SetType.NORMAL),
            history.sets
        )
        assertEquals(listOf(20.0, 25.0, 50.0, 45.0, null), matched.map { it?.weightKg })
        assertEquals("latest", history.workoutNote)
    }
}
