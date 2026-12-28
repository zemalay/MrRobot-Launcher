# Font management and typography: analysis and plan

Status: **approved by Geovannio on 2026-12-28, with T1 to T8 as recommended.**

**Steps 1 and 2 were built on 2026-12-28 as version 0.3.0** and differ from this plan in these points:

| Here | Built | Why |
|---|---|---|
| `settings.fonts` holds families with weights and checksums | An ID and a name, as many as you import | The rest needs the font reader of step 3 and can be added without another upgrade |
| `ui/settings/TextPanel.kt` | Parts of `Panel.kt` and `Layers.kt` | The draft bar was all that was new |
| A test text hides system fonts that look like the default | The same, and serif and monospace come from Android's own constants | Samsung returns its default font whenever one is asked for by name or by weight, so these two have only their regular weight there |
| New installs start at weight 500 | "Automatic" when the phone's bold text is on | As planned in section 5; 500 would ignore that setting |
| Ligatures for JetBrains Mono and Fira Code | Also Inter | Its file draws `->` as an arrow too |
| Letter spacing may turn ligatures off | It does not | Tested on the A55, so the panel says nothing about it |
| Plus and minus for size | For every slider | One control for all |
| Settings are stored after the first change | Also at the first start | A later version can then tell what an install showed |

**Step 3 was built on 2026-12-28 as version 0.4.0** and differs in these points:

| Here | Built | Why |
|---|---|---|
| A new storage version for imported fonts | None needed | The new fields have defaults. A font imported with 0.3.0 has no files listed and is drawn exactly as before; replacing it with its own file adds its weights |
| A readable name is required | A font without one is added under its file name and never joined with others | The name does not affect drawing |
| Italic is always slanted by Android | An imported font's own italic file is used where it has the weight | You imported it for that |
| Ligatures only for fonts that join signs | For imported fonts, any joined letters count | The file does not say which kind it has |
| The mark stays until the page is drawn | The same, and on Android 11 and newer the phone is asked whether the app really crashed | A restart or an update at the wrong moment would blame a good font |
| The start guard protects the page | It also covers the font list | A font can crash there first |
| Deleting says how many apps use the font | It says whether the page uses it | Fonts for single apps come with step 4 |

**Step 5 was built on 2026-12-28 as version 0.5.0**, before step 4, so that a page from an older version can be saved before trying others. It differs in these points:

| Here | Built | Why |
|---|---|---|
| Line height is not mentioned for presets | 1.35x in all eight, as on a new install | A preset sets every value |
| Color is part of a style | Presets leave it alone, also your own | Colors have their own settings |
| Restore built-in presets | Not needed | They cannot be changed; "make a copy" gives one that is yours |

**Step 4 was built on 2026-12-28 as version 0.6.0** and differs in these points:

| Here | Built | Why |
|---|---|---|
| New file `ui/AppPanel.kt` | The text settings are reused, with an app as their target | One list of settings; what is added there later works for apps too |
| Deleting a font falls back to the phone's font | Single apps go back to the page's font | A third font would look like a mistake |
| All text settings | "Automatic weight" and presets are for the page only | For an app, no weight means inherited |
| One draft | The page and each app have their own | Applying one must not apply another that is out of sight |
| Fonts load in parallel | One after the other | Five fonts start in 366 ms, one in 329 ms; the limit is 500 ms |

**Step 6 was built on 2026-12-28 as version 0.7.0** and differs in these points:

| Here | Built | Why |
|---|---|---|
| No default sensitivity named | Normal | Calm would jump from 14 to 36 sp at once |
| N% of the used apps | Apps with a size of their own, or that ignore use, do not take a place | Ten used apps at 30% should show three larger names |
| Under "+ more" | Next to text size | It takes that slider's place |
| "Ignore usage" in the app's menu | In the app's appearance, as a value of its size | It can be tried, applied and reset like the rest |
| Sizes change only out of sight | Also when you forget openings by hand | You asked for it and want to see it |

