package io.github.zemalay.mrrobot.rules

import io.github.zemalay.mrrobot.model.Align

/** The room a name takes, and how far down its text stands. */
class NameBox(val width: Int, val height: Int, val baseline: Int)

/** The top start corner of each name, and the [height] of them all. */
class Placed(val x: IntArray, val y: IntArray, val height: Int)

/**
 * Names stand in rows, all of a row on one line. With [columns] they go across, then down; with 0 they flow.
 * The name after the first [pinned] ones starts a new row.
 */
fun placeNames(names: List<NameBox>, width: Int, columns: Int, align: Align, gap: Int, pinned: Int = 0): Placed {
    val placed = Placed(IntArray(names.size), IntArray(names.size), 0)
    var top = 0
    var from = 0
    while (from < names.size) {
        val end = if (from < pinned) pinned else names.size
        val to = if (columns > 0) minOf(from + columns, end) else endOfLine(names, from, end, width, gap)
        if (columns > 0) placed.inColumns(names, from, to, width, columns, align, gap)
        // The last line is not spread: its few names would be torn apart
        else placed.inLine(names, from, to, width, if (align == Align.SPREAD && to == end) Align.START else align, gap)
        val line = (from until to).maxOf { names[it].baseline }
        var bottom = top
        for (i in from until to) {
            placed.y[i] = top + line - names[i].baseline
            bottom = maxOf(bottom, placed.y[i] + names[i].height)
        }
        top = bottom
        from = to
    }
    return Placed(placed.x, placed.y, top)
}

/** The widest a name can be. */
fun columnWidth(width: Int, columns: Int, gap: Int) =
    if (columns <= 1) width else ((width - columnGap(width, columns, gap) * (columns - 1)) / columns).coerceAtLeast(1)

/** Gaps leave at least half of the page to the names. */
private fun columnGap(width: Int, columns: Int, gap: Int) = minOf(gap, width / (2 * columns))

private fun endOfLine(names: List<NameBox>, from: Int, end: Int, width: Int, gap: Int): Int {
    var used = names[from].width
    var to = from + 1
    while (to < end && used + gap + names[to].width <= width) used += gap + names[to++].width
    return to
}

private fun Placed.inLine(names: List<NameBox>, from: Int, to: Int, width: Int, align: Align, gap: Int) {
    val last = to - from - 1
    val spare = width - gap * last - (from until to).sumOf { names[it].width }
    var next = align.shift(spare)
    for (i in from until to) {
        x[i] = next + if (align == Align.SPREAD && last > 0) spare * (i - from) / last else 0
        next += names[i].width + gap
    }
}

private fun Placed.inColumns(names: List<NameBox>, from: Int, to: Int, width: Int, columns: Int, align: Align, gap: Int) {
    val column = columnWidth(width, columns, gap)
    for (i in from until to) x[i] = (i - from) * (column + columnGap(width, columns, gap)) + align.shift(column - names[i].width)
}

private fun Align.shift(spare: Int) = when (this) {
    Align.START, Align.SPREAD -> 0
    Align.CENTER -> spare / 2
    Align.END -> spare
}
