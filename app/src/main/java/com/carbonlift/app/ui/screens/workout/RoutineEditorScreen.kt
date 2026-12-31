package com.carbonlift.app.ui.screens.workout

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonlift.app.R
import com.carbonlift.app.data.model.SetType
import com.carbonlift.app.data.model.UnitFormatter
import com.carbonlift.app.data.model.UserPreferences
import com.carbonlift.app.data.model.localizedName
import com.carbonlift.app.ui.CarbonLiftViewModel.RoutineDraftState
import com.carbonlift.app.ui.CarbonLiftViewModel.RoutineExerciseDraft
import com.carbonlift.app.ui.CarbonLiftViewModel.RoutineSetDraft
import com.carbonlift.app.ui.components.CompactNumericCell
import com.carbonlift.app.ui.components.DurationPickerSheet
import com.carbonlift.app.ui.components.ExerciseAvatar
import com.carbonlift.app.ui.components.ExerciseOptionsSheet
import com.carbonlift.app.ui.components.weightColumnLabel
import com.carbonlift.app.ui.components.RestTimerPickerSheet
import com.carbonlift.app.ui.components.SetEditorList
import com.carbonlift.app.ui.components.SetTypeBadge
import com.carbonlift.app.ui.components.SetTypeSelectorSheet
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors

