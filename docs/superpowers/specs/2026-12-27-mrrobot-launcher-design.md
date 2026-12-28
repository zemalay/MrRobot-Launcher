# MrRobot Launcher: design

Status: approved by Geovannio on 2026-12-27. Items marked **(call)** are Claude's proposals, not things Geovannio asked for.

> **Changed on 2026-12-28.** The [preferences proposal](2026-12-28-advanced-preferences-analysis.md) was approved and wins where the two differ:
> - The first matching rule wins, not the last.
> - "Ignore rules for size, position or everything" replaces freeze.
> - Unit tests cover style resolving, layout and stored files. Everything else is still checked by hand.
> - Phases 2, 4 and 5 below are replaced by its seven phases, except for lock, notification panel, app shortcuts, pinned shortcuts and the GitHub release, which come afterwards. The `>_` prompt follows its phase 3.
> - The background pattern editor stays out.

## Intent

Geovannio has used ap15 as a daily launcher for three years, feels it has stood still, and wants a launcher of their own: ap15's idea, on current Android, easy to maintain, and light. "Light" is the signature.

The repo is a fork of Last Launcher, a different text launcher. This design replaces its code; the fork's history, GPLv3 license and credit stay.

## Goals

- A home screen of app names whose look follows how the apps are used.
- The ap15 features worth having, with none behind a Pro version.
- Current toolchain and target API, with few dependencies, so yearly updates are small.
- Light, against measured budgets (below).

## Non-goals

- Widgets, folders, icon packs, feeds, multiple home pages, background pattern creator.
- Importing Last Launcher backups **(call)**: ap15 is the app being replaced, and it has no known export.
- Automated tests. Checks are manual on the phone unless asked otherwise.

## Anti-goals

It has failed, even if it works, if it stutters when returning home, crashes in a loop as the home app, moves names under the user's finger, or requests internet access.

## Approaches considered

| Approach | Trade-off |
|---|---|
| Upgrade the Java/Views code in place | Smallest APK, always usable; old structure lingers |
| New core in Java/Views | Cleaner, still small; details must be rebuilt |
| **Kotlin + Compose rewrite (picked by Geovannio)** | Current UI stack; bigger APK, most work |

Claude had recommended the first. The cost of the pick is APK size and startup time, so both get a budget and are measured from phase 1.

## Constraints

- minSdk 26 **(call)**, compileSdk 37.2, targetSdk 37. Google Play requires at least 36.
- AGP 9.5.3, Gradle 9.6.0, JDK 17, Compose BOM 2026.12.00, Kotlin 2.5.0. AGP 9 has Kotlin built in, so `org.jetbrains.kotlin.android` is not applied; only the Compose and serialization compiler plugins are. AGP 9.5 bundles Kotlin 2.2.10, so the first build must prove 2.5.0 works with it; otherwise use the newest version that does.
- Application ID and package `io.github.zemalay.mrrobot` **(call)**. It installs beside the old app.
- GPLv3, with credit to Last Launcher in the README.
- "Mr. Robot" is a TV show's name. Personal or GitHub releases first; a Play listing risks a trademark complaint.

### Light budgets (call)

| Measure | Limit | How |
|---|---|---|
| Release APK | 5 MB | CI fails above it |
| Cold start to app names drawn | Median 500 ms on the Galaxy A55 | Macrobenchmark, release build with its baseline profile compiled, another launcher set as default |
| Return home and scroll, 200 fake names | 95% of frames on time | Same benchmark, MrRobot set as default |
| `INTERNET` permission | Absent | CI checks the merged release manifest |

If phase 1 misses a budget, stop and decide before adding features.

## What the user sees

```
 Calculator  Calendar  CAMERA  Clock
 Drive  Files  FIREFOX  Gmail  Keep
 Maps  Notes  Phone  Photos  Recorder
 Settings  Spotify•  WHATSAPP  YouTube

 (capitals here stand for larger, red names; • has a notification)

 swipe right:
 >_ fire|
    Firefox
    Firewall (hidden)
```

