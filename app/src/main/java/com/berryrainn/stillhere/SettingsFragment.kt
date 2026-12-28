package com.berryrainn.stillhere

import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.google.android.material.switchmaterial.SwitchMaterial
import java.io.File

class SettingsFragment : Fragment(R.layout.fragment_settings) {
    private val viewModel: StillHereViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val btnBack = view.findViewById<ImageView>(R.id.btnBack)
        val btnSave = view.findViewById<Button>(R.id.btnSave)

        val swAutoDnd = view.findViewById<SwitchMaterial>(R.id.swAutoDnd)
        val tvDndThresholdPill = view.findViewById<TextView>(R.id.tvDndThresholdPill)
        val sbDndThreshold = view.findViewById<SeekBar>(R.id.sbDndThreshold)

        val swShowDistance = view.findViewById<SwitchMaterial>(R.id.swShowDistance)
        val swShowMood = view.findViewById<SwitchMaterial>(R.id.swShowMood)

        val ivPartnerSmall = view.findViewById<ImageView>(R.id.ivPartnerSmall)
        val tvPartnerNameSettings = view.findViewById<TextView>(R.id.tvPartnerNameSettings)
        val tvConnectionStatus = view.findViewById<TextView>(R.id.tvConnectionStatus)

        viewModel.state.observe(viewLifecycleOwner) { state ->
            swAutoDnd.isChecked = state.autoDndEnabled
            sbDndThreshold.progress = state.dndThreshold
            tvDndThresholdPill.text = "${state.dndThreshold}%"

            swShowDistance.isChecked = state.shareDistance
            swShowMood.isChecked = state.showMoodOnWidget

            tvPartnerNameSettings.text = state.partnerName.ifBlank { "Partner" }
            val dist = if (state.distanceKm != null) " • ${state.distanceKm} km away" else ""
            tvConnectionStatus.text = "Connected$dist"

            loadAvatar(state.partnerAvatarPath, state.partnerMascot, ivPartnerSmall)
        }

        sbDndThreshold.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, f: Boolean) {
                tvDndThresholdPill.text = "$p%"
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })

        btnBack.setOnClickListener {
            findNavController().navigateUp()
        }

        btnSave.setOnClickListener {
            val current = viewModel.state.value ?: return@setOnClickListener
            val updated = current.copy(
                autoDndEnabled = swAutoDnd.isChecked,
                dndThreshold = sbDndThreshold.progress,
                shareDistance = swShowDistance.isChecked,
                showMoodOnWidget = swShowMood.isChecked
            )
            viewModel.updateState(updated)
            viewModel.saveAndSync {
                Toast.makeText(context, "Settings saved", Toast.LENGTH_SHORT).show()
                findNavController().navigateUp()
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

    private fun getMascotRes(name: String) = when (name) {
        "Bunny" -> R.drawable.ic_mascot_bunny
        "Cat" -> R.drawable.ic_mascot_cat
        "Fox" -> R.drawable.ic_mascot_fox
        "Dog" -> R.drawable.ic_mascot_dog
        else -> R.drawable.ic_mascot_bunny
    }
}
