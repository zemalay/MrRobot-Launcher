# Advanced preferences: analysis and proposal

Status: **approved by Geovannio on 2026-12-28, with D1 to D7 as recommended.**

It extends the [approved design](2026-12-27-mrrobot-launcher-design.md). Where the two disagree, section 0 lists the conflict and the decision needed. It replaces the unbuilt [phase 2 plan](../plans/2026-12-27-mrrobot-phase-2-rules-and-usage.md).

**Phase 1 was built on 2026-12-28 as version 0.2.0** and differs from this proposal in these points:

| Here | Built | Why |
|---|---|---|
| DataStore | `AtomicFile` with JSON | Each value is in memory and has one writer; no library needed |
| `HomeState` in phase 1 | Phase 4 | Only needed once usage changes the page |
| Usage cleanup in phase 1 | Phase 3 | Nothing is deleted before then |
| Imported variable fonts keep all weights | Regular and bold | Would need a font file parser |
| Opacity as its own style property | Part of each color | Rules get their own in phase 5 |
| Long press on a name opens app info until phase 3 | Two lines: app info, launcher settings | Settings must be reachable on a full page |
| Weight 400 by default | "Automatic" | Android's bold text setting adds up to 300, which made 400 to 800 look the same. Automatic follows that setting; a picked weight is exact |
| The font check asks Android only | Also checks that the file is whole | Android accepts a font that was cut off |
| Panel always 55% high | At most 65% of the room above an open keyboard | Otherwise it covers the page |

## 0. Summary and decisions

**Findings**

1. Version 0.1.0 has no preferences at all: no settings screen, no stored settings, no rules, no usage count. Nothing has to be migrated, and nothing needs refactoring because of old choices. The parts worth keeping are the app list, entry keys, launch handling and the "never move under a finger" rule.
2. ap15's rule editor is built from **rules** and **modifiers**: most likely which apps, and what changes. That matches your request and our planned engine.
3. One idea covers sections 2 to 5 of the request: a `Style` whose every field may be empty, where empty means "inherit". Global settings, rules and per-app changes are all `Style`s, and the result is the first non-empty value per property.
4. All of Red Shell can be built from settings. Two effects to know about first: about 108 names at 48 dp each is about six screens of scrolling, and your example rules, in the order written, would not color a frequently used GitHub red. See sections 8 and 5.

**Decisions** (all taken as recommended)

| # | Question | Recommendation | Alternative |
|---|---|---|---|
| D1 | Rule order. The old plan let later rules win; you ask for priority order | First rule in the list wins | Last wins |
| D2 | "Freeze" in the approved design against your "exclude from dynamic sizing / sorting" | Replace freeze with "ignore rules for: size, position, everything". Two ways to do one job is one too many | Keep both |
| D3 | Pattern editor: ap15 has one, the approved design excludes it | Stay without it; use an image wallpaper | Add later, large |
| D4 | Automated tests: the approved design excludes them, your request asks for a strategy | Unit tests for the three pure parts only (style resolving, layout, reading stored files) | Manual checks only |
| D5 | Order of phases. Yours leaves usage for phase 4 | Keep your order, but build storage and style resolving in phase 1 and **start counting launches in phase 1**, so phase 4 opens with real data | Move usage to phase 2 |
| D6 | Pin and favorite | Two things: favorite is a label that rules can use; pin places one app at the top | Merge into one |
| D7 | Long single-column list | Bring the `>_` search forward, after phase 3 | Scroll only |

## 1. How ap15 does it

### Sources

