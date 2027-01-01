# 0.25.2: make:feature --layers puts presentation, domain and data side by side

Version: 0.25.2
Workflow: v_0_17
Summary: `make:feature --layers`: `feature/<name>/` holds `:presentation`, `:domain`, `:data` as siblings (screens no longer in the parent module)
Status: `[x]` (2026-12-12)

## What the user asked (2026-12-12)

With `--layers`, the sub-modules should sit inside the feature's folder as data, domain and presentation. Before,
`feature/editor/` was the UI module itself, with `data/` and `domain/` mixed in next to its `src/` and `res/`.

## Decisions

- Only `--layers` splits; a feature without it stays one `:feature:<name>` module.
- Presentation classes and namespace: `<app>.feature.<name>.presentation` (matches `.domain` / `.data`).
- `feature/<name>/` is a plain folder (no build file). `:app` depends on `:presentation` and `:data`.
- Purge handles both layouts; features from 0.25.0 / 0.25.1 keep theirs.

## Done

- `commands/Features.kt`: `planFeature` (ui module / package), `ScreenSpec.featurePkg` (the repository import stays
  `<feature>.domain`), the "already here" check covers sub-modules, `planFeaturePurge` deletes the folder,
  `purge feature` picker lists layered features, the make:feature messages.
- `FeaturesTest`: the layered layout, make:screen into `:presentation`, purge of a layered feature.
- `docs/content/architecture/modules.md`, `docs/content/commands/generators.md`, `templates/ai/skill/feature.md`,
  CHANGELOG, version.

## Verify

- [ ] In a copy of a multi-module make:app project: `make:feature editor --layers`, Gradle sync, `assembleDebug`;
  `make:screen preview` into `:feature:editor:presentation`; `purge feature editor`.
