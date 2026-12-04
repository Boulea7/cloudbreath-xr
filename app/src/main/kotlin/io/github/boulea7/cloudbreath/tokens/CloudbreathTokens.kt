package io.github.boulea7.cloudbreath.tokens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Cloudbreath design tokens — the app's single theme source (SPEC §3 / §5 / §8).
 *
 * The material language is the white liquid-glass v1 kit
 * (`pico-design-lab/glass/v1/compose/GlassTokens.kt`): warm milk-white paper
 * surfaces, calibrated warm ink text (>= 4.5:1 on glass), concentric radii,
 * 1dp reflective gradient rims and warm low-alpha hairlines. The single brand
 * accent is changed from the kit's clay orange to a calm mist cloud blue that
 * matches the original cloud-flower launcher mark.
 *
 * Hard ergonomics carried from the starter: every interactive target is at
 * least 60.dp, adjacent controls are >= 16.dp apart and destructive groups
 * keep a 24.dp gap. There are no black / dark-grey solid strokes anywhere;
 * glass edges are the [EdgeLight] gradient rim only.
 */
object CloudbreathTokens {

    // ------------------------------------------------------------------
    // 1. Spatial ergonomics geometry
    // ------------------------------------------------------------------
    val HitMin: Dp = 60.dp
    val GapMin: Dp = 16.dp
    val DestructiveGap: Dp = 24.dp
    val SectionGap: Dp = 24.dp
    val WindowPadding: Dp = 24.dp
    val CardPadding: Dp = 20.dp
    val PanelPadding: Dp = 16.dp
    val SubwindowWidth: Dp = 360.dp

    /**
     * Independent journal second window default size (SPEC 5.2). The actual
     * [com.pico.spatial.ui.foundation.dsl.WindowContainerSize] is declared in
     * `Main.kt` (760x980dp); these tokens mirror it for documentation / tests
     * and must stay in sync with the `w760dp-h980dp-xhdpi` screenshot qualifier.
     */
    val JournalWidth: Dp = 760.dp
    val JournalHeight: Dp = 980.dp

    /** Main window default planar size from the manifest metadata (SPEC 5.1). */
    val MainWindowWidth: Dp = 1120.dp
    val MainWindowHeight: Dp = 680.dp

    // ------------------------------------------------------------------
    // 2. Concentric radii (outer window -> panel -> card -> control)
    // ------------------------------------------------------------------
    val RadiusWindow: Dp = 32.dp
    val RadiusPanel: Dp = 22.dp
    val RadiusCard: Dp = 20.dp
    val RadiusControl: Dp = 16.dp
    val RadiusCell: Dp = 14.dp
    val RadiusPill: Dp = 999.dp

    // ------------------------------------------------------------------
    // 3. Warm milk-white liquid glass surfaces (ARGB from GlassTokens)
    // ------------------------------------------------------------------
    /** Main reading window, ~86% warm milk white over the passthrough room. */
    val GlassWindow: Color = Color(0xDBFCFAF5)
    /** Opaque variant used by the Reduce-transparency accessibility switch. */
    val GlassWindowOpaque: Color = Color(0xFFFDFBF7)
    /** In-panel cards / rows, ~72% white. */
    val GlassCard: Color = Color(0xB8FFFDF8)
    /** Generic light glass surface for secondary cards / buttons. */
    val GlassSurface: Color = Color(0xFFF4F1EA)
    /** Elevated subwindow / modal surface, ~94%. */
    val GlassElevated: Color = Color(0xF0FDFBF7)
    val GlassElevatedOpaque: Color = Color(0xFFFDFBF7)
    /** Secondary control fill (buttons / segmented tracks). */
    val GlassControl: Color = Color(0xFFF1EDE3)
    val GlassControlOpaque: Color = Color(0xFFF4F1EA)
    /** Bottom Augment chrome pill. */
    val GlassPill: Color = Color(0xCCFDFBF7)
    /** Modal scrim — warm low-alpha, never pure black. */
    val Scrim: Color = Color(0x423A3226)

    /** Softbox reflection from the upper left. */
    val FaceLight: Brush = Brush.linearGradient(
        0f to Color.White.copy(alpha = .42f),
        .42f to Color.Transparent,
        .76f to Color.Transparent,
        1f to Color(0x22DCEBFF),
    )

