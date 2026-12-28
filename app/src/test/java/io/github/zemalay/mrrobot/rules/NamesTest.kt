package io.github.zemalay.mrrobot.rules

import io.github.zemalay.mrrobot.apps.Entry
import io.github.zemalay.mrrobot.apps.EntryKey
import io.github.zemalay.mrrobot.data.Settings
import io.github.zemalay.mrrobot.data.UsageLog
import io.github.zemalay.mrrobot.model.SortBy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class NamesTest {
    private fun app(name: String, user: Long = 0) = Entry(EntryKey.App(name, user), name, user == 0L, paused = false, installedAt = 1)
    private fun key(name: String, user: Long = 0) = "app|$user|$name"
    private val apps = listOf("Ant", "Bee", "Cat", "Dog").map { app(it) }
    private fun List<Entry>.names() = joinToString(" ") { it.name }

    @Test
    fun `without own names it is the very same list`() {
        assertSame(apps, apps.named(emptyMap()))
        assertSame(apps, apps.renamed(emptyMap()))
        assertSame(apps, apps.renamed(mapOf(key("gone") to "Zed")))
    }

    @Test
    fun `a renamed app goes to its new place and knows its original name`() {
        val new = apps.renamed(mapOf(key("Bee") to "cow"))
        assertEquals("Ant Cat cow Dog", new.names())
        assertEquals("Bee", new[2].original)
        assertEquals("Ant Cat Dog Zed", apps.renamed(mapOf(key("Bee") to "Zed")).names())
        assertEquals("Ábc Ant Cat Dog", apps.renamed(mapOf(key("Bee") to "Ábc")).names())
    }

    @Test
    fun `only the renamed app moves, not one that waits at the end`() {
        val late = apps + app("Ape")
        assertEquals("Ant Cat Cow Dog Ape", late.renamed(mapOf(key("Bee") to "Cow")).names())
    }

    @Test
    fun `renamed again it starts from the original, and without a name it returns there`() {
        val once = apps.renamed(mapOf(key("Bee") to "Zed"))
        val twice = once.renamed(mapOf(key("Bee") to "Ape"))
        assertEquals("Ant Ape Cat Dog" to "Bee", twice.names() to twice[1].original)
        assertEquals(apps, twice.renamed(emptyMap()))
    }

    @Test
    fun `an app and its second copy have names of their own, also equal ones`() {
        val twice = listOf(app("Ant"), app("Ant", 95), app("Bee"))
        val new = twice.renamed(mapOf(key("Ant", 95) to "Work"))
        assertEquals(listOf("Ant" to 0L, "Bee" to 0L, "Work" to 95L), new.map { it.name to it.key.user })
        assertEquals("Bee Bee", listOf(app("Ant"), app("Bee")).renamed(mapOf(key("Ant") to "Bee")).names())
    }

    @Test
    fun `a new list is sorted by the own names`() =
        assertEquals("Ant Cat Dog Zed", apps.named(mapOf(key("Bee") to "Zed")).aToZ().names())

    @Test
    fun `reversed follows the new names, and what is sorted by use stays`() {
        val ranks = UsageLog(1, mapOf(key("Bee") to Usage(5.0, 1, 5))).ranks(apps, emptySet(), 1)
        val new = apps.renamed(mapOf(key("Bee") to "Zed"))
        assertEquals("Zed Dog Cat Ant", arrange(new, emptySet(), emptyList(), SortBy.NAME, true, ranks)!!.names.names())
        assertEquals("Zed Ant Cat Dog", arrange(new, emptySet(), emptyList(), SortBy.USE, false, ranks)!!.names.names())
    }

    @Test
    fun `what was typed becomes one visible line of at most 60 letters`() {
        assertEquals("my code", ownName("  my\n\tcode "))
        assertEquals("x".repeat(60), ownName("x".repeat(80)))
        assertEquals("a letter of two parts is not cut in half", "x".repeat(59), ownName("x".repeat(59) + "\uD83D\uDE00"))
        assertEquals("cut by the field", "x".repeat(59), ownName("x".repeat(59) + "\uD83D"))
        assertEquals("my code", ownName("my\u00A0code\u3000"))
        listOf("", "  \n", "\u200B", "\u200D \u2060", "\u3164", "\u2800\u2800", "\uD83D").forEach { assertNull(ownName(it)) }
    }

    @Test
    fun `saving a name as it was shown renames nothing`() {
        listOf("My  App", "My\u00A0App", "My\nApp", "x".repeat(70)).map { app(it) }.forEach {
            assertEquals(Settings(), Settings().rename(it, ownName(it.original)!!))
        }
    }

    @Test
    fun `an empty or the original name is not stored`() {
        val bee = app("Bee")
        val renamed = Settings().rename(bee, " Zed ")
        assertEquals(mapOf(key("Bee") to "Zed"), renamed.names)
        assertEquals(Settings(), renamed.rename(bee, ""))
        assertEquals(Settings(), renamed.rename(bee, "Bee"))
    }
}
