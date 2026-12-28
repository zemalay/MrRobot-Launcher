# Hidden apps, pinned apps and sorting: plan

Status: **approved by Geovannio on 2026-12-28, with H1 to H8 as recommended.**

**All four steps were built on 2026-12-28 as version 0.12.0** and differ from this plan in these points:

| Here | Built | Why |
|---|---|---|
| A line below "hide" says afterwards where to find the app | The line is always there | The menu would grow and move "hide" away from a second tap |
| "show all" stands in the list when something is hidden | Always there, grey when nothing is | The same reason |
| Filter "never opened" | "not opened", with a note that only openings from this launcher count | An app opened from a notification is not counted |
| A shown app leaves the list "hidden" | It stays until you search or filter anew | A slip can be undone |
| When the order changes, the page goes to its start | When you change the sorting, and on coming back if sorting by use or last opened changed the order | A to Z keeps its place |
| Reversed | Only turns apps that have something to sort by; those never opened, or with no known date, stay last. Equal ones stay A to Z | |
| Pins apply at once | An app that was installed while the page is visible takes its pinned place on the next return | Nothing may move in sight |
| "forget" removes the counts | It also starts the "not opened since" date anew | The old date would be wrong |

This is part of phase 3 of the [approved preferences proposal](2026-12-28-advanced-preferences-analysis.md) (D1 to D7), plus the sorting that phases 2 and 4 left over. It keeps your choice for the page: **A to Z, names stay in place.** After updating, nothing looks different until you hide, pin or sort something.

**Results on the phone:** six kinds of page without the new settings are pixel-identical to 0.11.1. Cold start, measured in turns: 306 and 308 ms with 0.11.1, 315 and 314 ms with 0.12.0, 306 ms sorted by use with pins. Scrolling 200 names: 95% of frames more than 8 ms ahead of time. APK 5,351,718 bytes, no new permission. Installing an app while the page is visible moves nothing.

**Checked later, with 0.13.1:** the menu and the lists at the largest text size, on a phone held sideways, and with TalkBack.

**Not checked:** returning home by measurement (it needs the measuring build as home app).

## Decisions

| # | Question | Recommendation | Alternative |
|---|---|---|---|
| H1 | Favorites | Build **pin to top** now. The favorite label comes with the rule editor, as decided in D6: until rules exist it would do nothing. The word "favorites" also already means fonts in the font list | One thing: a favorite always stands at the top. Simpler, but rules could later not use the label without also moving the app |
| H2 | A pinned app | **Moves** to the top. Each app is on the page once | Shown at the top and in its A to Z place. Nothing is missing from the alphabet, but the page gets longer and a name appears twice |
| H3 | Where pinned names stand | **On rows of their own**, then A to Z starts on a new row | In one flow with the rest. Saves up to one row, but each new pin shifts every line below |
| H4 | Order of pinned names | **As you pinned them**, changed with up and down buttons in the settings | A to Z. No buttons needed, but your most important app may stand third |
| H5 | How to hide | **In the app menu, and a checklist in the settings.** With 110 apps, one at a time is too slow | App menu only. Half the work, enough if you hide five apps |
| H6 | Hiding unused apps by itself | **No.** The checklist shows which apps were never opened, and you decide | A switch "hide what was not opened for 30 days". Names would disappear on their own, and counting only began on 2026-12-28. It fits the rule editor better |
| H7 | Sort choices | **Name, most used, last opened, newest installed**, each can be reversed. Name stays the default | Name and most used only. Two fewer to test, but the other two need almost no code more |
| H8 | "Reset everything" | Sorting goes back to A to Z and pins are removed. **Hidden apps stay hidden**, because they may be hidden for a reason; "show all" is one tap in their list | Everything, hidden apps included |

## What you see

The app menu gets two lines:

```
 >_ GitHub
 app info
 appearance
 [ ] pin to top
 [ ] hide
 launcher settings
```

- Both work at once, with no "apply".
- **Hide:** the name leaves the page, but the menu stays open. A tap on `[x] hide` brings it back, so a slip is undone in place. The line below says where to find the app later.
- Settings get a section "apps", between "layout" and "bars":

```
 >_ apps                                2 pinned, 14 hidden

 pinned
   GitHub                               [^] [v] [remove]
   WhatsApp                             [^] [v] [remove]

 hidden apps                            14 >
```

- "hidden apps" opens the checklist: every app, A to Z, with a search field and a filter `(x) all  ( ) hidden  ( ) never opened`. "Show all" stands at the end, with a second tap to confirm.
- "Never opened" says since when: "not opened since 28 Dec". Apps installed later count from their installation.
- Sorting stands in "layout", so it is tried out with apply, cancel and compare like columns:

```
 sort by     (x) name  ( ) most used  ( ) last opened  ( ) newest
 [ ] reversed
```

## What it means for your page

Estimated from the 2.6 screens that 111 flowing names took in the layout plan, in proportion:

| Hidden | Names left of 110 | Length |
|---|---|---|
| 0 | 110 | 2.6 screens |
| 30 | 80 | 1.9 screens |
| 50 | 60 | 1.4 screens |
| 68 | 42 | 1 screen, no scrolling |

