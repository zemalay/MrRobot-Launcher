package io.github.zemalay.mrrobot.baselineprofile

import android.content.Intent
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until

/** Set by Gradle, because the measured build has its own application ID. */
val targetAppId: String
    get() = checkNotNull(InstrumentationRegistry.getArguments().getString("targetAppId"))

/** [settings] replaces what the measured build has stored. */
fun MacrobenchmarkScope.openLauncher(settings: String? = null, usage: String? = null) {
    startActivityAndWait(
        Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setClassName(packageName, "io.github.zemalay.mrrobot.ui.HomeActivity")
            .putExtra("settings", settings)
            .putExtra("usage", usage),
    )
}

/** The page only becomes scrollable once the names are on it. */
fun MacrobenchmarkScope.waitForNames(): UiObject2 =
    checkNotNull(device.wait(Until.findObject(By.pkg(packageName).scrollable(true)), 5_000)) { "No names drawn" }

fun MacrobenchmarkScope.scrollDownAndUp() {
    val page = waitForNames()
    page.setGestureMargin(device.displayWidth / 5) // stay clear of the system gesture edges
    page.fling(Direction.DOWN)
    page.fling(Direction.UP)
    device.waitForIdle()
}
