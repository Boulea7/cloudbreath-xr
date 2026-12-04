package io.github.boulea7.cloudbreath.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Original monochrome vector marks for Cloudbreath (SPEC §8 visual red line:
 * icons are verified PicoIcons vectors or self-drawn single-color vectors;
 * never emoji). Every vector is drawn in black and tinted at the call site via
 * the PICO [com.pico.spatial.ui.design.Icon] `tint` parameter.
 */
object CloudbreathIcons {

    /** Original soft cloud brand mark (filled silhouette). */
    val CloudBrand: ImageVector = ImageVector.Builder(
        name = "CloudbreathCloudBrand",
        defaultWidth = 32.dp,
        defaultHeight = 32.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(6.5f, 18.5f)
            curveTo(3.9f, 18.5f, 2f, 16.5f, 2f, 14.1f)
            curveTo(2f, 11.9f, 3.7f, 10.1f, 5.9f, 9.8f)
            curveTo(6.6f, 7.1f, 8.9f, 5.2f, 11.7f, 5.2f)
            curveTo(14.6f, 5.2f, 17f, 7.4f, 17.4f, 10.2f)
            curveTo(19.6f, 10.5f, 21.5f, 12.2f, 21.5f, 14.4f)
            curveTo(21.5f, 16.7f, 19.7f, 18.5f, 17.4f, 18.5f)
            close()
        }
    }.build()

    /** Calendar glyph for the journal window entry / title. */
    val Calendar: ImageVector = ImageVector.Builder(
        name = "CloudbreathCalendar",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.7f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(6f, 4.5f)
            lineTo(18f, 4.5f)
            quadTo(20.5f, 4.5f, 20.5f, 7f)
            lineTo(20.5f, 18f)
            quadTo(20.5f, 20.5f, 18f, 20.5f)
            lineTo(6f, 20.5f)
            quadTo(3.5f, 20.5f, 3.5f, 18f)
            lineTo(3.5f, 7f)
            quadTo(3.5f, 4.5f, 6f, 4.5f)
            close()
            moveTo(8f, 2.8f)
            lineTo(8f, 6.6f)
            moveTo(16f, 2.8f)
            lineTo(16f, 6.6f)
            moveTo(3.5f, 9.2f)
            lineTo(20.5f, 9.2f)
        }
        // Day marks.
        path(fill = SolidColor(Color.Black)) {
            moveTo(7f, 12.4f)
            lineTo(9.2f, 12.4f)
            lineTo(9.2f, 14.6f)
            lineTo(7f, 14.6f)
            close()
            moveTo(10.9f, 12.4f)
            lineTo(13.1f, 12.4f)
            lineTo(13.1f, 14.6f)
            lineTo(10.9f, 14.6f)
            close()
            moveTo(14.8f, 12.4f)
            lineTo(17f, 12.4f)
            lineTo(17f, 14.6f)
            lineTo(14.8f, 14.6f)
            close()
        }
    }.build()

    /** Rain channel: small cloud with three falling drops. */
    val Rain: ImageVector = ImageVector.Builder(
        name = "CloudbreathRain",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.7f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(7f, 10.6f)
            curveTo(4.8f, 10.6f, 3f, 9f, 3f, 7f)
            curveTo(3f, 5.2f, 4.4f, 3.8f, 6.2f, 3.7f)
            curveTo(6.9f, 2.3f, 8.3f, 1.5f, 9.9f, 1.5f)
            curveTo(12f, 1.5f, 13.7f, 3.1f, 13.9f, 5.1f)
            curveTo(15.9f, 5.3f, 17.5f, 6.8f, 17.5f, 8.7f)
            curveTo(17.5f, 9.7f, 16.7f, 10.6f, 15.6f, 10.6f)
            close()
            moveTo(7.2f, 13.4f)
            lineTo(6.2f, 17.2f)
            moveTo(12f, 13.4f)
            lineTo(11f, 17.2f)
            moveTo(16.8f, 13.4f)
            lineTo(15.8f, 17.2f)
        }
    }.build()

    /** Forest birds channel: two simple gulls in flight. */
    val Birds: ImageVector = ImageVector.Builder(
        name = "CloudbreathBirds",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(2.5f, 9.5f)
            quadTo(7.2f, 4.6f, 12f, 9.5f)
            quadTo(16.8f, 4.6f, 21.5f, 9.5f)
            moveTo(13f, 16.5f)
            quadTo(15.5f, 13.8f, 18f, 16.5f)
            quadTo(20.5f, 13.8f, 23f, 16.5f)
        }
    }.build()

    /** Wind channel: three curling horizontal gusts. */
    val Wind: ImageVector = ImageVector.Builder(
        name = "CloudbreathWind",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.7f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(2.5f, 7f)
            lineTo(15f, 7f)
            quadTo(18.5f, 7f, 18.5f, 4.5f)
            quadTo(18.5f, 2f, 16f, 2f)
            quadTo(14.2f, 2f, 13.6f, 3.6f)
            moveTo(2.5f, 12f)
            lineTo(19f, 12f)
            quadTo(22f, 12f, 22f, 14.5f)
            quadTo(22f, 17f, 19.5f, 17f)
            quadTo(17.7f, 17f, 17.1f, 15.4f)
            moveTo(2.5f, 17f)
            lineTo(11f, 17f)
            quadTo(13.5f, 17f, 13.5f, 15f)
            quadTo(13.5f, 13f, 11.5f, 13f)
        }
    }.build()

    /**
     * Bold rounded check for calendar check-in cells and record tags. The
     * 14dp PicoIcons.Outlined.Check rendered as a thin "⌄"-like tick at
     * screenshot scale; this single 2.6vp round-capped path stays a clear
     * check at 16-18dp. Drawn black and tinted at the call site.
     */
    val CheckBold: ImageVector = ImageVector.Builder(
        name = "CloudbreathCheckBold",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.6f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(5f, 12.5f)
            lineTo(10f, 17.5f)
            lineTo(19f, 7f)
        }
    }.build()
}
