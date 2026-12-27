package io.github.zemalay.mrrobot.data

import io.github.zemalay.mrrobot.model.Shadow
import io.github.zemalay.mrrobot.model.Size
import io.github.zemalay.mrrobot.model.Style
import io.github.zemalay.mrrobot.model.parseHex
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonFormatTest {
    private val format = JsonFormat(Settings.serializer(), emptyList(), Settings::valid)

    @Test
    fun `what is written is read back`() {
        val redShell = Settings(
            look = Look(
                text = TextLook(FontChoice.JETBRAINS_MONO, FontFile("7", "Mine.ttf"), 0.03f, LetterCase.LOWER),
                colors = Colors(text = -1, accent = 0xFFFF0033.toInt(), background = 0x80000000.toInt()),
                bars = Bars(hideStatus = true, hideNavigation = true),
                base = Style(Size.Fixed(30f), weight = 500, shadow = Shadow(on = true, blur = 4f)),
            ),
        )
        assertEquals(redShell, format.read(format.write(redShell)))
    }

    @Test
    fun `defaults are written out`() = assertTrue("\"hideStatus\"" in format.write(Settings()))

    @Test
    fun `an empty object gives the defaults`() = assertEquals(Settings(), format.read("{}"))

    @Test
    fun `unknown fields and unknown choices are ignored`() {
        val newer = """{"version":9,"new":1,"look":{"text":{"font":"COMIC","letterCase":"LOWER"}}}"""
        assertEquals(Settings(look = Look(text = TextLook(letterCase = LetterCase.LOWER))), format.read(newer))
    }

    @Test
    fun `values out of range are corrected`() {
        val look = format.read(
            """{"look":{"text":{"letterSpacing":9},"base":{"size":{"type":"fixed","sp":500},"weight":450,
               "shadow":{"blur":99,"dx":-99}}}}""",
        )!!.look
        assertEquals(0.3f, look.text.letterSpacing)
        assertEquals(Size.Fixed(96f), look.base.size)
        assertEquals(500, look.base.weight)
        assertEquals(24f, look.base.shadow!!.blur)
        assertEquals(-12f, look.base.shadow.dx)
    }

    @Test
    fun `broken text is reported, never thrown`() {
        val deep = "{\"look\":".repeat(50_000)
        listOf("", "{", "[]", "null", "\u0000\u0001", """{"look":5}""", """{"look":{"colors":{"text":"red"}}}""", deep)
            .forEach { assertNull(it.take(40), format.read(it)) }
    }

    @Test
    fun `old files are upgraded in order`() {
        fun rename(from: String, to: String) = { old: JsonObject ->
            JsonObject(old.filterKeys { it != from } + (to to old.getValue(from)))
        }
        val upgrading = JsonFormat(Settings.serializer(), listOf(rename("a", "b"), rename("b", "look")), Settings::valid)
        val read = upgrading.read("""{"version":1,"a":{"bars":{"hideStatus":true}}}""")!!
        assertTrue(read.look.bars.hideStatus)
        assertTrue("\"version\": 3" in upgrading.write(read))
        assertEquals(read, upgrading.read(upgrading.write(read)))
    }

    @Test
    fun `an imported font without its file is the phone's font`() {
        val format = JsonFormat(Settings.serializer(), emptyList(), Settings::valid)
        assertEquals(FontChoice.PHONE, format.read("""{"look":{"text":{"font":"FILE"}}}""")!!.look.text.font)
    }

    @Test
    fun `color codes`() {
        assertEquals(0xFFFF0033.toInt(), parseHex("#FF0033"))
        assertEquals(0xFFFF0033.toInt(), parseHex("f03"))
        assertEquals(0x80FF0033.toInt(), parseHex("#80FF0033"))
        listOf("", "#", "#GG0033", "#12345", "+FF003", "#-F0033").forEach { assertNull(it, parseHex(it)) }
    }
}
