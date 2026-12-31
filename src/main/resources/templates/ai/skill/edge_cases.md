# Skill: Cover the edge cases of what you build

Use it whenever you add or change something a user can touch: a screen, a search, a list, a dialog, a bottom sheet, a permission, an
ad, a notification, anything that needs internet. The workspace has a library of cases real apps got wrong. **Read the ones for your
area before you write the code**, not after a tester finds them. Nobody has to ask you for this.

| Where | What |
|---|---|
| `ai/src/main/java/ai/test/test_cases.md` | The index of the areas, and the rules for a test run on a phone |
| `ai/src/main/java/ai/test/cases/<area>.md` | The common cases, for any app, by area: `search.md`, `offline.md`, `bottom_sheets.md`... |
| `ai/src/main/java/ai/test/cases/apps/<kind>.md` | The cases of one kind of app: `phone_call.md`. Only in an app that is one |
| `ai/src/main/java/ai/test/cases/app.md` | This app's own cases, `APP-001` and up |

## 1. Find the cases

```sh
artisan list:cases                  # the areas, and how many cases each has
artisan list:cases search           # one area, and the cases elsewhere that name it
artisan list:cases "theme change"   # by words
artisan list:cases TC-107           # one case in full
```

Read the file of your area, never the whole library. Most features touch more than one area:

| You build | Read |
|---|---|
| A search | `search.md` |
| A list whose items can be selected | `multi_selection.md` |
| A bottom sheet, a dialog | `bottom_sheets.md`, `exit_dialog.md` |
| A feature that needs internet | `offline.md` |
| A screen that asks for a permission | `permissions.md` |
| An ad, a player, or a screen that opens another app | `remote_config_and_ads.md`, `app_open_ads.md` |
| Anything to tap | `click_feedback.md` |
| Phone calls: a dialer, caller ID, blocker, recorder, after-call screen | `apps/phone_call.md` |

**What kind of app is this?** Find out from the plan, the manifest or the developer, once. artisan has a set for that kind (`artisan make:cases` lists them)
and the project doesn't: add it before you build. Its top lists the common cases that change for this kind, and there the kind wins.

No set for this kind (a photo editor, a player)? When the developer says yes, write `test/cases/apps/<kind>.md` in the same layout, with its own prefix
(`EDIT-001`): what breaks in apps like this one, not what a common case says already. `artisan list:cases` shows it, and artisan never changes it.

## 2. Pick the ones that apply

- A case for something the app doesn't have is not applicable. Don't build a feature to satisfy a case.
- P0 first, then P1. A P2 when it is cheap or the developer asks.
- A case and the developer's request disagree: the request wins. Say so in one line.
- `Covered by`: read the newer case only.

Write the IDs you picked in the plan's **Steps** (`- [ ] TC-107 Back: keyboard, query, screen`), so the next session knows them.

## 3. Cover them

| The case is about | Do this |
|---|---|
| Logic: a query, a selection, a double tap, a late answer, no internet, restore | A unit test ([testing.md](testing.md)) with the ID in its name: `` `TC-112 a late answer never replaces a newer one` `` |
| Android: Back, focus, keyboard, insets, a toast per version | Write the code so it holds, and check it on a phone |
| How it looks: ripple, clipping, colours, right to left | The same, with one screenshot |

Two ways in, one finish. Say which one you take:

- **Test first**, when the rules are known: write the tests for your cases, see them fail, then write the code.
- **Code first**, when you explore, or the code exists: write it, go through the cases, write their tests. What fails is a bug found early.
- A bug fix is always test first.

## 4. A new case

You found a bug, or the developer reported one, and no case covers it: add it to `test/cases/app.md` with the next `APP-` ID, in the same
change as the fix. That is how the app gets harder to break as it grows. Don't add or change a `TC-` or `CALL-` case: they come from artisan.

## Checklist

1. `artisan list:cases <area>`, and read that file.
2. The IDs that apply are in the plan.
3. Each one is a test, or handled in the code.
4. `artisan test <feature>` passes.
5. Report: covered by a test, handled in the code, and what still needs a phone (`VERIFY ON DEVICE`), by ID.

## Gotchas

- Reading the code is not a `PASS` for a case that happens while the app runs. Say "not checked on a phone".
- Don't paste cases into the chat or the plan: the ID and a few words are enough.
- A `TC-` file you edit gets a `.new` next to it on the next artisan update. Your cases belong in `app.md`.

## Connected

| | |
|---|---|
| Start from | `artisan prompt <screen> "..."`: it names the case files that fit |
| Commands | `artisan list:cases`, `artisan make:cases`, `artisan make:feature`, `artisan make:screen` |
| Prove it | `artisan test <feature>` |
| Next to it | [testing.md](testing.md), [feature.md](feature.md), [workflow.md](workflow.md) |
