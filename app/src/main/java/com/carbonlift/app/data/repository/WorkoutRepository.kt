package com.carbonlift.app.data.repository

import androidx.room.withTransaction
import com.carbonlift.app.R
import com.carbonlift.app.data.local.BodyMeasurementEntity
import com.carbonlift.app.data.local.CarbonLiftDatabase
import com.carbonlift.app.data.local.ExerciseEntity
import com.carbonlift.app.data.local.SeedCatalog
import com.carbonlift.app.data.local.RoutineEntity
import com.carbonlift.app.data.local.RoutineExerciseEntity
import com.carbonlift.app.data.local.RoutineExerciseRelation
import com.carbonlift.app.data.local.RoutineFolderEntity
import com.carbonlift.app.data.local.RoutineRelation
import com.carbonlift.app.data.local.RoutineSetEntity
import com.carbonlift.app.data.local.WorkoutEntity
import com.carbonlift.app.data.local.WorkoutExerciseEntity
import com.carbonlift.app.data.local.WorkoutExerciseRelation
import com.carbonlift.app.data.local.WorkoutRelation
import com.carbonlift.app.data.local.WorkoutSetEntity
import com.carbonlift.app.data.model.BodyMeasurement
import com.carbonlift.app.data.model.Equipment
import com.carbonlift.app.data.model.Exercise
import com.carbonlift.app.data.model.ExerciseType
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.data.model.PrBadge
import com.carbonlift.app.data.model.PreviousWorkoutMode
import com.carbonlift.app.data.model.RoutineExerciseItem
import com.carbonlift.app.data.model.RoutineFolder
import com.carbonlift.app.data.model.RoutineSetTemplate
import com.carbonlift.app.data.model.RoutineWithExercises
import com.carbonlift.app.data.model.SetType
import com.carbonlift.app.data.model.UnitFormatter
import com.carbonlift.app.data.model.UserPreferences
import com.carbonlift.app.data.model.WorkoutExerciseItem
import com.carbonlift.app.data.model.WorkoutSet
import com.carbonlift.app.data.model.WorkoutWithExercises
import com.carbonlift.app.data.model.bodyWeightAt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale

@Serializable
data class BackupPayload(
    val version: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val customExercises: List<Exercise> = emptyList(),
    val folders: List<RoutineFolder> = emptyList(),
    val routines: List<RoutineWithExercises> = emptyList(),
    val workouts: List<WorkoutWithExercises> = emptyList(),
    val measurements: List<BodyMeasurement> = emptyList(),
    val perSideBuiltIns: List<String> = emptyList(),
    val preferences: UserPreferences? = null,
    val languageTags: String? = null
)

data class PreviousExerciseLookup(
    val latestSets: List<WorkoutSet>,
    val sets: List<WorkoutSet>,
    val workoutNote: String
)

/**
 * The most recent session supplies the initial rows. For each additional set of a
 * given type, use the newest session that reached that position within the type.
 */
internal fun previousExerciseLookup(
    newestFirst: List<List<WorkoutSet>>,
    workoutNote: String
): PreviousExerciseLookup {
    val latest = newestFirst.firstOrNull().orEmpty()
    val matches = latest.toMutableList()
    val matchedCounts = latest.groupingBy { it.setType }.eachCount().toMutableMap()
    for (session in newestFirst.drop(1)) {
        val positions = mutableMapOf<SetType, Int>()
        for (set in session) {
            val position = positions.getOrDefault(set.setType, 0) + 1
            positions[set.setType] = position
            if (position > matchedCounts.getOrDefault(set.setType, 0)) {
                matches.add(set)
                matchedCounts[set.setType] = position
            }
        }
    }
    return PreviousExerciseLookup(latest, matches, workoutNote)
}

