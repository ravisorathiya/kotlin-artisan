# make:app: choose Views or Compose

Version: 
Workflow: v_0_17
Summary: `make:app` asks Views or Compose; the screens, `make:feature` and `make:screen` follow the pick, same functionality
Status: `[ ]`

Queued by the user on 2026-12-25 for later: no code written. The decisions below are proposals they have not approved;
go over them with the user before building.

## Context

`make:app` (and `make:feature` / `make:screen` after it) only writes XML + ViewBinding screens. You want to pick
**Views or Compose** when the app is made, and have all scaffolding follow that pick. The app does the same things
either way; only the UI layer differs.

## What you get

```
artisan make:app                 # asks: colour → UI toolkit (Views / Compose) → multi-module
artisan make:app --compose       # or --views, no question
artisan make:feature editor      # follows the app, no flag to remember
```

| Same in both | Differs in Compose |
|---|---|
| Activities, `BaseActivity`, `ScreenConfig`, pipes, routes, guards | `setScreen { XScreen(...) }` instead of `setContentView(binding.root)` |
| ViewModel / State / Action / Event, prefs, config, container | a stateless `XScreen.kt` instead of `activity_x.xml` and its row/sheet layouts |
| Every Firebase event name, ad placement and string (12 languages) | `NativeAd(AdPlacements.main)`, `BannerAd(...)` instead of a `FrameLayout` |
| The one theme source: `app_colors.xml` / `?attr/app*` | `MaterialTheme.colorScheme`, filled from those same roles |

## Decisions in this plan (say so if you disagree)

1. **One Activity per screen stays**, no Navigation Compose. Routes, guards, pipes, app-open and splash ads and the
   language switch all work per Activity, so this is what keeps the functionality the same.
2. **The core modules stay Views inside.** Ad cards, the exit sheet and the radar loader are hosted in Compose, not
   rewritten: Google's native ad needs its own View, and one ads module serves both kinds of app. `:core:integration:ads`
   gets no Compose dependency (as decided for ads v2).
3. **One new module, only in Compose apps: `:core:platform:compose`.** A Views app gets no Compose dependency and the
   same output as today.
4. **Default is Views** (Enter, or no terminal). If the project came from Studio's Compose "Empty Activity", the default
   is Compose. Both Studio templates are accepted for either pick.
5. **The build file is the memory.** `make:feature` / `make:screen` write Compose when the target module (for a new
   module, the app) has `compose = true`. No extra setting, no per-screen flag.

## Changes

### 1. The pick and the build (`commands/AppSetup.kt`, `LibraryModule.kt`, `AnalyticsModule.kt`)

- `enum class UiToolkit { VIEWS, COMPOSE }` and `pickUiToolkit(ctx)`, next to `pickThemeSeed` / `pickModuleMode`. Passing
  both flags is a `CliError`. Usage text in `Registry.add`.
- `ModuleKind.COMPOSE`, dependencies and header in `planAnalyticsModule`. `CORE_ORDER` becomes `coreOrder(ui)`, with the
  module before `BOOTSTRAP`, which re-exports it (`api`) only when it exists. `checkFreshProject` and
  `groupCoreIncludes` use it too.
- Generalise `addViewBinding` to `addBuildFeature(build, name, kts)`; `ModuleStyle.buildFile` gets `compose: Boolean`
  (Compose plugin line and build feature). Compose apps don't get `viewBinding`.
- **Kotlin and the Compose plugin must have the same version.** `raiseKotlin` today would raise Kotlin to 2.4.21 and
  leave a template's `kotlin-compose` at its old version. Extend it to declare or raise
  `org.jetbrains.kotlin.plugin.compose` to the Kotlin version in use, before the core modules are written.
- Libraries: Compose BOM (`MAVEN_COMPOSE_BOM` exists), `ui`, `material3`, `ui-tooling-preview`, `ui-tooling` (debug),
  `activity-compose`, `lifecycle-runtime-compose`, with offline versions in `CORE_FALLBACKS`.
- **`fitCompileSdk` must understand the BOM.** An error names `androidx.compose.ui`, which matches no pinned library, so
  it would stop. Map `androidx.compose.*` to the BOM, and step `activity-ktx` / `activity-compose` (and the lifecycle
  pair) down together. The newest BOM may well need more than compileSdk 36, so expect this path to run.
- Studio's Compose template: recognise its `MainActivity` (`setContent`, `Greeting`), its `themes.xml` and
  `ui/theme/{Color,Theme,Type}.kt` as untouched, and remove them. Edited copies go through the existing "Replace them?"
  question.

