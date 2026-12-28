# Font library and font server: audit and design

> **Changed by Geovannio on 2026-12-28, after step 3: no server and no downloads. All 38 fonts come inside the app.** This replaces F1, F3, F4 and everything below about the server, catalog, signature, downloads and updates. Font server and download code were built, checked and removed again; neither was ever committed.
>
> **Built as version 0.10.0:** the 18 other fonts are bundled like the first 20: upright only, and 400/500/700 for fonts with one file per weight (F2). They are `builtin:` fonts; Atkinson Hyperlegible Next is under "modern". The release APK is 5,268,158 bytes, so the limit in `check-apk.sh` went from 5 to 5.5 MB. Still no internet permission. In the debug app on the A55 all 38 draw in the list, and an existing page is pixel-identical.
>
> **The list (what is left of step 4) was built on 2026-12-28 as version 0.11.0:** search, favorites, and a filter by category, monospace or proportional, and variable. Imported fonts match neither monospace nor proportional, because nobody measured them. Not built: "recently used", which would need a history. A font is loaded when its row comes near the view and dropped when it is gone, except the last eight; the page's own fonts are kept apart. Favorites are in the settings and need no new version of the file.
>
> **Still open:** cold start and Android 8.

Status: **approved by Geovannio on 2026-12-28, with F1 to F5 as recommended and a public server.** App work starts once layout is committed. The server touches no app file and is built first.

**The 20 fonts (step 1) were built on 2026-12-28 as version 0.9.0.** The APK is 4.01 MB, measured, up from 2.67 MB. All 15 new files have the letters for Portuguese, Tetum and Indonesian. Cascadia Code, Geist and Manrope got the ligature setting, because their files draw `->` as one sign. Settings use Inter 500, or 700 when the phone's bold text is on, as before. Checked in the debug app on the A55: all 20 draw in the list, an existing page is pixel-identical, and the open font list takes about 12 MB more memory, which is freed when it closes. The daily launcher was updated the same day and its page is pixel-identical. Also fixed: with the phone's bold text on, "reset" for the weight of a variable font set it to 100, since 0.3.0; it now returns to automatic. **Still open:** cold start, and Android 8.

**The server (step 2) was built on 2026-12-28,** and differs in these points:

| Here | Built | Why |
|---|---|---|
| The app reads weights from the file | It takes them from the catalog | Tomorrow's two thinnest files claim 250 and 275, an old workaround for Windows. The catalog has 100 and 200 |
| The previous version stays for one release | `previous` in the registry | So that the check for unused files knows about it |
| Public key property not named | `MRROBOT_FONTS_KEY` | `sign-catalog` prints it ready to paste |
| The image builds from any catalog | Only from a signed one | The app would refuse it anyway |

Measured: 18 fonts are 5.69 MB, previews 1 to 10 KB each, the catalog 35 KB (7 KB compressed). All 18 have every letter that English, Portuguese, Tetum and Indonesian need.

Covers phases 1 and 2 of the request of 2026-12-28. Option C is taken as decided: 20 fonts in the app, 18 on your own server, one JSON catalog. It builds on the [typography plan](2026-12-28-typography-analysis.md) (T1 to T8) and comes after the [layout plan](2026-12-28-layout-plan.md).

