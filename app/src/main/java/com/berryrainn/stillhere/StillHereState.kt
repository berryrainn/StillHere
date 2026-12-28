package com.berryrainn.stillhere

data class StillHereState(
    val pairCode: String = "",
    val myName: String = "",
    val myMascot: String = "",
    val myAvatarPath: String? = null,
    val myBattery: Int = 50,
    val myMood: String = "",
    val partnerName: String = "",
    val partnerMascot: String = "",
    val partnerAvatarPath: String? = null,
    val partnerBattery: Int = 50,
    val statusNote: String = "",
    val distanceKm: Int? = null,
    val shareDistance: Boolean = false,
    val autoDndEnabled: Boolean = false,
    val dndThreshold: Int = 20,
    val lastSyncedMillis: Long = 0L,
    val showMoodOnWidget: Boolean = true
) {
    val isPartnerDndActive: Boolean
        get() = autoDndEnabled && partnerBattery <= dndThreshold
}
