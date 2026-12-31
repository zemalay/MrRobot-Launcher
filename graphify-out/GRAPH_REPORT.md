# Graph Report - MrRobot-Launcher  (2026-12-31)

## Corpus Check
- 98 files · ~98,096 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 64 file(s) not represented in the graph (top: .ttf 48, .xml 7, (none) 3)
- WARNING: 64 of 164 files seen (39%) have no supported extractor and are missing from this graph entirely. It may look complete while representing only part of the codebase.

## Summary
- 1649 nodes · 4601 edges · 97 communities (62 shown, 35 thin omitted)
- Extraction: 92% EXTRACTED · 8% INFERRED · 0% AMBIGUOUS · INFERRED: 385 edges (avg confidence: 0.86)
- Token cost: 1,357,154 input · 0 output

## Graph Freshness
- Built from commit: `b475fb5b`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- Settings Lists and Imports
- Search Prompt and App Index
- Look, Settings and JSON Format Tests
- Home Activity and Page
- placeNames
- Settings List and Sections
- Layers
- Font Reader Tests
- Settings Panel Screens
- Panel Text Fields
- Home Screen Drawing
- Font Catalog, Categories and Filter
- App Repository and Launching
- AppRepository
- Font Loading and Import
- Font File Reader
- Sorting, Hiding and Pinning
- Wallpaper and Picture Import
- .loaded
- Style.kt
- Gradle CI Workflow
- Font Loading Imports and Weights
- Text Presets
- Sorting and Pinning Tests
- AppItem
- Usage Log and Scores
- Uninstall and APK Permissions
- Settings
- Font Library Design
- Style Resolution
- ResultsTest
- App Startup and First Look
- 2026-12-28-wallpaper-design.md
- Dynamic Size Tests
- App Name Tests
- HomeBenchmark
- App Entries and Names
- JSON File Storage
- Backup.kt
- Imported Fonts Tests
- Dynamic Name Size
- Single App Styles
- Kept Scroll Place
- Name Styling on Home
- Font Filter and Letter Case Tests
- PromptPanel.kt
- MrRobot Launcher Design
- 2026-12-28-advanced-preferences-analysis.md
- FramingScreen
- MrRobot Launcher README
- Wallpaper Plan and Ownership
- Backups
- ColorPicker.kt
- openBackup
- valid
- Wallpaper Picture and Crop
- FontGuard
- onCreate
- Build Files and Toolchain
- LetterCase
- Crop Geometry
- ImportedFile
- Layout Plan: Spacing, Columns and Alignment
- App Filter Tests
- UndoCopyTest
- PageLayout
- Preferences Phase 1 Plan
- PlaceNames.kt
- Section
- Task
- Backup and full looks: design
- Look
- Layer
- boxBlur
- Dim and switch as views of background opacity
- FontCatalogTest.kt
- Show

## God Nodes (most connected - your core abstractions)
1. `Style` - 75 edges
2. `Settings` - 59 edges
3. `Entry` - 59 edges
4. `Look` - 49 edges
5. `Fonts` - 46 edges
6. `UsageLog` - 44 edges
7. `ImportedFont` - 42 edges
8. `AppRepository` - 32 edges
9. `Situation` - 32 edges
10. `AppSettings` - 30 edges

## Surprising Connections (you probably didn't know these)
- `App Menu Panel` --conceptually_related_to--> `NameActionsPanel()`  [INFERRED]
  docs/superpowers/plans/2026-12-27-mrrobot-phase-2-rules-and-usage.md → app/src/main/java/io/github/zemalay/mrrobot/ui/settings/Panel.kt
- `Settings Screen` --conceptually_related_to--> `SettingsPanel()`  [INFERRED]
  docs/superpowers/plans/2026-12-27-mrrobot-phase-2-rules-and-usage.md → app/src/main/java/io/github/zemalay/mrrobot/ui/settings/Panel.kt
- `SIL Open Font License Fonts` --conceptually_related_to--> `BuiltInFont`  [INFERRED]
  README.md → app/src/main/java/io/github/zemalay/mrrobot/fonts/FontCatalog.kt
