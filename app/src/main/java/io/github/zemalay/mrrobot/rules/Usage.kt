package io.github.zemalay.mrrobot.rules

import kotlin.math.pow
import kotlinx.serialization.Serializable

/** [score] counts openings, fading with time; it is only true at [lastLaunch] (epoch ms). */
@Serializable
data class Usage(val score: Double = 0.0, val lastLaunch: Long = 0, val launches: Int = 0)

fun Usage?.launched(now: Long, halfLifeDays: Int = 10): Usage {
    if (this == null) return Usage(1.0, now, 1)
    val days = (now - lastLaunch).coerceAtLeast(0) / DAY_MS // the clock can be set back
    return Usage(score * 0.5.pow(days / halfLifeDays) + 1, maxOf(now, lastLaunch), launches + 1)
}

private const val DAY_MS = 86_400_000.0
