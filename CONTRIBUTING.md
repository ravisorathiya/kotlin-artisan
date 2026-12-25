# Contributing

Thanks for helping. Bug reports with the output of `artisan doctor` and `ARTISAN_DEBUG=1 artisan <command>` are
the most useful.

## Build and test

```sh
./gradlew test installDist
build/install/kotlin-artisan/bin/artisan list      # Windows: build\install\kotlin-artisan\bin\artisan.bat list
```

Run it inside any Android project to try a change.

To use your build as the `artisan` on your PATH, copy its `bin/` and `lib/` over the installed ones
(`%LOCALAPPDATA%\kotlin-artisan` on Windows, `~/.kotlin-artisan` elsewhere). `artisan self:update` puts a release back.

## Docs

The docs are `README.md`, `CHANGELOG.md` and the site in `docs/`. A user-facing change (command, flag,
`artisan.json` key) updates them in the same change as the code. `DocsSyncTest` fails `./gradlew test` when the
command tables are out of date, when a command isn't described on its page in `docs/content/commands/`, when `docs/app.js` and the pages disagree, or
when the top CHANGELOG entry isn't the build version. The full checklist is in `CLAUDE.md`; the roadmap and agent workspace are in `ai/src/main/java/ai/`.

The site is GitHub Pages from `main` / `docs`: Vue 3 and Tailwind, served from `docs/` itself. Writing a page needs no
build step. Two things are generated and committed:

- **The command tables and the site's version:** `./gradlew docs`, after a command or the version changes. Don't edit
  between the `<!-- commands:... -->` markers.
- **`docs/assets/tailwind.css` and `docs/vendor/`:** `cd site && npm ci && npm run build`, only when you use a Tailwind
  class the site didn't have, or update a library. CI fails when they're out of date.

- **Pages:** Markdown in `docs/content/`. The sidebar, the top nav and the page order are `SIDEBAR` in `docs/app.js`;
  `./gradlew newPage -Ppage=basics/camera -Ptitle="Camera" -Pkind=module` makes both (`module`, `recipe` or `concept`).
- **Blocks:** `::: tip Title` / `warning` / `danger` / `info` / `details`, closed by `:::`. `::: steps` turns its
  `###` headings into numbered steps. Link other pages as `#/guide/installation`.
- **Changelog and Contributing pages:** read straight from this repo, so they're never out of date.
- **Preview:** `python -m http.server 8000 -d docs`, then open http://localhost:8000. The `:ai` workspace rules live in `src/main/resources/templates/ai/`.

## Releasing (maintainers)

1. Bump `version` in `build.gradle.kts` and add a `CHANGELOG.md` entry.
2. Commit, then `git tag vX.Y.Z` and `git push origin main vX.Y.Z`. The tag must match the version, or the release workflow stops.
3. The Release workflow attaches `kotlin-artisan-X.Y.Z.zip`. Users get the update notice within a day, and `artisan self:update` installs it.

To try `self:update` locally without publishing: build a copy that thinks it's older
(`./gradlew installDist "-PreportedVersion=0.0.1"`), then point it at a local release JSON with
`ARTISAN_RELEASE_API=file:///path/release.json`. The JSON needs `tag_name` plus an `assets[]` entry with `name`
and `browser_download_url` (a `file:///` URL works).

## Where things live

| Path | What |
|---|---|
| `src/main/kotlin/.../Main.kt` | Entry point: registers commands, dispatches, prints errors |
| `core/Registry.kt` | Commands, groups, the group picker, `list` output, typo suggestions |
| `core/Ui.kt` | `Ui.table`, `Ui.pick`, `Ui.ask`, `Ui.confirm`, colours (`Tone`) |
| `core/Proc.kt` | Running programs (stdin is never inherited by captured calls), opening URLs |
| `project/Project.kt` | Project detection, Gradle parsing, `artisan.json` |
| `commands/*.kt` | One file per area: Notes, Code, App (phone), Open, Misc |

## What belongs in artisan

artisan is a code generator: one command sets up a whole piece of an app and wires it in (`make:firebase`,
`make:ads`, `make:lang`). A new command belongs here when it sets up or wires a whole piece, or removes a setup
people repeat in every app. Commands that add one item (a string, an event row, a screen) don't: 0.21.0 removed
those. A generated module gets a short, intuitive API, and its docs page is a step-by-step wiring guide. The full
rules: [ai/src/main/java/ai/plan/direction.md](ai/src/main/java/ai/plan/direction.md).

## Pull requests, made easy for agents too

A pull request should be quick to understand, for a person or for an agent. Include in the description:

1. **What it sets up**, in one sentence, and the command that runs it (`artisan make:...`).
2. **Why it is a setup, not one item** (the test from `direction.md`).
3. **The plan file**, if there is one (`ai/src/main/java/ai/plan/<feature>.md`), and its **Done** list.
4. **The checklist** from `CLAUDE.md` with each ✔ item ticked, and the test that covers the logic.
5. **How to try it**: the command, and the Android project you tried it in (a copy).

Reviewers and agents follow the same steps: [ai/src/main/java/ai/skill/pull_request.md](ai/src/main/java/ai/skill/pull_request.md).
It reads the feature in a fixed order, runs the same commands, and gives one decision with its reason.

## Building a first-party module

artisan is opinionated, and it welcomes first-party modules (like its Firebase, Ads, Network or Languages modules)
that do a big job for the developer with one command. A module is generated code the app owns, never a library it
depends on. (Came here to announce your new library? Have some water first. Then make it a command.) The rules: [Convention over configuration](docs/content/architecture/philosophy.md).

1. One generated module, with defaults that work. Nothing is required as a flag.
2. An intuitive API: one short call in the app, readable without the docs.
3. Files marked `artisan:managed`, so a re-run updates them and your own files are never overwritten.
4. A wiring-guide docs page in `docs/content/` with the seven parts (what it sets up, run it, what it changed, wire it,
   how it works, takeaways, remove it), and its `SIDEBAR` entry in `docs/app.js`.
5. A test for the generator's logic, and the `README.md` and `CHANGELOG.md` entries.
6. Send a pull request.

## Adding a command

```kotlin
Registry.add("app:wifi", "app:wifi [on|off]", "Turn Wi-Fi on or off") { ctx ->
    requireAdb()
    val on = ctx.arg(0) ?: listOf("on", "off")[Ui.pick("Wi-Fi", listOf("on" to "Enable", "off" to "Disable"))]
    adbShell("svc", "wifi", if (on == "on") "enable" else "disable")
    Ui.say("Wi-Fi: $on", Tone.OK)
}
```

Guidelines:
- A missing value means a question (`Ui.ask`) or a picker (`Ui.pick`). Never a usage error.
- Results go in `Ui.table`, expected failures in `throw CliError("...")`, backing out in `throw Cancelled`.
- Anything destructive goes through `Ui.confirm` (it respects `-y`).
- Keep it working on Windows, macOS and Linux (`Os`, `Proc`, `File` paths, no shell-specific syntax).
- Add a test for parsing/detection logic, and document the command in `README.md` and `CHANGELOG.md`.
