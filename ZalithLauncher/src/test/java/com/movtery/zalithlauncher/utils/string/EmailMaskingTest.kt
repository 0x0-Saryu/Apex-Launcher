package com.movtery.zalithlauncher.utils.string

import org.junit.Assert.assertEquals
import org.junit.Test

class EmailMaskingTest {
    @Test
    fun `maskEmailAddress preserves domain and hides local characters`() {
        assertEquals("rd***@gmail.com", maskEmailAddress("rdn.player@gmail.com"))
        assertEquals("a***@b.com", maskEmailAddress("a@b.com"))
        assertEquals("ab***@domain.org", maskEmailAddress("ab@domain.org"))
        assertEquals("pl***", maskEmailAddress("playername"))
        assertEquals("", maskEmailAddress("   "))
    }
}
