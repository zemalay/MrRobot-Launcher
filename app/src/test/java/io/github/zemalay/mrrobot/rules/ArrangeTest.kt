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

class ArrangeTest {
    private val day = 86_400_000L
    private val now = 1_000 * day
    private fun app(name: String, user: Long = 0, installed: Long = 1) =
        Entry(EntryKey.App(name, user), name, user == 0L, paused = false, installedAt = installed)
    private fun key(name: String, user: Long = 0) = "app|$user|$name"
    private val apps = listOf(app("a", installed = 3), app("b", installed = 9), app("c", installed = 0), app("d", installed = 5), app("e", installed = 5))

    // b most used, d opened last, e used long ago
    private val use = UsageLog(
        1, mapOf(key("b") to Usage(5.0, now - day, 5), key("d") to Usage(1.0, now, 1), key("e") to Usage(1.0, now - 100 * day, 1)),
    )
    private val ranks = use.ranks(apps, emptySet(), now)

    private fun names(
        entries: List<Entry> = apps, hidden: Set<String> = emptySet(), pinned: List<String> = emptyList(),
        sort: SortBy = SortBy.NAME, reversed: Boolean = false, ranks: Ranks? = this.ranks,
    ) = arrange(entries, hidden, pinned, sort, reversed, ranks)?.run {
        names.take(this.pinned).joinToString("") { it.name } + "|" + names.drop(this.pinned).joinToString("") { it.name }
    }

    @Test
    fun `without any choice the page is the very same list, also before the use is known`() =
        assertSame(apps, arrange(apps, emptySet(), emptyList(), SortBy.NAME, false, null)?.names)

    @Test
    fun `hidden apps are left out`() {
        assertEquals("|ace", names(hidden = setOf(key("b"), key("d"), key("gone"))))
        assertEquals("|", names(hidden = apps.map { it.key.encode() }.toSet()))
    }

    @Test
    fun `an app and its second copy are hidden and pinned apart`() {
        val twice = listOf(app("a"), app("a", user = 95), app("b"))
        assertEquals("|ab", names(twice, hidden = setOf(key("a", 95))))
        val pinned = arrange(twice, emptySet(), listOf(key("a", 95)), SortBy.NAME, false, null)!!
        assertEquals(listOf(95L, 0L, 0L), pinned.names.map { it.key.user })
        assertEquals(1, pinned.pinned)
    }

    @Test
    fun `pinned apps come first in their own order and only once`() {
        assertEquals("da|bce", names(pinned = listOf(key("d"), key("a"))))
        assertEquals("missing and hidden ones leave no gap", "a|bce", names(hidden = setOf(key("d")), pinned = listOf(key("gone"), key("d"), key("a"))))
        assertEquals("abcde|", names(pinned = apps.map { it.key.encode() }))
    }

    @Test
    fun `each order`() {
        assertEquals("not in use: A to Z", "|bdace", names(sort = SortBy.USE))
        assertEquals("never opened: A to Z", "|dbeac", names(sort = SortBy.LAST_OPENED))
        assertEquals("same day: A to Z, unknown last", "|bdeac", names(sort = SortBy.INSTALLED))
    }

    @Test
    fun `reversed turns around what has an order and leaves the rest at the end`() {
        assertEquals("|edcba", names(reversed = true))
        assertEquals("|dbace", names(sort = SortBy.USE, reversed = true))
        assertEquals("|ebdac", names(sort = SortBy.LAST_OPENED, reversed = true))
        assertEquals("a|edcb", names(pinned = listOf(key("a")), reversed = true))
    }

    @Test
    fun `equal apps are A to Z also when reversed`() {
        assertEquals("|adebc", names(sort = SortBy.INSTALLED, reversed = true))
        val same = UsageLog(1, listOf("b", "d", "e").associate { key(it) to Usage(1.0, now, 1) }).ranks(apps, emptySet(), now)
        assertEquals("|bdeac", names(sort = SortBy.LAST_OPENED, reversed = true, ranks = same))
        assertEquals("|bdeac", names(sort = SortBy.USE, reversed = true, ranks = same))
    }

    @Test
    fun `a pinned app that came later waits at the end too`() {
        val later = apps + app("new")
        assertEquals("a|bcdenew", names(later, pinned = listOf(key("new"), key("a"))))
        assertEquals("newa|bcde", names(later, pinned = listOf(key("new"), key("a")), ranks = use.ranks(later, emptySet(), now)))
        assertEquals("before anything is known, pins still come first", "a|bcde", names(pinned = listOf(key("a")), ranks = null))
    }

    @Test
    fun `the same page is equal, so nothing is drawn again`() =
        assertEquals(arrange(apps, setOf(key("b")), listOf(key("e")), SortBy.USE, false, ranks), arrange(apps, setOf(key("b")), listOf(key("e")), SortBy.USE, false, use.ranks(apps, emptySet(), now)))

    @Test
    fun `an app that came later stands at the end in every order`() {
        val later = apps + app("B new", installed = 99)
        for (sort in SortBy.entries) for (reversed in listOf(false, true)) {
            assertEquals("$sort $reversed", "B new", arrange(later, emptySet(), emptyList(), sort, reversed, ranks)!!.names.last().name)
        }
    }

    @Test
    fun `an order that is not known yet is waited for`() {
        assertNull(names(sort = SortBy.USE, ranks = null))
        assertNull(names(reversed = true, ranks = null))
    }

    @Test
    fun `without any use every order by use is A to Z`() {
        val none = UsageLog().ranks(apps, emptySet(), now)
        assertEquals("|abcde", names(sort = SortBy.USE, ranks = none))
        assertEquals("|abcde", names(sort = SortBy.LAST_OPENED, reversed = true, ranks = none))
    }

    @Test
    fun `hidden apps do not count for sizes but keep their place in the order`() {
        val some = use.ranks(apps, setOf(key("b")), now)
        assertEquals(listOf(key("b"), key("d")), ranks.counted)
        assertEquals(listOf(key("d")), some.counted)
        assertEquals("|bdace", names(sort = SortBy.USE, ranks = some))
    }

    @Test
    fun `hiding and pinning change nothing else`() {
        val start = Settings(pinned = listOf("x", "y", "z"), hidden = setOf("h"))
        assertEquals(setOf("h", "x"), start.hide("x", true).hidden)
        assertEquals("the pin stays", start.pinned, start.hide("x", true).pinned)
        assertEquals(start, start.hide("x", true).hide("x", false))
        assertEquals("a new pin comes last", listOf("x", "y", "z", "n"), start.pin("n", true).pinned)
        assertEquals("no pin twice", start, start.pin("x", true))
        assertEquals(listOf("x", "z"), start.pin("y", false).pinned)
        assertEquals(listOf("z", "y", "x"), start.swapPins("x", "z").pinned)
        assertEquals("not pinned any more", start, start.swapPins("x", "n"))
    }
}
