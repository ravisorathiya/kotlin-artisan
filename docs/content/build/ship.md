# 5. Translate, Test, Ship

PhotoCraft in every language, checked on a phone, then signed for the Play Console. Step 5 of
[Build PhotoCraft](#/build/).

::: demo What you'll see
The gallery and editor in German and Arabic, in dark mode, at a large font size. Then a signed
`<You>_PhotoCraft_v_1.0.0_<date>.aab` in the `:ai` workspace's `release/aab/` folder.
:::

```story in order
Every text, in every language | The missing ones are listed. | artisan check:strings
On a real phone | Dark, big fonts, another language. | artisan app:dark on
Two switches | The event box off, live ads on. | config/app.kt
The bundle | Signed, named, ready for the Play Console. | artisan make:aab
```

::: steps
### Translate

The titles artisan wrote are already in every language folder, in English. The texts you typed aren't there at all yet. One
command copies them over, and marks each one that still needs a translation:

```sh
artisan make:lang
```

```xml title="feature/main/src/main/res/values-de/strings.xml"
<string name="main_edit">Edit a photo</string> <!-- artisan: translate -->
```

Translate the line, delete the marker. This one says how many are left, per module and language:

```sh
artisan check:strings
```

### Test on the phone

German words are long, Arabic runs the other way, and some users need a large font. Try them on a real phone:

```sh
artisan app:lang de            # PhotoCraft in German      (app:lang reset)
artisan app:dark on            # dark mode                 (app:light)
artisan app:font 1.3           # a large font              (app:font reset)
artisan app:shot editor_dark   # a screenshot, for the bug report
```

### Flip the two release switches

Until now every ad was a test ad, and the event box was on every screen. Two lines change that:

```kotlin title="config/.../config/app.kt"
const val EVENT_BOX = false   // was true
const val LIVE_ADS = true     // was false
```

Then your AdMob app id in `config/ads.kt` (`APP_ID_LIVE`) and every `live = ""` unit in `AdsConstant`. A release build
warns about any you missed.

### Build the AAB

One last look, then the bundle. `check:health` lists what isn't ready for a release, and
[the dashboard](#/recipes/dashboard) shows how to fix each line:

```sh
artisan check:health
artisan make:aab --release
```

The first release build asks: create a new key, or use one you have. It names the file after you, the app, the
version and the date, and puts a universal APK next to it, so you can install exactly what you upload. Back up the
key: without it, Play takes no more updates. Every question it asks: [Build an APK or AAB](#/recipes/build).
:::

## Check it

Install the universal APK that's next to the bundle, on a phone that never had the debug build. It's the exact app your users
get. There should be no event bubble, and real ads instead of ones labelled "Test Ad". Don't tap those.

::: agent
The same check for the whole app, and the fix for each thing it finds:

```sh
artisan prompt all
```
:::

## What it affects

`LIVE_ADS` and `EVENT_BOX` change every build you make from now on, yours too. Flip them back before you go on working:
clicks on your own live ads can cost you the AdMob account. `artisan config:show app` says how they stand.

## From here

That's PhotoCraft. Every page from here on uses it: open any module, and the examples are the code you just wrote.

The next app won't be a demo, so [Ship a Release](#/recipes/release) goes through every value that has to be right, file by
file. And when the first bug report comes in, [QA on a Phone](#/recipes/qa) helps you see what the user saw.
