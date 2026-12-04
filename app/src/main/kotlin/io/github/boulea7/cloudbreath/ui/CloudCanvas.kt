package io.github.boulea7.cloudbreath.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import io.github.boulea7.cloudbreath.core.BreathFrame
import io.github.boulea7.cloudbreath.core.BreathMotion
import io.github.boulea7.cloudbreath.core.SessionStatus
import io.github.boulea7.cloudbreath.tokens.CloudbreathTokens

/**
 * The Cloudbreath cloud: an original Compose Canvas soft-white cloud with a
 * luminous halo and a 1dp reflective rim.
 *
 * The deformation is a pure function of the engine [frame] (SPEC §4.1): scale
 * and halo alpha derive from [BreathMotion] using the current phase progress, so
 * pause / resume / background return never desynchronise the cloud. There is
 * no independent animation clock. In READY / COMPLETED the cloud rests at the
 * static idle pose ([BreathMotion.READY_SCALE] ≈ 0.92).
 *
 * The caller wraps this in the large gaze+pinch hit surface; this composable is
 * purely visual.
 */
@Composable
fun BreathCloud(
    frame: BreathFrame?,
    status: SessionStatus,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val active = status == SessionStatus.RUNNING || status == SessionStatus.PAUSED
    val scale = if (active && frame != null) {
        BreathMotion.scaleFor(frame.phase, frame.phaseProgress, reduceMotion)
    } else {
        BreathMotion.READY_SCALE
    }
    val glowAlpha = if (active && frame != null) {
        BreathMotion.glowAlphaFor(frame.phase, frame.phaseProgress, reduceMotion)
    } else {
        0.72
    }

    Canvas(
        modifier = modifier.graphicsLayer {
            scaleX = scale.toFloat()
            scaleY = scale.toFloat()
            transformOrigin = TransformOrigin.Center
        },
    ) {
        drawCloudShape(glowAlpha = glowAlpha)
    }
}

/** Draws the halo + puffy cloud in coordinates relative to the canvas min side. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCloudShape(glowAlpha: Double) {
    val unit = size.minDimension
    val centerX = size.width / 2f
    // Bias the cloud slightly upward so the phase/countdown overlay at the
    // bottom of the hero box never overlaps the cloud body.
    val centerY = size.height * 0.42f
    val scaleUnit = unit / 100f

    fun x(v: Float): Float = centerX + (v - 50f) * scaleUnit
    fun y(v: Float): Float = centerY + (v - 50f) * scaleUnit

    // 1. Luminous halo (alpha follows breath fullness).
    val haloRadius = unit * 0.60f
    val haloCenter = Offset(centerX, centerY)
    val ga = glowAlpha.toFloat()
    drawCircle(
        brush = Brush.radialGradient(
            center = haloCenter,
            radius = haloRadius,
            colors = listOf(
                CloudbreathTokens.CloudHaloInner.copy(alpha = (0.30f + 0.55f * ga).coerceIn(0f, 1f)),
                CloudbreathTokens.CloudHaloOuter.copy(alpha = (0.10f + 0.30f * ga).coerceIn(0f, 1f)),
                Color.Transparent,
            ),
        ),
        radius = haloRadius,
        center = haloCenter,
    )

    // 2. Cloud silhouette: one smooth original path with three top puffs.
    val cloud = Path().apply {
        moveTo(x(22f), y(68f))
        cubicTo(x(30f), y(72.5f), x(70f), y(72.5f), x(78f), y(68f))
        cubicTo(x(88f), y(68f), x(94.5f), y(60f), x(92f), y(52f))
        cubicTo(x(90.5f), y(45f), x(85f), y(40f), x(78f), y(41f))
        cubicTo(x(77f), y(32f), x(69f), y(26f), x(60f), y(28f))
        cubicTo(x(56f), y(19.5f), x(44f), y(19.5f), x(40f), y(28f))
        cubicTo(x(31f), y(26f), x(23f), y(32f), x(22f), y(41f))
        cubicTo(x(15f), y(40f), x(9.5f), y(45f), x(8f), y(52f))
        cubicTo(x(5.5f), y(60f), x(12f), y(68f), x(22f), y(68f))
        close()
    }

    // 3. Body fill: vertical soft white -> cool cloud-white gradient.
    drawPath(
        path = cloud,
        brush = Brush.verticalGradient(
            colors = listOf(CloudbreathTokens.CloudWhiteTop, CloudbreathTokens.CloudWhiteBottom),
            startY = y(20f),
            endY = y(73f),
        ),
    )

    // 4. Puff highlights (soft radial white blobs) for volume.
    val highlight = Brush.radialGradient(
        colors = listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0f)),
    )
    listOf(
        Triple(42f, 33f, 15f),
        Triple(60f, 33f, 16f),
        Triple(78f, 45f, 11f),
    ).forEach { (hx, hy, hr) ->
        val r = hr * scaleUnit
        drawCircle(
            brush = highlight,
            radius = r,
            center = Offset(x(hx), y(hy)),
        )
    }

    // 5. Soft elliptical ground shadow for depth. A radial-gradient circle is
    //    squashed to a flat ellipse (scaleY 0.32 around its center) so the
    //    shade feathers to transparent at every edge; this replaces the old
    //    hard-edged drawOval that produced a sudden #DEE6FB "tray" band under
    //    the cloud. Coordinates use the same x()/y() unit system as the path.
    scale(scaleX = 1f, scaleY = 0.32f, pivot = Offset(x(50f), y(68f))) {
        drawCircle(
            brush = Brush.radialGradient(
                center = Offset(x(50f), y(68f)),
                radius = 27f * scaleUnit,
                colors = listOf(
                    CloudbreathTokens.CloudShade.copy(alpha = 0.22f),
                    CloudbreathTokens.CloudShade.copy(alpha = 0.08f),
                    Color.Transparent,
                ),
            ),
            radius = 27f * scaleUnit,
            center = Offset(x(50f), y(68f)),
        )
    }

    // 6. Reflective rim: gradient stroke, never a dark solid border.
    drawPath(
        path = cloud,
        brush = Brush.linearGradient(
            start = Offset(x(10f), y(24f)),
            end = Offset(x(92f), y(72f)),
            colors = listOf(
                Color.White.copy(alpha = 0.95f),
                Color.White.copy(alpha = 0.35f),
                CloudbreathTokens.CloudRim.copy(alpha = 0.85f),
            ),
        ),
        style = Stroke(
            width = 1.4.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )
}
