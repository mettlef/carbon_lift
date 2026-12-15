package com.carbonlift.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.carbonlift.app.CarbonLiftApp
import com.carbonlift.app.R
import com.carbonlift.app.data.model.ActiveExerciseUiState
import com.carbonlift.app.data.model.ActiveSetUiState
import com.carbonlift.app.data.model.ActiveWorkoutSession
import com.carbonlift.app.data.model.Exercise
import com.carbonlift.app.data.model.ExerciseType
import com.carbonlift.app.data.model.PrBadge
import com.carbonlift.app.data.model.PrRecordDetail
import com.carbonlift.app.data.model.SetType
import com.carbonlift.app.data.model.UnitFormatter
import com.carbonlift.app.data.model.UserPreferences
import com.carbonlift.app.data.model.WorkoutExerciseItem
import com.carbonlift.app.data.model.WorkoutSet
import com.carbonlift.app.data.model.WorkoutWithExercises
import com.carbonlift.app.data.model.bodyWeightAt
import com.carbonlift.app.data.model.toInputDoubleOrNull
import com.carbonlift.app.data.repository.HistoricalPrMetrics
import com.carbonlift.app.data.repository.MutablePrState
import com.carbonlift.app.data.repository.evaluateAndAdvancePrs
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The navigation entry owns the draft, including any pending exercise lookups. */
class WorkoutEditViewModel(vm: CarbonLiftViewModel, workoutId: Long) : ViewModel() {
    val editor = WorkoutEditor(vm.getApplication(), vm.preferences, viewModelScope)

    init {
        viewModelScope.launch {
            val workout = vm.observeWorkout(workoutId).first() ?: return@launch
            editor.load(workout)
        }
    }
}

