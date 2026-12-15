package com.carbonlift.app.ui.screens.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.carbonlift.app.R
import com.carbonlift.app.data.model.Exercise
import com.carbonlift.app.data.model.localizedName
import com.carbonlift.app.ui.components.ExerciseAvatar
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors
import kotlin.math.roundToInt

data class ReorderableExerciseRow(
    val localId: String,
    val exercise: Exercise
)

/**
 * Reorder screen matching Page 19:
 * - Red minus remove icon on left
 * - Exercise thumbnail + name
 * - Drag handle ≡ on right (supports smooth vertical drag to reorder)
 * - Bottom blue Done button
 */
@Composable
fun ReorderExercisesScreen(
    initialItems: List<ReorderableExerciseRow>,
    onBack: () -> Unit,
    onDone: (List<ReorderableExerciseRow>) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    var items by remember(initialItems) { mutableStateOf(initialItems) }
    var draggingIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val rowHeightPx = with(LocalDensity.current) { 64.dp.toPx() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.navigate_back), tint = colors.textPrimary)
            }
            Text(
                text = stringResource(R.string.reorder),
                color = colors.textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            itemsIndexed(items, key = { _, row -> row.localId }) { index, row ->
                val isDragging = draggingIndex == index
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .zIndex(if (isDragging) 1f else 0f)
                        .offset { IntOffset(0, if (isDragging) dragOffsetY.roundToInt() else 0) }
                        .background(if (isDragging) colors.surfaceElevated else colors.background)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        items = items.filterNot { it.localId == row.localId }
                    }) {
                        Icon(
                            imageVector = Icons.Default.RemoveCircle,
                            contentDescription = stringResource(R.string.remove),
                            tint = colors.destructiveRed,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    ExerciseAvatar(exercise = row.exercise, size = 40.dp)
                    Spacer(Modifier.width(14.dp))
                    Text(
                        text = row.exercise.localizedName,
                        color = colors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .pointerInput(row.localId) {
                                detectDragGestures(
                                    onDragStart = {
                                        draggingIndex = items.indexOfFirst { it.localId == row.localId }
                                        dragOffsetY = 0f
                                    },
                                    onDragEnd = {
                                        draggingIndex = -1
                                        dragOffsetY = 0f
                                    },
                                    onDragCancel = {
                                        draggingIndex = -1
                                        dragOffsetY = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetY += dragAmount.y
                                        val cur = draggingIndex
                                        if (cur in items.indices) {
                                            if (dragOffsetY > rowHeightPx * 0.6f && cur < items.lastIndex) {
                                                val mutable = items.toMutableList()
                                                val moved = mutable.removeAt(cur)
                                                mutable.add(cur + 1, moved)
                                                items = mutable
                                                draggingIndex = cur + 1
                                                dragOffsetY -= rowHeightPx
                                            } else if (dragOffsetY < -rowHeightPx * 0.6f && cur > 0) {
                                                val mutable = items.toMutableList()
                                                val moved = mutable.removeAt(cur)
                                                mutable.add(cur - 1, moved)
                                                items = mutable
                                                draggingIndex = cur - 1
                                                dragOffsetY += rowHeightPx
                                            }
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DragHandle,
                            contentDescription = stringResource(R.string.drag_to_reorder),
                            tint = colors.textSecondary
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Button(
                onClick = { onDone(items) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue)
            ) {
                Text(stringResource(R.string.done), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
