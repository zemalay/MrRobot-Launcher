# MrRobot Launcher Phase 1: Foundation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the old app with a Kotlin + Compose home app that lists and opens every app A to Z, and prove it meets the light budgets.

**Architecture:** One `:app` module with an `apps` package (what is installed, through `LauncherApps`) and a `ui` package (one activity, Compose foundation only), wired by hand in the `Application` class. A `:baselineprofile` module generates the startup profile and runs the benchmarks. Nothing is stored yet.

**Tech Stack:** Kotlin 2.5.0, Compose BOM 2026.12.00, AGP 9.5.3, Gradle 9.6.0, JDK 17.

**Spec:** `docs/superpowers/specs/2026-12-27-mrrobot-launcher-design.md`

## Global Constraints

- minSdk 26, compileSdk 37.2 (Compose 1.13.1 needs at least 37.1), targetSdk 37.
- Application ID, namespace and package: `io.github.zemalay.mrrobot`. App label: `MrRobot Launcher`.
- Do not apply `org.jetbrains.kotlin.android`; AGP 9 has Kotlin built in.
- Runtime dependencies: Compose `foundation`, `activity-compose` 1.13.1, `lifecycle-runtime-compose` 2.11.1, `profileinstaller` 1.4.1. No Material, Hilt, navigation or Room.
- No `INTERNET` and no `QUERY_ALL_PACKAGES` permission.
- Release APK at most 5 MB (5,242,880 bytes).
- Background `#000000`, names `#8F8C8C`, accent `#FF0000`, system monospace font.
- No automated tests; each task ends with a check on the phone (Galaxy A55, Android 17, 120 Hz).
- Commit only when Geovannio asks. No AI attribution in commits or pull requests.
- The phone is in daily use with ap15 as home. Never change its default home app or uninstall anything without asking.

## Review Focus

Checked by hand in the task named.

1. An app is installed, updated or removed while home is on screen: only removals show at once; nothing else moves until home is left and reopened (Task 2).
2. An app disappears between drawing and tapping it: short message, list refreshed, no crash (Task 2).
3. A profile is paused, locked or refuses access while loading: its apps are dimmed or skipped, and the main profile's apps still show (Task 2).
4. Largest font size, a very long app name, or right-to-left names: one line per name, cut with an ellipsis, never wider than the screen (Task 3).
5. Home pressed repeatedly, Back on an empty home, rotation: no crash, no exit, no blank frame (Task 3).

## Files

