# Rename and uninstall in the app menu: plan

Status: **approved by Geovannio on 2026-12-28, with A1 to A7 as recommended.**

**Steps 1 and 2 were built on 2026-12-28 as version 0.14.0,** and step 3 except for the checks named below. It differs from this plan in these points:
- The search shows the original name on a line of its own below the new one. Next to it, a long original name pushed the new one out of the row.
- What is saved unchanged is not a rename, even if the original name has double spaces or is longer than 60 letters.
- Names made only of signs that show nothing are not accepted.

**Results on the phone:** without own names, three kinds of page are pixel-identical to 0.13.1. Cold start, measured in turns: 364 and 399 ms, against 412 and 403 ms with 0.13.1. In a recording of the start, no original name shows up first. My measuring app was really uninstalled through the menu; the questions for WhatsApp and its second copy were only read. APK 5,374,842 bytes, one new permission (A6). 157 unit tests pass.

**Not checked yet:** the largest text, the phone held sideways and TalkBack for the new screen, because that changes phone settings; archived apps; Android 8 to 15.

Both are "must" in the [approved preferences proposal](2026-12-28-advanced-preferences-analysis.md). The [hidden apps plan](2026-12-28-hidden-apps-plan.md) left them out: renaming needs rules for the A to Z place, and uninstalling needs one more permission. This plan settles both. After updating, nothing looks different until you rename something.

## Decisions

| # | Question | Recommendation | Alternative |
|---|---|---|---|
| A1 | Where a renamed app stands | **At the A to Z place of its new name, at once.** The page scrolls along so you see where it went | It keeps the place of its original name. Nothing moves, but "Zed" would stand under G, and you would search for it |
| A2 | How to type the name | **A small screen of its own with one field.** Enter or "save" applies it | Applied with every letter. You see it live, but the name jumps through the alphabet while you type |
| A3 | Search | **Finds the new and the original name.** The new one counts more | Only the new name. Simpler, but a forgotten name makes the app hard to find |
| A4 | A renamed second copy | **Your name stands alone, without ².** The app menu still says "second copy of WhatsApp" | ² stays behind every name. Safer to tell apart, but not what you typed |
| A5 | "Reset everything" | **Your names stay**, like presets and hidden apps, because you typed them. "Original names" in settings > apps removes them all, with a second tap | It removes them too. One line less in the settings, but typed work is lost |
| A6 | Uninstall needs the permission `REQUEST_DELETE_PACKAGES` | **Add it.** It only allows asking: Android shows its own question every time. It is granted without a dialog | Leave uninstall out. "App info" has the button, one tap further, and the app stays without this permission |
| A7 | System apps (23 of the 109 on your phone) | **No "uninstall" line**, since Android does not remove them | A grey line. The menu always looks the same, but shows something that never works |

**A6 changes a promise.** The launcher has no Android permission at all today, and "no permission is added" was a limit of the last plans. This would be the first. I would accept this one, because it reads nothing and removes nothing by itself. If you prefer the promise, step 2 falls away and renaming is not affected.

## What you see

The app menu gets two lines:

```
 >_ GitHub
 app info
 rename
 appearance
 [ ] pin to top
 [ ] hide
 launcher settings
 uninstall
```

- Uninstall stands last, away from what is used often.
- At normal text size the menu fits without scrolling (about 430 of 490 dp). With large text it scrolls, as now.

Rename opens this, with the name selected and the keyboard open:

```
 >_ GitHub, name
 code_____________________________
 originally GitHub
 save      original name
```

- Back leaves without a change. An empty field means the original name.
- After saving, the menu is back and shows the new name. A slip is undone with "original name".
- Up to 60 letters on one line, like fonts and presets.

Settings > apps gets one line. It is always there, and grey while no name is stored, like "show all apps":

```
 original names
 takes back the names you gave to apps
 3 apps have a name from you
```

## Rules

**Names**
- The new name is used everywhere in the launcher: page, search, pins, lists, messages. Android and other apps keep the original.
- Letter case, font and size apply to it like to any name.
- Two apps can have the same name. That is already so today.
- It is your own action, so the name moves in sight. Only the renamed app moves; the others make room. Among pins and when sorted by newest, nothing moves. Sorted by use or last opened, only an app you never opened from here moves, because those stand at the end from A to Z.
- An app and its second copy are renamed separately.
- Your name survives updates, a change of language, and uninstalling and reinstalling. Hidden, pinned and styled apps already work this way.
- When the phone's language changes, "originally" follows it.

