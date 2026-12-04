package io.github.boulea7.cloudbreath

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.defaultColorScheme
import com.pico.spatial.ui.foundation.dsl.DefaultWindowContainer
import com.pico.spatial.ui.foundation.dsl.Form
import com.pico.spatial.ui.foundation.dsl.SpatialAppScope
import com.pico.spatial.ui.foundation.dsl.WindowContainer
import com.pico.spatial.ui.foundation.dsl.WindowContainerSize
import com.pico.spatial.ui.foundation.dsl.WorldScale
import com.pico.spatial.ui.platform.LocalControllerHapticConfiguration
import com.pico.spatial.ui.platform.resize.ContainerResizeType
import io.github.boulea7.cloudbreath.spatial.ZeroHoverBuzzHapticConfiguration
import io.github.boulea7.cloudbreath.state.CloudbreathController
import io.github.boulea7.cloudbreath.tokens.CloudbreathTokens
import io.github.boulea7.cloudbreath.ui.BreathStageScreen
import io.github.boulea7.cloudbreath.ui.CLOUDBREATH_JOURNAL_ID
import io.github.boulea7.cloudbreath.ui.JournalWindow

/**
 * PICO design theme mapped onto the Cloudbreath brand. The library's default
 * `interaction` color is its Azure (#0079FF); overriding it with the brand
 * cloud blue ([CloudbreathTokens.AccentSurface] #4A63E8) makes PICO controls
 * that rely on theme defaults (Buttons and friends) share the app's single
 * brand color. The Switch/Slider rows in CloudControls additionally pass
 * explicit brand colors, which also makes the JVM store screenshots
 * deterministic (their hosts do not wrap PicoTheme).
 */
private val CloudbreathPicoColorScheme = defaultColorScheme(
    interaction = CloudbreathTokens.AccentSurface,
)

/**
 * Cloudbreath spatial app graph (SPEC §5.3):
 *  - the Manifest default `MainPlanarWindow` hosts the single breathing stage;
 *  - the independent `cloudbreath_journal` [WindowContainer] hosts the check-in
 *    calendar and is opened on demand through `LocalSpatialNavigator`;
 *  - the settings surface is a conditional right `Subwindow` inside the main
 *    screen; the bottom status capsule is an `Augment`.
 *
 * Every surface shares [CloudbreathController.shared] (same process singleton),
 * so a check-in written by the main window recomposes the journal window live.
 */
fun mainApp(scope: SpatialAppScope) =
    with(scope) {
        DefaultWindowContainer {
            PicoTheme(colorScheme = CloudbreathPicoColorScheme) {
                CompositionLocalProvider(
                    LocalControllerHapticConfiguration provides ZeroHoverBuzzHapticConfiguration,
                ) {
                    BreathStageScreen(controller = CloudbreathController.shared)
                }
            }
        }

        // Independent second planar window: check-in journal (SPEC 5.2).
        // Declaring the container does not open it; the main screen opens it via
        // LocalSpatialNavigator.openWindowContainer(id, tag, Bundle()).
        WindowContainer(
            id = CLOUDBREATH_JOURNAL_ID,
            resizeType = ContainerResizeType.Automatic,
            // Enlarged from 720x820 so the first rendered screen fits the
            // four metrics, the near-7-day trend card, the full six-week
            // calendar and at least one complete recent-record row (screenshot
            // qualifier w760dp-h980dp-xhdpi -> 1520x1960 PNG). 940 clipped
            // the first record row; 960 fit the records list but clipped the
            // centered empty-state copy, so the documented 20dp steps landed
            // at 980.
            defaultSize = WindowContainerSize(width = 760.dp, height = 980.dp, depth = 0.dp),
            form = Form.Planar,
            worldScale = WorldScale.Dynamic,
            enableMaterialBackground = true,
        ) {
            PicoTheme(colorScheme = CloudbreathPicoColorScheme) {
                CompositionLocalProvider(
                    LocalControllerHapticConfiguration provides ZeroHoverBuzzHapticConfiguration,
                ) {
                    JournalWindow(controller = CloudbreathController.shared)
                }
            }
        }
    }
