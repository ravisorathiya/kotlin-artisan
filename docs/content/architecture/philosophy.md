# Convention over configuration

::: tip The artisan for Android developers
**kotlin-artisan** brings Laravel's ideas to Kotlin and Android, batteries included: one front door, generators that
write whole setups, and defaults that work before you touch a setting.
:::

## Why this exists

I know Laravel. Its principles inspired me to build kotlin-artisan, for Kotlin and Android: the same front door, the
same generators, and the same care for the developer's time.

### Bigger than one language

Laravel started in PHP. In December 2026 its team released [Laravel Rust](https://laravel.com/blog/introducing-laravel-for-rust)
and [Laravel Go](https://laravel.com/blog/introducing-laravel-for-go), both in beta. The language changed and the ideas
stayed. kotlin-artisan makes the same bet for Android.

<div class="langs">
<div class="langs-box"><span class="langs-title">Laravel</span><span class="langs-chips"><i>PHP<small>since 2011</small></i><i>Rust<small>beta</small></i><i>Go<small>beta</small></i></span></div>
<span class="langs-link"><small>inspired</small></span>
<div class="langs-box ours"><span class="langs-title">kotlin-artisan</span><span class="langs-chips"><i>Kotlin<small>for Android</small></i></span></div>
</div>
<p class="photo-note">kotlin-artisan is its own project. It isn't made or endorsed by Laravel.</p>

### It's a mindset, not a stack

Great minds solved hard problems beautifully in their own stack. You don't need their stack to learn from them. Look
at how they did it, keep the idea, and build it the way your platform works. One front door, a default that works, a
layer you can swap: they fit a mobile app as well as a web app, or any other software.

AI has lowered the wall between programming languages. You can read how something works in PHP, Ruby, Rust or Go, and
build it in Kotlin, without years in each one. So a proven idea no longer has to stay where it was born. This project
brings the good ones to the Android ecosystem, for one reason: **developer happiness**.

## Batteries included

Laravel is a web framework, but you don't start with an empty box. Login, queues, mail, cache and file storage are
ready on day one, made to work together. An Android app deserves the same start:

| You need | It's in the box |
|---|---|
| Events, crash reports, Remote Config | [`make:firebase`](#/integrations/firebase) |
| Ads and consent | [`make:ads`](#/integrations/ads) |
| Network calls that don't crash | [`make:network`](#/basics/network) |
| A database with migrations | [`make:database`](#/basics/database) |
| Every language | [`make:lang`](#/basics/languages) |
| Theme, animation, preferences, Play update and review, feature flags | [`make:app`](#/guide/first-app) |

And a battery can be changed. In Laravel, moving the cache from the database to Redis is one line of config. An artisan
app has one way to do that too, the same for payments, a database or anything else you put behind an interface:
[Swap a driver](#/architecture/drivers).

## Not a library, on purpose

artisan is a tool, not a library, and it will never become one: the world has enough of those. It follows a convention,
writes plain code into your project, then steps away. Need it different? Override that part, or edit the file. You stop rebuilding the same
plumbing in every app, and spend your time on the code that is yours.

<div class="versus">
<div class="vs lib">
<p class="vs-title"><span>✕</span> A library</p>
<div class="vs-visual" aria-hidden="true">
<span class="vs-app">your app</span>
<span class="vs-wire"><i></i></span>
<span class="blackbox">🔒 some-sdk:2.3.1<small>compiled, closed</small></span>
</div>
<ul>
<li>You depend on its version for as long as you use it.</li>
<li>You can't change what happens inside; a fix waits for its next release.</li>
<li>It decides your structure.</li>
</ul>
</div>
<div class="vs tool">
<p class="vs-title"><span>✓</span> artisan</p>
<div class="vs-visual term" aria-hidden="true">
<code class="term-line">$ artisan make:ads</code>
<span class="tree"><i style="--k:0">core/integration/ads/</i><i class="in" style="--k:1">Ads.kt</i><i class="in" style="--k:2">AdPlacements.kt</i><i class="in" style="--k:3">NativeAd.kt</i><i class="in" style="--k:4">README.md</i></span>
</div>
<ul>
<li>The code lands in your project. Read it, change it, delete it.</li>
<li>No dependency: remove artisan and the app still builds.</li>
<li>An update is a diff: a <code>.new</code> sits next to any file you changed.</li>
</ul>
</div>
</div>

**A library hugs you, then it squeezes. artisan hands you the keys.** The whole case, and some banter: [Not another library](#/architecture/not-a-library).

<p class="cmds-title">Every <code>make:</code> command works this way, and writes a whole feature, beyond UI:</p>
<div class="cmds">
<div class="cmd" style="--n:0"><code>make:screen</code><span class="chips"><i>Activity</i><i>ViewModel</i><i>State</i><i>Action</i><i>Event</i></span><span class="cap">five files, layout, strings, events</span></div>
<div class="cmd" style="--n:1"><code>make:firebase</code><span class="chips"><i>Crashlytics</i><i>Remote Config</i><i>events</i></span><span class="cap">one module, wired into every module</span></div>
<div class="cmd" style="--n:2"><code>make:ads</code><span class="chips"><i>banner</i><i>native</i><i>interstitial</i><i>app open</i></span><span class="cap">every format, with a More Apps fallback</span></div>
<div class="cmd" style="--n:3"><code>make:network</code><span class="chips"><i>Retrofit</i><i>OkHttp</i><i>safeCall</i></span><span class="cap">one client, retries, a no-internet check</span></div>
<div class="cmd" style="--n:4"><code>make:lang</code><span class="chips"><i>12 languages</i><i>strings</i><i>locale config</i></span><span class="cap">every string, in every language</span></div>
</div>

<div class="shad">
<p class="shad-head">Same idea as <a href="https://ui.shadcn.com" target="_blank" rel="noopener noreferrer">shadcn/ui</a>, taken <strong>beyond UI</strong>.</p>
<div class="shad-pair">
<div class="win"><div class="win-bar"><i></i><i></i><i></i><span>shadcn/ui</span></div><code class="win-cmd"><b>$</b> npx shadcn add button</code><span class="win-out"><i style="--k:1">components/ui/button.tsx</i></span><span class="win-cap"><span class="scope" style="--w:22%"></span>one component</span></div>
<div class="win big"><div class="win-bar"><i></i><i></i><i></i><span>kotlin-artisan</span></div><code class="win-cmd"><b>$</b> artisan make:ads</code><span class="win-out"><i style="--k:1">core/integration/ads/</i><i style="--k:2">Ads.kt, AdPlacements.kt</i><i style="--k:3">wired at start, Gradle</i><i style="--k:4">events in event.md</i><i style="--k:5">README.md, an agent skill</i></span><span class="win-cap"><span class="scope" style="--w:100%"></span>a whole feature</span></div>
</div>
<div class="shad-facts"><span>✓ You own the code</span><span>✓ No runtime dependency</span><span>✓ Copied in, not installed</span></div>
</div>

::: details Side by side, as a table
| | shadcn/ui | kotlin-artisan |
|---|---|---|
| Copies | a component | a whole feature: module, wiring, routes, events, docs page |
| Command | `npx shadcn add button` | `artisan make:ads` |
| You own the code | yes | yes |
| Runtime dependency | none | none |
:::

Rails and Laravel work the same way: their generators write code you keep. The same conventions teach your agent too:
[Agent skills](#/workspace/skills).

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
<div class="person"><img src="https://github.com/taylorotwell.png" alt="Taylor Otwell" width="72" height="72" loading="lazy"><span class="name">Taylor Otwell</span><span class="role">Creator of Laravel</span><a class="follow" href="https://x.com/taylorotwell" target="_blank" rel="noopener noreferrer"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M18.244 2.25h3.308l-7.227 8.26 8.502 11.24H16.17l-5.214-6.817L4.99 21.75H1.68l7.73-8.835L1.254 2.25H8.08l4.713 6.231zm-1.161 17.52h1.833L7.084 4.126H5.117z"/></svg>Follow @taylorotwell</a></div>
</div>

<p class="photo-note">Photos are their public GitHub avatars. artisan is not affiliated with or endorsed by them.</p>

<div class="thanks"><span class="heart">♥</span><div class="thanks-title">Thank you, DHH and Taylor.</div><p>kotlin-artisan exists because you showed what a framework can feel like. This is our thank-you, for Android.</p></div>

## Different command lines, one idea

Laravel has `php artisan` in PHP, and `laravel` in Rust and Go. Rails has `rails` (`rails new`,
`rails generate`). Each gives its framework a command line, and the command line is where the convention lives: each
one writes the files in the one expected place and shape, so a team's apps look alike. kotlin-artisan does the same for Android.

## The Laravel and Rails idea, for Android

| Laravel | Rails | kotlin-artisan |
|---|---|---|
| `php artisan` (PHP) or `laravel` (Rust, Go) is the front door | `rails` is the front door | `artisan` (`artisan list`) |
| `laravel new`, a starter kit | `rails new` | [`make:app`](#/guide/first-app): nine layered modules, splash, language, settings |
| `make:controller`, `make:model` | `rails generate controller`, `rails generate model` | `make:screen`, `make:feature` |
| first-party packages | first-party gems | generated core modules: [Firebase](#/integrations/firebase), [Ads](#/integrations/ads), [Network](#/basics/network), [Languages](#/basics/languages), [Theme](#/basics/theme), Analytics |
| `config/` and `.env` | `config/` | `:config` (`app.kt`, `ads.kt`, `splash.kt`, ...), `AdsConstant.kt` (Remote Config) |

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
| State is a data class, and the ViewModel loads it in `onStart()` | no `savedInstanceState` checks in the Activity | one line of `viewModelConfig`, or override `state` |
| A screen that differs overrides one setting: [The Override](#/architecture/override) | base classes never check `this is SomeScreen` | override the member itself (`state`, `onCreate`) |
| A new screen behaviour is a pipe: `artisan make:pipe` ([the Screen Pipeline](#/architecture/override)) | `BaseActivity` never grows; one file per behaviour | a one-off for one screen goes in its `onCreate` |
| One-time things (a toast, a navigation) are events | they fire once, not on every rotation | none needed |
| Logs go through `logDebug`, never `Log.d` | release builds stay clean | none needed |
| Colours are `?attr/app*` only | light and dark stay one system | copy the layout into the app |
| Every string is in all 12 languages | no language is missing a text | `artisan check:strings` lists what's missing |
| Keys live in `AdsConstant` | one place for Remote Config | add a key there, one line |
| Releases go through `make:apk` / `make:aab` | the signing key and the names stay right | build with Gradle by hand |

If you follow it, the generators, the checks and the docs all fit. If you don't, nothing breaks, but you are on your own.

### Three steps of control

An opinion is a starting point, not a wall. Take only the step you need:

<div class="ctl">
<input type="radio" name="ctl" id="ctl-1" checked aria-label="Step 1: do nothing"><input type="radio" name="ctl" id="ctl-2" aria-label="Step 2: one switch"><input type="radio" name="ctl" id="ctl-3" aria-label="Step 3: your own code">
<div class="ctl-tabs">
<label for="ctl-1"><b>1</b><span><strong>Do nothing</strong><small>the default works</small></span></label>
<label for="ctl-2"><b>2</b><span><strong>One switch</strong><small>one line, like screenConfig</small></span></label>
<label for="ctl-3"><b>3</b><span><strong>Your own code</strong><small>override the part you need</small></span></label>
</div>
<div class="ctl-win">
<div class="gh-head"><svg viewBox="0 0 16 16" width="16" height="16" aria-hidden="true"><path d="M2 1.75C2 .784 2.784 0 3.75 0h6.586c.464 0 .909.184 1.237.513l2.914 2.914c.329.328.513.773.513 1.237v9.586A1.75 1.75 0 0 1 13.25 16h-9.5A1.75 1.75 0 0 1 2 14.25Zm1.75-.25a.25.25 0 0 0-.25.25v12.5c0 .138.112.25.25.25h9.5a.25.25 0 0 0 .25-.25V6h-2.75A1.75 1.75 0 0 1 9 4.25V1.5Zm6.75.062V4.25c0 .138.112.25.25.25h2.688l-.011-.013-2.914-2.914-.013-.011Z"/></svg><span class="gh-name">feature/editor/EditorViewModel.kt</span><span class="gh-meta"><span class="s1">14 lines · Kotlin</span><span class="s2"><b>+3</b> · Kotlin</span><span class="s3"><b>+12</b> · Kotlin</span></span></div>
<pre class="ctl-pane p1"><code><span class="ln"><span class="k">class</span> <span class="t">EditorViewModel</span>(</span>
<span class="ln">    <span class="k">private val</span> repo: <span class="t">EditorRepository</span>,</span>
<span class="ln">) : <span class="t">BaseViewModel</span>&lt;<span class="t">EditorState</span>, <span class="t">EditorAction</span>, <span class="t">EditorEvent</span>&gt;(</span>
<span class="ln">    <span class="t">EditorState</span>(),</span>
<span class="ln">) {</span>
<span class="ln"></span>
<span class="ln">    <span class="c">// The default: loads when the screen shows,</span></span>
<span class="ln">    <span class="c">// not again on a rotation, again after 5 s out of sight.</span></span>
<span class="ln">    <span class="k">override suspend fun</span> <span class="f">onStart</span>() = load()</span>
<span class="ln"></span>
<span class="ln">    <span class="k">private suspend fun</span> <span class="f">load</span>() {</span>
<span class="ln">        _state.update { it.copy(title = repo.title()) }</span>
<span class="ln">    }</span>
<span class="ln">}</span></code></pre>
<pre class="ctl-pane p2"><code><span class="ln"><span class="k">class</span> <span class="t">EditorViewModel</span>(</span>
<span class="ln">    <span class="k">private val</span> repo: <span class="t">EditorRepository</span>,</span>
<span class="ln">) : <span class="t">BaseViewModel</span>&lt;<span class="t">EditorState</span>, <span class="t">EditorAction</span>, <span class="t">EditorEvent</span>&gt;(</span>
<span class="ln">    <span class="t">EditorState</span>(),</span>
<span class="ln">) {</span>
<span class="ln"></span>
<span class="ln add" style="--k:0">    <span class="c">// One switch: load once, never again.</span></span>
<span class="ln add" style="--k:1">    <span class="k">override val</span> viewModelConfig <span class="k">get</span>() =</span>
<span class="ln add" style="--k:2">        <span class="k">super</span>.viewModelConfig.copy(sharing = <span class="t">StateSharing</span>.<span class="n">ONCE</span>)</span>
<span class="ln"></span>
<span class="ln">    <span class="k">override suspend fun</span> <span class="f">onStart</span>() = load()</span>
<span class="ln"></span>
<span class="ln">    <span class="k">private suspend fun</span> <span class="f">load</span>() {</span>
<span class="ln">        _state.update { it.copy(title = repo.title()) }</span>
<span class="ln">    }</span>
<span class="ln">}</span></code></pre>
<pre class="ctl-pane p3"><code><span class="ln"><span class="k">class</span> <span class="t">EditorViewModel</span>(</span>
<span class="ln">    <span class="k">private val</span> repo: <span class="t">EditorRepository</span>,</span>
<span class="ln add" style="--k:0">    <span class="k">private val</span> settings: <span class="t">Settings</span>,</span>
<span class="ln">) : <span class="t">BaseViewModel</span>&lt;<span class="t">EditorState</span>, <span class="t">EditorAction</span>, <span class="t">EditorEvent</span>&gt;(</span>
<span class="ln">    <span class="t">EditorState</span>(),</span>
<span class="ln">) {</span>
<span class="ln"></span>
<span class="ln add" style="--k:1">    <span class="c">// Your own chain: mix the font size into the state.</span></span>
<span class="ln add" style="--k:2">    <span class="k">override val</span> state: <span class="t">StateFlow</span>&lt;<span class="t">EditorState</span>&gt; =</span>
<span class="ln add" style="--k:3">        combine(_state, settings.fontSize) { s, size -&gt;</span>
<span class="ln add" style="--k:4">            s.copy(fontSize = size)</span>
<span class="ln add" style="--k:5">        }</span>
<span class="ln add" style="--k:6">            .onStart { load() }</span>
<span class="ln add" style="--k:7">            .stateIn(</span>
<span class="ln add" style="--k:8">                viewModelScope,</span>
<span class="ln add" style="--k:9">                <span class="t">SharingStarted</span>.<span class="f">WhileSubscribed</span>(<span class="n">5_000</span>),</span>
<span class="ln add" style="--k:10">                _state.value,</span>
<span class="ln add" style="--k:11">            )</span>
<span class="ln"></span>
<span class="ln">    <span class="k">private suspend fun</span> <span class="f">load</span>() {</span>
<span class="ln">        _state.update { it.copy(title = repo.title()) }</span>
<span class="ln">    }</span>
<span class="ln">}</span></code></pre>
<div class="ctl-foot">
<span class="ctl-say s1">Loads when the screen shows, not again on a rotation, again after 5 s out of sight.</span>
<span class="ctl-say s2">Same screen, one switch: it loads once and never again. Every ViewModel spells it the same way.</span>
<span class="ctl-say s3">Your own chain: mix in another flow. The rest of the setup stays artisan's.</span>
<span class="ctl-meter" aria-hidden="true"><em></em></span>
<span class="ctl-you"><span class="s1">you write: <strong>nothing</strong></span><span class="s2">you write: <strong>one switch</strong></span><span class="s3">you write: <strong>the part you replace</strong></span></span>
</div>
</div>
</div>

## The idea

You decide only what is unusual. Everything else has a default that works.

<div class="why-row two decide">
<div class="why no">
<p class="why-title">✕ Configuration: you type it all</p>
<div class="cfg-lines">
<span class="cfg" style="--k:0">screen.activity = "EditorActivity"</span>
<span class="cfg" style="--k:1">screen.viewModel = "EditorViewModel"</span>
<span class="cfg" style="--k:2">screen.layout = "activity_editor.xml"</span>
<span class="cfg" style="--k:3">strings.prefix = "editor_"</span>
<span class="cfg" style="--k:4">events.prefix = "editor_"</span>
<span class="cfg" style="--k:5">routes.key = "EDITOR"</span>
</div>
<p class="cap">in every app, for every screen, and one typo breaks it</p>
</div>
<div class="why yes">
<p class="why-title">✓ Convention: the name decides</p>
<code class="decide-cmd">artisan make:screen <mark>editor</mark></code>
<p class="cap decide-arrow">↓ writes, in the one expected place and shape</p>
<span class="derive"><i style="--k:0">EditorActivity</i><i style="--k:1">EditorViewModel</i><i style="--k:2">activity_editor.xml</i><i style="--k:3">editor_title</i><i style="--k:4">editor_save_click</i><i style="--k:5">Routes.EDITOR</i></span>
<p class="cap">one word in, nothing to look up</p>
</div>
</div>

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
   one line of `screenConfig`, its ViewModel with one line of `viewModelConfig`.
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
- **A first-party module.** Laravel grew an ecosystem of first-party packages, each doing a big job well. We want the
  same care for Android, without a library to depend on: a command that generates one module into the app. We welcome
  modules with an **intuitive API** (one short call in the app, readable without the docs) and **good docs** (a
  wiring-guide page). Make it in artisan's style: defaults that work, files marked `artisan:managed`, a test. Then send
  a pull request.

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
- Batteries included: the common setups are one command each, and [a driver can be swapped](#/architecture/drivers).
- Learn from great work in any stack, then build it your platform's way.
- Learned from DHH and Taylor Otwell; built for Android developers.
- Ideas and pull requests are welcome: a command, or a first-party module (generated code, never a library) with an
  intuitive API and good docs.
