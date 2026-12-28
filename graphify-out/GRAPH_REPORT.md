# Graph Report - MrRobot-Launcher  (2026-12-28)

## Corpus Check
- 92 files · ~84,478 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 64 file(s) not represented in the graph (top: .ttf 48, .xml 7, (none) 3)
- WARNING: 64 of 156 files seen (41%) have no supported extractor and are missing from this graph entirely. It may look complete while representing only part of the codebase.

## Summary
- 1488 nodes · 4131 edges · 78 communities (55 shown, 23 thin omitted)
- Extraction: 92% EXTRACTED · 8% INFERRED · 0% AMBIGUOUS · INFERRED: 324 edges (avg confidence: 0.85)
- Token cost: 394,983 input · 0 output

## Graph Freshness
- Built from commit: `2d500107`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- Settings Lists and Imports
- Search Prompt and App Index
- Panel, Framing and Color Picker UI
- Look, Settings and JSON Format Tests
- Home Activity and Page
- Name Placement and Layout Plan
- Settings List and Sections
- Panel Layers and Drafts
- Font Reader Tests
- Settings Panel Screens
- Panel Text Fields
- Home Screen Drawing
- Font Catalog, Categories and Filter
- App Repository and Launching
- Panel Rows and Controls
- Font Loading and Import
- Font File Reader
- Sorting, Hiding and Pinning
- Wallpaper and Picture Import
- System Fonts and Typefaces
- Sizes and Tints
- Gradle CI Workflow
- Font Loading Imports and Weights
- Text Presets
- Sorting and Pinning Tests
- App List and Hidden Apps Filter
- Usage Log and Scores
- Uninstall and APK Permissions
- App Settings and Test Imports
- Font Library Design
- Style Resolution
- Search Results and Sum Tests
- App Startup and First Look
- Wallpaper Design and Blur
- Dynamic Size Tests
- App Name Tests
- Home Screen Benchmarks
- App Entries and Names
- JSON File Storage
- Benchmark Target Helpers
- Imported Fonts Tests
- Dynamic Name Size
- Single App Styles
- Kept Scroll Place
- Name Styling on Home
- Font Filter and Letter Case Tests
- Launcher Design Decisions
- Typography Analysis
- Framing Screen and Live Wallpaper
- README and Logos
- Wallpaper Plan and Ownership
- Old App List Store Plan
- Phase 2 Rules Plan (Replaced)
- Advanced Preferences Analysis
- Phase 1 Foundation Plan
- Wallpaper Picture and Crop
- Font Crash Guard
- Startup Profile Generator
- Build Files and Toolchain
- Letter Case
- Crop Geometry
- Names Page and Scrolling
- Kept Place and Page Edges
- App Filter Tests
- Roadmap and Phase Limits
- Exact Font Weights
- Preferences Phase 1 Plan
- Usage Log Tests

## God Nodes (most connected - your core abstractions)
1. `Style` - 73 edges
2. `Entry` - 59 edges
3. `Settings` - 47 edges
4. `Look` - 47 edges
5. `ImportedFont` - 36 edges
6. `UsageLog` - 36 edges
7. `Fonts` - 35 edges
8. `Situation` - 32 edges
9. `AppRepository` - 30 edges
10. `onCreate()` - 29 edges

## Surprising Connections (you probably didn't know these)
- `App Menu Panel` --conceptually_related_to--> `NameActionsPanel()`  [INFERRED]
  docs/superpowers/plans/2026-12-27-mrrobot-phase-2-rules-and-usage.md → app/src/main/java/io/github/zemalay/mrrobot/ui/settings/Panel.kt
- `Settings Screen` --conceptually_related_to--> `SettingsPanel()`  [INFERRED]
  docs/superpowers/plans/2026-12-27-mrrobot-phase-2-rules-and-usage.md → app/src/main/java/io/github/zemalay/mrrobot/ui/settings/Panel.kt
- `Hand-Wired Dependencies` --conceptually_related_to--> `MrRobotApp`  [INFERRED]
  docs/superpowers/specs/2026-12-27-mrrobot-launcher-design.md → app/src/main/java/io/github/zemalay/mrrobot/MrRobotApp.kt
- `MrRobot Launcher` --conceptually_related_to--> `MrRobotApp`  [INFERRED]
  README.md → app/src/main/java/io/github/zemalay/mrrobot/MrRobotApp.kt
- `Launch Counting` --references--> `OPENED`  [EXTRACTED]
  docs/superpowers/plans/2026-12-28-preferences-phase-1-appearance.md → app/src/main/java/io/github/zemalay/mrrobot/apps/Entry.kt

