package com.carbonlift.app.ui.screens.workout

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonlift.app.R
import com.carbonlift.app.data.model.ActiveExerciseUiState
import com.carbonlift.app.data.model.ActiveSetUiState
import com.carbonlift.app.data.model.ActiveWorkoutSession
import com.carbonlift.app.data.model.Equipment
import com.carbonlift.app.data.model.ExerciseType
import com.carbonlift.app.data.model.PrBannerNotification
import com.carbonlift.app.data.model.PrRecordDetail
import com.carbonlift.app.data.model.SetType
import com.carbonlift.app.data.model.UnitFormatter
import com.carbonlift.app.data.model.UserPreferences
import com.carbonlift.app.data.model.localizedName
import com.carbonlift.app.data.model.toInputDoubleOrNull
import com.carbonlift.app.ui.volumeKg
import com.carbonlift.app.ui.components.CompactNumericCell
import com.carbonlift.app.ui.components.DurationPickerSheet
import com.carbonlift.app.ui.components.BodyWeightVolumeHint
import com.carbonlift.app.ui.components.ExerciseAvatar
import com.carbonlift.app.ui.components.ExerciseOptionsSheet
import com.carbonlift.app.ui.components.weightColumnLabel
import com.carbonlift.app.ui.components.NewRecordBottomSheet
import com.carbonlift.app.ui.components.PlateCalculatorDialog
import com.carbonlift.app.ui.components.RestTimerPickerSheet
import com.carbonlift.app.ui.components.SetEditorList
import com.carbonlift.app.ui.components.SetTypeBadge
import com.carbonlift.app.ui.components.SetTypeSelectorSheet
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors

