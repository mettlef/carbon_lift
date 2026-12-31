package com.carbonlift.app.data.model

import androidx.annotation.StringRes
import com.carbonlift.app.R
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import java.time.DayOfWeek
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Serializable
data class Exercise(
    val id: Long = 0,
    val name: String,
    val equipment: Equipment,
    val primaryMuscle: MuscleGroup,
    val secondaryMuscles: List<MuscleGroup> = emptyList(),
    val exerciseType: ExerciseType,
    val isCustom: Boolean = false,
    val imageUri: String? = null,
    val lastWorkoutNote: String = "",
    val lastUsedAt: Long = 0L,
    val isDeleted: Boolean = false,
    val weightPerSide: Boolean = false
) {
    val supportsWeightPerSide: Boolean
        get() = exerciseType == ExerciseType.WEIGHT_AND_REPS || exerciseType == ExerciseType.WEIGHTED_BODYWEIGHT

    val volumeMultiplier: Int
        get() = if (supportsWeightPerSide && weightPerSide) 2 else 1

    val bodyWeightPercent: Int
        get() = if (isCustom) 0 else bodyWeightPercentByName[name] ?: 0

    fun estimatedLoadKg(bodyWeightKg: Double?): Double =
        (bodyWeightKg ?: 0.0) * bodyWeightPercent / 100.0

    // Keep strength records comparable when a new weigh-in changes the estimate.
    fun loggedSetVolumeKg(set: WorkoutSet): Double =
        UnitFormatter.calculateSetVolumeKg(exerciseType, set) * volumeMultiplier

    fun setVolumeKg(set: WorkoutSet, bodyWeightKg: Double?): Double {
        val logged = loggedSetVolumeKg(set)
        if (bodyWeightKg == null || bodyWeightPercent == 0) return logged
        // The editor displays a minus prefix. Imports may already contain a signed assistance value.
        val assistance = if (exerciseType == ExerciseType.ASSISTED_BODYWEIGHT) abs(set.weightKg ?: 0.0) else 0.0
        val bodyLoad = (estimatedLoadKg(bodyWeightKg) - assistance).coerceAtLeast(0.0)
        return logged + bodyLoad * (set.reps ?: 0)
    }
}

@Serializable
data class RoutineFolder(
    val id: Long = 0,
    val name: String,
    val sortOrder: Int = 0,
    val isDefault: Boolean = false,
    val isExpanded: Boolean = true
)

@Serializable
data class RoutineSetTemplate(
    val id: Long = 0,
    val sortOrder: Int,
    val setType: SetType = SetType.NORMAL,
    val weightKg: Double? = null,
    val reps: Int? = null,
    val repRangeEnd: Int? = null,
    val durationSeconds: Int? = null,
    val distanceKm: Double? = null
)

@Serializable
data class RoutineExerciseItem(
    val id: Long = 0,
    val exercise: Exercise,
    val sortOrder: Int,
    val restTimerSeconds: Int = 0,
    val routineNote: String = "",
    val sets: List<RoutineSetTemplate> = emptyList()
)

@Serializable
data class RoutineWithExercises(
    val id: Long = 0,
    val folderId: Long = 1L,
    val name: String,
    val sortOrder: Int = 0,
    val exercises: List<RoutineExerciseItem> = emptyList()
)

@Serializable
enum class PrBadge(@StringRes val labelRes: Int) {
    HEAVIEST_WEIGHT(R.string.heaviest_weight),
    BEST_1RM(R.string.best_1rm),
    BEST_SET_VOLUME(R.string.set_volume),
    MAX_REPS(R.string.max_reps),
    BEST_SESSION_REPS(R.string.session_reps),
    LOWEST_ASSISTANCE(R.string.lowest_assistance),
    LONGEST_DURATION(R.string.longest_duration),
    BEST_SESSION_DURATION(R.string.session_duration),
    LONGEST_DISTANCE(R.string.distance),
    FASTEST_PACE(R.string.fastest_pace),
    BEST_WORK(R.string.best_set_work)
}