## Import Cycles
- None detected.

## Hyperedges (group relationships)
- **Light Budget Enforcement** — docs_superpowers_specs_2026_12_27_mrrobot_launcher_design_light_budgets, docs_superpowers_plans_2026_12_27_mrrobot_phase_1_foundation_light_budgets_proof, docs_superpowers_plans_2026_12_27_mrrobot_phase_1_foundation_apk_size_and_permission_check, docs_superpowers_specs_2026_12_28_app_menu_plan_allowed_permissions_list, readme_light_promises [INFERRED 0.85]
- **Names Never Move in Sight** — docs_superpowers_specs_2026_12_27_mrrobot_launcher_design_names_never_move_under_a_finger, docs_superpowers_plans_2026_12_27_mrrobot_phase_1_foundation_hold_back_changes_while_home_is_visible, docs_superpowers_plans_2026_12_27_mrrobot_phase_2_rules_and_usage_homestate, docs_superpowers_specs_2026_12_28_hidden_apps_plan_order_fixed_while_home_is_out_of_sight [INFERRED 0.85]
- **One way to set each value** — docs_superpowers_specs_2026_12_28_advanced_preferences_analysis_d2_ignore_rules_instead_of_freeze, docs_superpowers_specs_2026_12_28_advanced_preferences_analysis_background_color_with_opacity_over_wallpaper, docs_superpowers_specs_2026_12_28_typography_analysis_bold_is_a_weight_not_a_style, docs_superpowers_specs_2026_12_28_wallpaper_design_w3_opacity_removed_from_the_background_picker, docs_superpowers_specs_2026_12_28_wallpaper_design_dim_and_switch_as_views_of_background_opacity [INFERRED 0.85]
- **The real page is the preview** — docs_superpowers_specs_2026_12_28_advanced_preferences_analysis_settings_panel_over_the_live_page, docs_superpowers_specs_2026_12_28_typography_analysis_three_previews_with_one_renderer, docs_superpowers_specs_2026_12_28_wallpaper_design_blur_preview_on_the_page [INFERRED 0.85]
- **Startup Survives Damaged Data** — docs_superpowers_specs_2026_12_27_mrrobot_launcher_design_startup_independent_of_good_data, docs_superpowers_plans_2026_12_27_mrrobot_phase_2_rules_and_usage_two_datastore_files, docs_superpowers_plans_2026_12_28_preferences_phase_1_appearance_damaged_file_recovery, docs_superpowers_plans_2026_12_28_preferences_phase_1_appearance_json_format_with_version_upgrades [INFERRED 0.85]
- **Superseded font download pipeline** — docs_superpowers_specs_2026_12_28_font_library_design_f1_internet_permission_for_the_library_superseded, docs_superpowers_specs_2026_12_28_font_library_design_font_server_removed, docs_superpowers_specs_2026_12_28_font_library_design_json_font_catalog_removed, docs_superpowers_specs_2026_12_28_font_library_design_f3_signed_catalog_superseded, docs_superpowers_specs_2026_12_28_font_library_design_font_download_and_install_removed [INFERRED 0.95]

## Communities (78 total, 23 thin omitted)

### Community 0 - "Settings Lists and Imports"
Cohesion: 0.06
Nodes (3): pinned(), Ink, fontName()

### Community 1 - "Search Prompt and App Index"
Cohesion: 0.07
Nodes (20): sameCut(), sameFamily(), with(), AppIndex, Name, onEnter(), Result, App (+12 more)

### Community 3 - "Look, Settings and JSON Format Tests"
Cohesion: 0.07
Nodes (16): JsonFormat, Bars, Colors, isThere(), Look, textIntoBase(), valid(), PageLayout (+8 more)

### Community 4 - "Home Activity and Page"
Cohesion: 0.06
Nodes (12): Arranged, bringUp(), CloseBeforeKeyboard(), onCreate(), onStart(), onWindowFocusChanged(), Page, page() (+4 more)

### Community 5 - "Name Placement and Layout Plan"
Cohesion: 0.12
Nodes (22): Align, CENTER, END, SPREAD, START, columnGap(), columnWidth(), endOfLine() (+14 more)

### Community 6 - "Settings List and Sections"
Cohesion: 0.09
Nodes (29): byUsage(), sized(), argb(), base(), Control, Action, Choice, ColorValue (+21 more)

### Community 7 - "Panel Layers and Drafts"
Cohesion: 0.09
Nodes (16): styled(), Draft, Layer, NameActions, None, Prompt, Rename, Return (+8 more)