/** Shared set editing logic. Only the live editor has a clock and completion feedback. */
class WorkoutEditor(
    private val app: CarbonLiftApp,
    private val preferences: StateFlow<UserPreferences>,
    private val scope: CoroutineScope,
    private val onLiveSetCompleted: ((ActiveExerciseUiState, ActiveSetUiState) -> Unit)? = null
) {
    private val repository = app.workoutRepository
    internal val state = MutableStateFlow<ActiveWorkoutSession?>(null)
    val session = combine(state, repository.measurementsFlow) { draft, measurements ->
        draft?.copy(bodyWeightKg = measurements.bodyWeightAt(draft.startedAtMillis))
    }.stateIn(scope, SharingStarted.Eagerly, null)
    internal val prHistoryCache = mutableMapOf<Long, HistoricalPrMetrics>()
    private var original: WorkoutWithExercises? = null
    private var saving = false

    init {
        // Drafts hold exercise snapshots, including while the exercise page is open.
        scope.launch {
            repository.weightPerSideIds.collect { ids ->
                state.update { session ->
                    session ?: return@update null
                    val changed = session.exercises.filter { it.exercise.weightPerSide != (it.exercise.id in ids) }
                    if (changed.isEmpty()) return@update session
                    var updated = session.exercises.map { ex ->
                        if (ex in changed) ex.copy(exercise = ex.exercise.copy(weightPerSide = ex.exercise.id in ids))
                        else ex
                    }
                    for (id in changed.map { it.exercise.id }.distinct()) {
                        updated = recomputeExercisePrsInList(updated, id, preferences.value)
                    }
                    session.copy(exercises = updated)
                }
            }
        }
    }

    internal suspend fun load(workout: WorkoutWithExercises) {
        original = workout
        val prefs = app.preferencesRepository.preferencesFlow.first()
        val builtExercises = workout.exercises.map { wx ->
            val prev = repository.getPreviousForExercise(
                exerciseId = wx.exercise.id,
                mode = prefs.previousWorkoutMode,
                routineId = workout.routineId,
                excludeWorkoutId = workout.id
            )
            prHistoryCache[wx.exercise.id] =
                repository.getHistoricalPrThresholds(wx.exercise.id, excludeWorkoutId = workout.id)

            val matchedPrevSets = matchPreviousSetsByType(wx.sets.map { it.setType }, prev.sets)
            val sets = wx.sets.mapIndexed { idx, s ->
                val prevSet = matchedPrevSets[idx]
                ActiveSetUiState(
                    localId = UUID.randomUUID().toString(),
                    setType = s.setType,
                    previousText = formatPreviousText(wx.exercise.exerciseType, prevSet, prefs),
                    rpeInput = s.rpe?.let { UnitFormatter.formatNumber(it) } ?: "",
                    isCompleted = s.isCompleted,
                    prBadges = s.prBadges,
                    hasCustomInputs = true,
                    originalSet = s
                ).withPrefilledInputs(
                    weightKg = s.weightKg,
                    reps = s.reps,
                    durationSeconds = s.durationSeconds,
                    distanceKm = s.distanceKm,
                    prefs = prefs
                )
            }
            ActiveExerciseUiState(
                localId = UUID.randomUUID().toString(),
                exercise = wx.exercise,
                restTimerSeconds = wx.restTimerSeconds,
                routineNote = wx.routineNoteSnapshot,
                workoutNote = wx.workoutNote,
                showWorkoutNoteField = wx.workoutNote.isNotBlank(),
                sets = sets,
                previousSets = prev.sets
            )
        }
        val withDetails = builtExercises.fold(builtExercises) { acc, exItem ->
            recomputeExercisePrsInList(acc, exItem.exercise.id, prefs)
        }
        state.value = ActiveWorkoutSession(
            editingWorkoutId = workout.id,
            routineId = workout.routineId,
            title = workout.name,
            startedAtMillis = workout.startedAtMillis,
            elapsedSeconds = workout.durationSeconds,
            exercises = withDetails,
            mediaUris = workout.mediaUris,
            description = workout.description
        )
    }

    fun addExercises(selected: List<Exercise>) {
        scope.launch {
            val prefs = preferences.first()
            val session = state.value ?: return@launch
            val added = selected.map { ex ->
                val prev = repository.getPreviousForExercise(
                    exerciseId = ex.id,
                    mode = prefs.previousWorkoutMode,
                    routineId = session.routineId,
                    excludeWorkoutId = session.editingWorkoutId
                )
                prHistoryCache[ex.id] = repository.getHistoricalPrThresholds(
                    ex.id,
                    excludeWorkoutId = session.editingWorkoutId
                )
                val initialSets = if (prev.latestSets.isNotEmpty()) {
                    prev.latestSets.map { p ->
                        ActiveSetUiState(
                            localId = UUID.randomUUID().toString(),
                            setType = p.setType,
                            previousText = formatPreviousText(ex.exerciseType, p, prefs)
                        ).withPrefilledInputs(
                            weightKg = p.weightKg,
                            reps = p.reps,
                            durationSeconds = p.durationSeconds,
                            distanceKm = p.distanceKm,
                            prefs = prefs
                        )
                    }
                } else {
                    listOf(ActiveSetUiState(localId = UUID.randomUUID().toString()))
                }
                ActiveExerciseUiState(
                    localId = UUID.randomUUID().toString(),
                    exercise = ex,
                    restTimerSeconds = prefs.defaultRestTimerSeconds,
                    routineNote = "",
                    workoutNote = prev.workoutNote,
                    showWorkoutNoteField = prev.workoutNote.isNotBlank(),
                    sets = initialSets,
                    previousSets = prev.sets
                )
            }
            state.update { it?.copy(exercises = it.exercises + added) }
        }
    }

    fun replaceExercise(targetLocalId: String, replacement: Exercise) {
        scope.launch {
            val prefs = preferences.first()
            val session = state.value ?: return@launch
            val prev = repository.getPreviousForExercise(
                exerciseId = replacement.id,
                mode = prefs.previousWorkoutMode,
                routineId = session.routineId,
                excludeWorkoutId = session.editingWorkoutId
            )
            prHistoryCache[replacement.id] = repository.getHistoricalPrThresholds(
                replacement.id,
                excludeWorkoutId = session.editingWorkoutId
            )
            state.update { current ->
                current?.copy(
                    exercises = current.exercises.map { ex ->
                        if (ex.localId == targetLocalId) {
                            val matchedPrevSets = matchPreviousSetsByType(ex.sets.map { it.setType }, prev.sets)
                            val newSets = ex.sets.mapIndexed { idx, oldSet ->
                                val prevSet = matchedPrevSets[idx]
                                oldSet.withPrefilledInputs(
                                    weightKg = prevSet?.weightKg,
                                    reps = prevSet?.reps,
                                    durationSeconds = prevSet?.durationSeconds,
                                    distanceKm = prevSet?.distanceKm,
                                    prefs = prefs
                                ).copy(
                                    previousText = formatPreviousText(replacement.exerciseType, prevSet, prefs),
                                    isCompleted = false,
                                    prBadges = emptyList(),
                                    prDetails = emptyList(),
                                    hasCustomInputs = false,
                                    originalSet = null
                                )
                            }
                            ex.copy(
                                exercise = replacement,
                                workoutNote = prev.workoutNote,
                                showWorkoutNoteField = prev.workoutNote.isNotBlank(),
                                sets = newSets,
                                previousSets = prev.sets
                            )
                        } else ex
                    }
                )
            }
        }
    }

    fun reorderExercises(newOrder: List<ActiveExerciseUiState>) {
        state.update { it?.copy(exercises = newOrder) }
    }

    fun removeExercise(localId: String) {
        state.update { current ->
            current?.copy(exercises = current.exercises.filterNot { it.localId == localId })
        }
    }

    fun updateRestTimer(localId: String, seconds: Int) {
        state.update { current ->
            current?.copy(
                exercises = current.exercises.map {
                    if (it.localId == localId) it.copy(restTimerSeconds = seconds) else it
                }
            )
        }
    }

    fun toggleWorkoutNoteVisible(localId: String) {
        state.update { current ->
            current?.copy(
                exercises = current.exercises.map {
                    if (it.localId == localId) it.copy(showWorkoutNoteField = !it.showWorkoutNoteField) else it
                }
            )
        }
    }

    fun updateWorkoutNote(localId: String, note: String) {
        state.update { current ->
            current?.copy(
                exercises = current.exercises.map {
                    if (it.localId == localId) it.copy(workoutNote = note) else it
                }
            )
        }
    }

    fun addSet(localId: String) {
        val prefs = preferences.value
        state.update { current ->
            current?.copy(
                exercises = current.exercises.map { ex ->
                    if (ex.localId == localId) appendSetToActiveExercise(ex, prefs) else ex
                }
            )
        }
    }

    fun updateSet(
        exerciseLocalId: String,
        setLocalId: String,
        transform: (ActiveSetUiState) -> ActiveSetUiState
    ) {
        val prefs = preferences.value
        state.update { current ->
            if (current == null) return@update null
            val targetEx = current.exercises.find { it.localId == exerciseLocalId } ?: return@update current
            val updatedList = current.exercises.map { ex ->
                if (ex.localId == exerciseLocalId) {
                    applyTransformToActiveExercise(ex, setLocalId, prefs, transform)
                } else ex
            }
            current.copy(exercises = recomputeExercisePrsInList(updatedList, targetEx.exercise.id, prefs))
        }
    }

    fun removeSet(exerciseLocalId: String, setLocalId: String) {
        val prefs = preferences.value
        state.update { current ->
            if (current == null) return@update null
            val targetEx = current.exercises.find { it.localId == exerciseLocalId } ?: return@update current
            val updatedList = current.exercises.map { ex ->
                if (ex.localId == exerciseLocalId) {
                    removeSetFromActiveExercise(ex, setLocalId, prefs)
                } else ex
            }
            current.copy(exercises = recomputeExercisePrsInList(updatedList, targetEx.exercise.id, prefs))
        }
    }

    fun toggleSetCompleted(exerciseLocalId: String, setLocalId: String) {
        val prefs = preferences.value
        val session = state.value ?: return
        val ex = session.exercises.find { it.localId == exerciseLocalId } ?: return
        val targetSet = ex.sets.find { it.localId == setLocalId } ?: return
        val becomingCompleted = !targetSet.isCompleted

        val updatedExercises = recomputeExercisePrsInList(
            exercises = session.exercises.map { item ->
                if (item.localId == exerciseLocalId) {
                    item.copy(
                        sets = item.sets.map { s ->
                            if (s.localId == setLocalId) {
                                s.copy(
                                    isCompleted = becomingCompleted,
                                    isTimerRunning = if (becomingCompleted) false else s.isTimerRunning
                                )
                            } else s
                        }
                    )
                } else item
            },
            exerciseId = ex.exercise.id,
            prefs = prefs
        )

        state.update { current ->
            current?.copy(exercises = updatedExercises)
        }

        if (becomingCompleted && session.editingWorkoutId == null) {
            val updatedTarget = updatedExercises
                .find { it.localId == exerciseLocalId }
                ?.sets
                ?.find { it.localId == setLocalId }
            if (updatedTarget != null) {
                onLiveSetCompleted?.invoke(ex, updatedTarget)
            }
        }
    }

    fun toggleInlineSetTimer(exerciseLocalId: String, setLocalId: String) {
        updateSet(exerciseLocalId, setLocalId) { it.copy(isTimerRunning = !it.isTimerRunning) }
    }

    fun completeAllUnfinishedSets() {
        val prefs = preferences.value
        state.update { current ->
            if (current == null) return@update null
            var updatedExercises = current.exercises.map { ex ->
                ex.copy(
                    sets = ex.sets.map { s ->
                        if (s.isCompleted) s else s.copy(isCompleted = true, isTimerRunning = false)
                    }
                )
            }
            for (exId in updatedExercises.map { it.exercise.id }.distinct()) {
                updatedExercises = recomputeExercisePrsInList(updatedExercises, exId, prefs)
            }
            current.copy(exercises = updatedExercises)
        }
    }

    fun removeAllUnfinishedSets() {
        val prefs = preferences.value
        state.update { current ->
            if (current == null) return@update null
            var updatedExercises = current.exercises.mapNotNull { ex ->
                val completed = ex.sets.filter { it.isCompleted }
                if (completed.isEmpty()) null else ex.copy(sets = completed)
            }
            for (exId in updatedExercises.map { it.exercise.id }.distinct()) {
                updatedExercises = recomputeExercisePrsInList(updatedExercises, exId, prefs)
            }
            current.copy(exercises = updatedExercises)
        }
    }

    fun updateMetadata(
        title: String? = null,
        description: String? = null,
        durationSeconds: Int? = null,
        startedAtMillis: Long? = null,
        mediaUris: List<String>? = null
    ) {
        state.update { current ->
            current?.copy(
                title = title ?: current.title,
                description = description ?: current.description,
                elapsedSeconds = durationSeconds ?: current.elapsedSeconds,
                startedAtMillis = startedAtMillis ?: current.startedAtMillis,
                mediaUris = mediaUris ?: current.mediaUris
            )
        }
    }

    fun save(onSaved: (Long) -> Unit) {
        val current = state.value ?: return
        if (saving) return
        saving = true
        scope.launch {
            try {
                val workout = current.toSavedWorkout(preferences.value, app.getString(R.string.workout), original)
                onSaved(repository.saveWorkout(workout))
            } finally {
                saving = false
            }
        }
    }

    private fun recomputeExercisePrsInList(
        exercises: List<ActiveExerciseUiState>,
        exerciseId: Long,
        prefs: UserPreferences
    ): List<ActiveExerciseUiState> {
        val history = prHistoryCache[exerciseId] ?: HistoricalPrMetrics()
        val state = history.toMutableState()
        return exercises.map { exState ->
            if (exState.exercise.id != exerciseId) return@map exState
            val updatedSets = exState.sets.mapIndexed { idx, s ->
                if (!s.isCompleted || s.setType == SetType.WARMUP) {
                    s.copy(prBadges = emptyList(), prDetails = emptyList())
                } else {
                    val before = state.toSnapshot()
                    val domainSet = s.toWorkoutSet(idx, prefs)
                    val badges = evaluateAndAdvancePrs(exState.exercise.exerciseType, domainSet, state)
                    val details = buildPrRecordDetails(badges, exState.exercise, domainSet, before, state, prefs)
                    s.copy(prBadges = badges, prDetails = details)
                }
            }
            exState.copy(sets = updatedSets)
        }
    }

    private fun buildPrRecordDetails(
        badges: List<PrBadge>,
        exercise: Exercise,
        set: WorkoutSet,
        history: HistoricalPrMetrics,
        afterState: MutablePrState,
        prefs: UserPreferences
    ): List<PrRecordDetail> {
        val wt = set.weightKg ?: 0.0
        val reps = set.reps ?: 0
        val dur = set.durationSeconds ?: 0
        val dist = set.distanceKm ?: 0.0
        val type = exercise.exerciseType
        val weightPrefix = type.weightPrefix
        return badges.map { badge ->
            when (badge) {
                PrBadge.HEAVIEST_WEIGHT -> {
                    val delta = (wt - history.maxWeightKg).takeIf { history.maxWeightKg > 0 && it > 0 }
                    PrRecordDetail(
                        badge = badge,
                        valueText = "$weightPrefix${UnitFormatter.formatWeight(wt, prefs.weightUnit)}",
                        deltaText = delta?.let { UnitFormatter.formatWeight(it, prefs.weightUnit) }
                    )
                }
                PrBadge.BEST_1RM -> {
                    val rm = UnitFormatter.calculateEpley1Rm(wt, reps)
                    val delta = (rm - history.max1RmKg).takeIf { history.max1RmKg > 0 && it > 0 }
                    PrRecordDetail(
                        badge = badge,
                        valueText = "$weightPrefix${UnitFormatter.formatWeight(rm, prefs.weightUnit)}",
                        deltaText = delta?.let { UnitFormatter.formatWeight(it, prefs.weightUnit) }
                    )
                }
                PrBadge.BEST_SET_VOLUME -> {
                    // PR comparisons use the same raw loads for every session of an exercise.
                    val vol = exercise.loggedSetVolumeKg(set)
                    val previous = history.maxSetVolumeKg * exercise.volumeMultiplier
                    val delta = (vol - previous).takeIf { previous > 0 && it > 0 }
                    PrRecordDetail(
                        badge = badge,
                        valueText = UnitFormatter.formatVolume(vol, prefs.weightUnit),
                        deltaText = delta?.let { UnitFormatter.formatVolume(it, prefs.weightUnit) }
                    )
                }
                PrBadge.MAX_REPS -> {
                    val delta = (reps - history.maxReps).takeIf { history.maxReps > 0 && it > 0 }
                    PrRecordDetail(
                        badge = badge,
                        valueText = app.getString(R.string.rep_count, reps),
                        deltaText = delta?.let { app.getString(R.string.rep_count, it) }
                    )
                }
                PrBadge.BEST_SESSION_REPS -> {
                    val total = afterState.currentSessionReps
                    val delta = (total - history.maxSessionReps).takeIf { history.maxSessionReps > 0 && it > 0 }
                    PrRecordDetail(
                        badge = badge,
                        valueText = app.getString(R.string.rep_count, total),
                        deltaText = delta?.let { app.getString(R.string.rep_count, it) }
                    )
                }
                PrBadge.LOWEST_ASSISTANCE -> {
                    val prevMin = history.minAssistanceKg
                    val delta = if (prevMin != null && prevMin > wt) prevMin - wt else null
                    PrRecordDetail(
                        badge = badge,
                        valueText = "-${UnitFormatter.formatWeight(wt, prefs.weightUnit)}",
                        deltaText = delta?.let { "-${UnitFormatter.formatWeight(it, prefs.weightUnit)}" }
                    )
                }
                PrBadge.LONGEST_DURATION -> {
                    val delta = (dur - history.maxDurationSeconds).takeIf { history.maxDurationSeconds > 0 && it > 0 }
                    PrRecordDetail(
                        badge = badge,
                        valueText = UnitFormatter.formatDurationShort(dur),
                        deltaText = delta?.let { UnitFormatter.formatDurationShort(it) }
                    )
                }
                PrBadge.BEST_SESSION_DURATION -> {
                    val total = afterState.currentSessionDurationSeconds
                    val delta = (total - history.maxSessionDurationSeconds).takeIf { history.maxSessionDurationSeconds > 0 && it > 0 }
                    PrRecordDetail(
                        badge = badge,
                        valueText = UnitFormatter.formatDurationShort(total),
                        deltaText = delta?.let { UnitFormatter.formatDurationShort(it) }
                    )
                }
                PrBadge.LONGEST_DISTANCE -> {
                    val delta = (dist - history.maxDistanceKm).takeIf { history.maxDistanceKm > 0 && it > 0 }
                    PrRecordDetail(
                        badge = badge,
                        valueText = "${UnitFormatter.formatNumber(UnitFormatter.kmToDisplay(dist, prefs.distanceUnit))} ${prefs.distanceUnit.shortLabel}",
                        deltaText = delta?.let { "${UnitFormatter.formatNumber(UnitFormatter.kmToDisplay(it, prefs.distanceUnit))} ${prefs.distanceUnit.shortLabel}" }
                    )
                }
                PrBadge.FASTEST_PACE -> {
                    PrRecordDetail(
                        badge = badge,
                        valueText = UnitFormatter.formatPace(dist, dur, prefs.distanceUnit),
                        deltaText = null
                    )
                }
                PrBadge.BEST_WORK -> {
                    val valueText = when (type) {
                        ExerciseType.DURATION_AND_WEIGHT ->
                            "${UnitFormatter.formatWeight(wt, prefs.weightUnit)} · ${UnitFormatter.formatDurationShort(dur)}"
                        else ->
                            "${UnitFormatter.formatWeight(wt, prefs.weightUnit)} · ${UnitFormatter.formatNumber(UnitFormatter.kmToDisplay(dist, prefs.distanceUnit))} ${prefs.distanceUnit.shortLabel}"
                    }
                    PrRecordDetail(
                        badge = badge,
                        valueText = valueText,
                        deltaText = null
                    )
                }
            }
        }
    }
}

