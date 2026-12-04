package io.github.boulea7.cloudbreath.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * BreathMotion: the cloud scale / glow envelope is a pure phase-progress
 * function with the SPEC 4.1 endpoints and the SPEC 8 reduced-motion curve.
 */
class BreathMotionTest {

    private fun assertEqualsDelta(expected: Double, actual: Double) =
        assertEquals(expected, actual, 1e-9)

    @Test
    fun inhaleEndpointsMatchSpecScaleAndGlow() {
        // p=0: contracted/dim.
        assertEqualsDelta(0.0, BreathMotion.fullness(Phase.INHALE, 0.0))
        assertEqualsDelta(BreathMotion.SCALE_MIN, BreathMotion.scaleFor(Phase.INHALE, 0.0))
        assertEqualsDelta(BreathMotion.GLOW_ALPHA_MIN, BreathMotion.glowAlphaFor(Phase.INHALE, 0.0))

        // p=1: expanded/bright (scale 1.10, glow 1.00).
        assertEqualsDelta(1.0, BreathMotion.fullness(Phase.INHALE, 1.0))
        assertEqualsDelta(BreathMotion.SCALE_MAX, BreathMotion.scaleFor(Phase.INHALE, 1.0))
        assertEqualsDelta(BreathMotion.GLOW_ALPHA_MAX, BreathMotion.glowAlphaFor(Phase.INHALE, 1.0))
    }

    @Test
    fun inhaleMidpointUsesSineEase() {
        // At p=0.5 the sine ease is ~0.5 -> scale 0.99, glow 0.725.
        assertEqualsDelta(0.5, BreathMotion.fullness(Phase.INHALE, 0.5))
        assertEqualsDelta(0.99, BreathMotion.scaleFor(Phase.INHALE, 0.5))
        assertEqualsDelta(0.725, BreathMotion.glowAlphaFor(Phase.INHALE, 0.5))
    }

    @Test
    fun exhaleIsReverseOfInhale() {
        // Exhale starts full and ends empty.
        assertEqualsDelta(1.0, BreathMotion.fullness(Phase.EXHALE, 0.0))
        assertEqualsDelta(BreathMotion.SCALE_MAX, BreathMotion.scaleFor(Phase.EXHALE, 0.0))
        assertEqualsDelta(0.0, BreathMotion.fullness(Phase.EXHALE, 1.0))
        assertEqualsDelta(BreathMotion.SCALE_MIN, BreathMotion.scaleFor(Phase.EXHALE, 1.0))
        // Mid-exhale matches mid-inhale envelope value.
        assertEqualsDelta(0.5, BreathMotion.fullness(Phase.EXHALE, 0.5))
        assertEqualsDelta(0.99, BreathMotion.scaleFor(Phase.EXHALE, 0.5))
    }

    @Test
    fun holdPhasesPinEndpoints() {
        // HOLD_IN keeps the expanded endpoint at any progress.
        for (p in listOf(0.0, 0.25, 0.5, 0.9, 1.0)) {
            assertEqualsDelta(1.0, BreathMotion.fullness(Phase.HOLD_IN, p))
            assertEqualsDelta(BreathMotion.SCALE_MAX, BreathMotion.scaleFor(Phase.HOLD_IN, p))
        }
        // HOLD_OUT keeps the contracted endpoint.
        for (p in listOf(0.0, 0.25, 0.5, 0.9, 1.0)) {
            assertEqualsDelta(0.0, BreathMotion.fullness(Phase.HOLD_OUT, p))
            assertEqualsDelta(BreathMotion.SCALE_MIN, BreathMotion.scaleFor(Phase.HOLD_OUT, p))
        }
    }

    @Test
    fun normalInhaleScaleIsMonotonic() {
        var previous = BreathMotion.scaleFor(Phase.INHALE, 0.0)
        for (i in 1..20) {
            val p = i / 20.0
            val current = BreathMotion.scaleFor(Phase.INHALE, p)
            assertTrue("scale must increase at p=$p: $previous -> $current", current > previous)
            previous = current
        }
        // Exhale is strictly decreasing.
        previous = BreathMotion.scaleFor(Phase.EXHALE, 0.0)
        for (i in 1..20) {
            val p = i / 20.0
            val current = BreathMotion.scaleFor(Phase.EXHALE, p)
            assertTrue("scale must decrease at p=$p: $previous -> $current", current < previous)
            previous = current
        }
    }

