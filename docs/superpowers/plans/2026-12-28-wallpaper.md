# Wallpaper, Dim and Blur Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Settings > colors gets a wallpaper switch, a dim slider, a picture picker with move, zoom and blur, and the live wallpaper list.

**Architecture:** The switch and dim are two views of the opacity already stored in `Colors.background`. A new `Wallpaper` class, owned by `MrRobotApp`, reads the chosen picture, cuts and blurs it, and hands it to Android as the home wallpaper. Android then draws it, so the page itself has nothing more to do. Cutting and blurring are pure Kotlin in `rules/`.

**Tech Stack:** What the app has: Kotlin, Compose foundation, activity 1.13.1 (`PickVisualMedia`), kotlinx.serialization. No new library.

**Spec:** `docs/superpowers/specs/2026-12-28-wallpaper-design.md`

## Global Constraints

- Branch `wallpaper-1`, from `master` at 0.14.0. The two font plans lying untracked in `docs/superpowers/plans/` belong to other work: never add them here.
- Commit, installation and push only when Geovannio asks. No AI attribution in commits or pull requests. The tasks therefore have no commit step.
- **Setting a wallpaper on the A55 replaces Geovannio's own, and it cannot be brought back. Ask before the first time.** Nothing before Task 3, Step 8 does it, except choosing a live wallpaper in Task 1, which needs the same question.
- Unit tests only for reading the stored value. Everything else is checked by hand on the phone, with the `.debug` build, installed with `--user 0`.
- minSdk 26. `SET_WALLPAPER` is the only permission added. No `INTERNET`, `QUERY_ALL_PACKAGES` or storage permission.
- `model`, `rules` and `data` settings classes import nothing from Android.
- Release APK at most 5,767,168 bytes, cold start median at most 500 ms, 95% of frames on time while scrolling.
- Text in English and lower case, like the other settings. Only the home wallpaper is set, never the lock screen.
- After updating, nothing looks different until something is changed.

## Review Focus

Each is checked in the task named.

1. "Reset" on the whole colors section with the wallpaper on: it ends up off, and dim does not switch it back on (Task 1).
2. A photo taken sideways, a picture with see-through parts, and one smaller than the screen: upright, on black, and filling the screen (Task 3).
3. Changing the wallpaper in the phone's own settings, then opening ours: no blur row, and that wallpaper is not touched (Task 4).
4. Leaving the settings, or going home, while the finger has just let go of blur: the wallpaper still gets the last value (Task 4).
5. Android restarting the page because the new wallpaper changes the theme colors: the settings are still open and nothing is set twice (Task 3).

## Files

| File | Job |
|---|---|
| `rules/Cut.kt` (new) | Which part of a picture shows, and moving and zooming it |
| `rules/Blur.kt` (new) | Blurs an array of pixels |
| `ui/Wallpaper.kt` (new) | Reads, keeps, renders and sets the picture; knows whether the wallpaper is ours |
| `ui/FramingScreen.kt` (new) | The move and zoom screen |
| `data/Settings.kt` | `Picture`, `Crop`, their limits |
| `ui/settings/SettingsList.kt` | Rows, tasks, `Control.Blur`, `Situation.blur` |
| `ui/settings/Panel.kt`, `ColorPicker.kt` | Blur row, colors summary, picker without opacity |
| `ui/Layers.kt` | `Layer.Framing` |
| `ui/HomeActivity.kt`, `ui/HomeScreen.kt`, `MrRobotApp.kt` | Pickers, preview behind the names, wiring |
| `AndroidManifest.xml`, `scripts/check-apk.sh`, `strings.xml`, `README.md`, `app/build.gradle.kts` | Permission, texts, version |

Paths without a folder are below `app/src/main/java/io/github/zemalay/mrrobot/`.

---

### Task 1: Switch, dim and live wallpaper

**Files:**
- Modify: `ui/settings/SettingsList.kt:75` (tasks), `:80-97` (controls), `:283-293` (rows)
- Modify: `ui/settings/ColorPicker.kt:63`, `ui/settings/Panel.kt:398` and `:521`
- Modify: `ui/HomeActivity.kt:432-436`, `ui/Layers.kt`, `strings.xml:245-247`

