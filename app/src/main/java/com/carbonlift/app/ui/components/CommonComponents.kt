package com.carbonlift.app.ui.components

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.imageLoader
import com.carbonlift.app.R
import com.carbonlift.app.data.model.Equipment
import com.carbonlift.app.data.model.Exercise
import com.carbonlift.app.data.model.ExerciseType
import com.carbonlift.app.data.model.PrRecordDetail
import com.carbonlift.app.data.model.SetType
import com.carbonlift.app.data.model.UnitFormatter
import com.carbonlift.app.data.model.WeightUnit
import com.carbonlift.app.data.model.localizedName
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
fun rememberGifImageLoader(): ImageLoader = LocalContext.current.imageLoader

@Composable
fun ExerciseAvatar(
    exercise: Exercise,
    size: Dp = 44.dp,
    isSelected: Boolean = false
) {
    val colors = LocalCarbonLiftColors.current
    val context = LocalContext.current

    Box(modifier = Modifier.size(size)) {
        if (!exercise.imageUri.isNullOrBlank()) {
            AsyncImage(
                model = exercise.imageUri,
                imageLoader = context.imageLoader,
                contentDescription = exercise.localizedName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(0.5.dp, colors.divider, CircleShape)
            )
        } else {
            val initials = exercise.localizedName
                .split(" ", "(", "-")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercaseChar().toString() }
                .ifEmpty { "EX" }

            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(if (exercise.isCustom) colors.surfaceElevated else colors.surface)
                    .then(
                        if (exercise.isCustom) Modifier.border(0.75.dp, colors.divider, CircleShape)
                        else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (exercise.isCustom) {
                    Text(
                        text = initials,
                        color = colors.textSecondary,
                        fontSize = (size.value * 0.34f).sp,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    MuscleAvatarBadge(
                        muscle = exercise.primaryMuscle,
                        secondaryMuscles = exercise.secondaryMuscles,
                        modifier = Modifier.size(size)
                    )
                }
            }
        }

        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(colors.primaryBlue)
                    .border(1.5.dp, colors.background, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = stringResource(R.string.selected),
                    tint = Color.White,
                    modifier = Modifier.size(11.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClearFocusWhenKeyboardDismissed() {
    val isImeVisible = WindowInsets.isImeVisible
    val focusManager = LocalFocusManager.current
    var wasImeVisible by remember { mutableStateOf(false) }

    LaunchedEffect(isImeVisible) {
        if (wasImeVisible && !isImeVisible) {
            delay(80)
            focusManager.clearFocus(force = true)
        }
        wasImeVisible = isImeVisible
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarbonLiftModalSheet(
    onDismiss: () -> Unit,
    title: String? = null,
    trailingAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.sheetSurface,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        ClearFocusWhenKeyboardDismissed()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            if (title != null || trailingAction != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    if (title != null) {
                        Text(
                            text = title,
                            color = colors.textPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    if (trailingAction != null) {
                        Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                            trailingAction()
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
            content()
        }
    }
}

@Composable
fun SheetMenuCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceElevated),
        content = content
    )
}

@Composable
fun SheetMenuItem(
    icon: ImageVector? = null,
    leadingText: String? = null,
    leadingColor: Color? = null,
    label: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    val tint = if (isDestructive) colors.destructiveRed else colors.textPrimary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when {
            leadingText != null -> {
                Text(
                    text = leadingText,
                    color = leadingColor ?: tint,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(28.dp),
                    textAlign = TextAlign.Center
                )
            }
            icon != null -> {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * New Record bottom sheet matching Screenshot 2:
 * Shows exercise subtitle and dark rounded card with gold medal, record label, value, and green delta.
 */
@Composable
fun NewRecordBottomSheet(
    exerciseName: String,
    details: List<PrRecordDetail>,
    onDismiss: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    CarbonLiftModalSheet(onDismiss = onDismiss, title = stringResource(R.string.new_record)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = exerciseName,
                color = colors.textSecondary,
                fontSize = 14.sp
            )
            Spacer(Modifier.height(16.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surfaceElevated)
            ) {
                details.forEachIndexed { idx, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = colors.warmupAmber,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = stringResource(item.badge.labelRes),
                            color = colors.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = item.valueText,
                            color = colors.textSecondary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                        if (!item.deltaText.isNullOrBlank()) {
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "↑ ${item.deltaText}",
                                color = colors.successGreen,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    if (idx < details.lastIndex) {
                        HorizontalDivider(color = colors.divider)
                    }
                }
            }
        }
    }
}

@Composable
fun SetTypeBadge(
    setType: SetType,
    displayIndex: Int,
    hasPr: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalCarbonLiftColors.current
    val label = if (setType == SetType.WARMUP) "W" else displayIndex.toString()
    val textColor = if (setType == SetType.WARMUP) colors.warmupAmber else colors.textPrimary

    Box(
        modifier = modifier
            .size(width = 34.dp, height = 32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surfaceElevated)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (hasPr) {
            Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = stringResource(R.string.personal_record),
                tint = colors.warmupAmber,
                modifier = Modifier.size(18.dp)
            )
        } else {
            Text(
                text = label,
                color = textColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Page 17 trimmed strictly to Warm Up Set, Normal Set, and Remove Set.
 */
@Composable
fun SetTypeSelectorSheet(
    onSelectWarmup: () -> Unit,
    onSelectNormal: () -> Unit,
    onRemoveSet: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    CarbonLiftModalSheet(onDismiss = onDismiss, title = stringResource(R.string.select_set_type)) {
        SheetMenuCard {
            SheetMenuItem(
                leadingText = "W",
                leadingColor = colors.warmupAmber,
                label = stringResource(R.string.warm_up_set),
                onClick = { onSelectWarmup(); onDismiss() }
            )
            HorizontalDivider(color = colors.divider)
            SheetMenuItem(
                leadingText = "1",
                leadingColor = colors.textPrimary,
                label = stringResource(R.string.normal_set),
                onClick = { onSelectNormal(); onDismiss() }
            )
            HorizontalDivider(color = colors.divider)
            SheetMenuItem(
                icon = Icons.Default.Close,
                label = stringResource(R.string.remove_set),
                isDestructive = true,
                onClick = { onRemoveSet(); onDismiss() }
            )
        }
    }
}

@Composable
fun BodyWeightVolumeHint(exercise: Exercise, bodyWeightKg: Double?, unit: WeightUnit) {
    if (exercise.bodyWeightPercent == 0) return
    val text = if (bodyWeightKg == null) {
        stringResource(R.string.body_weight_volume_missing)
    } else {
        val hint = if (exercise.exerciseType == ExerciseType.ASSISTED_BODYWEIGHT) {
            R.string.assisted_body_weight_volume
        } else {
            R.string.body_weight_volume_estimate
        }
        stringResource(hint, UnitFormatter.formatVolume(exercise.estimatedLoadKg(bodyWeightKg), unit))
    }
    Text(
        text, color = LocalCarbonLiftColors.current.textSecondary, fontSize = 13.sp,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    )
}

@Composable
fun WeightPerSideRow(exercise: Exercise, onSetWeightPerSide: (Long, Boolean) -> Unit) {
    if (!exercise.supportsWeightPerSide) return
    val colors = LocalCarbonLiftColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = exercise.weightPerSide, role = Role.Switch) {
                onSetWeightPerSide(exercise.id, it)
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(stringResource(R.string.weight_per_side), color = colors.textPrimary, fontSize = 16.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.weight_per_side_hint),
                color = colors.textSecondary, fontSize = 13.sp, lineHeight = 18.sp
            )
        }
        Switch(
            checked = exercise.weightPerSide,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedTrackColor = colors.primaryBlue, checkedThumbColor = Color.White)
        )
    }
    HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
}

@Composable
fun weightColumnLabel(exercise: Exercise, unit: String): String {
    val label = exercise.exerciseType.weightPrefix + unit.uppercase()
    return if (exercise.weightPerSide) stringResource(R.string.weight_per_side_header, label) else label
}

@Composable
fun ExerciseOptionsSheet(
    exercise: Exercise,
    onSetWeightPerSide: (Long, Boolean) -> Unit,
    onReorder: () -> Unit,
    onReplace: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    CarbonLiftModalSheet(onDismiss = onDismiss) {
        SheetMenuCard {
            WeightPerSideRow(exercise, onSetWeightPerSide)
            SheetMenuItem(
                icon = Icons.Outlined.SwapVert,
                label = stringResource(R.string.reorder_exercises),
                onClick = { onReorder(); onDismiss() }
            )
            HorizontalDivider(color = colors.divider)
            SheetMenuItem(
                icon = Icons.Outlined.Sync,
                label = stringResource(R.string.replace_exercise),
                onClick = { onReplace(); onDismiss() }
            )
            HorizontalDivider(color = colors.divider)
            SheetMenuItem(
                icon = Icons.Default.Close,
                label = stringResource(R.string.remove_exercise),
                isDestructive = true,
                onClick = { onRemove(); onDismiss() }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RestTimerPickerSheet(
    currentSeconds: Int,
    onSelectSeconds: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    val focusManager = LocalFocusManager.current
    val presets = listOf(0, 15, 30, 45, 60, 90, 120, 150, 180, 240, 300)
    var customSeconds by remember(currentSeconds) { mutableIntStateOf(currentSeconds) }
    var isEditingManual by remember { mutableStateOf(false) }

    CarbonLiftModalSheet(onDismiss = onDismiss, title = stringResource(R.string.rest_timer)) {
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            if (isEditingManual) {
                var editMinutes by remember(customSeconds) { mutableIntStateOf(customSeconds / 60) }
                var editSeconds by remember(customSeconds) { mutableIntStateOf(customSeconds % 60) }
                val minutesFocusRequester = remember { FocusRequester() }
                LaunchedEffect(Unit) {
                    minutesFocusRequester.requestFocus()
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DurationNumberInput(
                        label = "min",
                        value = editMinutes,
                        maxDigits = 3,
                        maxValue = 999,
                        onValueChange = { m ->
                            editMinutes = m
                            customSeconds = m * 60 + editSeconds
                        },
                        imeAction = ImeAction.Next,
                        inputModifier = Modifier.focusRequester(minutesFocusRequester)
                    )
                    Text(
                        ":",
                        color = colors.textPrimary,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                    DurationNumberInput(
                        label = "sec",
                        value = editSeconds,
                        maxDigits = 2,
                        maxValue = 59,
                        onValueChange = { s ->
                            editSeconds = s
                            customSeconds = editMinutes * 60 + s
                        },
                        imeAction = ImeAction.Done,
                        onDone = {
                            focusManager.clearFocus()
                            isEditingManual = false
                        }
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { isEditingManual = true }
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (customSeconds <= 0) stringResource(R.string.off_upper) else UnitFormatter.formatDurationShort(customSeconds),
                        color = colors.primaryBlue,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.tap_to_type),
                        color = colors.textTertiary,
                        fontSize = 11.sp
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = {
                    focusManager.clearFocus()
                    isEditingManual = false
                    customSeconds = (customSeconds - 15).coerceAtLeast(0)
                }) {
                    Text("-15s", color = colors.primaryBlue, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.width(24.dp))
                TextButton(onClick = {
                    focusManager.clearFocus()
                    isEditingManual = false
                    customSeconds += 15
                }) {
                    Text("+15s", color = colors.primaryBlue, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEach { sec ->
                    val selected = customSeconds == sec
                    FilterChip(
                        selected = selected,
                        onClick = {
                            focusManager.clearFocus()
                            isEditingManual = false
                            customSeconds = sec
                        },
                        label = {
                            Text(if (sec == 0) stringResource(R.string.off_upper) else UnitFormatter.formatDurationShort(sec))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.primaryBlue,
                            selectedLabelColor = Color.White,
                            containerColor = colors.surfaceElevated,
                            labelColor = colors.textPrimary
                        ),
                        border = null
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    focusManager.clearFocus()
                    onSelectSeconds(customSeconds)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue)
            ) {
                Text(stringResource(R.string.done), color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            }
        }
    }
}

@Composable
fun DurationPickerSheet(
    title: String = stringResource(R.string.duration),
    initialSeconds: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    val focusManager = LocalFocusManager.current
    var minutes by remember(initialSeconds) { mutableIntStateOf(initialSeconds / 60) }
    var seconds by remember(initialSeconds) { mutableIntStateOf(initialSeconds % 60) }

    CarbonLiftModalSheet(onDismiss = onDismiss, title = title) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StepperColumn(
                    label = "min",
                    value = minutes,
                    maxDigits = 4,
                    maxValue = 9999,
                    onValueChange = { minutes = it },
                    onDecrement = {
                        focusManager.clearFocus()
                        if (minutes > 0) minutes--
                    },
                    onIncrement = {
                        focusManager.clearFocus()
                        minutes++
                    },
                    imeAction = ImeAction.Next
                )
                Text(":", color = colors.textPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                StepperColumn(
                    label = "sec",
                    value = seconds,
                    maxDigits = 2,
                    maxValue = 99,
                    onValueChange = { seconds = it },
                    onDecrement = {
                        focusManager.clearFocus()
                        if (seconds > 0) seconds-- else if (minutes > 0) { minutes--; seconds = 59 }
                    },
                    onIncrement = {
                        focusManager.clearFocus()
                        if (seconds < 59) seconds++ else { minutes++; seconds = 0 }
                    },
                    imeAction = ImeAction.Done,
                    onDone = { focusManager.clearFocus() }
                )
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    focusManager.clearFocus()
                    onConfirm(minutes * 60 + seconds)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue)
            ) {
                Text(stringResource(R.string.action_apply), color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun StepperColumn(
    label: String,
    value: Int,
    maxDigits: Int,
    maxValue: Int,
    onValueChange: (Int) -> Unit,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    imeAction: ImeAction = ImeAction.Done,
    onDone: () -> Unit = {}
) {
    val colors = LocalCarbonLiftColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onIncrement) {
            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.increase), tint = colors.primaryBlue)
        }
        DurationNumberInput(
            label = label,
            value = value,
            maxDigits = maxDigits,
            maxValue = maxValue,
            onValueChange = onValueChange,
            imeAction = imeAction,
            onDone = onDone
        )
        IconButton(onClick = onDecrement) {
            Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.decrease), tint = colors.primaryBlue)
        }
    }
}

@Composable
private fun DurationNumberInput(
    label: String,
    value: Int,
    maxDigits: Int,
    maxValue: Int,
    onValueChange: (Int) -> Unit,
    imeAction: ImeAction = ImeAction.Done,
    onDone: () -> Unit = {},
    inputModifier: Modifier = Modifier
) {
    val colors = LocalCarbonLiftColors.current
    val focusManager = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }
    var textValue by remember {
        val initial = String.format(Locale.US, "%02d", value)
        mutableStateOf(TextFieldValue(initial, TextRange(initial.length)))
    }

    LaunchedEffect(value, isFocused) {
        if (!isFocused) {
            val formatted = String.format(Locale.US, "%02d", value)
            if (textValue.text != formatted) {
                textValue = TextFieldValue(formatted, TextRange(formatted.length))
            }
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = inputModifier
                .width(76.dp)
                .height(52.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surfaceElevated)
                .border(
                    width = if (isFocused) 1.5.dp else 1.dp,
                    color = if (isFocused) colors.primaryBlue else colors.divider,
                    shape = RoundedCornerShape(10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            BasicTextField(
                value = textValue,
                onValueChange = { next ->
                    val digits = next.text.filter { it.isDigit() }.take(maxDigits)
                    val parsed = digits.toIntOrNull()?.coerceIn(0, maxValue) ?: 0
                    val sanitizedText = if (digits.isEmpty()) "" else parsed.toString().take(maxDigits)
                    val sel = next.selection.start.coerceIn(0, sanitizedText.length)
                    textValue = TextFieldValue(sanitizedText, TextRange(sel))
                    onValueChange(parsed)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = imeAction
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        onDone()
                    }
                ),
                textStyle = TextStyle(
                    color = colors.textPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                ),
                cursorBrush = SolidColor(colors.primaryBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .onFocusChanged { focusState ->
                        if (focusState.isFocused && !isFocused) {
                            isFocused = true
                            val raw = value.toString()
                            textValue = TextFieldValue(raw, TextRange(0, raw.length))
                        } else if (!focusState.isFocused && isFocused) {
                            isFocused = false
                            val parsed = textValue.text.toIntOrNull()?.coerceIn(0, maxValue) ?: 0
                            onValueChange(parsed)
                        }
                    }
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(label, color = colors.textSecondary, fontSize = 12.sp)
    }
}

@Composable
fun CompactNumericCell(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Decimal,
    isCompleted: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalCarbonLiftColors.current
    val focusManager = LocalFocusManager.current
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isCompleted) Color.Transparent else colors.surfaceElevated)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { focusManager.clearFocus(force = true) }
            ),
            textStyle = TextStyle(
                color = colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            ),
            cursorBrush = SolidColor(colors.primaryBlue),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = colors.textTertiary,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                    }
                    inner()
                }
            }
        )
    }
}

@Composable
fun PlateCalculatorDialog(
    targetWeight: Double,
    unit: WeightUnit,
    onDismiss: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    val barWeight = if (unit == WeightUnit.KG) 20.0 else 45.0
    val availablePlates = if (unit == WeightUnit.KG) {
        listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)
    } else {
        listOf(45.0, 35.0, 25.0, 10.0, 5.0, 2.5)
    }
    var remainingPerSide = ((targetWeight - barWeight) / 2.0).coerceAtLeast(0.0)
    val platesPerSide = mutableListOf<Double>()
    for (p in availablePlates) {
        while (remainingPerSide >= p - 0.001) {
            platesPerSide.add(p)
            remainingPerSide -= p
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.sheetSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.FitnessCenter, null, tint = colors.primaryBlue)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.plate_calculator), color = colors.textPrimary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.plate_target, UnitFormatter.formatNumber(targetWeight), unit.label, UnitFormatter.formatNumber(barWeight), unit.label),
                    color = colors.textSecondary,
                    fontSize = 14.sp
                )
                if (targetWeight <= barWeight) {
                    Text(stringResource(R.string.empty_barbell_only), color = colors.textPrimary, fontWeight = FontWeight.Medium)
                } else {
                    Text(stringResource(R.string.each_side), color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = if (platesPerSide.isEmpty()) stringResource(R.string.none) else platesPerSide.joinToString(" + ") { "${UnitFormatter.formatNumber(it)} ${unit.label}" },
                        color = colors.primaryBlue,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (remainingPerSide > 0.05) {
                        Text(
                            stringResource(R.string.plate_remainder, UnitFormatter.formatNumber(remainingPerSide), unit.label),
                            color = colors.textTertiary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close), color = colors.primaryBlue)
            }
        }
    )
}

@Composable
fun EquipmentChipBadge(equipment: Equipment, modifier: Modifier = Modifier) {
    val colors = LocalCarbonLiftColors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(colors.chipBackground)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(stringResource(equipment.displayNameRes), color = colors.textSecondary, fontSize = 11.sp)
    }
}

/**
 * Distinct custom vector icon per Equipment on a white circular badge matching Pages 11 & 32
 * (including Cable Machine as a dedicated icon).
 */
@Composable
fun EquipmentIconBadge(
    equipment: Equipment,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalCarbonLiftColors.current
    Canvas(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White)
            .border(0.5.dp, colors.divider, CircleShape)
    ) {
        val w = this.size.width
        val h = this.size.height
        val dark = Color(0xFF1F2329)
        val mid = Color(0xFF6B7280)
        val blue = Color(0xFF1A82FF)

        when (equipment) {
            Equipment.NONE -> {
                // Standing athlete silhouette
                drawCircle(mid, radius = w * 0.08f, center = Offset(w * 0.5f, h * 0.22f))
                drawRoundRect(
                    dark,
                    Offset(w * 0.36f, h * 0.33f),
                    Size(w * 0.28f, h * 0.27f),
                    CornerRadius(w * 0.08f)
                )
                drawLine(mid, Offset(w * 0.34f, h * 0.35f), Offset(w * 0.28f, h * 0.58f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
                drawLine(mid, Offset(w * 0.66f, h * 0.35f), Offset(w * 0.72f, h * 0.58f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
                drawLine(mid, Offset(w * 0.42f, h * 0.60f), Offset(w * 0.40f, h * 0.84f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
                drawLine(mid, Offset(w * 0.58f, h * 0.60f), Offset(w * 0.60f, h * 0.84f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
            }
            Equipment.BARBELL -> {
                // Horizontal barbell with double plates each side
                drawLine(mid, Offset(w * 0.10f, h * 0.50f), Offset(w * 0.90f, h * 0.50f), strokeWidth = h * 0.06f, cap = StrokeCap.Round)
                drawRoundRect(dark, Offset(w * 0.18f, h * 0.30f), Size(w * 0.07f, h * 0.40f), CornerRadius(3f))
                drawRoundRect(dark, Offset(w * 0.26f, h * 0.35f), Size(w * 0.055f, h * 0.30f), CornerRadius(3f))
                drawRoundRect(dark, Offset(w * 0.75f, h * 0.30f), Size(w * 0.07f, h * 0.40f), CornerRadius(3f))
                drawRoundRect(dark, Offset(w * 0.685f, h * 0.35f), Size(w * 0.055f, h * 0.30f), CornerRadius(3f))
            }
            Equipment.DUMBBELL -> {
                drawLine(mid, Offset(w * 0.32f, h * 0.50f), Offset(w * 0.68f, h * 0.50f), strokeWidth = h * 0.10f)
                drawRoundRect(dark, Offset(w * 0.16f, h * 0.33f), Size(w * 0.10f, h * 0.34f), CornerRadius(4f))
                drawRoundRect(dark, Offset(w * 0.27f, h * 0.38f), Size(w * 0.07f, h * 0.24f), CornerRadius(3f))
                drawRoundRect(dark, Offset(w * 0.74f, h * 0.33f), Size(w * 0.10f, h * 0.34f), CornerRadius(4f))
                drawRoundRect(dark, Offset(w * 0.66f, h * 0.38f), Size(w * 0.07f, h * 0.24f), CornerRadius(3f))
            }
            Equipment.KETTLEBELL -> {
                drawArc(
                    color = dark,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.34f, h * 0.20f),
                    size = Size(w * 0.32f, h * 0.32f),
                    style = Stroke(width = w * 0.09f, cap = StrokeCap.Round)
                )
                drawOval(dark, Offset(w * 0.26f, h * 0.38f), Size(w * 0.48f, h * 0.44f))
                drawCircle(mid.copy(alpha = 0.35f), radius = w * 0.11f, center = Offset(w * 0.45f, h * 0.56f))
            }
            Equipment.MACHINE -> {
                // Gym weight-stack press machine
                drawLine(dark, Offset(w * 0.22f, h * 0.78f), Offset(w * 0.78f, h * 0.78f), strokeWidth = h * 0.055f, cap = StrokeCap.Round)
                drawLine(dark, Offset(w * 0.30f, h * 0.22f), Offset(w * 0.30f, h * 0.78f), strokeWidth = w * 0.055f, cap = StrokeCap.Round)
                drawLine(dark, Offset(w * 0.30f, h * 0.22f), Offset(w * 0.64f, h * 0.22f), strokeWidth = h * 0.055f, cap = StrokeCap.Round)
                // Weight stack bricks
                for (i in 0..4) {
                    drawRect(mid, Offset(w * 0.20f, h * (0.34f + i * 0.075f)), Size(w * 0.20f, h * 0.045f))
                }
                // Seat & backrest
                drawRoundRect(dark, Offset(w * 0.54f, h * 0.42f), Size(w * 0.06f, h * 0.24f), CornerRadius(3f))
                drawRoundRect(dark, Offset(w * 0.54f, h * 0.62f), Size(w * 0.22f, h * 0.06f), CornerRadius(3f))
                drawLine(mid, Offset(w * 0.64f, h * 0.22f), Offset(w * 0.64f, h * 0.46f), strokeWidth = w * 0.04f)
            }
            Equipment.CABLE_MACHINE -> {
                // Dual-column cable tower with pulleys and angled cables
                drawLine(dark, Offset(w * 0.22f, h * 0.20f), Offset(w * 0.22f, h * 0.80f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
                drawLine(dark, Offset(w * 0.78f, h * 0.20f), Offset(w * 0.78f, h * 0.80f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
                drawLine(dark, Offset(w * 0.20f, h * 0.22f), Offset(w * 0.80f, h * 0.22f), strokeWidth = h * 0.055f, cap = StrokeCap.Round)
                drawCircle(dark, radius = w * 0.06f, center = Offset(w * 0.27f, h * 0.28f))
                drawCircle(dark, radius = w * 0.06f, center = Offset(w * 0.73f, h * 0.28f))
                drawLine(blue, Offset(w * 0.27f, h * 0.30f), Offset(w * 0.44f, h * 0.58f), strokeWidth = w * 0.035f)
                drawLine(blue, Offset(w * 0.73f, h * 0.30f), Offset(w * 0.56f, h * 0.58f), strokeWidth = w * 0.035f)
                drawCircle(dark, radius = w * 0.045f, center = Offset(w * 0.44f, h * 0.59f))
                drawCircle(dark, radius = w * 0.045f, center = Offset(w * 0.56f, h * 0.59f))
            }
            Equipment.PLATE -> {
                drawCircle(dark, radius = w * 0.33f, center = Offset(w * 0.5f, h * 0.5f))
                drawCircle(mid, radius = w * 0.24f, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(width = w * 0.03f))
                drawCircle(Color.White, radius = w * 0.08f, center = Offset(w * 0.5f, h * 0.5f))
            }
            Equipment.RESISTANCE_BAND -> {
                // Blue folded resistance band (matching Page 11/32)
                val p1 = Path().apply {
                    moveTo(w * 0.24f, h * 0.28f)
                    lineTo(w * 0.62f, h * 0.24f)
                    lineTo(w * 0.68f, h * 0.68f)
                    lineTo(w * 0.30f, h * 0.74f)
                    close()
                }
                drawPath(p1, blue)
                val p2 = Path().apply {
                    moveTo(w * 0.38f, h * 0.34f)
                    lineTo(w * 0.76f, h * 0.30f)
                    lineTo(w * 0.78f, h * 0.76f)
                    lineTo(w * 0.40f, h * 0.80f)
                    close()
                }
                drawPath(p2, Color(0xFF4BA3FF))
            }
            Equipment.SUSPENSION_BAND -> {
                // TRX suspension straps (matching Page 11/32)
                drawCircle(dark, radius = w * 0.055f, center = Offset(w * 0.5f, h * 0.20f))
                drawLine(dark, Offset(w * 0.5f, h * 0.24f), Offset(w * 0.5f, h * 0.42f), strokeWidth = w * 0.06f)
                drawLine(dark, Offset(w * 0.5f, h * 0.42f), Offset(w * 0.32f, h * 0.70f), strokeWidth = w * 0.05f)
                drawLine(dark, Offset(w * 0.5f, h * 0.42f), Offset(w * 0.68f, h * 0.70f), strokeWidth = w * 0.05f)
                drawArc(
                    dark, 0f, 180f, false,
                    Offset(w * 0.25f, h * 0.64f), Size(w * 0.14f, h * 0.14f),
                    style = Stroke(width = w * 0.05f, cap = StrokeCap.Round)
                )
                drawArc(
                    dark, 0f, 180f, false,
                    Offset(w * 0.61f, h * 0.64f), Size(w * 0.14f, h * 0.14f),
                    style = Stroke(width = w * 0.05f, cap = StrokeCap.Round)
                )
            }
            Equipment.OTHER -> {
                drawCircle(mid, radius = w * 0.055f, center = Offset(w * 0.32f, h * 0.50f))
                drawCircle(mid, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.50f))
                drawCircle(mid, radius = w * 0.055f, center = Offset(w * 0.68f, h * 0.50f))
            }
        }
    }
}

object DateFormatters {
    private val zone = ZoneId.systemDefault()
    private val fullDateTimeFmt get() = DateTimeFormatter.ofPattern(if (Locale.getDefault().language == "de") "EEEE, d. MMM yyyy, HH:mm" else "EEEE, MMM d, yyyy, h:mm a", Locale.getDefault())
    private val compactDateTimeFmt get() = DateTimeFormatter.ofPattern(if (Locale.getDefault().language == "de") "d. MMM yyyy, HH:mm" else "MMM d, yyyy, h:mm a", Locale.getDefault())
    private val dateOnlyFmt get() = DateTimeFormatter.ofPattern(if (Locale.getDefault().language == "de") "d. MMMM yyyy" else "MMMM d, yyyy", Locale.getDefault())
    private val shortDateFmt get() = DateTimeFormatter.ofPattern(if (Locale.getDefault().language == "de") "d. MMM" else "MMM d", Locale.getDefault())
    private val shortDateYearFmt get() = DateTimeFormatter.ofPattern(if (Locale.getDefault().language == "de") "d. MMM yyyy" else "MMM d, yyyy", Locale.getDefault())

    @Composable
    fun formatRelativeOrDate(millis: Long): String {
        val now = Instant.now().atZone(zone).toLocalDate()
        val then = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
        val days = ChronoUnit.DAYS.between(then, now)
        return when {
            days == 0L -> stringResource(R.string.today)
            days == 1L -> stringResource(R.string.yesterday)
            days in 2L..6L -> stringResource(R.string.days_ago, days)
            then.year == now.year -> then.format(shortDateFmt)
            else -> then.format(shortDateYearFmt)
        }
    }

    fun formatFullDateTime(millis: Long): String =
        Instant.ofEpochMilli(millis).atZone(zone).format(fullDateTimeFmt)

    fun formatCompactDateTime(millis: Long): String =
        Instant.ofEpochMilli(millis).atZone(zone).format(compactDateTimeFmt)

    fun formatLongDate(millis: Long): String =
        Instant.ofEpochMilli(millis).atZone(zone).format(dateOnlyFmt)

    fun formatShortDate(millis: Long): String {
        val now = Instant.now().atZone(zone).toLocalDate()
        val then = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
        return if (then.year == now.year) then.format(shortDateFmt) else then.format(shortDateYearFmt)
    }
}
