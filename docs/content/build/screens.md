# 2. Gallery, editor, preview

PhotoCraft gets its three screens: two feature modules and one extra screen, opened from each other by route. Step 2
of [Build PhotoCraft](#/build/).

::: demo What you'll see
Main → tap **Edit a photo** → the gallery grid → tap a photo → the editor with a brightness slider and Save →
**Export** opens the preview.
:::

```screens
Main:main --`open(Routes.GALLERY)`--> Gallery:grid --`open(Routes.EDITOR)`--> Editor:editor --`start<PreviewActivity>()`--> Preview:photo
```

::: steps
### Add the two features

The gallery reads photos from the phone, so it gets a domain and a data module too (`--layers`). The editor doesn't need them,
and the preview belongs to the editor:

```sh
artisan make:feature gallery --layers    # :feature:gallery:presentation, :domain and :data
artisan make:feature editor              # :feature:editor
artisan make:screen preview --module :feature:editor
```

Each screen comes as five files (Activity, ViewModel, State, Action, Event), a layout, its title in every language
and its events in `event.md`. `make:feature` also adds `Routes.GALLERY` and `Routes.EDITOR`, and says which screen each opens in
`navigation/routes.kt`. Sync Gradle.

### Give the gallery its photos

The interface in the feature's `domain`, the implementation in its `data`, bound once:

```kotlin title="feature/gallery/domain/.../GalleryRepository.kt"
data class Photo(val id: Long, val uri: String)

interface GalleryRepository { suspend fun photos(): List<Photo> }
```

The first says what the gallery needs. The second says who does it, and it's the only place that knows:

```kotlin title="feature/gallery/data/.../GalleryServiceProvider.kt"
singleton<GalleryRepository> { GalleryRepositoryImpl(app) }   // reads MediaStore
```

### The gallery's State, Action and ViewModel

Now the screen's logic. What it shows is the State, what the user can do is the Action, and opening the editor is an Event:

```kotlin title="feature/gallery/presentation/.../GalleryViewModel.kt" {9-11}
data class GalleryState(val photos: List<Photo> = emptyList(), val loading: Boolean = true)
sealed interface GalleryAction { data class Open(val photo: Photo) : GalleryAction }
sealed interface GalleryEvent { data class OpenEditor(val id: Long) : GalleryEvent }

class GalleryViewModel(
    private val handle: SavedStateHandle,
    private val repo: GalleryRepository,
) : BaseViewModel<GalleryState, GalleryAction, GalleryEvent>(GalleryState()) {
    override suspend fun onStart() {
        _state.update { it.copy(photos = repo.photos(), loading = false) }
    }

    override fun onAction(action: GalleryAction) {
        when (action) {
            is GalleryAction.Open -> _event.trySend(GalleryEvent.OpenEditor(action.photo.id))
        }
    }
}
```

Nobody calls `onStart()`: it runs when the screen shows, so the Activity has no load call to forget. The Activity makes the ViewModel with `screenViewModel { handle -> GalleryViewModel(handle, Container.get()) }`, draws `state`
into the grid, and opens the editor on the event: `open(Routes.EDITOR) { putExtra("id", event.id) }`.

### The editor

The editor is the same shape again, which is the point. It starts from the id the gallery sent:

```kotlin title="feature/editor/.../EditorViewModel.kt"
data class EditorState(val photoId: Long = 0, val brightness: Float = 0f, val saving: Boolean = false)
sealed interface EditorAction {
    data class Brightness(val value: Float) : EditorAction
    data object Save : EditorAction
}

class EditorViewModel(private val handle: SavedStateHandle) :
    BaseViewModel<EditorState, EditorAction, EditorEvent>(EditorState(photoId = handle["id"] ?: 0L)) {
    override fun onAction(action: EditorAction) {
        when (action) {
            is EditorAction.Brightness -> _state.update { it.copy(brightness = action.value) }
            EditorAction.Save -> _state.update { it.copy(saving = true) }   // save, then saving = false
        }
    }
}
```

The slider sends `Brightness`, the Save button sends `Save`. Export opens the preview, in the same module, so no
route: `start<PreviewActivity>()`.

### Open the gallery from Main

Everything is there, and there's no way in yet. Main opens the gallery by its route:

```kotlin title="feature/main/.../MainActivity.kt"
binding.mainEdit.onClick { open(Routes.GALLERY) }
```

Run it: `artisan app:install`.
:::

Next: [3. Ads](#/build/ads).

**Go deeper:** [Screens](#/basics/screens) (the base classes, `ScreenConfig`), [Modules and features](#/architecture/modules)
(routes), [The container](#/architecture/container), [Conventions](#/architecture/conventions) (the five files).
