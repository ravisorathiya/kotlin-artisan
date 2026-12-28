# Play Store

::: demo
PhotoCraft checks for an update from Main (a Restart bar once it's downloaded) and can ask for a review at a happy moment, like after an export.
:::

You fixed the crash last week, and people still report it, because they never updated. The app can offer the update itself. It
can also ask for a review, at the moment a user is happy instead of when they're annoyed.

`:core:integration:playstore` puts both behind one call each. For a version that really has to go, the app also gets a
force-update dialog, switched on from [Remote Config](#/integrations/remote-config).

## How it connects

```story in order
The user reaches Main | The app asks Play if there's something newer. | InAppUpdate.check(this)
It downloads while they work | Then a bar offers a restart. | flexible update
A happy moment | You ask for a review. Play decides whether the card shows. | InAppReview.request(this)
An old version has to go | One key in the console, and a dialog on every screen leads to the store. | updateNow = "yes"
```

The module only logs and fires events. It decides nothing by itself: the app says when to call, and passes the values in.

## In-app update

One call checks Play. If there's something newer, it downloads while the user works, and then a bar offers a restart:

```kotlin title="feature/main/MainActivity.kt"
InAppUpdate.check(this)
```

Call it in `onCreate`, not later, because it registers an activity result. In a `make:app` project, Main does this already.

If the update can't wait, ask for the full-screen version. It falls back to the first kind when Play doesn't allow it:

```kotlin
InAppUpdate.check(this, immediate = true)
```

To show your own message instead of the bar, use `InAppUpdate.onDownloaded = { activity, complete -> ... }`.

## In-app review

Ask at a happy moment, like a finished export, and log it as an [event](#/integrations/events) to learn when that is.

```kotlin
InAppReview.request(this)
InAppReview.request(this) { next() }
```

The second one runs `next()` whether the card showed or not. You can't know which it was, because Play limits the card and may
show nothing. That's also why you never call it from a button: it would look broken. Settings' "Rate us" opens the store page
instead (`AppActions.rateApp`).

Play has its limits, and the module adds two of its own, so nobody is asked on the first day:

| Setting | Default | How |
|---|---|---|
| App starts before the first ask | 3 | `InAppReview.minLaunches = 5` |
| Days between asks | 30 | `InAppReview.gapDays = 60` |

## The force-update dialog

Some versions have to go: the API they talk to is gone. A bar people can ignore isn't enough then. `feature/update/UpdateDialog.kt` is in the app (make:app writes it). It shows when the Remote Config key `updateNow`
is `yes`, and it can't be closed: no back, no tap outside. Update Now opens the store page.

- `boot/UpdateBoot.kt` shows it on every screen as it comes to the front, and on the current screen when a Remote Config change
  turns it on while the app is open.
- The splash stays behind it, and no splash ad shows.
- Its events: `update_dlg_show`, `update_dlg_now_click`.

Turn it on in the Firebase console for a version you must retire, then off again once users have updated.

## Texts

The module has no strings of its own, so your translations cover it. The app passes its ids in, and `PlayStore.init` throws if
you forget:

```kotlin
.setPlayStore {
    setTexts(PlayTexts(updateDownloaded = R.string.play_update_downloaded, restart = R.string.play_update_restart))
}
```

## Events

`update_available` (type), `update_accepted`, `update_declined`, `update_failed`, `update_downloaded`,
`update_installed`, `review_request`, `review_skip` (reason), `review_done`, `review_fail`.

## Test it

You'll try it, and nothing will happen. That's normal. Neither shows on a debug or sideloaded build: the app must come from Play, so [ship a release](#/recipes/release) to a test track first.

- **Update:** upload two versionCodes to internal app sharing, install the lower one from its link, open the
  higher one's link once, then launch the app.
- **Review:** install from the internal test track. `InAppReview.request(this, force = true)` skips the launch and gap checks.
- **The dialog:** set `updateNow` to `yes` in the console (or as the default in `AdsConstant`) and open the app.

## From here

Bootstrap starts this module and keeps app-open ads away from Play's own screens: see [the
lifecycle](#/architecture/lifecycle). The bundle you upload comes from [`make:aab`](#/commands/tools#make-aab).