**Interfaces:**
- Produces: `const val DIM = 60`; `val Look.showsWallpaper: Boolean` and `fun Look.withWallpaper(on: Boolean): Look`, all in `SettingsList.kt`. `Task.PICK_LIVE` replaces `Task.PICK_WALLPAPER`. `Layers.wallpaperBefore: Int?`.

- [ ] **Step 1: Opacity becomes the switch and dim.** `showsWallpaper` is true when the background's alpha is below 255. `withWallpaper(true)` keeps the look if it already shows one, otherwise sets alpha 153 (60%). `withWallpaper(false)` sets alpha 255.
- [ ] **Step 2: Rows in `Section.COLORS`,** after the background color, in this order:

| Title and text | Control | Shown |
|---|---|---|
| `set_wallpaper` "wallpaper"; "shows the wallpaper of your phone behind the names" | `Toggle` on Step 1 | Always |
| `set_dim` "dim"; "how much of the background color covers it" | `Slider`, 0 to 99, step 1, `unit_percent` | When on |
| `set_live_wallpaper` "live wallpaper…" | `Action(Task.PICK_LIVE)` | Always |

  Dim's `Prop`: `get` is `(alpha / 2.55f).roundToInt()`, at most 99, **but 60 while the wallpaper is off**, so its reset returns to 60. `set` writes `(value * 2.55f).roundToInt()` **only while the wallpaper is on**, so a section reset that has already switched it off stays off.
- [ ] **Step 3: The background color loses its opacity (W3).** Its `Prop` reads the color as opaque, and `set` keeps the alpha that is there. `ColorPicker` gets `opacity: Boolean = true`; `Control.ColorValue` gets the same and passes it on. False hides the opacity row and slider. Remove `set_background_about`.
- [ ] **Step 4: Colors summary** shows `set_wallpaper` in place of the background's code while the wallpaper is on.
- [ ] **Step 5: Live wallpaper.** `Task.PICK_LIVE` stores `getWallpaperId(FLAG_SYSTEM)` in `layers.wallpaperBefore` and starts `WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER`; the existing catch covers phones without one. In `onResume`, take `wallpaperBefore` and set it to null; if the ID is now different, apply `withWallpaper(true)`. This replaces the `ACTION_SET_WALLPAPER` chooser (W4).
- [ ] **Step 6: Build.** Run `./gradlew :app:testDebugUnitTest :app:assembleDebug`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 7: On the phone,** after asking about installing and the live wallpaper:
  - A page with an opaque background is pixel-identical to 0.14.0. A see-through one from 0.14.0 looks the same and shows as on, with the right dim.
  - Off and on, dim at 0, 60 and 99, over the present wallpaper and a live one.
  - Section reset with dim at 30: the wallpaper is off. Dim's own reset: 60%, still on.
  - Leaving the live list without choosing: the switch stays as it was.

### Task 2: What is stored, and which part shows

**Files:**
- Modify: `data/Settings.kt` (`Settings`, `Limits`, `valid`)
- Create: `rules/Cut.kt`
- Test: `app/src/test/java/io/github/zemalay/mrrobot/data/JsonFormatTest.kt`

**Interfaces:**
- Produces, in `data/Settings.kt`:

```kotlin
/** The picture that was set as wallpaper from here. [wallpaperId] is Android's number for it. */
@Serializable
data class Picture(val blur: Int = 0, val wallpaperId: Int = -1, val crop: Crop = Crop())

/** The center of the visible part, as shares of the picture, and the zoom. 1 just fills the screen. */
@Serializable
data class Crop(val x: Float = 0.5f, val y: Float = 0.5f, val zoom: Float = 1f)
```

- `Settings.picture: Picture? = null`; `Limits.percent = 0..100`, `Limits.zoom = 1f..4f`.
- Produces, in `rules/Cut.kt`, all sizes in pixels:

