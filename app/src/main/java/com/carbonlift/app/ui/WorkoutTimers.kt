package com.carbonlift.app.ui

import com.carbonlift.app.data.model.ActiveWorkoutSession

// All timestamps use elapsedRealtime, including time spent in deep sleep.
internal class ElapsedCounter {
    private var lastMillis = 0L

    fun start(now: Long) {
        lastMillis = now
    }

    fun takeSeconds(now: Long): Int {
        val seconds = ((now - lastMillis) / 1000).toInt()
        lastMillis += seconds * 1000L
        return seconds
    }
}

internal fun remainingSeconds(deadline: Long, now: Long): Int =
    ((deadline - now).coerceAtLeast(0) + 999).div(1000).toInt()

internal fun ActiveWorkoutSession.advanceTimers(seconds: Int): ActiveWorkoutSession {
    if (seconds <= 0 || editingWorkoutId != null) return this
    return copy(
        elapsedSeconds = elapsedSeconds + seconds,
        exercises = exercises.map { exercise ->
            if (exercise.sets.none { it.isTimerRunning }) exercise
            else exercise.copy(sets = exercise.sets.map { set ->
                if (!set.isTimerRunning) set
                else set.copy(durationSecondsInput = (set.durationSecondsInput ?: 0) + seconds)
            })
        }
    )
}
