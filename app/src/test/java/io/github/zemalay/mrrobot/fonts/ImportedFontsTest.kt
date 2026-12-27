package io.github.zemalay.mrrobot.fonts

import io.github.zemalay.mrrobot.data.ImportedFile
import io.github.zemalay.mrrobot.data.ImportedFont
import io.github.zemalay.mrrobot.data.Look
import io.github.zemalay.mrrobot.data.Settings
import io.github.zemalay.mrrobot.data.settingsFormat
import io.github.zemalay.mrrobot.model.Style
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ImportedFontsTest {
    private fun file(id: String, weight: Int = 400, italic: Boolean = false, boldest: Int = weight) =
        ImportedFile(id, checksum = "sum$id", lightest = weight, boldest = boldest, italic = italic)

    private fun font(id: String, family: String, vararg files: ImportedFile) = ImportedFont(id, family, family, files.toList())

    @Test
    fun `files of one family become one font`() {
        val (once, first) = emptyList<ImportedFont>().with("Plex", "Plex", file("1", 400))
        val (twice, second) = once.with("PLEX ", "PLEX", file("2", 700))
        assertEquals(first, second)
        assertEquals(listOf(font("1", "Plex", file("1", 400), file("2", 700))), twice)
    }

    @Test
    fun `the same weight again takes the place of the old file`() {
        val fonts = listOf(font("1", "Plex", file("1", 400), file("2", 700)))
        assertEquals(listOf(font("1", "Plex", file("2", 700), file("3", 400))), fonts.with("Plex", "Plex", file("3", 400)).first)
        assertEquals(3, fonts.with("Plex", "Plex", file("3", 400, italic = true)).first.single().files.size)
    }

    @Test
    fun `fonts without a family name are never joined`() {
        val (fonts, id) = listOf(font("1", "", file("1"))).with("", "a.ttf", file("2"))
        assertEquals("2", id)
        assertEquals(2, fonts.size)
    }

    @Test
    fun `replacing keeps the id and the name you gave`() {
        val mine = font("1", "Plex", file("1", 400), file("2", 700)).copy(name = "mine")
        val (fonts, id) = listOf(mine).with("Other", "Other", file("3"), replaces = "1")
        assertEquals("1", id)
        assertEquals(listOf(ImportedFont("1", "mine", "Other", listOf(file("3")))), fonts)
    }

    @Test
    fun `replacing a font that is gone adds it`() =
        assertEquals("3", emptyList<ImportedFont>().with("Other", "Other", file("3"), replaces = "1").second)

    @Test
    fun `what each weight is drawn with`() {
        val steps = font("1", "Plex", file("a", 700), file("b", 400), file("c", 400, italic = true))
        assertEquals(Weights.Steps(400, 700), steps.upright!!.weights)
        assertEquals("a", steps.upright!!.fileFor(700).id)
        assertEquals("c", steps.italic!!.fileFor(400).id)
        val variable = font("1", "Inter", file("a", 100, boldest = 900), file("b", 400))
        assertEquals(Weights.Range(100..900), variable.upright!!.weights)
        assertEquals("a", variable.upright!!.fileFor(400).id)
        assertNull(variable.italic)
    }

    @Test
    fun `a font with only italic files is drawn with them`() {
        val font = font("1", "Script", file("a", italic = true))
        assertEquals("a", font.upright!!.fileFor(400).id)
        assertNull("nothing to switch to", font.italic)
    }

    @Test
    fun `deleting the font of the page gives the phone's`() {
        val before = Settings(Look(base = Style(font = "imported:1", weight = 700)), listOf(font("1", "A"), font("2", "B")))
        assertEquals(Settings(Look(base = Style(font = "system:default", weight = 700)), listOf(font("2", "B"))), before.withoutFont("1"))
        assertEquals("imported:1", before.withoutFont("2").look.base.font)
    }

    @Test
    fun `fonts imported before version 0-4-0 are kept`() {
        val read = settingsFormat.read("""{"version":2,"look":{"base":{"font":"imported:7"}},"fonts":[{"id":"7","name":"Mine.ttf"}]}""")!!
        assertEquals("imported:7", read.look.base.font)
        assertEquals(listOf("7"), read.fonts.single().stored)
        assertNull(read.fonts.single().upright)
        assertEquals(listOf("8", "9"), font("7", "A", file("8"), file("9", 700)).stored)
    }
}
