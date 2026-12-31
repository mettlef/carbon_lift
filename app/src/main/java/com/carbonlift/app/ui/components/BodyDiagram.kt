package com.carbonlift.app.ui.components

import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathHitTester
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.carbonlift.app.R
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors
import java.lang.ref.WeakReference

// All sizes use the same density-independent texture, including every row of a muscle picker.
private var cachedTexture = WeakReference<ImageBitmap>(null)

@Synchronized
private fun anatomyTexture(resources: Resources): ImageBitmap {
    cachedTexture.get()?.let { return it }
    val bitmap = BitmapFactory.decodeResource(resources, R.drawable.muscle_anatomy)
    bitmap.setHasMipMap(true)
    return bitmap.asImageBitmap().also { cachedTexture = WeakReference(it) }
}

/** Mix with white in sRGB so every intensity keeps the hue of the theme blue. */
internal fun muscleTint(blue: Color, intensity: Float): Color {
    val white = 0.8f * (1f - intensity.coerceIn(0f, 1f))
    fun channel(value: Float) = value + (1f - value) * white
    return Color(channel(blue.red), channel(blue.green), channel(blue.blue))
}

/**
 * Anchor the midtones to the exact bar color. The silver texture shows through on
 * highlights, and darker fibers receive a black overlay. Both preserve the blue hue.
 */
private fun textureOverlay(color: Color, opacityAtMidtone: Float): ColorFilter {
    val midtone = 0.65f
    return ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                0f, 0f, 0f, 0f, 255f * color.red,
                0f, 0f, 0f, 0f, 255f * color.green,
                0f, 0f, 0f, 0f, 255f * color.blue,
                -0.299f, -0.587f, -0.114f, opacityAtMidtone + midtone, 0f
            )
        )
    )
}

private val muscleShadow by lazy { textureOverlay(Color.Black, 0f) }

private const val WHOLE_BODY_SCALE = 0.65f

// A broad category tints the whole body, so named muscles need a stronger
// highlight to remain visible against it (for example, quads in a burpee).
internal fun exerciseMuscleHighlights(
    primary: MuscleGroup,
    secondary: List<MuscleGroup>
): Map<MuscleGroup, Float> = buildMap {
    val broad = primary == MuscleGroup.CARDIO || primary == MuscleGroup.FULL_BODY
    put(primary, if (broad && secondary.isNotEmpty()) 0.55f else 1f)
    for (muscle in secondary) {
        if (muscle != primary) put(muscle, if (broad) 1f else 0.45f)
    }
}

internal fun exerciseMuscleTint(blue: Color, muscle: MuscleGroup, intensity: Float): Color =
    when (muscle) {
        MuscleGroup.CARDIO, MuscleGroup.FULL_BODY -> muscleTint(blue, intensity * WHOLE_BODY_SCALE)
        MuscleGroup.OTHER -> Color.Gray
        else -> muscleTint(blue, intensity)
    }

private class AnatomyDrawing(
    val texture: ImageBitmap,
    private val blue: Color,
    private val intensities: Map<MuscleGroup, Float>
) {
    val brush = ShaderBrush(ImageShader(texture))
    private val wholeBody = maxOf(
        intensities[MuscleGroup.FULL_BODY] ?: 0f,
        intensities[MuscleGroup.CARDIO] ?: 0f
    ) * WHOLE_BODY_SCALE

    private fun regions(paths: Map<MuscleGroup, Path>) = paths.mapNotNull { (muscle, path) ->
        val intensity = maxOf(intensities[muscle] ?: 0f, wholeBody)
        if (intensity <= 0f) return@mapNotNull null
        path to textureOverlay(muscleTint(blue, intensity), 1f)
    }

    val front = regions(MuscleRegions.anterior)
    val back = regions(MuscleRegions.posterior)
}

@Composable
private fun rememberAnatomy(intensities: Map<MuscleGroup, Float>): AnatomyDrawing {
    val resources = LocalContext.current.resources
    val blue = LocalCarbonLiftColors.current.primaryBlue
    return remember(intensities, blue) { AnatomyDrawing(anatomyTexture(resources), blue, intensities) }
}

