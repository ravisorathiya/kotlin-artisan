# 0.25.0: make:app multi-module, make:feature, make:screen

Version: 0.25.0
Workflow: v_0_17
Summary: make:app asks multi-module (:app launcher, :feature:main, :domain, :data); make:feature / make:screen; routes, Locator, screenViewModel, BaseAndroidViewModel
Status: `[x]` (2026-12-12)

## What the user asked (2026-12-12)

make:app wires the core modules and four screens in one app module. Next step: after the colour preset, an optional
multi-module prompt. No = what we have now. Yes = `:app` as the launcher (Splash, Language, Settings), Main in a
feature module, data / domain modules, the launcher and features talking without dependency cycles. Plus
`make:feature editor` (a feature submodule with EditorActivity, EditorViewModel, EditorState, EditorAction,
EditorEvent; asks the name when not given, with name conventions) and `make:screen preview` (asks the module when
there are several, asks the name when not given). Later in the same session: a ViewModel that needs a Context
(AndroidViewModel), and SavedStateHandle + dependencies passed seamlessly, with no factory to write.

## Decisions

- `:app` is the launcher (App.kt, Splash, Language, Settings, update dialog); Main in `:feature:main`.
- `:domain` + `:data` at the **top level**, not under core (core = generic infrastructure, the same in every app).
  Per-feature `:feature:x:domain` / `:feature:x:data` only when asked (`--layers`).
- No DI library. Cross-module screens open by route (`Navigator` + owned `Routes.kt` in `:core:platform:base`,
  registered in App.kt's `Bootstrap.setRoutes { }`); repositories through `Locator` in `:domain`.
- Single-module project: make:feature / make:screen write a package in `:app`.
- Every screen uses ViewBinding; a module a screen goes in gets `viewBinding = true`.
- `BaseAndroidViewModel` (Context = the Application); `screenViewModel { handle -> X(handle, ...) }` builds every
  ViewModel with its SavedStateHandle and dependencies (no factory class, no reflection).
- make:screen is back (removed in 0.21.0): it's a whole MVI screen with its wiring now, not one item
  ([direction.md](../direction.md) updated).
- The templates use routes for Main ↔ Settings and Splash / Language → Main in both layouts, so one set of templates
  serves both. **An ArtisanPlay re-import must keep them.**

## Done

- `commands/LibraryModule.kt`: `ModuleStyle` / `moduleStyle()`, the library build file in the app's style, split out
  of `planAnalyticsModule` (which now uses it).
- `commands/Features.kt`: `featureName`, the text edits (routes, imports, provide lines, grouped includes, manifest
  activities), `screenFiles`, `planFeature`, `planScreen`, `planMultiModules`, `planFeaturePurge`, `make:feature`,
  `make:screen`; `purge feature <name>` in `Purge.kt`.
- `AppSetup.kt`: `--multi` / `--single` or the question; Main's files to `:feature:main`; no Main entry in the app
  manifest in multi mode.
- Templates: base `ScreenStore`, `BaseViewModel` (on it), `BaseAndroidViewModel`, `vm/ScreenViewModels.kt`,
  `nav/Navigator.kt`, `nav/Routes.kt` (owned); base adds `lifecycle-viewmodel-savedstate` and `activity-ktx`;
  `Bootstrap.setRoutes`; App.kt route block; Main / Splash / Language on routes; `templates/feature/*`,
  `templates/domain/*`, `templates/data/*`.
- Docs: `architecture/modules.md` (new, wiring-guide order), `basics/screens.md`, `architecture/structure.md`,
  `commands/generators.md`, README (commands, tour, "One app or many modules"), CHANGELOG 0.25.0.
- `:ai` templates: `skill/feature.md` (new), `skill/app_map.md`, both READMEs.
- Tests: `FeaturesTest` (names, edits, make:app both ways, make:feature with and without layers / context,
  make:screen, viewBinding added, purge both ways).
- **purge without git** (user, 2026-12-12: "most of the time it fails due to git"): `PurgeBackup.kt` copies every
  file a purge touches to `.gradle/artisan-purge/<time>/` first; `purge undo` puts the newest back. The git check
  and `--force` are gone. `PurgeTest` has an undo round trip and an uncommitted-edit case.

## Verified

- `./gradlew test`: every test passes.
- A fresh "Empty Views Activity" project (AGP 9, the F2 fixture's "studio" commit) in the scratch folder:
  - `make:app --multi --color Blue` → `:feature:main`, `:domain`, `:data`, settings groups, `Data.provide`;
    `:app:assembleDebug` OK (Firebase BOM pinned to 34.19.0 by hand: make:app's own verify, which steps it down,
    couldn't run because the fixture lacked `gradle-wrapper.jar`).
  - Then `make:feature editor`, `make:feature photo editor --layers --context`, `make:screen preview --module
    :feature:editor`, `make:screen gallery --context --route` → assembleDebug OK.
  - `purge feature photo editor` → nothing named photo-editor left, assembleDebug OK. `purge feature editor` →
    `purge undo` → everything back, assembleDebug OK (no git commit involved).
  - `make:app --single --color Teal`, `make:feature editor`, `make:screen preview` → all in `:app`, assembleDebug OK.
- Installed locally: `artisan version` = 0.25.0.

## Open

- Device test by the user.
