package com.berryrainn.stillhere

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import java.io.File
import java.io.FileOutputStream

class OnboardingFragment : Fragment(R.layout.fragment_onboarding) {
    private val viewModel: StillHereViewModel by activityViewModels()

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { saveCustomAvatar(it) }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val etMyName = view.findViewById<EditText>(R.id.etMyName)
        val rgMascot = view.findViewById<RadioGroup>(R.id.rgMascot)
        val btnCustomAvatar = view.findViewById<Button>(R.id.btnCustomAvatar)
        
        val tvMyCode = view.findViewById<TextView>(R.id.tvMyCode)
        val btnShareCode = view.findViewById<Button>(R.id.btnShareCode)
        val etFriendCode = view.findViewById<EditText>(R.id.etFriendCode)
        val btnConnect = view.findViewById<Button>(R.id.btnConnect)

        viewModel.state.observe(viewLifecycleOwner) { state ->
            if (etMyName.text.isBlank()) etMyName.setText(state.myName)
            tvMyCode.text = state.pairCode
            
            when (state.myMascot) {
                "Bunny" -> rgMascot.check(R.id.rbMascotBunny)
                "Cat" -> rgMascot.check(R.id.rbMascotCat)
                "Fox" -> rgMascot.check(R.id.rbMascotFox)
                "Dog" -> rgMascot.check(R.id.rbMascotDog)
            }
        }

        btnCustomAvatar.setOnClickListener {
            pickImage.launch("image/*")
        }

        btnShareCode.setOnClickListener {
            val code = tvMyCode.text.toString()
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, "Join me on StillHere! My code is: $code")
            }
            startActivity(Intent.createChooser(intent, "Share Code"))
        }

        btnConnect.setOnClickListener {
            val friendCode = etFriendCode.text.toString().trim().uppercase()
            if (friendCode.length == 6) {
                val mascot = getSelectedMascot(rgMascot)
                val currentState = viewModel.state.value ?: StillHereState()
                viewModel.updateState(currentState.copy(
                    myName = etMyName.text.toString(),
                    myMascot = mascot,
                    pairCode = friendCode
                ))
                
                viewModel.saveAndSync { success ->
                    if (success) {
                        Toast.makeText(context, "Connected to $friendCode!", Toast.LENGTH_SHORT).show()
                        findNavController().navigate(R.id.action_onboarding_to_dashboard)
                    } else {
                        Toast.makeText(context, "Failed to connect. Check your internet.", Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                Toast.makeText(context, "Enter a valid 6-character code", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun getSelectedMascot(rgMascot: RadioGroup): String {
        return when (rgMascot.checkedRadioButtonId) {
            R.id.rbMascotBunny -> "Bunny"
            R.id.rbMascotCat -> "Cat"
            R.id.rbMascotFox -> "Fox"
            R.id.rbMascotDog -> "Dog"
            else -> "Bunny"
        }
    }

    private fun saveCustomAvatar(uri: Uri) {
        try {
            val inputStream = requireContext().contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            val file = File(requireContext().filesDir, "custom_avatar.png")
            val out = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.flush()
            out.close()

            val currentState = viewModel.state.value ?: StillHereState()
            viewModel.updateState(currentState.copy(myAvatarPath = file.absolutePath))
            Toast.makeText(context, "Avatar updated!", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Failed to save avatar", Toast.LENGTH_SHORT).show()
        }
    }
}
