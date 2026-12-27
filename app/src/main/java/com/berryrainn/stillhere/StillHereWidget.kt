package com.berryrainn.stillhere

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StillHereWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val prefs = StillHerePrefs(context)
        val state = prefs.load()

        // Render cached state immediately so the widget never looks blank
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId, state)
        }

        // Pull latest partner update from Firestore if paired
        val code = state.pairCode.trim().uppercase()
        if (code.isEmpty()) return

        val myId = prefs.getOrCreateDeviceId()
        FirebaseFirestore.getInstance()
            .collection("pairs")
            .document(code)
            .collection("members")
            .get()
            .addOnSuccessListener { snapshots ->
                val partnerDoc = snapshots.documents.firstOrNull { it.id != myId }
                    ?: return@addOnSuccessListener

                val pName = partnerDoc.getString("name") ?: ""
                val pMascot = partnerDoc.getString("mascot") ?: ""
                val pBattery = (partnerDoc.getLong("battery") ?: 50L).toInt().coerceIn(0, 100)
                val pNote = partnerDoc.getString("statusNote") ?: ""
                val shareDist = partnerDoc.getBoolean("shareDistance") ?: false
                val pDist = if (shareDist) partnerDoc.getLong("distanceKm")?.toInt() else null
                val pUpdated = partnerDoc.getLong("updatedAt") ?: System.currentTimeMillis()

                val merged = state.copy(
                    partnerName = pName.ifBlank { state.partnerName },
                    partnerMascot = pMascot.ifBlank { state.partnerMascot },
                    partnerBattery = pBattery,
                    statusNote = pNote.ifBlank { state.statusNote },
                    distanceKm = pDist,
                    lastSyncedMillis = pUpdated
                )

                prefs.save(merged)
                pushUpdate(context, merged)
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

            // Tap widget to open MainActivity
            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.tvStatus, pendingIntent)
            views.setOnClickPendingIntent(R.id.tvLeftName, pendingIntent)
            views.setOnClickPendingIntent(R.id.tvRightName, pendingIntent)

            // Sync Time
            val syncText = if (state.lastSyncedMillis == 0L) {
                "Not synced yet"
            } else {
                val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault())
                    .format(Date(state.lastSyncedMillis))
                val base = "Synced $timeStr"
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