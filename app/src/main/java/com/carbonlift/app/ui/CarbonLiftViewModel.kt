package com.carbonlift.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.carbonlift.app.CarbonLiftApp
import com.carbonlift.app.R
import com.carbonlift.app.data.model.toInputDoubleOrNull
import com.carbonlift.app.data.model.ActiveExerciseUiState
import com.carbonlift.app.data.model.ActiveSetUiState
import com.carbonlift.app.data.model.ActiveWorkoutSession
import com.carbonlift.app.data.model.AppTheme
import com.carbonlift.app.data.model.BodyMeasurement
import com.carbonlift.app.data.model.DistanceUnit
import com.carbonlift.app.data.model.Equipment
import com.carbonlift.app.data.model.Exercise
import com.carbonlift.app.data.model.ExerciseType
import com.carbonlift.app.data.model.MeasurementUnit
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.data.model.PrBadge
import com.carbonlift.app.data.model.PrBannerNotification
import com.carbonlift.app.data.model.PrRecordDetail
import com.carbonlift.app.data.model.PreviousWorkoutMode
import com.carbonlift.app.data.model.RoutineExerciseItem
import com.carbonlift.app.data.model.RoutineFolder
import com.carbonlift.app.data.model.RoutineWithExercises
import com.carbonlift.app.data.model.SetType
import com.carbonlift.app.data.model.SoundVolume
import com.carbonlift.app.data.model.TimerSound
import com.carbonlift.app.data.model.UnitFormatter
import com.carbonlift.app.data.model.UserPreferences
import com.carbonlift.app.data.model.WeightUnit
import com.carbonlift.app.data.model.WorkoutExerciseItem
import com.carbonlift.app.data.model.WorkoutSet
import com.carbonlift.app.data.model.WorkoutWithExercises
import com.carbonlift.app.data.repository.HistoricalPrMetrics
import com.carbonlift.app.data.repository.MutablePrState
import com.carbonlift.app.data.repository.evaluateAndAdvancePrs
import com.carbonlift.app.ui.util.SoundFeedbackHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalTime
import java.util.UUID

class CarbonLiftViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as CarbonLiftApp
    val repository = app.workoutRepository
    val prefsRepository = app.preferencesRepository

    val loadedPreferences: StateFlow<UserPreferences?> = prefsRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val preferences: StateFlow<UserPreferences> = prefsRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    val allExercises: StateFlow<List<Exercise>> = repository.allExercisesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentExercises: StateFlow<List<Exercise>> = repository.recentExercisesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val customExercises: StateFlow<List<Exercise>> = repository.customExercisesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val folders: StateFlow<List<RoutineFolder>> = repository.foldersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val routines: StateFlow<List<RoutineWithExercises>> = repository.routinesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val workouts: StateFlow<List<WorkoutWithExercises>> = repository.workoutsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val measurements: StateFlow<List<BodyMeasurement>> = repository.measurementsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun observeRoutine(id: Long): Flow<RoutineWithExercises?> = repository.observeRoutine(id)
    fun observeWorkout(id: Long): Flow<WorkoutWithExercises?> = repository.observeWorkout(id)
    fun observeExercise(id: Long): Flow<Exercise?> = repository.observeExercise(id)

    // --- Live PR Banner Notification (no Android Toast/Snackbar) ---
    private val _prBanner = MutableStateFlow<PrBannerNotification?>(null)
    val prBanner: StateFlow<PrBannerNotification?> = _prBanner.asStateFlow()
    private var prBannerJob: Job? = null

    fun dismissPrBanner() {
        prBannerJob?.cancel()
        _prBanner.value = null
    }

    // --- Active Workout Session State ---
    private val _activeWorkout = MutableStateFlow<ActiveWorkoutSession?>(null)
    val activeWorkout: StateFlow<ActiveWorkoutSession?> = _activeWorkout.asStateFlow()

    private val _isWorkoutExpanded = MutableStateFlow(false)
    val isWorkoutExpanded: StateFlow<Boolean> = _isWorkoutExpanded.asStateFlow()

    // --- Rest Timer & Stopwatch State ---
    private val _restTimerTargetSeconds = MutableStateFlow(75)
    val restTimerTargetSeconds: StateFlow<Int> = _restTimerTargetSeconds.asStateFlow()

    private val _restTimerRemainingSeconds = MutableStateFlow(75)
    val restTimerRemainingSeconds: StateFlow<Int> = _restTimerRemainingSeconds.asStateFlow()

    private val _isRestTimerRunning = MutableStateFlow(false)
    val isRestTimerRunning: StateFlow<Boolean> = _isRestTimerRunning.asStateFlow()

    private val _stopwatchSeconds = MutableStateFlow(0)
    val stopwatchSeconds: StateFlow<Int> = _stopwatchSeconds.asStateFlow()

    private val _isStopwatchRunning = MutableStateFlow(false)
    val isStopwatchRunning: StateFlow<Boolean> = _isStopwatchRunning.asStateFlow()

    // --- Routine Editor Draft State ---
    data class RoutineSetDraft(
        val localId: String = UUID.randomUUID().toString(),
        val setType: SetType = SetType.NORMAL,
        val weightInput: String = "",
        val repsInput: String = "",
        val repRangeEndInput: String = "",
        val durationSecondsInput: Int? = null,
        val distanceInput: String = ""
    )

    data class RoutineExerciseDraft(
        val localId: String = UUID.randomUUID().toString(),
        val exercise: Exercise,
        val restTimerSeconds: Int = 0,
        val routineNote: String = "",
        val showNoteField: Boolean = false,
        val useRepRange: Boolean = false,
        val sets: List<RoutineSetDraft> = listOf(RoutineSetDraft())
    )

    data class RoutineDraftState(
        val routineId: Long = 0L,
        val folderId: Long = 1L,
        val title: String = "",
        val exercises: List<RoutineExerciseDraft> = emptyList()
    )

    private val _routineDraft = MutableStateFlow<RoutineDraftState?>(null)
    val routineDraft: StateFlow<RoutineDraftState?> = _routineDraft.asStateFlow()

    fun beginNewRoutineDraft(folderId: Long) {
        _routineDraft.value = RoutineDraftState(routineId = 0L, folderId = folderId, title = "", exercises = emptyList())
    }

    fun beginEditRoutineDraft(routine: RoutineWithExercises) {
        val prefs = preferences.value
        val items = routine.exercises.map { rx ->
            val hasRange = rx.sets.any { it.repRangeEnd != null }
            RoutineExerciseDraft(
                exercise = rx.exercise,
                restTimerSeconds = rx.restTimerSeconds,
                routineNote = rx.routineNote,
                showNoteField = rx.routineNote.isNotBlank(),
                useRepRange = hasRange,
                sets = rx.sets.map { s ->
                    RoutineSetDraft(
                        setType = s.setType,
                        weightInput = s.weightKg?.let {
                            UnitFormatter.formatNumber(UnitFormatter.kgToDisplay(it, prefs.weightUnit))
                        } ?: "",
                        repsInput = s.reps?.toString() ?: "",
                        repRangeEndInput = s.repRangeEnd?.toString() ?: "",
                        durationSecondsInput = s.durationSeconds,
                        distanceInput = s.distanceKm?.let {
                            UnitFormatter.formatNumber(UnitFormatter.kmToDisplay(it, prefs.distanceUnit))
                        } ?: ""
                    )
                }.ifEmpty { listOf(RoutineSetDraft()) }
            )
        }
        _routineDraft.value = RoutineDraftState(
            routineId = routine.id,
            folderId = routine.folderId,
            title = routine.name,
            exercises = items
        )
    }

    fun updateRoutineDraft(transform: (RoutineDraftState) -> RoutineDraftState) {
        _routineDraft.update { it?.let(transform) }
    }

    fun addExercisesToRoutineDraft(selected: List<Exercise>) {
        _routineDraft.update { draft ->
            draft?.copy(
                exercises = draft.exercises + selected.map { ex ->
                    RoutineExerciseDraft(
                        exercise = ex,
                        sets = listOf(RoutineSetDraft(), RoutineSetDraft(), RoutineSetDraft())
                    )
                }
            )
        }
    }

    fun replaceExerciseInRoutineDraft(targetLocalId: String, replacement: Exercise) {
        _routineDraft.update { draft ->
            draft?.copy(
                exercises = draft.exercises.map { item ->
                    if (item.localId == targetLocalId) {
                        item.copy(
                            exercise = replacement,
                            sets = item.sets.map {
                                RoutineSetDraft(setType = it.setType)
                            }
                        )
                    } else item
                }
            )
        }
    }

    fun saveRoutineDraft(onDone: (Long) -> Unit) {
        val draft = _routineDraft.value ?: return
        val prefs = preferences.value
        val domainExercises = draft.exercises.mapIndexed { idx, ex ->
            RoutineExerciseItem(
                exercise = ex.exercise,
                sortOrder = idx,
                restTimerSeconds = ex.restTimerSeconds,
                routineNote = ex.routineNote,
                sets = ex.sets.mapIndexed { sIdx, s ->
                    com.carbonlift.app.data.model.RoutineSetTemplate(
                        sortOrder = sIdx,
                        setType = s.setType,
                        weightKg = s.weightInput.toInputDoubleOrNull()?.let { UnitFormatter.displayToKg(it, prefs.weightUnit) },
                        reps = s.repsInput.toIntOrNull(),
                        repRangeEnd = if (ex.useRepRange) s.repRangeEndInput.toIntOrNull() else null,
                        durationSeconds = s.durationSecondsInput,
                        distanceKm = s.distanceInput.toInputDoubleOrNull()?.let { UnitFormatter.displayToKm(it, prefs.distanceUnit) }
                    )
                }
            )
        }
        saveRoutine(draft.routineId, draft.folderId, draft.title, domainExercises) { id ->
            _routineDraft.value = null
            onDone(id)
        }
    }

    fun discardRoutineDraft() {
        _routineDraft.value = null
    }

    private val prHistoryCache = mutableMapOf<Long, HistoricalPrMetrics>()
    private var tickerJob: Job? = null

    init {
        startBackgroundTicker()
    }

    private fun startBackgroundTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                // Tick workout duration
                _activeWorkout.update { session ->
                    if (session != null && session.editingWorkoutId == null) {
                        val updatedExercises = session.exercises.map { ex ->
                            val updatedSets = ex.sets.map { s ->
                                if (s.isTimerRunning) {
                                    s.copy(durationSecondsInput = (s.durationSecondsInput ?: 0) + 1)
                                } else s
                            }
                            ex.copy(sets = updatedSets)
                        }
                        session.copy(
                            elapsedSeconds = session.elapsedSeconds + 1,
                            exercises = updatedExercises
                        )
                    } else session
                }

                // Tick rest timer
                if (_isRestTimerRunning.value) {
                    val next = _restTimerRemainingSeconds.value - 1
                    if (next <= 0) {
                        _restTimerRemainingSeconds.value = 0
                        _isRestTimerRunning.value = false
                        SoundFeedbackHelper.playTimerFinished(app, preferences.value)
                    } else {
                        _restTimerRemainingSeconds.value = next
                    }
                }

                // Tick stopwatch
                if (_isStopwatchRunning.value) {
                    _stopwatchSeconds.value += 1
                }
            }
        }
    }

    fun expandWorkoutScreen() {
        _isWorkoutExpanded.value = true
    }

    fun minimizeWorkoutScreen() {
        _isWorkoutExpanded.value = false
    }

    fun startEmptyWorkout() {
        val prefs = preferences.value
        val defaultTitle = defaultWorkoutTitleForTimeOfDay()
        _activeWorkout.value = ActiveWorkoutSession(
            title = defaultTitle,
            startedAtMillis = System.currentTimeMillis(),
            elapsedSeconds = 0,
            exercises = emptyList()
        )
        _restTimerTargetSeconds.value = prefs.defaultRestTimerSeconds.takeIf { it > 0 } ?: 75
        _restTimerRemainingSeconds.value = _restTimerTargetSeconds.value
        _isWorkoutExpanded.value = true
    }

    fun startWorkoutFromRoutine(routine: RoutineWithExercises) {
        viewModelScope.launch {
            val prefs = preferences.first()
            val builtExercises = routine.exercises.map { rx ->
                val prev = repository.getPreviousForExercise(
                    exerciseId = rx.exercise.id,
                    mode = prefs.previousWorkoutMode,
                    routineId = routine.id
                )
                prHistoryCache[rx.exercise.id] = repository.getHistoricalPrThresholds(rx.exercise.id)
                val matchedPrevSets = matchPreviousSetsByType(rx.sets.map { it.setType }, prev.sets)
                val sets = rx.sets.mapIndexed { idx, template ->
                    val prevSet = matchedPrevSets[idx]
                    val hasTemplateTarget = template.weightKg != null ||
                        template.reps != null ||
                        template.durationSeconds != null ||
                        template.distanceKm != null
                    val prefillWeightKg = template.weightKg ?: prevSet?.weightKg
                    val prefillReps = template.reps ?: prevSet?.reps
                    val prefillDuration = template.durationSeconds ?: prevSet?.durationSeconds
                    val prefillDistanceKm = template.distanceKm ?: prevSet?.distanceKm

                    ActiveSetUiState(
                        localId = UUID.randomUUID().toString(),
                        setType = template.setType,
                        previousText = formatPreviousText(rx.exercise.exerciseType, prevSet, prefs),
                        hasCustomInputs = hasTemplateTarget
                    ).withPrefilledInputs(
                        weightKg = prefillWeightKg,
                        reps = prefillReps,
                        durationSeconds = prefillDuration,
                        distanceKm = prefillDistanceKm,
                        prefs = prefs
                    )
                }
                ActiveExerciseUiState(
                    localId = UUID.randomUUID().toString(),
                    exercise = rx.exercise,
                    restTimerSeconds = if (rx.restTimerSeconds > 0) rx.restTimerSeconds else prefs.defaultRestTimerSeconds,
                    routineNote = rx.routineNote,
                    workoutNote = prev.workoutNote,
                    showWorkoutNoteField = prev.workoutNote.isNotBlank(),
                    sets = sets,
                    previousSets = prev.sets
                )
            }
            _activeWorkout.value = ActiveWorkoutSession(
                routineId = routine.id,
                title = routine.name,
                startedAtMillis = System.currentTimeMillis(),
                elapsedSeconds = 0,
                exercises = builtExercises
            )
            _isWorkoutExpanded.value = true
        }
    }

    fun startEditingExistingWorkout(workout: WorkoutWithExercises) {
        viewModelScope.launch {
            val prefs = preferences.first()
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
                        hasCustomInputs = true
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
            _activeWorkout.value = ActiveWorkoutSession(
                editingWorkoutId = workout.id,
                routineId = workout.routineId,
                title = workout.name,
                startedAtMillis = workout.startedAtMillis,
                elapsedSeconds = workout.durationSeconds,
                exercises = withDetails,
                mediaUris = workout.mediaUris,
                description = workout.description
            )
            _isWorkoutExpanded.value = true
        }
    }

    fun addExercisesToActiveWorkout(selected: List<Exercise>) {
        viewModelScope.launch {
            val prefs = preferences.first()
            val session = _activeWorkout.value ?: return@launch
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
                val initialSets = if (prev.sets.isNotEmpty()) {
                    prev.sets.map { p ->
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
            _activeWorkout.update { it?.copy(exercises = it.exercises + added) }
        }
    }

    fun replaceExerciseInActiveWorkout(targetLocalId: String, replacement: Exercise) {
        viewModelScope.launch {
            val prefs = preferences.first()
            val session = _activeWorkout.value ?: return@launch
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
            _activeWorkout.update { current ->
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
                                    hasCustomInputs = false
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

    fun updateActiveWorkoutExercises(newOrder: List<ActiveExerciseUiState>) {
        _activeWorkout.update { it?.copy(exercises = newOrder) }
    }

    fun removeExerciseFromActiveWorkout(localId: String) {
        _activeWorkout.update { current ->
            current?.copy(exercises = current.exercises.filterNot { it.localId == localId })
        }
    }

    fun updateActiveExerciseRestTimer(localId: String, seconds: Int) {
        _activeWorkout.update { current ->
            current?.copy(
                exercises = current.exercises.map {
                    if (it.localId == localId) it.copy(restTimerSeconds = seconds) else it
                }
            )
        }
    }

    fun toggleWorkoutNoteVisible(localId: String) {
        _activeWorkout.update { current ->
            current?.copy(
                exercises = current.exercises.map {
                    if (it.localId == localId) it.copy(showWorkoutNoteField = !it.showWorkoutNoteField) else it
                }
            )
        }
    }

    fun updateWorkoutNote(localId: String, note: String) {
        _activeWorkout.update { current ->
            current?.copy(
                exercises = current.exercises.map {
                    if (it.localId == localId) it.copy(workoutNote = note) else it
                }
            )
        }
    }

    fun addSetToActiveExercise(localId: String) {
        val prefs = preferences.value
        _activeWorkout.update { current ->
            current?.copy(
                exercises = current.exercises.map { ex ->
                    if (ex.localId == localId) appendSetToActiveExercise(ex, prefs) else ex
                }
            )
        }
    }

    fun updateActiveSet(
        exerciseLocalId: String,
        setLocalId: String,
        transform: (ActiveSetUiState) -> ActiveSetUiState
    ) {
        val prefs = preferences.value
        _activeWorkout.update { current ->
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

    fun removeActiveSet(exerciseLocalId: String, setLocalId: String) {
        val prefs = preferences.value
        _activeWorkout.update { current ->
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
        val session = _activeWorkout.value ?: return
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

        _activeWorkout.update { current ->
            current?.copy(exercises = updatedExercises)
        }

        if (becomingCompleted) {
            val updatedTarget = updatedExercises
                .find { it.localId == exerciseLocalId }
                ?.sets
                ?.find { it.localId == setLocalId }
            val triggeredPr = updatedTarget?.prBadges.orEmpty()
            val triggeredDetails = updatedTarget?.prDetails.orEmpty()

            if (triggeredPr.isNotEmpty()) {
                if (prefs.livePrNotificationEnabled) {
                    SoundFeedbackHelper.playLivePr(prefs)
                    val headlineDetail = triggeredDetails.firstOrNull {
                        it.badge == PrBadge.BEST_1RM || it.badge == PrBadge.BEST_WORK || it.badge == PrBadge.FASTEST_PACE
                    } ?: triggeredDetails.first()
                    val banner = PrBannerNotification(
                        id = UUID.randomUUID().toString(),
                        exercise = ex.exercise,
                        headline = "${app.getString(headlineDetail.badge.labelRes)} - ${headlineDetail.valueText}",
                        details = triggeredDetails
                    )
                    _prBanner.value = banner
                    prBannerJob?.cancel()
                    prBannerJob = viewModelScope.launch {
                        delay(3_500L)
                        if (_prBanner.value?.id == banner.id) {
                            _prBanner.value = null
                        }
                    }
                }
            } else {
                SoundFeedbackHelper.playSetChecked(prefs)
            }

            // Auto-start rest timer if set on exercise
            if (ex.restTimerSeconds > 0) {
                startRestTimer(ex.restTimerSeconds)
            }
        }
    }

    fun toggleInlineSetTimer(exerciseLocalId: String, setLocalId: String) {
        updateActiveSet(exerciseLocalId, setLocalId) { it.copy(isTimerRunning = !it.isTimerRunning) }
    }

    fun completeAllUnfinishedSets() {
        val prefs = preferences.value
        _activeWorkout.update { current ->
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
        _activeWorkout.update { current ->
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

    // --- Rest Timer & Stopwatch Controls ---

    fun startRestTimer(seconds: Int = _restTimerTargetSeconds.value) {
        if (seconds <= 0) return
        _restTimerTargetSeconds.value = seconds
        _restTimerRemainingSeconds.value = seconds
        _isRestTimerRunning.value = true
    }

    fun adjustRestTimer(deltaSeconds: Int) {
        val isPausedMidCountdown = !_isRestTimerRunning.value &&
            _restTimerRemainingSeconds.value in 1 until _restTimerTargetSeconds.value
        if (_isRestTimerRunning.value || isPausedMidCountdown) {
            val updated = (_restTimerRemainingSeconds.value + deltaSeconds).coerceAtLeast(5)
            _restTimerRemainingSeconds.value = updated
            if (updated > _restTimerTargetSeconds.value) {
                _restTimerTargetSeconds.value = updated
            }
        } else {
            val updated = (_restTimerTargetSeconds.value + deltaSeconds).coerceAtLeast(15)
            _restTimerTargetSeconds.value = updated
            _restTimerRemainingSeconds.value = updated
        }
    }

    fun toggleRestTimerRunning() {
        if (_isRestTimerRunning.value) {
            _isRestTimerRunning.value = false
        } else {
            if (_restTimerRemainingSeconds.value <= 0) {
                _restTimerRemainingSeconds.value = _restTimerTargetSeconds.value
            }
            _isRestTimerRunning.value = true
        }
    }

    fun resetRestTimer() {
        _isRestTimerRunning.value = false
        _restTimerRemainingSeconds.value = _restTimerTargetSeconds.value
    }

    fun toggleStopwatch() {
        _isStopwatchRunning.value = !_isStopwatchRunning.value
    }

    fun resetStopwatch() {
        _isStopwatchRunning.value = false
        _stopwatchSeconds.value = 0
    }

    fun updateFinishMetadata(
        title: String? = null,
        description: String? = null,
        durationSeconds: Int? = null,
        startedAtMillis: Long? = null,
        mediaUris: List<String>? = null
    ) {
        _activeWorkout.update { current ->
            current?.copy(
                title = title ?: current.title,
                description = description ?: current.description,
                elapsedSeconds = durationSeconds ?: current.elapsedSeconds,
                startedAtMillis = startedAtMillis ?: current.startedAtMillis,
                mediaUris = mediaUris ?: current.mediaUris
            )
        }
    }

    fun discardActiveWorkout() {
        _activeWorkout.value = null
        _isWorkoutExpanded.value = false
        _isRestTimerRunning.value = false
    }

    fun saveActiveWorkout(onSaved: (Long) -> Unit) {
        val session = _activeWorkout.value ?: return
        val prefs = preferences.value
        viewModelScope.launch {
            val workoutExercises = session.exercises.mapIndexedNotNull { idx, ex ->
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
                            s.toWorkoutSet(sIdx, prefs.weightUnit, prefs.distanceUnit, true)
                        }
                    )
                }
            }
            val duration = session.elapsedSeconds.coerceAtLeast(60)
            val workout = WorkoutWithExercises(
                id = session.editingWorkoutId ?: 0L,
                name = session.title.ifBlank { app.getString(R.string.workout) },
                routineId = session.routineId,
                startedAtMillis = session.startedAtMillis,
                endedAtMillis = session.startedAtMillis + duration * 1000L,
                durationSeconds = duration,
                description = session.description,
                mediaUris = session.mediaUris,
                exercises = workoutExercises
            )
            val savedId = repository.saveWorkout(workout)
            onSaved(savedId)
            _activeWorkout.value = null
            _isWorkoutExpanded.value = false
            _isRestTimerRunning.value = false
        }
    }

    // --- Direct CRUD helpers ---

    fun deleteWorkout(id: Long) = viewModelScope.launch { repository.deleteWorkout(id) }
    fun deleteRoutine(id: Long) = viewModelScope.launch { repository.deleteRoutine(id) }
    fun createFolder(name: String) = viewModelScope.launch { repository.createFolder(name) }
    fun toggleFolderExpanded(folder: RoutineFolder) = viewModelScope.launch {
        repository.setFolderExpanded(folder.id, !folder.isExpanded)
    }
    fun deleteFolderAndRoutines(folderId: Long) = viewModelScope.launch {
        repository.deleteFolderAndRoutines(folderId)
    }
    fun deleteFolderOnly(folderId: Long) = viewModelScope.launch {
        repository.deleteFolderMoveRoutinesToDefault(folderId)
    }
    fun moveOrReorderRoutine(routineId: Long, targetFolderId: Long, newIndex: Int) = viewModelScope.launch {
        repository.moveOrReorderRoutine(routineId, targetFolderId, newIndex)
    }
    fun saveRoutine(
        id: Long,
        folderId: Long,
        name: String,
        exercises: List<RoutineExerciseItem>,
        onDone: (Long) -> Unit
    ) = viewModelScope.launch {
        val savedId = repository.saveRoutine(id, folderId, name, exercises)
        onDone(savedId)
    }

    fun saveCustomExercise(
        id: Long = 0L,
        name: String,
        equipment: Equipment,
        primaryMuscle: MuscleGroup,
        secondaryMuscles: List<MuscleGroup>,
        exerciseType: ExerciseType,
        imageUri: String?,
        onDone: (Long) -> Unit
    ) = viewModelScope.launch {
        val savedId = repository.saveCustomExercise(
            id, name, equipment, primaryMuscle, secondaryMuscles, exerciseType, imageUri
        )
        // Refresh in-memory active workout exercise metadata if this exercise was edited
        if (id > 0L) {
            _activeWorkout.update { session ->
                session?.copy(
                    exercises = session.exercises.map { exState ->
                        if (exState.exercise.id == savedId) {
                            exState.copy(
                                exercise = exState.exercise.copy(
                                    name = name.trim(),
                                    equipment = equipment,
                                    primaryMuscle = primaryMuscle,
                                    secondaryMuscles = secondaryMuscles.distinct(),
                                    imageUri = imageUri
                                )
                            )
                        } else exState
                    }
                )
            }
        }
        onDone(savedId)
    }

    fun deleteCustomExercise(id: Long, onDone: () -> Unit) = viewModelScope.launch {
        repository.deleteExercise(id)
        onDone()
    }

    fun saveMeasurement(m: BodyMeasurement, onDone: () -> Unit) = viewModelScope.launch {
        repository.saveMeasurement(m)
        onDone()
    }

    fun deleteMeasurement(id: Long) = viewModelScope.launch {
        repository.deleteMeasurement(id)
    }

    // --- Preferences shortcuts ---
    fun updateProfile(name: String, photoUri: String?) =
        viewModelScope.launch { prefsRepository.updateProfile(name, photoUri) }
    fun completeOnboarding(
        name: String,
        photoUri: String?,
        weightUnit: WeightUnit,
        distanceUnit: DistanceUnit,
        measurementUnit: MeasurementUnit,
        firstDayOfWeek: DayOfWeek
    ) = viewModelScope.launch {
        prefsRepository.completeOnboarding(name, photoUri, weightUnit, distanceUnit, measurementUnit, firstDayOfWeek)
    }
    fun setWeightUnit(u: WeightUnit) = viewModelScope.launch { prefsRepository.setWeightUnit(u) }
    fun setDistanceUnit(u: DistanceUnit) = viewModelScope.launch { prefsRepository.setDistanceUnit(u) }
    fun setMeasurementUnit(u: MeasurementUnit) = viewModelScope.launch { prefsRepository.setMeasurementUnit(u) }
    fun setFirstDayOfWeek(d: DayOfWeek) = viewModelScope.launch { prefsRepository.setFirstDayOfWeek(d) }
    fun setAppTheme(t: AppTheme) = viewModelScope.launch { prefsRepository.setAppTheme(t) }
    fun setDefaultRestTimer(sec: Int) = viewModelScope.launch { prefsRepository.setDefaultRestTimer(sec) }
    fun setPreviousWorkoutMode(m: PreviousWorkoutMode) = viewModelScope.launch { prefsRepository.setPreviousWorkoutMode(m) }
    fun setKeepAwake(v: Boolean) = viewModelScope.launch { prefsRepository.setKeepAwake(v) }
    fun setPlateCalculator(v: Boolean) = viewModelScope.launch { prefsRepository.setPlateCalculator(v) }
    fun setRpeTracking(v: Boolean) = viewModelScope.launch { prefsRepository.setRpeTracking(v) }
    fun setInlineTimer(v: Boolean) = viewModelScope.launch { prefsRepository.setInlineTimer(v) }
    fun setLivePrNotification(v: Boolean) = viewModelScope.launch { prefsRepository.setLivePrNotification(v) }
    fun setRestTimerNotification(v: Boolean) = viewModelScope.launch { prefsRepository.setRestTimerNotification(v) }
    fun setTimerSound(s: TimerSound) = viewModelScope.launch { prefsRepository.setTimerSound(s) }
    fun setTimerVolume(v: SoundVolume) = viewModelScope.launch { prefsRepository.setTimerVolume(v) }
    fun setCheckSetVolume(v: SoundVolume) = viewModelScope.launch { prefsRepository.setCheckSetVolume(v) }
    fun setLivePrVolume(v: SoundVolume) = viewModelScope.launch { prefsRepository.setLivePrVolume(v) }
    fun setHasSeenIntro(seen: Boolean) = viewModelScope.launch { prefsRepository.setHasSeenIntro(seen) }

    suspend fun exportBackupJson(): String = repository.exportBackupJson()
    suspend fun exportWorkoutsHevyCsv(): String = repository.exportWorkoutsHevyCsv()
    suspend fun importBackupJson(raw: String) = repository.importBackupJson(raw)
    suspend fun importData(raw: String): String = repository.importData(raw)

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
                    val domainSet = s.toWorkoutSet(idx, prefs.weightUnit, prefs.distanceUnit, completed = true)
                    val badges = evaluateAndAdvancePrs(exState.exercise.exerciseType, domainSet, state)
                    val details = buildPrRecordDetails(badges, exState.exercise.exerciseType, domainSet, before, state, prefs)
                    s.copy(prBadges = badges, prDetails = details)
                }
            }
            exState.copy(sets = updatedSets)
        }
    }

    private fun buildPrRecordDetails(
        badges: List<PrBadge>,
        type: ExerciseType,
        set: WorkoutSet,
        history: HistoricalPrMetrics,
        afterState: MutablePrState,
        prefs: UserPreferences
    ): List<PrRecordDetail> {
        val wt = set.weightKg ?: 0.0
        val reps = set.reps ?: 0
        val dur = set.durationSeconds ?: 0
        val dist = set.distanceKm ?: 0.0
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
                    val vol = wt * reps
                    val delta = (vol - history.maxSetVolumeKg).takeIf { history.maxSetVolumeKg > 0 && it > 0 }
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

    private fun defaultWorkoutTitleForTimeOfDay(): String {
        val hour = LocalTime.now().hour
        return when {
            hour < 12 -> app.getString(R.string.morning_workout)
            hour < 17 -> app.getString(R.string.afternoon_workout)
            else -> app.getString(R.string.evening_workout)
        }
    }

    private fun ActiveSetUiState.toWorkoutSet(
        sortOrder: Int,
        weightUnit: WeightUnit,
        distanceUnit: DistanceUnit,
        completed: Boolean
    ): WorkoutSet {
        val rawWeight = weightInput.toInputDoubleOrNull()
        val weightKg = rawWeight?.let { UnitFormatter.displayToKg(it, weightUnit) }
        val reps = repsInput.toIntOrNull()
        val rawDist = distanceInput.toInputDoubleOrNull()
        val distKm = rawDist?.let { UnitFormatter.displayToKm(it, distanceUnit) }
        val rpe = rpeInput.toInputDoubleOrNull()
        return WorkoutSet(
            sortOrder = sortOrder,
            setType = setType,
            weightKg = weightKg,
            reps = reps,
            durationSeconds = durationSecondsInput,
            distanceKm = distKm,
            rpe = rpe,
            isCompleted = completed,
            prBadges = if (completed) prBadges else emptyList()
        )
    }
}
