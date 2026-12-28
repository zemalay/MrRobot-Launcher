# Wallpaper, dim and blur: design

Status: **approved by Geovannio on 2026-12-28, W1 to W4 as recommended and W5 with a screen to move and zoom.** Branch: `wallpaper-1`, on `master` at 0.14.1.

**Built and tried on a Galaxy A55 (Android 17) on 2026-12-28 as version 0.15.0.** Builds, 158 unit tests and the APK check pass (5.4 MB, one new permission). It is as fast as 0.14.1. It differs from this design in these points:
- The screen size comes from the display, not from the window, because setting the wallpaper goes on without one.
- The longest side of a picture is limited to 8192 pixels, besides the 8 megapixels.
- A blur that is still waiting is dropped if someone else's wallpaper was set meanwhile.
- The page replaces what was drawn before instead of drawing over it. Android does not clear a window that was solid when it opened, so closed panels stayed visible behind a see-through page.

**Known:** in dark mode, Samsung can dim wallpapers by itself (by 23% on this phone). The preview does not, so it looks brighter than the result.

**Added after 0.15.0, for TalkBack:** the picture can be moved with TalkBack's actions, and leaving the framing screen returns to the row it was opened from. A number field gives up the keyboard when TalkBack moves on; before, TalkBack could go through the same rows twice. The largest text needed no change.

**Not checked:** choosing a live wallpaper, a phone held sideways, other phones and Android 8 to 16.

**Why:** the launcher can already show the phone's wallpaper, but only after you lower the opacity of the background color, and nothing says so before. This makes it a setting you can find, and adds blur.

**Not wanted:** a wallpaper of our own, blur on live wallpapers, or a slower page. After updating, nothing looks different until you change something.

## Approaches

| Approach | Trade-off | |
|---|---|---|
| **Blur, then set:** you pick a picture, the launcher blurs it and sets it as the home wallpaper | Nothing to draw afterwards, works from Android 8. One new permission, and it replaces the wallpaper | **Picked by Geovannio** |
| Blur inside the app | No permission, but up to about 10 MB of memory, and the launcher draws the picture itself | |
| Android's own blur behind a window | Would cover live wallpapers too, but the A55 reports `Blur supported on device: false` | |
| Blur the current wallpaper | Not possible: reading it fails since Android 14 without access to all files | |

## Decisions

Decided by Geovannio: an on/off switch, a dim slider, a picker, no wallpaper of our own, and the blur approach above. The rest were my recommendations:

| # | Question | Recommendation | Alternative |
|---|---|---|---|
| W1 | Permission `SET_WALLPAPER`, the app's second | **Add it.** Granted without a dialog. It cannot read the wallpaper | None: the picked approach needs it |
| W2 | Lock screen | **Stays as it is.** Only the home wallpaper is set | Set both |
| W3 | Opacity in the background color picker | **Remove it there.** Dim is the same value, and two sliders for one thing were already rejected for the layout (L4) | Keep both |
| W4 | "choose wallpaper…", which opens Android's list of apps | **Replaced** by "choose picture…" and "live wallpaper…". On the A55 that list held only Google Photos and the live wallpapers | Keep it as a third line |
| W5 | Which part of the picture | **You move and zoom it on a screen of its own** (Geovannio's choice) | The middle, cut to the shape of the screen. Less work, but poor for off-center pictures |

**The wallpaper you have now cannot be brought back by the launcher,** because it may not read it. The line under "choose picture…" says so before you pick.

## What you see

In settings > colors:

```
 background color   #000000
 [x] wallpaper
 dim                           60 %
 [-] ──────────●─────── [+]
 choose picture…
   replaces the wallpaper of your home screen
   move and zoom…
 blur                          20 %
 [-] ───●────────────── [+]
 live wallpaper…
```

| Row | Shown | What it does |
|---|---|---|
| wallpaper | Always | Off: the background is solid. On: starts at 60% dim |
| dim | When on | 0 to 99%. How much of the background color covers the wallpaper |
| choose picture… | Always | Android's photo picker, then the screen to move and zoom. Afterwards the wallpaper is on |
| move and zoom… | Like blur | The same screen again, with the picture where you left it |
| blur | When on, and the wallpaper is still the picture chosen here | 0 to 100%, starts at 0 |
| live wallpaper… | Always | Android's live wallpaper list. Afterwards the wallpaper is on, if a new one was set |

**Move and zoom** fills the whole screen, under hidden bars:

```
 ┌──────────────────────┐
 │                      │
 │   the picture,       │
 │   drag and pinch     │
 │                      │
 │ [-]  zoom 1.4x  [+]  │
 │ cancel      use this │
 └──────────────────────┘
```

- It starts in the middle, just large enough to fill the screen, and goes up to 4x. The picture always fills the screen: no empty edges.
- "Use this" sets the wallpaper with the current blur. Cancel and back change nothing, and a newly picked picture is forgotten.
- [-] and [+] are there for screen readers and for one hand. With a screen reader, the position stays in the middle or where it was.

**In the settings:**

- **Blur shows on the page while you drag.** The wallpaper is set half a second after the last change, or at once when you leave the settings. Dragging, [+] and typing then all work the same way.
- **Off does not remove the wallpaper from the phone;** the launcher only covers it. "Reset everything" turns it off as well.
- **Failure:** a file that is not a readable picture, or a phone where wallpapers are locked by its administrator, gives a short message and changes nothing.

## How it works

**Dim and the switch need no new stored value.** Both are views of the opacity in `Colors.background`: 100% opaque is off, less is on. Existing see-through backgrounds therefore show up as "on" with the right dim. `applyToWindow` stays as it is.

- Resetting dim returns to 60%, not to "off".
- `set_background` reads and changes only the color, so resetting it keeps the dim.

**One new stored value:** `Settings.picture: Picture? = null`, with `Picture(blur: Int, wallpaperId: Int, crop: Crop)`. `Crop` holds the center and the zoom as shares of the picture, so it does not depend on the screen's size. It is not part of `Look`: changing it has an effect outside the app, and a saved look must not replace a wallpaper. Older files read as before.

**Knowing it is still ours:** Android gives every wallpaper a new ID. If `getWallpaperId(FLAG_SYSTEM)` differs from the stored one, you changed the wallpaper elsewhere. The blur row then goes away and our copy is deleted, so blur never overwrites a wallpaper you set yourself.

**New file `ui/Wallpaper.kt`**, next to `Fonts.kt` and owned by `MrRobotApp`:

| Step | Detail |
|---|---|
| Read | Off the main thread, scaled down to at most 8 megapixels, turned the right way up |
| Keep | The whole picture at that size in `noBackupFilesDir`, without place or camera data. One file, replaced by the next picture only after "use this" |
| Cut | A pure function turns `Crop`, picture size and screen size into the visible part |
| Blur | Scale down, three box blurs, scale up. Plain Kotlin, the same on every Android version, no library |
| Set | `setBitmap(…, FLAG_SYSTEM)`, then store the ID and the blur. An older, unfinished request is dropped |

**Preview:** while a new blur waits to be set, `HomeScreen` draws the small blurred picture under the background color. It is released once the wallpaper has been set and the settings are closed.

**Move and zoom** is a new layer in `Layers`, drawn by a new file `ui/FramingScreen.kt`. It survives turning the phone. The wallpaper is always made for the upright screen; on a phone held sideways, the picture is framed in that shape in the middle.

**Also touched:** `SettingsList.kt` (rows, two tasks, one control for blur), `Panel.kt` (blur row, summary), `rules/Cut.kt` and `rules/Blur.kt` (new), `ColorPicker.kt` (opacity optional), `HomeActivity.kt` (two pickers), `Settings.kt`, `strings.xml`, the manifest, `check-apk.sh` (allow the permission) and `README.md`.

## Steps

1. **Switch, dim and live wallpaper.** No permission yet. Done when old settings show the same page, and off and on work with a static and a live wallpaper.
2. **Picture, move and zoom.** Done when the wallpaper shows the same part as the screen did, also for a photo taken sideways.
3. **Blur.** Done when blur can go up and back down to the sharp picture, survives a restart, and disappears after changing the wallpaper elsewhere.
4. **Check and measure on the A55.** Done when the cold start is at most 500 ms, the APK at most 5.5 MB, scrolling keeps 95% of frames on time, and no other permission is added.

All of it becomes version 0.15.0. New unit tests only for reading the stored value; more only if you ask. **Checking step 2 already replaces the wallpaper on your phone,** so I ask before that. Commit, installation and push are asked for separately, as always.

## Risks

| Risk | Answer |
|---|---|
| A new wallpaper changes Android's theme colors, which can restart the page while the settings are open | Setting runs outside the activity, and the open panel already survives a restart. Checked on the phone |
| The page flickers when the preview gives way to the real wallpaper | The preview stays until the settings close |
| Samsung handles the lock screen or the ID differently. I only read Android's own code, version 13 for the lock screen | Checked first in step 2 |
| Stripes in dark, blurred areas | Looked at with a dark picture; fine noise is added if needed |
| Roughly 45 MB of memory for a moment while a picture is set, about 20 MB while it is blurred (calculated) | Freed when the settings close; nothing is kept while you use the page |
| Android cuts the picture again, so another part shows | It gets exactly the size of the screen. Checked in step 2 |
| Live wallpaper behind the launcher uses battery | It is Android's and your choice; off by default |
| Grey names on a bright picture | Starts at 60% dim; text color and shadow are there already |