internal fun ActiveWorkoutSession.toSavedWorkout(
    prefs: UserPreferences,
    defaultTitle: String,
    original: WorkoutWithExercises? = null
): WorkoutWithExercises {
    val workoutExercises = exercises.mapIndexedNotNull { idx, ex ->
        val completedSets = ex.sets.filter { it.isCompleted }
        if (completedSets.isEmpty()) {
            null
        } else {
            WorkoutExerciseItem(
                exercise = ex.exercise,
                sortOrder = idx,
                restTimerSeconds = ex.restTimerSeconds,
                routineNoteSnapshot = ex.routineNote,
                workoutNote = ex.workoutNote,
                sets = completedSets.mapIndexed { sIdx, s ->
                    s.toWorkoutSet(sIdx, prefs)
                }
            )
        }
    }
    val duration = if (editingWorkoutId == null) elapsedSeconds.coerceAtLeast(60) else elapsedSeconds
    val unchangedTime = original != null && original.startedAtMillis == startedAtMillis &&
        original.durationSeconds == duration
    return WorkoutWithExercises(
        id = editingWorkoutId ?: 0L,
        name = title.ifBlank { defaultTitle },
        routineId = routineId,
        startedAtMillis = startedAtMillis,
        endedAtMillis = if (unchangedTime) original.endedAtMillis else startedAtMillis + duration * 1000L,
        durationSeconds = duration,
        description = description,
        mediaUris = mediaUris,
        exercises = workoutExercises,
        bodyWeightKg = bodyWeightKg
    )
}

