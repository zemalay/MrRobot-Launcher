package io.github.zemalay.mrrobot.baselineprofile

import android.content.ComponentName
import android.content.Intent
import android.provider.Settings
import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.MacrobenchmarkScope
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
    fun coldStart() = coldStart(PLAIN)

    /** The same budget with a bundled font and the other settings of Red Shell. */
    @Test
    fun coldStartRedShell() = coldStart(
        """{"version": 2, "look": {
            "colors": {"text": "#FFFFFFFF", "accent": "#FFFF0033"},
            "bars": {"hideStatus": true, "hideNavigation": true},
            "base": {
                "font": "builtin:jetbrains-mono", "weight": 500, "size": {"type": "fixed", "sp": 22},
                "letterSpacing": 0.03, "letterCase": "LOWER", "lineHeight": 1.35, "ligatures": false
            }
        }}""",
    )

    /** The largest bundled font, at a weight that has to be worked out from its file, with every effect. */
    @Test
    fun coldStartHeavy() = coldStart(HEAVY)

    /** The page and four apps, each in a font of its own. All five are read, whether or not the apps are installed. */
    @Test
    fun coldStartFiveFonts() = coldStart(
        """{"version": 2,
            "look": {"base": {"font": "builtin:jetbrains-mono", "weight": 500, "letterSpacing": 0.03, "lineHeight": 1.35}},
            "apps": {
                "app|0|com.android.settings/com.android.settings.Settings": {"style": {"font": "builtin:inter", "weight": 537}},
                "app|0|com.android.chrome/com.google.android.apps.chrome.Main": {"style": {"font": "builtin:outfit"}},
                "app|0|com.android.vending/com.android.vending.AssetBrowserActivity": {"style": {"font": "builtin:oxanium"}},
                "app|0|com.google.android.gm/com.google.android.gm.ConversationListActivityGmail": {
                    "style": {"font": "builtin:fira-code", "weight": 600, "size": {"type": "fixed", "sp": 32}, "color": {"type": "accent"}}
                }
            }}""",
    )

    /** Every installed app is in use and grows, in as many sizes as there can be: the start also waits for the counts. */
    @Test
    fun coldStartDynamicSize() = coldStart(
        """{"version": 2, "look": {"base": {
            "font": "builtin:jetbrains-mono", "weight": 500, "letterSpacing": 0.03, "lineHeight": 1.35,
            "size": {"type": "usage", "min": 14, "max": 48, "percent": 100, "growth": "STRONG"}
        }}}""",
    ) { usedApps() }

    /** Two columns, where many names take two lines. */
    @Test
    fun coldStartColumns() = coldStart(
        """{"version": 2, "look": {
            "base": {"font": "builtin:jetbrains-mono", "weight": 500, "letterSpacing": 0.03, "lineHeight": 1.35, "size": {"type": "fixed", "sp": 22}},
            "layout": {"columns": 2}
        }}""",
    )

    /** Pinned names, a hidden one and the rest by use: the start also waits for the order. */
    @Test
    fun coldStartSorted() = coldStart(
        """{"version": 2,
            "look": {
                "base": {"font": "builtin:jetbrains-mono", "weight": 500, "letterSpacing": 0.03, "lineHeight": 1.35},
                "layout": {"sort": "USE"}
            },
            "pinned": ["app|0|com.android.vending/com.android.vending.AssetBrowserActivity", "app|0|com.android.settings/com.android.settings.Settings"],
            "hidden": ["app|0|com.android.chrome/com.google.android.apps.chrome.Main"]
        }""",
    ) { usedApps() }

    private fun MacrobenchmarkScope.usedApps(): String {
        val found = device.executeShellCommand(
            "cmd package query-activities --brief --user 0 -a android.intent.action.MAIN -c android.intent.category.LAUNCHER",
        )
        val apps = found.lines().mapNotNull { ComponentName.unflattenFromString(it.trim())?.flattenToString() }.distinct()
        check(apps.size > 20) { "Only ${apps.size} apps found" }
        val now = System.currentTimeMillis()
        return apps.withIndex().joinToString(prefix = """{"version": 1, "trackingSince": 1, "apps": {""", postfix = "}}") { (i, app) ->
            """"app|0|$app": {"score": ${i + 1}, "lastLaunch": $now, "launches": ${i + 1}}"""
        }
    }

    private fun coldStart(settings: String, usage: MacrobenchmarkScope.() -> String? = { null }) = rule.measureRepeated(
        packageName = targetAppId,
        metrics = listOf(StartupTimingMetric()),
        compilationMode = compiled,
        startupMode = StartupMode.COLD,
        iterations = 10,
        setupBlock = {
            assumeTrue("Set another home app first", device.launcherPackageName != packageName)
            if (iteration == 0) { // the very first start has no saved names yet; measure everyday starts
                openLauncher(settings, usage())
                waitForNames()
                Thread.sleep(1_000)
            }
            pressHome()
        },
    ) {
        openLauncher()
        waitForNames() // otherwise the trace ends before the page is fully drawn
    }

    /** Budget for scrolling: P95 frameOverrunMs <= 0. */
    @Test
    fun scroll() = frames(PLAIN) { scrollDownAndUp() }

    @Test
    fun scrollHeavy() = frames(HEAVY) { scrollDownAndUp() }

    /** The same budget. */
    @Test
    fun openSearchAndType() = frames(PLAIN) { search() }

    /** No budget. Every name is measured and placed again at each step. */
    @Test
    fun dragTextSize() = frames(PLAIN, { openSettings(); openSection("text") }) { dragSlider("text size") }

    /** No budget. Every name is only placed again. */
    @Test
    fun dragGap() = frames(PLAIN, { openSettings(); openSection("layout") }) { dragSlider("space between names") }

    private fun frames(settings: String, before: MacrobenchmarkScope.() -> Unit = {}, use: MacrobenchmarkScope.() -> Unit) =
        rule.measureRepeated(
            packageName = targetAppId,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = compiled,
            iterations = 5,
            setupBlock = {
                killProcess() // a draft of the last round must not stay
                openLauncher(settings)
                waitForNames()
                before()
                Thread.sleep(1_000)
            },
            measureBlock = use,
        )

    /** The same budget. Needs the measured build as the default home. */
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

private const val HEAVY = """{"version": 2, "look": {"base": {
    "font": "builtin:inter", "weight": 537, "size": {"type": "fixed", "sp": 22}, "letterSpacing": 0.03,
    "letterCase": "TITLE", "lineHeight": 1.35, "slanted": true, "underline": true,
    "shadow": {"on": true, "color": "#FFFF0033", "blur": 8}
}}}"""