### Community 9 - "Settings Panel Screens"
Cohesion: 0.14
Nodes (26): ActionText(), describe(), FontActions, FontDetails(), NameField(), NewFont(), Sample(), NameActionsPanel() (+18 more)

### Community 10 - "Panel Text Fields"
Cohesion: 0.06
Nodes (3): AccessibilityDelegate, PanelField(), snap()

### Community 11 - "Home Screen Drawing"
Cohesion: 0.07
Nodes (3): fill(), pageInsets(), System Bars and Cutout Insets

### Community 12 - "Font Catalog, Categories and Filter"
Cohesion: 0.09
Nodes (18): BuiltInFont, Category, CUSTOM, CYBERPUNK, DEVELOPER, MODERN, RETRO, SYSTEM (+10 more)

### Community 13 - "App Repository and Launching"
Cohesion: 0.12
Nodes (11): AppRepository, LaunchResult, FAILED, OPENED, PROFILE_REQUESTED, PROFILE_UNAVAILABLE, Hold Back Changes While Home Is Visible, Launch Results and Paused Profiles (+3 more)

### Community 14 - "Panel Rows and Controls"
Cohesion: 0.14
Nodes (18): SavedNames, Row, PromptPanel(), Results(), ColorPicker(), Shade, shadeOf(), ShadeSquare() (+10 more)

### Community 15 - "Font Loading and Import"
Cohesion: 0.16
Nodes (6): ImportedFont, Candidate, Fonts, LoadedFont, tellSkipped(), Font Choice and File Import

### Community 16 - "Font File Reader"
Cohesion: 0.17
Nodes (9): FontFacts, FontReader, Table, FontReading, Broken, Good, NoLetters, NotAFont (+1 more)

### Community 17 - "Sorting, Hiding and Pinning"
Cohesion: 0.10
Nodes (24): SortBy, INSTALLED, LAST_OPENED, NAME, USE, hide(), needsRanks(), Order (+16 more)

### Community 18 - "Wallpaper and Picture Import"
Cohesion: 0.10
Nodes (4): load(), read(), stored(), Picture Import Without Metadata

### Community 19 - "System Fonts and Typefaces"
Cohesion: 0.13
Nodes (9): Source, Source, sample(), Source, SystemFont, DEFAULT, MONO, SANS (+1 more)

### Community 20 - "Sizes and Tints"
Cohesion: 0.17
Nodes (12): HexColor, parseHex(), Size, ByUsage, Fixed, NoUsage, Tint, Accent (+4 more)

### Community 21 - "Gradle CI Workflow"
Cohesion: 0.08
Nodes (23): Unit Tests for Resolving and Stored Files Only, runs-on, steps, jobs, build, name, on, pull_request (+15 more)

### Community 24 - "Text Presets"
Cohesion: 0.18
Nodes (11): TextPreset, asPreset(), freeName(), keeping(), looksLike(), preset(), with(), add() (+3 more)

### Community 26 - "App List and Hidden Apps Filter"
Cohesion: 0.15
Nodes (13): AppFilter, Show, ALL, HIDDEN, UNOPENED, AppActions, AppItem(), AppList() (+5 more)

### Community 27 - "Usage Log and Scores"
Cohesion: 0.19
Nodes (14): anyOpened(), forgotten(), launched(), opened(), unopenedSince(), UsageLog, valid(), at() (+6 more)

### Community 28 - "Uninstall and APK Permissions"
Cohesion: 0.14
Nodes (14): ORIGINAL_NAMES, APK Size and Permission Check, SET_WALLPAPER Permission, Rename and Uninstall in the App Menu Plan, Allowed Permissions List, First List Waits for Settings, No Uninstall Line for System Apps (A7), Own Names Survive Reset Everything (A5) (+6 more)

### Community 29 - "App Settings and Test Imports"
Cohesion: 0.22
Nodes (6): AppSettings, Settings, withoutFont(), FontCatalogTest, Names Stored Outside AppSettings, Hidden and Pinned Stored in Settings

### Community 30 - "Font Library Design"
Cohesion: 0.19
Nodes (8): Crash guard for fonts, Font categories, Font download and install (removed), Font search, favorites and filters, Font server (removed), JSON font catalog (removed), Letter check for Portuguese, Tetum and Indonesian, SIL Open Font License

### Community 31 - "Style Resolution"
Cohesion: 0.20
Nodes (8): Shadow, Drawn, over(), resolve(), OwnStyle, ResolveTest, Layered Style Resolving, Typography for individual apps

