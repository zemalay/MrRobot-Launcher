# Preferences Phase 1: Global Appearance Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Font, text, colors, background and system bars can be changed from a settings panel over the live home screen, and launches start being counted.

**Architecture:** Settings and usage each live in one JSON file, held in memory and written after a pause. A pure Kotlin `Style` resolves each property from the first layer that sets it; this phase has only the global layer, and later phases add rules and per-app layers on top. Settings are described once in a list, which drives the panel, search and reset.

**Tech Stack:** Phase 1 foundation's, plus kotlinx.serialization 1.13.0 with its 2.5.0 compiler plugin. JUnit 4.13.2 for tests only.

**Spec:** `docs/superpowers/specs/2026-12-28-advanced-preferences-analysis.md`, on top of `docs/superpowers/specs/2026-12-27-mrrobot-launcher-design.md`

## Global Constraints

- minSdk 26. No `INTERNET` or `QUERY_ALL_PACKAGES`. No Material, Hilt, Room or navigation library. English only.
- Release APK at most 5,242,880 bytes, cold start median at most 500 ms, P95 `frameOverrunMs` at most 0.
- `model`, `rules` and `data/JsonFormat.kt` import nothing from Android.
- Startup must survive any content in the files.
- Unit tests only for style resolving and reading stored files. Everything else is checked by hand on the phone.
- The phone's own font stays the default. Font files are downloaded only after Geovannio agrees.
- Branch `preferences-1-appearance`, cut from `phase-1-foundation`. Its pull request waits until pull request 9 is merged. Never put this work on `phase-1-foundation`: Auto-fix is active there.
- Commit only when Geovannio asks. No AI attribution in commits or pull requests.
- Test with the `.debug` build, installed with `--user 0`. Ask before changing the default home app or updating the release build.

## Review Focus

Each is checked in the task named.

1. The user picks colors that hide every name: settings still open with a long press and are readable (Task 5).
2. The keyboard opens for a number or color code: the page behind does not move, and the field stays visible (Task 4).
3. A font file that is damaged, is not a font, or is deleted later: the previous or the phone's font is used, with no crash (Task 5).
4. The app is closed right after a change: the change is still there on the next start (Task 2).
5. Coming home from another app with the bars hidden: the page does not jump (Task 3).

## Files

| File | Job |
|---|---|
| `model/Style.kt` | `Style`, `Size`, `Tint`, `Shadow`, `HexColor` |
| `rules/Resolve.kt` | First value per property wins |
| `rules/Usage.kt` | Score when an app is opened |
| `data/Settings.kt`, `data/UsageLog.kt` | What is stored, defaults, valid ranges |
| `data/JsonFormat.kt` | Text to value and back, with version upgrades |
| `data/JsonFile.kt` | In-memory value, delayed writing, damaged files |
| `ui/Fonts.kt` | Loads and imports fonts |
| `ui/Layers.kt` | Which panel is open; survives rotation |
| `ui/settings/SettingsList.kt` | Every setting, described once |
| `ui/settings/Panel.kt`, `Controls.kt`, `ColorPicker.kt` | Drawing the panel |
| Changed: `MrRobotApp.kt`, `ui/HomeActivity.kt`, `ui/HomeScreen.kt`, `HomeBenchmark.kt`, build files, CI workflow, `strings.xml` | |
| Removed: `ui/Palette.kt` | Its values become the defaults |

---

### Task 1: Styles and stored format

**Files:** Create `model/Style.kt`, `rules/Resolve.kt`, `data/Settings.kt`, `data/JsonFormat.kt`. Modify `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts`, `.github/workflows/gradle.yml`. Test `app/src/test/java/io/github/zemalay/mrrobot/rules/ResolveTest.kt` and `.../data/JsonFormatTest.kt`.

