# Backup and Full Looks Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Settings get a "looks & backup" section that saves everything to one ZIP, restores it with one undo, and has presets that can hold a whole look.

**Architecture:** `data/Backup.kt` writes, checks and matches backups with streams, files and values only, so it runs in unit tests. `ui/Backups.kt`, owned by `MrRobotApp`, connects it to Android's file dialogs, the two stored files and the fonts. Full looks are an optional part of `TextPreset`; the draft learns to hold colors and bars, so that a look is tried and applied as a whole.

**Tech Stack:** What the app has: Kotlin, Compose foundation, activity 1.13.1 (`CreateDocument`, `OpenDocument`), kotlinx.serialization, `java.util.zip`. No new library.

**Spec:** `docs/superpowers/specs/2026-12-31-looks-and-backup-design.md`

## Global Constraints

- Two releases. Tasks 1 to 4: branch `backup-1` from `master`, version 0.16.0 (code 20). Tasks 5 to 7: branch `looks-1`, version 0.17.0 (code 21), once 0.16.0 is merged.
- Commit, installation and push only when Geovannio asks. No AI attribution in commits or pull requests. The tasks therefore have no commit step.
- **Never try a restore on Geovannio's installed launcher.** Checks use the `.debug` build, installed with `--user 0`, which has settings of its own.
- Unit tests only for reading and refusing backups, matching profiles, and presets with drafts. Everything else is checked by hand on the phone.
- minSdk 26. No new permission. `model`, `rules`, `data/Settings.kt` and `data/Backup.kt` import nothing from Android.
- Limits: 5 MB for each JSON file, 10 MB for each font, 1 GB in all, counted while unpacking. Undo is kept for 7 days.
- Release APK at most 5,767,168 bytes, cold start median at most 500 ms, 95% of frames on time.
- Text in English and lower case, like the other settings.
- After updating, the page and all presets are as before.

## Review Focus

Each is checked in the task named.

1. A backup that was unpacked and zipped again, so its parts are in another order and there are extra files: it opens; the extra files are ignored (Task 1).
2. Saving over an older, larger file: no rest of the old file stays at the end (Task 3).
3. A new install that never counted an opening and has no imported font: saving and restoring work (Task 1).
4. The phone is turned while the restore screen is open, or while a backup is being read: the screen stays, nothing is read twice (Task 4).
5. The user edits text, then opens "restore backup": the draft is gone after restoring, but still there after "cancel" (Task 4).

## Files

| File | Job |
|---|---|
| `data/Backup.kt` (new) | File format, writing, checking, matching profiles |
| `ui/Backups.kt` (new) | Saves, opens, restores and undoes with Android's files |
| `ui/settings/RestoreScreen.kt` (new) | What is in a backup, and the choice |
| `rules/Draft.kt` (new, Task 6) | `Draft` and its functions, moved out of `ui/Layers.kt` so that they can be tested |
| `fonts/ImportedFonts.kt` | Renaming stored files, adopting one font |
| `ui/Fonts.kt` | Checks and takes over a font file that is already on the phone |
| `apps/AppRepository.kt` | `profiles()` |
| `data/Settings.kt` | `backedUp`; Task 5: `PresetPage`, `TextPreset.page` |
| `rules/TextPresets.kt` | Task 5: Red Shell, full; whole looks |
| `ui/settings/SettingsList.kt`, `Panel.kt`, `PresetList.kt`, `ui/Layers.kt`, `ui/HomeActivity.kt`, `MrRobotApp.kt`, `strings.xml` | Section, rows, wiring, texts |

Paths without a folder are below `app/src/main/java/io/github/zemalay/mrrobot/`, tests below `app/src/test/java/io/github/zemalay/mrrobot/`.

**Different from the design:** `ui/Wallpaper.kt` needs no change. `HomeActivity` already sees both ways in which the wallpaper is switched on (Task 6, Step 5).

---

## Release 0.16.0: backup

### Task 1: The backup file