It builds on the [approved preferences proposal](2026-12-28-advanced-preferences-analysis.md) (called "the proposal" below) and on version 0.2.0. Where this request and the proposal disagree, section 1 lists the decision.

**Step 7 was done on 2026-12-28 as version 0.11.1**, after layout and the font library:

- **Profile:** made again with a start as installed, a start with everything set up, and the use of the settings. The old one was from 0.3.0. Only the starts now decide the order of code in the APK.
- **Effect:** none that can be measured. Median cold start, old and new in turns: 348 and 334 ms against 338 and 345 ms; heaviest page 374 and 382 ms against 395 and 380 ms. Scrolling and sliders are equal, too.
- **Limits:** all six starts are between 344 and 395 ms (limit 500). Scrolling 200 names is on time in more than 95% of frames, also on the heaviest page.
- **Sliders are not smooth with 200 names:** a step takes 35 ms for text size and 13 ms for spacing (median), where 60 frames per second allow 16.
- **Open settings draw nothing** while nobody touches them (0 frames in 4 seconds).
- **Returning home and scrolling:** more than 99% of frames on time, with the measured build as the home app.
- **Largest text (200%):** nothing is cut off or overlaps, and every setting can be reached. A color's name and value wrap badly when they do not fit on one line.
- **Rotation:** the page, an open panel and a draft that is not applied survive it. A scrolled page starts at the top again.
- **TalkBack:** names, the app menu, settings, a choice, a slider and "apply" work with its gestures, and focus moves into a panel that opens. What it says was not checked.
- **Still open:** Android 8, which needs an emulator image.

## 1. Summary and decisions

**Findings**

1. About half of the request already works in 0.2.0: font choice, weight, size, letter spacing, case, shadow, font import, reset, storage that survives damaged files, and a live preview on the real page.
2. The inheritance you describe (app, rules, global, default, one property at a time) is what `resolve()` already does. It needs more properties, not a new system.
3. **Every file of the eight families together is 5.1 MB**, about 2.5 MB once compressed. That would take half of our 5 MB limit for the whole app. A sensible selection is 2.2 MB and covers every default and preset you list.
4. **Line height would do nothing at your defaults.** Each name is one line in a row at least 48 dp high, for touch. 22 sp at 1.35x is about 30 dp. The setting becomes visible from about 36 sp, or when a long name wraps onto a second line.
5. **Changing the defaults would change your own page.** 0.2.0 writes no settings file until something is changed, so an untouched install would silently get the new defaults. The update has to recognize existing installs and write their current look first.
6. **An imported font can be worse than unreadable.** If a font crashes Android's native text code, the home app would crash again at every start. Checking the file lowers that risk but cannot remove it, so the plan adds a start guard (section 5).
7. Three parts belong to later phases of the proposal: individual apps (3), dynamic size (4) and presets (6). This request moves them forward.

**Decisions**

| # | Question | Recommendation | Alternative |
|---|---|---|---|
| T1 | Which font files | Upright only; IBM Plex Mono in 400, 500 and 700. 2.2 MB of files, APK about 2.7 MB. Italic is slanted by Android | Everything, with real italics for four families: 5.1 MB of files, APK about 4 MB, little room left under the limit |
| T2 | Apply and Cancel. Today every change is saved at once | Typography gets a draft with **apply**, **cancel** and **compare**. Colors and bars stay as they are | A draft for all settings; or no draft, as today |
| T3 | Settings in Inter. The proposal says settings use the phone's font | Accept Inter: it is bundled, so it cannot break. It follows the phone's bold text and size settings | Keep the phone's font. Inter then only serves as a choice and one preset |
| T4 | New defaults (JetBrains Mono 500, spacing 0.03, line height 1.35x) | New installs and "reset typography" only. **Your page stays as it is**; the Red Shell preset is one tap away | Also switch your install |
| T5 | Emphasis on new installs. The proposal starts with "30% larger" in phase 4; your presets start with one size | One size by default, dynamic size offered once | Keep "30% larger" as the default |
| T6 | Line height | Build it, let long names wrap to two lines, and say in the panel when it has no visible effect | Leave it for the layout phase, next to row height |
| T7 | Order | This request first, then layout, rules and the rest of the proposal | Layout first |
| T8 | VT323, included in 0.2.0 but not in your list | Keep it: 44 KB in the APK, and someone may have chosen it | Remove it; that choice falls back to the phone's font |

