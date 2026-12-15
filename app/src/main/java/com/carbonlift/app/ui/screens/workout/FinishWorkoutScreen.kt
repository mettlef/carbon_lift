package com.carbonlift.app.ui.screens.workout

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.carbonlift.app.R
import com.carbonlift.app.data.model.toInputDoubleOrNull
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.carbonlift.app.MediaStorageHelper
import com.carbonlift.app.data.model.ActiveWorkoutSession
import com.carbonlift.app.data.model.UnitFormatter
import com.carbonlift.app.data.model.UserPreferences
import com.carbonlift.app.ui.components.DateFormatters
import com.carbonlift.app.ui.components.DurationPickerSheet
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Finish / Save Workout screen matching Pages 42-43,
 * omitting Gym, Visibility, and Routine Settings per user spec.
 */
@Composable
fun FinishWorkoutScreen(
    session: ActiveWorkoutSession,
    preferences: UserPreferences,
    onBack: () -> Unit,
    onUpdateMetadata: (
        title: String?,
        description: String?,
        durationSeconds: Int?,
        startedAtMillis: Long?,
        mediaUris: List<String>?
    ) -> Unit,
    onSaveWorkout: () -> Unit,
    onDiscardWorkout: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    val context = LocalContext.current
    var showDurationSheet by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }

    val mediaLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 6)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val saved = uris.mapNotNull { MediaStorageHelper.persistPickedMedia(context, it, "wo") }
            onUpdateMetadata(null, null, null, null, session.mediaUris + saved)
        }
    }

    val completedSetsCount = session.exercises.sumOf { ex -> ex.sets.count { it.isCompleted } }
    val totalVolumeKg = session.exercises.sumOf { ex ->
        ex.sets.filter { it.isCompleted }.sumOf { s ->
            val w = s.weightInput.toInputDoubleOrNull()?.let { UnitFormatter.displayToKg(it, preferences.weightUnit) } ?: 0.0
            val r = s.repsInput.toIntOrNull() ?: 0
            w * r
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.navigate_back), tint = colors.textPrimary)
            }
            Text(
                text = stringResource(R.string.save_workout),
                color = colors.textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = onSaveWorkout,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)
            ) {
                Text(stringResource(R.string.save), color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Editable Workout Name + Clear button
            item {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicTextField(
                            value = session.title,
                            onValueChange = { onUpdateMetadata(it, null, null, null, null) },
                            singleLine = true,
                            textStyle = TextStyle(color = colors.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold),
                            cursorBrush = SolidColor(colors.primaryBlue),
                            decorationBox = { inner ->
                                if (session.title.isEmpty()) Text(stringResource(R.string.workout_name), color = colors.textTertiary, fontSize = 20.sp)
                                inner()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        if (session.title.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceElevated)
                                    .clickable { onUpdateMetadata("", null, null, null, null) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Close, null, tint = colors.textSecondary, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    BasicTextField(
                        value = session.description,
                        onValueChange = { onUpdateMetadata(null, it, null, null, null) },
                        textStyle = TextStyle(color = colors.textPrimary, fontSize = 15.sp),
                        cursorBrush = SolidColor(colors.primaryBlue),
                        decorationBox = { inner ->
                            if (session.description.isEmpty()) {
                                Text(stringResource(R.string.how_did_your_workout_go), color = colors.textSecondary, fontSize = 15.sp)
                            }
                            inner()
                        },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                }
            }

            // Duration (clickable -> DurationPicker), Volume, Sets
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(32.dp)
                ) {
                    Column(modifier = Modifier.clickable { showDurationSheet = true }) {
                        Text(stringResource(R.string.duration), color = colors.textSecondary, fontSize = 12.sp)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = UnitFormatter.formatDurationCompact(session.elapsedSeconds.coerceAtLeast(60)),
                            color = colors.primaryBlue,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Column {
                        Text(stringResource(R.string.volume), color = colors.textSecondary, fontSize = 12.sp)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = UnitFormatter.formatVolume(totalVolumeKg, preferences.weightUnit),
                            color = colors.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Column {
                        Text(stringResource(R.string.sets), color = colors.textSecondary, fontSize = 12.sp)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = completedSetsCount.toString(),
                            color = colors.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Add a photo / video dashed card (Page 42)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(82.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            mediaLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRoundRect(
                            color = colors.divider,
                            style = Stroke(
                                width = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                            ),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(12.dp.toPx())
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AddPhotoAlternate, null, tint = colors.textPrimary)
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.add_a_photo_video), color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                }

                if (session.mediaUris.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(session.mediaUris) { uri ->
                            Box(modifier = Modifier.size(86.dp)) {
                                AsyncImage(
                                    model = uri,
                                    contentDescription = stringResource(R.string.media),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.7f))
                                        .clickable {
                                            onUpdateMetadata(null, null, null, null, session.mediaUris - uri)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Close, null, tint = Color.White, modifier = Modifier.size(12.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Date & Time Row (Page 42)
            item {
                HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val zone = ZoneId.systemDefault()
                            val current = Instant.ofEpochMilli(session.startedAtMillis).atZone(zone).toLocalDateTime()
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    TimePickerDialog(
                                        context,
                                        { _, hr, min ->
                                            val updated = LocalDateTime.of(y, m + 1, d, hr, min)
                                            onUpdateMetadata(null, null, null, updated.atZone(zone).toInstant().toEpochMilli(), null)
                                        },
                                        current.hour,
                                        current.minute,
                                        false
                                    ).show()
                                },
                                current.year,
                                current.monthValue - 1,
                                current.dayOfMonth
                            ).show()
                        }
                        .padding(vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.CalendarToday, null, tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.date), color = colors.textPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    Text(
                        text = DateFormatters.formatCompactDateTime(session.startedAtMillis),
                        color = colors.primaryBlue,
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.textSecondary)
                }
                HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
            }

            // Discard Workout button (Page 42)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    TextButton(onClick = { showDiscardConfirm = true }) {
                        Text(stringResource(R.string.discard_workout_action), color = colors.destructiveRed, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }

    if (showDurationSheet) {
        DurationPickerSheet(
            title = stringResource(R.string.duration),
            initialSeconds = session.elapsedSeconds.coerceAtLeast(60),
            onConfirm = { sec -> onUpdateMetadata(null, null, sec, null, null) },
            onDismiss = { showDurationSheet = false }
        )
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            containerColor = colors.sheetSurface,
            title = { Text(stringResource(R.string.discard_workout_question), color = colors.textPrimary) },
            text = { Text(stringResource(R.string.discard_progress_message), color = colors.textSecondary) },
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