### 2. `templates/compose/` → `:core:platform:compose`

- `Screen.kt`: `BaseActivity.setScreen { }` = `setContent` + theme. `InsetsPipe` already pads the ComposeView, so
  `setScreen` marks the sides in `ScreenConfig.insets` as consumed; otherwise a `Scaffold` or `TopAppBar` pads twice.
- `Theme.kt`: a light/dark `ColorScheme` read with the existing `Context.themeColor(attr)`, mapped like
  `Base.AppTheme`; `AppColors` for roles Material has no slot for (ad card, on image, scrim). Rebranding stays one file.
- `Ads.kt`: `NativeAd(placement, cache, preloaded, onResult)` and `BannerAd(...)`: an `AndroidView` around a
  `FrameLayout` that calls `Ads.native` / `nativePreloaded` / `banner`. An empty slot takes no space; a preview shows
  a placeholder.
- `Clicks.kt`: `Modifier.onTap { }`, the same double-tap guard as `View.onClick`.
- `files.txt`, `README.md.stub`.

### 3. The app's screens (`templates/app/`)

- `files.txt` stays the shared + Views list. A new `files-compose.txt` lists the Compose app: shared files by the same
  stubs, and Compose versions from `templates/app/compose/`. `coreFiles` / `coreStub` take the list name.
  `planAppScreens(..., ui)` picks it. No conditionals inside stubs.
- Compose versions: Splash, Language, Main and Settings Activities, each with a stateless `XScreen.kt` and `@Preview`;
  `ThemeSheet` (`ModalBottomSheet`); `UpdateDialog` (a `ComponentDialog` with a `ComposeView`, since it opens over any screen).
- **Clicks, events, routes and ad calls stay in the Activity**, passed to the screen as lambdas. So the event names,
  `event.md` and `check:events` need no second version.
- Language: a `FrameLayout` holding the `ComposeView` and the existing `RadarLoader`, so the loader covers the bars and
  its zoom (`zoomInBehind`, a View) works as today.
- Not written for Compose: `activity_*`, `item_*`, `sheet_theme`, `dialog_update`, the menu, `app_styles.xml` and their
  backgrounds. Ad layouts, flags, icons and splash styles are.

### 4. `make:feature`, `make:screen`, multi-module (`commands/Features.kt`)

- `ScreenSpec` gets `ui`. `screenFiles` writes `XActivity` + `XScreen.kt` from new `templates/feature/compose/` stubs
  and no layout. State, Action, Event and ViewModel stubs are shared.
- `featureLibs`, `libraryModule` and `planMultiModules` (`:feature:main`) follow the toolkit; a Compose set of `MAIN_FILES`.
- `make:screen` in a module without Compose writes Views, as today. `purge feature` already skips a missing layout.

### 5. Docs, skills, workspace

- README, `docs/content/commands/generators.md`, `guide/first-app.md`, `basics/{screens,theme}.md`,
  `architecture/modules.md`, `integrations/ads.md`, `docs/index.html`; then `./gradlew docs`. These have uncommitted
  edits of yours: I add to them and revert nothing.
- `:ai` skill templates: `app_map`, `feature`, `theme`, `bootstrap`, `ads`, `wire_ad` (it says today that a Compose
  screen has no ad API). `figma_screen` already covers both.
- `ai/`: this plan, its stages through `artisan plan:set`, `next.md`. CHANGELOG under `## Unreleased`.
  No version bump, commit or push.

## Order

1. Build plumbing + `:core:platform:compose`, proven by a real Gradle build.
2. The four screens, theme sheet and update dialog.
3. `make:feature` / `make:screen` / multi-module.
4. Docs and skills, then install locally for you to test.

## Verification

- **Unit tests** (`AppSetupTest`, `FeaturesTest`): Views output unchanged; Compose output has no `databinding` import, no
  `activity_*.xml`, no `viewBinding`; both Studio templates; single and multi; Kotlin and Compose plugin versions equal;
  the BOM step-down; the same set of `firebaseEvent` names in both toolkits.
- **Real builds** in the scratch folder, on fresh Studio-shaped projects: Views single, Compose single, Compose multi
  with `make:feature editor --layers` and `make:screen preview`; `assembleDebug` for each, plus a release (R8) build of
  one Compose app.
- **On a phone or emulator, if one is connected:** Splash → Language → Main ↔ Settings, light/dark, Arabic (RTL), ad slots,
  exit sheet, update dialog, no double padding under the bars. If none is, I'll list this as not checked.
- `./gradlew test installDist`, then swap the installed artisan as in `ai/.../skill/release.md`.
