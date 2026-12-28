package com.berryrainn.stillhere

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData

class StillHereViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = StillHerePrefs(application)
    private val syncManager = FirestoreSyncManager()
    private val myId = prefs.getOrCreateDeviceId()

    private val _state = MutableLiveData<StillHereState>()
    val state: LiveData<StillHereState> = _state

    init {
        val initialState = prefs.load()
        _state.value = if (initialState.pairCode.isBlank()) {
            val code = prefs.getOrCreatePairCode()
            initialState.copy(pairCode = code).also { prefs.save(it) }
        } else {
            initialState
        }
        startPartnerListener()
    }

    fun updateState(newState: StillHereState) {
        _state.value = newState
        prefs.save(newState)
    }

    fun saveAndSync(onResult: (Boolean) -> Unit) {
        val currentState = _state.value ?: return
        StillHereWidget.pushUpdate(getApplication(), currentState)
        
        if (currentState.pairCode.isNotBlank()) {
            syncManager.pushMyState(currentState.pairCode, myId, currentState) { success ->
                onResult(success)
                if (success) startPartnerListener()
            }
        } else {
            onResult(false)
        }
    }

    private fun startPartnerListener() {
        val currentPairCode = _state.value?.pairCode ?: return
        if (currentPairCode.isBlank()) return

        syncManager.listenToPartner(currentPairCode, myId) { pName, pMascot, pAvatarPath, pBattery, pNote, pDistance, pUpdated ->
            val currentState = _state.value ?: return@listenToPartner
            val merged = currentState.copy(
                partnerName = pName.ifBlank { currentState.partnerName },
                partnerMascot = pMascot.ifBlank { currentState.partnerMascot },
                partnerAvatarPath = pAvatarPath ?: currentState.partnerAvatarPath,
                partnerBattery = pBattery,
                statusNote = pNote.ifBlank { currentState.statusNote },
                distanceKm = pDistance,
                lastSyncedMillis = if (pUpdated > 0L) pUpdated else System.currentTimeMillis()
            )
            _state.postValue(merged)
            prefs.save(merged)
            StillHereWidget.pushUpdate(getApplication(), merged)
        }
    }

    override fun onCleared() {
        syncManager.stopListening()
        super.onCleared()
    }
}
