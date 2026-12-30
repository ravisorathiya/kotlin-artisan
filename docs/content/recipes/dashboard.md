# See Your Whole App

::: picture
You don't open the hood to know the fuel is low. *One look at the dashboard, and you know what the car needs before a long drive.*
:::

An app has a hood too: hundreds of files. `app:dashboard` puts what matters on one page in your browser.

## The problem

You come back to an app after a month. Or it's a teammate's app, and today it's yours. The questions are simple: *What screens are there?
Where do the ads show? Can this go to the Play Store?*

The answers are in the code, each in another file. The screens are in the manifests, the ads in `AdPlacements.kt`, the switches in
`config/`, the events in every Activity. So you spend the first hour opening files, and the release still finds the one you forgot.

## The command to remember

Run it in the project's folder. Try it here first:

```live
app:dashboard
check:health
list:screens
```

It reads the code in a few seconds and opens the page. Nothing is built, no phone is needed, and your app doesn't change.

## Try it on PhotoCraft

This is the real page, made by that command from a small demo app. Click a phone on the map, or a **?** on the Health page:

<a class="try-it" href="demo/dashboard/index.html"><img src="assets/dashboard.webp" alt="The PhotoCraft dashboard: a map of the app's screens, from Splash to Main, Gallery and Editor, with arrows between them" width="1424" height="1100" loading="lazy"><span>Open PhotoCraft's dashboard</span></a>

Every phone on the map is a screen, and every arrow is a tap that opens the next one. Orange is an ad, drawn where it shows. A shield
means the screen is behind a guard.

## You come back to a project

```sh
artisan app:dashboard
```

Start with the map, then click a screen. Beside it you read who opens it, what it opens, the files it's made of, its ads and
its events. That's what you'd have looked for in five files.

<img src="assets/dashboard-screen.webp" alt="The Gallery screen beside the list of screens: opened from Main, opens Editor, its route, its files and its events" width="1424" height="820" loading="lazy">

## You're about to release

Open **Health**. Everything to fix is in one list, the worst first: test ads still on, an ad with no live id, a missing translation.

Every issue has a **?**. Click it, and the page plays the fix in an editor like Android Studio, with your own code. The file lights up in
the project tree, the line is found, and the change is typed in.

<a class="try-it" href="demo/dashboard/index.html#/health?open=fix:release-EVENT_BOX"><img src="assets/dashboard-fix.webp" alt="How to fix EVENT_BOX in PhotoCraft: app.kt open in the project tree, line 24 highlighted, the word true selected and about to become false" width="1424" height="820" loading="lazy"><span>Play this fix</span></a>

The file and the line are the real ones. Yellow is the part only you know, like an ad unit id. **Old and new** shows both lines without the film.
You make the change in your editor: the page never touches your code.

## You hand it to your agent

You see what's wrong, and you'd rather have your AI agent fix it. Telling it which file, which line and why takes longer than the fix.

Click **$ copy prompt** next to an issue. A terminal opens with the prompt, already copied. Paste it in your agent:

<a class="try-it" href="demo/dashboard/index.html#/health"><img src="assets/dashboard-prompt.webp" alt="A dark terminal over the dashboard. Its first line is artisan prompt release-EVENT_BOX, then the prompt: the reason, the file and line, the old and new line, and rules for the agent" width="1440" height="1000" loading="lazy"><span>Copy one yourself</span></a>

The agent gets the file, the line, the change, the reason and the command that checks it, so it doesn't search your project first.
What only you know, like an ad unit id, says `<ASK>`: the agent asks you and doesn't make one up. Passwords are left out.

One button on an area copies all of its issues, and the one beside the filters copies everything you see. On a screen or a module, **$ copy context**
copies what it's made of and ends with `Task:`. Type what you want built there.

The first line of that terminal is a real command. Your agent can run it too, so this is all you have to say:

```text
Run "artisan prompt ads" and do what it says.
```