@Serializable
data class WorkoutSet(
    val id: Long = 0,
    val sortOrder: Int,
    val setType: SetType = SetType.NORMAL,
    val weightKg: Double? = null,
    val reps: Int? = null,
    val durationSeconds: Int? = null,
    val distanceKm: Double? = null,
    val rpe: Double? = null,
    val isCompleted: Boolean = true,
    val prBadges: List<PrBadge> = emptyList()
)

@Serializable
data class WorkoutExerciseItem(
    val id: Long = 0,
    val exercise: Exercise,
    val sortOrder: Int,
    val restTimerSeconds: Int = 0,
    val routineNoteSnapshot: String = "",
    val workoutNote: String = "",
    val sets: List<WorkoutSet> = emptyList()
)

@Serializable
data class WorkoutWithExercises(
    val id: Long = 0,
    val name: String,
    val routineId: Long? = null,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val durationSeconds: Int,
    val description: String = "",
    val mediaUris: List<String> = emptyList(),
    val exercises: List<WorkoutExerciseItem> = emptyList(),
    @Transient val bodyWeightKg: Double? = null
) {
    val totalCompletedSets: Int
        get() = exercises.sumOf { ex -> ex.sets.count { it.isCompleted } }

    val totalVolumeKg: Double
        get() = exercises.sumOf { ex ->
            ex.sets.filter { it.isCompleted }.sumOf { set ->
                ex.exercise.setVolumeKg(set, bodyWeightKg)
            }
        }

    val totalReps: Int
        get() = exercises.sumOf { ex ->
            ex.sets.filter { it.isCompleted }.sumOf { it.reps ?: 0 }
        }

    val totalRecords: Int
        get() = exercises.sumOf { ex ->
            ex.sets.sumOf { it.prBadges.size }
        }
}

@Serializable
data class BodyMeasurement(
    val id: Long = 0,
    val recordedAtMillis: Long,
    val progressPhotoUri: String? = null,
    val bodyWeightKg: Double? = null,
    val waistCm: Double? = null,
    val bodyFatPercent: Double? = null,
    val leanBodyMassKg: Double? = null,
    val neckCm: Double? = null,
    val shoulderCm: Double? = null,
    val chestCm: Double? = null,
    val leftBicepCm: Double? = null,
    val rightBicepCm: Double? = null,
    val leftForearmCm: Double? = null,
    val rightForearmCm: Double? = null,
    val abdomenCm: Double? = null,
    val hipsCm: Double? = null,
    val leftThighCm: Double? = null,
    val rightThighCm: Double? = null,
    val leftCalfCm: Double? = null,
    val rightCalfCm: Double? = null
)

/** Ignore partial measurements and never use a future weigh-in for a past workout. */
fun List<BodyMeasurement>.bodyWeightAt(startedAtMillis: Long): Double? =
    asSequence()
        .filter { it.recordedAtMillis <= startedAtMillis && it.bodyWeightKg?.run { isFinite() && this > 0.0 } == true }
        .maxWithOrNull(compareBy<BodyMeasurement> { it.recordedAtMillis }.thenBy { it.id })
        ?.bodyWeightKg

