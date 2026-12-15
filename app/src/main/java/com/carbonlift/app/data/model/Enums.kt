package com.carbonlift.app.data.model

import androidx.annotation.StringRes
import com.carbonlift.app.R
import kotlinx.serialization.Serializable

@Serializable
enum class ExerciseType(
    @StringRes val displayNameRes: Int,
    @StringRes val exampleRes: Int,
    val hasWeight: Boolean,
    val hasReps: Boolean,
    val hasDuration: Boolean,
    val hasDistance: Boolean,
    val weightPrefix: String = ""
) {
    WEIGHT_AND_REPS(
        displayNameRes = R.string.weight_reps,
        exampleRes = R.string.example_bench_press_dumbbell_curls,
        hasWeight = true,
        hasReps = true,
        hasDuration = false,
        hasDistance = false
    ),
    BODYWEIGHT_REPS(
        displayNameRes = R.string.bodyweight_reps,
        exampleRes = R.string.example_pullups_sit_ups_burpees,
        hasWeight = false,
        hasReps = true,
        hasDuration = false,
        hasDistance = false
    ),
    WEIGHTED_BODYWEIGHT(
        displayNameRes = R.string.weighted_bodyweight,
        exampleRes = R.string.example_weighted,
        hasWeight = true,
        hasReps = true,
        hasDuration = false,
        hasDistance = false,
        weightPrefix = "+"
    ),
    ASSISTED_BODYWEIGHT(
        displayNameRes = R.string.assisted_bodyweight,
        exampleRes = R.string.example_assisted,
        hasWeight = true,
        hasReps = true,
        hasDuration = false,
        hasDistance = false,
        weightPrefix = "-"
    ),
    DURATION(
        displayNameRes = R.string.duration,
        exampleRes = R.string.example_planks_yoga_stretching,
        hasWeight = false,
        hasReps = false,
        hasDuration = true,
        hasDistance = false
    ),
    DURATION_AND_WEIGHT(
        displayNameRes = R.string.duration_weight,
        exampleRes = R.string.example_weighted_plank_wall_sit,
        hasWeight = true,
        hasReps = false,
        hasDuration = true,
        hasDistance = false
    ),
    DISTANCE_AND_DURATION(
        displayNameRes = R.string.distance_duration,
        exampleRes = R.string.example_running_cycling_rowing,
        hasWeight = false,
        hasReps = false,
        hasDuration = true,
        hasDistance = true
    ),
    WEIGHT_AND_DISTANCE(
        displayNameRes = R.string.weight_distance,
        exampleRes = R.string.example_farmers_walk_suitcase_carry,
        hasWeight = true,
        hasReps = false,
        hasDuration = false,
        hasDistance = true
    )
}

@Serializable
enum class Equipment(@StringRes val displayNameRes: Int) {
    NONE(R.string.equipment_none),
    BARBELL(R.string.barbell),
    DUMBBELL(R.string.dumbbell),
    KETTLEBELL(R.string.kettlebell),
    MACHINE(R.string.machine),
    CABLE_MACHINE(R.string.cable_machine),
    PLATE(R.string.plate),
    RESISTANCE_BAND(R.string.resistance_band),
    SUSPENSION_BAND(R.string.suspension_band),
    OTHER(R.string.other)
}

@Serializable
enum class RadarCategory(@StringRes val displayNameRes: Int) {
    BACK(R.string.muscle_back),
    CHEST(R.string.chest),
    CORE(R.string.core),
    SHOULDERS(R.string.shoulders),
    ARMS(R.string.arms),
    LEGS(R.string.legs)
}

@Serializable
enum class MuscleGroup(
    @StringRes val displayNameRes: Int,
    val isUpperBody: Boolean,
    val radarCategory: RadarCategory?
) {
    ABDOMINALS(R.string.abdominals, true, RadarCategory.CORE),
    ABDUCTORS(R.string.abductors, false, RadarCategory.LEGS),
    ADDUCTORS(R.string.adductors, false, RadarCategory.LEGS),
    BICEPS(R.string.biceps, true, RadarCategory.ARMS),
    CALVES(R.string.calves, false, RadarCategory.LEGS),
    CARDIO(R.string.cardio, false, null),
    CHEST(R.string.chest, true, RadarCategory.CHEST),
    FOREARMS(R.string.forearms, true, RadarCategory.ARMS),
    FULL_BODY(R.string.full_body, true, null),
    GLUTES(R.string.glutes, false, RadarCategory.LEGS),
    HAMSTRINGS(R.string.hamstrings, false, RadarCategory.LEGS),
    LATS(R.string.lats, true, RadarCategory.BACK),
    LOWER_BACK(R.string.lower_back, true, RadarCategory.BACK),
    NECK(R.string.neck, true, RadarCategory.SHOULDERS),
    QUADRICEPS(R.string.quadriceps, false, RadarCategory.LEGS),
    SHOULDERS(R.string.shoulders, true, RadarCategory.SHOULDERS),
    TRAPS(R.string.traps, true, RadarCategory.BACK),
    TRICEPS(R.string.triceps, true, RadarCategory.ARMS),
    UPPER_BACK(R.string.upper_back, true, RadarCategory.BACK),
    OTHER(R.string.other, false, null)
}

@Serializable
enum class SetType(val badge: String, @StringRes val labelRes: Int) {
    WARMUP("W", R.string.warm_up_set),
    NORMAL("1", R.string.normal_set)
}

@Serializable
enum class WeightUnit(val label: String) {
    KG("kg"),
    LBS("lbs")
}

@Serializable
enum class DistanceUnit(val shortLabel: String, @StringRes val fullLabelRes: Int) {
    KM("km", R.string.kilometers),
    MILES("mi", R.string.miles)
}

@Serializable
enum class MeasurementUnit(val label: String) {
    CM("cm"),
    IN("in")
}

@Serializable
enum class AppTheme(@StringRes val labelRes: Int) {
    DARK(R.string.dark),
    LIGHT(R.string.light),
    SYSTEM(R.string.system_default)
}

@Serializable
enum class PreviousWorkoutMode(@StringRes val labelRes: Int) {
    ANY_WORKOUT(R.string.default_any_workout),
    SAME_ROUTINE(R.string.same_routine_only)
}

@Serializable
enum class TimerSound(@StringRes val labelRes: Int) {
    DEFAULT(R.string.action_default),
    BEEP(R.string.beep),
    BELL(R.string.gym_bell),
    CHIME(R.string.chime)
}

@Serializable
enum class SoundVolume(@StringRes val labelRes: Int, val gain: Int) {
    OFF(R.string.off, 0),
    LOW(R.string.low, 35),
    MEDIUM(R.string.medium, 70),
    HIGH(R.string.high, 100)
}
