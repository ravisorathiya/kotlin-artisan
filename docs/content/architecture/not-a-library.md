# Not Another Library

::: tip A library hugs you, then it squeezes. artisan hands you the keys.
Android moves fast, and your code has to move with it, today.
A library makes you wait for its author. artisan writes the code into your app, by a strict convention, and then it's
yours to change. Strict where it helps, flexible where you need it.
:::

> **A library is a leash with a version number.** artisan is a head start.
>
> **A library says "wait for the next release".** artisan says "open the file".
>
> **With a library you rent the code.** With artisan you own the house.
>
> **Strict on the shape, free on the inside.**

## Side by side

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
| Copies | A component | A whole feature: module, wiring, routes, events, docs page |
| Command | `npx shadcn add button` | `artisan make:ads` |
| You own the code | Yes | Yes |
| Runtime dependency | None | None |
:::

## Making your own SDK looks cool

Every developer has the idea once: "I use this in three apps, I'll make it an SDK." It feels like a big step. It has a
name, a version and a logo. Then ask the honest question: **what does the app get that a folder of code wouldn't give
it?** Very often, nothing. What you get is a second product to look after: releases, versions, docs, bug reports, and
breaking changes in every app that uses it.

The code was never the hard part. Doing it the same way in every app was. That needs a convention, not an SDK.

## What happens when Android changes

And it does, every year. Android 14 asked for a type on every foreground service. Android 15 draws apps edge to edge
once they target it. Google Play raises the target SDK it accepts each year. Your deadline doesn't wait for anyone.

**With a library in the way:**

```flow
"Android changes" --> "you open an issue" --> "you wait for the author" --> "a new version, with other breaking changes" --> "you migrate" --> "you ship"
```

**With code you own:**

```flow
"Android changes" --> "you or your agent edit the file, or artisan updates it" --> "you ship"
```

## And if nobody maintains it?

This is how most small libraries end. Not with a goodbye, just with silence: the author changed jobs, lost interest, or
built the next one. Your app is still inside it.

| Then this happens | You're left with | With code you own |
|---|---|---|
| A new Android version breaks it | Fork it, and learn someone else's code under a deadline | A normal bug in a normal file |
| It blocks your upgrade of Kotlin, AGP or the target SDK | Staying behind, with every other library | Change the lines that don't compile |
| A security hole is found | Nobody to send the fix | You fix it and ship |
| Its repository goes away | A build that can't download it | Nothing to download |

And artisan? One day it could stop too, like any project. That's the point of writing the code into your app: **if
artisan stopped tomorrow, your app would still build, and you could still change every line it wrote.** You would lose
the next update, not your app.

## Even a maintained one makes you hack

Say the author is great and answers in an hour. You still work around the library, because it was built for every app,
and yours is one of them. Take something as small as a text on its screen:

::: steps

### You want "Save photo", the library says "Save"

There's no option for it. So you read its source to find the name of its string, `lib_btn_save`, and declare the same
name in your app. Yours wins when Android merges the two. It works, and nothing in your code says why it's there.

### Now in 12 languages

You override it again in every `values-xx/strings.xml`. The texts you didn't override stay as the library has them, so
a Hindi screen shows two lines in Hindi and one in English. And its own extra languages can end up in your app too.

### Then they rename it

The next version calls it `lib_action_save`. The build is green, no warning. Your override now changes nothing, and
"Save" is back, in production.

:::

Strings are only the first example. The same trick is waiting everywhere else:

