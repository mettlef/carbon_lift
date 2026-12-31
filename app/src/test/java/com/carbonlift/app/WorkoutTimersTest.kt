package com.carbonlift.app

import com.carbonlift.app.data.model.*
import com.carbonlift.app.ui.ElapsedCounter
import com.carbonlift.app.ui.advanceTimers
import com.carbonlift.app.ui.remainingSeconds
import org.junit.Assert.*
import org.junit.Test

class WorkoutTimersTest {
    @Test fun delayedTicksIncludeSleepAndKeepFractionalTime() {
        val clock = ElapsedCounter()
        clock.start(100)
        assertEquals(1, clock.takeSeconds(1550))
        assertEquals(120, clock.takeSeconds(121999))
        assertEquals(1, clock.takeSeconds(122100))
        assertEquals(0, clock.takeSeconds(122100))
        clock.start(200000)
        assertEquals(2, clock.takeSeconds(202000))
    }

    @Test fun countdownRoundsUpAndStopsAtZero() {
        assertEquals(75, remainingSeconds(80000, 5001))
        assertEquals(1, remainingSeconds(80000, 79999))
        assertEquals(0, remainingSeconds(80000, 80000))
        assertEquals(0, remainingSeconds(80000, 180000))
    }

    @Test fun onlyLiveWorkoutAndRunningSetsAdvance() {
        val exercise = Exercise(name = "Plank", equipment = Equipment.NONE,
            primaryMuscle = MuscleGroup.ABDOMINALS, exerciseType = ExerciseType.DURATION)
        val sets = listOf(
            ActiveSetUiState("1", durationSecondsInput = 10, isTimerRunning = true),
            ActiveSetUiState("2", durationSecondsInput = 15)
        )
        val session = ActiveWorkoutSession(title = "Test", elapsedSeconds = 12,
            exercises = listOf(ActiveExerciseUiState("ex", exercise, sets = sets)))
        val updated = session.advanceTimers(90)
        assertEquals(102, updated.elapsedSeconds)
        assertEquals(listOf(100, 15), updated.exercises.single().sets.map { it.durationSecondsInput })
        val history = session.copy(editingWorkoutId = 1)
        assertSame(history, history.advanceTimers(90))
    }
}
