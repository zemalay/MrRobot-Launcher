<p align="center"><img src="docs/brand/logo-wordmark.webp" alt="Mr Robot" width="480"></p>

A light, text-only home screen for Android. No icons, no widgets, no ads, no internet access: just the names of your apps, A to Z.

Requires Android 8.0 or newer. In development; see the [design](docs/superpowers/specs/2026-12-27-mrrobot-launcher-design.md) for what is planned.

## Search

Swipe right on the page, or choose "search apps" in the launcher settings. Two letters are usually enough, and Enter opens the marked result.

| You type | You get |
|---|---|
| nothing | The five apps you open most |
| `goma` | Apps whose name starts with it or contains it, or whose words begin like that, such as Google Maps. Hidden apps are included and marked |
| `12*4.5` | The result, to copy |
| `g red shell` | A web search in your browser or search app |
| `:font` | The settings that mention it |

What you type is not stored. It leaves the app only when you start a web search.

## Settings

Long press an empty spot, or a name and then "launcher settings". You can change:

- **Text:** 38 built-in fonts, the phone's own or font files of yours, with search, filters and favorites; weight, size, letter spacing, line height, letter case, slanted, underline, strikethrough, ligatures and shadow
- **Single apps:** long press a name and then "appearance" to give that app its own font, weight, size, color and more. What you do not change follows the text settings, also when those change later
- **Layout:** names flow as before, or stand in 1 to 4 columns, to the left, right or in the center. Space between names, row height and all four edges can be set, and tried out before you apply them
- **Your own names:** hold a name and tap "rename". The app moves to its new place from A to Z, and the search finds it by both names. An app and its second copy are named separately
- **Uninstall:** in the same menu. Android asks first, every time. System apps have no such line
- **Hidden apps:** hold a name and tap "hide", or mark many at once in a list that also shows what you never opened from here. Hidden apps still run and notify you, and can be opened from that list or the search; it is not a lock
- **Pinned apps:** keep the names you need most on rows of their own at the top, in the order you like
- **Sorting:** by name, most used, last opened or newest, also reversed. The order changes only while the home screen is out of sight
- **Dynamic size:** the apps you open most get larger names, between a smallest and a largest size you choose. Off until you turn it on. Openings are counted on the phone only and fade with time; you can forget them, for one app or all, or let an app ignore them. Sizes change only while the home screen is out of sight
- **Presets:** eight built-in sets of all text settings, such as Red Shell and Cyberpunk. Save the current look as your own, and copy, rename or delete it. Colors stay as they are
- **Your own fonts:** .ttf and .otf files up to 10 MB, previewed before they are added; files of one family become one font with several weights. Rename, replace or delete them. A font that crashes the app is skipped at the next start
- **Colors:** text, accent and background
- **Wallpaper:** show your phone's wallpaper behind the names, live ones too, and dim it as much as you like. Or choose a picture, move, zoom and blur it, and the launcher sets it as the wallpaper of your home screen. A copy of that picture stays on the phone, without its place and camera data, until you change the wallpaper. Live wallpapers cannot be blurred
- **System bars:** hide the status bar, the navigation bar or both
- **Backup:** save your settings, names, counted openings and imported fonts to a ZIP file wherever you like, and restore all of it or only the look, also on another phone. The file is checked and its contents are shown first, and a restore can be undone for a week. The wallpaper picture is not part of it, and the file is not encrypted

Every change shows at once on your own page and can be reset. Text changes are kept only when you tap "apply"; until then you can compare or cancel them.

## Light, on purpose

| Promise | Limit | Measured |
|---|---|---|
| Release APK | 5.5 MB | 5.4 MB |
| Cold start to app names on screen, median | 500 ms | 327 and 409 ms |
| Returning home and scrolling, frames on time | 95% | More than 95% |
| Internet permission | None | None |
| Android permissions | Only those listed in `scripts/check-apk.sh` | Two: asking Android to uninstall an app, and setting the wallpaper you choose |

Measured on a Galaxy A55 (Android 17) with 200 names on the page, on 2026-12-28 with version 0.15.0, in two rounds; with the wallpaper on, it took 307 and 390 ms. Version 0.14.1 took 334 and 408 ms in the same session. Version 0.14.0 took 364 and 399 ms earlier that day, and version 0.13.1 took 412 and 403 ms. Version 0.12.0 took 315 ms earlier that day; with pinned names and the rest sorted by use, it took 306 ms then. While the search opens and takes three letters, 97% of frames are on time; it opens with about one late frame of 20 to 40 ms. Measured with version 0.11.1, whose plain page took 345 ms that day: returning home, and the following starts. With the largest built-in font and slant, underline and shadow on every name, the cold start is 395 ms; with five fonts, one for the page and four for single apps, it is 359 ms; with dynamic size and every app in use, it is 354 ms; with two columns, it is 344 ms. There is no limit for dragging a slider in the settings: every step draws all 200 names again, which takes about 35 ms for text size and 13 ms for spacing. The same version varies by up to 150 ms with what else the phone is doing. The first start after installing, or after changing the phone's language, takes about 3 seconds, because Android has to read every app's name once.

`scripts/check-apk.sh` checks size and permissions on every CI build.

## Build

Needs JDK 17 and the Android SDK.

```bash
./gradlew :app:assembleDebug
```

Release builds are signed when these Gradle properties are set, for example in `~/.gradle/gradle.properties`: `MRROBOT_STORE_FILE`, `MRROBOT_STORE_PASSWORD`, `MRROBOT_KEY_ALIAS`, `MRROBOT_KEY_PASSWORD`. Otherwise they are unsigned.

With an unlocked phone connected (Android 13 or newer), this regenerates the startup profile:

```bash
./gradlew :app:generateReleaseBaselineProfile
```

## Credit and license

JetBrains Mono, Fira Code, Google Sans Code, Cascadia Code, Geist Mono, Cascadia Mono, Victor Mono, Azeret Mono, Fragment Mono, DM Mono, Red Hat Mono, IBM Plex Mono, Space Mono, Share Tech Mono, Martian Mono, Oxanium, Chakra Petch, Rajdhani, Orbitron, Tomorrow, Exo 2, Electrolize, Michroma, Audiowide, VT323, Doto, Pixelify Sans, Silkscreen, Handjet, Space Grotesk, Inter, Outfit, Geist, Manrope, Plus Jakarta Sans, Urbanist and Atkinson Hyperlegible Next come unmodified from [Google Fonts](https://github.com/google/fonts), and [Departure Mono](https://github.com/rektdeckard/departure-mono) from its own repository. All are included under the SIL Open Font License 1.1; the licenses are in [app/src/main/assets/licenses](app/src/main/assets/licenses).

MrRobot Launcher began as a fork of [Last Launcher](https://github.com/SubhamTyagi/Last-Launcher) by Shubham Tyagi and has since been rewritten. The original code is in this repository's history.

Free software under the [GNU General Public License v3.0](LICENSE) or later.