    @Test
    fun reducedMotionUsesLinearCurveAndSmallerAmplitude() {
        // Linear fullness at midpoint = 0.5 -> scale 0.88 + 0.10*0.5 = 0.93.
        assertEqualsDelta(0.5, BreathMotion.fullness(Phase.INHALE, 0.5, reduceMotion = true))
        assertEqualsDelta(0.93, BreathMotion.scaleFor(Phase.INHALE, 0.5, reduceMotion = true))
        // Endpoints: floor 0.88 and reduced max 0.98 (amplitude 0.10).
        assertEqualsDelta(0.88, BreathMotion.scaleFor(Phase.INHALE, 0.0, reduceMotion = true))
        assertEqualsDelta(0.98, BreathMotion.scaleFor(Phase.INHALE, 1.0, reduceMotion = true))
        assertEqualsDelta(0.88, BreathMotion.scaleFor(Phase.EXHALE, 1.0, reduceMotion = true))
        assertEqualsDelta(0.98, BreathMotion.scaleFor(Phase.EXHALE, 0.0, reduceMotion = true))

        // Reduced inhale is linear: scale at p=0.25 is exactly 0.905.
        assertEqualsDelta(0.905, BreathMotion.scaleFor(Phase.INHALE, 0.25, reduceMotion = true))
        // Normal sine at p=0.25 is not linear (e < 0.25 due to slow start).
        val normalAtQuarter = BreathMotion.scaleFor(Phase.INHALE, 0.25, reduceMotion = false)
        assertTrue(normalAtQuarter < 0.88 + 0.22 * 0.25)
    }

    @Test
    fun progressIsClampedAndReadyScaleIsSpecConstant() {
        // Out-of-range progress clamps to the nearest endpoint.
        assertEqualsDelta(BreathMotion.SCALE_MAX, BreathMotion.scaleFor(Phase.INHALE, 1.5))
        assertEqualsDelta(BreathMotion.SCALE_MIN, BreathMotion.scaleFor(Phase.INHALE, -0.5))
        assertEqualsDelta(BreathMotion.SCALE_MIN, BreathMotion.scaleFor(Phase.EXHALE, 1.5))
        assertEquals(0.92, BreathMotion.READY_SCALE, 1e-12)
    }

    @Test
    fun readyPreviewEndpointsRestAtContractedPose() {
        // Cycle start and end are both the idle contracted pose (seamless loop).
        assertEquals(0.92f, BreathMotion.readyPreviewScale(0f), 1e-6f)
        assertEquals(0.92f, BreathMotion.readyPreviewScale(1f), 1e-6f)
        assertEqualsDelta(0.62, BreathMotion.readyPreviewGlow(0f))
        assertEqualsDelta(0.62, BreathMotion.readyPreviewGlow(1f))
    }

    @Test
    fun readyPreviewPeaksAtInhaleExhaleBoundary() {
        val boundary = BreathMotion.READY_PREVIEW_INHALE_MS.toFloat() /
            BreathMotion.READY_PREVIEW_PERIOD_MS
        // At 5.5 s of the 10.9 s cycle the inhale is complete: scale 1.00,
        // glow 0.85 (the upper band endpoints).
        assertEquals(1.00f, BreathMotion.readyPreviewScale(boundary), 1e-6f)
        assertEqualsDelta(0.85, BreathMotion.readyPreviewGlow(boundary))
    }

    @Test
    fun readyPreviewStaysInsideSpecBandsAcrossTheCycle() {
        var maxScale = 0f
        var minScale = 2f
        var maxGlow = 0.0
        var minGlow = 2.0
        for (i in 0..100) {
            val p = i / 100f
            val scale = BreathMotion.readyPreviewScale(p)
            val glow = BreathMotion.readyPreviewGlow(p)
            maxScale = maxOf(maxScale, scale)
            minScale = minOf(minScale, scale)
            maxGlow = maxOf(maxGlow, glow)
            minGlow = minOf(minGlow, glow)
            assertTrue("scale out of [0.92,1.00] at p=$p: $scale", scale in 0.92f..1.00f)
            assertTrue("glow out of [0.62,0.85] at p=$p: $glow", glow in 0.62..0.85)
        }
        // The 0.01 grid misses the exact 5.5/10.9 peak (covered exactly by
        // readyPreviewPeaksAtInhaleExhaleBoundary); the sampled scan must still
        // reach within 1e-3 of the band maxima, while the endpoints are hit
        // exactly at p=0 and p=1.
        assertEquals(1.00f, maxScale, 1e-3f)
        assertEquals(0.92f, minScale, 1e-6f)
        assertEquals(0.85, maxGlow, 1e-3)
        assertEqualsDelta(0.62, minGlow)
    }

    @Test
    fun readyPreviewProgressIsClamped() {
        assertEquals(0.92f, BreathMotion.readyPreviewScale(-0.4f), 1e-6f)
        assertEquals(0.92f, BreathMotion.readyPreviewScale(1.7f), 1e-6f)
        assertEqualsDelta(0.62, BreathMotion.readyPreviewGlow(2.0f))
    }
}
