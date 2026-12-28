package io.github.zemalay.mrrobot.rules

/**
 * Keeps a name in view while the layout of a scrolled page changes. It stays with the same name until the user
 * scrolls, so that many small changes, or going back and forth between two layouts, do not add up.
 */
class KeptPlace {
    private var name = -1
    private var below = 0 // how far it is below the top of the screen
    private var scrolled = -1 // where the page was left

    /** Where to scroll to, from the tops of the names [before] and [now]. Null to stay. */
    fun after(before: IntArray, now: IntArray, scroll: Int): Int? {
        if (before.size != now.size) name = -1
        else if (scroll != scrolled) {
            name = if (scroll == 0) -1 else before.indexOfFirst { it >= scroll }
            if (name >= 0) below = before[name] - scroll
        }
        return if (name in now.indices) now[name] - below else null
    }

    /** Where the page really stopped. */
    fun scrolledTo(scroll: Int) {
        scrolled = scroll
    }
}

/** The left and right edge, smaller when they would take more than half of the [width]. */
fun edges(width: Int, left: Int, right: Int): Pair<Int, Int> {
    val both = left + right
    val most = width / 2
    return if (both <= most) left to right else left * most / both to right * most / both
}
