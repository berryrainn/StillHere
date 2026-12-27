package com.berryrainn.stillhere

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: StillHerePrefs
    private lateinit var syncManager: FirestoreSyncManager
    private lateinit var myId: String
    private lateinit var currentState: StillHereState
    private lateinit var etPartnerName: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = StillHerePrefs(this)
        syncManager = FirestoreSyncManager()
        myId = prefs.getOrCreateDeviceId()
        currentState = prefs.load()

        val etMyName = findViewById<EditText>(R.id.etMyName)
        val rgMascot = findViewById<RadioGroup>(R.id.rgMascot)
        val tvBatteryLabel = findViewById<TextView>(R.id.tvBatteryLabel)
        val sbMyBattery = findViewById<SeekBar>(R.id.sbMyBattery)
        val etMood = findViewById<EditText>(R.id.etMood)
        val etStatusNote = findViewById<EditText>(R.id.etStatusNote)
        val etPairCode = findViewById<EditText>(R.id.etPairCode)
        etPartnerName = findViewById(R.id.etPartnerName)
        val etDistanceKm = findViewById<EditText>(R.id.etDistanceKm)
        val cbShareDistance = findViewById<CheckBox>(R.id.cbShareDistance)
        val cbAutoDnd = findViewById<CheckBox>(R.id.cbAutoDnd)
        val tvDndThreshold = findViewById<TextView>(R.id.tvDndThreshold)
        val sbDndThreshold = findViewById<SeekBar>(R.id.sbDndThreshold)
        val btnSaveAndSync = findViewById<Button>(R.id.btnSaveAndSync)

        // Populate fields
        etMyName.setText(currentState.myName)
        when (currentState.myMascot) {
            "Bunny" -> rgMascot.check(R.id.rbMascotBunny)
            "Cat" -> rgMascot.check(R.id.rbMascotCat)
            "Fox" -> rgMascot.check(R.id.rbMascotFox)
            "Dog" -> rgMascot.check(R.id.rbMascotDog)
        }
        sbMyBattery.progress = currentState.myBattery
        tvBatteryLabel.text = "My Battery: ${currentState.myBattery}%"
        etMood.setText(currentState.myMood)
        etStatusNote.setText(currentState.statusNote)
        etPairCode.setText(currentState.pairCode)
        etPartnerName.setText(currentState.partnerName)
        etDistanceKm.setText(currentState.distanceKm?.toString() ?: "")
        cbShareDistance.isChecked = currentState.shareDistance
        cbAutoDnd.isChecked = currentState.autoDndEnabled
        sbDndThreshold.progress = currentState.dndThreshold
        tvDndThreshold.text = "DND Threshold: ${currentState.dndThreshold}%"

        // Start listening if a pair code is already saved
        if (currentState.pairCode.isNotBlank()) {
            startPartnerListener(currentState.pairCode)
        }

        // Seekbar listeners
        sbMyBattery.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                tvBatteryLabel.text = "My Battery: $progress%"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        sbDndThreshold.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                tvDndThreshold.text = "DND Threshold: $progress%"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        btnSaveAndSync.setOnClickListener {
            val selectedMascotId = rgMascot.checkedRadioButtonId
            val mascot = when (selectedMascotId) {
                R.id.rbMascotBunny -> "Bunny"
                R.id.rbMascotCat -> "Cat"
                R.id.rbMascotFox -> "Fox"
                R.id.rbMascotDog -> "Dog"
                else -> ""
            }

            val updatedState = currentState.copy(
                pairCode = etPairCode.text.toString().trim().uppercase(),
                myName = etMyName.text.toString(),
                myMascot = mascot,
                myBattery = sbMyBattery.progress,
                myMood = etMood.text.toString(),
                partnerName = etPartnerName.text.toString(),
                statusNote = etStatusNote.text.toString(),
                distanceKm = etDistanceKm.text.toString().toIntOrNull(),
                shareDistance = cbShareDistance.isChecked,
                autoDndEnabled = cbAutoDnd.isChecked,
                dndThreshold = sbDndThreshold.progress,
                lastSyncedMillis = System.currentTimeMillis()
            )

            currentState = updatedState
            prefs.save(updatedState)
            StillHereWidget.pushUpdate(this, updatedState)

            if (updatedState.pairCode.isNotBlank()) {
                syncManager.pushMyState(updatedState.pairCode, myId, updatedState) { success ->
                    val msg = if (success) {
                        "Synced to Firestore & widget updated!"
                    } else {
                        "Saved locally (Firestore sync failed)"
                    }
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                }
                startPartnerListener(updatedState.pairCode)
            } else {
                Toast.makeText(this, "Saved locally! Add a Pair Code to sync live.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun startPartnerListener(pairCode: String) {
        syncManager.listenToPartner(pairCode, myId) { pName, pMascot, pBattery, pNote, pDistance, pUpdated ->
            val merged = currentState.copy(
                partnerName = pName.ifBlank { currentState.partnerName },
                partnerMascot = pMascot.ifBlank { currentState.partnerMascot },
                partnerBattery = pBattery,
                statusNote = pNote.ifBlank { currentState.statusNote },
                distanceKm = pDistance,
                lastSyncedMillis = if (pUpdated > 0L) pUpdated else System.currentTimeMillis()
            )

            currentState = merged
            prefs.save(merged)
            StillHereWidget.pushUpdate(this, merged)

            runOnUiThread {
                if (pName.isNotBlank() && etPartnerName.text.toString() != pName) {
                    etPartnerName.setText(pName)
                }
            }
        }
    }

    override fun onDestroy() {
        syncManager.stopListening()
        super.onDestroy()
    }
}