# Graph Report - MrRobot-Launcher  (2026-12-27)

## Corpus Check
- 45 files · ~27,302 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 58 file(s) not represented in the graph (top: .xml 49, (none) 3, .properties 2)
- WARNING: 58 of 136 files seen (43%) have no supported extractor and are missing from this graph entirely. It may look complete while representing only part of the codebase.

## Summary
- 888 nodes · 2138 edges · 46 communities (18 shown, 28 thin omitted)
- Extraction: 83% EXTRACTED · 17% INFERRED · 0% AMBIGUOUS · INFERRED: 362 edges (avg confidence: 0.85)
- Token cost: 962,171 input · 0 output

## Graph Freshness
- Built from commit: `b6ba85ef`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- Color Seek Bar Widget
- Store Docs and Features
- Pinyin Search and Tests
- Crash Reporting and Files
- Shortcut Database
- FlowLayout Configuration
- FlowLayout Params and Drawing
- RenameInputDialogs.java
- DbUtils
- Gesture Detection
- Dialog File Imports
- App Model and Search
- AppSort
- Gradle CI Workflow
- App and Bitmap Utilities
- Screenshot 5: Text-Only Home Screen over Forest Wallpaper
- ViewDefinition
- FlowLayout Line Gravity
- View and Paint Imports
- Intents and Constants
- android.content.Context
- Screenshot 7: Green Text-Only Home Screen App List
- LauncherActivity
- Padding Dialog
- Multi-User Support
- App Text View
- SortTask
- AppListStore
- Color Sniffer Dialog
- Screenshot 3 Blue Wallpaper
- ThemeSelectorDialog
- Screenshot Text App List
- Screenshot Wallpaper Word Cloud
- Web Launcher Icon
- Animated Text View
- Store App Icon
- FlowLayout Manager

## God Nodes (most connected - your core abstractions)
1. `LauncherActivity` - 83 edges
2. `DbUtils` - 77 edges
3. `ColorSeekBar` - 72 edges
4. `Apps` - 49 edges
5. `FlowLayout` - 43 edges
6. `ViewDefinition` - 41 edges
7. `ConfigDefinition` - 37 edges
8. `GlobalSettingsDialog` - 29 edges
9. `AppListStore` - 25 edges
10. `LineDefinition` - 25 edges

## Surprising Connections (you probably didn't know these)
- `Alphabetical App Order` --conceptually_related_to--> `SortTask`  [INFERRED]
  fastlane/metadata/android/en-US/images/phoneScreenshots/1.png → app/src/main/java/io/github/subhamtyagi/lastlauncher/LauncherActivity.java
- `Alphabetical App Order` --conceptually_related_to--> `SortTask`  [INFERRED]
  fastlane/metadata/android/en-US/images/phoneScreenshots/2.jpg → app/src/main/java/io/github/subhamtyagi/lastlauncher/LauncherActivity.java
- `Alphabetical App Ordering` --conceptually_related_to--> `SortTask`  [INFERRED]
  fastlane/metadata/android/en-US/images/phoneScreenshots/4.png → app/src/main/java/io/github/subhamtyagi/lastlauncher/LauncherActivity.java
- `Alphabetical App Order` --conceptually_related_to--> `SortTask`  [INFERRED]
  fastlane/metadata/android/en-US/images/phoneScreenshots/5.png → app/src/main/java/io/github/subhamtyagi/lastlauncher/LauncherActivity.java
- `Alphabetical App Order` --conceptually_related_to--> `SortTask`  [INFERRED]
  fastlane/metadata/android/en-US/images/phoneScreenshots/6.png → app/src/main/java/io/github/subhamtyagi/lastlauncher/LauncherActivity.java

## Import Cycles
- None detected.

## Hyperedges (group relationships)
- **Third-party Libraries and Fonts** — readme_android_flowlayout, readme_colorseekbar, readme_tinypinyin, readme_raleway_fonts [EXTRACTED 1.00]
- **App Name Appearance Customization** — readme_colourful_app_names, readme_custom_font_selection, fastlane_metadata_android_en_us_full_description_resizable_app_names, fastlane_metadata_android_en_us_full_description_random_colors, fastlane_metadata_android_en_us_full_description_multiple_themes, fastlane_metadata_android_en_us_full_description_alignment_and_padding [INFERRED 0.85]

## Communities (46 total, 28 thin omitted)

### Community 0 - "Color Seek Bar Widget"
Cohesion: 0.05
Nodes (3): ColorSeekBar, OnColorChangeListener, OnInitDoneListener

### Community 1 - "Store Docs and Features"
Cohesion: 0.06
Nodes (51): Changelog 1: Preview Release, Changelog 10: Preview Release 10, Changelog 11: Beta Release 1, Changelog 12: Beta Release 2, Changelog 13: Beta Release 3, Changelog 14: Beta Release 4, Changelog 15: Beta Release 5, Changelog 16: Beta Release 6 (+43 more)

### Community 2 - "Pinyin Search and Tests"
Cohesion: 0.08
Nodes (6): mapping(), PinYinSearchUtils, LocaleTest, ConstantsTest, PinYinSearchUtilsTest, TinyPinyin

### Community 4 - "Shortcut Database"
Cohesion: 0.09
Nodes (3): Shortcut, Database, ShortcutUtils

### Community 10 - "DbUtils"
Cohesion: 0.05
Nodes (3): DbUtils, SpUtils, Task 2: `AppListStore` owns list, load, sort and search

### Community 11 - "Gesture Detection"
Cohesion: 0.16
Nodes (7): Gestures, Direction, SWIPE_DOWN, SWIPE_LEFT, SWIPE_RIGHT, SWIPE_UP, OnSwipeListener

