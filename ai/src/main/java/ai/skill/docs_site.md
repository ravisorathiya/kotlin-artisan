# Skill: the docs site

Use it for any page in `docs/`: the GitHub Pages site, Vue 3 + Tailwind, both served from `docs/`. The site draws a page
from its Markdown. Search engines read `docs/<section>/<page>/index.html`, which `cd site && npm run pages` writes from it.
Fonts: Instrument Sans for text, JetBrains Mono for code, both copied into `docs/vendor/` by `site/vendor.js`.

## Shape

- Pages are Markdown in `docs/content/<section>/<page>.md`. Every page has an entry in `SIDEBAR` in `docs/app.js`
  (`{ text, path, file }`); `DocsSyncTest` fails when a page and the sidebar disagree.
- Sections: `guide/` (install, config, terminal), `recipes/` (a task end to end), `commands/` (one page per group,
  `## <command>` per command), `modules/` (what a generated module contains), `workspace/`.
- Blocks: `::: tip Title` / `important` / `warning` / `danger` / `info` / `details`, closed by `:::`. Colours: green for a
  tip or something important, blue for info, yellow for a warning, red for danger or an error. `::: steps` turns its `###`
  headings into numbered steps. Links between pages: `#/guide/installation`.
- **One example app: PhotoCraft** (`com.demo.photocraft`, Gallery → Editor → Preview, `make:app --multi --color
  purple`). Every example uses its names: `:feature:gallery` (`--layers`), `:feature:editor`, `editor_save_click`,
  `AdPlacements.editor`, `showEditorNativeAd`. The tutorial is `docs/content/build/` (+ `guide/first-app.md`, step 1).
- A module or recipe page opens with `::: demo` (titled "In PhotoCraft"): what it does in PhotoCraft, and the tutorial
  step that builds it.
- **The reader knows the basics of Android** (the user, 2027-01-01): explain artisan's own parts, link out for the rest. `plan/direction.md`, Who artisan is for.
- Focus: the result first; one job per page; lookup tables in `::: details` (keep the heading, so anchors work).
- **Read it like a story.** Plain words first, the code beside them. Pick the block by what you're explaining:
  - ```story: plain words on the left, the code they are about on the right. `Title | one sentence | code` per line.
    Never a timeline (dots, circles, a line down the side): the user dislikes them.
    ```story in order numbers the rows: only when they happen one after the other.
  - ```screens: screens and the taps between them. `Main:main --a tap--> Gallery:grid`. What to draw: splash, list, main,
    settings, grid, editor, photo, dialog.
  - ```layers: what stands on what. `# Name // what for`, then `module | what it gives | /its/page`; `↓ note` between two
    layers. Say what a module does for the reader, not what is in it.
  - ```live: a terminal the reader can type in, one demo per line, from `DEMOS` in `docs/live.js`. Output lines are
    what artisan really prints: check the command's code.
- **Connect the dots, like Laravel's docs.** `architecture/container.md` and `basics/preferences.md` are the models:
  1. Open with the problem the reader already has, then the piece that solves it.
  2. A sentence before every code block, ending in a colon: why, and in which file.
  3. A sentence after it: what to notice, or what artisan did behind it. Name something from the code.
  4. End a section on the question the next one answers ("But what if the module isn't yours?").
  5. The smallest example first, then one new thing per example. Split a block that shows three ways.
  6. Reasons go in sentences. Bullets and tables are for looking up.
  7. At most one callout per section, only for what would bite the reader. Never invent a reason: check the template.
- **Every page is the same walk** (the user's words, 2026-12-26; `architecture/structure.md` is the model):
  the idea (picture) → **The problem** → **The command to remember** (terminal) → **What it adds** → **How it connects**
  (follow one real tap or value through it) → **What you win** (back to the problem, now solved). Then what to look up, folded in
  `::: details`. One new thing per section: never show thirteen modules before saying why.
- **A concept starts on the reader's phone.** Readers are Gen Z developers and older (the user, 2026-12-28). `architecture/override.md` (House Rules) is the model, and the user's favourite:
  1. The picture, in a `::: picture` block (set like a quote, in the page's own font, never italic or serif): two to four short sentences about something they do
     every day: chats, chargers, games, food apps. Realistic and simple, never plumbing or furniture. No code words: `DocsLinksTest` checks. The bridge goes under it, outside the block.
  2. The bridge: one sentence that says who is who ("A route is that @name").
  3. The smallest real code, straight after. Read it aloud in the picture's words when that sounds right.
  4. The quote stands alone: no animation and no drawing under it. The user had them removed (2026-12-28). A drawing
     further down is fine when it shows the idea: the sinking developer in `dont-reinvent.md` (inline SVG, CSS only, still under reduced motion).
  5. `## The command to remember`: one sentence in the picture's words, a ```live with one to three commands, one sentence after. The
     concept and the fingers learn it together. No command for it? No section.
  - It replaces the explanation, it doesn't come on top. Once at the top, at most once more in Takeaways; tables stay plain.
  - It must be true to the code: check the template. One world for all pages, the phone and its apps; "Where does this go?" in Building Blocks lists the pictures.
  - `workspace/agent.md` is the exception: two pictures and a drawing (the user, 2026-12-30). **artisan is not between the developer and the agent.** The developer is in the middle, artisan in one hand, the agent in the other, and uses both directly. **The three connect and complete each other:** your idea, artisan's base, the agent's new part, and those two know each other too. The two thumbs of a game say that; the pizza says who does which work. No strings, bridges or go-betweens.
  - No picture for commands, recipes, installation, or a page that already has a story.