T1, T2 and T4 change the most.

## 2. What exists and what is missing

| Section | In 0.2.0 | Missing |
|---|---|---|
| 1. Built-in fonts | JetBrains Mono, VT323, with licenses | Seven families, one place to register fonts |
| 2.1 Family | Four choices, each drawn in its own font | Categories, sample names, weights, origin |
| 2.2 Weight | The font's own weights, nearest one chosen, exact despite bold text | 900, steps of 1 for variable fonts, weights read from imported fonts |
| 2.3 Size | Slider, typed number, reset, 8 to 96 sp | Plus and minus, 10 to 72 sp |
| 2.4 Dynamic size | Launches are counted since 0.2.0 | Everything visible |
| 2.5 Letter spacing | -0.05 to 0.30 em | Down to -0.10 |
| 2.6 Line height | | All |
| 2.7 Case | Original, lower, upper | Title, sentence |
| 2.8 Style | | Italic, underline, strikethrough |
| 2.9 Shadow | Complete; opacity is part of the color | |
| 2.10 Ligatures | | All |
| 3. Preview | The real page above the panel, updated at once | Draft, compare, full and character preview |
| 4. Import | Android's file picker, private copy, 10 MB limit, whole-file check, fallback | More than one font, metadata, confirm step, manage screen, duplicates, start guard |
| 5. Individual apps | A two-line menu on long press | All |
| 6. Presets | | All |
| 8. Backup | Android backup is off for this app | Nothing to stay compatible with. Export and import come with looks, phase 6 of the proposal |
| 10. Tests | 12 unit tests for pure logic | More of the same kind |

**Worth keeping:** `resolve()`, `JsonFile`, the list that describes each setting once (panel, search and reset come from it), `exactWeights()`, and the panel controls.

**Needs to change:** `FontChoice` is a fixed list, one font is loaded for the whole page, and spacing and case sit outside `Style`, so apps and rules cannot override them.

## 3. Fonts

Sizes and weights come from Google's font repository, read on 2026-12-28. All eight use the SIL Open Font License 1.1.

| Family | Weights | Variable | Real italic | Upright | Italic |
|---|---|---|---|---|---|
| JetBrains Mono | 100 to 800 | Yes | Yes | 187 KB | 192 KB |
| Fira Code | 300 to 700 | Yes | No | 260 KB | |
| IBM Plex Mono | 100 to 700, in steps | No, one file per weight | Yes | 959 KB for 7 | 1,014 KB for 7 |
| Space Mono | 400, 700 | No | Yes | 198 KB for 2 | 233 KB for 2 |
| Space Grotesk | 300 to 700 | Yes | No | 137 KB | |
| Oxanium | 200 to 800 | Yes | No | 44 KB | |
| Inter | 100 to 900 | Yes | Yes | 877 KB | 907 KB |
| Outfit | 100 to 900 | Yes | No | 111 KB | |

| Selection | Files | APK, estimated |
|---|---|---|
| Today | 0.34 MB | 1.5 MB, measured |
| **Recommended: upright, three Plex weights** | 2.2 MB, plus VT323 | **about 2.7 MB** |
| All upright | 2.8 MB, plus VT323 | about 3 MB |
| Everything | 5.1 MB, plus VT323 | about 4 MB |

The estimates assume fonts shrink by half, as JetBrains Mono does (52%). The first build with all fonts gives the real number.

