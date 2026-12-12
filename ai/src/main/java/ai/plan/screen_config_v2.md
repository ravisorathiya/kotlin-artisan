# 0.24.2: ScreenConfig v2, every screen switch in one line

Version: 0.24.2
Workflow: v_0_17
Summary: `ScreenConfig` v2: enums (orientation, systemBars, barIcons) and insets, transition, themeLock, cutout, keyboard, brightness; BaseActivity does edge-to-edge
Status: `[x]` (2026-12-12). Waiting for the user's test on a real app, then "publish".

## What the user asked (2026-12-12)

ScreenConfig controls screen-level things in one line, and they like it. Booleans and strings are fine for on/off
switches; the "one of N" ones should be enums. Pick from a list of candidates, sensible defaults so it stays simple.

## Decisions

- Kept as they were: `showAppOpenAd`, `keepScreenOn`, `blockScreenshots`, `screenName`.
- Enums in place of booleans: `orientation` (default `NOSENSOR`: the user wanted the default to stay nosensor, named
  as such), `systemBars`, `barIcons`.
- New: `insets`, `transition`, `themeLock`, `cutout`, `keyboard`, `brightness`.
- Dropped by the user: `back` (a back-press enum), `screenView` (screen_view named like the ad events), presets
  (`ScreenConfig.Player` etc.).
- A screen that sets nothing behaves as before. The one change: `keyboard = RESIZE` pads the content above an open
  keyboard (before, the keyboard covered it).
- `transition` reuses anim's `Screen` enum and `screenMotion` (no second enum). So base depends on anim (`api`: the
  type is in ScreenConfig) and on common (`edgeToEdge`).
- Edge-to-edge moved into `BaseActivity.onContentChanged`: screens don't call it. `cutout` is set after it, because
  `enableEdgeToEdge` sets its own cutout mode.
- `themeLock` uses `delegate.localNightMode` before `super.onCreate`: the app-wide mode (AppTheme) is untouched.
- Language: `insets = Insets.NONE` and its own `edgeToEdge(binding.langContent)`, so the radar loader covers the bars.

## Done

- `templates/base/ScreenConfig.kt.stub` (fields + enums), `BaseActivity.kt.stub`, `SystemUi.kt.stub`.
- `templates/common/EdgeToEdge.kt.stub`: `edgeToEdge(root, top, bottom, keyboard)`.
- Base module dependencies (`AnalyticsModule.kt`), the manifest comment (`AppSetup.kt`).
- Main, Settings, Splash: no `edgeToEdge` call. Language: `insets = NONE`.
- Docs: `basics/screens.md` (the full table), `basics/helpers.md`, `commands/generators.md`; skills `app_map.md`,
  `bootstrap.md`; common README.
- CHANGELOG 0.24.2, version 0.24.2.

## Verify (the user)

- `artisan make:app` on a fresh Studio project: it builds, the four screens look as in 0.24.1.
- On one screen, each field once: SENSOR rotates, IMMERSIVE hides both bars, LIGHT icons, insets NONE runs under the
  bars, `Screen.RISE`, ALWAYS_DARK while the app is light, SHORT_EDGES / NEVER in landscape, keyboard RESIZE /
  SHOW_ON_OPEN with a field, brightness MAX.
