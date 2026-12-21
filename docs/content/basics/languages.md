# Languages

::: demo
PhotoCraft ships in 12 languages. The gallery and editor titles arrive in English in every folder, and `check:strings` lists them until they're translated. See [step 5](#/build/ship).
:::

`artisan make:lang` adds languages to an app in one go. Each language gets every string, in English, marked for
translation. The Android 13 locale config is added too, so users can pick the app's language in Settings. Then
`check:strings` tells you, per module and language, what's left.

A make:app project already has 12 languages. This page shows how the language is applied, then adds languages to an
app. The sample is **NotesDemo**, with this `app/src/main/res/values/strings.xml`:

```xml
<resources>
    <string name="app_name">PhotoCraft</string>
    <string name="new_note">New note</string>
    <string name="settings">Settings</string>
    <string name="notes_count">%1$d notes</string>
    <plurals name="notes_left">
        <item quantity="one">%d note left</item>
        <item quantity="other">%d notes left</item>
    </plurals>
    <string name="api_url" translatable="false">https://api.example.com</string>
</resources>
```

Every output below is real.

## How it connects

```flow
LanguageActivity (Done) | AppLocale.adoptSystemPick --> AppPrefs.language // adoptSystemPick: the Android 13+ system pick
AppPrefs.language --> BaseActivity.attachBaseContext --AppLocale.wrap--> "every screen opens in it (no restart, no flash)"
AppLanguage.kt <--> res/xml/locales_config.xml <--> res/values-xx/strings.xml // the list and flags, kept in step
```

A new language needs all three: a row in `AppLanguage.all`, a `<locale>` in `locales_config.xml`, and its
`values-xx/strings.xml`. `make:lang` writes the last two; add the row yourself.


::: steps
### Add the languages

```sh
artisan make:lang
```

```text
== make:lang (11 languages) ==
Module  Lang  Status  Strings added
:app    ar    new     5
:app    bn    new     5
:app    de    new     5
:app    es    new     5
:app    fr    new     5
:app    hi    new     5
:app    ja    new     5
:app    pt    new     5
:app    ru    new     5
:app    ur    new     5
:app    zh    new     5
Locale config: wrote app/src/main/res/xml/locales_config.xml (12 locales); set android:localeConfig in
app/src/main/AndroidManifest.xml. The app's language can be chosen in Android 13+ Settings.
  55 strings copied in English, marked for translation.
Translations still to do: artisan check:strings
  Try one on the phone: artisan app:lang ar
```

Your own set instead of the 11:

```sh
artisan make:lang de fr pt-BR          # pt-BR, pt_BR and pt-rBR all mean values-pt-rBR
artisan make:lang --module :core:ui    # one module (default: every module with values/strings.xml)
```

Or for every run in this project, in `artisan.json`: `"languages": ["de", "fr", "pt-BR"]`.

### See what it wrote

`values-de/strings.xml`: every translatable string, in English, each marked:

```xml
<resources>
    <string name="app_name">PhotoCraft</string> <!-- artisan: translate -->
    <string name="new_note">New note</string> <!-- artisan: translate -->
    <string name="settings">Settings</string> <!-- artisan: translate -->
    <string name="notes_count">%1$d notes</string> <!-- artisan: translate -->
    <plurals name="notes_left"><!-- artisan: translate -->
        <item quantity="one">%d note left</item>
        <item quantity="other">%d notes left</item>
    </plurals>
</resources>
```

- `api_url` isn't there: `translatable="false"` strings stay in `values/` only.
- Escapes, placeholders (`%1$d`), plurals and string arrays are copied exactly as written, so the app builds and
  runs in every language from the first minute, in English.

`res/xml/locales_config.xml`, and one attribute in the manifest:

```xml
<locale-config xmlns:android="http://schemas.android.com/apk/res/android">
    <locale android:name="en" />
    <locale android:name="ar" />
    <locale android:name="de" />
    <!-- ... one per language -->
</locale-config>
```

```xml
<application
    android:localeConfig="@xml/locales_config"
    android:name=".App"
```

An existing locale config is extended. A module with `generateLocaleConfig = true` is left to the Gradle plugin.

### See what's left to translate

```sh
artisan check:strings
```

```text
== Missing translations per module (+n = extra keys not in values/) ==
Module  keys  ar  bn  de  es  fr  hi  ja  pt  ru  ur  zh
:app    5     0   0   0   0   0   0   0   0   0   0   0
  Total missing: 0
== Waiting for translation (copied in English by make:lang) ==
Module  Lang  Keys
:app    ar    5
:app    bn    5
:app    de    5
...
```

Two different things:

- **Missing**: a key in `values/` that a language doesn't have at all. That's a bug: users see English on a screen
  that's otherwise translated. `artisan make:lang` fills it in.
- **Waiting for translation**: the key is there, still in English, with the `<!-- artisan: translate -->` marker.

```sh
artisan check:strings de -v        # the keys for German, one per line
```

### Translate

Translate the text and **delete the marker** on each line you've done:

```xml
<string name="new_note">Neue Notiz</string>
<string name="settings">Einstellungen</string>
<string name="notes_count">%1$d Notizen</string>
```

Keep the placeholders (`%1$d`) and the escapes (`\'`, `\n`). `check:strings` counts only the lines still marked. A
translator or an agent can work file by file: every line to do carries the marker.

### Add a string later

Add it to `values/strings.xml` as usual:

```xml
<string name="delete_note">Delete note</string>
```

Then run `artisan make:lang` again. Every language that's missing it gets it, in English, marked. Nothing else
changes, and the strings you translated stay as they are:

```text
== make:lang (11 languages) ==
Module  Lang  Status  Strings added
:app    ar    filled  1
:app    bn    filled  1
:app    de    filled  1
...
```

### Try it on the phone

```sh
artisan app:lang de              # this app only, in German (Android 13+)
artisan app:font 1.3             # long words and a large font: the layouts that break
artisan app:shot de_home         # a screenshot into the notes
artisan app:lang reset           # back to the phone's language
```

Users choose the language in Settings → Apps → PhotoCraft → Language (Android 13+), thanks to the locale config.

### Keep it that way

```sh
artisan hooks install
```

A commit that adds a string to `values/` but not to a translated `values-xx/` stops, and lists the strings. Run
`artisan make:lang` to add them in English, then commit.
:::

## How it works

- It reads `values/strings.xml` as text, so each string, plural and array keeps its exact formatting and escapes.
- A language folder is `values-<code>` (`values-de`, `values-pt-rBR`). The locale config uses the BCP 47 tag
  (`pt-BR`).
- Running it again only adds what a language is missing, so it's safe to run after every change to `values/`.

## Takeaways

- One command: every language, every string, the locale config.
- **Missing** is a bug; **waiting** is English still to translate.
- Translate, then delete the marker.
- New string in `values/` → `artisan make:lang` again.