- **Inter is 40% of the recommended set.** Its file also adjusts letter shapes to the text size, which we would not use. Removing that could shrink it, but it means changing the font ourselves. I would only do it if size becomes a problem.
- **Slanted italic.** Fira Code, Space Grotesk, Oxanium and Outfit have no italic, so Android has to slant them in any case. Slanting all of them is consistent and costs nothing. The panel calls it "slanted".
- **Languages.** All eight list Latin and extended Latin, which covers Portuguese, Tetum and Indonesian. Four also have Cyrillic. Any missing character comes from the phone's fonts automatically.
- **Android 8.** Variable fonts work from Android 8.0, our minimum.

**System fonts.** You ask for Default, Sans Serif, Serif and Monospace. Samsung swaps its own font in for some of these; I saw that with Monospace in phase 1. Serif is a separate font on your phone (Noto Serif). The app will draw a test text with each family and leave out those that look the same as the default. Otherwise some choices would do nothing.

## 4. Structure

### Data

```kotlin
@Serializable
data class Style(                       // null = inherit, as today
    val size: Size? = null, val color: Tint? = null, val weight: Int? = null, val shadow: Shadow? = null,
    // new
    val font: String? = null,           // "system:default", "builtin:fira-code", "imported:3fa9..."
    val letterSpacing: Float? = null, val letterCase: LetterCase? = null, val lineHeight: Float? = null,
    val slanted: Boolean? = null, val underline: Boolean? = null, val strike: Boolean? = null,
    val ligatures: Boolean? = null,
)

@Serializable
data class Settings(
    val look: Look = Look(),
    val apps: Map<String, AppSettings> = emptyMap(),        // key: EntryKey.encode()
    val fonts: List<ImportedFont> = emptyList(),
    val textPresets: List<TextPreset> = emptyList(),        // your own; built-in ones live in code
)

@Serializable data class AppSettings(val style: Style = Style())
@Serializable data class TextPreset(val id: String, val name: String, val style: Style)
@Serializable data class ImportedFont(val id: String, val family: String, val label: String, val files: List<ImportedFile>)
@Serializable data class ImportedFile(
    val checksum: String, val name: String, val lightest: Int, val boldest: Int, val italic: Boolean, val added: Long, val license: String?,
)
```

A file with one weight has the same value for `lightest` and `boldest`.

- **Fonts are stored by a fixed text ID**, never by file path or resource number.
- **Bold is not a separate style.** It would be a second way to set weight, and the two could contradict each other. "Bold italic" is weight 700 plus slanted.
- **File version 2.** The upgrade moves spacing, case and font from `look.text` into `look.base`. Sizes from 8 to 96 sp that are already stored stay valid; only the slider is limited to 10 to 72.

### Order of priority

As you describe it, and as already approved: the app's own value, matching rules, global value, built-in default. Rules arrive later and slot in between without changes. A theme layer is left out because nothing would fill it: a theme would set the global values.

### Loading

```
Style.font + weight + slanted ──> FontKey ──> cache ──> FontFamily
                                                │ missing: load once, off the main thread
                                                └ fails: phone's font, and the panel says so
```

- Each combination of font, weight and slant is loaded once and shared by all names that use it.
- At start only the fonts the page uses are read. The fonts in the selection list load when it opens.
- Names with the same resolved values share one text style, so 200 names do not mean 200 styles.
- Weights of variable fonts are made on demand, so a slider can move in steps of 1.

### Your suggested classes

| Suggested | Here |
|---|---|
| FontRegistry, metadata, sources | `fonts/FontCatalog.kt`: one entry per built-in font. A new font is one file and one entry |
| FontValidator | `fonts/FontReader.kt`: reads names, weights and structure from the file. Pure Kotlin, unit tested |
| FontManager, FontLoader, FontCache | `ui/Fonts.kt`, which exists |
| FontImportManager, FontRepository | `fonts/ImportedFonts.kt` |
| TypographyPreferences, TypographyResolver | `Style` and `resolve()`, which exist |
| TypographyPresetManager | A list in `rules/TextPresets.kt`; editing is a normal settings change |
| TypographyPreview | The real page |