**Files:**
- Create: `data/Backup.kt`; Test: `data/BackupTest.kt`
- Modify: `data/Settings.kt:19-29`

**Interfaces:**
- Consumes: `settingsFormat`, `usageFormat`, `ImportedFont.stored`
- Produces, in `data/Backup.kt`:

```kotlin
@Serializable
data class Manifest(
    val app: String = "", val format: Int = 0, val versionCode: Int = 0, val versionName: String = "",
    val made: Long = 0, val mainProfile: Long = 0, val otherProfiles: List<Long> = emptyList(),
    val settings: String = "", val usage: String = "", // SHA-256
    val fonts: Map<String, String> = emptyMap(), // id to SHA-256, for fonts from before 0.4.0
)

/** Android's numbers of the profiles on a phone. */
data class Profiles(val main: Long, val others: Set<Long>)

enum class Flaw { FOREIGN, DAMAGED, NEWER, TOO_LARGE }
class BadBackup(val flaw: Flaw) : Exception()

class BackupLimits(val json: Long = 5L shl 20, val font: Long = 10L shl 20, val all: Long = 1L shl 30)

/** [fonts]: the files that are whole, by their id in [settings]. */
class Backup(val manifest: Manifest, val settings: Settings, val usage: UsageLog, val fonts: Map<String, File>)

/** Returns the names of fonts whose file is gone. [version] is code and name. */
fun writeBackup(
    to: OutputStream, settings: Settings, usage: UsageLog, version: Pair<Int, String>,
    now: Long, profiles: Profiles, font: (id: String) -> InputStream?,
): List<String>

/** Unpacks fonts into [folder]. Throws [BadBackup]. */
fun openBackup(file: File, folder: File, versionCode: Int, limits: BackupLimits = BackupLimits()): Backup
```

- `Settings` gets `val backedUp: Long = 0, // when the last backup was made, in milliseconds since 1970`

- [ ] **Step 1: Write the failing tests** in `BackupTest`. Fixture: settings with a look that differs from the default, one app style, two pins, one hidden, one name, one own preset, `picture = Picture(wallpaperId = 4)`, and an imported font with one file whose checksum is the real SHA-256 of 2,000 random bytes; usage with two apps. `save()` writes it to a temporary file with version `20 to "0.16.0"`.

```kotlin
@Test fun `everything comes back except the wallpaper picture`() {
    val read = openBackup(save(), folder, 20)
    assertEquals(settings.copy(picture = null), read.settings)
    assertEquals(usage, read.usage)
    assertArrayEquals(fontBytes, read.fonts.getValue(FONT_ID).readBytes())
}
@Test fun `a new install can be saved and read`()          // Settings(), UsageLog(), no fonts
@Test fun `files that are not a backup are foreign`()      // text; empty file; cut in half; ZIP without backup.json; backup.json {"app":"x"}; {}
@Test fun `a changed byte in settings or usage is damage`() // rebuilt ZIP with one digit changed; also with either file missing
@Test fun `a newer app or format is refused`()             // opened with versionCode 19; format 2: both NEWER
@Test fun `too much is refused while unpacking`()          // limits json = 100: TOO_LARGE; limits all = 1000: TOO_LARGE
@Test fun `a bad font is left out and the rest is read`()  // bytes changed; missing; over limits.font: fonts is empty, settings equal
@Test fun `a missing font file is named when saving`()     // font = { null } returns listOf("Plex")
@Test fun `order and extra files do not matter`()          // parts reversed, plus "__MACOSX/x" and "../evil"; nothing is written outside folder
@Test fun `settings of an older version are upgraded`()    // settings.json with "version":1 and look.text, matching checksum
```

