package io.github.zemalay.mrrobot.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.uiautomator.Direction
import org.junit.Rule
import org.junit.Test

/** The starts decide which code comes first in the app's file, so they do nothing else. */
class StartupProfile {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun start() = rule.collect(targetAppId, includeInStartupProfile = true) {
        openLauncher(PLAIN)
        waitForNames()
    }

    /** A font, dynamic size, columns and an app of its own: what a page that was set up needs. */
    @Test
    fun startStyled() = rule.collect(targetAppId, includeInStartupProfile = true) {
        openLauncher(STYLED, """{"version": 1, "trackingSince": 1, "apps": {}}""")
        waitForNames()
    }

    /** Everything after the start that should not stutter the first time. */
    @Test
    fun use() = rule.collect(targetAppId, maxIterations = 3) {
        openLauncher(STYLED.replace(""""usage"""", """"fixed", "sp": 22""")) // dynamic size has other sliders
        scrollDownAndUp()
        search()
        openSettings()
        openSection("text")
        dragSlider("text size")
        described("font, ").click()
        described("JetBrains Mono, ")
        scrollable().fling(Direction.DOWN)
        repeat(2) { back() }
        openSection("layout")
        dragSlider("space between names")
        repeat(2) { back() }
    }
}

private const val STYLED = """{"version": 2,
    "look": {
        "base": {
            "font": "builtin:jetbrains-mono", "weight": 500, "letterSpacing": 0.03, "lineHeight": 1.35, "letterCase": "LOWER",
            "size": {"type": "usage"}, "shadow": {"on": true}
        },
        "layout": {"columns": 2}
    },
    "apps": {"app|0|com.android.settings/com.android.settings.Settings": {"style": {"font": "builtin:inter", "weight": 537}}}
}"""