| You want | The hack | With code you own |
|---|---|---|
| Another text | Redeclare its string by name, in every language | Edit the string; `artisan check:strings` lists a missing language |
| Another colour or margin | Copy its whole layout under the same file name, and hope the ids stay | Edit the layout |
| Dark mode that matches your app | Override its colours one by one, in `values` and `values-night` | The module uses your [theme](#/basics/theme): one brand colour, both modes |
| Its screen to do one thing differently | Extend its Activity, and override a method that was never meant for it | [one line of `screenConfig`](#/architecture/override), or your own pipe |
| It not to start by itself | Find its `ContentProvider` in the merged manifest and remove it | The start is in `boot/`, in the order you read it |
| Your event names, not its own | Wrap every call, or rename them later in the console | The event is a line in the screen; `artisan check:events` keeps the list true |
| Fewer lines in Logcat | Search for a flag, find there isn't one | `config/logging.kt` |
| Another manifest value | `tools:replace`, `tools:node="remove"` | Edit the manifest |
| A lower `minSdk` than it allows | `tools:overrideLibrary`, and crossed fingers | Your module, your `minSdk` |
| Something private | Reflection, until R8 or an update breaks it | It's your class: call it |

None of this is your app's logic. It's code to fight other code, and every new teammate asks what it's for. If you
need a trick to change a word, the word isn't yours.

## The problem, and what artisan does instead

| The problem with one more library | With artisan |
|---|---|
| **You wait.** A fix comes when the author has time | The file is in your project. Fix it now |
| **It goes out of date.** Android moves on, the last release doesn't | Update artisan and run the generator again, or change the code yourself |
| **It's closed.** You need one thing different, and there's no option for it | Change one switch, override one part, or edit the file |
| **It grows options.** Every app asks for one more, and all of them carry the rest | Your copy has only what your app needs |
| **It brings friends.** Its own dependencies clash with yours, or raise your `compileSdk` | No artisan code to clash with: nothing of artisan's is on your classpath |
| **It breaks many apps at once.** One bad release reaches everyone who updates | A change reaches an app when you run the command, and you read it as a diff |
| **It's hard to debug.** The crash is in a class you can't edit | The stack trace points at a file you can open |
| **It's hard to leave.** Its types are all over your screens | Delete artisan, and the app still builds |
| **Your agent guesses.** It can't see inside, so it invents an API | It reads the code, and the [skill](#/workspace/skills) that explains it |

## Strict and flexible, both

A library gives you one of the two: strict, because you can't change it, or flexible, because it has a hundred options.
A convention gives you both:

- **Strict about the shape.** Every screen is the same five files. Every key has one place. Every app looks like the
  last one, so anyone can work on it.
- **Flexible about the inside.** Three steps, take the one you need: do nothing, change one switch, or write that part
  yourself ([Three steps of control](#/architecture/philosophy)).

The rule says **where** the code goes and what it's called. What it does is up to your app.

## Update without the fear

Owning the code doesn't mean you're on your own:

1. `artisan self:update` brings the new way of doing things.
2. Run the generator again. Files you never touched are refreshed.
3. A file you changed is never overwritten. The new version sits next to it as `.new`: take what you want.

You choose the day, you see every line, and git can undo it.

## When a library is the right call

artisan is strict about this, not blind. Use a library when it does hard work that you shouldn't own:

| Take the library | Own the code |
|---|---|
| Hard to get right: a database engine, HTTP, video, encryption | Easy to read in one sitting: a wrapper, a helper, a base class |
| You can't talk to the service without its SDK: ads, Firebase, payments | Your own style: how a screen loads, how an event is named |
| A team is paid to keep it alive | One person keeps it alive, at night |

That's why the generated modules use Room, Retrofit, Firebase, Google's ad SDK and
[Event Box](https://github.com/JpOriginDev/event-box). artisan's part is the
wiring around them, and the wiring is yours. Think you might change one later? Put it behind an interface:
[Swap a Driver](#/architecture/drivers).

The same question for your own helpers and base classes: [Don't Reinvent Android](#/architecture/dont-reinvent).

## Before you make an SDK, ask

1. Is it more than a few files that anyone could read?
2. Will I still fix it in three years, on the week Android changes?
3. Would a stranger's app be better with my release schedule in it?
4. Does it have to be compiled and closed, or do I only want the same code in every app?

Three times yes, and a real reason to be closed? Make the SDK. Otherwise you want a command.

## "I'll just make a library for it"

Famous last words. We've all said them. Here's how it goes:

| Version | What happens |
|---|---|
| `0.0.1` | "It's only 40 lines!" The README has a logo, six badges and no example. |
| `1.0.0` | It wraps another library, which wraps the Android API you were avoiding. |
| `2.0.0` | Everything is renamed. The migration guide says "it's straightforward". |
| `2.0.1` | Sorry about `2.0.0`. |
| `3.0.0-alpha01` | A full rewrite. It has been alpha for two years. |
| The last commit | "Update README.md". 214 open issues. The author keeps goats now, and is happy. |

Your app still depends on it, of course. It can't leave.

| | Yet another library | artisan |
|---|---|---|
| You find a bug | Open an issue, add a 👍, wait for spring | Open the file, fix it, have lunch |
| You want it different | "PRs welcome" | It's your code, you're welcome |
| The author disappears | So does your weekend | Your app doesn't notice |
| You remove it | Archaeology | The app still builds |

So if you feel a library coming on, sit down, drink some water, and [improve artisan](#/contributing) instead. One
good command helps every app, and nobody has to depend on you. You can keep the goats.

## Have a good idea? Make it a command

A library puts your code between other developers and their app. A command hands it over. If you solved something well,
[send it to artisan](#/contributing): one command, a convention that holds, and every app owns its copy.

## Takeaways

- Most home-made SDKs solve "the same code in every app". A convention does that without a dependency.
- Even a healthy library makes you hack around it. In your own code, a change is just an edit.
- An abandoned library takes your app with it. An abandoned generator leaves you the code.
- When Android changes, code you own changes the same day.
- Strict about the shape, flexible about the inside.
- Take a library for hard work you shouldn't own. Never for forty lines you could.