- `Backup and Full Looks Implementation Plan` --references--> `MrRobotApp`  [INFERRED]
  docs/superpowers/plans/2026-12-31-looks-and-backup.md → app/src/main/java/io/github/zemalay/mrrobot/MrRobotApp.kt
- `Task 3: Files, fonts, restore and undo` --references--> `MrRobotApp`  [INFERRED]
  docs/superpowers/plans/2026-12-31-looks-and-backup.md → app/src/main/java/io/github/zemalay/mrrobot/MrRobotApp.kt

## Import Cycles
- None detected.

## Hyperedges (group relationships)
- **Light Budget Enforcement** — docs_superpowers_specs_2026_12_27_mrrobot_launcher_design_light_budgets, docs_superpowers_plans_2026_12_27_mrrobot_phase_1_foundation_light_budgets_proof, docs_superpowers_plans_2026_12_27_mrrobot_phase_1_foundation_apk_size_and_permission_check, docs_superpowers_specs_2026_12_28_app_menu_plan_allowed_permissions_list, readme_light_promises [INFERRED 0.85]
- **Names Never Move in Sight** — docs_superpowers_specs_2026_12_27_mrrobot_launcher_design_names_never_move_under_a_finger, docs_superpowers_plans_2026_12_27_mrrobot_phase_1_foundation_hold_back_changes_while_home_is_visible, docs_superpowers_plans_2026_12_27_mrrobot_phase_2_rules_and_usage_homestate, docs_superpowers_specs_2026_12_28_hidden_apps_plan_order_fixed_while_home_is_out_of_sight [INFERRED 0.85]
- **One way to set each value** — docs_superpowers_specs_2026_12_28_advanced_preferences_analysis_d2_ignore_rules_instead_of_freeze, docs_superpowers_specs_2026_12_28_advanced_preferences_analysis_background_color_with_opacity_over_wallpaper, docs_superpowers_specs_2026_12_28_typography_analysis_bold_is_a_weight_not_a_style, docs_superpowers_specs_2026_12_28_wallpaper_design_w3_opacity_removed_from_the_background_picker, docs_superpowers_specs_2026_12_28_wallpaper_design_dim_and_switch_as_views_of_background_opacity [INFERRED 0.85]
- **The real page is the preview** — docs_superpowers_specs_2026_12_28_advanced_preferences_analysis_settings_panel_over_the_live_page, docs_superpowers_specs_2026_12_28_typography_analysis_three_previews_with_one_renderer, docs_superpowers_specs_2026_12_28_wallpaper_design_blur_preview_on_the_page [INFERRED 0.85]
- **Startup Survives Damaged Data** — docs_superpowers_specs_2026_12_27_mrrobot_launcher_design_startup_independent_of_good_data, docs_superpowers_plans_2026_12_27_mrrobot_phase_2_rules_and_usage_two_datastore_files, docs_superpowers_plans_2026_12_28_preferences_phase_1_appearance_damaged_file_recovery, docs_superpowers_plans_2026_12_28_preferences_phase_1_appearance_json_format_with_version_upgrades [INFERRED 0.85]
- **Superseded font download pipeline** — docs_superpowers_specs_2026_12_28_font_library_design_f1_internet_permission_for_the_library_superseded, docs_superpowers_specs_2026_12_28_font_library_design_font_server_removed, docs_superpowers_specs_2026_12_28_font_library_design_json_font_catalog_removed, docs_superpowers_specs_2026_12_28_font_library_design_f3_signed_catalog_superseded, docs_superpowers_specs_2026_12_28_font_library_design_font_download_and_install_removed [INFERRED 0.95]

## Communities (97 total, 35 thin omitted)

### Community 0 - "Settings Lists and Imports"
Cohesion: 0.07
Nodes (3): pinned(), fontName(), add()

### Community 1 - "Search Prompt and App Index"
Cohesion: 0.06
Nodes (20): AppIndex, Name, onEnter(), Result, App, Setting, Sum, Web (+12 more)

