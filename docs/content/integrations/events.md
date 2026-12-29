# Events

::: demo
PhotoCraft logs `gallery_photo_click`, `editor_save_click` and `preview_export_click`. Built in [step 4](#/build/firebase).
:::

::: picture
Three friends post the same trip: *#goa2026*, *#GoaTrip*, *#goa_trip*. Now nobody can find all the photos. One tag, written the same
way, and they're all in one place.
:::

You shipped a button. Does anyone tap it? One tag, where the user acts, answers that:

```kotlin
firebaseEvent("editor_save_click")
firebaseEvent("gallery_photo_click", bundleOf("source" to "grid"))
```

A year later the app has two hundred of those tags. Which button was `editor_save_click` again, and does it still exist? So
every event is written down in one file, and a sheet for product and QA is made from it. artisan keeps the code, the file
and the sheet in sync:

```tree
ai/src/main/java/ai/event/
├── event.md            One table per screen: event, fired from, when
└── event_sheet.xlsx    No., Event Name, Description, one colour per screen (generated, never edited by hand)
```

## The command to remember

Did everybody write the tags the same way? Ask:

```live
check:events
```

An event in the code that isn't in the file shows up here, with its file.

## Name rules

A list of two hundred names is only useful when you can guess a name before you look it up. These rules make that work:

| Rule | Example |
|---|---|
| snake_case: lowercase letters, digits and `_`, starting with a letter | `splash_on_create`, not `SplashActivity_onCreate` |
| Under 30 characters (Firebase allows 40, the house rule is 29) | `perm_contact_deny_2nd` |
| `<screen>_<thing>_<action>` | `editor_save_click` |

Thirty characters go quickly, so long words get short forms: activity → act, fragment → frag, dialog → dlg, permission → perm, notification → noti,
button → btn, settings → setting, language → lang, interstitial → inter, native → nat.

## Add an event

An event is two lines in the same change. The first is the call you saw above. The second is its row in `event.md`, under
the screen's table. A new screen gets a new table:

```markdown
## EditorActivity

| Event name          | Fired from   | When            |
|---------------------|--------------|-----------------|
| `editor_on_create`  | `onCreate()` | Editor opened   |
| `editor_save_click` | btn_save     | Save tapped     |
```

The **When** column becomes the sheet's Description, so write it for product and QA, not for yourself.

## Keep them in sync

Sooner or later somebody adds the call and forgets the row. You don't have to watch for that, because a check does:

```sh
artisan check:events
artisan hooks install
artisan event:sheet
```

`check:events` compares the code with `event.md`, both ways, and finds names that break the rules. With the hook
installed, a commit stops when they disagree, and the sheet is rebuilt for you. `event:sheet` rebuilds it by hand.

::: agent
Many rows are missing? The prompt has the rows written out, and the command that lists the rest:

```sh
artisan prompt events
```
:::

## Watch them

The names agree. But does the event fire when you tap the button? There are two places to look:

- **On the phone, in the event box.** It's a floating bubble with every event, on while `AppConfig.EVENT_BOX = true`. Shake
  the phone to bring it back, and set it to `false` before a release. It's
  [Event Box](https://github.com/JpOriginDev/event-box), by Jaydeep Patel.
- **On your computer, in logcat:** `artisan app:logcat GlobalFirebaseEventNameTag`.

Events work from any thread. Debug builds warn in logcat when a name breaks the rules.

## What the event box shows (bypass)

A tester looking for one tap doesn't want to scroll past every `_on_resume`. So the box leaves the lifecycle events out, and you
decide what else to hide:

::: details What it shows
Edit `config/events.kt`. Left-out events still go to Firebase and logcat.

| Setting | Default | Effect |
|---|---|---|
| `EventsConfig.BOX_BYPASS` | `true` | `false` shows every event |
| `BYPASS_SUFFIXES` | Lifecycle: `_on_create`, `_on_resume`, `_on_pause`, `_on_destroy`, `_on_backpress`, ... | Name endings left out |
| `BYPASS_PREFIXES` | None | Name starts left out, e.g. `appopen_` |
| `BYPASS_NAMES` | None | Exact names left out |
| `ALWAYS_SHOW` | None | Exact names always shown, even when a rule above leaves them out |
:::

## From here

An event tells you what happened. To change what happens next without a release, use
[Remote Config](#/integrations/remote-config). To see events arrive on a real phone, follow [QA on a Phone](#/recipes/qa).
