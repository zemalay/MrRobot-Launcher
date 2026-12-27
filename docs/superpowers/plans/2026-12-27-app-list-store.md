# AppListStore Implementation Plan

**Goal:** Move the app list, its loading and its sorting out of `LauncherActivity` with no behavior change.

**Architecture:** `AppListStore` owns one list for the activity's lifetime and does all list loading, sorting, searching and lookups. `AppSort` is an enum Strategy holding one comparator per sort type. `Apps` keeps its `AppTextView`, so the store gets views through a `ViewFactory`; the activity keeps rendering, threading (`AsyncTask`) and dialogs.

**Tech Stack:** Java 8 syntax, Android minSdk 14 / compileSdk 29, AGP 4.2.1, Gradle 6.7.1.

**Spec:** None. Scope agreed in chat: list, loading and sorting move; dialogs keep calling the activity.

## Global Constraints

- **No Java 8 library APIs.** minSdk is 14 and core library desugaring is off, so no `Comparator.comparing`/`thenComparing`/`reversed`, `List.sort`, `removeIf`, streams or `Map.getOrDefault`. Lambdas are fine.
- **The list is the lock.** Dialogs do `synchronized (mAppsList)` on the list they are given, so `getApps()` must return the real list, never a copy or wrapper, and the store must lock on that same object.
- **Existing quirks stay**, including tie-break direction and reset behavior. Bug fixes are separate work.
- Dialog constructors do not change. The only dialog edit is one line in `GlobalSettingsDialog`.
- No new tests and no commits unless asked. Each task ends with a compile and a device check.

## Review Focus

These are checked by hand in the task named.

1. Theme change or `recreate()` while a sort is running: the old sort must not draw old views into the new layout (Task 2).
2. App installed or removed while a sort or search is running: no `ConcurrentModificationException`, no missing or duplicate apps (Task 2).
3. Saved sort type that is unknown, or `SORT_BY_CUSTOM` (5): falls back to name order (Task 1).
4. Equal sort keys: ties keep today's order, including with reverse on (Task 1).
5. Launching an app with "sort by opening counts": re-sorts only on every 5th launch (Task 3).

## Files

All under `app/src/main/java/io/github/subhamtyagi/lastlauncher/`.

| File | Change |
|---|---|
| `model/AppSort.java` | New: sort strategies |
| `model/AppListStore.java` | New: list, load, sort, search, lookups |
| `LauncherActivity.java` | Delegates to the store |
| `dialogs/GlobalSettingsDialog.java` | Line 271 only |

---

### Task 0: Get a working baseline build

Gradle 6.7.1 does not run on JDK 16+, and `platforms/android-29` is not installed on this machine. `jcenter()` is also retired, so dependency resolution may fail.

- [ ] **Step 1:** Point `JAVA_HOME` at a JDK 11 and `ANDROID_HOME` at `~/Library/Android/sdk`.
- [ ] **Step 2:** Install the platform: `sdkmanager "platforms;android-29"`.
- [ ] **Step 3:** Run `./gradlew :app:assembleDebug` on untouched code. Expected: `BUILD SUCCESSFUL`. If a dependency cannot be resolved, stop and agree on a repository change first; do not mix it into this refactor.
- [ ] **Step 4:** Install the APK and note the app order for every sort type, normal and reversed. This is the reference for Tasks 1-3.

### Task 1: `AppSort` strategies

**Files:** Create `model/AppSort.java`; modify `LauncherActivity.java:1322-1390` (`SortTask.doInBackground`).

**Interfaces - Produces:**
- `enum AppSort { NAME, SIZE, COLOR, OPENING_COUNTS, UPDATE_TIME, RECENT_OPEN }`, each built with its `Constants.SORT_BY_*` id and a `Comparator<Apps>`
- `static AppSort of(int type)`: unknown ids return `NAME`
- `void sort(List<Apps> apps, boolean reverse)`: the caller holds the lock

- [ ] **Step 1:** Create the enum. Move the comparators over exactly:

| Strategy | Primary key | Tie-break |
|---|---|---|
| `NAME` | name, `String.CASE_INSENSITIVE_ORDER` | none |
| `SIZE`, `OPENING_COUNTS`, `UPDATE_TIME` | descending | `recentUsedWeight` ascending |
| `COLOR` | HSV ascending: hue, saturation, value | `recentUsedWeight` ascending |
| `RECENT_OPEN` | `recentUsedWeight` descending | none |

- [ ] **Step 2:** Implement `sort` as: stable sort by `NAME`, then stable sort by own comparator (skip for `NAME`), then `Collections.reverse` if `reverse`. The first pass is what orders remaining ties by name, so it cannot be dropped.
- [ ] **Step 3:** In `SortTask.doInBackground`, keep `DbUtils.setAppsSortsType(type)` and the lock; replace the sorts with `AppSort.of(type).sort(mAppsList, reverseOrder)`.
- [ ] **Step 4:** Run `./gradlew :app:assembleDebug`. Expected: `BUILD SUCCESSFUL`. On the device, every sort type matches the Task 0 order, normal and reversed.

### Task 2: `AppListStore` owns list, load, sort and search

**Files:** Create `model/AppListStore.java`; modify `LauncherActivity.java`, `dialogs/GlobalSettingsDialog.java:271`.

**Interfaces - Consumes:** `AppSort.of(int).sort(List<Apps>, boolean)`.