class WorkoutRepository(
    private val resources: android.content.res.Resources,
    private val db: CarbonLiftDatabase,
    private val onWorkoutsChanged: () -> Unit = {}
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val exerciseDao = db.exerciseDao()
    private val routineDao = db.routineDao()
    private val workoutDao = db.workoutDao()
    private val measurementDao = db.measurementDao()

    // --- Flows ---

    val allExercisesFlow: Flow<List<Exercise>> =
        exerciseDao.observeAll().map { list -> list.map { it.toDomain() } }

    val recentExercisesFlow: Flow<List<Exercise>> =
        exerciseDao.observeRecent().map { list -> list.map { it.toDomain() } }

    val customExercisesFlow: Flow<List<Exercise>> =
        exerciseDao.observeCustom().map { list -> list.map { it.toDomain() } }

    fun observeExercise(id: Long): Flow<Exercise?> =
        exerciseDao.observeById(id).map { it?.toDomain() }

    val foldersFlow: Flow<List<RoutineFolder>> =
        routineDao.observeFolders().map { list -> list.map { it.toDomain() } }

    val routinesFlow: Flow<List<RoutineWithExercises>> =
        routineDao.observeRoutines().map { list -> list.map { it.toDomain() } }

    fun observeRoutine(id: Long): Flow<RoutineWithExercises?> =
        routineDao.observeRoutineById(id).map { it?.toDomain() }

    val measurementsFlow: Flow<List<BodyMeasurement>> =
        measurementDao.observeAll().map { list -> list.map { it.toDomain() } }

    val workoutsFlow: Flow<List<WorkoutWithExercises>> =
        combine(workoutDao.observeAllWorkouts(), measurementsFlow) { list, measurements ->
            list.map { it.toDomain(measurements) }
        }

    fun observeWorkout(id: Long): Flow<WorkoutWithExercises?> =
        combine(workoutDao.observeWorkoutById(id), measurementsFlow) { workout, measurements ->
            workout?.toDomain(measurements)
        }

    // --- Exercises ---

    val weightPerSideIds = exerciseDao.observeWeightPerSideIds().map { it.toSet() }

    suspend fun setWeightPerSide(exerciseId: Long, enabled: Boolean) {
        exerciseDao.setWeightPerSide(exerciseId, enabled)
    }

    suspend fun saveCustomExercise(
        id: Long = 0L,
        name: String,
        equipment: Equipment,
        primaryMuscle: MuscleGroup,
        secondaryMuscles: List<MuscleGroup>,
        exerciseType: ExerciseType,
        imageUri: String?
    ): Long {
        val existing = if (id > 0L) exerciseDao.getById(id) else null
        val entity = ExerciseEntity(
            id = existing?.id ?: id,
            name = name.trim(),
            equipment = equipment,
            primaryMuscle = primaryMuscle,
            secondaryMusclesJson = json.encodeToString(secondaryMuscles.distinct()),
            // Exercise type is immutable after creation
            exerciseType = existing?.exerciseType ?: exerciseType,
            isCustom = existing?.isCustom ?: true,
            imageUri = imageUri,
            lastWorkoutNote = existing?.lastWorkoutNote ?: "",
            lastUsedAt = existing?.lastUsedAt ?: 0L,
            weightPerSide = existing?.weightPerSide ?: false,
            isDeleted = false
        )
        // Use UPDATE when editing so REPLACE doesn't DELETE+INSERT and cascade-wipe historical workouts
        return if (existing != null) {
            exerciseDao.update(entity)
            existing.id
        } else {
            exerciseDao.insert(entity)
        }
    }

    suspend fun deleteExercise(id: Long) {
        if (exerciseDao.referenceCount(id) > 0) {
            exerciseDao.softDeleteById(id)
        } else {
            exerciseDao.deleteById(id)
        }
    }

    // --- Folders & Routines ---

    suspend fun createFolder(name: String): Long {
        val folders = routineDao.getFoldersOnce()
        val maxSort = folders.maxOfOrNull { it.sortOrder } ?: 0
        return routineDao.insertFolder(
            RoutineFolderEntity(
                name = name.trim(),
                sortOrder = maxSort + 1,
                isDefault = false,
                isExpanded = true
            )
        )
    }

    suspend fun setFolderExpanded(folderId: Long, expanded: Boolean) {
        routineDao.setFolderExpanded(folderId, expanded)
    }

    suspend fun deleteFolderAndRoutines(folderId: Long) {
        if (folderId == CarbonLiftDatabase.DEFAULT_FOLDER_ID) return
        routineDao.deleteFolder(folderId)
    }

    suspend fun deleteFolderMoveRoutinesToDefault(folderId: Long) {
        if (folderId == CarbonLiftDatabase.DEFAULT_FOLDER_ID) return
        db.withTransaction {
            routineDao.moveRoutinesToFolder(folderId, CarbonLiftDatabase.DEFAULT_FOLDER_ID)
            routineDao.deleteFolder(folderId)
        }
    }

    suspend fun moveOrReorderRoutine(routineId: Long, targetFolderId: Long, newIndexInFolder: Int) {
        db.withTransaction {
            val allRoutines = routineDao.getRoutinesOnce()
            val moving = allRoutines.find { it.routine.id == routineId } ?: return@withTransaction
            val targetSiblings = allRoutines
                .filter { it.routine.folderId == targetFolderId && it.routine.id != routineId }
                .sortedBy { it.routine.sortOrder }
                .toMutableList()
            val clampedIndex = newIndexInFolder.coerceIn(0, targetSiblings.size)
            targetSiblings.add(clampedIndex, moving)
            targetSiblings.forEachIndexed { idx, rel ->
                routineDao.updateRoutineFolderAndOrder(rel.routine.id, targetFolderId, idx)
            }
        }
    }

    suspend fun saveRoutine(
        id: Long = 0L,
        folderId: Long,
        name: String,
        exercises: List<RoutineExerciseItem>
    ): Long {
        return db.withTransaction {
            val sortOrder = if (id > 0L) {
                routineDao.getRoutineById(id)?.routine?.sortOrder ?: 0
            } else {
                routineDao.nextSortOrderForFolder(folderId)
            }
            val routineId = routineDao.insertRoutine(
                RoutineEntity(
                    id = id,
                    folderId = folderId,
                    name = name.trim().ifEmpty { resources.getString(R.string.my_routine) },
                    sortOrder = sortOrder
                )
            )
            if (id > 0L) {
                routineDao.deleteRoutineExercises(routineId)
            }
            exercises.forEachIndexed { idx, item ->
                val rxId = routineDao.insertRoutineExercise(
                    RoutineExerciseEntity(
                        routineId = routineId,
                        exerciseId = item.exercise.id,
                        sortOrder = idx,
                        restTimerSeconds = item.restTimerSeconds,
                        routineNote = item.routineNote.trim()
                    )
                )
                val setEntities = item.sets.mapIndexed { sIdx, set ->
                    RoutineSetEntity(
                        routineExerciseId = rxId,
                        sortOrder = sIdx,
                        setType = set.setType,
                        weightKg = set.weightKg,
                        reps = set.reps,
                        repRangeEnd = set.repRangeEnd,
                        durationSeconds = set.durationSeconds,
                        distanceKm = set.distanceKm
                    )
                }
                if (setEntities.isNotEmpty()) {
                    routineDao.insertRoutineSets(setEntities)
                }
            }
            routineId
        }
    }

    suspend fun deleteRoutine(routineId: Long) {
        routineDao.deleteRoutine(routineId)
    }

    // --- Workouts & PR / Pre-fill Logic ---

    suspend fun getPreviousForExercise(
        exerciseId: Long,
        mode: PreviousWorkoutMode,
        routineId: Long?,
        excludeWorkoutId: Long? = null
    ): PreviousExerciseLookup {
        val preferredRoutine = routineId.takeIf { mode == PreviousWorkoutMode.SAME_ROUTINE }
        val history = workoutDao.getCompletedExerciseSets(exerciseId, preferredRoutine, excludeWorkoutId)
            .ifEmpty {
                // Preserve the existing fallback for an exercise new to this routine.
                if (preferredRoutine != null) workoutDao.getCompletedExerciseSets(exerciseId, null, excludeWorkoutId)
                else emptyList()
            }
        return previousExerciseLookup(
            newestFirst = history.groupBy { it.workoutExerciseId }.values.map { sets ->
                sets.map { it.toDomain() }
            },
            workoutNote = exerciseDao.getById(exerciseId)?.lastWorkoutNote.orEmpty()
        )
    }

    suspend fun getHistoricalPrThresholds(
        exerciseId: Long,
        excludeWorkoutId: Long? = null
    ): HistoricalPrMetrics {
        val workouts = workoutDao.getAllWorkoutsOnce()
            .filter { it.workout.id != excludeWorkoutId }
        val state = MutablePrState()
        for (w in workouts) {
            accumulateWorkoutIntoPrState(state, exerciseId, w)
        }
        return state.toSnapshot()
    }

    private fun accumulateWorkoutIntoPrState(
        state: MutablePrState,
        exerciseId: Long,
        workout: WorkoutRelation
    ) {
        var workoutReps = 0
        var workoutDuration = 0
        for (ex in workout.exercises) {
            if (ex.exercise.id != exerciseId) continue
            for (s in ex.sets) {
                if (!s.isCompleted || s.setType == SetType.WARMUP) continue
                val wt = s.weightKg ?: 0.0
                val reps = s.reps ?: 0
                val dur = s.durationSeconds ?: 0
                val dist = s.distanceKm ?: 0.0
                if (wt > state.maxWeightKg) state.maxWeightKg = wt
                val oneRm = UnitFormatter.calculateEpley1Rm(wt, reps)
                if (oneRm > state.max1RmKg) state.max1RmKg = oneRm
                val setVol = wt * reps
                if (setVol > state.maxSetVolumeKg) state.maxSetVolumeKg = setVol
                if (reps > state.maxReps) state.maxReps = reps
                workoutReps += reps
                if (reps > 0 && s.weightKg != null) {
                    val cur = state.minAssistanceKg
                    if (cur == null || s.weightKg < cur) state.minAssistanceKg = s.weightKg
                }
                if (dur > state.maxDurationSeconds) state.maxDurationSeconds = dur
                workoutDuration += dur
                if (dist > state.maxDistanceKm) state.maxDistanceKm = dist
                val speed = UnitFormatter.calculateSpeedKmh(dist, dur)
                if (speed > state.maxSpeedKmh) state.maxSpeedKmh = speed
                val work = when (ex.exercise.exerciseType) {
                    ExerciseType.DURATION_AND_WEIGHT -> UnitFormatter.calculateDurationWeightWork(wt, dur)
                    ExerciseType.WEIGHT_AND_DISTANCE -> UnitFormatter.calculateCarryWork(wt, dist)
                    else -> 0.0
                }
                if (work > state.maxWorkScore) state.maxWorkScore = work
            }
        }
        if (workoutReps > state.maxSessionReps) state.maxSessionReps = workoutReps
        if (workoutDuration > state.maxSessionDurationSeconds) state.maxSessionDurationSeconds = workoutDuration
    }

    suspend fun saveWorkout(workout: WorkoutWithExercises): Long =
        db.withTransaction { writeWorkout(workout, restoring = false) }.also { onWorkoutsChanged() }

    // Backup sets already carry their historical badges. Re-evaluating them against
    // today's database changes records and scans the full history for every exercise.
    private suspend fun writeWorkout(workout: WorkoutWithExercises, restoring: Boolean): Long {
        val isEditing = workout.id > 0L
        val workoutId = workoutDao.insertWorkout(
            WorkoutEntity(
                id = workout.id,
                name = workout.name.trim().ifEmpty { resources.getString(R.string.workout) },
                routineId = workout.routineId,
                startedAtMillis = workout.startedAtMillis,
                endedAtMillis = workout.endedAtMillis,
                durationSeconds = workout.durationSeconds,
                description = workout.description.trim(),
                mediaUrisJson = json.encodeToString(workout.mediaUris)
            )
        )
        if (isEditing) {
            workoutDao.deleteWorkoutExercises(workoutId)
        }

        val prStates = mutableMapOf<Long, MutablePrState>()
        workout.exercises.forEachIndexed { idx, exItem ->
            val state = if (restoring) null else prStates.getOrPut(exItem.exercise.id) {
                getHistoricalPrThresholds(exItem.exercise.id, excludeWorkoutId = workoutId).toMutableState()
            }

            val wxId = workoutDao.insertWorkoutExercise(
                WorkoutExerciseEntity(
                    workoutId = workoutId,
                    exerciseId = exItem.exercise.id,
                    sortOrder = idx,
                    restTimerSeconds = exItem.restTimerSeconds,
                    routineNoteSnapshot = exItem.routineNoteSnapshot,
                    workoutNote = exItem.workoutNote.trim()
                )
            )

            val setEntities = exItem.sets.mapIndexed { sIdx, s ->
                val badges = if (state == null) s.prBadges else evaluateAndAdvancePrs(
                    type = exItem.exercise.exerciseType,
                    set = s,
                    state = state
                )
                WorkoutSetEntity(
                    workoutExerciseId = wxId,
                    sortOrder = sIdx,
                    setType = s.setType,
                    weightKg = s.weightKg,
                    reps = s.reps,
                    durationSeconds = s.durationSeconds,
                    distanceKm = s.distanceKm,
                    rpe = s.rpe,
                    isCompleted = s.isCompleted,
                    prBadgesJson = json.encodeToString(badges)
                )
            }
            if (setEntities.isNotEmpty()) {
                workoutDao.insertWorkoutSets(setEntities)
            }

            // Update recent exercise timestamp & carry-over workout note to next workout
            if (!restoring || workout.startedAtMillis >= exItem.exercise.lastUsedAt) {
                exerciseDao.updateUsageAndNote(
                    exerciseId = exItem.exercise.id,
                    timestamp = workout.startedAtMillis,
                    note = exItem.workoutNote.trim()
                )
            }
        }
        return workoutId
    }

    suspend fun deleteWorkout(workoutId: Long) {
        workoutDao.deleteWorkout(workoutId)
        onWorkoutsChanged()
    }

    // --- Measurements ---

    suspend fun saveMeasurement(m: BodyMeasurement): Long {
        return measurementDao.insert(m.toEntity())
    }

    suspend fun deleteMeasurement(id: Long) {
        measurementDao.deleteById(id)
    }

    // --- Export / Import ---

    internal suspend fun snapshot(): BackupPayload = db.withTransaction {
        val exercises = exerciseDao.getAllOnce()
        val folders = routineDao.getFoldersOnce().map { it.toDomain() }
        // Media for custom exercises is stored once in customExercises. Do not
        // duplicate private device paths inside every historical exercise.
        val routines = routineDao.getRoutinesOnce().map { relation ->
            val routine = relation.toDomain()
            routine.copy(exercises = routine.exercises.map { it.copy(exercise = it.exercise.copy(imageUri = null)) })
        }
        val workouts = workoutDao.getAllWorkoutsOnce().map { relation ->
            val workout = relation.toDomain()
            workout.copy(exercises = workout.exercises.map { it.copy(exercise = it.exercise.copy(imageUri = null)) })
        }
        val measurements = measurementDao.getAllOnce().map { it.toDomain() }
        BackupPayload(
            customExercises = exercises.filter { it.isCustom }.map { it.toDomain() },
            perSideBuiltIns = exercises.filter { !it.isCustom && it.weightPerSide }.map { it.name },
            folders = folders,
            routines = routines,
            workouts = workouts,
            measurements = measurements
        )
    }

    suspend fun exportWorkoutsHevyCsv(): String {
        val workouts = workoutDao.getAllWorkoutsOnce().map { it.toDomain() }
        return HevyCsvExporter.exportWorkouts(workouts)
    }

    internal suspend fun restoreBackup(payload: BackupPayload) {
        db.withTransaction {
            // A restore can start before the asynchronous first-launch seed finishes.
            if (exerciseDao.count() == 0 || routineDao.folderCount() == 0) {
                CarbonLiftDatabase.ensureDefaults(db)
            }
            val catalog = exerciseDao.getAllOnce()
            val builtIns = catalog.filterNot { it.isCustom }.associateBy { it.name.lowercase() }
            val perSide = payload.perSideBuiltIns.toSet()
            for (ex in builtIns.values) {
                if (ex.name in perSide && !ex.weightPerSide) exerciseDao.setWeightPerSide(ex.id, true)
            }

            val custom = catalog.filter { it.isCustom }.matchesBy { it.toDomain().backupKey() }
            val customIds = mutableMapOf<Long, Long>()
            for (ex in payload.customExercises) {
                val match = custom[ex.backupKey()]?.removeFirstOrNull()
                val id = match?.id ?: exerciseDao.insert(
                    ExerciseEntity(
                        name = ex.name,
                        equipment = ex.equipment,
                        primaryMuscle = ex.primaryMuscle,
                        secondaryMusclesJson = json.encodeToString(ex.secondaryMuscles),
                        exerciseType = ex.exerciseType,
                        isCustom = true,
                        imageUri = ex.imageUri,
                        lastWorkoutNote = ex.lastWorkoutNote,
                        lastUsedAt = ex.lastUsedAt,
                        isDeleted = ex.isDeleted,
                        weightPerSide = ex.weightPerSide
                    )
                )
                if (match != null) {
                    val updated = match.copy(
                        imageUri = match.imageUri ?: ex.imageUri,
                        weightPerSide = match.weightPerSide || ex.weightPerSide
                    )
                    if (updated != match) exerciseDao.update(updated)
                }
                customIds[ex.id] = id
            }
            val localExercises = exerciseDao.getAllOnce().associate { it.id to it.toDomain() }
            fun resolve(ex: Exercise): Exercise {
                val name = ex.name.lowercase()
                val id = customIds[ex.id] ?: builtIns[name]?.id
                    ?: SeedCatalog.legacyNameToHevyName[name]?.let { builtIns[it.lowercase()]?.id }
                return localExercises[id] ?: throw IllegalArgumentException(resources.getString(R.string.invalid_file))
            }

            val defaultId = CarbonLiftDatabase.DEFAULT_FOLDER_ID
            val folderIds = mutableMapOf(defaultId to defaultId)
            val folders = routineDao.getFoldersOnce().filterNot { it.isDefault }.matchesBy { it.name }
            for (f in payload.folders) {
                if (f.isDefault) {
                    folderIds[f.id] = defaultId
                    routineDao.setFolderExpanded(defaultId, f.isExpanded)
                } else {
                    folderIds[f.id] = folders[f.name]?.removeFirstOrNull()?.id ?: routineDao.insertFolder(
                        RoutineFolderEntity(name = f.name, sortOrder = f.sortOrder, isExpanded = f.isExpanded)
                    )
                }
            }

            val routineIds = mutableMapOf<Long, Long>()
            val routines = routineDao.getRoutinesOnce().map { it.toDomain() }.matchesBy { it.backupKey() }
            for (r in payload.routines) {
                val plan = r.copy(
                    folderId = folderIds[r.folderId] ?: defaultId,
                    exercises = r.exercises.map { it.copy(exercise = resolve(it.exercise)) }
                )
                routineIds[r.id] = routines[plan.backupKey()]?.removeFirstOrNull()?.id
                    ?: saveRoutine(folderId = plan.folderId, name = plan.name, exercises = plan.exercises)
            }

            val workouts = workoutDao.getAllWorkoutsOnce().map { it.toDomain() }.matchesBy { it.backupKey() }
            // Replay oldest first so the most recent note is the one offered next time.
            for (w in payload.workouts.sortedWith(compareBy({ it.startedAtMillis }, { it.id }))) {
                val workout = w.copy(
                    id = 0L,
                    routineId = routineIds[w.routineId],
                    exercises = w.exercises.map { it.copy(exercise = resolve(it.exercise)) }
                )
                if (workouts[workout.backupKey()]?.removeFirstOrNull() == null) {
                    writeWorkout(workout, restoring = true)
                }
            }

            val measurements = measurementDao.getAllOnce().map { it.toDomain() }.matchesBy { it.copy(id = 0L) }
            for (m in payload.measurements.sortedBy { it.id }) {
                val entry = m.copy(id = 0L)
                if (measurements[entry]?.removeFirstOrNull() == null) saveMeasurement(entry)
            }
        }
        onWorkoutsChanged()
    }

    internal suspend fun importCsv(cleaned: String): String {
        val summary = importHevyCsv(cleaned)
        return if (summary.workoutsImported == 0 && summary.workoutsSkippedDuplicates > 0) {
            resources.getString(R.string.already_imported, summary.workoutsSkippedDuplicates)
        } else {
            buildString {
                append(resources.getString(R.string.imported_counts, summary.workoutsImported, summary.setsImported))
                if (summary.customExercisesCreated > 0) {
                    append(resources.getString(R.string.added_exercises, summary.customExercisesCreated))
                }
                if (summary.workoutsSkippedDuplicates > 0) {
                    append(resources.getString(R.string.skipped_duplicates, summary.workoutsSkippedDuplicates))
                }
                append(".")
            }
        }
    }

    suspend fun importHevyCsv(rawCsv: String): CsvImportSummary {
        val parsedWorkouts = try {
            HevyCsvImporter.parseHevyCsv(rawCsv)
        } catch (error: CsvFormatException) {
            throw IllegalArgumentException(resources.getString(error.messageId, *error.arguments), error)
        }
        if (parsedWorkouts.isEmpty()) {
            throw IllegalArgumentException(resources.getString(R.string.empty_hevy_file))
        }

        // Gather all sets per exercise title across the entire CSV so type inference is global per exercise.
        val canonicalTitleByLower = LinkedHashMap<String, String>()
        val allSetsByExerciseLower = LinkedHashMap<String, MutableList<ParsedHevySet>>()
        for (workout in parsedWorkouts) {
            for (ex in workout.exercises) {
                val lower = ex.title.trim().lowercase(Locale.US)
                canonicalTitleByLower.putIfAbsent(lower, ex.title.trim())
                allSetsByExerciseLower.getOrPut(lower) { mutableListOf() }.addAll(ex.sets)
            }
        }

        var workoutsImported = 0
        var workoutsSkipped = 0
        var setsImported = 0
        var customExercisesCreated = 0

        db.withTransaction {
            val allExistingExercises = exerciseDao.getAllOnce().filter { !it.isDeleted }
            val byLowerName = HashMap<String, ExerciseEntity>(allExistingExercises.size * 2)
            for (ex in allExistingExercises) {
                byLowerName.putIfAbsent(ex.name.trim().lowercase(Locale.US), ex)
            }

            fun areTypesCompatible(
                existingType: ExerciseType,
                inferredType: ExerciseType,
                rawTitle: String
            ): Boolean {
                if (existingType == inferredType) return true
                return existingType == ExerciseType.WEIGHTED_BODYWEIGHT &&
                    inferredType == ExerciseType.WEIGHT_AND_REPS &&
                    rawTitle.contains("(weighted)", ignoreCase = true)
            }

            val resolvedExerciseByLower = HashMap<String, ExerciseEntity>()
            for ((lower, originalTitle) in canonicalTitleByLower) {
                val setsForExercise = allSetsByExerciseLower[lower].orEmpty()
                val inferredSpec = HevyCsvImporter.inferCustomExerciseSpec(originalTitle, setsForExercise)

                var matched: ExerciseEntity? = null
                for (candidate in HevyCsvImporter.findCandidateSeedNames(originalTitle)) {
                    val found = byLowerName[candidate.lowercase(Locale.US)]
                    if (found != null && areTypesCompatible(found.exerciseType, inferredSpec.exerciseType, originalTitle)) {
                        matched = found
                        break
                    }
                }

                if (matched == null) {
                    val insertedEntity = ExerciseEntity(
                        name = inferredSpec.name,
                        equipment = inferredSpec.equipment,
                        primaryMuscle = inferredSpec.primaryMuscle,
                        secondaryMusclesJson = json.encodeToString(inferredSpec.secondaryMuscles.distinct()),
                        exerciseType = inferredSpec.exerciseType,
                        isCustom = true,
                        imageUri = null,
                        lastWorkoutNote = "",
                        lastUsedAt = 0L
                    )
                    val newId = exerciseDao.insert(insertedEntity)
                    matched = insertedEntity.copy(id = newId)
                    byLowerName.putIfAbsent(lower, matched)
                    customExercisesCreated++
                }
                resolvedExerciseByLower[lower] = matched
            }

            val existingWorkouts = workoutDao.getAllWorkoutsOnce()
            val existingSignatures = existingWorkouts.map {
                Triple(it.workout.name.trim(), it.workout.startedAtMillis, it.workout.endedAtMillis)
            }.toHashSet()

            val prStateCache = HashMap<Long, MutablePrState>()
            fun prStateFor(exerciseId: Long): MutablePrState =
                prStateCache.getOrPut(exerciseId) {
                    val state = MutablePrState()
                    for (w in existingWorkouts) {
                        accumulateWorkoutIntoPrState(state, exerciseId, w)
                    }
                    state
                }

            val latestUsageByExerciseId = HashMap<Long, Pair<Long, String>>()
            for (ex in resolvedExerciseByLower.values) {
                latestUsageByExerciseId[ex.id] = ex.lastUsedAt to ex.lastWorkoutNote
            }

            for (workout in parsedWorkouts) {
                val cleanName = workout.title.trim().ifEmpty { resources.getString(R.string.workout) }
                val sig = Triple(cleanName, workout.startedAtMillis, workout.endedAtMillis)
                if (!existingSignatures.add(sig)) {
                    workoutsSkipped++
                    continue
                }

                val workoutId = workoutDao.insertWorkout(
                    WorkoutEntity(
                        id = 0L,
                        name = cleanName,
                        routineId = null,
                        startedAtMillis = workout.startedAtMillis,
                        endedAtMillis = workout.endedAtMillis,
                        durationSeconds = workout.durationSeconds,
                        description = workout.description.trim(),
                        mediaUrisJson = "[]"
                    )
                )

                workout.exercises.forEachIndexed { idx, exItem ->
                    val exercise = resolvedExerciseByLower[exItem.title.trim().lowercase(Locale.US)]
                        ?: return@forEachIndexed
                    val state = prStateFor(exercise.id)
                    state.currentSessionReps = 0
                    state.sessionRepsAwarded = false
                    state.currentSessionDurationSeconds = 0
                    state.sessionDurationAwarded = false

                    val wxId = workoutDao.insertWorkoutExercise(
                        WorkoutExerciseEntity(
                            workoutId = workoutId,
                            exerciseId = exercise.id,
                            sortOrder = idx,
                            restTimerSeconds = 0,
                            routineNoteSnapshot = "",
                            workoutNote = exItem.notes.trim()
                        )
                    )

                    val setEntities = exItem.sets.mapIndexed { sIdx, s ->
                        val domainSet = WorkoutSet(
                            sortOrder = sIdx,
                            setType = s.setType,
                            weightKg = s.weightKg,
                            reps = s.reps,
                            durationSeconds = s.durationSeconds,
                            distanceKm = s.distanceKm,
                            rpe = s.rpe,
                            isCompleted = true
                        )
                        val badges = evaluateAndAdvancePrs(
                            type = exercise.exerciseType,
                            set = domainSet,
                            state = state
                        )
                        WorkoutSetEntity(
                            workoutExerciseId = wxId,
                            sortOrder = sIdx,
                            setType = s.setType,
                            weightKg = s.weightKg,
                            reps = s.reps,
                            durationSeconds = s.durationSeconds,
                            distanceKm = s.distanceKm,
                            rpe = s.rpe,
                            isCompleted = true,
                            prBadgesJson = json.encodeToString(badges)
                        )
                    }
                    if (setEntities.isNotEmpty()) {
                        workoutDao.insertWorkoutSets(setEntities)
                        setsImported += setEntities.size
                    }

                    val currentUsage = latestUsageByExerciseId[exercise.id]
                    if (currentUsage == null || workout.startedAtMillis >= currentUsage.first) {
                        val updatedNote = exItem.notes.trim().ifEmpty { currentUsage?.second.orEmpty() }
                        latestUsageByExerciseId[exercise.id] = workout.startedAtMillis to updatedNote
                    }
                }
                workoutsImported++
            }

            for ((exerciseId, usage) in latestUsageByExerciseId) {
                if (usage.first > 0L) {
                    exerciseDao.updateUsageAndNote(
                        exerciseId = exerciseId,
                        timestamp = usage.first,
                        note = usage.second
                    )
                }
            }
        }

        if (workoutsImported > 0) {
            onWorkoutsChanged()
        }

        return CsvImportSummary(
            workoutsImported = workoutsImported,
            workoutsSkippedDuplicates = workoutsSkipped,
            setsImported = setsImported,
            customExercisesCreated = customExercisesCreated
        )
    }

    // --- Mappers ---

    private fun ExerciseEntity.toDomain(): Exercise {
        val secondary = runCatching {
            json.decodeFromString<List<MuscleGroup>>(secondaryMusclesJson)
        }.getOrDefault(emptyList())
        return Exercise(
            id = id,
            name = name,
            equipment = equipment,
            primaryMuscle = primaryMuscle,
            secondaryMuscles = secondary,
            exerciseType = exerciseType,
            isCustom = isCustom,
            imageUri = imageUri,
            lastWorkoutNote = lastWorkoutNote,
            lastUsedAt = lastUsedAt,
            isDeleted = isDeleted,
            weightPerSide = weightPerSide
        )
    }

    private fun RoutineFolderEntity.toDomain(): RoutineFolder =
        RoutineFolder(
            id = id,
            name = name,
            sortOrder = sortOrder,
            isDefault = isDefault,
            isExpanded = isExpanded
        )

    private fun RoutineExerciseRelation.toDomain(): RoutineExerciseItem =
        RoutineExerciseItem(
            id = routineExercise.id,
            exercise = exercise.toDomain(),
            sortOrder = routineExercise.sortOrder,
            restTimerSeconds = routineExercise.restTimerSeconds,
            routineNote = routineExercise.routineNote,
            sets = sets.sortedBy { it.sortOrder }.map { s ->
                RoutineSetTemplate(
                    id = s.id,
                    sortOrder = s.sortOrder,
                    setType = s.setType,
                    weightKg = s.weightKg,
                    reps = s.reps,
                    repRangeEnd = s.repRangeEnd,
                    durationSeconds = s.durationSeconds,
                    distanceKm = s.distanceKm
                )
            }
        )

    private fun RoutineRelation.toDomain(): RoutineWithExercises =
        RoutineWithExercises(
            id = routine.id,
            folderId = routine.folderId,
            name = routine.name,
            sortOrder = routine.sortOrder,
            exercises = exercises.sortedBy { it.routineExercise.sortOrder }.map { it.toDomain() }
        )

    private fun WorkoutSetEntity.toDomain(): WorkoutSet {
        val badges = runCatching {
            json.decodeFromString<List<PrBadge>>(prBadgesJson)
        }.getOrDefault(emptyList())
        return WorkoutSet(
            id = id,
            sortOrder = sortOrder,
            setType = setType,
            weightKg = weightKg,
            reps = reps,
            durationSeconds = durationSeconds,
            distanceKm = distanceKm,
            rpe = rpe,
            isCompleted = isCompleted,
            prBadges = badges
        )
    }

    private fun WorkoutExerciseRelation.toDomain(): WorkoutExerciseItem =
        WorkoutExerciseItem(
            id = workoutExercise.id,
            exercise = exercise.toDomain(),
            sortOrder = workoutExercise.sortOrder,
            restTimerSeconds = workoutExercise.restTimerSeconds,
            routineNoteSnapshot = workoutExercise.routineNoteSnapshot,
            workoutNote = workoutExercise.workoutNote,
            sets = sets.sortedBy { it.sortOrder }.map { it.toDomain() }
        )

    private fun WorkoutRelation.toDomain(measurements: List<BodyMeasurement> = emptyList()): WorkoutWithExercises {
        val media = runCatching {
            json.decodeFromString<List<String>>(workout.mediaUrisJson)
        }.getOrDefault(emptyList())
        return WorkoutWithExercises(
            id = workout.id,
            name = workout.name,
            routineId = workout.routineId,
            startedAtMillis = workout.startedAtMillis,
            endedAtMillis = workout.endedAtMillis,
            durationSeconds = workout.durationSeconds,
            description = workout.description,
            mediaUris = media,
            bodyWeightKg = measurements.bodyWeightAt(workout.startedAtMillis),
            exercises = exercises.sortedBy { it.workoutExercise.sortOrder }.map { it.toDomain() }
        )
    }

    private fun BodyMeasurementEntity.toDomain(): BodyMeasurement =
        BodyMeasurement(
            id = id,
            recordedAtMillis = recordedAtMillis,
            progressPhotoUri = progressPhotoUri,
            bodyWeightKg = bodyWeightKg,
            waistCm = waistCm,
            bodyFatPercent = bodyFatPercent,
            leanBodyMassKg = leanBodyMassKg,
            neckCm = neckCm,
            shoulderCm = shoulderCm,
            chestCm = chestCm,
            leftBicepCm = leftBicepCm,
            rightBicepCm = rightBicepCm,
            leftForearmCm = leftForearmCm,
            rightForearmCm = rightForearmCm,
            abdomenCm = abdomenCm,
            hipsCm = hipsCm,
            leftThighCm = leftThighCm,
            rightThighCm = rightThighCm,
            leftCalfCm = leftCalfCm,
            rightCalfCm = rightCalfCm
        )

    private fun BodyMeasurement.toEntity(): BodyMeasurementEntity =
        BodyMeasurementEntity(
            id = id,
            recordedAtMillis = recordedAtMillis,
            progressPhotoUri = progressPhotoUri,
            bodyWeightKg = bodyWeightKg,
            waistCm = waistCm,
            bodyFatPercent = bodyFatPercent,
            leanBodyMassKg = leanBodyMassKg,
            neckCm = neckCm,
            shoulderCm = shoulderCm,
            chestCm = chestCm,
            leftBicepCm = leftBicepCm,
            rightBicepCm = rightBicepCm,
            leftForearmCm = leftForearmCm,
            rightForearmCm = rightForearmCm,
            abdomenCm = abdomenCm,
            hipsCm = hipsCm,
            leftThighCm = leftThighCm,
            rightThighCm = rightThighCm,
            leftCalfCm = leftCalfCm,
            rightCalfCm = rightCalfCm
        )
}