- [ ] **Step 2:** Run `./gradlew :app:testDebugUnitTest --tests '*BackupTest'`. Expected: it does not compile, "Unresolved reference: openBackup".
- [ ] **Step 3: Add `backedUp` and implement `Backup.kt`.**
  - Names in the ZIP: `backup.json`, `settings.json`, `usage.json`, `fonts/<id>`. The ID in the code is `io.github.zemalay.mrrobot`, not the build's `applicationId`.
  - Read with `ZipFile`: it needs the end of the file, so one that is cut off fails at once. `ZipException` and every other `IOException` while reading means `FOREIGN` before the marker was read and `DAMAGED` after it.
  - Check in this order: marker and format, version code, checksums, `settingsFormat.read` and `usageFormat.read` (null is `DAMAGED`), fonts.
  - Only ask for entries by the names expected from the settings. The unpacked file is named by its place in the list, never after the entry.
  - An imported font with one bad file counts as bad as a whole: none of its files is in `fonts`.
- [ ] **Step 4:** Run the same command. Expected: BUILD SUCCESSFUL.

### Task 2: Matching profiles and putting it back

**Files:**
- Modify: `data/Backup.kt`, `fonts/ImportedFonts.kt`; Test: `data/BackupTest.kt`, `fonts/ImportedFontsTest.kt`

**Interfaces:**
- Consumes: `Backup`, `Profiles`, `Settings.withoutFont(id)`
- Produces:

```kotlin
// data/Backup.kt
/** With the keys of this phone. [leftOut]: apps of profiles that could not be matched. */
class Matched(val settings: Settings, val usage: UsageLog, val leftOut: Int)
fun Backup.matched(here: Profiles): Matched

/** What the restore screen says. [waiting]: apps with settings that are not among the installed ones. */
data class Contents(
    val ownLook: Int, val pinned: Int, val hidden: Int, val renamed: Int, val presets: Int, val fonts: Int, val waiting: Int,
)
fun Settings.contents(installed: Set<String>): Contents

/** All of [from]. The note about the wallpaper picture stays. */
fun Settings.restored(from: Settings, backedUp: Long): Settings
/** Only the look of [from], without sorting. [font] is what its font is called here. */
fun Settings.withLookOf(from: Settings, font: String?): Settings

// fonts/ImportedFonts.kt
/** [names]: old to new names of stored files. A font from before 0.4.0 is called like its file, so its id changes everywhere. */
fun Settings.withStored(names: Map<String, String>): Settings
/** The font with the same files, or [font] added under a free id. Also returns its style id. [sums]: checksums of a font's files. */
fun List<ImportedFont>.adopt(font: ImportedFont, sums: (ImportedFont) -> Set<String>): Pair<List<ImportedFont>, String>
```

- [ ] **Step 1: Write the failing tests.** Keys such as `app|0|a/b`, `app|95|a/b`.

```kotlin
@Test fun `the same phone keeps every key`()            // others [95], here {95, 10}: also app|77|… of a profile long gone; leftOut 0
@Test fun `the only other profile is matched`()         // others [95], here {10}: 95 becomes 10 in apps, hidden, pinned, names and usage
@Test fun `without a clear match keys are left out`()   // others [95], here {}: leftOut 1 for one app that is pinned, renamed and used; app|77|… is dropped but not counted
@Test fun `two against one is no clear match`()         // others [95, 96], here {10}
@Test fun `the main profile is matched by its role`()   // main 0, here main 11
@Test fun `pins keep their order`()
@Test fun `waiting counts each app once`()              // pinned and hidden, not installed: 1
@Test fun `restoring keeps the note about the wallpaper`()
@Test fun `only the look leaves the rest and the sorting`() // apps, hidden, pinned, names, presets, usage-sorted layout.sort and reversed equal before
@Test fun `a font that is already here is used`()       // same checksums, other id: list unchanged, that id
@Test fun `a font with a taken id gets a free one`()
@Test fun `renaming the file of an old font reaches everything that uses it`() // look, preset, app, favorites, fonts
```

- [ ] **Step 2:** Run `./gradlew :app:testDebugUnitTest --tests '*BackupTest' --tests '*ImportedFontsTest'`. Expected: it does not compile.
- [ ] **Step 3: Implement.** A key is split at the first two `|`. The rules are the four in the design, "Second copies and other profiles". Keys that cannot be read this way stay as they are.
- [ ] **Step 4:** Run the same command. Expected: BUILD SUCCESSFUL.

