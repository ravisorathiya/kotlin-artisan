# Not another library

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
| A new Android version breaks it | fork it, and learn someone else's code under a deadline | a normal bug in a normal file |
| It blocks your upgrade of Kotlin, AGP or the target SDK | staying behind, with every other library | change the lines that don't compile |
| A security hole is found | nobody to send the fix | you fix it and ship |
| Its repository goes away | a build that can't download it | nothing to download |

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
| Another text | redeclare its string by name, in every language | edit the string; `artisan check:strings` lists a missing language |
| Another colour or margin | copy its whole layout under the same file name, and hope the ids stay | edit the layout |
| Dark mode that matches your app | override its colours one by one, in `values` and `values-night` | the module uses your [theme](#/basics/theme): one brand colour, both modes |
| Its screen to do one thing differently | extend its Activity, and override a method that was never meant for it | [one line of `screenConfig`](#/architecture/override), or your own pipe |
| It not to start by itself | find its `ContentProvider` in the merged manifest and remove it | the start is in `boot/`, in the order you read it |
| Your event names, not its own | wrap every call, or rename them later in the console | the event is a line in the screen; `artisan check:events` keeps the list true |
| Fewer lines in Logcat | search for a flag, find there isn't one | `config/logging.kt` |
| Another manifest value | `tools:replace`, `tools:node="remove"` | edit the manifest |
| A lower `minSdk` than it allows | `tools:overrideLibrary`, and crossed fingers | your module, your `minSdk` |
| Something private | reflection, until R8 or an update breaks it | it's your class: call it |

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

That's why the generated modules use Room, Retrofit, Firebase, Google's ad SDK and the Event Box. artisan's part is the
wiring around them, and the wiring is yours. Think you might change one later? Put it behind an interface:
[Swap a driver](#/architecture/drivers).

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
| You find a bug | open an issue, add a 👍, wait for spring | open the file, fix it, have lunch |
| You want it different | "PRs welcome" | it's your code, you're welcome |
| The author disappears | so does your weekend | your app doesn't notice |
| You remove it | archaeology | the app still builds |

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
