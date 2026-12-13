package com.arduia.expense.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.RemoteViews
import com.arduia.expense.R
import com.arduia.expense.feature.logging.capture.AiModelStatus
import com.arduia.expense.feature.logging.capture.ui.CaptureMode
import com.arduia.expense.ui.MainActivity

/**
 * Home-screen widget with **Voice** and **Scan receipt** (REQ-PRD-1 R10; US-HOME-9). It never shows
 * amounts or names; both buttons open the app, which shows the PIN lock first when PIN is on (R24).
 */
class CaptureWidget : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray,
    ) {
        val views =
            RemoteViews(context.packageName, R.layout.widget_capture).apply {
                setOnClickPendingIntent(R.id.widget_voice, launch(context, CaptureMode.Voice))
                setOnClickPendingIntent(R.id.widget_scan, launch(context, CaptureMode.Scan))
            }
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    companion object {
        const val EXTRA_CAPTURE = "com.arduia.expense.extra.CAPTURE"

        private fun launch(
            context: Context,
            mode: CaptureMode,
        ): PendingIntent =
            PendingIntent.getActivity(
                context,
                mode.ordinal,
                Intent(context, MainActivity::class.java)
                    .putExtra(EXTRA_CAPTURE, mode.name)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        /** The capture a widget tap asked for, or null for any other launch. */
        fun captureFrom(intent: Intent?): CaptureMode? =
            intent?.getStringExtra(EXTRA_CAPTURE)?.let { name -> CaptureMode.entries.firstOrNull { it.name == name } }

        /**
         * Offers the widget once the model is ready. It is not withdrawn when the model is removed, so a
         * placed widget stays and opens On-device AI instead (spec 21 ⓬, D28).
         */
        fun offerIfReady(
            context: Context,
            status: AiModelStatus?,
        ) {
            if (status?.canCapture != true) return
            context.packageManager.setComponentEnabledSetting(
                ComponentName(context, CaptureWidget::class.java),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
        }
    }
}

/** Where a widget tap lands once the app is unlocked (US-HOME-9 Scenario 4). */
enum class WidgetLaunchTarget { Capture, OnDeviceAi }

internal fun widgetLaunchTarget(status: AiModelStatus): WidgetLaunchTarget =
    if (status.canCapture) WidgetLaunchTarget.Capture else WidgetLaunchTarget.OnDeviceAi