**Sorting by use or by last opened gives up "names stay in place".** The order then changes each time you come back, though never while you look at it. The panel says so. Pins and dynamic size bring your most used apps forward and keep the alphabet, so I would try those first.

## Rules

- **Hidden is not locked.** The app still runs, notifies and opens from everywhere else. The panel does not promise privacy.
- A hidden app can be opened from the checklist until the `>_` search exists, which will find hidden apps and mark them.
- Hidden apps keep their style and their counted openings, but do not count as "in use" for dynamic size, as already approved. The others get their new sizes the next time home is out of sight.
- An app and its second copy (²) are hidden and pinned separately.
- Hiding a pinned app takes it off the page and keeps its pin. Shown again, it is back at the top.
- An uninstalled app stays hidden or pinned if it returns. It is not listed or counted meanwhile.
- If an update renames an app's start screen, the app counts as new and shows up again. Rare, and better than losing it.
- With every app hidden the page is empty; a long press still opens the settings.
- "Most used" uses the same fading score as dynamic size. Apps not in use follow A to Z. "Last opened" puts never-opened apps last, also A to Z.
- Reversed turns only the sorted part around. Pins stay on top.
- A newly installed app takes its sorted place once home is out of sight, as now.

## How it works

```kotlin
data class Settings(
    …
    val hidden: Set<String> = emptySet(),    // by EntryKey.encode()
    val pinned: List<String> = emptyList(),  // the order is the order on the page
)
data class PageLayout(…, val sort: SortBy = SortBy.NAME, val reversed: Boolean = false)
enum class SortBy { NAME, USE, LAST_OPENED, INSTALLED }
```

- **Not in `AppSettings`**, where the proposal had them: pins need an order, and an app that follows the page in everything has no entry there. `Settings.favorites` stays what it is, a set of fonts.
- **Sorting in `PageLayout`** gets draft, compare, reset and limits without new code, and a saved look will later hold it.
- **No storage upgrade.** Older files read as nothing hidden, nothing pinned, A to Z. An older version of the app would show hidden apps again and forget them when it saves.
- **`rules/Arrange.kt`**, a pure function: entries, hidden, pinned, sort and ranks in; pinned and other names out. A to Z keeps the order that `AppRepository` delivers, so today's page cannot change.
- **When the order changes:** `AppRepository` already ranks by use only while home is out of sight. The order is fixed at the same moment. Without that, "newest" would put an app installed while you look at the page at the front.
- **`placeNames`** gets the number of pinned names and starts a new row after them, in flowing and in columns.
- **The place on a scrolled page:** `KeptPlace` follows names by their number, which would be a different app after sorting. When the order changes, the page goes to its start.
- **Start:** hidden names are not drawn, so a page with many of them has less to do. "Most used" and "last opened" wait for the counts, as dynamic size does now (354 ms).

## Steps

**1. Hide**
- [x] Unit tests first: `arrange` with hidden apps, second copies and missing apps; reading old and new files; hidden apps are not "in use"
- [x] App menu, section "apps", checklist with search and filters
- Done when an app can be hidden and brought back from both places, survives a restart, and a page with nothing hidden is pixel-identical to 0.11.1

**2. Pin**
- [x] Unit tests first: order, hidden and pinned, the new row in flowing and in 1 to 4 columns with each alignment
- [x] App menu, up, down and remove
- Done when pins keep their order after a restart and the names below stay in A to Z

**3. Sort**
- [x] Unit tests first: each choice, reversed, equal scores, no data, an app installed while the page is visible
- [x] Settings in "layout", with apply, cancel and compare
- Done when nothing moves while home is visible, and cancel restores the page exactly

**4. Check and measure**
- [x] Fresh review and fixes
- [x] On the phone: dynamic size, own app styles, columns, a scrolled page, everything hidden
- [x] A cold start sorted by use with pins added to the benchmark
- [x] README and this document
- Done when the cold start is at most 500 ms, the APK at most 5.5 MB, no permission is added, and existing settings are unchanged

All of it becomes version 0.12.0 on a new branch. Commit, installation and push are asked for separately, as always.

## Left out, with reasons

| What | Reason |
|---|---|
| Uninstall in the app menu | Android asks for one more permission (`REQUEST_DELETE_PACKAGES`), and "no permission is added" is a limit so far. "app info" has the button, one tap further |
| Renaming apps | Not part of this request. It changes the A to Z place and needs its own rules |
| Vertical alignment | The layout plan put it off until apps can be hidden. "Top edge" already moves a short page down, by hand |
| Favorite label, hiding by rule | With the rule editor (H1, H6) |
| Password for hidden apps | Would promise a protection that a launcher cannot give |
| Dragging pinned names into order | The buttons also work with TalkBack and need less code |

## Risks

| Risk | Answer |
|---|---|
| An app is hidden and forgotten | The menu stays open for a second tap, the settings show the number, and settings search finds "hidden" |
| The order moves under your finger | It is fixed only while home is out of sight; tested with an installation while the page is visible |
| The new row for pins moves the A to Z names of other pages | Without pins, `placeNames` must return the same positions; the existing tests and the picture comparison cover it |
| Six menu lines at the largest text size | Checked in the test app with a picture; changing the phone's text size is asked for first |