**Interfaces - Produces:**
```java
public class AppListStore {
    public interface ViewFactory { AppTextView create(); }

    public AppListStore(PackageManager pm, ShortcutUtils shortcuts, ViewFactory views)
    public List<Apps> getApps()                 // live list, also the lock
    public void load()                          // main thread: creates views
    public void sort(int type, boolean reverse) // any thread; saves the type
    public ArrayList<Apps> search(CharSequence query, Locale locale)
    public void addShortcut(String uri, String name)
}
```

- [ ] **Step 1:** Create the store with `private final List<Apps> apps = Collections.synchronizedList(new ArrayList<>())`, never reassigned. Today's reassignment in `loadApps()` lets a running task lock a different list from the one it reads.
- [ ] **Step 2:** Move the body of `loadApps()` (lines 316-475) into `load()`. Build into a local list, then swap under the lock with `clear()` + `addAll()`. Replace `getCustomView()` with `views.create()`. Keep every `DbUtils` read and write, and the `BuildConfig.enableColorSniffer` branch.
- [ ] **Step 3:** Move the sort body into `sort` (save the type, lock, delegate to `AppSort`), and the body of `SearchTask.doInBackground` into `search`. Move the list insert and `shortcuts.addShortcut(...)` from the activity into `addShortcut`.
- [ ] **Step 4:** In the activity, replace `mAppsList` with an instance field `private AppListStore mStore`, created in `onCreate` after `shortcutUtils` and `setFont()`: `new AppListStore(getPackageManager(), shortcutUtils, this::getCustomView)`. Add `public List<Apps> getApps()` that returns `mStore.getApps()`. Point all remaining list users at it.
- [ ] **Step 5:** Reduce the activity methods:
  - `loadApps()`: clear `mHomeLayout`, `mStore.load()`, `sortApps(DbUtils.getSortsTypes())`
  - `addShortcut(uri, name)`: `mStore.addShortcut(uri, name)`, then the same `sortApps` call
  - `removeShortcut` stays as it is
- [ ] **Step 6:** Give the tasks their dependencies: `SortTask(AppListStore store, FlowLayout layout)` and `SearchTask(AppListStore store, Locale locale)`. `SortTask` must draw into the layout it was given, not the static `mHomeLayout`: with a per-activity store, a sort left over from before `recreate()` would otherwise put old views on the new screen. Make `mTextWatcher` non-static so it can reach `mStore`.
- [ ] **Step 7:** In `GlobalSettingsDialog.randomColor()`, change `LauncherActivity.mAppsList` to `launcherActivity.getApps()`.
- [ ] **Step 8:** Run `grep -rn "LauncherActivity.mAppsList" app/src/main` and `grep -n "mAppsList" app/src/main/java/io/github/subhamtyagi/lastlauncher/LauncherActivity.java`. Expected: no output from either.
- [ ] **Step 9:** Run `./gradlew :app:assembleDebug`. Expected: `BUILD SUCCESSFUL`. On the device:
  - Sort orders still match Task 0; search filters, and back restores the full list.
  - Install and uninstall an app while searching and right after changing the sort. No crash, list correct.
  - Change sort, then immediately change theme. Apps appear once, in the new theme.
  - Hidden, frozen, global size/color and random color dialogs still apply to the home screen.

### Task 3: Move lookups and per-app changes into the store

**Files:** Modify `model/AppListStore.java`, `LauncherActivity.java:688-868`.

**Interfaces - Produces (on `AppListStore`):**
```java
public Apps find(String activityName)           // first match, equalsIgnoreCase, or null
public void hide(String activityName)
public void toggleFreeze(String activityName)   // flips DbUtils.isAppFrozen(activityName)
public boolean rename(String activityName, String newName)  // trims; true if found
public boolean reset(String activityName)       // replaces the entry in place; true if found
public boolean recordOpened(String activityName) // true if the current sort needs a re-run
```

- [ ] **Step 1:** Add `find` and build the other methods on it, each holding the lock for the whole operation. Move `recentlyUsedCounter` into the store but keep it `static`, so it still survives `recreate()`.
- [ ] **Step 2:** `recordOpened` keeps the logic of `appOpened`: bump count and weight; grow size by 2 up to 90 unless globally or individually frozen. It returns true when the sort type is `OPENING_COUNTS` and the count is a multiple of 5, or `RECENT_OPEN`, or `SIZE` and the app was not frozen.
- [ ] **Step 3:** Reduce the activity methods to a store call plus the sort they do today:
  - `appOpened`: sort if `recordOpened` returned true
  - `onAppRenamed`: sort if found and the type is `SORT_BY_NAME`
  - `addAppAfterReset(name, sortNeeded)`: sort if found and `sortNeeded`
  - `hideApp`, `freezeAppSize`: no sort
  - `changeColorSize`: use `find` for the size fallback; keep the default if it returns null
- [ ] **Step 4:** Leave `colorSnifferCall` and `setAppsColorFromClipboard` in the activity. They handle external color input and only iterate `getApps()`.
- [ ] **Step 5:** Run `./gradlew :app:assembleDebug`. Expected: `BUILD SUCCESSFUL`. On the device:
  - Rename, hide, freeze, reset and reset color behave as before.
  - With opening-count sort, order changes only on an app's every 5th launch.
  - With size sort, launching an unfrozen app grows and moves it; a frozen one does neither.
- [ ] **Step 6:** Run `/graphify --update` and compare `LauncherActivity` with its starting 80 edges.

## Accepted differences

- The list is no longer static, so a destroyed activity's views are not held through it. `mHomeLayout` is still static and out of scope.
- `hide` and `toggleFreeze` change the first match instead of every match, and `changeColorSize` matches ignoring case. This matters only if two entries share an activity name.