### Task 3: Files, fonts, restore and undo

**Files:**
- Create: `ui/Backups.kt`
- Modify: `ui/Fonts.kt:366-400`, `apps/AppRepository.kt:191`, `MrRobotApp.kt:44-62`, `strings.xml`

**Interfaces:**
- Consumes: everything from Tasks 1 and 2
- Produces:

```kotlin
// apps/AppRepository.kt
fun profiles(): Profiles // all of launcherApps.profiles, paused ones too

// ui/Fonts.kt
/** Throws [Refusal] if the app could not use this font file. Also used by [import]. */
suspend fun check(file: File): FontFacts
/** Copies a checked file into our storage and returns its name there: [id], or a free one if another file has it. */
suspend fun take(file: File, id: String): String
/** Null when it is gone. */
fun stored(id: String): InputStream?

// ui/Backups.kt
/** A checked backup that waits for an answer. [badFonts] are names. */
class Offer(val backup: Backup, val matched: Matched, val contents: Contents, val badFonts: List<String>, private val folder: File) {
    fun discard()
}
class Backups(context, settings: JsonFile<Settings>, usage: JsonFile<UsageLog>, fonts: Fonts, apps: () -> AppRepository, scope: CoroutineScope) {
    var busy: Boolean      // Compose state: saving, restoring or undoing
    var undoTo: Long?      // Compose state: when the undo copy was made; null without one
    fun refresh()          // the settings opened: reads undoTo, deletes a copy older than 7 days
    fun save(to: Uri)
    suspend fun open(from: Uri): Offer // throws Refusal
    fun restore(offer: Offer, onlyLook: Boolean, onDone: () -> Unit)
    fun undo(onDone: () -> Unit)
}
```

- [ ] **Step 1: `Fonts`.** Move the `readFont` part of `import` into `check`, and add drawing a sample as `imported()` does, so that both ways refuse the same files. Importing a font behaves as before.
- [ ] **Step 2: `save`.** Open with mode `"wt"`, which cuts off a longer old file. After success set `backedUp`, and show a message that names fonts left out. After a failure delete the document with `DocumentsContract.deleteDocument`, ignoring an error there, and show `backup_not_saved`.
- [ ] **Step 3: `open`.** Copy to `cacheDir/restore/`, at most 1 GB, emptied before each use. Then `openBackup`, `check` for each font, `matched`, `contents`. A font that fails `check` joins `badFonts` and is removed from the matched settings with `withoutFont`. `BadBackup` becomes a `Refusal`:

| `Flaw` | Text |
|---|---|
| `FOREIGN` | This is not a MrRobot backup |
| `DAMAGED` | This backup is damaged |
| `NEWER` | This backup is from a newer version. Update the launcher first |
| `TOO_LARGE` | This backup is too large |

- [ ] **Step 4: `restore`,** in the order of the design:
  1. Write `noBackupFilesDir/undo.zip.new` with `writeBackup`, then rename it to `undo.zip`. If either fails, show `restore_no_room` and stop.
  2. `take` every font file that is needed; with "only the look" that is at most one font, through `adopt`. Apply `withStored` for names that changed.
  3. `settings.edit` with `restored` or `withLookOf`, then `settings.save()`. With "everything" the same for usage. If a `save()` is false, edit the old values back, save both and show `restore_failed`.
  4. `onDone()`, `apps().rename()`, `apps().rank()`, `fonts.renew(id)` for every imported font from before and after.
  5. `fonts.delete(before, after)`, only if step 3 was saved.
- [ ] **Step 5: `undo`.** The same from `undo.zip` with "everything", without a new copy. `backedUp` is the value inside its settings, not the date of the copy. Delete `undo.zip` only after both files are saved. If the copy cannot be read, say `backup_damaged` and delete it.
- [ ] **Step 6:** Create it in `MrRobotApp` after `fonts`. It reads nothing until the settings open, so the start stays as it is.
- [ ] **Step 7:** Run `./gradlew :app:testDebugUnitTest :app:assembleDebug`. Expected: BUILD SUCCESSFUL. Behavior is checked in Task 4, where it can be reached.

