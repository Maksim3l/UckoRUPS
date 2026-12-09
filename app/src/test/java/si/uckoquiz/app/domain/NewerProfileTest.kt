package si.uckoquiz.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NewerProfileTest {
    private val phone = UserProfile(displayName = "Telefon", xp = 120)
    private val cloud = UserProfile(displayName = "Oblak", xp = 80)

    @Test
    fun moreXpWinsAndCloudWinsATie() {
        assertEquals(phone, newerProfile(phone, cloud))
        assertEquals(cloud, newerProfile(phone.copy(xp = 50), cloud))
        assertEquals(cloud, newerProfile(phone.copy(xp = 80), cloud))
    }

    @Test
    fun missingSideTakesTheOther() {
        assertEquals(cloud, newerProfile(null, cloud))
        assertEquals(phone, newerProfile(phone, null))
        assertNull(newerProfile(null, null))
    }
}