data class HistoricalPrMetrics(
    val maxWeightKg: Double = 0.0,
    val max1RmKg: Double = 0.0,
    val maxSetVolumeKg: Double = 0.0,
    val maxReps: Int = 0,
    val maxSessionReps: Int = 0,
    val minAssistanceKg: Double? = null,
    val maxDurationSeconds: Int = 0,
    val maxSessionDurationSeconds: Int = 0,
    val maxDistanceKm: Double = 0.0,
    val maxSpeedKmh: Double = 0.0,
    val maxWorkScore: Double = 0.0
) {
    fun hasAnyRecord(): Boolean =
        maxWeightKg > 0 || maxReps > 0 || minAssistanceKg != null || maxDurationSeconds > 0 || maxDistanceKm > 0

    fun toMutableState(): MutablePrState = MutablePrState(
        maxWeightKg = maxWeightKg,
        max1RmKg = max1RmKg,
        maxSetVolumeKg = maxSetVolumeKg,
        maxReps = maxReps,
        maxSessionReps = maxSessionReps,
        minAssistanceKg = minAssistanceKg,
        maxDurationSeconds = maxDurationSeconds,
        maxSessionDurationSeconds = maxSessionDurationSeconds,
        maxDistanceKm = maxDistanceKm,
        maxSpeedKmh = maxSpeedKmh,
        maxWorkScore = maxWorkScore
    )
}

