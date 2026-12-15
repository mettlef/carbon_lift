package com.carbonlift.app.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class RoutineExerciseRelation(
    @Embedded val routineExercise: RoutineExerciseEntity,
    @Relation(parentColumn = "exerciseId", entityColumn = "id")
    val exercise: ExerciseEntity,
    @Relation(parentColumn = "id", entityColumn = "routineExerciseId")
    val sets: List<RoutineSetEntity>
)

data class RoutineRelation(
    @Embedded val routine: RoutineEntity,
    @Relation(
        entity = RoutineExerciseEntity::class,
        parentColumn = "id",
        entityColumn = "routineId"
    )
    val exercises: List<RoutineExerciseRelation>
)

data class WorkoutExerciseRelation(
    @Embedded val workoutExercise: WorkoutExerciseEntity,
    @Relation(parentColumn = "exerciseId", entityColumn = "id")
    val exercise: ExerciseEntity,
    @Relation(parentColumn = "id", entityColumn = "workoutExerciseId")
    val sets: List<WorkoutSetEntity>
)

data class WorkoutRelation(
    @Embedded val workout: WorkoutEntity,
    @Relation(
        entity = WorkoutExerciseEntity::class,
        parentColumn = "id",
        entityColumn = "workoutId"
    )
    val exercises: List<WorkoutExerciseRelation>
)

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises WHERE isDeleted = 0 ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE isDeleted = 0 AND lastUsedAt > 0 ORDER BY lastUsedAt DESC LIMIT 12")
    fun observeRecent(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE isDeleted = 0 AND isCustom = 1 ORDER BY name COLLATE NOCASE ASC")
    fun observeCustom(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE id = :id")
    fun observeById(id: Long): Flow<ExerciseEntity?>

    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun getById(id: Long): ExerciseEntity?

    @Query("SELECT * FROM exercises ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAllOnce(): List<ExerciseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(exercise: ExerciseEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(exercises: List<ExerciseEntity>)

    @Update
    suspend fun update(exercise: ExerciseEntity)

    @Update
    suspend fun updateAll(exercises: List<ExerciseEntity>)

    @Query("UPDATE exercises SET weightPerSide = :enabled WHERE id = :exerciseId")
    suspend fun setWeightPerSide(exerciseId: Long, enabled: Boolean)

    @Query("SELECT id FROM exercises WHERE weightPerSide = 1")
    fun observeWeightPerSideIds(): Flow<List<Long>>

    @Query("UPDATE exercises SET lastUsedAt = :timestamp, lastWorkoutNote = :note WHERE id = :exerciseId")
    suspend fun updateUsageAndNote(exerciseId: Long, timestamp: Long, note: String)

    @Query("DELETE FROM exercises WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE exercises SET isDeleted = 1 WHERE id = :id")
    suspend fun softDeleteById(id: Long)

    @Query("SELECT (SELECT COUNT(*) FROM routine_exercises WHERE exerciseId = :id) + (SELECT COUNT(*) FROM workout_exercises WHERE exerciseId = :id)")
    suspend fun referenceCount(id: Long): Int

    @Query("SELECT COUNT(*) FROM exercises")
    suspend fun count(): Int
}

@Dao
interface RoutineDao {
    @Query("SELECT * FROM routine_folders ORDER BY isDefault ASC, sortOrder ASC, id ASC")
    fun observeFolders(): Flow<List<RoutineFolderEntity>>

    @Transaction
    @Query("SELECT * FROM routines ORDER BY sortOrder ASC, id ASC")
    fun observeRoutines(): Flow<List<RoutineRelation>>

    @Transaction
    @Query("SELECT * FROM routines WHERE id = :id")
    fun observeRoutineById(id: Long): Flow<RoutineRelation?>

    @Transaction
    @Query("SELECT * FROM routines WHERE id = :id")
    suspend fun getRoutineById(id: Long): RoutineRelation?

    @Query("SELECT * FROM routine_folders ORDER BY isDefault ASC, sortOrder ASC, id ASC")
    suspend fun getFoldersOnce(): List<RoutineFolderEntity>

    @Transaction
    @Query("SELECT * FROM routines ORDER BY sortOrder ASC, id ASC")
    suspend fun getRoutinesOnce(): List<RoutineRelation>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: RoutineFolderEntity): Long

    @Update
    suspend fun updateFolder(folder: RoutineFolderEntity)

    @Query("UPDATE routine_folders SET isExpanded = :expanded WHERE id = :folderId")
    suspend fun setFolderExpanded(folderId: Long, expanded: Boolean)

    @Query("UPDATE routines SET folderId = :targetFolderId WHERE folderId = :sourceFolderId")
    suspend fun moveRoutinesToFolder(sourceFolderId: Long, targetFolderId: Long)

    @Query("UPDATE routines SET folderId = :targetFolderId, sortOrder = :sortOrder WHERE id = :routineId")
    suspend fun updateRoutineFolderAndOrder(routineId: Long, targetFolderId: Long, sortOrder: Int)

    @Query("DELETE FROM routine_folders WHERE id = :folderId AND isDefault = 0")
    suspend fun deleteFolder(folderId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutine(routine: RoutineEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutineExercise(exercise: RoutineExerciseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutineSets(sets: List<RoutineSetEntity>)

    @Query("DELETE FROM routine_exercises WHERE routineId = :routineId")
    suspend fun deleteRoutineExercises(routineId: Long)

    @Query("DELETE FROM routines WHERE id = :routineId")
    suspend fun deleteRoutine(routineId: Long)

    @Query("SELECT COUNT(*) FROM routine_folders")
    suspend fun folderCount(): Int

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM routines WHERE folderId = :folderId")
    suspend fun nextSortOrderForFolder(folderId: Long): Int
}

@Dao
interface WorkoutDao {
    @Transaction
    @Query("SELECT * FROM workouts ORDER BY startedAtMillis DESC")
    fun observeAllWorkouts(): Flow<List<WorkoutRelation>>

    @Transaction
    @Query("SELECT * FROM workouts WHERE id = :id")
    fun observeWorkoutById(id: Long): Flow<WorkoutRelation?>

    @Transaction
    @Query("SELECT * FROM workouts ORDER BY startedAtMillis DESC")
    suspend fun getAllWorkoutsOnce(): List<WorkoutRelation>

    @Transaction
    @Query("SELECT * FROM workouts WHERE id = :id")
    suspend fun getWorkoutById(id: Long): WorkoutRelation?

    @Query("""
        SELECT s.* FROM workout_sets s
        JOIN workout_exercises x ON x.id = s.workoutExerciseId
        JOIN workouts w ON w.id = x.workoutId
        WHERE x.exerciseId = :exerciseId AND s.isCompleted = 1
          AND (:routineId IS NULL OR w.routineId = :routineId)
          AND (:excludeWorkoutId IS NULL OR w.startedAtMillis <
              (SELECT startedAtMillis FROM workouts WHERE id = :excludeWorkoutId))
        ORDER BY w.startedAtMillis DESC, w.id DESC, x.sortOrder, x.id, s.sortOrder, s.id
    """)
    suspend fun getCompletedExerciseSets(
        exerciseId: Long,
        routineId: Long?,
        excludeWorkoutId: Long?
    ): List<WorkoutSetEntity>

    @Query("SELECT startedAtMillis FROM workouts WHERE startedAtMillis >= :startMillis AND startedAtMillis < :endMillis")
    suspend fun getWorkoutTimestampsInRange(startMillis: Long, endMillis: Long): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkout(workout: WorkoutEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutExercise(exercise: WorkoutExerciseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutSets(sets: List<WorkoutSetEntity>)

    @Query("DELETE FROM workout_exercises WHERE workoutId = :workoutId")
    suspend fun deleteWorkoutExercises(workoutId: Long)

    @Query("DELETE FROM workouts WHERE id = :workoutId")
    suspend fun deleteWorkout(workoutId: Long)

    @Query("DELETE FROM workouts")
    suspend fun deleteAllWorkouts()

    @Query("DELETE FROM routines")
    suspend fun deleteAllRoutines()
}

@Dao
interface MeasurementDao {
    @Query("SELECT * FROM body_measurements ORDER BY recordedAtMillis DESC")
    fun observeAll(): Flow<List<BodyMeasurementEntity>>

    @Query("SELECT * FROM body_measurements ORDER BY recordedAtMillis DESC")
    suspend fun getAllOnce(): List<BodyMeasurementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: BodyMeasurementEntity): Long

    @Query("DELETE FROM body_measurements WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM body_measurements")
    suspend fun deleteAll()
}
