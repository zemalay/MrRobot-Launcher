# Backup and full looks: design

Status: **approved by Geovannio on 2026-12-31, with B1 to B9 as recommended.** Backup is built for 0.16.0 and checked on a Galaxy A55 on 2027-01-01, including turning the phone, largest text and TalkBack; not checked: the spoken words, a full disk and cold start; full looks follow in 0.17.0.

**Why:** Android's backup is off for this app, so a lost or new phone means setting up every name, pin, font and color again. And a look cannot be kept whole: presets hold text settings only, so colors, layout and bars have to be set by hand each time.

This is phase 6 of the [approved preferences proposal](2026-12-28-advanced-preferences-analysis.md). Color from icon and a logo on the page, also in that phase, are not part of it.

## Goals

- One file brings the launcher back as it was, on this phone or a new one, imported fonts included.
- One tap changes text, colors, layout and bars together, and can be tried before it is applied.
- A wrong, damaged or newer file changes nothing.
- After updating, the page and all presets are as before.

**Not wanted:** automatic backups, a cloud service, sharing a single look as a file, reading backups of other launchers, or a new permission or library.

**It has failed if** a bad file can change anything, if a restore cannot be undone, or if it can keep the home screen from starting.

## Approaches

**Backup**

| | Trade-off | |
|---|---|---|
| ZIP saved by hand: settings, usage and imported fonts | Only as fresh as the last save, so the settings show its date | **Picked by Geovannio** |
| The same, plus a daily copy into a folder chosen once | Best protection; adds background work and cases such as a folder that is gone. Can be added later with the same file | |
| One JSON file, as in the first design | Simplest, but older than imported fonts: they would be missing | |

**Full looks**

| | Trade-off | |
|---|---|---|
| Presets that can also hold colors, layout and bars | One list; existing presets stay as they are | **Picked by Geovannio** |
| A separate list of looks | Clear split, but two similar lists to build and maintain | |

## Decisions

| # | Question | Recommendation | Alternative |
|---|---|---|---|
| B1 | Restoring: replace or merge | **Replace.** You choose "everything" or "only the look". Merging two sets of pins and names gives results nobody expects | Tick each part. More control, more ways to end up with a mix |
| B2 | Way back | **One "undo".** The state before the restore is kept inside the app for 7 days | None: save a backup yourself first |
| B3 | Backup from a newer app version | **Refused,** with a message to update first. Reading it "as far as understood" would lose settings without saying so | Read what is understood |
| B4 | Settings of second copies, such as `WhatsApp²` | **Matched if it is clear which profile is meant** (rules below). Otherwise left out, and the screen says so before you restore | Ask which profile is which. Rarely needed, and a screen of its own |
| B5 | Wallpaper picture | **Not included.** Whether it shows and how dim it is comes along. The phone's wallpaper is never changed by a restore or a look | Include the picture and set it. It would replace a wallpaper that cannot be brought back |
| B6 | Sort order in looks | **Not part of a look,** so names stay where they are. A full restore does bring it back | Part of the layout, like columns |
| B7 | Built-in full looks | **Only Red Shell,** because its colors and layout are already approved. The eight text presets stay | Full versions of all eight, with colors I would have to make up |
| B8 | Where it lives | **A new first section, "looks & backup".** "Preset" moves there from "text" | "Preset" stays under text, and backup gets a section alone |
| B9 | Encryption | **None.** The file lists your apps and how often you open them, and the screen says so | A password. If forgotten, the backup is worthless |

## Built differently in 0.16.0

- The restore screen closes as soon as a restore starts, because "back" on it would delete the files being restored. After a failed restore the file has to be picked again.
- The ZIP is made in the cache first. An older backup that was chosen to be replaced is only touched once the new one is whole.
- A backup that was unpacked and zipped again as a folder, as Finder does, is read too.
- Font ids that are not numbers count as damage, because they become names of files.
- If a restore fails, the undo copy from before it comes back. If the old values cannot be written again either, the copy stays and a message says to free some space and tap "undo restore".

## What you see

```
 >_ looks & backup
 preset              your own, not saved
 save backup…        last saved 28 Dec 2026
 restore backup…
 undo restore        back to 31 Dec 2026, 14:10      (only after a restore)
```

Under "save backup…": *holds your settings, names, counted openings and imported fonts, but not the wallpaper picture. It is not encrypted.* Before the first one: *never saved*.

```
 >_ preset
 save text only…
 save everything…    text, colors, layout and bars
 yours
 ( ) night           text only · Inter, 500, 20 sp        >
 (x) work            everything · Geist Mono, 400, 18 sp  >
 built-in
 ( ) Red Shell, full everything · JetBrains Mono, 500…    >
 ( ) Red Shell       text only · JetBrains Mono, 500…     >
 …
```