enum class MeasurementField(
    @StringRes val labelRes: Int,
    val isWeight: Boolean = false,
    val isPercent: Boolean = false,
    val getter: (BodyMeasurement) -> Double?,
    val setter: (BodyMeasurement, Double?) -> BodyMeasurement
) {
    BODY_WEIGHT(R.string.body_weight, isWeight = true, getter = { it.bodyWeightKg }, setter = { m, v -> m.copy(bodyWeightKg = v) }),
    WAIST(R.string.waist, getter = { it.waistCm }, setter = { m, v -> m.copy(waistCm = v) }),
    BODY_FAT(R.string.body_fat, isPercent = true, getter = { it.bodyFatPercent }, setter = { m, v -> m.copy(bodyFatPercent = v) }),
    LEAN_BODY_MASS(R.string.lean_body_mass, isWeight = true, getter = { it.leanBodyMassKg }, setter = { m, v -> m.copy(leanBodyMassKg = v) }),
    NECK(R.string.neck, getter = { it.neckCm }, setter = { m, v -> m.copy(neckCm = v) }),
    SHOULDER(R.string.shoulder, getter = { it.shoulderCm }, setter = { m, v -> m.copy(shoulderCm = v) }),
    CHEST(R.string.chest, getter = { it.chestCm }, setter = { m, v -> m.copy(chestCm = v) }),
    LEFT_BICEP(R.string.left_bicep, getter = { it.leftBicepCm }, setter = { m, v -> m.copy(leftBicepCm = v) }),
    RIGHT_BICEP(R.string.right_bicep, getter = { it.rightBicepCm }, setter = { m, v -> m.copy(rightBicepCm = v) }),
    LEFT_FOREARM(R.string.left_forearm, getter = { it.leftForearmCm }, setter = { m, v -> m.copy(leftForearmCm = v) }),
    RIGHT_FOREARM(R.string.right_forearm, getter = { it.rightForearmCm }, setter = { m, v -> m.copy(rightForearmCm = v) }),
    ABDOMEN(R.string.abdomen, getter = { it.abdomenCm }, setter = { m, v -> m.copy(abdomenCm = v) }),
    HIPS(R.string.hips, getter = { it.hipsCm }, setter = { m, v -> m.copy(hipsCm = v) }),
    LEFT_THIGH(R.string.left_thigh, getter = { it.leftThighCm }, setter = { m, v -> m.copy(leftThighCm = v) }),
    RIGHT_THIGH(R.string.right_thigh, getter = { it.rightThighCm }, setter = { m, v -> m.copy(rightThighCm = v) }),
    LEFT_CALF(R.string.left_calf, getter = { it.leftCalfCm }, setter = { m, v -> m.copy(leftCalfCm = v) }),
    RIGHT_CALF(R.string.right_calf, getter = { it.rightCalfCm }, setter = { m, v -> m.copy(rightCalfCm = v) })
}

@Serializable
data class UserPreferences(
    val profileName: String = "Athlete",
    val profilePhotoUri: String? = null,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val measurementUnit: MeasurementUnit = MeasurementUnit.CM,
    val firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
    val appTheme: AppTheme = AppTheme.DARK,
    val defaultRestTimerSeconds: Int = 90,
    val previousWorkoutMode: PreviousWorkoutMode = PreviousWorkoutMode.ANY_WORKOUT,
    val keepAwakeDuringWorkout: Boolean = false,
    val plateCalculatorEnabled: Boolean = true,
    val rpeTrackingEnabled: Boolean = false,
    val inlineTimerEnabled: Boolean = true,
    val livePrNotificationEnabled: Boolean = true,
    val restTimerNotificationEnabled: Boolean = true,
    val timerSound: TimerSound = TimerSound.DEFAULT,
    val timerVolume: SoundVolume = SoundVolume.HIGH,
    val checkSetVolume: SoundVolume = SoundVolume.HIGH,
    val livePrVolume: SoundVolume = SoundVolume.HIGH,
    val hasSeenIntro: Boolean = false,
    val soundsMuted: Boolean = false
) {
    fun playbackVolume(volume: SoundVolume): SoundVolume = if (soundsMuted) SoundVolume.OFF else volume
}

data class PrRecordDetail(
    val badge: PrBadge,
    val valueText: String,
    val deltaText: String? = null
)

data class PrBannerNotification(
    val id: String,
    val exercise: Exercise,
    val headline: String,
    val details: List<PrRecordDetail>
)

data class ActiveSetUiState(
    val localId: String,
    val setType: SetType = SetType.NORMAL,
    val previousText: String = "-",
    val weightInput: String = "",
    val repsInput: String = "",
    val durationSecondsInput: Int? = null,
    val distanceInput: String = "",
    val rpeInput: String = "",
    val isCompleted: Boolean = false,
    val prBadges: List<PrBadge> = emptyList(),
    val prDetails: List<PrRecordDetail> = emptyList(),
    val isTimerRunning: Boolean = false,
    val hasCustomInputs: Boolean = false,
    // Preserve unrounded measurements when editing in different display units.
    val originalSet: WorkoutSet? = null
)

