# 5. Translate, test, ship

PhotoCraft in every language, checked on a phone, then signed for the Play Console. Step 5 of
[Build PhotoCraft](#/build/).

::: demo What you'll see
The gallery and editor in German and Arabic, in dark mode, at a large font size. Then a signed
`<You>_PhotoCraft_v_1.0.0_<date>.aab` in the `:ai` workspace's `release/aab/` folder.
:::

```flow
check:strings --> "app:* on the phone" --> "config: two switches" --> make:aab
```

::: steps
### Translate

The new screens' texts arrived in English in every language folder. List what's left, then translate it there:

```sh
artisan check:strings          # missing translations, per module and language
```

### Test on the phone

```sh
artisan app:lang de            # PhotoCraft in German      (app:lang reset)
artisan app:dark on            # dark mode                 (app:light)
artisan app:font 1.3           # a large font              (app:font reset)
artisan app:shot editor_dark   # a screenshot, for the bug report
```

### Flip the two release switches

```kotlin title="core/foundation/config/.../config/app.kt"
const val EVENT_BOX = false   // was true
const val LIVE_ADS = true     // was false
```

Then your AdMob app id in `config/ads.kt` (`APP_ID_LIVE`) and every `live = ""` unit in `AdsConstant`. A release build
warns about any you missed.

### Build the AAB

```sh
artisan check:events
artisan make:aab --release
```

The first release build asks: create a new key, or use one you have. It names the file after you, the app, the
version and the date, and puts a universal APK next to it, so you can install exactly what you upload. Back up the
key: without it, Play takes no more updates ([make:aab](#/commands/tools)).
:::

That's PhotoCraft. Every page from here on uses it: open any module and the examples are the code you just wrote.

**Go deeper:** [Languages](#/basics/languages), [QA on a phone](#/recipes/qa), [Ship a release](#/recipes/release)
(every value in the config folder, file by file).
