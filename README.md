<p align="center"><img src="docs/brand/logo-wordmark.webp" alt="Mr Robot" width="480"></p>

A light, text-only home screen for Android. No icons, no widgets, no ads, no internet access: just the names of your apps, A to Z.

Requires Android 8.0 or newer. In development; see the [design](docs/superpowers/specs/2026-12-27-mrrobot-launcher-design.md) for what is planned.

## Light, on purpose

| Promise | Limit | Measured |
|---|---|---|
| Release APK | 5 MB | 0.9 MB |
| Cold start to app names on screen, median | 500 ms | 347 ms |
| Returning home and scrolling, frames on time | 95% | More than 95% |
| Internet permission | None | None |

Measured on 2026-12-27 on a Galaxy A55 (Android 17) with 200 names on the page. The first start after installing, or after changing the phone's language, takes about 3 seconds, because Android has to read every app's name once.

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

MrRobot Launcher began as a fork of [Last Launcher](https://github.com/SubhamTyagi/Last-Launcher) by Shubham Tyagi and has since been rewritten. The original code is in this repository's history.

Free software under the [GNU General Public License v3.0](LICENSE) or later.
