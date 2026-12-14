# Convention over configuration

::: tip The artisan for Android developers
**kotlin-artisan** is what `php artisan` is to Laravel, built the Android way: one front door, generators that write
whole setups, and defaults that work before you touch a setting.
:::

## Why this exists

I know Laravel. Its principles inspired me to build kotlin-artisan, for Kotlin and Android: the same front door, the
same generators, and the same care for the developer's time.

## Not a library, on purpose

<div class="inspired">
<span class="tag">Same idea as</span>
<a href="https://ui.shadcn.com" target="_blank" rel="noopener noreferrer"><strong>shadcn/ui</strong></a>
<span>copy the code in, own it. artisan takes it <em>beyond UI</em>: whole features.</span>
</div>

A tool that scaffolds the setup you would otherwise rebuild in every app, not a library. The point: you stop
reinventing the same plumbing, and spend your time on the code that is yours.

| | shadcn/ui | kotlin-artisan |
|---|---|---|
| Copies | a component | a whole feature: module, wiring, routes, events, docs page |
| Command | `npx shadcn add button` | `artisan make:ads` |
| You own the code | yes | yes |
| Runtime dependency | none | none |

<div class="why-row">
<div class="why no">
<p class="why-title">✕ A library is a black box</p>
<ul>
<li>You depend on its version, for as long as you use it.</li>
<li>You can't change what happens inside.</li>
<li>A fix waits for the next release.</li>
<li>It decides your structure.</li>
</ul>
</div>
<div class="feature-cycle" role="img" aria-label="What artisan writes: a screen, Firebase, ads, networking, languages. Code lands in your project.">
<img class="bridge-logo" src="assets/logo.svg" alt="" width="56" height="56">
<div class="cycle-stage">
<div class="cycle-item" style="--n:0"><code>make:screen</code><span class="drops"><i style="--k:0">Activity</i><i style="--k:1">ViewModel</i><i style="--k:2">State</i><i style="--k:3">Action</i><i style="--k:4">Event</i></span><span class="cap">five files, layout, strings, events</span></div>
<div class="cycle-item" style="--n:1"><code>make:firebase</code><span class="drops"><i style="--k:0">Crashlytics</i><i style="--k:1">Remote Config</i><i style="--k:2">events</i></span><span class="cap">one module, wired into every module</span></div>
<div class="cycle-item" style="--n:2"><code>make:ads</code><span class="drops"><i style="--k:0">banner</i><i style="--k:1">native</i><i style="--k:2">interstitial</i><i style="--k:3">app open</i></span><span class="cap">every format, with a More Apps fallback</span></div>
<div class="cycle-item" style="--n:3"><code>make:network</code><span class="drops"><i style="--k:0">Retrofit</i><i style="--k:1">OkHttp</i><i style="--k:2">safeCall</i></span><span class="cap">one client, retries, a no-internet check</span></div>
<div class="cycle-item" style="--n:4"><code>make:lang</code><span class="drops"><i style="--k:0">12 languages</i><i style="--k:1">strings</i><i style="--k:2">locale config</i></span><span class="cap">every string, in every language</span></div>
</div>
</div>
<div class="why yes">
<p class="why-title">✓ artisan gives you the code</p>
<ul>
<li>Code lands in your project.</li>
<li>No dependency: remove artisan and the app still builds.</li>
<li>Updates are a diff: a <code>.new</code> file sits next to any file you changed.</li>
<li>Whole features, beyond UI.</li>
</ul>
</div>
</div>

Read every generated file, change it, delete it. Files without the `artisan:managed` marker are never touched again.

