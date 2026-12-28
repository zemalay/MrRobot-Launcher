# MrRobot Launcher Phase 2: Rules and Usage Implementation Plan

> **Replaced on 2026-12-28, never built.** See the [approved preferences proposal](../specs/2026-12-28-advanced-preferences-analysis.md). Kept because later phases reuse its details on usage, storage cleanup and the app menu.

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The page learns from use: the 30% most used names are larger and red, and every name and the page itself can be adjusted from a menu and a settings screen.

**Architecture:** A pure Kotlin `rules` package turns apps, usage and settings into a `Page`. A `data` package keeps settings and usage in two DataStore files. A new `HomeState` joins them and takes over from `AppRepository` the job of holding changes back while home is visible. The menu and settings are layers drawn by the one activity.

**Tech Stack:** Phase 1's, plus DataStore 1.3.0 and kotlinx.serialization 1.13.0 with its 2.5.0 compiler plugin.

**Spec:** `docs/superpowers/specs/2026-12-27-mrrobot-launcher-design.md`

## Global Constraints

- All phase 1 constraints still apply: minSdk 26, no `INTERNET` or `QUERY_ALL_PACKAGES`, no Material, Hilt, Room or navigation library, English only, no automated tests.
- Budgets still apply: APK at most 5 MB, cold start median at most 500 ms, P95 `frameOverrunMs` at most 0.
- `rules` and `model` import nothing from Android.
- Startup must survive any content in the data files.
- Branch `phase-2-rules-usage`, cut from `phase-1-foundation`; its pull request waits until phase 1 is merged. Auto-fix is active on phase 1: never put phase 2 work on that branch.
- Commit only when Geovannio asks. No AI attribution.
- MrRobot may now be the daily home app. Test with the `.debug` build, install with `--user 0`, and ask before changing the default home or updating the release build.

## Review Focus

Checked by hand in the task named.

1. Tapping an app, then returning: the page changes only while away, with no visible jump on return (Task 3).
2. Cold start: the first page drawn already has the learned look. It never shows plain names first and then re-wraps (Task 3).
3. A damaged settings or usage file: the app starts with defaults for that file only and keeps the bad copy (Task 2).
4. The phone's clock moves backwards or far forwards: scores never grow by themselves, and nothing crashes (Task 1).
5. Hiding, renaming to blank, giving a name the same color as the background, or picking an unreadable font: always reversible from settings (Tasks 4 and 5).

## Files

| File | Job |
|---|---|
| `model/Entry.kt` | `Entry` and `EntryKey`, moved from `apps`; `LaunchResult` stays in `apps` |
| `rules/Usage.kt` | Score and fading |
| `rules/Rules.kt` | Selectors, effects, presets |
| `rules/Layout.kt` | The function that builds the page |
| `data/Settings.kt`, `data/UsageLog.kt` | What is stored |
| `data/Stores.kt` | The two DataStore files, damage handling |
| `data/Cleanup.kt` | The 30-day rule and renamed launch screens |
| `ui/HomeState.kt` | Joins everything, decides when the page changes |
| `ui/Fonts.kt` | Bundled fonts, the picked font file, fallback |
| `ui/AppMenu.kt`, `ui/SettingsScreen.kt`, `ui/TextControls.kt` | New layers and their controls |
| `apps/AppRepository.kt`, `ui/HomeActivity.kt`, `ui/HomeScreen.kt`, `ui/Palette.kt`, `MrRobotApp.kt` | Changed |

---

### Task 1: Rules engine

**Files:** Create `model/Entry.kt`, `rules/Usage.kt`, `rules/Rules.kt`, `rules/Layout.kt`.

**Interfaces - Produces:**
```kotlin
@Serializable data class Usage(val score: Double, val lastLaunch: Long)      // epoch ms
fun Usage?.launched(now: Long, halfLifeDays: Int?): Usage                    // null = fading off
fun Usage?.scoreAt(now: Long, halfLifeDays: Int?): Double

sealed interface Selector { All; TopPercent(percent: Int); NeverOpened; InstalledWithin(days: Int) }
sealed interface Tint { Text; Accent; Blend(fraction: Float); Custom(argb: Int) }
sealed interface Effect { Size(scale: Float); Color(tint: Tint); BlendByRank; First; Align(side: Side); Hide }
data class Rule(val on: Selector, val effects: List<Effect>)
enum class Side { START, CENTER, END }
enum class SortBy { NAME, USAGE, LAST_OPENED, INSTALLED }
enum class Preset(val rules: List<Rule>) { LARGER, FIRST, SAME, RIGHT, COLOR }

@Serializable data class Look(val scale: Float, val tint: Tint, val first: Boolean)
@Serializable data class Override(
    val name: String? = null, val color: Int? = null, val scale: Float? = null,
    val hidden: Boolean = false, val frozen: Look? = null,
)
data class Placed(val entry: Entry, val name: String, val look: Look)
data class Page(val names: List<Placed>, val side: Side)

fun layout(
    entries: List<Entry>, usage: Map<EntryKey, Usage>, overrides: Map<EntryKey, Override>,
    rules: List<Rule>, sort: SortBy, reversed: Boolean, halfLifeDays: Int?, now: Long,
): Page
```
`Selector`, `Tint`, `Effect` and `Rule` are also `@Serializable`, because phase 5 stores custom rules. `Effect.Shadow` arrives with phase 4.

