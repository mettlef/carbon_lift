package com.carbonlift.app.ui.screens.profile

import android.app.LocaleManager
import android.os.Build
import android.os.LocaleList
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonlift.app.R
import com.carbonlift.app.data.model.AppTheme
import com.carbonlift.app.data.model.DistanceUnit
import com.carbonlift.app.data.model.MeasurementUnit
import com.carbonlift.app.data.model.PreviousWorkoutMode
import com.carbonlift.app.data.model.SoundVolume
import com.carbonlift.app.data.model.TimerSound
import com.carbonlift.app.data.model.UnitFormatter
import com.carbonlift.app.data.model.UserPreferences
import com.carbonlift.app.data.model.WeightUnit
import com.carbonlift.app.ui.components.RestTimerPickerSheet
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors
import com.carbonlift.app.ui.util.SoundFeedbackHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

/**
 * Settings Screen (Page 51 filtered strictly to local/non-social/non-pro options).
 */
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onBack: () -> Unit,
    onOpenEditProfile: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenWorkoutsSettings: () -> Unit,
    onOpenUnits: () -> Unit,
    onSelectTheme: (AppTheme) -> Unit,
    onOpenExportImport: () -> Unit,
    onOpenGuideGettingStarted: () -> Unit,
    onOpenGuideRoutineHelp: () -> Unit,
    onReplayIntro: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    var showThemeDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        SettingsTopBar(stringResource(R.string.settings), onBack)

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item { SettingsSectionHeader(stringResource(R.string.account)) }
            item { SettingsNavRow(Icons.Outlined.Person, stringResource(R.string.profile), onClick = onOpenEditProfile) }
            item { SettingsNavRow(Icons.Outlined.Notifications, stringResource(R.string.notifications), onClick = onOpenNotifications) }

            item { SettingsSectionHeader(stringResource(R.string.preferences)) }
            item { SettingsNavRow(Icons.Outlined.FitnessCenter, stringResource(R.string.workouts), onClick = onOpenWorkoutsSettings) }
            item { SettingsNavRow(Icons.Outlined.Straighten, stringResource(R.string.units), onClick = onOpenUnits) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item { LanguageSetting() }
            }
            item {
                SettingsNavRow(
                    icon = Icons.Outlined.DarkMode,
                    title = stringResource(R.string.theme),
                    trailingValue = stringResource(preferences.appTheme.labelRes),
                    onClick = { showThemeDialog = true }
                )
            }
            item { SettingsNavRow(Icons.Outlined.UploadFile, stringResource(R.string.export_import_data), onClick = onOpenExportImport) }

            item { SettingsSectionHeader(stringResource(R.string.guides)) }
            item { SettingsNavRow(Icons.Outlined.Info, stringResource(R.string.getting_started_guide), onClick = onOpenGuideGettingStarted) }
            item { SettingsNavRow(Icons.AutoMirrored.Outlined.Assignment, stringResource(R.string.routine_help), onClick = onOpenGuideRoutineHelp) }

            item { SettingsSectionHeader(stringResource(R.string.help)) }
            item { SettingsNavRow(Icons.Outlined.Info, stringResource(R.string.welcome_intro), onClick = onReplayIntro) }
            item { SettingsNavRow(Icons.AutoMirrored.Outlined.HelpOutline, stringResource(R.string.about), onClick = { showAboutDialog = true }) }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            containerColor = colors.sheetSurface,
            title = { Text(stringResource(R.string.theme), color = colors.textPrimary) },
            text = {
                Column {
                    AppTheme.entries.forEach { t ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectTheme(t); showThemeDialog = false }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(t.labelRes), color = colors.textPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
                            if (preferences.appTheme == t) {
                                Icon(Icons.Default.Check, null, tint = colors.primaryBlue)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text(stringResource(R.string.close), color = colors.primaryBlue)
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = colors.sheetSurface,
            title = { Text("CarbonLift", color = colors.textPrimary) },
            text = {
                Text(
                    stringResource(R.string.about_description),
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("OK", color = colors.primaryBlue)
                }
            }
        )
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun LanguageSetting() {
    val manager = LocalContext.current.getSystemService(LocaleManager::class.java) ?: return
    val locales = manager.applicationLocales
    val current = if (locales.isEmpty) "" else locales[0].language
    val options = listOf(
        "" to stringResource(R.string.system_default),
        "de" to "Deutsch",
        "en" to "English"
    )
    val colors = LocalCarbonLiftColors.current
    var showPicker by remember { mutableStateOf(false) }
    SettingsNavRow(
        icon = Icons.Outlined.Language,
        title = stringResource(R.string.language),
        trailingValue = options.firstOrNull { it.first == current }?.second,
        onClick = { showPicker = true }
    )
    if (showPicker) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            containerColor = colors.sheetSurface,
            title = { Text(stringResource(R.string.language), color = colors.textPrimary) },
            text = {
                Column {
                    options.forEach { (tag, label) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                showPicker = false
                                manager.applicationLocales = LocaleList.forLanguageTags(tag)
                            }.padding(vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, color = colors.textPrimary, modifier = Modifier.weight(1f))
                            if (tag == current) Icon(Icons.Default.Check, null, tint = colors.primaryBlue)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text(stringResource(R.string.close), color = colors.primaryBlue)
                }
            }
        )
    }
}

