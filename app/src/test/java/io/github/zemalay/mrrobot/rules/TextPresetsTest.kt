package io.github.zemalay.mrrobot.rules

import io.github.zemalay.mrrobot.data.ImportedFont
import io.github.zemalay.mrrobot.data.Look
import io.github.zemalay.mrrobot.data.Settings
import io.github.zemalay.mrrobot.data.TextPreset
import io.github.zemalay.mrrobot.data.settingsFormat
import io.github.zemalay.mrrobot.fonts.builtInFonts
import io.github.zemalay.mrrobot.fonts.withoutFont
import io.github.zemalay.mrrobot.model.LetterCase
import io.github.zemalay.mrrobot.model.Shadow
import io.github.zemalay.mrrobot.model.Size
import io.github.zemalay.mrrobot.model.Style
import io.github.zemalay.mrrobot.model.Tint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextPresetsTest {
    private val mine = Style(
        Size.Fixed(31f), Tint.Accent, 612, Shadow(on = true, blur = 3f), "builtin:oxanium", 0.07f,
        LetterCase.TITLE, 1.6f, slanted = true, underline = true, strike = true, ligatures = true,
    )

    @Test
    fun `the built-in presets are the ones asked for`() {
        val list = builtInPresets.map { preset ->
            val drawn = preset.style.drawn
            val font = builtInFonts.single { it.id == drawn.font }.name
            "${preset.name}: $font ${drawn.weight} ${drawn.sp} ${drawn.letterSpacing} ${drawn.letterCase} ${drawn.ligatures}"
        }
        assertEquals(
            """
            Red Shell: JetBrains Mono 500 22.0 0.03 LOWER false
            Classic Terminal: IBM Plex Mono 400 20.0 0.02 LOWER false
            Developer: Fira Code 500 21.0 0.0 ORIGINAL true
            Retro Terminal: Space Mono 400 20.0 0.05 ORIGINAL false
            Cyberpunk: Oxanium 600 22.0 0.06 UPPER false
            Modern Tech: Space Grotesk 500 24.0 0.0 ORIGINAL false
            Minimalist: Inter 500 20.0 0.0 ORIGINAL false
            Elegant: Outfit 400 22.0 0.02 ORIGINAL false
            """.trimIndent(),
            list.joinToString("\n"),
        )
    }

    @Test
    fun `a preset looks the same whatever came before`() = builtInPresets.forEach { preset ->
        val color = Tint.Accent
        assertEquals(preset.name, mine.with(preset).drawn, Style(color = color).with(preset).drawn)
    }

    @Test
    fun `the color stays`() {
        assertEquals(Tint.Accent, mine.with(builtInPresets.first()).color)
        assertEquals(null, Style().with(TextPreset("1", "a", mine.asPreset())).color)
    }

    @Test
    fun `a saved look comes back exactly`() = listOf(Style(), mine, Look().base, Style(weight = 300, lineHeight = 0f)).forEach { look ->
        val preset = TextPreset("1", "a", look.asPreset())
        assertEquals(look.drawn, mine.copy(color = look.color).with(preset).drawn)
        assertTrue(look.looksLike(preset))
        assertTrue("the color does not matter", look.copy(color = Tint.Custom(1)).looksLike(preset))
    }

    @Test
    fun `any change makes it a different look`() {
        val preset = TextPreset("1", "a", mine.asPreset())
        listOf(mine.copy(weight = null), mine.copy(size = Size.Fixed(30f)), mine.copy(ligatures = false), mine.copy(shadow = Shadow()))
            .forEach { assertTrue(!it.looksLike(preset)) }
    }

    @Test
    fun `new names are free`() {
        fun named(vararg names: String) = names.map { TextPreset(it, it, Style()) }
        assertEquals("my look", emptyList<TextPreset>().freeName("my look"))
        assertEquals("my look 3", named("my look", "My Look 2").freeName("my look"))
        assertEquals("built-in names are taken", "Red Shell 2", emptyList<TextPreset>().freeName("Red Shell"))
    }

    @Test
    fun `a number fits into the longest name`() {
        val long = "x".repeat(60)
        assertEquals("x".repeat(58) + " 2", listOf(TextPreset("1", long, Style())).freeName(long))
    }

    @Test
    fun `your presets are stored`() {
        val settings = Settings(textPresets = listOf(TextPreset("5", "night", mine.asPreset())))
        assertEquals(settings, settingsFormat.read(settingsFormat.write(settings)))
        assertEquals(emptyList<TextPreset>(), settingsFormat.read("""{"version":2}""")!!.textPresets)
    }

    @Test
    fun `values of stored presets are corrected`() {
        val read = settingsFormat.read(
            """{"version":2,"textPresets":[{"id":"5","name":"a","style":{"font":"imported:9","weight":4500}},{"id":"5","name":"b","style":{}}]}""",
        )!!.textPresets.single()
        assertEquals("system:default", read.style.font)
        assertEquals(900, read.style.weight)
    }

    @Test
    fun `deleting an imported font changes the presets that use it`() {
        val before = Settings(
            fonts = listOf(ImportedFont("1", "A")),
            textPresets = listOf(TextPreset("5", "a", Style(font = "imported:1", weight = 700)), TextPreset("6", "b", mine)),
        )
        val after = before.withoutFont("1").textPresets
        assertEquals(listOf(Style(font = "system:default", weight = 700), mine), after.map { it.style })
    }
}
