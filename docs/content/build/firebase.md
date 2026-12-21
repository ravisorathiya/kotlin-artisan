# 4. Events and Remote Config

PhotoCraft counts the three taps that matter, and the editor's native gets a switch you flip from the Firebase
console. Step 4 of [Build PhotoCraft](#/build/).

::: demo What you'll see
Tap a photo, Save, Export: each tap shows in the event box as it fires. Set `showEditorNativeAd` to `no` in the
console and the editor's native is gone on its next show, with no new build.
:::

```flow
"a tap" --firebaseEvent(...)--> "Firebase and the event box"
event.md --check:events--> "the code" // both ways: nothing missing, nothing extra
"Firebase console" --showEditorNativeAd--> AdsConstant --> AdPlacements.editor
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

```kotlin title="EditorViewModel.kt"
EditorAction.Save -> { firebaseEvent("editor_save_click"); _state.update { it.copy(saving = true) } }
```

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
