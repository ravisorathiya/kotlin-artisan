# Plan: list what the container binds, the ad placements and the remote keys

Version:
Workflow: v_0_17
Summary: three list commands, so every building block can be seen from the terminal
Status: `[ ]`

## What the user asked (2026-12-25)

A block (a pipe, a route) should solve a real problem, tell a developer or agent where code goes, and be visible
"directly in cmd" without opening files. `list:pipes`, `route:list` and `config:show` do that. Three blocks have no such
command; the Building blocks page (`docs/content/architecture/building-blocks.md`) says so.

## Decisions

- Docs first, these commands after, in a plan of their own (the user, 2026-12-25).
- Open: the names. Working names: `list:bindings`, `list:placements`, `list:keys`.

## Steps

They only read, like `list:pipes` (`pipeInfos` in `commands/Pipes.kt` is the pattern): text in, a list of rows out, a table.

- [ ] `list:bindings`: every `singleton<T>` / `bind<T>` in the `*ServiceProvider.kt` files: the type, what makes it, once or
  each time, its module. Flag a provider that isn't in `Providers.kt` (`providerCount` in `Inspect.kt` finds that file).
- [ ] `list:placements`: every line of `AdPlacements.kt`: name, format and size, its unit and switch keys, the screens that
  call it. Flag one no screen uses.
- [ ] `list:keys`: every `by remote...` in `AdsConstant.kt`: key, type, default, test / live unit. Flag an empty `live = ""`.
- [ ] Per command: tests on sample files, a place in `DocsTables.SECTIONS`, `./gradlew docs`, a section in `commands/checks.md`.
- [ ] The Building blocks page: use them, and correct "Four of these have no command" (boot files stay: `AppBoot.kt` is the list).

## Verification

A copy of a make:app project: each list against the file it reads, and an app without that module gives a plain error.