- [ ] **Step 1:** Score: `score * 2^(-elapsed / halfLife) + 1` on launch, with elapsed time never below zero. If the clock moved back, `lastLaunch` keeps the later of the two times.
- [ ] **Step 2:** Presets:

| Preset | Rules |
|---|---|
| `LARGER` (default) | Top 30%: size 1.5, accent color |
| `FIRST` | Top 30%: size 1.5, accent color, first |
| `SAME` | None |
| `RIGHT` | All: align end |
| `COLOR` | Top 100%: blend by rank, from accent for the most used to text color for the least |

- [ ] **Step 3:** `layout`, in this order: drop hand-hidden entries; count entries with a score of at least 0.1 and take the percentage of those, rounded up, ties by name; apply rules top to bottom, later ones winning per effect; replace the look of frozen entries; apply manual color and size; drop rule-hidden entries; sort; lift `first` entries. Names sort with the collator from phase 1, using the renamed name. Entries never opened come last in both usage sorts.
- [ ] **Step 4:** Move `Entry` and `EntryKey` to `model` and fix imports. Add `EntryKey.encode(): String` and `EntryKey.decode(text: String): EntryKey?`, in the form `app|<user>|<component>` and `shortcut|<user>|<package>|<id>`. Unreadable text gives null.
- [ ] **Step 5:** Run `./gradlew :app:assembleDebug`. Expected: `BUILD SUCCESSFUL`, and `grep -rn "import android" app/src/main/java/io/github/zemalay/mrrobot/{rules,model}` finds nothing. Behavior is checked in Task 3, by writing known usage files on the phone.

### Task 2: Storage

**Files:** Create `data/Settings.kt`, `data/UsageLog.kt`, `data/Stores.kt`, `data/Cleanup.kt`; modify `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts`.

**Interfaces - Produces:**
```kotlin
enum class ThemeChoice { BLACK, LIGHT, WALLPAPER }
enum class FontChoice { PHONE, JETBRAINS_MONO, VT323, FILE }
@Serializable data class Settings(
    val version: Int = 1, val preset: Preset = Preset.LARGER,
    val sort: SortBy = SortBy.NAME, val reversed: Boolean = false,
    val halfLifeDays: Int? = 10, val textSize: Int = 22, val theme: ThemeChoice = ThemeChoice.BLACK,
    val font: FontChoice = FontChoice.PHONE, val fontFileName: String? = null,   // name shown in settings
    val overrides: Map<String, Override> = emptyMap(),        // keyed by EntryKey.encode()
)
@Serializable data class UsageLog(
    val version: Int = 1, val apps: Map<String, Usage> = emptyMap(),
    val missingSince: Map<String, Long> = emptyMap(),
)
class Stores(context: Context, scope: CoroutineScope) {
    val settings: StateFlow<Settings?>                        // null until read
    val usage: StateFlow<UsageLog?>
    suspend fun editSettings(change: (Settings) -> Settings)
    suspend fun editUsage(change: (UsageLog) -> UsageLog)
}
suspend fun Stores.cleanUp(installed: Set<EntryKey>, now: Long)
```

- [ ] **Step 1:** Store both as readable JSON in `noBackupFilesDir`, as `settings.json` and `usage.json`. The reader ignores unknown fields and writes defaults. Values outside their valid range are corrected on read: text size 14 to 40, half-life 1 to 365, scale 0.5 to 4, and scores that are not finite or below zero become zero.
- [ ] **Step 2:** On unreadable content, copy the file to `<name>.bad`, replacing any older copy, and continue with defaults. On a read error, use defaults in memory. On a write error, log it and keep running.
- [ ] **Step 3:** `cleanUp` runs after each confirmed load from `AppRepository`, never after saved names. In order:
  - If a package and user have exactly one stored key that is not installed and exactly one installed key without data, move the data to the new key.
  - Record when a stored key was first missing; clear that when it is back.
  - Delete data for keys missing for more than 30 days.
