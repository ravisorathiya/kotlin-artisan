# QA on a Phone

::: demo
Check PhotoCraft's editor in German, in dark mode and at a large font, then screenshot what's wrong for the bug report.
:::

On your desk, the screen looks right: light, English, a normal font, a phone held upright. Your users have none of those things
in common. A test pass goes through [dark mode](#/basics/theme), large fonts, rotation, [languages](#/basics/languages) and
permissions, and usually that means digging through Settings for each one.

Here, each of them is one command, and so is the screenshot for the bug report. Go from top to bottom:

::: steps
### Fresh start

Your own phone remembers everything: the language you picked, the permissions you gave. A new user has none of that, so start
where they do:

```sh
artisan app:clear              # wipe the app's data (asks first), then launch it fresh
artisan app:reset-perms        # revoke every permission: the first-run flow again
```

### Run through the display settings

Now make it hard for the layouts. Leave one setting on while you add the next, since a large font in German is where they break:

```sh
artisan app:dark on            # dark theme      (app:light to go back)
artisan app:font 1.3           # larger font     (app:font reset)
artisan app:rotate land        # lock landscape  (app:rotate auto)
artisan app:lang de            # this app in German (app:lang reset)
```

### Capture what you see

Something looks wrong? Capture it before you change anything. A screenshot shows a layout, a recording shows how you got there:

```sh
artisan app:shot settings_dark     # screenshot -> notes assets
artisan app:record crash_repro 30  # 30 s recording -> notes assets (Enter stops early)
```

### Log the bug

A screenshot nobody can find is no use, so tie it to a bug:

```sh
artisan make:bug --shot
```

It asks for the screen, the area and the problem, then adds a line to the latest phase's `## Bugs` with a fresh screenshot attached. Your [notes](#/workspace/notes) or the [`:ai` workspace](#/workspace/ai) now hold the bug and its picture.

### Follow a crash

If the app closed on you, the reason is in logcat, or already in Crashlytics. The breadcrumbs you see come from [`logging(...)`](#/integrations/firebase#logging):

```sh
artisan app:logcat              # pick "crashes only"
artisan open:firebase crash     # Crashlytics for this project
```

### Deep links and typing

A link from a push or a website opens a screen without the ones before it, which is easy to forget. Open one yourself:

```sh
artisan app:open photocraft://photo/42     # open a deep link in the app
artisan app:text "test@example.com"     # type into the focused field
```

### Store screenshots

Everything looks right, so it's a good moment for the store pictures. Demo mode hides your 14% battery:

```sh
artisan app:demo on             # clean status bar: 12:00, full battery and signal
artisan app:shot store_home
artisan app:demo off
```
:::

::: tip Show the phone on your screen
`artisan app:mirror` shows and controls the phone on your computer (scrcpy), which is handy in a call with the team.
:::

## Check it off

While building, you (or your agent) left notes saying "check this on a phone". Here they all are:

```sh
artisan list:verify          # every VERIFY ON DEVICE item, as a checklist
artisan list:verify -md      # the same, as markdown for the PR
```

## From here

Not sure you saw every screen? [The dashboard](#/recipes/dashboard) has them all on a map. Nothing left on the list? Then it's time to
[ship a release](#/recipes/release). Every phone command, with its options:
[Phone](#/commands/phone).
