# make:app v3 (0.24.0): the reference app, as it is now

Version: 0.24.0
Workflow: v_0_17
Summary: `make:app` v3: the reference app as it is now (9 modules with `anim`, the update dialog, every fix), one brand colour in both modes, ad layouts without `ads_`, `skill/app_map.md`, Laravel-style docs in red
Status: `[x]` (published 2026-12-10). The device test is the user's, after release.

## What the user asked (2026-12-10)

- make:app builds the project **with every change made in ArtisanPlay** (`D:\add_ons\projects\me\ArtisanPlay`, read
  only). The demo is the source of truth: its ads layouts and logic, its bug fixes, every core module wired properly.
- The theme picker: the **primary is fixed across light and dark** (one brand value). Only background, surfaces and
  containers differ. Vibrant primaries, sensible accents.
- Screens: Splash, Language, Settings, Main, plus the **update dialog**. No onboarding, wallpaper sample or demos.
- A new `:ai` skill that helps an agent connect the dots and build the app from here (`skill/app_map.md`).
- Docs: **Laravel-style**. Getting started → Architecture (how each piece connects) → one page per module. The site in
  **red**, a new landing page.

## Decisions

- **All 9 core modules come from ArtisanPlay** through `ai/scripts/import_core.py`. It now covers `foundation/anim`,
  skips `.new` files, and skips layouts nothing uses (it repeats until only layouts in use are left, which drops the
  leftover `ads_*` copies). Owned files stay trimmed for a generic app: `AppSwitches`, `AdsConstant`, `AdPlacements`
  (no demo placements), and `AppPrefs` (file `"app"`, no onboarding or premium).
- Kept from artisan where the demo lags: Event Box shake (`Analytics.setShake`, README).
- **Ads layouts lose the `ads_` prefix** (`native_*`, `shimmer_native_*`, `more_apps_*`, `banner_shimmer(_rect)`,
  `inter_loader`, `exit_sheet`). `make:ads` on a 0.21–0.23 module removes unedited old-name layouts and notes the
  edited ones and old-name overrides in the app (`RENAMED_ADS_LAYOUTS`). `ExitSheetLook.kt` is owned now.
- The app gets the demo's ad overrides (`native_*`, `shimmer_native_*`, `more_apps_*`, `ads_overrides.xml`).
- `:core:foundation:anim` (`ModuleKind.ANIM`). The theme depends on it, bootstrap re-exports it, and
  `ensureCoreModule(THEME)` writes it first. Purge removes it with the theme when nothing else uses it.
- App merges from the demo: the update dialog (App.kt callbacks, splash gating), the language radar loader and
  back-to-Main, Settings (no app-open ad, GDPR privacy options row, version at the bottom of the scroll), Main (in-app
  update check, notification permission once, `POST_NOTIFICATIONS` in the manifest), `appAdCard`, the splash's
  accent indicator, and the German flag fix.
- Event names stay scannable by `check:events`: the splash's `when`, and the notification events as two calls. The
  demo's `settings_privacy_options_click` (30 characters) is `settings_privacy_opt_click`.
- Palette: `primary` / `on_primary` / `accent` / `on_accent` once; `light_*` / `dark_*` containers and neutrals
  (with `ad_card`). Red is the demo's file value for value. The presets are vibrant and readable on both backgrounds.

## Steps

1. [x] import_core.py: anim, `.new`, unused layouts, `only` modules.
2. [x] Import all 9 modules; re-trim the owned files; AppSwitches gets the 🌍 Language and ✨ Animations regions.
3. [x] ModuleKind.ANIM, dependencies, CORE_ORDER, includes block, purge, layout rename on refresh.
4. [x] App templates: UpdateDialog, Language, Settings, Main, App.kt, the ad overrides, strings in 12 languages.
5. [x] ThemePalette: shared brand, new presets, `contrast()`; theme skill.
6. [x] `skill/app_map.md`; bootstrap.md gets anim (§5b); wire_ad.md / ads.md layout names.
7. [x] Docs: Getting started / Architecture / The basics / Integrations / Recipes / Commands; red theme; landing.

## Verified

- `./gradlew test`: every test passes, plus new ones: Red equals the demo's `app_colors.xml`, contrast for every
  preset, the 0.21 layout rename, the new events documented.
- A fresh "Empty Views Activity" project (AGP 9.5.3) in the scratch folder: `artisan make:app --color Blue`, then
  `:app:assembleDebug: OK`. The Firebase BOM stepped down to 34.19.0 for the project's Kotlin.
- The generated `core/` diffed against ArtisanPlay: every file is there and nothing extra. The only differences are the owned
  trims, the Blue palette, two generic comments and the shake in Analytics.
- Docs: every sidebar page exists, and every `#/...` link and anchor resolves.

## Open

- Device test by the user (splash → language radar → main → settings; the update dialog with `updateNow = yes`;
  light / dark with the same primary).
- The docs site checked in a browser.
