package io.github.zemalay.mrrobot.rules

import io.github.zemalay.mrrobot.data.AppSettings
import io.github.zemalay.mrrobot.data.UsageLog
import io.github.zemalay.mrrobot.model.Growth
import io.github.zemalay.mrrobot.model.Size
import io.github.zemalay.mrrobot.model.Style
import kotlin.math.roundToInt

/** The [installed] apps in use, most used first. Equal ones keep their order. Opened once, an app is in use for about 33 days. */
fun UsageLog.mostUsed(installed: List<String>, now: Long): List<String> = installed
    .mapNotNull { key -> apps[key]?.at(now)?.takeIf { it >= 0.1 }?.let { key to it } }
    .sortedByDescending { it.second }
    .map { it.first }

/**
 * The sizes in sp of the apps that grow, by key. [used] has the most used first. It is their order that counts,
 * not the number of openings: one app opened all day must not make the others small.
 */
fun sizes(page: Style, apps: Map<String, AppSettings>, used: List<String>): Map<String, Float> {
    val how = page.size as? Size.ByUsage ?: return emptyMap()
    val group = used.filter { apps[it]?.style?.size == null }
    val growing = group.take((group.size * how.percent + 99) / 100)
    return growing.withIndex().associate { (rank, key) -> key to how.size(rank, growing.size) }
}

private fun Size.ByUsage.size(rank: Int, count: Int): Float {
    val part = 1 - rank.toFloat() / count
    val height = when (growth) {
        Growth.CALM -> 1f
        Growth.NORMAL -> part
        Growth.STRONG -> part * part
    }
    if (height == 1f) return max
    // In steps, so that a small change of order is seldom seen
    return (min + STEP * ((max - min) * height / STEP).roundToInt().coerceAtLeast(1)).coerceAtMost(max)
}

/** Turns dynamic size on or off. Off returns to the size from before. */
fun Style.byUsage(on: Boolean): Style = when {
    on -> if (size is Size.ByUsage) this else copy(size = Size.ByUsage(fixed = drawn.sp))
    else -> sized { Size.Fixed(fixed) }
}

/** Changes how sizes follow usage, if they do. */
fun Style.sized(change: Size.ByUsage.() -> Size) = if (size is Size.ByUsage) copy(size = size.change()) else this

private const val STEP = 2f // sp
