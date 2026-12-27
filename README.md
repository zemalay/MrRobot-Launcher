<p align="center"><img src="docs/brand/logo-wordmark.webp" alt="Mr Robot" width="480"></p>

A light, text-only home screen for Android. No icons, no widgets, no ads, no internet access: just the names of your apps, A to Z.

Requires Android 8.0 or newer. In development; see the [design](docs/superpowers/specs/2026-12-27-mrrobot-launcher-design.md) for what is planned.

## Settings

Long press an empty spot, or a name and then "launcher settings". You can change:

- **Text:** the phone's font, JetBrains Mono, VT323 or a font file of your own; size, weight, letter spacing, upper or lower case, shadow
- **Colors:** text, accent and background; a see-through background shows your wallpaper
- **System bars:** hide the status bar, the navigation bar or both

Every change shows at once and can be reset. Nothing changes until you change it.

## Light, on purpose

| Promise | Limit | Measured |
|---|---|---|
| Release APK | 5 MB | 1.5 MB |
| Cold start to app names on screen, median | 500 ms | 326 ms |
| Returning home and scrolling, frames on time | 95% | More than 95% |
| Internet permission | None | None |

Measured on a Galaxy A55 (Android 17) with 200 names on the page: size and cold start on 2026-12-28 with version 0.2.0, scrolling on 2026-12-27 with version 0.1.0. With a bundled font and every kind of setting changed, the cold start is 329 ms. The first start after installing, or after changing the phone's language, takes about 3 seconds, because Android has to read every app's name once.

`scripts/check-apk.sh` checks size and permissions on every CI build.

## Build

Needs JDK 17 and the Android SDK.

```bash
./gradlew :app:assembleDebug
```

Release builds are signed when these Gradle properties are set, for example in `~/.gradle/gradle.properties`: `MRROBOT_STORE_FILE`, `MRROBOT_STORE_PASSWORD`, `MRROBOT_KEY_ALIAS`, `MRROBOT_KEY_PASSWORD`. Otherwise they are unsigned.

With an unlocked phone connected (Android 13 or newer, with enough apps to fill more than one screen), this regenerates the startup profile:

```bash
./gradlew :app:generateReleaseBaselineProfile
```

## Credit and license

[JetBrains Mono](https://github.com/JetBrains/JetBrainsMono) and [VT323](https://fonts.google.com/specimen/VT323) are included under the SIL Open Font License 1.1; the licenses are in [app/src/main/assets/licenses](app/src/main/assets/licenses).

MrRobot Launcher began as a fork of [Last Launcher](https://github.com/SubhamTyagi/Last-Launcher) by Shubham Tyagi and has since been rewritten. The original code is in this repository's history.

Free software under the [GNU General Public License v3.0](LICENSE) or later.
