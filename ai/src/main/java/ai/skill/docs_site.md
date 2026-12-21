# Skill: the docs site

Use it for any page in `docs/`: the GitHub Pages site, Vue 3 + Tailwind from a CDN, no build step.

## Shape

- Pages are Markdown in `docs/content/<section>/<page>.md`. Every page has an entry in `SIDEBAR` in `docs/app.js`
  (`{ text, path, file }`); `DocsSyncTest` fails when a page and the sidebar disagree.
- Sections: `guide/` (install, config, terminal), `recipes/` (a task end to end), `commands/` (one page per group,
  `## <command>` per command), `modules/` (what a generated module contains), `workspace/`.
- Blocks: `::: tip Title` / `warning` / `danger` / `info` / `details`, closed by `:::`. `::: steps` turns its `###`
  headings into numbered steps. Links between pages: `#/guide/installation`.
- **One example app: PhotoCraft** (`com.demo.photocraft`, Gallery → Editor → Preview, `make:app --multi --color
  purple`). Every example uses its names: `:feature:gallery` (`--layers`), `:feature:editor`, `editor_save_click`,
  `AdPlacements.editor`, `showEditorNativeAd`. The tutorial is `docs/content/build/` (+ `guide/first-app.md`, step 1).
- A module or recipe page opens with `::: demo` (titled "In PhotoCraft"): what it does in PhotoCraft, and the tutorial
  step that builds it.
- Focus: the result first; one job per page; lookup tables in `::: details` (keep the heading, so anchors work).
- Diagrams, never ASCII art: a ```flow block draws a flow, one row per line (`A --label--> B | C // note`, `<-->` both
  ways, `"prose"` for a plain-words node, `# Group // subtitle` for a titled box, leading spaces for a branch). A
  ```tree block draws a folder listing from the usual `├──` text (two spaces before a comment). Both render in
  `renderFlow` / `renderTree` (`docs/app.js`).
- Changelog and Contributing pages are read from the repo files; don't copy them.

## Checklist

1. Write the page; add it to `SIDEBAR`.
2. A command: a `## <name>` section with a `sh` example block, then what it changes and what it leaves alone.
3. Preview: `python -m http.server 8000 -d docs`, open http://localhost:8000.
4. `./gradlew test` (DocsSyncTest).

## Gotchas

- Opening `docs/index.html` from disk doesn't load the pages: use the local server.