### Community 4 - "Home Activity and Page"
Cohesion: 0.06
Nodes (4): hide(), onStart(), onWindowFocusChanged(), set()

### Community 6 - "Settings List and Sections"
Cohesion: 0.11
Nodes (21): byUsage(), sized(), argb(), base(), Control, Action, Choice, ColorValue (+13 more)

### Community 7 - "Layers"
Cohesion: 0.14
Nodes (10): Draft, Return, Settings, Layers, sameAs(), with(), AppFilter, FontFilter (+2 more)

### Community 9 - "Settings Panel Screens"
Cohesion: 0.11
Nodes (30): Offer, exactWeights(), ContextWrapper, ActionText(), describe(), FontActions, FontDetails(), NewFont() (+22 more)

### Community 10 - "Panel Text Fields"
Cohesion: 0.06
Nodes (12): LeaveWithScreenReader(), AccessibilityDelegate, PanelField(), readFirst(), SliderRow(), SliderTrack(), SliderValue(), snap() (+4 more)

### Community 11 - "Home Screen Drawing"
Cohesion: 0.06
Nodes (3): fill(), pageInsets(), System Bars and Cutout Insets

### Community 12 - "Font Catalog, Categories and Filter"
Cohesion: 0.09
Nodes (17): BuiltInFont, Category, CUSTOM, CYBERPUNK, DEVELOPER, MODERN, RETRO, SYSTEM (+9 more)

### Community 13 - "App Repository and Launching"
Cohesion: 0.19
Nodes (6): LaunchResult, FAILED, OPENED, PROFILE_REQUESTED, PROFILE_UNAVAILABLE, Launch Results and Paused Profiles

### Community 14 - "AppRepository"
Cohesion: 0.18
Nodes (9): AppRepository, SavedNames, Row, Hold Back Changes While Home Is Visible, LauncherApps App List Loading, LauncherApps App List, Names Never Move Under a Finger, Order Fixed While Home Is Out of Sight (+1 more)

### Community 15 - "Font Loading and Import"
Cohesion: 0.16
Nodes (5): ImportedFont, Fonts, LoadedFont, Font Choice and File Import, Shared font loading and cache

### Community 16 - "Font File Reader"
Cohesion: 0.17
Nodes (10): FontFacts, FontReader, Table, FontReading, Broken, Good, NoLetters, NotAFont (+2 more)

### Community 17 - "Sorting, Hiding and Pinning"
Cohesion: 0.11
Nodes (23): SortBy, INSTALLED, LAST_OPENED, NAME, USE, needsRanks(), Order, orderBy() (+15 more)

### Community 18 - "Wallpaper and Picture Import"
Cohesion: 0.10
Nodes (4): load(), read(), stored(), Picture size limits

### Community 19 - ".loaded"
Cohesion: 0.23
Nodes (3): Source, Source, Source

### Community 20 - "Style.kt"
Cohesion: 0.24
Nodes (3): HexColor, parseHex(), Hex Color Codes

### Community 21 - "Gradle CI Workflow"
Cohesion: 0.08
Nodes (23): Unit Tests for Resolving and Stored Files Only, runs-on, steps, jobs, build, name, on, pull_request (+15 more)

### Community 22 - "Font Loading Imports and Weights"
Cohesion: 0.09
Nodes (8): automaticWeight(), Refusal, sample(), SystemFont, DEFAULT, MONO, SANS, SERIF

### Community 26 - "AppItem"
Cohesion: 0.35
Nodes (6): AppActions, AppItem(), AppList(), PinnedApps(), ShowAll(), spoken()

### Community 27 - "Usage Log and Scores"
Cohesion: 0.15
Nodes (15): anyOpened(), forgotten(), launched(), opened(), unopenedSince(), UsageLog, valid(), at() (+7 more)

### Community 28 - "Uninstall and APK Permissions"
Cohesion: 0.23
Nodes (10): APK Size and Permission Check, SET_WALLPAPER Permission, Rename and Uninstall in the App Menu Plan, Allowed Permissions List, First List Waits for Settings, No Uninstall Line for System Apps (A7), Renamed Second Copy Without Mark (A4), REQUEST_DELETE_PACKAGES Permission (A6) (+2 more)