### Community 14 - "AppSort"
Cohesion: 0.20
Nodes (7): AppSort, COLOR, NAME, OPENING_COUNTS, RECENT_OPEN, SIZE, UPDATE_TIME

### Community 15 - "Gradle CI Workflow"
Cohesion: 0.10
Nodes (19): runs-on, steps, jobs, build, name, on, pull_request, push (+11 more)

### Community 17 - "Screenshot 5: Text-Only Home Screen over Forest Wallpaper"
Cohesion: 0.33
Nodes (6): Alphabetical App Order, Per-App Text Color, Per-App Text Size, Screenshot 5: Text-Only Home Screen over Forest Wallpaper, Wallpaper Visible Behind App Names, Centered Word-Cloud App Layout

### Community 22 - "android.content.Context"
Cohesion: 0.16
Nodes (3): UniversalAdapter, FrozenAppsDialogs, HiddenAppsDialogs

### Community 24 - "Screenshot 7: Green Text-Only Home Screen App List"
Cohesion: 0.33
Nodes (6): Screenshot 7: Green Text-Only Home Screen App List, Alphabetical App Ordering, Centered Wrapping Flow Layout of App Names, Per-App Text Color over Green Default on Black, Text-Only App List (no icons), Variable Text Size per App

### Community 25 - "LauncherActivity"
Cohesion: 0.05
Nodes (12): GlobalSettingsDialog, LauncherActivity, BroadcastReceiver, BroadcastReceiver, Accepted differences, AppListStore Implementation Plan, Files, Global Constraints (+4 more)

### Community 26 - "Padding Dialog"
Cohesion: 0.21
Nodes (6): PaddingDialog, Padding, BOTTOM, LEFT, RIGHT, TOP

### Community 28 - "App Text View"
Cohesion: 0.18
Nodes (7): AppTextView, Phone Screenshot 8: red text-only home screen on black, Alphabetical App Order, Flow-wrapped Centered Layout, Per-app Text Color, Per-app Text Size, Text-only App List (no icons)

### Community 34 - "Screenshot 3 Blue Wallpaper"
Cohesion: 0.25
Nodes (6): Phone Screenshot 3: Text-Only Home Screen on Blue Wallpaper, Alphabetical App Ordering, Per-App Text Color, Icon-Free Centered Flow of App Names, Per-App Text Size, Wallpaper Visible Behind App Names

### Community 39 - "ThemeSelectorDialog"
Cohesion: 0.12
Nodes (14): ThemeSelectorDialog, Screenshot 2: Text-Only App List (Docs to Phone), Alphabetical App Order, Black Background Theme, Centered Wrapping Flow Layout, Per-App Text Color and Size, Icon-Free Text App Cloud, Launcher Home Screen Screenshot 6 (light theme) (+6 more)

### Community 41 - "Screenshot Text App List"
Cohesion: 0.33
Nodes (6): Home Screen Screenshot (text-only app list), Alphabetical App Order, Centered Wrapping Flow of App Names, Per-app Text Color, Per-app Text Size, Icon-free Text App List on Black Background

### Community 43 - "Screenshot Wallpaper Word Cloud"
Cohesion: 0.33
Nodes (6): Home Screen Screenshot: Text App Cloud on Wallpaper, Alphabetical App Ordering, Centered Wrapping Flow Layout, Per-App Text Size and Color, Text-Only App List (No Icons), Wallpaper Visible Behind App Names

## Knowledge Gaps
- **31 isolated node(s):** `NAME`, `SIZE`, `COLOR`, `OPENING_COUNTS`, `UPDATE_TIME` (+26 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 173 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **28 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `LauncherActivity` connect `LauncherActivity` to `Store Docs and Features`, `Launcher Activity Imports`, `RenameInputDialogs.java`, `DbUtils`, `Gesture Detection`, `Dialog File Imports`, `Screenshot 5: Text-Only Home Screen over Forest Wallpaper`, `View and Paint Imports`, `Intents and Constants`, `Screenshot 7: Green Text-Only Home Screen App List`, `Padding Dialog`, `App Text View`, `SortTask`, `AppListStore`, `Color Sniffer Dialog`, `Screenshot 3 Blue Wallpaper`, `ThemeSelectorDialog`, `Screenshot Text App List`, `Screenshot Wallpaper Word Cloud`?**
  _High betweenness centrality (0.160) - this node is a cross-community bridge._
- **Are the 11 inferred relationships involving `LauncherActivity` (e.g. with `Last Launcher` and `AppListStore Implementation Plan`) actually correct?**
  _`LauncherActivity` has 11 INFERRED edges - model-reasoned connections that need verification._
- **What connects `NAME`, `SIZE`, `COLOR` to the rest of the system?**
  _31 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Color Seek Bar Widget` be split into smaller, more focused modules?**
  _Cohesion score 0.05341614906832298 - nodes in this community are weakly interconnected._
- **Why does `ColorSeekBar` connect `Color Seek Bar Widget` to `Store Docs and Features`, `Dialog File Imports`, `App and Bitmap Utilities`, `View and Paint Imports`, `android.content.Context`?**
  _High betweenness centrality (0.128) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `DbUtils` (e.g. with `Privacy: No Internet or Storage Permission` and `Task 2: `AppListStore` owns list, load, sort and search`) actually correct?**
  _`DbUtils` has 2 INFERRED edges - model-reasoned connections that need verification._
- **Should `Store Docs and Features` be split into smaller, more focused modules?**
  _Cohesion score 0.062409288824383166 - nodes in this community are weakly interconnected._