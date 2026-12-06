package com.loadpredictor.presentation.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context

interface WidgetPinController {
    fun isPinSupported(): Boolean
    fun requestPinWidget(type: DatrackWidgetType = DatrackWidgetType.WIDE_4X1): Boolean
}

class AndroidWidgetPinController(context: Context) : WidgetPinController {
    private val appContext = context.applicationContext

    override fun isPinSupported(): Boolean = try {
        val manager = AppWidgetManager.getInstance(appContext)
        manager != null && manager.isRequestPinAppWidgetSupported
    } catch (_: Throwable) {
        false
    }

    override fun requestPinWidget(type: DatrackWidgetType): Boolean = try {
        val manager = AppWidgetManager.getInstance(appContext)
        if (manager != null && manager.isRequestPinAppWidgetSupported) {
            val receiverClass = when (type) {
                DatrackWidgetType.WIDE_4X1 -> DatrackWideWidgetReceiver::class.java
                DatrackWidgetType.COMPACT_2X1 -> LoadPredictorWidgetReceiver::class.java
                DatrackWidgetType.CARD_4X2 -> DatrackCardWidgetReceiver::class.java
            }
            val provider = ComponentName(appContext, receiverClass)
            manager.requestPinAppWidget(provider, null, null)
        } else {
            false
        }
    } catch (_: Throwable) {
        false
    }
}