- [ ] **Step 4:** On the phone, use `run-as` on the debug build to write random bytes, an empty file and valid JSON with wrong values into each file, one at a time, then start the app. Expected: it starts every time, the other file is untouched, and a `.bad` copy exists for unreadable content.

### Task 3: A page that learns

**Files:** Create `ui/HomeState.kt`; modify `AppRepository.kt`, `HomeActivity.kt`, `HomeScreen.kt`, `Palette.kt`, `MrRobotApp.kt`, `HomeBenchmark.kt`.

**Interfaces - Produces:**
```kotlin
// AppRepository now publishes everything at once; `confirmed` is false for saved names
data class Installed(val entries: List<Entry>, val confirmed: Boolean)
val installed: StateFlow<Installed?>

class HomeState(apps: AppRepository, stores: Stores, scope: CoroutineScope) {
    val page: StateFlow<Page?>                                // null until apps, settings and usage are read
    val hidden: StateFlow<List<Entry>>
    val frozen: StateFlow<List<Entry>>
    fun setHomeVisible(visible: Boolean)
    fun opened(key: EntryKey)
    fun edit(change: (Settings) -> Settings)                  // shows at once
}
```

- [ ] **Step 1:** Move `setHomeVisible`, the pending list and the "missed apps" rule out of `AppRepository` into `HomeState`. While home is visible:

| Change | Page |
|---|---|
| App removed | Its name disappears at once |
| App missing from saved names, first confirmed load only | Added at the end |
| Other app changes, and usage | Wait until home is left |
| A change made in the menu or settings | Shown at once, for everything |

- [ ] **Step 2:** `opened` runs only when `launch` returns `OPENED`. It uses an application-wide scope, so a launch is still recorded when the activity stops.
- [ ] **Step 3:** Read settings, usage and saved names in parallel at process start, and draw nothing until all three are in, along with the chosen font: a font that arrives late would re-wrap the page. `ReportDrawnWhen` waits for `page`.
- [ ] **Step 4:** In `HomeActivity`, collect the page with `collectAsState()` rather than the lifecycle version, so the new page is ready before the first frame on return.
- [ ] **Step 5:** `HomeScreen` takes a `Page`. Font size is `textSize * scale`, names on a line are centered vertically, and `side` sets the alignment. Colors come from the palette, and `Blend` mixes accent and text color.
- [ ] **Step 6:** Palettes, chosen by `ThemeChoice`. Status and navigation icons follow the background.

| Theme | Background | Text | Accent |
|---|---|---|---|
| Black | `#000000` | `#8F8C8C` | `#FF0000` |
| Light | `#FFFFFF` | `#5A5A5A` | `#D00000` |
| Wallpaper | None, wallpaper shows | `#FFFFFF` | `#FF0000` |

- [ ] **Step 7:** When `PAD_ENTRIES` is above 0, treat every third entry as used, in memory only, so the benchmarks draw a realistic mixed page.
- [ ] **Step 8:** Check on the phone with a known `usage.json`: ten apps in use must give exactly three larger red names; an app with a score below 0.1 must not count; half-life off must keep old scores. Then check Review Focus 1, 2 and 4. For 4, write future and past `lastLaunch` values rather than changing the phone's clock.

### Task 4: App menu

**Files:** Create `ui/AppMenu.kt`, `ui/TextControls.kt`; modify `AppRepository.kt`, `HomeActivity.kt`, `AndroidManifest.xml`.

**Interfaces - Produces:** `AppRepository.uninstallIntent(entry: Entry): Intent?`, null for system apps. Text controls `Toggle`, `Choice`, `Stepper`, `Action` and `TextEntry`, shared with settings, each at least 48 dp high with the matching accessibility role.

```
 >_ WhatsApp²
 rename
 color     [text] [red] [green] [amber] ... [#______]
 size      [-] 1.5 [+]
 [ ] hide
 [ ] freeze
 reset
 app info
 uninstall
 launcher settings
```

- [ ] **Step 1:** Long press opens the menu as a panel at the bottom of the screen, above the keyboard and system bars. Tapping outside, Back or Home closes it.
- [ ] **Step 2:** Rename is one line, trimmed, at most 60 characters. Blank restores the original name.
- [ ] **Step 3:** Color offers 12 fixed swatches and a hex field; "text" removes the manual color. Size goes from 0.5 to 4 in steps of 0.25.
- [ ] **Step 4:** Freeze stores the name's current `Look`; turning it off removes it. Reset clears the whole override and leaves usage alone.
- [ ] **Step 5:** Hide closes the menu and shows a toast that says where to bring the app back: "Hidden. Settings > hidden apps".
- [ ] **Step 6:** Uninstall uses Android's own confirmation, for the right profile, and needs `REQUEST_DELETE_PACKAGES`. It is left out for system apps.
- [ ] **Step 7:** Check every item on the phone, on a main app and on `WhatsApp²`. For uninstall, use only the `.bench` build.