### Community 29 - "Settings"
Cohesion: 0.17
Nodes (4): Settings, withoutFont(), makeFolder(), save()

### Community 30 - "Font Library Design"
Cohesion: 0.21
Nodes (7): Crash guard for fonts, Font categories, Font download and install (removed), Font search, favorites and filters, Font server (removed), JSON font catalog (removed), SIL Open Font License

### Community 31 - "Style Resolution"
Cohesion: 0.21
Nodes (14): Shadow, Size, Fixed, NoUsage, Tint, Accent, Custom, Text (+6 more)

### Community 33 - "App Startup and First Look"
Cohesion: 0.17
Nodes (3): MrRobotApp, newLook(), Hand-Wired Dependencies

### Community 37 - "HomeBenchmark"
Cohesion: 0.07
Nodes (19): SumTest, HomeBenchmark, StartupProfile, back(), described(), dragSlider(), found(), openLauncher() (+11 more)

### Community 38 - "App Entries and Names"
Cohesion: 0.24
Nodes (13): Entry, EntryKey, App, Shortcut, aToZ(), collator(), named(), rename() (+5 more)

### Community 39 - "JSON File Storage"
Cohesion: 0.29
Nodes (3): JsonFile, AtomicFile JSON Storage Instead of DataStore, Damaged File Recovery

### Community 40 - "Backup.kt"
Cohesion: 0.11
Nodes (15): Backup, Contents, contents(), copy(), Manifest, Matched, matched(), orGone() (+7 more)

### Community 42 - "Dynamic Name Size"
Cohesion: 0.15
Nodes (10): Growth, CALM, NORMAL, STRONG, ByUsage, mostUsed(), size(), sizes() (+2 more)

### Community 43 - "Single App Styles"
Cohesion: 0.18
Nodes (11): AppSettings, Style, changed(), over(), styled(), Page, OwnStyle, SingleAppsTest (+3 more)

### Community 45 - "Name Styling on Home"
Cohesion: 0.20
Nodes (10): Cell, EntryName(), HomeScreen(), Name(), NameLook, Names(), NamesState, nameStyle() (+2 more)

### Community 47 - "PromptPanel.kt"
Cohesion: 0.13
Nodes (5): PromptPanel(), Results(), ChoiceItem(), Ink, Mark()

### Community 48 - "MrRobot Launcher Design"
Cohesion: 0.10
Nodes (25): User-Owned Signing Key, MrRobot Phase 2: Rules and Usage Plan (replaced, never built), 30-Day Cleanup, App Menu Panel, Draw Only When Everything Is Read, EntryKey Text Encoding, Freeze, HomeState (+17 more)

### Community 49 - "2026-12-28-advanced-preferences-analysis.md"
Cohesion: 0.11
Nodes (11): Default Look: 30% Larger and Red, Rules Engine, ap15 launcher, Built-in presets, Seven-phase roadmap, Automatic weight, Dynamic text size, Letter case with title and sentence (+3 more)

### Community 50 - "FramingScreen"
Cohesion: 0.27
Nodes (5): FramingScreen(), Framing, FRAME_PICTURE, PICK_PICTURE, Framing Screen

### Community 51 - "MrRobot Launcher README"
Cohesion: 0.11
Nodes (24): Mr Robot Logo Icon (red hood with white terminal prompt), Angular Red Hood Silhouette, Terminal Prompt Face (>_), Mr Robot Logo Wordmark (hood icon plus name), Mr Robot Bold Italic Red Lettering, AppListStore Implementation Plan, AppListStore, AppSort Strategy Enum (+16 more)

### Community 52 - "Wallpaper Plan and Ownership"
Cohesion: 0.39
Nodes (8): finish(), refresh(), release(), Wallpaper, Dim and Blur Implementation Plan, Ask Before Replacing the Wallpaper, Ownership Check by Wallpaper ID, Picture Import Without Metadata, Wallpaper Manager Class

