# Graph Report - MrRobot-Launcher  (2026-12-27)

## Corpus Check
- 46 files · ~27,992 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 58 file(s) not represented in the graph (top: .xml 49, (none) 3, .properties 2)
- WARNING: 58 of 137 files seen (42%) have no supported extractor and are missing from this graph entirely. It may look complete while representing only part of the codebase.

## Summary
- 905 nodes · 2201 edges · 59 communities (18 shown, 41 thin omitted)
- Extraction: 83% EXTRACTED · 17% INFERRED · 0% AMBIGUOUS · INFERRED: 379 edges (avg confidence: 0.85)
- Token cost: 962,171 input · 0 output

## Graph Freshness
- Built from commit: `6784cb98`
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
- Rename Dialog
- Preferences and Backup
- Gesture Detection
- Dialog File Imports
- App Model and Search
- App Sort Strategies
- Gradle CI Workflow
- App and Bitmap Utilities
- Screenshot 5 Forest Wallpaper
- FlowLayout Line Filling
- FlowLayout Line Gravity
- Constants and Sort Imports
- Hidden and Frozen Dialogs
- Screenshot 7 Green Text
- Global Settings Dialog
- Padding Dialog
- Multi-User Support
- App Text View
- Sort and Search Tasks
- App List Imports and Receivers
- App List Store
- Color Sniffer Dialog
- Screenshot 3 Blue Wallpaper
- Launcher Activity and Plan
- Settings Storage
- Theme Selector Dialog
- Screenshot Text App List
- Launcher Startup
- Screenshot Wallpaper Word Cloud
- App List Adapter
- Launcher Callbacks
- Web Launcher Icon
- Animated Text View
- Store App Icon
- FlowLayout Manager
- Color Sniffer Results
- Screenshot 8 Red Text

## God Nodes (most connected - your core abstractions)
1. `DbUtils` - 84 edges
2. `LauncherActivity` - 82 edges
3. `ColorSeekBar` - 72 edges
4. `FlowLayout` - 43 edges
5. `ViewDefinition` - 41 edges
6. `Apps` - 41 edges
7. `ConfigDefinition` - 37 edges
8. `GlobalSettingsDialog` - 29 edges
9. `AppListStore` - 28 edges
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

## Communities (59 total, 41 thin omitted)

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
Cohesion: 0.10
Nodes (3): Shortcut, Database, ShortcutUtils

### Community 11 - "Gesture Detection"
Cohesion: 0.15
Nodes (7): Gestures, Direction, SWIPE_DOWN, SWIPE_LEFT, SWIPE_RIGHT, SWIPE_UP, OnSwipeListener

### Community 14 - "App Sort Strategies"
Cohesion: 0.20
Nodes (7): AppSort, COLOR, NAME, OPENING_COUNTS, RECENT_OPEN, SIZE, UPDATE_TIME

### Community 15 - "Gradle CI Workflow"
Cohesion: 0.09
Nodes (22): runs-on, steps, jobs, build, name, on, pull_request, push (+14 more)

### Community 17 - "Screenshot 5 Forest Wallpaper"
Cohesion: 0.33
Nodes (6): Alphabetical App Order, Per-App Text Color, Per-App Text Size, Screenshot 5: Text-Only Home Screen over Forest Wallpaper, Wallpaper Visible Behind App Names, Centered Word-Cloud App Layout

### Community 24 - "Screenshot 7 Green Text"
Cohesion: 0.33
Nodes (6): Screenshot 7: Green Text-Only Home Screen App List, Alphabetical App Ordering, Centered Wrapping Flow Layout of App Names, Per-App Text Color over Green Default on Black, Text-Only App List (no icons), Variable Text Size per App

### Community 26 - "Padding Dialog"
Cohesion: 0.22
Nodes (6): PaddingDialog, Padding, BOTTOM, LEFT, RIGHT, TOP

### Community 28 - "App Text View"
Cohesion: 0.22
Nodes (6): AppTextView, Screenshot 2: Text-Only App List (Docs to Phone), Alphabetical App Order, Centered Wrapping Flow Layout, Per-App Text Color and Size, Icon-Free Text App Cloud

### Community 34 - "Screenshot 3 Blue Wallpaper"
Cohesion: 0.20
Nodes (6): Phone Screenshot 3: Text-Only Home Screen on Blue Wallpaper, Alphabetical App Ordering, Per-App Text Color, Icon-Free Centered Flow of App Names, Per-App Text Size, Wallpaper Visible Behind App Names