private fun ActiveSetUiState.toWorkoutSet(sortOrder: Int, prefs: UserPreferences): WorkoutSet {
    val weightKg = originalSet?.weightKg?.takeIf {
        weightInput == UnitFormatter.formatNumber(UnitFormatter.kgToDisplay(it, prefs.weightUnit))
    } ?: weightInput.toInputDoubleOrNull()?.let { UnitFormatter.displayToKg(it, prefs.weightUnit) }
    val distKm = originalSet?.distanceKm?.takeIf {
        distanceInput == UnitFormatter.formatNumber(UnitFormatter.kmToDisplay(it, prefs.distanceUnit))
    } ?: distanceInput.toInputDoubleOrNull()?.let { UnitFormatter.displayToKm(it, prefs.distanceUnit) }
    return WorkoutSet(
        sortOrder = sortOrder,
        setType = setType,
        weightKg = weightKg,
        reps = repsInput.toIntOrNull(),
        durationSeconds = durationSecondsInput,
        distanceKm = distKm,
        rpe = rpeInput.toInputDoubleOrNull(),
        isCompleted = isCompleted,
        prBadges = prBadges
    )
}

internal fun ActiveWorkoutSession.volumeKg(prefs: UserPreferences): Double =
    exercises.sumOf { ex ->
        ex.sets.sumOf { set ->
            if (set.isCompleted) ex.exercise.setVolumeKg(set.toWorkoutSet(0, prefs), bodyWeightKg)
            else 0.0
        }
    }
