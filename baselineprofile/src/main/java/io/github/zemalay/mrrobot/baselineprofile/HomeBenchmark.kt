package io.github.zemalay.mrrobot.baselineprofile

import android.content.Intent
import android.provider.Settings
import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

/** The "light" budgets, measured with a page padded to 200 names. */
class HomeBenchmark {
    @get:Rule
    val rule = MacrobenchmarkRule()

    private val compiled = CompilationMode.Partial(BaselineProfileMode.Require)

    /** Budget: median timeToFullDisplayMs <= 500. Needs another app as the default home. */
    @Test
    fun coldStart() = coldStart("{}")

    /** The same budget with a bundled font and the other settings of Red Shell. */
    @Test
    fun coldStartRedShell() = coldStart(
        """{"look": {
            "text": {"font": "JETBRAINS_MONO", "letterSpacing": 0.03, "letterCase": "LOWER"},
            "colors": {"text": "#FFFFFFFF", "accent": "#FFFF0033"},
            "bars": {"hideStatus": true, "hideNavigation": true},
            "base": {"weight": 500}
        }}""",
    )

    private fun coldStart(settings: String) = rule.measureRepeated(
        packageName = targetAppId,
        metrics = listOf(StartupTimingMetric()),
        compilationMode = compiled,
        startupMode = StartupMode.COLD,
        iterations = 10,
        setupBlock = {
            assumeTrue("Set another home app first", device.launcherPackageName != packageName)
            if (iteration == 0) { // the very first start has no saved names yet; measure everyday starts
                openLauncher(settings)
                waitForNames()
                Thread.sleep(1_000)
            }
            pressHome()
        },
    ) {
        openLauncher()
        waitForNames() // otherwise the trace ends before the page is fully drawn
    }

    /** Budget: P95 frameOverrunMs <= 0. Needs the measured build as the default home. */
    @Test
    fun returnAndScroll() = rule.measureRepeated(
        packageName = targetAppId,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = compiled,
        iterations = 10,
        setupBlock = {
            assumeTrue("Set the .bench build as home first", device.launcherPackageName == packageName)
            pressHome()
            val other = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            InstrumentationRegistry.getInstrumentation().context.startActivity(other)
            check(device.wait(Until.gone(By.pkg(packageName)), 5_000)) { "Settings did not open" }
            device.waitForIdle()
        },
    ) {
        pressHome()
        scrollDownAndUp()
    }
}