### Community 53 - "Backups"
Cohesion: 0.22
Nodes (6): saveWhole(), Backups, Result, DONE, UNCHANGED, UNSURE

### Community 54 - "ColorPicker.kt"
Cohesion: 0.14
Nodes (5): ColorPicker(), hexOf(), Shade, shadeOf(), ShadeSquare()

### Community 55 - "openBackup"
Cohesion: 0.16
Nodes (13): BackupLimits, BadBackup, Flaw, DAMAGED, FOREIGN, NEWER, TOO_LARGE, openBackup() (+5 more)

### Community 56 - "valid"
Cohesion: 0.14
Nodes (12): isThere(), valid(), ownName(), onResume(), Backup and Full Looks Implementation Plan, Files, Global Constraints, Release 0.17.0: full looks (+4 more)

### Community 58 - "Wallpaper Picture and Crop"
Cohesion: 0.60
Nodes (4): Crop, Picture, use(), Stored Picture and Crop

### Community 59 - "FontGuard"
Cohesion: 0.20
Nodes (3): FontGuard, FontGuardTest, Imported Fonts

### Community 60 - "onCreate"
Cohesion: 0.18
Nodes (10): Arranged, bringUp(), CloseBeforeKeyboard(), onCreate(), page(), panelFont(), tellSkipped(), topOf() (+2 more)

### Community 61 - "Build Files and Toolchain"
Cohesion: 0.16
Nodes (11): MrRobot Phase 1: Foundation Plan, BlackRed Palette, FlowRow Home Screen, Hood and Prompt Icon, New Toolchain, PAD_ENTRIES Benchmark Padding, Saved Names Cache Fallback, Second Copy Mark (+3 more)

### Community 62 - "LetterCase"
Cohesion: 0.20
Nodes (13): Limits, LetterCase, LOWER, ORIGINAL, SENTENCE, TITLE, UPPER, asPreset() (+5 more)

### Community 63 - "Crop Geometry"
Cohesion: 0.64
Nodes (7): Extent, moved(), scale(), Visible, visible(), Crop Geometry, Pure crop calculation

### Community 64 - "ImportedFile"
Cohesion: 0.21
Nodes (10): ImportedFile, adopt(), Cut, sameCut(), sameFamily(), sums(), with(), withStored() (+2 more)

### Community 65 - "Layout Plan: Spacing, Columns and Alignment"
Cohesion: 0.18
Nodes (13): edges(), KeptPlace, sideEdges(), Page Returns to Its Start After Sorting, Layout Plan: Spacing, Columns and Alignment, Columns Read Across Then Down (L2), First Visible Name Stays in View, Flowing Default Layout (+5 more)

### Community 68 - "PageLayout"
Cohesion: 0.23
Nodes (10): Align, CENTER, END, SPREAD, START, PageLayout, One custom layout for all modes, Red Shell look (+2 more)

### Community 69 - "Preferences Phase 1 Plan"
Cohesion: 0.43
Nodes (7): Preferences Phase 1: Global Appearance Plan, Color Picker, Contrast Warning, JSON Format with Version Upgrades, Layers ViewModel, Settings Described Once, Settings Panel Over Live Page

### Community 70 - "PlaceNames.kt"
Cohesion: 0.27
Nodes (9): columnGap(), columnWidth(), endOfLine(), inColumns(), inLine(), NameBox, Placed, One Baseline per Row (+1 more)

### Community 78 - "Section"
Cohesion: 0.18
Nodes (8): Section, APPS, BARS, COLORS, LAYOUT, LOOKS, TEXT, Setting

### Community 79 - "Task"
Cohesion: 0.17
Nodes (10): Task, FORGET_USE, OPEN_BACKUP, ORIGINAL_NAMES, PICK_LIVE, SAVE_BACKUP, UNDO_RESTORE, Live Wallpaper Picking (+2 more)

### Community 80 - "Backup and full looks: design"
Cohesion: 0.17
Nodes (11): Approaches, Backup and full looks: design, Built differently in 0.16.0, Decisions, Goals, Left to the builder, Risks, Rules (+3 more)