/**
 * Push Notifications settings (Page 45 trimmed to Rest Timer notification only).
 */
@Composable
fun NotificationsSettingsScreen(
    preferences: UserPreferences,
    onBack: () -> Unit,
    onToggleRestTimerNotification: (Boolean) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        SettingsTopBar(stringResource(R.string.notifications), onBack)
        SettingsSectionHeader(stringResource(R.string.general))
        SettingsToggleRow(
            title = stringResource(R.string.rest_timer),
            subtitle = stringResource(R.string.notify_when_your_rest_timer_finishes),
            checked = preferences.restTimerNotificationEnabled,
            onCheckedChange = onToggleRestTimerNotification
        )
    }
}

/**
 * Workout Settings (Page 46 trimmed of Wearable Sensor, Warm-up Calculator PRO, Smart Superset Scrolling).
 */
@Composable
fun WorkoutSettingsScreen(
    preferences: UserPreferences,
    onBack: () -> Unit,
    onOpenSounds: () -> Unit,
    onOpenFirstWeekday: () -> Unit,
    onSetDefaultRestTimer: (Int) -> Unit,
    onSetPreviousWorkoutMode: (PreviousWorkoutMode) -> Unit,
    onSetKeepAwake: (Boolean) -> Unit,
    onSetPlateCalculator: (Boolean) -> Unit,
    onSetRpeTracking: (Boolean) -> Unit,
    onSetInlineTimer: (Boolean) -> Unit,
    onSetLivePr: (Boolean) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    var showRestSheet by remember { mutableStateOf(false) }
    var showPrevModeDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        SettingsTopBar(stringResource(R.string.workout_settings), onBack)
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                SettingsPlainNavRow(stringResource(R.string.sounds), onClick = onOpenSounds)
                SettingsPlainNavRow(
                    title = stringResource(R.string.default_rest_timer),
                    trailing = if (preferences.defaultRestTimerSeconds <= 0) stringResource(R.string.off)
                    else UnitFormatter.formatDurationShort(preferences.defaultRestTimerSeconds),
                    onClick = { showRestSheet = true }
                )
                SettingsPlainNavRow(
                    title = stringResource(R.string.first_day_of_the_week),
                    trailing = preferences.firstDayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault()),
                    onClick = onOpenFirstWeekday
                )
                SettingsPlainNavRow(
                    title = stringResource(R.string.previous_workout_values),
                    trailing = if (preferences.previousWorkoutMode == PreviousWorkoutMode.ANY_WORKOUT) stringResource(R.string.action_default) else stringResource(R.string.same_routine),
                    onClick = { showPrevModeDialog = true }
                )
            }
            item {
                SettingsToggleRow(
                    title = stringResource(R.string.keep_awake_during_workout),
                    subtitle = stringResource(R.string.keep_awake_hint),
                    checked = preferences.keepAwakeDuringWorkout,
                    onCheckedChange = onSetKeepAwake
                )
                SettingsToggleRow(
                    title = stringResource(R.string.plate_calculator),
                    subtitle = stringResource(R.string.plate_calculator_hint),
                    checked = preferences.plateCalculatorEnabled,
                    onCheckedChange = onSetPlateCalculator
                )
                SettingsToggleRow(
                    title = stringResource(R.string.rpe_tracking),
                    subtitle = stringResource(R.string.rpe_hint),
                    checked = preferences.rpeTrackingEnabled,
                    onCheckedChange = onSetRpeTracking
                )
                SettingsToggleRow(
                    title = stringResource(R.string.inline_timer),
                    subtitle = stringResource(R.string.inline_timer_hint),
                    checked = preferences.inlineTimerEnabled,
                    onCheckedChange = onSetInlineTimer
                )
                SettingsToggleRow(
                    title = stringResource(R.string.live_personal_record_notification),
                    subtitle = stringResource(R.string.live_pr_hint),
                    checked = preferences.livePrNotificationEnabled,
                    onCheckedChange = onSetLivePr
                )
            }
        }
    }

    if (showRestSheet) {
        RestTimerPickerSheet(
            currentSeconds = preferences.defaultRestTimerSeconds,
            onSelectSeconds = onSetDefaultRestTimer,
            onDismiss = { showRestSheet = false }
        )
    }

    if (showPrevModeDialog) {
        AlertDialog(
            onDismissRequest = { showPrevModeDialog = false },
            containerColor = colors.sheetSurface,
            title = { Text(stringResource(R.string.previous_workout_values), color = colors.textPrimary) },
            text = {
                Column {
                    PreviousWorkoutMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSetPreviousWorkoutMode(mode); showPrevModeDialog = false }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(mode.labelRes), color = colors.textPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
                            if (preferences.previousWorkoutMode == mode) {
                                Icon(Icons.Default.Check, null, tint = colors.primaryBlue)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrevModeDialog = false }) {
                    Text(stringResource(R.string.close), color = colors.primaryBlue)
                }
            }
        )
    }
}

