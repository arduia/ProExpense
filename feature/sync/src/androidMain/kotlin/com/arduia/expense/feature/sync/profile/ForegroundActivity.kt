package com.arduia.expense.feature.sync.profile

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import java.lang.ref.WeakReference

/** The activity the user is looking at: Google's screens can only open from one. */
class ForegroundActivity(
    application: Application,
) : Application.ActivityLifecycleCallbacks {
    private var started = WeakReference<ComponentActivity>(null)

    val current: ComponentActivity? get() = started.get()?.takeIf { !it.isFinishing && !it.isDestroyed }

    init {
        application.registerActivityLifecycleCallbacks(this)
    }

    override fun onActivityStarted(activity: Activity) {
        if (activity is ComponentActivity) started = WeakReference(activity)
    }

    override fun onActivityStopped(activity: Activity) {
        // Google's own screens stop ours, so only a finished one is let go; `current` checks the rest.
        if (activity.isFinishing && started.get() === activity) started.clear()
    }

    override fun onActivityCreated(
        activity: Activity,
        savedInstanceState: Bundle?,
    ) = Unit

    override fun onActivityResumed(activity: Activity) = Unit

    override fun onActivityPaused(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(
        activity: Activity,
        outState: Bundle,
    ) = Unit

    override fun onActivityDestroyed(activity: Activity) = Unit
}

/** Null when the screen closes first, so the caller never waits for an answer that cannot come. */
internal suspend fun <T> ComponentActivity.untilDestroyed(block: suspend () -> T): T? =
    coroutineScope {
        val answer = async { block() }
        val watcher =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_DESTROY) answer.cancel()
            }
        lifecycle.addObserver(watcher)
        try {
            answer.await()
        } catch (_: CancellationException) {
            ensureActive()
            null
        } finally {
            lifecycle.removeObserver(watcher)
        }
    }
