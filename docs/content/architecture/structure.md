# The Structure

::: picture
Your bedroom needs the wiring in the cellar. The cellar doesn't need your bedroom. So you can redo the bedroom whenever you
like, and the lights stay on.
:::

An artisan app is built like that house. Your screens are upstairs, and they use what's below them. What's below never knows
who lives upstairs.

## The problem

Most apps start as one big room. The gallery calls the ads, the ads ask which screen is open, and the theme knows about both.
It works, until you change one of them and something breaks on the other side of the app.

What makes that app hard to change isn't its code. It's that **everything knows about everything**.

## The command to remember

You could draw the floors yourself and hope everybody respects them. Or you let one command build the house:

```live
make:app --color purple
```

The floors are there before your first screen is.

## What it adds

Four floors. From the top, the way you'd walk through them:

```story
Your screens | Gallery, editor, settings. What your users see, and what you write. | app/ · feature/
How screens behave | What every screen starts with, and what it can do. | core/platform/
The outside world | Ads, Firebase, the Play Store: one small module each. | core/integration/
Small tools | Clicks, colours, animations, saved settings. | core/foundation/
```

And next to the stairs hangs the fuse box, [`config/`](#/architecture/configuration): the switches, which any floor may read.

## How it connects

There's one rule, and it's the whole architecture: **you may call down, never up.** Watch it in PhotoCraft. The editor opens and
wants an ad, so your screen says one line:

```kotlin title="EditorActivity.kt"
Ads.native(this, AdPlacements.editor, binding.editorAd)
```

Each floor does its part: `ads` loads the ad, `firebase` logs it, `theme` gives it your colours.

Your screen doesn't know which ad SDK is behind that line. And `ads` has no idea there's an editor: it got a place to fill, and
that was enough. That's how the dots connect, always downwards.

## What you win

Now go back to the problem, and change something:

| You change | You touch | What stays as it was |
|---|---|---|
| The editor | Its own files | Everything below |
| The ad SDK | The `ads` module | Every screen |
| The brand colour | One file in `theme` | Every layout |
| The whole app: you start a second one | Your screens | All of `core/` |

The lower the floor, the more people live above it. So take the most care at the bottom.

## Where does mine go?

You're about to write something new. Ask from the top, and stop at the first yes:

1. **Is it about photos**, or whatever this app is for? It's yours: `make:feature` or `make:screen`.
2. **Could any screen want it?** It's a behaviour: [`make:pipe`](#/architecture/pipeline).
3. **Does it talk to somebody else's SDK?** Give it a module of its own in `core/integration/`, and start it from `Bootstrap`.
4. **Would another app want it too?** It's a tool: `core/foundation/`.

By problem, with the code before and after: [Building Blocks](#/architecture/building-blocks).

## To look things up

You don't need these to understand the house. Come back when you're looking for something.

::: details Which module has the function I need?
| Module | Ask it for | Guide |
|---|---|---|
| `bootstrap` | `Bootstrap`: starts the others and connects them | [The Lifecycle](#/architecture/lifecycle) |
| `base` | `BaseActivity`, `BaseViewModel`, `screenViewModel { }`, `ScreenConfig`, `Routes`, `AppLocale` | [Screens](#/basics/screens) |
| `pipeline` | The pipes, and `pipeline.kt`, which says when each one runs | [The Screen Pipeline](#/architecture/pipeline) |
| `firebase` | `firebaseEvent`, `logging`, `Crash`, `RemoteConfig`, `AdsConstant` | [Firebase](#/integrations/firebase) |
| `ads` | `Ads`, `AdPlacements`, the exit sheet, GDPR, More Apps, `AppActions` | [Ads](#/integrations/ads) |
| `playstore` | `InAppUpdate`, `InAppReview` | [Play Store](#/integrations/playstore) |
| `common` | `onClick`, `toast`, `16.dp`, `start<X>()`, `edgeToEdge`, `isOnline`, `themeColor` | [Helpers](#/basics/helpers) |
| `theme` | The `?attr/app*` colours, `app_colors.xml`, `AppTheme` | [Theme](#/basics/theme) |
| `anim` | `fadeIn`, `pulse`, `startWith`, `animateItems`, the guide tour, `RadarLoader` | [Animation](#/basics/animation) |
| `prefs` | `AppPrefs`, `PrefStore` | [Preferences](#/basics/preferences) |
| `network` | `Network.api<T>(baseUrl)`, `safeCall { }`, `ApiResult` (Retrofit, OkHttp, Gson) | [Network](#/basics/network) |
| `:config` | `AppConfig`, `AdsConfig`, `SplashConfig`, ... one object per file | [The Config Folder](#/architecture/configuration) |

A name tells you the rest. `theme` is the Gradle module `:core:foundation:theme`, and its code is in `<app>.theme`. Its `R` and
bindings are in `<app>.core.theme`, which is why `boot/` imports that one as `ThemeR`.
:::

::: details Where is it on disk?
```tree
PhotoCraft/
├── app/src/main/java/<pkg>/
│   ├── App.kt                         One line: Bootstrap.inject(this)
│   ├── boot/                          The start, one file per concern (AppBoot runs them)
│   └── feature/                       Splash, language, main, settings, update
├── config/                            Every switch, one file per concern (app.kt, ads.kt, splash.kt...)
├── core/
│   ├── foundation/                    Common, prefs, anim, theme, network
│   ├── integration/                   Firebase, ads, playstore
│   └── platform/                      Base, pipeline, bootstrap
├── ai/                                The agent workspace (skills, plans, event.md, assets/remote_config.json)
└── settings.gradle.kts                The modules, grouped by layer
```

Each core module has a `README.md` in its folder: the same reference as its page here, next to the code.

A multi-module app (`make:app --multi`) adds `feature/main/` (Main), `domain/` and `data/` next to `core/`, and
`make:feature` adds a folder under `feature/` for each feature.
:::

::: details What may depend on what, exactly?
- **Your screens depend on one core module**, `:core:platform:bootstrap`. It declares the others as `api`, so every import works.
  Never add `project(":core:integration:ads")` to the app or to a feature.
- **Never add an SDK to `:app` directly.** Wrap it in `core/integration/<name>`, and call that.
- **No setup in screens.** Everything starts once, in `boot/` and `Bootstrap`. Screens only call.
:::

## From here

One house, one app. When the app gets several features, each one gets walls of its own:
[Modules and Features](#/architecture/modules). And if you wonder whether all this order pays off,
[Why the Artisan Way](#/guide/artisan-way) follows one app for a year.
