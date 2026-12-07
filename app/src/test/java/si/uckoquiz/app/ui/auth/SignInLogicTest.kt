package si.uckoquiz.app.ui.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SignInLogicTest {
    @Test
    fun knownCodesGetTheirOwnMessage() {
        val fallback = authErrorMessage(null)
        listOf(
            "ERROR_WRONG_PASSWORD", "ERROR_USER_NOT_FOUND", "ERROR_EMAIL_ALREADY_IN_USE",
            "ERROR_WEAK_PASSWORD", "ERROR_INVALID_EMAIL", NETWORK_ERROR,
        ).forEach { assertNotEquals(it, fallback, authErrorMessage(it)) }
        assertEquals(fallback, authErrorMessage("ERROR_SOMETHING_NEW"))
    }

    @Test
    fun resetNeedsOnlyEmail() {
        assertTrue(SignInState(mode = SignInMode.RESET, email = "a@b.si").canSubmit)
        assertFalse(SignInState(email = "a@b.si").canSubmit)
        assertFalse(SignInState(email = "a@b.si", password = "x", loading = true).canSubmit)
    }
}