Numbers are marked **measured** (from the 0.7.0 APK or the font repositories' file lists) or **estimated**.

## 1. Decisions for you

| # | Question | Recommendation | Alternative |
|---|---|---|---|
| F1 | **Internet permission.** The approved design lists it as an anti-goal, the README promises "no internet access", and CI fails when it is present. Option C needs it | Lift that promise. One app, with network code that only runs from the font library. CI then checks an exact list of permissions | Two builds, with and without the library. Keeps the promise for one of them, but doubles releases, signing and testing |
| F2 | **Weights in the APK.** The limit is 5 MB | Upright, and 400, 500 and 700 for fonts with one file per weight, as with IBM Plex Mono today. About 4.3 MB, estimated | Every upright weight: about 4.8 MB, at worst 5.3 MB, which is over the limit. With real italics: about 5.6 MB |
| F3 | **Signed catalog.** Checksums only prove that a file matches the catalog. Whoever controls the server controls both | Sign it from the first release, with a key that stays on your Mac. Costs one script step. If you lose the key, a new APK is needed | HTTPS and checksums only. Adding signatures later means supporting catalogs with and without them |
| F4 | **Where the server is reachable** | A public domain with a public certificate | Only at home or over a VPN. Targeting Android 17, the app then also needs the "local network" permission, which asks the user |
| F5 | **When** | After layout (0.8.0) is finished and committed. Both change `Settings`, `HomeActivity`, `Layers`, `Panel` and `SettingsList` | Start with the server, which touches none of these files |

F1 and F4 change the most.

## 2. What exists

| Area | Today | Used for this |
|---|---|---|
| Built-in fonts | 9 of your 20, listed in `fonts/FontCatalog.kt` | Add 11 entries. No id changes |
| Font ids | `system:`, `builtin:`, `imported:` as text in `Style.font` | Add `library:orbitron` |
| Loading | `ui/Fonts.kt`: off the main thread, one at a time, falls back to the phone's font | Add one more source of files |
| Checking files | `fonts/FontReader.kt` reads names, weights, italic and ligatures, and rejects cut or broken files | Reused unchanged for downloads |
| Crash protection | `fonts/FontGuard.kt` skips an imported font that crashed the app | Extended to downloads |
| Import | .ttf and .otf up to 10 MB, SHA-256, families with several files | Unchanged |
| Storage | `JsonFile`: atomic, survives damage. Fonts in `noBackupFilesDir/fonts` | Same class for the library's own state |
| Draft, compare, single apps, presets, dynamic size | Work with any font id | Nothing to change |
| Defaults | JetBrains Mono 500 at 22 sp. Settings in Inter, but at 400 | Settings go to 500. The rest is already as you ask |
| Colors of the panel | `#141414`, `#FFFFFF`, `#A1A1AA`, `#FF0033`, `#262626` | Already your palette |

**Does not exist:** any networking, downloads, background work, favorites, recently used fonts, categories "retro" and "accessibility", filters, or **backup and restore**. Android's backup is off, and export belongs to the later "looks" phase. The library will use stable ids so that an export can include them, but there is nothing to integrate with now.

### Problems the audit found

1. **The font list loads every font at once.** It is a plain scrolling column and `Fonts.ready` never lets go of a font. With 38 fonts it would also fetch every preview. It has to become a lazy list that releases fonts when it closes.
2. **`.gitignore` excludes `*.json`.** The catalog and its schema would silently be missing from the repository, and so from a Dokploy build.
3. **Android's default User-Agent contains the phone's model and Android build.** That breaks your rule about device data, so the app sends a fixed one.
4. **The import folder is cleaned at every start:** files that are not imported fonts are deleted. Downloads must live in their own folder.
5. **Google's file names contain brackets,** such as `Orbitron[wght].ttf`. They are renamed on the server; the content stays untouched.

## 3. Fonts

All 38 are under the SIL Open Font License 1.1, checked in each license file. That allows bundling and hosting with the license included. Seven have reserved names (IBM Plex Mono, Cascadia Code, Cascadia Mono, Share Tech Mono, Orbitron, Electrolize, Audiowide), so changed versions may not keep the name. We ship every file unmodified, which avoids the question.

37 come from Google's font repository. **Departure Mono is not there;** it comes from its [own repository](https://github.com/rektdeckard/departure-mono), version 1.500, as an .otf. Its code is MIT and the font itself is OFL.

**Languages.** Share Tech Mono, Orbitron and Electrolize list only basic Latin. Portuguese, Tetum and Indonesian should fit in that, but I only read what the fonts declare. Step 1 and the server script check the actual letters (ã õ á à â ç é ê í ó ô ú ñ and capitals) in every file. Anything missing comes from the phone's fonts, as today.

### New in the app

Sizes measured, upright, with F2 as recommended.

| Font | Category | Weights | Files | Size |
|---|---|---|---|---|
| Google Sans Code | Developer | 300 to 800 | 1 | 126 KB |
| Cascadia Code | Developer | 200 to 700 | 1 | 728 KB |
| Geist Mono | Developer | 100 to 900 | 1 | 172 KB |
| Share Tech Mono | Terminal | 400 | 1 | 43 KB |
| Martian Mono | Terminal | 100 to 800 | 1 | 148 KB |
| Chakra Petch | Cyberpunk | 400, 500, 700 | 3 | 235 KB |
| Rajdhani | Cyberpunk | 400, 500, 700 | 3 | 1,163 KB |
| Departure Mono | Retro | 400 | 1 | 84 KB |
| Doto | Retro | 100 to 900 | 1 | 457 KB |
| Geist | Modern | 100 to 900 | 1 | 169 KB |
| Manrope | Modern | 200 to 800 | 1 | 165 KB |
| **Total** | | | **15** | **3,491 KB** |

VT323 moves from "terminal" to "retro" and Inter from "minimalist" to "modern". Categories are not stored, so nobody's settings change.

**APK size**

| | Size | |
|---|---|---|
| Version 0.7.0 | 2.67 MB | measured |
| of which fonts, compressed | 1.14 MB of 2.38 MB, so 48% | measured |
| With 20 fonts | **about 4.3 MB**, at worst 4.7 MB | estimated from 48%, at worst 58% |
| Code for the library | under 0.1 MB, no new libraries | estimated |
| Limit | 5.24 MB | CI |

Rajdhani is a third of the increase, because each file also contains Devanagari. If the real build comes out too large, dropping its 400 weight is the first step.

### On the server

| Font | Category | Weights | Upright | With italic |
|---|---|---|---|---|
| Cascadia Mono | Developer | 200 to 700 | 704 KB | 1,218 KB |
| Victor Mono | Developer | 100 to 700 | 194 KB | 437 KB |
| Azeret Mono | Developer | 100 to 900 | 106 KB | 218 KB |
| Fragment Mono | Developer | 400 | 125 KB | 253 KB |
| DM Mono | Developer | 300, 400, 500 | 150 KB | 306 KB |
| Red Hat Mono | Developer | 300 to 700 | 68 KB | 140 KB |
| Tomorrow | Cyberpunk | 100 to 900, nine steps | 531 KB | 1,087 KB |
| Orbitron | Cyberpunk | 400 to 900 | 39 KB | none |
| Exo 2 | Cyberpunk | 100 to 900 | 304 KB | 606 KB |
| Electrolize | Cyberpunk | 400 | 56 KB | none |
| Michroma | Cyberpunk | 400 | 64 KB | none |
| Audiowide | Cyberpunk | 400 | 70 KB | none |
| Silkscreen | Retro | 400, 700 | 63 KB | none |
| Pixelify Sans | Retro | 400 to 700 | 79 KB | none |
| Handjet | Retro | 100 to 900 | 284 KB | none |
| Plus Jakarta Sans | Modern | 200 to 800 | 176 KB | 359 KB |
| Urbanist | Modern | 100 to 900 | 85 KB | 172 KB |
| Atkinson Hyperlegible Next | Accessibility | 200 to 800 | 115 KB | 238 KB |
| **Total** | | | **3.2 MB** | **5.7 MB** |

**My call: include the italics.** Drawing real italics already works for imported fonts, and nobody pays for a font they do not download. Built-in fonts stay slanted by Android (T1).

Only the weight can be changed. Other axes, such as Handjet's shapes and Doto's roundness, stay at the font's default.

## 4. Structure in the app

```
font list ──> FontLibrary ──> CatalogSync ──> FontServer ──HTTPS──> your server
                  │       └─> Downloads ────────┘
                  └─> InstalledFonts (folders on disk) <── ui/Fonts.kt draws from here
```

| New file | Job | Android-free |
|---|---|---|
| `library/Catalog.kt` | Catalog model, reading, limits, path rules | Yes, unit tested |
| `library/Signature.kt` | Checks the catalog's signature | Yes, unit tested |
| `library/FontServer.kt` | The only class that opens a connection | No |
| `library/CatalogSync.kt` | Cached copy, 24 hours, ETag, manual refresh | No |
| `library/Downloads.kt` | Queue, progress, cancel, install | No |
| `library/InstalledFonts.kt` | Folders on disk: list, install, remove, used space | Yes, unit tested |
| `library/FontLibrary.kt` | Joins the four sources into one list with status, filters and search | Yes, unit tested |
| `ui/settings/LibraryList.kt` | The list with tabs, filters and previews; replaces `FontList.kt` | |
| `ui/settings/LibraryFont.kt` | Details of a font on the server | |

| Changed file | Change |
|---|---|
| `fonts/FontCatalog.kt` | 11 fonts, categories |
| `ui/Fonts.kt` | Load `library:` fonts, guard them, release what is not used |
| `ui/HomeActivity.kt`, `ui/Layers.kt`, `ui/settings/Panel.kt`, `SettingsList.kt` | Open the library, removal, crash notice for `library:` ids, Inter 500 |
| `MrRobotApp.kt` | Creates the library lazily; nothing runs at start |
| `AndroidManifest.xml` | `INTERNET`, and `ACCESS_NETWORK_STATE` for "Wi-Fi only" |
| `app/build.gradle.kts` | Server address and public key per build type |
| `src/debug/` | Network config that allows plain HTTP to `localhost` only |
| `scripts/check-apk.sh` | Exact permission list; fails if a font from the server is in the APK |
| `.gitignore`, `README.md`, `strings.xml`, font and license assets | As described |

**No new library.** Android's own `HttpURLConnection` does everything needed. WorkManager is left out: the largest font is 1.2 MB, and the home app keeps running anyway. If Android does stop it, the unfinished download is discarded and can be started again.

### Where things are kept

```
noBackupFilesDir/
├── settings.json                 unchanged; styles say "library:orbitron"
├── fonts/                        imported fonts, unchanged
├── library.json                  favorites, recently used, Wi-Fi only, last check, ETag
└── library/
    ├── catalog.json              last catalog that passed every check
    ├── new/                      unfinished downloads
    └── orbitron/2.001/           font files, OFL.txt and font.json
cacheDir/font-previews/
```

- **Different from your sketch:** imported fonts stay where they are, because moving them risks existing pages for no gain. Unfinished downloads are not in the cache folder, so that finishing one is a single rename that cannot half happen.
- **The folder is the registry.** A font is installed when its folder exists with a readable `font.json`. There is no second list that could disagree with the disk.
- **The catalog cannot overwrite your choices,** because they are in other files.
- **`settings.json` needs no upgrade.** A page with a downloaded font reads one small extra file at start; other pages read nothing.

### Model

```kotlin
enum class FontSource { SYSTEM, BUILT_IN, DOWNLOADABLE, IMPORTED }

/** One row of the library, whatever its source. Built from the lists above, never stored. */
class LibraryFont(
    val id: String, val name: String, val category: String, val source: FontSource,
    val weights: Weights?, val monospace: Boolean?, val installed: String?, val offered: CatalogFont?,
    val favorite: Boolean, val lastUsed: Long, val state: FontState,
)

sealed interface FontState {
    data object NotDownloaded : FontState
    data object Queued : FontState
    data class Downloading(val bytes: Long, val total: Long, val update: Boolean) : FontState // DOWNLOADING, UPDATING
    data object Validating : FontState
    data object Installed : FontState
    data object UpdateAvailable : FontState
    data class Failed(@StringRes val why: Int) : FontState
}
```

All eight of your states exist. They are worked out from the disk, the catalog and the running downloads, so a stored state can never be wrong after a crash.

### Catalog sync

- **Never at app start.** Opening the font list shows the stored catalog at once. If the last check is over 24 hours old, it asks the server with `If-None-Match` or `If-Modified-Since`.
- A new catalog replaces the old one only after size, signature, format and version pass. One bad font entry is skipped; the others stay.
- On failure: the old catalog stays, and one line says "server not reachable" with "try again".

### Download

1. Check free space, and Wi-Fi if you want that.
2. Fetch into `library/new/`, two fonts at a time at most, and never the same one twice.
3. Compare size and SHA-256 while it arrives. Stop as soon as it is larger than announced.
4. `readFont()` checks the structure, then Android draws a sample under the crash guard.
5. Write `font.json`, then rename the folder. From here on it is installed.

"Get" only installs. "Get and use" also puts the font into the draft, as an import does today, so "apply" still decides.

### Updates

An update exists when the catalog's checksums differ from the installed ones. That is safer than comparing version texts, which every designer writes differently, and it lets you go back to an older version. The new folder goes next to the old one, which is deleted after the switch. The id stays the same, so page, apps and presets are not touched. A font that leaves the catalog stays installed.

### Removal

It asks first and names what uses the font: the page, apps or presets, as the import screen does today. The page and presets go back to the phone's font, single apps to the page's font.

### Security

| Rule | How |
|---|---|
| HTTPS only | The build fails if the release address is not `https://` |
| One origin | Addresses are always base plus relative path. Redirects are refused |
| Paths | Only letters, digits, `.`, `_`, `-` in each part. No `..`, no `/` at the start, no `:` |
| Ids | `[a-z0-9-]`, 2 to 40 characters |
| Limits | Catalog 1 MB and 500 fonts, font file 10 MB, preview 200 KB, license 100 KB |
| Signature (F3) | ECDSA P-256 with SHA-256, in `fonts.json.sig`. Ed25519 is not available on Android 8 |
| Crashing fonts | The existing guard, by id and version, so a fixed update gets a new chance |
| What the server sees | IP address, file requested, and `User-Agent: MrRobot`. No cookies |

### Server address

One place, from Gradle properties, like the signing key:

| Build | Property | If missing |
|---|---|---|
| Release | `MRROBOT_FONTS_URL` | "Discover" is hidden and nothing connects |
| Debug | `MRROBOT_FONTS_URL_DEBUG` | `http://localhost:8080/`, reached with `adb reverse` |
| Benchmark | None | Always off, so measurements stay comparable |

Staging is a release build with another address. Android's documentation does not say whether `localhost` counts as the local network. Tested on the A55 with target 37: it needs no permission.

## 5. Library screen

One list instead of separate "font family", "font library" and "manage fonts" pages. It stays in the terminal look and works for the page and for single apps.

```
 < font                                    unsaved
 [all]  installed  discover  favorites  custom
 search ____________________________
 + filter   cyberpunk, variable

 cyberpunk
 (x) Oxanium                                    *
     Calendar  Clock  Drive
     built-in, 200 to 800
 ( ) Orbitron                                   -
     github  terminal  whatsapp         (picture)
     400 to 900, 43 KB                    [ get ]
 ( ) Exo 2                                      -
     github  terminal  whatsapp
     downloading 212 of 611 KB         [ cancel ]

 2 updates, 390 KB                   [ update all ]
```

- **Filters:** category, source, updates, monospace or proportional, variable, recently used.
- **Details:** all four preview lines, description, designer, license, size, "get", "get and use", "remove".
- **Previews:** one WebP per font, white on transparent, colored by the app. That covers dark and light with one file. They load only when visible. Without one, the name appears in Inter with "no preview".
- **Comparing:** pick a font and hold "compare", which exists.
- **Storage:** used space, "clear previews", "remove all downloads". Built-in fonts offer no removal.

## 6. Catalog

`catalog/v1/fonts.json`. A breaking change gets `v2/`, so older apps keep working. Values below are real except the ones marked `<generated>`.

```json
{
  "schemaVersion": 1,
  "catalogVersion": "1.0.0",
  "updatedAt": "2026-12-28T00:00:00Z",
  "minimumAppVersionCode": 10,
  "categories": [{ "id": "cyberpunk", "name": "Cyberpunk", "order": 3 }],
  "fonts": [{
    "id": "orbitron",
    "name": "Orbitron",
    "description": "Geometric futuristic display typeface.",
    "category": "cyberpunk",
    "tags": ["futuristic", "technology"],
    "designer": "Matt McInerney",
    "version": "<generated>",
    "enabled": true,
    "featured": true,
    "order": 1,
    "monospace": false,
    "defaultWeight": 500,
    "recommendedSize": 24,
    "files": [{
      "path": "fonts/orbitron/<generated>/Orbitron-Variable.ttf",
      "format": "ttf", "style": "normal", "weightMin": 400, "weightMax": 900,
      "sizeBytes": 38576, "sha256": "<generated>"
    }],
    "preview": { "path": "previews/orbitron/<generated>.webp", "sizeBytes": "<generated>", "sha256": "<generated>" },
    "license": {
      "type": "OFL-1.1", "path": "fonts/orbitron/<generated>/OFL.txt",
      "sizeBytes": "<generated>", "sha256": "<generated>",
      "sourceUrl": "https://github.com/google/fonts/tree/main/ofl/orbitron"
    }
  }]
}
```

Different from your example:

| Change | Why |
|---|---|
| No `variable`, `supportedWeights`, `supportedStyles` | They follow from `files`. Stored twice, they can contradict each other |
| Preview path contains the version | It can be cached forever, and a new picture has a new address |
| License has size and checksum | It is downloaded too, and counts toward the size shown |
| Optional `minimumAppVersionCode` per font | One font that needs a newer app must not block the others |
| `enabled: false` hides a font from "discover" | Installed copies stay |

Unknown fields are ignored. An unknown category is shown under the name the server gives it, so new categories need no app update.

## 7. Server

```
font-server/
├── registry/orbitron.toml        what a person decides: description, category, tags, order
├── public/                       the only folder that is served
│   ├── catalog/v1/fonts.json, fonts.json.sig
│   ├── fonts/orbitron/<version>/
│   ├── previews/orbitron/<version>.webp
│   └── schemas/fonts.schema.json
├── scripts/                      add-font, generate-previews, generate-catalog, validate-catalog, sign-catalog
├── nginx.conf  Dockerfile  docker-compose.yml  README.md
```

It lives in this repository, and Dokploy builds from the subfolder. The cost is about 6 MB in git, plus every later font version. A repository of its own is an easy move later.

**Scripts:** Python with fontTools, Pillow and jsonschema, on your Mac only. Everything measurable is read from the files. The same input gives the same output, byte for byte.

**`validate-catalog` fails on:** schema errors, double ids, missing files, licenses or previews, wrong sizes or checksums, missing letters, a file changed under an existing version, and files that nothing refers to.

**Container:** NGINX without root, read-only, no directory listing, only GET and HEAD, `/healthz`. HTTPS ends at Dokploy's proxy.

| Path | Caching |
|---|---|
| `catalog/` | `no-cache` with ETag: asked every time, usually answered with 304 |
| `fonts/`, `previews/` | One year, `immutable` |

- JSON and TTF are compressed on the way. In the APK that halves fonts.
- **Access logs are off,** so no IP addresses are kept. You can turn them on.
- **Publishing order:** with Docker, everything switches together. For MinIO or plain hosting, the README copies fonts first and the catalog last. The previous version of a font stays for one release, because phones may use the old catalog for a day.

**A new font later:** `add-font` with its files, edit the `.toml`, generate, validate, sign, deploy. No app build.

## 8. Risks

| Risk | Answer |
|---|---|
| APK over 5 MB | Real size known after step 1. Over the limit, I stop and ask |
| Signing key lost or stolen | Kept like the release key, with your backup. Replacing it needs an app update |
| A font crashes Android's font code | Structure check, test drawing, crash guard |
| Slower start | No network, catalog or library list at start. Benchmark with a downloaded font on the page; limit 500 ms |
| Memory with 38 fonts | Lazy list that releases fonts; measured before and after |
| Changing `Fonts.kt` breaks imports | Existing tests, plus the import checks on the phone again |
| Android 17 expects public certificates to be logged (Certificate Transparency) | Let's Encrypt does this. Private certificates may fail |

## 9. Steps

Each one is usable on its own and gets a fresh review.

| # | Step | Done when |
|---|---|---|
| 0 | Layout 0.8.0 finished and committed | Clean branch to start from |
| 1 | **20 fonts in the app**, Inter 500 in settings | Existing pages are pixel-identical; every weight draws; letters checked; APK measured |
| 2 | **Server** with 18 fonts | Validation passes; the container runs on your Mac; caching, 304, types and blocked paths checked with `curl` |
| 3 | **Catalog, download, install** in the app | Wrong checksum, wrong signature, cut connection, full storage and no network all leave the app as it was |
| 4 | **Library screen** | All 18 can be found, previewed, installed, used offline and removed; a 19th appears without a new APK |
| 5 | **Updates, storage, measuring, README** | An update keeps every setting; all numbers from your section 18 reported as measured |

**Tests.** Unit tests for the parts marked above, as agreed in D4. On the A55: everything visible, offline, and an unstable connection. Android 8 needs an emulator image, which is not installed yet. I cannot test other physical phones.

**Approving this also covers** downloading the font files listed in section 3 from Google's repository and Departure Mono's. Commits, installs on your phone and any deployment are asked for separately.