### Community 35 - "Launcher Activity and Plan"
Cohesion: 0.10
Nodes (5): LauncherActivity, Accepted differences, AppListStore Implementation Plan, Global Constraints, Review Focus

### Community 39 - "Theme Selector Dialog"
Cohesion: 0.17
Nodes (9): ThemeSelectorDialog, Black Background Theme, Launcher Home Screen Screenshot 6 (light theme), Alphabetical App Order, Centered Wrapping Flow Layout, Light Theme Home Screen, Per-App Text Color, Per-App Text Size (+1 more)

### Community 41 - "Screenshot Text App List"
Cohesion: 0.33
Nodes (6): Home Screen Screenshot (text-only app list), Alphabetical App Order, Centered Wrapping Flow of App Names, Per-app Text Color, Per-app Text Size, Icon-free Text App List on Black Background

### Community 43 - "Screenshot Wallpaper Word Cloud"
Cohesion: 0.33
Nodes (6): Home Screen Screenshot: Text App Cloud on Wallpaper, Alphabetical App Ordering, Centered Wrapping Flow Layout, Per-App Text Size and Color, Text-Only App List (No Icons), Wallpaper Visible Behind App Names

### Community 57 - "Color Sniffer Results"
Cohesion: 0.33
Nodes (3): Files, Task 0: Get a working baseline build, Task 3: Move lookups and per-app changes into the store

### Community 58 - "Screenshot 8 Red Text"
Cohesion: 0.33
Nodes (6): Phone Screenshot 8: red text-only home screen on black, Alphabetical App Order, Flow-wrapped Centered Layout, Per-app Text Color, Per-app Text Size, Text-only App List (no icons)

## Knowledge Gaps
- **31 isolated node(s):** `SWIPE_DOWN`, `SWIPE_LEFT`, `SWIPE_RIGHT`, `SWIPE_UP`, `COLOR` (+26 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 176 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **41 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `LauncherActivity` connect `Launcher Activity and Plan` to `Store Docs and Features`, `Launcher Activity Imports`, `Rename Dialog`, `Preferences and Backup`, `Gesture Detection`, `Dialog File Imports`, `Screenshot 5 Forest Wallpaper`, `Settings and Layout Imports`, `Screenshot 7 Green Text`, `Global Settings Dialog`, `Padding Dialog`, `Multi-User Support`, `App Text View`, `Sort and Search Tasks`, `App List Imports and Receivers`, `App List Store`, `Color Sniffer Dialog`, `Screenshot 3 Blue Wallpaper`, `Sorting and App Opens`, `Theme Selector Dialog`, `Screenshot Text App List`, `Launcher Startup`, `Screenshot Wallpaper Word Cloud`, `App List Adapter`, `Launcher Callbacks`, `Color Sniffer Results`, `Screenshot 8 Red Text`?**
  _High betweenness centrality (0.151) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `DbUtils` (e.g. with `Privacy: No Internet or Storage Permission` and `Task 2: `AppListStore` owns list, load, sort and search`) actually correct?**
  _`DbUtils` has 2 INFERRED edges - model-reasoned connections that need verification._
- **What connects `SWIPE_DOWN`, `SWIPE_LEFT`, `SWIPE_RIGHT` to the rest of the system?**
  _31 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Color Seek Bar Widget` be split into smaller, more focused modules?**
  _Cohesion score 0.053994732221246705 - nodes in this community are weakly interconnected._
- **Why does `DbUtils` connect `Settings Storage` to `Color Sniffer Dialog`, `Store Docs and Features`, `Saved Sizes and Shortcut Times`, `Sorting and App Opens`, `Launcher Activity Imports`, `App Loading and Colors`, `Preferences and Backup`, `Launcher Startup`, `Dialog File Imports`, `App and Bitmap Utilities`, `Encoded App Data Writes`, `Settings and Layout Imports`, `Hidden and Frozen Dialogs`, `Color Sniffer Results`, `App List Imports and Receivers`?**
  _High betweenness centrality (0.127) - this node is a cross-community bridge._
- **Are the 11 inferred relationships involving `LauncherActivity` (e.g. with `Last Launcher` and `AppListStore Implementation Plan`) actually correct?**
  _`LauncherActivity` has 11 INFERRED edges - model-reasoned connections that need verification._
- **Should `Store Docs and Features` be split into smaller, more focused modules?**
  _Cohesion score 0.062409288824383166 - nodes in this community are weakly interconnected._