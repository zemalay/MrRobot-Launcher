package io.github.zemalay.mrrobot.data

import io.github.zemalay.mrrobot.model.Align
import io.github.zemalay.mrrobot.model.LetterCase
import io.github.zemalay.mrrobot.model.PageLayout
import io.github.zemalay.mrrobot.model.Shadow
import io.github.zemalay.mrrobot.model.Size
import io.github.zemalay.mrrobot.model.SortBy
import io.github.zemalay.mrrobot.model.Style
import io.github.zemalay.mrrobot.model.Tint
import io.github.zemalay.mrrobot.model.parseHex
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonFormatTest {
    private val format = settingsFormat

    @Test
    fun `what is written is read back`() {
        val redShell = Settings(
            look = Look(
                colors = Colors(text = -1, accent = 0xFFFF0033.toInt(), background = 0x80000000.toInt()),
                bars = Bars(hideStatus = true, hideNavigation = true),
                base = Style(
                    Size.Fixed(30f), weight = 512, shadow = Shadow(on = true, blur = 4f), font = "imported:7",
                    letterSpacing = 0.03f, letterCase = LetterCase.LOWER, lineHeight = 1.35f,
                    slanted = true, underline = false, strike = true, ligatures = false,
                ),
            ),
            fonts = listOf(ImportedFont("7", "Mine.ttf")),
        )
        assertEquals(redShell, format.read(format.write(redShell)))
    }

    @Test
    fun `defaults are written out`() = assertTrue("\"hideStatus\"" in format.write(Settings()))

    @Test
    fun `an empty object gives the defaults`() = assertEquals(Settings(), format.read("""{"version":2}"""))

    @Test
    fun `unknown fields and unknown choices are ignored`() {
        val newer = """{"version":9,"new":1,"look":{"base":{"letterCase":"WAVY","new":1,"weight":300}}}"""
        assertEquals(Settings(Look(base = Style(weight = 300))), format.read(newer))
    }

    @Test
    fun `a page from before layouts keeps its places`() {
        val old = """{"version":2,"look":{"base":{"weight":300}}}"""
        assertEquals(PageLayout(0, Align.START, 20f, 48f, 16f, 16f, 0f, 0f), format.read(old)!!.look.layout)
    }

    @Test
    fun `a layout is kept, and corrected where it is out of range`() {
        val mine = Settings(Look(layout = PageLayout(3, Align.END, 8f, 36f, 49f, 0f, 200f, 40f)))
        assertEquals(mine, format.read(format.write(mine)))
        val odd = """{"version":2,"look":{"layout":{"columns":9,"align":"DIAGONAL","gap":-5,"rowHeight":1,"left":999,"right":-1,"top":9999,"bottom":-1}}}"""
        assertEquals(PageLayout(4, Align.START, 0f, 24f, 200f, 0f, 600f, 0f), format.read(odd)!!.look.layout)
    }

    @Test
    fun `values out of range are corrected`() {
        val look = format.read(
            """{"version":2,"look":{"base":{"letterSpacing":9,"lineHeight":7,"size":{"type":"fixed","sp":500},"weight":4500,
               "shadow":{"blur":99,"dx":-99}}}}""",
        )!!.look
        assertEquals(0.3f, look.base.letterSpacing)
        assertEquals(2.5f, look.base.lineHeight)
        assertEquals(Size.Fixed(96f), look.base.size)
        assertEquals(900, look.base.weight)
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
    fun `an imported font without its file is the phone's font`() =
        assertEquals("system:default", format.read("""{"version":2,"look":{"base":{"font":"imported:7"}}}""")!!.look.base.font)

    @Test
    fun `line height zero means automatic and stays zero`() =
        assertEquals(0f, format.read("""{"version":2,"look":{"base":{"lineHeight":0}}}""")!!.look.base.lineHeight)

    @Test
    fun `a file from version 0-2-0 keeps its look`() {
        val stored = """{"version":1,"look":{
            "text":{"font":"JETBRAINS_MONO","fontFile":{"id":"7","name":"Mine.ttf"},"letterSpacing":0.03,"letterCase":"LOWER"},
            "colors":{"text":"#FFFFFFFF","accent":"#FFFF0033","background":"#FF000000"},
            "bars":{"hideStatus":true,"hideNavigation":false},
            "base":{"size":{"type":"fixed","sp":96.0},"color":{"type":"text"},"weight":null,
                    "shadow":{"on":false,"color":"#FFFF0000","blur":8.0,"dx":0.0,"dy":0.0}}}}"""
        val expected = Settings(
            Look(
                Colors(-1, 0xFFFF0033.toInt()), Bars(hideStatus = true),
                Style(
                    Size.Fixed(96f), Tint.Text, shadow = Shadow(), font = "builtin:jetbrains-mono",
                    letterSpacing = 0.03f, letterCase = LetterCase.LOWER,
                ),
            ),
            listOf(ImportedFont("7", "Mine.ttf")),
        )
        assertEquals(expected, format.read(stored))
        assertEquals(expected, format.read(format.write(expected)))
    }

    @Test
    fun `each font choice of version 0-2-0 is kept`() {
        fun font(text: String) = format.read("""{"look":{"text":$text}}""")!!.look.base.font
        assertEquals("system:default", font("""{"font":"PHONE"}"""))
        assertEquals("system:default", font("""{"font":"COMIC"}"""))
        assertEquals("builtin:vt323", font("""{"font":"VT323"}"""))
        assertEquals("imported:7", font("""{"font":"FILE","fontFile":{"id":"7","name":"Mine.ttf"}}"""))
        assertEquals("system:default", font("""{"font":"FILE"}"""))
    }

    @Test
    fun `an old file without text settings does not get the new font`() =
        assertEquals("system:default", format.read("""{"look":{"bars":{"hideStatus":true}}}""")!!.look.base.font)

    @Test
    fun `color codes`() {
        assertEquals(0xFFFF0033.toInt(), parseHex("#FF0033"))
        assertEquals(0xFFFF0033.toInt(), parseHex("f03"))
        assertEquals(0x80FF0033.toInt(), parseHex("#80FF0033"))
        listOf("", "#", "#GG0033", "#12345", "+FF003", "#-F0033").forEach { assertNull(it, parseHex(it)) }
    }

    @Test
    fun `hidden and pinned apps and the order are kept`() {
        val mine = Settings(
            look = Look(layout = PageLayout(sort = SortBy.LAST_OPENED, reversed = true)),
            hidden = setOf("app|0|b/.B", "app|95|b/.B"), pinned = listOf("app|0|z/.Z", "app|0|a/.A"),
        )
        assertEquals(mine, format.read(format.write(mine)))
    }

    @Test
    fun `a file from before hidden apps shows every app from A to Z`() {
        val old = format.read("""{"version":2,"look":{"layout":{"columns":2}},"favorites":["builtin:inter"]}""")!!
        assertEquals(emptySet<String>() to emptyList<String>(), old.hidden to old.pinned)
        assertEquals(PageLayout(columns = 2), old.look.layout)
        assertEquals(SortBy.NAME, format.read("""{"version":2,"look":{"layout":{"sort":"WAVY"}}}""")!!.look.layout.sort)
    }

    @Test
    fun `an app pinned twice in a damaged file is pinned once`() =
        assertEquals(listOf("a", "b"), format.read("""{"version":2,"pinned":["a","b","a"]}""")!!.pinned)

    @Test
    fun `own names are kept, and unusable ones in a damaged file are dropped`() {
        val mine = Settings(names = mapOf("app|0|b/.B" to "code", "app|95|b/.B" to "code"))
        assertEquals(mine, format.read(format.write(mine)))
        assertEquals(emptyMap<String, String>(), format.read("""{"version":2}""")!!.names)
        assertEquals(mapOf("b" to "x y"), format.read("""{"version":2,"names":{"a":" ","b":"x\ny"}}""")!!.names)
    }

    @Test
    fun `the wallpaper picture is kept, and corrected where it is out of range`() {
        val mine = Settings(picture = Picture(20, 7, Crop(0.3f, 0.6f, 1.4f)))
        assertEquals(mine, format.read(format.write(mine)))
        val odd = """{"version":2,"picture":{"blur":400,"crop":{"x":-1,"y":9,"zoom":0}}}"""
        assertEquals(Picture(100, -1, Crop(0f, 1f, 1f)), format.read(odd)!!.picture)
        assertNull(format.read("""{"version":2}""")!!.picture)
    }
}
