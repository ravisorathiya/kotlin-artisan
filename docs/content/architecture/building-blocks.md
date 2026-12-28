# Building Blocks

Every app grows the same knots: the base class full of `if`s, the switch nobody flipped before the release, the ad code
copied into nine screens. An artisan app has one small block for each of them. A block answers two questions for good:
**where does this code go**, and **how do I see all of it** without opening ten files.

```live
list:pipes
route:list
config:show app
```

## Where does this go?

Find your sentence. The same answer holds for you, your teammate and your agent. The second column is the same idea on
your phone, so you know it already.

| I want to… | On your phone, that's… | It goes in | See them all |
|---|---|---|---|
| Make a screen behave differently | The video that keeps your phone awake | The screen's `screenConfig`: [House Rules](#one-screen-is-different-house-rules) | `artisan list:pipes` |
| Teach every screen a new behaviour | A step in bedtime mode | [a pipe](#the-base-class-that-knows-every-screen-pipes) | `artisan list:pipes` |
| Open a screen from another module | Tapping an @name | [a route](#modules-that-cant-see-each-other-routes) | `artisan route:list` |
| Ask something before a screen opens | The age check before a video | [a guard](#the-same-check-at-every-button-guards) | `artisan route:list` |
| Change how the app is built | Swiping down to the switches | [a config file](#the-switch-nobody-flipped-the-config-folder) | `artisan config:show` |
| Ship a feature before it's finished | The new feature your friend has, and you don't yet | [a flag](#half-a-feature-blocks-the-release-flags) | `artisan app:flag` |
| Start something with the app | What starts when you turn the phone on | [a boot file](#the-200-line-application-boot) | Open `boot/AppBoot.kt` |
| Share one object with many screens | The recipe for the burger you ordered | [a provider](#who-creates-this-providers) | `artisan list:bindings` |
| Be able to change an SDK later | The bank behind your tap to pay | [a driver](#the-sdk-that-got-everywhere-drivers) | `artisan config:show` |
| Know what users do | A hashtag, written the same way every time | [an event](#names-nobody-trusts-events) | `artisan check:events` |
| Change a value without a release | A double-points weekend, with no update | [a remote key](#a-release-to-change-one-number-remote-keys) | `artisan list:keys` |
| Show an ad | The ad spot in a video | [a placement](#the-ad-code-copied-nine-times-placements) | `artisan list:placements` |
| Call a server | The ticks, or the red mark | [`safeCall`](#a-try-catch-around-every-request-safecall) | No list: it's one call in a repository |

Boot files have no command that lists them: `AppBoot.kt` names them all, so that's the one file to open. For everything on one
page, run `artisan app:dashboard` ([See Your Whole App](#/recipes/dashboard)).

## Screens

### The base class that knows every screen: pipes

The player keeps the screen on, the ticket goes bright, and each one adds an `if` to a class that shouldn't know them.

```kotlin title="BaseActivity.kt → pipeline.kt" diff
- if (this is PlayerActivity) window.addFlags(FLAG_KEEP_SCREEN_ON)
- if (this is TicketActivity) window.attributes = window.attributes.apply { screenBrightness = 1f }
+ BrightnessPipe runs onCreate
+ KeepScreenOnPipe runs onCreate
```

One behaviour, one small file, one line that says when it runs. `artisan make:pipe` writes all of it.

```
$ artisan list:pipes
 Pipe              Runs      Setting       Used by
 OrientationPipe   onCreate  orientation   GalleryActivity, PlayerActivity
 KeepScreenOnPipe  onCreate  keepScreenOn  PlayerActivity
 PipPipe           onLeave   pip           PlayerActivity
```

What runs, when, and who asked for it: three questions, no file opened. More: [The Screen Pipeline](#/architecture/pipeline).

### One screen is different: House Rules

A setting for one screen shouldn't touch the others. The screen says it, in its own file:

```kotlin title="PlayerActivity.kt"
override val screenConfig get() = super.screenConfig.copy(keepScreenOn = true)
```

Delete the screen, and its setting goes with it. The "Used by" column above is made of these lines. More:
[House Rules](#/architecture/override).

### Modules that can't see each other: routes

The gallery opens the editor, but a feature module can't import another one's Activity. So it says a name:

```kotlin title="GalleryActivity.kt" diff
- startActivity(Intent(this, EditorActivity::class.java).putExtra("id", photo.id))
+ open(Routes.EDITOR, "id" to photo.id)
```

`navigation/routes.kt` knows who answers to it, and what they need:

```
$ artisan route:list
 Route      Value      Screen            Module           Needs  Only when    Behind
 MAIN       main       MainActivity      :feature:main    -      -            -
 EDITOR     editor     EditorActivity    :feature:editor  "id"   -            -
 FILTERS    filters    FiltersActivity   :feature:editor  -      NEW_FILTERS  -
 EXPORT_HD  export_hd  ExportHdActivity  :feature:export  -      -            PremiumGuard
```

That's the map of the app. More: [Navigation](#/architecture/navigation).

### The same check at every button: guards

Four buttons lead to the HD export. Three check for Premium. A guard is asked once, at the door:

```kotlin title="ExportButton → navigation/routes.kt" diff
- if (Premium.active) openExport() else openPaywall()
+ Routes.EXPORT_HD opens ExportHdActivity::class behind PremiumGuard
```

`artisan make:guard premium --on export_hd` writes the guard and that word. The **Behind** column of `route:list`
shows which doors have one, and which don't. More: [Guards](#/architecture/navigation#guards).

## Switches

### The switch nobody flipped: the config folder

Test ads in production, because the flag was in a file nobody opened that day. Every switch lives in `config/`, one
file per concern, and artisan knows what a release needs:

```
$ artisan config:show app
 config/app.kt  AppConfig
 Switch      Value   Note
 EVENT_BOX   true    release: set false
 LIVE_ADS    false   release: set true
```

More: [The Config Folder](#/architecture/configuration).

### Half a feature blocks the release: flags

The new editor isn't done, and the crash fix has to go out today. Put it behind a flag, and ship both:

```kotlin title="config/features.kt"
val NEW_EDITOR by flag(false)
```

`artisan app:flag` lists every flag with its default and what your phone has. `artisan app:flag new_editor on` turns it on
for you alone, and Remote Config turns it on for everyone when it's ready. More: [Feature Flags](#/architecture/flags).

### A release to change one number: remote keys

An ad shows too often. Without a remote key, that's a new version and days of waiting for users to update.

```kotlin title="AdsConstant.kt" diff
- const val INTER_GAP_SECONDS = 30
+ var interGapSeconds by remoteLong(30L)
```

Now the console decides, and the code has the default. In a debug build, the `RemoteConfigAudit` table in logcat shows
each key: the default, the console's value and the one in use. More: [Remote Config](#/integrations/remote-config).

## Wiring

### The 200-line Application: boot

Every SDK wants a few lines at start, and they all land in one class, in an order nobody dares to touch.

```kotlin title="App.kt" diff
- FirebaseApp.initializeApp(this); setUpTimber(); MobileAds.initialize(this); /* 200 lines more */
+ Bootstrap.inject(this)
```

Each concern has its own small file in `boot/`, and `AppBoot.kt` reads as the list of steps. More:
[The Lifecycle](#/architecture/lifecycle).

### Who creates this? Providers

A repository made in three places is three repositories. The module that owns a class says once how to make it:

```kotlin title="GalleryServiceProvider.kt"
singleton<GalleryRepository> { GalleryRepositoryImpl(app) }
```

Everyone else takes it as a constructor parameter, so a test can hand in a fake. More: [The Container](#/architecture/container).

### The SDK that got everywhere: drivers

The payment SDK is imported in fourteen screens, so nobody can replace it. Put your own words in front of it:

```kotlin title="PaywallViewModel.kt" diff
- class PaywallViewModel(private val billing: BillingClient)
+ class PaywallViewModel(private val payments: Payments)
```

Which one stands behind `Payments` is one line in `config/`, so `config:show` tells you. More: [Swap a Driver](#/architecture/drivers).

## The outside world

### A try/catch around every request: `safeCall`

Every screen handles "no internet" in its own way, and one of them forgot.

```kotlin title="QuotesRepository.kt" diff
- try { api.today() } catch (e: IOException) { null } catch (e: HttpException) { null }
+ safeCall("Quotes.today") { api.today() }
```

It never throws, it tries again when that helps, and the answer says what went wrong. More: [Network](#/basics/network).

### Names nobody trusts: events

`Save_Clicked`, `saveClick` and `btn_save` are the same button in three versions of the app. One rule for names, and one
list that has to match the code:

```sh
artisan check:events     # in the code but not in event.md, in event.md but not in the code, names that break the rule
```

With the git hook on, a commit stops when they disagree. More: [Events](#/integrations/events).

### The ad code copied nine times: placements

Load, shimmer, fallback, events, clean up: forty lines per screen, each copy a little different.

```kotlin title="EditorActivity.kt" diff
- NativeAdLoader.load(request, object : NativeAdLoaderCallback { /* forty lines */ })
+ Ads.native(this, AdPlacements.editor, binding.flNative)
```

`AdPlacements.kt` has one line per place in the app. It *is* the list. More: [Ads](#/integrations/ads).

## None of these fit?

Ask what the code is about, not where you happen to be typing:

- **It's about one screen.** It stays in that screen, in [its ViewModel](#/basics/screens).
- **It's about many screens.** It's one of the blocks above.
- **It's about no screen at all.** It's a module of its own ([Modules and Features](#/architecture/modules)), or a
  [helper](#/basics/helpers).

And ask artisan first: `artisan find <what you want>` searches the commands in everyday words, and
`artisan about` shows what this app already has. Your agent does the same: it's the first rule of its
[skills](#/workspace/skills).

## Takeaways

- A block is a problem solved once: one place for the code, one line to use it.
- Where the code goes is never a discussion, so a review can be about what it does.
- A list you can print can't go out of date: the commands read the code each time.
