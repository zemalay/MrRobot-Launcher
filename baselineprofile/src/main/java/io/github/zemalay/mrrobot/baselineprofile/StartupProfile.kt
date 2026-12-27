package io.github.zemalay.mrrobot.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import org.junit.Rule
import org.junit.Test

class StartupProfile {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() = rule.collect(targetAppId, includeInStartupProfile = true) {
        openLauncher()
        scrollDownAndUp()
    }
}
