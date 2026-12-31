package com.carbonlift.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.carbonlift.app.data.model.AppTheme
import com.carbonlift.app.data.model.DistanceUnit
import com.carbonlift.app.data.model.MeasurementUnit
import com.carbonlift.app.data.model.PreviousWorkoutMode
import com.carbonlift.app.data.model.SoundVolume
import com.carbonlift.app.data.model.TimerSound
import com.carbonlift.app.data.model.UserPreferences
import com.carbonlift.app.data.model.WeightUnit
import com.carbonlift.app.widget.CalendarWidgetUpdater
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "carbonlift_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val PROFILE_PHOTO = stringPreferencesKey("profile_photo")
        val WEIGHT_UNIT = stringPreferencesKey("weight_unit")
        val DISTANCE_UNIT = stringPreferencesKey("distance_unit")
        val MEASUREMENT_UNIT = stringPreferencesKey("measurement_unit")
        val FIRST_DAY_OF_WEEK = stringPreferencesKey("first_day_of_week")
        val APP_THEME = stringPreferencesKey("app_theme")
        val DEFAULT_REST_TIMER = intPreferencesKey("default_rest_timer")
        val PREVIOUS_WORKOUT_MODE = stringPreferencesKey("previous_workout_mode")
        val KEEP_AWAKE = booleanPreferencesKey("keep_awake")
        val PLATE_CALCULATOR = booleanPreferencesKey("plate_calculator")
        val RPE_TRACKING = booleanPreferencesKey("rpe_tracking")
        val INLINE_TIMER = booleanPreferencesKey("inline_timer")
        val LIVE_PR_NOTIFICATION = booleanPreferencesKey("live_pr_notification")
        val REST_TIMER_NOTIFICATION = booleanPreferencesKey("rest_timer_notification")
        val SOUNDS_MUTED = booleanPreferencesKey("sounds_muted")
        val TIMER_SOUND = stringPreferencesKey("timer_sound")
        val TIMER_VOLUME = stringPreferencesKey("timer_volume")
        val CHECK_SET_VOLUME = stringPreferencesKey("check_set_volume")
        val LIVE_PR_VOLUME = stringPreferencesKey("live_pr_volume")
        val HAS_SEEN_INTRO = booleanPreferencesKey("has_seen_intro")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { p ->
        UserPreferences(
            profileName = p[Keys.PROFILE_NAME] ?: "Athlete",
            profilePhotoUri = p[Keys.PROFILE_PHOTO]?.ifBlank { null },
            weightUnit = p[Keys.WEIGHT_UNIT]?.let { runCatching { WeightUnit.valueOf(it) }.getOrNull() } ?: WeightUnit.KG,
            distanceUnit = p[Keys.DISTANCE_UNIT]?.let { runCatching { DistanceUnit.valueOf(it) }.getOrNull() } ?: DistanceUnit.KM,
            measurementUnit = p[Keys.MEASUREMENT_UNIT]?.let { runCatching { MeasurementUnit.valueOf(it) }.getOrNull() } ?: MeasurementUnit.CM,
            firstDayOfWeek = p[Keys.FIRST_DAY_OF_WEEK]?.let { runCatching { DayOfWeek.valueOf(it) }.getOrNull() } ?: DayOfWeek.MONDAY,
            appTheme = p[Keys.APP_THEME]?.let { runCatching { AppTheme.valueOf(it) }.getOrNull() } ?: AppTheme.DARK,
            defaultRestTimerSeconds = p[Keys.DEFAULT_REST_TIMER] ?: 90,
            previousWorkoutMode = p[Keys.PREVIOUS_WORKOUT_MODE]?.let { runCatching { PreviousWorkoutMode.valueOf(it) }.getOrNull() } ?: PreviousWorkoutMode.ANY_WORKOUT,
            keepAwakeDuringWorkout = p[Keys.KEEP_AWAKE] ?: false,
            plateCalculatorEnabled = p[Keys.PLATE_CALCULATOR] ?: true,
            rpeTrackingEnabled = p[Keys.RPE_TRACKING] ?: false,
            inlineTimerEnabled = p[Keys.INLINE_TIMER] ?: true,
            livePrNotificationEnabled = p[Keys.LIVE_PR_NOTIFICATION] ?: true,
            restTimerNotificationEnabled = p[Keys.REST_TIMER_NOTIFICATION] ?: true,
            soundsMuted = p[Keys.SOUNDS_MUTED] ?: false,
            timerSound = p[Keys.TIMER_SOUND]?.let { runCatching { TimerSound.valueOf(it) }.getOrNull() } ?: TimerSound.DEFAULT,
            timerVolume = p[Keys.TIMER_VOLUME]?.let { runCatching { SoundVolume.valueOf(it) }.getOrNull() } ?: SoundVolume.HIGH,
            checkSetVolume = p[Keys.CHECK_SET_VOLUME]?.let { runCatching { SoundVolume.valueOf(it) }.getOrNull() } ?: SoundVolume.HIGH,
            livePrVolume = p[Keys.LIVE_PR_VOLUME]?.let { runCatching { SoundVolume.valueOf(it) }.getOrNull() } ?: SoundVolume.HIGH,
            hasSeenIntro = p[Keys.HAS_SEEN_INTRO] ?: false
        )
    }

    suspend fun restore(settings: UserPreferences) {
        context.dataStore.edit { p ->
            p[Keys.PROFILE_NAME] = settings.profileName
            p[Keys.PROFILE_PHOTO] = settings.profilePhotoUri.orEmpty()
            p[Keys.WEIGHT_UNIT] = settings.weightUnit.name
            p[Keys.DISTANCE_UNIT] = settings.distanceUnit.name
            p[Keys.MEASUREMENT_UNIT] = settings.measurementUnit.name
            p[Keys.FIRST_DAY_OF_WEEK] = settings.firstDayOfWeek.name
            p[Keys.APP_THEME] = settings.appTheme.name
            p[Keys.DEFAULT_REST_TIMER] = settings.defaultRestTimerSeconds
            p[Keys.PREVIOUS_WORKOUT_MODE] = settings.previousWorkoutMode.name
            p[Keys.KEEP_AWAKE] = settings.keepAwakeDuringWorkout
            p[Keys.PLATE_CALCULATOR] = settings.plateCalculatorEnabled
            p[Keys.RPE_TRACKING] = settings.rpeTrackingEnabled
            p[Keys.INLINE_TIMER] = settings.inlineTimerEnabled
            p[Keys.LIVE_PR_NOTIFICATION] = settings.livePrNotificationEnabled
            p[Keys.REST_TIMER_NOTIFICATION] = settings.restTimerNotificationEnabled
            p[Keys.SOUNDS_MUTED] = settings.soundsMuted
            p[Keys.TIMER_SOUND] = settings.timerSound.name
            p[Keys.TIMER_VOLUME] = settings.timerVolume.name
            p[Keys.CHECK_SET_VOLUME] = settings.checkSetVolume.name
            p[Keys.LIVE_PR_VOLUME] = settings.livePrVolume.name
            p[Keys.HAS_SEEN_INTRO] = settings.hasSeenIntro
        }
        CalendarWidgetUpdater.refreshAll(context)
    }

    suspend fun updateProfile(name: String, photoUri: String?) {
        context.dataStore.edit { p ->
            p[Keys.PROFILE_NAME] = name.trim().ifBlank { "Athlete" }
            p[Keys.PROFILE_PHOTO] = photoUri ?: ""
        }
    }

    suspend fun completeOnboarding(
        name: String,
        photoUri: String?,
        weightUnit: WeightUnit,
        distanceUnit: DistanceUnit,
        measurementUnit: MeasurementUnit,
        firstDayOfWeek: DayOfWeek
    ) {
        context.dataStore.edit { p ->
            p[Keys.PROFILE_NAME] = name.trim().ifBlank { "Athlete" }
            p[Keys.PROFILE_PHOTO] = photoUri ?: ""
            p[Keys.WEIGHT_UNIT] = weightUnit.name
            p[Keys.DISTANCE_UNIT] = distanceUnit.name
            p[Keys.MEASUREMENT_UNIT] = measurementUnit.name
            p[Keys.FIRST_DAY_OF_WEEK] = firstDayOfWeek.name
            p[Keys.HAS_SEEN_INTRO] = true
        }
        CalendarWidgetUpdater.refreshAll(context)
    }

    suspend fun setWeightUnit(unit: WeightUnit) {
        context.dataStore.edit { it[Keys.WEIGHT_UNIT] = unit.name }
    }

    suspend fun setDistanceUnit(unit: DistanceUnit) {
        context.dataStore.edit { it[Keys.DISTANCE_UNIT] = unit.name }
    }

    suspend fun setMeasurementUnit(unit: MeasurementUnit) {
        context.dataStore.edit { it[Keys.MEASUREMENT_UNIT] = unit.name }
    }

    suspend fun setFirstDayOfWeek(day: DayOfWeek) {
        context.dataStore.edit { it[Keys.FIRST_DAY_OF_WEEK] = day.name }
        CalendarWidgetUpdater.refreshAll(context)
    }

    suspend fun setAppTheme(theme: AppTheme) {
        context.dataStore.edit { it[Keys.APP_THEME] = theme.name }
    }

    suspend fun setDefaultRestTimer(seconds: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_REST_TIMER] = seconds }
    }

    suspend fun setPreviousWorkoutMode(mode: PreviousWorkoutMode) {
        context.dataStore.edit { it[Keys.PREVIOUS_WORKOUT_MODE] = mode.name }
    }

    suspend fun setKeepAwake(enabled: Boolean) {
        context.dataStore.edit { it[Keys.KEEP_AWAKE] = enabled }
    }

    suspend fun setPlateCalculator(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PLATE_CALCULATOR] = enabled }
    }

    suspend fun setRpeTracking(enabled: Boolean) {
        context.dataStore.edit { it[Keys.RPE_TRACKING] = enabled }
    }

    suspend fun setInlineTimer(enabled: Boolean) {
        context.dataStore.edit { it[Keys.INLINE_TIMER] = enabled }
    }

    suspend fun setLivePrNotification(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LIVE_PR_NOTIFICATION] = enabled }
    }

    suspend fun setRestTimerNotification(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REST_TIMER_NOTIFICATION] = enabled }
    }

    suspend fun setSoundsMuted(muted: Boolean) {
        context.dataStore.edit { it[Keys.SOUNDS_MUTED] = muted }
    }

    suspend fun setTimerSound(sound: TimerSound) {
        context.dataStore.edit { it[Keys.TIMER_SOUND] = sound.name }
    }

    suspend fun setTimerVolume(volume: SoundVolume) {
        context.dataStore.edit { it[Keys.TIMER_VOLUME] = volume.name }
    }

    suspend fun setCheckSetVolume(volume: SoundVolume) {
        context.dataStore.edit { it[Keys.CHECK_SET_VOLUME] = volume.name }
    }

    suspend fun setLivePrVolume(volume: SoundVolume) {
        context.dataStore.edit { it[Keys.LIVE_PR_VOLUME] = volume.name }
    }

    suspend fun setHasSeenIntro(seen: Boolean) {
        context.dataStore.edit { it[Keys.HAS_SEEN_INTRO] = seen }
    }
}