**Interfaces - Produces:**
```kotlin
// model
@Serializable sealed interface Size { @SerialName("fixed") data class Fixed(val sp: Float) : Size }
@Serializable sealed interface Tint { /* "text" */ Text; /* "accent" */ Accent; /* "custom" */ Custom(argb) }
@Serializable data class Shadow(val on: Boolean, val color: Int, val blur: Float, val dx: Float, val dy: Float)
@Serializable data class Style(
    val size: Size? = null, val color: Tint? = null, val weight: Int? = null, val shadow: Shadow? = null,
)
object HexColor : KSerializer<Int>                       // stored as "#AARRGGBB", used on every color
fun parseHex(text: String): Int?                         // #RGB, #RRGGBB or #AARRGGBB; # optional

// rules
data class Drawn(val sp: Float, val color: Tint, val weight: Int, val shadow: Shadow)
fun resolve(layers: List<Style>): Drawn                  // highest priority first; built-in values last

// data
enum class FontChoice { PHONE, JETBRAINS_MONO, VT323, FILE }
enum class LetterCase { ORIGINAL, LOWER, UPPER }
@Serializable data class FontFile(val id: String, val name: String)
@Serializable data class TextLook(
    val font: FontChoice = FontChoice.PHONE, val fontFile: FontFile? = null,
    val letterSpacing: Float = 0f, val letterCase: LetterCase = LetterCase.ORIGINAL,
)
@Serializable data class Colors(val text: Int, val accent: Int, val background: Int)
@Serializable data class Bars(val hideStatus: Boolean = false, val hideNavigation: Boolean = false)
@Serializable data class Look(val text: TextLook, val colors: Colors, val bars: Bars, val base: Style)
@Serializable data class Settings(val version: Int = 1, val look: Look = Look())
fun Settings.valid(): Settings

class JsonFormat<T>(serializer: KSerializer<T>, upgrades: List<(JsonObject) -> JsonObject>, valid: (T) -> T) {
    fun read(text: String): T?                           // null: unreadable
    fun write(value: T): String
}
```
`Tint` and `Size` are sealed from the start, because `Scale`, `ByUsage` and `FromIcon` join them later without changing the file's shape. Every property has a default.

| Setting | Default | Valid range |
|---|---|---|
| Text, accent, background | `#FF8F8C8C`, `#FFFF0000`, `#FF000000` | Any |
| Size | 22 sp | 8 to 96 |
| Weight | 400 | 100 to 900, in hundreds |
| Letter spacing | 0 em | -0.05 to 0.3 |
| Shadow | Off; `#FFFF0000`, blur 8, offset 0, 0 | Blur 0 to 24, offsets -12 to 12 |

- [ ] **Step 1:** Add the serialization plugin and library, JUnit as `testImplementation`, and `:app:testDebugUnitTest` before the build line in CI.
- [ ] **Step 2: Write the failing tests**

```kotlin
class ResolveTest {
    private val base = Style(Size.Fixed(22f), Tint.Text, 400, Shadow.Off)

    @Test fun `each property comes from the first layer that sets it`() {
        val app = Style(color = Tint.Custom(RED))
        val rule = Style(size = Size.Fixed(32f), color = Tint.Accent, weight = 700)
        assertEquals(Drawn(32f, Tint.Custom(RED), 700, Shadow.Off), resolve(listOf(app, rule, base)))
    }
    @Test fun `the earlier of two rules wins`() =
        assertEquals(500, resolve(listOf(Style(weight = 500), Style(weight = 700), base)).weight)
    @Test fun `with no layers the built-in values are used`() =
        assertEquals(Drawn(22f, Tint.Text, 400, Shadow.Off), resolve(emptyList()))
}

class JsonFormatTest {
    private val format = JsonFormat(Settings.serializer(), emptyList(), Settings::valid)

    @Test fun `what is written is read back`()            // Red Shell's text, colors and bars; assertEquals
    @Test fun `defaults are written out`() = assertTrue("\"hideStatus\"" in format.write(Settings()))
    @Test fun `an empty object gives the defaults`() = assertEquals(Settings(), format.read("{}"))
    @Test fun `unknown fields and unknown choices are ignored`() = assertEquals(
        Settings(), format.read("""{"version":9,"new":1,"look":{"text":{"font":"COMIC"}}}""")!!.copy(version = 1))
    @Test fun `values out of range are corrected`()       // 500 sp -> 96, weight 450 -> 500, spacing 9 -> 0.3
    @Test fun `broken text is reported, never thrown`() =
        listOf("", "{", "[]", "null", "\u0000\u0001").forEach { assertNull(format.read(it)) }
    @Test fun `old files are upgraded in order`()         // version 0 file, two upgrades each renaming a field
    @Test fun `color codes`() {
        assertEquals(0xFFFF0033.toInt(), parseHex("#FF0033")); assertEquals(0xFFFF0033.toInt(), parseHex("f03"))
        assertEquals(0x80FF0033.toInt(), parseHex("#80FF0033")); assertNull(parseHex("#GG0033")); assertNull(parseHex(""))
    }
}
```
The three tests without a body assert exactly what their comment says.

