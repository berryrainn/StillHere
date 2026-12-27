package com.berryrainn.stillhere

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: StillHerePrefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = StillHerePrefs(this)
        val state = prefs.load()

        val etMyName = findViewById<EditText>(R.id.etMyName)
        val rgMascot = findViewById<RadioGroup>(R.id.rgMascot)
        val tvBatteryLabel = findViewById<TextView>(R.id.tvBatteryLabel)
        val sbMyBattery = findViewById<SeekBar>(R.id.sbMyBattery)
        val etMood = findViewById<EditText>(R.id.etMood)
        val etStatusNote = findViewById<EditText>(R.id.etStatusNote)
        val etPairCode = findViewById<EditText>(R.id.etPairCode)
        val etPartnerName = findViewById<EditText>(R.id.etPartnerName)
        val etDistanceKm = findViewById<EditText>(R.id.etDistanceKm)
        val cbShareDistance = findViewById<CheckBox>(R.id.cbShareDistance)
        val cbAutoDnd = findViewById<CheckBox>(R.id.cbAutoDnd)
        val tvDndThreshold = findViewById<TextView>(R.id.tvDndThreshold)
        val sbDndThreshold = findViewById<SeekBar>(R.id.sbDndThreshold)
        val btnSaveAndSync = findViewById<Button>(R.id.btnSaveAndSync)

        // Populate fields
        etMyName.setText(state.myName)
        when (state.myMascot) {
            "Bunny" -> rgMascot.check(R.id.rbMascotBunny)
            "Cat" -> rgMascot.check(R.id.rbMascotCat)
            "Fox" -> rgMascot.check(R.id.rbMascotFox)
            "Dog" -> rgMascot.check(R.id.rbMascotDog)
        }
        sbMyBattery.progress = state.myBattery
        tvBatteryLabel.text = "My Battery: ${state.myBattery}%"
        etMood.setText(state.myMood)
        etStatusNote.setText(state.statusNote)
        etPairCode.setText(state.pairCode)
        etPartnerName.setText(state.partnerName)
        etDistanceKm.setText(state.distanceKm?.toString() ?: "")
        cbShareDistance.isChecked = state.shareDistance
        cbAutoDnd.isChecked = state.autoDndEnabled
        sbDndThreshold.progress = state.dndThreshold
        tvDndThreshold.text = "DND Threshold: ${state.dndThreshold}%"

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

            val updatedState = StillHereState(
                pairCode = etPairCode.text.toString(),
                myName = etMyName.text.toString(),
                myMascot = mascot,
                myBattery = sbMyBattery.progress,
                myMood = etMood.text.toString(),
                partnerName = etPartnerName.text.toString(),
                partnerMascot = state.partnerMascot, // Kept from load for now as per instructions
                partnerBattery = state.partnerBattery, // Kept from load
                statusNote = etStatusNote.text.toString(),
                distanceKm = etDistanceKm.text.toString().toIntOrNull(),
                shareDistance = cbShareDistance.isChecked,
                autoDndEnabled = cbAutoDnd.isChecked,
                dndThreshold = sbDndThreshold.progress,
                lastSyncedMillis = System.currentTimeMillis()
            )

            prefs.save(updatedState)
            StillHereWidget.pushUpdate(this, updatedState)
            Toast.makeText(this, "Settings saved and widget updated!", Toast.LENGTH_SHORT).show()
        }
    }
}