```kotlin
class Extent(val width: Int, val height: Int)
class Visible(val left: Float, val top: Float, val width: Float, val height: Float)
fun Crop.visible(picture: Extent, frame: Extent): Visible
fun Crop.moved(dx: Float, dy: Float, zoomBy: Float, x: Float, y: Float, picture: Extent, frame: Extent): Crop
```

- [ ] **Step 1: Write the failing test**

```kotlin
@Test
fun `the wallpaper picture is kept, and corrected where it is out of range`() {
    val mine = Settings(picture = Picture(20, 7, Crop(0.3f, 0.6f, 1.4f)))
    assertEquals(mine, format.read(format.write(mine)))
    val odd = """{"version":2,"picture":{"blur":400,"crop":{"x":-1,"y":9,"zoom":0}}}"""
    assertEquals(Picture(100, -1, Crop(0f, 1f, 1f)), format.read(odd)!!.picture)
    assertNull(format.read("""{"version":2}""")!!.picture)
}
```

- [ ] **Step 2:** Run `./gradlew :app:testDebugUnitTest --tests '*JsonFormatTest'`. Expected: it does not compile, "Unresolved reference: Picture".
- [ ] **Step 3: Add the classes, limits and `valid`.** `reset everything` leaves `picture` alone.
- [ ] **Step 4:** Run the same command. Expected: BUILD SUCCESSFUL.
- [ ] **Step 5: `Cut.kt`.** With `scale = min(picture.width / frame.width, picture.height / frame.height) / zoom` (picture pixels per screen pixel), the part is the frame times `scale`, centered on `x`, `y` and then pushed inside the picture. `moved` first limits the zoom, then keeps the picture point under the fingers at (`x`, `y`) in the frame where it is, then shifts by `-dx * scale`, `-dy * scale`. It returns the center after pushing inside, so a drag past the edge has no slack to undo.

### Task 3: Choose, move and zoom, set

**Files:**
- Create: `ui/Wallpaper.kt`, `ui/FramingScreen.kt`
- Modify: `MrRobotApp.kt`, `ui/Layers.kt`, `ui/HomeActivity.kt`, `ui/settings/SettingsList.kt`, `strings.xml`, `AndroidManifest.xml:5`, `scripts/check-apk.sh:21`

**Interfaces:**
- Consumes: Task 1's `withWallpaper`, Task 2's types.
- Produces:

```kotlin
class Wallpaper(private val context: Context, private val settings: JsonFile<Settings>, private val scope: CoroutineScope) {
    /** The stored picture while the wallpaper is still ours, otherwise null. Compose state. */
    val ours: Picture?
    /** Compares the IDs and forgets a picture that is no longer the wallpaper. Does nothing while one is being set. */
    fun refresh()
    /** Copies a picture in, scaled and upright. Throws [Refusal]. */
    suspend fun read(from: Uri): Bitmap
    /** The picture that is set now, whole. Null if its file is gone. */
    suspend fun stored(): Bitmap?
    /** Sets it as home wallpaper and switches the wallpaper on. [isNew]: it came from [read]. */
    fun use(picture: Bitmap, crop: Crop, isNew: Boolean)
    /** After the settings: frees memory and deletes a picture that was read but not used. */
    fun finish()
}
```

- `Layer.Framing(val picture: Bitmap, val isNew: Boolean)`; `Layers.crop: Crop` (Compose state) and `Layers.picking: Job?`, which `close()` cancels.
- `Task.PICK_PICTURE`, `Task.FRAME_PICTURE`. `Situation.blur: Int?`, the blur of `ours`, null when there is none.

- [ ] **Step 1: Permission.** `SET_WALLPAPER` in the manifest, with a comment saying what it is for, and in `allowed` in `check-apk.sh`.
- [ ] **Step 2: `read` and `stored`,** on `Dispatchers.IO`:
  - Android 9 and later: `ImageDecoder`, software allocator, sRGB. It turns photos upright itself. Android 8: `BitmapFactory` with `inSampleSize`, then `android.media.ExifInterface` for the rotation.
  - Scale down so that width times height is at most 8,000,000. Draw onto black, since a wallpaper has no see-through parts.
  - Save as JPEG, quality 95, to `noBackupFilesDir/wallpaper.new`. Writing pixels anew leaves place and camera data behind. `use` renames it to `wallpaper`.
  - Any failure, including `OutOfMemoryError`: delete the new file and throw `Refusal(R.string.picture_unreadable)`, "Can't read this picture".