How prompts, skills and checks work together: [You and Your Agent](#/workspace/agent).

## You want to know that it works

Open **Tests**. Every test is there by name, with PASS or FAIL on its feature, as [`artisan test`](#/commands/checks#test) prints them. One that failed is already open: what was
expected, what came, and the line that broke.

[Try it on PhotoCraft](demo/dashboard/index.html#/tests), where two tests are red. **$ copy prompt** hands them to your agent.

The page shows your last run and its date, so run `artisan test` first. A test that hasn't run says so; it's never counted as passed.

## You keep it open while you work

Leave it running in a second terminal:

```sh
artisan app:dashboard --watch
```

Save a file, and the open page follows a few seconds later. If you were looking at that issue, you see this:

<img src="assets/dashboard-fixed.webp" alt="The window has turned green and says Fixed: AppConfig.EVENT_BOX isn't ready for a release, crossed out" width="1424" height="320" loading="lazy">

`Ctrl+C` stops it. Without `--watch`, run the command again and the open page updates the same way.

## Every section is a command too

The lists on the page come from commands. Next to each panel is its own; click it to copy it.

| Section | The question it answers | In the terminal |
|---|---|---|
| Health | What do I fix first? | `check:health` |
| Tests | What passes, what fails, and why? | `test` |
| Screens | What is a screen made of, and what does it open? | `list:screens` |
| Routes | What does it take to open a screen? | `route:list` |
| Modules | Who uses `:core:integration:ads`, and how big is it? | `list:modules` |
| Data | Who makes the repository I ask the container for? | `list:bindings` |
| Ads and Remote Config | Which ad shows nowhere? Which live id is empty? | `list:placements`, `list:keys` |
| Config and Flags | Which switch isn't ready for a release? | `config:show` |
| Events | Which event isn't in `event.md`? | `check:events` |
| Languages | Which language misses a text? | `check:strings` |
| Pipeline | Which screens change what every screen does? | `list:pipes` |
| Work | What's planned, or left as a TODO? | `list:plans`, `list:todo` |

A section your app has nothing for isn't there. Your agent uses the commands: ask it "what should I fix before the release?".

::: warning It shows your switches and ad ids
The signing key and its passwords are never read. The values in `:config` and `AdsConstant` are, so think before you send the
folder to someone.
:::

## Good to know

::: details The toolbar and its keys

| Option | What it does |
|---|---|
| Search (`Ctrl+K` or `/`) | Finds any screen, event, key or switch, and how to fix an issue |
| Picture / Table | The same data drawn, or as a table you can sort |
| Quick filters | Under a page's title: Needs a look, Has ads, Shown nowhere... |
| Export | This page as CSV with your filters on, or printed |
| Present | Full screen with larger text, for a demo. Arrow keys change the page, `Esc` leaves |
| Theme | Light or dark |
:::

::: details Where the page lives

In the workspace, so [`make:ai`](#/workspace/ai) comes first (`make:app` already did it):

```text
ai/src/main/java/ai/dashboard/
  index.html    The page (with app.css, app.js, ui.js, graph.js and prompt.js)
  data.js       What artisan read from your code
  stamp.js      Tells the open page there is something new
  .gitignore    Keeps the folder out of git
```

Nothing is written anywhere else. Each teammate runs the command and has their own page. There is no server: it's a file on your
computer. It loads Vue, Tailwind and two fonts from a CDN, so it needs the internet, but what artisan read from your code is never sent anywhere.
:::

::: details What it can't see

It reads the code as text; it doesn't run it. A dependency added by a Gradle convention plugin, a screen opened through a
name built at run time, or a Remote Config value set in the console isn't there.
:::

## From here

- Nothing left to fix? [Ship a Release](#/recipes/release).
- Every check, one by one: [Checks and Lists](#/commands/checks).
- What the pieces on the page are for: [Building Blocks](#/architecture/building-blocks).