private fun DrawScope.drawRegions(regions: List<Pair<Path, ColorFilter>>, brush: ShaderBrush) {
    for ((path, tint) in regions) {
        drawPath(path, brush, colorFilter = tint)
        drawPath(path, brush, colorFilter = muscleShadow)
    }
}

private enum class View { FRONT, BACK, BOTH }

private fun DrawScope.drawAnatomy(
    drawing: AnatomyDrawing,
    center: Offset,
    zoom: Float,
    view: View = View.BOTH
) {
    withTransform({
        translate(size.width / 2f - center.x * zoom, size.height / 2f - center.y * zoom)
        scale(zoom, zoom, pivot = Offset.Zero)
    }) {
        val width = drawing.texture.width.toFloat()
        val left = if (view == View.BACK) width / 2f else 0f
        val right = if (view == View.FRONT) width / 2f else width
        clipRect(left, 0f, right, drawing.texture.height.toFloat()) {
            drawImage(drawing.texture)
            if (view != View.BACK) {
                drawRegions(drawing.front, drawing.brush)
            }
            if (view != View.FRONT) {
                drawRegions(drawing.back, drawing.brush)
            }
        }
    }
}

// Use the very same paths as the colored overlay, including their mirrored halves.
private val muscleHitAreas by lazy {
    (MuscleRegions.anterior.toList() + MuscleRegions.posterior.toList()).asReversed().map { (muscle, path) ->
        muscle to PathHitTester().apply { updatePath(path) }
    }
}

@Composable
fun MuscleBodyPair(
    muscleIntensities: Map<MuscleGroup, Float>,
    modifier: Modifier = Modifier,
    height: Dp = 155.dp,
    onMuscleClick: ((MuscleGroup) -> Unit)? = null
) {
    val drawing = rememberAnatomy(muscleIntensities)
    val center = Offset(drawing.texture.width / 2f, drawing.texture.height / 2f)
    val taps = if (onMuscleClick == null) Modifier else Modifier.pointerInput(onMuscleClick) {
        detectTapGestures { tap ->
            val zoom = size.height.toFloat() / drawing.texture.height
            val point = center + (tap - Offset(size.width / 2f, size.height / 2f)) / zoom
            muscleHitAreas.firstOrNull { (_, area) -> point in area }?.first?.let(onMuscleClick)
        }
    }
    Canvas(modifier.height(height).aspectRatio(0.88f).then(taps)) {
        drawAnatomy(drawing, center, size.height / drawing.texture.height)
    }
}

/** Center the circular crop on the selected muscle, using the same contours as the full view. */
@Composable
fun MuscleAvatarBadge(
    muscle: MuscleGroup,
    modifier: Modifier = Modifier,
    secondaryMuscles: List<MuscleGroup> = emptyList()
) {
    val colors = LocalCarbonLiftColors.current
    val highlights = remember(muscle, secondaryMuscles) {
        exerciseMuscleHighlights(muscle, secondaryMuscles)
    }
    val drawing = rememberAnatomy(highlights)
    val rear = when (muscle) {
        MuscleGroup.TRAPS, MuscleGroup.TRICEPS, MuscleGroup.CALVES -> true
        else -> muscle !in MuscleRegions.anterior && muscle in MuscleRegions.posterior
    }
    val regions = if (rear) MuscleRegions.posterior else MuscleRegions.anterior
    val bounds = regions[muscle]?.getBounds()
    Canvas(modifier.clip(CircleShape)) {
        drawCircle(colors.surface)
        val center = bounds?.center ?: Offset(MuscleRegions.FRONT, drawing.texture.height / 2f)
        val span = if (bounds == null) {
            drawing.texture.height * 1.04f
        } else {
            maxOf(bounds.width, bounds.height, 270f) * 1.35f
        }
        drawAnatomy(drawing, center, size.minDimension / span, if (rear) View.BACK else View.FRONT)
        drawCircle(color = colors.divider, style = Stroke(width = 0.75.dp.toPx()))
    }
}
