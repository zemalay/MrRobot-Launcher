package io.github.zemalay.mrrobot.fonts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FontGuardTest {
    @get:Rule val folder = TemporaryFolder()

    /** As after a start of the app; [crashed] is what the phone says about its last end. */
    private fun start(crashed: Boolean = true) = FontGuard(folder.root.resolve("guard")) { crashed }

    @Test
    fun `a font that crashed the app is skipped from then on`() {
        start().begin("7")
        assertEquals(setOf("7"), start().newlySkipped)
        assertTrue(start().isSkipped("7"))
        assertEquals("told once", emptySet<String>(), start().newlySkipped)
    }

    @Test
    fun `a font that was drawn is fine`() {
        start().run { begin("7"); passed("7") }
        assertFalse(start().isSkipped("7"))
    }

    @Test
    fun `only the font in use is blamed`() {
        start().run { begin("7"); passed("7"); begin("8") }
        assertEquals(setOf("8"), start().newlySkipped)
    }

    @Test
    fun `an end that was no crash blames nothing`() {
        start().begin("7")
        assertFalse(start(crashed = false).isSkipped("7"))
        assertFalse("and leaves no mark", start().isSkipped("7"))
    }

    @Test
    fun `a skipped font can be tried again`() {
        start().begin("7")
        start().forgive("7")
        assertFalse(start().isSkipped("7"))
    }

    @Test
    fun `a font used by the start itself is not blamed before it crashed`() {
        val guard = start()
        guard.begin("7")
        assertFalse(guard.isSkipped("7"))
    }
}
