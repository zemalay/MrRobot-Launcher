package io.github.zemalay.mrrobot.prompt

import io.github.zemalay.mrrobot.apps.Entry
import io.github.zemalay.mrrobot.apps.EntryKey
import org.junit.Assert.assertEquals
import org.junit.Test

class AppIndexTest {
    private fun app(name: String, user: Long = 0) = Entry(EntryKey.App(name, user), name, user == 0L, false, 1)
    private fun key(name: String, user: Long = 0) = "app|$user|$name"

    private val index = AppIndex(
        listOf("Álbum", "Files", "Firefox", "Google Maps", "Organic Maps", "Spotify", "WhatsApp", "YouTube").map { app(it) },
    )

    private fun AppIndex.names(typed: String, used: List<String> = emptyList(), hidden: Set<String> = emptySet()) =
        find(typed, used, hidden).map { it.entry.name }

    @Test
    fun `a name that starts with it, then a word, then anywhere`() {
        val apps = AppIndex(listOf("Atlas", "Big Tab", "Tab", "Table").map { app(it) })
        assertEquals(listOf("Tab", "Table", "Big Tab"), apps.names("tab"))
        assertEquals(listOf("Tab", "Table", "Big Tab", "Atlas"), apps.names("t"))
        assertEquals(listOf("YouTube"), index.names("tube"))
    }

    @Test
    fun `beginnings of words, with or without a space`() {
        assertEquals(listOf("Google Maps"), index.names("goma"))
        assertEquals(listOf("Google Maps"), index.names("go ma"))
        assertEquals(listOf("Google Maps"), index.names("gm"))
        assertEquals(emptyList<String>(), index.names("mago"))
    }

    @Test
    fun `letters scattered in a name do not count`() {
        assertEquals(emptyList<String>(), index.names("wsp"))
    }

    @Test
    fun `capitals, accents and spaces around it do not matter`() {
        assertEquals(listOf("Álbum"), index.names(" ALB "))
        assertEquals(listOf("Files"), index.names("fíl"))
    }

    @Test
    fun `the most used come first within their group only`() {
        assertEquals(listOf("Files", "Firefox"), index.names("fi"))
        assertEquals(listOf("Firefox", "Files"), index.names("fi", used = listOf(key("Spotify"), key("Firefox"))))
        // Spotify only has "fy" at its end
        assertEquals(listOf("Files", "Firefox", "Spotify"), index.names("f", used = listOf(key("Spotify"))))
    }

    @Test
    fun `hidden apps are found and marked`() {
        val found = index.find("fi", emptyList(), setOf(key("Files")))
        assertEquals(listOf("Files" to true, "Firefox" to false), found.map { it.entry.name to it.hidden })
    }

    @Test
    fun `a second copy is a result of its own`() {
        val apps = AppIndex(listOf(app("WhatsApp"), app("WhatsApp", 95)))
        val found = apps.find("wh", listOf(key("WhatsApp", 95)), setOf(key("WhatsApp")))
        assertEquals(listOf(95L to false, 0L to true), found.map { it.entry.key.user to it.hidden })
    }

    @Test
    fun `a renamed app is found by both names, after those that are called so`() {
        val renamed = app("GitHub").copy(name = "code")
        val apps = AppIndex(listOf(app("Big Git"), renamed, app("Codex")))
        assertEquals(listOf("code", "Codex"), apps.names("cod"))
        assertEquals(listOf("Big Git", "code"), apps.names("git", used = listOf(key("GitHub"))))
    }

    @Test
    fun `accents alone find nothing`() {
        assertEquals(emptyList<String>(), index.names("\u0301", used = listOf(key("Files"))))
        assertEquals(emptyList<String>(), index.names("\u0301 \u0301", used = listOf(key("Files"))))
    }

    @Test
    fun `before typing, the five most used that are not hidden or gone`() {
        val used = listOf("YouTube", "gone", "Files", "Spotify", "Firefox", "WhatsApp", "Álbum").map { key(it) }
        assertEquals(listOf("YouTube", "Spotify", "Firefox", "WhatsApp", "Álbum"), index.names(" ", used, setOf(key("Files"))))
        assertEquals(emptyList<String>(), index.names(""))
    }
}
