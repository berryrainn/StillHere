package com.berryrainn.stillhere

import android.graphics.BitmapFactory
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class DashboardFragment : Fragment(R.layout.fragment_dashboard) {
    private val viewModel: StillHereViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val tvHeaderStatus = view.findViewById<TextView>(R.id.tvHeaderStatus)
        val btnSettings = view.findViewById<ImageView>(R.id.btnSettings)

        // My Section
        val ivMyAvatar = view.findViewById<ImageView>(R.id.ivMyAvatar)
        val tvMyName = view.findViewById<TextView>(R.id.tvMyName)
        val tvMyBatteryLarge = view.findViewById<TextView>(R.id.tvMyBatteryLarge)
        val tvMyMoodLabel = view.findViewById<TextView>(R.id.tvMyMoodLabel)
        val sbMyBattery = view.findViewById<SeekBar>(R.id.sbMyBattery)
        val etMood = view.findViewById<EditText>(R.id.etMood)

        // Partner Section
        val ivPartnerAvatar = view.findViewById<ImageView>(R.id.ivPartnerAvatar)
        val tvPartnerNameBattery = view.findViewById<TextView>(R.id.tvPartnerNameBattery)
        val tvPartnerUpdated = view.findViewById<TextView>(R.id.tvPartnerUpdated)
        val tvPartnerDndPill = view.findViewById<TextView>(R.id.tvPartnerDndPill)
        val pbPartnerBattery = view.findViewById<ProgressBar>(R.id.pbPartnerBattery)
        val tvPartnerStatus = view.findViewById<TextView>(R.id.tvPartnerStatus)
        val tvDistancePill = view.findViewById<TextView>(R.id.tvDistancePill)

        val btnSaveAndSync = view.findViewById<Button>(R.id.btnSaveAndSync)

        // Mood Chips
        val chips = mapOf(
            R.id.chipSocial to "🧃 Social",
            R.id.chipRecharging to "🔋 Recharging",
            R.id.chipLowEnergy to "💤 Low Energy",
            R.id.chipCozy to "☕ Cozy"
        )
        chips.forEach { (id, text) ->
            view.findViewById<TextView>(id).setOnClickListener {
                etMood.setText(text)
            }
        }

        viewModel.state.observe(viewLifecycleOwner) { state ->
            if (state.myName.isBlank()) {
                findNavController().navigate(R.id.action_dashboard_to_onboarding)
                return@observe
            }

            // Header
            val distanceText = if (state.distanceKm != null) " • ${state.distanceKm} km" else ""
            tvHeaderStatus.text = "Connected with ${state.partnerName.ifBlank { "Partner" }}$distanceText"

            // My Stats
            tvMyName.text = "You • ${state.myName}"
            tvMyBatteryLarge.text = "${state.myBattery}%"
            tvMyMoodLabel.text = if (state.myMood.isNotBlank()) " — ${state.myMood}" else ""
            if (!sbMyBattery.isPressed) sbMyBattery.progress = state.myBattery
            if (!etMood.hasFocus() && etMood.text.isBlank()) etMood.setText(state.myMood)

            loadAvatar(state.myAvatarPath, state.myMascot, ivMyAvatar)

            // Partner Stats
            val pName = state.partnerName.ifBlank { "Partner" }
            tvPartnerNameBattery.text = "$pName • ${state.partnerBattery}%"
            pbPartnerBattery.progress = state.partnerBattery
            tvPartnerStatus.text = state.statusNote.ifBlank { "No status yet" }
            
            val time = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(state.lastSyncedMillis))
            tvPartnerUpdated.text = "Updated $time"
            
            tvPartnerDndPill.visibility = if (state.isPartnerDndActive) View.VISIBLE else View.GONE
            tvDistancePill.visibility = if (state.distanceKm != null) View.VISIBLE else View.GONE
            state.distanceKm?.let { tvDistancePill.text = "📍 $it km away" }

            loadAvatar(state.partnerAvatarPath, state.partnerMascot, ivPartnerAvatar)

            updateWidgetPreview(view, state)
        }

        sbMyBattery.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, f: Boolean) {
                tvMyBatteryLarge.text = "$p%"
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })

        btnSettings.setOnClickListener {
            findNavController().navigate(R.id.action_dashboard_to_settings)
        }

        btnSaveAndSync.setOnClickListener {
            val current = viewModel.state.value ?: return@setOnClickListener
            val updated = current.copy(
                myBattery = sbMyBattery.progress,
                myMood = etMood.text.toString(),
                lastSyncedMillis = System.currentTimeMillis()
            )
            viewModel.updateState(updated)
            viewModel.saveAndSync { success ->
                val msg = if (success) "Live update pushed!" else "Saved locally"
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadAvatar(path: String?, mascot: String, imageView: ImageView) {
        if (!path.isNullOrEmpty() && File(path).exists()) {
            val bitmap = BitmapFactory.decodeFile(path)
            imageView.setImageBitmap(bitmap)
        } else {
            imageView.setImageResource(getMascotRes(mascot))
        }
    }

    private fun updateWidgetPreview(view: View, state: StillHereState) {
        // Find views in the included layout
        val widgetView = view.findViewById<View>(R.id.widget_preview_container) ?: return
        
        widgetView.findViewById<TextView>(R.id.tvLeftName)?.text = state.myName.ifBlank { "You" }
        widgetView.findViewById<TextView>(R.id.tvLeftBattery)?.text = "${state.myBattery}%"
        widgetView.findViewById<ProgressBar>(R.id.pbLeftBattery)?.progress = state.myBattery
        
        val ivLeft = widgetView.findViewById<ImageView>(R.id.ivLeftMascot)
        if (ivLeft != null) loadAvatar(state.myAvatarPath, state.myMascot, ivLeft)

        widgetView.findViewById<TextView>(R.id.tvRightName)?.text = state.partnerName.ifBlank { "Partner" }
        widgetView.findViewById<TextView>(R.id.tvRightBattery)?.text = "${state.partnerBattery}%"
        widgetView.findViewById<ProgressBar>(R.id.pbRightBattery)?.progress = state.partnerBattery
        
        val ivRight = widgetView.findViewById<ImageView>(R.id.ivRightMascot)
        if (ivRight != null) loadAvatar(state.partnerAvatarPath, state.partnerMascot, ivRight)

        widgetView.findViewById<TextView>(R.id.tvStatus)?.text = state.statusNote.ifBlank { state.myMood.ifBlank { "Quietly here." } }
        
        val tvDist = widgetView.findViewById<TextView>(R.id.tvDistance)
        tvDist?.visibility = if (state.distanceKm != null) View.VISIBLE else View.GONE
        tvDist?.text = "${state.distanceKm} km"
        
        widgetView.findViewById<View>(R.id.tvDndBadge)?.visibility = if (state.isPartnerDndActive) View.VISIBLE else View.GONE
    }

    private fun getMascotRes(name: String) = when (name) {
        "Bunny" -> R.drawable.ic_mascot_bunny
        "Cat" -> R.drawable.ic_mascot_cat
        "Fox" -> R.drawable.ic_mascot_fox
        "Dog" -> R.drawable.ic_mascot_dog
        else -> R.drawable.ic_mascot_bunny
    }
}
