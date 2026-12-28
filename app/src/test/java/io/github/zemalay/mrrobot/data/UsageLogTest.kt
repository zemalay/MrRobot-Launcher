package io.github.zemalay.mrrobot.data

import io.github.zemalay.mrrobot.rules.mostUsed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageLogTest {
    @Test
    fun `an app counts as unopened from when counting began or from its installation`() {
        assertNull("nothing counted yet", UsageLog().unopenedSince("a", 50))
        val log = UsageLog().launched("b", 100)
        assertEquals(100L, log.unopenedSince("a", 50))
        assertEquals(200L, log.unopenedSince("a", 200))
        assertNull(log.unopenedSince("b", 50))
        assertTrue(log.opened("b"))
        assertFalse(log.opened("a"))
    }

    @Test
    fun `a forgotten app counts from then on and starts over`() {
        val log = UsageLog().launched("a", 100).launched("b", 110).forgotten("a", 300)
        assertFalse(log.opened("a"))
        assertEquals(300L, log.unopenedSince("a", 50))
        assertEquals(listOf("b"), log.mostUsed(listOf("a", "b"), 300))
        assertEquals(1, log.launched("a", 400).apps.getValue("a").launches)
        assertEquals(1.0, log.launched("a", 400).apps.getValue("a").score, 0.0)
        assertEquals("written and read", log, usageFormat.read(usageFormat.write(log)))
    }
}