    /**
     * 1dp reflective rim: hard top-left highlight -> near-transparent middle ->
     * cool cloud-blue bounce at the bottom-right. This is the only "border"
     * allowed on glass surfaces.
     */
    val EdgeLight: Brush = Brush.linearGradient(
        0f to Color.White,
        .16f to Color.White.copy(alpha = .85f),
        .40f to Color.White.copy(alpha = .12f),
        .56f to Color.Transparent,
        .75f to Color.Transparent,
        1f to Color(0x90B9C8FF),
    )

    /** Rim brush for a selected cloud-blue card (white -> cloud blue). */
    val SelectedRim: Brush = Brush.linearGradient(
        0f to Color.White.copy(alpha = .95f),
        .5f to Color.White.copy(alpha = .25f),
        1f to Color(0xCCB9C8FF),
    )

    // ------------------------------------------------------------------
    // 4. Warm ink text (contrast-checked on milk glass, SPEC §8)
    // ------------------------------------------------------------------
    val TextPrimary: Color = Color(0xFF23201A)
    val TextSecondary: Color = Color(0xFF4C463C)
    val TextMuted: Color = Color(0xFF6B6354)
    val TextOnAccent: Color = Color(0xFFFFFFFF)

    // ------------------------------------------------------------------
    // 5. Mist cloud-blue brand accent (replaces the kit's clay orange)
    // ------------------------------------------------------------------
    /** Primary action / selected fill; white text on it is ~5:1. */
    val AccentSurface: Color = Color(0xFF4A63E8)
    val AccentSurfacePressed: Color = Color(0xFF3A52C9)
    val AccentStrong: Color = Color(0xFF2F44B0)
    /** Deep cloud-blue text / icons on light surfaces. */
    val AccentInk: Color = Color(0xFF3D55D6)
    /** Soft 12% cloud-blue wash for tiles / tracks. */
    val AccentSoft: Color = Color(0x1F4A63E8)
    val AccentSoftStrong: Color = Color(0x334A63E8)
    val CloudBlueLight: Color = Color(0xFF8FA6FF)
    val CloudGlow: Color = Color(0xFFC9D8FF)

    /** Today ring gradient on the calendar. */
    val TodayRing: Brush = Brush.linearGradient(
        0f to Color(0xFF8FA6FF),
        1f to Color(0xFF3D55D6),
    )

    // ------------------------------------------------------------------
    // 6. Semantic surfaces (soft, no dark strokes)
    // ------------------------------------------------------------------
    val OkSurface: Color = Color(0xFFE3F2E8)
    val OkInk: Color = Color(0xFF2F6B45)
    val DangerSurface: Color = Color(0xFFF6E4DF)
    val DangerInk: Color = Color(0xFFB2402F)

    /** Warm low-alpha hairlines / tracks (never black borders). */
    val Hairline: Color = Color(0x245E5240)
    val HairlineStrong: Color = Color(0x385E5240)
    val Track: Color = Color(0x215E5240)
    val ProgressTrack: Color = Color(0x264A63E8)

    // ------------------------------------------------------------------
    // 7. Calendar intensity tiers (opaque milk->cloud-blue ramp, five bands SPEC 6.2)
    // ------------------------------------------------------------------
    //
    // The fills are PRE-BLENDED over the opaque milk card base (#FFFDF8) so the
    // cell background is an opaque color in both glass and Reduce-transparency
    // modes (the old translucent 0x66/0x99 accent fills composited to ~#B6BFF1
    // / ~#92A0EE over the opaque card, where white numerals failed WCAG AA at
    // ~1.8-2.5:1). The ramp stops match the old alpha bands (15/25/40/60% accent
    // over milk). Dark warm ink (#23201A) stays >= 6.6:1 on the strongest stop
    // (#92A1EE), so day numbers and check marks use TextPrimary on every tier.
    fun calendarTierFill(tier: Int): Color = when (tier.coerceIn(0, 4)) {
        0 -> Color.Transparent
        1 -> Color(0xFFE4E6F6) // 1-4 counted minutes  (~15% accent over milk)
        2 -> Color(0xFFD2D6F4) // 5-9                    (~25%)
        3 -> Color(0xFFB7BFF2) // 10-19                  (~40%)
        else -> Color(0xFF92A1EE) // >= 20               (~60%)
    }

