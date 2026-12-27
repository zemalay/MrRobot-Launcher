package io.github.zemalay.mrrobot.rules

import io.github.zemalay.mrrobot.model.Shadow
import io.github.zemalay.mrrobot.model.Size
import io.github.zemalay.mrrobot.model.Style
import io.github.zemalay.mrrobot.model.Tint
import org.junit.Assert.assertEquals
import org.junit.Test

class ResolveTest {
    private val red = Tint.Custom(0xFFFF0033.toInt())
    private val base = Style(Size.Fixed(22f), Tint.Text, 400, Shadow())

    @Test
    fun `each property comes from the first layer that sets it`() {
        val app = Style(color = red)
        val rule = Style(size = Size.Fixed(32f), color = Tint.Accent, weight = 700)
        assertEquals(Drawn(32f, red, 700, Shadow()), resolve(listOf(app, rule, base)))
    }

    @Test
    fun `the earlier of two rules wins`() =
        assertEquals(500, resolve(listOf(Style(weight = 500), Style(weight = 700), base)).weight)

    @Test
    fun `with no layers the built-in values are used`() =
        assertEquals(Drawn(22f, Tint.Text, null, Shadow()), resolve(emptyList()))
}
