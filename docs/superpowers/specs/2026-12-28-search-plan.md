# `>_` search: plan

Status: **approved by Geovannio on 2026-12-28, with S1 to S7 as recommended.**

**All three steps were built on 2026-12-28 as version 0.13.0** and differ from this plan in these points:

| Here | Built | Why |
|---|---|---|
| `:font` shows the settings that match | One line, "settings: font", which opens the settings with the matching ones and their controls | The same number of taps, and no second list of settings |
| The swipe opens when it goes more sideways than up or down | It has to go clearly to the right, at most about 27 degrees up or down | Steeper movements belong to scrolling |
| Enter opens the best match | Not while nothing is typed | Five apps are shown then, but none was asked for |
| | `g fi` also finds apps such as Google Fit, below the web search | Otherwise their names could not be typed with a space |
| | Back from a result's app menu leads to the page, not to the search | Like the app menu everywhere else |
| Back closes the search and the keyboard at once | Proven on Android 17. Android 8 to 15 get it in another way, which was not tried | No such phone here |

**Results on the phone:** three kinds of page are pixel-identical to 0.12.0. Cold start, measured in turns: 407 ms with 0.12.0, 415 ms with 0.13.0. Scrolling 200 names: 95% of frames almost 7 ms ahead of time. APK 5,370,558 bytes, no new permission. 144 unit tests pass.

**The limit of 95% of frames on time while opening and typing** is met without a screen reader: 96.9% of 384 frames, and 95.4% while closing (measured with 0.13.1). It is missed in the benchmark (P95 17 to 22 ms late), which reads the screen like a screen reader and makes the app describe all names again. Preparing the names beforehand, reusing the result list and sparing the page a second look brought nothing measurable; only the first was kept.

**Where the late frames come from:** a system trace shows two causes.
- The 50 ms reported for 0.13.0 were Android's graphics driver compiling a drawing program (22 to 30 ms). It keeps the result only if the app still draws a few seconds later. The measurement restarted the app before that, so it paid each time; in daily use it is rare.
- What remains is about one late frame when a panel opens, 20 to 40 ms: some 14 ms of work to build it, then up to 10 ms to ask for the keyboard. The work is spread over many small steps, the largest of the app's own below 1 ms. Keeping a panel ready out of sight would avoid part of it, but cost memory and a slower start, so it stays.

**Seen on the way:** holding a finger on a name draws all names again to mark it, which takes 7 to 18 ms with 200 names.

**Checked with 0.13.1:** the largest text size, rotation with typed text, the phone held sideways and TalkBack. Two flaws were found and fixed: held sideways, a long list of results ran under the clock; and TalkBack began with the result farthest from the field. It now begins at the field and goes on with the best result.

**Not checked:** an app that fails to open, Android 8 to 15.

**Known:** `1.000*3` is 3, because a point is a decimal point, also for those who use it for thousands.

The prompt was approved in the [design](2026-12-27-mrrobot-launcher-design.md) on 2026-12-27 and brought forward in D7. This plan fills in what was still open. The page itself does not change: A to Z, names stay in place.

## Decisions

| # | Question | Recommendation | Alternative |
|---|---|---|---|
| S1 | How to open it | **Swipe right on the page**, as in the approved design and in Last Launcher. Also a line "search apps" in the launcher settings, for TalkBack and for anyone who doesn't know the swipe | Tap on empty space. Faster, but a centered page has empty space beside every line, so it would open by accident. Swipe up, as in ap15, is taken by scrolling |
| S2 | Where you type | **At the bottom, right above the keyboard, with the best match directly above it.** The field never moves while the list grows and shrinks, and the best match is closest to your thumb | Field on top, results below it, as sketched in the design. Reads more naturally, but needs a panel of fixed height, or the field jumps with every letter |
| S3 | Before you type | **Your five most used apps**, never hidden ones. Search is then also the quickest way to those five | Only the empty field. Calmer, and nobody looking on sees what you use |
| S4 | One match left | **Enter opens it.** It does not open by itself | Opens by itself. Saves one tap, but a typing mistake opens the wrong app, and letters you still type land in it |
| S5 | Web search | **`g words`**, handed to the search app or browser you choose in Android. If no app matches, a line offers the same for a tap, but Enter does nothing there | A fixed search engine. No choice to make the first time, but the launcher then picks a company for you |
| S6 | Settings and sums | **Both, as approved:** `:font` and `12*4.5`. Each is a step of its own and can be dropped | Apps only. About half the work. The settings already have a search field |
| S7 | "open" in the list of hidden apps | **Keep it.** Search only helps when you remember the name; the list also helps when you don't | Remove it, as the hidden apps plan intended once search exists |

## What you see

```
   …  Maps  Meet  Messages  …          the page stays visible

 ─────────────────────────────────
    Firewall               hidden
    Files
    Firefox                            Enter opens this one
 >_ fi|
 ┌───────────────────────────────┐
 │           keyboard            │
```

(The app names here are examples.)

| You type | You get |
|---|---|
| nothing | Your five most used apps |
| `fi` | Matching apps, hidden ones marked "hidden" |
| `12*4.5` | `= 54`; a tap or Enter copies it |
| `g red shell font` | Web search for "red shell font" |
| `:font` | Settings that match; the first one opens with Enter |

- A tap opens an app, and holding it opens its app menu. That is the quick way to bring a hidden app back.
- Back, the home button or a tap on the page closes the search. It also closes when an app opens, so you come back to your page. If an app can't be opened, the search stays.
- Rotating the phone keeps what you typed.

