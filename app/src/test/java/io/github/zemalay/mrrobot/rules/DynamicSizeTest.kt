package io.github.zemalay.mrrobot.rules

import io.github.zemalay.mrrobot.data.AppSettings
import io.github.zemalay.mrrobot.data.Look
import io.github.zemalay.mrrobot.data.Settings
import io.github.zemalay.mrrobot.data.TextPreset
import io.github.zemalay.mrrobot.data.UsageLog
import io.github.zemalay.mrrobot.data.settingsFormat
import io.github.zemalay.mrrobot.model.Growth
import io.github.zemalay.mrrobot.model.Size
import io.github.zemalay.mrrobot.model.Style
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DynamicSizeTest {
    private val day = 86_400_000L
    private val now = 1_000 * day
    private val ten = ('a'..'j').map { "$it" } // most used first
    private fun page(size: Size?) = Look().base.copy(size = size)
    private fun sizes(size: Size, used: List<String> = ten, apps: Map<String, AppSettings> = emptyMap()) = sizes(page(size), apps, used)

    @Test
    fun `ten used apps at 30 percent give three larger names`() {
        assertEquals(mapOf("a" to 36f, "b" to 28f, "c" to 22f), sizes(Size.ByUsage()))
        assertEquals(mapOf("a" to 36f, "b" to 24f, "c" to 16f), sizes(Size.ByUsage(growth = Growth.STRONG)))
        assertEquals(mapOf("a" to 36f, "b" to 36f, "c" to 36f), sizes(Size.ByUsage(growth = Growth.CALM)))
    }

    @Test
    fun `the share is rounded up`() {
        assertEquals(1, sizes(Size.ByUsage(percent = 1)).size)
        assertEquals(4, sizes(Size.ByUsage(percent = 31)).size)
        assertEquals(10, sizes(Size.ByUsage(percent = 100)).size)
        assertEquals(emptyMap<String, Float>(), sizes(Size.ByUsage(), used = emptyList()))
    }

    @Test
    fun `no size is outside the limits and a more used app is never smaller`() {
        for (growth in Growth.entries) for (count in 1..60) for ((min, max) in listOf(14f to 36f, 10f to 72f, 20f to 21f, 22f to 22f, 13.5f to 30f)) {
            val used = (1..count).map { "$it" }
            val sizes = used.mapNotNull(sizes(Size.ByUsage(min, max, percent = 100, growth), used)::get)
            assertEquals("everyone grows at 100 percent", count, sizes.size)
            assertTrue("$growth $count $min $max: $sizes", sizes.all { it in min..max } && sizes == sizes.sortedDescending())
            assertEquals("the first gets the largest", max, sizes.first())
            if (max > min) assertTrue("each one is larger than the rest of the page", sizes.all { it > min })
        }
    }

    @Test
    fun `a fixed page has no sizes by use`() = assertEquals(emptyMap<String, Float>(), sizes(Size.Fixed(22f)))

    @Test
    fun `apps that ignore use or have their own size make room for others`() {
        val apps = mapOf("a" to AppSettings(Style(size = Size.NoUsage)), "c" to AppSettings(Style(size = Size.Fixed(50f))), "d" to AppSettings(Style(weight = 700)))
        assertEquals("three of the eight that are left", listOf("b", "d", "e"), sizes(Size.ByUsage(), apps = apps).keys.toList())
    }

    @Test
    fun `an app that ignores use has the smallest size`() {
        val ignoring = Style(size = Size.NoUsage)
        val merged = ignoring.over(page(Size.ByUsage(min = 15f))).drawn
        assertEquals(15f, merged.sp)
        assertEquals(false, merged.byUsage?.counts)
        assertEquals("and follows a page with one size", 26f, ignoring.over(page(Size.Fixed(26f))).drawn.sp)
        assertEquals("same order of priority as resolve", resolve(listOf(ignoring, page(Size.ByUsage()))), ignoring.over(page(Size.ByUsage())).drawn)
        assertEquals(22f, ignoring.drawn.sp)
    }

    @Test
    fun `turning it off brings the earlier size back`() {
        val before = page(Size.Fixed(26f))
        assertEquals(before, before.byUsage(true).copy(weight = before.weight).byUsage(false))
        assertEquals(14f, before.byUsage(true).drawn.sp)
        assertEquals("a page that never had one", Size.Fixed(22f), Style().byUsage(true).byUsage(false).size)
    }

    @Test
    fun `the limits push each other`() {
        val style = page(Size.ByUsage(min = 14f, max = 36f))
        assertEquals(40f to 40f, style.sized { smallest(40f) }.drawn.byUsage!!.run { min to max })
        assertEquals(12f to 12f, style.sized { largest(12f) }.drawn.byUsage!!.run { min to max })
        assertEquals("nothing to change on a page with one size", page(Size.Fixed(22f)), page(Size.Fixed(22f)).sized { smallest(40f) })
    }

    @Test
    fun `most used first, by fading score`() {
        val log = UsageLog(
            1, mapOf(
                "old" to Usage(20.0, now - 60 * day, 20), // 0.31 left
                "new" to Usage(2.0, now, 2), "gone" to Usage(9.0, now, 9),
                "tie b" to Usage(1.0, now, 1), "tie a" to Usage(1.0, now, 1), "once" to Usage(1.0, now - 40 * day, 1),
            ),
        )
        val installed = listOf("never", "new", "old", "once", "tie a", "tie b") // A to Z
        assertEquals(listOf("new", "tie a", "tie b", "old"), log.mostUsed(installed, now))
    }

    @Test
    fun `a clock that was set back raises nothing`() =
        assertEquals(1.0, Usage(1.0, now, 1).at(now - 5 * day), 0.0)

    @Test
    fun `it is stored and read back within the limits`() {
        val size = Size.ByUsage(12f, 40f, 45, Growth.STRONG, fixed = 26f)
        val settings = Settings(Look(base = page(size)), apps = mapOf("a" to AppSettings(Style(size = Size.NoUsage))))
        assertEquals(settings, settingsFormat.read(settingsFormat.write(settings)))
        fun read(text: String) = settingsFormat.read("""{"version": 2, "look": {"base": {"size": $text}}}""")!!.look.base.size
        assertEquals(Size.ByUsage(96f, 96f, 100), read("""{"type": "usage", "min": 500, "max": 3, "percent": 900}"""))
        assertEquals("only an app can ignore use", null, read("""{"type": "noUsage"}"""))
    }

    @Test
    fun `a preset of one's own can hold it and a built-in one ends it`() {
        val mine = page(Size.ByUsage(max = 48f))
        val preset = TextPreset("1", "mine", mine.asPreset())
        assertTrue(mine.looksLike(preset))
        assertEquals(false, page(Size.ByUsage()).looksLike(preset))
        assertEquals(null, mine.with(builtInPresets.first()).drawn.byUsage)
    }

    @Test
    fun `a preset does not bring the earlier size of another page`() {
        val preset = TextPreset("1", "mine", page(Size.ByUsage(max = 48f, fixed = 22f)).asPreset())
        val larger = page(Size.Fixed(26f))
        assertEquals("off returns to this page's size", Size.Fixed(26f), larger.with(preset).byUsage(false).size)
        assertEquals("also from one dynamic size to another", Size.Fixed(26f), larger.byUsage(true).with(preset).byUsage(false).size)
        assertTrue("it looks the same all the while", larger.with(preset).looksLike(preset))
    }
}
