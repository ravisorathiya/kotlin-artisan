# Languages

::: demo
PhotoCraft ships in 12 languages. The gallery and editor titles arrive in English in every folder, and `check:strings` lists them until they're translated. See [step 5](#/build/ship).
:::

::: picture
Every chat you haven't read has a red dot. You always know how much is left, without opening one.
:::

Adding German to an app is an inbox like that. Without dots, nobody knows a month later which texts were translated and which
are still English. `artisan make:lang` copies the strings and puts a dot on every line it copies, so `check:strings` can
always tell you what's left, per module and per language.

A `make:app` project already has 12 languages. This page first shows how the language reaches a screen, then adds
languages to an app that has none. Its `app/src/main/res/values/strings.xml` looks like this:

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

Keep an eye on `api_url`: it isn't text, and it shouldn't be translated. Every output below is real.

## The command to remember

One puts the dots on, one counts what's left, and one shows you the app in the new language:

```live
make:lang hi ar de
check:strings
app:lang hi
```

In that order, every time.

## How it connects

```story in order
The user picks a language | On the first launch, in Settings, or in Android's own settings (13+). | LanguageActivity
It's remembered | One saved value. | AppPrefs.language
Every screen opens in it | Before its first frame: no restart, no flash. | AppLocale.wrap
```

So a new language is three things: its texts (`values-xx/strings.xml`), its `<locale>` in `locales_config.xml`, and its row
in `AppLanguage.all`, which is what the Language screen lists. `make:lang` writes the first two. The row is yours to add.

::: steps
### Add the languages

Run it with no names, and you get 11 at once:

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

Each language got 5 entries, not 6. `api_url` stayed behind, because it's marked `translatable="false"`.

You can also name the languages yourself, or pick one module:

```sh
artisan make:lang de fr pt-BR
artisan make:lang --module :core:ui
```

`pt-BR`, `pt_BR` and `pt-rBR` all mean the same folder, `values-pt-rBR`. To use your own set every time, put it in
`artisan.json`: `"languages": ["de", "fr", "pt-BR"]`.

### See what it wrote

Open `values-de/strings.xml`. Every string is there, in English, and each one says it's waiting:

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

Escapes, placeholders (`%1$d`), plurals and arrays are copied exactly as written. So the app builds and runs in every
language from the first minute. It just speaks English in all of them for now.

It also wrote the file that lets users pick the language in Android's own settings:

```xml
<locale-config xmlns:android="http://schemas.android.com/apk/res/android">
    <locale android:name="en" />
    <locale android:name="ar" />
    <locale android:name="de" />
    <!-- ... one per language -->
</locale-config>
```

```xml
<!-- AndroidManifest.xml -->
<application
    android:localeConfig="@xml/locales_config"
    android:name=".App"
```

If you already have a locale config, it's extended. A module with `generateLocaleConfig = true` is left to the Gradle plugin.

### See what's left to translate

So how do you know when you're done? Ask:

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

Two tables, and they mean different things:

- **Missing**: a key in `values/` that a language doesn't have at all. That's a bug: users see English on a screen
  that's otherwise translated. `artisan make:lang` fills it in.
- **Waiting for translation**: the key is there, still in English, with the `<!-- artisan: translate -->` marker.

To get the exact lines for one language, ask for its keys:

```sh
artisan check:strings de -v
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

::: agent
Eleven languages by hand is a long evening. The prompt has the first lines to translate, and the command that lists the rest:

```sh
artisan prompt languages
```
:::

### Add a string later

Next week you add a button. Its text goes in `values/strings.xml`, as usual:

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

Translating is half of it. Long German words and right-to-left Arabic are what break layouts, so look at those first, with a
large font on top ([QA on a Phone](#/recipes/qa)):

```sh
artisan app:lang de
artisan app:font 1.3
artisan app:shot de_home
artisan app:lang reset
```

`app:lang` changes this app only, not the phone, on Android 13 and up. `app:font` is the phone's setting, so put it back with
`artisan app:font reset`. `app:shot` saves a screenshot into the notes, and `app:lang reset` goes back to the
phone's language. Your users do the same thing in Settings → Apps → PhotoCraft → Language.

### Keep it that way

It's done today. What stops the next string from slipping through? A check that runs when you commit:

```sh
artisan hooks install
```

With the [git hook](#/guide/terminal#git-hooks) on, a commit that adds a string to `values/` but not to a translated
`values-xx/` stops and lists the strings. Run `artisan make:lang` to add them in English, then commit.
:::

## How it works

- It reads `values/strings.xml` as text, so each string, plural and array keeps its exact formatting and escapes.
- A language folder is `values-<code>` (`values-de`, `values-pt-rBR`). The locale config uses the BCP 47 tag
  (`pt-BR`).
- Running it again only adds what a language is missing, so it's safe to run after every change to `values/`.

## What it affects

A text looks like the smallest change there is. It has up to eleven copies:

| You change | It also changes | Look at it with |
|---|---|---|
| A new string in `values/` | Every language misses it, until `make:lang` copies it | `artisan check:strings` |
| The English text of an old string | Nothing else, and that's the catch: the translations still say the old thing, and no check can tell | Your own eyes, in `values-xx/` |
| A string's name | Its translations stay under the old name, and count as extra | `artisan check:strings -v` |
| A new language | Three places: its folder, `locales_config.xml`, and a row in `AppLanguage.all`, which is yours to add | `artisan app:lang de` |
| A long text | The layout, in German or with a large font | `artisan app:font 1.3` |
| `LanguageConfig.SHOW_FIRST_LAUNCH` to `false` | The first start goes from the splash straight to Main, without the language screen and its ad | `artisan app:clear` |

## From here

Every text now exists in every language, and [the hook](#/guide/terminal#git-hooks) keeps it so. When nothing is left to
translate, you're close to [shipping](#/recipes/release).

## Takeaways

- One command: every language, every string, the locale config.
- **Missing** is a bug; **waiting** is English still to translate.
- Translate, then take the dot off: delete the marker.
- New string in `values/` → `artisan make:lang` again.