### Task 5: Settings

**Files:** Create `ui/SettingsScreen.kt`, `ui/Fonts.kt`, `res/font/jetbrains_mono.ttf`, `res/font/vt323.ttf`; modify `Palette.kt`, `HomeActivity.kt`, `HomeScreen.kt`, `README.md`.

**Interfaces - Produces:**
```kotlin
class Fonts(context: Context) {
    suspend fun load(choice: FontChoice): FontFamily          // the phone's font if anything fails
    suspend fun import(uri: Uri): String?                     // file name, or null if it is not a usable font
}
```

```
 >_ settings
 look      (x) 30% larger  ( ) 30% first  ( ) all the same
           ( ) all right   ( ) usage by color
 sort      (x) name  ( ) usage  ( ) last opened  ( ) installed
 [ ] reversed
 usage fades by half in   ( ) 5  (x) 10  ( ) 30 days  ( ) never
 text size [-] 22 [+]
 theme     (x) black  ( ) light  ( ) wallpaper
 font      (x) phone's font  ( ) JetBrains Mono  ( ) VT323
           ( ) from a file...
 hidden apps (3)
 frozen apps (1)
 forget usage
 reset everything
```

- [ ] **Step 1:** Long press on empty space opens settings; so does "launcher settings" in every app menu, which also makes it reachable with TalkBack. Back goes up one level, Home closes everything.
- [ ] **Step 2:** Changes apply at once and are saved. Settings always uses the black palette, so it stays readable whatever the page looks like.
- [ ] **Step 3:** Hidden and frozen lists show names with an action to bring each back. Hidden apps can also be opened from there until the prompt arrives in phase 3.
- [ ] **Step 4:** "Forget usage" and "reset everything" ask once more in place before acting. Reset clears settings and overrides, not usage.
- [ ] **Step 5:** Fonts. `PHONE` is `FontFamily.Default`, and replaces phase 1's `FontFamily.Monospace`. Android's own monospace is not offered, because Samsung replaces it with the phone's font. The two bundled fonts come from the `google/fonts` repository under the Open Font License; ask before downloading them, and add their license texts and a README credit.
- [ ] **Step 6:** "From a file" opens Android's file picker, which needs no permission. Accept `.ttf` and `.otf` up to 10 MB, copy the file to `noBackupFilesDir/font`, and switch only after it has loaded. A file that does not load keeps the current font and shows "Can't use this font". Picking again replaces the copy.
- [ ] **Step 7:** The font applies to the names on the page. Settings and the app menu always use the phone's font, and each font option is written in its own font. Letters a font lacks fall back to the phone's font.
- [ ] **Step 8:** On the phone, first confirm that `PHONE` looks the same as version 0.1.0. Then try each font, a renamed text file, a deleted copy, and a restart with a picked font.
- [ ] **Step 9:** Check every setting, Review Focus 5, largest font size, and rotation with settings open. An open layer must survive rotation.

### Task 6: Budgets, review and update

- [ ] **Step 1:** Regenerate the startup profile, run `coldStart`, and run `scripts/check-apk.sh`. Ask before switching the home app for `returnAndScroll`.
- [ ] **Step 2:** Run `coldStart` with a bundled font as well. If cold start misses, first look at how long reading the two files and the font takes. If scrolling misses, replace `FlowRow` with a custom `Layout`. If a budget is still missed, stop and bring the numbers.
- [ ] **Step 3:** One fresh reviewer reads the whole branch against the spec and this plan. Fix what matters.
- [ ] **Step 4:** Set version 0.2.0, code 2. Update the README numbers. Mark decisions below in the spec.
- [ ] **Step 5:** Ask, then install over 0.1.0 with the same key. Expected: it updates in place and stays the home app if it was. Then ask about the commit and pull request.

## Decisions this plan adds to the spec

- "Larger" means 1.5 times the base size of 22 sp.
- Only apps opened from MrRobot count as used, as with ap15. Opening one from a notification does not.
- Font selection moves here from phase 4, at Geovannio's request. The phone's font stays the default.
- Shadow and hiding system bars stay in phase 4; the rule editor and app shortcuts stay in phase 5.
- Settings are also reachable from every app menu.