@Composable
internal fun WorkoutEditorScreen(
    session: ActiveWorkoutSession,
    preferences: UserPreferences,
    restTimerTargetSeconds: Int,
    restTimerRemainingSeconds: Int,
    isRestTimerRunning: Boolean,
    prBanner: PrBannerNotification?,
    onDismissPrBanner: () -> Unit,
    onClose: () -> Unit,
    onUpdateMetadata: UpdateWorkoutMetadata,
    onOpenClock: () -> Unit,
    onSubmit: () -> Unit,
    onCompleteAllSetsAndSubmit: () -> Unit,
    onDeleteUnfinishedSetsAndSubmit: () -> Unit,
    onOpenWorkoutSettings: () -> Unit,
    onDiscardWorkout: () -> Unit,
    onAddExerciseClick: () -> Unit,
    onSetWeightPerSide: (Long, Boolean) -> Unit,
    onReplaceExerciseClick: (exerciseLocalId: String) -> Unit,
    onRemoveExercise: (exerciseLocalId: String) -> Unit,
    onReorderClick: () -> Unit,
    onOpenExerciseSummary: (Long) -> Unit,
    onUpdateRestTimer: (exerciseLocalId: String, seconds: Int) -> Unit,
    onToggleNote: (exerciseLocalId: String) -> Unit,
    onUpdateWorkoutNote: (exerciseLocalId: String, note: String) -> Unit,
    onAddSet: (exerciseLocalId: String) -> Unit,
    onUpdateSet: (exerciseLocalId: String, setLocalId: String, (ActiveSetUiState) -> ActiveSetUiState) -> Unit,
    onRemoveSet: (exerciseLocalId: String, setLocalId: String) -> Unit,
    onToggleSetCompleted: (exerciseLocalId: String, setLocalId: String) -> Unit,
    onToggleInlineTimer: (exerciseLocalId: String, setLocalId: String) -> Unit,
    onAdjustRestTimer: (Int) -> Unit,
    onSkipRestTimer: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    val context = LocalContext.current

    val editing = session.editingWorkoutId != null
    if (!editing) DisposableEffect(preferences.keepAwakeDuringWorkout) {
        val window = (context as? Activity)?.window
        if (preferences.keepAwakeDuringWorkout) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    var showDiscardConfirm by remember { mutableStateOf(false) }
    var showUnfinishedSetsDialog by remember { mutableStateOf(false) }
    var activeExerciseMenuId by remember { mutableStateOf<String?>(null) }
    var activeSetTypeTarget by remember { mutableStateOf<Pair<String, ActiveSetUiState>?>(null) }
    var activePrSheet by remember { mutableStateOf<Pair<String, List<PrRecordDetail>>?>(null) }
    var activeRestPicker by remember { mutableStateOf<ActiveExerciseUiState?>(null) }
    var activeDurationTarget by remember { mutableStateOf<Pair<String, ActiveSetUiState>?>(null) }
    var plateCalcWeight by remember { mutableStateOf<Double?>(null) }

    val completedSetsCount = session.exercises.sumOf { ex -> ex.sets.count { it.isCompleted } }
    val unfinishedSetsCount = session.exercises.sumOf { ex -> ex.sets.count { !it.isCompleted } }
    val submit = {
        if (unfinishedSetsCount > 0) showUnfinishedSetsDialog = true else onSubmit()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (editing) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onClose) {
                        Text(stringResource(R.string.cancel), color = colors.primaryBlue)
                    }
                    Text(stringResource(R.string.edit), color = colors.textPrimary, fontSize = 16.sp)
                    Button(
                        onClick = submit,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(stringResource(R.string.save), color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
                HorizontalDivider(color = colors.primaryBlue)
            } else {
                // Top App Bar (Screenshots 1 & 2)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = stringResource(R.string.minimize), tint = colors.textPrimary)
                    }
                    Text(
                        text = stringResource(R.string.log_workout),
                        color = colors.textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onOpenClock) {
                        Icon(
                            imageVector = Icons.Outlined.Alarm,
                            contentDescription = stringResource(R.string.clock),
                            tint = if (isRestTimerRunning) colors.primaryBlue else colors.textPrimary
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Button(
                        onClick = submit,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text(stringResource(R.string.finish), color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                }

                // Live metrics header strip (Screenshots 1 & 2)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.duration), color = colors.textSecondary, fontSize = 12.sp)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = UnitFormatter.formatDurationShort(session.elapsedSeconds),
                            color = colors.primaryBlue,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.volume), color = colors.textSecondary, fontSize = 12.sp)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = UnitFormatter.formatVolume(session.volumeKg(preferences), preferences.weightUnit),
                            color = colors.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Column(modifier = Modifier.weight(0.75f)) {
                        Text(stringResource(R.string.sets), color = colors.textSecondary, fontSize = 12.sp)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = completedSetsCount.toString(),
                            color = colors.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    WorkoutMuscleButton(session.exercises)
                }
                HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
            }

            Column(modifier = Modifier.weight(1f)) {
                if (!editing && session.exercises.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 64.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.FitnessCenter,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(46.dp)
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(stringResource(R.string.get_started_action), color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(stringResource(R.string.add_an_exercise_to_start_your_workout), color = colors.textSecondary, fontSize = 14.sp)
                        Spacer(Modifier.height(24.dp))
                        Button(
                            onClick = onAddExerciseClick,
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue)
                        ) {
                            Icon(Icons.Default.Add, null, tint = Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.add_exercise), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = onOpenWorkoutSettings,
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceElevated)
                            ) {
                                Text(stringResource(R.string.settings), color = colors.textPrimary, fontSize = 15.sp)
                            }
                            Button(
                                onClick = { showDiscardConfirm = true },
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceElevated)
                            ) {
                                Text(stringResource(R.string.discard_workout_action), color = colors.destructiveRed, fontSize = 15.sp)
                            }
                        }
                    }
                } else {
                    SetEditorList(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 28.dp)
                    ) {
                        if (editing) {
                            item {
                                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                    WorkoutMetadataFields(session, preferences, onUpdateMetadata)
                                }
                            }
                        }
                        items(session.exercises, key = { it.localId }) { exState ->
                            ActiveExerciseBlock(
                                state = exState,
                                bodyWeightKg = session.bodyWeightKg,
                                preferences = preferences,
                                onOpenSummary = { onOpenExerciseSummary(exState.exercise.id) },
                                onMoreClick = { activeExerciseMenuId = exState.localId },
                                onRestClick = { activeRestPicker = exState },
                                onNoteToggle = { onToggleNote(exState.localId) },
                                onWorkoutNoteChange = { onUpdateWorkoutNote(exState.localId, it) },
                                onPlateCalcClick = { wt -> plateCalcWeight = wt },
                                onSetBadgeClick = { s ->
                                    if (s.prBadges.isNotEmpty()) {
                                        val details = s.prDetails.ifEmpty {
                                            s.prBadges.map { PrRecordDetail(it, s.weightInput.ifBlank { "-" }) }
                                        }
                                        activePrSheet = exState.exercise.localizedName to details
                                    } else {
                                        activeSetTypeTarget = exState.localId to s
                                    }
                                },
                                onUpdateSet = { sId, transform -> onUpdateSet(exState.localId, sId, transform) },
                                onDurationClick = { s -> activeDurationTarget = exState.localId to s },
                                onToggleInlineTimer = if (editing) null else { s -> onToggleInlineTimer(exState.localId, s.localId) },
                                onToggleSetCompleted = { s -> onToggleSetCompleted(exState.localId, s.localId) },
                                onAddSet = { onAddSet(exState.localId) }
                            )
                        }

                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onAddExerciseClick,
                                    modifier = Modifier.fillMaxWidth().height(46.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue)
                                ) {
                                    Icon(Icons.Default.Add, null, tint = Color.White)
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.add_exercise), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                }
                                if (!editing) Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Button(
                                        onClick = onOpenWorkoutSettings,
                                        modifier = Modifier.weight(1f).height(44.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceElevated)
                                    ) {
                                        Text(stringResource(R.string.settings), color = colors.textPrimary, fontSize = 15.sp)
                                    }
                                    Button(
                                        onClick = { showDiscardConfirm = true },
                                        modifier = Modifier.weight(1f).height(44.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceElevated)
                                    ) {
                                        Text(stringResource(R.string.discard_workout_action), color = colors.destructiveRed, fontSize = 15.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Rest Timer bar matching Screenshot 1
                if (isRestTimerRunning) {
                    val progress = if (restTimerTargetSeconds > 0) {
                        (restTimerRemainingSeconds / restTimerTargetSeconds.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.sheetSurface)
                            .clickable(onClick = onOpenClock)
                    ) {
                        LinearProgressIndicator(
                            progress = { progress },
                            color = colors.primaryBlue,
                            trackColor = colors.divider,
                            modifier = Modifier.fillMaxWidth().height(2.5.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.surfaceElevated)
                                    .clickable { onAdjustRestTimer(-15) }
                                    .padding(horizontal = 16.dp, vertical = 9.dp)
                            ) {
                                Text("-15", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            }

                            Text(
                                text = UnitFormatter.formatClockMmSs(restTimerRemainingSeconds),
                                color = colors.textPrimary,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.surfaceElevated)
                                    .clickable { onAdjustRestTimer(15) }
                                    .padding(horizontal = 14.dp, vertical = 9.dp)
                            ) {
                                Text("+15", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Spacer(Modifier.width(10.dp))
                            Button(
                                onClick = onSkipRestTimer,
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                                modifier = Modifier.height(38.dp)
                            ) {
                                Text(stringResource(R.string.skip), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Top Floating New Record Banner Pill matching Screenshot 1 (replaces Android Toast/Snackbar)
        AnimatedVisibility(
            visible = prBanner != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 50.dp, start = 24.dp, end = 24.dp)
        ) {
            prBanner?.let { banner ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(12.dp, RoundedCornerShape(32.dp))
                        .clip(RoundedCornerShape(32.dp))
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.divider, RoundedCornerShape(32.dp))
                        .clickable {
                            onDismissPrBanner()
                            activePrSheet = banner.exercise.localizedName to banner.details
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ExerciseAvatar(exercise = banner.exercise, size = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = banner.exercise.localizedName,
                            color = colors.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = banner.headline,
                            color = colors.warmupAmber,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    // New Record Bottom Sheet matching Screenshot 2
    activePrSheet?.let { (exerciseName, details) ->
        NewRecordBottomSheet(
            exerciseName = exerciseName,
            details = details,
            onDismiss = { activePrSheet = null }
        )
    }

    session.exercises.firstOrNull { it.localId == activeExerciseMenuId }?.let { ex ->
        ExerciseOptionsSheet(
            exercise = ex.exercise,
            onSetWeightPerSide = onSetWeightPerSide,
            onReorder = onReorderClick,
            onReplace = { onReplaceExerciseClick(ex.localId) },
            onRemove = { onRemoveExercise(ex.localId) },
            onDismiss = { activeExerciseMenuId = null }
        )
    }

    activeSetTypeTarget?.let { (exId, set) ->
        SetTypeSelectorSheet(
            onSelectWarmup = {
                onUpdateSet(exId, set.localId) { it.copy(setType = SetType.WARMUP) }
            },
            onSelectNormal = {
                onUpdateSet(exId, set.localId) { it.copy(setType = SetType.NORMAL) }
            },
            onRemoveSet = {
                onRemoveSet(exId, set.localId)
            },
            onDismiss = { activeSetTypeTarget = null }
        )
    }

    activeRestPicker?.let { ex ->
        RestTimerPickerSheet(
            currentSeconds = ex.restTimerSeconds,
            onSelectSeconds = { sec -> onUpdateRestTimer(ex.localId, sec) },
            onDismiss = { activeRestPicker = null }
        )
    }

    activeDurationTarget?.let { (exId, set) ->
        DurationPickerSheet(
            title = stringResource(R.string.set_duration),
            initialSeconds = set.durationSecondsInput ?: 60,
            onConfirm = { sec ->
                onUpdateSet(exId, set.localId) { it.copy(durationSecondsInput = sec) }
            },
            onDismiss = { activeDurationTarget = null }
        )
    }

    plateCalcWeight?.let { targetWt ->
        PlateCalculatorDialog(
            targetWeight = targetWt,
            unit = preferences.weightUnit,
            onDismiss = { plateCalcWeight = null }
        )
    }

    if (showUnfinishedSetsDialog) {
        AlertDialog(
            onDismissRequest = { showUnfinishedSetsDialog = false },
            containerColor = colors.sheetSurface,
            title = {
                Text(
                    stringResource(R.string.unfinished_sets),
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = pluralStringResource(
                            if (editing) R.plurals.unfinished_edit_prompt else R.plurals.unfinished_prompt,
                            unfinishedSetsCount, unfinishedSetsCount
                        ),
                        color = colors.textSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            showUnfinishedSetsDialog = false
                            onCompleteAllSetsAndSubmit()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue)
                    ) {
                        Text(
                            stringResource(R.string.mark_all_completed),
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Button(
                        onClick = {
                            showUnfinishedSetsDialog = false
                            onDeleteUnfinishedSetsAndSubmit()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceElevated)
                    ) {
                        Text(
                            stringResource(R.string.delete_unfinished_sets),
                            color = colors.destructiveRed,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    TextButton(
                        onClick = { showUnfinishedSetsDialog = false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            stringResource(R.string.cancel),
                            color = colors.textSecondary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            confirmButton = {}
        )
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            containerColor = colors.sheetSurface,
            title = { Text(stringResource(R.string.discard_workout_question), color = colors.textPrimary) },
            text = { Text(stringResource(R.string.discard_workout_message), color = colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardConfirm = false
                    onDiscardWorkout()
                }) {
                    Text(stringResource(R.string.discard), color = colors.destructiveRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) {
                    Text(stringResource(R.string.cancel), color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun ActiveExerciseBlock(
    bodyWeightKg: Double?,
    state: ActiveExerciseUiState,
    preferences: UserPreferences,
    onOpenSummary: () -> Unit,
    onMoreClick: () -> Unit,
    onRestClick: () -> Unit,
    onNoteToggle: () -> Unit,
    onWorkoutNoteChange: (String) -> Unit,
    onPlateCalcClick: (Double) -> Unit,
    onSetBadgeClick: (ActiveSetUiState) -> Unit,
    onUpdateSet: (String, (ActiveSetUiState) -> ActiveSetUiState) -> Unit,
    onDurationClick: (ActiveSetUiState) -> Unit,
    onToggleInlineTimer: ((ActiveSetUiState) -> Unit)?,
    onToggleSetCompleted: (ActiveSetUiState) -> Unit,
    onAddSet: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    val focusManager = LocalFocusManager.current
    val type = state.exercise.exerciseType

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenSummary),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExerciseAvatar(exercise = state.exercise, size = 40.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = state.exercise.localizedName,
                    color = colors.primaryBlue,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (preferences.plateCalculatorEnabled && state.exercise.equipment == Equipment.BARBELL && type.hasWeight) {
                IconButton(onClick = {
                    val sampleWt = state.sets.firstOrNull()?.weightInput?.toInputDoubleOrNull()
                        ?: if (preferences.weightUnit == com.carbonlift.app.data.model.WeightUnit.KG) 60.0 else 135.0
                    onPlateCalcClick(sampleWt)
                }) {
                    Icon(Icons.Default.Calculate, contentDescription = stringResource(R.string.plate_calculator), tint = colors.textSecondary)
                }
            }
            IconButton(onClick = onMoreClick) {
                Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.exercise_options), tint = colors.textSecondary)
            }
        }

        // Rest Timer & Note chips
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.surfaceElevated)
                    .clickable(onClick = onRestClick)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Timer, null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (state.restTimerSeconds <= 0) stringResource(R.string.rest_off)
                    else stringResource(R.string.rest_value, UnitFormatter.formatDurationShort(state.restTimerSeconds)),
                    color = colors.textPrimary,
                    fontSize = 13.sp
                )
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.surfaceElevated)
                    .clickable(onClick = onNoteToggle)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Description, null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.note_label), color = colors.textPrimary, fontSize = 13.sp)
            }
        }

        BodyWeightVolumeHint(state.exercise, bodyWeightKg, preferences.weightUnit)

        // Dual Notes
        if (state.routineNote.isNotBlank() || state.showWorkoutNoteField || state.workoutNote.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.routineNote.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surface)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(stringResource(R.string.routine_note_label), color = colors.primaryBlue, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(2.dp))
                        Text(state.routineNote, color = colors.textSecondary, fontSize = 13.sp)
                    }
                }
                if (state.showWorkoutNoteField || state.workoutNote.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surfaceElevated)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(stringResource(R.string.workout_note), color = colors.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(2.dp))
                        BasicTextField(
                            value = state.workoutNote,
                            onValueChange = onWorkoutNoteChange,
                            textStyle = TextStyle(color = colors.textPrimary, fontSize = 13.sp),
                            cursorBrush = SolidColor(colors.primaryBlue),
                            decorationBox = { inner ->
                                if (state.workoutNote.isEmpty()) {
                                    Text(stringResource(R.string.add_note), color = colors.textTertiary, fontSize = 13.sp)
                                }
                                inner()
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // Column headers
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.set_header), color = colors.textTertiary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(38.dp), textAlign = TextAlign.Center)
            Text(stringResource(R.string.previous_header), color = colors.textTertiary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.1f), textAlign = TextAlign.Center)
            if (type.hasWeight) {
                Text(weightColumnLabel(state.exercise, preferences.weightUnit.label), color = colors.textTertiary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.9f), textAlign = TextAlign.Center)
            }
            if (type.hasReps) {
                Text(stringResource(R.string.reps_header), color = colors.textTertiary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.85f), textAlign = TextAlign.Center)
            }
            if (type.hasDistance) {
                Text(preferences.distanceUnit.shortLabel.uppercase(), color = colors.textTertiary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.9f), textAlign = TextAlign.Center)
            }
            if (type.hasDuration) {
                Text(stringResource(R.string.time_header), color = colors.textTertiary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.0f), textAlign = TextAlign.Center)
            }
            if (preferences.rpeTrackingEnabled) {
                Text("RPE", color = colors.textTertiary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.65f), textAlign = TextAlign.Center)
            }
            Box(modifier = Modifier.width(40.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Check, null, tint = colors.textTertiary, modifier = Modifier.size(16.dp))
            }
        }

        // Set rows
        var normalIdx = 0
        state.sets.forEach { set ->
            val displayNum = if (set.setType == SetType.WARMUP) 0 else { normalIdx++; normalIdx }
            val rowBg = if (set.isCompleted) colors.successGreen.copy(alpha = 0.16f) else Color.Transparent

            key(set.localId) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(rowBg)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(modifier = Modifier.width(38.dp), contentAlignment = Alignment.Center) {
                        SetTypeBadge(
                            setType = set.setType,
                            displayIndex = displayNum,
                            hasPr = set.prBadges.isNotEmpty(),
                            onClick = { onSetBadgeClick(set) }
                        )
                    }

                    Text(
                        text = set.previousText,
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1.1f)
                    )

                    if (type.hasWeight) {
                        CompactNumericCell(
                            value = set.weightInput,
                            placeholder = "-",
                            isCompleted = set.isCompleted,
                            onValueChange = { txt -> onUpdateSet(set.localId) { it.copy(weightInput = txt) } },
                            modifier = Modifier.weight(0.9f)
                        )
                    }

                    if (type.hasReps) {
                        CompactNumericCell(
                            value = set.repsInput,
                            placeholder = "-",
                            keyboardType = KeyboardType.Number,
                            isCompleted = set.isCompleted,
                            onValueChange = { txt -> onUpdateSet(set.localId) { it.copy(repsInput = txt) } },
                            modifier = Modifier.weight(0.85f)
                        )
                    }

                    if (type.hasDistance) {
                        CompactNumericCell(
                            value = set.distanceInput,
                            placeholder = "-",
                            isCompleted = set.isCompleted,
                            onValueChange = { txt -> onUpdateSet(set.localId) { it.copy(distanceInput = txt) } },
                            modifier = Modifier.weight(0.9f)
                        )
                    }

                    if (type.hasDuration) {
                        Row(
                            modifier = Modifier
                                .weight(1.0f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (set.isCompleted) Color.Transparent else colors.surfaceElevated)
                                .clickable { onDurationClick(set) }
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (onToggleInlineTimer != null && preferences.inlineTimerEnabled && !set.isCompleted) {
                                Icon(
                                    imageVector = if (set.isTimerRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = stringResource(R.string.inline_timer),
                                    tint = colors.primaryBlue,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { onToggleInlineTimer(set) }
                                )
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(
                                text = set.durationSecondsInput?.let { UnitFormatter.formatClockMmSs(it) } ?: "00:00",
                                color = if (set.durationSecondsInput != null) colors.textPrimary else colors.textTertiary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (preferences.rpeTrackingEnabled) {
                        CompactNumericCell(
                            value = set.rpeInput,
                            placeholder = "-",
                            isCompleted = set.isCompleted,
                            onValueChange = { txt -> onUpdateSet(set.localId) { it.copy(rpeInput = txt) } },
                            modifier = Modifier.weight(0.65f)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(width = 36.dp, height = 32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (set.isCompleted) colors.successGreen else colors.surfaceElevated)
                            .clickable {
                                focusManager.clearFocus()
                                onToggleSetCompleted(set)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = stringResource(R.string.complete_set),
                            tint = if (set.isCompleted) Color.White else colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.surfaceElevated)
                .clickable(onClick = onAddSet)
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(stringResource(R.string.add_set_button), color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
    }
}
