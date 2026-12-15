package com.carbonlift.app.ui.screens.workout

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonlift.app.R
import com.carbonlift.app.data.model.UnitFormatter
import com.carbonlift.app.ui.components.CarbonLiftModalSheet
import com.carbonlift.app.ui.components.DurationPickerSheet
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors

private enum class ClockTab { TIMER, STOPWATCH }

internal enum class RestTimerPhase {
    IDLE,
    RUNNING,
    PAUSED
}

internal data class RestTimerUiModel(
    val phase: RestTimerPhase,
    val displaySeconds: Int,
    val sweepAngle: Float
)

internal fun computeRestTimerUiModel(
    targetSeconds: Int,
    remainingSeconds: Int,
    isTimerRunning: Boolean
): RestTimerUiModel {
    val safeTarget = targetSeconds.coerceAtLeast(1)
    val clampedRemaining = remainingSeconds.coerceIn(0, safeTarget)
    val phase = when {
        isTimerRunning -> RestTimerPhase.RUNNING
        clampedRemaining in 1 until safeTarget -> RestTimerPhase.PAUSED
        else -> RestTimerPhase.IDLE
    }
    val displaySeconds = when (phase) {
        RestTimerPhase.RUNNING, RestTimerPhase.PAUSED -> remainingSeconds.coerceAtLeast(0)
        RestTimerPhase.IDLE -> targetSeconds.coerceAtLeast(0)
    }
    val sweepAngle = when (phase) {
        RestTimerPhase.IDLE -> 360f
        RestTimerPhase.RUNNING, RestTimerPhase.PAUSED ->
            360f * (remainingSeconds.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
    }
    return RestTimerUiModel(
        phase = phase,
        displaySeconds = displaySeconds,
        sweepAngle = sweepAngle
    )
}

/**
 * Clock Bottom Sheet matching Pages 38-39:
 * - Segmented Timer (Alarm countdown) / Stopwatch
 * - Sliders settings icon opening Timer & Sounds settings
 */
@Composable
fun ClockBottomSheet(
    targetSeconds: Int,
    remainingSeconds: Int,
    isTimerRunning: Boolean,
    stopwatchSeconds: Int,
    isStopwatchRunning: Boolean,
    onStartOrToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onAdjustTimer: (Int) -> Unit,
    onSetTimerDuration: (Int) -> Unit,
    onToggleStopwatch: () -> Unit,
    onResetStopwatch: () -> Unit,
    onOpenSoundSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    var activeTab by remember { mutableStateOf(ClockTab.TIMER) }
    var showCustomPicker by remember { mutableStateOf(false) }

    CarbonLiftModalSheet(
        onDismiss = onDismiss,
        title = stringResource(R.string.clock),
        trailingAction = {
            IconButton(onClick = {
                onDismiss()
                onOpenSoundSettings()
            }) {
                Icon(Icons.Default.Tune, contentDescription = stringResource(R.string.timer_settings), tint = colors.textPrimary)
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Segmented Control (Pages 38-39)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surfaceElevated)
                    .padding(3.dp)
            ) {
                listOf(ClockTab.TIMER to stringResource(R.string.timer), ClockTab.STOPWATCH to stringResource(R.string.stopwatch)).forEach { (tab, label) ->
                    val selected = activeTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) colors.primaryBlue else Color.Transparent)
                            .clickable { activeTab = tab }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) Color.White else colors.textSecondary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(Modifier.height(26.dp))

            if (activeTab == ClockTab.TIMER) {
                val timerUi = computeRestTimerUiModel(
                    targetSeconds = targetSeconds,
                    remainingSeconds = remainingSeconds,
                    isTimerRunning = isTimerRunning
                )

                Box(
                    modifier = Modifier
                        .size(210.dp)
                        .clickable(enabled = timerUi.phase != RestTimerPhase.RUNNING) {
                            showCustomPicker = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(210.dp)) {
                        drawArc(
                            color = colors.surfaceElevated,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = colors.primaryBlue,
                            startAngle = -90f,
                            sweepAngle = timerUi.sweepAngle,
                            useCenter = false,
                            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = UnitFormatter.formatClockMmSs(timerUi.displaySeconds),
                        color = colors.textPrimary,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Normal
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = { onAdjustTimer(-15) }) {
                        Text("-15s", color = colors.primaryBlue, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(onClick = { onAdjustTimer(15) }) {
                        Text("+15s", color = colors.primaryBlue, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(Modifier.height(10.dp))
                when (timerUi.phase) {
                    RestTimerPhase.PAUSED -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = onResetTimer,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceElevated)
                            ) {
                                Text(
                                    text = stringResource(R.string.reset),
                                    color = colors.textPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Button(
                                onClick = onStartOrToggleTimer,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue)
                            ) {
                                Text(
                                    text = stringResource(R.string.resume),
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    RestTimerPhase.RUNNING, RestTimerPhase.IDLE -> {
                        Button(
                            onClick = onStartOrToggleTimer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue)
                        ) {
                            Text(
                                text = if (timerUi.phase == RestTimerPhase.RUNNING) stringResource(R.string.pause) else stringResource(R.string.start),
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else {
                Spacer(Modifier.height(34.dp))
                Text(
                    text = UnitFormatter.formatStopwatchHhMmSs(stopwatchSeconds),
                    color = colors.textPrimary,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Normal,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                if (stopwatchSeconds > 0 && !isStopwatchRunning) {
                    TextButton(onClick = onResetStopwatch) {
                        Text(stringResource(R.string.reset), color = colors.textSecondary, fontSize = 15.sp)
                    }
                } else {
                    Spacer(Modifier.height(48.dp))
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isStopwatchRunning) {
                        Button(
                            onClick = onResetStopwatch,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceElevated)
                        ) {
                            Text(stringResource(R.string.reset), color = colors.textPrimary, fontSize = 16.sp)
                        }
                    }
                    Button(
                        onClick = onToggleStopwatch,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue)
                    ) {
                        Text(
                            text = if (isStopwatchRunning) stringResource(R.string.pause) else stringResource(R.string.start),
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    if (showCustomPicker) {
        DurationPickerSheet(
            title = stringResource(R.string.set_rest_timer),
            initialSeconds = targetSeconds,
            onConfirm = { sec -> if (sec > 0) onSetTimerDuration(sec) },
            onDismiss = { showCustomPicker = false }
        )
    }
}