    /**
     * Check mark tint per tier. All filled tiers are opaque light-to-mid blue
     * with dark ink contrast >= 6:1; white is reserved for a full AccentSurface
     * fill (not used by this ramp).
     */
    fun calendarCheckTint(tier: Int): Color = TextPrimary

    // ------------------------------------------------------------------
    // 8. Original cloud palette (Compose Canvas stage)
    // ------------------------------------------------------------------
    val CloudWhiteTop: Color = Color(0xFFFFFFFF)
    /** Mid cool-white stop for the three-stage cloud body volume gradient. */
    val CloudWhiteMid: Color = Color(0xFFF4F8FF)
    val CloudWhiteBottom: Color = Color(0xFFE9F0FC)
    val CloudShade: Color = Color(0x144A63E8)
    val CloudRim: Color = Color(0xFFDCE8FF)
    /** Neutral warm-grey contact shadow under the cloud (replaces the blue "puddle"). */
    val CloudContactShade: Color = Color(0xFF5E5240)
    val CloudHaloInner: Color = Color(0xE6FFFFFF)
    val CloudHaloOuter: Color = Color(0x59C9D8FF)

    // ------------------------------------------------------------------
    // 9. Calm spatial typography scale (Medium+; >= 15.sp metadata)
    // ------------------------------------------------------------------
    val DisplaySize: TextUnit = 34.sp
    val TitleSize: TextUnit = 22.sp
    val SectionSize: TextUnit = 18.sp
    val BodySize: TextUnit = 17.sp
    val MetaSize: TextUnit = 15.sp
    val PhaseCountSize: TextUnit = 44.sp
    val MetricNumberSize: TextUnit = 30.sp
    val MonthTitleSize: TextUnit = 20.sp
    val CalendarDaySize: TextUnit = 16.sp

    val BodyWeight: FontWeight = FontWeight.Medium
    val StrongWeight: FontWeight = FontWeight.SemiBold

    /** Multiply a base sp token by the user's three-step text scale. */
    fun scaled(base: TextUnit, textScale: Float): TextUnit =
        (base.value * textScale.coerceIn(1f, 1.3f)).sp

    // ------------------------------------------------------------------
    // 10. Motion (decorative springs; the breath cloud is engine-driven)
    // ------------------------------------------------------------------
    const val PHASE_FADE_MS: Int = 220
    const val AUDIO_FADE_IN_MS: Int = 800
    const val AUDIO_FADE_OUT_MS: Int = 600

    fun <T> contentSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )
}

/** Enforces the 60.dp x 60.dp eye-gaze + pinch minimum hit target. */
fun Modifier.spatialHitTarget(): Modifier =
    this.sizeIn(minWidth = CloudbreathTokens.HitMin, minHeight = CloudbreathTokens.HitMin)

/**
 * White liquid-glass surface: soft warm shadow, clipped milk fill, upper-left
 * softbox and the 1dp reflective gradient rim. With [opaque] (Reduce
 * transparency) it renders a solid near-white fill; the opaque branch still
 * keeps the soft elevation shadow and a 1dp warm hairline border (V10/G3: the
 * old early return dropped both edge definition and shadow, which made the
 * reduce-transparency detail-5 frame look flat). Never draws a black /
 * dark-grey stroke.
 */
fun Modifier.cloudGlassSurface(
    shape: Shape = RoundedCornerShape(CloudbreathTokens.RadiusPanel),
    fill: Color = CloudbreathTokens.GlassSurface,
    opaque: Boolean = false,
    rim: Brush = CloudbreathTokens.EdgeLight,
): Modifier {
    if (opaque) {
        return this
            .shadow(
                elevation = 1.dp,
                shape = shape,
                clip = false,
                // Same calibrated cool shadow colors as the translucent path;
                // the spec's 10-digit literals collapse to these ARGB values.
                ambientColor = Color(0x221B2A4A),
                spotColor = Color(0x2A1B2A4A),
            )
            .clip(shape)
            .background(fill.copy(alpha = 1f))
            .border(width = 1.dp, color = CloudbreathTokens.HairlineStrong, shape = shape)
    }
    return this
        .shadow(2.dp, shape, clip = false, ambientColor = Color(0x221B2A4A), spotColor = Color(0x2A1B2A4A))
        .clip(shape)
        .background(fill)
        .background(CloudbreathTokens.FaceLight)
        .border(width = 1.dp, brush = rim, shape = shape)
}
