package si.uckoquiz.app.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import si.uckoquiz.app.R
import si.uckoquiz.app.domain.AuthRepository
import si.uckoquiz.app.domain.AuthUser
import si.uckoquiz.app.ui.components.UckoButton
import si.uckoquiz.app.ui.theme.UckoBlue
import si.uckoquiz.app.ui.theme.UckoQuizTheme
import si.uckoquiz.app.ui.theme.UckoRed

/** Zaslon za prijavo: ustvari ViewModel in javi, ko je učenec prijavljen. */
@Composable
fun SignInRoute(auth: AuthRepository, onSignedIn: (AuthUser) -> Unit) {
    val viewModel: SignInViewModel = viewModel(factory = SignInViewModel.factory(auth))
    SignInScreen(
        state = viewModel.state,
        onEmail = viewModel::onEmail,
        onPassword = viewModel::onPassword,
        onMode = viewModel::onMode,
        onSubmit = { viewModel.onSubmit(onSignedIn) },
    )
}

@Composable
fun SignInScreen(
    state: SignInState,
    onEmail: (String) -> Unit,
    onPassword: (String) -> Unit,
    onMode: (SignInMode) -> Unit,
    onSubmit: () -> Unit,
) {
    val (title, button) = when (state.mode) {
        SignInMode.SIGN_IN -> "Prijava" to "Prijavi se"
        SignInMode.REGISTER -> "Nov račun" to "Ustvari račun"
        SignInMode.RESET -> "Pozabljeno geslo" to "Pošlji e-pošto"
    }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Image(painterResource(R.drawable.ucko_happy), contentDescription = "Chadko", modifier = Modifier.size(140.dp))
            Spacer(Modifier.height(16.dp))
            Text(title, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(24.dp))

            OutlinedTextField(
                value = state.email,
                onValueChange = onEmail,
                label = { Text("E-naslov") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            )
            if (state.mode != SignInMode.RESET) {
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = state.password,
                    onValueChange = onPassword,
                    label = { Text("Geslo") },
                    supportingText = if (state.mode == SignInMode.REGISTER) {
                        { Text("Vsaj 6 znakov.") }
                    } else null,
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            state.error?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, color = UckoRed, textAlign = TextAlign.Center)
            }
            state.info?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, color = UckoBlue, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(24.dp))
            UckoButton(text = button, enabled = state.canSubmit, onClick = onSubmit)
            Spacer(Modifier.height(8.dp))

            when (state.mode) {
                SignInMode.SIGN_IN -> {
                    TextButton(onClick = { onMode(SignInMode.REGISTER) }) { Text("Nimaš računa? Ustvari ga") }
                    TextButton(onClick = { onMode(SignInMode.RESET) }) { Text("Pozabil/a si geslo?") }
                }
                else -> TextButton(onClick = { onMode(SignInMode.SIGN_IN) }) { Text("Nazaj na prijavo") }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun SignInPreview() {
    UckoQuizTheme {
        SignInScreen(
            state = SignInState(email = "maja@example.com", error = authErrorMessage("ERROR_WRONG_PASSWORD")),
            onEmail = {}, onPassword = {}, onMode = {}, onSubmit = {},
        )
    }
}
