package io.github.zemalay.mrrobot.ui.settings

import io.github.zemalay.mrrobot.apps.Entry
import io.github.zemalay.mrrobot.data.UsageLog
import io.github.zemalay.mrrobot.data.opened
import io.github.zemalay.mrrobot.rules.plain

/** Which apps the list of hidden apps shows. */
data class AppFilter(val search: String = "", val show: Show = Show.ALL) {
    enum class Show { ALL, HIDDEN, UNOPENED }

    fun of(apps: List<Entry>, hidden: Set<String>, use: UsageLog): List<Entry> {
        val wanted = plain(search)
        return apps.filter {
            val key = it.key.encode()
            (wanted in plain(it.name) || it.renamed && wanted in plain(it.original)) && when (show) {
                Show.ALL -> true
                Show.HIDDEN -> key in hidden
                Show.UNOPENED -> !use.opened(key)
            }
        }
    }
}
