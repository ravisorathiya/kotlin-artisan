# {{title}}

::: demo
What it does in PhotoCraft, in one sentence. Built in [step N](#/build/screens).
:::

The problem the reader already has, in two or three plain sentences. Then what this module takes off their hands. One
command sets it up:

```sh
artisan make:name
```

Then one line where you need it, and why it's that short:

```kotlin title="feature/editor/.../EditorActivity.kt"
theOneCall()
```

## How it connects

```flow
app/App.kt --init--> Module // what starts it
  EditorActivity --theOneCall--> Module // who uses it
```

## Wire it, step by step

::: steps
### Run it

### Use it in a screen

Before the code: why, and in which file. After it: what to notice, then the question the next step answers.

### Check it on a phone
:::

## What it changed in your project

::: details Every file it changed
| File | What |
|---|---|
| `path/File.kt` | what changed |
:::

## Rules

- What to always do, and why.

## Takeaways

- The one thing to remember.

## Remove it

```sh
artisan purge name
```