- [ ] **Step 3: `use`,** in the app's scope, so a restarted page does not stop it. One job at a time; a newer one cancels the older before it sets anything.
  1. The target is the display's full size (`maximumWindowMetrics`, before Android 11 `getRealSize`), **turned so that the shorter side is the width**, however the phone is held.
  2. Draw the part from `Crop.visible` into a bitmap of exactly that size, filtered.
  3. `setBitmap(bitmap, null, true, FLAG_SYSTEM)`. It returns 0 or throws on failure: show `wallpaper_failed`, "The wallpaper was not changed", and keep the old file and settings.
  4. Rename the new file, then store `Picture(blur, id, crop)` and `look.withWallpaper(true)` in one `edit`, then `save()`. The blur is that of `ours`, or 0.
- [ ] **Step 4: `ours` and `refresh`.** Ours means: ID above 0 and equal to `getWallpaperId(FLAG_SYSTEM)`, and the file exists. Otherwise `picture` becomes null and the file is deleted. `HomeActivity` calls `refresh()` when a `Settings` or `Framing` layer opens and `finish()` when the last of them closes. Neither may touch `WallpaperManager` during a plain start.
- [ ] **Step 5: Rows and picking.** Between dim and live wallpaper:

| Title and text | Control | Shown |
|---|---|---|
| `set_picture` "choose picture…"; "replaces the wallpaper of your home screen. The launcher cannot bring the old one back" | `Action(Task.PICK_PICTURE)` | Always |
| `set_framing` "move and zoom…" | `Action(Task.FRAME_PICTURE)` | On, and `blur != null` |

  `PICK_PICTURE` first checks `isWallpaperSupported` and `isSetWallpaperAllowed`; if not, it shows `wallpaper_locked`, "This phone does not allow changing the wallpaper". Then it launches `PickVisualMedia` with `ImageOnly`. The result is read in `layers.viewModelScope`, as `readFont` does, and opens `Layer.Framing(picture, isNew = true)` with `crop = Crop()`. `FRAME_PICTURE` opens the stored picture with its stored crop.
- [ ] **Step 6: `FramingScreen`.**

```kotlin
@Composable
fun FramingScreen(picture: Bitmap, frame: Extent, crop: Crop, onCrop: (Crop) -> Unit, onUse: () -> Unit, onCancel: () -> Unit)
```

  - Black, over the whole screen; no touch reaches the page. The frame has the target's shape and is as large as fits, so it fills an upright phone and stands in the middle of one held sideways.
  - `detectTransformGestures` drives `Crop.moved`. The picture is drawn with `drawImage` and the source part, without a new bitmap per step.
  - Below, on `Ink.background` and clear of the cutout: `[-]  zoom 1.4x  [+]` in steps of 0.1 around the middle, spoken with `less_of` and `more_of`; then `cancel` and `use_picture` "use this", in red.
  - `applyToWindow` hides both bars while this layer is open, and restores the look's choice afterwards.
  - Cancel and back lead to `Layer.Settings(Section.COLORS)`. "Use this" does too, after `use`.
- [ ] **Step 7: Build.** Run `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease && ./scripts/check-apk.sh app/build/outputs/apk/release/app-release*.apk`. Expected: BUILD SUCCESSFUL, only `SET_WALLPAPER` is new, exit code 0.
- [ ] **Step 8: Ask Geovannio before setting a wallpaper on the A55.** Then, in this order:
  - First the lock screen (W2): it looks as before. If Samsung changes it too, stop and report.
  - The home screen shows exactly the part that was framed, at zoom 1 and 3, in a corner.
  - Each picture of Review Focus 2, and a wide panorama.
  - The page restarts because of new theme colors: the settings are still open, and one new ID was given, not two.
  - Cancel and back: wallpaper and settings unchanged, no `wallpaper.new` left. Turning the phone while framing keeps the position.
  - A text file renamed to `.jpg`, if the picker offers it: message, no change.