/**
 * Sounds Settings matching Page 40.
 */
@Composable
fun SoundsSettingsScreen(
    preferences: UserPreferences,
    onBack: () -> Unit,
    onSetSoundsMuted: (Boolean) -> Unit,
    onSetTimerSound: (TimerSound) -> Unit,
    onSetTimerVolume: (SoundVolume) -> Unit,
    onSetCheckSetVolume: (SoundVolume) -> Unit,
    onSetLivePrVolume: (SoundVolume) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    var pickerMode by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        SettingsTopBar(stringResource(R.string.sounds), onBack)
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            SettingsToggleRow(
                title = stringResource(R.string.mute_all_sounds),
                subtitle = stringResource(R.string.mute_all_sounds_description),
                checked = preferences.soundsMuted,
                onCheckedChange = onSetSoundsMuted
            )
            Text(stringResource(R.string.sound_type), color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(16.dp))
            SettingsPlainNavRow(stringResource(R.string.timer_sound), stringResource(preferences.timerSound.labelRes)) { pickerMode = "sound" }

            Spacer(Modifier.height(14.dp))
            Text(stringResource(R.string.sounds_volume), color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(16.dp))
            SettingsPlainNavRow(stringResource(R.string.timer_volume), stringResource(preferences.timerVolume.labelRes)) { pickerMode = "timerVol" }
            SettingsPlainNavRow(stringResource(R.string.check_set), stringResource(preferences.checkSetVolume.labelRes)) { pickerMode = "checkVol" }
            SettingsPlainNavRow(stringResource(R.string.live_personal_record_volume), stringResource(preferences.livePrVolume.labelRes)) { pickerMode = "prVol" }
        }
    }

    pickerMode?.let { mode ->
        AlertDialog(
            onDismissRequest = { pickerMode = null },
            containerColor = colors.sheetSurface,
            title = {
                Text(
                    when (mode) {
                        "sound" -> stringResource(R.string.timer_sound)
                        "timerVol" -> stringResource(R.string.timer_volume)
                        "checkVol" -> stringResource(R.string.check_set_volume)
                        else -> stringResource(R.string.live_pr_volume)
                    },
                    color = colors.textPrimary
                )
            },
            text = {
                Column {
                    if (mode == "sound") {
                        TimerSound.entries.forEach { s ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSetTimerSound(s)
                                        SoundFeedbackHelper.playTimerSound(s, preferences.playbackVolume(preferences.timerVolume))
                                        pickerMode = null
                                    }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(s.labelRes), color = colors.textPrimary, modifier = Modifier.weight(1f))
                                if (preferences.timerSound == s) Icon(Icons.Default.Check, null, tint = colors.primaryBlue)
                            }
                        }
                    } else {
                        val current = when (mode) {
                            "timerVol" -> preferences.timerVolume
                            "checkVol" -> preferences.checkSetVolume
                            else -> preferences.livePrVolume
                        }
                        SoundVolume.entries.forEach { v ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val preview = preferences.playbackVolume(v)
                                        when (mode) {
                                            "timerVol" -> {
                                                onSetTimerVolume(v)
                                                SoundFeedbackHelper.playTimerSound(preferences.timerSound, preview)
                                            }
                                            "checkVol" -> {
                                                onSetCheckSetVolume(v)
                                                SoundFeedbackHelper.playSetSound(preview)
                                            }
                                            else -> {
                                                onSetLivePrVolume(v)
                                                SoundFeedbackHelper.playPrSound(preview)
                                            }
                                        }
                                        pickerMode = null
                                    }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(v.labelRes), color = colors.textPrimary, modifier = Modifier.weight(1f))
                                if (current == v) Icon(Icons.Default.Check, null, tint = colors.primaryBlue)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickerMode = null }) {
                    Text(stringResource(R.string.close), color = colors.primaryBlue)
                }
            }
        )
    }
}

