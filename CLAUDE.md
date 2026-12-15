# RIFT: project rules

These rules apply to everyone who works on this codebase, people and AI agents alike. Follow them in every change.
If a change breaks a rule, fix the change. Only change a rule in the same commit that explains why.

## What this is
- RIFT is an Android companion for League of Legends: Wild Rift: counter picks (also as a floating bubble over the game),
  tier list, champion builds, items and patch notes. Kotlin, Jetpack Compose, Material 3.
- Made by **Eslam Elaraby** (the credit string is `about_line`). Not affiliated with Riot Games, WildRiftFire or MOBAFire.
- Application ID `com.PixelBytes.RiftCoach` (keep the casing; never change it, Android would treat it as a new app).
  Code package `com.pixelbytes.riftcoach`.
- minSdk 31, targetSdk 36, JDK 21. Build: `gradlew.bat testDebugUnitTest assembleRelease`
  (set `JAVA_HOME` to the JDK 21 install). The release APK is signed with the debug key for sideloading;
  ship it as `RIFT-vX.Y.apk` in the project root (ignored by git). Bump `versionCode` and `versionName` on every release.

## Data sources (read before touching data/)
- Game data comes from **wildriftfire.com HTML pages only**: home (champions + lane stats), `/guide/<slug>`,
  `/item-list`, `/tier-list`. Their robots.txt disallows `/json/` and `/ajax/`: never fetch those.
- Patch notes come from wildrift.leagueoflegends.com (`__NEXT_DATA__` JSON on the game-updates page).
- Be polite: guides are fetched one champion at a time when needed and cached for a day; lists sync at most every 12 h.
  Never add bulk crawling.
- Every screen that shows WildRiftFire data shows `SourceNote` (the attribution and no-affiliation disclaimer).
- There is no AI and no API key in this app. Screenshot reading is on-device OCR (ML Kit via Play services).

## Package layout (layer first, then feature)
```
com.pixelbytes.riftcoach
├── RiftApp.kt          Application + manual DI container (settings, repository); Context.riftApp
├── MainActivity.kt     hosts Compose and the system flows (overlay permission, capture consent, photo picker)
├── data/               no Compose UI, no composables
│   ├── model/          plain data classes and Lane
│   ├── remote/         Http, WildRiftFireParser, OfficialSiteParser (parsers are pure and unit-tested)
│   ├── local/          DiskCache (files), JsonCodec (cache format)
│   ├── settings/       Settings (SharedPreferences "coach"), ThemeMode
│   ├── ocr/            ScreenTextReader (ML Kit)
│   └── RiftRepository  the single source of game data: cache first, network on sync()
├── domain/             pure Kotlin rules, no android.*: CounterPicker, NameMatcher
├── ui/
│   ├── main/           App (root composable), MainViewModel, Tab
│   ├── theme/          Theme, Palette, TierColors
│   ├── components/     composables used by 2+ screens (GameIcon, FloatingNav, SearchField, LanePicker…)
│   └── coach/ tiers/ champions/ items/ patch/ settings/   one package per screen
└── overlay/            BubbleService (windows + lifecycle), BubblePanel (its UI), ScreenCapture
```
- **Dependencies point one way**: `ui` and `overlay` → `domain` → `data.model`; `ui`/`overlay` → `data`.
  `data` and `domain` never import `ui` or `overlay`. `domain` never imports `android.*`.
- Overlay UI reuses screen composables (`CounterPanel`, `TierList`) instead of copying them.
- A new screen gets its own `ui/<feature>/` package; its pure logic goes in `domain/` or `data/` with a test.
- A composable used by one screen stays `private` in that screen's package. It moves to `ui/components` when a
  second screen needs it. Default to `private`; use `internal` only for other files in the same package.

## Architecture
- `MainViewModel` is the single state holder for the app screen. Screens get `vm` and read its state / call its
  functions; they never touch `data/` (repository, settings, files, network) themselves.
- `CounterState` is the shared state holder for the enemy picker. The ViewModel owns one, `BubbleService` another.
- All I/O is `suspend` on `Dispatchers.IO` inside the repository or reader. No `Thread {}`, no blocking calls on main.
- Preferences live only in `data/settings/Settings`. Keys are permanent: renaming one resets it for every user.
  Enums stored there (`Lane`, `ThemeMode`) and the `Palettes` order are stored formats: only append.
- Errors are shown, never swallowed silently: sync errors in `vm.syncError`, guide errors in the sheet/panel, scan
  errors in `ScanStatus.Failed`.

## Localization (mandatory)
- **No user-visible text in Kotlin or XML.** Every string goes in `res/values/strings.xml` **and**
  `res/values-ar/strings.xml` in the same change. Arabic is Egyptian-friendly but clear.
- Composables use `stringResource(R.string.x, args)`; services and other code use `getString(...)`.
- Use format args (`%1$s`, `%1$.1f`); never build a sentence by gluing translated pieces with words in code.
- Brand and proper names (`app_name`, palette names, language endonyms) are `translatable="false"`.
- Data from the sites (champion, item, rune, category names, patch titles) stays as the site writes it.
  Known build headings are mapped to our strings in `GuideCard.headingText`.
- The app language is set with `AppCompatDelegate.setApplicationLocales` (Settings > Language). RTL comes from the
  locale: never force a layout direction.

## Code style
- Kotlin official style: 4-space indent, trailing commas in multi-line lists, lines up to about 140 chars.
- Explicit imports in new code (no wildcard imports); remove unused ones.
- One main declaration per file, file named after it. No `Utils.kt` / `Helpers.kt` grab-bags.
- Aim for at most ~250 lines per file; split by responsibility past that.
- KDoc every public/internal declaration that isn't obvious. Comments say *why*, not *what*.
- Known shortcuts are marked `// shortcut: <limit>, <when to upgrade>`.
- Magic numbers become named constants (`private const val`) near their use.
- Colours come from the theme (`MaterialTheme.colorScheme`, `ui/theme`); no raw hex in screens.

## Overlay (bubble) rules
- The bubble needs "Appear on top" (overlay permission). Screen capture is optional and asked per session;
  on Android 14+ the consent is preset to the entire screen. Never try to skip or auto-accept it.
- The panel opens on the LEFT (enemies are on the right in champion select), is draggable by its header, and draws
  at reduced density (`PANEL_SCALE`) so more fits. Keep it focusable so the keyboard works.
- Moving `BubbleService` or `MainActivity` means updating `AndroidManifest.xml`.

## Before you finish a change
1. `gradlew.bat testDebugUnitTest assembleRelease` passes.
2. No hard-coded text: `grep -rnE 'Text\("[A-Za-z]' app/src/main/java` prints nothing.
3. Layering holds: `grep -rnE 'import com.pixelbytes.riftcoach.(ui|overlay)' app/src/main/java/com/pixelbytes/riftcoach/data app/src/main/java/com/pixelbytes/riftcoach/domain` prints nothing.
4. Every new string exists in `values/` and `values-ar/`.
5. UI changes are checked on a device in dark and light themes and in English and Arabic (RTL).
6. Commit with an imperative subject ("Add tier list tab"), one focused change per commit.
   The repo's git author is `Eslam Elaraby`.
