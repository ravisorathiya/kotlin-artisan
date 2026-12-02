# Track a new screen

You add a Settings screen and product wants to know who opens it and what they tap. This recipe logs its events and keeps the event docs and the sheet in sync.

::: steps
### Write the rows first

In `ai/src/main/java/ai/event/event.md`, add the screen's table (copy one from another screen):

```markdown
## SettingsActivity

`app/src/main/java/com/demo/settings/SettingsActivity.kt`

| Event name             | Fired from     | When             |
|------------------------|----------------|------------------|
| `settings_on_create`   | `onCreate()`   | Settings opened  |
| `settings_theme_click` | rv_theme click | Theme row tapped |
```

The **When** column becomes the sheet's Description, so write it for product and QA.

::: tip Name rules, checked for you
snake_case, under 30 characters, `<screen>_<thing>_<action>`. `check:events` flags a name like `SettingsActivity_ThemeClick` and prints a fixed name to use instead.
:::

### Fire them in the code

```kotlin
class SettingsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        firebaseEvent("settings_on_create")
        binding.rvTheme.setOnClickListener { firebaseEvent("settings_theme_click") }
    }
}
```

### Compare code and docs

```sh
artisan check:events
```

It checks both ways: events in the code that aren't in event.md, and documented events the code no longer fires. It also flags names that break the rules.

### Let the hook keep it that way

```sh
artisan hooks install
```

From now on a commit stops when they disagree. The hook rebuilds the sheet and stages it, so `event_sheet.xlsx` always matches event.md.
:::

## Share the sheet

`ai/src/main/java/ai/event/event_sheet.xlsx` has two columns, Event Name and Description, one row per event. It's for product and QA. Rebuild it by hand with `artisan event:sheet`.
