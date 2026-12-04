package io.github.boulea7.cloudbreath.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
 * luminous halo, a three-stage volume body, layered rim light and a warm
 * contact shadow.
 *
 * While a session is active the deformation is a pure function of the engine
 * [frame] (SPEC §4.1): scale and halo alpha derive from [BreathMotion] using
 * the current phase progress, so pause / resume / background return never
 * desynchronise the cloud. In READY (and motion enabled) a slow 10.9 s
 * resonant-style preview breath runs via [BreathMotion.readyPreviewScale] /
 * [BreathMotion.readyPreviewGlow]; it is decorative and never touches session
 * time, cues or check-ins. READY with reduced motion and COMPLETED rest at the
 * static idle pose ([BreathMotion.READY_SCALE] ≈ 0.92, glow 0.72).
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
    val readyPreview = status == SessionStatus.READY && !reduceMotion

    // Linear 0..1 cycle driver; the sine inhale/exhale envelope is applied by
    // the pure BreathMotion preview mappers so the animation spec stays trivial
    // and the envelope is unit-tested.
    val previewProgress = if (readyPreview) {
        val transition = rememberInfiniteTransition(label = "readyCloudPreview")
        val progress by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = BreathMotion.READY_PREVIEW_PERIOD_MS.toInt(),
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "readyPreviewProgress",
        )
        progress
    } else {
        0f
    }

    val scale: Float = when {
        active && frame != null ->
            BreathMotion.scaleFor(frame.phase, frame.phaseProgress, reduceMotion).toFloat()
        readyPreview -> BreathMotion.readyPreviewScale(previewProgress)
        else -> BreathMotion.READY_SCALE.toFloat()
    }
    val glowAlpha: Double = when {
        active && frame != null ->
            BreathMotion.glowAlphaFor(frame.phase, frame.phaseProgress, reduceMotion)
        readyPreview -> BreathMotion.readyPreviewGlow(previewProgress)
        else -> 0.72
    }

    Canvas(
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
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

    // 3. Body fill: three-stage vertical gradient — bright white top, a cool
    //    light mid stop and a shaded cool bottom — widening the light/shadow
    //    span for real volume (U1 / C1-C4 alignment with the icon cloud).
    drawPath(
        path = cloud,
        brush = Brush.verticalGradient(
            colors = listOf(
                CloudbreathTokens.CloudWhiteTop,
                CloudbreathTokens.CloudWhiteMid,
                CloudbreathTokens.CloudWhiteBottom,
            ),
            startY = y(20f),
            endY = y(73f),
        ),
    )

    // 4. Puff highlights: larger radial soft spots with stronger contrast,
    //    biased to the upper-left lit face.
    val highlight = Brush.radialGradient(
        colors = listOf(Color.White.copy(alpha = 0.9f), Color.White.copy(alpha = 0f)),
    )
    listOf(
        Triple(40f, 32f, 18f),
        Triple(59f, 31f, 19f),
        Triple(77f, 44f, 14f),
    ).forEach { (hx, hy, hr) ->
        val r = hr * scaleUnit
        drawCircle(
            brush = highlight,
            radius = r,
            center = Offset(x(hx), y(hy)),
        )
    }

    // 4b. Faint cool bounce light on the right / lower-right lobe (alpha <=
    //     0.18), matching the store icon cloud's #C9D8FF reflected base.
    val bounce = Brush.radialGradient(
        colors = listOf(
            CloudbreathTokens.CloudGlow.copy(alpha = 0.18f),
            CloudbreathTokens.CloudGlow.copy(alpha = 0f),
        ),
    )
    drawCircle(
        brush = bounce,
        radius = 17f * scaleUnit,
        center = Offset(x(81f), y(53f)),
    )

    // 5. Ground shadow stack: a larger, fainter cool-blue reflection ellipse
    //    underneath, then the neutral warm-grey contact-shade core. Both are
    //    squashed to flat ellipses (scaleY 0.28 / 0.30) with three-stop radial
    //    alpha ramps so every edge feathers to transparent; the warm core
    //    replaces the old blue "water puddle" (V06 / C3).
    scale(scaleX = 1f, scaleY = 0.28f, pivot = Offset(x(50f), y(68f))) {
        drawCircle(
            brush = Brush.radialGradient(
                center = Offset(x(50f), y(68f)),
                radius = 34f * scaleUnit,
                colors = listOf(
                    CloudbreathTokens.CloudShade.copy(alpha = 0.08f),
                    CloudbreathTokens.CloudShade.copy(alpha = 0.03f),
                    Color.Transparent,
                ),
            ),
            radius = 34f * scaleUnit,
            center = Offset(x(50f), y(68f)),
        )
    }
    scale(scaleX = 1f, scaleY = 0.30f, pivot = Offset(x(50f), y(68f))) {
        drawCircle(
            brush = Brush.radialGradient(
                center = Offset(x(50f), y(68f)),
                radius = 30f * scaleUnit,
                colors = listOf(
                    CloudbreathTokens.CloudContactShade.copy(alpha = 0.16f),
                    CloudbreathTokens.CloudContactShade.copy(alpha = 0.05f),
                    Color.Transparent,
                ),
            ),
            radius = 30f * scaleUnit,
            center = Offset(x(50f), y(68f)),
        )
    }

    // 6. Rim light in three layers along the same silhouette: a wide 6dp
    //    feathered cool outer glow (10%), a 2dp mid edge (16%), and a final
    //    1.2dp asymmetric linear stroke — bright white at the upper-left,
    //    fading to faint CloudRim at the lower-right. This removes the
    //    uniform-width "vector sticker" outline (V05 / C2).
    drawPath(
        path = cloud,
        color = CloudbreathTokens.CloudRim.copy(alpha = 0.10f),
        style = Stroke(
            width = 6.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )
    drawPath(
        path = cloud,
        color = CloudbreathTokens.CloudRim.copy(alpha = 0.16f),
        style = Stroke(
            width = 2.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )
    drawPath(
        path = cloud,
        brush = Brush.linearGradient(
            start = Offset(x(10f), y(24f)),
            end = Offset(x(92f), y(72f)),
            colors = listOf(
                Color.White.copy(alpha = 0.9f),
                CloudbreathTokens.CloudRim.copy(alpha = 0.22f),
            ),
        ),
        style = Stroke(
            width = 1.2.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )
}
