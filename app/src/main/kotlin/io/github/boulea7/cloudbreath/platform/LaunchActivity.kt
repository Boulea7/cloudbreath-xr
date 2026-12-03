package io.github.boulea7.cloudbreath.platform

import android.os.Build
import android.os.Bundle
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import io.github.boulea7.cloudbreath.state.CloudbreathController
import com.pico.spatial.ui.platform.stub.SpatialLaunchActivity

/**
 * Spatial entry Activity wired with the Android 13+/16 [OnBackInvokedCallback]
 * so the PICO 6DoF controller Y/B back gesture and the system back path run
 * the Cloudbreath priority chain (SPEC §8 input mapping):
 * clear-data confirm -> end confirm -> settings Subwindow -> active session
 * end-confirm -> completion panel -> journal window -> close the activity.
 */
class LaunchActivity : SpatialLaunchActivity() {
    private var backCallback: OnBackInvokedCallback? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val callback = OnBackInvokedCallback {
                val handled = CloudbreathController.shared.handleBackNavigation()
                if (!handled) {
                    finish()
                }
            }
            backCallback = callback
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                callback,
            )
        }
    }

    override fun onDestroy() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val callback = backCallback
            if (callback != null) {
                try {
                    onBackInvokedDispatcher.unregisterOnBackInvokedCallback(callback)
                } catch (_: Throwable) {
                    // Ignore if dispatcher already detached.
                }
            }
            backCallback = null
        }
        super.onDestroy()
    }
}