/**
 * Select Units matching Page 47.
 */
@Composable
fun UnitsSettingsScreen(
    preferences: UserPreferences,
    onBack: () -> Unit,
    onSetWeightUnit: (WeightUnit) -> Unit,
    onSetDistanceUnit: (DistanceUnit) -> Unit,
    onSetMeasurementUnit: (MeasurementUnit) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        SettingsTopBar(stringResource(R.string.select_units), onBack)
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            SegmentedUnitPicker(
                title = stringResource(R.string.weight),
                options = WeightUnit.entries.map { it to it.label },
                selected = preferences.weightUnit,
                onSelect = onSetWeightUnit
            )
            SegmentedUnitPicker(
                title = stringResource(R.string.distance),
                options = DistanceUnit.entries.map { it to stringResource(it.fullLabelRes) },
                selected = preferences.distanceUnit,
                onSelect = onSetDistanceUnit
            )
            SegmentedUnitPicker(
                title = stringResource(R.string.body_measurements),
                options = MeasurementUnit.entries.map { it to it.label },
                selected = preferences.measurementUnit,
                onSelect = onSetMeasurementUnit
            )
        }
    }
}

@Composable
private fun <T> SegmentedUnitPicker(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    Column {
        Text(title, color = colors.textSecondary, fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, colors.divider, RoundedCornerShape(10.dp))
        ) {
            options.forEach { (value, label) ->
                val isSel = value == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSel) colors.primaryBlue else Color.Transparent)
                        .clickable { onSelect(value) }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (isSel) Color.White else colors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

/**
 * First Weekday picker matching Page 30.
 */
@Composable
fun FirstWeekdayScreen(
    selectedDay: DayOfWeek,
    onBack: () -> Unit,
    onSelectDay: (DayOfWeek) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    val days = listOf(
        DayOfWeek.SUNDAY,
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
        DayOfWeek.SATURDAY
    )

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        SettingsTopBar(stringResource(R.string.first_weekday), onBack)
        Column(modifier = Modifier.padding(16.dp)) {
            Text(stringResource(R.string.calendar_week_starts_on), color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.first_weekday_hint),
                color = colors.textSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(16.dp))
            days.forEach { d ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectDay(d) }
                        .padding(vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = d.getDisplayName(TextStyle.FULL, Locale.getDefault()),
                        color = colors.textPrimary,
                        fontSize = 16.sp,
                        modifier = Modifier.weight(1f)
                    )
                    if (selectedDay == d) {
                        Icon(Icons.Default.Check, null, tint = colors.primaryBlue)
                    }
                }
                HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
            }
        }
    }
}

/**
 * Export & Import Data (supports CarbonLift backups and Hevy CSV workout exports).
 */
