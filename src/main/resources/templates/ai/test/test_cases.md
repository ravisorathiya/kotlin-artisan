# Common Android App Test Cases: 207

**207 test cases** in 15 areas, TC-000 to TC-206, one file per area. They are the edge cases this app should get right.
**These are the common ones, for any app.** What only one kind of app gets wrong (phone calls) is in `cases/apps/`.
Building or changing something? Open its area **before** you write the code, and again when it is done.

| Area | Cases | File |
|---|---|---|
| Language - First Launch and Settings | 16 | [cases/language.md](cases/language.md) |
| Permissions | 7 | [cases/permissions.md](cases/permissions.md) |
| Home and Common App Behavior | 20 | [cases/home.md](cases/home.md) |
| Settings - Rate, Privacy, Share, Feedback, Version | 6 | [cases/settings.md](cases/settings.md) |
| Firebase Remote Config, Notifications, and Ads | 12 | [cases/remote_config_and_ads.md](cases/remote_config_and_ads.md) |
| Click Animation and Long-Press Labels | 15 | [cases/click_feedback.md](cases/click_feedback.md) |
| App-Open Ad Suppression | 6 | [cases/app_open_ads.md](cases/app_open_ads.md) |
| Offline | 16 | [cases/offline.md](cases/offline.md) |
| Quick Action Notification | 8 | [cases/notification.md](cases/notification.md) |
| Splash Screen | 6 | [cases/splash.md](cases/splash.md) |
| Exit Dialog | 17 | [cases/exit_dialog.md](cases/exit_dialog.md) |
| Bottom Sheet Dialogs | 20 | [cases/bottom_sheets.md](cases/bottom_sheets.md) |
| Feedback | 20 | [cases/feedback.md](cases/feedback.md) |
| Search Screen | 20 | [cases/search.md](cases/search.md) |
| Item Multi Selection | 18 | [cases/multi_selection.md](cases/multi_selection.md) |
| This app's own cases | | [cases/app.md](cases/app.md) |

## Three groups

| Group | Where | IDs |
|---|---|---|
| Every app: search, selection, offline, ads... | `cases/<area>.md` | `TC-` |
| One kind of app: phone calls... | `cases/apps/<kind>.md`, only when this app is one. `artisan make:cases <kind>` adds it | `CALL-`, one prefix per kind |
| Only this app | `cases/app.md` | `APP-` |

- A kind's file starts with the common cases that change for it. Where the two disagree, the kind wins.

- Read the file of the area you work on, not all of them. `artisan list:cases <words>` finds it.
- A case for something the app doesn't have is `NOT_APPLICABLE`.
- IDs are unique and never renumbered. A `TC-` case comes from artisan: don't add or change one here.
- A bug that no case covers becomes a case of this app: `APP-001`, `APP-002`... in [cases/app.md](cases/app.md). artisan never overwrites that file.

---

## Test execution status values

- `PASS` — executed and supported by sufficient evidence.
- `FAIL` — executed and actual behavior differs from expected behavior.
- `BLOCKED` — execution could not proceed because a dependency or environment was unavailable.
- `NOT_APPLICABLE` — the feature does not exist in the application.
- `NOT_RUN` — not yet executed.

Never mark a test as PASS based only on source-code inspection when runtime behavior is required.

---

## Test run rules

These rules apply to every test case. If an older `Evidence` line asks for more than these rules allow, follow these rules.

### Evidence

1. **Never make a screen recording or video.**
2. Decide `PASS` or `FAIL` using source code and logs. Logs include Logcat, activity/window state, UI hierarchy, saved app data, and test results.
3. Take a screenshot only when the result must be checked visually, such as color, clipping, or alignment, or when it helps explain a failure. One screenshot may cover several test cases.
4. Source code alone is enough for `Static` cases. For behavior that happens while the app runs, also use a log or app state from a real run.
5. If source code, logs, and screenshots cannot prove the result, use `BLOCKED` or `NOT_RUN`. Never guess a `PASS`.
6. To check a ripple, press and hold the control and take one screenshot while it is pressed.
7. Record how each result was verified: `STATICALLY_VERIFIED`, `LOG_VERIFIED`, `RUNTIME_VERIFIED`, or `MANUALLY_VERIFIED`.

### Save time and tokens

