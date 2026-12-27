package com.berryrainn.stillhere

import android.content.Context
import android.content.SharedPreferences
import java.util.UUID

class StillHerePrefs(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("stillhere_prefs", Context.MODE_PRIVATE)

    fun load(): StillHereState {
        val distance = if (prefs.contains("distance_km")) {
            prefs.getInt("distance_km", 0)
        } else {
            null
        }

        return StillHereState(
            pairCode = prefs.getString("pair_code", "") ?: "",
            myName = prefs.getString("my_name", "") ?: "",
            myMascot = prefs.getString("my_mascot", "") ?: "",
            myBattery = prefs.getInt("my_battery", 50),
            myMood = prefs.getString("my_mood", "") ?: "",
            partnerName = prefs.getString("partner_name", "") ?: "",
            partnerMascot = prefs.getString("partner_mascot", "") ?: "",
            partnerBattery = prefs.getInt("partner_battery", 50),
            statusNote = prefs.getString("status_note", "") ?: "",
            distanceKm = distance,
            shareDistance = prefs.getBoolean("share_distance", false),
            autoDndEnabled = prefs.getBoolean("auto_dnd_enabled", false),
            dndThreshold = prefs.getInt("dnd_threshold", 20),
            lastSyncedMillis = prefs.getLong("last_synced_millis", 0L)
        )
    }

    fun save(state: StillHereState) {
        val editor = prefs.edit()
        editor.putString("pair_code", state.pairCode.trim().uppercase())
        editor.putString("my_name", state.myName.trim())
        editor.putString("my_mascot", state.myMascot.trim())
        editor.putInt("my_battery", state.myBattery.coerceIn(0, 100))
        editor.putString("my_mood", state.myMood.trim())
        editor.putString("partner_name", state.partnerName.trim())
        editor.putString("partner_mascot", state.partnerMascot.trim())
        editor.putInt("partner_battery", state.partnerBattery.coerceIn(0, 100))
        editor.putString("status_note", state.statusNote.trim())

        if (state.distanceKm != null) {
            editor.putInt("distance_km", state.distanceKm)
        } else {
            editor.remove("distance_km")
        }

        editor.putBoolean("share_distance", state.shareDistance)
        editor.putBoolean("auto_dnd_enabled", state.autoDndEnabled)
        editor.putInt("dnd_threshold", state.dndThreshold.coerceIn(0, 100))
        editor.putLong("last_synced_millis", state.lastSyncedMillis)
        editor.apply()
    }

    fun getOrCreateDeviceId(): String {
        val existing = prefs.getString("device_id", null)
        if (!existing.isNullOrEmpty()) return existing

        val newId = UUID.randomUUID().toString()
        prefs.edit().putString("device_id", newId).apply()
        return newId
    }
}