## How apps are found

Four groups, in this order. Inside a group the most used come first, then A to Z.

1. The name starts with it: `fi` finds **Fi**refox
2. A word in the name starts with it: `maps` finds Organic **Maps**
3. It stands somewhere in the name: `tube` finds You**Tube**
4. Beginnings of words: `goma` finds **Go**ogle **Ma**ps

Capitals and accents don't matter.

**Tested with the 107 different app names on your phone,** without using how often you open them:

| Letters typed | Apps among the best five | Apps in first place |
|---|---|---|
| 1 | 74 of 107 | not counted |
| 2 | **107 of 107** | 73 of 107 |
| 3 | 107 of 107 | 88 of 107 |

So two letters bring every app within reach. Accepting letters scattered anywhere in the name found nothing sooner, but doubled the number of results for two letters (median 8 instead of 4), so that is left out.

## Rules

- **Hidden apps** appear like all others, with the mark. Hidden is still not locked.
- An app and its second copy (²) are two results. Apps of a paused profile are dimmed, as on the page.
- Opening from search counts as use, like a tap on the page. Sizes and order on the page still change only while home is out of sight.
- The five apps shown at the start use the same fixed ranking, so they don't move while you look.
- With no app opened yet, only the empty field is shown.
- Results use the font of the launcher's panels, not your page's font and sizes, so rows keep their height.
- **Sums:** `+ - * / ( )`, with point or comma for decimals. Something like `7` or `7-` is not a sum, so it finds apps.
- **Nothing is stored:** no search history. Words leave the phone only through a web search you start yourself.
- The swipe must start a little away from the screen's left edge, because the edge belongs to Android's back gesture.

## How it works

```kotlin
// prompt/: plain Kotlin, no Android
sealed interface Result {
    data class App(val entry: Entry, val hidden: Boolean) : Result
    data class Sum(val value: String) : Result
    data class Web(val words: String, val byEnter: Boolean) : Result
    data class Setting(val words: String) : Result
}
class AppIndex(apps: List<Entry>)                                // names prepared once, not at every letter
fun AppIndex.find(typed: String, mostUsed: List<String>, hidden: Set<String>): List<Result.App>
fun sum(typed: String): String?                                  // null when it is not a sum
```

- **`Layer.Prompt`** joins the app menu and the settings in `Layers`, so back, home, rotation and "only one thing open" already work. What was typed is held in `Layers`, never in a file.
- **The swipe** sits on the page beside its long press. It opens once a finger has gone 64 dp to the right and more sideways than up or down; scrolling, tapping and holding a name keep working as they do.
- **`Panel`** already sits above the keyboard and grows upwards, which is what S2 needs.
- **`:font`** opens the existing settings search with the word filled in. No second list of settings.
- **App menu from a result:** the menu now remembers where a name stood on the page. A result has no such place, so "appearance" has to look it up by the app, or not scroll when the app is hidden.
- **The panel's font** is loaded when the first panel opens. For search it is loaded once the page is drawn, so the field is there with the keyboard.
- **No new permission, no internet access,** nothing in the settings file.

## Steps

**1. Find and open apps**
- [x] Unit tests first: each group and its order, accents, two words, second copies, hidden apps, no match, empty input
- [x] Swipe, field with keyboard, results, Enter, app menu, line in the settings
- Done when every app on the phone, hidden ones included, can be opened from search, and scrolling, tapping and holding on the page work as in 0.12.0

**2. Settings, web and sums**
- [x] Unit tests first: sums with brackets, decimals, division by zero and unfinished input; what counts as `g` and `:`
- [x] The three kinds of result
- Done when Enter never sends typed words to the web unless they began with `g`

**3. Check and measure**
- [x] Fresh review and fixes
- [x] On the phone, in the test app: back with the keyboard open, fast typing, 200 names (an app that can't be opened: see "Not checked")
- [x] Benchmark for opening the search and typing; page pictures compared with 0.12.0
- [x] README and this document
- Done when 95% of frames are on time while opening and typing, the cold start is at most 500 ms, the APK at most 5.5 MB (now 5.35), and no permission is added

All of it becomes version 0.13.0 on a new branch from `apps-1`. Commit, installation and push are asked for separately, as always.

## Left out, with reasons

| What | Reason |
|---|---|
| Contacts, files, messages | Each needs a permission |
| Search suggestions from the web | Needs internet access |
| Chinese names by pinyin | In the design, but no use for it on your phone. Can be added to `AppIndex` later |
| Shortcuts inside apps, such as "new message" | Comes with app shortcuts in the app menu |
| `>_` as a name on the page | The swipe and the line in the settings do the same without changing the page |
| Swipe left and swipe down | Swipe down stays reserved for notifications, swipe left is free |

## Risks

| Risk | Answer |
|---|---|
| Android uses the first back only to close the keyboard, so closing the search takes two | The search should close together with the keyboard. To be proven on your phone; if it is unreliable, back stays at two |
| The swipe disturbs scrolling | Direction decides once per touch; the scrolling benchmark is repeated |
| First letters are lost while the keyboard opens | The field has the focus before the keyboard appears; tested with fast typing |
| Android asks which app should search the web every time | It offers "always". Checked on your phone, where Chrome, Brave and Google can all do it |
| Little room when the phone is held sideways | The field and at least the best match must stay visible; the rest scrolls |