```
 >_ restore backup
 made on 28 Dec 2026, with version 0.16.0
 12 apps with their own look, 5 pinned, 9 hidden, 7 renamed
 3 presets, 2 imported fonts
 4 of these apps are not installed here; their settings wait for them
 settings of 2 second copies are left out: set those apps up first, then restore again

 restore everything         replaces all settings here
 restore only the look      text, colors, layout and bars
 cancel
```

"Restore everything" needs a second tap, like "reset everything". Lines that would say 0 are left out.

## Rules

**Presets**
- A preset without the new part behaves as today: it changes the text and leaves colors, layout and bars alone.
- **A full preset waits for "apply" as a whole.** Today colors and bars are kept at once while text and layout wait, so a full look would be half applied. While a full look is being tried, changes to colors and bars wait with it. In all other cases they are kept at once, as today.
- "Compare" and "cancel" cover all of it. System bars and wallpaper follow while you try.
- Choosing a picture or live wallpaper sets it on the phone at once and cannot be cancelled. While a full look is tried, "show wallpaper" is therefore switched on both in the saved look and in the one being tried.
- Picking another preset while trying a full one starts again from your saved colors, layout and bars.
- Only one preset is marked: a full one if everything matches, otherwise one whose text matches. Sorting is ignored.
- "Make a copy" copies all parts. Names are unique across both kinds.
- **Red Shell, full:** text as in Red Shell; text `#FFFFFF`, accent `#FF0033`, background solid `#000000`; one column, left, 49 dp left edge, 48 dp rows, all other layout values at their defaults; both bars hidden. The three red apps of the proposal are not part of it, because presets leave single apps alone.

**Saving a backup**
- Android's own dialog asks where. Suggested name: `mrrobot-backup-2026-12-31.zip`.
- It holds what is saved, not a draft that is being tried.
- If writing fails, the unfinished file is deleted, a message says so, and "last saved" stays.
- An imported font whose file is gone is left out and named in the message.

**Checking a file.** All of this happens before the restore screen opens:

| Case | Result |
|---|---|
| Not a ZIP, cut off, or without our `backup.json` | "This is not a MrRobot backup" |
| Settings or usage missing, damaged, or not matching their checksum | "This backup is damaged" |
| Made by a higher app version code | "This backup is from a newer version. Update the launcher first" |
| Larger than the limits below | "This backup is too large" |
| Font missing, damaged, not matching its checksum, or one Android cannot use | The rest can be restored. The screen names the font; what used it gets the phone's font, as after deleting it |

The marker matters: today's reader accepts any JSON object and fills gaps with defaults, so a foreign file would otherwise reset everything.

Limits: 5 MB for each JSON file, 10 MB for each font as on import, 1 GB in all, counted while unpacking and not taken from what the ZIP claims. Names in the ZIP are only compared, never used as paths.

**Restoring everything** replaces settings, usage, presets and imported fonts. Only the note about the current wallpaper picture (`picture`) stays, because it belongs to this phone. Drafts are dropped. "Last saved" becomes the date of the backup.

**Restoring only the look** replaces text, colors, layout without sorting, and bars. If the look uses an imported font, it is added to yours, or yours is used if it holds the same files. Everything else stays.

**Second copies and other profiles.** Keys hold Android's number of the profile, which can differ on another phone:
`otherProfiles` lists the profiles that existed when the backup was saved, not every number found in the keys: keys stay after a profile is removed.
1. The main profile of the backup becomes the main profile here.
2. If all of `otherProfiles` also exist here, every key stays as it is, also those of profiles removed long ago. This is the same phone.
3. Otherwise, if the backup and this phone have exactly one other profile each, these two are matched.
4. All remaining keys are left out. The screen says how many apps that concerns, counting only profiles in `otherProfiles`: the others could not be set up again.

**Undo** brings back everything from before the restore, also after "only the look". Changes and openings since then are lost, so it needs a second tap that says so. It goes away once used, with the next restore (which gets its own), or after 7 days.

**Names on the page move at once** after restoring or undoing, because you asked for it. Everywhere else the rule stands that nothing moves while you look.

## The file

```
mrrobot-backup-2026-12-31.zip
  backup.json      marker, format 1, app version, date, profiles, checksums
  settings.json    as the app stores it, with its own version
  usage.json       the same
  fonts/<id>       the files of imported fonts, unchanged
```

```json
{
  "app": "io.github.zemalay.mrrobot", "format": 1,
  "versionCode": 20, "versionName": "0.16.0", "made": 1798722600000,
  "mainProfile": 0, "otherProfiles": [95],
  "settings": "<SHA-256>", "usage": "<SHA-256>"
}
```

- Settings and usage use the formats that exist, `settingsFormat` and `usageFormat`. A backup from an older version is therefore upgraded the same way as the app's own files.
- Font checksums are already in the settings. Fonts imported before 0.4.0 have none there; for those, `backup.json` gets a list `fonts` of id and checksum.
- `app` is the same in debug and benchmark builds, so a backup can be moved between them.
- `picture` is written as null.