- **Home:** one scrolling page of names that wrap across lines. Tap opens, long press opens the app menu.
- **App menu:** the app's own shortcuts, rename, color, size, hide, freeze, reset, app info, uninstall. Freeze stops rules from changing that app.
- **Gestures (call):** swipe right opens the prompt, as in Last Launcher; swipe down at the top opens notifications; double-tap on empty space locks. Long press on empty space opens settings.
- **Home button while on home:** closes any open layer and scrolls to the top. **Back** closes the open layer and otherwise does nothing.
- **Settings:** text controls in the launcher's own style, such as `[x] hide status bar`, with correct accessibility roles.
- **Default look (picked by Geovannio):** names A to Z, with the 30% most used larger and `#FF0000`, so each name stays in roughly the same place. Two tiers only; letter case is never changed. "Most used first" was the alternative and stays available as a preset.
- **Colors and font (call):** black background, grey names, `#FF0000` accent, the phone's own font. A wallpaper theme and a light theme are included. Settings offers two bundled fonts, JetBrains Mono and VT323, and a font file can be picked.
- **Icon:** the hood and `>_` redrawn as a vector, with adaptive and monochrome versions. Sources: `docs/brand/logo-icon.png` and `docs/brand/logo-wordmark.webp`. The prompt mark in the supplied icon is near-white, so it only shows on a dark background; the icon background is black.

## Rules engine

The core of the app: plain Kotlin, no Android imports.

**Usage score.** Each app stores two values, `score` and `lastLaunch`. On launch: `score = score * 2^(-elapsed / halfLife) + 1`. Reading applies the same fading up to now. Half-life defaults to 10 days **(call)** and can be changed, or fading turned off. No launch history is kept.

**Rules.** An ordered list; each rule is a selector plus effects.

- Selectors: all, top N percent by score, never opened, installed in the last N days.
- Effects: size, color, color blend by score rank, shadow, position (first), alignment (whole page, so only valid with "all"), hide.
- Later rules override earlier ones per effect. A freeze beats rules; a manual per-app setting beats both. Freeze stores which effects applied at that moment, not fixed values, so a frozen app still follows the theme. It covers size, color, shadow and position.
- "Top N percent" is a share of the apps in use: not hidden by hand, with a score of at least 0.1, rounded up. An app opened once drops out after about 33 days at the default half-life. Apps hidden by a rule still count. Ties go by name.
- Sort order is separate: name, usage, last opened, or install date, each reversible. "Position first" lifts its group above the rest, and both groups keep the sort order.

**Presets,** matching ap15: 30% larger, 30% first, all the same size, all aligned right, usage shown by color. The default is the first one plus the accent color. A preset is a saved rule list; editing one makes a copy.

**When it runs.** Scores update at launch, but the page is re-laid out only once home is no longer visible, so names never move under a finger. The same applies to installs, updates and profile changes, except that an uninstalled app disappears at once. Notification marks are drawn in space every name already reserves, so they never re-wrap the page.

**Starting out.** With no usage yet, every app has the base look. It does not ask for usage-access permission to fill the gap.

## Prompt `>_`

Runs as you type; Enter runs the first result.

| Input | Result |
|---|---|
| text | Apps, hidden ones included and marked. Order: starts with, word starts with, letters in order; then score |
| arithmetic, such as `12*4.5` | The result; Enter copies it. `+ - * / ( )` and decimals only |
| `g words` | Web search in the user's browser or search app |
| `:name` | A launcher settings page, such as `:theme` or `:hidden` |

Accents are ignored. Chinese names match by pinyin through Android's own transliterator on API 29+, which replaces the TinyPinyin dependency.

## Structure

One `:app` module plus `:baselineprofile`, which holds the startup profile generator and the benchmarks.

| Package | Job | Depends on |
|---|---|---|
| `rules` | Score, selectors, effects, presets: `(apps, usage, settings, now) -> page` | Nothing |
| `apps` | Installed apps, profiles, launching, shortcuts, through `LauncherApps` | Android |
| `data` | Settings, per-app overrides, usage, JSON backup | DataStore |
| `prompt` | Query to results | `rules`, `apps` |
| `system` | Notification marks, lock and notification-panel service | Android |
| `ui` | Home, menu, prompt, settings, theme | All of the above |

