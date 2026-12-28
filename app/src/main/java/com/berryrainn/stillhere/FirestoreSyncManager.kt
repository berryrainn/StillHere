package com.berryrainn.stillhere

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions

class FirestoreSyncManager(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private var listenerRegistration: ListenerRegistration? = null

    /**
     * Pushes your current profile & social battery state to Firestore
     * under: pairs/{pairCode}/members/{myId}
     */
    fun pushMyState(
        pairCode: String,
        myId: String,
        state: StillHereState,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val code = pairCode.trim().uppercase()
        if (code.isEmpty() || myId.isEmpty()) {
            onComplete(false)
            return
        }

        val now = System.currentTimeMillis()
        val data = hashMapOf(
            "name" to state.myName.trim(),
            "mascot" to state.myMascot.trim(),
            "avatarPath" to state.myAvatarPath,
            "battery" to state.myBattery.coerceIn(0, 100),
            "mood" to state.myMood.trim(),
            "statusNote" to state.statusNote.trim(),
            "shareDistance" to state.shareDistance,
            "distanceKm" to if (state.shareDistance) state.distanceKm else null,
            "updatedAt" to now
        )

        db.collection("pairs")
            .document(code)
            .collection("members")
            .document(myId)
            .set(data, SetOptions.merge())
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { onComplete(false) }
    }

    /**
     * Listens for live updates from your partner inside the same pairCode room.
     * Any document in pairs/{pairCode}/members whose ID != myId is treated as the partner.
     */
    fun listenToPartner(
        pairCode: String,
        myId: String,
        onPartnerUpdate: (
            partnerName: String,
            partnerMascot: String,
            partnerAvatarPath: String?,
            partnerBattery: Int,
            statusNote: String,
            distanceKm: Int?,
            updatedAt: Long
        ) -> Unit
    ) {
        stopListening()

        val code = pairCode.trim().uppercase()
        if (code.isEmpty()) return

        listenerRegistration = db.collection("pairs")
            .document(code)
            .collection("members")
            .addSnapshotListener { snapshots, error ->
                if (error != null || snapshots == null) return@addSnapshotListener

                val partnerDoc = snapshots.documents.firstOrNull { it.id != myId }
                    ?: return@addSnapshotListener

                val name = partnerDoc.getString("name") ?: ""
                val mascot = partnerDoc.getString("mascot") ?: ""
                val avatarPath = partnerDoc.getString("avatarPath")
                val battery = (partnerDoc.getLong("battery") ?: 50L).toInt().coerceIn(0, 100)
                val note = partnerDoc.getString("statusNote") ?: ""
                val shareDist = partnerDoc.getBoolean("shareDistance") ?: false
                val dist = if (shareDist) partnerDoc.getLong("distanceKm")?.toInt() else null
                val updated = partnerDoc.getLong("updatedAt") ?: 0L

                onPartnerUpdate(name, mascot, avatarPath, battery, note, dist, updated)
            }
    }

    fun stopListening() {
        listenerRegistration?.remove()
        listenerRegistration = null
    }
}