### Community 33 - "App Startup and First Look"
Cohesion: 0.16
Nodes (3): MrRobotApp, newLook(), Hand-Wired Dependencies

### Community 34 - "Wallpaper Design and Blur"
Cohesion: 0.18
Nodes (7): blurLine(), boxBlur(), Blur, pictureShows(), Blur Preview and Delayed Setting, Box Blur, Picture size limits

### Community 37 - "Home Screen Benchmarks"
Cohesion: 0.29
Nodes (4): HomeBenchmark, scrollDownAndUp(), Light Budgets Proof, Light Budgets

### Community 38 - "App Entries and Names"
Cohesion: 0.24
Nodes (13): Entry, EntryKey, App, Shortcut, Limits, aToZ(), collator(), named() (+5 more)

### Community 39 - "JSON File Storage"
Cohesion: 0.18
Nodes (6): JsonFile, AtomicFile JSON Storage Instead of DataStore, Damaged File Recovery, JSON Format with Version Upgrades, Settings and Usage in Separate Files, Startup Independent of Good Data

### Community 40 - "Benchmark Target Helpers"
Cohesion: 0.31
Nodes (9): back(), described(), dragSlider(), found(), openSection(), openSettings(), scrollable(), search() (+1 more)

### Community 42 - "Dynamic Name Size"
Cohesion: 0.17
Nodes (10): Growth, CALM, NORMAL, STRONG, mostUsed(), size(), sizes(), Dynamic Size and Columns Conflict (+2 more)

### Community 43 - "Single App Styles"
Cohesion: 0.30
Nodes (4): Style, changed(), over(), SingleAppsTest

### Community 45 - "Name Styling on Home"
Cohesion: 0.23
Nodes (7): Cell, EntryName(), Name(), NameLook, nameStyle(), ownLooks(), Place

### Community 48 - "Launcher Design Decisions"
Cohesion: 0.15
Nodes (13): User-Owned Signing Key, Only Launcher Openings Count, Home Wallpaper Only, MrRobot Launcher Design, 30-Day Data Retention, Anti-goals, ap15, JSON Backup (+5 more)

### Community 49 - "Typography Analysis"
Cohesion: 0.18
Nodes (3): Font catalog with fixed text ids, Ligatures off by default, Shared font loading and cache

### Community 50 - "Framing Screen and Live Wallpaper"
Cohesion: 0.20
Nodes (9): FramingScreen(), onResume(), Task, FORGET_USE, FRAME_PICTURE, PICK_LIVE, PICK_PICTURE, Framing Screen (+1 more)

### Community 51 - "README and Logos"
Cohesion: 0.20
Nodes (11): Mr Robot Logo Icon (red hood with white terminal prompt), Angular Red Hood Silhouette, Terminal Prompt Face (>_), Mr Robot Logo Wordmark (hood icon plus name), Mr Robot Bold Italic Red Lettering, MrRobot Launcher README, Last Launcher, Light Promises (+3 more)

### Community 52 - "Wallpaper Plan and Ownership"
Cohesion: 0.25
Nodes (11): finish(), refresh(), release(), Background Opacity Shows Wallpaper, Wallpaper, Dim and Blur Implementation Plan, Ask Before Replacing the Wallpaper, Dim Reset Guard, Ownership Check by Wallpaper ID (+3 more)

### Community 53 - "Old App List Store Plan"
Cohesion: 0.29
Nodes (11): AppListStore Implementation Plan, AppListStore, AppSort Strategy Enum, Baseline Build, Existing Quirks Stay, LauncherActivity (old Java app), List Is the Lock, No Java 8 Library APIs (+3 more)

### Community 54 - "Phase 2 Rules Plan (Replaced)"
Cohesion: 0.27
Nodes (11): MrRobot Phase 2: Rules and Usage Plan (replaced, never built), 30-Day Cleanup, App Menu Panel, Draw Only When Everything Is Read, EntryKey Text Encoding, Freeze, HomeState, Look Presets (+3 more)

### Community 55 - "Advanced Preferences Analysis"
Cohesion: 0.25
Nodes (4): Default Look: 30% Larger and Red, Rules Engine, ap15 launcher, Built-in presets

### Community 56 - "Phase 1 Foundation Plan"
Cohesion: 0.27
Nodes (9): MrRobot Phase 1: Foundation Plan, BlackRed Palette, FlowRow Home Screen, Hood and Prompt Icon, LauncherApps App List Loading, Saved Names Cache Fallback, Second Copy Mark, Set as Home App Prompt (+1 more)