## How it works

| Part | Change |
|---|---|
| `data/Settings.kt` | `TextPreset` gets `page: PresetPage? = null` with colors, bars and layout. `Settings` gets `backedUp: Long = 0`. Both have defaults, so the file version stays and no upgrade is needed. `valid()` also corrects the preset's layout |
| `rules/TextPresets.kt` | Red Shell, full; applying, comparing and choosing the one marked preset, with and without `page` |
| `data/Backup.kt` (new) | The manifest, reading and checking, matching profiles, restoring everything or the look. Works on streams and values without Android, so it can be tested on the Mac |
| `ui/Backups.kt` (new) | Files and Android: writes, reads, keeps the undo copy, applies. Runs in the app's scope, so a recreated activity does not stop it |
| `ui/Fonts.kt` | The checks of `import` become usable for a file from a backup. No second set of checks |
| `ui/Layers.kt` | `Draft` can also hold colors and bars; the opened backup waits here and survives rotation |
| `ui/Wallpaper.kt` | Switching the wallpaper on also reaches a full look that is being tried |
| `ui/HomeActivity.kt` | Two launchers, `CreateDocument` and `OpenDocument`; `change()` sends colors and bars to the draft while a full look is tried |
| `ui/settings/` | The new section, the restore screen, two save rows and the "text only" or "everything" line |

**Restoring, in this order,** so that stopping at any point leaves a working launcher:
1. The chosen file is copied to the cache folder and checked there. The original may be in a cloud and is not needed again.
2. The state now is written as a backup of its own to `noBackupFilesDir/undo.zip`, with the code that saves a backup. If that fails, for example without free space, nothing is restored.
3. Font files are copied to `fonts/`. A name that is taken by a different file gets a free one, and the settings follow. Existing files are not touched.
4. Settings are replaced and saved, then usage. If saving fails, the old values return to memory and to the files, and a message says so.
   If the app is stopped exactly between the two files, the new settings meet the old counts. This only affects sizes and sorting by use, and undo still brings everything back. Making both files change as one would need a check at every start, which is not worth it here.
5. Drafts are dropped, `apps.rename()` and `apps.rank()` run, and changed fonts are read anew.
6. Only then are font files deleted that nothing uses any more. If the app stops before that, the next start tidies them up, as it does today.

Undo is the same, with `undo.zip` as the file and no new undo copy. Fonts from a backup go through the existing crash guard, so a font that crashes the app is skipped at the next start.

## Steps

Each leaves a usable launcher.

**1. Backup, version 0.16.0.** The section with "preset" moved into it, saving, restoring, undo.
- [ ] Save, "reset everything", change names, pins and usage, restore: settings and usage are the same as before, and the page is pixel-identical
- [ ] A text file renamed to .zip, a cut-off ZIP, one changed byte, a foreign ZIP, a higher version code: each is refused with its message and changes nothing
- [ ] A page with an imported font comes back after the font was deleted; with that font removed from the ZIP, everything else comes back
- [ ] The app is stopped during a restore: it starts with either the old or the new settings, and undo works
- [ ] Undo brings back the state before, fonts included
- [ ] A backup of the installed app opens in the debug app, with `WhatsApp²` settings in place

**2. Full looks, version 0.17.0.**
- [ ] Existing presets do what they did, and an untouched page is pixel-identical to 0.16.0
- [ ] A full look shows at once and is kept only by "apply"; "cancel" returns colors, layout and bars, too
- [ ] A saved full look comes back exactly after switching to Red Shell, full
- [ ] Applying one keeps names, hidden and pinned apps, usage, sorting and the phone's wallpaper
- [ ] A backup made with 0.16.0 restores in 0.17.0

**For both:** cold start at most 500 ms, 95% of frames on time, APK at most 5.5 MB, the same two permissions, the new screens with largest text and TalkBack, one fresh review, README updated.

**Unit tests** only where D4 allows them: reading and refusing backups, matching profiles, and presets with and without `page`.

Installing on the phone, changing phone settings, commits and pushes are asked for separately, as always.

## Risks

| Risk | Answer |
|---|---|
| A new phone has no `WhatsApp²` yet when you restore | The screen says so first. Restore again after setting it up |
| An app's start screen is called differently on the new phone | Its settings wait and do no harm, as for apps that are not installed |
| Backups contain usage and app names | Said under "save backup…"; the file goes only where you put it |
| A cloud folder reports success before the file has arrived | The launcher cannot see that. It only reports what Android reports |
| No second phone to test with | Different profile numbers are covered by unit tests and an edited backup, and named as not tried on real hardware |

## Left to the builder

Wording, spacing, how the ZIP is read, names of classes and functions, and how the work is split between `Backup.kt` and `Backups.kt`.
