package io.github.zemalay.mrrobot.rules

import io.github.zemalay.mrrobot.apps.Entry
import io.github.zemalay.mrrobot.apps.EntryKey
import io.github.zemalay.mrrobot.data.Limits
import io.github.zemalay.mrrobot.data.Settings
import java.text.CollationKey
import java.text.Collator

/** The typed name as one line, or null if there would be nothing to see. */
fun ownName(typed: String): String? {
    val line = typed.replace(SPACES, " ").trim().take(Limits.NAME)
    val whole = if (line.lastOrNull()?.isHighSurrogate() == true) line.dropLast(1) else line // no half letters
    return whole.trim().takeIf { name -> name.any { it !in BLANKS && !it.isWhitespace() && it.category != CharCategory.FORMAT } }
}

private val SPACES = Regex("[\\s\\p{Z}\\p{Cc}]+")
private const val BLANKS = "\u3164\uFFA0\u115F\u1160\u2800" // letters and signs that show nothing

/** Nothing typed, or the original name, ends the renaming. */
fun Settings.rename(entry: Entry, typed: String): Settings {
    val name = ownName(typed)?.takeIf { it != entry.original && it != ownName(entry.original) }
    val key = entry.key.encode()
    return copy(names = if (name == null) names - key else names + (key to name))
}

/** Gives apps the user's own [names], and the others their original ones. The order stays. */
fun List<Entry>.named(names: Map<String, String>): List<Entry> {
    if (names.isEmpty() && none { it.renamed }) return this
    return map { entry ->
        val name = names[entry.key.encode()] ?: entry.original
        if (name == entry.name) entry else entry.copy(name = name)
    }
}

fun List<Entry>.aToZ(): List<Entry> {
    val collator = collator()
    return map { it to collator.getCollationKey(it.name) }
        .sortedWith(compareBy<Pair<Entry, CollationKey>> { it.second }.thenBy(ties) { it.first })
        .map { it.first }
}

/** Like [named], but each app with another name goes to its place in this list, which is A to Z except for late ones at its end. */
fun List<Entry>.renamed(names: Map<String, String>): List<Entry> {
    val new = named(names)
    val (moving, staying) = new.withIndex().partition { (i, entry) -> entry.name != this[i].name }
    if (moving.isEmpty()) return this
    val collator = collator()
    val order = Comparator<Entry> { a, b -> collator.compare(a.name, b.name) }.then(ties)
    val list = staying.mapTo(ArrayList(size)) { it.value }
    moving.forEach { (_, entry) ->
        val next = list.indexOfFirst { order.compare(it, entry) > 0 }
        list.add(if (next < 0) list.size else next, entry)
    }
    return list
}

private fun collator() = Collator.getInstance().apply { strength = Collator.PRIMARY }

/** Between apps with the same name. */
private val ties = compareBy<Entry>({ (it.key as? EntryKey.App)?.component }, { it.key.user })