data class ActiveExerciseUiState(
    val localId: String,
    val exercise: Exercise,
    val restTimerSeconds: Int = 0,
    val routineNote: String = "",
    val workoutNote: String = "",
    val showWorkoutNoteField: Boolean = false,
    val sets: List<ActiveSetUiState> = emptyList(),
    val previousSets: List<WorkoutSet> = emptyList()
)

data class ActiveWorkoutSession(
    val editingWorkoutId: Long? = null,
    val routineId: Long? = null,
    val title: String,
    val startedAtMillis: Long = System.currentTimeMillis(),
    val elapsedSeconds: Int = 0,
    val exercises: List<ActiveExerciseUiState> = emptyList(),
    val mediaUris: List<String> = emptyList(),
    val description: String = "",
    val bodyWeightKg: Double? = null
)

object UnitFormatter {
    private const val KG_TO_LBS = 2.20462262
    private const val KM_TO_MI = 0.62137119
    private const val CM_TO_IN = 0.39370079

    fun kgToDisplay(kg: Double, unit: WeightUnit): Double =
        if (unit == WeightUnit.KG) kg else kg * KG_TO_LBS

    fun displayToKg(value: Double, unit: WeightUnit): Double =
        if (unit == WeightUnit.KG) value else value / KG_TO_LBS

    fun kmToDisplay(km: Double, unit: DistanceUnit): Double =
        if (unit == DistanceUnit.KM) km else km * KM_TO_MI

    fun displayToKm(value: Double, unit: DistanceUnit): Double =
        if (unit == DistanceUnit.KM) value else value / KM_TO_MI

    fun cmToDisplay(cm: Double, unit: MeasurementUnit): Double =
        if (unit == MeasurementUnit.CM) cm else cm * CM_TO_IN

    fun displayToCm(value: Double, unit: MeasurementUnit): Double =
        if (unit == MeasurementUnit.CM) value else value / CM_TO_IN

    fun formatNumber(value: Double): String {
        val rounded = (value * 100.0).roundToInt() / 100.0
        return if (rounded % 1.0 == 0.0) {
            rounded.toLong().toString()
        } else {
            val oneDecimal = (value * 10.0).roundToInt() / 10.0
            if (kotlin.math.abs(oneDecimal - rounded) < 0.001) {
                String.format(Locale.getDefault(), "%.1f", oneDecimal)
            } else {
                String.format(Locale.getDefault(), "%.2f", rounded)
            }
        }
    }

    fun formatWeight(kg: Double, unit: WeightUnit, withUnit: Boolean = true): String {
        val v = kgToDisplay(kg, unit)
        val num = formatNumber(v)
        return if (withUnit) "$num ${unit.label}" else num
    }

    fun formatVolume(kg: Double, unit: WeightUnit): String {
        val v = kgToDisplay(kg, unit).roundToInt()
        val formatted = String.format(Locale.getDefault(), "%,d", v)
        return "$formatted ${unit.label}"
    }

    fun formatDurationShort(totalSeconds: Int): String {
        if (totalSeconds <= 0) return "0s"
        val hours = totalSeconds / 3600
        val mins = (totalSeconds % 3600) / 60
        val secs = totalSeconds % 60
        return buildString {
            if (hours > 0) append("${hours}h ")
            if (mins > 0) append("${mins}min ")
            if (hours == 0 && (secs > 0 || mins == 0)) append("${secs}s")
        }.trim()
    }

    fun formatDurationCompact(totalSeconds: Int): String {
        if (totalSeconds < 60) return "${totalSeconds}s"
        val hours = totalSeconds / 3600
        val mins = (totalSeconds % 3600) / 60
        return if (hours > 0) "${hours}h ${mins}min" else "${mins}min"
    }

