package io.github.zemalay.mrrobot.prompt

import io.github.zemalay.mrrobot.apps.Entry
import io.github.zemalay.mrrobot.apps.EntryKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ResultsTest {
    private val fit = Entry(EntryKey.App("fit", 0), "Google Fit", true, false, 1)
    private val index = AppIndex(listOf(fit))
    private fun results(typed: String) = index.results(typed, listOf("app|0|fit"), emptySet())
    private val app = Result.App(fit, false)

    @Test
    fun `g and words search the web, and still find apps`() {
        assertEquals(listOf(Result.Web("red shell font", byEnter = true)), results("g red shell font "))
        assertEquals(listOf(Result.Web("fi", byEnter = true), app), results("G  fi"))
        assertEquals(listOf(app), results("g "))
        assertEquals(listOf(app), results("google"))
    }

    @Test
    fun `without any match the web is offered, but not to Enter`() {
        assertEquals(listOf(Result.Web("Xyz q", byEnter = false)), results(" Xyz q"))
        assertNull(results("xyz").onEnter("xyz"))
    }

    @Test
    fun `a colon is for settings`() {
        assertEquals(listOf(Result.Setting("text size")), results(": text size"))
        assertEquals(listOf(Result.Setting("")), results(":"))
    }

    @Test
    fun `sums come first`() {
        assertEquals(listOf(Result.Sum("54")), results("12*4.5"))
        assertEquals(listOf(Result.Web("7-", byEnter = false)), results("7-"))
    }

    @Test
    fun `Enter takes the first, but nothing while nothing is typed`() {
        assertEquals(app, results("go").onEnter("go"))
        assertEquals(Result.Web("a", byEnter = true), results("g a").onEnter("g a"))
        assertEquals(listOf(app), results(""))
        assertNull(results("").onEnter(" "))
    }
}
