# Layout: plan for spacing, columns and alignment

Status: **approved by Geovannio on 2026-12-28, with L1 to L6 as recommended.**

**All three steps were built on 2026-12-28 as version 0.8.0** and differ from this plan in these points:

| Here | Built | Why |
|---|---|---|
| Edges up to 120 dp on each side | The same, but together never more than half of the width | In a narrow window they could leave no room for names |
| Space between names up to 64 dp | The same, but in columns the gaps never take more than half of the width | The same reason |
| One baseline per row | On a flowing page without own sizes, a name of two lines is placed as before | That page must not change |
| The first visible name stays in view | It stays with the same name until you scroll by hand | Dragging a slider would otherwise move the page bit by bit |
| Rotation is checked on the phone | Checked later, with 0.11.1 | It needed a change to the phone's settings |

A long single word breaks in the middle when its column is too narrow, such as "Authenticat-or" in three columns.

This is phase 2 of the [approved preferences proposal](2026-12-28-advanced-preferences-analysis.md) (D1 to D7). It fills in what that left open and proposes to change four of its points: L1, L4, L5 and L6 below. Step 7 of typography waits.

## Decisions

| # | Question | Recommendation | Alternative |
|---|---|---|---|
| L1 | A name too wide for its column | Two lines, then "…", as on the page today | One line, then "…", as in the proposal. Every row stays the same height, but more names are cut |
| L2 | A to Z with several columns | Across, then down: A B, C D | Down each column first. With three screens of names, you scroll to the end of the first column and back up for the second |
| L3 | Trying a layout | A draft with apply, cancel and compare, shared with the text settings | At once, like colors. Less code, but no way back after moving several sliders |
| L4 | Vertical spacing | Row height only | Row height and a gap between rows. Two sliders for nearly the same thing, and taps in the gap do nothing |
| L5 | Unit for the edges | dp only | dp or % of the screen. Only matters when a look moves to another phone |
| L6 | Left out for now | Maximum width, vertical alignment, sorting by install date | Build all three now, as in the proposal |

About L6: maximum width only helps on tablets and in landscape. Vertical alignment does nothing on a page that scrolls, so it makes sense once you can hide apps. Sorting is not spacing, columns or alignment, and fits better with favorites. A to Z stays.

## What it means for this page

Calculated from the 111 names on the A55 (411 x 891 dp) with today's edges of 16 dp and gaps of 20 dp. Font widths are measured, but the page itself was not drawn. Second-copy marks and the phone's bold text setting are not included.

| JetBrains Mono, 22 sp | Length at 48 dp rows | Length at 36 dp rows | Names wider than their column |
|---|---|---|---|
| Flowing, as today | 2.6 screens | not calculated | 0 |
| One column | 6.0 screens | 4.5 screens | 0 |
| Two columns | 3.0 screens | 2.3 screens | 17 |
| Three columns | 2.0 screens | 1.5 screens | 46 |
| Four columns | 1.5 screens | not calculated | 85 |

- Names that take two lines make their row taller, so the column figures are the shortest possible.
- At 14 sp, two columns are too narrow for 2 names and three columns for 17.
- **Dynamic size and columns get in each other's way.** At 36 sp, about 7 letters fit in one of two columns. At 28 sp, about 10 do. The panel says so when both are on.
- Flowing stays the default: it is the shortest layout that never breaks a name.

## Settings

A new section, "layout", between "colors" and "bars".

| Setting | Values | Default | Note in the panel |
|---|---|---|---|
| Columns | flowing, 1, 2, 3, 4 | flowing | How many names do not fit on one line, when there are any |
| Alignment | left, center, right, spread | left | "Spread" is offered only for flowing names |
| Space between names | 8 to 64 dp | 20 | Not shown with one column |
| Row height | 32 to 96 dp | 48 | Below 48: small rows are harder to tap |
| Left edge, right edge | 0 to 120 dp | 16 | |
| Top edge | 0 to 400 dp | 0 | Starts the names lower, within reach of your thumb |
| Bottom edge | 0 to 200 dp | 0 | |

- "Spread" shares the spare room of a line between its names. The last line stays as it is.
- The four edges are folded under "+ more".
- Edges come on top of the room for the camera and the bars, which is always kept.
- Row height is a minimum. A larger name makes its own row taller.
- Each value can be reset alone, and "reset everything" covers them.
- Text presets leave the layout alone, as they do colors. Saving both together belongs to the looks phase.

**Red Shell:** 1 column, left, left edge 49 dp, row height 48 dp. It makes the page six screens long, so it is most useful once search or hidden apps exist.

## How it works

```kotlin
@Serializable
data class Layout(
    val columns: Int = 0,               // 0: names flow
    val align: Align = Align.START,     // START, CENTER, END, SPREAD
    val gap: Float = 20f, val rowHeight: Float = 48f,
    val left: Float = 16f, val right: Float = 16f, val top: Float = 0f, val bottom: Float = 0f,
)
```

- **Storage:** `Look` gets `layout: Layout = Layout()`. The defaults are today's fixed values, so older files read as the same page and no storage upgrade is needed. Values out of range are limited when read. An older version ignores the new field and drops it the next time it saves.
- **Placing:** `rules/PlaceNames.kt` is a pure function. It takes the sizes and baselines of the names, the layout and the width, and returns positions and the total height. One custom Compose `Layout` in `HomeScreen.kt` replaces `FlowRow` and calls it.
- **One baseline per row**, as now, so names of different sizes stand on the same line.
- **Tapping:** only the name reacts, not the empty rest of its row, so a long press on an empty spot still opens the settings. In columns, very short names get a tap area at least 48 dp wide.
- **Drafts:** `Layers` keeps one draft for the page. It holds only a `Style` today and would hold style and layout. Drafts for single apps stay as they are.
- **Scrolling:** when the layout changes, the first visible name stays in view.
- **Right-to-left languages:** left and right swap, as they do now.

## Steps

**1. Same page, new placing**
- [ ] Unit tests for `PlaceNames`, written first: flowing, spread, 1 to 4 columns, each alignment, a name wider than the page, mixed sizes on one baseline, no names
- [ ] The page draws through it
- Done when the five test pages, with and without own sizes, are pixel-identical to 0.7.0

**2. Settings with a draft**
- [ ] `Layout` in `Look`, with limits, and a test for reading old, new and out-of-range values
- [ ] The page draft holds style and layout; apply, cancel and compare cover both
- [ ] The section, its notes, search and reset
- Done when each value changes alone, cancel restores the page exactly, and Red Shell's layout can be set without code

**3. Check and measure**
- [ ] Fresh review and fixes
- [ ] On the phone: every mode with long names, dynamic size, own app styles, the "Aa" samples and both bars hidden
- [x] Rotation, and a cold start with two columns added to the benchmark
- [ ] README and this document
- Done when cold start is at most 500 ms, the APK at most 5 MB, no permission is added, and existing settings are unchanged

Large text and TalkBack need changes to phone settings, so they are asked for first or left to step 7. Commit, installation and push are asked for separately, as always.

## Risks

| Risk | Answer |
|---|---|
| Replacing `FlowRow` moves names by a pixel through rounding | Step 1 changes nothing else, so the picture comparison shows it at once |
| One draft for text and layout touches working code | The existing draft tests on the phone run again: apply, cancel, compare, back, single apps |
| 200 names placed again on every slider step | Names are not measured again unless their column width changes; dragging is checked on the phone |