data class MutablePrState(
    var maxWeightKg: Double = 0.0,
    var max1RmKg: Double = 0.0,
    var maxSetVolumeKg: Double = 0.0,
    var maxReps: Int = 0,
    var maxSessionReps: Int = 0,
    var currentSessionReps: Int = 0,
    var sessionRepsAwarded: Boolean = false,
    var minAssistanceKg: Double? = null,
    var maxDurationSeconds: Int = 0,
    var maxSessionDurationSeconds: Int = 0,
    var currentSessionDurationSeconds: Int = 0,
    var sessionDurationAwarded: Boolean = false,
    var maxDistanceKm: Double = 0.0,
    var maxSpeedKmh: Double = 0.0,
    var maxWorkScore: Double = 0.0
) {
    fun toSnapshot(): HistoricalPrMetrics = HistoricalPrMetrics(
        maxWeightKg = maxWeightKg,
        max1RmKg = max1RmKg,
        maxSetVolumeKg = maxSetVolumeKg,
        maxReps = maxReps,
        maxSessionReps = maxSessionReps,
        minAssistanceKg = minAssistanceKg,
        maxDurationSeconds = maxDurationSeconds,
        maxSessionDurationSeconds = maxSessionDurationSeconds,
        maxDistanceKm = maxDistanceKm,
        maxSpeedKmh = maxSpeedKmh,
        maxWorkScore = maxWorkScore
    )
}

