package si.uckoquiz.app.ui.auth

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException

const val NETWORK_ERROR = "NETWORK"

/** Koda napake Firebase Auth (npr. ERROR_WRONG_PASSWORD) ali NETWORK, če ni povezave. */
fun authErrorCode(error: Throwable): String? = when (error) {
    is FirebaseNetworkException -> NETWORK_ERROR
    is FirebaseAuthException -> error.errorCode
    else -> null
}

/** Sporočilo za učenca, ko prijava, registracija ali ponastavitev gesla ne uspe. */
fun authErrorMessage(code: String?): String = when (code) {
    "ERROR_WRONG_PASSWORD" -> "Geslo ni pravilno."
    "ERROR_USER_NOT_FOUND" -> "Računa s tem e-naslovom ni. Ustvari nov račun."
    // Firebase pri zaščiti e-naslovov ne pove, ali je napačno geslo ali e-naslov
    "ERROR_INVALID_CREDENTIAL" -> "E-naslov ali geslo ni pravilno."
    "ERROR_EMAIL_ALREADY_IN_USE", "ERROR_CREDENTIAL_ALREADY_IN_USE" -> "Ta e-naslov že ima račun. Prijavi se."
    "ERROR_WEAK_PASSWORD" -> "Geslo je prekratko. Uporabi vsaj 6 znakov."
    "ERROR_INVALID_EMAIL" -> "E-naslov ni pravilen."
    "ERROR_TOO_MANY_REQUESTS" -> "Preveč poskusov. Počakaj malo in poskusi znova."
    NETWORK_ERROR -> "Ni povezave z internetom. Poskusi znova."
    else -> "Nekaj je šlo narobe. Poskusi znova."
}
