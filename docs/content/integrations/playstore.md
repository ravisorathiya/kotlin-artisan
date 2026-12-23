# Play Store

::: demo
PhotoCraft checks for an update from Main (a Restart bar once it's downloaded) and can ask for a review at a happy moment, like after an export.
:::

`:core:integration:playstore` wraps Google Play's in-app update and in-app review, each behind one call. The app
also gets a force-update dialog driven by Remote Config.

## How it connects

```flow
boot/PlayStoreBoot.kt --setPlayStore(PlayStoreBoot.playStore): setTexts(PlayTexts(...))--> Bootstrap.init --> PlayStore.init(app, onExternalFlow = { Ads.noAppOpen() }) // no app-open ad over Play's update and review screens
Main --InAppUpdate.check(this)--> Play --flexible download--> "a Restart bar"
"a happy moment" --InAppReview.request(this)--> "Play's review card" // Play decides if it shows
AdsConstant.updateNow = "yes" --> UpdateDialog --> "the store page" // on every screen
```

It uses the Firebase module for `logging` and `firebaseEvent` only. It reads no Remote Config: the app decides when to
call, and passes values in.

## In-app update

```kotlin
// Main's onCreate: not later, it registers an activity result (make:app's Main does this)
InAppUpdate.check(this)                     // flexible: downloads in the background, then a "Restart" bar
InAppUpdate.check(this, immediate = true)   // immediate: full screen (falls back to flexible)
```

Your own UI for a downloaded update: `InAppUpdate.onDownloaded = { activity, complete -> ... }`.

## In-app review

```kotlin
InAppReview.request(this)                   // after a happy moment: an export done, a level complete
InAppReview.request(this) { next() }        // onDone runs whether the card showed or not
```

Never call it from a button: Play limits the card and may show nothing. Settings' "Rate us" opens the store page
instead (`AppActions.rateApp`).

| Setting | Default | How |
|---|---|---|
| app starts before the first ask | 3 | `InAppReview.minLaunches = 5` |
| days between asks | 30 | `InAppReview.gapDays = 60` |

## The force-update dialog

`feature/update/UpdateDialog.kt` is in the app (make:app writes it). It shows when the Remote Config key `updateNow`
is `yes`, and it can't be closed: no back, no tap outside. Update Now opens the store page.

- `boot/UpdateBoot.kt` shows it on every screen as it comes to the front, and on the current screen when a Remote Config change
  turns it on while the app is open.
- The splash stays behind it, and no splash ad shows.
- Its events: `update_dlg_show`, `update_dlg_now_click`.

Turn it on in the Firebase console for a version you must retire, then off again once users have updated.

## Texts

The module has no strings: the app passes its own ids, so its `values-xx` folders translate them. `PlayStore.init`
throws when `setTexts` wasn't called.

```kotlin
.setPlayStore {
    setTexts(PlayTexts(updateDownloaded = R.string.play_update_downloaded, restart = R.string.play_update_restart))
}
```

## Events

`update_available` (type), `update_accepted`, `update_declined`, `update_failed`, `update_downloaded`,
`update_installed`, `review_request`, `review_skip` (reason), `review_done`, `review_fail`.

## Test it

Neither shows on a debug or sideloaded build: the app must come from Play.

- **Update:** upload two versionCodes to internal app sharing, install the lower one from its link, open the
  higher one's link once, then launch the app.
- **Review:** install from the internal test track. `InAppReview.request(this, force = true)` skips the launch and gap checks.
- **The dialog:** set `updateNow` to `yes` in the console (or as the default in `AdsConstant`) and open the app.