No new library.

## 5. Behavior

### Panel

```
 >_ text                                   unsaved
 preset     Red Shell                                 >
 font       JetBrains Mono    developer               >
 weight     ------o----   500                    [reset]
 size       [-] ---o------- [+]   22 sp
 spacing    ----o------   0.03 em
 case       (x) original ( ) lower ( ) UPPER ( ) Title ( ) Sentence
 + more     dynamic size, line height, style, shadow, ligatures
 [ apply ]  [ cancel ]  [ compare ]  [ full ]  [ Aa ]
```

Two levels, as approved, so Typography is the existing "text" section and not a third level. Search still finds every setting.

- **Draft.** The page shows the draft and the file keeps the saved look. *Compare* shows the saved look while pressed. *Cancel* drops the draft. Home or a tap on the page also brings back the saved look, but keeps the draft until the app is closed, so nothing is lost by accident.
- **Three previews, one renderer.** *Compact* is the page above the panel. *Full* folds the panel down to its bottom row. *Aa* replaces the names with your sample characters. All use the real page's drawing code, so they cannot be wrong.
- **Honest preview.** It shows your real apps and colors. GitHub, Termux and WhatsApp appear in red only if they are red on your page.
- **Font list.** Grouped by category, each in its own font with three of your app names, its weights, and "built-in" or "imported". Eight fonts do not need filters; a search field appears from 12 fonts on.
- **Colors.** Your palette replaces the panel's current one. Contrast is fine: red on #141414 is 4.65:1 and grey is 7.19:1. Normal text needs 4.5.
- **Controls** keep their terminal look, `[x]` and `(x)`, instead of toggle switches.

### Typography details