    fun formatClockMmSs(totalSeconds: Int): String {
        val clamped = totalSeconds.coerceAtLeast(0)
        val mins = clamped / 60
        val secs = clamped % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    fun formatStopwatchHhMmSs(totalSeconds: Int): String {
        val clamped = totalSeconds.coerceAtLeast(0)
        val hrs = clamped / 3600
        val mins = (clamped % 3600) / 60
        val secs = clamped % 60
        return String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
    }

    fun calculateSetVolumeKg(type: ExerciseType, set: WorkoutSet): Double {
        return when (type) {
            ExerciseType.WEIGHT_AND_REPS,
            ExerciseType.WEIGHTED_BODYWEIGHT -> (set.weightKg ?: 0.0) * (set.reps ?: 0)
            ExerciseType.DURATION_AND_WEIGHT -> (set.weightKg ?: 0.0) * ((set.durationSeconds ?: 0) / 60.0)
            ExerciseType.WEIGHT_AND_DISTANCE -> (set.weightKg ?: 0.0) * (set.distanceKm ?: 0.0)
            else -> 0.0
        }
    }

    fun calculateEpley1Rm(weightKg: Double, reps: Int): Double {
        if (weightKg <= 0.0 || reps <= 0) return 0.0
        if (reps == 1) return weightKg
        return weightKg * (1.0 + reps / 30.0)
    }

    fun calculateDurationWeightWork(weightKg: Double, durationSeconds: Int): Double {
        if (weightKg <= 0.0 || durationSeconds <= 0) return 0.0
        return weightKg * (durationSeconds / 60.0)
    }

    fun calculateCarryWork(weightKg: Double, distanceKm: Double): Double {
        if (weightKg <= 0.0 || distanceKm <= 0.0) return 0.0
        return weightKg * distanceKm
    }

    fun calculateSpeedKmh(distanceKm: Double, durationSeconds: Int): Double {
        if (distanceKm <= 0.0 || durationSeconds <= 0) return 0.0
        return distanceKm / (durationSeconds / 3600.0)
    }

    fun formatPace(distanceKm: Double, durationSeconds: Int, unit: DistanceUnit): String {
        val dist = kmToDisplay(distanceKm, unit)
        if (dist <= 0.0 || durationSeconds <= 0) return "-"
        val secPerUnit = (durationSeconds / dist).roundToInt().coerceAtLeast(1)
        val mins = secPerUnit / 60
        val secs = secPerUnit % 60
        return String.format(Locale.US, "%d:%02d /%s", mins, secs, unit.shortLabel)
    }

    fun formatSetSummary(type: ExerciseType, set: WorkoutSet, weightUnit: WeightUnit, distanceUnit: DistanceUnit): String {
        return when (type) {
            ExerciseType.WEIGHT_AND_REPS -> "${formatWeight(set.weightKg ?: 0.0, weightUnit)} x ${set.reps ?: 0}"
            ExerciseType.BODYWEIGHT_REPS -> if (Locale.getDefault().language == "de") "${set.reps ?: 0} Wdh." else "${set.reps ?: 0} reps"
            ExerciseType.WEIGHTED_BODYWEIGHT -> "+${formatWeight(set.weightKg ?: 0.0, weightUnit)} x ${set.reps ?: 0}"
            ExerciseType.ASSISTED_BODYWEIGHT -> "-${formatWeight(set.weightKg ?: 0.0, weightUnit)} x ${set.reps ?: 0}"
            ExerciseType.DURATION -> formatDurationShort(set.durationSeconds ?: 0)
            ExerciseType.DURATION_AND_WEIGHT -> "${formatWeight(set.weightKg ?: 0.0, weightUnit)} · ${formatDurationShort(set.durationSeconds ?: 0)}"
            ExerciseType.DISTANCE_AND_DURATION -> "${formatNumber(kmToDisplay(set.distanceKm ?: 0.0, distanceUnit))} ${distanceUnit.shortLabel} · ${formatDurationShort(set.durationSeconds ?: 0)}"
            ExerciseType.WEIGHT_AND_DISTANCE -> "${formatWeight(set.weightKg ?: 0.0, weightUnit)} · ${formatNumber(kmToDisplay(set.distanceKm ?: 0.0, distanceUnit))} ${distanceUnit.shortLabel}"
        }
    }
}