- [ ] **Step 3:** Run `./gradlew :app:testDebugUnitTest`. Expected: it fails to compile, because the types do not exist.
- [ ] **Step 4:** Implement. JSON options: ignore unknown keys, turn unknown choices into defaults, write defaults, indent. `upgrades[n]` turns version `n` into `n + 1`; a version newer than ours is read as far as possible.
- [ ] **Step 5:** Run the tests again. Expected: all pass. `grep -rn "import android" app/src/main/java/io/github/zemalay/mrrobot/{model,rules}` finds nothing.

### Task 2: Files and launch counting

**Files:** Create `data/JsonFile.kt`, `data/UsageLog.kt`, `rules/Usage.kt`. Modify `MrRobotApp.kt`, `ui/HomeActivity.kt`.

**Interfaces - Produces:**
```kotlin
class JsonFile<T : Any>(file: File, format: JsonFormat<T>, default: T, scope: CoroutineScope) {
    val state: StateFlow<T?>                             // null until read
    fun edit(change: (T) -> T)                           // state changes at once, the file later
    fun flush()                                          // write now, off the main thread
}
@Serializable data class Usage(val score: Double, val lastLaunch: Long, val launches: Int)
@Serializable data class UsageLog(
    val version: Int = 1, val trackingSince: Long = 0, val apps: Map<String, Usage> = emptyMap(),
)
fun Usage?.launched(now: Long, halfLifeDays: Int = 10): Usage
fun UsageLog.launched(key: String, now: Long): UsageLog
// MrRobotApp: val settings: JsonFile<Settings>; val usage: JsonFile<UsageLog>
// Entry.kt: fun EntryKey.encode(): String               "app|<user>|<component>", "shortcut|<user>|<pkg>|<id>"
```

- [ ] **Step 1:** `JsonFile` uses `AtomicFile` in `noBackupFilesDir` (`settings.json`, `usage.json`), the pattern `SavedNames` already uses. It writes 500 ms after the last edit, one write at a time. An edit made before reading finishes is applied after it. A write error is logged and the value stays in memory.
- [ ] **Step 2:** If the text is unreadable, copy the file to `<name>.bad`, replacing an older copy, and start with defaults. If the file cannot be opened although it exists, use defaults and leave it alone. Catch every exception: this runs at startup of the home app.
- [ ] **Step 3:** `launched`: `score * 2^(-days / halfLife) + 1`, days never below zero, `lastLaunch` the later of the two times, `launches + 1`. `trackingSince` is set at the first launch recorded.
- [ ] **Step 4:** In `HomeActivity.open`, record the launch only when the result is `OPENED`. Call `flush()` on both files in `onStop`.
- [ ] **Step 5:** Check with the debug build: open an app three times and once from a second profile, then
  `adb shell run-as io.github.zemalay.mrrobot.debug cat no_backup/usage.json`. Expected: two entries, `launches` 3 and 1, `trackingSince` set, and nothing recorded for an app that failed to open.
- [ ] **Step 6:** Check Review Focus 4 by editing a setting from a temporary call, then `adb shell am force-stop` two seconds later. Remove the call. Write random bytes, an empty file and `{"look":5}` into each file in turn: the launcher starts every time, the other file is unchanged, a `.bad` copy exists.

### Task 3: The page follows the settings

**Files:** Create `ui/Fonts.kt`, `res/font/jetbrains_mono.ttf`, `res/font/vt323.ttf`, `app/src/main/assets/licenses/` with both `OFL.txt` files. Modify `HomeScreen.kt`, `HomeActivity.kt`, `MrRobotApp.kt`, `README.md`. Delete `Palette.kt`.

**Interfaces - Produces:**
```kotlin
class LoadedFont(val family: FontFamily, val weights: List<Int>)
class Fonts(context: Context) {
    suspend fun load(text: TextLook): LoadedFont         // the phone's font if anything fails
    suspend fun import(uri: Uri): FontFile?              // null: not a usable font
}
@Composable fun HomeScreen(entries: List<Entry>?, look: Look, font: LoadedFont, /* the rest as today */)
```