| File | Job |
|---|---|
| `settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, `gradle.properties` | Build setup |
| `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml` | App config |
| `app/src/main/java/io/github/zemalay/mrrobot/MrRobotApp.kt` | `Application`; builds and holds `AppRepository` |
| `.../apps/Entry.kt` | Entry and key types |
| `.../apps/AppRepository.kt` | Load, watch, launch |
| `.../ui/HomeActivity.kt` | The one activity |
| `.../ui/HomeScreen.kt` | The page of names |
| `.../ui/Palette.kt` | Colors and font |
| `app/src/main/res/` | Strings, window theme, launcher icon |
| `baselineprofile/` | Startup profile generator and benchmarks |
| `scripts/check-apk.sh` | Size and permission check, used locally and by CI |

---

### Task 1: New toolchain and an empty app

**Files:**
- Delete: `app/src/`, `app/build.gradle`, `app/proguard-rules.pro`, `flowlayout/`, `fastlane/`, `build.gradle`, `settings.gradle`
- Create: the build files, manifest, `MrRobotApp.kt`, `HomeActivity.kt`, `scripts/check-apk.sh`
- Modify: `gradle.properties`, `gradle/wrapper/`, `.github/workflows/gradle.yml`

- [ ] **Step 1:** Create branch `phase-1-foundation` from `master`. Confirm `git status` shows only the new `docs/` files, then delete the old files with `git rm`. They stay in git history.
- [ ] **Step 2:** Set the wrapper to `gradle-9.6.0-bin.zip`, including its published SHA-256 as `distributionSha256Sum`, and regenerate the wrapper files with it.
- [ ] **Step 3:** Write the Kotlin DSL build files and version catalog. Repositories: `google()` and `mavenCentral()` only. Keep `org.gradle.parallel`, add `org.gradle.configuration-cache=true` and `android.useAndroidX=true`, and drop every other old property.
- [ ] **Step 4:** Configure build types:
  - `debug`: `applicationIdSuffix = ".debug"`, label `MrRobot Dev`.
  - `release`: `isMinifyEnabled` and `isShrinkResources` on, with `proguard-android-optimize.txt`.
  - Release signing reads the Gradle properties `MRROBOT_STORE_FILE`, `MRROBOT_STORE_PASSWORD`, `MRROBOT_KEY_ALIAS`, `MRROBOT_KEY_PASSWORD`. If any is missing the release build is unsigned, not failed.
- [ ] **Step 5:** Write the manifest. `HomeActivity` is `exported`, `singleTask`, `stateNotNeeded`, `excludeFromRecents`, `clearTaskOnLaunch`, with `MAIN` plus `HOME`, `DEFAULT` and `LAUNCHER`. Add `<queries>` with one intent: action `MAIN`, category `LAUNCHER`. Set `allowBackup="false"`. The window theme extends `android:Theme.Material.NoActionBar` with a black background, so no white frame shows at start. `HomeActivity` draws an empty black Compose screen.
- [ ] **Step 6:** Run `JAVA_HOME=$(/usr/libexec/java_home -v 17) ./gradlew :app:assembleDebug :app:assembleRelease`. Expected: `BUILD SUCCESSFUL`. Gradle downloads the missing SDK packages; the license is already accepted on this machine. If Kotlin 2.5.0 fails with AGP 9.5.3, use the newest version that builds and correct the spec.
- [ ] **Step 7:** Write `scripts/check-apk.sh <apk>`: exit 1 if the APK is over 5,242,880 bytes, or if `aapt2 dump permissions` lists `INTERNET` or `QUERY_ALL_PACKAGES`; print the size either way. Take `aapt2` from the newest `$ANDROID_HOME/build-tools`. Run it on the release APK. Expected: exit 0.
- [ ] **Step 8:** Update CI: JDK 17, build debug and release, run the script on the release APK, upload the debug APK. Keep `permissions: contents: read`.

### Task 2: App list

**Files:** Create `apps/Entry.kt`, `apps/AppRepository.kt`; modify `MrRobotApp.kt`, `HomeActivity.kt`.

**Interfaces - Produces:**
```kotlin
sealed interface EntryKey {
    val user: Long                       // UserManager serial number
    data class App(val component: String, override val user: Long) : EntryKey
    data class Shortcut(val pkg: String, val id: String, override val user: Long) : EntryKey
}
data class Entry(
    val key: EntryKey, val name: String,
    val mainProfile: Boolean, val paused: Boolean, val installedAt: Long,
)
enum class LaunchResult { OPENED, PROFILE_REQUESTED, PROFILE_UNAVAILABLE, FAILED }

