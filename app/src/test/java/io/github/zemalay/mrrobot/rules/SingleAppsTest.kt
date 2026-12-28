package io.github.zemalay.mrrobot.rules

import io.github.zemalay.mrrobot.data.AppSettings
import io.github.zemalay.mrrobot.data.ImportedFont
import io.github.zemalay.mrrobot.data.Look
import io.github.zemalay.mrrobot.data.Settings
import io.github.zemalay.mrrobot.data.settingsFormat
import io.github.zemalay.mrrobot.fonts.withoutFont
import io.github.zemalay.mrrobot.model.LetterCase
import io.github.zemalay.mrrobot.model.Shadow
import io.github.zemalay.mrrobot.model.Size
import io.github.zemalay.mrrobot.model.Style
import io.github.zemalay.mrrobot.model.Tint
import org.junit.Assert.assertEquals
import org.junit.Test

class SingleAppsTest {
    private val github = "app|0|com.github.android/.Main"
    private val page = Look().base
    private val full = Style(
        Size.Fixed(31f), Tint.Accent, 612, Shadow(on = true, blur = 3f), "builtin:oxanium", 0.07f,
        LetterCase.TITLE, 1.6f, slanted = true, underline = true, strike = true, ligatures = true,
    )

    @Test
    fun `an app follows the page except where it has its own value`() {
        val own = Style(font = "builtin:fira-code", color = Tint.Accent)
        assertEquals(page.copy(font = "builtin:fira-code", color = Tint.Accent), own.over(page))
        val later = page.copy(font = "builtin:inter", size = Size.Fixed(30f))
        assertEquals("its font stays, the size follows", later.copy(font = "builtin:fira-code", color = Tint.Accent), own.over(later))
    }

    @Test
    fun `every property can be an app's own`() {
        assertEquals(full, full.over(page))
        assertEquals(full, Style().over(full))
        assertEquals("same order of priority as resolve", resolve(listOf(full, page)), full.over(page).drawn)
    }

    @Test
    fun `a change sets only what was changed`() =
        assertEquals(Style(weight = 700), Style().changed(page) { it.copy(weight = 700) })

    @Test
    fun `choosing what the page already has keeps it when the page changes`() =
        assertEquals(Style(font = page.font), Style().changed(page) { it.copy(font = page.font) })

    @Test
    fun `a changed shadow starts from the one on the page`() {
        val shaded = page.copy(shadow = Shadow(on = true, color = 1, blur = 5f))
        assertEquals(Shadow(on = true, color = 1, blur = 9f), Style().changed(shaded) { it.copy(shadow = it.shadow!!.copy(blur = 9f)) }.shadow)
        assertEquals("untouched, it stays inherited", null, Style().changed(shaded) { it.copy(weight = 700) }.shadow)
        assertEquals("and can go back", null, full.changed(shaded) { it.copy(shadow = null) }.shadow)
    }

    @Test
    fun `an app without its own values is not stored`() {
        val changed = Settings().styled(github, Style(weight = 700))
        assertEquals(mapOf(github to AppSettings(Style(weight = 700))), changed.apps)
        assertEquals(Settings(), changed.styled(github, Style()))
    }

    @Test
    fun `styles of apps are stored`() {
        val settings = Settings().styled(github, full)
        assertEquals(settings, settingsFormat.read(settingsFormat.write(settings)))
        assertEquals(emptyMap<String, AppSettings>(), settingsFormat.read("""{"version":2}""")!!.apps)
    }

    @Test
    fun `stored values of apps are corrected`() {
        val read = settingsFormat.read("""{"version":2,"apps":{"$github":{"style":{"font":"imported:9","weight":4500}}}}""")!!
        assertEquals("a font that is gone gives way to the page's", Style(weight = 900), read.apps[github]?.style)
    }

    @Test
    fun `deleting an imported font gives apps the page's font`() {
        val before = Settings(fonts = listOf(ImportedFont("1", "A")))
            .styled(github, Style(font = "imported:1", weight = 700)).styled("app|0|b/.B", Style(font = "imported:1"))
        assertEquals(mapOf(github to AppSettings(Style(weight = 700))), before.withoutFont("1").apps)
    }
}
