package si.uckoquiz.app.data

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import si.uckoquiz.app.domain.ProfileRepository
import si.uckoquiz.app.domain.UserProfile

/** Profil je dokument users/{uid}; napredek lekcij je pod njim v users/{uid}/progress. */
class FirestoreProfileRepository(
    private val uid: String,
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : ProfileRepository {

    private val doc get() = db.collection("users").document(uid)

    override suspend fun load(): UserProfile? {
        val snap = doc.get().await()
        return if (snap.exists()) snap.toObject(UserProfile::class.java) else null
    }

    override suspend fun save(profile: UserProfile) {
        doc.set(profile).await()
    }
}