### Community 81 - "Look"
Cohesion: 0.42
Nodes (4): Bars, Colors, Look, textIntoBase()

### Community 83 - "Layer"
Cohesion: 0.28
Nodes (7): Layer, NameActions, None, Prompt, Rename, Two-Line Name Panel, Rename Screen (A2)

### Community 84 - "boxBlur"
Cohesion: 0.43
Nodes (5): blurLine(), boxBlur(), Blur, Blur Preview and Delayed Setting, Box Blur

### Community 85 - "Dim and switch as views of background opacity"
Cohesion: 0.33
Nodes (5): covered(), withWallpaper(), Background Opacity Shows Wallpaper, Dim Reset Guard, Wallpaper Switch and Dim from Opacity

### Community 87 - "Show"
Cohesion: 0.50
Nodes (4): Show, ALL, HIDDEN, UNOPENED

## Knowledge Gaps
- **75 isolated node(s):** `FOREIGN`, `DAMAGED`, `NEWER`, `TOO_LARGE`, `DONE` (+70 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 329 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **35 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Style` connect `Single App Styles` to `Settings Lists and Imports`, `Look, Settings and JSON Format Tests`, `Home Activity and Page`, `Settings List and Sections`, `Layers`, `Home Screen Drawing`, `Font Catalog, Categories and Filter`, `Font Loading and Import`, `Style.kt`, `Font Loading Imports and Weights`, `Text Presets`, `Settings`, `Style Resolution`, `Dynamic Size Tests`, `Imported Fonts Tests`, `Dynamic Name Size`, `Name Styling on Home`, `2026-12-28-advanced-preferences-analysis.md`, `LetterCase`, `ImportedFile`, `Look`?**
  _High betweenness centrality (0.074) - this node is a cross-community bridge._
- **Are the 6 inferred relationships involving `Look` (e.g. with `BackupTest.kt` and `.`a file from version 0-2-0 keeps its look`()`) actually correct?**
  _`Look` has 6 INFERRED edges - model-reasoned connections that need verification._
- **What connects `FOREIGN`, `DAMAGED`, `NEWER` to the rest of the system?**
  _75 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Settings Lists and Imports` be split into smaller, more focused modules?**
  _Cohesion score 0.07259528130671507 - nodes in this community are weakly interconnected._
- **Why does `Settings` connect `Settings` to `Settings Lists and Imports`, `Home Activity and Page`, `Settings List and Sections`, `Settings Panel Screens`, `AppRepository`, `Font Loading and Import`, `Sorting, Hiding and Pinning`, `Wallpaper and Picture Import`, `App Repository and JSON File Imports`, `Text Presets`, `Sorting and Pinning Tests`, `App Startup and First Look`, `Dynamic Size Tests`, `App Name Tests`, `App Entries and Names`, `Backup.kt`, `Imported Fonts Tests`, `Single App Styles`, `Font Filter and Letter Case Tests`, `MrRobot Launcher Design`, `Backups`, `Backups.kt`, `Wallpaper Picture and Crop`, `ImportedFile`, `Look`?**
  _High betweenness centrality (0.064) - this node is a cross-community bridge._
- **Should `Search Prompt and App Index` be split into smaller, more focused modules?**
  _Cohesion score 0.06398809523809523 - nodes in this community are weakly interconnected._
- **Why does `Entry` connect `App Entries and Names` to `Settings Lists and Imports`, `Search Prompt and App Index`, `Panel, Framing and Color Picker UI`, `Home Activity and Page`, `Settings List and Sections`, `Layers`, `Settings Panel Screens`, `Home Screen Drawing`, `App Repository and Launching`, `AppRepository`, `Sorting, Hiding and Pinning`, `Sorting and Pinning Tests`, `AppItem`, `Usage Log and Scores`, `Uninstall and APK Permissions`, `Settings`, `ResultsTest`, `App Name Tests`, `Name Styling on Home`, `onCreate`, `App Filter Tests`, `Layer`?**
  _High betweenness centrality (0.054) - this node is a cross-community bridge._