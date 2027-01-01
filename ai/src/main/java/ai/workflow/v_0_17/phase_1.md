# v_0_17 - Phase 1 ~ Roadmap

Features and their stages are in the plan files; [overview.md](overview.md) lists them (written by
`artisan plan:sync`). This file keeps notes that belong to no plan, and bugs.

## Changes

* [x] **Repo workspace:** see [repo_workspace.md](../../plan/delivered/repo_workspace.md).
  - DocsSyncTest found `stub:publish` missing from the README Commands table: added.
  - Tests share the global `Registry`: `Registry.clear()` keeps groups registered by one test (make:ads) from changing FuzzyTest results.
  - First made as `notes/` (artisan's notes format); the user wanted the `:ai` workspace: moved here 2026-11-05.
* [-] **make:icon** — dropped 2026-11-06 by the user after it was built and installed locally (launcher, adaptive,
  themed, Play Store and notification icons + the splash from one logo). Code, docs and plan removed, never committed.

## Bugs