### Task 4: Blur

**Files:**
- Create: `rules/Blur.kt`
- Modify: `ui/Wallpaper.kt`, `ui/HomeScreen.kt:130-133`, `ui/HomeActivity.kt`, `ui/settings/SettingsList.kt`, `ui/settings/Panel.kt`, `strings.xml`

**Interfaces:**
- Consumes: `Wallpaper`, `Situation.blur` from Task 3.
- Produces: `fun blur(pixels: IntArray, width: Int, height: Int, radius: Int)` in place, in `rules/Blur.kt`; `Wallpaper.blur(percent: Int)`, `Wallpaper.setNow()`, `Wallpaper.preview: Bitmap?` (Compose state); `Control.Blur`; `HomeScreen(behind: Bitmap?)`; `onBlur: (Int) -> Unit` through `SettingsPanel` and `Screen` to `SettingRow`.

- [ ] **Step 1: `rules/Blur.kt`.** Three box blurs, each across and then down, with running sums, so the cost does not depend on the radius. The edge pixel repeats beyond the edge.
- [ ] **Step 2: Rendering.** The radius is `percent / 100 * 0.06 * width` of the target. Halve the bitmap until the radius is at most 8, blur with the rounded radius, at least 1, and scale back up filtered. 0% skips all of it. `use` from Task 3 now renders with the picture's blur.
- [ ] **Step 3: `blur(percent)`.** Keep the framed part at screen size, not the whole picture, from the first change until `finish`. Every change renders a preview at half size, off the main thread; only the newest waits. 500 ms after the last change, render at full size, show that as the preview and set it. `Situation.blur` follows the slider at once.
- [ ] **Step 4: `setNow()`** skips the 500 ms if something is waiting. `finish()` calls it, waits for the setting to end, keeps the preview another 300 ms so that Android can draw the new wallpaper, then frees everything. `HomeActivity.onStop` calls `setNow()` too.
- [ ] **Step 5: Behind the names.** `HomeScreen` draws `behind` under the background color, filling the screen like `ContentScale.Crop`. Null draws nothing and adds no layer.
- [ ] **Step 6: The row** `set_blur` "blur", `Control.Blur`, after "move and zoom…", with the same condition: `SliderValue` and `SliderRow`, 0 to 100, step 1, `unit_percent`, calling `onBlur`. It has no `Prop`, so no reset.
- [ ] **Step 7: Build.** The command of Task 3, Step 7, with the same result.
- [ ] **Step 8: On the phone:**
  - 0, 1, 20, 50 and 100%, then back to 0: as sharp as before. The preview gives way to the wallpaper without a flicker or a shift.
  - A dark picture at 50%: no stripes. If there are any, add noise of one step per color before setting.
  - Let go and press home at once; let go and close the settings at once: the last value is set.
  - Restart the app: the blur row still has its value. Change the wallpaper in the phone's settings: "move and zoom…" and blur are gone, our file is deleted, that wallpaper stays.
  - With a live wallpaper there is no blur row. Choosing a picture brings it back, at 0%.
  - Moving and zooming a blurred picture keeps the blur.

### Task 5: Check, measure, document

**Files:**
- Modify: `app/build.gradle.kts:18-19` (18, "0.15.0"), `README.md:36` and `:45-51`, `docs/superpowers/specs/2026-12-28-wallpaper-design.md`

- [ ] **Step 1:** A fresh review of the whole branch, and its fixes.
- [ ] **Step 2:** Cold start and `scroll` from `HomeBenchmark`, in turns with 0.14.0: once opaque, once with the wallpaper on. Cold start at most 500 ms, at least 95% of frames on time. After closing the settings, `adb shell dumpsys meminfo` shows no bitmap of ours left.
- [ ] **Step 3:** The new screen and rows with the largest text and with TalkBack, after asking, because that changes phone settings.
- [ ] **Step 4:** README: the colors line names wallpaper, dim, picture and blur; the permissions row says two, and what the second is for; new measurements. The design gets a status and what was built differently.
- [ ] **Step 5:** Report what was measured and what was not checked. Then ask about commit and pull request.