private const val PR_EPSILON = 1e-5

fun evaluateAndAdvancePrs(
    type: ExerciseType,
    set: WorkoutSet,
    state: MutablePrState
): List<PrBadge> {
    if (!set.isCompleted || set.setType == SetType.WARMUP) return emptyList()
    val badges = mutableListOf<PrBadge>()
    val wt = set.weightKg ?: 0.0
    val reps = set.reps ?: 0
    val dur = set.durationSeconds ?: 0
    val dist = set.distanceKm ?: 0.0

    when (type) {
        ExerciseType.WEIGHT_AND_REPS -> {
            if (wt > 0.0 && wt > state.maxWeightKg + PR_EPSILON) {
                badges.add(PrBadge.HEAVIEST_WEIGHT)
                state.maxWeightKg = wt
            }
            val rm = UnitFormatter.calculateEpley1Rm(wt, reps)
            if (rm > 0.0 && rm > state.max1RmKg + PR_EPSILON) {
                badges.add(PrBadge.BEST_1RM)
                state.max1RmKg = rm
            }
            val vol = wt * reps
            if (vol > 0.0 && vol > state.maxSetVolumeKg + PR_EPSILON) {
                badges.add(PrBadge.BEST_SET_VOLUME)
                state.maxSetVolumeKg = vol
            }
        }
        ExerciseType.WEIGHTED_BODYWEIGHT -> {
            if (wt > 0.0) {
                if (wt > state.maxWeightKg + PR_EPSILON) {
                    badges.add(PrBadge.HEAVIEST_WEIGHT)
                    state.maxWeightKg = wt
                }
                val rm = UnitFormatter.calculateEpley1Rm(wt, reps)
                if (rm > 0.0 && rm > state.max1RmKg + PR_EPSILON) {
                    badges.add(PrBadge.BEST_1RM)
                    state.max1RmKg = rm
                }
                val vol = wt * reps
                if (vol > 0.0 && vol > state.maxSetVolumeKg + PR_EPSILON) {
                    badges.add(PrBadge.BEST_SET_VOLUME)
                    state.maxSetVolumeKg = vol
                }
            } else if (reps > 0) {
                if (reps > state.maxReps) {
                    badges.add(PrBadge.MAX_REPS)
                    state.maxReps = reps
                }
            }
            if (reps > 0) {
                state.currentSessionReps += reps
                if (wt <= 0.0 && !state.sessionRepsAwarded && state.currentSessionReps > state.maxSessionReps) {
                    badges.add(PrBadge.BEST_SESSION_REPS)
                    state.sessionRepsAwarded = true
                }
            }
        }
        ExerciseType.BODYWEIGHT_REPS -> {
            if (reps > 0) {
                if (reps > state.maxReps) {
                    badges.add(PrBadge.MAX_REPS)
                    state.maxReps = reps
                }
                state.currentSessionReps += reps
                if (!state.sessionRepsAwarded && state.currentSessionReps > state.maxSessionReps) {
                    badges.add(PrBadge.BEST_SESSION_REPS)
                    state.sessionRepsAwarded = true
                }
            }
        }
        ExerciseType.ASSISTED_BODYWEIGHT -> {
            if (reps > 0) {
                if (set.weightKg != null) {
                    val curMin = state.minAssistanceKg
                    if (curMin == null || wt < curMin - PR_EPSILON) {
                        badges.add(PrBadge.LOWEST_ASSISTANCE)
                        state.minAssistanceKg = wt
                    }
                }
                if (reps > state.maxReps) {
                    badges.add(PrBadge.MAX_REPS)
                    state.maxReps = reps
                }
                state.currentSessionReps += reps
                if (!state.sessionRepsAwarded && state.currentSessionReps > state.maxSessionReps) {
                    badges.add(PrBadge.BEST_SESSION_REPS)
                    state.sessionRepsAwarded = true
                }
            }
        }
        ExerciseType.DURATION -> {
            if (dur > 0) {
                if (dur > state.maxDurationSeconds) {
                    badges.add(PrBadge.LONGEST_DURATION)
                    state.maxDurationSeconds = dur
                }
                state.currentSessionDurationSeconds += dur
                if (!state.sessionDurationAwarded && state.currentSessionDurationSeconds > state.maxSessionDurationSeconds) {
                    badges.add(PrBadge.BEST_SESSION_DURATION)
                    state.sessionDurationAwarded = true
                }
            }
        }
        ExerciseType.DURATION_AND_WEIGHT -> {
            if (wt > 0.0 && wt > state.maxWeightKg + PR_EPSILON) {
                badges.add(PrBadge.HEAVIEST_WEIGHT)
                state.maxWeightKg = wt
            }
            if (dur > 0 && dur > state.maxDurationSeconds) {
                badges.add(PrBadge.LONGEST_DURATION)
                state.maxDurationSeconds = dur
            }
            val work = UnitFormatter.calculateDurationWeightWork(wt, dur)
            if (work > 0.0 && work > state.maxWorkScore + PR_EPSILON) {
                badges.add(PrBadge.BEST_WORK)
                state.maxWorkScore = work
            }
        }
        ExerciseType.DISTANCE_AND_DURATION -> {
            if (dist > 0.0 && dist > state.maxDistanceKm + PR_EPSILON) {
                badges.add(PrBadge.LONGEST_DISTANCE)
                state.maxDistanceKm = dist
            }
            if (dur > 0 && dur > state.maxDurationSeconds) {
                badges.add(PrBadge.LONGEST_DURATION)
                state.maxDurationSeconds = dur
            }
            val speed = UnitFormatter.calculateSpeedKmh(dist, dur)
            if (speed > 0.0 && speed > state.maxSpeedKmh + PR_EPSILON) {
                badges.add(PrBadge.FASTEST_PACE)
                state.maxSpeedKmh = speed
            }
        }
        ExerciseType.WEIGHT_AND_DISTANCE -> {
            if (wt > 0.0 && wt > state.maxWeightKg + PR_EPSILON) {
                badges.add(PrBadge.HEAVIEST_WEIGHT)
                state.maxWeightKg = wt
            }
            if (dist > 0.0 && dist > state.maxDistanceKm + PR_EPSILON) {
                badges.add(PrBadge.LONGEST_DISTANCE)
                state.maxDistanceKm = dist
            }
            val work = UnitFormatter.calculateCarryWork(wt, dist)
            if (work > 0.0 && work > state.maxWorkScore + PR_EPSILON) {
                badges.add(PrBadge.BEST_WORK)
                state.maxWorkScore = work
            }
        }
    }
    return badges
}

