package io.github.zemalay.mrrobot.prompt

import io.github.zemalay.mrrobot.apps.Entry
import io.github.zemalay.mrrobot.rules.plain

/** What the typed text can lead to. */
sealed interface Result {
    data class App(val entry: Entry, val hidden: Boolean) : Result
    data class Sum(val value: String) : Result
    /** Typed words leave the phone here, so Enter only does it for text that began with `g`. */
    data class Web(val words: String, val byEnter: Boolean) : Result
    data class Setting(val words: String) : Result
}

/** Names made ready once, not again at every letter. [apps] are A to Z. */
class AppIndex(val apps: List<Entry>) {
    private val names = apps.map(::Name)

    /** Best first. With nothing typed, the five most used that are on the page. */
    fun find(typed: String, mostUsed: List<String>, hidden: Set<String>): List<Result.App> {
        if (typed.isBlank()) {
            val byKey = names.associateBy { it.key }
            return mostUsed.asSequence().filter { it !in hidden }.mapNotNull(byKey::get).take(5).map { Result.App(it.entry, false) }.toList()
        }
        val wanted = plain(typed)
        if (wanted.isEmpty()) return emptyList() // only accents
        val places = HashMap<String, Int>().apply { mostUsed.forEachIndexed { i, key -> put(key, i) } }
        return names.mapNotNull { name -> name.group(wanted)?.let { it to name } }
            .sortedWith(compareBy({ it.first }, { places[it.second.key] ?: Int.MAX_VALUE })) // equal ones stay A to Z
            .map { (_, name) -> Result.App(name.entry, name.key in hidden) }
    }
}

private class Name(val entry: Entry) {
    val key = entry.key.encode()
    private val shown = Words(entry.name)
    private val original = if (entry.renamed) Words(entry.original) else null

    /** How well it fits, 0 is best. Null when it does not. */
    fun group(wanted: String) = shown.group(wanted) ?: original?.group(wanted)?.plus(4)
}

private class Words(name: String) {
    private val text = plain(name)
    private val words = text.indices.filter { text[it].isLetterOrDigit() && (it == 0 || !text[it - 1].isLetterOrDigit()) }

    fun group(wanted: String): Int? = when {
        text.startsWith(wanted) -> 0
        words.any { text.startsWith(wanted, it) } -> 1
        wanted in text -> 2
        fitsBeginnings(wanted) -> 3
        else -> null
    }

    /** Each letter follows the one before it or begins a later word: "goma" fits "google maps". */
    private fun fitsBeginnings(wanted: String): Boolean {
        val letters = wanted.filterNot(Char::isWhitespace)
        var ends = words.filterTo(HashSet()) { text[it] == letters[0] }
        for (letter in letters.drop(1)) {
            val next = HashSet<Int>()
            ends.forEach { end ->
                if (text.getOrNull(end + 1) == letter) next += end + 1
                words.filterTo(next) { it > end && text[it] == letter }
            }
            ends = next
        }
        return ends.isNotEmpty()
    }
}

private val web = Regex("[gG]\\s+(.+)", RegexOption.DOT_MATCHES_ALL)

/** Best first. */
fun AppIndex.results(typed: String, mostUsed: List<String>, hidden: Set<String>): List<Result> {
    val text = typed.trim()
    if (text.startsWith(":")) return listOf(Result.Setting(text.drop(1).trim()))
    val first = sum(text)?.let { Result.Sum(it) } ?: web.matchEntire(text)?.let { Result.Web(it.groupValues[1], byEnter = true) }
    val all = listOfNotNull(first) + find(text, mostUsed, hidden)
    return if (all.isEmpty() && text.isNotEmpty()) listOf(Result.Web(text, byEnter = false)) else all
}

/** What the Enter key does with these results of [typed]. */
fun List<Result>.onEnter(typed: String): Result? =
    firstOrNull()?.takeIf { typed.isNotBlank() && (it !is Result.Web || it.byEnter) }