### Task 4: Section, restore screen, release

**Files:**
- Create: `ui/settings/RestoreScreen.kt`
- Modify: `ui/settings/SettingsList.kt:36-40`, `:76`, `:107-125`, `:161`, `ui/settings/Panel.kt:213-242`, `:401`, `:457`, `ui/Layers.kt`, `ui/HomeActivity.kt:116-120`, `:154`, `:461`, `strings.xml`, `app/build.gradle.kts:18-19`, `README.md`

**Interfaces:**
- Consumes: `Backups`, `Offer`
- Produces: `Section.LOOKS`, first in the enum and not `drafted`. `Task.SAVE_BACKUP`, `OPEN_BACKUP`, `UNDO_RESTORE`. `Setting.time: Pair<Int, (Situation) -> Long?>?`, a text with a gap and the time for it, shown like `count`. `Situation.undoTo: Long?`. `Layers.offer: Offer?` and `Layers.opening: Job?`, treated like `candidate` and `reading` in `back()`, `close()` and `onCleared()`.

- [ ] **Step 1: Rows in `Section.LOOKS`,** all with `forApp = false`: "preset", moved from `Section.TEXT` and otherwise unchanged; "save backup…"; "restore backup…"; "undo restore", shown while `undoTo` is set, with a second tap. Texts:

| Name | Text |
|---|---|
| `section_looks` | looks & backup |
| `backup_save` / `_about` | save backup… / holds your settings, names, counted openings and imported fonts, but not the wallpaper picture. It is not encrypted |
| `backup_last` / `backup_never` | last saved %1$s / never saved |
| `backup_open` | restore backup… |
| `restore_undo` / `_to` | undo restore / back to %1$s |
| `restore_undo_sure` | tap again to undo; what you changed and opened since then is lost |
| `restore_all` / `_sure` | restore everything / tap again to replace all settings here |
| `restore_look` / `_about` | restore only the look / text, colors, layout and bars |

  The section's summary is the preset's name and `backup_last` or `backup_never`. The undo time has date and time of day, the others only the date.
- [ ] **Step 2: Pickers.** `CreateDocument("application/zip")` with `mrrobot-backup-<yyyy-MM-dd>.zip`, and `OpenDocument` with `*/*`, because file apps disagree about the type of ZIP files. A phone without a file app shows `no_app_for_this`, as for fonts. The three rows are disabled while `busy` or `opening`.
- [ ] **Step 3: `RestoreScreen(offer, onAll, onLook, onCancel)`,** shown by `SettingsPanel` where a `candidate` is shown. Lines as in the design, with plurals; a line that would say 0 is left out. Bad fonts are named: "%1$s cannot be restored; the phone's font takes its place". `onAll` needs a second tap. Drafts are dropped in `onDone`, not when the screen opens.
- [ ] **Step 4:** `LaunchedEffect(inSettings)` also calls `backups.refresh()`. Version 20, "0.16.0".
- [ ] **Step 5:** Run `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease && scripts/check-apk.sh app/build/outputs/apk/release/app-release.apk`. Expected: BUILD SUCCESSFUL, size below the limit, two permissions.
- [ ] **Step 6: On the phone,** in the debug app, after asking about installing:
  - Set up names, pins, hidden apps, colors, a single app's style, an imported font and a few openings. Save, "reset everything", change names and pins, restore everything. `run-as` shows the same `settings.json` and `usage.json` apart from `picture` and `backedUp`; screenshots before and after are identical.
  - Each case of "Checking a file" in the design shows its message, and both files keep their checksum.
  - Delete the imported font, restore: it is back. Remove it from the ZIP, restore: it is named, and the rest comes back.
  - Undo after "everything" and after "only the look": both files are as before, and so is the font.
  - `am force-stop` during a restore, five times at different moments: the app starts, and undo works whenever a copy was made.
  - Review Focus 2, 4 and 5. Saving to a full disk, simulated with a large file, leaves the settings alone.
  - A backup edited to `otherProfiles: [96]` with keys of 96 is matched to `WhatsApp²`.
  - Importing a font still refuses a text file, a cut font and one that is already there.