| Mark | Source | Strength |
|---|---|---|
| **L** | On-screen labels inside ap15 2.27.3, installed on Geovannio's phone. Only its text resources were read, not its code | Shows an option exists, not how it behaves |
| **S** | [Google Play listing](https://play.google.com/store/apps/details?id=com.aurhe.ap15&hl=en), updated 29 January 2026 | Developer's own words |
| **R** | Release notes repeated by download sites, such as [APKPure](https://apkpure.com/ap15-launcher/com.aurhe.ap15/download) | Second-hand |
| **?** | My reading of the evidence | Assumption |

ap15's screens were not opened, so value ranges, defaults and the exact steps are unknown. Opening its preferences for five minutes, with your permission, would settle these.

### Preferences

"Where" is where the label's name places it.

| Preference | What it does | Where, and options | Depends on | Evidence | For us, and what to improve |
|---|---|---|---|---|---|
| Text size | Size of the names | Text preferences; one value | Rules can replace it | L, S | Same |
| Minimum and maximum text size | Limits for usage-based size | Text preferences, and again in rules | Only useful when size follows usage (?) | L | Show them only when size is dynamic |
| Font | Changes the font | Fonts list, plus files found on the phone. Asks for access to the font folder | Rules can also set a font | L, S | Android's file picker: no permission, no search |
| Color | Text color, for all or one app | Color dialog; "failed to parse color" suggests typed codes (?) | Rules can replace it | L, S | HEX, opacity and live result |
| Color from app icon (**Pro**) | Uses the icon's most common color | App and global menus (?) | None known | L | Skip near-black, near-white and unreadable colors |
| Shadow | On or off, with a color | Text preferences; also per app | Shadow color needs shadow on (?) | L, S | Add blur and offset |
| Horizontal and vertical text margin | Space around names | Text preferences, and again in rules | None known | L | Same, as spacing |
| Hide apps | Hides chosen apps; unused ones can also be hidden | A list | Search finds hidden apps | L, S | Same, plus a rule |
| App name | Renames one app | App preferences | None known | L, S | Same |
| App info, uninstall, remove shortcut | Android actions | App preferences | None known | L | Same |
| Show notifications, notifications color | Marks apps with notifications | Preferences | Notification access | L, S | A mark, a color, or both |
| Background color, image, wallpaper | Page background | Preferences | Last changed probably wins (?) | L, S | One color with opacity over the wallpaper |
| Background pattern (**Pro**) | Builds a background: rectangle or circle; solid or gradient; size, position, rotation, repeat | Own editor with presets | Replaces the background (?) | L, S | Not planned (D3) |
| Hide system bars | Hides status and navigation bars | One switch | Bar color matters only when shown (?) | L, S | Two separate switches |
| System bars color | Color behind the bars | Switch and color | See above | L | Not needed: names scroll beneath transparent bars |
| Double tap to lock (**Pro**), swipe down for notifications, swipe up for search (**Pro** search) | Gestures | Switches | Lock needs accessibility access | L, S | Already in the approved design |
| Show search, show lock | Adds these as names on the page | Switches | None known | L | Not needed |
| Restore defaults | Resets, after a question | Preferences | None known | L | Per property, per section, or everything |

### Advanced rules (Pro)

Verified from labels:

- A preset holds **rules**; each rule has a type and a list of **modifiers**. Buttons exist for add rule, remove rule, add modifier, save preset and remove preset.
- The editor's labels include *app*, *specific app*, *single*, *range*, *from*, *to*, *first*, *last*, *min* and *max*.
- They also include align (left, center, right), color, font, shadow, size or text size, minimum and maximum text size, horizontal and vertical text margin.
- Sort choices include app name, app usage, *least to most used* and *most to least used*.
- *By*, *app icon* and *app usage* are labels too. Release notes (R) say rules can color apps by number of openings.
- Presets are saved as files (L), since version 2.26 under `Android/media` (R). None were on your phone.

Assumptions (?):

- *Specific app*, *single* and *range* choose which apps a rule covers, and align, color, font, shadow, size and margins are the modifiers. The labels do not say which list each belongs to.
- Color can be set "by app icon" or "by app usage".
- "Range from / to" selects a slice of the list ranked by usage, which is how "30% most used" would be built.
- Which rule wins a conflict. No label or text explains it.

**A correction to the reference list.** The store page says "30% most used at the top". The installed app says "**20%** most used at the top". The larger-text preset is 30% in both. I keep 30% for both, as you asked, and the number becomes editable.

### Not found in ap15

No label or description was found for: font weight, letter or line spacing, letter case, opacity, vertical alignment, justified text, columns, screen padding, row height, maximum width, logo, favorites, categories, name patterns, rules based on notifications or on time since last opened, turning rules on and off, duplicating or reordering rules, live preview, settings search, or usage reset. These are **proposed enhancements**, not ap15 features. A missing label is strong evidence, not proof.

One thing users asked ap15 for: a [2023 review on the store page](https://play.google.com/store/apps/details?id=com.aurhe.ap15&hl=en) wants sizes based on the last ten days or so, because lifetime counts become static. Our fading score already answers that.

## 2. What we have today

| Part | File | Use for this work |
|---|---|---|
| App list across profiles, load, retry, launch, app info | `apps/AppRepository.kt` | Keep. The "hold back changes" part moves out |
| Identity of each name, including second copies | `apps/Entry.kt` | Keep; becomes the key for per-app settings and usage |
| Fast first page | `apps/SavedNames.kt` | Keep unchanged |
| Hand wiring | `MrRobotApp.kt` | Keep; add the new parts |
| Home, back, launch animation, default-home request | `ui/HomeActivity.kt` | Keep; add layers |
| Page of names | `ui/HomeScreen.kt` | Keep taps, spoken labels and 48 dp targets. Replace `FlowRow` and the single shared style |
| Colors and font | `ui/Palette.kt` | Replaced by stored settings; its values become the defaults |
| Startup and scroll benchmarks, size check | `baselineprofile/`, `scripts/check-apk.sh` | Keep; they guard every phase |

Fixed values to turn into settings: 22 sp, 20 dp between names, 16 dp side padding, 48 dp row height, start alignment, the three colors, the font, and A to Z order. The current values stay the defaults, so updating changes nothing you can see until you choose it.

## 3. Gap analysis

"Current" means the code in version 0.1.0. **(plan)** marks items in the approved design or the unbuilt phase 2 plan. Complexity: S is a few lines on top of the shared parts, M a new component, L a new subsystem.

| Feature | ap15 Behavior | Current Implementation | Gap | Proposed Enhancement | Priority | Complexity |
|---|---|---|---|---|---|---|
| Stored settings | Yes | None (plan) | Missing | Two JSON files, damage-proof | Must | M |
| Settings screen | Yes | None (plan) | Missing | Panel over the live page | Must | L |
| Font choice and file import | Yes | One fixed font (plan) | Missing | Phone's font, JetBrains Mono, VT323, file | Must | M |
| Text size | Yes | Fixed 22 sp (plan) | Missing | 8 to 96 sp | Must | S |
| Font weight | Not found | None | Missing | Only weights the font really has | Should | M |
| Letter spacing | Not found | None | Missing | -0.05 to 0.3 em | Should | S |
| Line spacing | Vertical text margin | None | Missing | Merged with vertical spacing: names are one line each | Must | S |
| Letter case | Not found | Original | Missing | Original, lower, upper; follows the language's rules | Should | S |
| Shadow | On, color | None (plan) | Missing | Color, blur, offset | Could | S |
| Text and accent color | Yes | Fixed | Partially implemented | HEX, opacity, picker | Must | M |
| Color by usage | Yes | None (plan) | Missing | Blend between two colors | Should | S |
| Color from icon | Pro | None | Missing | Read after the page is drawn, then saved | Could | M |
| Notification mark and color | Yes | None (plan) | Missing | Opt-in; mark, color, or both | Should | M |
| Background color and opacity | Color | Fixed black | Partially implemented | One color with opacity over the wallpaper | Must | M |
| Wallpaper | Yes | None (plan) | Missing | Opens Android's own picker | Should | S |
| Background pattern | Pro | None | Optional enhancement | Not planned (D3) | Won't | L |
| Logo on the page | Not found | None | Optional enhancement | Our own mark; corner, size, opacity | Could | S |
| Hide status and navigation bars | One switch | Shown, transparent (plan) | Missing | Two switches. Both on is "immersive", so no third setting | Must | S |
| Cutouts and insets | Unknown | `safeDrawing` | Already implemented | Must stay true with bars hidden | Must | S |
| Wrapped names | Yes | `FlowRow` | Requires refactoring | One custom layout for all modes | Must | M |
| Single column, several columns, justified | Not found | None | Missing | Same layout, different line rule | Must | M |
| Horizontal alignment | In rules | Start only (plan) | Missing | Left, center, right | Must | S |
| Vertical alignment | Not found | Top | Missing | Works only when everything fits on one screen | Could | S |
| Spacing, padding, width, row height | Two margins | Fixed | Missing | dp or % of the screen | Must | S |
| Start position | Not found | Top | Missing | Same thing as top padding; one setting | Should | S |
| Scroll behavior | Unknown | Home button goes to the top | Partially implemented | Option: go to the top on every return | Could | S |
| Sorting | In rules | A to Z (plan) | Partially implemented | Name, usage, last opened, installed; reversible | Must | S |
| Long-press menu | Yes | Opens app info only (plan) | Requires improvement | Menu with per-app settings | Must | M |
| Rename, color, shadow, hide per app | Yes | None (plan) | Missing | Each can return to "inherited" | Must | S |
| Size, weight per app | Size not claimed by store | None (plan: size) | Missing | Same `Style` fields | Should | S |
| Pin, favorite | Not found; rules for top | None | Missing | See D6 | Should | S |
| Exclude from sizing or sorting | Not found | None (plan: freeze) | Missing | See D2 | Should | S |
| App info, uninstall | Yes | App info only | Partially implemented | Add uninstall | Must | S |
| Usage count and last opened | Count | None (plan) | Missing | Fading score, plus count and time | Must | M |
| Usage reset and exclusion | Not found | None (plan: reset) | Missing | One app or all | Should | S |
| Built-in presets | Five | None (plan) | Missing | The same five, plus Red Shell | Must | S |
| Rule editor | Pro | None (plan) | Missing | Free; reorder, copy, turn off | Should | L |
| Categories, patterns, time-based rules | Not found | None | Optional enhancement | See section 5 | Could | M |
| Saved presets, import and export | Files | None (plan: backup) | Missing | One checked JSON file | Should | M |
| Settings search | Not found | None | Optional enhancement | Comes free from the settings list | Could | S |

## 4. Proposed structure

### One style, inherited per property

```kotlin
@Serializable
data class Style(                      // null = inherit
    val size: Size? = null,            // Fixed(sp) | Scale(factor) | ByUsage
    val color: Tint? = null,           // Text | Accent | Custom(argb) | ByUsage | FromIcon
    val opacity: Float? = null,
    val weight: Int? = null,           // 100..900
    val shadow: Shadow? = null,        // Off | On(color, blur, dx, dy)
    val position: Position? = null,    // Top | Normal | Bottom
    val visible: Boolean? = null,
    val align: Side? = null,           // used in column layouts only
    val mark: Boolean? = null,         // notification mark
)

@Serializable
data class AppSettings(
    val name: String? = null, val style: Style = Style(),
    val favorite: Boolean = false, val tracked: Boolean = true,
    val ignoreRules: Set<Property> = emptySet(),
)

@Serializable
data class Settings(
    val version: Int = 1,
    val look: Look = Look(),           // everything a preset holds
    val apps: Map<String, AppSettings> = emptyMap(),   // key: EntryKey.encode()
    val savedLooks: List<NamedLook> = emptyList(),
)

@Serializable
data class Look(
    val type: Typography, val colors: Colors, val background: Background, val bars: Bars,
    val layout: LayoutSpec, val sort: Sort, val base: Style, val rules: List<Rule>,
)

@Serializable data class Usage(val score: Double, val lastLaunch: Long, val launches: Int)
@Serializable data class UsageLog(
    val version: Int = 1, val trackingSince: Long,
    val apps: Map<String, Usage> = emptyMap(), val missingSince: Map<String, Long> = emptyMap(),
)
```

**Resolving**, separately for each property, first value found wins:

1. The app's own setting
2. Enabled rules that match, from the top of the list, unless the app ignores rules for that property
3. The global setting
4. The built-in default

So a manually colored app still takes its size from a rule. "Return to inherited" sets one field back to empty.

A `Look` holds global settings and rules, but not per-app settings or usage. Applying a preset therefore never wipes a rename or a hidden app.

### Data flow

```
AppRepository ─┐
Settings ──────┤
UsageLog ──────┼─> resolve() ──> HomeState ──> HomeScreen
Notifications ─┘   pure Kotlin    decides when
```

- Changing a setting reruns `resolve` only. It never reloads the app list or restarts the activity.
- `resolve` runs off the main thread. For 200 names and 20 rules it is a few thousand simple checks.

**When changes show.** Properties are split by whether they can move a name:

| Kind | Properties | While home is visible |
|---|---|---|
| Paint only | Color, opacity, shadow, mark | Shown at once, such as a new notification |
| Moves names | Size, weight, position, visibility, order | Held until home is left |
| Changed by you in a menu or settings | All | Shown at once |

The notification mark keeps its space reserved in every name, so it never moves the text.

### Storage

DataStore with JSON, as already planned, in two files: settings and usage. Usage is written at every launch; settings rarely. Room is not needed for two small documents, and SharedPreferences has no safe answer for a damaged file.

- **Damaged file:** start with defaults, keep the bad copy.
- **Newer or unknown values:** an unknown rule condition or action turns that rule off and leaves the others alone. One bad rule must never reset all settings.
- **Migration:** every file has a `version` and is upgraded step by step on read. All values are written out, including defaults, so changing a default later never changes someone's page.
- **From 0.1.0:** there is nothing to convert.
- **Sliders:** the page follows the finger; the file is written after a short pause and when settings close.

### Typography details

- JetBrains Mono comes as one variable file (0.19 MB), so Medium is a real weight. VT323 has one weight. For an imported font, only regular and bold are offered unless the file is variable; bold may be drawn artificially.
- **Minimum and maximum size limit only usage-based sizes.** A fixed size from you or a rule is exact.
- Settings and menus always use the phone's font on black, so no choice can make them unreadable.

### Background and bars

- One background color with opacity covers three requests: 100% is a solid color, 0% is the plain wallpaper, and between them is a tinted wallpaper.
- A custom wallpaper is set through Android's picker. Keeping an image inside the app would cost about 10 MB of memory for a full-screen picture.
- "Respect cutouts" is always on, not a setting: turning it off only hides names behind the camera. With the status bar hidden, names still start below the cutout, 34 dp on your phone.
- With bars hidden, a swipe from the edge shows them briefly over the page, without moving it.

### Layout

One custom Compose `Layout` replaces `FlowRow`. A pure function takes measured sizes and returns positions:

| Mode | Line rule |
|---|---|
| Wrapped | Fill the line, then break |
| Justified | Same, with spare space shared between names; the last line is left alone |
| One column | One name per line |
| Several columns | Equal widths, 2 to 4; long names end in "…" |

These settings are independent: horizontal and vertical spacing, four paddings (dp or %), maximum width, row height, alignment. Row height can go below 48 dp, but the screen warns that small rows are harder to tap.

Dependencies: vertical alignment has no effect once the page scrolls, and per-app alignment has none in wrapped modes. The settings screen says so where it applies.

## 5. Rules engine

```kotlin
@Serializable
data class Rule(
    val id: String, val name: String, val enabled: Boolean = true,
    val whenAll: List<Condition>, val style: Style,
)
```

All conditions in a rule must match. "Or" is a second rule, or several apps in one condition, which keeps the editor simple. There is no separate "custom style" action: a rule already carries a whole `Style`.

| Condition | Meaning | Note |
|---|---|---|
| All apps | Always matches | |
| Most used, top N% | Share of apps in use, rounded up | "In use" means a score of at least 0.1 and not hidden by hand |
| Least used, bottom N% | From the same group | Never-opened apps have their own condition; otherwise ties would be decided by the alphabet |
| Opened in the last N days | Last opened | |
| Not opened for N days | Counts from the latest of: last opened, installed, counting started | Without this, every app would turn grey on the first day |
| Never opened | No launch recorded | |
| Has a notification | An active notification now | Android reports no "unread" state. Ongoing ones, such as music, do not count |
| Favorite | Marked by you | |
| Specific apps | Chosen from a list | |
| Category | Android's category for the app | Many apps declare none; to be measured before building |
| Name or package pattern | `*bank*`, `com.google.*` | `*` only, no regular expressions |

Conditions read only facts about apps, never the result of another rule. That rules out loops and makes order the only thing to understand.

### Your four example rules

They work, but order decides. With the list in the order you wrote it:

| App | Rule 1: top 20% | Rule 2: GitHub, Termux, Termius | Rule 4: notification | Result |
|---|---|---|---|---|
| GitHub, often used | White, 32 sp, bold | Red, medium | | **White**, 32 sp, bold |
| Termius, rarely used | | Red, medium | | Red, global size, medium |
| WhatsApp, often used, notified | White, 32 sp, bold | | Accent, mark | **White**, 32 sp, bold, mark |

To get what I think you mean, order them 4, 2, 1, 3. GitHub then becomes red and medium at 32 sp, and WhatsApp turns to the accent color while it has a notification. The app menu will show the reason for each value, such as "color: from rule *Developer apps*", so this is never a puzzle.

### Editor

```
 >_ rules                           first match wins
 [x] notifications      accent, mark          [up] [down]
 [x] developer apps     #FF0033, medium       [up] [down]
 [x] most used          32sp, white, bold     [up] [down]
 [ ] inactive           16sp, #808080         [up] [down]
 + new rule    + from preset

 >_ rule: developer apps
 when   app is GitHub, Termux, Termius          (3 apps)
 + and...
 then   color   #FF0033        [remove]
        weight  medium         [remove]
 + change...
 matches 3 apps now
 duplicate   turn off   delete
```

Up and down buttons instead of dragging: they work with TalkBack and need less code. Delete offers undo.

### Built-in presets

| Preset | Built from |
|---|---|
| 30% larger (default) | Rule: top 30%, scale 1.5, accent |
| 30% first | Rule: top 30%, scale 1.5, accent, position top |
| All the same size | No rules |
| All aligned right | Global alignment, no rules |
| Usage by color | Rule: all, color by usage |

Editing a preset makes a copy.

## 6. Usage and dynamic size

**Local counting is enough.** Android's Usage Access is a sensitive permission. It also counts apps opened from notifications or by other apps, which says less about what you look for on the home screen. The cost: counting starts at zero.

**Score**, unchanged from the approved design: `score = score × 2^(-days since last / half-life) + 1` at each launch. The half-life is 5, 10 (default) or 30 days, or never. This replaces fixed history periods: no jump when a day drops out of a window, and no launch history to store. An app opened once stops counting as "in use" after about 33 days.

Shown per app: times opened, last opened, and rank. You can forget one app or all, or stop counting an app.

**Size.** Two options, both based on rank instead of the raw count:

| Option | How | Character |
|---|---|---|
| **Step (default)** | The top N% get one larger size | Calm; two sizes; ap15's default |
| Smooth | `min + (max - min) × (1 - rank / (n - 1))²`, rounded to 2 sp | Word cloud |

Ten apps between 16 and 32 sp with the smooth option: 32, 28, 26, 24, 20, 20, 18, 16, 16, 16.

Rank matters because one app opened 500 times cannot grow past the maximum or flatten the rest, and nothing falls below the minimum. The alternative, a logarithm of the count, still drifts upward for years.

**Against restless layouts:** sizes change only while home is not visible, sizes come in 2 sp steps, and A to Z order keeps names in roughly the same place. If names at the 30% line still flip back and forth in daily use, add a margin before an app loses its place. I would not build that in advance.

## 7. Settings screen

Your tree is good but deep: some settings would sit three levels down. I propose two levels, with a search field first:

```
 >_ search settings
 looks         30% larger                     presets, save, import, export
 text          JetBrains Mono, 22sp           font, size, weight, spacing, case, shadow
 colors        #FFFFFF, accent #FF0033        text, accent, notifications, background
 layout        one column, left               mode, alignment, spacing, padding, sorting
 bars          both hidden
 apps          3 changed, 2 hidden            favorites, hidden, usage
 rules         4 on
 reset everything
```

| Your proposal | Here |
|---|---|
| Appearance: typography, text shadow | text |
| Appearance: colors, background | colors |
| Appearance: system bars | bars |
| Layout, all five | layout |
| Applications, all four | apps, and the long-press menu |
| Advanced rules, all three | rules |
| Presets, all three | looks |

- **Preview is the real page.** Settings open as a panel over the lower half, and the home screen above changes as you touch a control. A separate preview would need its own drawing code and could be wrong.
- **Sliders** have a number you can tap and type.
- **Colors:** swatches, a hue and shade picker, opacity, and HEX. Written with Compose foundation, no library. It warns when text would be hard to read on the background.
- **Reset:** a small "reset" appears next to any changed value, plus one per section.
- **Descriptions** are one short line, only where the name does not explain itself.
- Settings that do nothing right now are hidden, or say why.

To make search, section reset and hiding automatic, each setting is described once in a list: name, section, description, when it applies, control. The `>_` prompt can later open settings from the same list.

The app menu follows the same style:

```
 >_ GitHub
 name      GitHub                                [change]
 color     #FF0033                 yours         [reset]
 size      32sp                    from rule: most used
 weight    medium                  from rule: developer apps
 shadow    off                     global
 [ ] favorite   [ ] pin to top   [ ] hide
 ignore rules for   [ ] size   [ ] position   [ ] everything
 usage     opened 41 times, last today           [forget] [don't count]
 reset all   app info   uninstall   settings
```

## 8. Red Shell

| Setting | Where | Phase |
|---|---|---|
| Background `#000000`, text `#FFFFFF`, accent `#FF0033` | colors | 1 |
| JetBrains Mono, Medium, 22 sp, lowercase, 0.03 em, shadow off | text | 1 |
| Status and navigation bars hidden | bars | 1 |
| One column, left, top | layout | 2 |
| Left padding 12% (49 dp on your phone) | layout | 2 |
| Row height 48 dp | layout | 2 |
| A to Z | layout | 2, already the behavior |
| GitHub, Termux, WhatsApp `#FF0033` | app menu | 3 |
| Minimum = maximum = 22 sp, dynamic size off | rules: "all the same size" | 1 as the starting look; 4 for the switch |
| Icons hidden | Nothing to set: the launcher never shows icons | |

**It works, with one drawback.** Your screen is 891 dp tall, so about 17 names fit. The page had 108 main apps when last counted, which makes it about six screens long, and A to Z order puts WhatsApp near the bottom. Vertical alignment "top" has no effect on a page that scrolls. Options: pin or favorite the apps you use, hide the ones you don't, a lower row height, or search (D7).

As a preset, Red Shell sets everything except the three red apps, because presets leave per-app settings alone. Export can include them if you choose, or a "specific apps" rule can carry the red.

## 9. Files

**Changed**

| File | Change |
|---|---|
| `apps/Entry.kt` | `Entry` and `EntryKey` move to `model/`; keys gain a text form for storage |
| `apps/AppRepository.kt` | Publishes the list at once; holding back moves to `HomeState`; adds uninstall |
| `ui/HomeActivity.kt` | Layers, Back order, system bars, wallpaper |
| `ui/HomeScreen.kt` | Draws resolved styles with the new layout |
| `ui/Palette.kt` | Removed; values become defaults |
| `MrRobotApp.kt` | Creates the new parts |
| `AndroidManifest.xml` | Uninstall permission (3), notification listener (5) |
| `app/build.gradle.kts`, `gradle/libs.versions.toml`, `build.gradle.kts` | DataStore, serialization, JUnit for tests only |
| `HomeBenchmark.kt`, generated profiles, `README.md` | Heavier page, new numbers |

**New**

| File | Job | Phase |
|---|---|---|
| `model/Entry.kt`, `model/Style.kt` | Shared types | 1 |
| `data/Settings.kt`, `UsageLog.kt`, `Stores.kt`, `Cleanup.kt` | Storage | 1 |
| `rules/Resolve.kt` | Styles for the page | 1 |
| `ui/HomeState.kt` | Joins everything, decides when to show | 1 |
| `ui/Fonts.kt`, two font files and their licenses | Fonts | 1 |
| `ui/settings/SettingsPanel.kt`, `SettingsList.kt`, `Controls.kt`, `ColorPicker.kt` | Settings | 1 |
| `ui/NamesLayout.kt` | Positions | 2 |
| `ui/AppMenu.kt` | Long-press menu | 3 |
| `rules/Usage.kt` | Score | 1 |
| `rules/Sizing.kt` | Rank and size | 4 |
| `rules/Rule.kt`, `ui/settings/RulesScreen.kt`, `system/Notifications.kt` | Rules | 4 for the engine, 5 for the rest |
| `data/LookFile.kt` | Import and export | 6 |

New libraries: DataStore and kotlinx.serialization, both already in the approved design. No others.

## 10. Performance and risks

| Risk | Answer |
|---|---|
| Cold start grows: two files and a font to read before the first page (347 ms now, limit 500) | Read in parallel; measure every phase; stop if over |
| Dragging a size slider re-measures every name | Skip values that arrive mid-frame. If it still stutters, apply when the finger lifts |
| Blurred shadows on 200 names | Measure; limit the blur if needed |
| Reading icons for color is slow | Only when used, after the page is drawn; results saved until the app updates |
| Wallpaper behind the page costs battery and drawing time | Turned on only below 100% opacity |
| Hiding bars moves the page when returning home | Check on the phone; fixed space for bars if it does |
| Notification access is sensitive | Opt-in; only which apps have one, in memory. Sideloaded apps need an extra Android step |
| Settings outgrow a "light" launcher | One settings list, one style type, no new libraries; 5 MB limit in CI (0.9 MB now) |
| Settings make the page unusable, such as black on black | Settings keep their own look and can always be opened with a long press |

### Testing

- **Unit tests** (D4), plain JVM, nothing added to the app: resolving order per property, layout positions, reading old, new and damaged files.
- **Benchmarks:** the existing two, with a mixed page and Red Shell.
- **By hand on the phone:** everything visual, TalkBack, largest text, rotation, profiles.
- **No automated UI tests:** slow and fragile for one screen with one developer.

## 11. Roadmap

Your seven phases, each its own pull request that leaves a usable launcher. Every phase must also pass: cold start median at most 500 ms, 95% of frames on time, APK at most 5 MB, no internet permission, settings from the previous phase intact, one fresh review.

### Phase 1: Global appearance
Storage, resolving, settings panel, text, colors, background, bars. Launch counting starts silently.

- [ ] After updating from 0.1.0, the page looks identical until something is changed
- [ ] Every appearance row of Red Shell can be set without code, and survives a restart
- [ ] A change shows at once, without reloading the app list
- [ ] Damaged settings: the launcher starts, and usage is untouched. The same the other way round
- [ ] A broken font file leaves the current font in place
- [ ] With both bars hidden, no name sits under the camera, and the page does not jump when returning home

### Phase 2: Layout, spacing and alignment
New layout, four modes, spacing, padding, sorting by name and install date.

- [ ] Wrapped mode with default values matches phase 1
- [ ] Each spacing and padding value changes alone
- [ ] Red Shell's layout is reached from settings
- [ ] Largest text, rotation and long names do not cut off or overlap

### Phase 3: Individual apps
App menu, per-app settings, favorites, pin, hidden apps, uninstall.

- [ ] Each property can be set and returned to inherited on its own
- [ ] The menu shows where each value comes from
- [ ] A main app and its second copy keep separate settings
- [ ] Settings return after an app is reinstalled within 30 days
- [ ] **Red Shell is complete**

### Phase 4: Usage and dynamic size
Rule engine without an editor, five presets, step and smooth size, usage sorting, usage screen.
Until here the page has no emphasis. New installs then start with "30% larger"; an existing install keeps its page and is offered the preset once.

- [ ] Ten apps in use give exactly three larger names at 30%
- [ ] No size is ever outside the minimum and maximum
- [ ] Nothing moves while home is visible
- [ ] "Forget" and "don't count" work for one app and for all
- [ ] A clock moved back or forward never raises a score

### Phase 5: Rules
Editor, all conditions, notifications.

- [ ] Your four rules can be created on the phone and give the results in section 5
- [ ] Create, edit, copy, reorder, turn off, delete and undo work, also with TalkBack
- [ ] A new notification changes color at once and moves nothing
- [ ] An unknown rule from a newer file is turned off, and the rest keep working

### Phase 6: Looks
Save, import, export; Red Shell built in; color from icon; logo, if still wanted. Live preview already exists from phase 1.

- [ ] Export, reset everything, import: the page is the same as before
- [ ] A damaged or oversized file changes nothing
- [ ] Applying a look keeps names, hidden apps and usage

### Phase 7: Final testing and optimization
Not the first testing, because every phase is measured. This covers Red Shell and a worst-case page of 200 names, 20 rules and shadows; a full TalkBack pass; a week of daily use; and unused code.

- [ ] All limits hold on the worst-case page
- [ ] No crash and no lost setting in a week

**Outside this request but still in the approved design:** `>_` search (D7), lock and notification gestures, app shortcuts, pinned shortcuts, GitHub release.

## 12. Out of scope, with reasons

| Request | Reason |
|---|---|
| Background patterns | D3 |
| Separate "immersive mode" | Same as hiding both bars |
| Separate line spacing and start position | Same as vertical spacing and top padding |
| "Secondary text color" as a global setting | Rules and opacity cover it, and nothing on the page would use it by default |
| Usage Access permission | Section 6 |
| Favorites and per-app settings inside a preset | A preset would wipe your names and hidden apps |
