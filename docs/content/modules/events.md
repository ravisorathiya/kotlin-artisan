# Analytics events

Every `firebaseEvent(...)` call in the app is documented in one file, `event/event.md`, and a sheet for product and QA is generated from it. artisan keeps the three (code, event.md, sheet) in sync.

```text
ai/src/main/java/ai/event/
├── event.md            one table per screen: event, fired from, when
└── event_sheet.xlsx    Event Name, Description (generated, never edited by hand)
```

`artisan make:ai` creates both, with event.md already filled in from the code. See [AI agent workspace](#/workspace/ai).

## Name rules

| Rule | Example |
|---|---|
| snake_case: lowercase letters, digits and `_`, starting with a letter | `splash_on_create`, not `SplashActivity_onCreate` |
| under 30 characters (Firebase allows 40, the house rule is 29) | `perm_contact_deny_2nd` |
| `<screen>_<thing>_<action>` | `home_search_click` |

`check:events` flags a name that breaks a rule and suggests a fixed one:

```text
Event names are snake_case: lowercase letters, digits and _ (got 'SettingsActivity_ThemeClick'). Try: ...
'<name>' is 41 characters; event names must be under 30. Try: <shorter name> (28)
```

Long words get short forms: activity → act, fragment → frag, dialog → dlg, permission → perm, notification → noti, button → btn, settings → setting, language → lang, interstitial → inter, native → nat.

## Add an event

Two lines in the same change: the call in the code, and its row in event.md under the screen's table (create the
table when the screen is new).

```kotlin
firebaseEvent("home_search_click")
```

```markdown
| `home_search_click` | et_search click | Search tapped |
```

| Column | What goes in |
|---|---|
| Event name | the name, checked against the rules by `check:events` |
| Fired from | the method, view or callback that fires it |
| When | when it fires, in plain words (the sheet's Description) |

## Check

```sh
artisan check:events
```

It works both ways:

- events the code fires that event.md doesn't list;
- events event.md lists that the code no longer fires;
- names that break the rules.

## Keep it in sync on every commit

```sh
artisan hooks install
```

The pre-commit hook stops a commit when code and event.md disagree. It also rebuilds `event_sheet.xlsx` and stages it. To rebuild the sheet by hand:

```sh
artisan event:sheet
```

## Watching events

With the [Firebase module](#/modules/firebase):

- **The event box:** `DebugConfig.ENABLE_EVENT_BOX = true` shows a floating bubble with every event. Set it back to `false` before a release.
- **Logcat:** `artisan app:logcat GlobalFirebaseEventNameTag`.

Restyle the bubble in your Application, before `init`:

```kotlin
Analytics
    .setIcon(R.mipmap.ic_launcher)
    .setBubbleBackgroundColor(Color.parseColor("#0D9379"))
    .setBubbleCornerRadiusDp(-1f) // -1 = fully round
    .init(this)
```

Keep Event Box current with `artisan event:box`.
