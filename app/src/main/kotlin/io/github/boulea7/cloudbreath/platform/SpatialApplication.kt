package io.github.boulea7.cloudbreath.platform

import android.app.Application
import android.app.Activity
import android.os.Bundle
import io.github.boulea7.cloudbreath.mainApp
import io.github.boulea7.cloudbreath.state.CloudbreathController
import com.pico.spatial.ui.foundation.dsl.launch

/**
 * Application entry: attaches the shared [CloudbreathController] (settings
 * prefs, atomic journal store, audio mixer) before launching the Spatial
 * Compose graph, and observes activity stop so persistence is flushed when the
 * user leaves the app (SPEC §4.2 step 10 / §6.2).
 */
class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        CloudbreathController.shared.attach(this)
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityStopped(activity: Activity) {
                CloudbreathController.shared.onActivityStopped()
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
        launch(::mainApp)
    }
}