- [ ] **Step 7: Finish.** A fresh review of the branch and its fixes. Cold start in turns with 0.15.1. With permission: largest text and TalkBack on the new screens. README: a backup line in settings, "presets" moved, new measurements. The design gets a status and what was built differently. Update the graphify graph. Report what was not checked, then ask about installing, commit and pull request.

---

## Release 0.17.0: full looks

### Task 5: Presets that hold a whole look

**Files:**
- Modify: `data/Settings.kt:44`, `:138`, `rules/TextPresets.kt`; Test: `rules/TextPresetsTest.kt`

**Interfaces:**
- Produces:

```kotlin
// data/Settings.kt
/** What a full look has besides its text. The sorting in [layout] is not used. */
@Serializable
data class PresetPage(val colors: Colors = Colors(), val bars: Bars = Bars(), val layout: PageLayout = PageLayout())
data class TextPreset(val id: String, val name: String, val style: Style, val page: PresetPage? = null)

// rules/TextPresets.kt
fun Look.asPresetPage(): PresetPage            // sort NAME, not reversed
fun Look.with(preset: TextPreset): Look        // without page: only the text, as today. Sorting always stays
fun Look.looksLike(preset: TextPreset): Boolean
/** The one preset to mark: the first full one that matches, otherwise the first whose text does. */
fun List<TextPreset>.marked(look: Look): TextPreset?
```

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun `a stored preset without a page is text only`()   // read from {"id":"5","name":"a","style":{}}: page == null
@Test fun `a text preset leaves colors, layout and bars`()  // for all eight
@Test fun `a full look comes back exactly`()                // saved, Red Shell full applied, applied again: equal look
@Test fun `a full look leaves the sorting`()                // sort USE, reversed stays; looksLike is still true
@Test fun `only one preset is marked`()                     // Red Shell full applied: it, not "Red Shell"; then another accent: "Red Shell"
@Test fun `values of a stored page are corrected`()         // columns 99 becomes 4
@Test fun `deleting a font keeps the page of a preset`()
@Test fun `Red Shell, full is as approved`() {
    val look = Look().with(builtInPresets.single { it.id == "builtin:red-shell-full" })
    assertEquals(Colors(0xFFFFFFFF.toInt(), 0xFFFF0033.toInt(), 0xFF000000.toInt()), look.colors)
    assertEquals(PageLayout(columns = 1, align = Align.START, left = 49f, rowHeight = 48f), look.layout)
    assertEquals(Bars(hideStatus = true, hideNavigation = true), look.bars)
}
```

  The test of the eight built-in presets gets a ninth line in front, "Red Shell, full", with the text values of Red Shell.
- [ ] **Step 2:** Run `./gradlew :app:testDebugUnitTest --tests '*TextPresetsTest'`. Expected: it does not compile.
- [ ] **Step 3: Implement.** `Settings.valid()` corrects `page.layout` with the function that corrects the page's own.
- [ ] **Step 4:** Run `./gradlew :app:testDebugUnitTest`. Expected: BUILD SUCCESSFUL, the tests of Task 1 too.

### Task 6: Trying a whole look

**Files:**
- Create: `rules/Draft.kt`; Test: `rules/DraftTest.kt`
- Modify: `ui/Layers.kt:58-59`, `:201-207`, `ui/HomeActivity.kt:135-155`, `:366-373`, `:426-440`

**Interfaces:**
- Consumes: `Look.with(preset)`
- Produces, in `rules/Draft.kt`:

```kotlin
/** Settings as they would be after applying. [colors] and [bars] are only there while a full look is tried. */
data class Draft(val style: Style, val layout: PageLayout? = null, val colors: Colors? = null, val bars: Bars? = null) {
    val full get() = colors != null
}
fun Settings.with(target: String?, draft: Draft): Settings // moved, now also colors and bars
fun Draft.sameAs(look: Look): Boolean                      // moved, now also colors and bars
/** [edit] on the page: what waits in the draft, and what is kept at once. A draft like [saved] is null. */
fun Draft?.edited(saved: Look, edit: (Look) -> Look): Pair<Draft?, Look>
/** Leaves a full look that was tried before, but not text and layout changed by hand. */
fun Draft?.trying(preset: TextPreset, saved: Look): Draft?
```

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun `colors are kept at once and text waits`()            // no draft; edit both: draft has the style, Look has the color
@Test fun `while a full look is tried colors and bars wait too`() // returned Look == saved
@Test fun `applying a full look sets all of it and nothing else`() // apps, hidden, pinned, names, sorting equal before
@Test fun `a text preset after a full look starts from the saved page`() // colors, bars, layout as saved; full is false
@Test fun `a text preset keeps a layout changed by hand`()      // as today
@Test fun `a full look like the saved page is no draft`()       // null
```