**Uninstall**
- The menu closes and Android asks. Only Android's own "OK" removes anything.
- The name disappears at once, as already happens today when an app goes away.
- If an app has several names on the page, all of them go. Android's question names the app.
- **A second copy must never remove the main app.** Android's uninstaller takes the main profile when the request names none ([source, in a mirror](https://git.replicant.us/mirrors/LineageOS/android_packages_apps_PackageInstaller/tree/src/com/android/packageinstaller/UninstallerActivity.java)), and newer versions refuse some requests across profiles ([security fix](https://android.googlesource.com/platform/frameworks/base/+/android12-security-release%5E2)). So the profile is always passed on. Checked on the phone: Samsung asks "Uninstall second copy of WhatsApp?" and says that the main copy stays. For the main app it says that the second copy goes too. So copies keep their line.

## How it works

```kotlin
data class Settings(
    …
    val names: Map<String, String> = emptyMap(), // by EntryKey.encode()
)
data class Entry(…, val name: String, …, val original: String = name)
```

- **Not in `AppSettings`.** An entry there means "has a style of its own", and then `HomeScreen` sets all names of a row on one line. A new name alone would change the page.
- **One place applies it:** `AppRepository`, before it publishes the list. Page, search, menu and orders all read `Entry.name`, so none of them can forget it. The menu looks its app up by key, because it holds the entry from before the change.
- **`rules/Names.kt`**, pure functions: give entries their names, starting from `original` each time, and move one entry to its A to Z place. An app that was installed while you look at the page stays at the end until you come back.
- **Start:** `SavedNames` keeps the original names. The page already waits for the settings; the first list will too, so an original name never flashes up. This is measured, because it touches the cold start.
- **Search:** `AppIndex` compares the new name first, then the original in a group of its own behind it.
- **`Settings.valid()`** trims, drops line breaks and empty names, and cuts at 60 letters.
- **No storage upgrade.** Older files read as nothing renamed. An older version of the app would show the original names and forget yours when it saves.
- **Uninstall:** `AppRepository.uninstallIntent(entry): Intent?` builds `ACTION_DELETE` with package and `EXTRA_USER`, and is null for system apps. It asks Android when the menu opens, so nothing new is stored. The list of apps answers it, because that also knows archived apps.
- **`scripts/check-apk.sh`** forbids two permissions today. It will instead list the allowed ones, so the next one cannot slip in unnoticed.

## Steps

**1. Rename**
- [x] Unit tests first: the new A to Z place, only one app moves, equal names, second copies, back to the original, reading old and damaged files, search by both names
- [x] Menu line, screen with the field, "original names" in the settings
- Done when a name survives a restart, a page with nothing renamed is pixel-identical to 0.13.1, and the original never flashes up at the start

**2. Uninstall** (only with A6)
- [x] Permission, menu line, list of allowed permissions
- [x] On the phone: remove only my own measuring app. For a second copy, open Android's question, read it and cancel
- Done when a system app has no line, and the question for a copy clearly means the copy

**3. Check and measure**
- [x] Fresh review and fixes
- [x] On the phone: renamed apps that are pinned, hidden, styled and sorted by use
- [ ] The largest text, the phone held sideways and TalkBack, after asking
- [x] Cold start in turns with 0.13.1, README and this document
- Done when the cold start is at most 500 ms, the APK at most 5.5 MB, and no permission is added besides the one in A6

All of it becomes version 0.14.0 on a new branch from `search-1`. Commit, installation and push are asked for separately, as always.

## Left out, with reasons

| What | Reason |
|---|---|
| Disabling system apps | Only Android's settings may do it; "app info" leads there |
| Uninstalling several apps at once | Android asks for each one anyway |
| The app's own shortcuts in the menu | A feature of its own, planned for later |
| A list of all renamed apps | The search finds both names, and the settings show how many there are |
| Deleting what is stored for removed apps | It is little, and lets an app come back as it was. The 30-day rule of the first design is still open |

## Risks

| Risk | Answer |
|---|---|
| The main app is removed instead of its copy | The profile is always passed on; checked with Android's question before the line is offered for copies |
| You no longer know which app a name is | The menu shows the original, and the search finds it |
| The page jumps at the start | The first list waits for the settings; checked with a recording of the start |
| A tap on "uninstall" by mistake | Android always asks first |
