# 0.21.0: artisan is a generator

Version: 0.21.0
Workflow: v_0_17
Summary: artisan is a generator: make:string, make:event, make:screen, stub:publish, make:permission removed; docs lead with the generators, module pages are wiring guides
Status: `[x]` published in v0.21.0 (2026-12-02). Asked 2026-12-02. Direction: [direction.md](../direction.md).

## Decisions (the user)

- artisan generates whole setups (make:firebase, make:ads, make:lang). One-item commands are "too much".
- **Removed:** `make:screen` + `stub:publish`, `make:string`, `make:event`, `make:permission`.
- **Roadmap: generators first.** 0.22.0 is ads v2 ([ads_v2.md](ads_v2.md)), then billing, update, notify and
  worker; check:release and deps after them.
- **Docs:** README and the docs site lead with the generators. Each module page is a wiring guide
  ([direction.md](../direction.md)). Also CONTRIBUTING.md has a "What belongs in artisan" section.

## Steps

1. Remove the commands and their CLI-only code, templates (`stubs/`, `templates/permission/`) and tests. Keep the
   shared helpers: event.md parsing and writing, `checkEventName`, `findFirebaseEvent` (moved to Events.kt),
   `resourceNames`, `addResourceLine`, `moduleOption`. `purge permission` stays for older projects.
2. A removed name prints what to do instead (`REMOVED` in `core/Registry.kt`).
3. Every text that named them: the hook messages, `:ai` templates, `analytics/` and `ads/` stubs, skill/permission.md
   (now the by-hand rulebook).
4. Docs: README (tagline, Why table, tour, Commands table, features), docs site (`commands/generators.md`, the
   permission pages deleted, recipes/events and translations without the removed commands, the home card),
   CONTRIBUTING, CLAUDE.md.
5. `modules/firebase.md` gets a "Wire it" section in the guide order.
6. CHANGELOG 0.21.0, version 0.21.0. Roadmap, MASTER_OVERVIEW, next.md.

## Done

- Steps 1–6 are in the working tree. `./gradlew test` passes.
- Installed locally: `artisan version` = 0.21.0; `artisan list` shows no removed command; `artisan make:string` prints what to use instead.
- Docs: generator guides in `docs/content/generators/` (firebase, ads, languages), made from a real run on a scratch app (NotesDemo); the release recipe explains every DebugConfig value; code blocks keep their colors in light mode.
- Not verified: the docs site in a browser (the Chrome extension wasn't connected). Commit, push and tag only on "publish".