- [ ] **Step 2:** Run `./gradlew :app:testDebugUnitTest --tests '*DraftTest'`. Expected: it does not compile.
- [ ] **Step 3: Implement,** and let `HomeActivity.change()` use `edited` for the page. The branch for single apps stays as it is.
- [ ] **Step 4:** Run `./gradlew :app:testDebugUnitTest`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 5: The wallpaper switched on during a trial.** When `saved.picture?.wallpaperId` changes to another number while the settings are open (not to null, which only means that the wallpaper was changed elsewhere), and in `onResume` after choosing a live wallpaper, a full draft gets `withWallpaper(true)` for its colors as well. A new blur also changes that number, but its row only shows while the wallpaper does, so nothing changes then.

### Task 7: List, saving, release

**Files:**
- Modify: `ui/settings/PresetList.kt`, `ui/settings/Panel.kt:198-242`, `:275`, `ui/HomeActivity.kt:256-280`, `strings.xml:123-127`, `app/build.gradle.kts:18-19`, `README.md:24-47`

**Interfaces:**
- Consumes: `marked`, `asPresetPage`, `trying`
- Produces: `SettingsPanel(…, onPreset: (TextPreset) -> Unit)`, passed on to `PresetList` and `PresetDetails` in place of `onChange`.

- [ ] **Step 1: The list.** Two rows in place of "save the current look…". The mark and the preset's name in the settings come from `marked`, own presets before built-in ones. Each description starts with "everything" or "text only". `Names` draws a full look on its own background in its own text color, so that it can be told apart. "make a copy" copies `page`.

| Name | Text |
|---|---|
| `preset_save_text` | save text only… |
| `preset_save_all` / `_about` | save everything… / text, colors, layout and bars; sorting and single apps are not part of it |
| `preset_all` / `preset_text` | everything / text only |
| `set_preset_about` | sets all text settings at once, or the whole look |

- [ ] **Step 2:** Version 21, "0.17.0". Run the command of Task 4, Step 5, with the same result.
- [ ] **Step 3: On the phone,** in the debug app:
  - Updated from 0.16.0 with own presets: page pixel-identical, the same preset marked, each preset does what it did.
  - Red Shell, full: page, bars and wallpaper follow at once. "cancel", "compare" and turning the phone while trying it: everything returns or stays as one. "apply" keeps names, hidden and pinned apps, sorting and the phone's wallpaper.
  - Change a color while trying it, then cancel: the saved color is back.
  - Choose a picture while trying it, after asking, because it replaces the wallpaper: it shows, also after "cancel" and after "apply".
  - Save everything, switch to Red Shell, full, and back: screenshots are identical.
  - A backup from 0.16.0 restores. One from 0.17.0 is refused by 0.16.0.
- [ ] **Step 4: Finish** as in Task 4, Step 7, measured in turns with 0.16.0. README: presets can also hold colors, layout and bars.