- One activity. State flows one way: repositories expose `StateFlow`, `ui` collects it.
- Dependencies are wired by hand in the `Application` class. No Hilt, navigation library, Room or Material **(call)**: Compose foundation covers this UI and each one adds weight.
- Every name on the page is an entry with one key type from phase 1: an app (component name plus user serial number) or a pinned shortcut (package, shortcut ID, user). The same app in a work or dual-app profile is a separate entry. Shortcuts earn a score, follow rules, and support rename, hide, freeze and search like apps.
- Data lives in two DataStore files, serialized as JSON: settings with overrides, and usage. Two files, because usage is written on every launch.
- Home uses `FlowRow` in a scroll container, which composes every name. If 200 names miss the budget, replace it with a custom `Layout`.

## Android details

- **App list:** `LauncherApps.getActivityList` for each profile, kept current by `LauncherApps.Callback`. The manifest declares `<queries>` for `MAIN`/`LAUNCHER`; confirm on the phone that every app shows. `QUERY_ALL_PACKAGES` is not used.
- **Paused work profile:** its apps are dimmed; tapping one asks Android to turn the profile on. That needs API 28 and being the default launcher; otherwise it shows a message.
- **Uninstalled apps:** their data is kept for 30 days after the app was last seen, then deleted **(call)**. This covers reinstalls, missing profiles and uninstalls while the launcher was not running. If an update renames an app's launch screen and the package has one old and one new entry, the data moves to the new one.
- **App shortcuts:** need the launcher to be the default; otherwise that menu section is absent.
- **Pinned shortcuts:** accepted through `CONFIRM_PIN_SHORTCUT` after a confirm screen, then shown as names on the page. The old install-shortcut broadcast is dropped.
- **System bars:** drawing behind them is mandatory at this target, so insets are applied everywhere, including the keyboard. Hiding them is a setting; a swipe shows them briefly.
- **Background:** a solid color is painted by the app over the wallpaper, so the lock screen is never changed. The window always says that the wallpaper is behind it, because otherwise Samsung's Android 17 slides the page and the opened app sideways. For an image, settings opens Android's wallpaper picker.
- **Notification marks:** opt-in through notification access. Only which apps have a notification is held, in memory. Text is never read or stored.
- **Lock and notification panel:** one opt-in accessibility service that receives no events and cannot read the screen. Locking needs API 28. A screen explaining this comes before the Android setting.
- **Sideloaded builds:** Android 13+ blocks both of those permissions until "Allow restricted settings" is turned on in app info. The explaining screens say so.
- **Backup:** export and import one versioned JSON file with settings, rules, overrides and usage. It is meant to work on a new phone too: data for apps not installed yet waits out the 30 days, and entries store whether they belong to the main or another profile. Pinned shortcuts are not restored, and other-profile entries are matched only when there is exactly one such profile. Android cloud backup is off **(call)**, so usage never leaves the phone by itself.

## Failure handling

A home app that crashes at startup locks the user out, so startup must not depend on good data.

- An unreadable data file is replaced with defaults, and the bad copy is kept beside it.
- An import is fully checked before anything is replaced.
- An app that cannot be opened shows a short message and refreshes the list.
- A font that fails to load falls back to the default.

## Phases

Each phase is its own plan and pull request, and leaves an app that can be used daily.

1. **Foundation:** new toolchain; old Java code, `flowlayout` and old store texts removed; app list with profiles, launching, home, back, insets, theme, name, icon; CI and budget measurements.
2. **Rules and usage:** storage, score, presets, sorting, app menu, settings, fonts.
3. **Prompt.**
4. **ap15 extras:** notification marks, lock, notification panel, system bars, shadow, background.
5. **Finish:** app shortcuts, pinned shortcuts, custom rule editor, backup, signed GitHub release.

The signing key is created and stored by Geovannio, not by Claude, in phase 1 before the first daily use: Android refuses updates signed with a different key, so switching later would wipe settings and learned usage. Release builds are signed on their Mac; CI builds stay unsigned.

English only at first **(call)**: the 22 existing translations describe screens that will no longer exist.

## Left to the builder

File layout within packages, exact spacing and text sizes, animation, wording, and the JSON schema.
