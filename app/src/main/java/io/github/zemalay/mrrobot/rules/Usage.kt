package io.github.zemalay.mrrobot.rules

import kotlin.math.pow
import kotlinx.serialization.Serializable

/**
 * [score] counts openings, fading with time; it is only true at [lastLaunch] (epoch ms). With no [launches],
 * that is when the openings were forgotten.
 */
@Serializable
data class Usage(val score: Double = 0.0, val lastLaunch: Long = 0, val launches: Int = 0)

fun Usage?.launched(now: Long, halfLifeDays: Int = 10): Usage {
    if (this == null) return Usage(1.0, now, 1)
    return Usage(at(now, halfLifeDays) + 1, maxOf(now, lastLaunch), launches + 1)
}

/** What is left of the score by [now]. */
fun Usage.at(now: Long, halfLifeDays: Int = 10): Double {
    val days = (now - lastLaunch).coerceAtLeast(0) / DAY_MS // the clock can be set back
    return score * 0.5.pow(days / halfLifeDays)
}

private const val DAY_MS = 86_400_000.0
