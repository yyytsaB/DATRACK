package com.loadpredictor.presentation.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context

interface WidgetPinController {
    fun isPinSupported(): Boolean
    fun requestPinWidget(): Boolean
}

class AndroidWidgetPinController(context: Context) : WidgetPinController {
    private val appContext = context.applicationContext

    override fun isPinSupported(): Boolean = try {
        val manager = AppWidgetManager.getInstance(appContext)
        manager != null && manager.isRequestPinAppWidgetSupported
    } catch (_: Throwable) {
        false
    }

    override fun requestPinWidget(): Boolean = try {
        val manager = AppWidgetManager.getInstance(appContext)
        if (manager != null && manager.isRequestPinAppWidgetSupported) {
            val provider = ComponentName(appContext, LoadPredictorWidgetReceiver::class.java)
            manager.requestPinAppWidget(provider, null, null)
        } else {
            false
        }
    } catch (_: Throwable) {
        false
    }
}
