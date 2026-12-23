# Plan: Navigation (navigation/routes.kt, needs, onlyWhen, guards, make:guard)

Version: 0.27.0
Workflow: v_0_17
Summary: The app's map of screens in one file that reads like sentences, like Laravel's routes/web.php; make:guard
Status: `[x]` (2026-12-23)

## Decisions (the user, 2026-12-22)

- Like Laravel: `App.kt` = index.php, `boot/` = bootstrap, `navigation/routes.kt` = routes/web.php, guards = middleware.
- The file lives in `:app` (the only module that sees every screen); the names stay in base `Routes.kt`.
- Screens + guards + params (`needs`, `onlyWhen`, `behind`), with commands that read and write it.
- "Make sure we write beautiful code, it reads like a poem": infix verbs, no `::class.java`, columns lined up by
  artisan (memory: code-reads-like-prose).
- `boot/RoutesBoot.kt` (never released) is gone.

## Done

- `templates/base/`: `Routing.kt` (`routes { }`, `RouteMap`, `Route`: `opens`, `needs`, `onlyWhen` flag or lambda,
  `behind`), `Guard.kt` (`letThrough`, `sendTo`, `stop`), `Navigator.kt` (one entry per route; `open` checks
  name → onlyWhen → guards → needs, logs why; `open(route, "id" to x)`; a redirect happens once).
- `templates/app/`: `routes.kt` (examples in its KDoc), `Guard.kt` (make:guard), `AppBoot.kt` → `.setRoutes(appRoutes)`.
- `Features.kt`: `routesMapFile`, `isRouteMap`, `alignRoutes`, `addRouteLine` (both forms, `needs`),
  `removeRouteLine` (with chained lines); `--needs` on make:feature / make:screen. A commented-out route line doesn't
  count as a route.
- `Routing.kt`: `make:guard [--on] [--doc]`, `purge guard` (a block of its own opens up; shared blocks keep the rest).
- `Inspect.kt`: `route:list` reads needs, onlyWhen, behind (blocks too); flags names missing either side.
- Tests: FeaturesTest (aligned lines, needs, purge, guards end to end), InspectTest (rules), AppSetupTest (the file).
- Docs: `architecture/navigation.md` + SIDEBAR; generators (`make:guard`, `--needs`), checks (route:list), lifecycle,
  modules, build/screens, screens, flags. Skill `navigation.md` (new) + bootstrap, feature, app_map, flags.
- Scratch `fx3`: make:app --multi, make:feature editor --layers --needs id, make:guard premium --on editor, a flag
  with `onlyWhen`, a `behind { }` block, `open(Routes.EDITOR, "id" to 7L)`: `:app:compileDebugKotlin` passes;
  route:list and both purge dry runs are right.

## Not verified

- On a phone: a guard's redirect, a missing extra, a flag off (the log line each time).