Two framework inspirations sit behind this: Rails and Laravel both give you generators that write code you keep. The same
conventions teach your agent too: [Agent skills](#/workspace/skills).

## Who we learn from

**DHH** (David Heinemeier Hansson) built **Ruby on Rails**, first released in 2004, around *convention over
configuration* and programmer happiness: a framework that decides the common things, so you only write what is yours.
Rails has run in production at companies large and small for about two decades, and its ideas are in almost every
web framework since.

**Taylor Otwell** built **Laravel**, first released in 2011, and its `artisan` command line, with its `make:`
generators and an API that reads like the sentence it does. Laravel has more than a decade of production use behind
it, and a first-party ecosystem that people build whole products on.

Both learned the same lesson the hard way: a framework that makes the common path obvious lets a team ship. artisan is
a thank-you to them, for Android, and a bet that the same proven ideas can make Android development calmer.

<div class="thanks-row">
<div class="person"><img src="https://github.com/dhh.png" alt="David Heinemeier Hansson" width="72" height="72" loading="lazy"><span class="name">David Heinemeier Hansson</span><span class="role">Creator of Ruby on Rails</span><a class="follow" href="https://x.com/dhh" target="_blank" rel="noopener noreferrer"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M18.244 2.25h3.308l-7.227 8.26 8.502 11.24H16.17l-5.214-6.817L4.99 21.75H1.68l7.73-8.835L1.254 2.25H8.08l4.713 6.231zm-1.161 17.52h1.833L7.084 4.126H5.117z"/></svg>Follow @dhh</a></div>
<div class="bridge" role="img" aria-label="kotlin-artisan says thank you to DHH and Taylor Otwell">
<span class="rail left"><i></i><i></i><i></i></span>
<img class="bridge-logo" src="assets/logo.svg" alt="" width="56" height="56">
<span class="rail right"><i></i><i></i><i></i></span>
<span class="bridge-label">Thank you</span>
</div>
<div class="person"><img src="https://github.com/taylorotwell.png" alt="Taylor Otwell" width="72" height="72" loading="lazy"><span class="name">Taylor Otwell</span><span class="role">Creator of Laravel and php artisan</span><a class="follow" href="https://x.com/taylorotwell" target="_blank" rel="noopener noreferrer"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M18.244 2.25h3.308l-7.227 8.26 8.502 11.24H16.17l-5.214-6.817L4.99 21.75H1.68l7.73-8.835L1.254 2.25H8.08l4.713 6.231zm-1.161 17.52h1.833L7.084 4.126H5.117z"/></svg>Follow @taylorotwell</a></div>
</div>

<p class="photo-note">Photos are their public GitHub avatars. artisan is not affiliated with or endorsed by them.</p>

<div class="thanks"><span class="heart">♥</span><div class="thanks-title">Thank you, DHH and Taylor.</div><p>kotlin-artisan exists because you showed what a framework can feel like. This is our thank-you, for Android.</p></div>

## Two command lines, one idea

Laravel has `php artisan`. Rails has `rails` (`rails new`, `rails generate`). Both give the framework a command line,
and the command line is where the convention lives: each one writes the files in the one expected place and shape, so
a team's apps look alike. kotlin-artisan does the same for Android.

## The Laravel and Rails idea, for Android

| Laravel | Rails | kotlin-artisan |
|---|---|---|
| `php artisan` is the front door | `rails` is the front door | `artisan` (`artisan list`) |
| `laravel new`, a starter kit | `rails new` | [`make:app`](#/guide/first-app): nine layered modules, splash, language, settings |
| `make:controller`, `make:model` | `rails generate controller`, `rails generate model` | `make:screen`, `make:feature` |
| first-party packages | first-party gems | generated core modules: [Firebase](#/integrations/firebase), [Ads](#/integrations/ads), [Network](#/basics/network), [Languages](#/basics/languages), [Theme](#/basics/theme), Analytics |
| `config/` and `.env` | `config/` | `AppSwitches.kt`, `AdsConstant.kt` (Remote Config), `DebugConfig` |

Two rows are shared by all three:

- **The docs are part of the product.** Each module page is a wiring guide you can follow from top to bottom.
- **An opinion you can override.** A file without the `artisan:managed` marker is yours, and artisan never overwrites it.

Some things Laravel and Rails do are not in artisan (no ORM, no queues, no routing layer), and this page does not pretend
they are.

## Opinionated, on purpose

artisan tells you how to do certain things, and it says so. It is not neutral.

| The way we do it | Why | Escape hatch |
|---|---|---|
| A screen is five files: Activity, ViewModel, State, Action, Event | every screen reads the same | write the extra files you need next to them |
| State is a data class, and the ViewModel loads it in `onStart()` | no `savedInstanceState` checks in the Activity | override `onStart()` for a different load |
| One-time things (a toast, a navigation) are events | they fire once, not on every rotation | none needed |
| Logs go through `logDebug`, never `Log.d` | release builds stay clean | none needed |
| Colours are `?attr/app*` only | light and dark stay one system | copy the layout into the app |
| Every string is in all 12 languages | no language is missing a text | `artisan check:strings` lists what's missing |
| Keys live in `AdsConstant` | one place for Remote Config | add a key there, one line |
| Releases go through `make:apk` / `make:aab` | the signing key and the names stay right | build with Gradle by hand |

If you follow it, the generators, the checks and the docs all fit. If you don't, nothing breaks, but you are on your own.

## The idea

You decide only what is unusual. Everything else has a default that works.

## The rules artisan follows

1. **A name decides the rest.** `make:screen editor` writes five classes, a layout, the strings in 12 languages, the
   events and the manifest entry. An event is `<screen>_<thing>_<action>`, and a Remote Config key is its property name.
2. **A default that works, and an option for the unusual.** Nothing is required as a flag. A missing value is asked
   (`Ui.ask`, `Ui.pick`).
3. **One obvious place, one obvious way.** Keys in `AdsConstant`, placements in `AdPlacements.kt`, state in a data
   class, loading in `onStart()`, actions in `onAction()`.
4. **A short call hides the plumbing.** `Ads.banner(this, AdPlacements.main, binding.flAd)`, `screenViewModel { }`,
   `open(Routes.X)`.
5. **Generated, not configured.** A command writes the whole setup, in your project's own style (Kotlin or Groovy,
   version catalog or not). You don't learn a config file first.
6. **Escape hatches stay open.** The `artisan:managed` marker keeps your files yours. A screen changes its behaviour with
   one line of `screenConfig`.
7. **Checks instead of prose rules.** `check:strings`, `check:events` and `doctor` keep the conventions honest, so you
   don't have to remember them.

## Before you add a setting

Ask first: **can a convention decide this?**

| Instead of a setting | The convention |
|---|---|
| "which layout does this screen use?" | the screen's name picks `activity_<name>.xml` |
| "which Remote Config key?" | the property name is the key |
| "load on open or on a button?" | load in `onStart()`, a button sends `Refresh` |
| "which module does Firebase go in?" | the generator wires it into every module that needs it |

::: tip Build with us
kotlin-artisan is for the Android community, and it welcomes ideas and pull requests.

- **A command.** If you have a one-command solution for a job you repeat in every app (`artisan make:...`,
  `artisan install:...`, the way `make:apk` and `make:aab` do the release the standard way), open a pull request. The
  test: a whole setup, wired in, that removes a repeated, error-prone job. One item alone is not a command.
- **A first-party package.** Laravel grew an ecosystem of first-party packages, each doing a big job well. We want the
  same for Android: a package where one command does as much as it can to make an Android developer's life easier. We
  welcome first-party packages with an **intuitive API** (one short call in the app, readable without the docs) and
  **good docs** (a wiring-guide page). Make it in artisan's style: one generated module, defaults that work, files
  marked `artisan:managed`, the wiring-guide page, a test. Then send a pull request.

Read [CONTRIBUTING.md](https://github.com/ravisorathiya/kotlin-artisan/blob/main/CONTRIBUTING.md) for where things live and how a command is written.
:::

<div class="people">
<div class="person"><img src="https://github.com/ravisorathiya.png" alt="The kotlin-artisan author" width="72" height="72" loading="lazy"><span class="name">@ravi__sorathiya</span><span class="role">Built kotlin-artisan, for Android developers</span><a class="follow" href="https://x.com/ravi__sorathiya" target="_blank" rel="noopener noreferrer"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M18.244 2.25h3.308l-7.227 8.26 8.502 11.24H16.17l-5.214-6.817L4.99 21.75H1.68l7.73-8.835L1.254 2.25H8.08l4.713 6.231zm-1.161 17.52h1.833L7.084 4.126H5.117z"/></svg>Follow @ravi__sorathiya</a></div>
</div>

## Standing on proven ideas

::: info Not new ideas
These survived years of real apps, real teams and real upgrades:

- **Convention beats configuration** (Rails): a sensible default is worth more than a hundred options.
- **The generator is the documentation** (Rails and Laravel): `make:` writes the shape, so you learn by reading the files.
- **One front door** (Laravel): one command line, `artisan list` shows everything.
- **Opinions you can leave** (both): the framework decides, and the escape hatch is always written down.
:::

## Takeaways

- Decide only what is unusual. Everything else has a default.
- A name, a folder or a file type should decide the rest.
- artisan is opinionated on purpose. Follow it and the generators, checks and docs fit together.
- Learned from DHH and Taylor Otwell; built for Android developers.
- Ideas and pull requests are welcome: a command, or a first-party package with an intuitive API and good docs.
