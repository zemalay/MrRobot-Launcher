package io.github.zemalay.mrrobot.ui.settings

import io.github.zemalay.mrrobot.apps.Entry
import io.github.zemalay.mrrobot.apps.EntryKey
import io.github.zemalay.mrrobot.data.UsageLog
import io.github.zemalay.mrrobot.data.launched
import org.junit.Assert.assertEquals
import org.junit.Test

class AppFilterTest {
    private val apps = listOf("Álbum", "Calendar", "Camera").map { Entry(EntryKey.App(it, 0), it, true, false, 1) }
    private val use = UsageLog().launched("app|0|Camera", 5)
    private fun shown(filter: AppFilter) = filter.of(apps, setOf("app|0|Calendar", "app|0|gone"), use).map { it.name }

    @Test
    fun `every app, those hidden, or those never opened`() {
        assertEquals(listOf("Álbum", "Calendar", "Camera"), shown(AppFilter()))
        assertEquals(listOf("Calendar"), shown(AppFilter(show = AppFilter.Show.HIDDEN)))
        assertEquals(listOf("Álbum", "Calendar"), shown(AppFilter(show = AppFilter.Show.UNOPENED)))
    }

    @Test
    fun `the search ignores accents and works within the choice`() {
        assertEquals(listOf("Álbum"), shown(AppFilter("alb ")))
        assertEquals(listOf("Calendar", "Camera"), shown(AppFilter("CA")))
        assertEquals(listOf("Calendar"), shown(AppFilter("ca", AppFilter.Show.UNOPENED)))
    }

    @Test
    fun `a renamed app is found by both names`() {
        val renamed = listOf(apps[2].copy(name = "eye"))
        listOf("ey", "cam").forEach { assertEquals(renamed, AppFilter(it).of(renamed, emptySet(), use)) }
    }
}
