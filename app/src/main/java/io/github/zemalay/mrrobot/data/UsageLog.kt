package io.github.zemalay.mrrobot.data

import io.github.zemalay.mrrobot.rules.Usage
import io.github.zemalay.mrrobot.rules.launched
import kotlinx.serialization.Serializable

/** How apps are used. Keys come from `EntryKey.encode()`. [trackingSince] is 0 before the first launch. */
@Serializable
data class UsageLog(val trackingSince: Long = 0, val apps: Map<String, Usage> = emptyMap())

fun UsageLog.launched(key: String, now: Long) = UsageLog(
    trackingSince = if (trackingSince == 0L) now else trackingSince,
    apps = apps + (key to apps[key].launched(now)),
)

val usageFormat = JsonFormat(UsageLog.serializer(), emptyList(), UsageLog::valid)

fun UsageLog.valid() = copy(
    apps = apps.mapValues { (_, usage) ->
        usage.copy(
            score = usage.score.takeIf { it.isFinite() && it > 0 } ?: 0.0,
            launches = usage.launches.coerceAtLeast(0),
        )
    },
)
