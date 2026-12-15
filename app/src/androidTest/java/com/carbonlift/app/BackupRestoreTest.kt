package com.carbonlift.app

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.carbonlift.app.data.local.CarbonLiftDatabase
import com.carbonlift.app.data.model.*
import com.carbonlift.app.data.repository.WorkoutRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class BackupRestoreTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private suspend fun withStore(block: suspend (WorkoutRepository) -> Unit) {
        val db = Room.inMemoryDatabaseBuilder(context, CarbonLiftDatabase::class.java).build()
        try {
            CarbonLiftDatabase.seedInitialData(db)
            block(WorkoutRepository(context.resources, db))
        } finally {
            db.close()
        }
    }

    @Test
    fun restoreKeepsHistoryWhenIdsChangeAndDoesNotDuplicateOnRetry() = runBlocking {
        withStore { source ->
            val folder = source.createFolder("Pull")
            source.deleteRoutine(source.saveRoutine(folderId = folder, name = "Deleted", exercises = emptyList()))
            val lat = source.allExercisesFlow.first().single { it.name == "Lat Pulldown (Cable)" }
            val routine = source.saveRoutine(folderId = folder, name = "Back", exercises = listOf(
                RoutineExerciseItem(exercise = lat, sortOrder = 0, routineNote = "Slow reps", restTimerSeconds = 72,
                    sets = listOf(RoutineSetTemplate(sortOrder = 0, reps = 8, repRangeEnd = 10)))
            ))
            source.setWeightPerSide(lat.id, true)
            source.saveMeasurement(BodyMeasurement(recordedAtMillis = 100, bodyWeightKg = 75.4, waistCm = 81.5))
            for (day in 1..2) {
                val start = day * 100000L
                source.saveWorkout(WorkoutWithExercises(
                    name = "Day $day", startedAtMillis = start, endedAtMillis = start + 60000,
                    durationSeconds = 60, routineId = routine,
                    exercises = listOf(WorkoutExerciseItem(
                        exercise = lat, sortOrder = 0, workoutNote = "Note $day",
                        sets = listOf(WorkoutSet(sortOrder = 0, weightKg = day * 10.0, reps = 10, rpe = 8.5))
                    ))
                ))
            }
            val backup = source.snapshot()
            withStore { target ->
                repeat(2) {
                    target.restoreBackup(backup)
                    val plan = target.routinesFlow.first().single()
                    val restored = target.workoutsFlow.first()
                    assertEquals(listOf("Day 2", "Day 1"), restored.map { it.name })
                    assertEquals(listOf(plan.id, plan.id), restored.map { it.routineId })
                    assertEquals(listOf(3, 3), restored.map { it.totalRecords })
                    assertEquals("Note 2", target.recentExercisesFlow.first().single().lastWorkoutNote)
                    assertEquals(400.0, restored.first().totalVolumeKg, 0.001)
                    assertEquals(10, plan.exercises.single().sets.single().repRangeEnd)
                    assertEquals(81.5, target.measurementsFlow.first().single().waistCm)
                    assertEquals("Pull", target.foldersFlow.first().single { !it.isDefault }.name)
                }
            }
        }
    }
}