1. Check which features exist in the source code first. Mark missing features `NOT_APPLICABLE` together, without opening the app.
2. Read only the file of the area being tested, not all of them.
3. If a case has a `Covered by` note, run only the newer case and use its result for both. Run the older case separately only if it checks something extra.
4. Filter logs by app process and tag, and keep only the lines that prove the result. Do not paste complete logs, UI hierarchies, or source files.
5. Check several cases from the same screen state, log, or screenshot.
6. Check theme, language, RTL, and font size in one pass across all screens, not separately for each case.
7. For repeated setups, such as many languages, check the source code for all of them and run one normal and one boundary example. List what was not run. Test more only if one fails.
8. Report one line per case: `ID | Result | Verified by | Short evidence`. Add details only for `FAIL` and `BLOCKED`.
9. Do not repeat a passed case unless related code has changed.

### Launch the app as few times as possible

Run the sessions in this order. Complete as many cases as possible in Session 1 without closing the app. Start the app again only when a case needs a new process, cleared data, or another device.

If one case needs more than one session, note the partial result and finish it in the later session. Do not restart the app only for that case. Cases that need process death share one restart in Session 2.

| Session | App start | Test cases |
|---|---|---|
| 0. Source code | No launch | TC-047, TC-050, TC-053, and source checks for all other cases |
| 1. First launch, online | One fresh install; keep the app open | See the order below |
| 2. Returning launch, online | App is already closed by the last step of Session 1; revoke the needed permission before launch for TC-203 | TC-077, TC-079, TC-080, TC-138, TC-189, TC-203 |
| 3. Returning launch, offline | One force-stop and offline launch, plus the timed launches for TC-067 | TC-039, TC-040, TC-065 to TC-068, TC-078, TC-141, TC-159, TC-167 |
| 4. First launch, offline | Clear app data once | TC-002, TC-012, TC-160, TC-168 |
| 5. Other devices or Android versions | One launch per device | TC-018, TC-030, TC-073 to TC-075, TC-081, TC-153, TC-206 |

**Session 1 order**

| Step | Area | Test cases |
|---|---|---|
| 1 | Splash, language, and permissions | TC-000, TC-001, TC-003, TC-004, TC-008 to TC-011, TC-016, TC-017, TC-019 to TC-021, TC-076, TC-204, TC-205 |
| 2 | Home, clicks, and labels | TC-022, TC-023, TC-025 to TC-029, TC-038, TC-058, TC-190 to TC-202 |
| 3 | Search | TC-024, TC-031 to TC-035, TC-106 to TC-125 |
| 4 | Item multi selection | TC-036, TC-037, TC-171 to TC-188 |
| 5 | Bottom sheets | TC-088 to TC-096, TC-148 to TC-152, TC-154 to TC-158 |
| 6 | Feedback | TC-097 to TC-105, TC-126 to TC-136 |
| 7 | Notification | TC-069 to TC-072 |
| 8 | Ads | TC-048, TC-049, TC-051, TC-052, TC-054 to TC-057, TC-059 to TC-064 |
| 9 | Settings, theme, and language | TC-005 to TC-007, TC-013 to TC-015, TC-041 to TC-046 |
| 10 | Connection lost and restored | TC-161 to TC-166, TC-169, TC-170 |
| 11 | Exit dialog; confirm exit last | TC-082 to TC-087, TC-137, TC-139, TC-140, TC-142 to TC-147 |

An `APP-` case and a case of a kind of app name their session in their own text (`**Session:** 1`). These tables are for the `TC-` cases.

---

## Test case format

Every test case uses this layout. `Not set`, `None specified`, and `Not specified` mark details still to be filled in.

```markdown
### APP-XXX — Title

**Priority:** P0 / P1 / P2 | **Type:** Runtime / Visual / Static | **Session:** 0 to 5

**Requirement:** What must be true.

**Preconditions:** What must be ready first.

**Steps:**

1. Action.

**Expected:**

- Result.

**Evidence:** Source reference or log that proves the result; screenshot only for a visual check.
```

---

## Notes

- Some cases require a real device/emulator, network control, test backend, approved design references, or accessibility tooling.
- Follow the **Test run rules** above for evidence, time, and launch order.
- Record unavailable dependencies as `BLOCKED`; do not convert them to `PASS`.