- [ ] **Step 1:** **Ask Geovannio**, then download from `github.com/google/fonts`: `ofl/jetbrainsmono/JetBrainsMono[wght].ttf` (187,208 bytes), `ofl/vt323/VT323-Regular.ttf` (153,116 bytes) and both `OFL.txt`. Credit them in the README.
- [ ] **Step 2:** `Fonts`. Imported files are kept as `noBackupFilesDir/fonts/<id>`, at most 10 MB, tested with `Typeface.Builder(file).build()` before they are accepted. Older imports are deleted only after the new one is saved in settings.

| Font | Weights offered |
|---|---|
| Phone's font, imported file | 400, 700 |
| JetBrains Mono | 100 to 800, through its weight axis |
| VT323 | 400 |

A stored weight the font does not have is drawn with the nearest one, and kept, so switching fonts back restores it.
- [ ] **Step 3:** Nothing is drawn until apps, settings and font are ready, read in parallel. `ReportDrawnWhen` waits for all three.
- [ ] **Step 4:** `HomeScreen` builds its text style from `resolve(listOf(look.base))`, letter spacing in em, and the shadow. Letter case uses the phone's language. With `UPPER`, TalkBack still gets the original name. "Set as home app" uses the accent color.
- [ ] **Step 5:** Replace `safeDrawing` with system bars plus display cutout. `safeDrawing` includes the keyboard and would move the page.
- [ ] **Step 6:** Background: the color's opacity decides. At 100% the window is as today. Below that, add `FLAG_SHOW_WALLPAPER` and a transparent window background, and draw the color on top. Bar icons are dark when the background is light and at least 50% opaque, otherwise white.
- [ ] **Step 7:** Bars: hide each with `WindowInsetsControllerCompat`, shown briefly by a swipe. Apply again in `onStart` and when the window regains focus.
- [ ] **Step 8:** Check on the phone, editing `settings.json` through `run-as` while the app is stopped:
  - Default settings: a screenshot matches 0.1.0, compared pixel by pixel outside the status bar. A difference in the font means `PHONE` must be handled before going on.
  - Red Shell's values: lowercase, Medium, white, both bars hidden, first name below the camera.
  - Background at 100, 60 and 0% over a light and a dark wallpaper.
  - Review Focus 5, returning from five different apps, with gestures and with three buttons. **Ask before switching the navigation mode.**

### Task 4: Settings panel, text and bars

**Files:** Create `ui/Layers.kt`, `ui/settings/SettingsList.kt`, `ui/settings/Panel.kt`, `ui/settings/Controls.kt`. Modify `HomeActivity.kt`, `HomeScreen.kt`, `strings.xml`.

**Interfaces - Produces:**
```kotlin
sealed interface Layer { None; NameActions(key: EntryKey); Settings(section: Section?, setting: SettingId?) }
class Layers : ViewModel() { var top: Layer; fun back(): Boolean; fun close() }

enum class Section { TEXT, COLORS, BARS }
class Prop<T>(val get: (Look) -> T, val set: (Look, T) -> Look)   // changed = get(look) != get(Look())
class Setting(val id: SettingId, val section: Section, val title: Int, val about: Int?,
              val shown: (Look, LoadedFont) -> Boolean, val control: Control)
sealed interface Control { Toggle; Choice<T>; Slider; ColorValue; Action }   // the first four hold a Prop
val allSettings: List<Setting>
```

```
 >_ settings                              >_ text                          [reset]
 [ search            ]                    font      (x) phone's font  ( ) JetBrains Mono
 text     phone's font, 22sp                        ( ) VT323  ( ) from a file...
 colors   #8F8C8C, accent #FF0000         size      ----o------  22 sp
 bars     both shown                      weight    (x) regular  ( ) bold
 reset everything                         spacing   --o--------  0.00 em
                                          case      (x) Original ( ) lower ( ) UPPER
                                          shadow    [ ] on
```

