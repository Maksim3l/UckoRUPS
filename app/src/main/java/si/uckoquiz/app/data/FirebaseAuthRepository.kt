package si.uckoquiz.app.data

import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.tasks.await
import si.uckoquiz.app.domain.AuthRepository
import si.uckoquiz.app.domain.AuthUser

class FirebaseAuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : AuthRepository {

    init {
        // e-pošta za ponastavitev gesla v slovenščini
        auth.setLanguageCode("sl")
    }

    override val currentUser: AuthUser?
        get() = auth.currentUser?.toAuthUser()

    override suspend fun signIn(email: String, password: String): AuthUser =
        auth.signInWithEmailAndPassword(email.trim(), password).await().user!!.toAuthUser()

    override suspend fun register(email: String, password: String): AuthUser {
        val anonymous = auth.currentUser?.takeIf { it.isAnonymous }
        val result = if (anonymous != null) {
            anonymous.linkWithCredential(EmailAuthProvider.getCredential(email.trim(), password)).await()
        } else {
            auth.createUserWithEmailAndPassword(email.trim(), password).await()
        }
        return result.user!!.toAuthUser()
    }

    override suspend fun sendPasswordReset(email: String) {
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    override fun signOut() = auth.signOut()

    private fun FirebaseUser.toAuthUser() = AuthUser(uid, email, isAnonymous)
}