class AppRepository(context: Context, scope: CoroutineScope, padTo: Int) {
    val entries: StateFlow<List<Entry>?>          // null until the first load
    fun setHomeVisible(visible: Boolean)
    fun launch(entry: Entry, bounds: Rect?): LaunchResult
    fun openAppInfo(entry: Entry, bounds: Rect?)
}
```
`Shortcut` is not produced until phase 5; it exists now so later storage never has to change its key.

- [ ] **Step 1:** Implement loading on `Dispatchers.Default`: for each of `LauncherApps.getProfiles()`, `getActivityList(null, profile)`. Catch `SecurityException` and `IllegalStateException` per profile and skip only that one. Leave out MrRobot itself.
- [ ] **Step 2:** Sort with `Collator` for the current locale at `PRIMARY` strength, then by component, then user, so the order is always the same.
- [ ] **Step 3:** Reload on `LauncherApps.Callback` events, profile added, removed, available and unavailable broadcasts, and locale change. Merge bursts within 300 ms into one reload.
- [ ] **Step 4:** Hold results back while home is visible: publish removals at once, keep everything else pending, and publish it when `setHomeVisible(false)` is called. The first load is always published. `HomeActivity` calls it from `onStart` and `onStop`.
- [ ] **Step 5:** Implement `launch` with `LauncherApps.startMainActivity`. `ActivityNotFoundException` or `SecurityException` returns `FAILED` and reloads. For a paused profile, call `requestQuietModeEnabled(false, user)` on API 28+ and return `PROFILE_REQUESTED`; below 28, or on `SecurityException`, return `PROFILE_UNAVAILABLE`.
- [ ] **Step 6:** `padTo` repeats real entries under distinct fake keys until the list reaches that size; 0 means off. It comes from `BuildConfig.PAD_ENTRIES`, which is 0 in debug and release.
- [ ] **Step 7:** Show the names in a plain temporary column, install the debug build and open it from ap15. Expected:
  - The main profile's count matches the phone: 108 launchable apps when checked on 2026-12-27, minus MrRobot. `LauncherApps` may add a few app-details entries.
  - Dual App copies are listed. If they are not, check whether `getProfiles()` returns user 95 and record the answer in the spec.
  - Secure Folder apps are not listed. That profile is private and out of scope.
  - Review Focus 1 to 3 behave as written. For 2, disable a test app over `adb` after the list is drawn, then tap it; ask before using any app other than one installed for this check.

### Task 3: Home screen

**Files:** Create `ui/HomeScreen.kt`, `ui/Palette.kt`; modify `HomeActivity.kt`, `res/values/strings.xml`.

**Interfaces:**
- Consumes: `Entry`, `LaunchResult`, `AppRepository`.
- Produces:
```kotlin
@Immutable data class Palette(val background: Color, val text: Color, val accent: Color, val font: FontFamily)
val BlackRed: Palette
@Composable fun HomeScreen(
    entries: List<Entry>?, palette: Palette, scroll: ScrollState, showSetHome: Boolean,
    onOpen: (Entry, Rect) -> Unit, onLongPress: (Entry, Rect) -> Unit, onSetHome: () -> Unit,
)
```

- [ ] **Step 1:** Build the page as `FlowRow` in a `verticalScroll` container, using `BasicText`, with `key(entry.key)` per name. Names are 22 sp, one line, ellipsis, at most the page width. Each touch target is at least 48 dp high. Safe-drawing insets go inside the scroll, so names pass under the system bars but start and end clear of them.
- [ ] **Step 2:** Mark entries outside the main profile with a trailing `²`, read to TalkBack as "second copy". Draw paused ones at 40% opacity.
- [ ] **Step 3:** Tap opens the app, passing its bounds so Android animates from the name. Long press opens Android's app info for now; the app menu replaces it in phase 2. `FAILED` and `PROFILE_UNAVAILABLE` show a toast: "Can't open <name>" and "Turn on this profile in Android settings".
- [ ] **Step 4:** Enable edge-to-edge with light system bar icons. `BackHandler` consumes Back and does nothing. In `onNewIntent`, a `HOME` intent scrolls to the top.
- [ ] **Step 5:** When MrRobot is not the default home app, show `>_ set as home app` in the accent color above the names. It uses `RoleManager.ROLE_HOME` on API 29+ and `Settings.ACTION_HOME_SETTINGS` below. Check again on every `onStart`.
- [ ] **Step 6:** Call `ReportDrawnWhen { entries != null }`, so benchmarks measure until the names are drawn.
- [ ] **Step 7:** Install the debug build and check Review Focus 4 and 5, gesture and three-button navigation, and TalkBack reading and opening a name. Return the phone's settings to what they were.

### Task 4: Name and icon

**Files:** Create `res/drawable/ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml`, `res/mipmap-anydpi/ic_launcher.xml`; rewrite `README.md`.

- [ ] **Step 1:** Draw the foreground as a 108 x 108 vector. These points are read off `docs/brand/logo-icon.png`; put them in a group with scale `0.058` and translate `(17.84, 18.50)`, which keeps them inside the icon's safe area:
  - Hood, `#FF0000`: `M627,112 L895,370 L1121,867 L812,1113 L978,735 L906,588 L627,417 L344,588 L270,735 L431,1113 L126,867 L355,370 Z`
  - Prompt, `#FFFFFF`: `M450,625 L598,712 L598,747 L450,843 L450,785 L532,732 L450,678 Z` and `M604,787 H805 V833 H604 Z`
