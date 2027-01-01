package io.github.zemalay.mrrobot.data

import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class UndoCopyTest {
    @get:Rule
    val temporary = TemporaryFolder()

    private lateinit var undo: UndoCopy

    @Before
    fun make() {
        undo = UndoCopy(temporary.root)
    }

    private fun keep(text: String) = runBlocking { undo.keep { it.writeText(text) } }

    private fun files() = temporary.root.listFiles()!!.map { it.name }

    @Test
    fun `a restore that worked leads back to just before it`() {
        keep("first")
        undo.settle(worked = true)
        keep("second")
        undo.settle(worked = true)
        assertEquals("second", undo.file.readText())
        assertEquals(1, files().size)
    }

    @Test
    fun `a failed restore gives back the way to before the last one`() {
        keep("first")
        undo.settle(worked = true)
        keep("second")
        undo.settle(worked = false)
        assertEquals("first", undo.file.readText())
        assertEquals(1, files().size)
    }

    @Test
    fun `without an earlier copy a failed restore leaves nothing to undo`() {
        keep("first")
        undo.settle(worked = false)
        assertNull(undo.time)
        assertEquals(0, files().size)
    }

    @Test
    fun `a copy that cannot be written leaves the last one`() {
        keep("first")
        undo.settle(worked = true)
        assertThrows(IOException::class.java) { runBlocking { undo.keep { throw IOException("full") } } }
        assertEquals("first", undo.file.readText())
        assertEquals(1, files().size)
    }

    @Test
    fun `when the app was stopped, the newest whole copy counts`() {
        keep("first")
        undo.settle(worked = true)
        keep("second") // stopped before it was settled
        UndoCopy(temporary.root).tidy(System.currentTimeMillis())
        assertEquals("second", undo.file.readText())
        assertEquals(1, files().size)

        keep("third")
        undo.file.delete() // stopped between moving the last copy away and the new one in
        undo.tidy(System.currentTimeMillis())
        assertEquals("second", undo.file.readText())
    }

    @Test
    fun `it goes away after a week`() {
        keep("first")
        undo.settle(worked = true)
        undo.tidy(undo.time!! + TimeUnit.DAYS.toMillis(6))
        assertEquals("first", undo.file.readText())
        undo.tidy(undo.time!! + TimeUnit.DAYS.toMillis(8))
        assertNull(undo.time)
    }
}