fun computePrBadges(
    type: ExerciseType,
    set: WorkoutSet,
    bestWeight: Double,
    best1Rm: Double,
    bestSetVol: Double,
    bestReps: Int,
    bestDuration: Int,
    bestDistance: Double,
    hasPriorHistory: Boolean
): List<PrBadge> {
    val state = MutablePrState(
        maxWeightKg = bestWeight,
        max1RmKg = best1Rm,
        maxSetVolumeKg = bestSetVol,
        maxReps = bestReps,
        maxDurationSeconds = bestDuration,
        maxDistanceKm = bestDistance
    )
    return evaluateAndAdvancePrs(type, set, state)
}

// Database IDs are local. Match by content after resolving exercise and folder IDs.
// Consume each match once to preserve intentionally identical entries in a backup.
private fun <T, K> List<T>.matchesBy(key: (T) -> K) =
    groupBy(key).mapValues { ArrayDeque(it.value) }

private fun Exercise.backupKey() = copy(
    id = 0, lastUsedAt = 0, lastWorkoutNote = "", weightPerSide = false, imageUri = null
)

private fun RoutineWithExercises.backupKey() = copy(
    id = 0, sortOrder = 0,
    exercises = exercises.map { item ->
        item.copy(id = 0, sets = item.sets.map { it.copy(id = 0) })
    }
)

private fun WorkoutWithExercises.backupKey() = copy(
    id = 0,
    exercises = exercises.map { item ->
        item.copy(id = 0, sets = item.sets.map { it.copy(id = 0, prBadges = emptyList()) })
    }
)
