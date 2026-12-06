package com.loadpredictor.presentation.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.loadpredictor.worker.WorkManagerScheduler

abstract class DatrackBaseWidgetReceiver : GlanceAppWidgetReceiver() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        WorkManagerScheduler.enqueueImmediateSync(context)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WorkManagerScheduler.enqueueImmediateSync(context)
    }
}

/**
 * BroadcastReceiver for the compact 2x1 DATRACK Mini widget (also scales to 4x1 / 4x2 on resize).
 */
class LoadPredictorWidgetReceiver : DatrackBaseWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LoadPredictorWidget()
}

/**
 * BroadcastReceiver for the wide 4x1 DATRACK Strip widget.
 */
class DatrackWideWidgetReceiver : DatrackBaseWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DatrackWideWidget()
}

/**
 * BroadcastReceiver for the full 4x2 DATRACK Card widget.
 */
class DatrackCardWidgetReceiver : DatrackBaseWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DatrackCardWidget()
}
