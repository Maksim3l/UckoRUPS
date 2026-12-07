package si.uckoquiz.app.data

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import si.uckoquiz.app.domain.AuthRepository
import si.uckoquiz.app.domain.Chapter
import si.uckoquiz.app.domain.ContentRepository
import si.uckoquiz.app.domain.Lesson
import si.uckoquiz.app.domain.LessonProgress
import si.uckoquiz.app.domain.Subject

class FirestoreContentRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: AuthRepository = FirebaseAuthRepository()
) : ContentRepository {

    // Prijavo zahteva UckoApp, zato tu ni več anonimne prijave.
    private fun ensureUid(): String =
        auth.currentUser?.uid ?: error("Ni prijavljenega uporabnika")

    override suspend fun getSubjects(): List<Subject> {
        ensureUid() // pravila dovolijo branje vsebine samo prijavljenim (tudi anonimnim)
        return db.collection("subjects").get().await()
            .toObjects(Subject::class.java)
            .sortedBy { it.order }
    }

    override suspend fun getChapters(subjectId: String): List<Chapter> {
        ensureUid()
        return db.collection("chapters").whereEqualTo("subjectId", subjectId).get().await()
            .toObjects(Chapter::class.java)
            .sortedBy { it.order }
    }

    override suspend fun getLessons(chapterId: String): List<Lesson> {
        ensureUid()
        return db.collection("lessons").whereEqualTo("chapterId", chapterId).get().await()
            .toObjects(Lesson::class.java)
            .sortedBy { it.order }
    }

    override suspend fun getLesson(lessonId: String): Lesson {
        ensureUid()
        return db.collection("lessons").document(lessonId).get().await()
            .toObject(Lesson::class.java)
            ?: error("Lesson not found: $lessonId")
    }

    override suspend fun getProgress(): Map<String, LessonProgress> {
        val uid = ensureUid()
        val docs = db.collection("users").document(uid).collection("progress").get().await()
        return docs.documents.associate { doc ->
            doc.id to (doc.toObject(LessonProgress::class.java) ?: LessonProgress())
        }
    }

    override suspend fun saveResult(lessonId: String, stars: Int, xp: Int, mistakes: List<String>, perfect: Boolean) {
        val uid = ensureUid()
        val ref = db.collection("users").document(uid).collection("progress").document(lessonId)
        val old = ref.get().await().toObject(LessonProgress::class.java) ?: LessonProgress()
        ref.set(
            old.copy(
                stars = maxOf(old.stars, stars),
                attempts = old.attempts + 1,
                bestScore = maxOf(old.bestScore, xp),
                mistakes = mistakes,
                completedAt = System.currentTimeMillis(),
                perfect = old.perfect || perfect
            )
        ).await()
    }

    override suspend fun saveMistakes(lessonId: String, mistakes: List<String>) {
        val uid = ensureUid()
        db.collection("users").document(uid).collection("progress").document(lessonId)
            .update("mistakes", mistakes).await()
    }
}