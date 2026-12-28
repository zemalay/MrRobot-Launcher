package io.github.zemalay.mrrobot.rules

import io.github.zemalay.mrrobot.apps.Entry
import io.github.zemalay.mrrobot.data.Settings
import io.github.zemalay.mrrobot.data.UsageLog
import io.github.zemalay.mrrobot.data.opened
import io.github.zemalay.mrrobot.model.SortBy

/** The names on the page in their order. The first [pinned] ones stand on rows of their own. */
data class Arranged(val names: List<Entry>, val pinned: Int)

/** Equal apps are A to Z in both directions. */
private class Order(val first: List<String>, val reversed: List<String>)

private fun orderBy(values: List<Pair<String, Long>>) =
    Order(values.sortedByDescending { it.second }.map { it.first }, values.sortedBy { it.second }.map { it.first })

/**
 * The orders names can have, as lists of keys. They are made while home is out of sight, so nothing moves under
 * a finger. An app that came later is in none of them and stands at the end.
 */
class Ranks private constructor(names: List<String>, use: UsageLog, installed: List<Entry>, hidden: Set<String>, now: Long) {
    constructor(use: UsageLog, installed: List<Entry>, hidden: Set<String>, now: Long) :
        this(installed.map { it.key.encode() }, use, installed, hidden, now)

    private val known = names.toHashSet()
    private val used = use.mostUsed(names, now)
    private val leastUsed = use.mostUsed(names.asReversed(), now).asReversed()
    private val opened = orderBy(names.filter { use.opened(it) }.map { it to use.apps.getValue(it).lastLaunch })
    private val installed = orderBy(names.zip(installed.map { it.installedAt }).filter { it.second > 0 })

    /** The apps in use whose names are on the page, most used first. Sizes follow it. */
    val counted: List<String> = used.filter { it !in hidden }

    operator fun contains(key: String) = key in known

    /** Only apps that have something to sort them by. */
    fun of(sort: SortBy, reversed: Boolean): List<String> = when (sort) {
        SortBy.NAME -> emptyList() // how the apps arrive
        SortBy.USE -> if (reversed) leastUsed else used
        SortBy.LAST_OPENED -> opened.run { if (reversed) this.reversed else first }
        SortBy.INSTALLED -> installed.run { if (reversed) this.reversed else first }
    }
}

/** [installed] is A to Z. */
fun UsageLog.ranks(installed: List<Entry>, hidden: Set<String>, now: Long) = Ranks(this, installed, hidden, now)

/** Null while the order is not known yet. [entries] are A to Z. */
fun arrange(
    entries: List<Entry>, hidden: Set<String>, pinned: List<String>, sort: SortBy, reversed: Boolean, ranks: Ranks?,
): Arranged? {
    val sorted = sort.needsRanks(reversed)
    if (sorted && ranks == null) return null
    if (!sorted && hidden.isEmpty() && pinned.isEmpty()) return Arranged(entries, 0)
    val shown = LinkedHashMap<String, Entry>()
    entries.forEach { entry -> entry.key.encode().let { if (it !in hidden) shown[it] = entry } }
    val first = pinned.filter { ranks == null || it in ranks }.mapNotNull(shown::remove)
    val order = when {
        !sorted -> emptyList()
        // Not from the ranks: a renamed app has its new place at once
        sort == SortBy.NAME -> shown.keys.filter { it in ranks!! }.asReversed()
        else -> ranks!!.of(sort, reversed)
    }
    return Arranged(first + order.mapNotNull(shown::remove) + shown.values, first.size)
}

/** A to Z is how the apps arrive. */
fun SortBy.needsRanks(reversed: Boolean) = this != SortBy.NAME || reversed

/** A hidden app keeps its pin, and with it its place. */
fun Settings.hide(key: String, on: Boolean) = copy(hidden = if (on) hidden + key else hidden - key)

fun Settings.pin(key: String, on: Boolean) = copy(pinned = if (on) (pinned + key).distinct() else pinned - key)

/** Not simply the next place: between two pinned names there can be one of an app that is not installed. */
fun Settings.swapPins(one: String, other: String): Settings {
    if (one !in pinned || other !in pinned) return this
    return copy(pinned = pinned.map { if (it == one) other else if (it == other) one else it })
}
