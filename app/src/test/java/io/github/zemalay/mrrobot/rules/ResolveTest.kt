package io.github.zemalay.mrrobot.rules

import io.github.zemalay.mrrobot.model.LetterCase
import io.github.zemalay.mrrobot.model.Shadow
import io.github.zemalay.mrrobot.model.Size
import io.github.zemalay.mrrobot.model.Style
import io.github.zemalay.mrrobot.model.Tint
import org.junit.Assert.assertEquals
import org.junit.Test

class ResolveTest {
    private val red = Tint.Custom(0xFFFF0033.toInt())
    private val base = Style(Size.Fixed(22f), Tint.Text, 400, Shadow(), font = "builtin:jetbrains-mono", letterSpacing = 0.03f)

    @Test
    fun `each property comes from the first layer that sets it`() {
        val app = Style(color = red, letterCase = LetterCase.UPPER)
        val rule = Style(size = Size.Fixed(32f), color = Tint.Accent, weight = 700, slanted = true)
        val drawn = resolve(listOf(app, rule, base))
        assertEquals(
            Drawn(
                32f, red, 700, Shadow(), "builtin:jetbrains-mono", 0.03f, LetterCase.UPPER,
                lineHeight = 0f, slanted = true, underline = false, strike = false, ligatures = true,
            ),
            drawn,
        )
    }

    @Test
    fun `a layer can switch off what a lower one switches on`() {
        val drawn = resolve(listOf(Style(underline = false, lineHeight = 0f), Style(underline = true, lineHeight = 1.5f)))
        assertEquals(false, drawn.underline)
        assertEquals(0f, drawn.lineHeight)
    }

    @Test
    fun `the earlier of two rules wins`() =
        assertEquals(500, resolve(listOf(Style(weight = 500), Style(weight = 700), base)).weight)

    @Test
    fun `with nothing set names look as they did in version 0-1-0`() = assertEquals(
        Drawn(
            22f, Tint.Text, null, Shadow(), "system:default", 0f, LetterCase.ORIGINAL,
            lineHeight = 0f, slanted = false, underline = false, strike = false, ligatures = true,
        ),
        resolve(emptyList()),
    )
}
