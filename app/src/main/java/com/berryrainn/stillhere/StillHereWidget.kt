package com.berryrainn.stillhere

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat

class StillHereWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val state = StillHerePrefs(context).load()
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId, state)
        }
    }

    companion object {
        fun pushUpdate(context: Context, state: StillHereState) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val thisWidget = ComponentName(context, StillHereWidget::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
            for (appWidgetId in appWidgetIds) {
                updateAppWidget(context, appWidgetManager, appWidgetId, state)
            }
        }

        private fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            state: StillHereState
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_stillhere_4x2)

            // Sync Time
            val syncText = if (state.lastSyncedMillis == 0L) {
                "Not synced yet"
            } else {
                val base = "Synced"
                if (state.isPartnerDndActive) "$base • DND On" else base
            }
            views.setTextViewText(R.id.tvSyncTime, syncText)

            // Distance
            if (state.shareDistance && state.distanceKm != null) {
                views.setViewVisibility(R.id.tvDistance, View.VISIBLE)
                views.setTextViewText(R.id.tvDistance, "${state.distanceKm} km")
            } else {
                views.setViewVisibility(R.id.tvDistance, View.GONE)
            }

            // Names
            views.setTextViewText(R.id.tvLeftName, state.myName.ifBlank { "You" })
            views.setTextViewText(R.id.tvRightName, state.partnerName.ifBlank { "Partner" })

            // Battery
            fun getBatteryColor(level: Int): Int {
                return when {
                    level > 50 -> R.color.accent_high
                    level > 20 -> R.color.accent_mid
                    else -> R.color.accent_low
                }
            }

            views.setTextViewText(R.id.tvLeftBattery, "${state.myBattery}%")
            views.setTextColor(R.id.tvLeftBattery, ContextCompat.getColor(context, getBatteryColor(state.myBattery)))

            views.setTextViewText(R.id.tvRightBattery, "${state.partnerBattery}%")
            views.setTextColor(R.id.tvRightBattery, ContextCompat.getColor(context, getBatteryColor(state.partnerBattery)))

            // Status
            val statusText = state.statusNote.ifBlank {
                state.myMood.ifBlank { "Tap app to set your mood" }
            }
            views.setTextViewText(R.id.tvStatus, statusText)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
