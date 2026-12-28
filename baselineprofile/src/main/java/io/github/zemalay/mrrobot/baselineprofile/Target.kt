package io.github.zemalay.mrrobot.baselineprofile

import android.content.Intent
import android.view.KeyEvent
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until

const val PLAIN = """{"version": 2}"""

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

/** With a long press on the edge of the page, where there is never a name. */
fun MacrobenchmarkScope.openSettings() {
    waitForNames()
    val (x, y) = device.displayWidth - 15 to device.displayHeight * 3 / 10
    device.swipe(x, y, x, y, 140) // 5 ms each
    described("layout, ")
}

fun MacrobenchmarkScope.openSection(name: String) {
    described("$name, ").click()
    device.waitForIdle()
}

/** Swipes right, types and goes back. */
fun MacrobenchmarkScope.search() {
    val y = device.displayHeight / 3
    device.swipe(device.displayWidth / 4, y, device.displayWidth * 3 / 4, y, 20)
    described("search apps")
    listOf(KeyEvent.KEYCODE_C, KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_L, KeyEvent.KEYCODE_DEL, KeyEvent.KEYCODE_DEL).forEach {
        device.pressKeyCode(it)
        device.waitForIdle()
    }
    back()
}

/** To both ends and back to about where it was. */
fun MacrobenchmarkScope.dragSlider(name: String) {
    val track = found(By.pkg(packageName).desc(name)).visibleBounds
    fun x(part: Double) = (track.left + track.width() * part).toInt()
    listOf(0.4 to 0.9, 0.9 to 0.1, 0.1 to 0.4).forEach { (from, to) ->
        device.swipe(x(from), track.centerY(), x(to), track.centerY(), 80)
    }
    device.waitForIdle()
}

fun MacrobenchmarkScope.described(start: String) = found(By.pkg(packageName).descStartsWith(start))

fun MacrobenchmarkScope.scrollable() = found(By.pkg(packageName).scrollable(true))

fun MacrobenchmarkScope.back() {
    device.pressBack()
    device.waitForIdle()
}

private fun MacrobenchmarkScope.found(what: BySelector): UiObject2 =
    checkNotNull(device.wait(Until.findObject(what), 5_000)) { "Not on the screen: $what" }