- **The home page's banner** is `docs/home.js`: you in the middle with your phone, artisan on one side, your agent on the other (the user, 2026-12-30). `FRIENDS` holds the six beats (caption, command,
  output). The player only sets `data-beat`; the `.fr-*` rules in `docs/style.css` give each thing its place per beat. A new beat needs both. Output
  lines are what artisan really prints. Both build into your phone, you hand over the prompt yourself, and artisan's note goes straight to the agent. The message: artisan does what repeats and the structure, so nobody explains the architecture to an agent. Say it honestly: an agent could build all of it, but not everyone can teach it a good architecture. artisan fills that gap (the user, 2026-12-30). Its purpose in two words, *learn* and *type*: a good architecture has a learning curve and a lot of repeating boilerplate, and artisan takes both (`guide/introduction.md`, Why it exists).
- **Under it, a file per tab** (the user, 2026-12-30: like Laravel's old home page): `SHOWCASE` in `docs/home.js`, from `make:app` to the test. Each snippet is what
  artisan writes, shortened. A template changed: change its tab too.
  Seventeen tabs, in the order you build. They tell one story: the same gallery, and each sentence picks up the one before (Domain makes a promise, Data keeps it, the
  Container joins the two, the Test proves it). A new tab needs an icon (one 24 x 24 line path) and at most 16 lines of code.
  Beside the code is the project's folder tree, like Android Studio. It teaches where things live: the seven top folders never move, only the open file's branch unfolds, and a
  click on a file opens it. A screen always shows its five files (Action, ViewModel, State, Event, Activity); the ones without a job of their own are in `SHOWCASE_FILES`. **No click finds nothing** (the user, 2026-12-30): the tree is built only from files that have code, a click opens the file in a tab of its own, after the tab in `under`, and it stays; a click on an open folder folds it. `SHOWCASE_ORDER` is only the order of the rows. A new file in the tree = its code in `SHOWCASE_FILES`. A test shows its terminal under the code (`run`): exactly what `artisan test` prints, so `testLines` or `testSummary` in `Testing.kt` changed = change `printed()` too. The Test tab can also fail, and its line lights up. Keep that code within nine lines or it scrolls. Icons are Material style, drawn here, and a branch takes its folder's colour. A tab is a bordered pill in the colour of its folder. The tree's background is flat, no gradient (the user's choice). Every module shows its `src/main`, and a test sits in `src/test`, never beside the code. The Switches tab can be flipped (`switches`): the code, the phone and the sentence follow, with the real names from `config/`. No command, no "next" there (the user found that ugly).
- **See It Run** (`/run`, the header's `>_` button) is `docs/run.js`: `RUN_GROUPS`, one group per job. A command there needs a demo in `DEMOS` (`docs/live.js`), one plain
  sentence and a page to read more. It has no Markdown and no sidebar entry. After a change: `npm run pages`.
- **artisan pairs with AI, never against it** (the user, 2026-12-29): artisan makes the base (what repeats, by command), the agent adds the toppings (what is only this app). The message is on the Introduction, the README and `workspace/agent.md`. Elsewhere a reminder:
  `::: agent`, one sentence and one ```sh line, at the moment the reader did something by hand and an agent could do the next one. At most one per page,
  only where a prompt really saves work, and the line has to run in PhotoCraft. Never on a concept page. `DocsLinksTest` checks.
- **Code blocks:** `title="path/File.kt"` says where it goes. `{3,5-6}` after the language shades the lines the sentence is
  about. `diff` shows a change. Comments in the code only when the sentence can't say it.
- **Colour:** warm greys from the variables at the top of `docs/style.css`; never a hard-coded grey. Red (`--accent`) is for
  the heading's `#`, a warning's icon, the active page, and one thing per diagram. No glow, no red fill.
- **Tables and code, like Tailwind's docs:** no box and no grey chip, only thin lines; the code carries the colour. `--code-a` (sky) is
  for names: a table's first column, a command, the code beside a story. `--code-b` (violet) is for values: the other columns, options. So
  put the thing the reader looks up in the first column. `code` in a sentence is ink, a little bolder. No box around a story, a flow or a tree either.
- **The docs build muscle memory** (the user, 2026-12-30): the reader meets the same thing again until the fingers know it. So: the same app, the same feature, the same names
  and the same words for the same idea on the home page, in the concept page, the tutorial and See It Run. Before writing a new example, look for the one that exists. A new page
  that needs new names is probably teaching two things.
- **Phases:** Install → Create → Build → Connect → Check → Ship → Update, above each page's title (`PHASES` in `docs/app.js`). A new page
  outside `basics/`, `architecture/` and `integrations/` goes in its phase's `pages`, unless it belongs to none.
- **Search:** every page has a line in `SEO` (`docs/app.js`): a title and a description in the words people type into Google.
  Never edit a generated `docs/<section>/<page>/index.html`. Write links as `#/basics/theme`: they become real addresses.
- **Titles:** a page title, its sidebar name and its group are in Title Case: "Keep a Project Up to Date" (a, the, and, or, to, of, in,
  on, over stay small). A link that quotes the title matches it. Headings inside a page are plain sentences. `DocsLinksTest` checks titles.
- **Capitals:** a table cell, a bullet and a tree note start with a capital, unless they start with code or a name that is
  written small (`artisan`, `adb`, `dp`).
- **Join the pages.** Link where the question comes up, and end a page with a short "From here". A known term in
  `code` links by itself the first time (`TERMS` in `docs/app.js`): add a new concept there. A heading that moves to
  another page gets a line in `MOVED`. `DocsLinksTest` checks every link.
- A new concept that solves a problem gets a section on `architecture/building-blocks.md`: the problem, the messy code
  and its one line, where it goes, the command that shows it.
- For what's left, a small technical flow, never ASCII art: a ```flow block draws a flow, one row per line (`A --label--> B | C // note`, `<-->` both
  ways, `"prose"` for a plain-words node, `# Group // subtitle` for a titled box, leading spaces for a branch). A
  ```tree block draws a folder listing from the usual `├──` text (two spaces before a comment). Both render in
  `renderFlow` / `renderTree` (`docs/app.js`).
- Changelog and Contributing pages are read from the repo files; don't copy them.

## Checklist

1. `./gradlew newPage -Ppage=<section>/<name> -Ptitle="..." -Pkind=module|recipe|concept` (templates in
   [docs_templates/](docs_templates/)), then write it.
2. A command: a `## <name>` section with a `sh` example block, then what it changes and what it leaves alone.
3. Preview: `python -m http.server 8000 -d docs`, open http://localhost:8000.
4. A new Tailwind class or library version: `cd site && npm ci && npm run build`, and commit what it writes.
5. `./gradlew docs`, `cd site && npm run pages`, then `./gradlew test` (DocsSyncTest, DocsLinksTest).

## Gotchas

- The first draw is the page in the address bar, text included: `boot()` in `docs/app.js` reads the address and loads the Markdown before Vue
  starts (400 ms at most, then the page's skeleton). Never start the app on a default page: a refresh then flashes it.
- Opening `docs/index.html` from disk doesn't load the pages: use the local server.