- [ ] **Step 2:** The background is `#000000`. The monochrome layer is the same shapes in one color.
- [ ] **Step 3:** Compare the icon with the logo on the phone, normal and themed. Expected: same shape, nothing clipped, `>_` readable.
- [ ] **Step 4:** Rewrite the README: what it is, how to build it, the budgets, GPLv3, and credit to Last Launcher by Shubham Tyagi with a link. Remove the F-Droid, Weblate and old library sections. Keep `LICENSE` unchanged.

### Task 5: Prove the budgets

**Files:** Create `baselineprofile/build.gradle.kts`, `StartupProfile.kt`, `HomeBenchmark.kt`; modify `settings.gradle.kts`, `app/build.gradle.kts`.

- [ ] **Step 1:** Add the module with the `androidx.baselineprofile` plugin and `benchmark-macro-junit4`, both 1.5.0. Give the plugin's `benchmarkRelease` and `nonMinifiedRelease` variants the application ID suffix `.bench`, so they never clash with the daily app. Set `PAD_ENTRIES` to 200 in `benchmarkRelease` only. Read the package name from the `targetAppId` instrumentation argument.
- [ ] **Step 2:** `StartupProfile` covers start to names drawn, then one scroll down and up. Run `./gradlew :app:generateReleaseBaselineProfile`. Expected: a profile file under `app/src/release/generated/baselineProfiles/`.
- [ ] **Step 3:** `HomeBenchmark` has two tests with `CompilationMode.Partial(BaselineProfileMode.Require)`:
  - `coldStart`: `StartupTimingMetric`, 10 iterations, ap15 as home. Pass: median `timeToFullDisplayMs` at most 500.
  - `returnAndScroll`: `FrameTimingMetric`, 10 iterations, opens another app, presses Home, scrolls. Pass: P95 `frameOverrunMs` at most 0.
- [ ] **Step 4:** Run `coldStart`. Ask Geovannio to set the `.bench` build as home, run `returnAndScroll`, then ask them to set ap15 back.
- [ ] **Step 5:** If cold start misses, first cache the last known names in a file and draw those while loading. If scrolling misses, first replace `FlowRow` with a custom `Layout`. Measure again after each. If a budget is still missed, stop and bring the numbers to Geovannio.
- [ ] **Step 6:** Add the measured numbers, date and APK size to the README. Run `scripts/check-apk.sh` on the final release APK. Expected: exit 0.

### Task 6: First daily build

- [ ] **Step 1:** Geovannio creates the signing key. Claude never sees the passwords. They run this in their own terminal, then put the four `MRROBOT_*` properties in `~/.gradle/gradle.properties` and back up both files:

```bash
keytool -genkeypair -v -keystore ~/mrrobot-release.jks -alias mrrobot -keyalg RSA -keysize 4096 -validity 10000
```

- [ ] **Step 2:** Run `./gradlew :app:assembleRelease`, then `apksigner verify --print-certs` on the APK. Expected: verified, with Geovannio's certificate.
- [ ] **Step 3:** With their go-ahead, install it. Geovannio sets it as home and uses it, including one phone restart. ap15 stays installed as the way back.
- [ ] **Step 4:** Remove the `.bench` build, and the `.debug` build if Geovannio agrees. Ask whether to commit and open the pull request.

## Decisions this plan adds to the spec

- Dual App and work copies are marked `²`, because otherwise two entries have the same name.
- The most-used look needs usage data, so every name looks the same until phase 2.
- The wallpaper and light themes also wait for phase 2, because choosing one needs saved settings.