@Composable
fun ExportImportScreen(
    onBack: () -> Unit,
    onExportCsv: suspend () -> String,
    onExportBackup: suspend (OutputStream) -> String,
    onImportData: suspend (InputStream) -> String
) {
    val colors = LocalCarbonLiftColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isBusy = true
                statusMessage = null
                runCatching {
                    withContext(Dispatchers.IO) {
                        val data = onExportCsv()
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(data.toByteArray(Charsets.UTF_8))
                        } ?: throw java.io.IOException()
                    }
                }.onSuccess {
                    isError = false
                    statusMessage = context.getString(R.string.workouts_exported_in_hevy_csv_format)
                }.onFailure {
                    isError = true
                    statusMessage = context.getString(R.string.export_failed, context.getString(R.string.file_write_error))
                }
                isBusy = false
            }
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isBusy = true
                statusMessage = null
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { onExportBackup(it) }
                            ?: throw java.io.IOException()
                    }
                }.onSuccess {
                    isError = false
                    statusMessage = it
                }.onFailure {
                    isError = true
                    statusMessage = context.getString(R.string.export_failed, context.getString(R.string.file_write_error))
                }
                isBusy = false
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isBusy = true
                statusMessage = null
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { onImportData(it) }
                            ?: error(context.getString(R.string.empty_file))
                    }
                }.onSuccess { message ->
                    isError = false
                    statusMessage = message
                }.onFailure {
                    isError = true
                    val detail = when (it) {
                        is java.io.IOException, is SecurityException -> context.getString(R.string.file_read_error)
                        is kotlinx.serialization.SerializationException -> context.getString(R.string.invalid_file)
                        else -> it.localizedMessage ?: context.getString(R.string.invalid_file)
                    }
                    statusMessage = context.getString(R.string.import_failed, detail)
                }
                isBusy = false
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background).verticalScroll(rememberScrollState())) {
        SettingsTopBar(stringResource(R.string.export_import_data), onBack)
        SettingsNavRow(
            icon = Icons.Outlined.UploadFile,
            title = stringResource(R.string.export_workouts_csv_hevy_format),
            onClick = {
                if (!isBusy) {
                    exportCsvLauncher.launch("carbonlift_workouts_${System.currentTimeMillis()}.csv")
                }
            }
        )
        SettingsNavRow(
            icon = Icons.Outlined.UploadFile,
            title = stringResource(R.string.export_full_backup),
            onClick = {
                if (!isBusy) {
                    exportBackupLauncher.launch("carbonlift_backup_${System.currentTimeMillis()}.zip")
                }
            }
        )
        SettingsNavRow(
            icon = Icons.Outlined.Download,
            title = stringResource(R.string.import_data),
            onClick = {
                if (!isBusy) {
                    importLauncher.launch(arrayOf("*/*"))
                }
            }
        )
        Text(
            text = stringResource(R.string.export_import_hint),
            color = colors.textSecondary,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
        if (isBusy) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = colors.primaryBlue,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.processing), color = colors.textSecondary, fontSize = 14.sp)
            }
        }
        statusMessage?.let { msg ->
            Text(
                text = msg,
                color = if (isError) colors.destructiveRed else colors.primaryBlue,
                fontSize = 14.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

/**
 * Offline Guides matching Pages 49-50.
 */
@Composable
fun GuideScreen(
    isRoutineHelp: Boolean,
    onBack: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    val title = if (isRoutineHelp) stringResource(R.string.routine_help) else stringResource(R.string.how_to_get_started)
    val sections = if (isRoutineHelp) {
        listOf(
            stringResource(R.string.reusable_plans) to stringResource(R.string.guide_reusable_plans),
            stringResource(R.string.target_sets_weights) to stringResource(R.string.guide_targets),
            stringResource(R.string.routine_notes) to stringResource(R.string.guide_routine_notes),
            stringResource(R.string.automatic_rest_timers) to stringResource(R.string.guide_rest_timers)
        )
    } else {
        listOf(
            stringResource(R.string.getting_started) to stringResource(R.string.guide_start),
            stringResource(R.string.track_every_exercise_type) to stringResource(R.string.guide_exercise_types),
            stringResource(R.string.review_your_progress) to stringResource(R.string.guide_progress)
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        SettingsTopBar(title, onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(sections.size) { idx ->
                val (heading, body) = sections[idx]
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .padding(16.dp)
                ) {
                    Text(heading, color = colors.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(body, color = colors.textSecondary, fontSize = 14.sp, lineHeight = 20.sp)
                }
            }
        }
    }
}

@Composable
private fun SettingsTopBar(title: String, onBack: () -> Unit) {
    val colors = LocalCarbonLiftColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.navigate_back), tint = colors.textPrimary)
        }
        Text(title, color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    }
    HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
}

@Composable
private fun SettingsSectionHeader(title: String) {
    val colors = LocalCarbonLiftColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(title, color = colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    trailingValue: String? = null,
    onClick: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    Column(modifier = Modifier.fillMaxWidth().background(colors.surface).clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = colors.textSecondary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Text(title, color = colors.textPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
            if (trailingValue != null) {
                Text(trailingValue, color = colors.textSecondary, fontSize = 14.sp)
                Spacer(Modifier.width(6.dp))
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.textSecondary)
        }
        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
    }
}

@Composable
private fun SettingsPlainNavRow(
    title: String,
    trailing: String? = null,
    onClick: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    Column(modifier = Modifier.fillMaxWidth().background(colors.surface).clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, color = colors.textPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
            if (trailing != null) {
                Text(trailing, color = colors.textSecondary, fontSize = 14.sp)
                Spacer(Modifier.width(6.dp))
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.textSecondary)
        }
        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    Column(modifier = Modifier.fillMaxWidth().background(colors.surface)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onCheckedChange(!checked) }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                Text(subtitle, color = colors.textSecondary, fontSize = 13.sp, lineHeight = 18.sp)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = colors.primaryBlue,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = colors.surfaceElevated
                )
            )
        }
        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
    }
}
