package com.carbonlift.app.ui

import android.app.AlarmManager
import android.app.Application
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.carbonlift.app.CarbonLiftApp
import com.carbonlift.app.R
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
import com.carbonlift.app.data.model.WorkoutWithExercises
import com.carbonlift.app.data.model.toInputDoubleOrNull
import com.carbonlift.app.data.repository.BackupManager
import com.carbonlift.app.ui.util.SoundFeedbackHelper
import java.time.DayOfWeek
import java.time.LocalTime
import java.util.UUID
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
    val liveEditor = WorkoutEditor(app, preferences, viewModelScope, ::onLiveSetCompleted)
    val activeWorkout = liveEditor.session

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

    private val workoutClock = ElapsedCounter()
    private val stopwatchClock = ElapsedCounter()
    private var restDeadline: Long? = null
    private val alarms = app.getSystemService(AlarmManager::class.java)
    private val restAction = "${app.packageName}.REST_FINISHED"
    private val restAlarm = PendingIntent.getBroadcast(
        app, 0, Intent(restAction).setPackage(app.packageName), PendingIntent.FLAG_IMMUTABLE
    )
    private val restReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = refreshTimers()
    }

    init {
        ContextCompat.registerReceiver(
            app, restReceiver, IntentFilter(restAction), ContextCompat.RECEIVER_NOT_EXPORTED
        )
        viewModelScope.launch {
            while (true) {
                delay(1_000L)
                refreshTimers()
            }
        }
    }

    override fun onCleared() {
        alarms.cancel(restAlarm)
        app.unregisterReceiver(restReceiver)
        super.onCleared()
    }

    fun refreshTimers() {
        val now = SystemClock.elapsedRealtime()
        if (liveEditor.state.value != null) {
            val seconds = workoutClock.takeSeconds(now)
            liveEditor.state.update { it?.advanceTimers(seconds) }
        }
        if (_isStopwatchRunning.value) {
            _stopwatchSeconds.value += stopwatchClock.takeSeconds(now)
        }
        val deadline = restDeadline ?: return
        val remaining = remainingSeconds(deadline, now)
        _restTimerRemainingSeconds.value = remaining
        if (remaining == 0) {
            setRestDeadline(null)
            SoundFeedbackHelper.playTimerFinished(app, preferences.value)
        }
    }

    private fun setRestDeadline(deadline: Long?) {
        restDeadline = deadline
        _isRestTimerRunning.value = deadline != null
        if (deadline == null) {
            alarms.cancel(restAlarm)
        } else {
            // Let Android wake the phone without holding a wake lock throughout the rest.
            alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, deadline, restAlarm)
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
        workoutClock.start(SystemClock.elapsedRealtime())
        liveEditor.state.value = ActiveWorkoutSession(
            title = defaultTitle,
            startedAtMillis = System.currentTimeMillis(),
            elapsedSeconds = 0,
            exercises = emptyList()
        )
        _restTimerTargetSeconds.value = prefs.defaultRestTimerSeconds.takeIf { it > 0 } ?: 75
        resetRestTimer()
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
                liveEditor.prHistoryCache[rx.exercise.id] = repository.getHistoricalPrThresholds(rx.exercise.id)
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
            workoutClock.start(SystemClock.elapsedRealtime())
            liveEditor.state.value = ActiveWorkoutSession(
                routineId = routine.id,
                title = routine.name,
                startedAtMillis = System.currentTimeMillis(),
                elapsedSeconds = 0,
                exercises = builtExercises
            )
            _isWorkoutExpanded.value = true
        }
    }

    private fun onLiveSetCompleted(ex: ActiveExerciseUiState, updatedTarget: ActiveSetUiState) {
        val prefs = preferences.value
        val triggeredPr = updatedTarget.prBadges
        val triggeredDetails = updatedTarget.prDetails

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

    // --- Rest Timer & Stopwatch Controls ---

    fun startRestTimer(seconds: Int = _restTimerTargetSeconds.value) {
        if (seconds <= 0) return
        _restTimerTargetSeconds.value = seconds
        _restTimerRemainingSeconds.value = seconds
        setRestDeadline(SystemClock.elapsedRealtime() + _restTimerRemainingSeconds.value * 1000L)
    }

    fun adjustRestTimer(deltaSeconds: Int) {
        refreshTimers()
        val isPausedMidCountdown = !_isRestTimerRunning.value &&
            _restTimerRemainingSeconds.value in 1 until _restTimerTargetSeconds.value
        if (_isRestTimerRunning.value || isPausedMidCountdown) {
            val updated = (_restTimerRemainingSeconds.value + deltaSeconds).coerceAtLeast(5)
            restDeadline?.let { setRestDeadline(it + (updated - _restTimerRemainingSeconds.value) * 1000L) }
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
            refreshTimers()
            setRestDeadline(null)
        } else {
            if (_restTimerRemainingSeconds.value <= 0) {
                _restTimerRemainingSeconds.value = _restTimerTargetSeconds.value
            }
            setRestDeadline(SystemClock.elapsedRealtime() + _restTimerRemainingSeconds.value * 1000L)
        }
    }

    fun resetRestTimer() {
        setRestDeadline(null)
        _restTimerRemainingSeconds.value = _restTimerTargetSeconds.value
    }

    fun toggleStopwatch() {
        if (_isStopwatchRunning.value) refreshTimers() else stopwatchClock.start(SystemClock.elapsedRealtime())
        _isStopwatchRunning.value = !_isStopwatchRunning.value
    }

    fun resetStopwatch() {
        _isStopwatchRunning.value = false
        _stopwatchSeconds.value = 0
    }

    fun discardActiveWorkout() {
        liveEditor.state.value = null
        _isWorkoutExpanded.value = false
        setRestDeadline(null)
    }

    fun saveActiveWorkout(onSaved: (Long) -> Unit) {
        refreshTimers()
        liveEditor.save { id ->
            discardActiveWorkout()
            onSaved(id)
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

    fun setWeightPerSide(exerciseId: Long, enabled: Boolean) {
        viewModelScope.launch {
            repository.setWeightPerSide(exerciseId, enabled)
            _routineDraft.update { draft ->
                draft?.copy(exercises = draft.exercises.map { ex ->
                    if (ex.exercise.id == exerciseId) ex.copy(exercise = ex.exercise.copy(weightPerSide = enabled))
                    else ex
                })
            }
        }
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
            liveEditor.state.update { session ->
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
    fun setSoundsMuted(muted: Boolean) = viewModelScope.launch { prefsRepository.setSoundsMuted(muted) }
    fun setTimerSound(s: TimerSound) = viewModelScope.launch { prefsRepository.setTimerSound(s) }
    fun setTimerVolume(v: SoundVolume) = viewModelScope.launch { prefsRepository.setTimerVolume(v) }
    fun setCheckSetVolume(v: SoundVolume) = viewModelScope.launch { prefsRepository.setCheckSetVolume(v) }
    fun setLivePrVolume(v: SoundVolume) = viewModelScope.launch { prefsRepository.setLivePrVolume(v) }
    fun setHasSeenIntro(seen: Boolean) = viewModelScope.launch { prefsRepository.setHasSeenIntro(seen) }

    val backups = BackupManager(app, repository, prefsRepository)
    suspend fun exportWorkoutsHevyCsv(): String = repository.exportWorkoutsHevyCsv()

    private fun defaultWorkoutTitleForTimeOfDay(): String {
        val hour = LocalTime.now().hour
        return when {
            hour < 12 -> app.getString(R.string.morning_workout)
            hour < 17 -> app.getString(R.string.afternoon_workout)
            else -> app.getString(R.string.evening_workout)
        }
    }
}