- **Weight.** "Automatic" (regular plus the phone's bold text setting) stays. New installs start at 500, or at "automatic" if the phone's bold text is on, so that setting is not ignored.
- **Title case** raises the first letter of each word and leaves the rest, so "GitHub" stays "GitHub". **Sentence case** lowers everything else.
- **Large text.** Today a name wider than the screen ends in "…". From this change it wraps to two lines first.
- **Ligatures** are off by default and offered only for fonts that have them: JetBrains Mono and Fira Code. Android may turn ligatures off when letter spacing is not zero. I will test that, and the panel will say so if it does.

### Importing

Pick a file, copy it to a temporary place, read it, preview it, then confirm or cancel. Checks: real TrueType or OpenType content, all parts inside the file, size up to 10 MB, a readable name, basic Latin letters present, not already imported (SHA-256), and a test drawing by Android.

- Files with the same family name are grouped, so four files become one font with four weights.
- Manage: rename, details, replace, delete, set as default. Deleting a font in use asks first, says how many apps use it, and falls back to the phone's font.
- A short line says that you need the right to use the font.
- **Start guard.** Before an imported font is used at start, the app leaves a mark, and removes it once the page is drawn. If the mark is still there at the next start, that font is skipped and you are told. One bad font costs one crash, not your home screen.

### Individual apps

Long press shows "app info", "appearance", "launcher settings". Appearance lists font, weight, size, spacing, case, style, color and shadow. Each shows where its value comes from and can go back to inherited. Changing the global font changes GitHub too, unless GitHub has its own.

### Presets

Your eight, exactly as listed. A preset sets **every** typography value; what your list leaves open gets a neutral value (original case, no slant, ligatures off). Otherwise the same preset would look different depending on what came before. Colors, bars and individual apps are untouched, so Red Shell's white and red stay in colors.

Your own presets can be saved, renamed, copied and deleted.

### Dynamic size

Merged with section 6 of the proposal:

| Your setting | Here |
|---|---|
| Minimum 14, maximum 36 sp | The same |
| Percentage to emphasize | Only the top N% grow; everyone else stays at the minimum. Default 30 |
| Usage sensitivity | Calm (two sizes), normal, strong (steeper curve) |
| Exclude apps | "ignore usage for size" in the app's menu |
| Reset statistics | One app or all |

It uses the local count and needs no permission. Sizes change only while the home screen is not visible, so nothing moves under your finger.

## 6. Performance and risks

| Risk | Answer |
|---|---|
| Cold start grows with several fonts (329 ms with one, limit 500) | Load in parallel. Measure with one font and with five. Stop and tell you if it is over |
| First page waits for a slow imported font | 10 MB limit; measure the largest accepted file |
| APK limit of 5 MB | T1; CI already fails above it |
| Dragging size re-lays all names (34 ms per step with 294 names) | Skip values that arrive mid-frame; then apply on release if still choppy |
| Font list uses memory for all fonts at once | Loaded when opened and released when closed; measure |
| Upgrade changes someone's page | Unit test with real 0.2.0 files, and a pixel comparison on your phone |
| Native crash from a font | Start guard, tested with a build that crashes on purpose |
| The feature outgrows a "light" launcher | One style type, one settings list, no library |

**Tests.** Unit tests for the font reader, resolving, the version 2 upgrade, letter case and dynamic sizes. No automated UI tests: the project has none, and D4 decided against them. Everything visual is checked on the A55, in both orientations and at the largest text size, plus an Android 8 emulator.

## 7. Steps

Seven steps, each usable on its own, each with a fresh review and the usual limits: cold start 500 ms, APK 5 MB, no internet permission, existing settings intact.

| # | Step | New files | Changed files | Done when |
|---|---|---|---|---|
| 1 | Eight fonts, catalog, version 2 storage, new defaults | `fonts/FontCatalog.kt`, fonts and licenses | `Style`, `Settings`, `JsonFormat` upgrades, `Resolve`, `Fonts`, `HomeScreen`, `MrRobotApp` | A 0.2.0 page is pixel-identical after the update; a new install starts with JetBrains Mono 500; the APK size is measured |
| 2 | Typography panel: draft, previews, all text settings | `ui/settings/TextPanel.kt`, `ui/settings/FontList.kt` | `SettingsList`, `Panel`, `Controls`, `Layers`, `HomeActivity` | Every setting in 2.1 to 2.3 and 2.5 to 2.10 works; cancel restores the page exactly; closing the app never saves a draft |
| 3 | Imported fonts | `fonts/FontReader.kt`, `fonts/ImportedFonts.kt`, `ui/settings/FontManager.kt` | `Fonts`, `MrRobotApp` | Good, broken, cut, duplicate and oversized files behave as described; fonts survive a restart, a reboot and an update; the start guard works |
| 4 | Individual apps | `ui/AppPanel.kt` | `Layers`, `HomeScreen`, `Settings` | The GitHub example works, including a later global font change |
| 5 | Presets | `rules/TextPresets.kt` | `SettingsList`, `Panel` | All eight match your list; applying one leaves colors, bars and apps alone |
| 6 | Dynamic size | `rules/DynamicSize.kt` | `Resolve`, `AppRepository` | Ten used apps at 30% give three larger names; no size outside the limits; nothing moves while visible |
| 7 | Measure and finish | | README, startup profile | Limits hold with five fonts, 200 names and shadows; Android 8 checked; TalkBack pass |

Steps 1 and 2 would become version 0.3.0. After step 7 the proposal continues with layout, then hidden apps and favorites, the rule editor, and looks with export and import.

**Before step 1:** 0.2.0 should be committed, so this work starts from a clean base. Downloading the fonts from Google's repository is part of step 1 and covered by approving this plan.

## 8. Left out, with reasons

| Request | Reason |
|---|---|
| Separate preview with sample apps | The real page is more accurate, and there is no second renderer to maintain |
| Bold as a style | Same as weight |
| Theme layer in the priority order | Nothing would fill it |
| Category filters | Eight fonts in groups fit on two screens |
| Toggle switches and cards | The terminal look is the app's identity |
| Automated UI tests | D4 |
| Backup compatibility | Android backup is off; export comes with looks |
