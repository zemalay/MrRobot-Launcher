package io.github.zemalay.mrrobot.fonts

import io.github.zemalay.mrrobot.data.ImportedFile
import io.github.zemalay.mrrobot.data.ImportedFont
import io.github.zemalay.mrrobot.data.Settings
import io.github.zemalay.mrrobot.data.settingsFormat
import io.github.zemalay.mrrobot.ui.settings.FontEntry
import io.github.zemalay.mrrobot.ui.settings.FontFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FontFilterTest {
    private val own = ImportedFont("7", "Mine", files = listOf(ImportedFile("7", "", 300, 700)))
    private val all = builtInFonts.map(::FontEntry) + FontEntry(own)
    private fun FontFilter.names(liked: Set<String> = emptySet()) = of(all, liked).map { it.name }

    @Test
    fun `each choice narrows the list`() {
        assertEquals(39, FontFilter().names().size)
        assertEquals(listOf("Exo 2"), FontFilter("éxo").names())
        assertEquals(listOf("Orbitron"), FontFilter(favorites = true).names(setOf("builtin:orbitron")))
        assertEquals(listOf("Departure Mono", "VT323", "Doto"), FontFilter(categories = setOf(Category.RETRO), mono = true).names())
        assertEquals(listOf("Oxanium", "Orbitron", "Exo 2", "Mine"), FontFilter(categories = setOf(Category.CYBERPUNK, Category.CUSTOM), variable = true).names())
        assertTrue("nobody knows", listOf(true, false).none { "Mine" in FontFilter(mono = it).names() })
    }

    @Test
    fun `favorites are kept, but not those of deleted fonts`() {
        val settings = Settings(fonts = listOf(own), favorites = setOf("builtin:vt323", "imported:7"))
        assertEquals(settings, settingsFormat.read(settingsFormat.write(settings)))
        assertEquals(setOf("builtin:vt323"), settings.withoutFont("7").favorites)
        assertEquals(setOf("builtin:vt323"), settingsFormat.read(settingsFormat.write(settings.copy(fonts = emptyList())))!!.favorites)
        assertEquals("settings from before", emptySet<String>(), settingsFormat.read("""{"version": 2}""")!!.favorites)
    }
}
