package si.uckoquiz.app.domain

/** Prijavljen uporabnik. Anonimen je, dokler si ne ustvari računa z e-naslovom. */
data class AuthUser(val uid: String, val email: String?, val isAnonymous: Boolean)

interface AuthRepository {
    val currentUser: AuthUser?
    suspend fun signIn(email: String, password: String): AuthUser

    /** Nov račun. Anonimen uporabnik se poveže z e-naslovom, zato njegov napredek ostane. */
    suspend fun register(email: String, password: String): AuthUser
    suspend fun sendPasswordReset(email: String)
    fun signOut()
}
