# Why the Artisan Way

You can build an Android app without any of this. One Activity, some `if`s, the ad call pasted where it's needed. It works, and
on the first day it's faster.

So why does artisan insist on five files per screen, one place for colours and a config you copy? Because an app isn't
written once. It's changed, hundreds of times, by people who forgot how it works. **artisan makes the first day a little slower,
and every change after it smaller.**

Don't take my word for it. Follow PhotoCraft through its first year. You can make most of these changes yourself, in the app from
[the tutorial](#/build/).

## Day one: the bill comes first

You ask for an editor screen with one button:

```sh
artisan make:feature editor
```

And you get a module, a State, an Action, an Event, a ViewModel and an Activity. For one button! Any honest person would say
that's too much.

Today, they're right. Keep the bill in mind while you read on.

## Week three: "Can the purple be blue?"

**The quick way.** `#7E57C2` is in the layouts, in two drawables, and in the code of a dialog. You search, replace, and find the
last one in a screenshot from a user.

**The artisan way.** No layout ever named a colour. It named a role, `?attr/appPrimary`, so the colour has one address:

```xml title="app_colors.xml"
<color name="primary">#1565C0</color>
```

*What you followed:* layouts name a role, never a colour. *What you got:* a rebrand in one file, the ad cards included.
[Theme](#/basics/theme)

## Month two: "The preview must not go dark"

People hold the preview up to show a friend, and the phone falls asleep.

**The quick way.** A window flag in that Activity. Next week somebody wants it in the editor, and copies it. Then somebody
puts it in the base class, with an `if` for the screens that don't want it.

**The artisan way.** The screen says so:

```kotlin title="PreviewActivity.kt"
override val screenConfig
    get() = super.screenConfig.copy(keepScreenOn = true)
```

*What you followed:* a screen says what's different, and nobody else needs to know. *What you got:* one line, and no other screen
could break. [House Rules](#/architecture/override)

## Month four: "Ask before I lose my edits"

Back closes the editor, and the edits are gone. This is new: no setting does it yet.

**The quick way.** A back handler and a dialog, inside `EditorActivity`. The next screen that needs it gets a copy, with its own
small bug.

**The artisan way.** Teach it to every screen at once:

```sh
artisan make:pipe back press --kind one-of --values DEFAULT,CONFIRM_EXIT
```

You write what `CONFIRM_EXIT` does, once. After that, any screen can have it with one word: `copy(backPress = BackPress.CONFIRM_EXIT)`.

*What you followed:* a behaviour gets a name and a file. *What you got:* the second screen that needs it is free.
[The Screen Pipeline](#/architecture/pipeline)

## Month six: "Fewer ads. Today."

The reviews say there are too many full-screen ads. The app is on thousands of phones.

**The quick way.** Find each place that shows one, change it, build, upload, wait for the review, and wait again for people to
update.

**The artisan way.** Every ad goes through `Ads`, and `Ads` reads its limits from Remote Config. Set `interGapSeconds` from `30`
to `90` in the Firebase console, and publish. No build, no upload.

*What you followed:* screens call `Ads.inter(...)`, never the SDK. *What you got:* a fix that skips the store.
[Remote Config](#/integrations/remote-config)

## Month eight: somebody new

A developer joins, and their first bug is in the gallery: a tap opens the wrong photo. They have never seen this code.

**The quick way.** They ask the person who wrote it. That person left, or it was you, eight months ago, which is the same thing.

**The artisan way.** They saw one screen yesterday, so they've seen this one. A tap is always an Action. An Action always
arrives in `onAction()`. They open `GalleryViewModel.kt`, and they're at the bug.

*What you followed:* every screen has the same five files. *What you got:* nobody has to learn your style, and neither does an AI
agent. Here's the bill from day one, paid back. [Screens](#/basics/screens)

## Month ten: Android changes its mind

It does this every year. Android 15 made apps that target it draw behind the status bar, and buttons all over the
world slid under the clock.

**The quick way.** Open every screen, add padding, and test each one.

**The artisan way.** One small file, `InsetsPipe`, does this for every screen. When Android moves again, that's the file that
changes.

*What you followed:* window code lives in a pipe, not in screens. *What you got:* Android's change is one file, not thirty
screens.

## One year: the second app

The boss liked it. "Make another one, for video."

**The quick way.** Copy the project, and spend a week deleting photos from it.

**The artisan way.** `artisan make:app`, and the floor you know is there: theme, ads, events, languages, the pipeline. Copy over the
pipes you wrote, and you start on the video part the same morning.

*What you followed:* core modules never know what the app is about. *What you got:* everything you learned, twice.
[The Structure](#/architecture/structure)

## The year on one page

Look at the right column. It's the reason for every rule:

| The rule that felt strict | What it bought |
|---|---|
| Five files per screen | You know where the bug is before you open the project |
| A colour is a role | A rebrand in one file |
| House rules, and one-line exceptions | A change to one screen can't break another |
| A behaviour is a pipe | The second screen that wants it is free |
| Screens never call an SDK | Ads fixed without a release, an SDK changed in one module |
| Lower modules know nothing above them | Your next app starts with them |

## When it isn't worth it

A weekend prototype, a single screen, an app you'll delete after the demo: write it the quick way, and enjoy it. The
artisan way pays back on the second change, so an app that never gets one never pays back.

And you're never locked in. The rules are strict where every app is the same, and step aside where yours is different: one line
to override, or the file itself, because it's plain Kotlin in your project.
[Three steps of control](#/architecture/philosophy#three-steps-of-control) shows how far each one goes.

## Try it in ten minutes

Reading about it isn't the same as feeling it. In PhotoCraft, or any app from `make:app`:

::: steps
1. **Change one screen.** Add `override val screenConfig get() = super.screenConfig.copy(keepScreenOn = true)` to it.
2. **Ask who does what.** Run `artisan list:pipes`. Your screen is under "Used by", and you never registered it anywhere.
3. **Change every screen.** Put another `primary` in `app_colors.xml`, run `artisan app:install`, and walk through the app.
4. **Take it back.** `git diff` shows two changes. That's the size a change should be. `git checkout .` puts them back, if there's nothing else in there you want to keep.
:::

## From here

Want to see the quick way after it grew up? [Don't Reinvent Android](#/architecture/dont-reinvent) has real code from a real app.

This page is about time: one app, one year. [The Steering Wheel](#/guide/steering-wheel) is about people: several of them, and an
agent, in the same code. Ready to build the app from this story? [Start with step 1](#/guide/first-app).