### Community 58 - "Wallpaper Picture and Crop"
Cohesion: 0.39
Nodes (5): Crop, Picture, Framing, use(), Stored Picture and Crop

### Community 59 - "Font Crash Guard"
Cohesion: 0.33
Nodes (3): FontGuard, Font Loading and Import, Imported Fonts

### Community 61 - "Build Files and Toolchain"
Cohesion: 0.25
Nodes (4): New Toolchain, PAD_ENTRIES Benchmark Padding, Kotlin and Compose Rewrite, Optional Release Signing

### Community 62 - "Letter Case"
Cohesion: 0.25
Nodes (7): LetterCase, LOWER, ORIGINAL, SENTENCE, TITLE, UPPER, Letter case with title and sentence

### Community 63 - "Crop Geometry"
Cohesion: 0.64
Nodes (7): Extent, moved(), scale(), Visible, visible(), Crop Geometry, Pure crop calculation

### Community 64 - "Names Page and Scrolling"
Cohesion: 0.54
Nodes (3): HomeScreen(), Names(), NamesState

### Community 65 - "Kept Place and Page Edges"
Cohesion: 0.33
Nodes (6): edges(), KeptPlace, sideEdges(), Page Returns to Its Start After Sorting, First Visible Name Stays in View, Page Edges in dp (L5)

### Community 67 - "Roadmap and Phase Limits"
Cohesion: 0.33
Nodes (4): Phase limits for speed and size, Seven-phase roadmap, Frame timing while opening search, Startup profile renewed

### Community 68 - "Exact Font Weights"
Cohesion: 0.40
Nodes (3): exactWeights(), ContextWrapper, Automatic weight

### Community 69 - "Preferences Phase 1 Plan"
Cohesion: 0.60
Nodes (5): Preferences Phase 1: Global Appearance Plan, Color Picker, Contrast Warning, Layers ViewModel, Settings Panel Over Live Page

## Knowledge Gaps
- **64 isolated node(s):** `PROFILE_REQUESTED`, `PROFILE_UNAVAILABLE`, `FAILED`, `SYSTEM`, `DEVELOPER` (+59 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 288 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **23 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Entry` connect `App Entries and Names` to `Settings Lists and Imports`, `Search Prompt and App Index`, `Panel, Framing and Color Picker UI`, `Home Activity and Page`, `Settings List and Sections`, `Panel Layers and Drafts`, `Settings Panel Screens`, `Home Screen Drawing`, `App Repository and Launching`, `Panel Rows and Controls`, `Sorting, Hiding and Pinning`, `Sorting and Pinning Tests`, `App List and Hidden Apps Filter`, `Usage Log and Scores`, `Uninstall and APK Permissions`, `Search Results and Sum Tests`, `App Name Tests`, `Name Styling on Home`, `Phase 1 Foundation Plan`, `Names Page and Scrolling`, `App Filter Tests`?**
  _High betweenness centrality (0.093) - this node is a cross-community bridge._
- **Are the 5 inferred relationships involving `Look` (e.g. with `.`a file from version 0-2-0 keeps its look`()` and `.`a layout is kept, and corrected where it is out of range`()`) actually correct?**
  _`Look` has 5 INFERRED edges - model-reasoned connections that need verification._
- **What connects `PROFILE_REQUESTED`, `PROFILE_UNAVAILABLE`, `FAILED` to the rest of the system?**
  _64 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Settings Lists and Imports` be split into smaller, more focused modules?**
  _Cohesion score 0.06349206349206349 - nodes in this community are weakly interconnected._
- **Why does `Style` connect `Single App Styles` to `Settings Lists and Imports`, `Search Prompt and App Index`, `Look, Settings and JSON Format Tests`, `Home Activity and Page`, `Settings List and Sections`, `Panel Layers and Drafts`, `Home Screen Drawing`, `Font Catalog, Categories and Filter`, `Font Loading and Import`, `Sizes and Tints`, `Font Loading Imports and Weights`, `Text Presets`, `App Settings and Test Imports`, `Style Resolution`, `Dynamic Size Tests`, `Imported Fonts Tests`, `Dynamic Name Size`, `Name Styling on Home`, `Typography Analysis`, `Letter Case`?**
  _High betweenness centrality (0.090) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `ImportedFont` (e.g. with `.`a file from version 0-2-0 keeps its look`()` and `.`what is written is read back`()`) actually correct?**
  _`ImportedFont` has 2 INFERRED edges - model-reasoned connections that need verification._
- **Should `Search Prompt and App Index` be split into smaller, more focused modules?**
  _Cohesion score 0.07188778492109878 - nodes in this community are weakly interconnected._