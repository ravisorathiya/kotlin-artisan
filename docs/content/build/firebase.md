# 4. Events and Remote Config

PhotoCraft counts the three taps that matter, and the editor's native gets a switch you flip from the Firebase
console. Step 4 of [Build PhotoCraft](#/build/).

::: demo What you'll see
Tap a photo, Save, Export: each tap shows in the event box as it fires. Set `showEditorNativeAd` to `no` in the
console and the editor's native is gone on its next show, with no new build.
:::

```story
Someone taps Save | One line says so. | firebaseEvent("editor_save_click")
You see it | In Firebase, and in the event box on the phone. | the event box
The list stays true | The code and `event.md` are compared, both ways. | artisan check:events
You turn an ad off, from your desk | No new version. | showEditorNativeAd = "no"
```

::: steps
### Log the three taps

One call where the user acts. The name is `<screen>_<thing>_<action>`:

```kotlin title="GalleryViewModel.kt"
is GalleryAction.Open -> {
    firebaseEvent("gallery_photo_click")
    _event.trySend(GalleryEvent.OpenEditor(action.photo.id))
}
```

Save is the same idea in the editor:

```kotlin title="EditorViewModel.kt"
EditorAction.Save -> { firebaseEvent("editor_save_click"); _state.update { it.copy(saving = true) } }
```

Export has no ViewModel work to do, so the Activity logs it where the button is:

```kotlin title="PreviewActivity.kt"
binding.previewExport.onClick { firebaseEvent("preview_export_click"); export() }
```

### Write them down

Each event gets a row in `ai/src/main/java/ai/event/event.md`, under its screen's table:

```markdown title="event.md"
| Event name             | Fired from    | When           |
|------------------------|---------------|----------------|
| `editor_save_click`    | btn_save      | Save tapped    |
```

### Check the two agree

You just wrote every name twice, so a typo is likely. Let artisan compare:

```sh
artisan check:events     # code vs event.md, both ways, and names that break the rules
```

### Switch the native from the console

`showEditorNativeAd` from step 3 is already a Remote Config key: `AdPlacements.editor` reads it each time the ad
shows. Publish the keys once from `ai/src/main/java/ai/assets/remote_config.json` (or add them in the console), then
change the value there.
:::

Next: [5. Translate, test, ship](#/build/ship).

**Go deeper:** [Firebase](#/integrations/firebase) (events, Crashlytics, Remote Config, logging, the event box).
