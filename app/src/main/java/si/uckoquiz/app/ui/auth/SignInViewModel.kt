package si.uckoquiz.app.ui.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.launch
import si.uckoquiz.app.domain.AuthRepository
import si.uckoquiz.app.domain.AuthUser

enum class SignInMode { SIGN_IN, REGISTER, RESET }

data class SignInState(
    val mode: SignInMode = SignInMode.SIGN_IN,
    val email: String = "",
    val password: String = "",
    val loading: Boolean = false,
    val error: String? = null,
    val info: String? = null,
) {
    val canSubmit: Boolean
        get() = !loading && email.isNotBlank() && (mode == SignInMode.RESET || password.isNotEmpty())
}

/** Prijava, registracija in ponastavitev gesla na enem zaslonu. */
class SignInViewModel(private val auth: AuthRepository) : ViewModel() {

    var state by mutableStateOf(SignInState())
        private set

    fun onEmail(email: String) {
        state = state.copy(email = email, error = null)
    }

    fun onPassword(password: String) {
        state = state.copy(password = password, error = null)
    }

    fun onMode(mode: SignInMode) {
        state = state.copy(mode = mode, password = "", error = null, info = null)
    }

    fun onSubmit(onSignedIn: (AuthUser) -> Unit) {
        val current = state
        if (!current.canSubmit) return
        state = current.copy(loading = true, error = null, info = null)
        viewModelScope.launch {
            try {
                val user = when (current.mode) {
                    SignInMode.SIGN_IN -> auth.signIn(current.email, current.password)
                    SignInMode.REGISTER -> auth.register(current.email, current.password)
                    SignInMode.RESET -> {
                        auth.sendPasswordReset(current.email)
                        state = state.copy(loading = false, info = "Poslali smo ti e-pošto za novo geslo.")
                        return@launch
                    }
                }
                // ViewModel preživi odjavo, zato se e-naslov in geslo ne smeta ohraniti za naslednjega.
                state = SignInState()
                onSignedIn(user)
            } catch (e: Exception) {
                state = state.copy(loading = false, error = authErrorMessage(authErrorCode(e)))
            }
        }
    }

    companion object {
        fun factory(auth: AuthRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { SignInViewModel(auth) }
        }
    }
}
