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

import android.graphics.BitmapFactory
import java.io.File

class StillHereWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val prefs = StillHerePrefs(context)
        val state = prefs.load()

        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId, state)
        }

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
                val pAvatarPath = partnerDoc.getString("avatarPath") // New field from Firestore
                val shareDist = partnerDoc.getBoolean("shareDistance") ?: false
                val pDist = if (shareDist) partnerDoc.getLong("distanceKm")?.toInt() else null
                val pUpdated = partnerDoc.getLong("updatedAt") ?: System.currentTimeMillis()

                val merged = state.copy(
                    partnerName = pName.ifBlank { state.partnerName },
                    partnerMascot = pMascot.ifBlank { state.partnerMascot },
                    partnerAvatarPath = pAvatarPath ?: state.partnerAvatarPath,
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

            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            // Sync Time
            val syncText = if (state.lastSyncedMillis == 0L) {
                "Not synced yet"
            } else {
                val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(state.lastSyncedMillis))
                "Synced $timeStr"
            }
            views.setTextViewText(R.id.tvSyncTime, syncText)

            // Distance & DND Pills
            views.setViewVisibility(R.id.tvDistance, if (state.shareDistance && state.distanceKm != null) View.VISIBLE else View.GONE)
            if (state.distanceKm != null) views.setTextViewText(R.id.tvDistance, "${state.distanceKm} km")
            
            views.setViewVisibility(R.id.tvDndBadge, if (state.isPartnerDndActive) View.VISIBLE else View.GONE)

            // Avatars
            loadAvatarIntoWidget(views, R.id.ivLeftMascot, state.myAvatarPath, state.myMascot)
            loadAvatarIntoWidget(views, R.id.ivRightMascot, state.partnerAvatarPath, state.partnerMascot)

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
            views.setProgressBar(R.id.pbLeftBattery, 100, state.myBattery, false)

            views.setTextViewText(R.id.tvRightBattery, "${state.partnerBattery}%")
            views.setTextColor(R.id.tvRightBattery, ContextCompat.getColor(context, getBatteryColor(state.partnerBattery)))
            views.setProgressBar(R.id.pbRightBattery, 100, state.partnerBattery, false)

            // Status
            val statusText = state.statusNote.ifBlank {
                state.myMood.ifBlank { "Quietly here." }
            }
            views.setTextViewText(R.id.tvStatus, statusText)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun loadAvatarIntoWidget(views: RemoteViews, viewId: Int, path: String?, mascot: String) {
            if (!path.isNullOrEmpty() && File(path).exists()) {
                try {
                    val bitmap = BitmapFactory.decodeFile(path)
                    views.setImageViewBitmap(viewId, bitmap)
                } catch (e: Exception) {
                    views.setImageViewResource(viewId, getMascotRes(mascot))
                }
            } else {
                views.setImageViewResource(viewId, getMascotRes(mascot))
            }
        }

        private fun getMascotRes(mascot: String): Int {
            return when (mascot) {
                "Bunny" -> R.drawable.ic_mascot_bunny
                "Cat" -> R.drawable.ic_mascot_cat
                "Fox" -> R.drawable.ic_mascot_fox
                "Dog" -> R.drawable.ic_mascot_dog
                else -> R.drawable.ic_mascot_bunny
            }
        }
    }
}