- [ ] **Step 1:** Long press on a name opens a two-line panel: "app info" and "launcher settings". Long press on empty space opens settings directly. App info is one tap further away than today, but settings can then be reached on a full page, with TalkBack, and when no name can be seen. Phase 3 turns this panel into the app menu.
- [ ] **Step 2:** The panel covers the lower 55% of the screen, black, with the phone's font, whatever the page looks like. The page above still scrolls; a tap on it closes the panel and opens nothing. Back goes up one level, Home closes everything, and rotation keeps the panel open.
- [ ] **Step 3:** Draw controls with Compose foundation, each at least 48 dp high with the right accessibility role. Sliders can be dragged, tapped, changed by TalkBack, or typed through their number. Typed values outside the range are corrected when the field loses focus.
- [ ] **Step 4:** Every change goes through `settings.edit`, so the page follows the finger. "reset" appears beside a changed value and on a section with changes. "Reset everything" asks once more in place, and leaves usage alone.
- [ ] **Step 5:** Show shadow color, blur and offsets only with shadow on, and weight only if the font has more than one.
- [ ] **Step 6:** Search filters by title and description, ignoring case and accents. With no result it says "nothing found".
- [ ] **Step 7:** Check on the phone: every text and bar setting, Review Focus 2, both resets, restart, largest text size, rotation in each level, and one pass with TalkBack. **Ask before turning TalkBack on.**

### Task 5: Colors and imported fonts

**Files:** Create `ui/settings/ColorPicker.kt`. Modify `SettingsList.kt`, `HomeActivity.kt`.

- [ ] **Step 1:** The picker shows 12 swatches, a square for shade, a bar for hue, a slider for opacity and a HEX field. All follow each other. An invalid code is marked and changes nothing. Hue is kept while the color is grey, so the square does not jump back to red.
- [ ] **Step 2:** Use it for text, accent, background and shadow. Background opacity reads "wallpaper shows through" below 100%, and an action then opens Android's wallpaper picker.
- [ ] **Step 3:** Warn "hard to read" when text against background has a contrast under 3:1, both opaque enough to judge (background at least 50%). It warns only; it never blocks.
- [ ] **Step 4:** "From a file" opens Android's file picker, which needs no permission. A file that fails shows "Can't use this font" and changes nothing. The picked name appears in the list.
- [ ] **Step 5:** Check Review Focus 1 with black text on black, and Review Focus 3 with a text file named `.ttf`, a font cut in half, an 11 MB file, and an accepted font deleted through `run-as`. Drag every color slider over a page of real names and look for stutter and for a flash when opacity leaves 100%.

### Task 6: Measure, review, install

- [ ] **Step 1:** Let measured builds take a look as JSON from the start intent, only when `PAD_ENTRIES > 0`, so the code is removed from the release build. Add `coldStartRedShell` beside `coldStart`, with JetBrains Mono, lowercase and hidden bars.
- [ ] **Step 2:** Regenerate the startup profile. Run both cold starts and `scripts/check-apk.sh`. **Ask before switching the home app** for `returnAndScroll`.
- [ ] **Step 3:** If cold start is over 500 ms, time the files, the font and the first draw separately before changing anything. If a limit is still missed, stop and bring the numbers.
- [ ] **Step 4:** Run unit tests, lint and all builds. One fresh reviewer reads the branch against the spec and this plan. Fix what matters and repeat the checks it touches.
- [ ] **Step 5:** Version 0.2.0, code 2. Update the README and mark the decisions below in the spec.
- [ ] **Step 6:** Ask, then update 0.1.0 with the same key. Expected: it updates in place, stays the home app if it was, and looks the same. Then ask about the commit and pull request.

## Acceptance

From the spec's phase 1, with the task that proves each:

- [ ] After updating from 0.1.0 the page looks identical until something is changed (3, 6)
- [ ] Every appearance row of Red Shell can be set without code and survives a restart (4, 5)
- [ ] A change shows at once without reloading the app list (4)
- [ ] Damaged settings leave usage untouched, and the other way round (2)
- [ ] A broken font file leaves the current font in place (5)
- [ ] With both bars hidden no name sits under the camera, and the page does not jump on return (3)

## Where this plan differs from the spec

| Spec | Here | Why |
|---|---|---|
| DataStore | `AtomicFile` with JSON | The app holds each value in memory and is its only writer, so DataStore would add a library for what `SavedNames` already does. Same files, same safety |
| `HomeState` in phase 1 | Phase 4 | Holding changes back already works in `AppRepository`. It has to move only when usage starts changing the page |
| Cleanup after 30 days in phase 1 | Phase 3 | Nothing is deleted before then, so nothing is lost |
| Imported variable fonts keep all weights | Regular and bold | Needs a parser for font files; add it if missed |
| Opacity as its own style property | Part of each color | Rules get their own opacity in phase 5 |
| Long press opens app info until phase 3 | Two-line panel | See Task 4, step 1 |