@Composable
fun RoutineEditorScreen(
    draft: RoutineDraftState?,
    preferences: UserPreferences,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    onUpdateDraft: ((RoutineDraftState) -> RoutineDraftState) -> Unit,
    onAddExercisesClick: () -> Unit,
    onSetWeightPerSide: (Long, Boolean) -> Unit,
    onReplaceExerciseClick: (exerciseLocalId: String) -> Unit,
    onReorderClick: () -> Unit,
    onOpenExercise: (Long) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    if (draft == null) return

    var activeExerciseOptionsId by remember { mutableStateOf<String?>(null) }
    var activeSetTypeTarget by remember { mutableStateOf<Pair<String, RoutineSetDraft>?>(null) }
    var activeRestPickerEx by remember { mutableStateOf<RoutineExerciseDraft?>(null) }
    var activeDurationTarget by remember { mutableStateOf<Pair<String, RoutineSetDraft>?>(null) }

    val canSave = draft.exercises.isNotEmpty() && draft.title.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Top Bar (Pages 9, 15)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onCancel) {
                Text(stringResource(R.string.cancel), color = colors.primaryBlue, fontSize = 15.sp)
            }
            Text(
                text = if (draft.routineId == 0L) stringResource(R.string.create_routine) else stringResource(R.string.edit_routine),
                color = colors.textPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = onSave,
                enabled = canSave,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryBlue,
                    disabledContainerColor = colors.primaryBlue.copy(alpha = 0.35f)
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(stringResource(R.string.save), color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)

        SetEditorList(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // Routine Title Input
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    BasicTextField(
                        value = draft.title,
                        onValueChange = { text -> onUpdateDraft { it.copy(title = text) } },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = colors.textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        cursorBrush = SolidColor(colors.primaryBlue),
                        decorationBox = { inner ->
                            if (draft.title.isEmpty()) {
                                Text(stringResource(R.string.routine_title), color = colors.textTertiary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                            }
                            inner()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                }
            }

            if (draft.exercises.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 56.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.FitnessCenter,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.empty_routine_hint),
                            color = colors.textSecondary,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(20.dp))
                        Button(
                            onClick = onAddExercisesClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue)
                        ) {
                            Icon(Icons.Default.Add, null, tint = Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.add_exercise_action), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                items(draft.exercises, key = { it.localId }) { exDraft ->
                    RoutineExerciseEditorBlock(
                        exDraft = exDraft,
                        preferences = preferences,
                        onOpenExercise = { onOpenExercise(exDraft.exercise.id) },
                        onMoreClick = { activeExerciseOptionsId = exDraft.localId },
                        onRestClick = { activeRestPickerEx = exDraft },
                        onNoteToggle = {
                            onUpdateDraft { d ->
                                d.copy(exercises = d.exercises.map {
                                    if (it.localId == exDraft.localId) it.copy(showNoteField = !it.showNoteField) else it
                                })
                            }
                        },
                        onNoteChange = { note ->
                            onUpdateDraft { d ->
                                d.copy(exercises = d.exercises.map {
                                    if (it.localId == exDraft.localId) it.copy(routineNote = note) else it
                                })
                            }
                        },
                        onToggleRepRange = {
                            onUpdateDraft { d ->
                                d.copy(exercises = d.exercises.map {
                                    if (it.localId == exDraft.localId) it.copy(useRepRange = !it.useRepRange) else it
                                })
                            }
                        },
                        onSetBadgeClick = { set ->
                            activeSetTypeTarget = exDraft.localId to set
                        },
                        onUpdateSet = { setId, transform ->
                            onUpdateDraft { d ->
                                d.copy(exercises = d.exercises.map { ex ->
                                    if (ex.localId == exDraft.localId) {
                                        ex.copy(sets = ex.sets.map { s -> if (s.localId == setId) transform(s) else s })
                                    } else ex
                                })
                            }
                        },
                        onDurationClick = { set ->
                            activeDurationTarget = exDraft.localId to set
                        },
                        onAddSet = {
                            onUpdateDraft { d ->
                                d.copy(exercises = d.exercises.map { ex ->
                                    if (ex.localId == exDraft.localId) {
                                        val lastNormal = ex.sets.lastOrNull { it.setType == SetType.NORMAL }
                                        ex.copy(
                                            sets = ex.sets + RoutineSetDraft(
                                                setType = SetType.NORMAL,
                                                weightInput = lastNormal?.weightInput ?: "",
                                                repsInput = lastNormal?.repsInput ?: "",
                                                repRangeEndInput = lastNormal?.repRangeEndInput ?: "",
                                                durationSecondsInput = lastNormal?.durationSecondsInput,
                                                distanceInput = lastNormal?.distanceInput ?: ""
                                            )
                                        )
                                    } else ex
                                })
                            }
                        }
                    )
                }

                item {
                    Button(
                        onClick = onAddExercisesClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .height(46.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue)
                    ) {
                        Icon(Icons.Default.Add, null, tint = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.add_exercise_action), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    // Exercise 3-dot Menu (Reorder, Replace, Remove)
    draft.exercises.firstOrNull { it.localId == activeExerciseOptionsId }?.let { ex ->
        ExerciseOptionsSheet(
            exercise = ex.exercise,
            onSetWeightPerSide = onSetWeightPerSide,
            onReorder = onReorderClick,
            onReplace = { onReplaceExerciseClick(ex.localId) },
            onRemove = {
                onUpdateDraft { d ->
                    d.copy(exercises = d.exercises.filterNot { it.localId == ex.localId })
                }
            },
            onDismiss = { activeExerciseOptionsId = null }
        )
    }

    // Set Type Sheet (Warm Up Set, Normal Set, Remove Set)
    activeSetTypeTarget?.let { (exId, set) ->
        SetTypeSelectorSheet(
            onSelectWarmup = {
                onUpdateDraft { d ->
                    d.copy(exercises = d.exercises.map { ex ->
                        if (ex.localId == exId) {
                            ex.copy(sets = ex.sets.map { s -> if (s.localId == set.localId) s.copy(setType = SetType.WARMUP) else s })
                        } else ex
                    })
                }
            },
            onSelectNormal = {
                onUpdateDraft { d ->
                    d.copy(exercises = d.exercises.map { ex ->
                        if (ex.localId == exId) {
                            ex.copy(sets = ex.sets.map { s -> if (s.localId == set.localId) s.copy(setType = SetType.NORMAL) else s })
                        } else ex
                    })
                }
            },
            onRemoveSet = {
                onUpdateDraft { d ->
                    d.copy(exercises = d.exercises.map { ex ->
                        if (ex.localId == exId) {
                            ex.copy(sets = ex.sets.filterNot { it.localId == set.localId })
                        } else ex
                    })
                }
            },
            onDismiss = { activeSetTypeTarget = null }
        )
    }

    // Rest Timer Picker
    activeRestPickerEx?.let { ex ->
        RestTimerPickerSheet(
            currentSeconds = ex.restTimerSeconds,
            onSelectSeconds = { sec ->
                onUpdateDraft { d ->
                    d.copy(exercises = d.exercises.map {
                        if (it.localId == ex.localId) it.copy(restTimerSeconds = sec) else it
                    })
                }
            },
            onDismiss = { activeRestPickerEx = null }
        )
    }

    // Duration Picker for TIME column
    activeDurationTarget?.let { (exId, set) ->
        DurationPickerSheet(
            title = stringResource(R.string.set_duration),
            initialSeconds = set.durationSecondsInput ?: 60,
            onConfirm = { sec ->
                onUpdateDraft { d ->
                    d.copy(exercises = d.exercises.map { ex ->
                        if (ex.localId == exId) {
                            ex.copy(sets = ex.sets.map { s -> if (s.localId == set.localId) s.copy(durationSecondsInput = sec) else s })
                        } else ex
                    })
                }
            },
            onDismiss = { activeDurationTarget = null }
        )
    }
}

@Composable
private fun RoutineExerciseEditorBlock(
    exDraft: RoutineExerciseDraft,
    preferences: UserPreferences,
    onOpenExercise: () -> Unit,
    onMoreClick: () -> Unit,
    onRestClick: () -> Unit,
    onNoteToggle: () -> Unit,
    onNoteChange: (String) -> Unit,
    onToggleRepRange: () -> Unit,
    onSetBadgeClick: (RoutineSetDraft) -> Unit,
    onUpdateSet: (String, (RoutineSetDraft) -> RoutineSetDraft) -> Unit,
    onDurationClick: (RoutineSetDraft) -> Unit,
    onAddSet: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    val type = exDraft.exercise.exerciseType

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Exercise header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenExercise),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExerciseAvatar(exercise = exDraft.exercise, size = 40.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = exDraft.exercise.localizedName,
                    color = colors.primaryBlue,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            IconButton(onClick = onMoreClick) {
                Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.exercise_options), tint = colors.textSecondary)
            }
        }

        // Rest & Note pills (Pages 15-16)
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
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
                    text = if (exDraft.restTimerSeconds <= 0) stringResource(R.string.rest_off)
                    else stringResource(R.string.rest_value, UnitFormatter.formatDurationShort(exDraft.restTimerSeconds)),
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

        if (exDraft.showNoteField || exDraft.routineNote.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.surfaceElevated)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                BasicTextField(
                    value = exDraft.routineNote,
                    onValueChange = onNoteChange,
                    textStyle = TextStyle(color = colors.textPrimary, fontSize = 13.sp),
                    cursorBrush = SolidColor(colors.primaryBlue),
                    decorationBox = { inner ->
                        if (exDraft.routineNote.isEmpty()) {
                            Text(stringResource(R.string.routine_note_hint), color = colors.textTertiary, fontSize = 13.sp)
                        }
                        inner()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Column headers
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.set_header),
                color = colors.textTertiary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.width(44.dp),
                textAlign = TextAlign.Center
            )
            if (type.hasWeight) {
                Text(
                    text = weightColumnLabel(exDraft.exercise, preferences.weightUnit.label),
                    color = colors.textTertiary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
            }
            if (type.hasReps) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onToggleRepRange),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (exDraft.useRepRange) stringResource(R.string.rep_range_header) else stringResource(R.string.reps_header),
                        color = colors.textTertiary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = stringResource(R.string.toggle_rep_range),
                        tint = colors.textTertiary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            if (type.hasDistance) {
                Text(
                    text = preferences.distanceUnit.shortLabel.uppercase(),
                    color = colors.textTertiary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
            }
            if (type.hasDuration) {
                Text(
                    text = stringResource(R.string.time_header),
                    color = colors.textTertiary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
            }
        }

        // Set rows
        var normalIdx = 0
        exDraft.sets.forEach { set ->
            val displayNum = if (set.setType == SetType.WARMUP) 0 else { normalIdx++; normalIdx }
            key(set.localId) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.width(38.dp), contentAlignment = Alignment.Center) {
                        SetTypeBadge(
                            setType = set.setType,
                            displayIndex = displayNum,
                            onClick = { onSetBadgeClick(set) }
                        )
                    }
                    if (type.hasWeight) {
                        CompactNumericCell(
                            value = set.weightInput,
                            placeholder = "-",
                            onValueChange = { txt -> onUpdateSet(set.localId) { it.copy(weightInput = txt) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (type.hasReps) {
                        if (exDraft.useRepRange) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CompactNumericCell(
                                    value = set.repsInput,
                                    placeholder = "min",
                                    keyboardType = KeyboardType.Number,
                                    onValueChange = { txt -> onUpdateSet(set.localId) { it.copy(repsInput = txt) } },
                                    modifier = Modifier.weight(1f)
                                )
                                Text("-", color = colors.textSecondary)
                                CompactNumericCell(
                                    value = set.repRangeEndInput,
                                    placeholder = "max",
                                    keyboardType = KeyboardType.Number,
                                    onValueChange = { txt -> onUpdateSet(set.localId) { it.copy(repRangeEndInput = txt) } },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            CompactNumericCell(
                                value = set.repsInput,
                                placeholder = "-",
                                keyboardType = KeyboardType.Number,
                                onValueChange = { txt -> onUpdateSet(set.localId) { it.copy(repsInput = txt) } },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (type.hasDistance) {
                        CompactNumericCell(
                            value = set.distanceInput,
                            placeholder = "-",
                            onValueChange = { txt -> onUpdateSet(set.localId) { it.copy(distanceInput = txt) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (type.hasDuration) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.surfaceElevated)
                                .clickable { onDurationClick(set) },
                            contentAlignment = Alignment.Center
                        ) {
                            val txt = set.durationSecondsInput?.let { UnitFormatter.formatClockMmSs(it) } ?: "-"
                            Text(
                                text = txt,
                                color = if (set.durationSecondsInput != null) colors.textPrimary else colors.textTertiary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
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
