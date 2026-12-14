# 0.25.10: a ViewModel's state, with a default and control

Version: 0.25.10
Workflow: v_0_17
Summary: `BaseViewModel` / `BaseAndroidViewModel` build `state` in the open (`_state.onStart { onStart() }.stateIn(...)`), shaped by a new `ViewModelConfig` (like `ScreenConfig`); `state` is open for a chain of your own; make:feature / make:screen refresh the base module first. Docs: animated architecture diagrams, a rebuilt philosophy page, code blocks with file titles and diffs.
Status: `[x]` (2026-12-14)

## What the user asked (2026-12-14)

- In BaseViewModel the `onStart` part was not explained, and the "while subscribed" chain was hidden (`ScreenStore`).
- "Expose state like the given stateIn": the chain in the open.
- Then "a fixed chain loses control": decided **a sensible default in the base, overridable**, and **something like
  `ScreenConfig` for the ViewModel**.
- make:feature kept the old base in an existing project: the base module must be brought up to date.
- Docs: animation in the architecture pages; the philosophy page more intuitive ("not a library", the shadcn banner, the
  three steps of control as real code, GitHub-style code); code blocks wherever they help understanding.

## Decisions

- `open val state by lazy { ... }` reads `open val viewModelConfig` (a getter, like `screenConfig`). `by lazy`: built on
  first read, after construction, so a subclass's config override is in place; a subclass that overrides `state` never
  builds the default.
- `ViewModelConfig`: `sharing` (`WHILE_VISIBLE` = WhileSubscribed, `ONCE` = Lazily, `EAGER` = Eagerly), `stopTimeoutMs`
  (5 s), `loadOnStart`. `ScreenStore.kt` deleted (0.25.9 projects keep an unused copy; it compiles).
- Generated ViewModels keep `override suspend fun onStart() = load()`; a comment shows the two ways to take control.
- `make:feature` / `make:screen` call `refreshCoreCode(BASE)` first: unedited base files updated, `ViewModelConfig.kt` added,
  an edited one gets a `.new`. Single-module apps (base files in the app module) are not refreshed.
- Docs code fences: `title="path"` (a file header) and `diff` (`+ ` / `- ` lines), opt-in; plain fences unchanged.

## Done

- Templates: `base/BaseViewModel`, `base/BaseAndroidViewModel`, new `base/ViewModelConfig`, `base/files.txt`; feature
  ViewModel stubs; skills `app_map`, `testing`. `Features.kt`: `refreshBase`.
- `BaseViewModelStubTest`.
- Docs: screens (`state`, `ViewModelConfig`, taking control), structure / lifecycle / modules / conventions diagrams,
  philosophy (configuration vs convention, a library vs artisan, the commands, shadcn windows, three steps of control),
  code blocks with titles and diffs (lifecycle, conventions, helpers, update, theme).

## Verify

- `./gradlew test installDist` passes; installed locally.
- Not yet: a real Android build of the generated base (the open `val` + `by lazy` override), a `make:feature` run on a copy
  of a real project; the docs pages in a browser (the Chrome extension wasn't connected).
